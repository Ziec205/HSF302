-- =====================================================================
-- Morning Leaf Cafe - schema (SQL Server)
-- Follows Conceptual DB v2: Category, Dish (+ media), Branch, Combo (per branch),
-- PickupSlot, Order, Payment, Voucher (+ CustomerVoucher), RecurringOrder,
-- and Account for the 4 roles (Admin, Manager, Staff, Customer).
-- Never edit this file after it ran: add V3__..., V4__... instead.
-- =====================================================================

-- ---------- Accounts and branches (circular FK added after both tables) ----------
CREATE TABLE accounts (
    account_id       INT IDENTITY(1,1) NOT NULL CONSTRAINT pk_accounts PRIMARY KEY,
    username         NVARCHAR(50)  NOT NULL CONSTRAINT uq_accounts_username UNIQUE,
    password         NVARCHAR(100) NOT NULL,
    full_name        NVARCHAR(100) NOT NULL,
    email            NVARCHAR(100) NOT NULL CONSTRAINT uq_accounts_email UNIQUE,
    phone            NVARCHAR(20)  NOT NULL CONSTRAINT uq_accounts_phone UNIQUE,
    role             NVARCHAR(30)  NOT NULL CONSTRAINT ck_accounts_role CHECK (role IN ('ADMIN','MANAGER','STAFF','CUSTOMER')),
    status           NVARCHAR(30)  NOT NULL CONSTRAINT df_accounts_status DEFAULT 'ACTIVE'
                                   CONSTRAINT ck_accounts_status CHECK (status IN ('ACTIVE','LOCKED')),
    branch_id        INT NULL,          -- Works At (Staff) / branch run by a Manager
    manager_id       INT NULL,          -- Staff -> Manager who created / supervises the staff
    created_by       INT NULL,
    no_show_count    INT NOT NULL CONSTRAINT df_accounts_no_show DEFAULT 0,
    cancel_count     INT NOT NULL CONSTRAINT df_accounts_cancel DEFAULT 0,
    completed_orders INT NOT NULL CONSTRAINT df_accounts_completed DEFAULT 0,
    created_at       DATETIME2(6) NOT NULL CONSTRAINT df_accounts_created DEFAULT SYSDATETIME(),
    CONSTRAINT fk_accounts_manager    FOREIGN KEY (manager_id) REFERENCES accounts(account_id),
    CONSTRAINT fk_accounts_created_by FOREIGN KEY (created_by) REFERENCES accounts(account_id)
);

CREATE TABLE branches (
    branch_id     INT IDENTITY(1,1) NOT NULL CONSTRAINT pk_branches PRIMARY KEY,
    branch_name   NVARCHAR(100) NOT NULL CONSTRAINT uq_branches_name UNIQUE,
    address       NVARCHAR(255) NOT NULL,
    phone         NVARCHAR(20)  NULL,
    open_time     TIME(7) NOT NULL,
    close_time    TIME(7) NOT NULL,
    status        NVARCHAR(30) NOT NULL CONSTRAINT df_branches_status DEFAULT 'OPEN'
                               CONSTRAINT ck_branches_status CHECK (status IN ('OPEN','TEMPORARILY_CLOSED','CLOSED')),
    image_url     NVARCHAR(500) NULL,
    manager_id    INT NULL,            -- Manages (1:1)
    created_by    INT NULL,            -- Admin
    closed_at     DATETIME2(6) NULL,
    closed_reason NVARCHAR(500) NULL,
    CONSTRAINT ck_branches_hours CHECK (open_time < close_time),
    CONSTRAINT fk_branches_manager    FOREIGN KEY (manager_id) REFERENCES accounts(account_id),
    CONSTRAINT fk_branches_created_by FOREIGN KEY (created_by) REFERENCES accounts(account_id)
);
-- one manager runs at most one branch (NULLs allowed many times)
CREATE UNIQUE INDEX ux_branches_manager ON branches(manager_id) WHERE manager_id IS NOT NULL;

