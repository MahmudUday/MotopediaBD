// MOTOPEDIA BD — Discover exact-model, permission-approved Wikimedia images and mirror them to Storage.
import { createClient } from "https://esm.sh/@supabase/supabase-js@2.49.1";

const SUPABASE_URL = Deno.env.get("SUPABASE_URL") ?? "";
const SERVICE_KEY = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? "";
const CRON_SECRET = Deno.env.get("PIPELINE_CRON_SECRET") ?? "";
const BUCKET = "official-bike-images";
const ALLOWED_LICENSES = new Set(["CC BY 1.0", "CC BY 2.0", "CC BY 2.5", "CC BY 3.0", "CC BY 4.0", "CC BY-SA 1.0", "CC BY-SA 2.0", "CC BY-SA 2.5", "CC BY-SA 3.0", "CC BY-SA 4.0", "CC0 1.0", "Public Domain Mark 1.0"]);
const MAX_BYTES = 4.5 * 1024 * 1024;
const UNRELATED_MODEL_TERMS = new Set(["grom", "msx", "monkey", "dio", "activa", "pcx", "vario", "wave", "supercub", "scoopy", "nmax", "aerox", "xtown", "vespa", "burgman", "scooter", "sf", "gsxs", "gsxr", "click", "lead", "str", "fz600"]);
const NON_BIKE_IMAGE_TERMS = ["first aid", "firstaid", "spare part", "sparepart", "accessory", "accessories", "manual", "brochure", "logo", "sticker", "badge", "helmet", "engine close", "wheel close", "seat cover", "tank cover"];
let openverseTemporarilyUnavailable = false;
const OPENVERSE_CLIENT_ID = Deno.env.get("OPENVERSE_CLIENT_ID") ?? "";
const OPENVERSE_CLIENT_SECRET = Deno.env.get("OPENVERSE_CLIENT_SECRET") ?? "";
let openverseAccessToken: string | null = null;
let openverseTokenExpiresAt = 0;

async function getOpenverseAccessToken(): Promise<string | null> {
  if (!OPENVERSE_CLIENT_ID || !OPENVERSE_CLIENT_SECRET || openverseTemporarilyUnavailable) return null;
  if (openverseAccessToken && Date.now() < openverseTokenExpiresAt - 60000) return openverseAccessToken;
  const body = new URLSearchParams({
    grant_type: "client_credentials",
    client_id: OPENVERSE_CLIENT_ID,
    client_secret: OPENVERSE_CLIENT_SECRET,
  });
  const response = await fetch("https://api.openverse.org/v1/auth_tokens/token/", {
    method: "POST",
    headers: { "Content-Type": "application/x-www-form-urlencoded" },
    body,
    signal: AbortSignal.timeout(8000),
  }).catch(() => null);
  if (!response) {
    openverseTemporarilyUnavailable = true;
    return null;
  }
  if (!response.ok) {
    if (response.status === 401 || response.status === 429 || response.status >= 500) {
      openverseTemporarilyUnavailable = true;
      return null;
    }
    throw new Error(`Openverse token HTTP ${response.status}`);
  }
  const payload = await response.json();
  openverseAccessToken = String(payload.access_token ?? "");
  openverseTokenExpiresAt = Date.now() + Number(payload.expires_in ?? 36000) * 1000;
  return openverseAccessToken || null;
}
let wikidataTemporarilyUnavailable = false;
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

const MODEL_TRIM_WORDS = new Set(["disc", "drum", "abs", "fi", "bs6", "bs4", "es", "dts", "i", "r"]);

function modelSearchParts(name: string) {
  const tokens = name.toLowerCase().split(/[^a-z0-9]+/).filter(Boolean);
  const brands = tokens.filter((token) => BRAND_WORDS.has(token));
  const filtered = tokens.filter((token) => !BRAND_WORDS.has(token) && !MODEL_TRIM_WORDS.has(token));
  const core: string[] = [];
  for (const token of filtered) {
    if (token.length === 1 && core.length && ["s", "x"].includes(token)) core[core.length - 1] += token;
    else if (token.length > 1) core.push(token);
  }
  return { brands, core, markers: filtered.filter((token) => token.length > 1 && ["xtec", "ng04", "gear", "refresh", "comfort", "dual", "hybrid", "ubs", "ep", "matt", "monotone", "re", "dx", "v2", "v3", "v4", "2v", "4v"].includes(token)) };
}

