package warpscout

import (
	"cmp"
	"context"
	"encoding/hex"
	"encoding/json"
	"errors"
	"fmt"
	"net"
	"net/netip"
	"runtime/debug"
	"slices"
	"strconv"
	"strings"
	"sync"
	"syscall"
	"time"

	tea "github.com/charmbracelet/bubbletea"
	"github.com/vernette/warpscout/core"
)

type MobileBackend struct {
	mu sync.Mutex
}

func NewMobileBackend() *MobileBackend {
	return &MobileBackend{}
}

func (b *MobileBackend) Register(ctx context.Context, input core.RegisterOptions, sink core.EventSink) (core.Account, error) {
	b.mu.Lock()
	defer b.mu.Unlock()

	resetMobileState()
	opts := options{
		tunnelParallel: defaultTunnelJobs,
		timeoutSec:     positiveOr(input.TimeoutSec, 2),
		perSubnet:      registerSample,
		proto:          protoAWG,
		proxy:          strings.TrimSpace(input.Proxy),
		relay:          strings.TrimSpace(input.Relay),
		freshAccount:   input.Fresh,
		ipv6:           input.IPv6,
		plain:          true,
	}
	if opts.relay == "" {
		opts.relay = defaultRelay
	}
	if err := applyRelay(&opts); err != nil {
		return core.Account{}, mobileFailure("invalid_relay", err, false)
	}
	if err := applyMobileTarget(&opts, input.CustomTarget); err != nil {
		return core.Account{}, mobileFailure("invalid_target", err, false)
	}
	_, ips, err := setupScan(opts)
	if err != nil {
		return core.Account{}, mobileFailure("network_unavailable", err, true)
	}

	emitProgress(sink, core.OperationRegister, "registration", 0, 1, "Registering WARP account")
	a, err := obtainAccount(ctx, opts, ips, time.Duration(opts.timeoutSec)*time.Second, account{})
	if err != nil {
		return core.Account{}, operationFailure(ctx, "registration_failed", err, true)
	}
	raw, err := json.Marshal(a)
	if err != nil {
		return core.Account{}, mobileFailure("account_encoding_failed", err, false)
	}
	emitProgress(sink, core.OperationRegister, "registration", 1, 1, "Account registered")
	return core.Account{RawJSON: string(raw)}, nil
}

func (b *MobileBackend) Scan(ctx context.Context, input core.Account, scan core.ScanOptions, sink core.EventSink) (core.ScanReport, error) {
	b.mu.Lock()
	defer b.mu.Unlock()

	started := time.Now().UTC()
	autoI1 := (isAWGName(string(scan.Protocol)) || (scan.ThroughEndpoint != "" && isAWGName(string(scan.InnerProtocol)))) &&
		(scan.AWGAutoI1 == nil || *scan.AWGAutoI1)
	if autoI1 {
		scan.AWGI1 = ""
	}
	opts, err := mobileScanOptions(scan)
	if err != nil {
		return core.ScanReport{}, err
	}
	a, err := mobileAccount(input)
	if err != nil {
		return core.ScanReport{}, err
	}
	applyAccount(a)
	run, ips, err := setupScan(opts)
	if err != nil {
		return core.ScanReport{}, mobileFailure("scan_setup_failed", err, false)
	}
	if run.isMASQUE() && masqueAcct == nil {
		return core.ScanReport{}, mobileFailure("masque_account_missing", errors.New("account has no MASQUE device"), false)
	}

	timeout := time.Duration(opts.timeoutSec) * time.Second
	defer func() {
		if outer != nil {
			outer.tunnel.Close()
			outer = nil
		}
	}()

	progress := newMobileEmitter(core.OperationScan, sink)
	ph, err := scanWithI1(ctx, autoI1, sink, func() (phaseResult, error) {
		if outer != nil {
			outer.tunnel.Close()
			outer = nil
		}
		progress = newMobileEmitter(core.OperationScan, sink)
		if opts.through != "" {
			n, dialErr := dialOuter(ctx, opts, timeout)
			if dialErr != nil {
				return phaseResult{}, operationFailure(ctx, "outer_tunnel_failed", dialErr, true)
			}
			outer = n
		}
		return runScan(ctx, opts, run, ips, timeout, progress.Emit)
	})
	if err != nil && ctx.Err() == nil {
		return core.ScanReport{}, operationFailure(ctx, "scan_failed", err, true)
	}
	totalCount := len(ph.results)
	if ctx.Err() != nil {
		ph.results = slices.DeleteFunc(ph.results, func(r endpointResult) bool { return !r.ip.IsValid() })
	}
	testedCount := len(ph.results)
	if filtered(opts) {
		ph = applyFilters(ph, opts)
	}
	if ctx.Err() == nil && !anyEndpoint(ph) {
		return core.ScanReport{}, noEndpointFailure(opts)
	}
	if ctx.Err() == nil && (opts.speed || opts.bestBy == bestKeySpeed) {
		measureSpeed(ctx, ph, timeout, progress.Emit)
	}

	results := mobileResults(ph.results)
	selectedI1 := ""
	if run.isAWG() || isAWGName(opts.proto) {
		selectedI1 = i1OptionValue(awgI1)
	}
	report := core.ScanReport{
		AWGI1:       selectedI1,
		Protocol:    core.Protocol(run.name),
		StartedAt:   started,
		FinishedAt:  time.Now().UTC(),
		TestedCount: testedCount,
		Results:     results,
	}
	if ctx.Err() != nil {
		return interruptedScanReport(report, ph.results, totalCount, ctx.Err())
	}
	return report, nil
}

