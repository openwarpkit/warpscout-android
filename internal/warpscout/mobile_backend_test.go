package warpscout

import (
	"encoding/json"
	"strings"
	"testing"
	"time"

	"github.com/vernette/warpscout/core"
)

func TestMobileScanOptionsDefaults(t *testing.T) {
	opts, err := mobileScanOptions(core.ScanOptions{})
	if err != nil {
		t.Fatal(err)
	}
	if opts.proto != protoWG || opts.innerProto != protoWG {
		t.Fatalf("protocols = %q, %q", opts.proto, opts.innerProto)
	}
	if opts.timeoutSec != 2 || opts.tunnelParallel != defaultTunnelJobs || opts.perSubnet != 5 {
		t.Fatalf("defaults = timeout %d, jobs %d, sample %d", opts.timeoutSec, opts.tunnelParallel, opts.perSubnet)
	}
	if awgJc != 6 || awgJmin != 10 || awgJmax != 50 || awgI1 != i1Default {
		t.Fatal("AmneziaWG defaults were not restored")
	}
}

func TestMobileNoEndpointReasons(t *testing.T) {
	tests := []struct {
		options options
		reason  string
	}{
		{options{proto: protoMASQUEH2}, "masque_no_data"},
		{options{proto: protoMASQUE}, "masque_no_data"},
		{options{proto: protoWG}, "wg_no_data"},
		{options{proto: protoAWG31}, "awg_no_data"},
		{options{proto: protoWG, colos: []string{"AMS"}}, "include_filter"},
		{options{proto: protoWG, dropCountries: []string{"NL"}}, "exclude_filter"},
	}
	for _, test := range tests {
		failure := noEndpointFailure(test.options)
		if failure.Code != "no_endpoints" || failure.Reason != test.reason || !failure.Retryable {
			t.Errorf("unexpected failure for %s: %+v", test.reason, *failure)
		}
	}
}

func TestMobileScanOptionsValidatesBoundary(t *testing.T) {
	_, err := mobileScanOptions(core.ScanOptions{TunnelPingCount: minDurabilityPings - 1})
	assertCoreError(t, err, "invalid_tunnel_ping_count")

	_, err = mobileScanOptions(core.ScanOptions{Protocol: core.ProtocolMASQUEH3, IncludeNodes: []string{"FRA"}})
	assertCoreError(t, err, "unsupported_filter")

	opts, err := mobileScanOptions(core.ScanOptions{
		Protocol:        core.ProtocolAWG,
		InnerProtocol:   core.ProtocolWG,
		ThroughEndpoint: "188.114.96.1:2408",
		Jobs:            20,
	})
	if err != nil {
		t.Fatal(err)
	}
	if opts.tunnelParallel != nestedTunnelJobs {
		t.Fatalf("nested jobs = %d", opts.tunnelParallel)
	}

	opts, err = mobileScanOptions(core.ScanOptions{
		BestBy:          bestKeySpeed,
		SweepPorts:      sweepAll,
		PingTarget:      "example.com",
		TunnelPingCount: durabilityPings,
	})
	if err != nil {
		t.Fatal(err)
	}
	if opts.bestBy != bestKeySpeed || opts.sweepPorts != sweepAll || pingTarget != "example.com" {
		t.Fatalf("upstream options = best %q, sweep %q, ping %q", opts.bestBy, opts.sweepPorts, pingTarget)
	}

	_, err = mobileScanOptions(core.ScanOptions{BestBy: "unknown"})
	assertCoreError(t, err, "invalid_best_by")
	_, err = mobileScanOptions(core.ScanOptions{Port: 2408, SweepPorts: sweepOpen})
	assertCoreError(t, err, "conflicting_port_options")
	_, err = mobileScanOptions(core.ScanOptions{PingTarget: "example.com"})
	assertCoreError(t, err, "ping_target_requires_tunnel_ping")
}

func TestMobileTargetSelectsAddressFamily(t *testing.T) {
	opts, err := mobileScanOptions(core.ScanOptions{CustomTarget: "2606:4700:d0::1"})
	if err != nil {
		t.Fatal(err)
	}
	if !opts.ipv6 || len(opts.targets) != 1 {
		t.Fatalf("target options = ipv6 %t, targets %d", opts.ipv6, len(opts.targets))
	}
}

func TestMobileFindJunkExplicitI1(t *testing.T) {
	for _, value := range []string{i1Keyword, i1Default, "<r 16>"} {
		candidates := findJunkI1Candidates(value)
		if len(candidates) != 1 || i1OptionValue(candidates[0].chain) != value {
			t.Fatalf("explicit I1 did not select a single matching packet")
		}
		_, err := mobileScanOptions(core.ScanOptions{Protocol: core.ProtocolAWG, AWGI1: value})
		if err != nil || awgI1 != candidates[0].chain {
			t.Fatalf("scan and search use different I1 settings: %v", err)
		}
	}
	tested := []core.JunkAttempt{{Completed: true, I1: i1Keyword, Total: 1, Working: 1}}
	profile := junkProfile(junkCandidate{total: 1, working: 1}, tested)
	if profile.I1 != i1Keyword || !profile.Tested[0].Selected {
		t.Fatal("profile lost the explicit no-packet setting")
	}
	for _, invalid := range []string{"<r 8>\njc=3", "<r 65507><r 1>", "<b 0xz1>", "invalid"} {
		_, err := mobileScanOptions(core.ScanOptions{AWGI1: invalid})
		assertCoreError(t, err, "invalid_junk_parameters")
	}
}

