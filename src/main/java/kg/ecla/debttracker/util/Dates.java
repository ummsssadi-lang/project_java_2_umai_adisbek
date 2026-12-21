package kg.ecla.debttracker.util;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import javafx.scene.control.DatePicker;
import javafx.util.StringConverter;

/** Dates are shown as 21.12.2026; in the database they are stored as 2026-12-21. */
public final class Dates {
    private static final DateTimeFormatter SHOWN = DateTimeFormatter.ofPattern("dd.MM.uuuu");

    private Dates() { }

    public static String format(LocalDate date) {
        return date == null ? "" : SHOWN.format(date);
    }

    /**
     * Makes a DatePicker show dd.MM.yyyy and never throw on text it cannot read
     * (the default converter throws an exception when focus leaves the field).
     */
    public static void setUp(DatePicker picker) {
        picker.setPromptText("ДД.ММ.ГГГГ");
        picker.setConverter(new StringConverter<>() {
            @Override
            public String toString(LocalDate date) {
                return format(date);
            }

            @Override
            public LocalDate fromString(String text) {
                try {
                    return text == null || text.isBlank() ? null : LocalDate.parse(text.trim(), SHOWN);
                } catch (DateTimeParseException e) {
                    return null;
                }
            }
        });
    }

    /** Reads what was typed. Empty gives null; text that is not a date gives a message. */
    public static LocalDate read(DatePicker picker, String field) throws ValidationException {
        String text = picker.getEditor().getText().trim();
        if (text.isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(text, SHOWN);
        } catch (DateTimeParseException e) {
            throw new ValidationException("«" + field + "»: дата должна быть в виде 21.12.2026.");
        }
    }
}
