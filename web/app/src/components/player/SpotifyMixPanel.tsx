import { AudioWaveform, Check, Play, RefreshCw, Sparkles } from 'lucide-react';
import { useEffect, useRef } from 'react';
import type { Track } from '@/data/music/types';
import {
  SPOTIFY_MIX_STYLES,
  harmonicMetaFor,
  type MixCurveMode,
  type SpotifyMixStyle,
} from '@/playback/djDsp';

const AI_DJ_VIBES = ['Club Energy', 'Late Night R&B', 'Chill Flow', 'Workout Hype', 'Slowed Dream'];

interface SpotifyAiDjProps {
  vibe: string;
  cueText: string;
  autoBeatmatch: boolean;
  promptText: string;
  onPromptChange: (val: string) => void;
  loading: boolean;
  onTrigger: (vibe: string) => void;
  onToggleBeatmatch: () => void;
}

export function SpotifyAiDjCard({
  vibe,
  cueText,
  autoBeatmatch,
  promptText,
  onPromptChange,
  loading,
  onTrigger,
  onToggleBeatmatch,
}: SpotifyAiDjProps) {
  return (
    <div className="rounded-2xl bg-gradient-to-br from-[#13222e] via-[#151828] to-white/5 border border-sky-400/30 p-3.5 space-y-2.5">
      <div className="flex items-center gap-3">
        <button
          type="button"
          onClick={() => onTrigger('Surprise Mix')}
          disabled={loading}
          aria-label="Switch AI DJ Vibe"
          className="relative size-14 shrink-0 rounded-full grid place-items-center bg-[#0b111c] shadow-lg group"
        >
          <span
            className="absolute inset-0 rounded-full p-[3px] animate-[spin_4s_linear_infinite]"
            style={{
              background: 'conic-gradient(from 0deg, #1DB954, #38BDF8, #818CF8, #10B981, #1DB954)',
            }}
          >
            <span className="block size-full rounded-full bg-[#0b111c]" />
          </span>
          <span className="relative z-10 text-white">
            {loading ? <RefreshCw size={18} className="animate-spin text-sky-400" /> : <AudioWaveform size={20} />}
          </span>
        </button>

        <div className="min-w-0 flex-1 space-y-0.5">
          <div className="flex items-center gap-1.5">
            <span className="text-xs font-extrabold tracking-wide text-white">AI DJ X</span>
            <span className="rounded-md bg-[#1DB954]/20 px-1.5 py-0.5 text-[9px] font-extrabold uppercase text-[#1DB954]">
              {vibe}
            </span>
          </div>
          <p className="text-[11px] text-white/75 line-clamp-2">{cueText}</p>
        </div>

        <button
          type="button"
          onClick={onToggleBeatmatch}
          className={`shrink-0 rounded-xl border px-2.5 py-1.5 text-[10px] font-extrabold ${
            autoBeatmatch
              ? 'border-[#1DB954] bg-[#1DB954]/20 text-[#1DB954]'
              : 'border-white/15 bg-white/8 text-white/70'
          }`}
        >
          {autoBeatmatch ? 'SYNC' : 'FREE'}
        </button>
      </div>

      <div className="flex gap-1.5 overflow-x-auto pb-0.5">
        {AI_DJ_VIBES.map((v) => {
          const active = vibe.toLowerCase() === v.toLowerCase();
          return (
            <button
              key={v}
              type="button"
              onClick={() => onTrigger(v)}
              className={`shrink-0 rounded-xl px-2.5 py-1 text-[11px] font-bold ${
                active ? 'bg-emerald-400 text-black' : 'bg-white/10 hover:bg-white/15 text-white/85'
              }`}
            >
              {v}
            </button>
          );
        })}
      </div>

      <form
        onSubmit={(e) => {
          e.preventDefault();
          onTrigger(promptText.trim() || 'Surprise Mix');
        }}
        className="flex items-center gap-2 rounded-xl bg-white/8 px-2.5 py-1.5"
      >
        <Sparkles size={14} className="shrink-0 text-sky-400" />
        <input
          value={promptText}
          onChange={(e) => onPromptChange(e.target.value)}
          placeholder="Ask AI DJ for a vibe (e.g. midnight drive, afrobeats)…"
          className="min-w-0 flex-1 bg-transparent text-xs text-white outline-none placeholder:text-white/45"
        />
        <button
          type="submit"
          disabled={loading}
          className="rounded-lg bg-[#1DB954] px-2.5 py-1 text-[11px] font-extrabold text-black hover:bg-[#1ed760]"
        >
          Cue
        </button>
      </form>
    </div>
  );
}

