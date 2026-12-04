package main

import (
	"net/http"
	"net/http/httptest"
	"testing"
)

func TestIsAllowedProxyTarget(t *testing.T) {
	allowed := []string{
		"https://music.youtube.com/youtubei/v1/browse",
		"https://www.youtube.com/s/player/abc/base.js",
		"https://rr1---sn-4g5e6nsz.googlevideo.com/videoplayback?itag=140",
		"https://lh3.googleusercontent.com/cover.jpg",
	}
	for _, raw := range allowed {
		if _, ok := isAllowedProxyTarget(raw); !ok {
			t.Fatalf("expected target to be allowed: %s", raw)
		}
	}

	blocked := []string{
		"http://127.0.0.1:8080/secret",
		"http://169.254.169.254/latest/meta-data",
		"https://evil.example.com/steal",
		"file:///etc/passwd",
		"https://user:pass@music.youtube.com/",
	}
	for _, raw := range blocked {
		if _, ok := isAllowedProxyTarget(raw); ok {
			t.Fatalf("expected target to be blocked: %s", raw)
		}
	}
}

func TestProxyRejectsDisallowedHost(t *testing.T) {
	req := httptest.NewRequest(http.MethodGet, "/api/proxy/yt?url=https://evil.example.com/x", nil)
	rec := httptest.NewRecorder()
	handleProxyYT(rec, req)
	if rec.Code != http.StatusForbidden {
		t.Fatalf("expected 403 for disallowed host, got %d", rec.Code)
	}

	reqStream := httptest.NewRequest(http.MethodGet, "/api/proxy/stream?url=http://127.0.0.1/x", nil)
	recStream := httptest.NewRecorder()
	handleProxyStream(recStream, reqStream)
	if recStream.Code != http.StatusForbidden {
		t.Fatalf("expected 403 for disallowed stream host, got %d", recStream.Code)
	}
}
