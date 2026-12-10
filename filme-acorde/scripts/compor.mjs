import { readFile, writeFile } from "node:fs/promises";
import { deflateSync, crc32 } from "node:zlib";

const RATE = 48000;
const {
  duracao: SECONDS,
  cenas,
  gestos,
  fps,
} = JSON.parse(
  await readFile(new URL("../src/montagem.json", import.meta.url), "utf8"),
);
const COUNT = RATE * SECONDS;
const TAU = 2 * Math.PI;
const left = new Float32Array(COUNT);
const right = new Float32Array(COUNT);
let seed = 233703;
const random = () => {
  seed = (Math.imul(seed, 1664525) + 1013904223) >>> 0;
  return seed / 0x100000000;
};
const hz = (midi) => 440 * 2 ** ((midi - 69) / 12);
const soft = (u) => 0.5 - 0.5 * Math.cos(Math.PI * Math.max(0, Math.min(u, 1)));

// Every event wraps through the same buffer, including its room reflections.
function place(start, duration, volume, pan, source) {
  const first = Math.round(start * RATE);
  const gainL = Math.cos(((pan + 1) * Math.PI) / 4) * volume;
  const gainR = Math.sin(((pan + 1) * Math.PI) / 4) * volume;
  const count = Math.round(duration * RATE);
  for (let i = 0; i < count; i++) {
    const index = (first + i + COUNT) % COUNT;
    const sample = source(i / RATE) * soft((count - i) / (RATE * 0.018));
    left[index] += gainL * sample;
    right[index] += gainR * sample;
  }
}

const chords = [
  [38, 57, 60, 64, 65],
  [38, 53, 57, 60, 64],
  [46, 53, 57, 60, 65],
  [48, 55, 58, 62, 64],
  [38, 53, 57, 60, 64],
  [38, 57, 60, 64, 65],
  [46, 53, 57, 60, 65],
  [43, 53, 55, 58, 62],
  [41, 53, 57, 60, 64],
  [41, 55, 57, 60, 64],
  [46, 53, 57, 60, 62],
  [48, 55, 58, 62, 64],
  [38, 53, 57, 60, 64],
  [38, 53, 57, 60, 65],
  [46, 53, 57, 60, 64],
  [43, 53, 55, 58, 62],
  [41, 53, 57, 60, 64],
  [46, 53, 57, 60, 65],
  [38, 57, 60, 64, 65],
  [45, 55, 57, 60, 64],
  [45, 53, 57, 62, 64],
];
const bars = [
  0, 2, 3, 4, 5, 6, 7, 0, 1, 9, 5, 6, 7, 3, 8, 9, 10, 11, 12, 13, 14, 13, 8, 1,
  16, 11, 14, 7, 4, 13, 10, 0, 6, 4, 13, 14, 15, 16, 17, 16, 18, 5, 19, 20,
];
if (bars.length * 2 !== SECONDS)
  throw Error("A trilha a 120 BPM precisa cobrir toda a montagem.");

function felt(note, at, dynamics, pan) {
  const f = hz(note);
  const body = (t) =>
    soft(t / 0.025) *
    (0.64 *
      Math.sin(
        TAU * f * t + 0.19 * Math.sin(TAU * f * 2 * t) * Math.exp(-6 * t),
      ) *
      Math.exp(-2.9 * t) +
      0.25 * Math.sin(TAU * f * 2.004 * t) * Math.exp(-6.7 * t) +
      0.1 * Math.sin(TAU * f * 3.01 * t) * Math.exp(-11 * t));
  place(at, 1.7, dynamics, pan, body);
  place(at + 0.1875, 1.7, dynamics * 0.18, -0.5 - pan * 0.3, body);
  place(at + 0.375, 1.7, dynamics * 0.09, 0.54 - pan * 0.3, body);
}

function lowPulse(at, strength) {
  place(
    at,
    0.38,
    strength,
    0,
    (t) =>
      soft(t / 0.014) *
      Math.exp(-11.6 * t) *
      (Math.sin(TAU * (48 * t + 1.72 * (1 - Math.exp(-32 * t)))) +
        0.19 * Math.sin(TAU * 107 * t)),
  );
}

function surface(at, strength, pan, sweep = false) {
  let lp = 0;
  let smooth = 0;
  const duration = sweep ? 0.84 : 0.16;
  place(at, duration, strength, pan, (t) => {
    lp += (random() * 2 - 1 - lp) * 0.134;
    smooth += (lp - smooth) * (sweep ? 0.012 : 0.071);
    const envelope = sweep
      ? Math.sin((Math.PI * t) / duration) ** 3
      : soft(t / 0.009) * Math.exp(-35 * t);
    return (
      envelope *
      ((lp - smooth) * 1.4 +
        (sweep
          ? smooth * 3.1
          : 0.26 * Math.sin(TAU * (190 * t + 0.87 * (1 - Math.exp(-53 * t))))))
    );
  });
}

