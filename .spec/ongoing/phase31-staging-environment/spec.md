# Phase 31: Specification

## Requirements

### R1. Which backend a build uses
- With a valid `supabase.properties`, the app uses that file, in debug and release.
- Without one, a debug build uses the staging project.
- Without one, a release build uses the placeholder `https://example.supabase.co`, so it fails visibly and never sends real members to staging.
- This holds on Android and iOS.
- **Check:** unit tests for debug with no file, release with no file, and a file present.

### R2. Debug flag on iOS
- `BuildFlags.isDebug` is true in a debug iOS binary and false in a release one. Today it's always false on iOS.
- **Check:** the iOS app compiles; a debug build on the simulator reaches staging.

### R3. Release workflow
- The release workflow writes the production config from the `SUPABASE_URL` and `SUPABASE_PUBLISHABLE_KEY` secrets, and fails when either is missing.
- After the build, it fails unless the bundle's `supabase.properties` holds the production project's URL. The message never prints the key.
- **Check:** a manual run of the workflow passes; the check run by hand against a bundle built with the staging URL fails.

### R4. Sample events on staging
- Staging holds the events, sessions, speakers, venue and sponsor from `seed.sql`.
- After each deploy, `evt_nairobi_next` starts at least 7 days from now. When it would be sooner, every seeded event and its sessions move forward by the same whole number of days, so their order and times of day don't change.
- RSVPs, members and any event not in `seed.sql` are left alone.
- Seed data never reaches production.
- **Check:** a database test that ages the seeded events, runs the refresh and checks the dates, the sessions and an unrelated event.

### R5. Deploys to staging
- A push to `main` that changes `backend/supabase/**` or the workflow file deploys migrations, seed data and all functions to staging, then runs `scripts/smoke.sh --public-only` against it.
- The workflow can also be started by hand.
- Two deploys never run at once, and a running deploy isn't cancelled.
- The project ref is fixed to staging in the workflow, and its token can only reach staging.
- A missing secret, a failed migration or a failed smoke check fails the run with a clear message.
- **Check:** a manual run after the merge passes; its log shows the staging ref and 13 passing checks.

### R6. Docs
- `backend/README.md` describes both projects, the order of a change (local, then merge, then staging, then production with the team's OK), the staging auth settings, and how to deploy to staging by hand without changing the repo's production link.
- `README.md` says that debug builds need no setup, and how to point a build at another backend.
- The docs warn that switching backend on an installed app needs its data cleared first, because the saved session and cache belong to the other project.
- `docs/architecture.md` records the decisions in `design.md`, and the `run-on-device` skill matches the new behaviour.
- **Check:** read each against the workflow and the code.

## Non-Functional Requirements

- **NF1. Secrets:** only project URLs and publishable keys are committed. Access tokens, database passwords, OAuth secrets and service role keys never are, and no log prints them.
