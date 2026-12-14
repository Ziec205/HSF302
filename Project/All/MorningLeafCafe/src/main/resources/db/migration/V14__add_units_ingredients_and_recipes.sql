-- =====================================================================
-- V14: Many-to-Many Units & Conversions, Ingredients, Item-Specific Packaging, and Dish Recipes
-- Tier 1 (units + unit_conversions): N-N unit graph with unit_type (MASS/VOLUME/COUNT/PACKAGING)
--        validated for incompatible groups and transitive mathematical consistency.
-- Tier 2 (ingredient_unit_conversions): Per-ingredient packaging units anchored to ingredient's base_unit.
-- Dish Recipes (dish_ingredients): Stores chosen unit/quantity + server-computed base_quantity for V15 stock deduction.
-- =====================================================================

CREATE TABLE units (
    unit_id    INT IDENTITY(1,1) NOT NULL CONSTRAINT pk_units PRIMARY KEY,
    unit_name  NVARCHAR(50)      NOT NULL CONSTRAINT uq_units_name UNIQUE,
    symbol     NVARCHAR(20)      NOT NULL CONSTRAINT uq_units_symbol UNIQUE,
    unit_type  NVARCHAR(20)      NOT NULL CONSTRAINT df_units_type DEFAULT 'MASS'
                                 CONSTRAINT ck_units_type CHECK (unit_type IN ('MASS','VOLUME','COUNT','PACKAGING')),
    is_active  BIT               NOT NULL CONSTRAINT df_units_active DEFAULT 1,
    created_at DATETIME2(6)      NOT NULL CONSTRAINT df_units_created DEFAULT SYSDATETIME()
);

-- Many-to-Many conversion edges: 1 from_unit = factor * to_unit (reverse 1/factor is inferred automatically)
CREATE TABLE unit_conversions (
    conversion_id INT IDENTITY(1,1) NOT NULL CONSTRAINT pk_unit_conversions PRIMARY KEY,
    from_unit_id  INT               NOT NULL CONSTRAINT fk_uc_from_unit REFERENCES units(unit_id),
    to_unit_id    INT               NOT NULL CONSTRAINT fk_uc_to_unit REFERENCES units(unit_id),
    factor        DECIMAL(18,6)     NOT NULL CONSTRAINT ck_uc_factor CHECK (factor > 0),
    CONSTRAINT ck_uc_not_self CHECK (from_unit_id <> to_unit_id),
    CONSTRAINT uq_uc_pair     UNIQUE (from_unit_id, to_unit_id)
);
CREATE INDEX ix_uc_from ON unit_conversions(from_unit_id);
CREATE INDEX ix_uc_to   ON unit_conversions(to_unit_id);

CREATE TABLE ingredients (
    ingredient_id   INT IDENTITY(1,1) NOT NULL CONSTRAINT pk_ingredients PRIMARY KEY,
    ingredient_name NVARCHAR(100)     NOT NULL CONSTRAINT uq_ingredients_name UNIQUE,
    base_unit_id    INT               NOT NULL CONSTRAINT fk_ingredients_base_unit REFERENCES units(unit_id),
    is_active       BIT               NOT NULL CONSTRAINT df_ingredients_active DEFAULT 1,
    created_by      INT               NULL     CONSTRAINT fk_ingredients_created_by REFERENCES accounts(account_id),
    created_at      DATETIME2(6)      NOT NULL CONSTRAINT df_ingredients_created DEFAULT SYSDATETIME()
);
CREATE INDEX ix_ingredients_base_unit ON ingredients(base_unit_id);

CREATE TABLE ingredient_unit_conversions (
    conversion_id  INT IDENTITY(1,1) NOT NULL CONSTRAINT pk_ingredient_unit_conversions PRIMARY KEY,
    ingredient_id  INT               NOT NULL CONSTRAINT fk_iuc_ingredient REFERENCES ingredients(ingredient_id) ON DELETE CASCADE,
    unit_name      NVARCHAR(50)      NOT NULL,
    to_base_factor DECIMAL(18,6)     NOT NULL CONSTRAINT ck_iuc_factor CHECK (to_base_factor > 0),
    is_active      BIT               NOT NULL CONSTRAINT df_iuc_active DEFAULT 1,
    CONSTRAINT uq_iuc_ingredient_unit UNIQUE (ingredient_id, unit_name)
);
CREATE INDEX ix_iuc_ingredient ON ingredient_unit_conversions(ingredient_id);

