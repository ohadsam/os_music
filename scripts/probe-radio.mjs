// Probes radio stream URLs: do they answer, and with audio? Also asks the public radio-browser directory for more candidates by name.
// Usage: node scripts/probe-radio.mjs [--write]   (CI workflow radio-probe.yml runs it; the sandbox blocks these hosts)
// --write puts the first working URL (plus up to 2 backups) of each station into app/src/main/assets/radio_stations.json.
import { readFileSync, writeFileSync } from 'node:fs';
const cand = JSON.parse(readFileSync('data/radio-candidates.json', 'utf8'));
const UA = { 'user-agent': 'OS-Music-probe/1.0' };
const AUDIO = /audio\/|mpegurl|octet-stream|ogg|aac|mpeg/i;

async function probe(url) {
  const ctl = new AbortController(); const t = setTimeout(() => ctl.abort(), 12000);
  try {
    const r = await fetch(url, { headers: { ...UA, 'icy-metadata': '1', range: 'bytes=0-4095' }, signal: ctl.signal, redirect: 'follow' });
    const ct = r.headers.get('content-type') || ''; let bytes = 0;
    if (r.body) { const rd = r.body.getReader(); while (bytes < 4096) { const { done, value } = await rd.read(); if (done) break; bytes += value.length; } await rd.cancel().catch(() => {}); }
    return { url, ok: r.ok && AUDIO.test(ct) && bytes > 0, status: r.status, type: ct, bytes, icy: r.headers.get('icy-name') || null, https: url.startsWith('https://') };
  } catch (e) { return { url, ok: false, error: String(e.message || e).slice(0, 80) }; } finally { clearTimeout(t); }
}
async function directory(q) {
  for (const host of ['de1', 'nl1', 'at1']) {
    try { const r = await fetch(`https://${host}.api.radio-browser.info/json/stations/search?name=${encodeURIComponent(q)}&countrycode=IL&hidebroken=true&limit=8&order=clickcount&reverse=true`, { headers: UA, signal: AbortSignal.timeout(10000) }); if (r.ok) return (await r.json()).map((s) => ({ name: s.name, url: s.url_resolved || s.url })); } catch { /* next mirror */ }
  }
  return [];
}
const out = [];
for (const st of cand.stations) {
  const found = new Map(st.candidates.map((u) => [u, 'memory']));
  for (const q of st.search) for (const d of await directory(q)) if (d.url && !found.has(d.url)) found.set(d.url, `directory: ${d.name}`);
  const results = [];
  for (const [u, src] of found) { const p = await probe(u); results.push({ ...p, src }); }
  out.push({ ...st, results });
  console.log(`\n== ${st.en} (${st.he})`);
  for (const r of results) console.log(`${r.ok ? 'OK  ' : 'FAIL'} ${r.url}  [${r.src}] ${r.status ?? ''} ${r.type ?? ''} ${r.bytes ?? ''} ${r.error ?? ''}`);
}
if (process.argv.includes('--write')) {
  const stations = out.map((s) => ({ id: s.id, he: s.he, en: s.en, urls: s.results.filter((r) => r.ok).sort((a, b) => Number(b.https) - Number(a.https)).slice(0, 3).map((r) => r.url) })).filter((s) => s.urls.length);
  writeFileSync('app/src/main/assets/radio_stations.json', JSON.stringify({ stations }, null, 1) + '\n'); console.log(`wrote ${stations.length} stations`);
}
