package com.nayaneyecare.util;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AttributeEncryptorTest {

    private AttributeEncryptor encryptor;

    @BeforeEach
    void setUp() {
        encryptor = new AttributeEncryptor();
        // Set a 32-character key for AES-256
        encryptor.setSecretKey("TestEncryptionKeyForTests123456!");
        encryptor.setOldSecretKey("");
    }

    @Test
    void encryptDecrypt_roundTrip_shouldReturnOriginalValue() {
        String original = "sensitive-data-123";
        String encrypted = encryptor.convertToDatabaseColumn(original);
        String decrypted = encryptor.convertToEntityAttribute(encrypted);

        assertNotNull(encrypted);
        assertNotEquals(original, encrypted, "Encrypted value should differ from original");
        assertEquals(original, decrypted, "Decrypted value should match original");
    }

    @Test
    void encrypt_nullInput_shouldReturnNull() {
        assertNull(encryptor.convertToDatabaseColumn(null));
    }

    @Test
    void decrypt_nullInput_shouldReturnNull() {
        assertNull(encryptor.convertToEntityAttribute(null));
    }

    @Test
    void encrypt_sameValueTwice_shouldProduceDifferentCiphertexts() {
        String original = "same-value";
        String encrypted1 = encryptor.convertToDatabaseColumn(original);
        String encrypted2 = encryptor.convertToDatabaseColumn(original);

        // GCM with random IV should produce different ciphertexts
        assertNotEquals(encrypted1, encrypted2,
                "Same plaintext should produce different ciphertexts (random IV)");
    }

    @Test
    void decrypt_withOldKey_shouldFallbackSuccessfully() {
        // Encrypt with "old" key
        AttributeEncryptor oldEncryptor = new AttributeEncryptor();
        oldEncryptor.setSecretKey("OldEncryptionKeyForMigration1234");
        oldEncryptor.setOldSecretKey("");

        String encrypted = oldEncryptor.convertToDatabaseColumn("migrated-data");

        // Decrypt with new key (should fail) but old key set as fallback
        AttributeEncryptor newEncryptor = new AttributeEncryptor();
        newEncryptor.setSecretKey("NewEncryptionKeyForProduction123");
        newEncryptor.setOldSecretKey("OldEncryptionKeyForMigration1234");

        String decrypted = newEncryptor.convertToEntityAttribute(encrypted);
        assertEquals("migrated-data", decrypted);
    }

    @Test
    void decrypt_unencryptedData_shouldReturnAsIs() {
        // Plain text that isn't valid Base64/encrypted should be returned as-is
        String plainText = "not-encrypted-at-all";
        String result = encryptor.convertToEntityAttribute(plainText);
        assertEquals(plainText, result);
    }

    @Test
    void encrypt_emptyString_shouldEncryptAndDecrypt() {
        String original = "";
        String encrypted = encryptor.convertToDatabaseColumn(original);
        String decrypted = encryptor.convertToEntityAttribute(encrypted);

        assertNotNull(encrypted);
        assertEquals(original, decrypted);
    }

    @Test
    void encrypt_unicodeContent_shouldEncryptAndDecrypt() {
        String original = "नयन आई केयर 👁️ テスト";
        String encrypted = encryptor.convertToDatabaseColumn(original);
        String decrypted = encryptor.convertToEntityAttribute(encrypted);

        assertEquals(original, decrypted);
    }
}
