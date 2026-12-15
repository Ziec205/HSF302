-- =====================================================================
-- F15 & F16: Customer date of birth + Automated Voucher Campaigns
-- =====================================================================

IF COL_LENGTH('accounts', 'date_of_birth') IS NULL
BEGIN
    ALTER TABLE accounts ADD date_of_birth DATE NULL;
END;

CREATE TABLE voucher_campaigns (
    campaign_id          INT IDENTITY(1,1) PRIMARY KEY,
    campaign_name        NVARCHAR(120) NOT NULL,
    trigger_type         NVARCHAR(30)  NOT NULL,
    audience_type        NVARCHAR(30)  NOT NULL,
    min_completed_orders INT           NOT NULL DEFAULT 0,
    voucher_id           INT           NOT NULL REFERENCES vouchers(voucher_id),
    valid_days           INT           NOT NULL DEFAULT 30,
    event_month          INT           NULL,
    event_day            INT           NULL,
    start_date           DATE          NULL,
    end_date             DATE          NULL,
    is_active            BIT           NOT NULL DEFAULT 1,
    created_by           INT           NULL REFERENCES accounts(account_id),
    created_at           DATETIME2     NOT NULL DEFAULT SYSDATETIME(),
    CONSTRAINT CK_voucher_campaigns_trigger  CHECK (trigger_type IN ('BIRTHDAY', 'HOLIDAY', 'PROMO_RANGE')),
    CONSTRAINT CK_voucher_campaigns_audience CHECK (audience_type IN ('ALL_CUSTOMERS', 'MIN_COMPLETED_ORDERS')),
    CONSTRAINT CK_voucher_campaigns_min_ord  CHECK (min_completed_orders >= 0),
    CONSTRAINT CK_voucher_campaigns_valid    CHECK (valid_days >= 1)
);

CREATE TABLE voucher_campaign_claims (
    claim_id            INT IDENTITY(1,1) PRIMARY KEY,
    campaign_id         INT       NOT NULL REFERENCES voucher_campaigns(campaign_id),
    customer_id         INT       NOT NULL REFERENCES accounts(account_id),
    event_year          INT       NOT NULL,
    customer_voucher_id INT       NULL REFERENCES customer_vouchers(id),
    claimed_at          DATETIME2 NOT NULL DEFAULT SYSDATETIME(),
    CONSTRAINT UQ_campaign_customer_year UNIQUE (campaign_id, customer_id, event_year)
);
