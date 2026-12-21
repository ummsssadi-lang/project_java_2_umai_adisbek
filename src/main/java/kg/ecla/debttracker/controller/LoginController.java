package kg.ecla.debttracker.controller;

import java.util.Arrays;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TextField;
import javafx.util.Duration;
import kg.ecla.debttracker.App;
import kg.ecla.debttracker.AppLog;
import kg.ecla.debttracker.SceneNavigator;
import kg.ecla.debttracker.security.LoginAttemptLimiter;
import kg.ecla.debttracker.service.AuthService.LoginResult;
import kg.ecla.debttracker.util.Dialogs;

/** Login screen. Nothing else in the app can be reached without passing it. */
public class LoginController {
    /** One message for a wrong username and a wrong password alike. */
    static final String INVALID_LOGIN = "Неверное имя пользователя или пароль";

    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private Button loginButton;
    @FXML private ProgressIndicator progress;
    @FXML private Label errorLabel;

    private Timeline countdown;

    @FXML
    private void initialize() {
        if (limiter().isLocked()) {      // e.g. logged out while still locked
            startCountdown();
        }
    }

    @FXML
    private void onLogin() {
        if (limiter().isLocked()) {
            startCountdown();
            return;
        }
        String username = usernameField.getText().trim();
        char[] password = passwordField.getText().toCharArray();
        passwordField.clear();
        loginInBackground(username, password);
    }

    /** Checking the password and deriving the key (2 x PBKDF2) takes about a second. */
    private void loginInBackground(String username, char[] password) {
        Task<LoginResult> task = new Task<>() {
            @Override
            protected LoginResult call() throws Exception {
                return App.auth().login(username, password);
            }
        };
        task.setOnSucceeded(e -> {
            Arrays.fill(password, '\0');    // overwrite our copy of the password
            setBusy(false);
            showResult(task.getValue());
        });
        task.setOnFailed(e -> {
            Arrays.fill(password, '\0');
            setBusy(false);
            AppLog.error("Login failed with an error", task.getException());
            errorLabel.setText("Ошибка входа: " + task.getException().getMessage());
        });
        setBusy(true);
        new Thread(task, "login").start();
    }

    private void showResult(LoginResult result) {
        switch (result) {
            case SUCCESS -> {
                AppLog.info("Login succeeded");
                SceneNavigator.showMain();
            }
            case LOCKED -> {
                AppLog.info("Login locked after too many failed attempts");
                startCountdown();
            }
            case INVALID -> {
                AppLog.info("Login failed");
                errorLabel.setText(INVALID_LOGIN);
            }
        }
    }

    /** Disables the button and shows the seconds left, updated every second. */
    private void startCountdown() {
        if (countdown != null) {
            countdown.stop();
        }
        loginButton.setDisable(true);
        updateCountdown();
        countdown = new Timeline(new KeyFrame(Duration.seconds(1), e -> updateCountdown()));
        countdown.setCycleCount(Timeline.INDEFINITE);
        countdown.play();
    }

    private void updateCountdown() {
        if (limiter().isLocked()) {
            errorLabel.setText(LoginAttemptLimiter.MAX_ATTEMPTS + " неверных попыток подряд. "
                    + "Попробуйте через " + limiter().secondsLeft() + " с");
        } else {
            countdown.stop();
            loginButton.setDisable(false);
            errorLabel.setText("");
        }
    }

    @FXML
    private void onForgotPassword() {
        Dialogs.info("""
                Пароль восстановить нельзя.

                Суммы, телефоны и заметки зашифрованы ключом, который получается из вашего пароля. \
                Без пароля их не может расшифровать никто, включая автора программы.

                Резервная копия защищает от потери компьютера, но не от потери пароля: \
                копия открывается тем же паролем, который был при её создании.""");
    }

    private void setBusy(boolean busy) {
        loginButton.setDisable(busy);
        progress.setVisible(busy);
        if (busy) {
            errorLabel.setText("");
        }
    }

    private LoginAttemptLimiter limiter() {
        return App.auth().limiter();
    }
}
