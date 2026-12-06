package warpscout

// MTProto availability check adapted from niklzz/warpscout-tg, commit e24bae3 (MIT).

import (
	"bytes"
	"context"
	"crypto/rand"
	"encoding/binary"
	"io"
	"net"
	"sync"
	"time"
)

var telegramDCs = [...]string{
	"149.154.175.50:443", "149.154.167.51:443", "149.154.175.100:443",
	"149.154.167.91:443", "91.108.56.130:443",
}

func probeTelegramDCs(ctx context.Context, timeout time.Duration, dial func(context.Context, string, string) (net.Conn, error)) []bool {
	ctx, cancel := context.WithTimeout(ctx, timeout)
	defer cancel()
	replies := make([]bool, len(telegramDCs))
	var probes sync.WaitGroup
	for index, address := range telegramDCs {
		probes.Go(func() {
			conn, err := dial(ctx, "tcp", address)
			if err != nil {
				return
			}
			defer conn.Close()
			stop := context.AfterFunc(ctx, func() { conn.Close() })
			defer stop()
			deadline, _ := ctx.Deadline()
			replies[index] = conn.SetDeadline(deadline) == nil && telegramProbe(conn)
		})
	}
	probes.Wait()
	return replies
}

func telegramProbe(conn net.Conn) bool {
	var request [48]byte
	binary.LittleEndian.PutUint32(request[:4], 0xeeeeeeee)
	binary.LittleEndian.PutUint32(request[4:8], 40)
	binary.LittleEndian.PutUint64(request[16:24], uint64(time.Now().Unix())<<32)
	binary.LittleEndian.PutUint32(request[24:28], 20)
	binary.LittleEndian.PutUint32(request[28:32], 0xbe7e8ef1) // req_pq_multi
	rand.Read(request[32:])
	if n, err := conn.Write(request[:]); err != nil || n != len(request) {
		return false
	}
	var header [4]byte
	if _, err := io.ReadFull(conn, header[:]); err != nil {
		return false
	}
	size := binary.LittleEndian.Uint32(header[:])
	if size < 40 || size > 1<<16 {
		return false
	}
	body := make([]byte, size)
	if _, err := io.ReadFull(conn, body); err != nil {
		return false
	}
	length := binary.LittleEndian.Uint32(body[16:20])
	return binary.LittleEndian.Uint64(body[:8]) == 0 && length >= 20 && length <= size-20 &&
		binary.LittleEndian.Uint32(body[20:24]) == 0x05162463 && bytes.Equal(body[24:40], request[32:])
}
