-- ============================================================
-- V3: Add Missing Constraints and Cleanup
-- ============================================================

-- Ensure refresh tokens have proper constraints
ALTER TABLE refresh_tokens
    MODIFY COLUMN token VARCHAR(512) NOT NULL,
    MODIFY COLUMN user_email VARCHAR(255) NOT NULL,
    MODIFY COLUMN user_type VARCHAR(50) NOT NULL;

-- Ensure audit logs have proper constraints
ALTER TABLE audit_logs
    MODIFY COLUMN user_email VARCHAR(255) NOT NULL,
    MODIFY COLUMN action VARCHAR(100) NOT NULL,
    MODIFY COLUMN current_hash VARCHAR(64) NOT NULL;

-- Add NOT NULL to unique_key columns where missing
ALTER TABLE inventory_items MODIFY COLUMN unique_key VARCHAR(10) NOT NULL;
ALTER TABLE billing_records MODIFY COLUMN unique_key VARCHAR(10) NOT NULL;
ALTER TABLE purchases MODIFY COLUMN unique_key VARCHAR(10) NOT NULL;
ALTER TABLE customers MODIFY COLUMN unique_key VARCHAR(10) NOT NULL;