const FAMILY_VARIANT_MARKERS = [
  "xtec", "ng04", "gear", "refresh", "comfort", "dual", "hybrid", "ubs",
  "ep", "matt", "monotone", "dx", "v2", "v3", "v4", "2v", "4v", "str", "sf", "gsxr",
];

function matchModelType(searchable: string, modelName: string, displacementCc?: number | null): "exact" | "family" | null {
  const normalized = compact(searchable);
  const lower = searchable.toLowerCase();
  const candidateTokens = lower.split(/[^a-z0-9]+/).filter(Boolean);
  const { brands, core, markers } = modelSearchParts(modelName);
  if (!core.length) return null;
  if (NON_BIKE_IMAGE_TERMS.some((term) => lower.includes(term))) return null;
  if (markers.includes("xtec") && compact(lower).includes("nonxtec")) return null;
  const numericMentions = (searchable.match(/(?<!\d)\d{2,4}(?!\d)/g) ?? []).map(Number)
    .filter((value) => value >= 80 && value <= 1000);
  if (displacementCc && numericMentions.length &&
      !numericMentions.some((value) => Math.abs(value - displacementCc) <= Math.max(5, displacementCc * 0.12))) return null;
  if ([...UNRELATED_MODEL_TERMS].some((term) =>
    normalized.includes(compact(term)) && !core.includes(term) && !compact(modelName).includes(compact(term))
  )) return null;

  const hasExactToken = (token: string) => candidateTokens.some((candidate) =>
    candidate === token ||
    (candidate.startsWith(token) && /^\d+$/.test(candidate.slice(token.length))) ||
    (/^\d+$/.test(token) && candidate.startsWith(token) && /^[a-z]{1,3}$/.test(candidate.slice(token.length)))
  );
  const hasFamilyToken = (token: string) => candidateTokens.some((candidate) =>
    candidate === token ||
    (token.length >= 3 && candidate.includes(token)) ||
    (candidate.startsWith(token) && /^\d+$/.test(candidate.slice(token.length))) ||
    (/^\d+$/.test(token) && candidate.startsWith(token) && /^[a-z]{1,3}$/.test(candidate.slice(token.length)))
  );

  const exact = core.every(hasExactToken) && markers.every((marker) => normalized.includes(compact(marker)));
  if (exact) return "exact";

  // Allow a clearly identified model-family photo when the exact trim is absent,
  // but reject explicit competing variants (e.g. 2V vs 4V, naked vs SF).
  const candidateMarkers = FAMILY_VARIANT_MARKERS.filter((marker) => normalized.includes(compact(marker)));
  if (candidateMarkers.some((marker) => !markers.includes(marker) && !compact(modelName).includes(compact(marker)))) return null;
  const familyCore = core.filter((token) => !markers.includes(token));
  if (!familyCore.length || !familyCore.every(hasFamilyToken)) return null;
  if (familyCore.length === 1 && brands.length && !brands.every((brand) => normalized.includes(compact(brand)))) return null;
  return "family";
}

function matchesModel(searchable: string, modelName: string, displacementCc?: number | null): boolean {
  return matchModelType(searchable, modelName, displacementCc) === "exact";
}

