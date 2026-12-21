package kg.ecla.debttracker.util;

import java.util.Optional;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;

/** Standard message boxes, in Russian, so controllers stay short. */
public final class Dialogs {
    private Dialogs() { }

    public static void error(String message) {
        show(Alert.AlertType.ERROR, "Ошибка", message);
    }

    public static void info(String message) {
        show(Alert.AlertType.INFORMATION, "DebtTracker", message);
    }

    /** A yes/no question; true only if the user pressed the action button. */
    public static boolean confirm(String question, String details, String actionText) {
        ButtonType action = new ButtonType(actionText, ButtonBar.ButtonData.OK_DONE);
        ButtonType cancel = new ButtonType("Отмена", ButtonBar.ButtonData.CANCEL_CLOSE);
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, details, action, cancel);
        alert.setTitle("Подтверждение");
        alert.setHeaderText(question);
        Optional<ButtonType> answer = alert.showAndWait();
        return answer.isPresent() && answer.get() == action;
    }

    private static void show(Alert.AlertType type, String title, String message) {
        Alert alert = new Alert(type, message, ButtonType.OK);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.showAndWait();
    }
}
