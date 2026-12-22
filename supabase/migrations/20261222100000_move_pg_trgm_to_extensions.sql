-- Keep the pg_trgm extension out of the exposed public schema.
-- The extension is relocatable and the extensions schema already exists.
ALTER EXTENSION pg_trgm SET SCHEMA extensions;