async function discoverCommonsImage(model: { id: string; name: string; cc?: number | null }) {
  const { brands, core, markers } = modelSearchParts(model.name);
  if (!core.length) return null;
  const familyCore = core.filter((token) => !markers.includes(token));
  const query = [...brands, ...familyCore, "motorcycle"].join(" ");
  const endpoint = new URL("https://commons.wikimedia.org/w/api.php");
  endpoint.searchParams.set("action", "query");
  endpoint.searchParams.set("format", "json");
  endpoint.searchParams.set("generator", "search");
  endpoint.searchParams.set("gsrsearch", `filetype:bitmap ${query}`);
  endpoint.searchParams.set("gsrnamespace", "6");
  endpoint.searchParams.set("gsrlimit", "50");
  endpoint.searchParams.set("prop", "imageinfo");
  endpoint.searchParams.set("iiprop", "url|extmetadata|size");
  endpoint.searchParams.set("iiurlwidth", "1000");
  endpoint.searchParams.set("maxlag", "5");

  let response: Response | null = null;
  for (let attempt = 0; attempt < 2; attempt++) {
    response = await fetch(endpoint, {
      headers: { "User-Agent": "MotopediaBD/1.0 (https://github.com/MahmudUday/MotopediaBD; licensed motorcycle image attribution)" },
      signal: AbortSignal.timeout(18000),
    });
    if (response.ok) break;
    if (response.status !== 429 && response.status !== 503) throw new Error(`Wikimedia search HTTP ${response.status}`);
    const retryAfter = Number(response.headers.get("Retry-After") ?? "0") * 1000;
    await new Promise((resolve) => setTimeout(resolve, Math.min(Math.max(retryAfter, 1000 * (attempt + 1)), 5000)));
  }
  if (!response?.ok) throw new Error(`Wikimedia search HTTP ${response?.status ?? "unknown"} after retries`);
  const payload = await response.json();
  const pages = Object.values(payload.query?.pages ?? {}) as Array<Record<string, any>>;
  const candidates = pages.flatMap((page) => {
    const info = page.imageinfo?.[0];
    if (!info) return [];
    const title = String(page.title ?? "").replace(/^File:/i, "");
    const metadata = info.extmetadata ?? {};
    const searchable = `${title} ${plain(metadata.ImageDescription?.value)} ${plain(metadata.ObjectName?.value)}`;
    const matchType = matchModelType(searchable, model.name, model.cc);
    if (!matchType) return [];
    const license = plain(metadata.LicenseShortName?.value);
    const licenseUrl = plain(metadata.LicenseUrl?.value);
    const imageUrl = String(info.thumburl ?? info.url ?? "");
    if (!ALLOWED_LICENSES.has(license) ||
        !(licenseUrl.startsWith("https://creativecommons.org/licenses/") || licenseUrl.startsWith("https://creativecommons.org/publicdomain/")) ||
        !/^https:\/\/(upload|thumb)\.wikimedia\.org\//.test(imageUrl) ||
        Number(info.width ?? 0) < 700 || Number(info.height ?? 0) < 450) return [];
    return [{
      title: String(page.title), imageUrl,
      sourceUrl: `https://commons.wikimedia.org/wiki/${encodeURIComponent(String(page.title).replace(/ /g, "_"))}`,
      sourceName: matchType === "family" ? "Wikimedia Commons (model family; variant may differ)" : "Wikimedia Commons", license, licenseUrl,
      credit: (plain(metadata.Artist?.value || metadata.Credit?.value || metadata.Attribution?.value) || "Wikimedia Commons contributor") + (matchType === "family" ? " (model-family photo; variant may differ)" : ""),
      width: Number(info.width ?? 0), height: Number(info.height ?? 0),
    }];
  });
  candidates.sort((a, b) => (b.width * b.height) - (a.width * a.height));
  return candidates[0] ?? null;
}


