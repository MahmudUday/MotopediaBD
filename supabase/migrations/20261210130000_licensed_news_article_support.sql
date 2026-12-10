-- Licensed full-article support. Full text stays disabled unless a source's reuse rights are explicitly verified.
ALTER TABLE public.news_articles
  ADD COLUMN IF NOT EXISTS article_body_en TEXT,
  ADD COLUMN IF NOT EXISTS article_body_bn TEXT,
  ADD COLUMN IF NOT EXISTS content_license TEXT,
  ADD COLUMN IF NOT EXISTS content_permission_url TEXT;

ALTER TABLE public.source_monitors
  ADD COLUMN IF NOT EXISTS full_text_allowed BOOLEAN NOT NULL DEFAULT FALSE,
  ADD COLUMN IF NOT EXISTS content_license TEXT,
  ADD COLUMN IF NOT EXISTS permission_url TEXT;

COMMENT ON COLUMN public.source_monitors.full_text_allowed IS
  'Must remain false unless publisher terms or written permission explicitly allow full article republication in MOTOPEDIA BD.';
COMMENT ON COLUMN public.news_articles.article_body_en IS
  'Full article text only when the source is explicitly licensed for republication.';
COMMENT ON COLUMN public.news_articles.article_body_bn IS
  'A translation of licensed full article text only when translation is covered by the license.';

-- BikeBD terms prohibit reuse/reproduction/collection of licensed site materials.
-- Keep this source disabled until explicit written permission for this app is obtained.
UPDATE public.source_monitors
SET is_enabled = FALSE
WHERE source_name = 'BikeBD News RSS';
