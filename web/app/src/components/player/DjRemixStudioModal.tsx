import {
  Disc,
  Download,
  Lock,
  Pause,
  Play,
  RefreshCw,
  Rewind,
  Search,
  X,
} from 'lucide-react';
import { useEffect, useRef, useState } from 'react';
import { searchSongs } from '@/data/music/api';
import type { Track } from '@/data/music/types';
import { DJ_PRESETS, exportRemixWav, useDjStudio } from '@/playback/djDsp';
import { SpotifyAiDjCard, SpotifyMixTimelinePanel } from './SpotifyMixPanel';
import { usePlayer } from '@/state/player';
import { useUi } from '@/state/ui';

function formatSec(sec: number | null | undefined): string {
  if (sec == null || !Number.isFinite(sec) || sec < 0) return '0:00';
  const m = Math.floor(sec / 60);
  const s = Math.floor(sec % 60);
  return `${m}:${s.toString().padStart(2, '0')}`;
}

export function DjRemixStudioModal() {
  const open = useUi((s) => s.remixStudioOpen);
  const setOpen = useUi((s) => s.setRemixStudioOpen);

  const nowPlaying = usePlayer((s) => s.nowPlaying);
  const status = usePlayer((s) => s.status);
  const abStart = usePlayer((s) => s.abLoopStartSec);
  const abEnd = usePlayer((s) => s.abLoopEndSec);
  const setBeatLoopSec = usePlayer((s) => s.setBeatLoopSec);

  const dj = useDjStudio();

  const [booting, setBooting] = useState(true);
  const [tab, setTab] = useState<'single' | 'mix'>('single');
  const [angleA, setAngleA] = useState(0);
  const [angleB, setAngleB] = useState(0);
  const [query, setQuery] = useState('');
  const [results, setResults] = useState<Track[]>([]);
  const [searching, setSearching] = useState(false);
  const [aiDjPrompt, setAiDjPrompt] = useState('');
  const [aiDjLoading, setAiDjLoading] = useState(false);
  const [exportStatus, setExportStatus] = useState<string | null>(null);
  const [exporting, setExporting] = useState(false);

  const rafRef = useRef<number | null>(null);
  const transitionRafRef = useRef<number | null>(null);

  const runSpotifyTransition = (startVal = dj.crossfader) => {
    if (transitionRafRef.current != null) cancelAnimationFrame(transitionRafRef.current);
    const target = startVal < 0.5 ? 1 : 0;
    const durationMs = Math.max(2500, dj.mixOverlapSec * 1000);
    const baseFilter = dj.filter;
    const t0 = performance.now();
    const step = (now: number) => {
      const k = Math.min(1, (now - t0) / durationMs);
      const smooth = k * k * (3 - 2 * k);
      dj.setCrossfader(startVal + (target - startVal) * smooth);
      if (dj.mixStyle === 'rise') dj.setFilter(0.55 * Math.sin(k * Math.PI));
      else if (dj.mixStyle === 'filter_sweep') dj.setFilter(-0.52 * Math.sin(k * Math.PI));
      else if (dj.mixStyle === 'bass_swap') dj.setFilter(k >= 0.35 && k <= 0.65 ? 0.28 : 0);
      if (k < 1) {
        transitionRafRef.current = requestAnimationFrame(step);
      } else {
        dj.setFilter(baseFilter);
        transitionRafRef.current = null;
      }
    };
    transitionRafRef.current = requestAnimationFrame(step);
  };

  const triggerAiDj = async (requestedVibe: string) => {
    if (aiDjLoading || !nowPlaying) return;
    setAiDjLoading(true);
    const nextVibe =
      requestedVibe === 'Surprise Mix'
        ? (['Club Energy', 'Late Night R&B', 'Chill Flow', 'Slowed Dream'].find((v) => v !== dj.aiDjVibe) ?? 'Club Energy')
        : requestedVibe;
    dj.updateAiDjBanner(nextVibe, `Scanning harmonic matches for "${nextVibe}"…`);
    try {
      const list = await searchSongs(nextVibe);
      const pick = list.find((t) => t.videoId !== nowPlaying.videoId && t.videoId !== dj.secondTrack?.videoId);
      if (pick) {
        await dj.loadSecondTrack(pick);
        if (dj.autoBeatmatch) dj.syncDeckBBpmToDeckA(nowPlaying);
        const lower = nextVibe.toLowerCase();
        const nextStyle =
          lower.includes('club') || lower.includes('workout')
            ? 'bass_swap'
            : lower.includes('slow') || lower.includes('chill')
              ? 'filter_sweep'
              : 'blend';
        dj.setMixStyle(nextStyle);
        setTab('mix');
        dj.updateAiDjBanner(nextVibe, `Mixing in "${pick.title}" cleanly…`);
        dj.setCrossfader(0.15);
        runSpotifyTransition(0.15);
      } else {
        dj.updateAiDjBanner(nextVibe, `Vibe set to "${nextVibe}" — pick Deck B below`);
      }
    } catch {
      dj.updateAiDjBanner(nextVibe, `Vibe set to "${nextVibe}" — pick Deck B below`);
    } finally {
      setAiDjLoading(false);
    }
  };

  useEffect(() => {
    if (!open) return;
    setBooting(true);
    void dj.initAudio();
    const timer = setTimeout(() => setBooting(false), 1250);
    return () => {
      clearTimeout(timer);
      if (transitionRafRef.current != null) {
        cancelAnimationFrame(transitionRafRef.current);
        transitionRafRef.current = null;
      }
    };
  }, [open]);

  // Frame-paced vinyl rotation synced cleanly to speed and reverse direction.
  useEffect(() => {
    if (!open || booting) return;
    let last = performance.now();
    const frame = (now: number) => {
      const dt = Math.min(0.1, (now - last) / 1000);
      last = now;
      const isPlayingA = status === 'playing' || status === 'buffering';
      if (isPlayingA) {
        const dir = dj.reverse ? -1 : 1;
        setAngleA((a) => (a + dt * 115 * dj.speed * dj.scratchRate * dir + 360) % 360);
      }
      if (dj.secondPlaying) {
        setAngleB((b) => (b + dt * 115 * dj.deckBSpeed + 360) % 360);
      }
      rafRef.current = requestAnimationFrame(frame);
    };
    rafRef.current = requestAnimationFrame(frame);
    return () => {
      if (rafRef.current != null) cancelAnimationFrame(rafRef.current);
    };
  }, [open, booting, status, dj.reverse, dj.speed, dj.scratchRate, dj.secondPlaying, dj.deckBSpeed]);

  useEffect(() => {
    const clean = query.trim();
    if (clean.length < 2) {
      setResults([]);
      return;
    }
    setSearching(true);
    const id = setTimeout(() => {
      void searchSongs(clean)
        .then((list) => setResults(list.filter((t) => t.videoId !== nowPlaying?.videoId).slice(0, 8)))
        .catch(() => setResults([]))
        .finally(() => setSearching(false));
    }, 320);
    return () => clearTimeout(id);
  }, [query, nowPlaying?.videoId]);

  if (!open || !nowPlaying) return null;

  const activeLoopLen = abStart != null && abEnd != null ? abEnd - abStart : null;

  const handlePlatterDrag = (e: React.PointerEvent) => {
    let lastX = e.clientX;
    let draggedBack = false;
    const onMove = (ev: PointerEvent) => {
      const dx = ev.clientX - lastX;
      lastX = ev.clientX;
      setAngleA((a) => (a + dx * 1.4 + 360) % 360);
      if (dx < -2) {
        draggedBack = true;
        dj.setReverse(true, 1.5);
      } else if (dx > 2) {
        dj.setReverse(false);
        dj.setScratchRate(1.38);
      }
    };
    const onUp = () => {
      dj.setScratchRate(1);
      if (draggedBack && !useDjStudio.getState().reverse) dj.setReverse(false);
      window.removeEventListener('pointermove', onMove);
      window.removeEventListener('pointerup', onUp);
    };
    window.addEventListener('pointermove', onMove);
    window.addEventListener('pointerup', onUp);
  };

  return (
    <div
      className="fixed inset-0 z-[2100] flex items-end sm:items-center justify-center bg-black/65 backdrop-blur-sm"
      onClick={() => setOpen(false)}
      role="dialog"
      aria-modal="true"
      aria-label="Hush DJ Automix Studio"
    >
      <div
        onClick={(e) => e.stopPropagation()}
        className="w-full max-w-[540px] max-h-[90dvh] flex flex-col rounded-t-[28px] sm:rounded-[28px] bg-[#12131c] border border-white/12 text-white shadow-2xl overflow-hidden animate-enter pb-[env(safe-area-inset-bottom)]"
      >
        <div className="flex items-center justify-between px-4 py-3 border-b border-white/10">
          <div>
            <div className="flex items-center gap-2">
              <span className="text-base font-extrabold">DJ Automix Console</span>
              <span
                className={`rounded px-1.5 py-0.5 text-[10px] font-bold ${
                  dj.reverse ? 'bg-rose-500/25 text-rose-400' : 'bg-[#d0bcff]/25 text-[#d0bcff]'
                }`}
              >
                {dj.reverse ? 'REV ON' : dj.secondTrack ? '2-DECK' : 'LIVE DSP'}
              </span>
            </div>
            <p className="text-xs text-white/60 truncate max-w-[260px]">{nowPlaying.title}</p>
          </div>
          <div className="flex items-center gap-2">
            <button
              type="button"
              onClick={() => dj.resetAll()}
              className="inline-flex items-center gap-1 rounded-xl bg-white/10 hover:bg-white/18 px-2.5 py-1.5 text-xs font-bold"
            >
              <RefreshCw size={13} />
              Reset
            </button>
            <button
              type="button"
              onClick={() => setOpen(false)}
              aria-label="Close"
              className="grid size-8 place-items-center rounded-full bg-white/12 hover:bg-white/20"
            >
              <X size={17} />
            </button>
          </div>
        </div>

        {booting ? (
          <div className="flex flex-col items-center justify-center py-16 px-6 gap-4 text-center">
            <div className="relative size-32 rounded-full bg-[#1e202c] border-2 border-[#d0bcff]/60 grid place-items-center shadow-xl">
              <Disc size={56} className="text-[#d0bcff] animate-spin" />
              {nowPlaying.artworkUrl && (
                <img
                  src={nowPlaying.artworkUrl}
                  alt=""
                  className="absolute size-14 rounded-full object-cover animate-spin border-2 border-[#d0bcff]"
                />
              )}
            </div>
            <p className="text-xs font-extrabold tracking-[0.18em] text-white">SPINNING UP REMIX DECKS</p>
            <p className="text-xs text-white/55">Calibrating Web Audio Vinyl Platter &amp; Reverse Buffer…</p>
          </div>
        ) : (
          <div className="flex-1 overflow-y-auto p-4 space-y-3.5 text-xs">
            <SpotifyAiDjCard
              vibe={dj.aiDjVibe}
              cueText={dj.aiDjCueText}
              autoBeatmatch={dj.autoBeatmatch}
              promptText={aiDjPrompt}
              onPromptChange={setAiDjPrompt}
              loading={aiDjLoading}
              onTrigger={(v) => void triggerAiDj(v)}
              onToggleBeatmatch={() => {
                const next = !dj.autoBeatmatch;
                dj.setAutoBeatmatch(next);
                if (next) dj.syncDeckBBpmToDeckA(nowPlaying);
              }}
            />

            {/* Mode Switch */}
            <div className="flex gap-1.5 rounded-2xl bg-white/8 p-1">
              <button
                type="button"
                onClick={() => setTab('single')}
                className={`flex-1 rounded-xl py-2 font-bold ${
                  tab === 'single' ? 'bg-[#d0bcff] text-[#381e72]' : 'text-white/70'
                }`}
              >
                Vinyl Deck &amp; FX
              </button>
              <button
                type="button"
                onClick={() => setTab('mix')}
                className={`flex-1 rounded-xl py-2 font-bold ${
                  tab === 'mix' ? 'bg-[#d0bcff] text-[#381e72]' : 'text-white/70'
                }`}
              >
                Spotify Mix &amp; DJ
              </button>
            </div>

            {/* Turntable Platters */}
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
              <div className="rounded-2xl bg-white/6 border border-white/10 p-3 flex flex-col items-center gap-2">
                <div className="w-full flex justify-between text-[11px] font-bold">
                  <span className="text-[#d0bcff]">DECK A</span>
                  <span className={dj.reverse ? 'text-rose-400' : 'text-white/70'}>
                    {dj.reverse ? 'REV' : `${(dj.speed * dj.scratchRate).toFixed(2)}x`}
                  </span>
                </div>
                <div
                  onPointerDown={handlePlatterDrag}
                  style={{ transform: `rotate(${angleA}deg)` }}
                  className="relative size-28 rounded-full bg-gradient-to-br from-[#2b2d3b] to-[#0c0d12] border-2 border-white/15 grid place-items-center cursor-grab active:cursor-grabbing touch-none shadow-lg"
                >
                  <div className="absolute inset-3 rounded-full border border-white/10" />
                  <div className="absolute inset-6 rounded-full border border-white/10" />
                  {nowPlaying.artworkUrl && (
                    <img
                      src={nowPlaying.artworkUrl}
                      alt=""
                      className="size-11 rounded-full object-cover border-2 border-[#d0bcff]"
                    />
                  )}
                  <span className="absolute size-2.5 rounded-full bg-white" />
                </div>
                <p className="font-semibold truncate max-w-full">{nowPlaying.title}</p>
              </div>

              {tab === 'mix' && (
                <div className="rounded-2xl bg-white/6 border border-white/10 p-3 flex flex-col items-center gap-2">
                  <div className="w-full flex justify-between text-[11px] font-bold">
                    <span className="text-sky-400">DECK B</span>
                    <span className="text-white/70">{dj.deckBSpeed.toFixed(2)}x</span>
                  </div>
                  <button
                    type="button"
                    onClick={() => void dj.toggleSecondPlay()}
                    style={{ transform: `rotate(${angleB}deg)` }}
                    className="relative size-28 rounded-full bg-gradient-to-br from-[#232b38] to-[#0c0d12] border-2 border-white/15 grid place-items-center shadow-lg"
                  >
                    <div className="absolute inset-3 rounded-full border border-white/10" />
                    {dj.secondTrack?.thumbnail ? (
                      <img
                        src={dj.secondTrack.thumbnail}
                        alt=""
                        className="size-11 rounded-full object-cover border-2 border-sky-400"
                      />
                    ) : (
                      <Disc size={28} className="text-white/40" />
                    )}
                    <span className="absolute size-2.5 rounded-full bg-white" />
                  </button>
                  <p className="font-semibold truncate max-w-full">{dj.secondTrack?.title ?? 'Load Deck B below'}</p>
                </div>
              )}
            </div>

            {/* Turntable FX Strip */}
            <div className="grid grid-cols-4 gap-1.5">
              <button
                type="button"
                onClick={() => dj.setReverse(!dj.reverse, 1.0)}
                className={`rounded-xl py-2.5 font-extrabold flex items-center justify-center gap-1 ${
                  dj.reverse ? 'bg-rose-500 text-white' : 'bg-white/10 hover:bg-white/15'
                }`}
              >
                <Rewind size={13} />
                {dj.reverse ? 'REV ON' : 'REVERSE'}
              </button>
              <button
                type="button"
                onClick={() => {
                  const prev = dj.reverse;
                  dj.setReverse(true, 2.2);
                  setTimeout(() => useDjStudio.getState().setReverse(prev, 1.0), 750);
                }}
                className="rounded-xl bg-white/10 hover:bg-white/15 py-2.5 font-extrabold"
              >
                BACKSPIN
              </button>
              <button
                type="button"
                onClick={() => {
                  dj.setScratchRate(0.38);
                  setTimeout(() => useDjStudio.getState().setScratchRate(1.0), 650);
                }}
                className="rounded-xl bg-white/10 hover:bg-white/15 py-2.5 font-extrabold"
              >
                BRAKE
              </button>
              <button
                type="button"
                onClick={() => dj.setPitchLock(!dj.pitchLock)}
                className={`rounded-xl py-2.5 font-extrabold flex items-center justify-center gap-1 ${
                  dj.pitchLock ? 'bg-[#d0bcff] text-[#381e72]' : 'bg-white/10'
                }`}
              >
                <Lock size={12} />
                KEY LOCK
              </button>
            </div>

            {/* Spotify Style Presets */}
            <div className="flex gap-1.5 overflow-x-auto pb-1">
              {DJ_PRESETS.map((p) => (
                <button
                  key={p.id}
                  type="button"
                  onClick={() => dj.applyPreset(p)}
                  className={`shrink-0 rounded-xl px-3 py-1.5 font-bold ${
                    dj.activePresetId === p.id ? 'bg-[#d0bcff] text-[#381e72]' : 'bg-white/10 hover:bg-white/15'
                  }`}
                >
                  {p.name}
                </button>
              ))}
            </div>

            {/* 2-Deck Crossfader & Loader */}
            {tab === 'mix' && (
              <>
                <SpotifyMixTimelinePanel
                  deckATrack={nowPlaying}
                  deckBTrack={dj.secondTrack}
                  deckASpeed={dj.speed}
                  deckBSpeed={dj.deckBSpeed}
                  crossfader={dj.crossfader}
                  mixCustomMode={dj.mixCustomMode}
                  mixStyle={dj.mixStyle}
                  mixCurveMode={dj.mixCurveMode}
                  mixOverlapSec={dj.mixOverlapSec}
                  onSetCustomMode={dj.setMixCustomMode}
                  onSetStyle={dj.setMixStyle}
                  onSetCurveMode={dj.setMixCurveMode}
                  onCycleOverlap={() => {
                    const next = dj.mixOverlapSec < 6 ? 8 : dj.mixOverlapSec < 10 ? 12 : dj.mixOverlapSec < 14 ? 16 : 4;
                    dj.setMixOverlapSec(next);
                  }}
                  onSyncBpm={() => dj.syncDeckBBpmToDeckA(nowPlaying)}
                  onCrossfaderDrag={dj.setCrossfader}
                  onTriggerTransition={() => runSpotifyTransition(dj.crossfader)}
                />
                <div className="rounded-2xl bg-white/6 border border-white/10 p-3 space-y-2.5">
                <div className="flex items-center justify-between">
                  <span className="font-bold text-white/75">DJ CROSSFADER (A &lt;-&gt; B)</span>
                  <button
                    type="button"
                    onClick={() => runSpotifyTransition(dj.crossfader)}
                    className="rounded-lg bg-[#d0bcff]/20 text-[#d0bcff] px-2.5 py-1 font-bold"
                  >
                    Auto-Mix Fade
                  </button>
                </div>
                <input
                  type="range"
                  min={0}
                  max={1}
                  step={0.01}
                  value={dj.crossfader}
                  onChange={(e) => dj.setCrossfader(parseFloat(e.target.value))}
                  className="w-full accent-[#d0bcff]"
                />
                {!dj.secondTrack ? (
                  <div className="space-y-1.5">
                    <div className="flex items-center gap-2 rounded-xl bg-white/10 px-3 py-2">
                      <Search size={14} className="text-white/55" />
                      <input
                        value={query}
                        onChange={(e) => setQuery(e.target.value)}
                        placeholder="Search Deck B track…"
                        className="flex-1 bg-transparent text-white outline-none placeholder:text-white/45"
                      />
                    </div>
                    {searching && <p className="text-white/55">Searching…</p>}
                    {results.slice(0, 4).map((tr) => (
                      <button
                        key={tr.videoId}
                        type="button"
                        onClick={() => void dj.loadSecondTrack(tr)}
                        className="w-full flex items-center justify-between rounded-xl bg-white/8 hover:bg-white/14 p-2 text-left"
                      >
                        <div className="min-w-0 pr-2">
                          <p className="font-semibold truncate">{tr.title}</p>
                          <p className="text-[11px] text-white/55 truncate">{tr.artists[0]?.name ?? ''}</p>
                        </div>
                        <span className="font-bold text-[#d0bcff]">+ Deck B</span>
                      </button>
                    ))}
                  </div>
                ) : (
                  <div className="space-y-2">
                    <div className="flex items-center justify-between">
                      <span className="font-bold truncate">{dj.secondTrack.title}</span>
                      <div className="flex items-center gap-2">
                        <button
                          type="button"
                          onClick={() => void dj.toggleSecondPlay()}
                          className="grid size-8 place-items-center rounded-full bg-sky-400 text-black"
                        >
                          {dj.secondPlaying ? <Pause size={15} /> : <Play size={15} />}
                        </button>
                        <button
                          type="button"
                          onClick={() => void dj.loadSecondTrack(null)}
                          className="grid size-7 place-items-center rounded-full bg-white/12"
                        >
                          <X size={14} />
                        </button>
                      </div>
                    </div>
                    <div className="flex justify-between font-semibold">
                      <span>Deck B Speed</span>
                      <span>{dj.deckBSpeed.toFixed(2)}x</span>
                    </div>
                    <input
                      type="range"
                      min={0.5}
                      max={1.5}
                      step={0.01}
                      value={dj.deckBSpeed}
                      onChange={(e) => dj.setDeckBSpeed(parseFloat(e.target.value))}
                      className="w-full accent-sky-400"
                    />
                  </div>
                )}
              </div>
              </>
            )}

            {/* Filter, Echo & Speed */}
            <div className="rounded-2xl bg-white/6 border border-white/10 p-3 space-y-2.5">
              <div>
                <div className="flex justify-between font-bold mb-1">
                  <span>DJ Filter (LPF &lt;-&gt; HPF)</span>
                  <span className="text-sky-400">
                    {dj.filter < -0.05 ? `LPF ${Math.round(-dj.filter * 100)}%` : dj.filter > 0.05 ? `HPF ${Math.round(dj.filter * 100)}%` : 'Flat'}
                  </span>
                </div>
                <input
                  type="range"
                  min={-1}
                  max={1}
                  step={0.02}
                  value={dj.filter}
                  onChange={(e) => dj.setFilter(parseFloat(e.target.value))}
                  className="w-full accent-sky-400"
                />
              </div>
              <div>
                <div className="flex justify-between font-bold mb-1">
                  <span>Echo / Dub Send</span>
                  <span className="text-purple-400">{Math.round(dj.echoSend * 100)}%</span>
                </div>
                <input
                  type="range"
                  min={0}
                  max={1}
                  step={0.02}
                  value={dj.echoSend}
                  onChange={(e) => dj.setEchoSend(parseFloat(e.target.value))}
                  className="w-full accent-purple-400"
                />
              </div>
              <div>
                <div className="flex justify-between font-bold mb-1">
                  <span>Deck A Tempo / Speed</span>
                  <span className="text-[#d0bcff]">{Math.round(dj.speed * 100)}%</span>
                </div>
                <input
                  type="range"
                  min={0.5}
                  max={1.5}
                  step={0.01}
                  value={dj.speed}
                  onChange={(e) => dj.setSpeed(parseFloat(e.target.value))}
                  className="w-full accent-[#d0bcff]"
                />
              </div>
            </div>

            {/* Hot Cues & Beat Loops */}
            <div className="rounded-2xl bg-white/6 border border-white/10 p-3 space-y-2">
              <p className="text-[10px] font-bold tracking-wider text-white/60">HOT CUES &amp; BEAT LOOPS</p>
              <div className="grid grid-cols-4 gap-1.5">
                {dj.hotCues.map((cue, idx) => (
                  <button
                    key={idx}
                    type="button"
                    onClick={() => dj.setHotCue(idx)}
                    className={`rounded-xl py-2 font-bold ${
                      cue != null ? 'bg-[#d0bcff]/25 border border-[#d0bcff]' : 'bg-white/8'
                    }`}
                  >
                    {cue != null ? formatSec(cue) : `CUE ${idx + 1}`}
                  </button>
                ))}
              </div>
              <div className="grid grid-cols-4 gap-1.5">
                {([
                  ['1/2 BEAT', 1],
                  ['1 BAR', 2],
                  ['2 BARS', 4],
                  ['4 BARS', 8],
                ] as const).map(([lbl, sec]) => {
                  const active = activeLoopLen != null && Math.abs(activeLoopLen - sec) < 0.2;
                  return (
                    <button
                      key={lbl}
                      type="button"
                      onClick={() => setBeatLoopSec(sec)}
                      className={`rounded-xl py-2 font-bold ${active ? 'bg-emerald-500 text-white' : 'bg-white/8'}`}
                    >
                      {lbl}
                    </button>
                  );
                })}
              </div>
            </div>

            {/* Export WAV Remix */}
            <div className="space-y-1.5">
              {exportStatus && (
                <p className="text-center text-[11px] font-semibold text-sky-400">{exportStatus}</p>
              )}
              <button
                type="button"
                disabled={exporting}
                onClick={() => {
                  if (exporting) return;
                  setExporting(true);
                  setExportStatus('Preparing DJ remix WAV…');
                  const stem = dj.secondTrack
                    ? `${nowPlaying.title} x ${dj.secondTrack.title}-dj-remix.wav`
                    : `${nowPlaying.title || 'hush'}-dj-remix.wav`;
                  void exportRemixWav(stem, (msg) => setExportStatus(msg))
                    .then((res) => {
                      if (res.ok) {
                        setExportStatus(
                          res.mode === 'full'
                            ? `Downloaded full remix: ${res.filename}`
                            : `Saved live clip: ${res.filename}`,
                        );
                      } else {
                        setExportStatus(res.error);
                      }
                    })
                    .finally(() => setExporting(false));
                }}
                className="w-full flex items-center justify-center gap-2 rounded-2xl bg-[#d0bcff] text-[#381e72] hover:bg-[#e8def8] disabled:opacity-60 py-3 font-bold"
              >
                <Download size={16} />
                <span>{exporting ? 'Rendering Remix WAV…' : dj.secondTrack ? 'Download 2-Deck Remix (WAV)' : 'Download DJ Remix (WAV)'}</span>
              </button>
            </div>
          </div>
        )}
      </div>
    </div>
  );
}
