-- =====================================================================
-- Buy X of Dish A, Get Y of Dish B Free (BUY_X_GET_Y) voucher support
-- =====================================================================

-- Update CHECK constraint on vouchers.discount_type to include BUY_X_GET_Y
IF EXISTS (SELECT 1 FROM sys.check_constraints WHERE name = N'ck_vouchers_discount_type')
BEGIN
    ALTER TABLE vouchers DROP CONSTRAINT ck_vouchers_discount_type;
END;

ALTER TABLE vouchers
    ADD CONSTRAINT ck_vouchers_discount_type CHECK (discount_type IN ('PERCENT', 'FIXED_AMOUNT', 'BUY_X_GET_Y'));

IF COL_LENGTH('vouchers', 'buy_dish_id') IS NULL
    ALTER TABLE vouchers ADD buy_dish_id INT NULL CONSTRAINT fk_vouchers_buy_dish REFERENCES dishes(dish_id);

IF COL_LENGTH('vouchers', 'buy_quantity') IS NULL
    ALTER TABLE vouchers ADD buy_quantity INT NULL;

IF COL_LENGTH('vouchers', 'gift_dish_id') IS NULL
    ALTER TABLE vouchers ADD gift_dish_id INT NULL CONSTRAINT fk_vouchers_gift_dish REFERENCES dishes(dish_id);

IF COL_LENGTH('vouchers', 'gift_quantity') IS NULL
    ALTER TABLE vouchers ADD gift_quantity INT NULL;
GO

-- Seed a demo PUBLIC Buy 2 Latte Get 1 Butter Croissant voucher
DECLARE @admin    INT = (SELECT TOP 1 account_id FROM accounts WHERE role = N'ADMIN' ORDER BY account_id ASC);
DECLARE @latte    INT = (SELECT TOP 1 dish_id FROM dishes WHERE dish_name = N'Latte');
DECLARE @croiss   INT = (SELECT TOP 1 dish_id FROM dishes WHERE dish_name = N'Butter Croissant');
DECLARE @croissPr DECIMAL(10,2) = (SELECT TOP 1 price FROM dishes WHERE dish_id = @croiss);

IF @admin IS NOT NULL AND @latte IS NOT NULL AND @croiss IS NOT NULL
   AND NOT EXISTS (SELECT 1 FROM vouchers WHERE code = N'BUY2LATTE')
BEGIN
    INSERT INTO vouchers (
        code, voucher_name, description,
        voucher_type, purpose, discount_type, discount_value,
        min_order_amount, start_at, end_at, usage_limit, per_customer_limit,
        buy_dish_id, buy_quantity, gift_dish_id, gift_quantity,
        is_active, created_by
    )
    VALUES (
        N'BUY2LATTE',
        N'Mua 2 Latte tặng 1 Butter Croissant',
        N'Mua từ 2 Latte trở lên được tặng kèm 1 Butter Croissant miễn phí.',
        N'PUBLIC',
        N'GENERAL',
        N'BUY_X_GET_Y',
        ISNULL(@croissPr, 25000),
        0,
        '2026-01-01',
        '2027-12-31',
        500,
        5,
        @latte,
        2,
        @croiss,
        1,
        1,
        @admin
    );
END;
