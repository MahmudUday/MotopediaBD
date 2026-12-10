REVOKE ALL PRIVILEGES ON ALL TABLES IN SCHEMA public
FROM anon, authenticated;

GRANT USAGE ON SCHEMA public TO anon, authenticated;

GRANT SELECT ON TABLE
  public.brands,
  public.models,
  public.model_variants,
  public.model_images,
  public.price_history,
  public.news_articles,
  public.showrooms,
  public.guides,
  public.encyclopedia_entries,
  public.pipeline_runs
TO anon, authenticated;

REVOKE ALL PRIVILEGES ON TABLE
  public.community_corrections,
  public.submission_rate_limits,
  public.source_monitors,
  public.pipeline_errors
FROM anon, authenticated;

ALTER FUNCTION public.touch_updated_at()
SET search_path = pg_catalog;

ALTER FUNCTION public.record_variant_price_change()
SET search_path = pg_catalog;

REVOKE ALL PRIVILEGES
ON FUNCTION public.record_variant_price_change()
FROM PUBLIC, anon, authenticated;
