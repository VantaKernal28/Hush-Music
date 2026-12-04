import {
  ChevronDown,
  Clock,
  Disc,
  Heart,
  Maximize,
  Minimize,
  Moon,
  Palette,
  Repeat,
  Share2,
  SlidersHorizontal,
  Sparkles,
  X,
} from 'lucide-react';
import { useEffect, useRef, useState, useSyncExternalStore } from 'react';
import { useLocation } from 'react-router';
import {
  BackwardIcon,
  ForwardIcon,
  LyricsActiveIcon,
  LyricsIcon,
  PauseIcon,
  PlayIcon,
  RepeatIcon,
  RepeatOneIcon,
  ShuffleIcon,
  UpNextIcon,
} from '@/components/icons/Transport';
import { ExplicitBadge } from '@/components/music/ExplicitBadge';
import { TrackMenu } from '@/components/music/TrackMenu';
import { albumHref } from '@/components/music/links';
import { MotionArtwork } from '@/components/music/MotionArtwork';
import { VideoSurface } from '@/components/music/VideoSurface';
import { useTrackMotion } from '@/data/apple/motionArt';
import { useLikeStatus, useSetLiked, useSignedIn } from '@/data/music/queries';
import { sizedArtwork } from '@/lib/artwork';
import { useDjStudio } from '@/playback/djDsp';
import { usePlayer } from '@/state/player';
import { useUi } from '@/state/ui';
import { useHasVideo, useVideo } from '@/state/video';
import { Credits, PageLink, pageLink } from './Lcd';
import { LyricsPanel } from './LyricsPanel';
import { MeshBackdrop } from './MeshBackdrop';
import { albumPageFor } from './nowPlayingLinks';
import { UpNext } from './UpNext';
import { MixWindowHighlight, NerdStats } from './NerdStats';
import { useScrubber } from './useScrubber';
import { VideoQuality } from './VideoQuality';
import { fadeForVolume, VolumeControl } from './VolumeControl';
import { M3eWavyScrubber } from '@/components/music/M3eWavyScrubber';
import { M3eTransport } from '@/components/music/M3eTransport';

function useBrowserFullScreen(): boolean {
  return useSyncExternalStore(
    (onChange) => {
      document.addEventListener('fullscreenchange', onChange);
      return () => document.removeEventListener('fullscreenchange', onChange);
    },
    () => document.fullscreenElement !== null,
  );
}

function Scrubber() {
  const { bar, elapsed, remaining, mixLabel, dragging, handlers } = useScrubber();
  return (
    <div className="group/scrub mt-3.5" data-dragging={dragging || undefined}>
      <div className="group/hit flex h-4 cursor-pointer touch-none items-center" {...handlers}>
        <div
          className="relative h-1 flex-1 overflow-hidden rounded-[999px] bg-quaternary transition-[height] duration-120 ease-in group-hover/hit:h-2 group-data-dragging/scrub:h-2"
          aria-hidden="true"
        >
          <MixWindowHighlight />
          <div
            ref={bar}
            className="relative size-full origin-left scale-x-(--progress) bg-secondary transition-[background-color] duration-120 ease-in [--progress:0] group-hover/hit:bg-primary group-data-dragging/scrub:bg-primary"
          />
        </div>
      </div>
      <div className="relative mt-0.5 flex justify-between type-[500_11px/14px] tabular-nums text-tertiary">
        <span ref={elapsed} />
        <span ref={mixLabel} className="pointer-events-none absolute inset-x-0 text-center text-secondary opacity-0" aria-hidden="true">
          Mixing
        </span>
        <span ref={remaining} />
      </div>
    </div>
  );
}

const transportButton =
  'grid place-items-center rounded-full transition-[background-color,scale] duration-100 ease-in enabled:hover:bg-quinary enabled:active:scale-90 disabled:opacity-40';
const toggle = `${transportButton} size-9 text-tertiary aria-pressed:text-primary`;
const skip = `${transportButton} size-12 text-primary`;