func interruptedScanReport(report core.ScanReport, checked []endpointResult, total int, cause error) (core.ScanReport, error) {
	report.TotalCount = total
	for _, result := range checked {
		if result.ip.IsValid() && !result.ok {
			report.Results = append(report.Results, mobileEndpoint(result))
		}
	}
	return report, &core.CoreError{Code: "canceled", Message: cause.Error(), Payload: report}
}

func (b *MobileBackend) FindJunk(ctx context.Context, input core.Account, scan core.ScanOptions, sink core.EventSink) (core.JunkProfile, error) {
	b.mu.Lock()
	defer b.mu.Unlock()

	scan.Protocol = core.ProtocolAWG
	scan.InnerProtocol = ""
	scan.ThroughEndpoint = ""
	scan.SamplePerSubnet = positiveOr(scan.SamplePerSubnet, findJunkSample)
	scan.TunnelPingCount = max(scan.TunnelPingCount, durabilityPings)
	opts, err := mobileScanOptions(scan)
	if err != nil {
		return core.JunkProfile{}, err
	}
	opts.threshold = defaultJunkThreshold
	a, err := mobileAccount(input)
	if err != nil {
		return core.JunkProfile{}, err
	}
	applyAccount(a)
	run, _, err := setupScan(opts)
	if err != nil {
		return core.JunkProfile{}, mobileFailure("scan_setup_failed", err, false)
	}

	progress := newMobileEmitter(core.OperationFindJunk, sink)
	timeout := time.Duration(opts.timeoutSec) * time.Second
	var best junkCandidate
	var tested []core.JunkAttempt
	candidates := findJunkI1Candidates(scan.AWGI1)
	for attempt := 1; ; attempt++ {
		if ctx.Err() != nil {
			if best.total > 0 {
				return junkProfile(best, tested), nil
			}
			failure := operationFailure(ctx, "canceled", ctx.Err(), false)
			if typed, ok := failure.(*core.CoreError); ok {
				typed.Payload = core.JunkProfile{Tested: tested}
			}
			return core.JunkProfile{}, failure
		}
		genJunkParams()
		for i1Index, i1 := range candidates {
			awgI1, genI1Label = i1.chain, i1.label
			current := core.JunkAttempt{
				JunkCount: awgJc,
				JunkMin:   awgJmin,
				JunkMax:   awgJmax,
				I1:        i1OptionValue(awgI1),
			}
			emitProgress(
				sink,
				core.OperationFindJunk,
				"junk",
				0,
				0,
				fmt.Sprintf("Attempt %d · I1 %d/%d", attempt, i1Index+1, len(candidates)),
			)
			ph, scanErr := runScan(ctx, opts, run, expandPools(opts.perSubnet), timeout, progress.Emit)
			if ctx.Err() != nil {
				tested = append(tested, current)
				if best.total > 0 {
					return junkProfile(best, tested), nil
				}
				failure := operationFailure(ctx, "canceled", ctx.Err(), false)
				if typed, ok := failure.(*core.CoreError); ok {
					typed.Payload = core.JunkProfile{Tested: tested}
				}
				return core.JunkProfile{}, failure
			}
			if scanErr != nil {
				tested = append(tested, current)
				continue
			}
			candidate := scoreJunk(ph)
			current.Working = candidate.working
			current.Total = candidate.total
			current.Completed = true
			tested = append(tested, current)
			if candidate.working > best.working {
				best = candidate
			}
			if candidate.meets(opts.threshold) {
				return junkProfile(candidate, tested), nil
			}
		}
	}
}

