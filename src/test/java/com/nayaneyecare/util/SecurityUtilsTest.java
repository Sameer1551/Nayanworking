package com.nayaneyecare.util;

import com.nayaneyecare.config.SupplierKeyAuthenticationToken;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SecurityUtilsTest {

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void getCurrentSupplierKey_shouldReturnKey_whenAuthenticated() {
        setSupplierAuth("user@test.com", "ABC1234567", "SUPPLIER");

        String key = SecurityUtils.getCurrentSupplierKey();
        assertEquals("ABC1234567", key);
    }

    @Test
    void getCurrentSupplierKey_shouldThrow_whenNotAuthenticated() {
        // No auth set
        assertThrows(IllegalStateException.class, SecurityUtils::getCurrentSupplierKey);
    }

    @Test
    void isAdmin_shouldReturnTrue_forAdminRole() {
        setSupplierAuth("admin@test.com", "GLOBAL_ADMIN_ACCESS", "ADMIN");
        assertTrue(SecurityUtils.isAdmin());
    }

    @Test
    void isAdmin_shouldReturnFalse_forSupplierRole() {
        setSupplierAuth("user@test.com", "ABC1234567", "SUPPLIER");
        assertFalse(SecurityUtils.isAdmin());
    }

    @Test
    void isAdmin_shouldReturnFalse_whenNotAuthenticated() {
        assertFalse(SecurityUtils.isAdmin());
    }

    @Test
    void hasSupplierKey_shouldReturnTrue_whenKeyPresent() {
        setSupplierAuth("user@test.com", "ABC1234567", "SUPPLIER");
        assertTrue(SecurityUtils.hasSupplierKey());
    }

    @Test
    void hasSupplierKey_shouldReturnFalse_whenNotAuthenticated() {
        assertFalse(SecurityUtils.hasSupplierKey());
    }

    @Test
    void getCurrentSupplierKeyOrNull_shouldReturnNull_whenNotAuthenticated() {
        assertNull(SecurityUtils.getCurrentSupplierKeyOrNull());
    }

    @Test
    void getCurrentSupplierKeyOrNull_shouldReturnKey_whenAuthenticated() {
        setSupplierAuth("user@test.com", "XYZ9876543", "SUPPLIER");
        assertEquals("XYZ9876543", SecurityUtils.getCurrentSupplierKeyOrNull());
    }

    @Test
    void getSupplierKeyForQuery_shouldReturnNull_forAdmin() {
        setSupplierAuth("admin@test.com", "GLOBAL_ADMIN_ACCESS", "ADMIN");
        assertNull(SecurityUtils.getSupplierKeyForQuery());
    }

    @Test
    void getSupplierKeyForQuery_shouldReturnKey_forSupplier() {
        setSupplierAuth("user@test.com", "ABC1234567", "SUPPLIER");
        assertEquals("ABC1234567", SecurityUtils.getSupplierKeyForQuery());
    }

    @Test
    void getEffectiveWriteKey_shouldReturnGlobalAdmin_forAdmin() {
        setSupplierAuth("admin@test.com", "GLOBAL_ADMIN_ACCESS", "ADMIN");
        assertEquals(Constants.GLOBAL_ADMIN_KEY, SecurityUtils.getEffectiveWriteKey());
    }

    @Test
    void getEffectiveWriteKey_shouldReturnSupplierKey_forSupplier() {
        setSupplierAuth("user@test.com", "ABC1234567", "SUPPLIER");
        assertEquals("ABC1234567", SecurityUtils.getEffectiveWriteKey());
    }

    @Test
    void getCurrentUsername_shouldReturnEmail() {
        setSupplierAuth("user@test.com", "ABC1234567", "SUPPLIER");
        assertEquals("user@test.com", SecurityUtils.getCurrentUsername());
    }

    @Test
    void getCurrentUsername_shouldReturnNull_whenNotAuthenticated() {
        assertNull(SecurityUtils.getCurrentUsername());
    }

    private void setSupplierAuth(String email, String supplierKey, String role) {
        List<SimpleGrantedAuthority> authorities = List.of(
                new SimpleGrantedAuthority("ROLE_" + role));
        SupplierKeyAuthenticationToken token = new SupplierKeyAuthenticationToken(
                email, supplierKey, role, authorities, true);
        SecurityContextHolder.getContext().setAuthentication(token);
    }
}
