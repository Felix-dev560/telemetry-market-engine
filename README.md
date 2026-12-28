# telemetry-market-engine

A consent-based market research app for a final-year project. People choose to take part, see exactly what is collected, and can withdraw at any time. The app reports what people in each area are interested in, and only shows groups of at least five people.

## Scope

- Android app (Kotlin) for opt-in participants.
- Admin dashboard and API on Vercel with Supabase (planned).
- No VPN, accessibility access, browsing-history capture or background tracking.
- No payments.

See [docs/PRIVACY_NOTICE.md](docs/PRIVACY_NOTICE.md) for what is and is not collected.

## Status

- Version 0.2.0: consent screen, session diary (category, state, area, 30-minute sessions kept on the phone), withdrawal, and an APK build workflow.
- Sessions are not yet sent to the research database. Only the local diary is built.

## Build

Every push to `main` builds a debug APK through GitHub Actions. Download it from the workflow run's Artifacts section.
