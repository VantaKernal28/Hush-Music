import { create } from 'zustand';
import type { Track } from '@/data/music/types';
import { ensureWebAudioGraph, getAudio, getSpareAudio, getSpareEngine, usePlayer } from '@/state/player';
import type { AutomixGraph } from '@/playback/automix';

export interface DjPreset {
  id: string;
  name: string;
  speed: number;
  pitchLock: boolean;
  filter: number;
  echoSend: number;
  crossfadeSec: number;
  description: string;
}

export const DJ_PRESETS: DjPreset[] = [
  { id: 'orig', name: 'Original', speed: 1.0, pitchLock: true, filter: 0, echoSend: 0, crossfadeSec: 0, description: 'Studio flat' },
  { id: 'automix_club', name: 'Automix Club', speed: 1.06, pitchLock: true, filter: 0, echoSend: 0.14, crossfadeSec: 6, description: 'Spotify club groove' },
  { id: 'slow_rev', name: 'Slowed + Reverb', speed: 0.85, pitchLock: false, filter: -0.18, echoSend: 0.48, crossfadeSec: 4, description: 'Deep mellow haze' },
  { id: 'nightcore', name: 'Nightcore', speed: 1.24, pitchLock: false, filter: 0.12, echoSend: 0, crossfadeSec: 0, description: 'High-energy lift' },
  { id: 'bass_boost', name: 'Bass Drop', speed: 1.0, pitchLock: true, filter: -0.34, echoSend: 0.16, crossfadeSec: 0, description: 'Warm punchy low-end' },
  { id: 'vaporwave', name: 'Vaporwave', speed: 0.8, pitchLock: false, filter: -0.25, echoSend: 0.56, crossfadeSec: 5, description: 'Dreamy tape echo' },
];

interface DjState {
  activePresetId: string;
  speed: number;
  pitchLock: boolean;
  filter: number;
  echoSend: number;
  reverse: boolean;
  reverseRate: number;
  scratchRate: number;
  crossfader: number;
  deckAVolume: number;
  deckBVolume: number;
  deckBSpeed: number;
  secondTrack: Track | null;
  secondPlaying: boolean;
  secondLoading: boolean;
  hotCues: (number | null)[];
  sleepTimerEndAt: number | null;
  sleepAfterTrack: boolean;

  initAudio: () => Promise<void>;
  applyPreset: (preset: DjPreset) => void;
  setSpeed: (speed: number) => void;
  setPitchLock: (locked: boolean) => void;
  setFilter: (val: number) => void;
  setEchoSend: (val: number) => void;
  setReverse: (enabled: boolean, rate?: number) => void;
  setScratchRate: (mult: number) => void;
  setCrossfader: (val: number) => void;
  setDeckAVolume: (vol: number) => void;
  setDeckBVolume: (vol: number) => void;
  setDeckBSpeed: (speed: number) => void;
  loadSecondTrack: (track: Track | null) => Promise<void>;
  toggleSecondPlay: () => Promise<void>;
  setHotCue: (index: number) => void;
  clearHotCue: (index: number) => void;
  setSleepTimerMinutes: (minutes: number | null) => void;
  setSleepAfterTrack: (after: boolean) => void;
  resetAll: () => void;
}

// Live Web Audio FX Chain attached once onto AutomixGraph's master bus.
interface LiveFxNodes {
  ctx: AudioContext;
  delay: DelayNode;
  feedback: GainNode;
  wetGain: GainNode;
  dryGain: GainNode;
  reverseNode: ScriptProcessorNode | null;
  ringL: Float32Array;
  ringR: Float32Array;
  ringFrames: number;
  writeIdx: number;
  captured: number;
  revPos: number;
  revMix: number;
  wasRev: boolean;
}

let fx: LiveFxNodes | null = null;
let boundGraph: AutomixGraph | null = null;
let sleepTimerHandle: ReturnType<typeof setTimeout> | null = null;

