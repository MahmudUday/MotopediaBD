// MOTOPEDIA BD — Rate-Limited Community Correction Submission Edge Function
// Allows anonymous users to submit price/spec corrections without accounts,
// while preventing spam and protecting catalog tables via zero direct write access.
import { createClient } from "https://esm.sh/@supabase/supabase-js@2.49.1";

const SUPABASE_URL = Deno.env.get("SUPABASE_URL") ?? "";
const SUPABASE_SERVICE_ROLE_KEY = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? "";

const ALLOWED_FIELDS = new Set([
  "price_bdt",
  "availability_status",
  "max_power",
  "max_torque",
  "abs_type",
  "fuel_capacity_l",
  "kerb_weight_kg",
  "claimed_mileage_kmpl",
  "other",
]);

async function sha256Hex(input: string): Promise<string> {
  const encoded = new TextEncoder().encode(input);
  const hashBuffer = await crypto.subtle.digest("SHA-256", encoded);
  return Array.from(new Uint8Array(hashBuffer))
    .map((b) => b.toString(16).padStart(2, "0"))
    .join("");
}

Deno.serve(async (req) => {
  if (req.method !== "POST") {
    return new Response(JSON.stringify({ error: "Method not allowed" }), { status: 405 });
  }

  try {
    const body = await req.json();
    const modelId = String(body.model_id ?? "").trim();
    const variantId = body.variant_id ? String(body.variant_id).trim() : null;
    const fieldName = String(body.field_name ?? "").trim();
    const currentValue = body.current_value ? String(body.current_value).slice(0, 120) : null;
    const suggestedValue = String(body.suggested_value ?? "").trim().slice(0, 200);
    const evidenceUrlRaw = body.evidence_url ? String(body.evidence_url).trim() : null;
    const notes = body.notes ? String(body.notes).trim().slice(0, 500) : null;
    const deviceId = String(body.device_id ?? "anonymous").slice(0, 80);

    if (!modelId || !suggestedValue || !ALLOWED_FIELDS.has(fieldName)) {
      return new Response(JSON.stringify({ error: "Invalid submission payload" }), { status: 400 });
    }

    if (evidenceUrlRaw) {
      const parsed = new URL(evidenceUrlRaw);
      if (parsed.protocol !== "https:") {
        return new Response(JSON.stringify({ error: "Evidence URL must use https://" }), { status: 400 });
      }
    }

    const clientIp = req.headers.get("x-forwarded-for")?.split(",")[0]?.trim() ?? "unknown";
    const submitterHash = await sha256Hex(`${clientIp}:${deviceId}`);

    const supabase = createClient(SUPABASE_URL, SUPABASE_SERVICE_ROLE_KEY);

    const { data: model, error: modelError } = await supabase
      .from("models").select("id").eq("id", modelId).maybeSingle();
    if (modelError) throw new Error("Could not validate selected motorcycle.");
    if (!model) return new Response(JSON.stringify({ error: "Motorcycle not found." }), { status: 404 });

    if (variantId) {
      const { data: variant, error: variantError } = await supabase
        .from("model_variants").select("id").eq("id", variantId).eq("model_id", modelId).maybeSingle();
      if (variantError) throw new Error("Could not validate selected variant.");
      if (!variant) return new Response(JSON.stringify({ error: "Variant does not belong to the selected motorcycle." }), { status: 400 });
    }

    // Atomic database-side sliding-window limit prevents concurrent requests racing past the cap.
    const { data: allowed, error: limitError } = await supabase
      .rpc("consume_correction_rate_limit", { p_submitter_hash: submitterHash });
    if (limitError) throw new Error("Correction rate limiter is temporarily unavailable.");
    if (allowed !== true) {
      return new Response(
        JSON.stringify({ error: "Rate limit exceeded. Maximum 5 correction submissions per hour." }),
        { status: 429 },
      );
    }

    const { error: insertErr } = await supabase.from("community_corrections").insert({
      model_id: modelId,
      variant_id: variantId,
      field_name: fieldName,
      current_value: currentValue,
      suggested_value: suggestedValue,
      evidence_url: evidenceUrlRaw,
      notes,
      submitter_hash: submitterHash,
      status: "pending_auto_verify",
    });

    if (insertErr) {
      return new Response(JSON.stringify({ error: "Could not save correction" }), { status: 400 });
    }

    return new Response(
      JSON.stringify({ accepted: true, status: "pending_auto_verify" }),
      { status: 201, headers: { "Content-Type": "application/json" } },
    );
  } catch (err) {
    return new Response(
      JSON.stringify({ error: err instanceof Error ? err.message : "Bad request" }),
      { status: 400 },
    );
  }
});
