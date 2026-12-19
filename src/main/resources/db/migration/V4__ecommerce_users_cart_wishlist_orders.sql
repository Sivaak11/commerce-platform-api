-- Milestone 3-6: Customer Profile, Address Book, Persistent Cart, Wishlist, Orders, Outbox & Idempotency

CREATE TABLE IF NOT EXISTS main_schema.customer_profile (
    party_id VARCHAR(40) PRIMARY KEY REFERENCES main_schema.party(party_id),
    user_login_id VARCHAR(255) NOT NULL UNIQUE,
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100),
    email VARCHAR(255) NOT NULL,
    phone VARCHAR(40),
    created_stamp TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    last_updated_stamp TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS main_schema.customer_address (
    address_id VARCHAR(60) PRIMARY KEY,
    party_id VARCHAR(40) NOT NULL REFERENCES main_schema.party(party_id),
    label VARCHAR(60),
    full_name VARCHAR(160) NOT NULL,
    phone VARCHAR(40) NOT NULL,
    address_line1 VARCHAR(255) NOT NULL,
    address_line2 VARCHAR(255),
    city VARCHAR(100) NOT NULL,
    state VARCHAR(100) NOT NULL,
    postal_code VARCHAR(20) NOT NULL,
    country VARCHAR(80) NOT NULL DEFAULT 'India',
    is_default BOOLEAN NOT NULL DEFAULT FALSE,
    created_stamp TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    last_updated_stamp TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_addr_party ON main_schema.customer_address (party_id);

CREATE TABLE IF NOT EXISTS main_schema.shopping_cart (
    cart_id VARCHAR(120) PRIMARY KEY,
    owner_type VARCHAR(20) NOT NULL,
    user_login_id VARCHAR(255),
    guest_session_id VARCHAR(120),
    currency VARCHAR(10) NOT NULL DEFAULT 'INR',
    created_stamp TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    last_updated_stamp TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS main_schema.shopping_cart_item (
    cart_item_id VARCHAR(80) PRIMARY KEY,
    cart_id VARCHAR(120) NOT NULL REFERENCES main_schema.shopping_cart(cart_id) ON DELETE CASCADE,
    product_id VARCHAR(40) NOT NULL,
    variant_product_id VARCHAR(40),
    color VARCHAR(100),
    size VARCHAR(60),
    quantity INTEGER NOT NULL,
    unit_price NUMERIC(18,2) NOT NULL,
    created_stamp TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    last_updated_stamp TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_sci_cart ON main_schema.shopping_cart_item (cart_id);

CREATE TABLE IF NOT EXISTS main_schema.wishlist_item (
    wishlist_item_id VARCHAR(80) PRIMARY KEY,
    user_login_id VARCHAR(255) NOT NULL,
    party_id VARCHAR(40) NOT NULL REFERENCES main_schema.party(party_id),
    product_id VARCHAR(40) NOT NULL REFERENCES catalog_schema.storefront_product(product_id),
    variant_product_id VARCHAR(40),
    created_stamp TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_wishlist_user_prod UNIQUE (user_login_id, product_id)
);

CREATE INDEX IF NOT EXISTS idx_wishlist_user ON main_schema.wishlist_item (user_login_id);

CREATE TABLE IF NOT EXISTS main_schema.orders (
    order_id VARCHAR(60) PRIMARY KEY,
    user_login_id VARCHAR(255) NOT NULL,
    party_id VARCHAR(40) NOT NULL,
    status VARCHAR(40) NOT NULL,
    payment_method VARCHAR(40) NOT NULL,
    payment_status VARCHAR(40) NOT NULL,
    currency VARCHAR(10) NOT NULL DEFAULT 'INR',
    subtotal NUMERIC(18,2) NOT NULL,
    tax_amount NUMERIC(18,2) NOT NULL,
    shipping_amount NUMERIC(18,2) NOT NULL,
    total_amount NUMERIC(18,2) NOT NULL,
    shipping_name VARCHAR(160) NOT NULL,
    shipping_email VARCHAR(255) NOT NULL,
    shipping_phone VARCHAR(40) NOT NULL,
    shipping_address_line1 VARCHAR(255) NOT NULL,
    shipping_address_line2 VARCHAR(255),
    shipping_city VARCHAR(100) NOT NULL,
    shipping_state VARCHAR(100) NOT NULL,
    shipping_postal_code VARCHAR(20) NOT NULL,
    shipping_country VARCHAR(80) NOT NULL DEFAULT 'India',
    razorpay_order_id VARCHAR(80),
    razorpay_payment_id VARCHAR(80),
    version BIGINT NOT NULL DEFAULT 0,
    created_stamp TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    last_updated_stamp TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_orders_user ON main_schema.orders (user_login_id, created_stamp DESC);
CREATE INDEX IF NOT EXISTS idx_orders_rzp_order ON main_schema.orders (razorpay_order_id);

CREATE TABLE IF NOT EXISTS main_schema.order_items (
    order_item_id VARCHAR(80) PRIMARY KEY,
    order_id VARCHAR(60) NOT NULL REFERENCES main_schema.orders(order_id) ON DELETE CASCADE,
    product_id VARCHAR(40) NOT NULL,
    variant_product_id VARCHAR(40),
    sku_code VARCHAR(160),
    product_name VARCHAR(300) NOT NULL,
    brand_name VARCHAR(160),
    color VARCHAR(100),
    size VARCHAR(60),
    image_url VARCHAR(1000),
    quantity INTEGER NOT NULL,
    unit_price NUMERIC(18,2) NOT NULL,
    line_total NUMERIC(18,2) NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_order_items_order ON main_schema.order_items (order_id);

CREATE TABLE IF NOT EXISTS main_schema.processed_events (
    event_id VARCHAR(120) PRIMARY KEY,
    event_type VARCHAR(80) NOT NULL,
    processed_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS main_schema.outbox_events (
    event_id VARCHAR(80) PRIMARY KEY,
    aggregate_type VARCHAR(60) NOT NULL,
    aggregate_id VARCHAR(80) NOT NULL,
    event_type VARCHAR(80) NOT NULL,
    payload TEXT NOT NULL,
    published BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    published_at TIMESTAMP WITH TIME ZONE
);
