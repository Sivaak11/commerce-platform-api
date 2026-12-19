-- Drop any cross-schema foreign keys referencing catalog_schema.product (such as main_schema.product_price and main_schema.inventory_items)

DO $$
DECLARE
    r RECORD;
BEGIN
    FOR r IN (
        SELECT tc.table_schema, tc.table_name, tc.constraint_name
        FROM information_schema.table_constraints tc
        JOIN information_schema.constraint_column_usage ccu
          ON tc.constraint_name = ccu.constraint_name
        WHERE tc.constraint_type = 'FOREIGN KEY'
          AND ccu.table_schema = 'catalog_schema'
          AND ccu.table_name = 'product'
    ) LOOP
        EXECUTE format('ALTER TABLE %I.%I DROP CONSTRAINT IF EXISTS %I', r.table_schema, r.table_name, r.constraint_name);
    END LOOP;
END $$;

ALTER TABLE main_schema.product_price DROP CONSTRAINT IF EXISTS product_price_product_id_fkey;
ALTER TABLE main_schema.inventory_items DROP CONSTRAINT IF EXISTS inventory_items_product_id_fkey;
