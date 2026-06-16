package com.nayaneyecare.health;

import com.nayaneyecare.service.AuditLogService;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

/**
 * Custom health indicator that verifies the integrity of the audit log hash chain.
 * Reports DOWN if tampering is detected, UP if the chain is intact.
 */
@Component
public class AuditChainHealthIndicator implements HealthIndicator {

    private final AuditLogService auditLogService;

    public AuditChainHealthIndicator(AuditLogService auditLogService) {
        this.auditLogService = auditLogService;
    }

    @Override
    public Health health() {
        try {
            boolean isIntact = auditLogService.verifyAuditChain();
            if (isIntact) {
                return Health.up()
                        .withDetail("auditChain", "INTACT")
                        .withDetail("status", "No tampering detected")
                        .build();
            } else {
                return Health.down()
                        .withDetail("auditChain", "BROKEN")
                        .withDetail("status", "CRITICAL: Tampering detected in audit log")
                        .build();
            }
        } catch (Exception e) {
            return Health.unknown()
                    .withDetail("auditChain", "ERROR")
                    .withDetail("error", e.getMessage())
                    .build();
        }
    }
}
