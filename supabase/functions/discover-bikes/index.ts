import { createClient } from "https://esm.sh/@supabase/supabase-js@2.49.1";

const SUPABASE_URL = Deno.env.get("SUPABASE_URL") ?? "";
const SERVICE_KEY = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? "";
const CRON_SECRET = Deno.env.get("PIPELINE_CRON_SECRET") ?? "";
const ALLOWED = new Set([
  "www.yamahabd.com", "www.bdhonda.com", "bdhonda.com",
  "www.suzuki.com.bd", "www.royalenfield.com", "www.heromotocorp.com",
  "www.tvsabl.com", "bangladesh.globalbajaj.com", "www.acimotors-bd.com",
  "www.cfmotobd.com", "cfmotobd.com", "waltonbd.com",
  "runnerautomobiles.com", "www.runnerautomobiles.com",
  "raselindustry.com", "www.raselindustry.com",
  "speedoz.com.bd", "www.speedoz.com.bd",
  "tarobangla.com", "www.tarobangla.com",
  "www.karnaphuli.com", "karnaphuli.com",
  "suzuki.com.bd", "heromotocorp.com", "www.bajajauto.com",
  "global.honda", "www.kawasaki.com",
  "www.kawasaki.com.bd",
  "kawasaki.com.bd", "gpxthailand.com", "global.qjmotor.com",
  "motorcycles.runnerautomobiles.com", "vespa.runnerautomobiles.com",
  "aprilia.runnerautomobiles.com", "bangladesh.tvsmotor.com",
]);

type Monitor = {
  id: string; source_name: string; source_type: string;
  feed_url: string; allowed_domain: string; last_etag: string | null;
  consecutive_failures: number;
};

function safeUrl(raw: string, domain: string): URL {
  const u = new URL(raw);
  if (u.protocol !== "https:" || u.hostname !== domain || !ALLOWED.has(u.hostname)) {
    throw new Error("Source URL rejected by HTTPS/domain allowlist");
  }
  return u;
}

type SafeFetchResponse = {
  status: number;
  ok: boolean;
  url: string;
  headers: Headers;
  text: () => Promise<string>;
};

async function boundedFetch(rawUrl: string, headers: Record<string,string> = {}): Promise<SafeFetchResponse> {
  let current = new URL(rawUrl);
  for (let redirects = 0; redirects <= 3; redirects++) {
    const controller = new AbortController();
    // Yamaha BD's official catalogue has repeatedly timed out at the generic 8s limit.
    // Keep the shorter limit for all other monitored sources.
    const timeoutMs = current.hostname === "www.yamahabd.com" ? 12000 : 8000;
    const timer = setTimeout(() => controller.abort(), timeoutMs);
    try {
      const response = await fetch(current.toString(), {
        headers: { "User-Agent": "MotopediaBD-Discovery/1.0 (+https://github.com/MahmudUday/MotopediaBD)", ...headers },
        signal: controller.signal,
        redirect: "manual",
      });
      if ([301, 302, 303, 307, 308].includes(response.status)) {
        const location = response.headers.get("location");
        if (!location) throw new Error("Redirect without a Location header");
        const next = new URL(location, current);
        if (next.protocol !== "https:" || !ALLOWED.has(next.hostname)) {
          throw new Error("Redirect target is outside the HTTPS official-source allowlist");
        }
        current = next;
        continue;
      }
      const maxBytes = current.hostname === "www.kawasaki.com" ? 5_000_000 : 2_000_000;
      const contentLength = Number(response.headers.get("content-length") ?? "0");
      if (contentLength > maxBytes) throw new Error(`Source response exceeded ${Math.round(maxBytes / 1_000_000)} MB limit`);
      const body = response.status === 304 ? "" : await response.text();
      if (body.length > maxBytes) throw new Error(`Source response exceeded ${Math.round(maxBytes / 1_000_000)} MB limit`);
      return {
        status: response.status,
        ok: response.ok,
        url: response.url || current.toString(),
        headers: response.headers,
        text: async () => body,
      };
    } finally {
      clearTimeout(timer);
    }
  }
  throw new Error("Too many redirects while fetching official source");
}

function collectCatalogLinks(html: string, base: URL): URL[] {
  const found = new Map<string, URL>();
  const anchors = html.matchAll(/<a\b[^>]*href=["']([^"']+)["'][^>]*>/gi);
  for (const match of anchors) {
    try {
      const u = new URL(match[1], base);
      if (u.protocol !== "https:" || u.hostname !== base.hostname) continue;
      if (!/(motor|bike|motorcycle|product|model|vehicle|scooter|catalog|range)/i.test(u.pathname + " " + u.search)) continue;
      if (/\.(pdf|jpg|jpeg|png|webp|svg|zip)$/i.test(u.pathname)) continue;
      u.hash = "";
      found.set(u.toString(), u);
    } catch { /* ignore malformed links */ }
  }
  return [...found.values()].slice(0, 15);
}

