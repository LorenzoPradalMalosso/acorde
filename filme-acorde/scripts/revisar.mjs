import assert from "node:assert/strict";
import { mkdir, readFile, writeFile } from "node:fs/promises";
import { join, resolve } from "node:path";
import { fileURLToPath, pathToFileURL } from "node:url";
import { bundle } from "@remotion/bundler";
import {
  openBrowser,
  renderStill,
  selectComposition,
} from "@remotion/renderer";
import { chromium } from "playwright-core";

const { duracao, fps } = JSON.parse(
  await readFile(new URL("../src/montagem.json", import.meta.url), "utf8"),
);
const total = duracao * fps;
const último = total - 1;
const args = process.argv.slice(2).map(Number);
const beats = [
  0, 2.13, 5, 9.5, 12.5, 15.45, 17.5, 21.3, 23.22, 25.7, 27.32, 30.63, 33.8,
  39.6, 42.8, 46.3, 48.25, 52.26, 56.1, 60.3, 64.9, 68.72, 70.12, 72.25, 75.34,
  77.45, 79.9, 82.83, 86,
]
  .map((seconds) => Math.round(seconds * fps))
  .concat(último);
const frames = args.length ? args : beats;
assert(
  frames.every(
    (frame) => Number.isInteger(frame) && frame >= 0 && frame < total,
  ),
  `Use números de quadro de 0 a ${último}.`,
);
const out = resolve("out", "revisao");
await mkdir(out, { recursive: true });
const browserExecutable = process.env.ACORDE_CHROME_PATH;
const serveUrl = await bundle({
  entryPoint: fileURLToPath(new URL("../src/index.ts", import.meta.url)),
  rspack: true,
});
const browser = await openBrowser("chrome", {
  browserExecutable,
  logLevel: "error",
});
const still = (frame) =>
  join(out, `quadro-${String(frame).padStart(4, "0")}.png`);
try {
  const composition = await selectComposition({
    serveUrl,
    id: "Acorde",
    puppeteerInstance: browser,
  });
  assert.deepEqual(
    [
      composition.width,
      composition.height,
      composition.fps,
      composition.durationInFrames,
    ],
    [1920, 1080, fps, total],
  );
  assert(
    duracao < 90,
    "O corte precisa deixar folga dentro do limite de 90 segundos.",
  );
  for (const frame of frames) {
    await renderStill({
      serveUrl,
      composition,
      frame,
      output: still(frame),
      imageFormat: "png",
      puppeteerInstance: browser,
      overwrite: true,
    });
    console.log(`Quadro ${frame}`);
  }
} finally {
  await browser.close({ silent: true });
}
const html = join(out, "contato.html");
await writeFile(
  html,
  `<!DOCTYPE html><meta charset="utf-8"><style>body{margin:0;background:#111b17;padding:12px;color:#f7faf8;display:grid;grid-template-columns:repeat(3,1fr);gap:8px;font:14px Arial}figure{margin:0}img{width:100%;display:block}figcaption{padding:4px 6px}</style>${frames.map((frame) => `<figure><img src="${pathToFileURL(still(frame)).href}"><figcaption>${(frame / fps).toFixed(3)} s · quadro ${frame}</figcaption></figure>`).join("")}`,
);
const viewer = await chromium.launch({
  headless: true,
  executablePath: browserExecutable || undefined,
  channel: browserExecutable ? undefined : "chrome",
});
try {
  const page = await viewer.newPage({ viewport: { width: 1512, height: 980 } });
  await page.goto(pathToFileURL(html).href);
  await page.screenshot({ path: join(out, "contato.png"), fullPage: true });
} finally {
  await viewer.close();
}
if (frames.includes(0) && frames.includes(último)) {
  assert(
    (await readFile(still(0))).equals(await readFile(still(último))),
    "A imagem muda entre o último e o primeiro quadro.",
  );
  console.log("Último e primeiro quadros idênticos.");
}
