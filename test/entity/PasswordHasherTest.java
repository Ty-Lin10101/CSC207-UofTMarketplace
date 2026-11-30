package entity;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PasswordHasherTest {
    @Test
    void hashMatchesOnlyTheOriginalPassword() {
        final String hash = PasswordHasher.hash("Secret1!");
        assertTrue(hash.startsWith("pbkdf2-sha256$"));
        assertFalse(hash.contains("Secret1!"));
        assertTrue(PasswordHasher.matches("Secret1!", hash));
        assertFalse(PasswordHasher.matches("secret1!", hash));
        assertFalse(PasswordHasher.matches("", hash));
    }

    @Test
    void samePasswordGetsADifferentSaltEachTime() {
        assertNotEquals(PasswordHasher.hash("Secret1!"), PasswordHasher.hash("Secret1!"));
    }

    @Test
    void malformedOrMissingHashesNeverMatch() {
        assertFalse(PasswordHasher.matches("Secret1!", null));
        assertFalse(PasswordHasher.matches(null, "pbkdf2-sha256$1$AA==$AA=="));
        assertFalse(PasswordHasher.matches("Secret1!", "Secret1!"));
        assertFalse(PasswordHasher.matches("Secret1!", "pbkdf2-sha256$x$AA==$AA=="));
        assertFalse(PasswordHasher.matches("Secret1!", "pbkdf2-sha256$1$not base64$AA=="));
    }

    @Test
    void nullPasswordIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> PasswordHasher.hash(null));
    }
}
