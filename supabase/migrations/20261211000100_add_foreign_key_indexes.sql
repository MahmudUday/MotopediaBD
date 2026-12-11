-- Cover foreign-key lookups used by sync, correction review and showroom filtering.
create index if not exists idx_community_corrections_model_id on public.community_corrections(model_id);
create index if not exists idx_community_corrections_variant_id on public.community_corrections(variant_id);
create index if not exists idx_model_images_variant_id on public.model_images(variant_id);
create index if not exists idx_pipeline_errors_run_id on public.pipeline_errors(run_id);
create index if not exists idx_showrooms_brand_id on public.showrooms(brand_id);
