-- Permission-gated automatic motorcycle image discovery and storage.
ALTER TABLE public.source_monitors
  ADD COLUMN IF NOT EXISTS image_reuse_allowed BOOLEAN NOT NULL DEFAULT FALSE,
  ADD COLUMN IF NOT EXISTS image_license TEXT,
  ADD COLUMN IF NOT EXISTS image_permission_url TEXT;

ALTER TABLE public.model_images
  ADD COLUMN IF NOT EXISTS original_image_url TEXT,
  ADD COLUMN IF NOT EXISTS credit_name TEXT,
  ADD COLUMN IF NOT EXISTS content_license TEXT,
  ADD COLUMN IF NOT EXISTS permission_url TEXT,
  ADD COLUMN IF NOT EXISTS reuse_allowed BOOLEAN NOT NULL DEFAULT FALSE,
  ADD COLUMN IF NOT EXISTS discovered_at TIMESTAMPTZ;

COMMENT ON COLUMN public.source_monitors.image_reuse_allowed IS
  'Must remain false unless the publisher/manufacturer explicitly permits image downloading, storage and republication in MOTOPEDIA BD.';
COMMENT ON COLUMN public.model_images.original_image_url IS
  'Original image URL discovered from the permitted official model page; not the app delivery URL.';
COMMENT ON COLUMN public.model_images.reuse_allowed IS
  'True only after source-level image reuse permission, license and permission evidence have been verified.';

-- Existing image rows are placeholders and remain non-reusable until permission is documented.
UPDATE public.model_images
SET reuse_allowed = FALSE,
    original_image_url = NULL,
    content_license = NULL,
    permission_url = NULL;
