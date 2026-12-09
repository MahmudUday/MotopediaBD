-- MOTOPEDIA BD — Initial PostgreSQL Schema, Indexes, Triggers & Row Level Security
-- Safe to run idempotently via Supabase CLI migrations.

CREATE EXTENSION IF NOT EXISTS pgcrypto;
CREATE EXTENSION IF NOT EXISTS pg_trgm;

-- 1. Brands
CREATE TABLE IF NOT EXISTS public.brands (
    id TEXT PRIMARY KEY,
    name TEXT NOT NULL UNIQUE,
    name_bn TEXT NOT NULL,
    country TEXT NOT NULL,
    official_distributor_bd TEXT,
    official_website TEXT,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 2. Models
CREATE TABLE IF NOT EXISTS public.models (
    id TEXT PRIMARY KEY,
    brand_id TEXT NOT NULL REFERENCES public.brands(id) ON DELETE RESTRICT,
    slug TEXT NOT NULL UNIQUE,
    name TEXT NOT NULL,
    name_bn TEXT NOT NULL,
    category TEXT NOT NULL CHECK (category IN ('Commuter', 'Sports', 'Naked', 'Cruiser', 'Scooter', 'Adventure', 'EV', 'Cafe Racer')),
    availability_status TEXT NOT NULL CHECK (availability_status IN ('current', 'discontinued', 'upcoming', 'grey_market')),
    cc INTEGER CHECK (cc IS NULL OR cc >= 0),
    is_featured BOOLEAN NOT NULL DEFAULT FALSE,
    is_trending BOOLEAN NOT NULL DEFAULT FALSE,
    popularity_score INTEGER NOT NULL DEFAULT 0,
    summary_en TEXT NOT NULL,
    summary_bn TEXT NOT NULL,
    launch_window_bd TEXT,
    official_source_url TEXT,
    verification_status TEXT NOT NULL DEFAULT 'verified' CHECK (verification_status IN ('verified', 'unverified', 'disputed')),
    confidence_score NUMERIC(3,2) NOT NULL DEFAULT 1.00 CHECK (confidence_score >= 0 AND confidence_score <= 1),
    verified_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    search_vector TSVECTOR GENERATED ALWAYS AS (
        to_tsvector('english', COALESCE(name, '') || ' ' || COALESCE(category, '') || ' ' || COALESCE(summary_en, ''))
    ) STORED,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_models_brand ON public.models(brand_id);
CREATE INDEX IF NOT EXISTS idx_models_status ON public.models(availability_status);
CREATE INDEX IF NOT EXISTS idx_models_category ON public.models(category);
CREATE INDEX IF NOT EXISTS idx_models_cc ON public.models(cc);
CREATE INDEX IF NOT EXISTS idx_models_search ON public.models USING GIN(search_vector);
CREATE INDEX IF NOT EXISTS idx_models_name_trgm ON public.models USING GIN(name gin_trgm_ops);

-- 3. Model Variants
CREATE TABLE IF NOT EXISTS public.model_variants (
    id TEXT PRIMARY KEY,
    model_id TEXT NOT NULL REFERENCES public.models(id) ON DELETE CASCADE,
    variant_name TEXT NOT NULL,
    variant_name_bn TEXT NOT NULL,
    is_default BOOLEAN NOT NULL DEFAULT FALSE,
    price_bdt INTEGER CHECK (price_bdt IS NULL OR price_bdt > 0),
    availability_status TEXT NOT NULL CHECK (availability_status IN ('current', 'discontinued', 'upcoming', 'grey_market')),
    engine_type TEXT,
    displacement_cc INTEGER,
    max_power TEXT,
    max_torque TEXT,
    cooling_system TEXT,
    fuel_system TEXT,
    transmission TEXT,
    clutch_type TEXT,
    abs_type TEXT,
    braking_front TEXT,
    braking_rear TEXT,
    front_suspension TEXT,
    rear_suspension TEXT,
    front_tire TEXT,
    rear_tire TEXT,
    kerb_weight_kg NUMERIC(5,1),
    fuel_capacity_l NUMERIC(4,1),
    seat_height_mm INTEGER,
    ground_clearance_mm INTEGER,
    claimed_mileage_kmpl TEXT,
    top_speed_kmph TEXT,
    lighting TEXT,
    instrument_cluster TEXT,
    features TEXT[] NOT NULL DEFAULT '{}',
    source_url TEXT,
    verification_status TEXT NOT NULL DEFAULT 'verified' CHECK (verification_status IN ('verified', 'unverified', 'disputed')),
    verified_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (model_id, variant_name)
);

CREATE INDEX IF NOT EXISTS idx_variants_model ON public.model_variants(model_id);
CREATE INDEX IF NOT EXISTS idx_variants_price ON public.model_variants(price_bdt);

-- 4. Model Images (Official / Authorized only; neutral placeholder used when null)
CREATE TABLE IF NOT EXISTS public.model_images (
    id TEXT PRIMARY KEY,
    model_id TEXT NOT NULL REFERENCES public.models(id) ON DELETE CASCADE,
    variant_id TEXT REFERENCES public.model_variants(id) ON DELETE SET NULL,
    storage_path TEXT,
    image_url TEXT,
    source_name TEXT NOT NULL,
    source_url TEXT,
    permission_status TEXT NOT NULL CHECK (permission_status IN ('manufacturer_authorized', 'distributor_authorized', 'editorial_permitted', 'pending_verification', 'neutral_placeholder')),
    verification_status TEXT NOT NULL DEFAULT 'verified' CHECK (verification_status IN ('verified', 'unverified', 'disputed')),
    verified_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    sort_order INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_images_model ON public.model_images(model_id);

-- 5. Price History
CREATE TABLE IF NOT EXISTS public.price_history (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    variant_id TEXT NOT NULL REFERENCES public.model_variants(id) ON DELETE CASCADE,
    model_id TEXT NOT NULL REFERENCES public.models(id) ON DELETE CASCADE,
    price_bdt INTEGER NOT NULL CHECK (price_bdt > 0),
    previous_price_bdt INTEGER,
    change_reason TEXT,
    source_url TEXT,
    recorded_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    verified_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_price_history_model ON public.price_history(model_id, recorded_at DESC);
CREATE INDEX IF NOT EXISTS idx_price_history_variant ON public.price_history(variant_id, recorded_at DESC);

-- 6. News Articles
CREATE TABLE IF NOT EXISTS public.news_articles (
    id TEXT PRIMARY KEY,
    external_hash TEXT NOT NULL UNIQUE,
    title_en TEXT NOT NULL,
    title_bn TEXT NOT NULL,
    summary_en TEXT NOT NULL,
    summary_bn TEXT NOT NULL,
    category TEXT NOT NULL CHECK (category IN ('launch', 'price_update', 'review', 'regulation')),
    brand_name TEXT,
    source_name TEXT NOT NULL,
    source_url TEXT NOT NULL,
    image_url TEXT,
    published_at TIMESTAMPTZ NOT NULL,
    verification_status TEXT NOT NULL DEFAULT 'verified' CHECK (verification_status IN ('verified', 'unverified', 'disputed')),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_news_published ON public.news_articles(published_at DESC);

-- 7. Bangladesh Showroom Directory
CREATE TABLE IF NOT EXISTS public.showrooms (
    id TEXT PRIMARY KEY,
    brand_id TEXT REFERENCES public.brands(id) ON DELETE SET NULL,
    brand_name TEXT NOT NULL,
    name TEXT NOT NULL,
    division TEXT NOT NULL,
    district TEXT NOT NULL,
    address TEXT NOT NULL,
    phone TEXT,
    latitude DOUBLE PRECISION,
    longitude DOUBLE PRECISION,
    is_authorized BOOLEAN NOT NULL DEFAULT TRUE,
    source_url TEXT,
    verified_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_showrooms_division ON public.showrooms(division, district);

-- 8. Maintenance & Troubleshooting Guides
CREATE TABLE IF NOT EXISTS public.guides (
    id TEXT PRIMARY KEY,
    slug TEXT NOT NULL UNIQUE,
    title_en TEXT NOT NULL,
    title_bn TEXT NOT NULL,
    category TEXT NOT NULL,
    difficulty TEXT NOT NULL,
    summary_en TEXT NOT NULL,
    summary_bn TEXT NOT NULL,
    steps_en JSONB NOT NULL DEFAULT '[]'::jsonb,
    steps_bn JSONB NOT NULL DEFAULT '[]'::jsonb,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 9. Technical Motorcycle Encyclopedia
CREATE TABLE IF NOT EXISTS public.encyclopedia_entries (
    id TEXT PRIMARY KEY,
    slug TEXT NOT NULL UNIQUE,
    term_en TEXT NOT NULL,
    term_bn TEXT NOT NULL,
    category TEXT NOT NULL,
    short_def_en TEXT NOT NULL,
    short_def_bn TEXT NOT NULL,
    detail_en TEXT NOT NULL,
    detail_bn TEXT NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 10. Community Corrections (submitted exclusively via rate-limited Edge Function)
CREATE TABLE IF NOT EXISTS public.community_corrections (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    model_id TEXT NOT NULL REFERENCES public.models(id) ON DELETE CASCADE,
    variant_id TEXT REFERENCES public.model_variants(id) ON DELETE SET NULL,
    field_name TEXT NOT NULL,
    current_value TEXT,
    suggested_value TEXT NOT NULL,
    evidence_url TEXT,
    notes TEXT,
    submitter_hash TEXT NOT NULL,
    status TEXT NOT NULL DEFAULT 'pending_auto_verify' CHECK (status IN ('pending_auto_verify', 'auto_verified', 'rejected')),
    confidence_score NUMERIC(3,2) DEFAULT 0.00,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 11. Rate Limiting & Automation Monitoring
CREATE TABLE IF NOT EXISTS public.submission_rate_limits (
    submitter_hash TEXT PRIMARY KEY,
    window_start TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    request_count INTEGER NOT NULL DEFAULT 1
);

CREATE TABLE IF NOT EXISTS public.source_monitors (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    source_name TEXT NOT NULL UNIQUE,
    source_type TEXT NOT NULL CHECK (source_type IN ('rss', 'json_feed', 'distributor_page')),
    feed_url TEXT NOT NULL,
    allowed_domain TEXT NOT NULL,
    is_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    last_etag TEXT,
    last_checked_at TIMESTAMPTZ,
    consecutive_failures INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS public.pipeline_runs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    job_name TEXT NOT NULL,
    status TEXT NOT NULL CHECK (status IN ('running', 'success', 'partial', 'failed')),
    models_checked INTEGER NOT NULL DEFAULT 0,
    models_updated INTEGER NOT NULL DEFAULT 0,
    prices_updated INTEGER NOT NULL DEFAULT 0,
    news_added INTEGER NOT NULL DEFAULT 0,
    errors_count INTEGER NOT NULL DEFAULT 0,
    started_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    finished_at TIMESTAMPTZ
);

CREATE TABLE IF NOT EXISTS public.pipeline_errors (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    run_id UUID REFERENCES public.pipeline_runs(id) ON DELETE CASCADE,
    source_name TEXT NOT NULL,
    error_message TEXT NOT NULL,
    retry_count INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- Triggers: Updated timestamp + automatic price_history recording
CREATE OR REPLACE FUNCTION public.touch_updated_at()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = NOW();
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_brands_updated ON public.brands;
CREATE TRIGGER trg_brands_updated BEFORE UPDATE ON public.brands FOR EACH ROW EXECUTE FUNCTION public.touch_updated_at();

DROP TRIGGER IF EXISTS trg_models_updated ON public.models;
CREATE TRIGGER trg_models_updated BEFORE UPDATE ON public.models FOR EACH ROW EXECUTE FUNCTION public.touch_updated_at();

DROP TRIGGER IF EXISTS trg_variants_updated ON public.model_variants;
CREATE TRIGGER trg_variants_updated BEFORE UPDATE ON public.model_variants FOR EACH ROW EXECUTE FUNCTION public.touch_updated_at();

CREATE OR REPLACE FUNCTION public.record_variant_price_change()
RETURNS TRIGGER AS $$
BEGIN
    IF NEW.price_bdt IS NOT NULL AND NEW.verification_status = 'verified' AND (
        OLD.price_bdt IS DISTINCT FROM NEW.price_bdt
    ) THEN
        INSERT INTO public.price_history (variant_id, model_id, price_bdt, previous_price_bdt, change_reason, source_url, verified_at)
        VALUES (NEW.id, NEW.model_id, NEW.price_bdt, OLD.price_bdt, 'automated_sync_update', NEW.source_url, NEW.verified_at);
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql SECURITY DEFINER;

DROP TRIGGER IF EXISTS trg_variant_price_change ON public.model_variants;
CREATE TRIGGER trg_variant_price_change
AFTER UPDATE ON public.model_variants
FOR EACH ROW EXECUTE FUNCTION public.record_variant_price_change();

-- ROW LEVEL SECURITY (Zero-trust public read-only catalog, service_role exclusive writes)
ALTER TABLE public.brands ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.models ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.model_variants ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.model_images ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.price_history ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.news_articles ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.showrooms ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.guides ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.encyclopedia_entries ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.community_corrections ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.submission_rate_limits ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.source_monitors ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.pipeline_runs ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.pipeline_errors ENABLE ROW LEVEL SECURITY;

-- Public read policies (only verified records exposed to anon/authenticated clients)
DROP POLICY IF EXISTS "public_read_brands" ON public.brands;
CREATE POLICY "public_read_brands" ON public.brands FOR SELECT TO anon, authenticated USING (is_active = TRUE);

DROP POLICY IF EXISTS "public_read_verified_models" ON public.models;
CREATE POLICY "public_read_verified_models" ON public.models FOR SELECT TO anon, authenticated USING (verification_status = 'verified');

DROP POLICY IF EXISTS "public_read_verified_variants" ON public.model_variants;
CREATE POLICY "public_read_verified_variants" ON public.model_variants FOR SELECT TO anon, authenticated USING (verification_status = 'verified');

DROP POLICY IF EXISTS "public_read_verified_images" ON public.model_images;
CREATE POLICY "public_read_verified_images" ON public.model_images FOR SELECT TO anon, authenticated USING (verification_status = 'verified');

DROP POLICY IF EXISTS "public_read_price_history" ON public.price_history;
CREATE POLICY "public_read_price_history" ON public.price_history FOR SELECT TO anon, authenticated USING (TRUE);

DROP POLICY IF EXISTS "public_read_verified_news" ON public.news_articles;
CREATE POLICY "public_read_verified_news" ON public.news_articles FOR SELECT TO anon, authenticated USING (verification_status = 'verified');

DROP POLICY IF EXISTS "public_read_showrooms" ON public.showrooms;
CREATE POLICY "public_read_showrooms" ON public.showrooms FOR SELECT TO anon, authenticated USING (TRUE);

DROP POLICY IF EXISTS "public_read_guides" ON public.guides;
CREATE POLICY "public_read_guides" ON public.guides FOR SELECT TO anon, authenticated USING (TRUE);

DROP POLICY IF EXISTS "public_read_encyclopedia" ON public.encyclopedia_entries;
CREATE POLICY "public_read_encyclopedia" ON public.encyclopedia_entries FOR SELECT TO anon, authenticated USING (TRUE);

DROP POLICY IF EXISTS "public_read_pipeline_runs" ON public.pipeline_runs;
CREATE POLICY "public_read_pipeline_runs" ON public.pipeline_runs FOR SELECT TO anon, authenticated USING (TRUE);

-- Note: community_corrections, submission_rate_limits, source_monitors, and pipeline_errors have NO anon/authenticated policies,
-- meaning only service_role (Edge Functions) can read or write them.
