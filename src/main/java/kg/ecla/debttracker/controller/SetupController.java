package kg.ecla.debttracker.controller;

import java.util.Arrays;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TextField;
import kg.ecla.debttracker.App;
import kg.ecla.debttracker.AppLog;
import kg.ecla.debttracker.SceneNavigator;
import kg.ecla.debttracker.util.Dialogs;
import kg.ecla.debttracker.util.ValidationException;
import kg.ecla.debttracker.util.Validators;

/** First-run "Create account" screen. Shown only while the user table is empty. */
public class SetupController {
    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private PasswordField confirmField;
    @FXML private Button createButton;
    @FXML private ProgressIndicator progress;
    @FXML private Label errorLabel;

    @FXML
    private void onCreateAccount() {
        char[] password = passwordField.getText().toCharArray();
        char[] confirm = confirmField.getText().toCharArray();
        try {
            String username = Validators.username(usernameField.getText());
            Validators.newPassword(password, confirm);
            createInBackground(username, password);
        } catch (ValidationException e) {
            errorLabel.setText(e.getMessage());
            Arrays.fill(password, '\0');
        } finally {
            Arrays.fill(confirm, '\0');
            passwordField.clear();
            confirmField.clear();
        }
    }

    /** PBKDF2 takes about half a second, so it runs off the UI thread. */
    private void createInBackground(String username, char[] password) {
        Task<Void> task = new Task<>() {
            @Override
            protected Void call() throws Exception {
                App.auth().createAccount(username, password);
                return null;
            }
        };
        task.setOnSucceeded(e -> {
            Arrays.fill(password, '\0');
            AppLog.info("Account created");
            Dialogs.info("Аккаунт создан. Теперь войдите.\n\n"
                    + "Запомните пароль: без него данные расшифровать невозможно.");
            SceneNavigator.showLogin();
        });
        task.setOnFailed(e -> {
            Arrays.fill(password, '\0');
            setBusy(false);
            AppLog.error("Account creation failed", task.getException());
            errorLabel.setText("Не удалось создать аккаунт: " + task.getException().getMessage());
        });
        setBusy(true);
        new Thread(task, "create-account").start();
    }

    private void setBusy(boolean busy) {
        createButton.setDisable(busy);
        progress.setVisible(busy);
        errorLabel.setText("");
    }
}
