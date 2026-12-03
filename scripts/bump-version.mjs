// Usage: node scripts/bump-version.mjs <major|minor|patch|x.y.z>
// version.json is the single source of truth (Gradle reads it for versionName/versionCode); package.json is kept equal.
import { readFileSync, writeFileSync } from 'node:fs';
const v = JSON.parse(readFileSync('version.json', 'utf8'));
const arg = process.argv[2] || 'patch';
let [a, b, c] = v.version.split('.').map(Number);
if (/^\d+\.\d+\.\d+$/.test(arg)) [a, b, c] = arg.split('.').map(Number);
else if (arg === 'major') { a++; b = 0; c = 0; } else if (arg === 'minor') { b++; c = 0; } else c++;
const next = `${a}.${b}.${c}`;
writeFileSync('version.json', JSON.stringify({ version: next, versionCode: v.versionCode + 1 }) + '\n');
const pkg = JSON.parse(readFileSync('package.json', 'utf8')); pkg.version = next; writeFileSync('package.json', JSON.stringify(pkg, null, 2) + '\n');
console.log(`version -> ${next} (code ${v.versionCode + 1}). Now add a CHANGELOG entry, the What's New strings (he + en) and the guide.`);
