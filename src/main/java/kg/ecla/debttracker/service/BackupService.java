package kg.ecla.debttracker.service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import kg.ecla.debttracker.db.DataAccessException;
import kg.ecla.debttracker.db.Database;
import org.sqlite.SQLiteConfig;

/**
 * Backup and restore of the whole database file with the sqlite-jdbc
 * commands "backup to" and "restore from". The copy is byte-for-byte the
 * database, so the encrypted columns stay encrypted in the backup.
 */
public class BackupService {
    private static final byte[] SQLITE_HEADER = "SQLite format 3\0".getBytes(StandardCharsets.US_ASCII);
    private static final List<String> REQUIRED_TABLES = List.of("user", "person", "debt", "payment");
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss");

    private final Database db;
    private final Path safetyDir;

    /** safetyDir is where the current data is copied before a restore. */
    public BackupService(Database db, Path safetyDir) {
        this.db = db;
        this.safetyDir = safetyDir;
    }

    /** Copies the whole database to the chosen file. */
    public void backupTo(Path target) {
        try (Connection conn = db.getConnection(); Statement st = conn.createStatement()) {
            // "backup to" is a command of the driver, not SQL, so it cannot take a ?.
            // The path comes from the FileChooser and is checked by quote() instead.
            st.executeUpdate("backup to " + quote(target));
        } catch (SQLException e) {
            throw new DataAccessException("Не удалось сохранить копию. Проверьте, что папка доступна для записи.", e);
        }
    }

    /**
     * Replaces the current data with the backup. The file is checked first,
     * and the current data is saved to the backups folder in case of a mistake.
     * Returns the path of that safety copy.
     */
    public Path restoreFrom(Path source) {
        validateBackup(source);
        Path safetyCopy = safetyDir.resolve("before-restore-" + LocalDateTime.now().format(STAMP) + ".db");
        backupTo(safetyCopy);
        try (Connection conn = db.getConnection(); Statement st = conn.createStatement()) {
            st.executeUpdate("restore from " + quote(source));
        } catch (SQLException e) {
            throw new DataAccessException("Не удалось восстановить данные из копии.", e);
        }
        return safetyCopy;
    }

    /**
     * Throws if the file is not a DebtTracker backup: it must start with the SQLite
     * header, contain our four tables and exactly one account. Opened read-only.
     */
    public void validateBackup(Path file) {
        String notBackup = "Файл не является резервной копией DebtTracker.";
        if (file == null || !Files.isRegularFile(file) || !hasSqliteHeader(file)) {
            throw new DataAccessException(notBackup);
        }
        SQLiteConfig config = new SQLiteConfig();
        config.setReadOnly(true);
        try (Connection conn = DriverManager.getConnection("jdbc:sqlite:" + file, config.toProperties())) {
            if (!hasAllTables(conn) || countUsers(conn) != 1) {
                throw new DataAccessException(notBackup);
            }
        } catch (SQLException e) {
            throw new DataAccessException(notBackup, e);
        }
    }

    private static boolean hasSqliteHeader(Path file) {
        try (InputStream in = Files.newInputStream(file)) {
            return Arrays.equals(in.readNBytes(SQLITE_HEADER.length), SQLITE_HEADER);
        } catch (IOException e) {
            return false;
        }
    }

    private static boolean hasAllTables(Connection conn) throws SQLException {
        String sql = "SELECT COUNT(*) FROM sqlite_master WHERE type = 'table' AND name IN (?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < REQUIRED_TABLES.size(); i++) {
                ps.setString(i + 1, REQUIRED_TABLES.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) == REQUIRED_TABLES.size();
            }
        }
    }

    private static int countUsers(Connection conn) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM user");
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    /**
     * Puts the absolute path in single quotes for the backup/restore command.
     * The driver has no way to escape a quote inside the path, so such a path
     * is refused instead (it could otherwise break out of the quotes).
     */
    static String quote(Path path) {
        String text = path.toAbsolutePath().toString();
        if (text.contains("'") || text.contains("\"")) {
            throw new DataAccessException("Имя файла или папки не должно содержать кавычек.");
        }
        return "'" + text + "'";
    }
}
