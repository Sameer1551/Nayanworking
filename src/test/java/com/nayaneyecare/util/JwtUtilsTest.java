package com.nayaneyecare.util;

import com.nayaneyecare.entity.User;
import com.nayaneyecare.entity.UserType;
import com.nayaneyecare.util.Constants;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.env.Environment;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class JwtUtilsTest {

    private JwtUtils jwtUtils;

    @BeforeEach
    void setUp() {
        Environment env = mock(Environment.class);
        when(env.getActiveProfiles()).thenReturn(new String[]{"test"});
        jwtUtils = new JwtUtils(env);
        // Set a 64+ char secret for testing
        ReflectionTestUtils.setField(jwtUtils, "jwtSecret",
                "testSecretKeyForUnitTestingPurposesOnlyMustBeAtLeast64CharactersLong!");
        ReflectionTestUtils.setField(jwtUtils, "jwtExpirationMs", 3600000); // 1 hour
    }

    @Test
    void generateToken_shouldContainExpectedClaims() {
        User user = createTestUser();
        String token = jwtUtils.generateToken(user);

        assertNotNull(token);
        assertFalse(token.isEmpty());

        Claims claims = jwtUtils.getAllClaimsFromToken(token);
        assertEquals("test@example.com", claims.getSubject());
        assertEquals("SUPPLIER", claims.get("userType"));
        assertEquals("TESTKEY123", claims.get("supplierKey"));
    }

    @Test
    void getUsernameFromToken_shouldReturnEmail() {
        User user = createTestUser();
        String token = jwtUtils.generateToken(user);

        String username = jwtUtils.getUsernameFromToken(token);
        assertEquals("test@example.com", username);
    }

    @Test
    void getSupplierKeyFromToken_shouldReturnKey() {
        User user = createTestUser();
        String token = jwtUtils.generateToken(user);

        String key = jwtUtils.getSupplierKeyFromToken(token);
        assertEquals("TESTKEY123", key);
    }

    @Test
    void getUserTypeFromToken_shouldReturnType() {
        User user = createTestUser();
        String token = jwtUtils.generateToken(user);

        String userType = jwtUtils.getUserTypeFromToken(token);
        assertEquals("SUPPLIER", userType);
    }

    @Test
    void validateToken_shouldReturnTrue_forValidToken() {
        User user = createTestUser();
        String token = jwtUtils.generateToken(user);

        assertTrue(jwtUtils.validateToken(token, "test@example.com"));
    }

    @Test
    void validateToken_shouldReturnFalse_forWrongUsername() {
        User user = createTestUser();
        String token = jwtUtils.generateToken(user);

        assertFalse(jwtUtils.validateToken(token, "wrong@example.com"));
    }

    @Test
    void isTokenExpired_shouldReturnFalse_forFreshToken() {
        User user = createTestUser();
        String token = jwtUtils.generateToken(user);

        assertFalse(jwtUtils.isTokenExpired(token));
    }

    @Test
    void isTokenExpired_shouldThrow_forExpiredToken() {
        // Set expiration to -1 (already expired)
        ReflectionTestUtils.setField(jwtUtils, "jwtExpirationMs", -1000);
        User user = createTestUser();
        String token = jwtUtils.generateToken(user);

        assertThrows(ExpiredJwtException.class, () -> jwtUtils.isTokenExpired(token));
    }

    @Test
    void getExpirationDateFromToken_shouldReturnFutureDate() {
        User user = createTestUser();
        String token = jwtUtils.generateToken(user);

        Date expiration = jwtUtils.getExpirationDateFromToken(token);
        assertTrue(expiration.after(new Date()));
    }

    @Test
    void generateTokenWithAdminRole_shouldSetAdminType() {
        User user = createTestUser();
        user.setUserType(UserType.ADMIN);
        String token = jwtUtils.generateTokenWithAdminRole(user);

        assertEquals("ADMIN", jwtUtils.getUserTypeFromToken(token));
        assertEquals(Constants.GLOBAL_ADMIN_ACCESS, jwtUtils.getSupplierKeyFromToken(token));
    }

    private User createTestUser() {
        User user = new User("Test", "User", "test@example.com", "password", UserType.SUPPLIER);
        user.setId(1L);
        user.setUniqueSupplierKey("TESTKEY123");
        return user;
    }
}
