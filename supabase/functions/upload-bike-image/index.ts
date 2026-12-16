import "jsr:@supabase/functions-js/edge-runtime.d.ts";
import { createClient } from "npm:@supabase/supabase-js@2";

const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type, x-bike-image-pin, x-validate-only",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
};

function json(body: Record<string, unknown>, status = 200) {
  return new Response(JSON.stringify(body), {
    status,
    headers: { ...corsHeaders, "Content-Type": "application/json" },
  });
}

Deno.serve(async (req: Request) => {
  if (req.method === "OPTIONS") return new Response("ok", { headers: corsHeaders });
  if (req.method !== "POST") return json({ error: "Method not allowed" }, 405);

  const expectedPin = Deno.env.get("BIKE_IMAGE_UPLOAD_PIN") ?? "";
  const suppliedPin = req.headers.get("x-bike-image-pin") ?? "";
  if (expectedPin.length < 8 || suppliedPin !== expectedPin) {
    return json({ error: "Invalid image manager PIN or server PIN is not configured." }, 401);
  }
  if (req.headers.get("x-validate-only") === "true") {
    return json({ success: true, pin_valid: true });
  }

  const supabaseUrl = Deno.env.get("SUPABASE_URL");
  const serviceKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY");
  if (!supabaseUrl || !serviceKey) return json({ error: "Server storage configuration is missing." }, 500);

  let form: FormData;
  try {
    form = await req.formData();
  } catch {
    return json({ error: "Invalid multipart upload." }, 400);
  }

  const modelId = String(form.get("model_id") ?? "").trim();
  const image = form.get("image");
  if (!/^[a-z0-9-]{2,100}$/i.test(modelId)) return json({ error: "Invalid bike selection." }, 400);
  if (!(image instanceof File)) return json({ error: "Please select an image file." }, 400);
  if (!["image/jpeg", "image/png", "image/webp"].includes(image.type)) {
    return json({ error: "Only JPG, PNG or WebP images are supported." }, 415);
  }
  if (image.size < 1 || image.size > 5 * 1024 * 1024) {
    return json({ error: "Image must be smaller than 5 MB." }, 413);
  }

  const supabase = createClient(supabaseUrl, serviceKey, {
    auth: { persistSession: false, autoRefreshToken: false },
  });
  const { data: model, error: modelError } = await supabase
    .from("models").select("id").eq("id", modelId).maybeSingle();
  if (modelError || !model) return json({ error: "Selected bike was not found in the cloud database." }, 404);

  const extension = image.type === "image/png" ? "png" : image.type === "image/webp" ? "webp" : "jpg";
  const storagePath = `${modelId}/manual-${Date.now()}-${crypto.randomUUID()}.${extension}`;
  const bytes = new Uint8Array(await image.arrayBuffer());
  const { error: uploadError } = await supabase.storage
    .from("official-bike-images")
    .upload(storagePath, bytes, { contentType: image.type, upsert: false });
  if (uploadError) return json({ error: `Storage upload failed: ${uploadError.message}` }, 502);

  const { data: publicData } = supabase.storage.from("official-bike-images").getPublicUrl(storagePath);
  const now = new Date().toISOString();
  const { error: insertError } = await supabase.from("model_images").insert({
    id: `manual-${crypto.randomUUID()}`,
    model_id: modelId,
    storage_path: storagePath,
    image_url: publicData.publicUrl,
    source_name: "Manual user upload",
    source_url: null,
    permission_status: "pending_verification",
    verification_status: "unverified",
    verified_at: now,
    sort_order: -100,
    original_image_url: null,
    credit_name: "User uploaded",
    content_license: "User-provided image; no reuse permission outside this app is asserted",
    permission_url: null,
    reuse_allowed: false,
    discovered_at: now,
  });

  if (insertError) {
    await supabase.storage.from("official-bike-images").remove([storagePath]);
    return json({ error: `Database update failed: ${insertError.message}` }, 502);
  }

  return json({ success: true, model_id: modelId, image_url: publicData.publicUrl });
});