function ensureMasterFxChain(graph: AutomixGraph): LiveFxNodes {
  if (fx && boundGraph === graph) return fx;
  boundGraph = graph;
  const ctx = graph.ctx;
  const delay = new DelayNode(ctx, { maxDelayTime: 1.5, delayTime: 0.32 });
  const feedback = new GainNode(ctx, { gain: 0.42 });
  const echoFilter = new BiquadFilterNode(ctx, { type: 'lowpass', frequency: 3200 });
  const wetGain = new GainNode(ctx, { gain: 0 });
  const dryGain = new GainNode(ctx, { gain: 1 });

  // Disconnect master -> destination once to splice the DJ FX chain in cleanly.
  try {
    graph.master.disconnect(ctx.destination);
  } catch {
    // Already disconnected or first setup.
  }

  const ringSeconds = 10;
  const ringFrames = Math.max(44100 * ringSeconds, Math.round((ctx.sampleRate || 44100) * ringSeconds));
  const ringL = new Float32Array(ringFrames);
  const ringR = new Float32Array(ringFrames);

  const nodeState: LiveFxNodes = {
    ctx,
    delay,
    feedback,
    wetGain,
    dryGain,
    reverseNode: null,
    ringL,
    ringR,
    ringFrames,
    writeIdx: 0,
    captured: 0,
    revPos: 0,
    revMix: 0,
    wasRev: false,
  };

  if (typeof ctx.createScriptProcessor === 'function') {
    const outSum = new GainNode(ctx, { gain: 1 });
    graph.master.connect(dryGain).connect(outSum);
    graph.master.connect(delay).connect(echoFilter).connect(wetGain).connect(outSum);
    delay.connect(echoFilter);
    echoFilter.connect(feedback).connect(delay);

    const reverseNode = ctx.createScriptProcessor(2048, 2, 2);
    reverseNode.onaudioprocess = (ev) => {
      const inL = ev.inputBuffer.getChannelData(0);
      const inR = ev.inputBuffer.numberOfChannels > 1 ? ev.inputBuffer.getChannelData(1) : inL;
      const outL = ev.outputBuffer.getChannelData(0);
      const outR = ev.outputBuffer.numberOfChannels > 1 ? ev.outputBuffer.getChannelData(1) : outL;
      const st = useDjStudio.getState();
      const targetRev = st.reverse && nodeState.captured > 64;
      if (targetRev && !nodeState.wasRev) {
        nodeState.revPos = (nodeState.writeIdx - 1 + ringFrames) % ringFrames;
      }
      nodeState.wasRev = targetRev;
      const step = Math.max(0.25, Math.min(2.5, st.reverseRate));
      const mixStep = targetRev ? 1 / 256 : -1 / 256;

      for (let i = 0; i < inL.length; i++) {
        if (!targetRev) {
          ringL[nodeState.writeIdx] = inL[i] ?? 0;
          ringR[nodeState.writeIdx] = inR[i] ?? 0;
          nodeState.writeIdx = (nodeState.writeIdx + 1) % ringFrames;
          if (nodeState.captured < ringFrames) nodeState.captured++;
        }
        nodeState.revMix = Math.max(0, Math.min(1, nodeState.revMix + mixStep));
        if (nodeState.revMix > 0 && nodeState.captured > 4) {
          const i0 = Math.floor(nodeState.revPos) % ringFrames;
          const idx0 = i0 < 0 ? i0 + ringFrames : i0;
          const idx1 = (idx0 - 1 + ringFrames) % ringFrames;
          const frac = nodeState.revPos - Math.floor(nodeState.revPos);
          const sL = (ringL[idx0] ?? 0) * (1 - frac) + (ringL[idx1] ?? 0) * frac;
          const sR = (ringR[idx0] ?? 0) * (1 - frac) + (ringR[idx1] ?? 0) * frac;
          const wet = nodeState.revMix;
          const dry = 1 - wet;
          outL[i] = (inL[i] ?? 0) * dry + sL * wet;
          outR[i] = (inR[i] ?? 0) * dry + sR * wet;
          nodeState.revPos -= step;
          while (nodeState.revPos < 0) nodeState.revPos += ringFrames;
        } else {
          outL[i] = inL[i] ?? 0;
          outR[i] = inR[i] ?? 0;
        }
      }
    };
    nodeState.reverseNode = reverseNode;
    outSum.connect(reverseNode).connect(ctx.destination);
  } else {
    graph.master.connect(dryGain).connect(ctx.destination);
    graph.master.connect(delay).connect(echoFilter).connect(wetGain).connect(ctx.destination);
    delay.connect(echoFilter);
    echoFilter.connect(feedback).connect(delay);
  }

  fx = nodeState;
  return fx;
}