interface TimelineProps {
  deckATrack: { videoId?: string; title?: string } | null;
  deckBTrack: Track | null;
  deckASpeed: number;
  deckBSpeed: number;
  crossfader: number;
  mixCustomMode: boolean;
  mixStyle: SpotifyMixStyle;
  mixCurveMode: MixCurveMode;
  mixOverlapSec: number;
  onSetCustomMode: (custom: boolean) => void;
  onSetStyle: (style: SpotifyMixStyle) => void;
  onSetCurveMode: (mode: MixCurveMode) => void;
  onCycleOverlap: () => void;
  onSyncBpm: () => void;
  onCrossfaderDrag: (val: number) => void;
  onTriggerTransition: () => void;
}

function sampleBars(seed: string, count: number): number[] {
  let h = 2166136261;
  for (let i = 0; i < seed.length; i++) {
    h ^= seed.charCodeAt(i);
    h = Math.imul(h, 16777619) >>> 0;
  }
  const out: number[] = [];
  for (let i = 0; i < count; i++) {
    h = (Math.imul(h, 1664525) + 1013904223) >>> 0;
    const rnd = (h % 1000) / 1000;
    const groove = 0.55 + 0.35 * Math.abs(Math.sin(i * 0.38));
    out.push(Math.max(0.18, Math.min(1, 0.22 + rnd * 0.55 * groove)));
  }
  return out;
}

function spotifyCurveSample(t: number, style: SpotifyMixStyle, mode: MixCurveMode): [number, number] {
  const smooth = t * t * (3 - 2 * t);
  if (mode === 'volume') {
    if (style === 'fade') return [1 - t, t];
    if (style === 'rise') return [1 - Math.pow(t, 1.6), Math.pow(t, 0.75)];
    if (style === 'bass_swap') return [t < 0.5 ? 1 : 1 - (t - 0.5) * 2, t < 0.45 ? t * 1.4 : 1];
    if (style === 'filter_sweep') return [1 - smooth * 0.9, 0.1 + smooth * 0.9];
    return [Math.cos((smooth * Math.PI) / 2), Math.sin((smooth * Math.PI) / 2)];
  }
  if (mode === 'eq') {
    if (style === 'bass_swap') return [t < 0.48 ? 0.92 : 0.12, t < 0.52 ? 0.14 : 0.94];
    if (style === 'rise') return [1 - smooth * 0.85, smooth];
    return [1 - smooth * 0.7, smooth];
  }
  if (style === 'filter_sweep') {
    return [0.5 - 0.45 * Math.sin(t * Math.PI), 0.5 + 0.45 * Math.sin(t * Math.PI)];
  }
  if (style === 'rise') return [0.5 + 0.4 * t, 0.25 + 0.65 * t];
  return [0.6 - 0.35 * t, 0.3 + 0.5 * t];
}

