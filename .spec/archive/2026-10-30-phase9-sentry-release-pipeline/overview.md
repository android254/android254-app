# Phase 9: Sentry Release Pipeline

## Goal

Make the Sentry setup from commit `275b78e` production-ready. Release builds should report readable stack traces, the Play bundle's R8 mapping should reach Sentry from a single build, and iOS should be verified the same way Android was. The verification error ANDROID-254-1 is the baseline.

## What This Phase Delivers

- Tests for the Sentry options (environment, release, trace sampling), with a lower trace sample rate in production.
- `scripts/sentry-release-android.sh` split into `prepare` and `upload`, so a CI build step can run between them. Running it with no argument does the whole flow.
- A Play bundle (AAB) build that is minified, with its `mapping.txt` uploadable under the UUID the bundle carries.
- Toast action errors reported to Sentry through `onActionError`.
- An R8 mapping upload verified for real: an error from a release build shows deobfuscated frames in Sentry.
- iOS compiled, plus a test error from iOS confirmed in Sentry.
- Optional: `.github/workflows/release.yml` that uses the split script.

## Out of Scope

- Other Sentry signals: session replay, profiling, logs, user feedback.
- Alerts, and Sentry release creation or suspect commits (`sentry-cli releases`). Do these after the release workflow exists.
- iOS dSYM upload. Do it after iOS is verified, in a later phase.
- Picking the analytics vendor (roadmap, around Dec 15).
- Store submission and signing setup.

## Success Criteria

- `./kotlin test -p android` passes with the Sentry options tests.
- `scripts/sentry-release-android.sh prepare`, then a release bundle build, then `scripts/sentry-release-android.sh upload` together upload one mapping, matching the bundle's UUID.
- In Sentry, an error from a release build on the phone shows `MainActivity`-level frame names, not obfuscated ones.
- An iOS test error appears in `org-5n/android-254` with `environment: development` and a release set.

## Related Docs

- `docs/architecture.md`, "Crash reporting" section.
- `docs/preferences.md`, Testing and Keeping it cheap.
- `docs/roadmap.md`, Hardening and release.
