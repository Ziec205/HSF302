-- =====================================================================
-- V3: Support SMTP email verification and Google OAuth2 login on accounts
-- =====================================================================

-- Allow NULL phone for Google OAuth2 accounts while keeping uniqueness for non-null phones
ALTER TABLE accounts DROP CONSTRAINT uq_accounts_phone;
ALTER TABLE accounts ALTER COLUMN phone NVARCHAR(20) NULL;
CREATE UNIQUE INDEX ux_accounts_phone ON accounts(phone) WHERE phone IS NOT NULL;

-- Track auth provider and email verification state (existing V2 accounts default to verified LOCAL)
ALTER TABLE accounts ADD auth_provider NVARCHAR(20) NOT NULL CONSTRAINT df_accounts_auth_provider DEFAULT 'LOCAL'
    CONSTRAINT ck_accounts_auth_provider CHECK (auth_provider IN ('LOCAL', 'GOOGLE'));
ALTER TABLE accounts ADD email_verified BIT NOT NULL CONSTRAINT df_accounts_email_verified DEFAULT 1;
ALTER TABLE accounts ADD verification_token NVARCHAR(100) NULL;
ALTER TABLE accounts ADD verification_token_expires_at DATETIME2(6) NULL;
