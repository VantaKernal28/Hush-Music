import { readFileSync } from 'node:fs';
import { fileURLToPath, URL } from 'node:url';
import tailwindcss from '@tailwindcss/vite';
import react from '@vitejs/plugin-react';
import { defineConfig, loadEnv, type Plugin } from 'vite';

// The development extension's id, pinned by its manifest `key`
// (web/extension/dev-key/). Read at build time so the page can message it.
function devExtensionId(): string {
  try {
    return readFileSync(new URL('../extension/dev-key/extension-id.txt', import.meta.url), 'utf8').trim();
  } catch {
    return '';
  }
}

function isAllowedDevProxyTarget(raw: string): globalThis.URL | null {
  try {
    const u = new globalThis.URL(raw);
    const h = u.hostname.toLowerCase();
    if (
      h === 'music.youtube.com' ||
      h === 'www.youtube.com' ||
      h === 'youtube.com' ||
      h === 'i.ytimg.com' ||
      h === 'yt3.ggpht.com' ||
      h === 'lh3.googleusercontent.com' ||
      h.endsWith('.googlevideo.com') ||
      h.endsWith('.youtube.com') ||
      h.endsWith('.ytimg.com')
    ) {
      return u;
    }
    return null;
  } catch {
    return null;
  }
}

function devYouTubeProxyPlugin(): Plugin {
  return {
    name: 'hush-dev-youtube-proxy',
    configureServer(server) {
      server.middlewares.use('/api/proxy', async (req, res, next) => {
        if (!req.url) return next();
        const reqUrl = new globalThis.URL(req.url, 'http://localhost');
        const target = isAllowedDevProxyTarget(reqUrl.searchParams.get('url') ?? '');
        if (!target) {
          res.statusCode = 403;
          res.end('Disallowed target');
          return;
        }
        try {
          const chunks: Buffer[] = [];
          if (req.method === 'POST') {
            for await (const chunk of req) chunks.push(Buffer.from(chunk));
          }
          const headers: Record<string, string> = {
            Origin: 'https://music.youtube.com',
            Referer: 'https://music.youtube.com/',
          };
          if (typeof req.headers['content-type'] === 'string') headers['Content-Type'] = req.headers['content-type'];
          if (typeof req.headers['range'] === 'string') headers['Range'] = req.headers['range'];
          if (typeof req.headers['x-goog-api-key'] === 'string') headers['x-goog-api-key'] = req.headers['x-goog-api-key'];
          if (typeof req.headers['x-user-agent'] === 'string') headers['x-user-agent'] = req.headers['x-user-agent'];
          const upstream = await fetch(target.toString(), {
            method: req.method ?? 'GET',
            headers,
            body: chunks.length > 0 ? Buffer.concat(chunks) : undefined,
          });
          res.statusCode = upstream.status;
          for (const key of ['content-type', 'content-length', 'content-range', 'accept-ranges']) {
            const val = upstream.headers.get(key);
            if (val) res.setHeader(key, val);
          }
          res.setHeader('Access-Control-Allow-Origin', '*');
          res.setHeader('Access-Control-Expose-Headers', 'Content-Length, Content-Range, Accept-Ranges, Content-Type');
          const buf = Buffer.from(await upstream.arrayBuffer());
          res.end(buf);
        } catch (err) {
          res.statusCode = 502;
          res.end(String(err));
        }
      });
    },
  };
}

// The party server's address stays out of the repo: .env.local here, a
// Cloudflare Pages variable in production. Without it Listen Together can't
// make a party, so a production build stops instead of shipping that.
function requirePartyServer(mode: string): void {
  const env = loadEnv(mode, fileURLToPath(new URL('.', import.meta.url)), 'VITE_');
  if (!env.VITE_PARTY_SERVER_URL?.trim()) {
    throw new Error('VITE_PARTY_SERVER_URL is not set (app/.env.local, or the Cloudflare Pages environment).');
  }
}

export default defineConfig(({ command, mode }) => {
  if (command === 'build') requirePartyServer(mode);
  return {
    plugins: [react(), tailwindcss(), devYouTubeProxyPlugin()],
    define: {
      DEV_EXTENSION_ID: JSON.stringify(devExtensionId()),
    },
    resolve: {
      alias: { '@': fileURLToPath(new URL('./src', import.meta.url)) },
    },
    // AutoMix's analysis worker (playback/automix): essentia.js's 2021-era
    // Emscripten glue breaks under dep pre-bundling, and the worker is a module.
    optimizeDeps: { exclude: ['essentia.js'] },
    worker: { format: 'es' },
    server: {
      // The extension's externally_connectable and DNR rules name this origin
      // exactly, so the port must not drift to 5174 when 5173 is busy.
      port: 5173,
      strictPort: true,
    },
  };
});
