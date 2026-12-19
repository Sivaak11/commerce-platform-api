-- Replace legacy OFBiz product catalog with clean Hugging Face retail catalog

DO $$
DECLARE
    r RECORD;
BEGIN
    FOR r IN (
        SELECT tc.table_schema, tc.table_name, tc.constraint_name
        FROM information_schema.table_constraints tc
        JOIN information_schema.constraint_column_usage ccu
          ON tc.constraint_name = ccu.constraint_name
         AND tc.table_schema = ccu.table_schema
        WHERE tc.constraint_type = 'FOREIGN KEY'
          AND ccu.table_schema = 'catalog_schema'
          AND ccu.table_name = 'product'
    ) LOOP
        EXECUTE format('ALTER TABLE %I.%I DROP CONSTRAINT IF EXISTS %I', r.table_schema, r.table_name, r.constraint_name);
    END LOOP;
END $$;

TRUNCATE TABLE
    main_schema.shopping_cart_item,
    main_schema.shopping_cart,
    main_schema.wishlist_item,
    main_schema.order_items,
    main_schema.orders,
    catalog_schema.product_category_member,
    catalog_schema.product_variant,
    catalog_schema.storefront_product,
    catalog_schema.product_category,
    main_schema.product_price,
    main_schema.inventory_items,
    catalog_schema.product
CASCADE;

UPDATE main_schema.payment_gateway_razor_pay
SET company_name = 'NovaMart Commerce',
    description = 'Fashion & Lifestyle Order',
    confirm_url = NULL,
    create_order_url = NULL,
    error_url = NULL,
    fetch_payments_for_an_order = NULL,
    return_url = NULL,
    cancel_url = NULL,
    company_logo_url = NULL,
    last_updated_stamp = CURRENT_TIMESTAMP;