function Transport() {
  const hasTrack = usePlayer((s) => s.nowPlaying !== null);
  const videoId = usePlayer((s) => s.nowPlaying?.videoId ?? null);
  const playing = usePlayer((s) => s.status === 'playing' || s.status === 'buffering');
  const hasNext = usePlayer((s) => s.index + 1 < s.queue.length || s.repeat !== 'off' || (s.autoplay && s.index >= 0));
  const shuffle = usePlayer((s) => s.shuffle);
  const repeat = usePlayer((s) => s.repeat);
  const abTrackId = usePlayer((s) => s.abLoopTrackId);
  const abStart = usePlayer((s) => s.abLoopStartSec);
  const abEnd = usePlayer((s) => s.abLoopEndSec);
  const { togglePlay, next, previous, toggleShuffle, cycleRepeat, toggleAbLoopPoint } = usePlayer.getState();

  const abActive = abTrackId === videoId && (abStart != null || abEnd != null);
  const abComplete = abActive && abStart != null && abEnd != null;

  return (
    <div className="mx-auto mt-[clamp(8px,1.6vh,16px)] mb-0 flex flex-col items-center gap-2 w-[min(100%,340px)]">
      <div className="flex h-13 w-full items-center justify-between">
        <button className={toggle} aria-label="Shuffle" aria-pressed={shuffle} onClick={toggleShuffle}>
          <ShuffleIcon size={28} />
        </button>
        <button className={skip} disabled={!hasTrack} aria-label="Previous" onClick={previous}>
          <BackwardIcon size={38} />
        </button>
        <button className={`${transportButton} size-14 text-primary`} disabled={!hasTrack} aria-label={playing ? 'Pause' : 'Play'} onClick={togglePlay}>
          {playing ? <PauseIcon size={46} /> : <PlayIcon size={46} />}
        </button>
        <button className={skip} disabled={!hasTrack || !hasNext} aria-label="Next" onClick={next}>
          <ForwardIcon size={38} />
        </button>
        <button
          className={toggle}
          aria-label={repeat === 'one' ? 'Repeat one' : repeat === 'all' ? 'Repeat all' : 'Repeat'}
          aria-pressed={repeat !== 'off'}
          onClick={cycleRepeat}
        >
          {repeat === 'one' ? <RepeatOneIcon size={28} /> : <RepeatIcon size={28} />}
        </button>
      </div>
      <button
        type="button"
        onClick={toggleAbLoopPoint}
        aria-pressed={abActive}
        className={`inline-flex items-center gap-1 rounded-full px-3 py-1 text-[11px] font-bold transition-colors ${
          abComplete
            ? 'bg-primary text-black'
            : abActive
              ? 'bg-primary/25 text-primary border border-primary/40'
              : 'bg-white/10 text-secondary hover:bg-white/18'
        }`}
      >
        <Repeat size={12} />
        <span>{abComplete ? 'A-B Loop On' : abActive ? 'Set B Point' : 'A-B Loop'}</span>
      </button>
    </div>
  );
}

const artworkLayer = 'absolute inset-0 size-full rounded-[inherit] object-cover opacity-0 transition-opacity duration-300 ease-in';
const IDLE_MS = 3000;

