-- =====================================================================
-- Morning Leaf Cafe - demo data. Every account password is: 123456
-- admin / manager1 / manager2 / staff1 / staff2 / staff3 / customer1 / customer2
-- =====================================================================

DECLARE @pwd NVARCHAR(100) = N'$2a$10$Rqm2XrvYmImx8JhVdmYnie4mKecY.mzSZMlJ0YYBkXmf4BtvdnrUi';

-- ---------- Admin ----------
INSERT INTO accounts (username, password, full_name, email, phone, role)
VALUES (N'admin', @pwd, N'System Admin', N'admin@morningleaf.vn', N'0900000001', N'ADMIN');
DECLARE @admin INT = SCOPE_IDENTITY();

-- ---------- Branches ----------
INSERT INTO branches (branch_name, address, phone, open_time, close_time, created_by)
VALUES (N'Morning Leaf - District 1', N'12 Le Loi, District 1, HCMC', N'0281111111', '06:00', '14:00', @admin);
DECLARE @b1 INT = SCOPE_IDENTITY();
INSERT INTO branches (branch_name, address, phone, open_time, close_time, created_by)
VALUES (N'Morning Leaf - Thu Duc', N'7 Vo Van Ngan, Thu Duc, HCMC', N'0282222222', '06:30', '13:30', @admin);
DECLARE @b2 INT = SCOPE_IDENTITY();

-- ---------- Managers (Manages 1:1) ----------
INSERT INTO accounts (username, password, full_name, email, phone, role, branch_id, created_by)
VALUES (N'manager1', @pwd, N'Nguyen Van Quan', N'manager1@morningleaf.vn', N'0900000011', N'MANAGER', @b1, @admin);
DECLARE @m1 INT = SCOPE_IDENTITY();
INSERT INTO accounts (username, password, full_name, email, phone, role, branch_id, created_by)
VALUES (N'manager2', @pwd, N'Tran Thi Ly', N'manager2@morningleaf.vn', N'0900000012', N'MANAGER', @b2, @admin);
DECLARE @m2 INT = SCOPE_IDENTITY();
UPDATE branches SET manager_id = @m1 WHERE branch_id = @b1;
UPDATE branches SET manager_id = @m2 WHERE branch_id = @b2;

-- ---------- Staff (Works At + reports to manager) ----------
INSERT INTO accounts (username, password, full_name, email, phone, role, branch_id, manager_id, created_by) VALUES
 (N'staff1', @pwd, N'Le Minh Khoa',  N'staff1@morningleaf.vn', N'0900000021', N'STAFF', @b1, @m1, @m1),
 (N'staff2', @pwd, N'Pham Thu Ha',   N'staff2@morningleaf.vn', N'0900000022', N'STAFF', @b1, @m1, @m1),
 (N'staff3', @pwd, N'Vo Quoc Bao',   N'staff3@morningleaf.vn', N'0900000023', N'STAFF', @b2, @m2, @m2);

-- ---------- Customers ----------
INSERT INTO accounts (username, password, full_name, email, phone, role, completed_orders) VALUES
 (N'customer1', @pwd, N'Hoang Gia Huy', N'customer1@gmail.com', N'0911111111', N'CUSTOMER', 5),
 (N'customer2', @pwd, N'Do Ngoc Mai',   N'customer2@gmail.com', N'0922222222', N'CUSTOMER', 0);

-- ---------- Categories and dishes (Admin, whole system) ----------
INSERT INTO categories (category_name, type, description) VALUES
 (N'Breakfast Plates', N'FOOD',  N'Warm plates served all morning'),
 (N'Bakery',           N'FOOD',  N'Fresh bread and pastries'),
 (N'Coffee',           N'DRINK', N'Espresso based and Vietnamese coffee'),
 (N'Tea & Juice',      N'DRINK', N'Tea, smoothies and fresh juice');

DECLARE @cPlate INT = (SELECT category_id FROM categories WHERE category_name = N'Breakfast Plates');
DECLARE @cBake  INT = (SELECT category_id FROM categories WHERE category_name = N'Bakery');
DECLARE @cCof   INT = (SELECT category_id FROM categories WHERE category_name = N'Coffee');
DECLARE @cTea   INT = (SELECT category_id FROM categories WHERE category_name = N'Tea & Juice');

INSERT INTO dishes (dish_name, description, price, thumbnail_url, category_id, created_by) VALUES
 (N'Avocado Toast',      N'Sourdough, smashed avocado, poached egg', 6.50, N'/images/dishes/avocado-toast.jpg', @cPlate, @admin),
 (N'Pancake Stack',      N'Three pancakes, maple syrup, berries',     5.90, N'/images/dishes/pancake.jpg',       @cPlate, @admin),
 (N'Banh Mi Op La',      N'Fried eggs, pate, baguette',               3.50, N'/images/dishes/banh-mi.jpg',       @cPlate, @admin),
 (N'Butter Croissant',   N'Baked every morning',                      2.50, N'/images/dishes/croissant.jpg',     @cBake,  @admin),
 (N'Cafe Sua Da',        N'Vietnamese iced milk coffee',              2.20, N'/images/dishes/cafe-sua-da.jpg',   @cCof,   @admin),
 (N'Latte',              N'Double shot, steamed milk',                3.20, N'/images/dishes/latte.jpg',         @cCof,   @admin),
 (N'Matcha Latte',       N'Uji matcha with oat milk',                 3.60, N'/images/dishes/matcha.jpg',        @cTea,   @admin),
 (N'Orange Juice',       N'Fresh squeezed',                           2.80, N'/images/dishes/orange-juice.jpg',  @cTea,   @admin);

