package kg.ecla.debttracker;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.stage.Stage;
import kg.ecla.debttracker.db.Database;
import kg.ecla.debttracker.security.LoginAttemptLimiter;
import kg.ecla.debttracker.service.AuthService;
import kg.ecla.debttracker.service.BackupService;
import kg.ecla.debttracker.service.Session;
import kg.ecla.debttracker.util.Dialogs;

/**
 * JavaFX application class. Opens the database in the user's home folder,
 * creates the tables on first run and shows the setup or login screen.
 */
public class App extends Application {
    private static Database database;
    private static AuthService auth;
    private static BackupService backup;

    @Override
    public void start(Stage stage) {
        AppLog.init();
        // Any unexpected error becomes a message box instead of a stack trace on screen.
        Thread.currentThread().setUncaughtExceptionHandler((thread, e) -> {
            AppLog.error("Unexpected error", e);
            Dialogs.error("Непредвиденная ошибка: " + e.getMessage());
        });
        try {
            database = new Database(AppPaths.databaseFile());
            database.initSchema();
            auth = new AuthService(database, new LoginAttemptLimiter());
            backup = new BackupService(database, AppPaths.backupDir());
        } catch (RuntimeException e) {
            AppLog.error("Cannot open database", e);
            Dialogs.error("Не удалось открыть базу данных:\n" + e.getMessage());
            Platform.exit();
            return;
        }
        AppLog.info("App started, data file " + database.getFile());
        SceneNavigator.init(stage);
        SceneNavigator.showStartScreen();
        stage.show();
    }

    @Override
    public void stop() {
        Session.clear();    // wipe the key when the window is closed
    }

    public static Database database() {
        return database;
    }

    public static AuthService auth() {
        return auth;
    }

    public static BackupService backup() {
        return backup;
    }

    public static void main(String[] args) {
        launch(args);
    }
}
