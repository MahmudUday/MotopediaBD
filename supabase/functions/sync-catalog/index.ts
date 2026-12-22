// MOTOPEDIA BD — Automated Catalog & Price Verification Edge Function
// Invoked daily via GitHub Actions cron or Supabase scheduled trigger with service_role authorization.
import { createClient } from "https://esm.sh/@supabase/supabase-js@2.49.1";

const SUPABASE_URL = Deno.env.get("SUPABASE_URL") ?? "";
const SUPABASE_SERVICE_ROLE_KEY = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? "";
const CRON_SECRET = Deno.env.get("PIPELINE_CRON_SECRET") ?? "";

const ALLOWED_DOMAINS = new Set([
  "www.bikebd.com",
  "www.acimotors-bd.com",
  "www.yamahabd.com",
  "www.bdhonda.com",
  "bdhonda.com",
  "www.suzuki.com.bd",
  "suzuki.com.bd",
  "www.suzukimotorcycle.co.in",
  "www.honda.co.uk",
  "bangladesh.globalbajaj.com",
  "www.tvsabl.com",
  "www.heromotocorp.com",
  "www.royalenfield.com",
  "www.bajajauto.com",
  "runnerautomobiles.com",
  "motorcycles.runnerautomobiles.com",
  "vespa.runnerautomobiles.com",
  "aprilia.runnerautomobiles.com",
  "raselindustry.com",
  "www.tarobangla.com",
  "bangladesh.tvsmotor.com",
  "www.kawasaki.com.bd",
  "kawasaki.com.bd",
  "www.cfmotobd.com",
  "cfmotobd.com",
  "waltonbd.com",
]);

interface SourceMonitor {
  id: string;
  source_name: string;
  source_type: "rss" | "json_feed" | "distributor_page";
  feed_url: string;
  allowed_domain: string;
  last_etag: string | null;
  consecutive_failures: number;
}

function validateSafeSourceUrl(rawUrl: string, expectedDomain: string): URL {
  const parsed = new URL(rawUrl);
  if (parsed.protocol !== "https:") {
    throw new Error(`Rejected non-HTTPS source URL: ${rawUrl}`);
  }
  if (!ALLOWED_DOMAINS.has(parsed.hostname) || parsed.hostname !== expectedDomain) {
    throw new Error(`Rejected non-allowlisted domain: ${parsed.hostname}`);
  }
  return parsed;
}

type SourceFetchResult = {
  status: number;
  ok: boolean;
  headers: Headers;
  body: string;
};

// Bound both response-header and response-body time. A single slow publisher must not
// consume the Edge Function's execution window and prevent the remaining sources syncing.
async function fetchWithRetry(url: string, etag: string | null, retries = 2): Promise<SourceFetchResult> {
  let attempt = 0;
  let lastError: unknown;
  while (attempt < retries) {
    const controller = new AbortController();
    // Yamaha BD's official catalogue repeatedly exceeded the generic 7s budget.
    // Give that single host a little more time without slowing other sources.
    const timeoutMs = new URL(url).hostname === "www.yamahabd.com" ? 12000 : 7000;
    const timeout = setTimeout(() => controller.abort(), timeoutMs);
    try {
      const headers: Record<string, string> = {
        "User-Agent": "MotopediaBD-CloudSync/1.0 (+https://github.com/motopedia-bd)",
      };
      if (etag) headers["If-None-Match"] = etag;
      const response = await fetch(url, { headers, signal: controller.signal });
      const body = response.status === 304 ? "" : await response.text();
      if (response.status === 304 || response.ok) {
        return { status: response.status, ok: response.ok, headers: response.headers, body };
      }
      lastError = new Error(`HTTP ${response.status} from ${url}`);
    } catch (err) {
      lastError = err;
    } finally {
      clearTimeout(timeout);
    }
    attempt++;
    if (attempt < retries) {
      await new Promise((res) => setTimeout(res, 400 * Math.pow(2, attempt)));
    }
  }
  throw lastError;
}

