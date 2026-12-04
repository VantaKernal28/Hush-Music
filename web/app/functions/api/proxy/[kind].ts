const ALLOWED_EXACT = new Set([
  'music.youtube.com',
  'www.youtube.com',
  'youtube.com',
  'i.ytimg.com',
  'yt3.ggpht.com',
  'lh3.googleusercontent.com',
]);

function isAllowedTarget(raw: string): URL | null {
  try {
    const parsed = new URL(raw);
    if ((parsed.protocol !== 'https:' && parsed.protocol !== 'http:') || parsed.username || parsed.password) {
      return null;
    }
    const host = parsed.hostname.toLowerCase();
    if (
      ALLOWED_EXACT.has(host) ||
      host.endsWith('.googlevideo.com') ||
      host.endsWith('.youtube.com') ||
      host.endsWith('.ytimg.com')
    ) {
      return parsed;
    }
    return null;
  } catch {
    return null;
  }
}

export async function onRequest(context: { request: Request }): Promise<Response> {
  const { request } = context;
  const corsHeaders = {
    'Access-Control-Allow-Origin': request.headers.get('Origin') || '*',
    'Access-Control-Allow-Methods': 'GET, POST, HEAD, OPTIONS',
    'Access-Control-Allow-Headers': 'Content-Type, Range, X-Goog-Api-Key, X-User-Agent, X-YouTube-Client-Name, X-YouTube-Client-Version, X-Goog-Visitor-Id',
    'Access-Control-Expose-Headers': 'Content-Length, Content-Range, Accept-Ranges, Content-Type',
  };

  if (request.method === 'OPTIONS') {
    return new Response(null, { status: 204, headers: corsHeaders });
  }

  const reqUrl = new URL(request.url);
  const rawTarget = reqUrl.searchParams.get('url') ?? '';
  const target = isAllowedTarget(rawTarget);
  if (!target) {
    return new Response('Forbidden proxy host', { status: 403, headers: corsHeaders });
  }

  const upstreamHeaders = new Headers({
    Origin: 'https://music.youtube.com',
    Referer: 'https://music.youtube.com/',
  });
  const ct = request.headers.get('Content-Type');
  if (ct) upstreamHeaders.set('Content-Type', ct);
  const al = request.headers.get('Accept-Language');
  if (al) upstreamHeaders.set('Accept-Language', al);
  const rng = request.headers.get('Range');
  if (rng) upstreamHeaders.set('Range', rng);
  for (const h of ['x-goog-api-key', 'x-user-agent']) {
    const val = request.headers.get(h);
    if (val) upstreamHeaders.set(h, val);
  }

  const upstream = await fetch(target.toString(), {
    method: request.method,
    headers: upstreamHeaders,
    body: request.method === 'POST' ? await request.arrayBuffer() : undefined,
  });

  const outHeaders = new Headers(corsHeaders);
  for (const h of ['Content-Type', 'Content-Length', 'Content-Range', 'Accept-Ranges']) {
    const val = upstream.headers.get(h);
    if (val) outHeaders.set(h, val);
  }
  return new Response(upstream.body, {
    status: upstream.status,
    headers: outHeaders,
  });
}
