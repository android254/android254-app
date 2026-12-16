# Phase 31: Staging environment

## Goal

Give the team a hosted backend that isn't production, so a backend change or a debug build can't harm real members' data. It should be in place before the public release around 17 January, and before account deletion (#85) is built.

## Already Done (2026-12-15)

- The staging Supabase project exists: ref `rwboreklayxvslsliztx`, region Paris, in its own Supabase account and organization.
- All 6 migrations and all 6 Edge Functions are deployed, and `scripts/smoke.sh --public-only` passes 13 of 13.
- Auth is set up like production: GitHub (its own OAuth app, `Android254 (staging)`) and anonymous on, email off, redirect URL `android254://auth/callback`.

## What This Phase Delivers

- **Debug builds use staging without any setup.** A new contributor can clone, run and sign in. Release builds use production.
- **The release workflow checks its backend.** It fails if the bundle doesn't point at production.
- **Sample events on staging** that stay in the future.
- **Automatic deploys to staging** when a change to `backend/supabase/` merges to `main`, followed by the smoke test.
- Docs for all of it, including how to switch a build between backends.

## Pull Requests

Merged in this order:

1. App config: tasks 1 to 3
2. Backend deploys: tasks 4 to 6

## Needed From the Maintainer

- The repository secret `STAGING_SUPABASE_ACCESS_TOKEN`, before task 6. It should be a new token limited to the staging project, not the one used for the first setup.
- A GitHub and a guest sign-in on a real phone against staging, in task 3.

## Out of Scope

- **Automatic production deploys.** They stay manual, with the team's OK.
- **A separate application ID for staging.** Staging and production builds can't be installed side by side yet.
- **Moving beta testers.** They stay on production, so their accounts and RSVPs carry over to the release.
- **Auth settings from CI.** They're changed by hand and recorded in `backend/README.md`.
- **The full member smoke test on staging.** It needs the service role key and the JWT secret, which we don't want in CI. The local stack covers it.
- **Running `supabase test db` on pull requests.** Worth doing, but separate.

## Success Criteria

- A fresh clone with no `supabase.properties`, built in debug, signs in with GitHub and as a guest against staging.
- The release workflow's bundle points at production.
- A merged backend change reaches staging without anyone running a command, and a failed deploy shows as a failed workflow run.
- `GET /v1/chapters/chp_nairobi/events` on staging always has an upcoming event after a deploy.
- `./kotlin test -p android`, `./kotlin build -m androidApp -p android` and `scripts/lint.sh` pass.

## Related Docs

- No issue exists for this yet. Related: #85 (account deletion), #128 (beta), #129 (hardening and release).
- `backend/README.md`, `README.md` → Getting started, `docs/architecture.md` → Decisions, `.claude/skills/run-on-device/SKILL.md`.
