package warpscout

import (
	"context"
	"encoding/binary"
	"encoding/json"
	"errors"
	"io"
	"net"
	"slices"
	"testing"
	"time"

	"github.com/vernette/warpscout/core"
)

func TestSavedTelegramResultsKeepNegativeAndUncheckedDistinct(t *testing.T) {
	report := core.ScanReport{Protocol: core.ProtocolAWG, Results: []core.EndpointResult{
		{Endpoint: "192.0.2.1:2408", Working: true, Durable: true, Telegram: new(false), TelegramDCCount: new(2), TelegramDCReplies: []bool{false, true, false, false, true}},
		{Endpoint: "192.0.2.2:2408", Working: true, Durable: true, Telegram: new(true)},
		{Endpoint: "192.0.2.3:2408", Working: true},
	}}
	raw, err := RenderJSONReport(report, core.ScanOptions{CheckTelegram: true})
	if err != nil {
		t.Fatal(err)
	}
	var result jsonResult
	if err := json.Unmarshal([]byte(raw), &result); err != nil {
		t.Fatal(err)
	}
	if result.Schema != androidSchemaURL || len(result.Working) != 2 || len(result.Torn) != 1 {
		t.Fatal("wrong schema or endpoint counts")
	}
	if result.Working[0].Telegram == nil || !*result.Working[0].Telegram ||
		result.Working[1].Telegram == nil || *result.Working[1].Telegram || result.Torn[0].Telegram != nil ||
		result.Working[1].TelegramDCCount == nil || *result.Working[1].TelegramDCCount != 2 ||
		!slices.Equal(result.Working[1].TelegramDCReplies, report.Results[0].TelegramDCReplies) ||
		result.Working[0].TelegramDCReplies != nil || result.Torn[0].TelegramDCReplies != nil ||
		result.Best == nil || *result.Best != report.Results[1].Endpoint {
		t.Fatal("Telegram results changed on export")
	}
}

func TestTelegramDCsKeepMatchingRepliesInDCOrder(t *testing.T) {
	for _, mode := range []string{"valid", "partial", "nonce", "truncated", "constructor"} {
		t.Run(mode, func(t *testing.T) {
			dial := func(_ context.Context, _, addr string) (net.Conn, error) {
				if mode == "partial" && addr == telegramDCs[1] {
					return nil, errors.New("offline")
				}
				client, server := net.Pipe()
				go func() {
					defer server.Close()
					var request [48]byte
					if _, err := io.ReadFull(server, request[:]); err != nil {
						return
					}
					if binary.LittleEndian.Uint32(request[28:32]) != 0xbe7e8ef1 {
						return
					}
					var reply [44]byte
					binary.LittleEndian.PutUint32(reply[:4], 40)
					binary.LittleEndian.PutUint32(reply[20:24], 20)
					binary.LittleEndian.PutUint32(reply[24:28], 0x05162463)
					copy(reply[28:], request[32:])
					switch mode {
					case "nonce":
						reply[28] ^= 1
					case "constructor":
						reply[24] = 0
					case "truncated":
						server.Write(reply[:4])
						return
					}
					server.Write(reply[:])
				}()
				return client, nil
			}
			want := make([]bool, len(telegramDCs))
			for i := range want {
				want[i] = mode == "valid" || (mode == "partial" && i != 1)
			}
			if got := probeTelegramDCs(context.Background(), time.Second, dial); !slices.Equal(got, want) {
				t.Fatalf("replies = %v, want %v", got, want)
			}
		})
	}
}

func TestTelegramReportOmitsBestWhenNoDCIsConfirmed(t *testing.T) {
	report := core.ScanReport{Protocol: core.ProtocolWG, Results: []core.EndpointResult{
		{Endpoint: "192.0.2.1:2408", Working: true, Durable: true, TelegramDCCount: new(0)},
		{Endpoint: "192.0.2.2:2408", Working: true, Durable: true, Telegram: new(false)},
		{Endpoint: "192.0.2.3:2408", Working: true, Durable: true},
	}}
	raw, err := RenderJSONReport(report, core.ScanOptions{CheckTelegram: true})
	if err != nil {
		t.Fatal(err)
	}
	var result jsonResult
	if err := json.Unmarshal([]byte(raw), &result); err != nil {
		t.Fatal(err)
	}
	if result.Best != nil || len(result.Picks) != 0 || result.WorkingCount != 3 {
		t.Fatalf("best %v, picks %v, working %d", result.Best, result.Picks, result.WorkingCount)
	}
}