for (const [index, harmony] of bars.entries()) {
  const at = 2 * index;
  const chord = chords[harmony];
  const density =
    at < cenas.solucao || at >= cenas.fecho
      ? 0.71
      : at < cenas.dashboard
        ? 0.89
        : 1.07;
  const [root, ...tones] = chord;
  for (const [i, note] of tones.entries()) {
    const frequency = hz(note);
    place(
      at - 0.76 + i * 0.043,
      3.68,
      density * (0.026 - 0.0025 * i),
      (i - 1.5) / 2.8,
      (t) => {
        const envelope = soft(t / 1.27) * soft((3.68 - t) / 1.3);
        const vibrato = 0.13 * Math.sin(TAU * (1.11 + i * 0.2) * t + i);
        return (
          envelope *
          (0.64 * Math.sin(TAU * frequency * t + vibrato) +
            0.23 * Math.sin(TAU * (frequency * 1.9993) * t) +
            0.14 * Math.sin(TAU * (frequency * 0.501) * t))
        );
      },
    );
  }
  place(
    at - 0.16,
    2.37,
    0.077 * density,
    0,
    (t) =>
      soft(t / 0.33) *
      soft((2.37 - t) / 0.54) *
      (0.69 * Math.sin(TAU * hz(root) * t) +
        0.31 * Math.sin(TAU * hz(root + 12) * t)),
  );
  felt(chord[1] + 12, at + 0.25, 0.054 * density, -0.32);
  if (index >= 3) felt(chord[3], at + 0.75, 0.043 * density, 0.28);
  if (index % 4 !== 3)
    felt(chord[index % 3 === 1 ? 2 : 4] + 12, at + 1.5, 0.048 * density, 0.32);
  if (at >= cenas.empresa && at < cenas.fecho) {
    lowPulse(at, (at < cenas.dashboard ? 0.097 : 0.155) * density);
    if (index % 4 === 1 || index % 4 === 2) lowPulse(at + 1, 0.09 * density);
    surface(at + 0.73, 0.086 * density, 0.33);
    surface(at + 1.48, 0.069 * density, -0.36);
  }
}

// The clicks share the on-screen actions' clocks. The wide sweeps follow the large cuts.
for (const [at, pan] of [
  [cenas.empresa + gestos.criarEmpresa, 0.32],
  [cenas.membro + gestos.cadastrarMembro, 0.18],
  [cenas.web + gestos.entrarWeb, 0.38],
  [cenas.energia + gestos.salvarEnergia, 0.32],
  [cenas.mobile + gestos.entrarMobile, -0.28],
  [cenas.mobile + gestos.abrirTrajeto, -0.3],
  [cenas.trajeto + gestos.salvarTrajeto, -0.22],
  [cenas.metas + gestos.novaAcao, 0.39],
  [cenas.metas + gestos.atribuirAcao, 0.23],
  [cenas.acao + gestos.buscarAcao, 0.39],
  [cenas.acao + gestos.abrirAcao, 0.4],
  [cenas.acao + gestos.iniciarAcao, 0.42],
]) {
  surface(at + 1 / fps, 0.24, pan);
}
for (const [at, pan] of [
  [cenas.solucao, 0.16],
  [cenas.empresa, 0.3],
  [cenas.dashboard, -0.12],
  [cenas.mobile, -0.38],
  [cenas.metas, 0.28],
  [cenas.acao, 0.38],
  [cenas.fecho, 0],
]) {
  surface(at - 0.14, 0.168, pan, true);
}
felt(62, cenas.fecho + 2.84, 0.095, -0.33);
felt(69, cenas.fecho + 2.88, 0.077, 0.24);
felt(76, cenas.fecho + 2.95, 0.053, 0.41);

const wave = Buffer.alloc(44 + COUNT * 4);
wave.write("RIFF", 0);
wave.writeUInt32LE(wave.length - 8, 4);
wave.write("WAVEfmt ", 8);
wave.writeUInt32LE(16, 16);
wave.writeUInt16LE(1, 20);
wave.writeUInt16LE(2, 22);
wave.writeUInt32LE(RATE, 24);
wave.writeUInt32LE(4 * RATE, 28);
wave.writeUInt16LE(4, 32);
wave.writeUInt16LE(16, 34);
wave.write("data", 36);
wave.writeUInt32LE(COUNT * 4, 40);
for (let i = 0; i < COUNT; i++) {
  const gain = 4.25;
  wave.writeInt16LE(Math.round(Math.tanh(gain * left[i]) * 30300), 44 + 4 * i);
  wave.writeInt16LE(Math.round(Math.tanh(gain * right[i]) * 30300), 46 + 4 * i);
}
await writeFile(
  new URL("../public/audio/em-sintonia.wav", import.meta.url),
  wave,
);

function pngChunk(name, payload) {
  const type = Buffer.from(name);
  const chunk = Buffer.alloc(payload.length + 12);
  chunk.writeUInt32BE(payload.length);
  type.copy(chunk, 4);
  payload.copy(chunk, 8);
  chunk.writeUInt32BE(crc32(Buffer.concat([type, payload])), chunk.length - 4);
  return chunk;
}
const size = 128;
const header = Buffer.alloc(13);
header.writeUInt32BE(size, 0);
header.writeUInt32BE(size, 4);
header[8] = 8;
const pixels = Buffer.alloc(size * (size + 1));
for (let y = 0; y < size; y++) {
  for (let x = 0; x < size; x++)
    pixels[y * (size + 1) + x + 1] = Math.round(90 + 76 * random());
}
await writeFile(
  new URL("../public/marca/fibra.png", import.meta.url),
  Buffer.concat([
    Buffer.from([137, 80, 78, 71, 13, 10, 26, 10]),
    pngChunk("IHDR", header),
    pngChunk("IDAT", deflateSync(pixels)),
    pngChunk("IEND", Buffer.alloc(0)),
  ]),
);
