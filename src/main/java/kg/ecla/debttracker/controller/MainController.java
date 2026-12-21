package kg.ecla.debttracker.controller;

import java.io.File;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.stage.FileChooser;
import javafx.stage.Window;
import kg.ecla.debttracker.App;
import kg.ecla.debttracker.AppLog;
import kg.ecla.debttracker.AppPaths;
import kg.ecla.debttracker.SceneNavigator;
import kg.ecla.debttracker.db.DataAccessException;
import kg.ecla.debttracker.service.Session;
import kg.ecla.debttracker.util.Dates;
import kg.ecla.debttracker.util.Dialogs;

/**
 * Main window: the menu bar, the three tabs (each with its own FXML and
 * controller) and the status line. Handles backup, restore and logout.
 */
public class MainController {
    @FXML private TabPane tabPane;
    @FXML private Tab debtsTab;
    @FXML private Tab peopleTab;
    @FXML private Tab reportsTab;
    @FXML private Label statusLabel;

    // Controllers of the included tab FXML files (fx:id + "Controller").
    @FXML private DebtsController debtsViewController;
    @FXML private PeopleController peopleViewController;
    @FXML private ReportsController reportsViewController;

    @FXML
    private void initialize() {
        statusLabel.setText("Вы вошли как " + Session.user().getUsername()
                + "   ·   Данные: " + App.database().getFile());
        // A change on one tab refreshes all of them, so no table is ever stale.
        debtsViewController.setOnDataChanged(this::refreshAll);
        peopleViewController.setOnDataChanged(this::refreshAll);
        tabPane.getSelectionModel().selectedItemProperty().addListener((obs, old, tab) -> {
            if (tab == reportsTab) {
                reportsViewController.refresh();
            }
        });
        Platform.runLater(this::addShortcuts);   // the scene exists only after initialize
        refreshAll();
    }

    private void refreshAll() {
        debtsViewController.refresh();
        peopleViewController.refresh();
        reportsViewController.refresh();
    }

    /** Ctrl+F puts the cursor in the search field of the open tab. */
    private void addShortcuts() {
        tabPane.getScene().getAccelerators().put(
                new KeyCodeCombination(KeyCode.F, KeyCombination.SHORTCUT_DOWN), () -> {
                    if (tabPane.getSelectionModel().getSelectedItem() == peopleTab) {
                        peopleViewController.focusSearch();
                    } else {
                        tabPane.getSelectionModel().select(debtsTab);
                        debtsViewController.focusSearch();
                    }
                });
    }

    // ------------------------------------------------------------ menu "Файл"

    @FXML
    private void onNewDebt() {
        tabPane.getSelectionModel().select(debtsTab);
        debtsViewController.onNewDebt();
    }

    @FXML
    private void onBackup() {
        FileChooser chooser = backupChooser("Создать резервную копию");
        chooser.setInitialFileName("debttracker-backup-" + LocalDate.now() + ".db");
        File file = chooser.showSaveDialog(window());
        if (file == null) {
            return;                                     // the user cancelled
        }
        try {
            App.backup().backupTo(file.toPath());
            AppLog.info("Backup saved");
            Dialogs.info("Резервная копия сохранена:\n" + file
                    + "\n\nСуммы, телефоны и заметки в ней остаются зашифрованными.");
        } catch (DataAccessException e) {
            AppLog.error("Backup failed", e);
            Dialogs.error(e.getMessage());
        }
    }

    @FXML
    private void onRestore() {
        File file = backupChooser("Восстановить из копии").showOpenDialog(window());
        if (file == null) {
            return;
        }
        try {
            App.backup().validateBackup(file.toPath());
        } catch (DataAccessException e) {
            Dialogs.error(e.getMessage());
            return;
        }
        boolean ok = Dialogs.confirm("Текущие данные будут заменены данными из копии. Продолжить?",
                "Файл: " + file + "\nИзменён: " + Dates.format(LocalDate.ofInstant(
                        Instant.ofEpochMilli(file.lastModified()), ZoneId.systemDefault())),
                "Восстановить");
        if (ok) {
            restore(file.toPath());
        }
    }

    private void restore(Path file) {
        try {
            Path safetyCopy = App.backup().restoreFrom(file);
            AppLog.info("Data restored from backup");
            logoutAndShowLogin();
            Dialogs.info("Данные восстановлены. Войдите с паролем, который действовал "
                    + "на момент создания копии.\n\nПрежние данные сохранены в:\n" + safetyCopy);
        } catch (DataAccessException e) {
            AppLog.error("Restore failed", e);
            Dialogs.error(e.getMessage());
        }
    }

    private FileChooser backupChooser(String title) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle(title);
        File documents = new File(System.getProperty("user.home"), "Documents");
        if (documents.isDirectory()) {
            chooser.setInitialDirectory(documents);
        }
        chooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("База DebtTracker (*.db)", "*.db"),
                new FileChooser.ExtensionFilter("Все файлы", "*.*"));
        return chooser;
    }

    @FXML
    private void onLogout() {
        AppLog.info("Logout");
        logoutAndShowLogin();
    }

    /** Clears the tables, wipes the key and goes back to the login screen. */
    private void logoutAndShowLogin() {
        debtsViewController.clear();
        peopleViewController.clear();
        reportsViewController.clear();
        SceneNavigator.closeDialogs();
        App.auth().logout();
        SceneNavigator.showLogin();
    }

    @FXML
    private void onExit() {
        App.auth().logout();
        Platform.exit();
    }

    // ------------------------------------------------------------ menu "Справка"

    @FXML
    private void onAbout() {
        Dialogs.info("""
                DebtTracker 1.0 — «Кто кому должен»

                Учёт личных долгов и займов.
                Суммы, телефоны и заметки хранятся зашифрованными (AES-GCM) \
                ключом, который получается из вашего пароля.

                Капстоун-проект, Java Programming Language, E|C LA, осень 2026.""");
    }

    @FXML
    private void onDataLocation() {
        Dialogs.info("База данных:\n" + App.database().getFile()
                + "\n\nЖурнал:\n" + AppPaths.logDir().resolve("app.log")
                + "\n\nКопии перед восстановлением:\n" + AppPaths.backupDir()
                + "\n\nУдаление программы эти файлы не трогает.");
    }

    private Window window() {
        return tabPane.getScene().getWindow();
    }
}
