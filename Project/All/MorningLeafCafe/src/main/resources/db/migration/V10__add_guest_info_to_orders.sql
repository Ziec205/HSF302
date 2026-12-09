-- Counter orders for walk-in guests: keep the guest's own name and phone on the order
-- (the order itself belongs to the shared walk-in account).
ALTER TABLE orders ADD guest_name  NVARCHAR(100) NULL,
                       guest_phone NVARCHAR(20)  NULL;
