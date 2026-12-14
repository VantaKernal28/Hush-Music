package main

import (
	"bytes"
	"encoding/json"
	"io"
	"net/http"
	"os"
	"strings"
	"time"
)

const (
	defaultAiEndpoint = "https://text.pollinations.ai/openai"
	defaultAiModel    = "openai-fast"
	maxAiRequestBytes = 32 * 1024
)

var aiLimiter = newIPRateLimiter(time.Minute, 30, 2000)

type aiChatMessage struct {
	Role    string `json:"role"`
	Content string `json:"content"`
}

type aiChatRequest struct {
	Messages  []aiChatMessage `json:"messages"`
	Count     int             `json:"count"`
	Variation int             `json:"variation"`
}

type aiChatResponse struct {
	Mode      string   `json:"mode"`
	Title     string   `json:"title,omitempty"`
	Reply     string   `json:"reply"`
	Tracks    []string `json:"tracks,omitempty"`
	FollowUps []string `json:"followUps,omitempty"`
}

func handleAiChat(w http.ResponseWriter, r *http.Request) {
	ip := clientIP(r)
	if !aiLimiter.Allow(ip) {
		http.Error(w, "rate limit exceeded", http.StatusTooManyRequests)
		return
	}

	r.Body = http.MaxBytesReader(w, r.Body, maxAiRequestBytes)
	var req aiChatRequest
	if err := json.NewDecoder(r.Body).Decode(&req); err != nil {
		http.Error(w, "invalid json", http.StatusBadRequest)
		return
	}
	if len(req.Messages) == 0 {
		http.Error(w, "messages required", http.StatusBadRequest)
		return
	}

	count := req.Count
	if count <= 0 || count > 30 {
		count = 10
	}

	endpoint := strings.TrimSpace(os.Getenv("HUSH_AI_URL"))
	if endpoint == "" {
		endpoint = defaultAiEndpoint
	}
	model := strings.TrimSpace(os.Getenv("HUSH_AI_MODEL"))
	if model == "" {
		model = defaultAiModel
	}

	systemPrompt := buildAiSystemPrompt(count, req.Variation)
	upstreamMsgs := make([]aiChatMessage, 0, len(req.Messages)+1)
	upstreamMsgs = append(upstreamMsgs, aiChatMessage{Role: "system", Content: systemPrompt})
	startIdx := 0
	if len(req.Messages) > 8 {
		startIdx = len(req.Messages) - 8
	}
	for _, m := range req.Messages[startIdx:] {
		role := "user"
		if strings.EqualFold(m.Role, "assistant") {
			role = "assistant"
		}
		text := strings.TrimSpace(m.Content)
		if text != "" {
			upstreamMsgs = append(upstreamMsgs, aiChatMessage{Role: role, Content: text})
		}
	}

	payloadMap := map[string]any{
		"model":       model,
		"temperature": 0.65,
		"max_tokens":  360,
		"jsonMode":    true,
		"messages":    upstreamMsgs,
	}
	if req.Variation > 0 {
		payloadMap["seed"] = 42 + req.Variation
	}

	rawPayload, _ := json.Marshal(payloadMap)
	client := &http.Client{Timeout: 8 * time.Second}
	upReq, err := http.NewRequestWithContext(r.Context(), http.MethodPost, endpoint, bytes.NewReader(rawPayload))
	if err != nil {
		writeAiJSON(w, http.StatusBadGateway, aiChatResponse{Mode: "chat", Reply: "Ask me about tracks, genres, moods, or say what mix you want next."})
		return
	}
	upReq.Header.Set("Content-Type", "application/json")
	upReq.Header.Set("User-Agent", "HushMusic/1.5")
	if apiKey := strings.TrimSpace(os.Getenv("HUSH_AI_API_KEY")); apiKey != "" {
		upReq.Header.Set("Authorization", "Bearer "+apiKey)
	}

	resp, err := client.Do(upReq)
	if err != nil {
		writeAiJSON(w, http.StatusOK, aiChatResponse{
			Mode:      "chat",
			Reply:     "Ready when you are — tell me a mood, artist, or vibe to mix.",
			FollowUps: []string{"Late night R&B mix", "Upbeat synth drive", "Chill indie focus"},
		})
		return
	}
	defer resp.Body.Close()

	body, _ := io.ReadAll(io.LimitReader(resp.Body, 64*1024))
	content := extractOpenAIContent(body)
	parsed := parseAiStructuredReply(content)
	writeAiJSON(w, http.StatusOK, parsed)
}

func buildAiSystemPrompt(count int, variation int) string {
	seedNote := ""
	if variation > 0 {
		seedNote = " Pick a fresh variation of songs."
	}
	return "You are a concise, friendly music companion. Reply with ONLY valid JSON (no markdown): " +
		"If the user asks to create, mix, build, or find a playlist/songs for a vibe, return " +
		"{\"mode\":\"playlist\",\"title\":\"Short Title\",\"reply\":\"Brief warm 1-sentence note\",\"tracks\":[\"Song - Artist\"],\"followUps\":[\"2 short follow-up ideas\"]} " +
		"with " + intToStr(count) + " real tracks." + seedNote + " " +
		"If the user is chatting, asking a music question, artist trivia, or greeting you, return " +
		"{\"mode\":\"chat\",\"reply\":\"Concise helpful 1-3 sentence reply\",\"followUps\":[\"2 short next prompts\"]}."
}

func extractOpenAIContent(body []byte) string {
	var envelope struct {
		Choices []struct {
			Message struct {
				Content string `json:"content"`
			} `json:"message"`
		} `json:"choices"`
	}
	if err := json.Unmarshal(body, &envelope); err == nil && len(envelope.Choices) > 0 {
		if txt := strings.TrimSpace(envelope.Choices[0].Message.Content); txt != "" {
			return txt
		}
	}
	return strings.TrimSpace(string(body))
}

func parseAiStructuredReply(raw string) aiChatResponse {
	clean := strings.ReplaceAll(raw, "```json", "")
	clean = strings.ReplaceAll(clean, "```", "")
	clean = strings.TrimSpace(clean)
	start := strings.IndexByte(clean, '{')
	end := strings.LastIndexByte(clean, '}')
	if start >= 0 && end > start {
		var parsed aiChatResponse
		if err := json.Unmarshal([]byte(clean[start:end+1]), &parsed); err == nil {
			if parsed.Mode == "" {
				if len(parsed.Tracks) > 0 {
					parsed.Mode = "playlist"
				} else {
					parsed.Mode = "chat"
				}
			}
			if parsed.Reply == "" && parsed.Mode == "playlist" && parsed.Title != "" {
				parsed.Reply = parsed.Title
			}
			return parsed
		}
	}
	if clean == "" {
		clean = "Tell me an artist, mood, or vibe you want to explore."
	}
	return aiChatResponse{
		Mode:      "chat",
		Reply:     clean,
		FollowUps: []string{"Make a playlist from this", "Suggest similar tracks"},
	}
}

func writeAiJSON(w http.ResponseWriter, status int, payload any) {
	w.Header().Set("Content-Type", "application/json")
	w.WriteHeader(status)
	_ = json.NewEncoder(w).Encode(payload)
}

func intToStr(n int) string {
	if n == 0 {
		return "0"
	}
	var buf [12]byte
	i := len(buf)
	for n > 0 {
		i--
		buf[i] = byte('0' + n%10)
		n /= 10
	}
	return string(buf[i:])
}
