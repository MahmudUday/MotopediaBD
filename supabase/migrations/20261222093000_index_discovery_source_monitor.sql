-- Improve delete/update performance for monitored discovery sources.
-- The source_monitor_id foreign key is nullable, so a normal btree index is sufficient.
CREATE INDEX IF NOT EXISTS idx_catalog_discovery_candidates_source_monitor_id
  ON public.catalog_discovery_candidates (source_monitor_id);