function robotsAllowsPath(robotsText: string, path: string): boolean {
  let active = false;
  const rules: string[] = [];
  for (const raw of robotsText.split(/\r?\n/)) {
    const line = raw.split("#")[0].trim();
    if (!line) continue;
    const i = line.indexOf(":");
    if (i < 0) continue;
    const key = line.slice(0, i).trim().toLowerCase();
    const value = line.slice(i + 1).trim();
    if (key === "user-agent") active = value === "*" || /motopediabd/i.test(value);
    if (active && key === "disallow" && value) rules.push(value);
  }
  return !rules.some(rule => path.startsWith(rule));
}

function collectProducts(value: unknown, out: Record<string, unknown>[] = []): Record<string, unknown>[] {
  if (Array.isArray(value)) { for (const v of value) collectProducts(v, out); return out; }
  if (!value || typeof value !== "object") return out;
  const obj = value as Record<string, unknown>;
  const type = obj["@type"];
  const types = Array.isArray(type) ? type : [type];
  if (types.some(t => ["Product", "Vehicle", "Motorcycle"].includes(String(t)))) out.push(obj);
  if (obj["@graph"]) collectProducts(obj["@graph"], out);
  return out;
}

function textValue(v: unknown): string | null {
  if (typeof v === "string" && v.trim()) return v.trim().slice(0, 180);
  if (v && typeof v === "object") {
    const o = v as Record<string, unknown>;
    if (typeof o.name === "string" && o.name.trim()) return o.name.trim().slice(0,180);
  }
  return null;
}

function priceValue(offers: unknown): number | null {
  const list = Array.isArray(offers) ? offers : [offers];
  for (const item of list) {
    if (!item || typeof item !== "object") continue;
    const o = item as Record<string, unknown>;
    const currency = String(o.priceCurrency ?? "").toUpperCase();
    const price = Number(o.price ?? o.lowPrice);
    if ((currency === "BDT" || currency === "TK" || currency === "BDT") &&
        Number.isFinite(price) && price >= 45000 && price <= 2500000) return Math.round(price);
  }
  return null;
}

