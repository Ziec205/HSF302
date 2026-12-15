-- =====================================================================
-- F16: Seed a PERSONAL Birthday voucher template and Birthday campaign
-- =====================================================================

DECLARE @admin INT = (SELECT TOP 1 account_id FROM accounts WHERE role = N'ADMIN' ORDER BY account_id ASC);

IF NOT EXISTS (SELECT 1 FROM vouchers WHERE code = N'BIRTHDAY-GIFT')
BEGIN
    INSERT INTO vouchers (
        code, voucher_name, description,
        voucher_type, purpose, discount_type, discount_value,
        max_discount, min_order_amount, valid_days, is_active, created_by
    )
    VALUES (
        N'BIRTHDAY-GIFT',
        N'Birthday Gift 20%',
        N'Happy Birthday! Enjoy 20% off (max 50,000 VND) on orders from 50,000 VND.',
        N'PERSONAL',
        N'GENERAL',
        N'PERCENT',
        20,
        50000,
        50000,
        14,
        1,
        @admin
    );
END;

DECLARE @birthdayVoucherId INT = (SELECT TOP 1 voucher_id FROM vouchers WHERE code = N'BIRTHDAY-GIFT');

IF @birthdayVoucherId IS NOT NULL
   AND NOT EXISTS (SELECT 1 FROM voucher_campaigns WHERE campaign_name = N'Happy Birthday Gift')
BEGIN
    INSERT INTO voucher_campaigns (
        campaign_name, trigger_type, audience_type, min_completed_orders,
        voucher_id, valid_days, is_active, created_by
    )
    VALUES (
        N'Happy Birthday Gift',
        N'BIRTHDAY',
        N'ALL_CUSTOMERS',
        0,
        @birthdayVoucherId,
        14,
        1,
        @admin
    );
END;
