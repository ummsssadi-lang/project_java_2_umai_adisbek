package kg.ecla.debttracker.util;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Money is kept as a whole number of tyiyn (1 som = 100 tyiyn) in a long.
 * double is never used for money: 0.1 + 0.2 is not 0.3 in double.
 */
public final class Money {
    /** 100 000 000 som is the largest amount the forms accept. */
    public static final long MAX_TIYIN = 100_000_000L * 100;

    // digits, optionally a comma or dot and 1-2 more digits: 1500 / 1500,5 / 1500.50
    private static final Pattern AMOUNT = Pattern.compile("(\\d{1,9})(?:[.,](\\d{1,2}))?");

    private Money() { }

    /**
     * "1 234,50" -> 123450. Spaces between thousands are allowed.
     * Throws ValidationException with a message for the user on anything else.
     */
    public static long parse(String text) throws ValidationException {
        String clean = text == null ? "" : text.replace(" ", "").replace("\u00A0", "");
        if (clean.isEmpty()) {
            throw new ValidationException("Введите сумму.");
        }
        Matcher m = AMOUNT.matcher(clean);
        if (!m.matches()) {
            throw new ValidationException("Сумма должна быть числом, например 1500 или 1500,50 "
                    + "(не больше двух знаков после запятой).");
        }
        String fraction = m.group(2) == null ? "0" : (m.group(2) + "0").substring(0, 2);
        long tiyin = Long.parseLong(m.group(1)) * 100 + Long.parseLong(fraction);
        if (tiyin <= 0) {
            throw new ValidationException("Сумма должна быть больше нуля.");
        }
        if (tiyin > MAX_TIYIN) {
            throw new ValidationException("Сумма не может быть больше 100 000 000 сом.");
        }
        return tiyin;
    }

    /** 123450 -> "1 234,50" */
    public static String format(long tiyin) {
        String sign = tiyin < 0 ? "-" : "";
        long abs = Math.abs(tiyin);
        String whole = String.format(Locale.ROOT, "%,d", abs / 100).replace(',', ' ');
        return sign + whole + "," + String.format("%02d", abs % 100);
    }

    /** 123450 -> "1 234,50 сом" */
    public static String withCurrency(long tiyin) {
        return format(tiyin) + " сом";
    }

    /** For the edit form: 123450 -> "1234,50" (no spaces, so it parses back). */
    public static String toInput(long tiyin) {
        return (tiyin / 100) + "," + String.format("%02d", tiyin % 100);
    }
}
