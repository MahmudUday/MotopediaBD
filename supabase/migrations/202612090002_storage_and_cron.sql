-- MOTOPEDIA BD — Supabase Storage Bucket & Seed Source Monitors
-- Bucket for verified official manufacturer/distributor motorcycle images

INSERT INTO storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
VALUES (
    'official-bike-images',
    'official-bike-images',
    TRUE,
    5242880,
    ARRAY['image/jpeg', 'image/png', 'image/webp']
)
ON CONFLICT (id) DO NOTHING;

DROP POLICY IF EXISTS "Public read official bike images" ON storage.objects;
CREATE POLICY "Public read official bike images"
ON storage.objects FOR SELECT
TO anon, authenticated
USING (bucket_id = 'official-bike-images');

-- Authorized Bangladesh motorcycle sources for automated daily monitoring
INSERT INTO public.source_monitors (source_name, source_type, feed_url, allowed_domain, is_enabled)
VALUES
    ('BikeBD News RSS', 'rss', 'https://www.bikebd.com/feed', 'www.bikebd.com', TRUE),
    ('ACI Motors Yamaha BD', 'distributor_page', 'https://www.acimotors-bd.com/products/yamaha-motorcycle', 'www.acimotors-bd.com', TRUE),
    ('Bangladesh Honda Private Ltd', 'distributor_page', 'https://www.bdhonda.com/', 'www.bdhonda.com', TRUE),
    ('Rancon Motorbikes Suzuki BD', 'distributor_page', 'https://www.suzuki.com.bd/', 'www.suzuki.com.bd', TRUE),
    ('Uttara Motors Bajaj BD', 'distributor_page', 'https://bangladesh.globalbajaj.com/', 'bangladesh.globalbajaj.com', TRUE),
    ('TVS Auto Bangladesh', 'distributor_page', 'https://www.tvsabl.com/', 'www.tvsabl.com', TRUE),
    ('Niloy Hero Bangladesh', 'distributor_page', 'https://www.heromotocorp.com/en-bd/', 'www.heromotocorp.com', TRUE),
    ('IFAD Motors Royal Enfield BD', 'distributor_page', 'https://www.royalenfield.com/bd/en/home/', 'www.royalenfield.com', TRUE)
ON CONFLICT (source_name) DO NOTHING;
