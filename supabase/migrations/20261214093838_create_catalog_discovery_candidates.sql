-- Persist structured bike discoveries without exposing unreviewed catalog data.
create table if not exists public.catalog_discovery_candidates (
  id uuid primary key default gen_random_uuid(),
  source_monitor_id uuid references public.source_monitors(id) on delete set null,
  source_name text not null,
  source_url text not null,
  item_url text not null,
  item_key text not null,
  brand_name text,
  model_name text not null,
  variant_name text,
  category text,
  displacement_cc integer,
  price_bdt integer,
  availability text,
  structured_data jsonb not null default '{}'::jsonb,
  confidence_score numeric(4,3) not null default 0,
  status text not null default 'pending_review'
    check (status in ('pending_review','approved','rejected','imported')),
  first_seen_at timestamptz not null default now(),
  last_seen_at timestamptz not null default now(),
  reviewed_at timestamptz,
  imported_model_id text,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  constraint catalog_discovery_candidates_source_item_key unique (source_url, item_key),
  constraint catalog_discovery_candidates_confidence_check check (confidence_score >= 0 and confidence_score <= 1),
  constraint catalog_discovery_candidates_price_check check (price_bdt is null or price_bdt > 0),
  constraint catalog_discovery_candidates_cc_check check (displacement_cc is null or displacement_cc between 1 and 2500)
);
create index if not exists catalog_discovery_candidates_status_seen_idx
  on public.catalog_discovery_candidates(status, last_seen_at desc);
create index if not exists catalog_discovery_candidates_brand_model_idx
  on public.catalog_discovery_candidates(lower(coalesce(brand_name,'')), lower(model_name));
alter table public.catalog_discovery_candidates enable row level security;
revoke all on public.catalog_discovery_candidates from anon, authenticated;
grant all on public.catalog_discovery_candidates to service_role;
