// MOTOPEDIA BD — Cloud Health Check Edge Function
import { createClient } from "https://esm.sh/@supabase/supabase-js@2.49.1";

const SUPABASE_URL = Deno.env.get("SUPABASE_URL") ?? "";
const SUPABASE_ANON_KEY = Deno.env.get("SUPABASE_ANON_KEY") ?? "";

Deno.serve(async () => {
  const supabase = createClient(SUPABASE_URL, SUPABASE_ANON_KEY);

  const [modelsRes, variantsRes, newsRes, runRes] = await Promise.all([
    supabase.from("models").select("id", { count: "exact", head: true }),
    supabase.from("model_variants").select("id", { count: "exact", head: true }),
    supabase.from("news_articles").select("id", { count: "exact", head: true }),
    supabase
      .from("pipeline_runs")
      .select("job_name,status,finished_at,models_updated,prices_updated,news_added")
      .order("started_at", { ascending: false })
      .limit(5),
  ]);

  return new Response(
    JSON.stringify({
      healthy: !modelsRes.error && !variantsRes.error,
      counts: {
        models: modelsRes.count ?? 0,
        variants: variantsRes.count ?? 0,
        news: newsRes.count ?? 0,
      },
      recentRuns: runRes.data ?? [],
      timestamp: new Date().toISOString(),
    }),
    { status: 200, headers: { "Content-Type": "application/json" } },
  );
});
