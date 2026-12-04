import { Library, Pause, Play, SkipForward } from 'lucide-react';
import { HomeIcon, NewIcon, SearchIcon } from '@/components/icons/NavIcons';
import { PrefetchNavLink } from '@/components/PrefetchLink';
import { usePlayer } from '@/state/player';
import { useUi } from '@/state/ui';

/**
 * Native Android/iPhone bottom dock + floating mini-player visible on small/mobile screens (`max-sm`).
 * Tapping the mini-player raises the full-screen M3E / Classic player cleanly on mobile Safari & PWAs.
 */
export function MobileBottomNav() {
  const nowPlaying = usePlayer((s) => s.nowPlaying);
  const status = usePlayer((s) => s.status);
  const { togglePlay, next } = usePlayer.getState();
  const setFullScreen = useUi((s) => s.setFullScreen);

  const playing = status === 'playing' || status === 'buffering';

  return (
    <div className="hidden max-sm:flex fixed inset-x-0 bottom-0 z-[calc(var(--z-web-chrome)-1)] flex-col pointer-events-none">
      {nowPlaying && (
        <div className="px-3 pb-2 pointer-events-auto">
          <div
            onClick={() => setFullScreen(true)}
            role="button"
            tabIndex={0}
            className="flex items-center gap-3 rounded-[20px] glass-pill px-3 py-2 shadow-xl border border-white/12 cursor-pointer"
          >
            {nowPlaying.artworkUrl && (
              <img src={nowPlaying.artworkUrl} alt={nowPlaying.title} className="size-10 rounded-xl object-cover flex-none" />
            )}
            <div className="min-w-0 flex-1">
              <p className="text-xs font-bold truncate text-primary">{nowPlaying.title}</p>
              <p className="text-[11px] truncate text-secondary">{nowPlaying.artist}</p>
            </div>
            <button
              type="button"
              onClick={(e) => {
                e.stopPropagation();
                togglePlay();
              }}
              aria-label={playing ? 'Pause' : 'Play'}
              className="grid size-9 place-items-center rounded-full bg-[#d0bcff] text-[#381e72] active:scale-90 transition-transform"
            >
              {playing ? <Pause size={16} fill="currentColor" strokeWidth={0} /> : <Play size={16} fill="currentColor" strokeWidth={0} />}
            </button>
            <button
              type="button"
              onClick={(e) => {
                e.stopPropagation();
                next();
              }}
              aria-label="Next"
              className="grid size-8 place-items-center rounded-full text-primary active:scale-90"
            >
              <SkipForward size={17} />
            </button>
          </div>
        </div>
      )}

      <nav
        aria-label="Mobile Navigation"
        className="pointer-events-auto flex items-center justify-around bg-surface-primary/90 backdrop-blur-xl border-t border-white/10 pt-2 pb-[max(8px,env(safe-area-inset-bottom))]"
      >
        <PrefetchNavLink
          to="/home"
          className="flex flex-col items-center gap-0.5 text-[10px] font-semibold text-secondary aria-[current=page]:text-key"
        >
          <HomeIcon size={22} />
          <span>Home</span>
        </PrefetchNavLink>
        <PrefetchNavLink
          to="/new"
          className="flex flex-col items-center gap-0.5 text-[10px] font-semibold text-secondary aria-[current=page]:text-key"
        >
          <NewIcon size={22} />
          <span>Explore</span>
        </PrefetchNavLink>
        <PrefetchNavLink
          to="/search"
          className="flex flex-col items-center gap-0.5 text-[10px] font-semibold text-secondary aria-[current=page]:text-key"
        >
          <SearchIcon size={22} />
          <span>Search</span>
        </PrefetchNavLink>
        <PrefetchNavLink
          to="/library/playlists"
          className="flex flex-col items-center gap-0.5 text-[10px] font-semibold text-secondary aria-[current=page]:text-key"
        >
          <Library size={20} />
          <span>Library</span>
        </PrefetchNavLink>
      </nav>
    </div>
  );
}
