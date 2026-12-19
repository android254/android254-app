# Organiser role: isOrganiser on /v1/me

**Review comment:** https://github.com/android254/android254-app/pull/221#pullrequestreview-6388651021

The app already reads `isOrganiser` from `GET /v1/me` and uses it to show check-in. Today nothing on the backend sets it, so it is always `false`. Members must not be able to set it themselves. This issue covers the backend work that makes the flag real and keeps it team-managed.

The contract change is in `docs/api/contract.md` (People section, Attendance section, changelog dated 2026-12-17).

## Work

1. **Migration: organisers table.** Add a team-managed table of organisers, keyed by member id.
   - Enable RLS on the table.
   - Add a `select` RLS policy limited to the caller's own row, so `/me` can read its own flag. Without a policy, RLS blocks all API reads.
   - Grant `select` explicitly (`grant select on public.<table> to authenticated;`, and `anon` only if `/me` ever reads it for a guest).
   - Explicitly `revoke insert, update, delete on public.<table> from anon, authenticated;`. The local stack auto-grants new tables, so this keeps local tests matching production. Rows are written by the team (Studio or a service role), never through the API.
2. **`GET /v1/me`** returns `isOrganiser` as `true` when the signed-in member has a row in the organisers table, and `false` otherwise.
3. **`PUT /v1/me`** ignores any `isOrganiser` field in the body. It must not write to the organisers table or to `members`.
4. **SQL helper for the check-in endpoints.** Add a function (for example `is_organiser()` for the caller) that the check-in endpoints call. When the caller isn't an organiser, the check-in endpoints return `FORBIDDEN` (`403`) for all four routes: `POST /v1/events/{eventId}/check-ins`, `POST /v1/events/{eventId}/check-ins/undo`, `GET /v1/events/{eventId}/check-in-summary` and `GET /v1/events/{eventId}/check-ins/recent`.
5. **Tests.**
   - pgTAP tests in `backend/supabase/tests/` proving that a member can't make themselves an organiser: an authenticated member can't insert, update or delete a row in the organisers table, and `PUT /v1/me` with `isOrganiser: true` leaves the flag `false`.
   - Cover the check-in helper: a non-organiser gets `FORBIDDEN`, an organiser doesn't.
   - Add `scripts/smoke.sh` coverage of `GET /v1/me` (`isOrganiser` is `false` for a new member) and `PUT /v1/me` (an `isOrganiser` field is ignored).
6. **Rollout, following `backend/README.md` "Making a change":**
   - Write the migration with `supabase migration new <what>`, with RLS and explicit grants. Production doesn't add grants for you, so a missing grant only shows up there as a `42501` (500).
   - Test locally: `supabase db reset`, `supabase test db`, and `scripts/smoke.sh` on the local Docker stack.
   - Open a PR. Another developer reviews it.
   - The merge deploys to staging. Check that the "Backend (staging)" run passes, and try a debug build against staging.
   - Push to production only after staging is good and with the team's OK.

## Acceptance

- `isOrganiser` is `true` only for members the team has added to the organisers table.
- No API path lets a member write `isOrganiser` or the organisers table.
- The four check-in endpoints return `FORBIDDEN` for a non-organiser.
- The pgTAP and smoke tests above pass locally, and on staging after the merge.
