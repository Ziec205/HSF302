-- Business settings that Admin can change from /admin/settings without restarting the app.
-- Values here are the starting point; application.properties keeps the same keys as a fallback.
CREATE TABLE system_settings (
    setting_key   NVARCHAR(100) NOT NULL CONSTRAINT pk_system_settings PRIMARY KEY,
    setting_value NVARCHAR(200) NOT NULL,
    updated_at    DATETIME2     NOT NULL CONSTRAINT df_system_settings_updated DEFAULT SYSDATETIME(),
    updated_by    INT           NULL CONSTRAINT fk_system_settings_account REFERENCES accounts(account_id)
);

INSERT INTO system_settings (setting_key, setting_value) VALUES
 (N'order.full-prepay-max-items', N'5'),
 (N'order.bulk-deposit-percent',  N'50'),
 (N'order.normal-max-items',      N'20'),
 (N'order.bulk-min-hours-ahead',  N'24'),
 (N'order.payment-hold-minutes',  N'15'),
 (N'order.max-active-orders',     N'2'),
 (N'order.free-cancel-hours',     N'2'),
 (N'order.pre-order-discount-percent', N'5');
