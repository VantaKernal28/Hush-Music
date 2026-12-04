import {
  AlignCenter,
  AlignLeft,
  AlignRight,
  Check,
  Download,
  RefreshCw,
  Share2,
  Trash2,
  X,
} from 'lucide-react';
import { useEffect, useMemo, useRef, useState } from 'react';
import { useLyrics } from '@/lyrics/useLyrics';
import { usePlayer } from '@/state/player';
import { useUi } from '@/state/ui';

type ThemeId = 'album' | 'app' | 'midnight' | 'paper' | 'neon' | 'custom';
type FontId = 'sans' | 'serif' | 'mono' | 'poster';
type AlignId = 'left' | 'center' | 'right';
type AspectId = 'portrait' | 'square' | 'story';

interface CustomTextItem {
  id: string;
  text: string;
  xFrac: number;
  yFrac: number;
  scale: number;
  rotation: number;
  pillBg: boolean;
}

interface StickerItem {
  id: string;
  content: string;
  isBadge: boolean;
  xFrac: number;
  yFrac: number;
  scale: number;
  rotation: number;
}

interface CardConfig {
  theme: ThemeId;
  customBg: string;
  font: FontId;
  align: AlignId;
  aspect: AspectId;
  showHeader: boolean;
  showArt: boolean;
  showFooter: boolean;
  quoteMarks: boolean;
  lyricPillBg: boolean;
  headerX: number;
  headerY: number;
  headerScale: number;
  lyricX: number;
  lyricY: number;
  lyricScale: number;
  customTexts: CustomTextItem[];
  stickers: StickerItem[];
}

type Selection =
  | { kind: 'none' }
  | { kind: 'header' }
  | { kind: 'lyrics' }
  | { kind: 'text'; id: string }
  | { kind: 'sticker'; id: string };

const DEFAULT_CFG: CardConfig = {
  theme: 'album',
  customBg: '#2b1e4a',
  font: 'sans',
  align: 'left',
  aspect: 'portrait',
  showHeader: true,
  showArt: true,
  showFooter: true,
  quoteMarks: false,
  lyricPillBg: false,
  headerX: 0.08,
  headerY: 0.07,
  headerScale: 1,
  lyricX: 0.08,
  lyricY: 0.26,
  lyricScale: 1,
  customTexts: [],
  stickers: [],
};

const EMOJIS = ['🎧', '💿', '🎵', '🎸', '🎹', '🎙️', '✨', '🌙', '🔥', '💫', '💔', '❤️‍🔥', '🦋', '🪩', '👑'];
const BADGES = ['NOW SPINNING', 'HUSH STUDIO', 'LATE NIGHT', 'MOOD', 'REPEAT ONE', 'SIDE A', 'LOSSLESS'];
const SWATCHES = ['#2b1e4a', '#0f2c38', '#3e182a', '#1b3a24', '#332614', '#1f1f27'];

function paletteForTheme(theme: ThemeId, customBg: string): { start: string; end: string; ink: string; subInk: string; light: boolean } {
  switch (theme) {
    case 'album':
      return { start: '#372357', end: '#140e24', ink: '#ffffff', subInk: 'rgba(255,255,255,0.72)', light: false };
    case 'app':
      return { start: '#2b2440', end: '#191724', ink: '#ffffff', subInk: 'rgba(255,255,255,0.72)', light: false };
    case 'midnight':
      return { start: '#14141a', end: '#09090d', ink: '#ffffff', subInk: 'rgba(255,255,255,0.68)', light: false };
    case 'paper':
      return { start: '#f7f2e8', end: '#eae1cf', ink: '#141418', subInk: 'rgba(20,20,24,0.68)', light: true };
    case 'neon':
      return { start: '#21134a', end: '#0b223d', ink: '#ffffff', subInk: 'rgba(255,255,255,0.78)', light: false };
    case 'custom':
      return { start: customBg, end: '#0f0f15', ink: '#ffffff', subInk: 'rgba(255,255,255,0.72)', light: false };
  }
}

