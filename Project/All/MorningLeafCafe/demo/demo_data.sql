-- =====================================================================
-- Dữ liệu demo Morning Leaf Cafe. KHÔNG phải migration: chạy tay khi cần làm sạch và tạo lại dữ liệu.
-- XÓA toàn bộ đơn hàng, thanh toán, chi nhánh, nhân viên, khách hàng... rồi tạo lại. Cần app đã chạy ít nhất một lần (Flyway V22).
--   sqlcmd -S localhost -U sa -C -I -f 65001 -d MorningLeafCafeDB -i demo_data.sql
-- Mật khẩu mọi tài khoản: 123456
--   admin | manager1..3 | staff1..6 (2 người mỗi chi nhánh) | customer1..4
-- Doanh thu 14 ngày trước là đơn mẫu tự sinh, chỉ để biểu đồ và báo cáo có số liệu.
-- =====================================================================
SET NOCOUNT ON;
SET XACT_ABORT ON;
BEGIN TRANSACTION;

DECLARE @pwd NVARCHAR(100) = N'$2a$10$Rqm2XrvYmImx8JhVdmYnie4mKecY.mzSZMlJ0YYBkXmf4BtvdnrUi';
DECLARE @admin INT = (SELECT account_id FROM accounts WHERE username = N'admin');
DECLARE @today DATE = CAST(SYSDATETIME() AS DATE);
IF @admin IS NULL THROW 50001, N'Không tìm thấy tài khoản admin.', 1;

-- ---------- 1. Làm sạch ----------
DELETE FROM voucher_campaign_claims;
DELETE FROM customer_vouchers;
DELETE FROM stock_movements;
DELETE FROM branch_ingredients;
DELETE FROM reconciliations;
DELETE FROM payments;
DELETE FROM order_combos;
DELETE FROM order_dishes;
DELETE FROM orders;
DELETE FROM recurring_order_items;
DELETE FROM recurring_orders;
DELETE FROM combo_dishes;
DELETE FROM combos;
DELETE FROM branch_dishes;
IF OBJECT_ID(N'kitchen_progress') IS NOT NULL DELETE FROM kitchen_progress; -- bảng bếp, có từ V23
DELETE FROM pickup_slots;
DELETE FROM receiving_accounts WHERE account_type = 'CASH';
UPDATE vouchers SET branch_id = NULL, used_count = 0;
DELETE FROM vouchers WHERE code NOT IN (N'WELCOME10', N'PREORDER-THANKS', N'LATE-SORRY', N'CANCEL-SORRY', N'VIP-FREE-COFFEE', N'BIRTHDAY-GIFT', N'BUY2LATTE')
    AND voucher_id NOT IN (SELECT voucher_id FROM voucher_campaigns);
UPDATE system_settings SET updated_by = NULL;
UPDATE accounts SET branch_id = NULL, manager_id = NULL, created_by = NULL;
UPDATE branches SET manager_id = NULL, created_by = NULL;
UPDATE ingredients SET created_by = @admin;
UPDATE dishes SET created_by = @admin;
UPDATE vouchers SET created_by = @admin;
UPDATE voucher_campaigns SET created_by = @admin;
DELETE FROM branches;
DELETE FROM accounts WHERE username NOT IN (N'admin', N'walkin_guest');
DELETE FROM dish_ingredients WHERE dish_id > 8;
DELETE FROM dish_media WHERE dish_id > 8;
DELETE FROM dishes WHERE dish_id > 8;

DBCC CHECKIDENT ('orders', RESEED, 0) WITH NO_INFOMSGS;
DBCC CHECKIDENT ('payments', RESEED, 0) WITH NO_INFOMSGS;
DBCC CHECKIDENT ('branches', RESEED, 0) WITH NO_INFOMSGS;
DBCC CHECKIDENT ('dishes', RESEED, 8) WITH NO_INFOMSGS;
DBCC CHECKIDENT ('combos', RESEED, 0) WITH NO_INFOMSGS;

UPDATE accounts SET full_name = N'Quản trị hệ thống', password = @pwd, status = N'ACTIVE' WHERE account_id = @admin;