func TestMobileResultsUseCLIOrder(t *testing.T) {
	results := []endpointResult{
		{endpoint: "one", tunPing: 10 * time.Millisecond, loss: 0.2, measured: true, ok: true, durable: true},
		{endpoint: "two", tunPing: 50 * time.Millisecond, loss: 0.1, measured: true, ok: true, durable: true},
		{endpoint: "three", tunPing: 5 * time.Millisecond, measured: true, ok: true, durable: false},
		{endpoint: "failed"},
	}
	got := mobileResults(results)
	if len(got) != 3 {
		t.Fatalf("result count = %d", len(got))
	}
	if got[0].Endpoint != "two" || got[1].Endpoint != "one" || got[2].Endpoint != "three" {
		t.Fatalf("result order = %q, %q, %q", got[0].Endpoint, got[1].Endpoint, got[2].Endpoint)
	}
}

func TestMobileRenderReport(t *testing.T) {
	backend := NewMobileBackend()
	report, err := backend.RenderReport(core.ScanReport{
		Protocol:   core.ProtocolWG,
		StartedAt:  time.Date(2026, 8, 19, 10, 0, 0, 0, time.UTC),
		FinishedAt: time.Date(2026, 8, 19, 10, 1, 0, 0, time.UTC),
		Results: []core.EndpointResult{{
			Endpoint: "188.114.96.1:2408",
			Region:   "DE",
			Node:     "FRA",
			Country:  "DE",
			Working:  true,
			Durable:  true,
		}},
	})
	if err != nil {
		t.Fatal(err)
	}
	for _, value := range []string{"WARPSCOUT scan report", "Protocol: wg", "188.114.96.1:2408", "working", "FRA"} {
		if !strings.Contains(report, value) {
			t.Fatalf("report does not contain %q", value)
		}
	}
}

