-- =====================================================================
-- V6: Add optional address column to accounts and seed sample addresses
-- =====================================================================

ALTER TABLE accounts ADD address NVARCHAR(255) NULL;
GO

UPDATE accounts SET address = N'120 Le Loi, District 1, Ho Chi Minh City'      WHERE username = 'admin';
UPDATE accounts SET address = N'142 Willow Grove Ave, District 1, HCMC'        WHERE username = 'manager1';
UPDATE accounts SET address = N'88 Riverwalk Ln, Binh Thanh District, HCMC'    WHERE username = 'manager2';
UPDATE accounts SET address = N'45 Nguyen Hue, District 1, Ho Chi Minh City'   WHERE username = 'staff1';
UPDATE accounts SET address = N'72 Hai Ba Trung, District 1, Ho Chi Minh City' WHERE username = 'staff2';
UPDATE accounts SET address = N'19 Dien Bien Phu, Binh Thanh District, HCMC'   WHERE username = 'staff3';
UPDATE accounts SET address = N'256 Vo Van Tan, District 3, Ho Chi Minh City'  WHERE username = 'customer1';
UPDATE accounts SET address = N'91 Phan Xich Long, Phu Nhuan District, HCMC'   WHERE username = 'customer2';
