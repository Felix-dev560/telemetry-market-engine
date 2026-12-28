# telemetry-market-engine

A consent-based market research app for a final-year project. People choose to take part, see exactly what is collected, and can withdraw at any time. The app reports what people in each area are interested in, and only shows groups of at least five people.

## Scope

- Android app (Kotlin) for opt-in participants.
- Admin dashboard and API on Vercel with Supabase (planned).
- No VPN, accessibility access, browsing-history capture or background tracking.
- No payments.

See [docs/PRIVACY_NOTICE.md](docs/PRIVACY_NOTICE.md) for what is and is not collected.

## Layout

- `app/`: the Android app (consent, login, settings, session diary, sending sessions).
- `api/`: server routes for signup, login, refresh, settings, sessions and account deletion (Vercel functions).
- `lib/`: shared server helpers.
- `supabase/`: database schema and the account migration.
- `docs/PRIVACY_NOTICE.md`: what is and is not collected.

## Setup on Vercel and Supabase

1. Run `supabase/schema.sql`, then `supabase/migration_accounts.sql`, once each in the Supabase SQL Editor.
2. In Vercel, set `SUPABASE_URL`, `SUPABASE_ANON_KEY` and `SUPABASE_SERVICE_ROLE_KEY`, then redeploy.

## Status

- Version 0.3.0: consent, account (email and password), settings with a collecting switch, session diary, sending sessions to the server, location check (fake GPS only), and account deletion.
- The admin dashboard is not built yet.

## Build

Every push to `main` builds a debug APK through GitHub Actions. Download it from the workflow run's Artifacts section.