export function LyricCardStudioModal() {
  const open = useUi((s) => s.lyricStudioOpen);
  const setOpen = useUi((s) => s.setLyricStudioOpen);
  const nowPlaying = usePlayer((s) => s.nowPlaying);
  const lyricsQuery = useLyrics();

  const allLines = useMemo(
    () => (lyricsQuery.data?.lines ?? []).map((l) => l.text).filter((t) => t.trim().length > 0),
    [lyricsQuery.data?.lines],
  );

  const [selectedIdx, setSelectedIdx] = useState<number[]>([0, 1, 2, 3]);
  const [cfg, setCfg] = useState<CardConfig>(DEFAULT_CFG);
  const [selection, setSelection] = useState<Selection>({ kind: 'lyrics' });
  const [tab, setTab] = useState<'lyrics' | 'style' | 'text' | 'stickers'>('lyrics');
  const [draftNote, setDraftNote] = useState('');
  const [draftPill, setDraftPill] = useState(true);
  const [exporting, setExporting] = useState(false);

  const stageRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    if (allLines.length > 0) {
      setSelectedIdx(allLines.slice(0, Math.min(4, allLines.length)).map((_, i) => i));
    }
  }, [nowPlaying?.videoId, allLines.length]);

  if (!open || !nowPlaying) return null;

  const activeLines = useMemo(() => {
    if (allLines.length === 0) return [nowPlaying.title, nowPlaying.artist];
    const sorted = [...selectedIdx].filter((i) => i >= 0 && i < allLines.length).sort((a, b) => a - b);
    const base = sorted.length > 0 ? sorted.map((i) => allLines[i]!) : allLines.slice(0, 4);
    if (!cfg.quoteMarks) return base;
    return base.map((t, i) => {
      if (base.length === 1) return `“${t}”`;
      if (i === 0) return `“${t}`;
      if (i === base.length - 1) return `${t}”`;
      return t;
    });
  }, [allLines, selectedIdx, nowPlaying.title, nowPlaying.artist, cfg.quoteMarks]);

  const pal = paletteForTheme(cfg.theme, cfg.customBg);
  const aspectRatioClass =
    cfg.aspect === 'square' ? 'aspect-square' : cfg.aspect === 'story' ? 'aspect-[9/16]' : 'aspect-[3/4]';

  const startDrag = (
    e: React.PointerEvent,
    onMoveFrac: (dxFrac: number, dyFrac: number) => void,
    onPick: () => void,
  ) => {
    e.stopPropagation();
    onPick();
    const box = stageRef.current?.getBoundingClientRect();
    if (!box || box.width <= 0 || box.height <= 0) return;
    let lastX = e.clientX;
    let lastY = e.clientY;
    const handleMove = (ev: PointerEvent) => {
      const dx = (ev.clientX - lastX) / box.width;
      const dy = (ev.clientY - lastY) / box.height;
      lastX = ev.clientX;
      lastY = ev.clientY;
      onMoveFrac(dx, dy);
    };
    const handleUp = () => {
      window.removeEventListener('pointermove', handleMove);
      window.removeEventListener('pointerup', handleUp);
    };
    window.addEventListener('pointermove', handleMove);
    window.addEventListener('pointerup', handleUp);
  };

  const renderPngBlob = async (): Promise<Blob | null> => {
    const w = 1080;
    const h = cfg.aspect === 'square' ? 1080 : cfg.aspect === 'story' ? 1920 : 1440;
    const canvas = document.createElement('canvas');
    canvas.width = w;
    canvas.height = h;
    const ctx = canvas.getContext('2d');
    if (!ctx) return null;

    const grad = ctx.createLinearGradient(0, 0, w, h);
    grad.addColorStop(0, pal.start);
    grad.addColorStop(1, pal.end);
    ctx.fillStyle = grad;
    ctx.fillRect(0, 0, w, h);

    if (cfg.showHeader) {
      const hs = cfg.headerScale;
      const hx = cfg.headerX * w;
      const hy = cfg.headerY * h;
      const coverSize = 104 * hs;
      let textX = hx;
      if (cfg.showArt && nowPlaying.artworkUrl) {
        try {
          const img = new Image();
          img.crossOrigin = 'anonymous';
          await new Promise<void>((res, rej) => {
            img.onload = () => res();
            img.onerror = () => rej();
            img.src = nowPlaying.artworkUrl!;
          });
          ctx.save();
          ctx.beginPath();
          ctx.roundRect(hx, hy, coverSize, coverSize, 22 * hs);
          ctx.clip();
          ctx.drawImage(img, hx, hy, coverSize, coverSize);
          ctx.restore();
        } catch {
          ctx.fillStyle = 'rgba(255,255,255,0.16)';
          ctx.fillRect(hx, hy, coverSize, coverSize);
        }
        textX += coverSize + 24 * hs;
      }
      ctx.fillStyle = pal.ink;
      ctx.font = `700 ${Math.round(32 * hs)}px system-ui, sans-serif`;
      ctx.fillText(nowPlaying.title.slice(0, 32), textX, hy + 44 * hs);
      ctx.fillStyle = pal.subInk;
      ctx.font = `500 ${Math.round(25 * hs)}px system-ui, sans-serif`;
      ctx.fillText(nowPlaying.artist.slice(0, 36), textX, hy + 82 * hs);
    }

    const fontPx = Math.round(46 * cfg.lyricScale);
    const fontFamily = cfg.font === 'serif' ? 'Georgia, serif' : cfg.font === 'mono' ? 'monospace' : 'system-ui, sans-serif';
    ctx.font = `700 ${fontPx}px ${fontFamily}`;
    ctx.textAlign = cfg.align;
    const lx = cfg.lyricX * w;
    const ly = cfg.lyricY * h;
    const maxW = w * 0.82;

    const wrapped: string[] = [];
    for (const line of activeLines) {
      const words = line.split(' ');
      let curr = '';
      for (const word of words) {
        const test = curr ? `${curr} ${word}` : word;
        if (ctx.measureText(test).width > maxW && curr) {
          wrapped.push(curr);
          curr = word;
        } else curr = test;
      }
      if (curr) wrapped.push(curr);
    }

    if (cfg.lyricPillBg) {
      const blockH = wrapped.length * (fontPx * 1.28) + 44;
      const boxX = cfg.align === 'center' ? lx - maxW / 2 : cfg.align === 'right' ? lx - maxW : lx - 24;
      ctx.fillStyle = pal.light ? 'rgba(0,0,0,0.12)' : 'rgba(255,255,255,0.14)';
      ctx.beginPath();
      ctx.roundRect(Math.max(24, boxX), ly - 24, Math.min(w - 48, maxW + 48), blockH, 32);
      ctx.fill();
    }

    ctx.fillStyle = pal.ink;
    wrapped.forEach((line, idx) => {
      ctx.fillText(line, lx, ly + idx * (fontPx * 1.28) + fontPx * 0.85);
    });

    for (const t of cfg.customTexts) {
      ctx.save();
      ctx.translate(t.xFrac * w, t.yFrac * h);
      ctx.rotate((t.rotation * Math.PI) / 180);
      const sz = Math.round(34 * t.scale);
      ctx.font = `700 ${sz}px ${fontFamily}`;
      ctx.textAlign = 'center';
      const tw = ctx.measureText(t.text).width;
      if (t.pillBg) {
        ctx.fillStyle = pal.light ? 'rgba(255,255,255,0.88)' : 'rgba(20,20,24,0.82)';
        ctx.beginPath();
        ctx.roundRect(-tw / 2 - 22, -sz * 0.8, tw + 44, sz * 1.4, 999);
        ctx.fill();
      }
      ctx.fillStyle = pal.ink;
      ctx.fillText(t.text, 0, sz * 0.22);
      ctx.restore();
    }

    for (const st of cfg.stickers) {
      ctx.save();
      ctx.translate(st.xFrac * w, st.yFrac * h);
      ctx.rotate((st.rotation * Math.PI) / 180);
      if (st.isBadge) {
        const bPx = Math.round(24 * st.scale);
        ctx.font = `800 ${bPx}px system-ui, sans-serif`;
        ctx.textAlign = 'center';
        const tw = ctx.measureText(st.content).width;
        ctx.fillStyle = '#8b5cf6';
        ctx.beginPath();
        ctx.roundRect(-tw / 2 - 20, -bPx * 0.85, tw + 40, bPx * 1.5, 999);
        ctx.fill();
        ctx.fillStyle = '#ffffff';
        ctx.fillText(st.content, 0, bPx * 0.18);
      } else {
        ctx.font = `${Math.round(82 * st.scale)}px system-ui, sans-serif`;
        ctx.textAlign = 'center';
        ctx.fillText(st.content, 0, 28 * st.scale);
      }
      ctx.restore();
    }

    if (cfg.showFooter) {
      ctx.textAlign = 'left';
      ctx.fillStyle = pal.subInk;
      ctx.font = '700 30px system-ui, sans-serif';
      ctx.fillText('Hush Music', w * 0.07, h - w * 0.055);
    }

    return new Promise((resolve) => canvas.toBlob((b) => resolve(b), 'image/png'));
  };

  const handleSaveOrShare = async (shareMode: boolean) => {
    setExporting(true);
    try {
      const blob = await renderPngBlob();
      if (!blob) return;
      const filename = `${nowPlaying.title.replace(/[^\w\s-]/g, '').trim() || 'hush-lyrics'}.png`;
      if (shareMode && navigator.share) {
        const file = new File([blob], filename, { type: 'image/png' });
        if (navigator.canShare?.({ files: [file] })) {
          await navigator.share({ files: [file], title: `${nowPlaying.title} — Hush Music` });
          return;
        }
      }
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = filename;
      document.body.appendChild(a);
      a.click();
      a.remove();
      setTimeout(() => URL.revokeObjectURL(url), 4000);
    } finally {
      setExporting(false);
    }
  };

  const fontClass =
    cfg.font === 'serif' ? 'font-serif' : cfg.font === 'mono' ? 'font-mono' : 'font-sans';

  const activeText = selection.kind === 'text' ? cfg.customTexts.find((t) => t.id === selection.id) : null;
  const activeSticker = selection.kind === 'sticker' ? cfg.stickers.find((s) => s.id === selection.id) : null;

  return (
    <div
      className="fixed inset-0 z-[2100] flex flex-col bg-[#0b0c10] text-white pt-[env(safe-area-inset-top)] pb-[env(safe-area-inset-bottom)]"
      role="dialog"
      aria-modal="true"
      aria-label="Lyric Card Customizer Studio"
    >
      {/* Top Studio Header */}
      <div className="flex items-center justify-between px-4 py-2.5 border-b border-white/10">
        <div className="flex items-center gap-2.5">
          <button
            type="button"
            onClick={() => setOpen(false)}
            aria-label="Close Studio"
            className="grid size-9 place-items-center rounded-full bg-white/10 hover:bg-white/20"
          >
            <X size={18} />
          </button>
          <div>
            <p className="text-sm font-bold leading-tight">Lyric Card Studio</p>
            <p className="text-[11px] text-white/55">Drag header, lyrics, text &amp; stickers</p>
          </div>
        </div>
        <div className="flex items-center gap-1.5">
          <button
            type="button"
            onClick={() => {
              setCfg(DEFAULT_CFG);
              setSelection({ kind: 'lyrics' });
            }}
            aria-label="Reset Card"
            className="grid size-8 place-items-center rounded-full bg-white/10 hover:bg-white/20"
          >
            <RefreshCw size={15} />
          </button>
          <button
            type="button"
            disabled={exporting}
            onClick={() => void handleSaveOrShare(false)}
            className="inline-flex items-center gap-1 rounded-full bg-white/12 hover:bg-white/20 px-3 py-1.5 text-xs font-bold"
          >
            <Download size={14} />
            <span>Save</span>
          </button>
          <button
            type="button"
            disabled={exporting}
            onClick={() => void handleSaveOrShare(true)}
            className="inline-flex items-center gap-1 rounded-full bg-[#d0bcff] text-[#381e72] hover:bg-[#e8def8] px-3 py-1.5 text-xs font-bold"
          >
            <Share2 size={14} />
            <span>Share</span>
          </button>
        </div>
      </div>

      {/* Main Split Stage (Canvas Top + Inspector Bottom) */}
      <div className="flex-1 min-h-0 flex flex-col lg:flex-row">
        {/* Interactive Canvas */}
        <div className="flex-1 min-h-0 flex items-center justify-center p-4 overflow-hidden">
          <div
            ref={stageRef}
            onClick={() => setSelection({ kind: 'none' })}
            className={`relative h-full max-h-[420px] lg:max-h-[540px] ${aspectRatioClass} rounded-[24px] overflow-hidden shadow-2xl border border-white/15 select-none touch-none`}
            style={{ background: `linear-gradient(155deg, ${pal.start}, ${pal.end})`, color: pal.ink }}
          >
            {/* Header Block */}
            {cfg.showHeader && (
              <div
                onPointerDown={(e) =>
                  startDrag(
                    e,
                    (dx, dy) =>
                      setCfg((c) => ({
                        ...c,
                        headerX: Math.min(0.84, Math.max(0.03, c.headerX + dx)),
                        headerY: Math.min(0.86, Math.max(0.03, c.headerY + dy)),
                      })),
                    () => setSelection({ kind: 'header' }),
                  )
                }
                style={{
                  left: `${cfg.headerX * 100}%`,
                  top: `${cfg.headerY * 100}%`,
                  transform: `scale(${cfg.headerScale})`,
                  transformOrigin: 'top left',
                }}
                className={`absolute flex items-center gap-2.5 p-1 rounded-xl cursor-grab active:cursor-grabbing ${
                  selection.kind === 'header' ? 'ring-1 ring-white' : ''
                }`}
              >
                {cfg.showArt && nowPlaying.artworkUrl && (
                  <img src={nowPlaying.artworkUrl} alt="" className="size-10 rounded-xl object-cover shadow" />
                )}
                <div className="min-w-0 max-w-[170px]">
                  <p className="text-xs font-bold truncate" style={{ color: pal.ink }}>
                    {nowPlaying.title}
                  </p>
                  <p className="text-[10px] truncate" style={{ color: pal.subInk }}>
                    {nowPlaying.artist}
                  </p>
                </div>
              </div>
            )}

            {/* Draggable Lyric Block */}
            <div
              onPointerDown={(e) =>
                startDrag(
                  e,
                  (dx, dy) =>
                    setCfg((c) => ({
                      ...c,
                      lyricX: Math.min(0.92, Math.max(0.04, c.lyricX + dx)),
                      lyricY: Math.min(0.88, Math.max(0.05, c.lyricY + dy)),
                    })),
                  () => setSelection({ kind: 'lyrics' }),
                )
              }
              style={{
                left: `${cfg.lyricX * 100}%`,
                top: `${cfg.lyricY * 100}%`,
                transform: `${
                  cfg.align === 'center' ? 'translateX(-50%)' : cfg.align === 'right' ? 'translateX(-100%)' : ''
                } scale(${cfg.lyricScale})`,
                transformOrigin: cfg.align === 'center' ? 'top center' : cfg.align === 'right' ? 'top right' : 'top left',
                textAlign: cfg.align,
                color: pal.ink,
              }}
              className={`absolute w-[82%] p-2 rounded-2xl cursor-grab active:cursor-grabbing ${fontClass} ${
                cfg.lyricPillBg ? (pal.light ? 'bg-black/12' : 'bg-white/14') : ''
              } ${selection.kind === 'lyrics' ? 'ring-1 ring-white' : ''}`}
            >
              {activeLines.map((line, idx) => (
                <p key={idx} className="text-sm sm:text-base font-bold leading-snug">
                  {line}
                </p>
              ))}
            </div>

            {/* Draggable Custom Texts */}
            {cfg.customTexts.map((t) => (
              <div
                key={t.id}
                onPointerDown={(e) =>
                  startDrag(
                    e,
                    (dx, dy) =>
                      setCfg((c) => ({
                        ...c,
                        customTexts: c.customTexts.map((item) =>
                          item.id === t.id
                            ? {
                                ...item,
                                xFrac: Math.min(0.94, Math.max(0.06, item.xFrac + dx)),
                                yFrac: Math.min(0.94, Math.max(0.06, item.yFrac + dy)),
                              }
                            : item,
                        ),
                      })),
                    () => setSelection({ kind: 'text', id: t.id }),
                  )
                }
                style={{
                  left: `${t.xFrac * 100}%`,
                  top: `${t.yFrac * 100}%`,
                  transform: `translate(-50%, -50%) scale(${t.scale}) rotate(${t.rotation}deg)`,
                }}
                className={`absolute cursor-grab active:cursor-grabbing ${fontClass} ${
                  t.pillBg ? 'rounded-full bg-black/75 px-3 py-1 text-white' : 'px-1.5 py-0.5'
                } ${selection.kind === 'text' && selection.id === t.id ? 'ring-1 ring-white' : ''}`}
              >
                <span className="text-xs font-bold whitespace-nowrap">{t.text}</span>
              </div>
            ))}

            {/* Draggable Stickers & Stamps */}
            {cfg.stickers.map((st) => (
              <div
                key={st.id}
                onPointerDown={(e) =>
                  startDrag(
                    e,
                    (dx, dy) =>
                      setCfg((c) => ({
                        ...c,
                        stickers: c.stickers.map((item) =>
                          item.id === st.id
                            ? {
                                ...item,
                                xFrac: Math.min(0.95, Math.max(0.05, item.xFrac + dx)),
                                yFrac: Math.min(0.95, Math.max(0.05, item.yFrac + dy)),
                              }
                            : item,
                        ),
                      })),
                    () => setSelection({ kind: 'sticker', id: st.id }),
                  )
                }
                style={{
                  left: `${st.xFrac * 100}%`,
                  top: `${st.yFrac * 100}%`,
                  transform: `translate(-50%, -50%) scale(${st.scale}) rotate(${st.rotation}deg)`,
                }}
                className={`absolute cursor-grab active:cursor-grabbing ${
                  selection.kind === 'sticker' && selection.id === st.id ? 'ring-1 ring-white rounded-xl' : ''
                }`}
              >
                {st.isBadge ? (
                  <span className="inline-block rounded-full bg-violet-500 border border-white/50 px-2.5 py-0.5 text-[9px] font-extrabold tracking-wider text-white whitespace-nowrap">
                    {st.content}
                  </span>
                ) : (
                  <span className="text-2xl leading-none">{st.content}</span>
                )}
              </div>
            ))}

            {cfg.showFooter && (
              <span className="pointer-events-none absolute left-4 bottom-3 text-[10px] font-bold" style={{ color: pal.subInk }}>
                Hush Music
              </span>
            )}
          </div>
        </div>

        {/* Inspector Drawer */}
        <div className="lg:w-[390px] bg-[#15161d] border-t lg:border-t-0 lg:border-l border-white/10 flex flex-col max-h-[46vh] lg:max-h-full">
          {selection.kind !== 'none' && (
            <div className="flex items-center gap-2 px-4 py-2 bg-white/5 border-b border-white/10 text-xs">
              <span className="font-bold capitalize text-[#d0bcff] flex-1 truncate">
                {selection.kind === 'header'
                  ? 'Song Header'
                  : selection.kind === 'lyrics'
                    ? 'Lyric Block'
                    : activeText
                      ? `Text: ${activeText.text}`
                      : `Sticker: ${activeSticker?.content ?? ''}`}
              </span>
              <input
                type="range"
                min={0.6}
                max={1.9}
                step={0.05}
                value={
                  selection.kind === 'header'
                    ? cfg.headerScale
                    : selection.kind === 'lyrics'
                      ? cfg.lyricScale
                      : activeText?.scale ?? activeSticker?.scale ?? 1
                }
                onChange={(e) => {
                  const val = parseFloat(e.target.value);
                  setCfg((c) => {
                    if (selection.kind === 'header') return { ...c, headerScale: val };
                    if (selection.kind === 'lyrics') return { ...c, lyricScale: val };
                    if (selection.kind === 'text')
                      return { ...c, customTexts: c.customTexts.map((t) => (t.id === selection.id ? { ...t, scale: val } : t)) };
                    return { ...c, stickers: c.stickers.map((s) => (s.id === selection.id ? { ...s, scale: val } : s)) };
                  });
                }}
                className="w-20 accent-[#d0bcff]"
              />
              {(selection.kind === 'text' || selection.kind === 'sticker') && (
                <button
                  type="button"
                  onClick={() => {
                    setCfg((c) => ({
                      ...c,
                      customTexts: c.customTexts.filter((t) => selection.kind !== 'text' || t.id !== selection.id),
                      stickers: c.stickers.filter((s) => selection.kind !== 'sticker' || s.id !== selection.id),
                    }));
                    setSelection({ kind: 'none' });
                  }}
                  aria-label="Remove item"
                  className="text-red-400 hover:text-red-300"
                >
                  <Trash2 size={15} />
                </button>
              )}
            </div>
          )}

          {/* Inspector Tabs */}
          <div className="flex gap-1.5 px-3 py-2 border-b border-white/10">
            {(['lyrics', 'style', 'text', 'stickers'] as const).map((id) => (
              <button
                key={id}
                type="button"
                onClick={() => setTab(id)}
                className={`flex-1 rounded-xl py-1.5 text-xs font-bold capitalize transition-colors ${
                  tab === id ? 'bg-[#d0bcff] text-[#381e72]' : 'bg-white/8 text-white/75 hover:bg-white/12'
                }`}
              >
                {id}
              </button>
            ))}
          </div>

          <div className="flex-1 overflow-y-auto p-3.5 space-y-3 text-xs">
            {tab === 'lyrics' && (
              <>
                <div className="flex items-center gap-2">
                  {([
                    ['left', AlignLeft],
                    ['center', AlignCenter],
                    ['right', AlignRight],
                  ] as const).map(([a, Icon]) => (
                    <button
                      key={a}
                      type="button"
                      onClick={() => setCfg((c) => ({ ...c, align: a }))}
                      className={`grid size-8 place-items-center rounded-lg ${
                        cfg.align === a ? 'bg-[#d0bcff] text-[#381e72]' : 'bg-white/10'
                      }`}
                    >
                      <Icon size={15} />
                    </button>
                  ))}
                  <button
                    type="button"
                    onClick={() => setCfg((c) => ({ ...c, quoteMarks: !c.quoteMarks }))}
                    className={`rounded-lg px-2.5 py-1.5 font-bold ${cfg.quoteMarks ? 'bg-[#d0bcff] text-[#381e72]' : 'bg-white/10'}`}
                  >
                    Quotes
                  </button>
                  <button
                    type="button"
                    onClick={() => setCfg((c) => ({ ...c, lyricPillBg: !c.lyricPillBg }))}
                    className={`rounded-lg px-2.5 py-1.5 font-bold ${cfg.lyricPillBg ? 'bg-[#d0bcff] text-[#381e72]' : 'bg-white/10'}`}
                  >
                    Backdrop
                  </button>
                </div>
                <div className="flex gap-1.5">
                  {(['sans', 'serif', 'mono', 'poster'] as const).map((f) => (
                    <button
                      key={f}
                      type="button"
                      onClick={() => setCfg((c) => ({ ...c, font: f }))}
                      className={`rounded-lg px-3 py-1.5 font-bold capitalize ${
                        cfg.font === f ? 'bg-[#d0bcff] text-[#381e72]' : 'bg-white/10'
                      }`}
                    >
                      {f}
                    </button>
                  ))}
                </div>
                <div className="space-y-1.5">
                  {allLines.map((line, i) => {
                    const active = selectedIdx.includes(i);
                    return (
                      <button
                        key={i}
                        type="button"
                        onClick={() =>
                          setSelectedIdx((prev) =>
                            active && prev.length > 1 ? prev.filter((x) => x !== i) : [...new Set([...prev, i])],
                          )
                        }
                        className={`w-full flex items-center gap-2 rounded-xl px-2.5 py-2 text-left ${
                          active ? 'bg-[#d0bcff]/20 text-white' : 'bg-white/6 text-white/70'
                        }`}
                      >
                        <Check size={14} className={active ? 'text-[#d0bcff]' : 'opacity-20'} />
                        <span className="truncate">{line}</span>
                      </button>
                    );
                  })}
                </div>
              </>
            )}

            {tab === 'style' && (
              <>
                <div className="flex gap-1.5">
                  {([
                    ['portrait', '3:4 Card'],
                    ['square', '1:1 Square'],
                    ['story', '9:16 Story'],
                  ] as const).map(([a, lbl]) => (
                    <button
                      key={a}
                      type="button"
                      onClick={() => setCfg((c) => ({ ...c, aspect: a }))}
                      className={`flex-1 rounded-xl py-1.5 font-bold ${
                        cfg.aspect === a ? 'bg-[#d0bcff] text-[#381e72]' : 'bg-white/10'
                      }`}
                    >
                      {lbl}
                    </button>
                  ))}
                </div>
                <div className="grid grid-cols-3 gap-1.5">
                  {([
                    ['album', 'Album'],
                    ['app', 'Hush Theme'],
                    ['midnight', 'Midnight'],
                    ['paper', 'Paper'],
                    ['neon', 'Neon Mesh'],
                    ['custom', 'Custom Tint'],
                  ] as const).map(([t, lbl]) => (
                    <button
                      key={t}
                      type="button"
                      onClick={() => setCfg((c) => ({ ...c, theme: t }))}
                      className={`rounded-xl py-2 font-bold ${cfg.theme === t ? 'bg-[#d0bcff] text-[#381e72]' : 'bg-white/10'}`}
                    >
                      {lbl}
                    </button>
                  ))}
                </div>
                {cfg.theme === 'custom' && (
                  <div className="flex gap-2">
                    {SWATCHES.map((sw) => (
                      <button
                        key={sw}
                        type="button"
                        onClick={() => setCfg((c) => ({ ...c, customBg: sw }))}
                        className="size-7 rounded-full border-2 border-white/70"
                        style={{ backgroundColor: sw }}
                      />
                    ))}
                  </div>
                )}
                <div className="flex gap-2 flex-wrap">
                  <button
                    type="button"
                    onClick={() => setCfg((c) => ({ ...c, showHeader: !c.showHeader }))}
                    className={`rounded-lg px-3 py-1.5 font-bold ${cfg.showHeader ? 'bg-[#d0bcff] text-[#381e72]' : 'bg-white/10'}`}
                  >
                    Show Header
                  </button>
                  <button
                    type="button"
                    onClick={() => setCfg((c) => ({ ...c, showArt: !c.showArt }))}
                    className={`rounded-lg px-3 py-1.5 font-bold ${cfg.showArt ? 'bg-[#d0bcff] text-[#381e72]' : 'bg-white/10'}`}
                  >
                    Album Art
                  </button>
                  <button
                    type="button"
                    onClick={() => setCfg((c) => ({ ...c, showFooter: !c.showFooter }))}
                    className={`rounded-lg px-3 py-1.5 font-bold ${cfg.showFooter ? 'bg-[#d0bcff] text-[#381e72]' : 'bg-white/10'}`}
                  >
                    Hush Watermark
                  </button>
                </div>
              </>
            )}

            {tab === 'text' && (
              <>
                <div className="flex gap-2">
                  <input
                    value={draftNote}
                    onChange={(e) => setDraftNote(e.target.value)}
                    placeholder="Type text, @handle, quote..."
                    className="flex-1 rounded-xl bg-white/10 px-3 py-2 text-white outline-none placeholder:text-white/40"
                  />
                  <button
                    type="button"
                    onClick={() => setDraftPill((p) => !p)}
                    className={`rounded-xl px-2.5 font-bold ${draftPill ? 'bg-[#d0bcff] text-[#381e72]' : 'bg-white/10'}`}
                  >
                    Pill
                  </button>
                  <button
                    type="button"
                    onClick={() => {
                      const clean = draftNote.trim();
                      if (!clean) return;
                      const id = `txt_${Date.now()}`;
                      setCfg((c) => ({
                        ...c,
                        customTexts: [
                          ...c.customTexts,
                          { id, text: clean, xFrac: 0.5, yFrac: 0.75, scale: 1, rotation: 0, pillBg: draftPill },
                        ],
                      }));
                      setSelection({ kind: 'text', id });
                      setDraftNote('');
                    }}
                    className="rounded-xl bg-[#d0bcff] px-3 font-bold text-[#381e72]"
                  >
                    Add
                  </button>
                </div>
              </>
            )}

            {tab === 'stickers' && (
              <>
                <div className="flex gap-1.5 flex-wrap">
                  {BADGES.map((b) => (
                    <button
                      key={b}
                      type="button"
                      onClick={() => {
                        const id = `st_${Date.now()}_${Math.random()}`;
                        setCfg((c) => ({
                          ...c,
                          stickers: [
                            ...c.stickers,
                            { id, content: b, isBadge: true, xFrac: 0.7, yFrac: 0.14, scale: 1, rotation: -6 },
                          ],
                        }));
                        setSelection({ kind: 'sticker', id });
                      }}
                      className="rounded-full bg-violet-500/25 border border-violet-400/50 px-2.5 py-1 text-[10px] font-bold"
                    >
                      + {b}
                    </button>
                  ))}
                </div>
                <div className="grid grid-cols-5 gap-1.5">
                  {EMOJIS.map((em) => (
                    <button
                      key={em}
                      type="button"
                      onClick={() => {
                        const id = `st_${Date.now()}_${Math.random()}`;
                        setCfg((c) => ({
                          ...c,
                          stickers: [
                            ...c.stickers,
                            { id, content: em, isBadge: false, xFrac: 0.78, yFrac: 0.2, scale: 1, rotation: 0 },
                          ],
                        }));
                        setSelection({ kind: 'sticker', id });
                      }}
                      className="rounded-xl bg-white/10 hover:bg-white/20 py-2 text-lg"
                    >
                      {em}
                    </button>
                  ))}
                </div>
              </>
            )}
          </div>
        </div>
      </div>
    </div>
  );
}