INSERT INTO dish_media (dish_id, media_type, url, caption, sort_order)
SELECT dish_id, N'IMAGE', thumbnail_url, dish_name, 0 FROM dishes;
INSERT INTO dish_media (dish_id, media_type, url, caption, sort_order)
SELECT dish_id, N'VIDEO', N'/videos/dishes/avocado-toast.mp4', N'How we make it', 1 FROM dishes WHERE dish_name = N'Avocado Toast';

-- ---------- Sells item: branch 1 sells everything, branch 2 all but pancakes ----------
INSERT INTO branch_dishes (branch_id, dish_id, daily_quota) SELECT @b1, dish_id, 60 FROM dishes;
INSERT INTO branch_dishes (branch_id, dish_id, daily_quota) SELECT @b2, dish_id, 40 FROM dishes WHERE dish_name <> N'Pancake Stack';

-- ---------- Combos (each Manager for his own branch) ----------
INSERT INTO combos (branch_id, combo_name, description, combo_price, created_by)
VALUES (@b1, N'Sunrise Combo', N'Avocado toast + latte', 8.90, @m1);
DECLARE @co1 INT = SCOPE_IDENTITY();
INSERT INTO combo_dishes (combo_id, dish_id, quantity)
SELECT @co1, dish_id, 1 FROM dishes WHERE dish_name IN (N'Avocado Toast', N'Latte');

INSERT INTO combos (branch_id, combo_name, description, combo_price, created_by)
VALUES (@b2, N'Saigon Morning', N'Banh mi + cafe sua da', 5.00, @m2);
DECLARE @co2 INT = SCOPE_IDENTITY();
INSERT INTO combo_dishes (combo_id, dish_id, quantity)
SELECT @co2, dish_id, 1 FROM dishes WHERE dish_name IN (N'Banh Mi Op La', N'Cafe Sua Da');

-- ---------- Pickup slots (Opens) ----------
INSERT INTO pickup_slots (branch_id, start_time, end_time, max_items, max_orders) VALUES
 (@b1, '07:00', '07:30', 40, 15), (@b1, '07:30', '08:00', 40, 15), (@b1, '08:00', '08:30', 40, 15), (@b1, '12:00', '12:30', 30, 10),
 (@b2, '07:00', '07:30', 30, 10), (@b2, '07:30', '08:00', 30, 10), (@b2, '11:30', '12:00', 30, 10);

-- ---------- Vouchers (Admin) ----------
-- PUBLIC: anyone eligible types the code
INSERT INTO vouchers (code, voucher_name, description, voucher_type, purpose, discount_type, discount_value, max_discount,
                      min_order_amount, start_at, end_at, usage_limit, per_customer_limit, created_by)
VALUES (N'WELCOME10', N'Welcome 10%', N'10% off, max 3.00, orders from 5.00', N'PUBLIC', N'GENERAL', N'PERCENT', 10, 3.00,
        5.00, '2026-01-01', '2027-12-31', 500, 1, @admin);
-- PERSONAL templates the system issues automatically (BR29-BR31)
INSERT INTO vouchers (code, voucher_name, description, voucher_type, purpose, discount_type, discount_value, valid_days, created_by) VALUES
 (N'PREORDER-THANKS', N'Pre-order thank you', N'Given after a completed pre-order', N'PERSONAL', N'PRE_ORDER',           N'FIXED_AMOUNT', 1.00, 30, @admin),
 (N'LATE-SORRY',      N'Sorry we were late',  N'Order was not ready on time',      N'PERSONAL', N'LATE_COMPENSATION',   N'PERCENT',      20,   30, @admin),
 (N'CANCEL-SORRY',    N'Sorry for the cancel',N'Store cancelled your order',       N'PERSONAL', N'CANCEL_COMPENSATION', N'FIXED_AMOUNT', 2.00, 30, @admin);
-- PERSONAL voucher handed by Admin to a loyal customer
INSERT INTO vouchers (code, voucher_name, description, voucher_type, purpose, discount_type, discount_value, valid_days, created_by)
VALUES (N'VIP-FREE-COFFEE', N'Free coffee', N'For loyal customers', N'PERSONAL', N'GENERAL', N'FIXED_AMOUNT', 2.20, 60, @admin);
INSERT INTO customer_vouchers (voucher_id, customer_id, expires_at, issued_by, note)
SELECT v.voucher_id, a.account_id, DATEADD(DAY, 60, SYSDATETIME()), @admin, N'5 completed orders'
FROM vouchers v CROSS JOIN accounts a WHERE v.code = N'VIP-FREE-COFFEE' AND a.username = N'customer1';
