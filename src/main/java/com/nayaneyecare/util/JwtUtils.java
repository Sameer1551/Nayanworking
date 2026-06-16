package com.nayaneyecare.util;

import com.nayaneyecare.entity.User;
import com.nayaneyecare.entity.Customer;
import com.nayaneyecare.entity.SupplierData;
import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

@Component
public class JwtUtils {

    private static final Logger logger = LoggerFactory.getLogger(JwtUtils.class);
    private static final String DEV_SECRET_PREFIX = "devOnly";
    private static final int MIN_SECRET_LENGTH = 64;

    public static final String CLAIM_SUPPLIER_KEY = "supplierKey";
    public static final String CLAIM_USER_TYPE = "userType";

    @Value("${app.jwt.secret}")
    private String jwtSecret;

    @Value("${app.jwt.expiration}")
    private int jwtExpirationMs;

    private final Environment environment;

    public JwtUtils(Environment environment) {
        this.environment = environment;
    }

    /**
     * Validates JWT secret strength on startup.
     * Fails fast in production if the secret is weak or uses the default dev value.
     */
    @PostConstruct
    public void validateSecretKey() {
        boolean isProd = Arrays.asList(environment.getActiveProfiles()).contains("prod");

        if (jwtSecret.length() < MIN_SECRET_LENGTH) {
            String msg = "JWT secret must be at least " + MIN_SECRET_LENGTH + " characters. Current length: " + jwtSecret.length();
            if (isProd) {
                throw new IllegalStateException("SECURITY FAILURE: " + msg);
            }
            logger.warn("⚠️  {}", msg);
        }

        if (jwtSecret.startsWith(DEV_SECRET_PREFIX)) {
            if (isProd) {
                throw new IllegalStateException("SECURITY FAILURE: Production is using the default dev JWT secret. Set JWT_SECRET environment variable.");
            }
            logger.warn("⚠️  Using default dev JWT secret. This is NOT safe for production.");
        }
    }

    private SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(jwtSecret.getBytes());
    }

    /**
     * Generates JWT token for User (supplier/admin) with unique supplier key.
     */
    public String generateToken(User user) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("id", user.getId());
        claims.put("firstName", user.getFirstName());
        claims.put("lastName", user.getLastName());
        claims.put(CLAIM_USER_TYPE, user.getUserType().name());

        // Include unique supplier key if available
        if (user.getUniqueSupplierKey() != null) {
            claims.put(CLAIM_SUPPLIER_KEY, user.getUniqueSupplierKey());
        }

        return createToken(claims, user.getEmail());
    }

    /**
     * Generates JWT token for Customer.
     */
    public String generateTokenForCustomer(Customer customer, String firstName, String lastName) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("id", customer.getId());
        claims.put("firstName", firstName);
        claims.put("lastName", lastName);
        claims.put(CLAIM_USER_TYPE, "CUSTOMER");

        // Customers share the supplier key of the supplier who created them
        if (customer.getUniqueKey() != null) {
            claims.put(CLAIM_SUPPLIER_KEY, customer.getUniqueKey());
        }

        String subject = customer.getEmail();
        if (subject == null || subject.isBlank()) {
            subject = customer.getMobileNo();
        }

        return createToken(claims, subject);
    }

    /**
     * Generates token for SupplierData (file-based supplier).
     */
    public String generateTokenForSupplier(SupplierData supplier) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("id", supplier.getId());
        claims.put("firstName", supplier.getFirstName());
        claims.put("lastName", supplier.getLastName());
        claims.put(CLAIM_USER_TYPE, "SUPPLIER");
        claims.put("authSource", "file");

        if (supplier.getUniqueSupplierKey() != null) {
            claims.put(CLAIM_SUPPLIER_KEY, supplier.getUniqueSupplierKey());
        }

        return createToken(claims, supplier.getEmail());
    }

    /**
     * Generates token with explicit supplier key (for cases where user entity doesn't have the key yet).
     */
    public String generateTokenWithSupplierKey(User user, String uniqueSupplierKey) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("id", user.getId());
        claims.put("firstName", user.getFirstName());
        claims.put("lastName", user.getLastName());
        claims.put(CLAIM_USER_TYPE, user.getUserType().name());
        claims.put(CLAIM_SUPPLIER_KEY, uniqueSupplierKey);

        return createToken(claims, user.getEmail());
    }

    /**
     * Generates JWT token for Admin with ROLE_ADMIN authority and global access.
     */
    public String generateTokenWithAdminRole(User user) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("id", user.getId());
        claims.put("firstName", user.getFirstName());
        claims.put("lastName", user.getLastName());
        claims.put(CLAIM_USER_TYPE, "ADMIN");
        claims.put(CLAIM_SUPPLIER_KEY, Constants.GLOBAL_ADMIN_ACCESS);
        claims.put("authSource", "admin");

        return createToken(claims, user.getEmail());
    }

    private String createToken(Map<String, Object> claims, String subject) {
        return Jwts.builder()
                .setClaims(claims)
                .setSubject(subject)
                .setIssuedAt(new Date(System.currentTimeMillis()))
                .setExpiration(new Date(System.currentTimeMillis() + jwtExpirationMs))
                .signWith(getSigningKey(), SignatureAlgorithm.HS256)
                .compact();
    }

    public String getUsernameFromToken(String token) {
        return getClaimFromToken(token, Claims::getSubject);
    }

    public Date getExpirationDateFromToken(String token) {
        return getClaimFromToken(token, Claims::getExpiration);
    }

    /**
     * Gets the unique supplier key from the token claims.
     */
    public String getSupplierKeyFromToken(String token) {
        Claims claims = getAllClaimsFromToken(token);
        return claims.get(CLAIM_SUPPLIER_KEY, String.class);
    }

    /**
     * Gets the user type from the token claims.
     */
    public String getUserTypeFromToken(String token) {
        Claims claims = getAllClaimsFromToken(token);
        return claims.get(CLAIM_USER_TYPE, String.class);
    }

    public <T> T getClaimFromToken(String token, ClaimsResolver<T> claimsResolver) {
        final Claims claims = getAllClaimsFromToken(token);
        return claimsResolver.resolve(claims);
    }

    public Claims getAllClaimsFromToken(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(getSigningKey())
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

    public Boolean isTokenExpired(String token) {
        final Date expiration = getExpirationDateFromToken(token);
        return expiration.before(new Date());
    }

    public Boolean validateToken(String token, String username) {
        try {
            final String tokenUsername = getUsernameFromToken(token);
            return (tokenUsername.equals(username) && !isTokenExpired(token));
        } catch (MalformedJwtException e) {
            logger.error("Invalid JWT token: {}", e.getMessage());
        } catch (ExpiredJwtException e) {
            logger.error("JWT token is expired: {}", e.getMessage());
        } catch (UnsupportedJwtException e) {
            logger.error("JWT token is unsupported: {}", e.getMessage());
        } catch (IllegalArgumentException e) {
            logger.error("JWT claims string is empty: {}", e.getMessage());
        }
        return false;
    }

    @FunctionalInterface
    public interface ClaimsResolver<T> {
        T resolve(Claims claims);
    }
}