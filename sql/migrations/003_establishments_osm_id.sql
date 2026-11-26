-- Needed by the OpenStreetMap search: imported places carry their OSM id so
-- repeated searches reuse the same row (and therefore the same id for favorites).
-- Run this in the Supabase SQL Editor before deploying the new backend.
ALTER TABLE public.establishments ADD COLUMN IF NOT EXISTS osm_id TEXT;

CREATE UNIQUE INDEX IF NOT EXISTS ux_establishments_osm_id
    ON public.establishments (osm_id)
    WHERE osm_id IS NOT NULL;
