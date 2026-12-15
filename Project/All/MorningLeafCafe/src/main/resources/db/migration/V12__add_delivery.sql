-- Delivery (lecturer feedback 2 and 3): an order is either picked up at the branch or delivered
-- to a recipient, who may be someone other than the buyer.

-- Where each branch is and how far it delivers. Distance is the straight-line (Haversine) distance.
ALTER TABLE branches ADD
    latitude           DECIMAL(9,6)  NULL,
    longitude          DECIMAL(9,6)  NULL,
    delivery_enabled   BIT           NOT NULL CONSTRAINT df_branches_delivery_enabled DEFAULT 0,
    delivery_radius_km DECIMAL(5,2)  NOT NULL CONSTRAINT df_branches_delivery_radius DEFAULT 5
                       CONSTRAINT ck_branches_delivery_radius CHECK (delivery_radius_km > 0 AND delivery_radius_km <= 50),
    delivery_fee       DECIMAL(12,2) NOT NULL CONSTRAINT df_branches_delivery_fee DEFAULT 15000
                       CONSTRAINT ck_branches_delivery_fee CHECK (delivery_fee >= 0);
GO

-- Seed branches: real coordinates of their addresses.
UPDATE branches SET latitude = 10.774300, longitude = 106.701000, delivery_enabled = 1,
                    delivery_radius_km = 5, delivery_fee = 15000
WHERE branch_name = N'Morning Leaf - District 1';
UPDATE branches SET latitude = 10.850500, longitude = 106.771900, delivery_enabled = 1,
                    delivery_radius_km = 5, delivery_fee = 15000
WHERE branch_name = N'Morning Leaf - Thu Duc';

-- Delivery data of an order. The pickup slot is used as the delivery time window.
ALTER TABLE orders ADD
    fulfillment_type     NVARCHAR(20)  NOT NULL CONSTRAINT df_orders_fulfillment DEFAULT 'PICKUP'
                         CONSTRAINT ck_orders_fulfillment CHECK (fulfillment_type IN ('PICKUP','DELIVERY')),
    recipient_name       NVARCHAR(100) NULL,
    recipient_phone      NVARCHAR(20)  NULL,
    delivery_address     NVARCHAR(255) NULL,
    delivery_lat         DECIMAL(9,6)  NULL,
    delivery_lng         DECIMAL(9,6)  NULL,
    delivery_distance_km DECIMAL(6,2)  NULL,
    delivery_fee         DECIMAL(12,2) NOT NULL CONSTRAINT df_orders_delivery_fee DEFAULT 0
                         CONSTRAINT ck_orders_delivery_fee CHECK (delivery_fee >= 0),
    out_for_delivery_at  DATETIME2(6)  NULL,
    delivered_at         DATETIME2(6)  NULL;
GO

-- A delivery order always has its recipient and address.
ALTER TABLE orders ADD CONSTRAINT ck_orders_delivery_info CHECK (
    fulfillment_type = 'PICKUP'
    OR (recipient_name IS NOT NULL AND recipient_phone IS NOT NULL AND delivery_address IS NOT NULL
        AND delivery_lat IS NOT NULL AND delivery_lng IS NOT NULL));

-- New statuses: READY -> OUT_FOR_DELIVERY -> DELIVERED, or DELIVERY_FAILED.
ALTER TABLE orders DROP CONSTRAINT ck_orders_status;
ALTER TABLE orders ADD CONSTRAINT ck_orders_status CHECK (status IN (
    'AWAITING_APPROVAL','PENDING','CONFIRMED','PREPARING','READY',
    'OUT_FOR_DELIVERY','DELIVERED','DELIVERY_FAILED',
    'COMPLETED','CANCELLED','REJECTED','NO_SHOW','EXPIRED'));
