package com.nayaneyecare.event;

import com.nayaneyecare.service.AuditLogService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/**
 * Asynchronous listener for audit events.
 * Decouples audit logging from business logic — services publish events,
 * this listener persists them to the tamper-evident audit log.
 *
 * Processing is async to avoid blocking business operations if the audit
 * log write is slow (e.g., due to SERIALIZABLE isolation lock contention).
 */
@Component
public class AuditEventListener {

    private static final Logger log = LoggerFactory.getLogger(AuditEventListener.class);

    private final AuditLogService auditLogService;

    public AuditEventListener(AuditLogService auditLogService) {
        this.auditLogService = auditLogService;
    }

    @Async("asyncExecutor")
    @EventListener
    public void handleAuditEvent(AuditEvent event) {
        try {
            auditLogService.logEvent(event.userEmail(), event.action(), event.details());
        } catch (Exception e) {
            // Never let audit failures crash the application
            log.error("Failed to process audit event: {} - {} - {}",
                    event.userEmail(), event.action(), e.getMessage(), e);
        }
    }
}
