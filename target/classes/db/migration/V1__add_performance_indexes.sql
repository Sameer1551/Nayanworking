-- ============================================================
-- V1: Performance Indexes for Common Query Patterns
-- ============================================================
-- These indexes optimize the most frequent queries in the application,
-- particularly those filtered by unique_key (tenant isolation).

-- Inventory Items
CREATE INDEX IF NOT EXISTS idx_inventory_unique_key_product_code
    ON inventory_items(unique_key, product_code);

CREATE INDEX IF NOT EXISTS idx_inventory_unique_key_category
    ON inventory_items(unique_key, category);

CREATE INDEX IF NOT EXISTS idx_inventory_unique_key_quantity
    ON inventory_items(unique_key, quantity);

-- Billing Records
CREATE INDEX IF NOT EXISTS idx_billing_unique_key_bill_date
    ON billing_records(unique_key, bill_date);

CREATE INDEX IF NOT EXISTS idx_billing_unique_key_bill_number
    ON billing_records(unique_key, bill_number);

CREATE INDEX IF NOT EXISTS idx_billing_unique_key_customer_contact
    ON billing_records(unique_key, customer_contact);

-- Purchases
CREATE INDEX IF NOT EXISTS idx_purchases_unique_key_purchase_date
    ON purchases(unique_key, purchase_date);

CREATE INDEX IF NOT EXISTS idx_purchases_unique_key_product_code
    ON purchases(unique_key, product_code);

-- Customers
CREATE INDEX IF NOT EXISTS idx_customers_unique_key_mobile
    ON customers(unique_key, mobile_no);

CREATE INDEX IF NOT EXISTS idx_customers_unique_key_email
    ON customers(unique_key, email);

-- Refresh Tokens
CREATE INDEX IF NOT EXISTS idx_refresh_tokens_user_email_revoked
    ON refresh_tokens(user_email, revoked);

CREATE INDEX IF NOT EXISTS idx_refresh_tokens_token
    ON refresh_tokens(token);
