-- PostgreSQL-specific trigram GIN indexes for sub-10ms catalog text search fallback
CREATE EXTENSION IF NOT EXISTS pg_trgm;

CREATE INDEX IF NOT EXISTS idx_sf_product_name_trgm
    ON catalog_schema.storefront_product USING gin (LOWER(product_name) gin_trgm_ops);

CREATE INDEX IF NOT EXISTS idx_sf_brand_name_trgm
    ON catalog_schema.storefront_product USING gin (LOWER(brand_name) gin_trgm_ops);

CREATE INDEX IF NOT EXISTS idx_sf_trail_ids_trgm
    ON catalog_schema.storefront_product USING gin (category_trail_ids gin_trgm_ops);