function computeConfidenceScore(params: {
  isOfficialDistributor: boolean;
  hasValidPriceRange: boolean;
  priceDeltaRatio: number;
}): number {
  let score = params.isOfficialDistributor ? 0.90 : 0.75;
  if (params.hasValidPriceRange) score += 0.08;
  // Flag large (>25%) sudden price anomalies for verification instead of publishing automatically
  if (params.priceDeltaRatio > 0.25) score -= 0.35;
  return Math.max(0, Math.min(1, Number(score.toFixed(2))));
}

function extractBdtPricesFromHtml(html: string): number[] {
  const matches = [...html.matchAll(/(?:Tk\.?|BDT|৳)\s*([1-9][0-9]{1,2}(?:,[0-9]{2,3})+|[1-9][0-9]{4,6})/gi)];
  return matches
    .map((m) => Number(m[1].replace(/,/g, "")))
    .filter((n) => Number.isFinite(n) && n >= 45000 && n <= 2500000);
}

function htmlToPlainText(html: string): string {
  return html.replace(/<script[\s\S]*?<\/script>/gi, " ")
    .replace(/<style[\s\S]*?<\/style>/gi, " ")
    .replace(/<\/(?:td|th)>/gi, " | ")
    .replace(/<\/tr>/gi, "\n")
    .replace(/<br\s*\/?\s*>/gi, " | ")
    .replace(/<[^>]+>/g, " ")
    .replace(/&nbsp;|&#160;/gi, " ")
    .replace(/&amp;/gi, "&").replace(/&quot;/gi, '"')
    .replace(/&#39;|&apos;/gi, "'").replace(/[ \t]+/g, " ").trim();
}

function firstMatch(text: string, patterns: RegExp[]): string | null {
  for (const pattern of patterns) {
    const match = text.match(pattern);
    if (match?.[1]) return match[1].replace(/\s+/g, " ").trim();
  }
  return null;
}

// Extract only explicit, unit-labelled values from the exact model page; never infer missing values.
function extractPublishedSpecs(html: string): Record<string, string> {
  const text = htmlToPlainText(html);
  const specs: Record<string, string> = {};
  const power = firstMatch(text, [/(?:maximum|max|peak)\s+power[^A-Za-z0-9]{0,45}([0-9]+(?:\.[0-9]+)?\s*(?:kW|PS|bhp|BHP|hp)(?:\s*@\s*[0-9,]+\s*rpm)?)/i]);
  const torque = firstMatch(text, [/(?:maximum|max|peak)\s+torque[^A-Za-z0-9]{0,45}([0-9]+(?:\.[0-9]+)?\s*Nm(?:\s*@\s*[0-9,]+\s*rpm)?)/i]);
  const mileage = firstMatch(text, [/(?:claimed\s+)?(?:mileage|fuel\s+economy)[^0-9]{0,45}([0-9]+(?:\.[0-9]+)?\s*(?:km\/?l|kmpl))/i]);
  const topSpeed = firstMatch(text, [/top\s+speed[^0-9]{0,35}([0-9]+(?:\.[0-9]+)?\s*km\/?h)/i]);
  const displacement = firstMatch(text, [/(?:engine\s+)?(?:displacement|capacity)[^0-9]{0,35}([0-9]+(?:\.[0-9]+)?\s*cc)/i]);
  const transmission = firstMatch(text, [/(?:transmission(?: system| type)?|gearbox)\s*(?:[:|]\s*)([^|\n]{2,70})/i]);
  const clutch = firstMatch(text, [/(?:clutch type|clutch)\s*(?:[:|]\s*)([^|\n]{2,70})/i]);
  const abs = firstMatch(text, [/(?:ABS(?: type)?|anti[- ]lock braking system)\s*(?:[:|]\s*)([^|\n]{2,70})/i]);
  const frontBrake = firstMatch(text, [/(?:front brake(?: type)?|brake type & size \(front\))\s*(?:[:|]\s*)([^|\n]{2,70})/i]);
  const rearBrake = firstMatch(text, [/(?:rear brake(?: type)?|brake type & size \(rear\))\s*(?:[:|]\s*)([^|\n]{2,70})/i]);
  const frontSuspension = firstMatch(text, [/(?:front suspension(?: type)?|suspension front)\s*(?:[:|]\s*)([^|\n]{2,90})/i]);
  const rearSuspension = firstMatch(text, [/(?:rear suspension(?: type)?|suspension rear)\s*(?:[:|]\s*)([^|\n]{2,90})/i]);
  const frontTire = firstMatch(text, [/(?:front tyre size|front tire size|tyre size \(front\)|tire size \(front\))\s*(?:[:|]\s*)([^|\n]{2,55})/i]);
  const rearTire = firstMatch(text, [/(?:rear tyre size|rear tire size|tyre size \(rear\)|tire size \(rear\))\s*(?:[:|]\s*)([^|\n]{2,55})/i]);
  const weight = firstMatch(text, [/(?:kerb weight|curb weight|curb mass|kerb mass)\s*(?:[:|]\s*)([0-9]+(?:\.[0-9]+)?\s*kg)/i]);
  const tank = firstMatch(text, [/(?:fuel tank capacity|fuel capacity|fuel tank)\s*(?:[:|]\s*)([0-9]+(?:\.[0-9]+)?\s*(?:l|litres?|liters?))/i]);
  const seat = firstMatch(text, [/(?:seat height|saddle height)\s*(?:\(mm\))?\s*(?:[:|]\s*)([0-9]+\s*mm?)/i]);
  const clearance = firstMatch(text, [/(?:ground clearance|minimum ground clearance)\s*(?:\(mm\))?\s*(?:[:|]\s*)([0-9]+\s*mm?)/i]);
  const lighting = firstMatch(text, [/(?:head ?lamp|head ?light|headlight)\s*(?:[:|]\s*)([^|\n]{2,65})/i]);
  const cluster = firstMatch(text, [/(?:instrument cluster|instrumentation|speedometer)\s*(?:[:|]\s*)([^|\n]{2,65})/i]);
  if (power) specs.max_power = power;
  if (torque) specs.max_torque = torque;
  if (mileage) specs.claimed_mileage_kmpl = mileage;
  if (topSpeed) specs.top_speed_kmph = topSpeed;
  if (displacement) specs.displacement_cc_text = displacement;
  if (transmission) specs.transmission = transmission;
  if (clutch) specs.clutch_type = clutch;
  if (abs) specs.abs_type = abs;
  if (frontBrake) specs.braking_front = frontBrake;
  if (rearBrake) specs.braking_rear = rearBrake;
  if (frontSuspension) specs.front_suspension = frontSuspension;
  if (rearSuspension) specs.rear_suspension = rearSuspension;
  if (frontTire) specs.front_tire = frontTire;
  if (rearTire) specs.rear_tire = rearTire;
  if (weight) specs.kerb_weight_kg_text = weight;
  if (tank) specs.fuel_capacity_l_text = tank;
  if (seat) specs.seat_height_mm_text = seat;
  if (clearance) specs.ground_clearance_mm_text = clearance;
  if (lighting) specs.lighting = lighting;
  if (cluster) specs.instrument_cluster = cluster;
  if (/liquid[- ]cooled/i.test(text)) specs.cooling_system = "Liquid cooled";
  else if (/oil[- ]cooled/i.test(text)) specs.cooling_system = "Oil cooled";
  else if (/air[- ]cooled/i.test(text)) specs.cooling_system = "Air cooled";
  if (/fuel\s+injection|\bEFI\b|\bFI\b/i.test(text)) specs.fuel_system = "Fuel Injection";
  else if (/carburett?or/i.test(text)) specs.fuel_system = "Carburetor";
  return specs;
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
    return new Response(JSON.stringify({ error: "Unauthorized pipeline trigger" }), { status: 401 });
  }

  const supabase = createClient(SUPABASE_URL, SUPABASE_SERVICE_ROLE_KEY);

  const { data: runRow, error: runInsertError } = await supabase
    .from("pipeline_runs")
    .insert({ job_name: "sync-catalog", status: "running" })
    .select("id")
    .single();

  if (runInsertError || !runRow) {
    return new Response(JSON.stringify({ error: "Failed to initialize pipeline run" }), { status: 500 });
  }

  const runId = runRow.id;
  let modelsChecked = 0;
  let modelsUpdated = 0;
  let pricesUpdated = 0;
  let errorsCount = 0;
  let specsEnriched = 0;

  try {
    const { data: sources } = await supabase
      .from("source_monitors")
      .select("*")
      .eq("is_enabled", true);

    const priceSources = (sources ?? []).filter((source: SourceMonitor) =>
      !/(Global Official|Manufacturer Catalog)/i.test(source.source_name)
    );
    for (const source of priceSources as SourceMonitor[]) {
      try {
        const safeUrl = validateSafeSourceUrl(source.feed_url, source.allowed_domain);
        const resp = await fetchWithRetry(safeUrl.toString(), source.last_etag);

        if (resp.status !== 304) {
          const body = resp.body;
          const detectedPrices = extractBdtPricesFromHtml(body);
          modelsChecked += detectedPrices.length > 0 ? 1 : 0;

          const newEtag = resp.headers.get("etag");
          await supabase
            .from("source_monitors")
            .update({
              last_etag: newEtag ?? source.last_etag,
              last_checked_at: new Date().toISOString(),
              consecutive_failures: 0,
            })
            .eq("id", source.id);

          // Cross-check pending community corrections against official source text
          const { data: pendingCorrections } = await supabase
            .from("community_corrections")
            .select("*")
            .eq("status", "pending_auto_verify")
            .limit(20);

          for (const corr of pendingCorrections ?? []) {
            if (corr.field_name === "price_bdt") {
              const suggestedPrice = Number(corr.suggested_value);
              if (detectedPrices.includes(suggestedPrice)) {
                const confidence = computeConfidenceScore({
                  isOfficialDistributor: source.source_type === "distributor_page",
                  hasValidPriceRange: suggestedPrice >= 45000 && suggestedPrice <= 2500000,
                  priceDeltaRatio: 0.05,
                });
                if (confidence >= 0.80 && corr.variant_id) {
                  await supabase
                    .from("model_variants")
                    .update({
                      price_bdt: suggestedPrice,
                      source_url: safeUrl.toString(),
                      verified_at: new Date().toISOString(),
                    })
                    .eq("id", corr.variant_id);
                  await supabase
                    .from("community_corrections")
                    .update({ status: "auto_verified", confidence_score: confidence })
                    .eq("id", corr.id);
                  pricesUpdated++;
                  modelsUpdated++;
                }
              }
            }
          }
        } else {
          await supabase
            .from("source_monitors")
            .update({ last_checked_at: new Date().toISOString(), consecutive_failures: 0 })
            .eq("id", source.id);
        }
      } catch (sourceErr) {
        errorsCount++;
        await supabase.from("pipeline_errors").insert({
          run_id: runId,
          source_name: source.source_name,
          error_message: sourceErr instanceof Error ? sourceErr.message : String(sourceErr),
          retry_count: 2,
        });
        await supabase
          .from("source_monitors")
          .update({
            last_checked_at: new Date().toISOString(),
            consecutive_failures: source.consecutive_failures + 1,
          })
          .eq("id", source.id);
      }
    }

    // Fill only blank specification fields from exact, allowlisted manufacturer product pages.
    // Generic homepages and catalogue/list pages are deliberately skipped.
    const { data: specCandidates } = await supabase
      .from("model_variants")
      .select("id,source_url,max_power,max_torque,claimed_mileage_kmpl,top_speed_kmph,displacement_cc,cooling_system,fuel_system,transmission,clutch_type,abs_type,braking_front,braking_rear,front_suspension,rear_suspension,front_tire,rear_tire,kerb_weight_kg,fuel_capacity_l,seat_height_mm,ground_clearance_mm,lighting,instrument_cluster")
      .or("max_power.is.null,max_torque.is.null,claimed_mileage_kmpl.is.null,top_speed_kmph.is.null,cooling_system.is.null,fuel_system.is.null,transmission.is.null,clutch_type.is.null,abs_type.is.null,braking_front.is.null,braking_rear.is.null,front_suspension.is.null,rear_suspension.is.null,front_tire.is.null,rear_tire.is.null,kerb_weight_kg.is.null,fuel_capacity_l.is.null,seat_height_mm.is.null,ground_clearance_mm.is.null,lighting.is.null,instrument_cluster.is.null")
      .not("source_url", "is", null)
      .limit(100);

    const candidates = specCandidates ?? [];
    for (let offset = 0; offset < candidates.length; offset += 10) {
      const batch = candidates.slice(offset, offset + 10);
      await Promise.all(batch.map(async (variant) => {
        try {
          const safeUrl = validateSafeSourceUrl(variant.source_url, new URL(variant.source_url).hostname);
          const pagePath = safeUrl.pathname.replace(/\/+$/, "");
          if (!pagePath || pagePath === "/bike-price-in-bd" || pagePath === "/products") return;
          const page = await fetchWithRetry(safeUrl.toString(), null, 1);
          if (!page.ok) return;
          const extracted = extractPublishedSpecs(page.body);
          const patch: Record<string, unknown> = {};
          for (const field of ["max_power", "max_torque", "claimed_mileage_kmpl", "top_speed_kmph", "cooling_system", "fuel_system", "transmission", "clutch_type", "abs_type", "braking_front", "braking_rear", "front_suspension", "rear_suspension", "front_tire", "rear_tire", "lighting", "instrument_cluster"]) {
            if (!variant[field] && extracted[field]) patch[field] = extracted[field];
          }
          const numericFields: Record<string, string> = {
            kerb_weight_kg: "kerb_weight_kg_text",
            fuel_capacity_l: "fuel_capacity_l_text",
            seat_height_mm: "seat_height_mm_text",
            ground_clearance_mm: "ground_clearance_mm_text",
          };
          for (const [field, sourceField] of Object.entries(numericFields)) {
            if (!variant[field] && extracted[sourceField]) {
              const rawValue = extracted[sourceField].match(/[0-9]+(?:\\.[0-9]+)?/)?.[0];
              const value = rawValue ? Number(rawValue) : NaN;
              if (Number.isFinite(value) && value > 0) patch[field] = value;
            }
          }
          if (!variant.displacement_cc && extracted.displacement_cc_text) {
            const rawValue = extracted.displacement_cc_text.match(/[0-9]+(?:\\.[0-9]+)?/)?.[0];
            const value = rawValue ? Number(rawValue) : NaN;
            if (Number.isFinite(value) && value > 0 && value <= 2500) patch.displacement_cc = Math.round(value);
          }
          if (Object.keys(patch).length > 0) {
            patch.updated_at = new Date().toISOString();
            const { error } = await supabase.from("model_variants").update(patch).eq("id", variant.id);
            if (error) throw error;
            specsEnriched++;
            modelsUpdated++;
          }
        } catch {
          // Unsupported, blocked or missing source pages are skipped; no values are guessed.
          return;
        }
      }));
    }
    const finalStatus = errorsCount > 0 ? "partial" : "success";
    await supabase
      .from("pipeline_runs")
      .update({
        status: finalStatus,
        models_checked: modelsChecked,
        models_updated: modelsUpdated,
        prices_updated: pricesUpdated,
        errors_count: errorsCount,
        finished_at: new Date().toISOString(),
      })
      .eq("id", runId);

    return new Response(
      JSON.stringify({ runId, status: finalStatus, modelsChecked, modelsUpdated, pricesUpdated, specsEnriched, errorsCount }),
      { status: 200, headers: { "Content-Type": "application/json" } },
    );
  } catch (err) {
    await supabase
      .from("pipeline_runs")
      .update({
        status: "failed",
        errors_count: errorsCount + 1,
        finished_at: new Date().toISOString(),
      })
      .eq("id", runId);

    return new Response(
      JSON.stringify({ error: err instanceof Error ? err.message : "Pipeline failure" }),
      { status: 500, headers: { "Content-Type": "application/json" } },
    );
  }
});
