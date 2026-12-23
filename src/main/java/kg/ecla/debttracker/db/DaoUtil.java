package kg.ecla.debttracker.db;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Locale;

/** Small helpers shared by the DAO classes. */
final class DaoUtil {
    private DaoUtil() { }

    /**
     * Turns search text into a LIKE pattern for ulower(column) LIKE ? ESCAPE '\':
     * "Айб" -> "%айб%". A % or _ typed by the user is escaped so it matches literally.
     */
    static String likePattern(String search) {
        String text = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);
        String escaped = text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        return "%" + escaped + "%";
    }

    /** Current time for created_at / updated_at, without nanoseconds. */
    static String now() {
        return LocalDateTime.now().withNano(0).toString().replace('T', ' ');
    }

    static String toText(LocalDate date) {
        return date == null ? null : date.toString();     // YYYY-MM-DD
    }

    static LocalDate toDate(String text) {
        return text == null ? null : LocalDate.parse(text);
    }

    /** SQLite reports a broken foreign key with this text. */
    static boolean isForeignKeyError(SQLException e) {
        return e.getMessage() != null && e.getMessage().contains("FOREIGN KEY");
    }
}
