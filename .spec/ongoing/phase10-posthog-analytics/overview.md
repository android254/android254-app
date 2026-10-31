# Phase 10: PostHog Analytics

## Goal

Give the app a product analytics layer before the feature phases start logging events. The layer is an `Analytics` interface that features depend on, backed by PostHog on Android and iOS. This covers roadmap Track C item 7 (the analytics interface) and settles the analytics vendor as PostHog.

## What This Phase Delivers

- An `Analytics` interface in `core/domain`, and a recording fake for tests.
- A PostHog implementation on Android (posthog-android) and on iOS (posthog-ios via `swiftPackage`), bound in Koin.
- Every event tagged with an `environment` property, `development` or `production`.
- The PostHog key supplied at build time from `POSTHOG_API_KEY`, never committed; builds without it send nothing.
- Automatic screen views from the Navigation 3 shell whenever the visible destination changes.
- A test event and screen views from both platforms confirmed in the PostHog US project.

## Out of Scope

- Feature events such as the onboarding events in `README.md`. Each feature phase logs its own events through `Analytics`.
- Identifying users at sign-in, and person profiles. Sign-in doesn't exist yet.
- A consent prompt or an in-app opt-out. Data collection is covered by the privacy policy (store submission, around Jan 8).
- Session replay, feature flags, surveys and experiments.
- Sentry work (phase 9).

## Success Criteria

- `./kotlin test -p android` passes with the analytics and screen-tracking tests.
- `./kotlin build -m androidApp -p android` passes, and `./kotlin build -m shared -p iosSimulatorArm64` passes once Xcode is installed.
- In PostHog's Activity view, a test event and `$screen` events from an Android phone and from the iOS simulator show `environment: development`.

## Related Docs

- `docs/roadmap.md`: Track C item 7, and the vendor decision around Dec 15.
- `docs/architecture.md`: Dependency injection, Modules, and Crash reporting (the same iOS `swiftPackage` approach).
- `docs/preferences.md`: Testing.
- `.spec/ongoing/phase9-sentry-release-pipeline/`, which carries the same Xcode dependency for iOS.