func (b *MobileBackend) FindSNI(ctx context.Context, input core.Account, scan core.ScanOptions, sink core.EventSink) (core.SNIProfile, error) {
	b.mu.Lock()
	defer b.mu.Unlock()

	if scan.Protocol == "" {
		scan.Protocol = core.ProtocolMASQUEH3
	}
	if scan.Protocol != core.ProtocolMASQUEH3 && scan.Protocol != core.ProtocolMASQUEH2 {
		return core.SNIProfile{}, mobileFailure("invalid_protocol", errors.New("find-sni requires masque or masque-h2"), false)
	}
	scan.InnerProtocol = ""
	scan.ThroughEndpoint = ""
	scan.SamplePerSubnet = findSNISample
	scan.TunnelPingCount = max(scan.TunnelPingCount, durabilityPings)
	opts, err := mobileScanOptions(scan)
	if err != nil {
		return core.SNIProfile{}, err
	}
	opts.threshold = defaultSNIThreshold
	a, err := mobileAccount(input)
	if err != nil {
		return core.SNIProfile{}, err
	}
	applyAccount(a)
	run, ips, err := setupScan(opts)
	if err != nil {
		return core.SNIProfile{}, mobileFailure("scan_setup_failed", err, false)
	}
	if masqueAcct == nil {
		return core.SNIProfile{}, mobileFailure("masque_account_missing", errors.New("account has no MASQUE device"), false)
	}

	progress := newMobileEmitter(core.OperationFindSNI, sink)
	timeout := time.Duration(opts.timeoutSec) * time.Second
	var best sniCandidate
	attempts := 0
	var tested []core.SNIAttempt
	for i, sni := range sniCandidates {
		if ctx.Err() != nil {
			break
		}
		attempts++
		masqueSNI = sni
		emitProgress(sink, core.OperationFindSNI, "sni", i, len(sniCandidates), sni)
		ph, scanErr := runScan(ctx, opts, run, ips, timeout, progress.Emit)
		if ctx.Err() != nil {
			tested = append(tested, core.SNIAttempt{SNI: sni})
			break
		}
		if scanErr != nil {
			tested = append(tested, core.SNIAttempt{SNI: sni})
			continue
		}
		candidate := scoreSNI(sni, ph)
		tested = append(tested, core.SNIAttempt{
			SNI:       sni,
			Working:   candidate.working,
			Total:     candidate.total,
			Completed: true,
		})
		if candidate.working > best.working {
			best = candidate
		}
		if candidate.meets(opts.threshold) {
			return sniProfile(candidate, scan.Protocol, attempts, tested), nil
		}
	}
	if best.total > 0 {
		return sniProfile(best, scan.Protocol, attempts, tested), nil
	}
	failure := operationFailure(ctx, "sni_not_found", errors.New("no SNI completed a scan"), true)
	if typed, ok := failure.(*core.CoreError); ok {
		typed.Payload = core.SNIProfile{Protocol: scan.Protocol, Attempts: attempts, Tested: tested}
	}
	return core.SNIProfile{}, failure
}

