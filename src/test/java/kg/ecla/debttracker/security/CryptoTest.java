package kg.ecla.debttracker.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Base64;
import javax.crypto.AEADBadTagException;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class CryptoTest {
    private static Crypto crypto;

    @BeforeAll
    static void createKey() throws Exception {
        crypto = new Crypto("password-1".toCharArray(), PasswordUtil.newSalt());
    }

    @Test
    void roundTripKeepsCyrillicAndLongText() throws Exception {
        for (String value : new String[] {"Айбек занял на лечение", "", "x".repeat(500), "150000"}) {
            assertEquals(value, crypto.decrypt(crypto.encrypt(value)));
        }
    }

    @Test
    void sameValueEncryptsDifferentlyEachTime() throws Exception {
        assertNotEquals(crypto.encrypt("5000"), crypto.encrypt("5000"));   // new random IV
    }

    @Test
    void otherKeyCannotDecrypt() throws Exception {
        String stored = crypto.encrypt("secret note");
        Crypto other = new Crypto("password-2".toCharArray(), PasswordUtil.newSalt());
        assertThrows(AEADBadTagException.class, () -> other.decrypt(stored));
    }

    @Test
    void changedByteIsDetected() throws Exception {
        byte[] bytes = Base64.getDecoder().decode(crypto.encrypt("10000"));
        bytes[bytes.length - 1] ^= 1;
        String tampered = Base64.getEncoder().encodeToString(bytes);
        assertThrows(AEADBadTagException.class, () -> crypto.decrypt(tampered));
    }

    @Test
    void emptyOptionalFieldIsStoredAsNull() throws Exception {
        assertNull(crypto.encryptNullable(""));
        assertNull(crypto.encryptNullable(null));
        assertNull(crypto.decryptNullable(null));
    }

    @Test
    void destroyedKeyCannotBeUsed() throws Exception {
        Crypto temp = new Crypto("password-3".toCharArray(), PasswordUtil.newSalt());
        temp.destroy();
        assertThrows(IllegalStateException.class, () -> temp.encrypt("x"));
    }
}
