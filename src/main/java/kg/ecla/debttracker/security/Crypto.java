package kg.ecla.debttracker.security;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * AES-256-GCM encryption of single values.
 *
 * The key is derived from the user's password and key_salt at login and
 * lives only in this object, in memory. It is never written to disk.
 * Stored format: Base64( 12-byte IV | ciphertext + 16-byte tag ).
 */
public class Crypto {
    private static final int IV_BYTES = 12;
    private static final int TAG_BITS = 128;
    private static final SecureRandom RANDOM = new SecureRandom();

    private byte[] keyBytes;
    private SecretKeySpec key;

    public Crypto(char[] password, byte[] keySalt) throws GeneralSecurityException {
        keyBytes = PasswordUtil.pbkdf2(password, keySalt);
        key = new SecretKeySpec(keyBytes, "AES");
    }

    /** Encrypts with a new random IV, so the same value never looks the same twice. */
    public String encrypt(String plain) throws GeneralSecurityException {
        byte[] iv = new byte[IV_BYTES];
        RANDOM.nextBytes(iv);
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, requireKey(), new GCMParameterSpec(TAG_BITS, iv));
        byte[] ct = cipher.doFinal(plain.getBytes(StandardCharsets.UTF_8));
        byte[] out = ByteBuffer.allocate(IV_BYTES + ct.length).put(iv).put(ct).array();
        return Base64.getEncoder().encodeToString(out);
    }

    /** Decrypts; GCM throws AEADBadTagException if the data was changed or the key is wrong. */
    public String decrypt(String stored) throws GeneralSecurityException {
        byte[] all = Base64.getDecoder().decode(stored);
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, requireKey(), new GCMParameterSpec(TAG_BITS, all, 0, IV_BYTES));
        byte[] pt = cipher.doFinal(all, IV_BYTES, all.length - IV_BYTES);
        return new String(pt, StandardCharsets.UTF_8);
    }

    /** For optional fields: an empty value is stored as NULL, not encrypted. */
    public String encryptNullable(String plain) throws GeneralSecurityException {
        return plain == null || plain.isEmpty() ? null : encrypt(plain);
    }

    public String decryptNullable(String stored) throws GeneralSecurityException {
        return stored == null ? null : decrypt(stored);
    }

    /** Called at logout: overwrite our copy of the key and drop the reference. */
    public void destroy() {
        if (keyBytes != null) {
            Arrays.fill(keyBytes, (byte) 0);
        }
        keyBytes = null;
        key = null;
    }

    private SecretKeySpec requireKey() {
        if (key == null) {
            throw new IllegalStateException("Encryption key was cleared (logged out)");
        }
        return key;
    }
}
