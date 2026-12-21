package kg.ecla.debttracker.util;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.regex.Pattern;

/**
 * Input checks for every form. Each method returns the cleaned value
 * or throws ValidationException with a message for the user.
 */
public final class Validators {
    public static final int MIN_PASSWORD = 8;
    public static final int MAX_PASSWORD = 128;

    private static final Pattern USERNAME = Pattern.compile("[A-Za-z0-9_.]{3,32}");
    private static final Pattern PHONE = Pattern.compile("\\+?[0-9 ()-]{7,20}");

    private Validators() { }

    public static String username(String value) throws ValidationException {
        String name = value == null ? "" : value.trim();
        if (!USERNAME.matcher(name).matches()) {
            throw new ValidationException("Имя пользователя: 3–32 символа, латинские буквы, цифры, _ и точка.");
        }
        return name;
    }

    /** New password: 8 to 128 characters, typed the same way twice. */
    public static void newPassword(char[] password, char[] confirm) throws ValidationException {
        if (password.length < MIN_PASSWORD) {
            throw new ValidationException("Пароль должен быть не короче " + MIN_PASSWORD + " символов.");
        }
        if (password.length > MAX_PASSWORD) {
            throw new ValidationException("Пароль должен быть не длиннее " + MAX_PASSWORD + " символов.");
        }
        if (!Arrays.equals(password, confirm)) {
            throw new ValidationException("Пароль и подтверждение не совпадают.");
        }
    }

    /** Required text: trimmed, not empty, not longer than max. */
    public static String required(String value, String field, int max) throws ValidationException {
        String text = value == null ? "" : value.trim();
        if (text.isEmpty()) {
            throw new ValidationException("Поле «" + field + "» обязательно.");
        }
        return maxLength(text, field, max);
    }

    /** Optional text: empty gives null (stored as NULL), otherwise limited in length. */
    public static String optional(String value, String field, int max) throws ValidationException {
        String text = value == null ? "" : value.trim();
        return text.isEmpty() ? null : maxLength(text, field, max);
    }

    /** Optional phone: digits, spaces, ( ) - and a leading +, 7 to 20 characters. */
    public static String phone(String value) throws ValidationException {
        String text = value == null ? "" : value.trim();
        if (text.isEmpty()) {
            return null;
        }
        if (!PHONE.matcher(text).matches()) {
            throw new ValidationException("Телефон: только цифры, пробелы, скобки, дефис и + (7–20 символов).");
        }
        return text;
    }

    public static LocalDate requiredDate(LocalDate date, String field) throws ValidationException {
        if (date == null) {
            throw new ValidationException("Укажите дату в поле «" + field + "» (например, 21.12.2026).");
        }
        return date;
    }

    public static void notInFuture(LocalDate date, String field, LocalDate today) throws ValidationException {
        if (date.isAfter(today)) {
            throw new ValidationException("«" + field + "» не может быть позже сегодняшнего дня.");
        }
    }

    public static void notBefore(LocalDate date, LocalDate earliest, String message) throws ValidationException {
        if (date != null && date.isBefore(earliest)) {
            throw new ValidationException(message);
        }
    }

    private static String maxLength(String text, String field, int max) throws ValidationException {
        if (text.length() > max) {
            throw new ValidationException("Поле «" + field + "»: не больше " + max + " символов.");
        }
        return text;
    }
}