export function SpotifyMixTimelinePanel({
  deckATrack,
  deckBTrack,
  deckASpeed,
  deckBSpeed,
  crossfader,
  mixCustomMode,
  mixStyle,
  mixCurveMode,
  mixOverlapSec,
  onSetCustomMode,
  onSetStyle,
  onSetCurveMode,
  onCycleOverlap,
  onSyncBpm,
  onCrossfaderDrag,
  onTriggerTransition,
}: TimelineProps) {
  const canvasRef = useRef<HTMLCanvasElement | null>(null);
  const metaA = harmonicMetaFor(deckATrack);
  const metaB = harmonicMetaFor(deckBTrack);
  const effBpmA = Math.round(metaA.bpm * deckASpeed);
  const effBpmB = Math.round(metaB.bpm * deckBSpeed);
  const harmonicClose = Math.abs(effBpmA - effBpmB) <= 4 || metaA.camelot === metaB.camelot;

  useEffect(() => {
    const canvas = canvasRef.current;
    if (!canvas) return;
    const dpr = Math.min(2, window.devicePixelRatio || 1);
    const w = canvas.clientWidth || 440;
    const h = canvas.clientHeight || 88;
    canvas.width = Math.round(w * dpr);
    canvas.height = Math.round(h * dpr);
    const ctx = canvas.getContext('2d');
    if (!ctx) return;
    ctx.scale(dpr, dpr);
    ctx.clearRect(0, 0, w, h);

    const halfH = h * 0.46;
    const count = 48;
    const slot = w / count;
    const barW = Math.max(2, slot * 0.55);
    const barsA = sampleBars(deckATrack?.videoId ?? 'deckA', count);
    const barsB = sampleBars(deckBTrack?.videoId ?? 'emptyB', count);

    // Beat grid
    ctx.strokeStyle = 'rgba(255,255,255,0.08)';
    ctx.lineWidth = 1;
    for (let b = 1; b < 8; b++) {
      const gx = (w * b) / 8;
      ctx.beginPath();
      ctx.moveTo(gx, 0);
      ctx.lineTo(gx, h);
      ctx.stroke();
    }

    // Overlap zone
    const zoneLeft = w * 0.2;
    const zoneW = w * 0.6;
    ctx.fillStyle = 'rgba(29, 185, 84, 0.08)';
    ctx.fillRect(zoneLeft, 0, zoneW, h);

    // Deck A & B waveforms
    barsA.forEach((v, i) => {
      const amp = v * halfH * 0.9;
      ctx.fillStyle = i / count <= crossfader ? 'rgba(208,188,255,0.9)' : 'rgba(208,188,255,0.4)';
      ctx.fillRect(i * slot, halfH - amp, barW, amp);
    });
    barsB.forEach((v, i) => {
      const amp = v * halfH * 0.9;
      ctx.fillStyle = deckBTrack ? 'rgba(56,189,248,0.82)' : 'rgba(56,189,248,0.22)';
      ctx.fillRect(i * slot, h - halfH, barW, amp);
    });

    // Spotify automation curve
    const lineA = mixCurveMode === 'volume' ? '#1DB954' : mixCurveMode === 'eq' ? '#F59E0B' : '#F43F5E';
    ctx.lineWidth = 2.2;
    ctx.beginPath();
    for (let s = 0; s <= 28; s++) {
      const t = s / 28;
      const cx = zoneLeft + zoneW * t;
      const [yOut] = spotifyCurveSample(t, mixStyle, mixCurveMode);
      const py = h * (0.85 - 0.7 * yOut);
      if (s === 0) ctx.moveTo(cx, py);
      else ctx.lineTo(cx, py);
    }
    ctx.strokeStyle = lineA;
    ctx.stroke();

    ctx.beginPath();
    for (let s = 0; s <= 28; s++) {
      const t = s / 28;
      const cx = zoneLeft + zoneW * t;
      const [, yIn] = spotifyCurveSample(t, mixStyle, mixCurveMode);
      const py = h * (0.85 - 0.7 * yIn);
      if (s === 0) ctx.moveTo(cx, py);
      else ctx.lineTo(cx, py);
    }
    ctx.strokeStyle = '#38BDF8';
    ctx.stroke();

    // Crossfader handle line
    const hx = Math.max(0, Math.min(1, crossfader)) * w;
    ctx.strokeStyle = 'rgba(255,255,255,0.9)';
    ctx.lineWidth = 2;
    ctx.beginPath();
    ctx.moveTo(hx, 0);
    ctx.lineTo(hx, h);
    ctx.stroke();
    ctx.fillStyle = '#1DB954';
    ctx.beginPath();
    ctx.arc(hx, h / 2, 5, 0, Math.PI * 2);
    ctx.fill();
  }, [deckATrack?.videoId, deckBTrack?.videoId, crossfader, mixStyle, mixCurveMode]);

  const handleCanvasDrag = (e: React.PointerEvent<HTMLCanvasElement>) => {
    const rect = e.currentTarget.getBoundingClientRect();
    const update = (clientX: number) => {
      const frac = Math.max(0, Math.min(1, (clientX - rect.left) / Math.max(1, rect.width)));
      onCrossfaderDrag(frac);
    };
    update(e.clientX);
    const onMove = (ev: PointerEvent) => update(ev.clientX);
    const onUp = () => {
      window.removeEventListener('pointermove', onMove);
      window.removeEventListener('pointerup', onUp);
    };
    window.addEventListener('pointermove', onMove);
    window.addEventListener('pointerup', onUp);
  };

  return (
    <div className="rounded-2xl bg-white/6 border border-white/10 p-3 space-y-2.5">
      <div className="flex items-center justify-between gap-2">
        <div className="flex items-center gap-2">
          <span className="font-extrabold tracking-wide text-white">SPOTIFY MIX CURVE</span>
          <button
            type="button"
            onClick={onCycleOverlap}
            className="rounded-lg bg-white/10 px-2 py-0.5 text-[10px] font-bold text-sky-400"
          >
            {mixOverlapSec}s Overlap
          </button>
        </div>
        <div className="flex rounded-xl bg-white/8 p-0.5 text-[11px] font-bold">
          <button
            type="button"
            onClick={() => onSetCustomMode(false)}
            className={`rounded-lg px-2.5 py-1 ${!mixCustomMode ? 'bg-[#1DB954] text-black' : 'text-white/70'}`}
          >
            Auto
          </button>
          <button
            type="button"
            onClick={() => onSetCustomMode(true)}
            className={`rounded-lg px-2.5 py-1 ${mixCustomMode ? 'bg-[#1DB954] text-black' : 'text-white/70'}`}
          >
            Custom
          </button>
        </div>
      </div>

      {/* BPM & Camelot Match */}
      <div className="flex items-center justify-between text-[11px] font-bold">
        <span className="text-[#d0bcff]">A: {effBpmA} BPM · {metaA.camelot}</span>
        <button
          type="button"
          onClick={onSyncBpm}
          disabled={!deckBTrack}
          className={`inline-flex items-center gap-1 rounded-lg px-2 py-0.5 ${
            harmonicClose ? 'bg-[#1DB954]/20 text-[#1DB954]' : 'bg-white/10 text-sky-400'
          }`}
        >
          {harmonicClose && <Check size={11} />}
          <span>{!deckBTrack ? 'Select Deck B' : harmonicClose ? 'Harmonic Sync' : 'Sync BPM'}</span>
        </button>
        <span className="text-sky-400">{deckBTrack ? `B: ${effBpmB} BPM · ${metaB.camelot}` : 'B: -- BPM'}</span>
      </div>

      {/* Transition style pills */}
      <div className="flex gap-1.5 overflow-x-auto pb-0.5">
        {SPOTIFY_MIX_STYLES.map((st) => (
          <button
            key={st.id}
            type="button"
            onClick={() => onSetStyle(st.id)}
            className={`shrink-0 rounded-lg px-2.5 py-1 font-bold ${
              mixStyle === st.id ? 'bg-[#1DB954] text-black' : 'bg-white/10 text-white/80'
            }`}
          >
            {st.label}
          </button>
        ))}
      </div>

      {/* Dual Waveform + Automation Canvas */}
      <canvas
        ref={canvasRef}
        onPointerDown={handleCanvasDrag}
        className="w-full h-[88px] rounded-xl bg-[#0a0c12] border border-white/10 touch-none cursor-ew-resize"
      />

      <div className="flex items-center justify-between gap-2">
        <div className="flex gap-1.5">
          {(['volume', 'eq', 'filter'] as const).map((m) => (
            <button
              key={m}
              type="button"
              onClick={() => onSetCurveMode(m)}
              className={`rounded-lg px-2.5 py-1 text-[11px] font-bold uppercase ${
                mixCurveMode === m ? 'bg-sky-400/25 text-sky-400' : 'bg-white/8 text-white/65'
              }`}
            >
              {m}
            </button>
          ))}
        </div>
        <button
          type="button"
          onClick={onTriggerTransition}
          className="inline-flex items-center gap-1 rounded-xl bg-[#1DB954] hover:bg-[#1ed760] text-black px-3 py-1.5 font-extrabold"
        >
          <Play size={13} />
          <span>{mixCustomMode ? `Run ${SPOTIFY_MIX_STYLES.find((x) => x.id === mixStyle)?.label ?? 'Mix'}` : 'Auto-Mix'}</span>
        </button>
      </div>
    </div>
  );
}