CREATE TABLE dish_ingredients (
    dish_ingredient_id INT IDENTITY(1,1) NOT NULL CONSTRAINT pk_dish_ingredients PRIMARY KEY,
    dish_id            INT               NOT NULL CONSTRAINT fk_dish_ingredients_dish REFERENCES dishes(dish_id) ON DELETE CASCADE,
    ingredient_id      INT               NOT NULL CONSTRAINT fk_dish_ingredients_ingredient REFERENCES ingredients(ingredient_id),
    quantity           DECIMAL(12,3)     NOT NULL CONSTRAINT ck_dish_ingredients_qty CHECK (quantity > 0),
    unit_id            INT               NULL     CONSTRAINT fk_dish_ingredients_unit REFERENCES units(unit_id),
    conversion_id      INT               NULL     CONSTRAINT fk_dish_ingredients_conversion REFERENCES ingredient_unit_conversions(conversion_id),
    base_quantity      DECIMAL(18,6)     NOT NULL CONSTRAINT ck_dish_ingredients_base_qty CHECK (base_quantity > 0),
    CONSTRAINT uq_dish_ingredients UNIQUE (dish_id, ingredient_id),
    CONSTRAINT ck_dish_ingredients_unit_choice CHECK (
        (unit_id IS NOT NULL AND conversion_id IS NULL)
        OR (unit_id IS NULL AND conversion_id IS NOT NULL)
    )
);
CREATE INDEX ix_dish_ingredients_dish ON dish_ingredients(dish_id);
CREATE INDEX ix_dish_ingredients_ingredient ON dish_ingredients(ingredient_id);

-- ---------- Seed Tier 1: Global Units ----------
INSERT INTO units (unit_name, symbol, unit_type) VALUES
    (N'Milligram',  N'mg',  N'MASS'),
    (N'Gram',       N'g',   N'MASS'),
    (N'Kilogram',   N'kg',  N'MASS'),
    (N'Milliliter', N'ml',  N'VOLUME'),
    (N'Liter',      N'l',   N'VOLUME'),
    (N'Piece',      N'pcs', N'COUNT'),
    (N'Dozen',      N'dz',  N'COUNT');

DECLARE @uMg  INT = (SELECT unit_id FROM units WHERE symbol = N'mg');
DECLARE @uG   INT = (SELECT unit_id FROM units WHERE symbol = N'g');
DECLARE @uKg  INT = (SELECT unit_id FROM units WHERE symbol = N'kg');
DECLARE @uMl  INT = (SELECT unit_id FROM units WHERE symbol = N'ml');
DECLARE @uL   INT = (SELECT unit_id FROM units WHERE symbol = N'l');
DECLARE @uPcs INT = (SELECT unit_id FROM units WHERE symbol = N'pcs');
DECLARE @uDz  INT = (SELECT unit_id FROM units WHERE symbol = N'dz');

-- ---------- Seed N-N Unit Conversions (1 from_unit = factor * to_unit) ----------
INSERT INTO unit_conversions (from_unit_id, to_unit_id, factor) VALUES
    (@uKg, @uG,   1000),
    (@uG,  @uMg,  1000),
    (@uL,  @uMl,  1000),
    (@uDz, @uPcs, 12);

-- ---------- Seed Ingredients ----------
DECLARE @admin INT = (SELECT TOP 1 account_id FROM accounts WHERE role = N'ADMIN' ORDER BY account_id);

INSERT INTO ingredients (ingredient_name, base_unit_id, created_by) VALUES
    (N'Coffee Beans',     @uG,   @admin),
    (N'Fresh Milk',       @uMl,  @admin),
    (N'Condensed Milk',   @uMl,  @admin),
    (N'Oat Milk',         @uMl,  @admin),
    (N'Matcha Powder',    @uG,   @admin),
    (N'Fresh Orange',     @uPcs, @admin),
    (N'Sourdough Bread',  @uPcs, @admin),
    (N'Avocado',          @uPcs, @admin),
    (N'Chicken Egg',      @uPcs, @admin),
    (N'Baguette',         @uPcs, @admin),
    (N'Liver Pate',       @uG,   @admin),
    (N'Pancake Flour',    @uG,   @admin),
    (N'Maple Syrup',      @uMl,  @admin),
    (N'Unsalted Butter',  @uG,   @admin),
    (N'Croissant Dough',  @uPcs, @admin);

