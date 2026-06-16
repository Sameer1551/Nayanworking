package com.nayaneyecare.util;

import jakarta.annotation.PostConstruct;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * PHASE 5: Encryption at Rest for sensitive PII/API Keys.
 *
 * Uses AES-256-GCM encryption (authenticated encryption) to encrypt fields
 * before saving to the database and decrypt them when reading.
 *
 * GCM mode provides both confidentiality and integrity (unlike ECB which leaks patterns).
 * A random 12-byte IV is generated per encryption and prepended to the ciphertext.
 */
@Component
@Converter
public class AttributeEncryptor implements AttributeConverter<String, String> {

    private static final Logger log = LoggerFactory.getLogger(AttributeEncryptor.class);

    private static final String AES_GCM = "AES/GCM/NoPadding";
    private static final String AES_ECB = "AES"; // Legacy fallback
    private static final int GCM_IV_LENGTH = 12; // 96 bits
    private static final int GCM_TAG_LENGTH = 128; // 128-bit auth tag
    private static final int AES_KEY_LENGTH = 32; // 256 bits

    private static String secretKey;
    private static String oldSecretKey;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    @Value("${app.encryption.secret-key:MySuperSecretEncryptionKey123456}")
    public void setSecretKey(String key) {
        AttributeEncryptor.secretKey = key;
    }

    @Value("${app.encryption.old-secret-key:}")
    public void setOldSecretKey(String key) {
        AttributeEncryptor.oldSecretKey = key;
    }

    @PostConstruct
    public void validateKeyLength() {
        if (secretKey != null && secretKey.length() != AES_KEY_LENGTH) {
            log.warn("⚠️  Encryption key must be exactly {} characters for AES-256. Current: {} chars",
                    AES_KEY_LENGTH, secretKey.length());
        }
    }

    @Override
    public String convertToDatabaseColumn(String attribute) {
        if (attribute == null) {
            return null;
        }
        try {
            // Generate random IV
            byte[] iv = new byte[GCM_IV_LENGTH];
            SECURE_RANDOM.nextBytes(iv);

            Cipher cipher = Cipher.getInstance(AES_GCM);
            SecretKeySpec keySpec = new SecretKeySpec(secretKey.getBytes(StandardCharsets.UTF_8), "AES");
            GCMParameterSpec gcmSpec = new GCMParameterSpec(GCM_TAG_LENGTH, iv);
            cipher.init(Cipher.ENCRYPT_MODE, keySpec, gcmSpec);

            byte[] encrypted = cipher.doFinal(attribute.getBytes(StandardCharsets.UTF_8));

            // Prepend IV to ciphertext: [IV (12 bytes)][ciphertext + auth tag]
            byte[] combined = ByteBuffer.allocate(iv.length + encrypted.length)
                    .put(iv)
                    .put(encrypted)
                    .array();

            return Base64.getEncoder().encodeToString(combined);
        } catch (Exception e) {
            throw new IllegalStateException("Error encrypting attribute", e);
        }
    }

    @Override
    public String convertToEntityAttribute(String dbData) {
        if (dbData == null) {
            return null;
        }
        // Try GCM decryption with current key
        String result = decryptGcm(dbData, secretKey);
        if (result != null) {
            return result;
        }

        // Try GCM decryption with old key (key rotation)
        if (oldSecretKey != null && !oldSecretKey.isEmpty()) {
            result = decryptGcm(dbData, oldSecretKey);
            if (result != null) {
                return result;
            }
        }

        // Try legacy ECB decryption with current key (migration from old format)
        result = decryptEcbLegacy(dbData, secretKey);
        if (result != null) {
            return result;
        }

        // Try legacy ECB decryption with old key
        if (oldSecretKey != null && !oldSecretKey.isEmpty()) {
            result = decryptEcbLegacy(dbData, oldSecretKey);
            if (result != null) {
                return result;
            }
        }

        // If all decryption attempts fail, return raw data (unencrypted legacy data)
        log.debug("Could not decrypt value — returning as-is (likely unencrypted legacy data)");
        return dbData;
    }

    private String decryptGcm(String dbData, String key) {
        try {
            byte[] combined = Base64.getDecoder().decode(dbData);
            if (combined.length < GCM_IV_LENGTH + 1) {
                return null; // Too short to be GCM encrypted
            }

            // Extract IV and ciphertext
            ByteBuffer buffer = ByteBuffer.wrap(combined);
            byte[] iv = new byte[GCM_IV_LENGTH];
            buffer.get(iv);
            byte[] ciphertext = new byte[buffer.remaining()];
            buffer.get(ciphertext);

            Cipher cipher = Cipher.getInstance(AES_GCM);
            SecretKeySpec keySpec = new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), "AES");
            GCMParameterSpec gcmSpec = new GCMParameterSpec(GCM_TAG_LENGTH, iv);
            cipher.init(Cipher.DECRYPT_MODE, keySpec, gcmSpec);

            return new String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8);
        } catch (Exception e) {
            return null; // Not GCM encrypted with this key
        }
    }

    private String decryptEcbLegacy(String dbData, String key) {
        try {
            Cipher cipher = Cipher.getInstance(AES_ECB);
            SecretKeySpec keySpec = new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), "AES");
            cipher.init(Cipher.DECRYPT_MODE, keySpec);
            return new String(cipher.doFinal(Base64.getDecoder().decode(dbData)), StandardCharsets.UTF_8);
        } catch (Exception e) {
            return null; // Not ECB encrypted with this key
        }
    }
}
