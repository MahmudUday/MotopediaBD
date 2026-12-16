#!/usr/bin/env node
/**
 * MOTOPEDIA BD — Idempotent Database Seed & Import Script
 * Reads app/src/main/assets/seed/bd_motorcycles_seed.json and upserts into Supabase PostgreSQL.
 * Usage: SUPABASE_URL=... SUPABASE_SERVICE_ROLE_KEY=... node supabase/seed/seed_database.mjs
 */
import fs from "node:fs";
import path from "node:path";

const SUPABASE_URL = process.env.SUPABASE_URL;
const SERVICE_KEY = process.env.SUPABASE_SERVICE_ROLE_KEY;

if (!SUPABASE_URL || !SERVICE_KEY) {
  console.error("Missing SUPABASE_URL or SUPABASE_SERVICE_ROLE_KEY environment variables.");
  process.exit(1);
}

const seedPath = path.resolve(process.cwd(), "app/src/main/assets/seed/bd_motorcycles_seed.json");
const seed = JSON.parse(fs.readFileSync(seedPath, "utf8"));

async function upsertTable(table, rows, onConflict = "id", prefer = "resolution=ignore-duplicates,return=minimal") {
  if (!rows || rows.length === 0) return;
  const url = `${SUPABASE_URL.replace(/\/$/, "")}/rest/v1/${table}?on_conflict=${onConflict}`;
  const res = await fetch(url, {
    method: "POST",
    headers: {
      apikey: SERVICE_KEY,
      Authorization: `Bearer ${SERVICE_KEY}`,
      "Content-Type": "application/json",
      Prefer: prefer,
    },
    body: JSON.stringify(rows),
  });
  if (!res.ok) {
    const errText = await res.text();
    throw new Error(`Upsert failed for ${table}: HTTP ${res.status} — ${errText}`);
  }
  console.log(`Inserted missing rows from ${rows.length} seed records into ${table}`);
}

async function main() {
  await upsertTable("brands", seed.brands);
  await upsertTable("models", seed.models);
  await upsertTable("model_variants", seed.variants);
  // Image rows are populated by the permission-checked image pipeline. Never overwrite existing\n  // approved URLs, license metadata, or attribution with seed placeholders during redeploys.\n  await upsertTable("model_images", seed.images, "id", "resolution=ignore-duplicates,return=minimal");
  await upsertTable("price_history", seed.priceHistory, "id");
  await upsertTable("news_articles", seed.news);
  await upsertTable("showrooms", seed.showrooms);
  await upsertTable("guides", seed.guides);
  await upsertTable("encyclopedia_entries", seed.encyclopedia);
  console.log("MOTOPEDIA BD seed sync completed successfully.");
}

main().catch((err) => {
  console.error(err);
  process.exit(1);
});