-- ---------- 2. Ba chi nhánh, mở 06:00 - 21:00 để demo được cả ngày ----------
INSERT INTO branches (branch_name, address, phone, open_time, close_time, image_url, created_by, latitude, longitude, delivery_enabled, delivery_radius_km, delivery_fee) VALUES
 (N'Morning Leaf - Quận 1',    N'120 Lê Lợi, Bến Thành, Quận 1, TP.HCM',        N'0281111111', '06:00', '21:00', N'https://images.unsplash.com/photo-1554118811-1e0d58224f24?auto=format&fit=crop&w=1200&q=85',    @admin, 10.772500, 106.698000, 1, 5, 15000),
 (N'Morning Leaf - Thủ Đức',   N'45 Võ Văn Ngân, Linh Chiểu, TP. Thủ Đức',      N'0282222222', '06:00', '21:00', N'https://images.unsplash.com/photo-1600093463592-8e36ae95ef56?auto=format&fit=crop&w=1200&q=85', @admin, 10.850500, 106.758000, 1, 5, 15000),
 (N'Morning Leaf - Phú Nhuận', N'88 Phan Xích Long, Phường 2, Phú Nhuận, TP.HCM', N'0283333333', '06:00', '21:00', N'https://images.unsplash.com/photo-1453614512568-c4024d13c247?auto=format&fit=crop&w=1200&q=85', @admin, 10.799000, 106.689000, 1, 5, 15000);
DECLARE @b1 INT = (SELECT branch_id FROM branches WHERE branch_name LIKE N'%Quận 1');
DECLARE @b2 INT = (SELECT branch_id FROM branches WHERE branch_name LIKE N'%Thủ Đức');
DECLARE @b3 INT = (SELECT branch_id FROM branches WHERE branch_name LIKE N'%Phú Nhuận');

INSERT INTO receiving_accounts (account_type, account_name, branch_id)
SELECT N'CASH', N'Két tiền mặt – ' + branch_name, branch_id FROM branches;

-- ---------- 3. Quản lý, nhân viên, khách hàng ----------
INSERT INTO accounts (username, password, full_name, email, phone, role, branch_id, created_by) VALUES
 (N'manager1', @pwd, N'Nguyễn Minh Quân', N'manager1@example.com', N'0900000011', N'MANAGER', @b1, @admin),
 (N'manager2', @pwd, N'Trần Thảo Ly',     N'manager2@example.com', N'0900000012', N'MANAGER', @b2, @admin),
 (N'manager3', @pwd, N'Lê Hoàng Nam',     N'manager3@example.com', N'0900000013', N'MANAGER', @b3, @admin);
UPDATE b SET manager_id = a.account_id FROM branches b JOIN accounts a ON a.branch_id = b.branch_id AND a.role = N'MANAGER';

INSERT INTO accounts (username, password, full_name, email, phone, role, branch_id, manager_id, created_by)
SELECT s.username, @pwd, s.full_name, s.username + N'@example.com', s.phone, N'STAFF', b.branch_id, b.manager_id, b.manager_id
FROM (VALUES
 (N'staff1', N'Phạm Thu Hà',     N'0900000021', @b1), (N'staff2', N'Võ Quốc Bảo',   N'0900000022', @b1),
 (N'staff3', N'Đặng Khánh Vy',   N'0900000023', @b2), (N'staff4', N'Bùi Anh Khoa',  N'0900000024', @b2),
 (N'staff5', N'Huỳnh Ngọc Trâm', N'0900000025', @b3), (N'staff6', N'Phan Đức Huy',  N'0900000026', @b3)
) s(username, full_name, phone, branch_id) JOIN branches b ON b.branch_id = s.branch_id;

INSERT INTO accounts (username, password, full_name, email, phone, role, address, date_of_birth) VALUES
 (N'customer1', @pwd, N'Hoàng Gia Huy',  N'customer1@example.com', N'0911111111', N'CUSTOMER', N'15 Nguyễn Huệ, Quận 1, TP.HCM', '2003-05-12'),
 (N'customer2', @pwd, N'Đỗ Ngọc Mai',    N'customer2@example.com', N'0922222222', N'CUSTOMER', N'20 Võ Văn Ngân, Thủ Đức',       '2002-09-03'),
 (N'customer3', @pwd, N'Ngô Thanh Tùng', N'customer3@example.com', N'0933333333', N'CUSTOMER', N'9 Phan Đăng Lưu, Phú Nhuận',    '2001-02-27'),
 (N'customer4', @pwd, N'Lý Mỹ Duyên',    N'customer4@example.com', N'0944444444', N'CUSTOMER', N'31 Lê Thánh Tôn, Quận 1',       '2004-11-19');

-- ---------- 4. Danh mục và món ----------
UPDATE categories SET category_name = N'Món sáng',      description = N'Món nóng phục vụ suốt buổi' WHERE category_id = 1;
UPDATE categories SET category_name = N'Bánh ngọt',     description = N'Bánh nướng mới mỗi ngày'    WHERE category_id = 2;
UPDATE categories SET category_name = N'Cà phê',        description = N'Cà phê Việt và cà phê máy'  WHERE category_id = 3;
UPDATE categories SET category_name = N'Trà & Nước ép', description = N'Trà, matcha và nước trái cây' WHERE category_id = 4;