ALTER TABLE accounts ADD CONSTRAINT fk_accounts_branch FOREIGN KEY (branch_id) REFERENCES branches(branch_id);

-- ---------- Catalogue (Admin) ----------
CREATE TABLE categories (
    category_id   INT IDENTITY(1,1) NOT NULL CONSTRAINT pk_categories PRIMARY KEY,
    category_name NVARCHAR(100) NOT NULL CONSTRAINT uq_categories_name UNIQUE,
    type          NVARCHAR(30)  NOT NULL CONSTRAINT ck_categories_type CHECK (type IN ('FOOD','DRINK')),
    description   NVARCHAR(255) NULL,
    is_active     BIT NOT NULL CONSTRAINT df_categories_active DEFAULT 1
);

CREATE TABLE dishes (
    dish_id       INT IDENTITY(1,1) NOT NULL CONSTRAINT pk_dishes PRIMARY KEY,
    dish_name     NVARCHAR(100) NOT NULL CONSTRAINT uq_dishes_name UNIQUE,
    description   NVARCHAR(500) NULL,
    price         DECIMAL(10,2) NOT NULL CONSTRAINT ck_dishes_price CHECK (price > 0),
    thumbnail_url NVARCHAR(500) NULL,
    is_active     BIT NOT NULL CONSTRAINT df_dishes_active DEFAULT 1,
    category_id   INT NOT NULL CONSTRAINT fk_dishes_category REFERENCES categories(category_id),
    created_by    INT NULL CONSTRAINT fk_dishes_created_by REFERENCES accounts(account_id)
);

CREATE TABLE dish_media (
    media_id    INT IDENTITY(1,1) NOT NULL CONSTRAINT pk_dish_media PRIMARY KEY,
    dish_id     INT NOT NULL CONSTRAINT fk_dish_media_dish REFERENCES dishes(dish_id) ON DELETE CASCADE,
    media_type  NVARCHAR(30) NOT NULL CONSTRAINT ck_dish_media_type CHECK (media_type IN ('IMAGE','VIDEO')),
    url         NVARCHAR(500) NOT NULL,
    caption     NVARCHAR(255) NULL,
    sort_order  INT NOT NULL CONSTRAINT df_dish_media_sort DEFAULT 0,
    uploaded_at DATETIME2(6) NOT NULL CONSTRAINT df_dish_media_uploaded DEFAULT SYSDATETIME()
);
CREATE INDEX ix_dish_media_dish ON dish_media(dish_id, sort_order);

-- Sells item (Branch M:N Dish)
CREATE TABLE branch_dishes (
    id           INT IDENTITY(1,1) NOT NULL CONSTRAINT pk_branch_dishes PRIMARY KEY,
    branch_id    INT NOT NULL CONSTRAINT fk_branch_dishes_branch REFERENCES branches(branch_id),
    dish_id      INT NOT NULL CONSTRAINT fk_branch_dishes_dish REFERENCES dishes(dish_id),
    is_available BIT NOT NULL CONSTRAINT df_branch_dishes_available DEFAULT 1,
    daily_quota  INT NOT NULL CONSTRAINT df_branch_dishes_quota DEFAULT 50 CONSTRAINT ck_branch_dishes_quota CHECK (daily_quota >= 0),
    CONSTRAINT uq_branch_dishes UNIQUE (branch_id, dish_id)
);

