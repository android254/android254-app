# Phase 20: Review

## Review 1: changes requested (2026-11-17, donald-okara)
- The invite candidate row should ideally be a Box, so the chip sits on top; or find another way to avoid squeezing the headline and supporting text.
- The app should be wrapped in a Surface that respects the Material background.
- Every screen must sit inside a Scaffold, not a Column. This is a hard rule.
- `talks_returning_title` ("Welcome back, speaker") is too generic and impersonal. It should use the logged-in user's first name, and fall back to "speaker" only when no user is logged in.

## Review 2: changes requested (2026-11-17, donald-okara)
- Animate the transition between steps.
- When a submit succeeds, show a success toast as we navigate to submitted talks.
- Do the same when the submit fails, since the talk will be in the outbox.

## Review 3: approved (2026-11-18, donald-okara)
- No comments.