UPDATE d SET dish_name = n.dish_name, description = n.description, price = n.price, category_id = n.category_id, is_active = 1
FROM dishes d JOIN (VALUES
 (1, N'Bánh mì bơ nghiền trứng chần', N'Bánh mì sourdough, bơ nghiền, trứng chần', 65000, 1),
 (2, N'Pancake trái cây',             N'Ba lớp bánh, siro phong, dâu và việt quất', 59000, 1),
 (3, N'Bánh mì ốp la',                N'Trứng ốp la, pate, bánh mì giòn', 35000, 1),
 (4, N'Bánh sừng bò bơ',              N'Bơ Pháp, nướng mới mỗi sáng', 25000, 2),
 (5, N'Cà phê sữa đá',                N'Cà phê phin, sữa đặc, đá', 29000, 3),
 (6, N'Latte',                        N'Hai shot espresso, sữa nóng', 45000, 3),
 (7, N'Matcha latte',                 N'Matcha Nhật, sữa yến mạch', 49000, 4),
 (8, N'Nước cam',                     N'Cam tươi vắt khi gọi món', 39000, 4)
) n(dish_id, dish_name, description, price, category_id) ON n.dish_id = d.dish_id;
UPDATE m SET caption = d.dish_name FROM dish_media m JOIN dishes d ON d.dish_id = m.dish_id WHERE m.media_type = N'IMAGE' AND m.sort_order = 0;
UPDATE dish_media SET caption = N'Cách chế biến' WHERE media_type = N'VIDEO';

DECLARE @img NVARCHAR(60) = N'https://images.unsplash.com/photo-', @q NVARCHAR(60) = N'?auto=format&fit=crop&w=1000&h=1000&q=80';
INSERT INTO dishes (dish_name, description, price, thumbnail_url, category_id, created_by)
SELECT n.dish_name, n.description, n.price, @img + n.photo + @q, n.category_id, @admin
FROM (VALUES
 (1,  N'Bánh mì nướng trứng ốp',   N'Bánh mì nướng giòn, trứng ốp lòng đào', 39000, N'1525351484163-7529414344d8', 1),
 (2,  N'French toast việt quất',   N'Bánh mì áp chảo, chuối, việt quất, siro phong', 62000, N'1484723091739-30a097e8f929', 1),
 (3,  N'Sandwich phô mai nướng',   N'Phô mai tan chảy, ép nóng, kèm sốt', 45000, N'1528735602780-2552fd46c7af', 1),
 (4,  N'Salad cá hồi',             N'Cá hồi, trứng cút, bắp, rau tươi', 79000, N'1546069901-ba9599a7e63c', 1),
 (5,  N'Muffin việt quất',         N'Bánh muffin mềm, nhân việt quất', 32000, N'1607958996333-41aef7caefaa', 2),
 (6,  N'Sữa chua dâu tươi',        N'Sữa chua mịn, dâu tươi', 35000, N'1488477181946-6428a0291777', 2),
 (7,  N'Cappuccino',               N'Espresso, sữa nóng, bọt sữa dày', 45000, N'1572442388796-11668a67e53d', 3),
 (8,  N'Cold brew sữa tươi',       N'Cà phê ủ lạnh, sữa tươi, đá', 49000, N'1461023058943-07fcbe16d735', 3),
 (9,  N'Trà chanh đá',             N'Trà đen, chanh tươi, đá', 29000, N'1556679343-c7306c1976bc', 4),
 (10, N'Sinh tố trái cây',         N'Sữa chua, chuối và dâu xay', 55000, N'1505252585461-04db1eb84625', 4)
) n(ord, dish_name, description, price, photo, category_id) ORDER BY n.ord;
INSERT INTO dish_media (dish_id, media_type, url, caption, sort_order)
SELECT dish_id, N'IMAGE', thumbnail_url, dish_name, 0 FROM dishes WHERE dish_id > 8;

-- Mỗi chi nhánh bán 16 món, hai món khác nhau để thấy thực đơn riêng từng nơi
INSERT INTO branch_dishes (branch_id, dish_id, daily_quota)
SELECT b.branch_id, d.dish_id, 50 FROM branches b CROSS JOIN dishes d
WHERE NOT (b.branch_id = @b1 AND d.dish_name IN (N'Sữa chua dâu tươi', N'Trà chanh đá'))
  AND NOT (b.branch_id = @b2 AND d.dish_name IN (N'Salad cá hồi', N'Sinh tố trái cây'))
  AND NOT (b.branch_id = @b3 AND d.dish_name IN (N'Pancake trái cây', N'Cold brew sữa tươi'));