function syncAudioParams() {
  const s = useDjStudio.getState();
  const primary = getAudio();
  if (primary) {
    primary.preservesPitch = s.pitchLock;
    primary.playbackRate = Math.max(0.25, Math.min(2.5, s.speed * s.scratchRate));
  }
  const spare = getSpareAudio();
  if (spare) {
    spare.playbackRate = Math.max(0.5, Math.min(1.5, s.deckBSpeed));
  }

  if (boundGraph) {
    const now = boundGraph.ctx.currentTime;
    const frontDeck = boundGraph.decks.find((d) => d.audio === primary) ?? boundGraph.decks[0];
    if (frontDeck) {
      if (s.filter < -0.02) {
        const norm = Math.max(0, Math.min(1, 1 + s.filter));
        const hz = 280 * Math.exp(Math.log(20000 / 280) * norm);
        frontDeck.sweep.lowpass.frequency.setTargetAtTime(hz, now, 0.02);
        frontDeck.sweep.highpass.frequency.setTargetAtTime(20, now, 0.02);
      } else if (s.filter > 0.02) {
        const norm = Math.max(0, Math.min(1, s.filter));
        const hz = 30 * Math.exp(Math.log(2000 / 30) * norm);
        frontDeck.sweep.highpass.frequency.setTargetAtTime(hz, now, 0.02);
        frontDeck.sweep.lowpass.frequency.setTargetAtTime(20000, now, 0.02);
      } else {
        frontDeck.sweep.lowpass.frequency.setTargetAtTime(20000, now, 0.02);
        frontDeck.sweep.highpass.frequency.setTargetAtTime(20, now, 0.02);
      }
      if (s.secondTrack) {
        const x = Math.max(0, Math.min(1, s.crossfader));
        const gainA = s.deckAVolume * (x <= 0.5 ? 1 : Math.cos((x - 0.5) * Math.PI));
        const gainB = s.deckBVolume * (x >= 0.5 ? 1 : Math.sin(x * Math.PI));
        frontDeck.fader.gain.setTargetAtTime(Math.max(0, Math.min(1, gainA)), now, 0.02);
        const backDeck = boundGraph.decks.find((d) => d !== frontDeck);
        if (backDeck) {
          backDeck.fader.gain.setTargetAtTime(Math.max(0, Math.min(1, gainB)), now, 0.02);
        }
      } else {
        frontDeck.fader.gain.setTargetAtTime(s.deckAVolume, now, 0.02);
      }
    }
  }
  if (fx) {
    fx.wetGain.gain.setTargetAtTime(s.echoSend * 0.85, fx.ctx.currentTime, 0.03);
  }
}

