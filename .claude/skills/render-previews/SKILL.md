---
name: render-previews
description: Render Compose previews from the KMP modules to PNG with the Android CLI (temporary previews in androidApp, then removed), fetch the matching Figma frames, and compare them. Use when asked to render, look at, check or compare previews against Figma, and as the preview-check task at the end of every UI phase.
---

# Render previews

Agents can't see previews in an IDE. This skill renders them to PNG so they can be compared with Figma, in light, dark and 200% font, before a UI phase is committed and opened as a PR.

## Why androidApp

`android preview` only works on modules with `com.android.application` or `com.android.library`. Our KMP modules use the KMP Android library plugin (`KotlinMultiplatformAndroidLibraryTarget`), which has one variant and no debug build type, so `android preview list` in `core/ui` or a feature module fails with "is not an Android application or library project". `androidApp` is an application module, and the `generateDebugComposePreviewRunfiles` shim in `androidApp/build.gradle.kts` makes the CLI work with its product flavours. So previews are rendered from **temporary** code in `androidApp` and removed afterwards. Nothing from this is committed.

## Steps

1. **Temporary preview file:** `androidApp/src/main/kotlin/TempPreviews.kt` (package e.g. `ke.kotlinke.android254.temp`), with one androidx `@Preview` function per state and variant:
   - Variants: light, dark (`uiMode = Configuration.UI_MODE_NIGHT_YES`), and both at `fontScale = 2f`. Name them `<State>_<Light|Dark|Light200|Dark200>`.
   - Screens: `widthDp = 360, heightDp = 800`. Components: `widthDp = 360`, height from content.
   - Wrap each in the same preview wrapper the module's own previews use (`ScreenPreviewWrapper` / `ComponentPreviewWrapper` from `core/ui`) and reuse their sample data (e.g. `previewMember`).
2. **Reaching `internal` composables:** put `@file:Suppress("INVISIBLE_MEMBER", "INVISIBLE_REFERENCE")` at the top of the file. It works for `internal`. A `private` composable has to be made `internal` temporarily.
3. **Temporary dependencies** in `androidApp/build.gradle.kts` as needed: the `-impl` module, `:core:domain`, and `libs.compose.foundation`, `compose.material3`, `compose.runtime`, `compose.ui` (the file doesn't compile without them).
4. **Render from `androidApp/`:**
   ```sh
   cd androidApp
   android preview list > <scratch>/list.log 2>&1
   android preview render --fqn=ke.kotlinke.android254.temp.TempPreviewsKt.<Name> ... -o <scratch>/renders/ > <scratch>/render.log 2>&1
   ```
   Repeat `--fqn` per preview, or leave it out to render them all. Output lands in `<out>/<package path>/<File>Kt/<Name>_<hash>_0.png`; copy them to flat names. Never read the full logs; grep them for `error`/`FAILED`.
5. **Figma frames:** `source ~/.zshrc` for `FIGMA_TOKEN` (never print it). The file key is `DsYW3jrxkn1IyYGIQKwstT` (`docs/brand.md`). One batched call: `GET https://api.figma.com/v1/images/<key>?ids=<id1>,<id2>&format=png&scale=2`, then download each URL. Frame names come from `GET /v1/files/<key>/nodes?ids=...`.
6. **Revert:** `git checkout --` every edited tracked file, delete `TempPreviews.kt`, and check that `git status --porcelain` is empty.
7. **Compare** each render with its Figma frame by opening both images. Look at layout, alignment, component choice (chip style, pill, button type), copy, colours, and whether anything truncates or overlaps at 200%. Copy the spec changes on purpose; check the spec's NF copy line before calling copy a mismatch.

8. **Show the user, side by side:** build one HTML page that puts each Figma frame next to its render (and the 200% render where it matters), with a short list under each pair marking what matches, what's still wrong, and what differs on purpose (spec changes, sample data). In an Orca chat, use the `orca-chat-visuals` skill: copy the PNGs into `ORCA_CHAT_SCRATCH_DIR` under new names and reference them by relative path. Show the page after each render round, not just at the end.

## Who does what

- A subagent does steps 1–6 and reports PNG paths only. The main session opens the images and judges the match, so the subagent doesn't need to be trusted on visuals.
- Findings go into a fix round. Render again after the fix and compare once more.

## Lessons

- Component previews of bottom sheets render about 16dp in from each side, so the sheet is narrower than a phone. Truncation there can be a preview artefact; check the screen-width or 200% render before calling it a bug. Equal-weight button rows (`Modifier.weight(1f)` on both) truncated long labels anyway (phase 39).
- `QuickConnectContent`-style previews with empty slots only show the chrome; render the slot contents on their own too.
