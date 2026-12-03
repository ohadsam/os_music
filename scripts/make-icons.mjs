// Renders the app's launcher/splash/logo PNGs from the untouched ChatGPT kit in design/os-music-kit-v1/ (run: node scripts/make-icons.mjs).
// Needs Playwright + Chromium (preinstalled in the Claude sandbox). Output goes to app/src/main/res/drawable-nodpi/.
import { createRequire } from 'node:module';
import { mkdirSync, writeFileSync, readFileSync } from 'node:fs';
const require = createRequire(import.meta.url);
let pw; try { pw = require('playwright'); } catch { pw = require('/opt/node-tools/node_modules/playwright'); }
const KIT = 'design/os-music-kit-v1/02-symbol/', OUT = 'app/src/main/res/drawable-nodpi/';
mkdirSync(OUT, { recursive: true });
// [source svg, output png, pixel size, transparent?]
const JOBS = [
  ['icon-foreground.svg', 'ic_launcher_foreground.png', 432, true],
  ['icon-monochrome.svg', 'ic_launcher_monochrome.png', 432, true],
  ['icon-background.svg', 'ic_launcher_background.png', 432, false],
  ['splash-mark.svg', 'ic_splash.png', 432, true],
  ['symbol-full.svg', 'logo_symbol.png', 384, true],
];
const b = await pw.chromium.launch();
for (const [src, out, px, transparent] of JOBS) {
  const svg = readFileSync(KIT + src, 'utf8');
  const p = await b.newPage({ viewport: { width: px, height: px } });
  await p.setContent(`<body style="margin:0;background:transparent">${svg.replace('<svg ', `<svg style="width:${px}px;height:${px}px;display:block" `)}</body>`);
  writeFileSync(OUT + out, await p.screenshot({ omitBackground: transparent, clip: { x: 0, y: 0, width: px, height: px } }));
  await p.close(); console.log(out);
}
await b.close();
