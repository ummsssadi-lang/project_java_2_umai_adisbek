package kg.ecla.debttracker.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;

class MoneyTest {

    @ParameterizedTest
    @CsvSource(delimiter = ';', value = {
        "1 234,50; 123450",
        "1234.5;   123450",
        "0,01;     1",
        "1500;     150000",
        "100000000; 10000000000"
    })
    void parsesValidAmounts(String text, long tiyin) throws Exception {
        assertEquals(tiyin, Money.parse(text));
    }

    @ParameterizedTest
    @ValueSource(strings = {"abc", "-5", "0", "0,00", "1,234", "100000001", "", "   ", "12,3,4"})
    void rejectsInvalidAmounts(String text) {
        assertThrows(ValidationException.class, () -> Money.parse(text));
    }

    @Test
    void formatsWithSpacesAndComma() {
        assertEquals("1 234,50", Money.format(123450));
        assertEquals("0,05", Money.format(5));
        assertEquals("-1 000,00", Money.format(-100000));
        assertEquals("1 234,50 сом", Money.withCurrency(123450));
    }

    @Test
    void inputFormatParsesBack() throws Exception {
        assertEquals(123405, Money.parse(Money.toInput(123405)));
    }
}
