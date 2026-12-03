# Pending ChatGPT prompts - OS Music

| # | Prompt | Covers | Blocks | Status |
|---|---|---|---|---|
| 1 | `prompts/OS_MUSIC_LOGO_PROMPT.md` | symbol, adaptive icon (+monochrome), splash, wordmark lockups, motion brief | P0 icon, P4 | written, waiting for owner to run |
| 2 | `prompts/OS_MUSIC_UI_ART_PROMPT.md` | station badges, 36 icons, backgrounds, vinyl disc, empty states, widget backgrounds, folder covers | P4, P5 | written (run after #1) |
| 3 | `prompts/OS_MUSIC_DANCERS_PROMPT.md` | 4 dancers, dance sprite rows, extras, widget stills | P4, P5 | written (run after #1) |

Process (`app-development/references/design-assets.md`): owner pastes a prompt, returns the zip -> validate in an empty dir (untrusted, `python -I`) -> originals into `design/` -> generated app assets by a script -> tests (existence + size budget) -> DESIGN_LANGUAGE + CONTEXT + CHANGELOG. Anything off-model gets a correction prompt, not an "almost fine" integration.

**Use `prompts/OS_MUSIC_MASTER_PROMPT.md`** (one paste, ten stages incl. tag icons and share card); the three files above stay as detailed references.