func (b *MobileBackend) StartSocks(ctx context.Context, input core.Account, socks core.SocksOptions, sink core.EventSink) error {
	b.mu.Lock()
	defer b.mu.Unlock()

	scan := socks.Scan
	if socks.Protocol != "" {
		scan.Protocol = socks.Protocol
	}
	opts, err := mobileScanOptions(scan)
	if err != nil {
		return err
	}
	opts.endpoint = strings.TrimSpace(socks.Endpoint)
	opts.listen = defaultSocksListen
	opts.port = socks.Port
	if opts.endpoint == "" {
		return mobileFailure("endpoint_required", errors.New("SOCKS endpoint is required"), false)
	}
	endpoint, err := parseEndpointSpec("endpoint", opts.endpoint)
	if err != nil {
		return mobileFailure("invalid_endpoint", err, false)
	}
	ap, err := netip.ParseAddrPort(endpoint)
	if err != nil {
		return mobileFailure("invalid_endpoint", err, false)
	}
	opts.ipv6 = !ap.Addr().Is4()

	a, err := mobileAccount(input)
	if err != nil {
		return err
	}
	applyAccount(a)
	run, _, err := setupScan(opts)
	if err != nil {
		return mobileFailure("socks_setup_failed", err, false)
	}
	if run.isMASQUE() && masqueAcct == nil {
		return mobileFailure("masque_account_missing", errors.New("account has no MASQUE device"), false)
	}

	timeout := time.Duration(opts.timeoutSec) * time.Second
	if opts.through != "" {
		n, dialErr := dialOuter(ctx, opts, timeout)
		if dialErr != nil {
			return operationFailure(ctx, "outer_tunnel_failed", dialErr, true)
		}
		outer = n
		defer func() {
			n.tunnel.Close()
			outer = nil
		}()
	}

	emitProgress(sink, core.OperationSocks, "handshake", 0, 1, endpoint)
	tn, err := newTunnel(run)
	if err != nil {
		return mobileFailure("tunnel_setup_failed", err, false)
	}
	defer tn.Close()
	if !tn.handshake(ctx, endpoint, timeout) {
		return operationFailure(ctx, "endpoint_unreachable", fmt.Errorf("%s did not answer over %s", endpoint, run.name), true)
	}
	defer debug.SetGCPercent(debug.SetGCPercent(speedGCPercent))

	ln, err := net.Listen("tcp", net.JoinHostPort(defaultSocksListen, strconv.Itoa(socks.Port)))
	if err != nil {
		return mobileFailure("listen_failed", err, true)
	}
	defer ln.Close()
	emitProgress(sink, core.OperationSocks, "listening", 1, 1, "socks5h://"+ln.Addr().String())

	go func() {
		<-ctx.Done()
		ln.Close()
	}()
	for {
		connection, acceptErr := ln.Accept()
		if acceptErr != nil {
			if ctx.Err() != nil {
				return nil
			}
			return mobileFailure("accept_failed", acceptErr, true)
		}
		go serveSOCKS(ctx, connection, tn.stack().tnet)
	}
}

func (b *MobileBackend) RenderReport(report core.ScanReport) (string, error) {
	b.mu.Lock()
	defer b.mu.Unlock()

	var out strings.Builder
	fmt.Fprintf(&out, "WARPSCOUT scan report\nProtocol: %s\nStarted: %s\nFinished: %s\n\n", report.Protocol, report.StartedAt.UTC().Format(time.RFC3339), report.FinishedAt.UTC().Format(time.RFC3339))
	fmt.Fprintln(&out, "ENDPOINT\tSTATUS\tREGION\tNODE\tCOUNTRY\tNODE LOCATION\tENDPOINT PING\tTUNNEL PING\tLOSS\tSPEED")
	for _, result := range report.Results {
		status := "working"
		if result.Working && !result.Durable {
			status = "torn-down"
		} else if !result.Working {
			status = "failed"
		}
		fmt.Fprintf(&out, "%s\t%s\t%s\t%s\t%s\t%s\t%.1f ms\t%.1f ms\t%.0f%%\t%.1f Mbps\n", result.Endpoint, status, result.Region, result.Node, result.Country, result.NodeLocation, result.EndpointPingMS, result.TunnelPingMS, result.LossPercent, result.SpeedMbps)
	}
	return out.String(), nil
}

