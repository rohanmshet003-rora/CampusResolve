package com.campusresolve.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordHasherTest {

    @Test
    void generatesSaltedHashesAndVerifiesCorrectly() {
        String hash1 = PasswordHasher.hashPassword("secret123");
        String hash2 = PasswordHasher.hashPassword("secret123");

        assertNotEquals(hash1, hash2, "Each password hash should use a unique random salt");
        assertTrue(PasswordHasher.verifyPassword("secret123", hash1));
        assertTrue(PasswordHasher.verifyPassword("secret123", hash2));
        assertFalse(PasswordHasher.verifyPassword("wrongpass", hash1));
        assertFalse(PasswordHasher.verifyPassword("secret123", "malformed"));
    }
}
