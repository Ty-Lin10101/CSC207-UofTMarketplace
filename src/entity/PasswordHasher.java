package entity;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Hashes and checks passwords with salted PBKDF2-HMAC-SHA256.
 * Stored format: {@code pbkdf2-sha256$<iterations>$<salt>$<hash>}, so the
 * iteration count can be raised later without breaking existing accounts.
 */
public final class PasswordHasher {
    private static final String PREFIX = "pbkdf2-sha256";
    private static final String SEPARATOR = "$";
    private static final int ITERATIONS = 600_000;
    private static final int SALT_BYTES = 16;
    private static final int KEY_BITS = 256;
    private static final int PARTS = 4;
    private static final SecureRandom RANDOM = new SecureRandom();

    private PasswordHasher() {
    }

    /**
     * Returns a new salted hash of the password.
     *
     * @param password the plain-text password; must not be null
     * @return the encoded hash
     */
    public static String hash(String password) {
        if (password == null) {
            throw new IllegalArgumentException("Password cannot be null.");
        }
        final byte[] salt = new byte[SALT_BYTES];
        RANDOM.nextBytes(salt);
        final byte[] hash = derive(password, salt, ITERATIONS);
        final Base64.Encoder base64 = Base64.getEncoder();
        return PREFIX + SEPARATOR + ITERATIONS + SEPARATOR
                + base64.encodeToString(salt) + SEPARATOR + base64.encodeToString(hash);
    }

    /**
     * Checks a plain-text password against a hash made by {@link #hash(String)}.
     *
     * @param password the password to check
     * @param storedHash the stored hash
     * @return true only when the password matches
     */
    public static boolean matches(String password, String storedHash) {
        if (password == null || storedHash == null) {
            return false;
        }
        final String[] parts = storedHash.split("\\$");
        if (parts.length != PARTS || !PREFIX.equals(parts[0])) {
            return false;
        }
        try {
            final int iterations = Integer.parseInt(parts[1]);
            final Base64.Decoder base64 = Base64.getDecoder();
            final byte[] salt = base64.decode(parts[2]);
            final byte[] expected = base64.decode(parts[3]);
            final byte[] actual = derive(password, salt, iterations);
            // Constant-time comparison so timing doesn't leak how much matched.
            return MessageDigest.isEqual(expected, actual);
        }
        catch (IllegalArgumentException exception) {
            return false;
        }
    }

    private static byte[] derive(String password, byte[] salt, int iterations) {
        final PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, iterations, KEY_BITS);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        }
        catch (GeneralSecurityException exception) {
            throw new IllegalStateException("Password hashing is unavailable.", exception);
        }
        finally {
            spec.clearPassword();
        }
    }
}