func (b *MobileBackend) RenderConfig(input core.Account, endpoint core.EndpointResult, scan core.ScanOptions, format core.ConfigFormat) (string, error) {
	b.mu.Lock()
	defer b.mu.Unlock()

	if strings.TrimSpace(endpoint.Endpoint) == "" {
		return "", mobileFailure("endpoint_required", errors.New("endpoint is required"), false)
	}
	switch format {
	case core.ConfigWireGuard:
		if scan.ThroughEndpoint == "" {
			scan.Protocol = core.ProtocolWG
		}
	case core.ConfigAmneziaWG:
		if scan.ThroughEndpoint == "" && scan.Protocol != core.ProtocolAWG31 {
			scan.Protocol = core.ProtocolAWG
		}
	case core.ConfigUSQUE:
		if scan.Protocol != core.ProtocolMASQUEH2 {
			scan.Protocol = core.ProtocolMASQUEH3
		}
	case core.ConfigMihomo, core.ConfigXray, core.ConfigSingBox:
	default:
		return "", mobileFailure("invalid_config_format", fmt.Errorf("unsupported format %q", format), false)
	}
	opts, err := mobileScanOptions(scan)
	if err != nil {
		return "", err
	}
	switch format {
	case core.ConfigMihomo, core.ConfigXray, core.ConfigSingBox:
		opts.confType = string(format)
		if err := configProtocolError(opts); err != nil {
			return "", mobileFailure("invalid_config_format", err, false)
		}
	}
	a, err := mobileAccount(input)
	if err != nil {
		return "", err
	}
	applyAccount(a)
	run, err := parseProto(opts.proto)
	if err != nil {
		return "", mobileFailure("invalid_protocol", err, false)
	}
	if opts.through != "" {
		if a.Outer == nil || a.Outer.PrivateKey == "" || a.Outer.PeerPublicKey == "" {
			return "", mobileFailure("invalid_account", failureWithReason("outer_credentials", errors.New("account is incomplete")), false)
		}
		through, err := parseEndpointSpec("throughEndpoint", opts.through)
		if err != nil {
			return "", mobileFailure("invalid_outer_endpoint", err, false)
		}
		outer = &nest{run: run, endpoint: through, label: fmt.Sprintf("%s (%s)", through, run.name)}
		defer func() { outer = nil }()
		run, err = parseProto(opts.innerProto)
		if err != nil {
			return "", mobileFailure("invalid_inner_protocol", err, false)
		}
	}
	if run.isMASQUE() && masqueAcct == nil {
		return "", mobileFailure("masque_account_missing", errors.New("account has no MASQUE device"), false)
	}
	data, err := renderConfFor(opts, endpoint.Endpoint, run)
	if err != nil {
		return "", mobileFailure("config_render_failed", err, false)
	}
	return string(data), nil
}

