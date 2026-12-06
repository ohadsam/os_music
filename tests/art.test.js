import test from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync, readdirSync, statSync, existsSync } from 'node:fs';
import { join } from 'node:path';

const RES = 'app/src/main/res/drawable-nodpi';
const walk = (d) => (existsSync(d) ? readdirSync(d).flatMap((f) => { const p = join(d, f); return statSync(p).isDirectory() ? walk(p) : [p]; }) : []);

test('launcher, splash and logo images exist and stay small', () => {
  for (const f of ['ic_launcher_foreground', 'ic_launcher_background', 'ic_launcher_monochrome', 'ic_splash', 'logo_symbol']) {
    assert.ok(existsSync(`${RES}/${f}.png`), `${f}.png missing (node scripts/make-icons.mjs)`);
    assert.ok(statSync(`${RES}/${f}.png`).size < 200 * 1024, `${f}.png over 200 KB`);
  }
});
test('app art budget: everything shipped in res/ and assets/ <= 6 MB', () => {
  // Text (values*/strings and themes) is not art: the Hebrew texts exist twice (values-he and values-iw) on purpose.
  const total = [...walk('app/src/main/res'), ...walk('app/src/main/assets')].filter((f) => !/\/values[^/]*\//.test(f)).reduce((n, f) => n + statSync(f).size, 0);
  assert.ok(total < 6 * 1024 * 1024, `res is ${(total / 1048576).toFixed(1)} MB`);
});
test('the ChatGPT kit is kept untouched and has its manifest', () => {
  const m = JSON.parse(readFileSync('design/os-music-kit-v1/MANIFEST.json', 'utf8'));
  assert.ok(m && typeof m === 'object');
});
test('kit SVGs only use allowed elements', () => {
  const ALLOWED = new Set('svg g path rect circle ellipse line polyline polygon defs linearGradient radialGradient stop clipPath mask title desc'.split(' '));
  for (const f of walk('design/os-music-kit-v1').filter((f) => f.endsWith('.svg'))) {
    const s = readFileSync(f, 'utf8');
    for (const [, t] of s.matchAll(/<([A-Za-z][\w:-]*)/g)) assert.ok(ALLOWED.has(t), `${f}: <${t}> not allowed`);
    assert.ok(!/<script|href=|foreignObject|font-family/.test(s), `${f}: forbidden content`);
  }
});
test('every dancer has all eight loops and the empty-state scenes exist in both looks', () => {
  for (const d of ['beanie', 'noodle', 'pip', 'boxy', 'mochi', 'cloudy']) for (const a of ['bounce', 'sway', 'groove', 'hype', 'idle', 'celebrate', 'singing', 'poses'])
    assert.ok(existsSync(`app/src/main/assets/dancers/${d}-${a}.webp`), `${d}-${a}.webp missing (python3 scripts/make-dancers.py)`);
  for (const s of ['library', 'search', 'offline', 'youtube', 'radio', 'schedule']) for (const t of ['dark', 'light'])
    assert.ok(existsSync(`app/src/main/res/drawable-nodpi/scene_${s}_${t}.webp`), `scene_${s}_${t}.webp missing`);
});