export function FullScreenPlayer() {
  const nowPlaying = usePlayer((s) => s.nowPlaying);
  const track = usePlayer((s) => {
    const entry = s.queue[s.index]?.track;
    return entry && entry.videoId === s.nowPlaying?.videoId ? entry : null;
  });
  const motion = useTrackMotion(nowPlaying?.title, nowPlaying?.artist, track?.album?.name);
  const { pathname } = useLocation();
  const openedAt = useRef(pathname);
  const playing = usePlayer((s) => s.status === 'playing' || s.status === 'buffering');
  const setFullScreen = useUi((s) => s.setFullScreen);
  const themeMode = useUi((s) => s.themeMode);
  const toggleThemeMode = useUi((s) => s.toggleThemeMode);
  const setDisplayModeOpen = useUi((s) => s.setDisplayModeOpen);
  const setLyricStudioOpen = useUi((s) => s.setLyricStudioOpen);
  const setRemixStudioOpen = useUi((s) => s.setRemixStudioOpen);
  const playerOptionsOpen = useUi((s) => s.playerOptionsOpen);
  const setPlayerOptionsOpen = useUi((s) => s.setPlayerOptionsOpen);

  const signedIn = useSignedIn();
  const likeStatus = useLikeStatus(nowPlaying?.videoId ?? null);
  const setLiked = useSetLiked();
  const liked = likeStatus.data === 'LIKE';
  const sleepEndAt = useDjStudio((s) => s.sleepTimerEndAt);
  const setSleepMinutes = useDjStudio((s) => s.setSleepTimerMinutes);

  const video = useHasVideo(nowPlaying?.videoId);
  const [panel, setPanel] = useState<'lyrics' | 'queue' | null>(() =>
    nowPlaying && useVideo.getState().videoId === nowPlaying.videoId ? null : null,
  );
  const picked = useRef(false);
  const [idle, setIdle] = useState(false);
  const [volumeOpen, setVolumeOpen] = useState(false);
  const [sleepPickerOpen, setSleepPickerOpen] = useState(false);
  const idleTimer = useRef<ReturnType<typeof setTimeout> | null>(null);
  const browserFullScreen = useBrowserFullScreen();
  const close = useRef<HTMLButtonElement>(null);
  const enteredBrowserFullScreen = useRef(false);

  const showLyrics = panel === 'lyrics';
  const showQueue = panel === 'queue';
  const togglePanel = (p: 'lyrics' | 'queue') => {
    picked.current = true;
    setPanel((on) => (on === p ? null : p));
  };

  useEffect(() => {
    if (video && !picked.current) setPanel(null);
  }, [video]);

  const wake = () => {
    setIdle(false);
    if (idleTimer.current) clearTimeout(idleTimer.current);
    idleTimer.current = setTimeout(() => setIdle(true), IDLE_MS);
  };
  useEffect(() => {
    wake();
    return () => {
      if (idleTimer.current) clearTimeout(idleTimer.current);
    };
  }, []);

  useEffect(() => {
    const opener = document.activeElement as HTMLElement | null;
    close.current?.focus({ preventScroll: true });
    return () => {
      if (enteredBrowserFullScreen.current && document.fullscreenElement) void document.exitFullscreen();
      opener?.focus({ preventScroll: true });
    };
  }, []);

  useEffect(() => {
    if (pathname !== openedAt.current) setFullScreen(false);
  }, [pathname, setFullScreen]);

  useEffect(() => {
    if (!nowPlaying) setFullScreen(false);
  }, [nowPlaying, setFullScreen]);

  const toggleBrowserFullScreen = () => {
    if (document.fullscreenElement) {
      void document.exitFullscreen();
    } else {
      void document.documentElement.requestFullscreen().then(
        () => (enteredBrowserFullScreen.current = true),
        () => undefined,
      );
    }
  };

  if (!nowPlaying) return null;
  const { videoId, title, artist } = nowPlaying;
  const album = track?.album ?? null;
  const column = showLyrics || showQueue;
  const theater = video && !column;
  const hidden = theater && playing && idle ? ' pointer-events-none opacity-0' : '';

  const shareCurrentSong = async () => {
    const url = `https://music.youtube.com/watch?v=${videoId}`;
    if (navigator.share) {
      await navigator.share({ title, text: `${title} — ${artist}`, url }).catch(() => {});
    } else {
      await navigator.clipboard?.writeText(url).catch(() => {});
    }
  };

  return (
    <div
      className="fixed inset-0 z-[calc(var(--z-contextual-menus)-2)] isolate animate-enter overflow-hidden text-primary [--art:min(32vw,calc(100dvh-350px),720px)] motion-reduce:[animation-name:fade-in] max-md:[--art:min(76vw,calc(100dvh-370px),340px)]"
      role="dialog"
      aria-modal="true"
      aria-label="Now Playing"
      data-full-screen
      data-paused={!playing || undefined}
      onPointerMove={wake}
      onPointerDown={wake}
      onKeyDown={wake}
      style={theater && playing && idle ? { cursor: 'none' } : undefined}
    >
      <MeshBackdrop artworkUrl={nowPlaying.artworkUrl} playing={playing} />
      {theater && (
        <div className="absolute inset-0 animate-fade-in bg-black">
          <VideoSurface fit="contain" className="size-full" />
        </div>
      )}

      {/* Top Bar: Collapse left | Prominent Top Lyric Button + Display Mode + Options right */}
      <div
        className={`absolute inset-x-0 top-0 z-2 flex items-center justify-between px-4 sm:px-6 pt-[max(14px,env(safe-area-inset-top))] transition-opacity duration-300${hidden}`}
      >
        <button
          ref={close}
          type="button"
          className="grid size-10 place-items-center rounded-full bg-white/12 hover:bg-white/20 text-primary transition-all active:scale-90"
          aria-label="Collapse Player"
          onClick={() => setFullScreen(false)}
        >
          <ChevronDown size={22} />
        </button>

        <div className="flex items-center gap-2">
          {/* Prominent Top Lyric Button (replaces bottom-bar Like button) */}
          <button
            type="button"
            onClick={() => togglePanel('lyrics')}
            aria-pressed={showLyrics}
            className={`inline-flex h-10 items-center gap-1.5 rounded-full px-3.5 text-xs font-bold transition-all active:scale-95 ${
              showLyrics
                ? 'bg-[#d0bcff] text-[#381e72] shadow-md'
                : 'bg-white/12 hover:bg-white/20 text-primary'
            }`}
          >
            {showLyrics ? <LyricsActiveIcon size={16} /> : <LyricsIcon size={16} />}
            <span>Lyrics</span>
          </button>

          <button
            type="button"
            onClick={() => setDisplayModeOpen(true)}
            aria-label="Display Mode"
            className="grid size-10 place-items-center rounded-full bg-white/12 hover:bg-white/20 text-primary transition-all active:scale-90"
          >
            <Clock size={18} />
          </button>

          <button
            type="button"
            onClick={() => setPlayerOptionsOpen(true)}
            aria-label="Player Options"
            className="grid size-10 place-items-center rounded-full bg-white/12 hover:bg-white/20 text-primary transition-all active:scale-90"
          >
            <SlidersHorizontal size={18} />
          </button>

          {video && (
            <VideoQuality className="ml-1" />
          )}
          {document.fullscreenEnabled && (
            <button
              type="button"
              className="hidden sm:grid size-10 place-items-center rounded-full bg-white/12 hover:bg-white/20 text-primary transition-all"
              aria-label={browserFullScreen ? 'Exit full screen' : 'Enter full screen'}
              onClick={toggleBrowserFullScreen}
            >
              {browserFullScreen ? <Minimize size={17} /> : <Maximize size={17} />}
            </button>
          )}
        </div>
      </div>

      {/* Main Content Stage */}
      <div
        className={
          theater
            ? `absolute inset-x-0 bottom-0 flex justify-center bg-[linear-gradient(to_top,rgb(0_0_0/0.72),rgb(0_0_0/0.35)_55%,transparent)] px-6 pt-32 pb-16 transition-opacity duration-300${hidden}`
            : `grid h-full items-center justify-center gap-x-[clamp(48px,7vw,144px)] px-[clamp(20px,8vw,144px)] pt-16 pb-[max(18px,env(safe-area-inset-bottom))] ${
                column
                  ? 'grid-cols-[var(--art)_minmax(0,38vw)] max-md:grid-cols-[minmax(0,1fr)] max-md:grid-rows-[minmax(0,1fr)_auto] max-md:items-stretch max-md:gap-y-3'
                  : 'grid-cols-[var(--art)]'
              }`
        }
        data-lyrics={column || undefined}
      >
        <section
          className={
            theater ? 'flex w-[min(720px,100%)] min-w-0 flex-col' : `flex w-(--art) min-w-0 flex-col${column ? ' max-md:order-2 max-md:w-full' : ''}`
          }
          aria-label="Player"
        >
          <div
            className={`relative mx-auto w-(--art) ${themeMode === 'm3e' ? 'rounded-[28px] overflow-hidden' : 'rounded-[10px]'} transition-[scale] duration-450 ease-[cubic-bezier(0.34,1.3,0.64,1)] motion-reduce:transition-none${
              video ? ' aspect-video overflow-hidden bg-black' : ' aspect-square'
            }${playing ? '' : ' scale-92'}${column ? ' max-md:hidden' : ''}${theater ? ' hidden' : ''}`}
          >
            {nowPlaying.artworkUrl && (
              <>
                <img
                  key={`glow-${nowPlaying.artworkUrl}`}
                  className={`${artworkLayer} -z-1 translate-y-2 scale-96 blur-[20px] saturate-200 data-loaded:opacity-40`}
                  src={sizedArtwork(nowPlaying.artworkUrl, 60)}
                  alt=""
                  referrerPolicy="no-referrer"
                  decoding="async"
                  onLoad={(e) => e.currentTarget.setAttribute('data-loaded', '')}
                />
                <img
                  key={nowPlaying.artworkUrl}
                  className={`${artworkLayer} bg-[#ffffff12] shadow-[0_4px_10px_#0000001a] data-loaded:opacity-100`}
                  src={sizedArtwork(nowPlaying.artworkUrl, 600)}
                  alt=""
                  referrerPolicy="no-referrer"
                  decoding="async"
                  onLoad={(e) => e.currentTarget.setAttribute('data-loaded', '')}
                />
              </>
            )}
            {motion && (
              <MotionArtwork
                key={motion.url}
                motion={motion}
                className="absolute inset-0 size-full rounded-[inherit] object-cover opacity-0 transition-opacity duration-600 ease-in data-ready:opacity-100"
                playing={playing}
              />
            )}
            {video && !theater && <VideoSurface className="absolute inset-0" />}
          </div>

          <div className={`flex items-center gap-3${theater ? '' : ' mt-[clamp(14px,2.4vh,26px)]'}${column ? ' max-md:mt-0' : ''}`}>
            <div className="flex min-w-0 flex-1 flex-col gap-0.5">
              <div className="flex min-w-0 items-center">
                <PageLink
                  className={`min-w-0 max-w-full self-start truncate type-[600_17px/22px] ${pageLink}`}
                  href={albumHref(album?.id ?? null)}
                  resolve={() => albumPageFor(videoId, album, [title, artist].filter(Boolean).join(' '))}
                >
                  {title}
                </PageLink>
                {track?.explicit && <ExplicitBadge size={14} />}
              </div>
              <span className="truncate type-title-3 text-secondary">
                {artist && <Credits videoId={videoId} line={artist} artists={track?.artists ?? []} className={pageLink} />}
                {artist && album?.name && ' — '}
                {album?.name && (
                  <PageLink
                    className={pageLink}
                    href={albumHref(album.id ?? null)}
                    resolve={() => albumPageFor(videoId, album, [title, artist].filter(Boolean).join(' '))}
                  >
                    {album.name}
                  </PageLink>
                )}
              </span>
              <NerdStats />
            </div>
            {track && (
              <TrackMenu
                track={track}
                className="grid size-8 flex-none place-items-center rounded-full bg-quinary text-primary hover:bg-quaternary"
                placement="above-end"
              />
            )}
          </div>

          {themeMode === 'm3e' ? (
            <>
              <M3eWavyScrubber />
              <M3eTransport onToggleQueue={() => togglePanel('queue')} onOpenOptions={() => setPlayerOptionsOpen(true)} />
            </>
          ) : (
            <>
              <Scrubber />
              <Transport />
            </>
          )}
        </section>

        {showLyrics && (
          <section className="flex min-h-0 animate-fade-in self-stretch" aria-label="Lyrics">
            <LyricsPanel variant="full" />
          </section>
        )}
        {showQueue && (
          <section
            className="flex min-h-0 animate-fade-in flex-col self-stretch [mask-image:linear-gradient(180deg,#000_calc(100%-80px),transparent)]"
            aria-label="Up Next"
          >
            <UpNext />
          </section>
        )}
      </div>

      {/* Classic Mode Bottom Corner Helpers */}
      {themeMode === 'classic' && (
        <div
          className={`group/actions absolute right-5 bottom-5 z-1 flex items-center gap-2 transition-opacity duration-300${hidden}`}
          data-volume-open={volumeOpen || undefined}
          onPointerLeave={() => setVolumeOpen(false)}
          onBlur={(event) => {
            if (!event.currentTarget.contains(event.relatedTarget as Node | null)) setVolumeOpen(false);
          }}
        >
          <button
            type="button"
            className={`grid size-8 place-items-center rounded-full text-secondary hover:bg-quinary hover:text-primary ${fadeForVolume} aria-pressed:text-primary`}
            aria-label="Up Next"
            aria-pressed={showQueue}
            onClick={() => togglePanel('queue')}
          >
            <UpNextIcon size={18} />
          </button>
          <VolumeControl
            open={volumeOpen}
            onOpen={() => setVolumeOpen(true)}
            className="grid size-8 place-items-center rounded-full text-secondary hover:bg-quinary hover:text-primary"
            iconSize={18}
          />
        </div>
      )}

      {/* Downward-Dismissing / Bottom-Up Player Options Sheet */}
      {playerOptionsOpen && (
        <div
          className="fixed inset-0 z-30 flex items-end justify-center bg-black/55 backdrop-blur-xs"
          onClick={() => {
            setSleepPickerOpen(false);
            setPlayerOptionsOpen(false);
          }}
        >
          <div
            onClick={(e) => e.stopPropagation()}
            className="w-full max-w-[480px] rounded-t-[28px] bg-[#161720] border border-white/12 p-4 pb-[max(18px,env(safe-area-inset-bottom))] text-white shadow-2xl animate-enter"
          >
            <div className="mx-auto mb-3 h-1 w-10 rounded-full bg-white/30" />
            <div className="flex items-center justify-between mb-3">
              <div className="min-w-0">
                <p className="text-sm font-extrabold">Player Options</p>
                <p className="text-xs text-white/60 truncate">{title} · {artist}</p>
              </div>
              <button
                type="button"
                onClick={() => setPlayerOptionsOpen(false)}
                className="grid size-8 place-items-center rounded-full bg-white/10 hover:bg-white/20"
              >
                <X size={16} />
              </button>
            </div>

            {sleepPickerOpen ? (
              <div className="space-y-2.5">
                <div className="grid grid-cols-3 gap-2">
                  {[5, 10, 15, 30, 45, 60].map((m) => (
                    <button
                      key={m}
                      type="button"
                      onClick={() => {
                        setSleepMinutes(m);
                        setSleepPickerOpen(false);
                      }}
                      className="rounded-xl bg-white/10 hover:bg-[#d0bcff] hover:text-[#381e72] py-2.5 text-xs font-bold"
                    >
                      {m} min
                    </button>
                  ))}
                </div>
                <div className="flex gap-2">
                  <button
                    type="button"
                    onClick={() => {
                      setSleepMinutes(null);
                      setSleepPickerOpen(false);
                    }}
                    className="flex-1 rounded-xl bg-red-500/20 text-red-400 py-2 text-xs font-bold"
                  >
                    Turn Off Timer
                  </button>
                  <button
                    type="button"
                    onClick={() => setSleepPickerOpen(false)}
                    className="flex-1 rounded-xl bg-white/10 py-2 text-xs font-bold"
                  >
                    Back
                  </button>
                </div>
              </div>
            ) : (
              <div className="grid grid-cols-2 gap-2.5 text-xs">
                <button
                  type="button"
                  onClick={() => {
                    setPlayerOptionsOpen(false);
                    setDisplayModeOpen(true);
                  }}
                  className="flex items-center gap-2.5 rounded-2xl bg-white/8 hover:bg-white/14 p-3 text-left"
                >
                  <Clock size={18} className="text-[#d0bcff] shrink-0" />
                  <div>
                    <p className="font-bold">Display Mode</p>
                    <p className="text-[11px] text-white/55">StandBy clock</p>
                  </div>
                </button>

                <button
                  type="button"
                  onClick={() => {
                    setPlayerOptionsOpen(false);
                    setRemixStudioOpen(true);
                  }}
                  className="flex items-center gap-2.5 rounded-2xl bg-white/8 hover:bg-white/14 p-3 text-left"
                >
                  <Disc size={18} className="text-[#d0bcff] shrink-0" />
                  <div>
                    <p className="font-bold">Remix Studio</p>
                    <p className="text-[11px] text-white/55">DJ vinyl &amp; reverse</p>
                  </div>
                </button>

                <button
                  type="button"
                  onClick={() => {
                    setPlayerOptionsOpen(false);
                    setLyricStudioOpen(true);
                  }}
                  className="flex items-center gap-2.5 rounded-2xl bg-white/8 hover:bg-white/14 p-3 text-left"
                >
                  <Sparkles size={18} className="text-[#d0bcff] shrink-0" />
                  <div>
                    <p className="font-bold">Lyric Card Studio</p>
                    <p className="text-[11px] text-white/55">Stickers &amp; custom text</p>
                  </div>
                </button>

                <button
                  type="button"
                  onClick={() => {
                    if (signedIn) setLiked.mutate({ videoId, liked: !liked });
                  }}
                  className="flex items-center gap-2.5 rounded-2xl bg-white/8 hover:bg-white/14 p-3 text-left"
                >
                  <Heart size={18} className={liked ? 'text-rose-400 fill-rose-400 shrink-0' : 'text-[#d0bcff] shrink-0'} />
                  <div>
                    <p className="font-bold">{liked ? 'Liked Track' : 'Like Track'}</p>
                    <p className="text-[11px] text-white/55">{signedIn ? 'Save to library' : 'Sign in via ext'}</p>
                  </div>
                </button>

                <button
                  type="button"
                  onClick={() => setSleepPickerOpen(true)}
                  className="flex items-center gap-2.5 rounded-2xl bg-white/8 hover:bg-white/14 p-3 text-left"
                >
                  <Moon size={18} className="text-[#d0bcff] shrink-0" />
                  <div>
                    <p className="font-bold">Sleep Timer</p>
                    <p className="text-[11px] text-white/55">{sleepEndAt ? 'Active' : 'Off'}</p>
                  </div>
                </button>

                <button
                  type="button"
                  onClick={() => toggleThemeMode()}
                  className="flex items-center gap-2.5 rounded-2xl bg-white/8 hover:bg-white/14 p-3 text-left"
                >
                  <Palette size={18} className="text-[#d0bcff] shrink-0" />
                  <div>
                    <p className="font-bold">Player Style</p>
                    <p className="text-[11px] text-white/55">{themeMode === 'm3e' ? 'Hush M3E' : 'Apple Glass'}</p>
                  </div>
                </button>

                <button
                  type="button"
                  onClick={() => {
                    void shareCurrentSong();
                    setPlayerOptionsOpen(false);
                  }}
                  className="col-span-2 flex items-center justify-center gap-2 rounded-2xl bg-white/10 hover:bg-white/18 p-3 font-bold"
                >
                  <Share2 size={16} />
                  <span>Share Track Link</span>
                </button>
              </div>
            )}
          </div>
        </div>
      )}
    </div>
  );
}
