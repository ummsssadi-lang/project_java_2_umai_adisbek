package kg.ecla.debttracker;

import java.io.IOException;
import java.util.logging.FileHandler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

/**
 * Writes events and error messages to ~/.debttracker/logs/app.log.
 * Rule: never log a password, a key or a decrypted value.
 */
public final class AppLog {
    private static final Logger LOG = Logger.getLogger("kg.ecla.debttracker");

    private AppLog() { }

    static void init() {
        try {
            FileHandler file = new FileHandler(AppPaths.logDir().resolve("app.log").toString(),
                    1_000_000, 1, true);
            file.setFormatter(new SimpleFormatter());
            LOG.addHandler(file);
            LOG.setLevel(Level.INFO);
        } catch (IOException e) {
            System.err.println("Cannot open log file: " + e.getMessage());
        }
    }

    public static void info(String message) {
        LOG.info(message);
    }

    public static void error(String message, Throwable e) {
        LOG.log(Level.SEVERE, message, e);
    }
}
