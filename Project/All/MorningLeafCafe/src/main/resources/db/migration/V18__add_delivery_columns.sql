-- =====================================================================
-- Idempotent delivery columns for branches & orders (missing V12 from PR #41)
-- =====================================================================

IF COL_LENGTH('branches', 'latitude') IS NULL
    ALTER TABLE branches ADD latitude DECIMAL(9,6) NULL;

IF COL_LENGTH('branches', 'longitude') IS NULL
    ALTER TABLE branches ADD longitude DECIMAL(9,6) NULL;

IF COL_LENGTH('branches', 'delivery_enabled') IS NULL
    ALTER TABLE branches ADD delivery_enabled BIT NOT NULL CONSTRAINT df_branches_delivery_enabled DEFAULT 0;

IF COL_LENGTH('branches', 'delivery_radius_km') IS NULL
    ALTER TABLE branches ADD delivery_radius_km DECIMAL(5,2) NOT NULL CONSTRAINT df_branches_delivery_radius DEFAULT 5.00;

IF COL_LENGTH('branches', 'delivery_fee') IS NULL
    ALTER TABLE branches ADD delivery_fee DECIMAL(12,2) NOT NULL CONSTRAINT df_branches_delivery_fee DEFAULT 15000.00;

IF COL_LENGTH('orders', 'fulfillment_type') IS NULL
    ALTER TABLE orders ADD fulfillment_type NVARCHAR(20) NOT NULL CONSTRAINT df_orders_fulfillment_type DEFAULT 'PICKUP';

IF COL_LENGTH('orders', 'recipient_name') IS NULL
    ALTER TABLE orders ADD recipient_name NVARCHAR(100) NULL;

IF COL_LENGTH('orders', 'recipient_phone') IS NULL
    ALTER TABLE orders ADD recipient_phone NVARCHAR(20) NULL;

IF COL_LENGTH('orders', 'delivery_address') IS NULL
    ALTER TABLE orders ADD delivery_address NVARCHAR(255) NULL;

IF COL_LENGTH('orders', 'delivery_lat') IS NULL
    ALTER TABLE orders ADD delivery_lat DECIMAL(9,6) NULL;

IF COL_LENGTH('orders', 'delivery_lng') IS NULL
    ALTER TABLE orders ADD delivery_lng DECIMAL(9,6) NULL;

IF COL_LENGTH('orders', 'delivery_distance_km') IS NULL
    ALTER TABLE orders ADD delivery_distance_km DECIMAL(6,2) NULL;

IF COL_LENGTH('orders', 'delivery_fee') IS NULL
    ALTER TABLE orders ADD delivery_fee DECIMAL(12,2) NOT NULL CONSTRAINT df_orders_delivery_fee DEFAULT 0.00;

IF COL_LENGTH('orders', 'out_for_delivery_at') IS NULL
    ALTER TABLE orders ADD out_for_delivery_at DATETIME2 NULL;

IF COL_LENGTH('orders', 'delivered_at') IS NULL
    ALTER TABLE orders ADD delivered_at DATETIME2 NULL;
