// MOTOPEDIA BD — Licensed Motorcycle News Feed Sync
import { createClient } from "https://esm.sh/@supabase/supabase-js@2.49.1";

const SUPABASE_URL = Deno.env.get("SUPABASE_URL") ?? "";
const SUPABASE_SERVICE_ROLE_KEY = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? "";
const CRON_SECRET = Deno.env.get("PIPELINE_CRON_SECRET") ?? "";

async function sha256Hex(input: string): Promise<string> {
  const encoded = new TextEncoder().encode(input);
  const hashBuffer = await crypto.subtle.digest("SHA-256", encoded);
  return Array.from(new Uint8Array(hashBuffer)).map((b) => b.toString(16).padStart(2, "0")).join("");
}

function decodeEntities(value: string): string {
  return value
    .replace(/&nbsp;/gi, " ")
    .replace(/&amp;/gi, "&")
    .replace(/&lt;/gi, "<")
    .replace(/&gt;/gi, ">")
    .replace(/&quot;/gi, '"')
    .replace(/&#39;|&apos;/gi, "'")
    .replace(/&#(\d+);/g, (_m, n) => String.fromCodePoint(Number(n)))
    .replace(/&#x([\da-f]+);/gi, (_m, n) => String.fromCodePoint(parseInt(n, 16)));
}

function extractTag(block: string, tag: string): string {
  const escaped = tag.replace(/[.*+?^${}()|[\]\\]/g, "\\$&");
  const match = block.match(new RegExp(`<${escaped}(?:\\s[^>]*)?>([\\s\\S]*?)</${escaped}\\s*>`, "i"));
  return match?.[1] ?? "";
}

function htmlToPlainText(raw: string): string {
  const withoutCdata = raw.replace(/<!\[CDATA\[([\s\S]*?)\]\]>/g, "$1");
  return decodeEntities(
    withoutCdata
      .replace(/<script\b[\s\S]*?<\/script>/gi, " ")
      .replace(/<style\b[\s\S]*?<\/style>/gi, " ")
      .replace(/<\/(p|div|h[1-6]|li|blockquote|article|section)>/gi, "\n\n")
      .replace(/<br\s*\/?\s*>/gi, "\n")
      .replace(/<[^>]+>/g, " ")
      .replace(/[ \t\f\v]+/g, " ")
      .replace(/\r/g, "")
      .replace(/\n[ \t]+/g, "\n")
      .replace(/\n{3,}/g, "\n\n")
      .trim(),
  ).slice(0, 60000);
}

function classifyNewsCategory(title: string, summary: string): "launch" | "price_update" | "review" | "regulation" {
  const text = `${title} ${summary}`.toLowerCase();
  if (text.includes("price") || text.includes("offer") || text.includes("cashback") || text.includes("tk")) return "price_update";
  if (text.includes("launch") || text.includes("upcoming") || text.includes("unveil") || text.includes("cc limit")) {
    return text.includes("brta") || text.includes("limit") || text.includes("policy") ? "regulation" : "launch";
  }
  if (text.includes("brta") || text.includes("helmet") || text.includes("traffic") || text.includes("tax")) return "regulation";
  return "review";
}

function parseRssItems(xml: string, allowFullText: boolean) {
  const items: Array<{ title: string; link: string; description: string; fullText: string; pubDate: string }> = [];
  for (const match of xml.matchAll(/<item\b[^>]*>([\s\S]*?)<\/item>/gi)) {
    const block = match[1];
    const title = htmlToPlainText(extractTag(block, "title")).slice(0, 500);
    const link = htmlToPlainText(extractTag(block, "link")).trim();
    const description = htmlToPlainText(extractTag(block, "description")).slice(0, 320);
    const pubDate = htmlToPlainText(extractTag(block, "pubDate"));
    // Never store full feed content unless a verified license/permission is configured for this source.
    const fullRaw = allowFullText
      ? (extractTag(block, "content:encoded") || extractTag(block, "content"))
      : "";
    const fullText = fullRaw ? htmlToPlainText(fullRaw) : "";
    if (title && link.startsWith("https://")) items.push({ title, link, description, fullText, pubDate });
    if (items.length >= 25) break;
  }
  return items;
}

Deno.serve(async (req) => {
  if (req.method !== "POST") return new Response(JSON.stringify({ error: "Method not allowed" }), { status: 405 });

  const authHeader = req.headers.get("Authorization") ?? "";
  const cronHeader = req.headers.get("x-pipeline-secret") ?? "";
  const isAuthorized =
    (SUPABASE_SERVICE_ROLE_KEY && authHeader === `Bearer ${SUPABASE_SERVICE_ROLE_KEY}`) ||
    (CRON_SECRET && cronHeader === CRON_SECRET);
  if (!isAuthorized) return new Response(JSON.stringify({ error: "Unauthorized" }), { status: 401 });

  const supabase = createClient(SUPABASE_URL, SUPABASE_SERVICE_ROLE_KEY);
  const { data: runRow } = await supabase.from("pipeline_runs")
    .insert({ job_name: "sync-news", status: "running" }).select("id").single();

  let newsAdded = 0;
  let errorsCount = 0;

  try {
    const { data: rssSources, error: sourceError } = await supabase
      .from("source_monitors")
      .select("*")
      .eq("is_enabled", true)
      .eq("source_type", "rss");
    if (sourceError) throw sourceError;

    for (const source of rssSources ?? []) {
      try {
        const parsedUrl = new URL(source.feed_url);
        if (parsedUrl.protocol !== "https:" || parsedUrl.hostname !== source.allowed_domain) {
          throw new Error(`Invalid RSS source domain: ${source.feed_url}`);
        }
        const resp = await fetch(parsedUrl.toString(), { headers: { "User-Agent": "MotopediaBD-NewsBot/1.0" } });
        if (!resp.ok) throw new Error(`HTTP ${resp.status}`);
        const xml = await resp.text();

        const hasRepublicationPermission =
          source.full_text_allowed === true &&
          typeof source.content_license === "string" && source.content_license.trim().length > 0 &&
          typeof source.permission_url === "string" && source.permission_url.startsWith("https://");
        const items = parseRssItems(xml, hasRepublicationPermission);

        for (const item of items) {
          const externalHash = await sha256Hex(item.link);
          const category = classifyNewsCategory(item.title, item.description);
          const publishedDate = item.pubDate ? new Date(item.pubDate) : new Date();
          const publishedIso = Number.isNaN(publishedDate.getTime()) ? new Date().toISOString() : publishedDate.toISOString();
          const licensedBody = hasRepublicationPermission && item.fullText.length > 0 ? item.fullText : null;

          const { error: upsertErr } = await supabase.from("news_articles").upsert(
            {
              id: `news_${externalHash.slice(0, 16)}`,
              external_hash: externalHash,
              title_en: item.title,
              title_bn: item.title,
              summary_en: item.description || item.title,
              summary_bn: item.description || item.title,
              article_body_en: licensedBody,
              article_body_bn: null,
              content_license: licensedBody ? source.content_license : null,
              content_permission_url: licensedBody ? source.permission_url : null,
              category,
              source_name: source.source_name,
              source_url: item.link,
              published_at: publishedIso,
              verification_status: "verified",
            },
            { onConflict: "external_hash" },
          );
          if (upsertErr) throw upsertErr;
          newsAdded++;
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
      await supabase.from("pipeline_runs").update({
        status: errorsCount > 0 ? "partial" : "success",
        news_added: newsAdded,
        errors_count: errorsCount,
        finished_at: new Date().toISOString(),
      }).eq("id", runRow.id);
    }
    return new Response(JSON.stringify({ newsAdded, errorsCount }), {
      status: 200, headers: { "Content-Type": "application/json" },
    });
  } catch (err) {
    if (runRow?.id) {
      await supabase.from("pipeline_runs").update({
        status: "failed", errors_count: errorsCount + 1, finished_at: new Date().toISOString(),
      }).eq("id", runRow.id);
    }
    return new Response(JSON.stringify({ error: err instanceof Error ? err.message : "News sync error" }), { status: 500 });
  }
});