export const useDjStudio = create<DjState>()((set, get) => ({
  activePresetId: 'orig',
  speed: 1.0,
  pitchLock: true,
  filter: 0,
  echoSend: 0,
  reverse: false,
  reverseRate: 1.0,
  scratchRate: 1.0,
  crossfader: 0.5,
  deckAVolume: 1.0,
  deckBVolume: 0.7,
  deckBSpeed: 1.0,
  secondTrack: null,
  secondPlaying: false,
  secondLoading: false,
  hotCues: [null, null, null, null],
  sleepTimerEndAt: null,
  sleepAfterTrack: false,

  async initAudio() {
    const graph = await ensureWebAudioGraph();
    if (graph) {
      await graph.ctx.resume().catch(() => {});
      ensureMasterFxChain(graph);
      syncAudioParams();
    }
  },

  applyPreset(preset) {
    set({
      activePresetId: preset.id,
      speed: preset.speed,
      pitchLock: preset.pitchLock,
      filter: preset.filter,
      echoSend: preset.echoSend,
    });
    if (preset.crossfadeSec > 0) {
      usePlayer.getState().setCrossfade(preset.crossfadeSec);
    }
    void get().initAudio();
    syncAudioParams();
  },

  setSpeed(speed) {
    set({ speed: Math.max(0.5, Math.min(1.5, speed)) });
    syncAudioParams();
  },

  setPitchLock(pitchLock) {
    set({ pitchLock });
    syncAudioParams();
  },

  setFilter(filter) {
    set({ filter: Math.max(-1, Math.min(1, filter)) });
    void get().initAudio();
    syncAudioParams();
  },

  setEchoSend(echoSend) {
    set({ echoSend: Math.max(0, Math.min(1, echoSend)) });
    void get().initAudio();
    syncAudioParams();
  },

  setReverse(reverse, rate = 1.0) {
    set({ reverse, reverseRate: Math.max(0.25, Math.min(2.5, rate)) });
    void get().initAudio();
  },

  setScratchRate(scratchRate) {
    set({ scratchRate: Math.max(0.25, Math.min(2.5, scratchRate)) });
    syncAudioParams();
  },

  setCrossfader(crossfader) {
    set({ crossfader: Math.max(0, Math.min(1, crossfader)) });
    syncAudioParams();
  },

  setDeckAVolume(deckAVolume) {
    set({ deckAVolume: Math.max(0, Math.min(1, deckAVolume)) });
    syncAudioParams();
  },

  setDeckBVolume(deckBVolume) {
    set({ deckBVolume: Math.max(0, Math.min(1, deckBVolume)) });
    syncAudioParams();
  },

  setDeckBSpeed(deckBSpeed) {
    set({ deckBSpeed: Math.max(0.5, Math.min(1.5, deckBSpeed)) });
    syncAudioParams();
  },

  async loadSecondTrack(track) {
    await get().initAudio();
    const spareEngine = getSpareEngine();
    const spareAudio = getSpareAudio();
    if (!track) {
      if (spareEngine) await spareEngine.stop().catch(() => {});
      if (spareAudio) spareAudio.pause();
      set({ secondTrack: null, secondPlaying: false, secondLoading: false });
      syncAudioParams();
      return;
    }
    set({ secondTrack: track, secondLoading: true, secondPlaying: false });
    try {
      if (spareEngine) {
        await spareEngine.load(track.videoId, { startSec: 0, autoplay: true });
        if (spareAudio) spareAudio.loop = true;
        set({ secondPlaying: true, secondLoading: false });
        syncAudioParams();
      }
    } catch {
      set({ secondPlaying: false, secondLoading: false });
    }
  },

  async toggleSecondPlay() {
    const spare = getSpareAudio();
    if (!spare) return;
    if (spare.paused) {
      await get().initAudio();
      await spare.play().catch(() => {});
      set({ secondPlaying: !spare.paused });
    } else {
      spare.pause();
      set({ secondPlaying: false });
    }
  },

  setHotCue(index) {
    if (index < 0 || index > 3) return;
    const audio = getAudio();
    if (!audio) return;
    const cues = [...get().hotCues];
    const existing = cues[index];
    if (existing == null) {
      cues[index] = audio.currentTime || 0;
      set({ hotCues: cues });
    } else {
      usePlayer.getState().seek(existing);
    }
  },

  clearHotCue(index) {
    const cues = [...get().hotCues];
    cues[index] = null;
    set({ hotCues: cues });
  },

  setSleepTimerMinutes(minutes) {
    if (sleepTimerHandle) {
      clearTimeout(sleepTimerHandle);
      sleepTimerHandle = null;
    }
    if (!minutes || minutes <= 0) {
      set({ sleepTimerEndAt: null, sleepAfterTrack: false });
      return;
    }
    const endAt = Date.now() + minutes * 60_000;
    set({ sleepTimerEndAt: endAt, sleepAfterTrack: false });
    sleepTimerHandle = setTimeout(() => {
      const a = getAudio();
      if (a && !a.paused) a.pause();
      set({ sleepTimerEndAt: null });
    }, minutes * 60_000);
  },

  setSleepAfterTrack(sleepAfterTrack) {
    if (sleepTimerHandle) {
      clearTimeout(sleepTimerHandle);
      sleepTimerHandle = null;
    }
    set({ sleepAfterTrack, sleepTimerEndAt: null });
  },

  resetAll() {
    void get().loadSecondTrack(null);
    set({
      activePresetId: 'orig',
      speed: 1.0,
      pitchLock: true,
      filter: 0,
      echoSend: 0,
      reverse: false,
      reverseRate: 1.0,
      scratchRate: 1.0,
      crossfader: 0.5,
      deckAVolume: 1.0,
      deckBVolume: 0.7,
      deckBSpeed: 1.0,
      hotCues: [null, null, null, null],
    });
    usePlayer.getState().clearAbLoop();
    syncAudioParams();
  },
}));

