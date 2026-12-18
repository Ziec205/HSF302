-- =====================================================================
-- Kitchen board (/staff/kitchen): how many portions of each dish the kitchen has made,
-- per branch, per day, per pickup slot. One row = one dish in one slot of one day.
-- =====================================================================

CREATE TABLE kitchen_progress (
    kitchen_progress_id INT IDENTITY(1,1) NOT NULL CONSTRAINT pk_kitchen_progress PRIMARY KEY,
    branch_id           INT               NOT NULL CONSTRAINT fk_kitchen_progress_branch REFERENCES branches(branch_id),
    slot_id             INT               NOT NULL CONSTRAINT fk_kitchen_progress_slot REFERENCES pickup_slots(slot_id),
    dish_id             INT               NOT NULL CONSTRAINT fk_kitchen_progress_dish REFERENCES dishes(dish_id),
    work_date           DATE              NOT NULL,
    done_quantity       INT               NOT NULL CONSTRAINT df_kitchen_progress_done DEFAULT 0,
    -- Value before the last "Done" click, so the kitchen can undo it once
    previous_done       INT               NULL,
    updated_by          INT               NULL     CONSTRAINT fk_kitchen_progress_updated_by REFERENCES accounts(account_id),
    updated_at          DATETIME2(6)      NOT NULL CONSTRAINT df_kitchen_progress_updated DEFAULT SYSDATETIME(),
    CONSTRAINT uq_kitchen_progress UNIQUE (branch_id, work_date, slot_id, dish_id),
    CONSTRAINT ck_kitchen_progress_done CHECK (done_quantity >= 0),
    CONSTRAINT ck_kitchen_progress_previous CHECK (previous_done IS NULL OR previous_done >= 0)
);