-- ---------- 5. Combo ----------
INSERT INTO combos (branch_id, combo_name, description, combo_price, image_url, created_by)
SELECT b.branch_id, c.combo_name, c.description, c.price, @img + c.photo + @q, b.manager_id
FROM (VALUES
 (1, @b1, N'Combo Nắng sớm',   N'Bánh mì bơ nghiền trứng chần và latte',   95000, N'1490474418585-ba9bad8fd0ea'),
 (2, @b1, N'Combo Sài Gòn',    N'Bánh mì ốp la và cà phê sữa đá',          55000, N'1533089860892-a7c6f0a88666'),
 (3, @b2, N'Combo Sinh viên',  N'Bánh mì nướng trứng ốp và trà chanh đá',  59000, N'1525351484163-7529414344d8'),
 (4, @b2, N'Combo Cà phê đôi', N'Hai cappuccino và hai bánh sừng bò',     119000, N'1509042239860-f550ce710b93'),
 (5, @b3, N'Combo Xanh',       N'Salad cá hồi và matcha latte',           109000, N'1536256263959-770b48d82b0a')
) c(ord, branch_id, combo_name, description, price, photo) JOIN branches b ON b.branch_id = c.branch_id ORDER BY c.ord;
INSERT INTO combo_dishes (combo_id, dish_id, quantity)
SELECT c.combo_id, d.dish_id, i.quantity
FROM (VALUES
 (N'Combo Nắng sớm', N'Bánh mì bơ nghiền trứng chần', 1), (N'Combo Nắng sớm', N'Latte', 1),
 (N'Combo Sài Gòn', N'Bánh mì ốp la', 1), (N'Combo Sài Gòn', N'Cà phê sữa đá', 1),
 (N'Combo Sinh viên', N'Bánh mì nướng trứng ốp', 1), (N'Combo Sinh viên', N'Trà chanh đá', 1),
 (N'Combo Cà phê đôi', N'Cappuccino', 2), (N'Combo Cà phê đôi', N'Bánh sừng bò bơ', 2),
 (N'Combo Xanh', N'Salad cá hồi', 1), (N'Combo Xanh', N'Matcha latte', 1)
) i(combo_name, dish_name, quantity) JOIN combos c ON c.combo_name = i.combo_name JOIN dishes d ON d.dish_name = i.dish_name;

-- ---------- 6. Khung giờ 30 phút, 06:30 - 21:00 ----------
;WITH n AS (SELECT 0 AS i UNION ALL SELECT i + 1 FROM n WHERE i < 28)
INSERT INTO pickup_slots (branch_id, start_time, end_time, max_items, max_orders)
SELECT b.branch_id, DATEADD(MINUTE, 30 * n.i, CAST('06:30' AS TIME)), DATEADD(MINUTE, 30 * n.i + 30, CAST('06:30' AS TIME)), 60, 20
FROM branches b CROSS JOIN n ORDER BY b.branch_id, n.i;