func TestMobileRenderConfigFormats(t *testing.T) {
	privateKey, publicKey := warpPrivateKey, warpPublicKey
	addressV4, addressV6 := warpAddress, warpAddressV6
	masque, outerAccount := masqueAcct, outerAcct
	defer func() {
		warpPrivateKey, warpPublicKey = privateKey, publicKey
		warpAddress, warpAddressV6 = addressV4, addressV6
		masqueAcct, outerAcct = masque, outerAccount
	}()

	backend := NewMobileBackend()
	account := core.Account{RawJSON: `{
		"id":"device","token":"token","private_key":"private","peer_public_key":"public",
		"ipv4":"172.16.0.2","ipv6":"2606:4700:110::2",
		"outer":{"private_key":"outer-private","peer_public_key":"outer-public","ipv4":"172.16.0.4"},
		"masque":{
			"id":"masque-device","token":"masque-token","private_key":"masque-private",
			"peer_public_key":"-----BEGIN PUBLIC KEY-----\neA==\n-----END PUBLIC KEY-----\n",
			"ipv4":"172.16.0.3","ipv6":"2606:4700:110::3"
		}
	}`}
	endpoint := core.EndpointResult{Endpoint: "188.114.96.1:2408", Working: true, Durable: true}
	tests := []struct {
		name     string
		options  core.ScanOptions
		format   core.ConfigFormat
		contains []string
	}{
		{"wireguard", core.ScanOptions{Protocol: core.ProtocolWG}, core.ConfigWireGuard, []string{"[Interface]", "Endpoint = 188.114.96.1:2408"}},
		{"amneziawg", core.ScanOptions{Protocol: core.ProtocolAWG}, core.ConfigAmneziaWG, []string{"Jc = 6", "Jmin = 10", "Jmax = 50"}},
		{"awg31", core.ScanOptions{Protocol: core.ProtocolAWG31}, core.ConfigAmneziaWG, []string{"ContentPaddingAddition = 16-128", "RandomTrailers = on"}},
		{"awg31-mihomo", core.ScanOptions{Protocol: core.ProtocolAWG31}, core.ConfigMihomo, []string{"version: 3", "content-padding-addition: 16-128", "random-trailers: true"}},
		{"awg31-inner", core.ScanOptions{Protocol: core.ProtocolWG, ThroughEndpoint: "192.0.2.1:2408", InnerProtocol: core.ProtocolAWG31}, core.ConfigMihomo, []string{"outer-private", "dialer-proxy:", "content-padding-addition: 16-128"}},
		{"awg31-outer", core.ScanOptions{Protocol: core.ProtocolAWG31, ThroughEndpoint: "192.0.2.1:2408", InnerProtocol: core.ProtocolWG}, core.ConfigAmneziaWG, []string{"Endpoint = 192.0.2.1:2408", "PrivateKey = outer-private", "RandomTrailers = on", "# --- inner:"}},
		{"selected-i1", core.ScanOptions{Protocol: core.ProtocolAWG, AWGI1: findJunkI1Second, AWGAutoI1: new(true)}, core.ConfigAmneziaWG, []string{"I1 = " + findJunkI1Second}},
		{"usque", core.ScanOptions{Protocol: core.ProtocolMASQUEH3}, core.ConfigUSQUE, []string{`"endpoint_v4": "188.114.96.1"`, `"access_token": "masque-token"`}},
		{"mihomo", core.ScanOptions{Protocol: core.ProtocolAWG}, core.ConfigMihomo, []string{"proxies:", "type: wireguard", "peers:", "persistent-keepalive: 25", "amnezia-wg-option:"}},
		{"xray-wg", core.ScanOptions{Protocol: core.ProtocolWG}, core.ConfigXray, []string{`"protocol": "wireguard"`}},
		{"xray-awg", core.ScanOptions{Protocol: core.ProtocolAWG}, core.ConfigXray, []string{`"protocol": "amneziawg"`}},
		{"xray-chain", core.ScanOptions{Protocol: core.ProtocolAWG31, ThroughEndpoint: "192.0.2.1:2408", InnerProtocol: core.ProtocolWG}, core.ConfigXray, []string{"outer-private", "dialerProxy", "randomTrailers"}},
		{"xray-h2", core.ScanOptions{Protocol: core.ProtocolMASQUEH2}, core.ConfigXray, []string{`"protocol": "masque"`, `"h2"`}},
		{"xray-h3", core.ScanOptions{Protocol: core.ProtocolMASQUEH3}, core.ConfigXray, []string{`"protocol": "masque"`, `"h3"`}},
		{"sing-box-chain", core.ScanOptions{Protocol: core.ProtocolWG, ThroughEndpoint: "192.0.2.1:2408", InnerProtocol: core.ProtocolWG}, core.ConfigSingBox, []string{"outer-private", "detour", `"type": "wireguard"`}},
	}
	for _, test := range tests {
		t.Run(test.name, func(t *testing.T) {
			config, err := backend.RenderConfig(account, endpoint, test.options, test.format)
			if err != nil {
				t.Fatal(err)
			}
			if test.format == core.ConfigXray || test.format == core.ConfigSingBox {
				var entries []map[string]any
				expected := 1
				if test.options.ThroughEndpoint != "" {
					expected = 2
				}
				if err := json.Unmarshal([]byte(config), &entries); err != nil || len(entries) != expected {
					t.Fatalf("expected %d JSON entries, got %d: %v", expected, len(entries), err)
				}
			}
			for _, value := range test.contains {
				if !strings.Contains(config, value) {
					t.Fatalf("config does not contain %q:\n%s", value, config)
				}
			}
		})
	}
	for _, invalid := range []struct {
		format  core.ConfigFormat
		options core.ScanOptions
	}{
		{core.ConfigSingBox, core.ScanOptions{Protocol: core.ProtocolAWG}},
		{core.ConfigSingBox, core.ScanOptions{Protocol: core.ProtocolMASQUEH2}},
		{core.ConfigSingBox, core.ScanOptions{Protocol: core.ProtocolWG, DNS: []string{"192.0.2.1"}}},
		{core.ConfigSingBox, core.ScanOptions{Protocol: core.ProtocolWG, ThroughEndpoint: "192.0.2.1:2408", InnerProtocol: core.ProtocolAWG}},
		{core.ConfigXray, core.ScanOptions{Protocol: core.ProtocolWG, ThroughEndpoint: "192.0.2.1:2408", InnerProtocol: core.ProtocolAWG31}},
	} {
		_, err := backend.RenderConfig(account, endpoint, invalid.options, invalid.format)
		assertCoreError(t, err, "invalid_config_format")
	}
	for _, protocol := range []core.Protocol{core.ProtocolAWG, core.ProtocolAWG31} {
		config, err := backend.RenderConfig(account, endpoint, core.ScanOptions{Protocol: protocol, AWGI1: i1Keyword}, core.ConfigAmneziaWG)
		if err != nil || strings.Contains(config, "I1 =") {
			t.Fatalf("%s config with I1 disabled: %v", protocol, err)
		}
		if protocol == core.ProtocolAWG && strings.Contains(config, "RandomTrailers") {
			t.Fatal("AWG 3.1 defaults leaked into classic AWG")
		}
	}
}

func assertCoreError(t *testing.T, err error, code string) {
	t.Helper()
	typed, ok := err.(*core.CoreError)
	if !ok {
		t.Fatalf("error = %T %v", err, err)
	}
	if typed.Code != code {
		t.Fatalf("error code = %q", typed.Code)
	}
}