function parseJsonLd(html: string): Record<string, unknown>[] {
  const found: Record<string, unknown>[] = [];
  const scripts = html.matchAll(/<script[^>]+type=["']application\/ld\+json["'][^>]*>([\s\S]*?)<\/script>/gi);
  for (const match of scripts) {
    try { collectProducts(JSON.parse(match[1].trim()), found); } catch { /* malformed blocks are ignored */ }
  }
  return found;
}


function decodeHtml(raw: string): string {
  return raw
    .replace(/<script\b[\s\S]*?<\/script>/gi, " ")
    .replace(/<style\b[\s\S]*?<\/style>/gi, " ")
    .replace(/<svg\b[\s\S]*?<\/svg>/gi, " ")
    .replace(/<[^>]*>/g, " ")
    .replace(/&nbsp;/gi, " ").replace(/&amp;/gi, "&")
    .replace(/&quot;/gi, '"').replace(/&#39;|&apos;/gi, "'")
    .replace(/&ndash;/gi, "–").replace(/&mdash;/gi, "—")
    .replace(/&reg;|&#174;/gi, "").replace(/&trade;|&#8482;/gi, "")
    .replace(/&lt;/gi, "<").replace(/&gt;/gi, ">")
    .replace(/&#(\d+);/g, (_, n) => String.fromCharCode(Number(n)))
    .replace(/\s+/g, " ").trim();
}

function cleanProductTitle(raw: string) {
  const sourceText = decodeHtml(raw);
  const yearMatch = sourceText.match(/\b(20\d{2})\b/);
  const modelYear = yearMatch ? Number(yearMatch[1]) : null;
  const variantPattern = /\b(?:Xtec\s+2\.0|Single\s+Seat|Twin\s+Disc|Single\s+Disc|Dual\s+Channel|Single\s+Channel)\b|\b(?:FI|EFI|ABS|4V|2V|Carburetor|Carb|Race|Racing|Disc|CBS|Single|Twin|Standard|V[0-9]|SD|TD|DC|SC|Seat|Sports|SE|Xtec)\b|\bClassic\s+Matt\b|\bMonotone\b/gi;
  const variants = [...new Set(sourceText.match(variantPattern) ?? [])];
  const modelName = sourceText
    .replace(/^(?:sale|new|latest|updated)\s*[!:-]?\s*/i, "")
    .replace(/^20\d{2}\s+/, "")
    .replace(/\s+\d{4}\/\d{1,2}$/i, "")
    .replace(/\s+20\d{2}-\d{2}-\d{2}$/i, "")
    .replace(/^(?:explore|discover|view|shop)\s+/i, "")
    .replace(/\s+start\s+from\b.*$/i, "")
    .replace(/\s+starting\s+msrp\b.*$/i, "")
    .replace(/\s+(?:lineup|series|range)\b.*$/i, "")
    .replace(/\s+(?:price|starting\s+price|ex[-\s]?showroom\s+price|starts?\s+at)\s*[:：]?.*$/i, "")
    .replace(/\s+(?:explore|view details|know more)\b.*$/i, "")
    .replace(/\.00/g, "")
    .replace(/\s+\.\d{2}(?:\s*[–—-]\s*\.\d{2})?/g, "")
    .replace(/\s+(?:original|genuine)$/i, "")
    .replace(/(?:৳|BDT|Tk\.?)\s*[0-9,]+/ig, "")
    .replace(/\b[0-9]{2,4}(?:\.\d+)?\s*cc\b/ig, "")
    .replace(variantPattern, " ")
    .replace(/\s*[-–—]\s*/g, "-")
    .replace(/\s*[-–—-]\s*$/g, "")
    .replace(/\s+/g, " ").trim();
  return { modelName, variantName: variants.length ? variants.join(" ") : null, modelYear };
}

function inferBrand(sourceName: string, modelName: string): string | null {
  const s = sourceName.toLowerCase();
  const m = modelName.toLowerCase();
  if (s.includes("yamaha") || m.includes("yamaha")) return "Yamaha";
  if (s.includes("honda") || m.includes("honda")) return "Honda";
  if (s.includes("hero") || m.includes("hero")) return "Hero";
  if (s.includes("suzuki") || m.includes("suzuki")) return "Suzuki";
  if (s.includes("bajaj") || m.includes("bajaj")) return "Bajaj";
  if (s.includes("royal enfield") || m.includes("royal enfield")) return "Royal Enfield";
  if (s.includes("tvs") || m.includes("tvs")) return "TVS";
  if (s.includes("lifan") || s.includes("rasel")) return "Lifan";
  if (s.includes("cfmoto") || m.includes("cfmoto")) return "CFMoto";
  if (s.includes("taro") || m.includes("taro")) return "Taro";
  if (s.includes("vespa") || m.includes("vespa")) return "Vespa";
  if (s.includes("aprilia") || m.includes("aprilia")) return "Aprilia";
  if (s.includes("runner") || m.includes("runner")) return "Runner";
  if (s.includes("qjmotor")) return "QJMOTOR";
  if (s.includes("gpx")) return "GPX";
  if (s.includes("kawasaki") || m.includes("kawasaki")) return "Kawasaki";
  if (s.includes("speedoz") && /qjmotor|srk|xrider/i.test(modelName)) return "QJMOTOR";
  if (s.includes("speedoz")) return "GPX";
  if (s.includes("walton") || m.includes("takyon")) return "Walton";
  return null;
}

function canonicalBrand(rawBrand: string | null, sourceName: string, modelName: string): string | null {
  const combined = ((rawBrand ?? "") + " " + sourceName + " " + modelName).toLowerCase();
  const known: Array<[string,string]> = [
    ["royal enfield","Royal Enfield"],["cfmoto","CFMoto"],["qjmotor","QJMOTOR"],
    ["bajaj","Bajaj"],["honda","Honda"],["yamaha","Yamaha"],["suzuki","Suzuki"],
    ["hero","Hero"],["kawasaki","Kawasaki"],["lifan","Lifan"],["runner","Runner"],
    ["tvs","TVS"],["walton","Walton"],["taro","Taro"],["vespa","Vespa"],
    ["aprilia","Aprilia"],["gpx","GPX"],
  ];
  for (const [needle, canonical] of known) if (combined.includes(needle)) return canonical;
  return rawBrand ?? inferBrand(sourceName, modelName);
}

function extractFallbackProducts(html: string, pageUrl: URL, sourceName: string) {
  const found = new Map<string, Record<string, unknown>>();
  const pageText = decodeHtml(html);
  const productDetail = /\/(?:product|products|model|motorcycle|motorcycles|bike|bikes)\/[^/]+\/?$/i.test(pageUrl.pathname);

  const add = (rawName: string, rawHref?: string) => {
    const title = cleanProductTitle(rawName);
    const name = title.modelName;
    if (name.length < 3 || name.length > 60) return;
    if (/\b(countries|dealers?|network|export|about|contact|service|support|news|faq|question|learn more|know more|view details|read more|our products|all products|motorcycles|scooters|models?|lineup|series|starting msrp)\b/i.test(name)) return;
    if (/^(?:ninja|versys|vulcan|klx|z|w)$/i.test(name)) return;
    const modelCode = /\b[A-Z]{1,5}-?\d{2,4}[A-Z]{0,3}\b|\b\d{2,4}[A-Z]{1,6}(?:-[A-Z]{1,6})?\b|\b[A-Z]{1,5}\s+\d{2,4}[A-Z]{0,3}\b/.test(name);
    const modelNameMatch = /\b(livo|shine|pulsar|apache|raider|glamour|splendor|xtreme|ranger|demon|xrider|srk|fz[- ]|takyon|k19|kpr|kpt|kpv|ninja|versys|vulcan|hunter|classic|meteor|tuscany|legend|avenger|gixxer|burgman|himalayan|sprint|primavera|tuono|bolt)\b/i.test(name);
    if (!modelCode && !modelNameMatch) return;

    const yearFromPath = Number(pageUrl.pathname.match(/\b(20\d{2})\b/)?.[1] ?? 0) || null;
    const yearMatch = title.modelYear ?? yearFromPath;
    const isGlobal = /(Global Official|Manufacturer Catalog)/i.test(sourceName);
    if (isGlobal && yearMatch && yearMatch < 2024) return;

    let itemUrl = pageUrl.toString();
    if (rawHref) {
      try {
        const parsed = new URL(rawHref, pageUrl);
        if (parsed.protocol !== "https:" || parsed.hostname !== pageUrl.hostname) return;
        itemUrl = parsed.toString();
      } catch { return; }
    }
    const brand = inferBrand(sourceName, name);
    const itemKey = (brand ?? "") + "-" + name.toLowerCase().replace(/[^a-z0-9]+/g, "-").replace(/^-|-$/g, "") +
      (title.variantName ? "-" + title.variantName.toLowerCase().replace(/[^a-z0-9]+/g, "-") : "") +
      (yearMatch ? "-" + yearMatch : "");
    if (!itemKey || found.has(itemKey)) return;

    const ccMatch = productDetail
      ? pageText.match(/(?:engine|displacement|capacity)[^0-9]{0,35}([1-9][0-9]{1,3}(?:\.\d+)?)\s*cc/i)
      : decodeHtml(rawName).match(/\b([1-9][0-9]{1,3}(?:\.\d+)?)\s*cc\b/i);
    const priceMatch = decodeHtml(rawName).match(/(?:৳|BDT|Tk\.?)\s*([0-9][0-9,]{3,})/i);
    const price = priceMatch ? Number(priceMatch[1].replace(/,/g, "")) : null;
    const availability = /pre[\s-]?book/i.test(rawName) ? "PreOrder" :
      /in stock|available/i.test(rawName) ? "InStock" : null;

    found.set(itemKey, {
      item_url: itemUrl,
      item_key: itemKey,
      brand_name: brand,
      model_name: name,
      variant_name: title.variantName,
      category: null,
      displacement_cc: ccMatch ? Math.round(Number(ccMatch[1])) : null,
      price_bdt: price && price >= 45000 && price <= 2500000 ? price : null,
      availability,
      structured_data: {
        extraction_method: "official_html_catalog_fallback",
        page_title: name,
        model_year: yearMatch,
        variant_id: (() => { try { return new URL(itemUrl).searchParams.get("variant"); } catch { return null; } })(),
        source_scope: isGlobal ? "global_manufacturer" : "bangladesh_official_distributor",
        displacement_cc: ccMatch ? Math.round(Number(ccMatch[1])) : null,
        price_bdt: price && price >= 45000 && price <= 2500000 ? price : null,
        availability,
      },
      confidence_score: brand ? 0.68 : 0.52,
    });
  };

  if (productDetail) {
    const h1 = html.match(/<h1\b[^>]*>([\s\S]*?)<\/h1>/i);
    const ogTitle = html.match(/<meta[^>]+property=["']og:title["'][^>]+content=["']([^"']+)["']/i);
    const title = html.match(/<title[^>]*>([\s\S]*?)<\/title>/i);
    const mainTitle = h1?.[1] ?? ogTitle?.[1] ?? title?.[1];
    if (mainTitle) add(mainTitle);
  } else {
    const anchors = html.matchAll(/<a\b[^>]*href=["']([^"']+)["'][^>]*>([\s\S]*?)<\/a>/gi);
    for (const match of anchors) {
      try {
        const target = new URL(match[1], pageUrl);
        if (target.hostname !== pageUrl.hostname || target.pathname === pageUrl.pathname) continue;
        if (!/(motor|bike|motorcycle|product|model|vehicle|scooter|catalog|range)/i.test(target.pathname + " " + target.search)) continue;
        add(match[2], match[1]);
      } catch { /* ignore malformed links */ }
    }
    if (found.size === 0) {
      const headings = html.matchAll(/<h[2-4]\b[^>]*>([\s\S]*?)<\/h[2-4]>/gi);
      for (const match of headings) add(match[1]);
    }
  }
  return [...found.values()];
}
function cleanItem(item: Record<string, unknown>, pageUrl: URL, sourceName: string) {
  const rawModel = textValue(item.model) ?? textValue(item.name);
  if (!rawModel || rawModel.length < 3 || rawModel.length > 140) return null;
  const title = cleanProductTitle(rawModel);
  const model = title.modelName;
  if (model.length < 3) return null;
  const brand = canonicalBrand(textValue(item.brand) ?? textValue(item.manufacturer), sourceName, model);
  const variant = textValue(item.vehicleConfiguration) ?? title.variantName;
  const modelYearRaw = item.modelDate ?? item.productionDate ?? title.modelYear ?? null;
  const modelYear = typeof modelYearRaw === "number" ? modelYearRaw : Number(String(modelYearRaw ?? "").match(/20\d{2}/)?.[0] ?? 0) || null;
  const rawUrl = textValue(item.url) ?? textValue(item["@id"]);
  let itemUrl = pageUrl.toString();
  if (rawUrl) {
    try {
      const parsed = new URL(rawUrl, pageUrl);
      if (parsed.protocol !== "https:" || parsed.hostname !== pageUrl.hostname) return null;
      itemUrl = parsed.toString();
    } catch { return null; }
  }
  const modelKey = ((brand ?? "") + "-" + model + (variant ? "-" + variant : "") + (modelYear ? "-" + modelYear : "")).toLowerCase().replace(/[^a-z0-9]+/g, "-").replace(/^-|-$/g, "");
  if (!modelKey) return null;
  const engineRaw = item.engineDisplacement;
  let engineCc: number | null = null;
  if (typeof engineRaw === "number" && engineRaw >= 50 && engineRaw <= 2500) engineCc = Math.round(engineRaw);
  else if (typeof engineRaw === "string") {
    const engineMatch = engineRaw.match(/([1-9][0-9]{1,3}(?:\.\d+)?)\s*cc/i);
    if (engineMatch) engineCc = Math.round(Number(engineMatch[1]));
  } else if (engineRaw && typeof engineRaw === "object") {
    const rawValue = (engineRaw as Record<string, unknown>).value;
    if (typeof rawValue === "number" && rawValue >= 50 && rawValue <= 2500) engineCc = Math.round(rawValue);
  }
  const ccText = JSON.stringify(item).match(/\b([1-9][0-9]{1,3}(?:\.\d+)?)\s*cc\b/i)?.[1];
  const cc = engineCc ?? (ccText ? Math.round(Number(ccText)) : null);
  const category = textValue(item.category);
  const price = priceValue(item.offers);
  const availabilityRaw = Array.isArray(item.offers) ? item.offers[0] : item.offers;
  const availability = availabilityRaw && typeof availabilityRaw === "object"
    ? textValue((availabilityRaw as Record<string, unknown>).availability) : null;
  const structured = {
    schema_type: item["@type"] ?? null,
    name: textValue(item.name),
    model,
    brand,
    manufacturer: textValue(item.manufacturer),
    category,
    vehicle_configuration: variant,
    model_year: modelYear,
    variant_id: (() => { try { return new URL(itemUrl).searchParams.get("variant"); } catch { return null; } })(),
    displacement_cc: cc,
    price_bdt: price,
    availability,
  };
  let confidence = 0.55;
  if (brand) confidence += 0.15;
  if (cc) confidence += 0.10;
  if (price) confidence += 0.10;
  if (item.model) confidence += 0.10;
  return {
    item_url: itemUrl, item_key: modelKey, brand_name: brand,
    model_name: model, variant_name: variant, category,
    displacement_cc: cc && cc <= 2500 ? cc : null,
    price_bdt: price, availability,
    structured_data: structured, confidence_score: Math.min(1, confidence),
  };
}

function normalizeCatalogName(value: string, brandName?: string | null): string {
  const stripped = value.replace(/\b(?:Xtec\s+2\.0|Single\s+Seat|Twin\s+Disc|Single\s+Disc|Dual\s+Channel|Single\s+Channel)\b|\b(?:FI|EFI|ABS|4V|2V|Carburetor|Carb|Race|Racing|Disc|CBS|Single|Twin|Standard|V[0-9]|SD|TD|DC|SC|Seat|Sports|SE|Xtec)\b|\bClassic\s+Matt\b|\bMonotone\b/gi, " ").replace(/\bplus\b/gi, " ");
  let normalized = stripped.toLowerCase().replace(/[^a-z0-9]+/g, "");
  const brand = (brandName ?? "").toLowerCase().replace(/[^a-z0-9]+/g, "");
  if (brand && normalized.startsWith(brand)) normalized = normalized.slice(brand.length);
  return normalized;
}

function canonicalSourceUrl(raw: string): string {
  try {
    const url = new URL(raw);
    url.searchParams.delete("variant");
    for (const key of [...url.searchParams.keys()]) {
      if (key.toLowerCase().startsWith("utm_") || ["fbclid", "gclid"].includes(key.toLowerCase())) {
        url.searchParams.delete(key);
      }
    }
    return url.toString();
  } catch {
    return raw;
  }
}

function normalizeVariantName(value: string): string {
  return value
    .replace(/\bSD\b/gi, "Single Disc")
    .replace(/\bTD\b/gi, "Twin Disc")
    .replace(/\bDC\b/gi, "Dual Channel")
    .replace(/\bSC\b/gi, "Single Channel")
    .replace(/\bSeat\s+Single\b/gi, "Single Seat")
    .toLowerCase().replace(/[^a-z0-9]+/g, "");
}

function findExistingModels(
  brandName: string | null,
  modelName: string,
  models: Array<{ id: string; name: string; cc: number | null; brand_name: string | null }>,
) {
  if (!brandName) return [];
  const brandKey = brandName.toLowerCase().replace(/[^a-z0-9]+/g, "");
  const candidateKey = normalizeCatalogName(modelName, brandName);
  if (candidateKey.length < 4) return [];
  const sameBrand = models.filter(existing =>
    (existing.brand_name ?? "").toLowerCase().replace(/[^a-z0-9]+/g, "") === brandKey
  );
  const exact = sameBrand.filter(existing => normalizeCatalogName(existing.name, brandName) === candidateKey);
  if (exact.length) return exact;
  const suffix = sameBrand.filter(existing => {
    const key = normalizeCatalogName(existing.name, brandName);
    return candidateKey.length >= 6 && key.endsWith(candidateKey) && key.length - candidateKey.length <= 8;
  });
  if (suffix.length) return suffix;
  return sameBrand.filter(existing => {
    const key = normalizeCatalogName(existing.name, brandName);
    const difference = key.length - candidateKey.length;
    if (difference < 1 || difference > 3 || !key.startsWith(candidateKey)) return false;
    const remainder = key.slice(candidateKey.length);
    return difference <= 1 || (candidateKey.length >= 8 && /^\d{2,3}$/.test(remainder));
  });
}

Deno.serve(async (req: Request) => {
  if (req.method !== "POST") return Response.json({ error: "Method not allowed" }, { status: 405 });
  const auth = req.headers.get("Authorization") ?? "";
  const cron = req.headers.get("x-pipeline-secret") ?? "";
  if (!(SERVICE_KEY && auth === `Bearer ${SERVICE_KEY}`) && !(CRON_SECRET && cron === CRON_SECRET)) {
    return Response.json({ error: "Unauthorized" }, { status: 401 });
  }
  if (!SUPABASE_URL || !SERVICE_KEY) return Response.json({ error: "Missing Supabase environment" }, { status: 500 });

  const db = createClient(SUPABASE_URL, SERVICE_KEY);
  const activeSince = new Date(Date.now() - 8 * 60 * 1000).toISOString();
  const { data: activeRun, error: activeRunError } = await db.from("pipeline_runs")
    .select("id").eq("job_name", "discover-bikes").eq("status", "running")
    .gte("started_at", activeSince).limit(1).maybeSingle();
  if (activeRunError) return Response.json({ status: "failed", error: activeRunError.message }, { status: 500 });
  if (activeRun) return Response.json({ status: "skipped", reason: "A discovery run is already active", active_run_id: activeRun.id });

  const [brandsResult, modelsResult, variantsResult] = await Promise.all([
    db.from("brands").select("id,name"),
    db.from("models").select("id,brand_id,name,cc"),
    db.from("model_variants").select("model_id,variant_name,displacement_cc,price_bdt"),
  ]);
  if (brandsResult.error || modelsResult.error || variantsResult.error) {
    return Response.json({ status: "failed", error: "Could not load existing catalog for duplicate detection" }, { status: 500 });
  }
  const brandNames = new Map((brandsResult.data ?? []).map((brand: any) => [brand.id, brand.name]));
  const existingModels = (modelsResult.data ?? []).map((model: any) => ({
    id: model.id, name: model.name, cc: model.cc,
    brand_name: brandNames.get(model.brand_id) ?? null,
  }));
  const variantsByModel = new Map<string, Array<{variant_name:string|null;displacement_cc:number|null;price_bdt:number|null}>>();
  for (const variant of (variantsResult.data ?? []) as any[]) {
    const list = variantsByModel.get(variant.model_id) ?? [];
    list.push({ variant_name: variant.variant_name, displacement_cc: variant.displacement_cc, price_bdt: variant.price_bdt });
    variantsByModel.set(variant.model_id, list);
  }

  const { data: run, error: runError } = await db.from("pipeline_runs")
    .insert({ job_name: "discover-bikes", status: "running" }).select("id").single();
  if (runError || !run) return Response.json({ error: "Could not start pipeline", detail: runError?.message }, { status: 500 });

  let sourcesChecked = 0, productsFound = 0, candidatesUpserted = 0, errors = 0;
  const { data: sources, error: sourceError } = await db.from("source_monitors")
    .select("id,source_name,source_type,feed_url,allowed_domain,last_etag,consecutive_failures")
    .eq("is_enabled", true).eq("source_type", "distributor_page")
    .order("last_checked_at", { ascending: true, nullsFirst: true }).limit(10);
  if (sourceError) {
    await db.from("pipeline_runs").update({ status: "failed", errors_count: 1, finished_at: new Date().toISOString() }).eq("id", run.id);
    return Response.json({ error: sourceError.message }, { status: 500 });
  }

  const executionStartedAt = Date.now();
  for (const source of (sources ?? []) as Monitor[]) {
    if (Date.now() - executionStartedAt > 45_000) break;
    try {
      const pageUrl = safeUrl(source.feed_url, source.allowed_domain);
      const robotsUrl = new URL("/robots.txt", pageUrl.origin);
      const robots = await boundedFetch(robotsUrl.toString());
      let robotsText = "";
      if (robots.ok) {
        robotsText = await robots.text();
        if (!robotsAllowsPath(robotsText, "/")) throw new Error("Robots policy disallows crawling this host");
      } else if (robots.status !== 404) {
        throw new Error(`Robots policy could not be verified (HTTP ${robots.status})`);
      }

      const response = await boundedFetch(pageUrl.toString(), source.last_etag ? { "If-None-Match": source.last_etag } : {});
      sourcesChecked++;
      if (response.status === 304) {
        await db.from("source_monitors").update({ last_checked_at: new Date().toISOString(), consecutive_failures: 0 }).eq("id", source.id);
        continue;
      }
      if (!response.ok) throw new Error(`Source returned HTTP ${response.status}`);
      const effectivePageUrl = response.url ? new URL(response.url) : pageUrl;
      if (effectivePageUrl.protocol !== "https:" || !ALLOWED.has(effectivePageUrl.hostname)) throw new Error("Final source URL is outside the official HTTPS allowlist");
      let effectiveRobotsText = robotsText;
      if (effectivePageUrl.hostname !== pageUrl.hostname) {
        const finalRobots = await boundedFetch(new URL("/robots.txt", effectivePageUrl.origin).toString());
        if (finalRobots.ok) {
          effectiveRobotsText = await finalRobots.text();
          if (!robotsAllowsPath(effectiveRobotsText, "/")) throw new Error("Redirect destination robots policy disallows crawling");
        } else if (finalRobots.status !== 404) {
          throw new Error("Redirect destination robots policy could not be verified");
        }
      }
      const contentType = response.headers.get("content-type") ?? "";
      if (!contentType.includes("html") && !contentType.includes("xml")) throw new Error("Unsupported source content type");
      const maxPageBytes = effectivePageUrl.hostname === "www.kawasaki.com" ? 5_000_000 : 2_000_000;
      const body = await response.text();
      if (body.length > maxPageBytes) throw new Error(`Source page exceeded ${Math.round(maxPageBytes / 1_000_000)} MB limit`);

      const pages = [effectivePageUrl, ...collectCatalogLinks(body, effectivePageUrl).slice(0, 3)];
      const visited = new Set<string>();
      for (const productPage of pages) {
        if (visited.has(productPage.toString())) continue;
        visited.add(productPage.toString());
        if (!robotsAllowsPath(effectiveRobotsText, productPage.pathname)) continue;
        let pageBody = body;
        let parsedProductPage = productPage;
        if (productPage.toString() !== effectivePageUrl.toString()) {
          const linkedResponse = await boundedFetch(productPage.toString());
          if (!linkedResponse.ok) continue;
          const finalProductUrl = linkedResponse.url ? new URL(linkedResponse.url) : productPage;
          if (finalProductUrl.hostname !== effectivePageUrl.hostname || !robotsAllowsPath(effectiveRobotsText, finalProductUrl.pathname)) continue;
          parsedProductPage = finalProductUrl;
          const linkedType = linkedResponse.headers.get("content-type") ?? "";
          if (!linkedType.includes("html")) continue;
          pageBody = await linkedResponse.text();
          if (pageBody.length > maxPageBytes) continue;
        }
        const structuredProducts = parseJsonLd(pageBody);
        const normalized = structuredProducts.map(product => cleanItem(product, parsedProductPage, source.source_name)).filter(item => item !== null);
        const items = normalized.length ? normalized : extractFallbackProducts(pageBody, parsedProductPage, source.source_name);
        const candidateBatch = new Map<string, Record<string, unknown>>();
        for (const item of items) {
          productsFound++;
          const brandName = typeof item.brand_name === "string" ? item.brand_name : null;
          const modelName = String(item.model_name ?? "");
          const structuredInput = item.structured_data && typeof item.structured_data === "object"
            ? item.structured_data as Record<string, unknown> : {};
          const modelYear = Number(structuredInput.model_year ?? 0) || null;
          const isGlobalSource = /(Global Official|Manufacturer Catalog)/i.test(source.source_name);
          if (isGlobalSource && modelYear && modelYear < 2024) continue;
          const matchingModels = findExistingModels(brandName, modelName, existingModels);
          if (isGlobalSource && matchingModels.length === 0) continue;
          const candidateVariant = typeof item.variant_name === "string" ? item.variant_name : null;
          const variantKey = candidateVariant ? normalizeVariantName(candidateVariant) : "";
          const candidateCc = typeof item.displacement_cc === "number" ? item.displacement_cc : null;
          const candidatePrice = typeof item.price_bdt === "number" ? item.price_bdt : null;
          const variantModel = variantKey
            ? matchingModels.find(m => normalizeVariantName(m.name).includes(variantKey)) ?? null
            : null;
          const priceModel = candidatePrice !== null
            ? matchingModels.map(m => {
                const prices = (variantsByModel.get(m.id) ?? [])
                  .map(v => v.price_bdt).filter((v): v is number => v !== null);
                const distance = prices.length ? Math.min(...prices.map(price => Math.abs(price - candidatePrice))) : Number.POSITIVE_INFINITY;
                return { model: m, distance };
              }).sort((a, b) => a.distance - b.distance)[0]?.model ?? null
            : null;
          const ccModel = candidateCc !== null
            ? matchingModels.find(m => m.cc !== null && Math.abs(m.cc - candidateCc) <= 1) ??
              matchingModels.find(m => (variantsByModel.get(m.id) ?? []).some(v => v.displacement_cc !== null && Math.abs(v.displacement_cc - candidateCc) <= 1)) ?? null
            : null;
          const existing = variantModel ?? priceModel ?? ccModel ?? matchingModels[0] ?? null;
          let candidateKind = "new_model";
          if (matchingModels.length) {
            const knownVariants = matchingModels.flatMap(m => variantsByModel.get(m.id) ?? []);
            const variantAlreadyListed = !!variantKey && (
              matchingModels.some(m => normalizeVariantName(m.name).includes(variantKey)) ||
              knownVariants.some(v => normalizeVariantName(v.variant_name ?? "") === variantKey)
            );
            const hasNewVariant = !!variantKey && !variantAlreadyListed;
            const ccKnown = candidateCc !== null && (
              matchingModels.some(m => m.cc !== null && Math.abs(m.cc - candidateCc) <= 1) ||
              knownVariants.some(v => v.displacement_cc !== null && Math.abs(v.displacement_cc - candidateCc) <= 1)
            );
            const priceKnown = candidatePrice !== null && knownVariants.some(v => v.price_bdt === candidatePrice);
            const ccChanged = candidateCc !== null && !ccKnown;
            const priceChanged = candidatePrice !== null && !priceKnown;
            const modelYearChanged = modelYear !== null;
            if (!hasNewVariant && !ccChanged && !priceChanged && !modelYearChanged) continue;
            candidateKind = hasNewVariant ? "new_variant" : priceChanged ? "price_update" : ccChanged ? "spec_update" : "model_year_update";
          }
          const structured = structuredInput;
          const candidate = {
            ...item,
            structured_data: {
              ...structured,
              source_scope: isGlobalSource ? "global_manufacturer" : "bangladesh_official_distributor",
              candidate_kind: candidateKind,
              existing_model_id: existing?.id ?? null,
              existing_model_name: existing?.name ?? null,
            },
          };
          const brandKey = (brandName ?? "unknown").toLowerCase().replace(/[^a-z0-9]+/g, "");
          const stableModelKey = existing?.id ?? normalizeCatalogName(modelName, brandName);
          const stableItemKey = [brandKey, stableModelKey, variantKey || "base", modelYear ? String(modelYear) : null]
            .filter(Boolean).join("-");
          const row = {
            source_monitor_id: source.id, source_name: source.source_name,
            source_url: canonicalSourceUrl(String(source.feed_url)), ...candidate,
            item_key: stableItemKey,
            last_seen_at: new Date().toISOString(), updated_at: new Date().toISOString(),
          };
          candidateBatch.set(String(row.item_key), row);
        }
        const candidateRows = [...candidateBatch.values()];
        if (candidateRows.length) {
          const { error } = await db.from("catalog_discovery_candidates").upsert(candidateRows, {
            onConflict: "source_url,item_key", ignoreDuplicates: false,
          });
          if (error) throw error;
          candidatesUpserted += candidateRows.length;
        }
      }
      await db.from("source_monitors").update({
        last_etag: response.headers.get("etag") ?? source.last_etag,
        last_checked_at: new Date().toISOString(), consecutive_failures: 0,
      }).eq("id", source.id);
    } catch (err) {
      errors++;
      await db.from("pipeline_errors").insert({
        run_id: run.id, source_name: source.source_name,
        error_message: err instanceof Error ? err.message : String(err), retry_count: 0,
      });
      await db.from("source_monitors").update({
        last_checked_at: new Date().toISOString(),
        consecutive_failures: source.consecutive_failures + 1,
      }).eq("id", source.id);
    }
  }

  const processedSources = sourcesChecked + errors;
  const remainingSources = Math.max(0, (sources ?? []).length - processedSources);
  const status = errors
    ? (candidatesUpserted ? "partial" : "failed")
    : remainingSources > 0 ? "partial" : "success";
  await db.from("pipeline_runs").update({
    status, models_checked: productsFound, models_updated: candidatesUpserted,
    errors_count: errors, finished_at: new Date().toISOString(),
  }).eq("id", run.id);
  return Response.json({ run_id: run.id, status, sources_checked: sourcesChecked, sources_remaining: remainingSources, products_found: productsFound, candidates_upserted: candidatesUpserted, errors });
});
