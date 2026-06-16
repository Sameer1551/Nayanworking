package com.nayaneyecare.util;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class UniqueKeyGeneratorTest {

    private UniqueKeyGenerator generator;

    @BeforeEach
    void setUp() {
        generator = new UniqueKeyGenerator();
    }

    @Test
    void generateKey_shouldReturnTenCharacterString() {
        String key = generator.generateKey();
        assertNotNull(key);
        assertEquals(10, key.length());
    }

    @Test
    void generateKey_shouldReturnAlphanumericUppercase() {
        String key = generator.generateKey();
        assertTrue(key.matches("[A-Z0-9]+"), "Key should be uppercase alphanumeric: " + key);
    }

    @Test
    void generateKey_shouldProduceUniqueKeys() {
        Set<String> keys = new HashSet<>();
        for (int i = 0; i < 100; i++) {
            keys.add(generator.generateKey());
        }
        // With 36^10 possible combinations, 100 keys should all be unique
        assertEquals(100, keys.size(), "Generated keys should be unique");
    }

    @Test
    void isValidKey_shouldReturnTrueForValidKey() {
        assertTrue(generator.isValidKey("ABCDEF1234"));
        assertTrue(generator.isValidKey("0000000000"));
        assertTrue(generator.isValidKey("ZZZZZZZZZZ"));
    }

    @Test
    void isValidKey_shouldReturnFalseForInvalidKeys() {
        assertFalse(generator.isValidKey(null));
        assertFalse(generator.isValidKey(""));
        assertFalse(generator.isValidKey("SHORT"));
        assertFalse(generator.isValidKey("toolongstring"));
        assertFalse(generator.isValidKey("abcdefghij")); // lowercase
        assertFalse(generator.isValidKey("ABCDE!@#$%")); // special chars
    }
}
