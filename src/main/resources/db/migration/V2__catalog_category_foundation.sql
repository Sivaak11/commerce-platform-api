-- Milestone 1: Hierarchical Categories, Curated 5,000-Product Catalog, Variants, Pricing & Inventory

CREATE TABLE IF NOT EXISTS catalog_schema.product_category (
    category_id VARCHAR(60) PRIMARY KEY,
    parent_category_id VARCHAR(60) REFERENCES catalog_schema.product_category(category_id),
    category_name VARCHAR(160) NOT NULL,
    slug VARCHAR(180) NOT NULL,
    description TEXT,
    image_url VARCHAR(1000),
    category_level INTEGER NOT NULL,
    display_order INTEGER NOT NULL DEFAULT 0,
    trail_ids VARCHAR(500) NOT NULL,
    trail_names VARCHAR(1000) NOT NULL,
    direct_product_count INTEGER NOT NULL DEFAULT 0,
    product_count INTEGER NOT NULL DEFAULT 0,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_stamp TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    last_updated_stamp TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_cat_parent ON catalog_schema.product_category (parent_category_id);
CREATE INDEX IF NOT EXISTS idx_cat_slug ON catalog_schema.product_category (slug);
CREATE INDEX IF NOT EXISTS idx_cat_level ON catalog_schema.product_category (category_level, display_order);

CREATE TABLE IF NOT EXISTS catalog_schema.storefront_product (
    product_id VARCHAR(40) PRIMARY KEY REFERENCES catalog_schema.product(product_id),
    sku_code VARCHAR(100) NOT NULL,
    product_name VARCHAR(300) NOT NULL,
    brand_id VARCHAR(60),
    brand_name VARCHAR(160) NOT NULL,
    primary_category_id VARCHAR(60) NOT NULL REFERENCES catalog_schema.product_category(category_id),
    category_trail_ids VARCHAR(500) NOT NULL,
    category_trail_names VARCHAR(1000) NOT NULL,
    description TEXT,
    long_description TEXT,
    primary_image_url VARCHAR(1000) NOT NULL,
    thumbnail_image_url VARCHAR(1000),
    base_price NUMERIC(18,2) NOT NULL,
    min_price NUMERIC(18,2) NOT NULL,
    max_price NUMERIC(18,2) NOT NULL,
    currency VARCHAR(10) NOT NULL DEFAULT 'INR',
    price_source VARCHAR(60) NOT NULL,
    variant_count INTEGER NOT NULL DEFAULT 1,
    total_stock INTEGER NOT NULL DEFAULT 0,
    featured_rank INTEGER NOT NULL DEFAULT 0,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_stamp TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    last_updated_stamp TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_sf_primary_cat ON catalog_schema.storefront_product (primary_category_id);
CREATE INDEX IF NOT EXISTS idx_sf_brand ON catalog_schema.storefront_product (brand_name);
CREATE INDEX IF NOT EXISTS idx_sf_price ON catalog_schema.storefront_product (base_price);
CREATE INDEX IF NOT EXISTS idx_sf_featured ON catalog_schema.storefront_product (featured_rank DESC, product_id ASC);
CREATE INDEX IF NOT EXISTS idx_sf_active ON catalog_schema.storefront_product (is_active);

CREATE TABLE IF NOT EXISTS catalog_schema.product_category_member (
    product_id VARCHAR(40) NOT NULL REFERENCES catalog_schema.storefront_product(product_id),
    product_category_id VARCHAR(60) NOT NULL REFERENCES catalog_schema.product_category(category_id),
    is_primary BOOLEAN NOT NULL DEFAULT FALSE,
    display_order INTEGER NOT NULL DEFAULT 0,
    CONSTRAINT pk_product_category_member PRIMARY KEY (product_id, product_category_id)
);

CREATE INDEX IF NOT EXISTS idx_pcm_category ON catalog_schema.product_category_member (product_category_id, product_id);

CREATE TABLE IF NOT EXISTS catalog_schema.product_variant (
    variant_product_id VARCHAR(40) PRIMARY KEY REFERENCES catalog_schema.product(product_id),
    parent_product_id VARCHAR(40) NOT NULL REFERENCES catalog_schema.storefront_product(product_id),
    sku_code VARCHAR(160) NOT NULL,
    variant_name VARCHAR(300) NOT NULL,
    color VARCHAR(100),
    color_family VARCHAR(80),
    color_code_id VARCHAR(40),
    swatch_url VARCHAR(1000),
    size VARCHAR(60),
    size_width VARCHAR(40),
    small_image_url VARCHAR(1000),
    medium_image_url VARCHAR(1000),
    unit_price NUMERIC(18,2) NOT NULL,
    currency VARCHAR(10) NOT NULL DEFAULT 'INR',
    stock_qty INTEGER NOT NULL DEFAULT 0,
    is_active BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE INDEX IF NOT EXISTS idx_pv_parent ON catalog_schema.product_variant (parent_product_id);
CREATE INDEX IF NOT EXISTS idx_pv_color_family ON catalog_schema.product_variant (color_family);
CREATE INDEX IF NOT EXISTS idx_pv_size ON catalog_schema.product_variant (size);
CREATE INDEX IF NOT EXISTS idx_pv_parent_color_size ON catalog_schema.product_variant (parent_product_id, color_family, size);

CREATE TABLE IF NOT EXISTS main_schema.product_price (
    product_id VARCHAR(40) PRIMARY KEY REFERENCES catalog_schema.product(product_id),
    currency VARCHAR(10) NOT NULL DEFAULT 'INR',
    list_price NUMERIC(18,2) NOT NULL,
    unit_price NUMERIC(18,2) NOT NULL,
    price_source VARCHAR(60),
    created_stamp TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    last_updated_stamp TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS main_schema.inventory_items (
    product_id VARCHAR(40) PRIMARY KEY REFERENCES catalog_schema.product(product_id),
    available_qty INTEGER NOT NULL DEFAULT 0,
    reserved_qty INTEGER NOT NULL DEFAULT 0,
    version BIGINT NOT NULL DEFAULT 0,
    last_updated_stamp TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);
