DROP POLICY IF EXISTS "public_read_pipeline_runs"
ON public.pipeline_runs;

REVOKE SELECT ON TABLE public.pipeline_runs
FROM anon, authenticated;