-- ---------- Combos (Manager, per branch) ----------
CREATE TABLE combos (
    combo_id    INT IDENTITY(1,1) NOT NULL CONSTRAINT pk_combos PRIMARY KEY,
    branch_id   INT NOT NULL CONSTRAINT fk_combos_branch REFERENCES branches(branch_id),
    combo_name  NVARCHAR(100) NOT NULL,
    description NVARCHAR(500) NULL,
    combo_price DECIMAL(10,2) NOT NULL CONSTRAINT ck_combos_price CHECK (combo_price > 0),
    image_url   NVARCHAR(500) NULL,
    start_date  DATE NULL,
    end_date    DATE NULL,
    is_active   BIT NOT NULL CONSTRAINT df_combos_active DEFAULT 1,
    created_by  INT NULL CONSTRAINT fk_combos_created_by REFERENCES accounts(account_id),
    CONSTRAINT uq_combos_branch_name UNIQUE (branch_id, combo_name),
    CONSTRAINT ck_combos_dates CHECK (start_date IS NULL OR end_date IS NULL OR start_date <= end_date)
);

CREATE TABLE combo_dishes (
    id       INT IDENTITY(1,1) NOT NULL CONSTRAINT pk_combo_dishes PRIMARY KEY,
    combo_id INT NOT NULL CONSTRAINT fk_combo_dishes_combo REFERENCES combos(combo_id) ON DELETE CASCADE,
    dish_id  INT NOT NULL CONSTRAINT fk_combo_dishes_dish REFERENCES dishes(dish_id),
    quantity INT NOT NULL CONSTRAINT df_combo_dishes_qty DEFAULT 1 CONSTRAINT ck_combo_dishes_qty CHECK (quantity > 0),
    CONSTRAINT uq_combo_dishes UNIQUE (combo_id, dish_id)
);

-- ---------- Pickup slots (Opens) ----------
CREATE TABLE pickup_slots (
    slot_id    INT IDENTITY(1,1) NOT NULL CONSTRAINT pk_pickup_slots PRIMARY KEY,
    branch_id  INT NOT NULL CONSTRAINT fk_pickup_slots_branch REFERENCES branches(branch_id),
    start_time TIME(7) NOT NULL,
    end_time   TIME(7) NOT NULL,
    max_items  INT NOT NULL CONSTRAINT df_pickup_slots_items DEFAULT 40 CONSTRAINT ck_pickup_slots_items CHECK (max_items > 0),
    max_orders INT NOT NULL CONSTRAINT df_pickup_slots_orders DEFAULT 15 CONSTRAINT ck_pickup_slots_orders CHECK (max_orders > 0),
    is_active  BIT NOT NULL CONSTRAINT df_pickup_slots_active DEFAULT 1,
    CONSTRAINT ck_pickup_slots_time CHECK (start_time < end_time)
);

-- ---------- Vouchers (Admin) ----------
CREATE TABLE vouchers (
    voucher_id         INT IDENTITY(1,1) NOT NULL CONSTRAINT pk_vouchers PRIMARY KEY,
    code               NVARCHAR(50)  NOT NULL CONSTRAINT uq_vouchers_code UNIQUE,
    voucher_name       NVARCHAR(100) NOT NULL,
    description        NVARCHAR(500) NULL,
    voucher_type       NVARCHAR(30) NOT NULL CONSTRAINT ck_vouchers_type CHECK (voucher_type IN ('PUBLIC','PERSONAL')),
    purpose            NVARCHAR(30) NOT NULL CONSTRAINT df_vouchers_purpose DEFAULT 'GENERAL'
                       CONSTRAINT ck_vouchers_purpose CHECK (purpose IN ('GENERAL','PRE_ORDER','LATE_COMPENSATION','CANCEL_COMPENSATION')),
    discount_type      NVARCHAR(30) NOT NULL CONSTRAINT ck_vouchers_discount_type CHECK (discount_type IN ('PERCENT','FIXED_AMOUNT')),
    discount_value     DECIMAL(10,2) NOT NULL CONSTRAINT ck_vouchers_value CHECK (discount_value > 0),
    max_discount       DECIMAL(10,2) NULL,
    min_order_amount   DECIMAL(10,2) NOT NULL CONSTRAINT df_vouchers_min DEFAULT 0,
    start_at           DATETIME2(6) NULL,
    end_at             DATETIME2(6) NULL,
    valid_days         INT NULL,
    usage_limit        INT NULL,
    per_customer_limit INT NOT NULL CONSTRAINT df_vouchers_per_customer DEFAULT 1,
    used_count         INT NOT NULL CONSTRAINT df_vouchers_used DEFAULT 0,
    branch_id          INT NULL CONSTRAINT fk_vouchers_branch REFERENCES branches(branch_id),
    is_active          BIT NOT NULL CONSTRAINT df_vouchers_active DEFAULT 1,
    created_by         INT NOT NULL CONSTRAINT fk_vouchers_created_by REFERENCES accounts(account_id),
    created_at         DATETIME2(6) NOT NULL CONSTRAINT df_vouchers_created DEFAULT SYSDATETIME(),
    CONSTRAINT ck_vouchers_percent CHECK (discount_type <> 'PERCENT' OR discount_value <= 100),
    CONSTRAINT ck_vouchers_dates CHECK (start_at IS NULL OR end_at IS NULL OR start_at < end_at)
);

