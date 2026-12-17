-- =====================================================================
-- V15: Branch Ingredient Stock and Stock History (lecturer feedback 7, branch part)
-- Stock (branch_ingredients): Current quantity of each ingredient per branch, always in the ingredient's base_unit (V14).
-- History (stock_movements): Every stock change (import, dispose, adjust, order use/return); rows are never updated or deleted.
-- Order movements keep the exact quantity taken, so cancel/reject/expire returns it even if the recipe changed later.
-- =====================================================================

-- One row per branch + ingredient; min_quantity is the low-stock alert level (0 = no alert)
CREATE TABLE branch_ingredients (
    branch_ingredient_id INT IDENTITY(1,1) NOT NULL CONSTRAINT pk_branch_ingredients PRIMARY KEY,
    branch_id            INT               NOT NULL CONSTRAINT fk_branch_ingredients_branch REFERENCES branches(branch_id),
    ingredient_id        INT               NOT NULL CONSTRAINT fk_branch_ingredients_ingredient REFERENCES ingredients(ingredient_id),
    quantity             DECIMAL(18,6)     NOT NULL CONSTRAINT df_branch_ingredients_qty DEFAULT 0,
    min_quantity         DECIMAL(18,6)     NOT NULL CONSTRAINT df_branch_ingredients_min DEFAULT 0,
    updated_at           DATETIME2(6)      NOT NULL CONSTRAINT df_branch_ingredients_updated DEFAULT SYSDATETIME(),
    CONSTRAINT uq_branch_ingredients UNIQUE (branch_id, ingredient_id),
    CONSTRAINT ck_branch_ingredients_qty CHECK (quantity >= 0),
    CONSTRAINT ck_branch_ingredients_min CHECK (min_quantity >= 0)
);
CREATE INDEX ix_branch_ingredients_ingredient ON branch_ingredients(ingredient_id);

-- change_qty is signed (+ adds stock, - takes stock); input_quantity/input_unit keep what the Manager typed
-- Manual movements need created_by; ORDER_USE/ORDER_RETURN need order_id
CREATE TABLE stock_movements (
    movement_id    INT IDENTITY(1,1) NOT NULL CONSTRAINT pk_stock_movements PRIMARY KEY,
    branch_id      INT               NOT NULL CONSTRAINT fk_stock_movements_branch REFERENCES branches(branch_id),
    ingredient_id  INT               NOT NULL CONSTRAINT fk_stock_movements_ingredient REFERENCES ingredients(ingredient_id),
    movement_type  NVARCHAR(20)      NOT NULL,
    change_qty     DECIMAL(18,6)     NOT NULL,
    balance_after  DECIMAL(18,6)     NOT NULL,
    input_quantity DECIMAL(12,3)     NULL,
    input_unit     NVARCHAR(50)      NULL,
    order_id       INT               NULL     CONSTRAINT fk_stock_movements_order REFERENCES orders(order_id),
    note           NVARCHAR(255)     NULL,
    created_by     INT               NULL     CONSTRAINT fk_stock_movements_created_by REFERENCES accounts(account_id),
    created_at     DATETIME2(6)      NOT NULL CONSTRAINT df_stock_movements_created DEFAULT SYSDATETIME(),
    CONSTRAINT ck_stock_movements_type CHECK (movement_type IN ('IMPORT','DISPOSE_DAMAGED','DISPOSE_EXPIRED','ADJUST','ORDER_USE','ORDER_RETURN')),
    CONSTRAINT ck_stock_movements_balance CHECK (balance_after >= 0),
    CONSTRAINT ck_stock_movements_sign CHECK (
        (movement_type IN ('IMPORT','ORDER_RETURN') AND change_qty > 0)
        OR (movement_type IN ('DISPOSE_DAMAGED','DISPOSE_EXPIRED','ORDER_USE') AND change_qty < 0)
        OR (movement_type = 'ADJUST' AND change_qty <> 0)
    ),
    CONSTRAINT ck_stock_movements_source CHECK (
        (movement_type IN ('ORDER_USE','ORDER_RETURN') AND order_id IS NOT NULL)
        OR (movement_type NOT IN ('ORDER_USE','ORDER_RETURN') AND order_id IS NULL AND created_by IS NOT NULL)
    )
);
CREATE INDEX ix_stock_movements_branch_time ON stock_movements(branch_id, created_at DESC);
CREATE INDEX ix_stock_movements_ingredient ON stock_movements(ingredient_id);
-- One ORDER_USE and one ORDER_RETURN per order + ingredient (a second cancel cannot return stock twice)
CREATE UNIQUE INDEX uq_stock_movements_order ON stock_movements(order_id, ingredient_id, movement_type) WHERE order_id IS NOT NULL;

-- ---------- Seed Opening Stock (3 days of daily_quota, minimum level = 1 day) ----------
-- Per branch + ingredient: SUM(recipe base_quantity * daily_quota) over the dishes the branch sells
DECLARE @admin INT = (SELECT TOP 1 account_id FROM accounts WHERE role = N'ADMIN' ORDER BY account_id);

INSERT INTO branch_ingredients (branch_id, ingredient_id, quantity, min_quantity)
SELECT bd.branch_id, di.ingredient_id,
    SUM(di.base_quantity * bd.daily_quota) * 3,
    SUM(di.base_quantity * bd.daily_quota)
FROM branch_dishes bd
JOIN dish_ingredients di ON di.dish_id = bd.dish_id
GROUP BY bd.branch_id, di.ingredient_id
HAVING SUM(di.base_quantity * bd.daily_quota) > 0;

INSERT INTO stock_movements (branch_id, ingredient_id, movement_type, change_qty, balance_after, note, created_by)
SELECT bi.branch_id, bi.ingredient_id, N'IMPORT', bi.quantity, bi.quantity, N'Opening stock',
    COALESCE(b.manager_id, @admin)
FROM branch_ingredients bi
JOIN branches b ON b.branch_id = bi.branch_id;