-- ---------- 7. Nguyên liệu, công thức, tồn kho ----------
UPDATE u SET unit_name = n.unit_name FROM units u JOIN (VALUES (N'mg', N'Miligam'), (N'g', N'Gam'), (N'kg', N'Kilôgam'), (N'ml', N'Mililit'), (N'l', N'Lít'), (N'pcs', N'Cái'), (N'dz', N'Tá')) n(symbol, unit_name) ON n.symbol = u.symbol;
UPDATE units SET symbol = N'cái' WHERE symbol = N'pcs';
UPDATE units SET symbol = N'tá' WHERE symbol = N'dz';
UPDATE i SET ingredient_name = n.vi FROM ingredients i JOIN (VALUES
 (N'Coffee Beans', N'Hạt cà phê'), (N'Fresh Milk', N'Sữa tươi'), (N'Condensed Milk', N'Sữa đặc'), (N'Oat Milk', N'Sữa yến mạch'), (N'Matcha Powder', N'Bột matcha'),
 (N'Fresh Orange', N'Cam tươi'), (N'Sourdough Bread', N'Bánh mì sourdough'), (N'Avocado', N'Bơ trái'), (N'Chicken Egg', N'Trứng gà'), (N'Baguette', N'Bánh mì baguette'),
 (N'Liver Pate', N'Pate gan'), (N'Pancake Flour', N'Bột pancake'), (N'Maple Syrup', N'Siro phong'), (N'Unsalted Butter', N'Bơ lạt'), (N'Croissant Dough', N'Bột bánh sừng bò')
) n(en, vi) ON n.en = i.ingredient_name;
UPDATE c SET unit_name = n.vi FROM ingredient_unit_conversions c JOIN (VALUES
 (N'Bag 500g', N'Gói 500g'), (N'Carton 1L', N'Hộp 1L'), (N'Can 380ml', N'Lon 380ml'), (N'Pack 100g', N'Gói 100g'), (N'Tray 10 pcs', N'Vỉ 10 cái'), (N'Block 200g', N'Thỏi 200g')
) n(en, vi) ON n.en = c.unit_name;
DECLARE @g INT = (SELECT unit_id FROM units WHERE symbol = N'g'), @ml INT = (SELECT unit_id FROM units WHERE symbol = N'ml'), @cai INT = (SELECT unit_id FROM units WHERE symbol = N'cái');
INSERT INTO ingredients (ingredient_name, base_unit_id, created_by)
SELECT n.name, n.unit_id, @admin FROM (VALUES
 (N'Bánh mì lát', @cai), (N'Chuối', @cai), (N'Việt quất', @g), (N'Dâu tươi', @g), (N'Phô mai', @g), (N'Cá hồi', @g), (N'Rau salad', @g), (N'Bột mì', @g), (N'Sữa chua', @g), (N'Trà đen', @g), (N'Chanh tươi', @cai)
) n(name, unit_id) WHERE NOT EXISTS (SELECT 1 FROM ingredients i WHERE i.ingredient_name = n.name);
INSERT INTO dish_ingredients (dish_id, ingredient_id, quantity, unit_id, base_quantity)
SELECT d.dish_id, i.ingredient_id, r.qty, i.base_unit_id, r.qty
FROM (VALUES
 (N'Bánh mì nướng trứng ốp', N'Bánh mì lát', 2), (N'Bánh mì nướng trứng ốp', N'Trứng gà', 2),
 (N'French toast việt quất', N'Bánh mì lát', 3), (N'French toast việt quất', N'Trứng gà', 1), (N'French toast việt quất', N'Chuối', 1), (N'French toast việt quất', N'Việt quất', 30),
 (N'Sandwich phô mai nướng', N'Bánh mì lát', 2), (N'Sandwich phô mai nướng', N'Phô mai', 60), (N'Sandwich phô mai nướng', N'Bơ lạt', 10),
 (N'Salad cá hồi', N'Cá hồi', 80), (N'Salad cá hồi', N'Rau salad', 120),
 (N'Muffin việt quất', N'Bột mì', 60), (N'Muffin việt quất', N'Việt quất', 20), (N'Muffin việt quất', N'Trứng gà', 1),
 (N'Sữa chua dâu tươi', N'Sữa chua', 150), (N'Sữa chua dâu tươi', N'Dâu tươi', 50),
 (N'Cappuccino', N'Hạt cà phê', 18), (N'Cappuccino', N'Sữa tươi', 150),
 (N'Cold brew sữa tươi', N'Hạt cà phê', 22), (N'Cold brew sữa tươi', N'Sữa tươi', 100),
 (N'Trà chanh đá', N'Trà đen', 6), (N'Trà chanh đá', N'Chanh tươi', 1),
 (N'Sinh tố trái cây', N'Sữa chua', 100), (N'Sinh tố trái cây', N'Chuối', 1), (N'Sinh tố trái cây', N'Dâu tươi', 60)
) r(dish_name, ingredient_name, qty) JOIN dishes d ON d.dish_name = r.dish_name JOIN ingredients i ON i.ingredient_name = r.ingredient_name;

-- Tồn kho đủ 3 ngày bán; chi nhánh Quận 1 cố ý sắp hết bột matcha để thấy cảnh báo
INSERT INTO branch_ingredients (branch_id, ingredient_id, quantity, min_quantity)
SELECT bd.branch_id, di.ingredient_id, SUM(di.base_quantity * bd.daily_quota) * 3, SUM(di.base_quantity * bd.daily_quota)
FROM branch_dishes bd JOIN dish_ingredients di ON di.dish_id = bd.dish_id GROUP BY bd.branch_id, di.ingredient_id;
UPDATE bi SET quantity = 150 FROM branch_ingredients bi JOIN ingredients i ON i.ingredient_id = bi.ingredient_id WHERE bi.branch_id = @b1 AND i.ingredient_name = N'Bột matcha';
INSERT INTO stock_movements (branch_id, ingredient_id, movement_type, change_qty, balance_after, note, created_by)
SELECT bi.branch_id, bi.ingredient_id, N'IMPORT', bi.quantity, bi.quantity, N'Tồn kho đầu kỳ', b.manager_id
FROM branch_ingredients bi JOIN branches b ON b.branch_id = bi.branch_id;

