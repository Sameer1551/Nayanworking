package com.nayaneyecare.event;

/**
 * Application event representing an auditable action.
 * Published via Spring's ApplicationEventPublisher and processed asynchronously.
 */
public record AuditEvent(
        String userEmail,
        String action,
        String details
) {
    public AuditEvent {
        if (action == null || action.isBlank()) {
            throw new IllegalArgumentException("Audit action cannot be null or blank");
        }
    }
}
