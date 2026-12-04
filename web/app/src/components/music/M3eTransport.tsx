import { Pause, Play, Volume2, VolumeX, Volume1, ListMusic, SlidersHorizontal, Repeat } from 'lucide-react';
import {
  BackwardIcon,
  ForwardIcon,
  RepeatIcon,
  RepeatOneIcon,
  ShuffleIcon,
} from '@/components/icons/Transport';
import { Rewind30Icon, Forward30Icon } from '@/components/icons/M3ePlayerIcons';
import { getAudio, usePlayer } from '@/state/player';
import { useUi } from '@/state/ui';

export function M3eTransport({
  onToggleQueue,
  onOpenOptions,
}: {
  onToggleQueue?: () => void;
  onOpenOptions?: () => void;
}) {
  const hasTrack = usePlayer((s) => s.nowPlaying !== null);
  const videoId = usePlayer((s) => s.nowPlaying?.videoId ?? null);
  const playing = usePlayer((s) => s.status === 'playing' || s.status === 'buffering');
  const hasNext = usePlayer((s) => s.index + 1 < s.queue.length || s.repeat !== 'off' || (s.autoplay && s.index >= 0));
  const shuffle = usePlayer((s) => s.shuffle);
  const repeat = usePlayer((s) => s.repeat);
  const volume = usePlayer((s) => s.volume);
  const muted = usePlayer((s) => s.muted);
  const abTrackId = usePlayer((s) => s.abLoopTrackId);
  const abStart = usePlayer((s) => s.abLoopStartSec);
  const abEnd = usePlayer((s) => s.abLoopEndSec);

  const {
    togglePlay,
    next,
    previous,
    toggleShuffle,
    cycleRepeat,
    seek,
    setVolume,
    toggleMute,
    toggleAbLoopPoint,
  } = usePlayer.getState();
  const toggleSidePanel = useUi((s) => s.toggleSidePanel);
  const setPlayerOptionsOpen = useUi((s) => s.setPlayerOptionsOpen);

  const abActive = abTrackId === videoId && (abStart != null || abEnd != null);
  const abComplete = abActive && abStart != null && abEnd != null;

  const handleRewind30 = () => {
    const audio = getAudio();
    if (!audio) return;
    seek(Math.max(0, audio.currentTime - 30));
  };

  const handleForward30 = () => {
    const audio = getAudio();
    if (!audio) return;
    seek(Math.min(audio.duration || 0, audio.currentTime + 30));
  };

  const adjustVolume = (delta: number) => {
    const nextVol = Math.max(0, Math.min(1, volume + delta));
    setVolume(nextVol);
  };

  return (
    <div className="w-full max-w-[460px] mx-auto flex flex-col gap-4 pt-2 pb-2 select-none">
      {/* Main Playback Row: Previous, Rewind 30s, Morphing Squircle Play/Pause, Forward 30s, Next */}
      <div className="flex items-center justify-center gap-2.5 sm:gap-3.5">
        <button
          type="button"
          disabled={!hasTrack}
          aria-label="Previous"
          onClick={previous}
          className="size-11 rounded-full bg-white/10 hover:bg-white/16 active:scale-90 flex items-center justify-center text-primary disabled:opacity-40 transition-all"
        >
          <BackwardIcon size={24} />
        </button>

        <button
          type="button"
          disabled={!hasTrack}
          aria-label="Rewind 30 seconds"
          onClick={handleRewind30}
          className="size-14 sm:size-15 rounded-[22px] bg-white/10 hover:bg-white/15 active:scale-90 flex items-center justify-center text-primary disabled:opacity-40 shadow-sm transition-all"
        >
          <Rewind30Icon size={24} />
        </button>

        <button
          type="button"
          disabled={!hasTrack}
          aria-label={playing ? 'Pause' : 'Play'}
          onClick={togglePlay}
          className="h-16 sm:h-17 w-22 sm:w-26 rounded-[26px] bg-[#d0bcff] hover:bg-[#e8def8] active:scale-90 flex items-center justify-center text-[#381e72] shadow-md transition-all disabled:opacity-50"
        >
          {playing ? (
            <Pause size={32} fill="currentColor" strokeWidth={0} />
          ) : (
            <Play size={32} fill="currentColor" strokeWidth={0} className="ml-1" />
          )}
        </button>

        <button
          type="button"
          disabled={!hasTrack}
          aria-label="Forward 30 seconds"
          onClick={handleForward30}
          className="size-14 sm:size-15 rounded-[22px] bg-white/10 hover:bg-white/15 active:scale-90 flex items-center justify-center text-primary disabled:opacity-40 shadow-sm transition-all"
        >
          <Forward30Icon size={24} />
        </button>

        <button
          type="button"
          disabled={!hasTrack || !hasNext}
          aria-label="Next"
          onClick={next}
          className="size-11 rounded-full bg-white/10 hover:bg-white/16 active:scale-90 flex items-center justify-center text-primary disabled:opacity-40 transition-all"
        >
          <ForwardIcon size={24} />
        </button>
      </div>

      {/* Volume Row: Pill Capsules */}
      <div className="flex items-center justify-center gap-2">
        <button
          type="button"
          onClick={toggleMute}
          aria-label={muted ? 'Unmute' : 'Mute'}
          className={`size-10 rounded-full flex items-center justify-center transition-all ${
            muted ? 'bg-red-500/20 text-red-400 border border-red-500/30' : 'bg-white/10 hover:bg-white/15 text-primary'
          }`}
        >
          {muted || volume === 0 ? <VolumeX size={16} /> : <Volume2 size={16} />}
        </button>

        <button
          type="button"
          onClick={() => adjustVolume(-0.1)}
          aria-label="Volume down"
          className="flex-1 max-w-[125px] h-10 px-3 rounded-full bg-white/10 hover:bg-white/15 active:scale-95 flex items-center justify-center gap-1.5 text-primary transition-all text-xs font-semibold"
        >
          <Volume1 size={16} />
          <span>Lower</span>
        </button>

        <button
          type="button"
          onClick={() => adjustVolume(0.1)}
          aria-label="Volume up"
          className="flex-1 max-w-[125px] h-10 px-3 rounded-full bg-white/10 hover:bg-white/15 active:scale-95 flex items-center justify-center gap-1.5 text-primary transition-all text-xs font-semibold"
        >
          <Volume2 size={16} />
          <span>Higher</span>
        </button>
      </div>

      {/* Main Bottom Utility Dock (Repeat Loop, A-B Loop, Shuffle, Queue, Options — no Like button) */}
      <div className="grid grid-cols-5 gap-2 pt-0.5 text-xs font-bold">
        <button
          type="button"
          aria-label={repeat === 'one' ? 'Repeat one' : repeat === 'all' ? 'Repeat all' : 'Repeat off'}
          aria-pressed={repeat !== 'off'}
          onClick={cycleRepeat}
          className={`h-11 rounded-2xl flex items-center justify-center gap-1 transition-all active:scale-90 ${
            repeat !== 'off' ? 'bg-[#d0bcff] text-[#381e72]' : 'bg-white/10 hover:bg-white/15 text-primary'
          }`}
        >
          {repeat === 'one' ? <RepeatOneIcon size={20} /> : repeat === 'all' ? <RepeatIcon size={20} /> : <Repeat size={18} />}
        </button>

        <button
          type="button"
          aria-label="A-B Section Loop"
          aria-pressed={abActive}
          onClick={toggleAbLoopPoint}
          className={`h-11 rounded-2xl flex items-center justify-center transition-all active:scale-90 ${
            abComplete
              ? 'bg-[#d0bcff] text-[#381e72]'
              : abActive
                ? 'bg-[#d0bcff]/30 text-white border border-[#d0bcff]'
                : 'bg-white/10 hover:bg-white/15 text-primary'
          }`}
        >
          <span>{abComplete ? 'A-B' : abActive ? 'A->' : 'A-B'}</span>
        </button>

        <button
          type="button"
          aria-label="Shuffle"
          aria-pressed={shuffle}
          onClick={toggleShuffle}
          className={`h-11 rounded-2xl flex items-center justify-center transition-all active:scale-90 ${
            shuffle ? 'bg-[#d0bcff] text-[#381e72]' : 'bg-white/10 hover:bg-white/15 text-primary'
          }`}
        >
          <ShuffleIcon size={20} />
        </button>

        <button
          type="button"
          onClick={onToggleQueue ?? (() => toggleSidePanel('up-next'))}
          aria-label="Queue"
          className="h-11 rounded-2xl flex items-center justify-center gap-1 bg-white/10 hover:bg-white/15 text-primary transition-all active:scale-90 cursor-pointer"
        >
          <ListMusic size={18} />
        </button>

        <button
          type="button"
          onClick={onOpenOptions ?? (() => setPlayerOptionsOpen(true))}
          aria-label="Player Options"
          className="h-11 rounded-2xl flex items-center justify-center bg-white/10 hover:bg-white/15 text-primary transition-all active:scale-90 cursor-pointer"
        >
          <SlidersHorizontal size={18} />
        </button>
      </div>
    </div>
  );
}
