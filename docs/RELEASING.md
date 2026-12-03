# Releasing

1. Bump: `npm run bump -- patch|minor|major` (edits `version.json`, `package.json`), add `## x.y.z` to `docs/CHANGELOG.md`, update What's New strings (he + en) and the guide.
2. Push to `main`. `ci.yml`: checks -> android (unit, lint, signed APK + sha256) -> release job publishes GitHub release `build-N` titled `vX.Y.Z (build N)` with `os-music.apk` + `os-music.apk.sha256` (newest 10 kept). The in-app updater reads exactly this.
3. Verify the release exists with both assets, then update the store (release-checklist, last step).

**Signing.** The APK is signed with a key committed in `keystore/os-music-release.jks` (alias `osmusic`, shared password in `app/build.gradle.kts`) so in-place updates always work and any session can build. It is NOT secret: anyone with the repo could sign an app that updates this one only if they also hold the phone's trust - acceptable for a personal app, never for a store. To use a private key instead set the secrets `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`; but a changed key means the installed app must be uninstalled once (data lost). **Never rotate casually; `applicationId` `com.ohadsam.osmusic` never changes.**
`minSdk` is 28 (Android 9) so the updater can compare signing certificates.
