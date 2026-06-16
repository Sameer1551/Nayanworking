package com.nayaneyecare.service;

import com.nayaneyecare.repository.UserRepository;
import com.nayaneyecare.util.UniqueKeyGenerator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UniqueKeyServiceTest {

    @Mock
    private UniqueKeyGenerator keyGenerator;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private UniqueKeyService uniqueKeyService;

    @Test
    void generateUniqueSupplierKey_shouldReturnKey_whenNoCollision() {
        when(keyGenerator.generateKey()).thenReturn("ABCDEF1234");
        when(userRepository.existsByUniqueSupplierKey("ABCDEF1234")).thenReturn(false);

        String key = uniqueKeyService.generateUniqueSupplierKey();

        assertEquals("ABCDEF1234", key);
        verify(keyGenerator, times(1)).generateKey();
    }

    @Test
    void generateUniqueSupplierKey_shouldRetry_whenCollisionDetected() {
        when(keyGenerator.generateKey())
                .thenReturn("COLLISION1")
                .thenReturn("UNIQUE1234");
        when(userRepository.existsByUniqueSupplierKey("COLLISION1")).thenReturn(true);
        when(userRepository.existsByUniqueSupplierKey("UNIQUE1234")).thenReturn(false);

        String key = uniqueKeyService.generateUniqueSupplierKey();

        assertEquals("UNIQUE1234", key);
        verify(keyGenerator, times(2)).generateKey();
    }

    @Test
    void generateUniqueSupplierKey_shouldThrow_afterMaxAttempts() {
        when(keyGenerator.generateKey()).thenReturn("ALWAYSCOL");
        when(userRepository.existsByUniqueSupplierKey(anyString())).thenReturn(true);

        assertThrows(IllegalStateException.class,
                () -> uniqueKeyService.generateUniqueSupplierKey());
    }

    @Test
    void isValidAndUniqueKey_shouldReturnTrue_forValidUniqueKey() {
        when(keyGenerator.isValidKey("VALID12345")).thenReturn(true);
        when(userRepository.existsByUniqueSupplierKey("VALID12345")).thenReturn(false);

        assertTrue(uniqueKeyService.isValidAndUniqueKey("VALID12345"));
    }

    @Test
    void isValidAndUniqueKey_shouldReturnFalse_forInvalidFormat() {
        when(keyGenerator.isValidKey("bad")).thenReturn(false);

        assertFalse(uniqueKeyService.isValidAndUniqueKey("bad"));
    }

    @Test
    void isValidAndUniqueKey_shouldReturnFalse_forExistingKey() {
        when(keyGenerator.isValidKey("EXISTS1234")).thenReturn(true);
        when(userRepository.existsByUniqueSupplierKey("EXISTS1234")).thenReturn(true);

        assertFalse(uniqueKeyService.isValidAndUniqueKey("EXISTS1234"));
    }
}
