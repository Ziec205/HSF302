-- =====================================================================
-- V22: the interface is in Vietnamese, so the account names seeded by V16 are too.
-- Names an Admin already changed are left alone.
-- =====================================================================
UPDATE receiving_accounts SET account_name = N'Tài khoản thanh toán QR (toàn chuỗi)'
WHERE account_type = 'BANK' AND account_name = N'PayOS settlement account (chain)';

UPDATE receiving_accounts SET account_name = N'Két tiền mặt – ' + SUBSTRING(account_name, LEN(N'Cash drawer – ') + 2, 100)
WHERE account_type = 'CASH' AND account_name LIKE N'Cash drawer – %';
