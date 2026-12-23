package kg.ecla.debttracker;

/**
 * Entry point used by the Windows installer.
 *
 * jpackage starts the app with JavaFX on the classpath. A main class that
 * extends Application cannot start that way, so this plain class simply
 * delegates to App.main.
 */
public class Launcher {
    public static void main(String[] args) {
        App.main(args);
    }
}
