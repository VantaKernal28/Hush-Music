package main

import (
	"bytes"
	"net/http"
	"net/http/httptest"
	"testing"
)

func TestParseAiStructuredReplyChat(t *testing.T) {
	raw := "```json\n{\"mode\":\"chat\",\"reply\":\"Try Midnight City by M83 for glossy 80s synth energy.\",\"followUps\":[\"Make a synth drive mix\"]}\n```"
	out := parseAiStructuredReply(raw)
	if out.Mode != "chat" {
		t.Fatalf("expected chat mode, got %q", out.Mode)
	}
	if out.Reply == "" || len(out.FollowUps) != 1 {
		t.Fatalf("unexpected parsed response: %+v", out)
	}
}

func TestParseAiStructuredReplyPlaylist(t *testing.T) {
	raw := `{"mode":"playlist","title":"After Hours","reply":"Smooth nocturnal synth picks.","tracks":["Blinding Lights - The Weeknd","Nightcall - Kavinsky"]}`
	out := parseAiStructuredReply(raw)
	if out.Mode != "playlist" || out.Title != "After Hours" || len(out.Tracks) != 2 {
		t.Fatalf("unexpected playlist output: %+v", out)
	}
}

func TestHandleAiChatValidation(t *testing.T) {
	req := httptest.NewRequest(http.MethodPost, "/api/ai/chat", bytes.NewBufferString(`{"messages":[]}`))
	rec := httptest.NewRecorder()
	handleAiChat(rec, req)
	if rec.Code != http.StatusBadRequest {
		t.Fatalf("expected 400 for empty messages, got %d", rec.Code)
	}
}
