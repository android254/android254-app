# Phase 15: Review

## Review 1: changes requested (2026-11-04, donald-okara)
- Add reusable `offlineFirstWrite` and `persistentWrite` calls: one that writes to an outbox first and tries later (e.g. drafts), and one that retries with exponential backoff (e.g. RSVP). See `offlineFirstWrite` in intellisoft.
