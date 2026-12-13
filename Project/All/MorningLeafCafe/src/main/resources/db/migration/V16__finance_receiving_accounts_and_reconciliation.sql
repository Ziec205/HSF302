-- Finance (lecturer feedback 5): every payment and refund is tied to the account that really
-- received or paid the money, and Admin reconciles each account day by day.

-- Where money lands: the chain's bank account behind PayOS (QR) and one cash drawer per branch.
CREATE TABLE receiving_accounts (
    account_id     INT IDENTITY(1,1) CONSTRAINT pk_receiving_accounts PRIMARY KEY,
    account_type   NVARCHAR(20)  NOT NULL CONSTRAINT ck_receiving_accounts_type CHECK (account_type IN ('BANK','CASH')),
    account_name   NVARCHAR(100) NOT NULL,
    bank_name      NVARCHAR(100) NULL,
    account_number NVARCHAR(50)  NULL,
    account_holder NVARCHAR(100) NULL,
    branch_id      INT           NULL CONSTRAINT fk_receiving_accounts_branch REFERENCES branches(branch_id),
    is_active      BIT           NOT NULL CONSTRAINT df_receiving_accounts_active DEFAULT 1,
    created_at     DATETIME2     NOT NULL CONSTRAINT df_receiving_accounts_created DEFAULT SYSDATETIME()
);
GO

-- One cash drawer per branch, one bank account for the whole chain.
CREATE UNIQUE INDEX ux_receiving_accounts_cash_branch ON receiving_accounts(branch_id) WHERE account_type = 'CASH';
GO

INSERT INTO receiving_accounts (account_type, account_name)
VALUES (N'BANK', N'PayOS settlement account (chain)');

INSERT INTO receiving_accounts (account_type, account_name, branch_id)
SELECT N'CASH', N'Cash drawer – ' + b.branch_name, b.branch_id FROM branches b;

ALTER TABLE payments ADD receiving_account_id INT NULL
    CONSTRAINT fk_payments_receiving_account REFERENCES receiving_accounts(account_id);
GO

-- Existing settled payments: cash goes to the drawer of the order's branch, the rest to the bank account.
UPDATE p SET receiving_account_id = ra.account_id
FROM payments p
JOIN orders o ON o.order_id = p.order_id
JOIN receiving_accounts ra ON ra.account_type = 'CASH' AND ra.branch_id = o.branch_id
WHERE p.status = 'SUCCESS' AND (p.payment_method = 'CASH' OR p.transaction_code = 'CASH');

UPDATE payments SET receiving_account_id = (SELECT MIN(account_id) FROM receiving_accounts WHERE account_type = 'BANK')
WHERE status = 'SUCCESS' AND receiving_account_id IS NULL;

-- Daily reconciliation of one account: what the system expects vs what the bank statement / cash count shows.
CREATE TABLE reconciliations (
    reconciliation_id INT IDENTITY(1,1) CONSTRAINT pk_reconciliations PRIMARY KEY,
    recon_date        DATE          NOT NULL,
    account_id        INT           NOT NULL CONSTRAINT fk_reconciliations_account REFERENCES receiving_accounts(account_id),
    expected_amount   DECIMAL(14,2) NOT NULL,
    actual_amount     DECIMAL(14,2) NOT NULL,
    difference        DECIMAL(14,2) NOT NULL,
    status            NVARCHAR(20)  NOT NULL CONSTRAINT ck_reconciliations_status CHECK (status IN ('MATCHED','MISMATCH')),
    note              NVARCHAR(500) NULL,
    reconciled_by     INT           NOT NULL CONSTRAINT fk_reconciliations_by REFERENCES accounts(account_id),
    reconciled_at     DATETIME2     NOT NULL CONSTRAINT df_reconciliations_at DEFAULT SYSDATETIME(),
    CONSTRAINT uq_reconciliations_day_account UNIQUE (recon_date, account_id)
);
