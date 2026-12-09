# MOTOPEDIA BD — Android Phone Deployment & Automation Guide

All backend provisioning, database seeding, daily syncs, and signed Release APK builds are automated via GitHub Actions so you can manage everything from your Android phone browser (Chrome/Brave) without a PC.

## 1. SQL Migrations Execution Order
1. `supabase/migrations/202612090001_initial_schema.sql` — Tables, indexes, `tsvector` full-text search, `price_history` trigger, and Row Level Security (RLS).
2. `supabase/migrations/202612090002_storage_and_cron.sql` — Public-read `official-bike-images` Storage bucket and `source_monitors` seed URLs.

## 2. Edge Functions (`supabase/functions/`)
1. `sync-catalog` — Collects permitted distributor/BikeBD updates, validates confidence (`>= 0.80`), tracks BDT price deltas, and logs runs/errors.
2. `sync-news` — Fetches RSS feeds, deduplicates by SHA-256 `external_hash`, and publishes verified motorcycle news.
3. `submit-correction` — Public rate-limited (5/hr) community correction endpoint.
4. `health-check` — Public health and pipeline status endpoint.

## 3. Required GitHub Repository Secrets
Add these in **GitHub Repository -> Settings -> Secrets and variables -> Actions**:
- `SUPABASE_URL`: Your Supabase Project URL (`https://<ref>.supabase.co`).
- `SUPABASE_ANON_KEY`: Public Supabase anon/publishable key (safe for APK, restricted by RLS).
- `SUPABASE_SERVICE_ROLE_KEY`: Admin backend key (used ONLY by GitHub Actions & Edge Functions; NEVER in APK).
- `SUPABASE_ACCESS_TOKEN`: Personal Access Token from `supabase.com/dashboard/account/tokens` for CI deployments.
- `SUPABASE_PROJECT_REF`: 20-character Project ID from Supabase **Project Settings -> General**.
- `SUPABASE_DB_PASSWORD`: Your Supabase PostgreSQL database password.
- `PIPELINE_CRON_SECRET`: Optional custom secret for triggering `sync-catalog` / `sync-news`.
- `KEYSTORE_BASE64`: Base64-encoded `my-upload-key.jks` upload keystore.
- `STORE_PASSWORD`: Password for the `.jks` keystore.
- `KEY_ALIAS`: Must be `upload` (matches `app/build.gradle.kts`).
- `KEY_PASSWORD`: Password for the `upload` key alias.

## 4. Workflows Configured
- `.github/workflows/supabase-deploy.yml`: Deploys migrations, Edge Functions, and runs `supabase/seed/seed_database.mjs`.
- `.github/workflows/daily-cloud-sync.yml`: Runs daily at 08:00 AM BST (`0 2 * * *` UTC), triggers `sync-catalog` & `sync-news`, verifies `health-check`, and exports 30-day JSON backup artifacts.
- `.github/workflows/android-release.yml`: Runs on every push to `main` and manual `workflow_dispatch`; runs `:app:testDebugUnitTest`, signs `:app:assembleRelease`, verifies with `apksigner`, and uploads `motopedia-bd-signed-release-apk`.
