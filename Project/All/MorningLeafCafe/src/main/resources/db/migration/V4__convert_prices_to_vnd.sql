-- =====================================================================
-- Money is stored in VND from now on (PayOS only accepts whole VND).
-- Columns stay DECIMAL(10,2)/(12,2); values are whole numbers.
-- =====================================================================

UPDATE dishes SET price = CASE dish_name
    WHEN N'Avocado Toast'    THEN 65000
    WHEN N'Pancake Stack'    THEN 59000
    WHEN N'Banh Mi Op La'    THEN 35000
    WHEN N'Butter Croissant' THEN 25000
    WHEN N'Cafe Sua Da'      THEN 29000
    WHEN N'Latte'            THEN 45000
    WHEN N'Matcha Latte'     THEN 49000
    WHEN N'Orange Juice'     THEN 39000
    ELSE ROUND(price * 10000, -3) END;

UPDATE combos SET combo_price = CASE combo_name
    WHEN N'Sunrise Combo'  THEN 95000   -- avocado toast + latte = 110.000
    WHEN N'Saigon Morning' THEN 55000   -- banh mi + cafe sua da = 64.000
    ELSE ROUND(combo_price * 10000, -3) END;

UPDATE vouchers SET max_discount = 30000, min_order_amount = 50000     WHERE code = N'WELCOME10';
UPDATE vouchers SET discount_value = 10000                              WHERE code = N'PREORDER-THANKS';
UPDATE vouchers SET discount_value = 20000                              WHERE code = N'CANCEL-SORRY';
UPDATE vouchers SET discount_value = 29000                              WHERE code = N'VIP-FREE-COFFEE';
