package kg.ecla.debttracker;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URL;
import java.util.Objects;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

/** Switches screens in the main window (setup -> login -> main) and opens modal dialogs. */
public final class SceneNavigator {
    private static final String CSS = "app.css";
    private static Stage stage;

    private SceneNavigator() { }

    static void init(Stage primaryStage) {
        stage = primaryStage;
        stage.setTitle("DebtTracker — Кто кому должен");
        stage.getIcons().add(new Image(resource("app-icon.png").toExternalForm()));
    }

    /** "Create account" on first run, otherwise the login screen. */
    public static void showStartScreen() {
        if (App.auth().isFirstRun()) {
            show("setup.fxml", 460, 440);
        } else {
            showLogin();
        }
    }

    public static void showLogin() {
        show("login.fxml", 460, 380);
    }

    public static void showMain() {
        show("main.fxml", 1100, 680);
        stage.setMinWidth(1000);
        stage.setMinHeight(650);
        stage.centerOnScreen();
    }

    /** Replaces the whole scene, so the controllers of the old screen are dropped. */
    private static void show(String fxml, double width, double height) {
        FXMLLoader loader = new FXMLLoader(resource(fxml));
        Scene scene = new Scene(load(loader), width, height);
        scene.getStylesheets().add(resource(CSS).toExternalForm());
        if (!"main.fxml".equals(fxml)) {
            stage.setMinWidth(0);
            stage.setMinHeight(0);
        }
        stage.setScene(scene);
    }

    /** A modal dialog and its controller; the caller sets it up and then calls showAndWait. */
    public record Dialog<T>(Stage stage, T controller) {
        public void showAndWait() {
            stage.showAndWait();
        }
    }

    public static <T> Dialog<T> dialog(String fxml, String title, Window owner) {
        FXMLLoader loader = new FXMLLoader(resource(fxml));
        Scene scene = new Scene(load(loader));
        scene.getStylesheets().add(resource(CSS).toExternalForm());
        Stage dialog = new Stage();
        dialog.setTitle(title);
        dialog.initOwner(owner);
        dialog.initModality(Modality.WINDOW_MODAL);
        dialog.setResizable(false);
        dialog.setScene(scene);
        return new Dialog<>(dialog, loader.getController());
    }

    /** Closes every dialog that is still open (used at logout). */
    public static void closeDialogs() {
        Window.getWindows().stream()
                .filter(w -> w != stage && w instanceof Stage)
                .toList()
                .forEach(w -> ((Stage) w).close());
    }

    private static URL resource(String name) {
        return Objects.requireNonNull(App.class.getResource(name), "Missing resource " + name);
    }

    private static Parent load(FXMLLoader loader) {
        try {
            return loader.load();
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot load " + loader.getLocation(), e);
        }
    }
}
