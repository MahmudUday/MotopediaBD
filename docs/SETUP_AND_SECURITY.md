# MOTOPEDIA BD — Cloud Setup, Security & Release Build Guide

## 1. Architecture Overview
- **Android Client (Kotlin + Jetpack Compose + Room + WorkManager)**:
  - Zero-account user experience: browsing, search, comparison, favorites, budget finder, and guides require no login.
  - Offline-first Room cache pre-seeded with `app/src/main/assets/seed/bd_motorcycles_seed.json`, synced incrementally with Supabase PostgREST when `SUPABASE_URL` and `SUPABASE_ANON_KEY` are configured.
  - Background daily checks via `WorkManager` trigger local Android notifications for newly discovered models, BDT price updates, and major news.
- **Supabase Backend (PostgreSQL + Storage + Edge Functions)**:
  - **Row Level Security (RLS)** enforces public read-only access on verified catalog tables (`brands`, `models`, `model_variants`, `model_images`, `price_history`, `news_articles`, `showrooms`, `guides`, `encyclopedia_entries`).
  - Zero direct write access for `anon` clients.
  - **Edge Functions**:
    - `sync-catalog`: Daily source monitor with domain allowlist, exponential-backoff retries, confidence scoring (`>= 0.80`), automatic `price_history` tracking, and error logging.
    - `sync-news`: Daily RSS ingestion and SHA-256 deduplication.
    - `submit-correction`: Rate-limited (5 requests/hour per hashed IP+device) community correction endpoint.
    - `health-check`: Public pipeline and catalog health status endpoint.

## 2. Supabase Provisioning Steps
1. Create a Supabase project at https://supabase.com.
2. Link and apply SQL migrations:
   ```bash
   supabase link --project-ref <YOUR_PROJECT_REF>
   supabase db push
   ```
3. Deploy Edge Functions:
   ```bash
   supabase functions deploy sync-catalog
   supabase functions deploy sync-news
   supabase functions deploy submit-correction
   supabase functions deploy health-check
   ```
4. Seed initial Bangladesh motorcycle data:
   ```bash
   SUPABASE_URL="https://<YOUR_PROJECT_REF>.supabase.co" \
   SUPABASE_SERVICE_ROLE_KEY="<YOUR_SERVICE_ROLE_KEY>" \
   node supabase/seed/seed_database.mjs
   ```

## 3. Secrets Configuration (CRITICAL)
- **In AI Studio (Secrets panel)**:
  - Set `SUPABASE_URL` (e.g. `https://<project-ref>.supabase.co`)
  - Set `SUPABASE_ANON_KEY` (public anon key only)
  - **NEVER** put `SUPABASE_SERVICE_ROLE_KEY` in `.env`, `.env.example`, or the Android APK.
- **In GitHub Repository Secrets (for CI/CD & daily cloud automation)**:
  - `SUPABASE_URL`
  - `SUPABASE_ANON_KEY`
  - `SUPABASE_SERVICE_ROLE_KEY` (used only inside GitHub Actions & Edge Functions)
  - `KEYSTORE_BASE64`, `STORE_PASSWORD`, `KEY_PASSWORD` (for signed Release APK builds)

## 4. Generating & Building a Signed Release APK
Generate an upload keystore (alias `upload` to match `app/build.gradle.kts`):
```bash
keytool -genkey -v -keystore my-upload-key.jks -alias upload -keyalg RSA -keysize 2048 -validity 10000
```
Then build locally with:
```bash
KEYSTORE_PATH="$(pwd)/my-upload-key.jks" STORE_PASSWORD="..." KEY_PASSWORD="..." ./gradlew :app:assembleRelease
```
