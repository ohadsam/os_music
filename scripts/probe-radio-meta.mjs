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
// Galgalatz site API: what do these answer? (and Kan Gimel again, a few times, to see whether it ever has a song)
for (const u of ['https://glz.co.il/umbraco/api/playerv2/playlist', 'https://glz.co.il/umbraco/api/playerv2/playlist?rootId=1051', 'https://glz.co.il/umbraco/api/playerv2/LiveSchedule?rootId=1051']) {
  try { const r = await fetch(u, { headers: { ...UA, accept: 'application/json' }, signal: AbortSignal.timeout(20000) }); console.log('GLZ', u, r.status, r.headers.get('content-type'), (await r.text()).slice(0, 1500).replace(/\s+/g, ' ')); } catch (e) { console.log('GLZ', u, 'ERROR', String(e.message || e)); }
}
for (let i = 0; i < 4; i++) {
  try { const r = await fetch('https://www.kan.org.il/api/arc-cloud/get-live-track-data?channelId=9', { headers: UA }); console.log('KAN9', i, r.status, (await r.text()).slice(0, 300).replace(/\s+/g, ' ')); } catch (e) { console.log('KAN9 ERROR'); }
  await new Promise((r) => setTimeout(r, 20000));
}
