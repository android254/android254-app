<!-- Copied from Donatello preferences on 2026-10-18; edit freely for this project. -->

# Model usage

- **Opus (main session):** brainstorming, interviews, planning phases, architecture questions, coordinating agents. Don't write code or read full diffs and build logs in the main session; delegate.
- **Haiku (`donatello:implementer`, `donatello:scout`):** implementing well-specified tasks, surveying repos, other legwork.
- **Sonnet (`donatello:reviewer`):** reviewing every implemented task against its spec and these preferences; fallback implementer.

## Escalation
- Review fails twice, or the implementer reports it's blocked → re-run the task with the implementer on Sonnet.
- Sonnet also fails, or the task turns out to need a design decision → stop and discuss in the main session.

## Keeping it cheap
- Pass agents paths and requirement IDs, not file contents.
- Agents report failures, not full logs.
- `/clear` between tasks; resume from the walkthrough's "Current state".

# Naming

- Mostly case by case; follow what the surrounding code does.
- **Screens:** Route + Content pattern. `ProfileRoute` connects to the ViewModel, collects state, and handles navigation and effects; `ProfileContent` is stateless, takes state and callbacks, and is what previews render.
- **Components:** `[Title][Type]`, e.g. `ProfileHeader`, `CelebrationSection`.

# Testing

- **Test results, not behavior.** Assert on what comes out (returned values, emitted state, what's on screen), not on how it was produced. A refactor that keeps results the same must not break tests.
- Avoid interaction assertions (`verify(...)` on internal calls) unless the interaction *is* the result, such as a call to an external service.
- **Tools (KMP-adapted):** `kotlin.test` for shared code in `test/` (runs on Android and iOS), with hand-written fakes instead of a mocking library. Robolectric only for Android-only UI tests in `test@android/`.
- **Screenshot tests:** Google's Compose Preview Screenshot Testing, built on previews (a dedicated skill will cover setup).
- **Previews are part of testing.** See the Android UI rules for preview coverage.