func mobileScanOptions(scan core.ScanOptions) (options, error) {
	resetMobileState()
	protocol := scan.Protocol
	if protocol == "" {
		protocol = core.ProtocolWG
	}
	inner := scan.InnerProtocol
	if inner == "" {
		inner = core.ProtocolWG
	}
	opts := options{
		tunnelParallel: positiveOr(scan.Jobs, defaultTunnelJobs),
		checkTelegram:  scan.CheckTelegram,
		timeoutSec:     positiveOr(scan.TimeoutSec, 2),
		perSubnet:      scan.SamplePerSubnet,
		tunPingCount:   scan.TunnelPingCount,
		mtu:            scan.MTU,
		port:           scan.Port,
		proto:          string(protocol),
		confType:       confTypeNative,
		dns:            strings.Join(scan.DNS, ", "),
		through:        strings.TrimSpace(scan.ThroughEndpoint),
		innerProto:     string(inner),
		wantMeta:       true,
		ipv6:           scan.IPv6,
		full:           scan.Full,
		speed:          scan.SpeedTest,
		bestBy:         strings.TrimSpace(scan.BestBy),
		sweepPorts:     strings.TrimSpace(scan.SweepPorts),
		pingTarget:     strings.TrimSpace(scan.PingTarget),
		plain:          true,
	}
	if !opts.full && opts.perSubnet <= 0 {
		opts.perSubnet = 5
	}
	if opts.tunPingCount > 0 && opts.tunPingCount < minDurabilityPings {
		return options{}, mobileFailure("invalid_tunnel_ping_count", fmt.Errorf("tunnel ping count must be at least %d", minDurabilityPings), false)
	}
	if opts.bestBy == "" {
		opts.bestBy = bestKeyPing
	}
	if !slices.Contains(bestKeys, opts.bestBy) {
		return options{}, mobileFailure("invalid_best_by", fmt.Errorf("bestBy must be one of %s", strings.Join(bestKeys, ", ")), false)
	}
	bestBy = opts.bestBy
	if opts.port < 0 || opts.port > 65535 {
		return options{}, mobileFailure("invalid_port", errors.New("port must be between 1 and 65535"), false)
	}
	if opts.mtu != 0 && (opts.mtu < mtuMin || opts.mtu > mtuMax) {
		return options{}, mobileFailure("invalid_mtu", fmt.Errorf("MTU must be between %d and %d", mtuMin, mtuMax), false)
	}
	if _, err := parseProto(opts.proto); err != nil {
		return options{}, mobileFailure("invalid_protocol", err, false)
	}
	if opts.sweepPorts != "" {
		if !slices.Contains(sweepModes, opts.sweepPorts) {
			return options{}, mobileFailure("invalid_sweep_ports", fmt.Errorf("sweepPorts must be one of %s", strings.Join(sweepModes, ", ")), false)
		}
		if opts.port != 0 {
			return options{}, mobileFailure("conflicting_port_options", errors.New("sweepPorts and port cannot be used together"), false)
		}
		if opts.proto == protoMASQUE || opts.proto == protoMASQUEH2 {
			return options{}, mobileFailure("unsupported_sweep_ports", errors.New("port sweeping does not apply to MASQUE"), false)
		}
		sweepingPorts = true
	}
	if opts.pingTarget != "" {
		if opts.tunPingCount <= 0 {
			return options{}, mobileFailure("ping_target_requires_tunnel_ping", errors.New("pingTarget requires tunnel pings"), false)
		}
		if addr, err := netip.ParseAddr(opts.pingTarget); err == nil {
			pingTarget = addr.String()
		} else {
			if strings.ContainsAny(opts.pingTarget, ":/ ") {
				return options{}, mobileFailure("invalid_ping_target", errors.New("pingTarget must be an IP address or hostname"), false)
			}
			pingTarget = opts.pingTarget
		}
	}
	if opts.through != "" {
		if err := validateNestedProtocol("-proto", opts.proto); err != nil {
			return options{}, mobileFailure("invalid_outer_protocol", err, false)
		}
		if err := validateNestedProtocol("-inner-proto", opts.innerProto); err != nil {
			return options{}, mobileFailure("invalid_inner_protocol", err, false)
		}
		if _, err := parseEndpointSpec("throughEndpoint", opts.through); err != nil {
			return options{}, mobileFailure("invalid_outer_endpoint", err, false)
		}
		opts.tunnelParallel = nestedTunnelJobs
	}
	if err := applyMobileTarget(&opts, scan.CustomTarget); err != nil {
		return options{}, mobileFailure("invalid_target", err, false)
	}
	opts.colos = normalizedCodes(scan.IncludeNodes)
	opts.countries = normalizedCodes(scan.IncludeCountries)
	opts.dropColos = normalizedCodes(scan.ExcludeNodes)
	opts.dropCountries = normalizedCodes(scan.ExcludeCountries)
	if (opts.proto == protoMASQUE || opts.proto == protoMASQUEH2) && filtered(opts) {
		return options{}, mobileFailure("unsupported_filter", errors.New("node and country filters do not apply to MASQUE"), false)
	}
	if scan.AWGJunkCount != 0 {
		awgJc = scan.AWGJunkCount
	}
	if scan.AWGJunkMin != 0 {
		awgJmin = scan.AWGJunkMin
	}
	if scan.AWGJunkMax != 0 {
		awgJmax = scan.AWGJunkMax
	}
	if awgJc < junkCountLimitMin || awgJc > junkCountLimitMax || awgJmin > awgJmax || awgJmax > tunnelMTU {
		return options{}, mobileFailure("invalid_junk_parameters", errors.New("invalid AmneziaWG junk parameters"), false)
	}
	if scan.AWGI1 != "" {
		if !validMobileI1(scan.AWGI1) {
			return options{}, mobileFailure("invalid_junk_parameters", failureWithReason("invalid_i1", errors.New("invalid AmneziaWG junk parameters")), false)
		}
		awgI1 = scan.AWGI1
		if awgI1 == i1Keyword {
			awgI1 = ""
		}
	}
	if scan.MASQUESNI != "" {
		masqueSNI = scan.MASQUESNI
	}
	masqueAttempts = positiveOr(scan.MASQUEAttempts, masqueDefaultAttempts)
	return opts, nil
}

func validMobileI1(value string) bool {
	if value == i1Keyword {
		return true
	}
	if strings.ContainsAny(value, "\r\n\x00") {
		return false
	}
	const maxUDPPayload = 65507
	remaining := maxUDPPayload
	for value = strings.TrimSpace(value); value != ""; {
		tag, rest, closed := strings.Cut(value, ">")
		if !closed || !strings.HasPrefix(tag, "<") {
			return false
		}
		fields := strings.Fields(tag[1:])
		if len(fields) == 0 || len(fields) > 2 {
			return false
		}
		size := 0
		switch fields[0] {
		case "d", "ds":
		case "t":
			size = 4
		case "b":
			if len(fields) != 2 {
				return false
			}
			raw := strings.TrimPrefix(fields[1], "0x")
			size = hex.DecodedLen(len(raw))
			if size == 0 || size > remaining {
				return false
			}
			if _, err := hex.DecodeString(raw); err != nil {
				return false
			}
		case "r", "rc", "rd", "dz":
			if len(fields) != 2 {
				return false
			}
			n, err := strconv.Atoi(fields[1])
			if err != nil || n < 0 {
				return false
			}
			size = n
		default:
			return false
		}
		if size > remaining {
			return false
		}
		remaining -= size
		value = strings.TrimSpace(rest)
	}
	return remaining < maxUDPPayload
}

