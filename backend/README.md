# Backend (Supabase)

The app's Supabase project: auth, and later database tables and policies, as a [Supabase CLI](https://supabase.com/docs/guides/local-development) project in `supabase/`.

**Rule: local first.** Every change is written here as a migration, run and tested on the local stack in Docker, and only then pushed to production, with the team's OK. Nobody edits the production schema in the dashboard.

## What's here

```
backend/supabase/
  config.toml       local stack config; auth mirrors production (GitHub + anonymous, email off)
  migrations/       schema, functions and RLS policies, as timestamped SQL files
  seed.sql          local test data (never runs in production)
  .env.example      template for the local GitHub OAuth secrets; copy to .env (gitignored)
```

## Production project

| | |
|---|---|
| Organization | Android254 App (Free plan) |
| Project | Android254 App, ref `tzrxirfqqifvoglskouh`, region Europe |
| URL | `https://tzrxirfqqifvoglskouh.supabase.co` |
| Auth | GitHub (OAuth app owned by the `android254` GitHub org), anonymous sign-ins, manual linking. Email off. |
| Redirect URL | `android254://auth/callback` (also the Site URL) |
| RLS | Enabled automatically on new `public` tables (`migrations/20261120140000_rls_auto_enable.sql`) |

The app reads the URL and publishable key from `androidApp/assets/supabase.properties` (gitignored). The `service_role` key, the database password and the GitHub client secret never go in the repo or the app.

## Prerequisites

- Docker Desktop, running.
- Supabase CLI: `brew install supabase/tap/supabase`.
- The local stack runs about 10 containers. On an 8 GB machine, close the Android emulator and Android Studio while it runs, and keep 15 GB or more of disk free.

## Local GitHub sign-in (one-time)

Production's OAuth app calls back to the hosted project, so local sign-in needs its own **dev** OAuth app:

1. GitHub → the `android254` org → Settings → Developer settings → OAuth Apps → New OAuth App.
2. Name `Android254 (local dev)`, Homepage `https://github.com/android254/android254-app`, Authorization callback URL `http://127.0.0.1:54321/auth/v1/callback`.
3. Generate a client secret. Copy `supabase/.env.example` to `supabase/.env` and fill in the client ID and secret.

Anonymous sign-in works locally without this.

## Daily use

Run these from `backend/`:

```sh
supabase start          # start the stack (first run downloads several GB of images)
supabase status         # URLs and local keys
supabase stop           # stop it; data is kept
supabase db reset       # rebuild the local DB from migrations/ and seed.sql
supabase migration new <name>   # new empty migration in migrations/
```

Local endpoints:

| | URL |
|---|---|
| API (from the Mac) | `http://127.0.0.1:54321` |
| API (from the Android emulator) | `http://10.0.2.2:54321` |
| Studio | `http://127.0.0.1:54323` |
| Email testing (Inbucket) | `http://127.0.0.1:54324` |

## Making a change

1. `supabase migration new <what>` and write the SQL, including RLS policies for any new table (RLS is on by default, so a table with no policies blocks all API access).
2. `supabase db reset`, then test it: in Studio, and from the app pointed at the local API.
3. Open a PR with the migration. Another developer reviews it.
4. After merge, and with the team's OK, push to production:
   ```sh
   supabase link --project-ref tzrxirfqqifvoglskouh
   supabase db push --dry-run   # check what will run
   supabase db push
   ```

Before the very first push, mark the auto-RLS migration as applied in production (it was run there by hand): `supabase migration repair --status applied 20261120140000`.

## Before release

- Add a CAPTCHA to anonymous sign-ins (Authentication → Attack Protection), so scripted guests can't inflate monthly active users.
