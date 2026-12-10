// MOTOPEDIA BD — Permission-gated official bike image discovery and storage.
import { createClient } from "https://esm.sh/@supabase/supabase-js@2.49.1";

const SUPABASE_URL = Deno.env.get("SUPABASE_URL") ?? "";
const SERVICE_KEY = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? "";
const CRON_SECRET = Deno.env.get("PIPELINE_CRON_SECRET") ?? "";
const BUCKET = "official-bike-images";
const ALLOWED_DOMAINS = new Set([
  "www.acimotors-bd.com", "www.bdhonda.com", "www.suzuki.com.bd",
  "bangladesh.globalbajaj.com", "www.tvsabl.com", "www.heromotocorp.com",
  "www.royalenfield.com",
]);
const MAX_IMAGE_BYTES = 8 * 1024 * 1024;

function safeUrl(raw: string, expectedHost: string): URL {
  const url = new URL(raw);
  if (url.protocol !== "https:" || url.hostname !== expectedHost || !ALLOWED_DOMAINS.has(url.hostname)) {
    throw new Error("Rejected image source URL: host or protocol is not allowlisted");
  }
  return url;
}

function getMeta(html: string, key: string): string | null {
  const tags = html.match(/<meta\b[^>]*>/gi) ?? [];
  for (const tag of tags) {
    const property = tag.match(/(?:property|name)\s*=\s*["']([^"']+)["']/i)?.[1]?.toLowerCase();
    if (property !== key.toLowerCase()) continue;
    return tag.match(/content\s*=\s*["']([^"']+)["']/i)?.[1] ?? null;
  }
  return null;
}

function normalize(value: string): string {
  return value.toLowerCase().replace(/[^a-z0-9]+/g, " ").trim();
}

Deno.serve(async (req) => {
  if (req.method !== "POST") return new Response("Method not allowed", { status: 405 });
  const auth = req.headers.get("Authorization") ?? "";
  const cron = req.headers.get("x-pipeline-secret") ?? "";
  if (!(SERVICE_KEY && auth === `Bearer ${SERVICE_KEY}`) && !(CRON_SECRET && cron === CRON_SECRET)) {
    return Response.json({ error: "Unauthorized" }, { status: 401 });
  }

  const db = createClient(SUPABASE_URL, SERVICE_KEY);
  const { data: run, error: runErr } = await db.from("pipeline_runs")
    .insert({ job_name: "sync-images", status: "running" }).select("id").single();
  if (runErr || !run) return Response.json({ error: "Could not start image pipeline" }, { status: 500 });

  let discovered = 0, uploaded = 0, skipped = 0, errors = 0;
  try {
    const { data: rows, error } = await db.from("model_images")
      .select("id,model_id,source_name,source_url,permission_status,reuse_allowed,models!inner(id,name,slug)")
      .is("image_url", null)
      .not("source_url", "is", null)
      .limit(100);
    if (error) throw error;

    for (const row of rows ?? []) {
      try {
        const { data: source, error: sourceErr } = await db.from("source_monitors")
          .select("source_type,allowed_domain,is_enabled,image_reuse_allowed,image_license,image_permission_url")
          .eq("source_name", row.source_name).maybeSingle();
        if (sourceErr) throw sourceErr;
        const permissionOk = source?.is_enabled === true &&
          source.image_reuse_allowed === true &&
          typeof source.image_license === "string" && source.image_license.trim().length > 0 &&
          typeof source.image_permission_url === "string" && source.image_permission_url.startsWith("https://");
        if (!permissionOk || row.reuse_allowed !== true) { skipped++; continue; }

        const pageUrl = safeUrl(row.source_url, source.allowed_domain);
        const pageResp = await fetch(pageUrl, { headers: { "User-Agent": "MotopediaBD-ImageSync/1.0" }, signal: AbortSignal.timeout(12000) });
        if (!pageResp.ok) throw new Error(`Model page HTTP ${pageResp.status}`);
        const html = (await pageResp.text()).slice(0, 2_000_000);
        const title = getMeta(html, "og:title") ?? html.match(/<title[^>]*>([\s\S]*?)<\/title>/i)?.[1] ?? "";
        const modelName = normalize(row.models.name);
        const pageTitle = normalize(title);
        if (!modelName || !pageTitle.includes(modelName)) { skipped++; continue; }

        const rawImage = getMeta(html, "og:image") ?? getMeta(html, "twitter:image");
        if (!rawImage) { skipped++; continue; }
        const imageUrl = new URL(rawImage.replace(/&amp;/g, "&"), pageUrl);
        safeUrl(imageUrl.toString(), source.allowed_domain);
        discovered++;

        const imageResp = await fetch(imageUrl, { headers: { "User-Agent": "MotopediaBD-ImageSync/1.0" }, signal: AbortSignal.timeout(15000) });
        if (!imageResp.ok) throw new Error(`Image HTTP ${imageResp.status}`);
        const contentType = (imageResp.headers.get("content-type") ?? "").split(";")[0].toLowerCase();
        const ext = contentType === "image/jpeg" ? "jpg" : contentType === "image/png" ? "png" : contentType === "image/webp" ? "webp" : "";
        if (!ext) throw new Error(`Unsupported image content type: ${contentType || "unknown"}`);
        const bytes = new Uint8Array(await imageResp.arrayBuffer());
        if (bytes.byteLength === 0 || bytes.byteLength > MAX_IMAGE_BYTES) throw new Error("Image size is empty or exceeds 8 MB");

        const path = `${row.model_id}/${row.id}.${ext}`;
        const { error: uploadErr } = await db.storage.from(BUCKET).upload(path, bytes, {
          contentType, upsert: true, cacheControl: "86400",
        });
        if (uploadErr) throw uploadErr;
        const { data: publicUrl } = db.storage.from(BUCKET).getPublicUrl(path);
        const permissionStatus = source.source_type === "distributor_page" ? "distributor_authorized" : "manufacturer_authorized";
        const { error: updateErr } = await db.from("model_images").update({
          original_image_url: imageUrl.toString(),
          image_url: publicUrl.publicUrl,
          storage_path: path,
          credit_name: row.source_name,
          content_license: source.image_license,
          permission_url: source.image_permission_url,
          permission_status: permissionStatus,
          reuse_allowed: true,
          discovered_at: new Date().toISOString(),
          verified_at: new Date().toISOString(),
          verification_status: "verified",
        }).eq("id", row.id);
        if (updateErr) throw updateErr;
        uploaded++;
      } catch (err) {
        errors++;
        await db.from("pipeline_errors").insert({
          run_id: run.id, source_name: row.source_name,
          error_message: err instanceof Error ? err.message : String(err),
        });
      }
    }

    await db.from("pipeline_runs").update({
      status: errors > 0 ? "partial" : "success",
      errors_count: errors, finished_at: new Date().toISOString(),
    }).eq("id", run.id);
    return Response.json({ status: errors > 0 ? "partial" : "success", discovered, uploaded, skipped, errors });
  } catch (err) {
    await db.from("pipeline_runs").update({
      status: "failed", errors_count: errors + 1, finished_at: new Date().toISOString(),
    }).eq("id", run.id);
    return Response.json({ error: err instanceof Error ? err.message : "Image pipeline failed" }, { status: 500 });
  }
});