-- ---------- 8. Voucher ----------
UPDATE v SET voucher_name = n.name, description = n.description, is_active = 1 FROM vouchers v JOIN (VALUES
 (N'WELCOME10',       N'Chào bạn mới, giảm 10%', N'Giảm 10%, tối đa 30.000 ₫, cho đơn từ 50.000 ₫'),
 (N'PREORDER-THANKS', N'Cảm ơn đặt trước',       N'Tặng sau khi hoàn thành đơn đặt trước'),
 (N'LATE-SORRY',      N'Xin lỗi vì đơn trễ',     N'Tặng khi đơn không sẵn sàng đúng giờ'),
 (N'CANCEL-SORRY',    N'Xin lỗi vì hủy đơn',     N'Tặng khi quán hủy hoặc từ chối đơn'),
 (N'VIP-FREE-COFFEE', N'Cà phê miễn phí',        N'Dành cho khách thân thiết'),
 (N'BIRTHDAY-GIFT',   N'Quà sinh nhật 20%',      N'Giảm 20%, tối đa 50.000 ₫, cho đơn từ 50.000 ₫'),
 (N'BUY2LATTE',       N'Mua 2 latte tặng 1 bánh sừng bò', N'Mua từ 2 latte được tặng 1 bánh sừng bò bơ')
) n(code, name, description) ON n.code = v.code;
UPDATE voucher_campaigns SET campaign_name = N'Quà sinh nhật khách hàng' WHERE trigger_type = N'BIRTHDAY';
INSERT INTO customer_vouchers (voucher_id, customer_id, expires_at, issued_by, note)
SELECT v.voucher_id, a.account_id, DATEADD(DAY, 60, SYSDATETIME()), @admin, N'Khách thân thiết'
FROM vouchers v CROSS JOIN accounts a WHERE v.code = N'VIP-FREE-COFFEE' AND a.username = N'customer1';

-- ---------- 9. Đơn mẫu 14 ngày trước ----------
DECLARE @bank INT = (SELECT TOP 1 account_id FROM receiving_accounts WHERE account_type = 'BANK' AND is_active = 1 ORDER BY account_id);
DECLARE @walkin INT = (SELECT account_id FROM accounts WHERE username = N'walkin_guest');
IF @walkin IS NULL
BEGIN
    INSERT INTO accounts (username, password, full_name, email, phone, role) VALUES (N'walkin_guest', CONVERT(NVARCHAR(36), NEWID()), N'Khách vãng lai', N'walkin@morningleaf.local', N'0000000000', N'CUSTOMER');
    SET @walkin = SCOPE_IDENTITY();
END;
DECLARE @d INT = -14, @b INT, @n INT, @k INT, @r FLOAT = RAND(20261218), @min INT, @slot INT, @start TIME, @pick DATETIME2, @staff INT, @cust INT, @guest NVARCHAR(100),
        @status NVARCHAR(30), @cash BIT, @order INT, @sub DECIMAL(10,2), @qty INT, @dish INT, @ready DATETIME2, @lines INT, @placed DATETIME2, @fav NVARCHAR(100);