async function discoverWikidataCommonsImage(model: { id: string; name: string; cc?: number | null }) {
  if (wikidataTemporarilyUnavailable) return null;
  const lookup = new URL("https://www.wikidata.org/w/api.php");
  lookup.searchParams.set("action", "wbsearchentities");
  lookup.searchParams.set("search", model.name);
  lookup.searchParams.set("language", "en");
  lookup.searchParams.set("format", "json");
  lookup.searchParams.set("type", "item");
  lookup.searchParams.set("limit", "5");
  const lookupResponse = await fetch(lookup, {
    headers: { "User-Agent": "MotopediaBD/1.0 (https://github.com/MahmudUday/MotopediaBD; structured image attribution)" },
    signal: AbortSignal.timeout(5000),
  }).catch(() => {
    wikidataTemporarilyUnavailable = true;
    return null;
  });
  if (!lookupResponse) return null;
  if (!lookupResponse.ok) {
    if (lookupResponse.status === 429 || lookupResponse.status >= 500) {
      wikidataTemporarilyUnavailable = true;
      return null;
    }
    throw new Error(`Wikidata search HTTP ${lookupResponse.status}`);
  }
  const lookupPayload = await lookupResponse.json();
  const entity = (lookupPayload.search ?? []).find((item: Record<string, any>) =>
    matchesModel(String(item.label ?? ""), model.name, model.cc) &&
    /motorcycle|scooter|motorbike|two-wheeler/i.test(String(item.description ?? ""))
  );
  if (!entity?.id) return null;

  const endpoint = new URL("https://commons.wikimedia.org/w/api.php");
  endpoint.searchParams.set("action", "query");
  endpoint.searchParams.set("format", "json");
  endpoint.searchParams.set("generator", "search");
  endpoint.searchParams.set("gsrsearch", `haswbstatement:P180=${entity.id}`);
  endpoint.searchParams.set("gsrnamespace", "6");
  endpoint.searchParams.set("gsrlimit", "30");
  endpoint.searchParams.set("prop", "imageinfo");
  endpoint.searchParams.set("iiprop", "url|extmetadata|size");
  endpoint.searchParams.set("iiurlwidth", "1000");
  const response = await fetch(endpoint, {
    headers: { "User-Agent": "MotopediaBD/1.0 (https://github.com/MahmudUday/MotopediaBD; licensed structured depictions)" },
    signal: AbortSignal.timeout(8000),
  }).catch(() => {
    wikidataTemporarilyUnavailable = true;
    return null;
  });
  if (!response) return null;
  if (!response.ok) {
    if (response.status === 429 || response.status >= 500) {
      wikidataTemporarilyUnavailable = true;
      return null;
    }
    throw new Error(`Wikimedia structured image search HTTP ${response.status}`);
  }
  const payload = await response.json();
  const pages = Object.values(payload.query?.pages ?? {}) as Array<Record<string, any>>;
  const candidates = pages.flatMap((page) => {
    const info = page.imageinfo?.[0];
    if (!info) return [];
    const title = String(page.title ?? "").replace(/^File:/i, "");
    if (NON_BIKE_IMAGE_TERMS.some((term) => title.toLowerCase().includes(term))) return [];
    const metadata = info.extmetadata ?? {};
    const license = plain(metadata.LicenseShortName?.value);
    const licenseUrl = plain(metadata.LicenseUrl?.value);
    const imageUrl = String(info.thumburl ?? info.url ?? "");
    if (!ALLOWED_LICENSES.has(license) ||
        !(licenseUrl.startsWith("https://creativecommons.org/licenses/") || licenseUrl.startsWith("https://creativecommons.org/publicdomain/")) ||
        !/^https:\/\/(upload|thumb)\.wikimedia\.org\//.test(imageUrl) ||
        Number(info.width ?? 0) < 700 || Number(info.height ?? 0) < 450) return [];
    return [{
      title: String(page.title), imageUrl,
      sourceUrl: `https://commons.wikimedia.org/wiki/${encodeURIComponent(String(page.title).replace(/ /g, "_"))}`,
      sourceName: "Wikimedia Commons (Wikidata depicts)",
      license, licenseUrl,
      credit: plain(metadata.Artist?.value || metadata.Credit?.value || metadata.Attribution?.value) || "Wikimedia Commons contributor",
      width: Number(info.width ?? 0), height: Number(info.height ?? 0),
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
      /^172\.(1[6-9]|2[0-9]|3[01])\./.test(host)) return false;
  return true;
}

async function discoverOpenverseImage(model: { id: string; name: string }) {
  if (openverseTemporarilyUnavailable) return null;
  const { brands, core, markers } = modelSearchParts(model.name);
  if (!core.length) return null;
  const familyCore = core.filter((token) => !markers.includes(token));
  const queries = [
    [...brands, ...familyCore, "motorcycle"].join(" "),
    [...brands, ...core].join(" "),
  ];
  const accessToken = OPENVERSE_CLIENT_ID && OPENVERSE_CLIENT_SECRET ? await getOpenverseAccessToken() : null;
  if (OPENVERSE_CLIENT_ID && OPENVERSE_CLIENT_SECRET && !accessToken) return null;
  const licenseNames: Record<string, string> = {
    cc0: "CC0 1.0", pdm: "Public Domain Mark 1.0",
    by: "CC BY", "by-sa": "CC BY-SA",
  };
  const seen = new Set<string>();
  const candidates: Array<Record<string, any>> = [];

  for (const query of queries) {
    const endpoint = new URL("https://api.openverse.org/v1/images/");
    endpoint.searchParams.set("q", query);
    endpoint.searchParams.set("license_type", "commercial");
    endpoint.searchParams.set("license", "cc0,pdm,by,by-sa");
    endpoint.searchParams.set("category", "photograph");
    endpoint.searchParams.set("size", "medium");
    endpoint.searchParams.set("page_size", "50");
    endpoint.searchParams.set("mature", "false");
    endpoint.searchParams.set("filter_dead", "true");
    const response = await fetch(endpoint, {
      headers: { "User-Agent": "MOTOPEDIA-BD/1.0 (https://github.com/MahmudUday/MotopediaBD; image attribution and licensing)", ...(accessToken ? { Authorization: `Bearer ${accessToken}` } : {}) },
      signal: AbortSignal.timeout(12000),
    });
    if (!response.ok) {
      if (response.status === 401 || response.status === 429 || response.status >= 500) {
        openverseTemporarilyUnavailable = true;
        return null;
      }
      throw new Error(`Openverse search HTTP ${response.status}`);
    }
    const payload = await response.json();
    const results = Array.isArray(payload.results) ? payload.results : [];
    for (const item of results as Array<Record<string, any>>) {
      const landingUrl = String(item.foreign_landing_url ?? "");
      if (!landingUrl || seen.has(landingUrl)) continue;
      seen.add(landingUrl);
      const title = String(item.title ?? "");
      const tags = Array.isArray(item.tags) ? item.tags.map((tag: any) => String(tag.name ?? "")).join(" ") : "";
      const matchType = matchModelType(`${title} ${tags}`, model.name, model.cc);
      if (!matchType) continue;
      const licenseCode = String(item.license ?? "").toLowerCase();
      if (!Object.hasOwn(licenseNames, licenseCode)) continue;
      const license = licenseCode === "by"
        ? `CC BY ${String(item.license_version ?? "4.0")}`
        : licenseCode === "by-sa"
          ? `CC BY-SA ${String(item.license_version ?? "4.0")}`
          : licenseNames[licenseCode];
      const licenseUrl = String(item.license_url ?? "");
      const imageUrl = String(item.url ?? "");
      if (!/^https:\/\//i.test(landingUrl) || !/^https:\/\//i.test(imageUrl)) continue;
      if (!isPublicImageHost(new URL(imageUrl).hostname)) continue;
      const width = Number(item.width ?? 0), height = Number(item.height ?? 0);
      if (width < 700 || height < 450) continue;
      if (!(licenseUrl.startsWith("https://creativecommons.org/licenses/") ||
            licenseUrl.startsWith("https://creativecommons.org/publicdomain/"))) continue;
      candidates.push({
        title, imageUrl, sourceUrl: landingUrl,
        sourceName: `Openverse (${String(item.provider ?? item.source ?? "openly licensed source")})${matchType === "family" ? " (model family; variant may differ)" : ""}`,
        license, licenseUrl, credit: String(item.creator ?? "Unknown creator") + (matchType === "family" ? " (model-family photo; variant may differ)" : ""),
        width, height,
      });
    }
    if (candidates.length) break;
  }
  candidates.sort((a, b) => (b.width * b.height) - (a.width * a.height));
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
  const { data: rejectedRows } = await db.from("model_images")
    .select("id,storage_path")
    .like("source_name", "Wikimedia Commons%")
    .eq("verification_status", "disputed")
    .eq("reuse_allowed", false)
    .not("storage_path", "is", null)
    .limit(200);
  const rejectedPaths = (rejectedRows ?? [])
    .map((row) => row.storage_path)
    .filter((path): path is string => !!path);
  if (rejectedPaths.length) {
    const { error: cleanupError } = await db.storage.from(BUCKET).remove(rejectedPaths);
    if (!cleanupError) {
      await db.from("model_images")
        .update({ storage_path: null })
        .in("id", (rejectedRows ?? []).map((row) => row.id));
    }
  }
  const { data: run, error: runError } = await db.from("pipeline_runs")
    .insert({ job_name: "sync-images", status: "running" }).select("id").single();
  if (runError || !run) return Response.json({ error: "Could not start image pipeline" }, { status: 500 });

  let checked = 0, discovered = 0, uploaded = 0, skipped = 0, errors = 0;
  const { data: models, error: modelsError } = await db.from("models").select("id,name,cc").order("name").limit(250);
  const { data: imageRows, error: imagesError } = await db.from("model_images")
    .select("id,model_id,image_url,original_image_url,reuse_allowed,verification_status,permission_status").limit(500);
  if (modelsError || imagesError) {
    await db.from("pipeline_runs").update({ status: "failed", errors_count: 1, finished_at: new Date().toISOString() }).eq("id", run.id);
    return Response.json({ error: modelsError?.message ?? imagesError?.message }, { status: 500 });
  }

  const rowsByModel = new Map<string, Array<{
    id: string; model_id: string; image_url: string | null; original_image_url: string | null;
    reuse_allowed: boolean; verification_status: string; permission_status: string;
  }>>();
  for (const row of imageRows ?? []) {
    const list = rowsByModel.get(row.model_id) ?? [];
    list.push(row);
    rowsByModel.set(row.model_id, list);
  }

  // Process a bounded rotating batch so the Edge Function cannot hit its ~100s execution ceiling
  // and repeatedly restart at the same alphabetic models. Only an explicitly reusable, verified
  // delivery image counts as complete; pending manual uploads do not block licensed discovery.
  const modelsNeedingImages = (models ?? []).filter((model) => {
    const existing = rowsByModel.get(model.id) ?? [];
    return !existing.some((row) =>
      !!row.image_url && row.reuse_allowed && row.verification_status === "verified" &&
      ["manufacturer_authorized", "distributor_authorized", "editorial_permitted"].includes(row.permission_status)
    );
  });
  const batchSize = 12;
  const dayNumber = Math.floor(Date.now() / 86_400_000);
  const startIndex = modelsNeedingImages.length ? (dayNumber * batchSize) % modelsNeedingImages.length : 0;
  const rotatedModels = [
    ...modelsNeedingImages.slice(startIndex),
    ...modelsNeedingImages.slice(0, startIndex),
  ];
  const modelsToProcess = rotatedModels.slice(0, batchSize);

  for (const model of modelsToProcess) {
    await new Promise((resolve) => setTimeout(resolve, 150));
    const existing = rowsByModel.get(model.id) ?? [];
    try {
      const candidate = await discoverCommonsImage({ id: model.id, name: model.name, cc: model.cc }) ??
        await discoverWikidataCommonsImage({ id: model.id, name: model.name, cc: model.cc }) ??
        await discoverOpenverseImage({ id: model.id, name: model.name, cc: model.cc });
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
        run_id: run.id, source_name: "Licensed image discovery",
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

  // Report the real catalog-wide number of models still lacking an approved display image.
  // The batch size is not a remaining count: a model can be checked and still have no licensed match.
  const { data: approvedImageRows, error: approvedImageCountError } = await db.from("model_images")
    .select("model_id")
    .not("image_url", "is", null)
    .eq("reuse_allowed", true)
    .eq("verification_status", "verified")
    .in("permission_status", ["manufacturer_authorized", "distributor_authorized", "editorial_permitted"])
    .limit(1000);
  const approvedModelIds = new Set((approvedImageRows ?? []).map((row) => row.model_id));
  const modelsRemaining = approvedImageCountError
    ? null
    : (models ?? []).filter((model) => !approvedModelIds.has(model.id)).length;

  const status = errors ? "partial" : "success";
  await db.from("pipeline_runs").update({
    status,
    models_checked: modelsToProcess.length,
    models_updated: uploaded,
    errors_count: errors,
    finished_at: new Date().toISOString(),
  }).eq("id", run.id);
  return Response.json({
    status,
    modelsChecked: modelsToProcess.length,
    modelsRemaining,
    modelsNotCheckedThisRun: Math.max(0, modelsNeedingImages.length - modelsToProcess.length),
    discovered, checked, uploaded, skipped, errors,
  });
});
