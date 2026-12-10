-- MOTOPEDIA BD: centralized source attribution and usage-rights registry
-- Every imported fact, news item, and image can reference one or more attribution records.

CREATE TABLE IF NOT EXISTS public.content_attributions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    content_type TEXT NOT NULL CHECK (
        content_type IN ('model', 'variant', 'image', 'news', 'showroom', 'guide', 'encyclopedia', 'price')
    ),
    content_id TEXT NOT NULL,
    source_name TEXT NOT NULL,
    source_url TEXT NOT NULL,
    creator_name TEXT,
    publisher_name TEXT,
    credit_line TEXT,
    license_name TEXT,
    license_url TEXT,
    usage_rights_status TEXT NOT NULL DEFAULT 'link_only' CHECK (
        usage_rights_status IN (
            'permission_confirmed',
            'license_confirmed',
            'public_domain',
            'link_only',
            'pending_review',
            'denied'
        )
    ),
    attribution_required BOOLEAN NOT NULL DEFAULT TRUE,
    verification_notes TEXT,
    verified_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (content_type, content_id, source_url)
);

CREATE INDEX IF NOT EXISTS idx_content_attributions_content
    ON public.content_attributions(content_type, content_id);
CREATE INDEX IF NOT EXISTS idx_content_attributions_rights
    ON public.content_attributions(usage_rights_status);

ALTER TABLE public.content_attributions ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "public_read_verified_attributions" ON public.content_attributions;
CREATE POLICY "public_read_verified_attributions"
    ON public.content_attributions
    FOR SELECT TO anon, authenticated
    USING (verified_at IS NOT NULL AND usage_rights_status <> 'denied');

REVOKE ALL PRIVILEGES ON TABLE public.content_attributions FROM anon, authenticated;
GRANT SELECT ON TABLE public.content_attributions TO anon, authenticated;

GRANT SELECT, INSERT, UPDATE, DELETE
    ON TABLE public.content_attributions TO service_role;

COMMENT ON TABLE public.content_attributions IS
    'Source credits, original links, creator/publisher attribution, and usage-rights status for all imported MOTOPEDIA BD content. Attribution does not itself grant reuse permission.';
COMMENT ON COLUMN public.content_attributions.usage_rights_status IS
    'permission_confirmed/license_confirmed/public_domain allow reuse subject to terms; link_only is citation/reference only; pending_review and denied must not be republished.';
COMMENT ON COLUMN public.content_attributions.credit_line IS
    'Human-readable attribution line displayed in the app.';