WHILE @d < 0
BEGIN
    SET @b = @b1;
    WHILE @b <= @b3
    BEGIN
        SET @n = 5 + CAST(RAND() * 5 AS INT) + CASE WHEN @b = @b1 THEN 3 ELSE 0 END;
        WHILE @n > 0
        BEGIN
            -- Buổi sáng đông nhất, sau đó là trưa và chiều
            SET @r = RAND();
            SET @min = CASE WHEN @r < 0.60 THEN CAST(RAND() * 6 AS INT) WHEN @r < 0.80 THEN 10 + CAST(RAND() * 4 AS INT) ELSE 17 + CAST(RAND() * 6 AS INT) END;
            SET @start = DATEADD(MINUTE, 30 * @min, CAST('06:30' AS TIME));
            SET @slot = (SELECT slot_id FROM pickup_slots WHERE branch_id = @b AND start_time = @start);
            SET @pick = DATEADD(MINUTE, 390 + 30 * @min, CAST(DATEADD(DAY, @d, @today) AS DATETIME2));
            SET @placed = DATEADD(MINUTE, -60 - CAST(RAND() * 90 AS INT), @pick);
            SET @staff = (SELECT TOP 1 account_id FROM accounts WHERE branch_id = @b AND role = N'STAFF' ORDER BY CASE WHEN RAND() < 0.5 THEN account_id ELSE -account_id END);
            SET @cash = CASE WHEN RAND() < 0.25 THEN 1 ELSE 0 END;
            SET @cust = CASE WHEN @cash = 1 THEN @walkin ELSE (SELECT account_id FROM accounts WHERE username = CONCAT(N'customer', 1 + CAST(@r * 1000 AS INT) % 4)) END;
            SET @guest = CASE WHEN @cash = 1 THEN N'Khách tại quầy' END;
            SET @r = RAND();
            SET @status = CASE WHEN @r < 0.90 THEN N'COMPLETED' WHEN @r < 0.96 THEN N'CANCELLED' ELSE N'NO_SHOW' END;
            IF @cash = 1 SET @status = N'COMPLETED';
            SET @ready = CASE WHEN @status = N'CANCELLED' THEN NULL WHEN RAND() < 0.06 THEN DATEADD(MINUTE, 18, @pick) ELSE DATEADD(MINUTE, -5, @pick) END;

            INSERT INTO orders (customer_id, staff_id, branch_id, slot_id, order_date, pickup_date, promised_at, status, payment_status, payment_method,
                                ready_at, completed_at, cancelled_at, is_late_compensated, status_reason, guest_name, guest_phone)
            VALUES (@cust, CASE WHEN @status = N'CANCELLED' THEN NULL ELSE @staff END, @b, @slot, @placed, CAST(@pick AS DATE), @pick, @status,
                    CASE WHEN @status = N'CANCELLED' THEN N'UNPAID' ELSE N'PAID' END, CASE WHEN @cash = 1 THEN N'CASH' ELSE N'BANK_TRANSFER' END,
                    @ready, CASE WHEN @status = N'COMPLETED' THEN DATEADD(MINUTE, 8, @ready) END, CASE WHEN @status = N'CANCELLED' THEN DATEADD(MINUTE, 6, @placed) END, 1,
                    CASE @status WHEN N'CANCELLED' THEN N'Khách hủy đơn' WHEN N'NO_SHOW' THEN N'Khách không đến nhận đơn' END, @guest, CASE WHEN @cash = 1 THEN N'0900000000' END);
            SET @order = SCOPE_IDENTITY();

            -- Món đầu tiên theo buổi, các món sau ngẫu nhiên
            SET @r = RAND();
            SET @fav = CASE WHEN @min < 6 THEN CASE WHEN @r < 0.45 THEN N'Cà phê sữa đá' WHEN @r < 0.75 THEN N'Bánh mì ốp la' ELSE N'Latte' END
                            WHEN @min < 14 THEN CASE WHEN @r < 0.45 THEN N'Sandwich phô mai nướng' WHEN @r < 0.75 THEN N'Nước cam' ELSE N'Bánh mì nướng trứng ốp' END
                            ELSE CASE WHEN @r < 0.45 THEN N'Matcha latte' WHEN @r < 0.75 THEN N'Bánh sừng bò bơ' ELSE N'Muffin việt quất' END END;
            SET @dish = (SELECT dish_id FROM dishes WHERE dish_name = @fav);
            INSERT INTO order_dishes (order_id, dish_id, quantity, unit_price) SELECT @order, dish_id, 1 + CAST(RAND() * 2 AS INT), price FROM dishes WHERE dish_id = @dish;
            SET @lines = CAST(RAND() * 3 AS INT);
            WHILE @lines > 0
            BEGIN
                SET @dish = 1 + CAST(RAND() * 18 AS INT);
                INSERT INTO order_dishes (order_id, dish_id, quantity, unit_price)
                SELECT @order, d.dish_id, 1, d.price FROM dishes d JOIN branch_dishes bd ON bd.dish_id = d.dish_id AND bd.branch_id = @b
                WHERE d.dish_id = @dish AND NOT EXISTS (SELECT 1 FROM order_dishes x WHERE x.order_id = @order AND x.dish_id = d.dish_id);
                SET @lines -= 1;
            END;
            SELECT @sub = SUM(quantity * unit_price), @qty = SUM(quantity) FROM order_dishes WHERE order_id = @order;
            UPDATE orders SET sub_total = @sub, total_amount = @sub, total_quantity = @qty WHERE order_id = @order;
            INSERT INTO payments (order_id, payment_type, payment_method, amount, status, transaction_code, processed_by, created_at, paid_at, receiving_account_id)
            SELECT @order, N'FULL', CASE WHEN @cash = 1 THEN N'CASH' ELSE N'BANK_TRANSFER' END, @sub, CASE WHEN @status = N'CANCELLED' THEN N'CANCELLED' ELSE N'SUCCESS' END,
                   CASE WHEN @cash = 0 AND @status <> N'CANCELLED' THEN CONCAT(N'DEMO-', FORMAT(@order, '00000')) END, CASE WHEN @cash = 1 THEN @staff END, @placed,
                   CASE WHEN @status <> N'CANCELLED' THEN DATEADD(MINUTE, 2, @placed) END,
                   CASE WHEN @status = N'CANCELLED' THEN NULL WHEN @cash = 1 THEN (SELECT account_id FROM receiving_accounts WHERE account_type = 'CASH' AND branch_id = @b) ELSE @bank END;
            SET @n -= 1;
        END;
        SET @b += 1;
    END;
    SET @d += 1;
