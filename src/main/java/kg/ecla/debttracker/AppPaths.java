package kg.ecla.debttracker;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Where the app keeps its files. The installed program folder is read-only,
 * so everything lives in the user's home folder:
 *   C:\Users\<name>\.debttracker\debttracker.db
 *   C:\Users\<name>\.debttracker\logs\app.log
 *   C:\Users\<name>\.debttracker\backups\   (automatic copy before a restore)
 */
public final class AppPaths {
    private AppPaths() { }

    /** The data folder. The system property "debttracker.home" overrides it (for testing). */
    public static Path dataDir() {
        String override = System.getProperty("debttracker.home");
        Path dir = override != null ? Path.of(override)
                : Path.of(System.getProperty("user.home"), ".debttracker");
        return ensureDir(dir);
    }

    public static Path databaseFile() {
        return dataDir().resolve("debttracker.db");
    }

    public static Path logDir() {
        return ensureDir(dataDir().resolve("logs"));
    }

    public static Path backupDir() {
        return ensureDir(dataDir().resolve("backups"));
    }

    private static Path ensureDir(Path dir) {
        try {
            return Files.createDirectories(dir);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot create folder " + dir, e);
        }
    }
}