-- ---------- Recurring weekly orders ----------
CREATE TABLE recurring_orders (
    recurring_order_id  INT IDENTITY(1,1) NOT NULL CONSTRAINT pk_recurring_orders PRIMARY KEY,
    customer_id         INT NOT NULL CONSTRAINT fk_recurring_orders_customer REFERENCES accounts(account_id),
    branch_id           INT NOT NULL CONSTRAINT fk_recurring_orders_branch REFERENCES branches(branch_id),
    slot_id             INT NOT NULL CONSTRAINT fk_recurring_orders_slot REFERENCES pickup_slots(slot_id),
    days_of_week        NVARCHAR(100) NOT NULL,
    start_date          DATE NOT NULL,
    end_date            DATE NULL,
    payment_method      NVARCHAR(30) NOT NULL CONSTRAINT ck_recurring_orders_method CHECK (payment_method IN ('CASH','BANK_TRANSFER','E_WALLET')),
    note                NVARCHAR(500) NULL,
    is_active           BIT NOT NULL CONSTRAINT df_recurring_orders_active DEFAULT 1,
    last_generated_date DATE NULL,
    created_at          DATETIME2(6) NOT NULL CONSTRAINT df_recurring_orders_created DEFAULT SYSDATETIME(),
    CONSTRAINT ck_recurring_orders_dates CHECK (end_date IS NULL OR start_date <= end_date)
);

CREATE TABLE recurring_order_items (
    id                 INT IDENTITY(1,1) NOT NULL CONSTRAINT pk_recurring_order_items PRIMARY KEY,
    recurring_order_id INT NOT NULL CONSTRAINT fk_recurring_items_plan REFERENCES recurring_orders(recurring_order_id) ON DELETE CASCADE,
    dish_id            INT NULL CONSTRAINT fk_recurring_items_dish REFERENCES dishes(dish_id),
    combo_id           INT NULL CONSTRAINT fk_recurring_items_combo REFERENCES combos(combo_id),
    quantity           INT NOT NULL CONSTRAINT df_recurring_items_qty DEFAULT 1 CONSTRAINT ck_recurring_items_qty CHECK (quantity > 0),
    -- exactly one of dish / combo
    CONSTRAINT ck_recurring_items_one CHECK ((dish_id IS NULL AND combo_id IS NOT NULL) OR (dish_id IS NOT NULL AND combo_id IS NULL))
);

