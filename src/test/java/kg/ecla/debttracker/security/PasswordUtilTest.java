package kg.ecla.debttracker.security;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PasswordUtilTest {

    @Test
    void correctPasswordVerifies() throws Exception {
        String stored = PasswordUtil.hash("secret-123".toCharArray());
        assertTrue(PasswordUtil.verify("secret-123".toCharArray(), stored));
    }

    @Test
    void wrongPasswordFails() throws Exception {
        String stored = PasswordUtil.hash("secret-123".toCharArray());
        assertFalse(PasswordUtil.verify("secret-124".toCharArray(), stored));
    }

    @Test
    void samePasswordGivesDifferentHashesBecauseOfSalt() throws Exception {
        String a = PasswordUtil.hash("secret-123".toCharArray());
        String b = PasswordUtil.hash("secret-123".toCharArray());
        assertNotEquals(a, b);
    }

    @Test
    void storedValueDoesNotContainPassword() throws Exception {
        String stored = PasswordUtil.hash("secret-123".toCharArray());
        assertFalse(stored.contains("secret"));
        assertTrue(stored.contains(":"), "format is salt:hash");
    }
}
