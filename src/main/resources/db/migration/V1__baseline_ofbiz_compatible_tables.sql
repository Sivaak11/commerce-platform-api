-- Baseline OFBiz-compatible schema tables.
-- Safe and idempotent on restored commerce_db (IF NOT EXISTS preserves all existing rows & IDs)
-- and enables clean Flyway initialization on empty H2 / Testcontainers PostgreSQL instances.

CREATE SCHEMA IF NOT EXISTS main_schema;
CREATE SCHEMA IF NOT EXISTS catalog_schema;

CREATE TABLE IF NOT EXISTS catalog_schema.product (
    product_id VARCHAR(40) NOT NULL,
    product_type_id VARCHAR(40),
    primary_product_category_id VARCHAR(40),
    internal_name VARCHAR(255),
    brand_name VARCHAR(100),
    product_name VARCHAR(255),
    description VARCHAR(255),
    long_description TEXT,
    small_image_url VARCHAR(2000),
    medium_image_url VARCHAR(2000),
    large_image_url VARCHAR(2000),
    is_virtual CHAR(1),
    is_variant CHAR(1),
    created_stamp TIMESTAMP WITH TIME ZONE,
    last_updated_stamp TIMESTAMP WITH TIME ZONE,
    CONSTRAINT pk_product PRIMARY KEY (product_id)
);

CREATE TABLE IF NOT EXISTS main_schema.party (
    party_id VARCHAR(40) NOT NULL,
    party_type_id VARCHAR(40),
    external_id VARCHAR(40),
    preferred_currency_uom_id VARCHAR(40),
    description TEXT,
    status_id VARCHAR(40),
    created_by_user_login VARCHAR(255),
    last_modified_by_user_login VARCHAR(255),
    created_stamp TIMESTAMP WITH TIME ZONE,
    last_updated_stamp TIMESTAMP WITH TIME ZONE,
    CONSTRAINT pk_party PRIMARY KEY (party_id)
);

CREATE TABLE IF NOT EXISTS main_schema.user_login (
    user_login_id VARCHAR(255) NOT NULL,
    current_password VARCHAR(255),
    password_hint VARCHAR(255),
    is_system CHAR(1),
    enabled CHAR(1),
    has_logged_out CHAR(1),
    party_id VARCHAR(40),
    created_stamp TIMESTAMP WITH TIME ZONE,
    last_updated_stamp TIMESTAMP WITH TIME ZONE,
    CONSTRAINT pk_user_login PRIMARY KEY (user_login_id)
);

CREATE TABLE IF NOT EXISTS main_schema.payment_gateway_razor_pay (
    payment_gateway_config_id VARCHAR(60) NOT NULL,
    api_environment VARCHAR(60) NOT NULL,
    confirm_url VARCHAR(2000),
    create_order_url VARCHAR(2000),
    error_url VARCHAR(2000),
    fetch_payments_for_an_order VARCHAR(2000),
    return_url VARCHAR(2000),
    cancel_url VARCHAR(2000),
    company_name VARCHAR(255),
    description VARCHAR(255),
    company_logo_url VARCHAR(2000),
    key_id VARCHAR(3000),
    secret_key VARCHAR(4000),
    last_updated_stamp TIMESTAMP WITH TIME ZONE,
    created_stamp TIMESTAMP WITH TIME ZONE,
    CONSTRAINT pk_payment_gateway_razor_pay PRIMARY KEY (payment_gateway_config_id, api_environment)
);

CREATE TABLE IF NOT EXISTS main_schema.razor_pay_payment_details (
    order_id VARCHAR(60) NOT NULL,
    razor_pay_order_id VARCHAR(60),
    razor_pay_payment_id VARCHAR(60),
    order_amount NUMERIC(18,2),
    currency VARCHAR(60),
    status VARCHAR(60),
    payment_method VARCHAR(60),
    international VARCHAR(60),
    is_captured VARCHAR(60),
    email_id VARCHAR(255),
    contact_number VARCHAR(60),
    payment_time TIMESTAMP WITH TIME ZONE,
    last_updated_stamp TIMESTAMP WITH TIME ZONE,
    created_stamp TIMESTAMP WITH TIME ZONE,
    CONSTRAINT pk_razor_pay_payment_details PRIMARY KEY (order_id)
);
