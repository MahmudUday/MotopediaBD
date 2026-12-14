// MOTOPEDIA BD — Discover exact-model, permission-approved Wikimedia images and mirror them to Storage.
import { createClient } from "https://esm.sh/@supabase/supabase-js@2.49.1";

const SUPABASE_URL = Deno.env.get("SUPABASE_URL") ?? "";
const SERVICE_KEY = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? "";
const CRON_SECRET = Deno.env.get("PIPELINE_CRON_SECRET") ?? "";
const BUCKET = "official-bike-images";
const ALLOWED_LICENSES = new Set(["CC BY 1.0", "CC BY 2.0", "CC BY 2.5", "CC BY 3.0", "CC BY 4.0", "CC BY-SA 1.0", "CC BY-SA 2.0", "CC BY-SA 2.5", "CC BY-SA 3.0", "CC BY-SA 4.0", "CC0 1.0", "Public Domain Mark 1.0"]);
const MAX_BYTES = 4.5 * 1024 * 1024;
const BRAND_WORDS = new Set([
  "bajaj", "cfmoto", "hero", "honda", "kawasaki", "lifan",
  "royal", "enfield", "runner", "suzuki", "tvs", "walton", "yamaha",
]);

function plain(value: string | undefined): string {
  return (value ?? "").replace(/<[^>]*>/g, " ").replace(/&nbsp;/g, " ")
    .replace(/&#160;/g, " ").replace(/&amp;/g, "&").replace(/\s+/g, " ").trim();
}

function describeError(value: unknown): string {
  if (value instanceof Error) return value.message;
  if (typeof value === "string") return value;
  if (value && typeof value === "object") {
    const item = value as Record<string, unknown>;
    const parts = ["message", "error", "statusCode", "code", "details", "hint"]
      .map((key) => item[key] == null ? "" : String(item[key]))
      .filter(Boolean);
    return parts.length ? parts.join(" | ") : (JSON.stringify(value) ?? String(value));
  }
  return String(value);
}

function compact(value: string): string {
  return value.toLowerCase().normalize("NFKD").replace(/[\u0300-\u036f]/g, "")
    .replace(/[^a-z0-9]/g, "");
}

function exactModelKey(name: string): string {
  return name.split(/\s+/).filter((word) => !BRAND_WORDS.has(word.toLowerCase()))
    .join(" ").replace(/[^a-z0-9]/gi, "").toLowerCase();
}

async function discoverCommonsImage(model: { id: string; name: string }) {
  const key = exactModelKey(model.name);
  if (key.length < 3) return null;
  const brandTokens = model.name.toLowerCase().split(/[^a-z0-9]+/)
    .filter((token) => BRAND_WORDS.has(token));

  const endpoint = new URL("https://commons.wikimedia.org/w/api.php");
  endpoint.searchParams.set("action", "query");
  endpoint.searchParams.set("format", "json");
  endpoint.searchParams.set("generator", "search");
  endpoint.searchParams.set("gsrsearch", `filetype:bitmap "${model.name}"`);
  endpoint.searchParams.set("gsrnamespace", "6");
  endpoint.searchParams.set("gsrlimit", "30");
  endpoint.searchParams.set("prop", "imageinfo");
  endpoint.searchParams.set("iiprop", "url|extmetadata|size");
  endpoint.searchParams.set("iiurlwidth", "900");
  endpoint.searchParams.set("maxlag", "5");

  let response: Response | null = null;
  for (let attempt = 0; attempt < 4; attempt++) {
    response = await fetch(endpoint, {
      headers: { "User-Agent": "MotopediaBD/1.0 (https://github.com/MahmudUday/MotopediaBD; licensed motorcycle image attribution)" },
      signal: AbortSignal.timeout(18000),
    });
    if (response.ok) break;
    if (response.status !== 429 && response.status !== 503) {
      throw new Error(`Wikimedia search HTTP ${response.status}`);
    }
    const retryAfter = Number(response.headers.get("Retry-After") ?? "0") * 1000;
    await new Promise((resolve) => setTimeout(resolve, Math.max(retryAfter, 1500 * (attempt + 1))));
  }
  if (!response?.ok) throw new Error(`Wikimedia search HTTP ${response?.status ?? "unknown"} after retries`);
  const payload = await response.json();
  const pages = Object.values(payload.query?.pages ?? {}) as Array<Record<string, any>>;

  const candidates = pages.flatMap((page) => {
    const info = page.imageinfo?.[0];
    if (!info) return [];
    const title = String(page.title ?? "").replace(/^File:/i, "");
    const titleKey = compact(title);
    const metadata = info.extmetadata ?? {};
    const hasBrandInTitle = brandTokens.length > 0 && brandTokens.every((token) => titleKey.includes(compact(token)));
    // Require the normalized full model key. For short/ambiguous model codes, also require
    // the manufacturer in the file title (prevents e.g. aircraft 300SR and generic "125" files).
    if (!titleKey.includes(key) || (key.length < 12 && !hasBrandInTitle)) return [];
    const license = plain(metadata.LicenseShortName?.value);
    const licenseUrl = plain(metadata.LicenseUrl?.value);
    const imageUrl = String(info.thumburl ?? info.url ?? "");
    if (!ALLOWED_LICENSES.has(license) ||
        !(licenseUrl.startsWith("https://creativecommons.org/licenses/") || licenseUrl.startsWith("https://creativecommons.org/publicdomain/")) ||
        !/^https:\/\/(upload|thumb)\.wikimedia\.org\//.test(imageUrl) ||
        Number(info.width ?? 0) < 900 || Number(info.height ?? 0) < 600) return [];
    return [{
      title: String(page.title),
      imageUrl,
      sourceUrl: `https://commons.wikimedia.org/wiki/${encodeURIComponent(String(page.title).replace(/ /g, "_"))}`,
      license,
      licenseUrl,
      credit: plain(metadata.Artist?.value || metadata.Credit?.value || metadata.Attribution?.value) || "Wikimedia Commons contributor",
      width: Number(info.width ?? 0),
      height: Number(info.height ?? 0),
    }];
  });

  candidates.sort((a, b) => (b.width * b.height) - (a.width * a.height));
  return candidates[0] ?? null;
}

function isPublicImageHost(hostname: string): boolean {
  const host = hostname.toLowerCase();
  if (!host || host === "localhost" || host.endsWith(".localhost") ||
      host.endsWith(".local") || host.endsWith(".internal") ||
      host === "127.0.0.1" || host === "::1" || host.startsWith("10.") ||
      host.startsWith("192.168.") || host.startsWith("169.254.") ||
      /^172\\.(1[6-9]|2[0-9]|3[01])\\./.test(host)) return false;
  return true;
}

async function discoverOpenverseImage(model: { id: string; name: string }) {
  const key = exactModelKey(model.name);
  if (key.length < 5) return null;

  const endpoint = new URL("https://api.openverse.org/v1/images/");
  endpoint.searchParams.set("q", model.name);
  endpoint.searchParams.set("license_type", "commercial");
  endpoint.searchParams.set("license", "cc0,pdm,by,by-sa");
  endpoint.searchParams.set("category", "photograph");
  endpoint.searchParams.set("size", "medium");
  endpoint.searchParams.set("page_size", "20");
  endpoint.searchParams.set("mature", "false");
  endpoint.searchParams.set("filter_dead", "true");

  const response = await fetch(endpoint, {
    headers: { "User-Agent": "MOTOPEDIA-BD/1.0 (https://github.com/MahmudUday/MotopediaBD; image attribution and licensing)" },
    signal: AbortSignal.timeout(12000),
  });
  if (!response.ok) throw new Error(`Openverse search HTTP ${response.status}`);
  const payload = await response.json();
  const results = Array.isArray(payload.results) ? payload.results : [];
  const licenseNames: Record<string, string> = {
    cc0: "CC0 1.0",
    pdm: "Public Domain Mark 1.0",
    by: "CC BY",
    "by-sa": "CC BY-SA",
  };

  const candidates = results.flatMap((item: Record<string, any>) => {
    const title = String(item.title ?? "");
    const tags = Array.isArray(item.tags) ? item.tags.map((tag: any) => String(tag.name ?? "")).join(" ") : "";
    const searchable = compact(`${title} ${tags}`);
    // Require the complete normalized model designation, not merely a matching brand or engine size.
    if (!searchable.includes(key)) return [];
    const licenseCode = String(item.license ?? "").toLowerCase();
    if (!Object.hasOwn(licenseNames, licenseCode)) return [];
    const license = licenseCode === "by" ? `CC BY ${String(item.license_version ?? "4.0")}` : licenseCode === "by-sa" ? `CC BY-SA ${String(item.license_version ?? "4.0")}` : licenseNames[licenseCode];
    const licenseUrl = String(item.license_url ?? "");
    const landingUrl = String(item.foreign_landing_url ?? "");
    const imageUrl = String(item.url ?? "");
    if (!/^https:\/\//i.test(landingUrl) || !/^https:\/\//i.test(imageUrl)) return [];
    const host = new URL(imageUrl).hostname;
    if (!isPublicImageHost(host)) return [];
    const width = Number(item.width ?? 0), height = Number(item.height ?? 0);
    if (width < 700 || height < 450) return [];
    const allowedLicenseUrl = licenseUrl.startsWith("https://creativecommons.org/licenses/") ||
      licenseUrl.startsWith("https://creativecommons.org/publicdomain/");
    if (!allowedLicenseUrl) return [];
    return [{
      title,
      imageUrl,
      sourceUrl: landingUrl,
      sourceName: `Openverse (${String(item.provider ?? item.source ?? "openly licensed source")})`,
      license,
      licenseUrl,
      credit: String(item.creator ?? "Unknown creator"),
      width,
      height,
    }];
  });
  candidates.sort((a: any, b: any) => (b.width * b.height) - (a.width * a.height));
  return candidates[0] ?? null;
}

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

  let checked = 0, discovered = 0, uploaded = 0, skipped = 0, errors = 0;
  const { data: models, error: modelsError } = await db.from("models").select("id,name").order("name").limit(250);
  const { data: imageRows, error: imagesError } = await db.from("model_images")
    .select("id,model_id,image_url,original_image_url").limit(500);
  if (modelsError || imagesError) {
    await db.from("pipeline_runs").update({ status: "failed", errors_count: 1, finished_at: new Date().toISOString() }).eq("id", run.id);
    return Response.json({ error: modelsError?.message ?? imagesError?.message }, { status: 500 });
  }

  const rowsByModel = new Map<string, Array<{ id: string; model_id: string; image_url: string | null; original_image_url: string | null }>>();
  for (const row of imageRows ?? []) {
    const list = rowsByModel.get(row.model_id) ?? [];
    list.push(row);
    rowsByModel.set(row.model_id, list);
  }

  // Discover only models without a working image. Exact title matching prevents wrong-model substitutions.
  for (const model of models ?? []) {
    await new Promise((resolve) => setTimeout(resolve, 500));
    const existing = rowsByModel.get(model.id) ?? [];
    if (existing.some((row) => !!row.image_url)) continue;
    try {
      const candidate = await discoverCommonsImage({ id: model.id, name: model.name }) ??
        await discoverOpenverseImage({ id: model.id, name: model.name });
      if (!candidate) { skipped++; continue; }
      const payload = {
        model_id: model.id,
        source_name: candidate.sourceName ?? "Wikimedia Commons",
        source_url: candidate.sourceUrl,
        original_image_url: candidate.imageUrl,
        content_license: candidate.license,
        permission_url: candidate.licenseUrl,
        credit_name: candidate.credit,
        permission_status: "editorial_permitted",
        verification_status: "verified",
        reuse_allowed: true,
        discovered_at: new Date().toISOString(),
        verified_at: new Date().toISOString(),
        sort_order: 0,
      };
      const existingWithoutImage = existing.find((row) => !row.image_url);
      const write = existingWithoutImage
        ? await db.from("model_images").update(payload).eq("id", existingWithoutImage.id)
        : await db.from("model_images").upsert(
            { id: `commons_${model.id}`, ...payload },
            { onConflict: "id", ignoreDuplicates: true },
          );
      if (write.error) throw write.error;
      discovered++;
    } catch (e) {
      errors++;
      await db.from("pipeline_errors").insert({
        run_id: run.id, source_name: "Wikimedia Commons discovery",
        error_message: `${model.name}: ${describeError(e)}`,
      });
    }
  }

  const { data: rows, error } = await db.from("model_images")
    .select("id,model_id,original_image_url,content_license,permission_url,reuse_allowed,credit_name,permission_status")
    .is("image_url", null).not("original_image_url", "is", null).eq("reuse_allowed", true).limit(150);

  if (error) {
    await db.from("pipeline_runs").update({ status: "failed", errors_count: errors + 1, finished_at: new Date().toISOString() }).eq("id", run.id);
    return Response.json({ error: error.message, discovered }, { status: 500 });
  }

  for (const row of rows ?? []) {
    checked++;
    try {
      if (!ALLOWED_LICENSES.has((row.content_license ?? "").trim()) ||
          !((row.permission_url ?? "").startsWith("https://creativecommons.org/licenses/") || (row.permission_url ?? "").startsWith("https://creativecommons.org/publicdomain/")) ||
          !["verified", "editorial_permitted"].includes(row.permission_status ?? "")) {
        skipped++;
        continue;
      }
      const source = new URL(row.original_image_url);
      if (source.protocol !== "https:" || !isPublicImageHost(source.hostname)) {
        skipped++;
        continue;
      }
      const response = await fetch(source, {
        headers: { "User-Agent": "MotopediaBD/1.0 (licensed image mirror)", "Referer": "https://commons.wikimedia.org/" },
        signal: AbortSignal.timeout(20000),
      });
      if (!response.ok) throw new Error(`Image source HTTP ${response.status}`);
      if (!isPublicImageHost(new URL(response.url).hostname)) throw new Error("Image redirected to a blocked host");
      const type = (response.headers.get("content-type") ?? "").split(";")[0].toLowerCase();
      const ext = type === "image/jpeg" ? "jpg" : type === "image/png" ? "png" : type === "image/webp" ? "webp" : "";
      if (!ext) throw new Error(`Unsupported image type: ${type || "unknown"}`);
      const bytes = new Uint8Array(await response.arrayBuffer());
      if (!bytes.byteLength || bytes.byteLength > MAX_BYTES) throw new Error("Image is empty or exceeds 4.5 MB");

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
        run_id: run.id, source_name: "Licensed image source",
        error_message: describeError(e),
      });
    }
  }

  const status = errors ? "partial" : "success";
  await db.from("pipeline_runs").update({
    status, errors_count: errors, finished_at: new Date().toISOString(),
  }).eq("id", run.id);
  return Response.json({ status, modelsChecked: models?.length ?? 0, discovered, checked, uploaded, skipped, errors });
});
