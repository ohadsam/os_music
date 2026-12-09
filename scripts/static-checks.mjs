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
// Hebrew lives in values-he AND an identical values-iw (Android's older language code for Hebrew): without the copy the chosen Hebrew did not reach the texts (owner report 2026-12-06).
if (readFileSync('app/src/main/res/values-iw/strings.xml', 'utf8') !== readFileSync('app/src/main/res/values-he/strings.xml', 'utf8')) fail('strings: values-iw must be an exact copy of values-he (cp app/src/main/res/values-he/strings.xml app/src/main/res/values-iw/strings.xml)');
for (const k of Object.keys(he)) if (!(k in en)) fail(`strings: "${k}" only in values-he`);

// 2b. Android string rules: an apostrophe or a double quote inside a string must be escaped (aapt fails or silently drops it).
for (const f of ['app/src/main/res/values/strings.xml', 'app/src/main/res/values-he/strings.xml']) for (const m of readFileSync(f, 'utf8').matchAll(/<string name="([^"]+)"[^>]*>([\s\S]*?)<\/string>/g)) if (/(^|[^\\])['"]/.test(m[2])) fail(`${f}: "${m[1]}" has an unescaped ' or "`);

// 3. Banned APIs in app code.
const BANNED = [[/\bRuntime\.getRuntime\(\)\.exec\b/, 'Runtime.exec'], [/\bsetJavaScriptEnabled\(true\)/, 'JavaScript in WebView outside the reviewed video panel'], [/TrustAllCerts|ALLOW_ALL_HOSTNAME_VERIFIER|X509TrustManager/, 'custom TLS trust'], [/Log\.[vdiwe]\(.*(password|token|secret)/i, 'secret in log']];
for (const f of walk('app/src').filter((f) => f.endsWith('.kt'))) { const s = readFileSync(f, 'utf8'); for (const [re, n] of BANNED) if (re.test(s)) fail(`${f}: uses ${n}`); }

// 4. Manifest: every exported component must be on this allowlist (one row each, with what it may listen to / require); no cleartext.
const man = readFileSync('app/src/main/AndroidManifest.xml', 'utf8');
const actionsOf = el => (el.match(/<action[^>]*android:name="([^"]+)"/g) || []).map(a => a.match(/android:name="([^"]+)"/)[1]);
const EXPORTED_OK = [
  { name: /\.MainActivity$/ },                                            // the launcher
  { name: /\.player\.PlaybackService$/ },                                 // the media session: the system controls playback
  { name: /Widget(Receiver)?$/, only: ['android.appwidget.action.APPWIDGET_UPDATE'] },   // home-screen widgets only redraw from stored state
  { name: /\.schedule\.ScheduleBootReceiver$/, within: /^android\.intent\.action\.(BOOT_COMPLETED|TIME_SET|TIMEZONE_CHANGED|MY_PACKAGE_REPLACED)$/ }, // re-arms alarms
  { name: /\.integration\.NowPlayingProvider$/, permission: 'com.ohadsam.osmusic.permission.READ_NOW_PLAYING' }, // read-only: hands ClockWise the media-session token, only to holders of the dangerous permission
  { name: /\.widget\.PlayTile$/, permission: 'android.permission.BIND_QUICK_SETTINGS_TILE', only: ['android.service.quicksettings.action.QS_TILE'] }, // Quick Settings tile
];
for (const m of man.matchAll(/<(activity|service|receiver|provider)\b[^>]*?(?:\/>|>[\s\S]*?<\/\1>)/g)) {
  const el = m[0];
  if (!/android:exported="true"/.test(el)) continue;
  const name = (el.match(/android:name="([^"]+)"/) || [])[1] || '?';
  const rule = EXPORTED_OK.find(r => r.name.test(name));
  if (!rule) { fail(`AndroidManifest: ${name} is exported but not on the allowlist - review security before adding it`); continue; }
  const acts = actionsOf(el);
  if (rule.only && (acts.length !== rule.only.length || rule.only.some(x => !acts.includes(x)))) fail(`AndroidManifest: ${name} may only listen to ${rule.only.join(', ')}`);
  if (rule.within && acts.some(x => !rule.within.test(x))) fail(`AndroidManifest: ${name} listens to an action that is not allowed`);
  if (rule.permission && !el.includes(`android:permission="${rule.permission}"`)) fail(`AndroidManifest: ${name} must require ${rule.permission}`);
}
if (/usesCleartextTraffic="true"/.test(man)) fail('AndroidManifest: cleartext traffic is not allowed');

// 5. Version is one source: version.json == package.json, CHANGELOG has the entry.
const v = JSON.parse(readFileSync('version.json', 'utf8')); const pkg = JSON.parse(readFileSync('package.json', 'utf8'));
if (v.version !== pkg.version) fail(`version.json (${v.version}) != package.json (${pkg.version}); use npm run bump`);
if (!new RegExp(`^## ${v.version.replace(/\./g, '\\.')}\\b`, 'm').test(readFileSync('docs/CHANGELOG.md', 'utf8'))) fail(`docs/CHANGELOG.md has no "## ${v.version}"`);

console.log(bad ? `\n${bad} problem(s)` : `static checks ok (${coreSrc.length} core files, ${Object.keys(en).length} strings)`);
process.exit(bad ? 1 : 0);
