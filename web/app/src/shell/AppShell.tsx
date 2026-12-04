import { lazy, Suspense, useEffect } from 'react';
import { resumeSession } from '@/party/listenTogether';
import { startPartySync } from '@/party/partySync';
import { useDiscordPresence } from '@/playback/discordPresence';
import { startHistoryReporting } from '@/playback/historyReporting';
import { startLivePresence } from '@/playback/livePresence';
import { Outlet } from 'react-router';
import { useUi } from '@/state/ui';
import { useKeyboardShortcuts } from './useKeyboardShortcuts';
import { MobileBottomNav } from './MobileBottomNav';
import { MobileTopBar } from './MobileTopBar';
import { PlayerBar } from './PlayerBar';
import { SidePanel } from './SidePanel';
import { Sidebar } from './Sidebar';
import { M3eShapeDefs } from '@/components/music/M3eShapes';
import { AiPlaylistMakerModal } from '@/components/music/AiPlaylistMakerModal';

const FullScreenPlayer = lazy(() => import('./FullScreenPlayer').then((m) => ({ default: m.FullScreenPlayer })));
const StandByDisplayMode = lazy(() =>
  import('@/components/player/StandByDisplayMode').then((m) => ({ default: m.StandByDisplayMode })),
);
const LyricCardStudioModal = lazy(() =>
  import('@/components/player/LyricCardStudioModal').then((m) => ({ default: m.LyricCardStudioModal })),
);
const DjRemixStudioModal = lazy(() =>
  import('@/components/player/DjRemixStudioModal').then((m) => ({ default: m.DjRemixStudioModal })),
);

/**
 * The app frame: standalone-capable on iPhone Safari, mobile PWAs, and desktop.
 */
export function AppShell() {
  useKeyboardShortcuts();
  useDiscordPresence();
  useEffect(() => {
    resumeSession();
    return startPartySync();
  }, []);
  useEffect(() => startHistoryReporting(), []);
  useEffect(() => startLivePresence(), []);

  const fullScreen = useUi((s) => s.fullScreen);
  const displayModeOpen = useUi((s) => s.displayModeOpen);
  const lyricStudioOpen = useUi((s) => s.lyricStudioOpen);
  const remixStudioOpen = useUi((s) => s.remixStudioOpen);

  const themeMode = useUi((s) => s.themeMode);
  useEffect(() => {
    document.documentElement.dataset.theme = themeMode;
  }, [themeMode]);

  return (
    <div className="grid h-full grid-rows-[minmax(0,1fr)_auto]">
      <M3eShapeDefs />
      <div className="relative min-h-0 overflow-hidden">
        <Sidebar />
        <MobileTopBar />
        <main
          id="scrollable-page"
          className="absolute inset-0 overflow-x-hidden overflow-y-auto pl-(--web-navigation-width) [scrollbar-gutter:stable] data-tint:bg-(--page-tint) data-tint:transition-[background-color] data-tint:duration-300 data-tint:ease-in max-sm:pt-(--mobile-top-bar-height) max-sm:pl-0"
        >
          <div className="min-h-full pb-[calc(var(--player-pill-height)+var(--player-bottom-offset)+40px)] max-sm:pb-36">
            <Outlet />
          </div>
        </main>
        <PlayerBar />
        <MobileBottomNav />
        <SidePanel />
      </div>
      <AiPlaylistMakerModal />
      {fullScreen && (
        <Suspense fallback={null}>
          <FullScreenPlayer />
        </Suspense>
      )}
      {displayModeOpen && (
        <Suspense fallback={null}>
          <StandByDisplayMode />
        </Suspense>
      )}
      {lyricStudioOpen && (
        <Suspense fallback={null}>
          <LyricCardStudioModal />
        </Suspense>
      )}
      {remixStudioOpen && (
        <Suspense fallback={null}>
          <DjRemixStudioModal />
        </Suspense>
      )}
    </div>
  );
}
