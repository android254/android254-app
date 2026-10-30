# Phase 10: Design

### PostHog as the analytics vendor, US cloud
**Decision:** product analytics go to PostHog's US cloud project (`https://us.i.posthog.com`).
**Why:** the user chose PostHog and already has a US project (2026-10-30). This settles the roadmap's analytics vendor item early.
**Tradeoff:** analytics data sits in the US while Sentry data sits in the EU. The privacy policy has to name both.

### Interface in core/domain, SDKs per platform
**Decision:** `Analytics` lives in `core/domain`. The PostHog implementations live in `shared`'s platform source sets (`src@android`, `src@ios`) and are bound in `appModule`.
**Why:** PostHog has no official Kotlin Multiplatform SDK. Features already depend on `core/domain` and must not see an SDK, and `shared` is where the app is assembled.
**Tradeoff:** there are two implementations to keep in step. iOS depends on `swiftPackage` linking through the Kotlin Toolchain, which is the same open risk Sentry has (phase 9, R6).

### No consent prompt; covered by the privacy policy
**Decision:** analytics are on by default, with no in-app consent prompt or opt-out, and person profiles are created only for identified users.
**Why:** the user's call: collection is disclosed in the privacy policy due for store submission.
**Tradeoff:** if a store or legal review later asks for consent, an opt-out has to be added behind `Analytics`. The interface keeps that change in one place.

### Recording fake in shared tests for now
**Decision:** the recording fake `RecordingAnalytics` lives in `shared/test` until a shared testing module exists.
**Why:** no test-fixtures module exists yet, and the preferences call for hand-written fakes.
**Tradeoff:** feature modules can't reuse it until it moves. Move it when the first feature phase needs it.