func mobileAccount(input core.Account) (account, error) {
	if strings.TrimSpace(input.RawJSON) == "" {
		return account{}, mobileFailure("account_required", errors.New("WARP account is required"), false)
	}
	var a account
	if err := json.Unmarshal([]byte(input.RawJSON), &a); err != nil {
		return account{}, mobileFailure("invalid_account", errors.New("account JSON is invalid"), false)
	}
	if a.PrivateKey == "" || a.PeerPublicKey == "" {
		return account{}, mobileFailure("invalid_account", errors.New("account is incomplete"), false)
	}
	return a, nil
}

func applyMobileTarget(opts *options, target string) error {
	if strings.TrimSpace(target) == "" {
		return nil
	}
	targets, err := parseTargets(target)
	if err != nil {
		return err
	}
	opts.targets = targets
	opts.target = target
	opts.ipv6 = !targets[0].Addr().Is4()
	return nil
}

func resetMobileState() {
	scanInterface = ""
	scanSourceIP = netip.Addr{}
	outer = nil
	outerAcct = nil
	masqueAcct = nil
	pools = poolsV4
	warpPorts = append([]int(nil), primaryWarpPorts...)
	bestBy = bestKeyPing
	sweepingPorts = false
	pingTarget = tunnelDNS
	pingAddr.Store(nil)
	awgJc = 6
	awgJmin = 10
	awgJmax = 50
	awgI1 = i1Default
	genI1Label = ""
	masqueAttempts = masqueDefaultAttempts
	masqueSNI = masqueDefaultSNI
}

func mobileRankPing(ping time.Duration) time.Duration {
	if ping <= 0 {
		return time.Duration(1<<63 - 1)
	}
	return ping
}

func lessMobileEndpoint(a, b endpointResult) bool {
	ping := func(r endpointResult) time.Duration {
		d := r.tunPing
		if d <= 0 {
			d = r.epPing
		}
		return mobileRankPing(d).Round(100 * time.Microsecond)
	}
	rtt := cmp.Or(cmp.Compare(ping(a), ping(b)), cmp.Compare(mobileRankPing(a.epPing), mobileRankPing(b.epPing)))
	loss := cmp.Compare(a.loss, b.loss)
	speed := cmp.Compare(b.speed, a.speed)
	address := strings.Compare(a.endpoint, b.endpoint)
	if a.telegramDCCount != nil || b.telegramDCCount != nil {
		return cmp.Or(cmp.Compare(b.telegramCount(), a.telegramCount()), rtt, loss, speed, address) < 0
	}
	if bestBy == bestKeySpeed && speed != 0 {
		return speed < 0
	}
	return cmp.Or(loss, rtt, address) < 0
}

func mobileResults(results []endpointResult) []core.EndpointResult {
	ordered := append(filterSorted(results, endpointResult.working, lessMobileEndpoint), filterSorted(results, endpointResult.tornDown, lessMobileEndpoint)...)
	out := make([]core.EndpointResult, 0, len(ordered))
	for _, result := range ordered {
		out = append(out, mobileEndpoint(result))
	}
	return out
}

func mobileEndpoint(result endpointResult) core.EndpointResult {
	region := result.exit.loc
	node := result.exit.colo
	country := result.exit.coloISO
	location := result.exit.coloCity
	if location != "" && country != "" {
		location += ", " + country
	} else if location == "" {
		location = country
	}
	return core.EndpointResult{
		TelegramDCCount:   result.telegramDCCount,
		TelegramDCReplies: result.telegramDCReplies,
		Telegram:          result.telegram,
		Endpoint:          result.endpoint,
		Region:            region,
		Node:              node,
		Country:           country,
		NodeLocation:      location,
		EndpointPingMS:    durationMilliseconds(result.epPing),
		TunnelPingMS:      durationMilliseconds(result.tunPing),
		LossPercent:       float64(result.loss) * 100,
		SpeedMbps:         result.speed,
		Working:           result.ok,
		Durable:           result.durable,
	}
}

