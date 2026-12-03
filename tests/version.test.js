import test from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';

const v = JSON.parse(readFileSync('version.json', 'utf8'));
test('version.json is well formed and package.json agrees', () => {
  assert.match(v.version, /^\d+\.\d+\.\d+$/);
  assert.ok(Number.isInteger(v.versionCode) && v.versionCode >= 1);
  assert.equal(JSON.parse(readFileSync('package.json', 'utf8')).version, v.version);
});
test('CHANGELOG has an entry for the current version', () => {
  assert.match(readFileSync('docs/CHANGELOG.md', 'utf8'), new RegExp(`^## ${v.version.replace(/\./g, '\\.')}\\b`, 'm'));
});
test('the committed signing key exists (stable in-place updates)', () => {
  assert.ok(readFileSync('keystore/os-music-release.jks').length > 1000);
});
