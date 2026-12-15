# Phase 31: Design

### Staging is a second Supabase project
**Decision:** Staging is a separate project, in a separate Supabase account, with its own GitHub OAuth app.
**Why:** It gives full isolation on the Free plan, and no staging credential can reach production.
**Tradeoff:** Settings made in a dashboard have to be made twice. The CLI login used for production can't see staging.

### Staging's URL and publishable key are committed
**Decision:** `BackendConfig` holds staging's URL and publishable key as the debug default. Production's stay in a gitignored file and in GitHub secrets.
**Why:** A publishable key is made to ship inside apps, and row-level security protects the data. Committing it removes a setup step that has already caused failed sign-ins, and nobody has to ask a maintainer for keys.
**Tradeoff:** Anyone with the repo can create guest accounts on staging. It holds no real data, and the key can be rotated.

### A release build never falls back to staging
**Decision:** The fallback depends on `BuildFlags.isDebug`. Release keeps today's placeholder, and the release workflow checks the finished bundle.
**Why:** A release that quietly used staging would look healthy while real members signed up in the wrong place. A broken one is noticed at once.
**Tradeoff:** iOS has no release workflow yet, so a TestFlight build still relies on someone running `scripts/supabase-key.sh` with the production values.

### iOS gets a real debug flag
**Decision:** `appModule` gets its default `BuildFlags` from `defaultBuildFlags()`, which reads `Platform.isDebugBinary` on iOS, as Sentry's setup already does. The iOS module doesn't override it, because a second `BuildFlags` declaration in `shared` breaks the native build (Koin's compiler plugin generates clashing signatures).
**Why:** Without it, a debug iOS build would fall back to the placeholder.
**Tradeoff:** Anything else that reads the flag changes too: the debug menu on Profile appears in debug iOS builds, as it was meant to.

### Sample events are moved, not recreated
**Decision:** Staging is seeded from `seed.sql`, and a separate SQL file moves the seeded events forward when the next one gets close.
**Why:** `seed.sql` sets dates relative to the day it runs and skips rows that exist, so staging's events would all be in the past after a month. Deleting and adding them again would also delete testers' RSVPs.
**Tradeoff:** The dates only move on a deploy or a manual run. If nobody deploys for a month, someone has to start the workflow.

### Merging deploys to staging, a person deploys to production
**Decision:** CI deploys `main` to staging. Production stays a manual step afterwards.
**Why:** Staging then always matches `main`, and it catches what the local stack hides, such as a missing grant. The team's rule of approving every production push stays.
**Tradeoff:** A bad migration reaches staging before anyone sees it fail there. It's fixed with a new migration, as it would be in production.