/** Encodes recent captured stereo float buffer into a clean downloadable 16-bit WAV clip. */
export function exportRecentBufferWav(filename: string): boolean {
  if (!fx || fx.captured < 1024) return false;
  const sampleRate = fx.ctx.sampleRate || 44100;
  const frames = fx.captured;
  const ringFrames = fx.ringFrames;
  const numChannels = 2;
  const dataBytes = frames * numChannels * 2;
  const buffer = new ArrayBuffer(44 + dataBytes);
  const view = new DataView(buffer);

  const writeStr = (offset: number, str: string) => {
    for (let i = 0; i < str.length; i++) view.setUint8(offset + i, str.charCodeAt(i));
  };
  writeStr(0, 'RIFF');
  view.setUint32(4, 36 + dataBytes, true);
  writeStr(8, 'WAVE');
  writeStr(12, 'fmt ');
  view.setUint32(16, 16, true);
  view.setUint16(20, 1, true);
  view.setUint16(22, numChannels, true);
  view.setUint32(24, sampleRate, true);
  view.setUint32(28, sampleRate * numChannels * 2, true);
  view.setUint16(32, numChannels * 2, true);
  view.setUint16(34, 16, true);
  writeStr(36, 'data');
  view.setUint32(40, dataBytes, true);

  let pos = 44;
  const rev = useDjStudio.getState().reverse;
  const start = (fx.writeIdx - frames + ringFrames) % ringFrames;
  for (let i = 0; i < frames; i++) {
    const idx = rev ? (fx.writeIdx - 1 - i + ringFrames) % ringFrames : (start + i) % ringFrames;
    const l = Math.max(-1, Math.min(1, fx.ringL[idx] ?? 0));
    const r = Math.max(-1, Math.min(1, fx.ringR[idx] ?? 0));
    view.setInt16(pos, Math.round(l * 32767), true);
    view.setInt16(pos + 2, Math.round(r * 32767), true);
    pos += 4;
  }

  const blob = new Blob([buffer], { type: 'audio/wav' });
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = filename.endsWith('.wav') ? filename : `${filename}.wav`;
  document.body.appendChild(a);
  a.click();
  a.remove();
  setTimeout(() => URL.revokeObjectURL(url), 5000);
  return true;
}
