import { Pause, Play, SkipBack, SkipForward, X } from 'lucide-react';
import { useEffect, useState } from 'react';
import { getAudio, usePlayer } from '@/state/player';
import { useUi } from '@/state/ui';

function formatClock(): string {
  return new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit', hour12: false });
}

function formatSec(sec: number): string {
  if (!Number.isFinite(sec) || sec <= 0) return '0:00';
  const m = Math.floor(sec / 60);
  const s = Math.floor(sec % 60);
  return `${m}:${s.toString().padStart(2, '0')}`;
}

export function StandByDisplayMode() {
  const open = useUi((s) => s.displayModeOpen);
  const setOpen = useUi((s) => s.setDisplayModeOpen);
  const nowPlaying = usePlayer((s) => s.nowPlaying);
  const status = usePlayer((s) => s.status);
  const { togglePlay, next, previous } = usePlayer.getState();

  const [clock, setClock] = useState(formatClock);
  const [posSec, setPosSec] = useState(0);
  const [durSec, setDurSec] = useState(0);

  useEffect(() => {
    if (!open) return;
    const tick = () => {
      setClock(formatClock());
      const a = getAudio();
      if (a) {
        setPosSec(a.currentTime || 0);
        setDurSec(Number.isFinite(a.duration) ? a.duration : nowPlaying?.durationSec || 0);
      }
    };
    tick();
    const id = setInterval(tick, 500);
    return () => clearInterval(id);
  }, [open, nowPlaying?.durationSec]);

  if (!open || !nowPlaying) return null;

  const playing = status === 'playing' || status === 'buffering';
  const progress = durSec > 0 ? Math.min(100, Math.max(0, (posSec / durSec) * 100)) : 0;

  return (
    <div
      className="fixed inset-0 z-[2000] flex flex-col justify-between bg-[#08090d] text-white p-6 sm:p-10 select-none overflow-hidden"
      role="dialog"
      aria-modal="true"
      aria-label="StandBy Display Mode"
    >
      {nowPlaying.artworkUrl && (
        <img
          src={nowPlaying.artworkUrl}
          alt=""
          aria-hidden="true"
          className="pointer-events-none absolute inset-0 size-full object-cover opacity-28 blur-3xl scale-125"
        />
      )}
      <div className="pointer-events-none absolute inset-0 bg-gradient-to-b from-black/50 via-black/35 to-black/75" />

      {/* Top row: live clock + close */}
      <div className="relative z-10 flex items-center justify-between pt-[env(safe-area-inset-top)]">
        <div className="flex items-center gap-2.5 rounded-full bg-white/10 px-4 py-1.5 backdrop-blur-md">
          <span className="size-2 rounded-full bg-[#d0bcff] animate-pulse" />
          <span className="text-lg font-extrabold tracking-tight tabular-nums">{clock}</span>
        </div>
        <button
          type="button"
          onClick={() => setOpen(false)}
          aria-label="Exit Display Mode"
          className="grid size-10 place-items-center rounded-full bg-white/12 hover:bg-white/20 active:scale-90 transition-all"
        >
          <X size={20} />
        </button>
      </div>

      {/* Main StandBy Clock + Rotating Vinyl Artwork + Track Info */}
      <div className="relative z-10 flex flex-col md:flex-row items-center justify-center gap-8 md:gap-14 my-auto">
        <div className="relative flex items-center justify-center">
          <div
            className={`size-48 sm:size-64 md:size-72 rounded-[36px] overflow-hidden shadow-2xl border border-white/15 transition-transform duration-500 ${
              playing ? 'scale-100' : 'scale-92 opacity-85'
            }`}
          >
            {nowPlaying.artworkUrl && (
              <img src={nowPlaying.artworkUrl} alt={nowPlaying.title} className="size-full object-cover" />
            )}
          </div>
        </div>

        <div className="flex max-w-md flex-col items-center md:items-start text-center md:text-left gap-3">
          <p className="text-5xl sm:text-6xl font-black tracking-tighter tabular-nums text-white/95">{clock}</p>
          <div className="space-y-1">
            <h2 className="text-2xl sm:text-3xl font-extrabold tracking-tight line-clamp-2">{nowPlaying.title}</h2>
            <p className="text-base sm:text-lg text-white/70 font-medium line-clamp-1">{nowPlaying.artist}</p>
          </div>

          <div className="w-full max-w-sm space-y-1.5 pt-2">
            <div className="h-2 w-full overflow-hidden rounded-full bg-white/15">
              <div className="h-full rounded-full bg-[#d0bcff] transition-[width] duration-300" style={{ width: `${progress}%` }} />
            </div>
            <div className="flex justify-between text-xs font-semibold tabular-nums text-white/60">
              <span>{formatSec(posSec)}</span>
              <span>{formatSec(durSec)}</span>
            </div>
          </div>

          <div className="flex items-center gap-4 pt-2">
            <button
              type="button"
              onClick={previous}
              aria-label="Previous"
              className="grid size-12 place-items-center rounded-full bg-white/12 hover:bg-white/20 active:scale-90 transition-all"
            >
              <SkipBack size={22} />
            </button>
            <button
              type="button"
              onClick={togglePlay}
              aria-label={playing ? 'Pause' : 'Play'}
              className="grid h-14 w-20 place-items-center rounded-3xl bg-[#d0bcff] text-[#381e72] hover:bg-[#e8def8] active:scale-90 transition-all shadow-lg"
            >
              {playing ? <Pause size={26} fill="currentColor" strokeWidth={0} /> : <Play size={26} fill="currentColor" strokeWidth={0} />}
            </button>
            <button
              type="button"
              onClick={next}
              aria-label="Next"
              className="grid size-12 place-items-center rounded-full bg-white/12 hover:bg-white/20 active:scale-90 transition-all"
            >
              <SkipForward size={22} />
            </button>
          </div>
        </div>
      </div>

      <p className="relative z-10 text-center text-xs font-medium text-white/45 pb-[env(safe-area-inset-bottom)]">
        Hush Display Mode · Tap X to return
      </p>
    </div>
  );
}
