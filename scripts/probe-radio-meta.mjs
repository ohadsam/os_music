// What does each radio station really send about the song now playing? For every stream URL in the station file:
// asks with "Icy-MetaData: 1", reads the icy-metaint header and the first metadata blocks (StreamTitle), and notes HLS/ID3 hints.
// Also looks at the Media Forest site. Read-only; CI workflow radio-meta.yml runs it (the sandbox blocks these hosts). Usage: node scripts/probe-radio-meta.mjs
import { readFileSync } from 'node:fs';
const stations = JSON.parse(readFileSync('app/src/main/assets/radio_stations.json', 'utf8')).stations;
const UA = { 'user-agent': 'Mozilla/5.0 (Linux; Android 14) OS-Music-probe/1.0', 'icy-metadata': '1' };

async function readBytes(rd, n, hold) { // reads n bytes from a reader, keeping leftovers in hold
  while (hold.buf.length < n) { const { done, value } = await rd.read(); if (done) return null; hold.buf = Buffer.concat([hold.buf, Buffer.from(value)]); }
  const out = hold.buf.subarray(0, n); hold.buf = hold.buf.subarray(n); return out;
}
async function icy(url) {
  const ctl = new AbortController(); const timer = setTimeout(() => ctl.abort(), 100000);
  try {
    const r = await fetch(url, { headers: UA, signal: ctl.signal, redirect: 'follow' });
    const h = Object.fromEntries([...r.headers].filter(([k]) => /^icy-|content-type|server/i.test(k)));
    const res = { status: r.status, final: r.url === url ? '' : r.url, headers: h, titles: [] };
    const ct = r.headers.get('content-type') || '';
    if (/mpegurl|m3u8/i.test(ct) || /\.m3u8/i.test(url)) {
      const txt = (await r.text()).slice(0, 3000);
      res.hls = true; res.hlsHints = (txt.match(/#EXT-X-(DATERANGE|SESSION-DATA|PROGRAM-DATE-TIME)[^\n]*/g) || []).slice(0, 3); res.head = txt.slice(0, 200).replace(/\n/g, ' | ');
      return res;
    }
    const metaint = Number(r.headers.get('icy-metaint') || 0); res.metaint = metaint;
    if (!metaint || !r.body) return res;
    const rd = r.body.getReader(); const hold = { buf: Buffer.alloc(0) };
    for (let i = 0; i < 60; i++) { // ~60 blocks = about 2 minutes of audio at 128 kbit/s; ends early on the timeout
      if (!(await readBytes(rd, metaint, hold))) break;
      const lenB = await readBytes(rd, 1, hold); if (!lenB) break;
      const len = lenB[0] * 16; const block = len ? await readBytes(rd, len, hold) : Buffer.alloc(0); if (len && !block) break;
      const tt = block.toString('utf8').replace(/\0+$/, '') || '(empty block)'; if (!res.titles.includes(tt)) res.titles.push(tt); res.blocks = (res.blocks || 0) + 1;
    }
    await rd.cancel().catch(() => {});
    return res;
  } catch (e) { return { error: String(e.message || e).slice(0, 120), cause: String(e.cause?.message || e.cause?.code || '').slice(0, 120), titles: [] }; } finally { clearTimeout(timer); }
}
// Kan's page reads the song of Gimel (9) and 88 (4) from its own address: what does it answer?
for (const id of [9, 4, 1]) {
  try { const r = await fetch(`https://www.kan.org.il/api/arc-cloud/get-live-track-data?channelId=${id}`, { headers: { ...UA, accept: 'application/json' } }); console.log('KAN', id, r.status, r.headers.get('content-type'), (await r.text()).slice(0, 700).replace(/\s+/g, ' ')); } catch (e) { console.log('KAN', id, 'ERROR', String(e.message || e)); }
}
// Galgalatz / GLZ / 99FM: addresses inside their pages and scripts that look like now-playing data.
for (const site of ['https://glz.co.il/%D7%92%D7%9C%D7%A6/', 'https://glz.co.il/', 'https://www.99fm.co.il/']) {
  let page = ''; try { page = await fetch(site, { headers: UA, signal: AbortSignal.timeout(20000) }).then((r) => r.text()); } catch (e) { console.log(site, 'ERROR', String(e.message || e)); continue; }
  const found = new Set(); const pick = (t) => { for (const m of t.matchAll(/["'`(]((?:https?:)?\/\/[\w.-]+\/[\w\/.%?=&:-]*|\/(?:api|umbraco|wp-json|ajax|json)[\w\/.%?=&:-]*)["'`)]/g)) if (/song|track|current|playing|onair|now|live|player|playlist/i.test(m[1]) && !/\.(png|jpe?g|svg|css|woff2?|gif|webp)(\?|$)/i.test(m[1])) found.add(m[1]); };
  pick(page);
  const scripts = [...page.matchAll(/<script[^>]+src="([^"]+)"/g)].map((m) => new URL(m[1], site).href).slice(0, 25);
  for (const sc of scripts) { try { pick(await fetch(sc, { headers: UA, signal: AbortSignal.timeout(15000) }).then((r) => r.text())); } catch {} }
  console.log('SITE', site, JSON.stringify([...found].slice(0, 40)));
}
