import test from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync, readdirSync, statSync, existsSync } from 'node:fs';
import { join, basename } from 'node:path';

const walk = (d) => (existsSync(d) ? readdirSync(d).flatMap((f) => { const p = join(d, f); return statSync(p).isDirectory() ? walk(p) : [p]; }) : []);
const ctx = readFileSync('docs/CONTEXT.md', 'utf8');

test('docs/CONTEXT.md lists every Kotlin, script and test source file (keep the file map current)', () => {
  const files = [...walk('core/src'), ...walk('app/src')].filter((f) => f.endsWith('.kt')).concat(walk('scripts').filter((f) => f.endsWith('.mjs')), walk('tests').filter((f) => f.endsWith('.js')));
  const missing = files.map((f) => basename(f)).filter((n) => !ctx.includes(n));
  assert.deepEqual(missing, [], 'add these to the file map in docs/CONTEXT.md');
});
test('CLAUDE.md points to the context file', () => { assert.match(readFileSync('CLAUDE.md', 'utf8'), /docs\/CONTEXT\.md/); });
test('both languages have a guide with the same number of sections', () => {
  const n = (f) => (readFileSync(f, 'utf8').match(/name="guide_\d+_title"/g) || []).length;
  assert.equal(n('app/src/main/res/values/strings.xml'), n('app/src/main/res/values-he/strings.xml'));
});
