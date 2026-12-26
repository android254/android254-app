<!-- Copied from Donatello preferences on 2026-10-18; edit freely for this project. -->

# Model usage

- **Opus (main session):** brainstorming, interviews, planning phases, architecture questions, coordinating agents. Don't write code or read full diffs and build logs in the main session; delegate.
- **Haiku (`donatello:implementer`, `donatello:scout`):** implementing well-specified tasks, surveying repos, other legwork.
- **Sonnet (`donatello:reviewer`):** reviewing every implemented task against its spec and these preferences; fallback implementer.

## Escalation
- Heavy task (3+ new files or 6+ tests) → dispatch the implementer on Sonnet from the start; Haiku runs out of turns on these.
- Review fails twice, or the implementer reports it's blocked → re-run the task with the implementer on Sonnet.
- Sonnet also fails, or the task turns out to need a design decision → stop and discuss in the main session.

## Keeping it cheap
- Pass agents paths and requirement IDs, not file contents.
- Agents report failures, not full logs.
- `/clear` between tasks; resume from the walkthrough's "Current state". Under `--all`, don't stop for a `/clear` every 3 tasks; keep going and let auto-compaction manage context. Keep the walkthrough's "Current state" current after each task so a compacted session can resume from it.
- **Read narrowly:** the task's section in `tasks.md` and only its requirement IDs in `spec.md`. Open `design.md` or `docs/api/contract.md` only when the task changes a model's shape or the contract.
- **Quiet builds:** send `./gradlew` and `scripts/lint.sh` output to a scratchpad log and grep it for failures (`error:`, `FAILED`, `e:`). Never read a full build log.
- **Narrowest command:** run the module-scoped command the task's Check names (e.g. `./gradlew :core:domain:testAndroidHostTest`). Run a full `./gradlew build` only when the Check asks for it.
- **Format once:** `scripts/lint.sh --format`, then `scripts/lint.sh` once at the end, not after each edit.
- **Known environment:** before running anything, read the walkthrough's "Current state" for setup issues and pre-existing failures. Report those as known; don't investigate them again.
- **Short reports:** implementer gives `STATUS`, `FILES` and at most 5 `NOTES` lines; reviewer gives `VERDICT`, issues as `file:line: problem → fix`, and at most 3 `NOTE` lines.
- **Re-reviews:** check only that the listed issues are fixed and that tests and lint pass.
- **Follow-ups:** put changes through a fix round, not by resuming a finished implementer, so the task isn't reviewed twice.

# Naming

- Mostly case by case; follow what the surrounding code does.
- **Screens:** Route + Content pattern. `ProfileRoute` connects to the ViewModel, collects state, and handles navigation and effects; `ProfileContent` is stateless, takes state and callbacks, and is what previews render.
- **Components:** `[Title][Type]`, e.g. `ProfileHeader`, `CelebrationSection`.

# Dependency injection

- Koin declarations use the constructor-reference style: `singleOf(::KtorXApi) { bind<XApi>() }`, `factoryOf(::Ctor)`, `viewModelOf(::Ctor)`, not explicit `get()` params.
- Fall back to a lambda only when a reference can't resolve (e.g. a defaulted parameter Koin would look up), with a one-line comment saying why.
- Prefer the `[scope]Of` form even where a lambda is the easy path: bind accessors with a function reference (`singleOf(Android254Database::eventDao)`, not `single { get<Android254Database>().eventDao() }`), and reshape the code before settling for a lambda. `core/local`'s `localModule` (phase 14) still uses lambdas and is the example to avoid.
- Existing modules in `shared` and `core/navigation` will be converted later.

# Testing

- **Test results, not behavior.** Assert on what comes out (returned values, emitted state, what's on screen), not on how it was produced. A refactor that keeps results the same must not break tests.
- Avoid interaction assertions (`verify(...)` on internal calls) unless the interaction *is* the result, such as a call to an external service.
- **Tools (KMP-adapted):** `kotlin.test` for shared code in `test/` (runs on Android and iOS), with hand-written fakes instead of a mocking library. Robolectric only for Android-only UI tests in `test@android/`.
- **Screenshot tests:** Google's Compose Preview Screenshot Testing, built on previews (a dedicated skill will cover setup).
- **Previews are part of testing.** See the Android UI rules for preview coverage.

# UI phases

- Every phase that adds or changes UI ends with these two tasks, in this order, just before the phase is committed and opened as a PR:
  1. **Preview check:** render every new or changed preview (light, dark, 200% font) with the `render-previews` skill, compare each with its Figma frame, show the user each pair side by side with the differences marked, and fix what differs. Render again after the fix and show the new pairs.
  2. **Maestro tests:** write feature tests in `.maestro/tests/<feature>/` (assertions, no screenshots; add the folder to `.maestro/tests/config.yaml`) and a screenshot flow in `.maestro/flows/` for the states the PR shows. Check them with `maestro check-syntax`. Then run them on an emulator (AVD `medium_phone`), not the user's phone, with `scripts/feature-tests.sh` and `scripts/screenshots.sh`, and fix failures. No need to ask; subagents still never touch a device.
- Planning a UI phase (`/donatello:phase-new`) adds both tasks to `tasks.md`.
