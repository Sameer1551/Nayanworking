package com.nayaneyecare.service;

import com.nayaneyecare.entity.RefreshToken;
import com.nayaneyecare.repository.RefreshTokenRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RefreshTokenServiceTest {

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @InjectMocks
    private RefreshTokenService refreshTokenService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(refreshTokenService, "refreshTokenDurationMs", 604800000L);
    }

    @Test
    void createRefreshToken_shouldPersistAndReturnToken() {
        when(refreshTokenRepository.save(any(RefreshToken.class)))
                .thenAnswer(i -> i.getArgument(0));

        RefreshToken token = refreshTokenService.createRefreshToken("user@test.com", "SUPPLIER");

        assertNotNull(token);
        assertNotNull(token.getToken());
        assertEquals("user@test.com", token.getUserEmail());
        assertEquals("SUPPLIER", token.getUserType());
        assertTrue(token.getExpiryDate().isAfter(Instant.now()));
        verify(refreshTokenRepository).save(any(RefreshToken.class));
    }

    @Test
    void validateRefreshToken_shouldReturnToken_whenValid() {
        RefreshToken validToken = new RefreshToken("valid-token", "user@test.com", "SUPPLIER",
                Instant.now().plusSeconds(3600));
        when(refreshTokenRepository.findByToken("valid-token")).thenReturn(Optional.of(validToken));

        RefreshToken result = refreshTokenService.validateRefreshToken("valid-token");

        assertNotNull(result);
        assertEquals("user@test.com", result.getUserEmail());
    }

    @Test
    void validateRefreshToken_shouldThrow_whenTokenNotFound() {
        when(refreshTokenRepository.findByToken("invalid")).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class,
                () -> refreshTokenService.validateRefreshToken("invalid"));
    }

    @Test
    void validateRefreshToken_shouldThrow_whenRevoked() {
        RefreshToken revokedToken = new RefreshToken("revoked-token", "user@test.com", "SUPPLIER",
                Instant.now().plusSeconds(3600));
        revokedToken.setRevoked(true);
        when(refreshTokenRepository.findByToken("revoked-token")).thenReturn(Optional.of(revokedToken));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> refreshTokenService.validateRefreshToken("revoked-token"));
        assertTrue(ex.getMessage().contains("revoked"));
    }

    @Test
    void validateRefreshToken_shouldThrow_whenExpired() {
        RefreshToken expiredToken = new RefreshToken("expired-token", "user@test.com", "SUPPLIER",
                Instant.now().minusSeconds(3600)); // Already expired
        when(refreshTokenRepository.findByToken("expired-token")).thenReturn(Optional.of(expiredToken));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> refreshTokenService.validateRefreshToken("expired-token"));
        assertTrue(ex.getMessage().contains("expired"));
    }

    @Test
    void rotateRefreshToken_shouldRevokeOldAndCreateNew() {
        RefreshToken oldToken = new RefreshToken("old-token", "user@test.com", "SUPPLIER",
                Instant.now().plusSeconds(3600));
        when(refreshTokenRepository.save(any(RefreshToken.class)))
                .thenAnswer(i -> i.getArgument(0));

        RefreshToken newToken = refreshTokenService.rotateRefreshToken(oldToken);

        assertTrue(oldToken.isRevoked());
        assertNotNull(newToken);
        assertNotEquals("old-token", newToken.getToken());
        assertEquals("user@test.com", newToken.getUserEmail());
        // save called twice: once for revoking old, once for creating new
        verify(refreshTokenRepository, times(2)).save(any(RefreshToken.class));
    }

    @Test
    void revokeAllUserTokens_shouldCallRepository() {
        when(refreshTokenRepository.revokeAllByUserEmail("user@test.com")).thenReturn(3);

        refreshTokenService.revokeAllUserTokens("user@test.com");

        verify(refreshTokenRepository).revokeAllByUserEmail("user@test.com");
    }
}
