package kg.ecla.debttracker.util;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class ValidatorsTest {

    @Test
    void username() throws Exception {
        assertEquals("uma_2026", Validators.username("  uma_2026 "));
        assertThrows(ValidationException.class, () -> Validators.username("ab"));
        assertThrows(ValidationException.class, () -> Validators.username("Ума"));
        assertThrows(ValidationException.class, () -> Validators.username("has space"));
    }

    @Test
    void passwordNeedsEightCharactersAndMatchingConfirm() {
        assertThrows(ValidationException.class,
                () -> Validators.newPassword("1234567".toCharArray(), "1234567".toCharArray()));
        assertDoesNotThrow(() -> Validators.newPassword("12345678".toCharArray(), "12345678".toCharArray()));
        assertThrows(ValidationException.class,
                () -> Validators.newPassword("12345678".toCharArray(), "12345679".toCharArray()));
    }

    @Test
    void phone() throws Exception {
        assertEquals("+996 555 123-456", Validators.phone("+996 555 123-456"));
        assertNull(Validators.phone("  "));
        assertThrows(ValidationException.class, () -> Validators.phone("12ab567"));
        assertThrows(ValidationException.class, () -> Validators.phone("123"));
    }

    @Test
    void requiredAndOptionalText() throws Exception {
        assertThrows(ValidationException.class, () -> Validators.required("  ", "Имя", 100));
        assertThrows(ValidationException.class, () -> Validators.required("x".repeat(101), "Имя", 100));
        assertNull(Validators.optional("   ", "Заметка", 500));
    }

    @Test
    void dueDateCannotBeBeforeIssueDate() {
        LocalDate issued = LocalDate.of(2026, 12, 10);
        assertThrows(ValidationException.class,
                () -> Validators.notBefore(LocalDate.of(2026, 12, 9), issued, "msg"));
        assertDoesNotThrow(() -> Validators.notBefore(null, issued, "msg"));
        assertThrows(ValidationException.class,
                () -> Validators.notInFuture(LocalDate.of(2026, 12, 22), "Дата", LocalDate.of(2026, 12, 21)));
    }
}
