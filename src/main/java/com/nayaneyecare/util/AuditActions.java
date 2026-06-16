package com.nayaneyecare.util;

/**
 * Enumeration of all audit log action types.
 * Use these constants instead of hardcoded strings when logging audit events.
 */
public enum AuditActions {

    // Authentication
    LOGIN_SUCCESS,
    LOGIN_FAILED,
    LOGOUT,
    TOKEN_REFRESH,
    SIGNUP_SUCCESS,
    SIGNUP_FAILED,

    // Admin operations
    SUPPLIER_CREATED,
    SUPPLIER_DEACTIVATED,
    SUPPLIER_REACTIVATED,
    SUPPLIER_DELETED,
    ADMIN_CREATED,

    // Data operations
    INVENTORY_CREATED,
    INVENTORY_UPDATED,
    INVENTORY_DELETED,
    BILLING_RECORD_CREATED,
    BILLING_RECORD_UPDATED,
    BILLING_RECORD_DELETED,
    PURCHASE_CREATED,
    PURCHASE_UPDATED,
    PURCHASE_DELETED,

    // Security events
    RATE_LIMIT_EXCEEDED,
    ACCESS_DENIED,
    INVALID_TOKEN,
    SUSPICIOUS_ACTIVITY,

    // System events
    SYSTEM_STARTUP,
    AUDIT_CHAIN_VERIFIED,
    AUDIT_CHAIN_BROKEN,
    KEY_ROTATION;

    /**
     * Returns the enum name as the action string for audit logging.
     */
    public String action() {
        return this.name();
    }
}
