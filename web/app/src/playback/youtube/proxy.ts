import { config } from '@/config';

/**
 * Builds the CORS-free proxy URL for standalone Web & iPhone Safari playback
 * when the browser extension is not present.
 */
export function proxyUrl(kind: 'yt' | 'stream', upstreamUrl: string): string {
  const customBase = (import.meta.env.VITE_PROXY_URL as string | undefined)?.trim().replace(/\/+$/, '');
  if (customBase) {
    return `${customBase}/api/proxy/${kind}?url=${encodeURIComponent(upstreamUrl)}`;
  }
  const encoded = encodeURIComponent(upstreamUrl);
  if (typeof window !== 'undefined') {
    const host = window.location.hostname;
    // Static hosts that don't serve /api/proxy/* can delegate to the Go party server.
    if ((host.endsWith('.github.io') || host.endsWith('.onrender.com')) && config.partyServerUrl) {
      return `${config.partyServerUrl.replace(/\/+$/, '')}/api/proxy/${kind}?url=${encoded}`;
    }
  }
  return `/api/proxy/${kind}?url=${encoded}`;
}
