// MOTOPEDIA BD — Mirror permission-approved Wikimedia images into public Supabase Storage.
import { createClient } from "https://esm.sh/@supabase/supabase-js@2.49.1";

const SUPABASE_URL = Deno.env.get("SUPABASE_URL") ?? "";
const SERVICE_KEY = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? "";
const CRON_SECRET = Deno.env.get("PIPELINE_CRON_SECRET") ?? "";
const BUCKET = "official-bike-images";
const ALLOWED_LICENSES = new Set(["CC BY-SA 3.0", "CC BY-SA 4.0", "CC0 1.0", "Public Domain"]);
const MAX_BYTES = 8 * 1024 * 1024;

Deno.serve(async (req) => {
  if (req.method !== "POST") return new Response("Method not allowed", { status: 405 });
  const auth = req.headers.get("Authorization") ?? "";
  const cron = req.headers.get("x-pipeline-secret") ?? "";
  if (!(SERVICE_KEY && auth === `Bearer ${SERVICE_KEY}`) && !(CRON_SECRET && cron === CRON_SECRET)) {
    return Response.json({ error: "Unauthorized" }, { status: 401 });
  }

  const db = createClient(SUPABASE_URL, SERVICE_KEY);
  const { data: run, error: runError } = await db.from("pipeline_runs")
    .insert({ job_name: "sync-images", status: "running" }).select("id").single();
  if (runError || !run) return Response.json({ error: "Could not start image pipeline" }, { status: 500 });

  let checked = 0, uploaded = 0, skipped = 0, errors = 0;
  const { data: rows, error } = await db.from("model_images")
    .select("id,model_id,original_image_url,content_license,permission_url,reuse_allowed,credit_name,permission_status")
    .is("image_url", null).not("original_image_url", "is", null).eq("reuse_allowed", true).limit(100);

  if (error) {
    await db.from("pipeline_runs").update({ status: "failed", errors_count: 1, finished_at: new Date().toISOString() }).eq("id", run.id);
    return Response.json({ error: error.message }, { status: 500 });
  }

  for (const row of rows ?? []) {
    checked++;
    try {
      if (!ALLOWED_LICENSES.has((row.content_license ?? "").trim()) ||
          !(row.permission_url ?? "").startsWith("https://creativecommons.org/") ||
          !["verified", "editorial_permitted"].includes(row.permission_status ?? "")) {
        skipped++;
        continue;
      }
      const source = new URL(row.original_image_url);
      if (source.protocol !== "https:" || source.hostname !== "upload.wikimedia.org") {
        skipped++;
        continue;
      }
      const response = await fetch(source, {
        headers: { "User-Agent": "MotopediaBD/1.0 (licensed image mirror)", "Referer": "https://commons.wikimedia.org/" },
        signal: AbortSignal.timeout(20000),
      });
      if (!response.ok) throw new Error(`Image source HTTP ${response.status}`);
      const type = (response.headers.get("content-type") ?? "").split(";")[0].toLowerCase();
      const ext = type === "image/jpeg" ? "jpg" : type === "image/png" ? "png" : type === "image/webp" ? "webp" : "";
      if (!ext) throw new Error(`Unsupported image type: ${type || "unknown"}`);
      const bytes = new Uint8Array(await response.arrayBuffer());
      if (!bytes.byteLength || bytes.byteLength > MAX_BYTES) throw new Error("Image is empty or exceeds 8 MB");

      const path = `${row.model_id}/${row.id}.${ext}`;
      const { error: uploadError } = await db.storage.from(BUCKET).upload(path, bytes, {
        contentType: type, upsert: true, cacheControl: "86400",
      });
      if (uploadError) throw uploadError;
      const { data: publicData } = db.storage.from(BUCKET).getPublicUrl(path);
      const { error: updateError } = await db.from("model_images").update({
        image_url: publicData.publicUrl, storage_path: path,
        verification_status: "verified", verified_at: new Date().toISOString(),
      }).eq("id", row.id);
      if (updateError) throw updateError;
      uploaded++;
    } catch (e) {
      errors++;
      await db.from("pipeline_errors").insert({
        run_id: run.id, source_name: "Wikimedia Commons",
        error_message: e instanceof Error ? e.message : String(e),
      });
    }
  }

  const status = errors ? "partial" : "success";
  await db.from("pipeline_runs").update({
    status, errors_count: errors, finished_at: new Date().toISOString(),
  }).eq("id", run.id);
  return Response.json({ status, checked, uploaded, skipped, errors });
});
