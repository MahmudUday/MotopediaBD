// MOTOPEDIA BD — Automated Motorcycle News & Launch Feed Edge Function
import { createClient } from "https://esm.sh/@supabase/supabase-js@2.49.1";

const SUPABASE_URL = Deno.env.get("SUPABASE_URL") ?? "";
const SUPABASE_SERVICE_ROLE_KEY = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? "";
const CRON_SECRET = Deno.env.get("PIPELINE_CRON_SECRET") ?? "";

async function sha256Hex(input: string): Promise<string> {
  const encoded = new TextEncoder().encode(input);
  const hashBuffer = await crypto.subtle.digest("SHA-256", encoded);
  return Array.from(new Uint8Array(hashBuffer))
    .map((b) => b.toString(16).padStart(2, "0"))
    .join("");
}

function stripTags(raw: string): string {
  return raw
    .replace(/<!\[CDATA\[([\s\S]*?)\]\]>/g, "$1")
    .replace(/<[^>]+>/g, " ")
    .replace(/\s+/g, " ")
    .trim();
}

function classifyNewsCategory(title: string, summary: string): "launch" | "price_update" | "review" | "regulation" {
  const text = `${title} ${summary}`.toLowerCase();
  if (text.includes("price") || text.includes("offer") || text.includes("cashback") || text.includes("tk")) {
    return "price_update";
  }
  if (text.includes("launch") || text.includes("upcoming") || text.includes("unveil") || text.includes("cc limit")) {
    return text.includes("brta") || text.includes("limit") || text.includes("policy") ? "regulation" : "launch";
  }
  if (text.includes("brta") || text.includes("helmet") || text.includes("traffic") || text.includes("tax")) {
    return "regulation";
  }
  return "review";
}

function parseRssItems(xml: string) {
  const items: Array<{ title: string; link: string; description: string; pubDate: string }> = [];
  const itemMatches = xml.matchAll(/<item>([\s\S]*?)<\/item>/gi);
  for (const match of itemMatches) {
    const block = match[1];
    const title = stripTags(block.match(/<title>([\s\S]*?)<\/title>/i)?.[1] ?? "");
    const link = stripTags(block.match(/<link>([\s\S]*?)<\/link>/i)?.[1] ?? "");
    const description = stripTags(block.match(/<description>([\s\S]*?)<\/description>/i)?.[1] ?? "").slice(0, 320);
    const pubDate = stripTags(block.match(/<pubDate>([\s\S]*?)<\/pubDate>/i)?.[1] ?? "");
    if (title && link.startsWith("https://")) {
      items.push({ title, link, description, pubDate });
    }
    if (items.length >= 25) break;
  }
  return items;
}

Deno.serve(async (req) => {
  if (req.method !== "POST") {
    return new Response(JSON.stringify({ error: "Method not allowed" }), { status: 405 });
  }

  const authHeader = req.headers.get("Authorization") ?? "";
  const cronHeader = req.headers.get("x-pipeline-secret") ?? "";
  const isAuthorized =
    (SUPABASE_SERVICE_ROLE_KEY && authHeader === `Bearer ${SUPABASE_SERVICE_ROLE_KEY}`) ||
    (CRON_SECRET && cronHeader === CRON_SECRET);

  if (!isAuthorized) {
    return new Response(JSON.stringify({ error: "Unauthorized" }), { status: 401 });
  }

  const supabase = createClient(SUPABASE_URL, SUPABASE_SERVICE_ROLE_KEY);
  const { data: runRow } = await supabase
    .from("pipeline_runs")
    .insert({ job_name: "sync-news", status: "running" })
    .select("id")
    .single();

  let newsAdded = 0;
  let errorsCount = 0;

  try {
    const { data: rssSources } = await supabase
      .from("source_monitors")
      .select("*")
      .eq("is_enabled", true)
      .eq("source_type", "rss");

    for (const source of rssSources ?? []) {
      try {
        const parsedUrl = new URL(source.feed_url);
        if (parsedUrl.protocol !== "https:" || parsedUrl.hostname !== source.allowed_domain) {
          throw new Error(`Invalid RSS source domain: ${source.feed_url}`);
        }
        const resp = await fetch(parsedUrl.toString(), {
          headers: { "User-Agent": "MotopediaBD-NewsBot/1.0" },
        });
        if (!resp.ok) throw new Error(`HTTP ${resp.status}`);
        const xml = await resp.text();
        const items = parseRssItems(xml);

        for (const item of items) {
          const externalHash = await sha256Hex(item.link);
          const category = classifyNewsCategory(item.title, item.description);
          const publishedIso = item.pubDate ? new Date(item.pubDate).toISOString() : new Date().toISOString();

          const { error: upsertErr } = await supabase.from("news_articles").upsert(
            {
              id: `news_${externalHash.slice(0, 16)}`,
              external_hash: externalHash,
              title_en: item.title,
              title_bn: item.title,
              summary_en: item.description || item.title,
              summary_bn: item.description || item.title,
              category,
              source_name: source.source_name,
              source_url: item.link,
              published_at: publishedIso,
              verification_status: "verified",
            },
            { onConflict: "external_hash", ignoreDuplicates: true },
          );
          if (!upsertErr) newsAdded++;
        }
      } catch (err) {
        errorsCount++;
        if (runRow?.id) {
          await supabase.from("pipeline_errors").insert({
            run_id: runRow.id,
            source_name: source.source_name,
            error_message: err instanceof Error ? err.message : String(err),
          });
        }
      }
    }

    if (runRow?.id) {
      await supabase
        .from("pipeline_runs")
        .update({
          status: errorsCount > 0 ? "partial" : "success",
          news_added: newsAdded,
          errors_count: errorsCount,
          finished_at: new Date().toISOString(),
        })
        .eq("id", runRow.id);
    }

    return new Response(JSON.stringify({ newsAdded, errorsCount }), {
      status: 200,
      headers: { "Content-Type": "application/json" },
    });
  } catch (err) {
    return new Response(
      JSON.stringify({ error: err instanceof Error ? err.message : "News sync error" }),
      { status: 500 },
    );
  }
});