func durationMilliseconds(value time.Duration) float64 {
	return float64(value) / float64(time.Millisecond)
}

func junkProfile(candidate junkCandidate, tested []core.JunkAttempt) core.JunkProfile {
	i1 := i1OptionValue(candidate.i1)
	for index := range tested {
		attempt := &tested[index]
		attempt.Selected = attempt.Completed &&
			attempt.JunkCount == candidate.jc &&
			attempt.JunkMin == candidate.jmin &&
			attempt.JunkMax == candidate.jmax &&
			attempt.I1 == i1 &&
			attempt.Working == candidate.working &&
			attempt.Total == candidate.total
	}
	return core.JunkProfile{
		JunkCount: candidate.jc,
		JunkMin:   candidate.jmin,
		JunkMax:   candidate.jmax,
		I1:        i1,
		Tested:    tested,
	}
}

func sniProfile(candidate sniCandidate, protocol core.Protocol, attempts int, tested []core.SNIAttempt) core.SNIProfile {
	for index := range tested {
		tested[index].Selected = tested[index].Completed && tested[index].SNI == candidate.sni
	}
	return core.SNIProfile{
		SNI:      candidate.sni,
		Protocol: protocol,
		Attempts: attempts,
		Tested:   tested,
	}
}

func normalizedCodes(values []string) []string {
	out := make([]string, 0, len(values))
	for _, value := range values {
		if code := strings.ToUpper(strings.TrimSpace(value)); code != "" {
			out = append(out, code)
		}
	}
	return out
}

func positiveOr(value, fallback int) int {
	if value > 0 {
		return value
	}
	return fallback
}

func mobileFailure(code string, err error, retryable bool) error {
	failure := &core.CoreError{Code: code, Message: err.Error(), Retryable: retryable}
	var cause *reasonError
	if errors.As(err, &cause) {
		failure.Reason = cause.reason
	} else if code == "listen_failed" && errors.Is(err, syscall.EADDRINUSE) {
		failure.Reason = "listen_port_busy"
	}
	return failure
}

func operationFailure(ctx context.Context, code string, err error, retryable bool) error {
	if ctx.Err() != nil {
		return mobileFailure("canceled", ctx.Err(), false)
	}
	return mobileFailure(code, err, retryable)
}

func emitProgress(sink core.EventSink, operation core.Operation, phase string, completed, total int, message string) {
	if sink == nil {
		return
	}
	sink(core.ProgressEvent{Operation: operation, Type: "progress", Phase: phase, Completed: completed, Total: total, Message: message})
}

type mobileEmitter struct {
	operation core.Operation
	sink      core.EventSink
	mu        sync.Mutex
	phase     string
	completed int
	total     int
}

func newMobileEmitter(operation core.Operation, sink core.EventSink) *mobileEmitter {
	return &mobileEmitter{operation: operation, sink: sink}
}

func (e *mobileEmitter) Emit(message tea.Msg) {
	if e.sink == nil {
		return
	}
	e.mu.Lock()
	defer e.mu.Unlock()

	event := core.ProgressEvent{Operation: e.operation, Type: "progress", Phase: e.phase, Completed: e.completed, Total: e.total}
	switch value := message.(type) {
	case stepMsg:
		e.phase = value.label
		event.Phase = value.label
		event.Message = value.summary
	case barBeginMsg:
		e.phase = value.label
		e.completed = 0
		event.Completed = 0
		e.total = value.total
		event.Phase = value.label
		event.Total = value.total
	case probedMsg:
		e.completed++
		event.Completed = e.completed
	case foundMsg:
		endpoint := mobileEndpoint(value.result)
		event.Type = "endpoint"
		event.Endpoint = &endpoint
	case speedMsg:
		if value.measuring {
			return
		}
		event.Type = "speed"
		event.Message = value.endpoint
		endpoint := core.EndpointResult{Endpoint: value.endpoint, SpeedMbps: value.mbps}
		event.Endpoint = &endpoint
	case barEndMsg:
		e.phase = value.label
		event.Phase = value.label
		event.Message = value.summary
	case doneMsg:
		event.Type = "phase-completed"
	default:
		return
	}
	e.sink(event)
}
