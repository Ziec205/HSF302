-- Completes the delivery schema (V18 only added the columns). Safe to run on any database:
-- every step checks first, so it also works where an older V12 already did part of it.

-- 1) Order statuses of the delivery flow: READY -> OUT_FOR_DELIVERY -> DELIVERED / DELIVERY_FAILED.
IF EXISTS (SELECT 1 FROM sys.check_constraints WHERE name = 'ck_orders_status')
    ALTER TABLE orders DROP CONSTRAINT ck_orders_status;
ALTER TABLE orders ADD CONSTRAINT ck_orders_status CHECK (status IN (
    'AWAITING_APPROVAL','PENDING','CONFIRMED','PREPARING','READY',
    'OUT_FOR_DELIVERY','DELIVERED','DELIVERY_FAILED',
    'COMPLETED','CANCELLED','REJECTED','NO_SHOW','EXPIRED'));
GO

-- 2) Allowed values of the delivery columns.
IF NOT EXISTS (SELECT 1 FROM sys.check_constraints WHERE name = 'ck_orders_fulfillment')
    ALTER TABLE orders ADD CONSTRAINT ck_orders_fulfillment CHECK (fulfillment_type IN ('PICKUP','DELIVERY'));
IF NOT EXISTS (SELECT 1 FROM sys.check_constraints WHERE name = 'ck_orders_delivery_fee')
    ALTER TABLE orders ADD CONSTRAINT ck_orders_delivery_fee CHECK (delivery_fee >= 0);
IF NOT EXISTS (SELECT 1 FROM sys.check_constraints WHERE name = 'ck_branches_delivery_radius')
    ALTER TABLE branches ADD CONSTRAINT ck_branches_delivery_radius CHECK (delivery_radius_km > 0 AND delivery_radius_km <= 50);
IF NOT EXISTS (SELECT 1 FROM sys.check_constraints WHERE name = 'ck_branches_delivery_fee')
    ALTER TABLE branches ADD CONSTRAINT ck_branches_delivery_fee CHECK (delivery_fee >= 0);
GO

-- A delivery order always has its recipient and address.
IF NOT EXISTS (SELECT 1 FROM sys.check_constraints WHERE name = 'ck_orders_delivery_info')
    EXEC(N'ALTER TABLE orders ADD CONSTRAINT ck_orders_delivery_info CHECK (
        fulfillment_type = ''PICKUP''
        OR (recipient_name IS NOT NULL AND recipient_phone IS NOT NULL AND delivery_address IS NOT NULL
            AND delivery_lat IS NOT NULL AND delivery_lng IS NOT NULL))');
GO

-- 3) Locations of the seed branches (real coordinates of their addresses); only where not set yet.
UPDATE branches SET latitude = 10.774300, longitude = 106.701000, delivery_enabled = 1
WHERE branch_name = N'Morning Leaf - District 1' AND latitude IS NULL;
UPDATE branches SET latitude = 10.850500, longitude = 106.771900, delivery_enabled = 1
WHERE branch_name = N'Morning Leaf - Thu Duc' AND latitude IS NULL;
