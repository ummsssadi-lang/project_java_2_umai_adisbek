package kg.ecla.debttracker.db;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Locale;
import org.sqlite.Function;
import org.sqlite.SQLiteConfig;

/**
 * Opens connections to the SQLite file and creates the tables on first run.
 * Every DAO gets its connections from here.
 */
public class Database {
    private final Path dbFile;

    public Database(Path dbFile) {
        this.dbFile = dbFile;
    }

    public Path getFile() {
        return dbFile;
    }

    /**
     * A new connection with foreign keys switched on (SQLite has them off by default)
     * and our ulower() function, which lower-cases Cyrillic too. SQLite's own lower()
     * and LIKE only ignore case for Latin letters, so "айб" would not find "Айбек".
     */
    public Connection getConnection() throws SQLException {
        SQLiteConfig config = new SQLiteConfig();
        config.enforceForeignKeys(true);    // PRAGMA foreign_keys = ON
        Connection conn = DriverManager.getConnection("jdbc:sqlite:" + dbFile, config.toProperties());
        Function.create(conn, "ulower", new Function() {
            @Override
            protected void xFunc() throws SQLException {
                String value = value_text(0);
                result(value == null ? null : value.toLowerCase(Locale.ROOT));
            }
        });
        return conn;
    }

    /** Creates the tables and indexes if they do not exist yet. Safe to call on every start. */
    public void initSchema() {
        try (Connection conn = getConnection(); Statement st = conn.createStatement()) {
            for (String sql : Schema.DDL) {
                st.executeUpdate(sql);      // fixed text, no user input
            }
        } catch (SQLException e) {
            throw new DataAccessException("Не удалось создать таблицы базы данных", e);
        }
    }
}
