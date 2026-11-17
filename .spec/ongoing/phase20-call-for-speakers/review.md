# Phase 20: Review

## Review 1: changes requested (2026-11-17, donald-okara)
- The invite candidate row should ideally be a Box, so the chip sits on top; or find another way to avoid squeezing the headline and supporting text.
- The app should be wrapped in a Surface that respects the Material background.
- Every screen must sit inside a Scaffold, not a Column. This is a hard rule.
- `talks_returning_title` ("Welcome back, speaker") is too generic and impersonal. It should use the logged-in user's first name, and fall back to "speaker" only when no user is logged in.