END;

-- ---------- 10. Đơn đang chờ cho buổi demo: ngày mai, khung 20:00, đã trả tiền ----------
DECLARE @live TABLE (ord INT, username NVARCHAR(50), guest NVARCHAR(100), status NVARCHAR(30), d1 NVARCHAR(100), q1 INT, d2 NVARCHAR(100), q2 INT, branch_id INT);
INSERT INTO @live VALUES
 (1, N'customer3',    NULL,             N'PENDING',           N'Cà phê sữa đá', 1,  N'Bánh mì ốp la', 1,  @b1),
 (2, N'walkin_guest', N'Trần Văn Bình', N'CONFIRMED',         N'Bánh mì ốp la', 1,  N'Latte', 1,          @b1),
 (3, N'walkin_guest', N'Mai Thị Lan',   N'CONFIRMED',         N'Latte', 1,          N'Bánh mì ốp la', 1,  @b1),
 (4, N'customer4',    NULL,             N'AWAITING_APPROVAL', N'Cà phê sữa đá', 15, N'Bánh sừng bò bơ', 10, @b1),
 (5, N'customer4',    NULL,             N'PENDING',           N'Cappuccino', 2,     N'Muffin việt quất', 1, @b2),
 (6, N'customer3',    NULL,             N'PENDING',           N'Matcha latte', 1,   N'Sandwich phô mai nướng', 1, @b3);
DECLARE @i INT = 1, @st NVARCHAR(30), @bulk BIT, @pay DECIMAL(10,2);
SET @pick = DATEADD(MINUTE, 1200, CAST(DATEADD(DAY, 1, @today) AS DATETIME2));
WHILE @i <= 6
BEGIN
    SELECT @b = branch_id, @st = status, @guest = guest, @bulk = IIF(status = N'AWAITING_APPROVAL', 1, 0) FROM @live WHERE ord = @i;
    SET @slot = (SELECT slot_id FROM pickup_slots WHERE branch_id = @b AND start_time = '20:00');
    INSERT INTO orders (customer_id, staff_id, branch_id, slot_id, pickup_date, promised_at, order_type, status, payment_status, payment_method, guest_name, guest_phone, note)
    SELECT a.account_id, IIF(@st = N'CONFIRMED', (SELECT MIN(account_id) FROM accounts WHERE branch_id = @b AND role = N'STAFF'), NULL), @b, @slot, CAST(@pick AS DATE), @pick,
           IIF(@bulk = 1, N'BULK', N'NORMAL'), @st, IIF(@bulk = 1, N'DEPOSIT_PAID', N'PAID'), N'BANK_TRANSFER', @guest, IIF(@guest IS NULL, NULL, N'0955555555'),
           CASE @i WHEN 1 THEN N'Ít đá giúp mình' WHEN 4 THEN N'Đặt cho buổi họp công ty' END
    FROM @live l JOIN accounts a ON a.username = l.username WHERE l.ord = @i;
    SET @order = SCOPE_IDENTITY();
    INSERT INTO order_dishes (order_id, dish_id, quantity, unit_price)
    SELECT @order, d.dish_id, x.q, d.price FROM @live l CROSS APPLY (VALUES (l.d1, l.q1), (l.d2, l.q2)) x(name, q) JOIN dishes d ON d.dish_name = x.name WHERE l.ord = @i;
    SELECT @sub = SUM(quantity * unit_price), @qty = SUM(quantity) FROM order_dishes WHERE order_id = @order;
    SET @pay = IIF(@bulk = 1, @sub / 2, @sub);
    UPDATE orders SET sub_total = @sub, total_amount = @sub, total_quantity = @qty, deposit_required = IIF(@bulk = 1, @pay, 0) WHERE order_id = @order;
    INSERT INTO payments (order_id, payment_type, payment_method, amount, status, transaction_code, paid_at, receiving_account_id)
    VALUES (@order, IIF(@bulk = 1, N'DEPOSIT', N'FULL'), N'BANK_TRANSFER', @pay, N'SUCCESS', CONCAT(N'DEMO-', FORMAT(@order, '00000')), SYSDATETIME(), @bank);
    SET @i += 1;
END;

UPDATE a SET completed_orders = (SELECT COUNT(*) FROM orders o WHERE o.customer_id = a.account_id AND o.status = N'COMPLETED')
FROM accounts a WHERE a.username LIKE N'customer%';

COMMIT;
SELECT (SELECT COUNT(*) FROM branches) AS chi_nhanh, (SELECT COUNT(*) FROM dishes) AS mon, (SELECT COUNT(*) FROM accounts) AS tai_khoan, (SELECT COUNT(*) FROM orders) AS don_hang;
