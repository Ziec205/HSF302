-- =====================================================================
-- V14: PayOS payment link kept on the payment row, so the QR page can be
-- reopened without creating a new link, and webhooks can find the payment.
-- =====================================================================
ALTER TABLE payments ADD payos_order_code BIGINT NULL;
ALTER TABLE payments ADD checkout_url NVARCHAR(500) NULL;
ALTER TABLE payments ADD qr_code NVARCHAR(1000) NULL;
ALTER TABLE payments ADD link_expires_at DATETIME2(6) NULL;
GO
CREATE UNIQUE INDEX ux_payments_payos_order_code ON payments(payos_order_code) WHERE payos_order_code IS NOT NULL;
