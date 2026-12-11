-- Match the already-applied remote migration that exposes all catalogue rows to read-only clients.
-- Verification status is metadata; public catalogue visibility must not depend on it.
drop policy if exists public_read_verified_models on public.models;
drop policy if exists public_read_verified_variants on public.model_variants;
drop policy if exists public_read_verified_images on public.model_images;

create policy public_read_all_models
  on public.models for select to anon, authenticated
  using (true);

create policy public_read_all_variants
  on public.model_variants for select to anon, authenticated
  using (true);

create policy public_read_all_images
  on public.model_images for select to anon, authenticated
  using (true);
