package main

import (
	"io"
	"net/http"
	"net/url"
	"strings"
	"time"
)

var proxyHTTPClient = &http.Client{
	Timeout: 60 * time.Second,
}

func isAllowedProxyTarget(raw string) (*url.URL, bool) {
	u, err := url.Parse(strings.TrimSpace(raw))
	if err != nil || (u.Scheme != "https" && u.Scheme != "http") || u.Host == "" || u.User != nil {
		return nil, false
	}
	host := strings.ToLower(u.Hostname())
	switch {
	case host == "music.youtube.com",
		host == "www.youtube.com",
		host == "youtube.com",
		host == "i.ytimg.com",
		host == "yt3.ggpht.com",
		host == "lh3.googleusercontent.com",
		strings.HasSuffix(host, ".googlevideo.com"),
		strings.HasSuffix(host, ".youtube.com"),
		strings.HasSuffix(host, ".ytimg.com"):
		return u, true
	default:
		return nil, false
	}
}

func writeProxyCORSHeaders(w http.ResponseWriter, r *http.Request) {
	origin := r.Header.Get("Origin")
	if origin != "" {
		w.Header().Set("Access-Control-Allow-Origin", origin)
		w.Header().Set("Vary", "Origin")
	} else {
		w.Header().Set("Access-Control-Allow-Origin", "*")
	}
	w.Header().Set("Access-Control-Allow-Methods", "GET, POST, HEAD, OPTIONS")
	w.Header().Set("Access-Control-Allow-Headers", "Content-Type, Range, X-Goog-Api-Key, X-User-Agent, X-YouTube-Client-Name, X-YouTube-Client-Version, X-Goog-Visitor-Id")
	w.Header().Set("Access-Control-Expose-Headers", "Content-Length, Content-Range, Accept-Ranges, Content-Type")
}

func forwardUpstream(w http.ResponseWriter, r *http.Request, target *url.URL, isStream bool) {
	writeProxyCORSHeaders(w, r)
	if r.Method == http.MethodOptions {
		w.WriteHeader(http.StatusNoContent)
		return
	}

	var bodyReader io.Reader
	if r.Method == http.MethodPost {
		bodyReader = io.LimitReader(r.Body, 512*1024)
	}

	req, err := http.NewRequestWithContext(r.Context(), r.Method, target.String(), bodyReader)
	if err != nil {
		http.Error(w, "bad upstream request", http.StatusBadRequest)
		return
	}

	host := strings.ToLower(target.Hostname())
	if host == "music.youtube.com" || host == "www.youtube.com" || host == "youtube.com" {
		req.Header.Set("Origin", "https://music.youtube.com")
		req.Header.Set("Referer", "https://music.youtube.com/")
		req.Header.Set("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36")
		if ct := r.Header.Get("Content-Type"); ct != "" {
			req.Header.Set("Content-Type", ct)
		} else if r.Method == http.MethodPost {
			req.Header.Set("Content-Type", "application/json")
		}
		if al := r.Header.Get("Accept-Language"); al != "" {
			req.Header.Set("Accept-Language", al)
		}
		if key := r.Header.Get("X-Goog-Api-Key"); key != "" {
			req.Header.Set("X-Goog-Api-Key", key)
		}
		if xua := r.Header.Get("X-User-Agent"); xua != "" {
			req.Header.Set("X-User-Agent", xua)
		}
	} else {
		req.Header.Set("Origin", "https://music.youtube.com")
		req.Header.Set("Referer", "https://music.youtube.com/")
		req.Header.Set("User-Agent", "Mozilla/5.0 (iPhone; CPU iPhone OS 18_0 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.0 Mobile/15E148 Safari/604.1")
		if rng := r.Header.Get("Range"); rng != "" {
			req.Header.Set("Range", rng)
		}
	}

	resp, err := proxyHTTPClient.Do(req)
	if err != nil {
		http.Error(w, "upstream unavailable", http.StatusBadGateway)
		return
	}
	defer resp.Body.Close()

	copyHeader := func(key string) {
		if val := resp.Header.Get(key); val != "" {
			w.Header().Set(key, val)
		}
	}
	copyHeader("Content-Type")
	copyHeader("Content-Length")
	copyHeader("Content-Range")
	copyHeader("Accept-Ranges")
	if isStream && w.Header().Get("Accept-Ranges") == "" {
		w.Header().Set("Accept-Ranges", "bytes")
	}

	w.WriteHeader(resp.StatusCode)
	if r.Method != http.MethodHead {
		_, _ = io.Copy(w, resp.Body)
	}
}

// handleProxyYT proxies YouTube Music InnerTube & player API requests so
// standalone mobile browsers (iOS Safari / Android) run without an extension.
func handleProxyYT(w http.ResponseWriter, r *http.Request) {
	if r.Method == http.MethodOptions {
		writeProxyCORSHeaders(w, r)
		w.WriteHeader(http.StatusNoContent)
		return
	}
	if r.Method != http.MethodGet && r.Method != http.MethodPost {
		http.Error(w, "method not allowed", http.StatusMethodNotAllowed)
		return
	}
	target, ok := isAllowedProxyTarget(r.URL.Query().Get("url"))
	if !ok {
		http.Error(w, "target host not allowed", http.StatusForbidden)
		return
	}
	forwardUpstream(w, r, target, false)
}

// handleProxyStream streams direct GoogleVideo audio URLs with Range + CORS
// headers so iOS Safari and mobile <audio> elements play & seek cleanly.
func handleProxyStream(w http.ResponseWriter, r *http.Request) {
	if r.Method == http.MethodOptions {
		writeProxyCORSHeaders(w, r)
		w.WriteHeader(http.StatusNoContent)
		return
	}
	if r.Method != http.MethodGet && r.Method != http.MethodHead {
		http.Error(w, "method not allowed", http.StatusMethodNotAllowed)
		return
	}
	target, ok := isAllowedProxyTarget(r.URL.Query().Get("url"))
	if !ok {
		http.Error(w, "target host not allowed", http.StatusForbidden)
		return
	}
	forwardUpstream(w, r, target, true)
}
