// Fast repo-wide guards (CI + release checklist): :core purity, he/en string parity, banned APIs, manifest hygiene, version sync.
import { readdirSync, readFileSync, statSync, existsSync } from 'node:fs';
import { join } from 'node:path';
const walk = (d) => (existsSync(d) ? readdirSync(d).flatMap((f) => { const p = join(d, f); return statSync(p).isDirectory() ? walk(p) : [p]; }) : []);
let bad = 0; const fail = (m) => { console.error('✖', m); bad++; };

// 1. :core is pure Kotlin - no Android/AndroidX imports.
const coreSrc = walk('core/src').filter((f) => f.endsWith('.kt'));
for (const f of coreSrc) if (/^\s*import\s+(android|androidx)\./m.test(readFileSync(f, 'utf8'))) fail(`${f}: :core must not import Android`);

// 2. Strings: same keys and same %-placeholders in values/ and values-he/ (translatable="false" keys are exempt).
const parse = (file) => { const out = {}; for (const m of readFileSync(file, 'utf8').matchAll(/<string name="([^"]+)"([^>]*)>([\s\S]*?)<\/string>/g)) if (!/translatable="false"/.test(m[2])) out[m[1]] = [...m[3].matchAll(/%\d\$[sd]/g)].map((x) => x[0]).sort().join(','); return out; };
for (const f of ['app/src/main/res/values/strings.xml', 'app/src/main/res/values-he/strings.xml']) { const seen = new Set(); for (const m of readFileSync(f, 'utf8').matchAll(/<string name="([^"]+)"/g)) { if (seen.has(m[1])) fail(`strings: "${m[1]}" defined twice in ${f}`); seen.add(m[1]); } }
const en = parse('app/src/main/res/values/strings.xml'); const he = parse('app/src/main/res/values-he/strings.xml');
for (const k of Object.keys(en)) { if (!(k in he)) fail(`strings: "${k}" missing in values-he`); else if (en[k] !== he[k]) fail(`strings: "${k}" placeholders differ (${en[k]} vs ${he[k]})`); }
for (const k of Object.keys(he)) if (!(k in en)) fail(`strings: "${k}" only in values-he`);

// 2b. Android string rules: an apostrophe or a double quote inside a string must be escaped (aapt fails or silently drops it).
for (const f of ['app/src/main/res/values/strings.xml', 'app/src/main/res/values-he/strings.xml']) for (const m of readFileSync(f, 'utf8').matchAll(/<string name="([^"]+)"[^>]*>([\s\S]*?)<\/string>/g)) if (/(^|[^\\])['"]/.test(m[2])) fail(`${f}: "${m[1]}" has an unescaped ' or "`);

// 3. Banned APIs in app code.
const BANNED = [[/\bRuntime\.getRuntime\(\)\.exec\b/, 'Runtime.exec'], [/\bsetJavaScriptEnabled\(true\)/, 'JavaScript in WebView outside the reviewed video panel'], [/TrustAllCerts|ALLOW_ALL_HOSTNAME_VERIFIER|X509TrustManager/, 'custom TLS trust'], [/Log\.[vdiwe]\(.*(password|token|secret)/i, 'secret in log']];
for (const f of walk('app/src').filter((f) => f.endsWith('.kt'))) { const s = readFileSync(f, 'utf8'); for (const [re, n] of BANNED) if (re.test(s)) fail(`${f}: uses ${n}`); }

// 4. Manifest: only the launcher activity and the media session service are exported; no cleartext.
const man = readFileSync('app/src/main/AndroidManifest.xml', 'utf8');
// Exported: MainActivity, PlaybackService + the home-screen widget receivers (each must be a <receiver> that only listens for APPWIDGET_UPDATE).
const allExported = (man.match(/<receiver[^>]*android:exported="true"[\s\S]*?<\/receiver>/g) || []);
const bootRecv = allExported.filter(r => /ScheduleBootReceiver/.test(r)); // the one non-widget receiver: re-arms alarms after boot / clock change, reads nothing from the intent
for (const r of bootRecv) { const acts = (r.match(/android:name="android\.intent\.action\.[A-Z_]+"/g) || []); if (acts.some(a => !/BOOT_COMPLETED|TIME_SET|TIMEZONE_CHANGED|MY_PACKAGE_REPLACED/.test(a))) fail('AndroidManifest: ScheduleBootReceiver may only listen to boot/time/package-replaced'); }
const widgetRecv = allExported.filter(r => !/ScheduleBootReceiver/.test(r));
for (const r of widgetRecv) if (!/android\.appwidget\.action\.APPWIDGET_UPDATE/.test(r) || (r.match(/<action /g) || []).length !== 1) fail('AndroidManifest: an exported receiver must be a widget receiver with only APPWIDGET_UPDATE');
const tileSvc = (man.match(/<service[^>]*PlayTile[\s\S]*?<\/service>/g) || []); // the Quick Settings tile: system-bound, must require BIND_QUICK_SETTINGS_TILE
for (const s of tileSvc) if (!/android:permission="android\.permission\.BIND_QUICK_SETTINGS_TILE"/.test(s)) fail('AndroidManifest: the tile service must require BIND_QUICK_SETTINGS_TILE');
if ((man.match(/android:exported="true"/g) || []).length !== 2 + widgetRecv.length + bootRecv.length + tileSvc.length) fail('AndroidManifest: only MainActivity, PlaybackService and widget receivers may be exported - review security before adding more');
if (/usesCleartextTraffic="true"/.test(man)) fail('AndroidManifest: cleartext traffic is not allowed');

// 5. Version is one source: version.json == package.json, CHANGELOG has the entry.
const v = JSON.parse(readFileSync('version.json', 'utf8')); const pkg = JSON.parse(readFileSync('package.json', 'utf8'));
if (v.version !== pkg.version) fail(`version.json (${v.version}) != package.json (${pkg.version}); use npm run bump`);
if (!new RegExp(`^## ${v.version.replace(/\./g, '\\.')}\\b`, 'm').test(readFileSync('docs/CHANGELOG.md', 'utf8'))) fail(`docs/CHANGELOG.md has no "## ${v.version}"`);

console.log(bad ? `\n${bad} problem(s)` : `static checks ok (${coreSrc.length} core files, ${Object.keys(en).length} strings)`);
process.exit(bad ? 1 : 0);
