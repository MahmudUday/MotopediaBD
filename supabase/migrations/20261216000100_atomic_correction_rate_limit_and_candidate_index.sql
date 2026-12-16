-- Atomic anonymous correction rate limiting and discovery FK lookup index.
CREATE INDEX IF NOT EXISTS catalog_discovery_candidates_source_monitor_id_idx
  ON public.catalog_discovery_candidates(source_monitor_id);

CREATE OR REPLACE FUNCTION public.consume_correction_rate_limit(p_submitter_hash text)
RETURNS boolean
LANGUAGE plpgsql
SECURITY INVOKER
SET search_path = pg_catalog, public
AS $$
DECLARE
  consumed integer;
BEGIN
  IF p_submitter_hash IS NULL OR length(p_submitter_hash) <> 64 THEN
    RETURN false;
  END IF;

  INSERT INTO public.submission_rate_limits (submitter_hash, window_start, request_count)
  VALUES (p_submitter_hash, clock_timestamp(), 1)
  ON CONFLICT (submitter_hash) DO UPDATE
    SET window_start = CASE
          WHEN public.submission_rate_limits.window_start <= clock_timestamp() - interval '1 hour'
            THEN clock_timestamp()
          ELSE public.submission_rate_limits.window_start
        END,
        request_count = CASE
          WHEN public.submission_rate_limits.window_start <= clock_timestamp() - interval '1 hour'
            THEN 1
          ELSE public.submission_rate_limits.request_count + 1
        END
    WHERE public.submission_rate_limits.window_start <= clock_timestamp() - interval '1 hour'
       OR public.submission_rate_limits.request_count < 5
  RETURNING 1 INTO consumed;

  RETURN COALESCE(consumed, 0) = 1;
END;
$$;

REVOKE ALL ON FUNCTION public.consume_correction_rate_limit(text)
  FROM PUBLIC, anon, authenticated;
GRANT EXECUTE ON FUNCTION public.consume_correction_rate_limit(text)
  TO service_role;