-- ---------- Orders ----------
CREATE TABLE orders (
    order_id            INT IDENTITY(1,1) NOT NULL CONSTRAINT pk_orders PRIMARY KEY,
    customer_id         INT NOT NULL CONSTRAINT fk_orders_customer REFERENCES accounts(account_id),
    staff_id            INT NULL CONSTRAINT fk_orders_staff REFERENCES accounts(account_id),
    branch_id           INT NOT NULL CONSTRAINT fk_orders_branch REFERENCES branches(branch_id),
    slot_id             INT NOT NULL CONSTRAINT fk_orders_slot REFERENCES pickup_slots(slot_id),
    voucher_id          INT NULL CONSTRAINT fk_orders_voucher REFERENCES vouchers(voucher_id),
    recurring_order_id  INT NULL CONSTRAINT fk_orders_recurring REFERENCES recurring_orders(recurring_order_id),
    order_date          DATETIME2(6) NOT NULL CONSTRAINT df_orders_date DEFAULT SYSDATETIME(),
    pickup_date         DATE NOT NULL,
    promised_at         DATETIME2(6) NOT NULL,
    order_type          NVARCHAR(30) NOT NULL CONSTRAINT df_orders_type DEFAULT 'NORMAL' CONSTRAINT ck_orders_type CHECK (order_type IN ('NORMAL','BULK')),
    is_pre_order        BIT NOT NULL CONSTRAINT df_orders_pre DEFAULT 0,
    sub_total           DECIMAL(12,2) NOT NULL CONSTRAINT df_orders_sub DEFAULT 0,
    pre_order_discount  DECIMAL(12,2) NOT NULL CONSTRAINT df_orders_pre_disc DEFAULT 0,
    voucher_discount    DECIMAL(12,2) NOT NULL CONSTRAINT df_orders_voucher_disc DEFAULT 0,
    total_amount        DECIMAL(12,2) NOT NULL CONSTRAINT df_orders_total DEFAULT 0,
    deposit_required    DECIMAL(12,2) NOT NULL CONSTRAINT df_orders_deposit DEFAULT 0,
    total_quantity      INT NOT NULL CONSTRAINT df_orders_qty DEFAULT 0,
    status              NVARCHAR(30) NOT NULL CONSTRAINT df_orders_status DEFAULT 'PENDING'
                        CONSTRAINT ck_orders_status CHECK (status IN ('AWAITING_APPROVAL','PENDING','CONFIRMED','PREPARING','READY',
                                                                     'COMPLETED','CANCELLED','REJECTED','NO_SHOW','EXPIRED')),
    payment_status      NVARCHAR(30) NOT NULL CONSTRAINT df_orders_pay_status DEFAULT 'UNPAID'
                        CONSTRAINT ck_orders_pay_status CHECK (payment_status IN ('UNPAID','DEPOSIT_PAID','PAID','REFUND_PENDING','REFUNDED')),
    payment_method      NVARCHAR(30) NOT NULL CONSTRAINT df_orders_method DEFAULT 'CASH'
                        CONSTRAINT ck_orders_method CHECK (payment_method IN ('CASH','BANK_TRANSFER','E_WALLET')),
    payment_deadline    DATETIME2(6) NULL,
    ready_at            DATETIME2(6) NULL,
    completed_at        DATETIME2(6) NULL,
    cancelled_at        DATETIME2(6) NULL,
    is_late_compensated BIT NOT NULL CONSTRAINT df_orders_late DEFAULT 0,
    note                NVARCHAR(500) NULL,
    status_reason       NVARCHAR(500) NULL,
    CONSTRAINT ck_orders_total CHECK (total_amount >= 0)
);
CREATE INDEX ix_orders_branch_day   ON orders(branch_id, pickup_date, status);
CREATE INDEX ix_orders_slot_day     ON orders(slot_id, pickup_date, status);
CREATE INDEX ix_orders_customer     ON orders(customer_id, order_date);
-- a recurring plan creates at most one order per day
CREATE UNIQUE INDEX ux_orders_recurring_day ON orders(recurring_order_id, pickup_date) WHERE recurring_order_id IS NOT NULL;

CREATE TABLE order_dishes (
    id         INT IDENTITY(1,1) NOT NULL CONSTRAINT pk_order_dishes PRIMARY KEY,
    order_id   INT NOT NULL CONSTRAINT fk_order_dishes_order REFERENCES orders(order_id) ON DELETE CASCADE,
    dish_id    INT NOT NULL CONSTRAINT fk_order_dishes_dish REFERENCES dishes(dish_id),
    quantity   INT NOT NULL CONSTRAINT ck_order_dishes_qty CHECK (quantity > 0),
    unit_price DECIMAL(10,2) NOT NULL
);

