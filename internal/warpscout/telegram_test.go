package warpscout

import (
	"context"
	"encoding/binary"
	"encoding/json"
	"errors"
	"io"
	"net"
	"testing"
	"time"

	"github.com/vernette/warpscout/core"
)

func TestSavedTelegramResultsKeepNegativeAndUncheckedDistinct(t *testing.T) {
	report := core.ScanReport{Protocol: core.ProtocolAWG, Results: []core.EndpointResult{
		{Endpoint: "192.0.2.1:2408", Working: true, Durable: true, Telegram: new(false)},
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
	if result.Working[0].Telegram == nil || *result.Working[0].Telegram ||
		result.Working[1].Telegram == nil || !*result.Working[1].Telegram || result.Torn[0].Telegram != nil {
		t.Fatal("Telegram results changed on export")
	}
}

func TestTelegramAvailabilityRequiresMatchingRepliesFromAllDCs(t *testing.T) {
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
			if got := telegramAvailable(context.Background(), time.Second, dial); got != (mode == "valid") {
				t.Fatalf("available = %v", got)
			}
		})
	}
}
