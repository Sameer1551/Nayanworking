-- ============================================================
-- V2: Add Soft Delete Columns
-- ============================================================
-- Adds deleted flag and deletedAt timestamp to key entities.
-- Records are never physically deleted; they are marked as deleted.

ALTER TABLE inventory_items
    ADD COLUMN IF NOT EXISTS deleted BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMP NULL;

ALTER TABLE customers
    ADD COLUMN IF NOT EXISTS deleted BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMP NULL;

ALTER TABLE billing_records
    ADD COLUMN IF NOT EXISTS deleted BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMP NULL;

ALTER TABLE purchases
    ADD COLUMN IF NOT EXISTS deleted BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMP NULL;

-- Index for efficient filtering of non-deleted records
CREATE INDEX IF NOT EXISTS idx_inventory_deleted ON inventory_items(deleted);
CREATE INDEX IF NOT EXISTS idx_customers_deleted ON customers(deleted);
CREATE INDEX IF NOT EXISTS idx_billing_deleted ON billing_records(deleted);
CREATE INDEX IF NOT EXISTS idx_purchases_deleted ON purchases(deleted);
