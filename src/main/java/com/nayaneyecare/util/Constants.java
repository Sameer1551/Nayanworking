package com.nayaneyecare.util;

/**
 * Application-wide constants. Eliminates magic strings scattered across the codebase.
 */
public final class Constants {

    private Constants() {} // Prevent instantiation

    // Tenant isolation
    public static final String GLOBAL_ADMIN_ACCESS = "GLOBAL_ADMIN_ACCESS";
    public static final String GLOBAL_ADMIN_KEY = "GLOBAL_ADMIN";
    public static final String DEFAULT_BRANCH = "Main Branch";

    // User types
    public static final String USER_TYPE_SUPPLIER = "SUPPLIER";
    public static final String USER_TYPE_CUSTOMER = "CUSTOMER";
    public static final String USER_TYPE_ADMIN = "ADMIN";

    // HTTP Headers
    public static final String HEADER_CORRELATION_ID = "X-Correlation-ID";
    public static final String HEADER_AUTHORIZATION = "Authorization";
    public static final String BEARER_PREFIX = "Bearer ";

    // MDC keys for structured logging
    public static final String MDC_CORRELATION_ID = "correlationId";
    public static final String MDC_USER_EMAIL = "userEmail";
    public static final String MDC_SUPPLIER_KEY = "supplierKey";

    // Pagination defaults
    public static final int DEFAULT_PAGE_SIZE = 20;
    public static final int MAX_PAGE_SIZE = 100;
    public static final String DEFAULT_SORT_FIELD = "createdAt";
    public static final String DEFAULT_SORT_DIRECTION = "desc";
}