CREATE TABLE order_combos (
    id                  INT IDENTITY(1,1) NOT NULL CONSTRAINT pk_order_combos PRIMARY KEY,
    order_id            INT NOT NULL CONSTRAINT fk_order_combos_order REFERENCES orders(order_id) ON DELETE CASCADE,
    combo_id            INT NOT NULL CONSTRAINT fk_order_combos_combo REFERENCES combos(combo_id),
    quantity            INT NOT NULL CONSTRAINT ck_order_combos_qty CHECK (quantity > 0),
    unit_price          DECIMAL(10,2) NOT NULL,
    original_unit_price DECIMAL(10,2) NOT NULL
);

CREATE TABLE payments (
    payment_id       INT IDENTITY(1,1) NOT NULL CONSTRAINT pk_payments PRIMARY KEY,
    order_id         INT NOT NULL CONSTRAINT fk_payments_order REFERENCES orders(order_id) ON DELETE CASCADE,
    payment_type     NVARCHAR(30) NOT NULL CONSTRAINT ck_payments_type CHECK (payment_type IN ('DEPOSIT','FULL','REMAINING','REFUND')),
    payment_method   NVARCHAR(30) NOT NULL CONSTRAINT ck_payments_method CHECK (payment_method IN ('CASH','BANK_TRANSFER','E_WALLET')),
    amount           DECIMAL(12,2) NOT NULL CONSTRAINT ck_payments_amount CHECK (amount > 0),
    status           NVARCHAR(30) NOT NULL CONSTRAINT df_payments_status DEFAULT 'PENDING'
                     CONSTRAINT ck_payments_status CHECK (status IN ('PENDING','SUCCESS','FAILED','CANCELLED')),
    transaction_code NVARCHAR(50) NULL,
    processed_by     INT NULL CONSTRAINT fk_payments_processed_by REFERENCES accounts(account_id),
    created_at       DATETIME2(6) NOT NULL CONSTRAINT df_payments_created DEFAULT SYSDATETIME(),
    paid_at          DATETIME2(6) NULL,
    note             NVARCHAR(255) NULL
);
CREATE INDEX ix_payments_order ON payments(order_id);

-- PERSONAL vouchers given to one customer (by Admin, or by the system as compensation)
CREATE TABLE customer_vouchers (
    id              INT IDENTITY(1,1) NOT NULL CONSTRAINT pk_customer_vouchers PRIMARY KEY,
    voucher_id      INT NOT NULL CONSTRAINT fk_customer_vouchers_voucher REFERENCES vouchers(voucher_id),
    customer_id     INT NOT NULL CONSTRAINT fk_customer_vouchers_customer REFERENCES accounts(account_id),
    status          NVARCHAR(30) NOT NULL CONSTRAINT df_customer_vouchers_status DEFAULT 'AVAILABLE'
                    CONSTRAINT ck_customer_vouchers_status CHECK (status IN ('AVAILABLE','USED','EXPIRED','REVOKED')),
    issued_at       DATETIME2(6) NOT NULL CONSTRAINT df_customer_vouchers_issued DEFAULT SYSDATETIME(),
    expires_at      DATETIME2(6) NULL,
    used_at         DATETIME2(6) NULL,
    used_order_id   INT NULL CONSTRAINT fk_customer_vouchers_used_order REFERENCES orders(order_id),
    source_order_id INT NULL CONSTRAINT fk_customer_vouchers_source_order REFERENCES orders(order_id),
    issued_by       INT NULL CONSTRAINT fk_customer_vouchers_issued_by REFERENCES accounts(account_id),
    note            NVARCHAR(255) NULL
);
CREATE INDEX ix_customer_vouchers_customer ON customer_vouchers(customer_id, status);
