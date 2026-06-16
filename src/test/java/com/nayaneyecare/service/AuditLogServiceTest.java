package com.nayaneyecare.service;

import com.nayaneyecare.entity.AuditLog;
import com.nayaneyecare.repository.AuditLogRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuditLogServiceTest {

    @Mock
    private AuditLogRepository auditLogRepository;

    @InjectMocks
    private AuditLogService auditLogService;

    @Test
    void logEvent_shouldCreateEntryWithGenesisHash_whenNoExistingEntries() {
        when(auditLogRepository.findLatestEntry()).thenReturn(Optional.empty());
        when(auditLogRepository.save(any(AuditLog.class))).thenAnswer(i -> i.getArgument(0));

        auditLogService.logEvent("user@test.com", "LOGIN_SUCCESS", "IP: 127.0.0.1");

        ArgumentCaptor<AuditLog> captor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(captor.capture());

        AuditLog saved = captor.getValue();
        assertEquals("user@test.com", saved.getUserEmail());
        assertEquals("LOGIN_SUCCESS", saved.getAction());
        assertEquals("IP: 127.0.0.1", saved.getDetails());
        // Genesis hash (all zeros) should be the previous hash for first entry
        assertEquals("0000000000000000000000000000000000000000000000000000000000000000",
                saved.getPreviousHash());
        assertNotNull(saved.getCurrentHash());
        assertEquals(64, saved.getCurrentHash().length()); // SHA-256 = 64 hex chars
    }

    @Test
    void logEvent_shouldChainToPreviousHash() {
        AuditLog previous = new AuditLog("prev@test.com", "LOGOUT", "details",
                "0000000000000000000000000000000000000000000000000000000000000000",
                "abc123def456abc123def456abc123def456abc123def456abc123def456abcd");
        when(auditLogRepository.findLatestEntry()).thenReturn(Optional.of(previous));
        when(auditLogRepository.save(any(AuditLog.class))).thenAnswer(i -> i.getArgument(0));

        auditLogService.logEvent("new@test.com", "LOGIN_SUCCESS", "details");

        ArgumentCaptor<AuditLog> captor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(captor.capture());

        AuditLog saved = captor.getValue();
        assertEquals(previous.getCurrentHash(), saved.getPreviousHash());
    }

    @Test
    void verifyAuditChain_shouldReturnTrue_whenChainIsEmpty() {
        when(auditLogRepository.findAllOrdered()).thenReturn(Collections.emptyList());
        assertTrue(auditLogService.verifyAuditChain());
    }

    @Test
    void verifyAuditChain_shouldReturnFalse_whenHashIsTampered() {
        Instant now = Instant.now();
        String genesis = "0000000000000000000000000000000000000000000000000000000000000000";

        AuditLog entry = new AuditLog("user@test.com", "LOGIN", "details", genesis, "tampered_hash");
        entry.setTimestamp(now);

        when(auditLogRepository.findAllOrdered()).thenReturn(List.of(entry));

        // The recomputed hash won't match "tampered_hash"
        assertFalse(auditLogService.verifyAuditChain());
    }
}