DECLARE @iCoffee    INT = (SELECT ingredient_id FROM ingredients WHERE ingredient_name = N'Coffee Beans');
DECLARE @iMilk      INT = (SELECT ingredient_id FROM ingredients WHERE ingredient_name = N'Fresh Milk');
DECLARE @iCondMilk  INT = (SELECT ingredient_id FROM ingredients WHERE ingredient_name = N'Condensed Milk');
DECLARE @iOatMilk   INT = (SELECT ingredient_id FROM ingredients WHERE ingredient_name = N'Oat Milk');
DECLARE @iMatcha    INT = (SELECT ingredient_id FROM ingredients WHERE ingredient_name = N'Matcha Powder');
DECLARE @iOrange    INT = (SELECT ingredient_id FROM ingredients WHERE ingredient_name = N'Fresh Orange');
DECLARE @iSourdough INT = (SELECT ingredient_id FROM ingredients WHERE ingredient_name = N'Sourdough Bread');
DECLARE @iAvocado   INT = (SELECT ingredient_id FROM ingredients WHERE ingredient_name = N'Avocado');
DECLARE @iEgg       INT = (SELECT ingredient_id FROM ingredients WHERE ingredient_name = N'Chicken Egg');
DECLARE @iBaguette  INT = (SELECT ingredient_id FROM ingredients WHERE ingredient_name = N'Baguette');
DECLARE @iPate      INT = (SELECT ingredient_id FROM ingredients WHERE ingredient_name = N'Liver Pate');
DECLARE @iFlour     INT = (SELECT ingredient_id FROM ingredients WHERE ingredient_name = N'Pancake Flour');
DECLARE @iSyrup     INT = (SELECT ingredient_id FROM ingredients WHERE ingredient_name = N'Maple Syrup');
DECLARE @iButter    INT = (SELECT ingredient_id FROM ingredients WHERE ingredient_name = N'Unsalted Butter');
DECLARE @iCroissant INT = (SELECT ingredient_id FROM ingredients WHERE ingredient_name = N'Croissant Dough');

-- ---------- Seed Tier 2: Item-Specific Packaging Conversions ----------
INSERT INTO ingredient_unit_conversions (ingredient_id, unit_name, to_base_factor) VALUES
    (@iCoffee,   N'Bag 500g',    500),
    (@iMilk,     N'Carton 1L',   1000),
    (@iCondMilk, N'Can 380ml',   380),
    (@iOatMilk,  N'Carton 1L',   1000),
    (@iMatcha,   N'Pack 100g',   100),
    (@iEgg,      N'Tray 10 pcs', 10),
    (@iButter,   N'Block 200g',  200);

-- ---------- Seed Dish Recipes ----------
INSERT INTO dish_ingredients (dish_id, ingredient_id, quantity, unit_id, conversion_id, base_quantity)
SELECT d.dish_id, r.ingredient_id, r.qty, r.unit_id, NULL, r.base_qty
FROM (VALUES
    (N'Avocado Toast',    @iSourdough, 2.000,   @uPcs, 2.000000),
    (N'Avocado Toast',    @iAvocado,   0.500,   @uPcs, 0.500000),
    (N'Avocado Toast',    @iEgg,       1.000,   @uPcs, 1.000000),
    (N'Pancake Stack',    @iFlour,     120.000, @uG,   120.000000),
    (N'Pancake Stack',    @iMilk,      150.000, @uMl,  150.000000),
    (N'Pancake Stack',    @iEgg,       1.000,   @uPcs, 1.000000),
    (N'Pancake Stack',    @iSyrup,     30.000,  @uMl,  30.000000),
    (N'Banh Mi Op La',    @iBaguette,  1.000,   @uPcs, 1.000000),
    (N'Banh Mi Op La',    @iEgg,       2.000,   @uPcs, 2.000000),
    (N'Banh Mi Op La',    @iPate,      30.000,  @uG,   30.000000),
    (N'Butter Croissant', @iCroissant, 1.000,   @uPcs, 1.000000),
    (N'Butter Croissant', @iButter,    15.000,  @uG,   15.000000),
    (N'Cafe Sua Da',      @iCoffee,    20.000,  @uG,   20.000000),
    (N'Cafe Sua Da',      @iCondMilk,  30.000,  @uMl,  30.000000),
    (N'Latte',            @iCoffee,    18.000,  @uG,   18.000000),
    (N'Latte',            @iMilk,      180.000, @uMl,  180.000000),
    (N'Matcha Latte',     @iMatcha,    5.000,   @uG,   5.000000),
    (N'Matcha Latte',     @iOatMilk,   200.000, @uMl,  200.000000),
    (N'Orange Juice',     @iOrange,    3.000,   @uPcs, 3.000000)
) AS r(dish_name, ingredient_id, qty, unit_id, base_qty)
JOIN dishes d ON d.dish_name = r.dish_name;
