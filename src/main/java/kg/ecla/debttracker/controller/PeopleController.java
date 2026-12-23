package kg.ecla.debttracker.controller;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import kg.ecla.debttracker.SceneNavigator;
import kg.ecla.debttracker.db.DataAccessException;
import kg.ecla.debttracker.model.Person;
import kg.ecla.debttracker.service.Session;
import kg.ecla.debttracker.util.Dialogs;

/** "Люди" tab: everyone I have debts with, with search by name. */
public class PeopleController {
    private static final int NOTE_PREVIEW = 40;

    @FXML private TextField searchField;
    @FXML private TableView<Person> table;
    @FXML private TableColumn<Person, String> colName;
    @FXML private TableColumn<Person, String> colPhone;
    @FXML private TableColumn<Person, Number> colOpenDebts;
    @FXML private TableColumn<Person, String> colNote;

    private Runnable onDataChanged = () -> { };

    @FXML
    private void initialize() {
        colName.setCellValueFactory(c -> text(c.getValue().getFullName()));
        colPhone.setCellValueFactory(c -> text(c.getValue().getPhone()));
        colOpenDebts.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().getOpenDebtCount()));
        colNote.setCellValueFactory(c -> text(shorten(c.getValue().getNote())));
        table.setRowFactory(t -> {
            TableRow<Person> row = new TableRow<>();
            row.setOnMouseClicked(e -> {
                if (e.getClickCount() == 2 && !row.isEmpty()) {
                    onEdit();
                }
            });
            return row;
        });
        table.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.DELETE) {
                onDelete();
            }
        });
        searchField.textProperty().addListener((obs, old, now) -> refresh());
    }

    void setOnDataChanged(Runnable callback) {
        this.onDataChanged = callback;
    }

    private static SimpleStringProperty text(String value) {
        return new SimpleStringProperty(value == null ? "" : value);
    }

    /** Long notes are cut in the table; the full text is in the edit form. */
    private static String shorten(String note) {
        if (note == null || note.length() <= NOTE_PREVIEW) {
            return note;
        }
        return note.substring(0, NOTE_PREVIEW) + "…";
    }

    void refresh() {
        if (!Session.isActive()) {
            return;
        }
        try {
            table.setItems(FXCollections.observableArrayList(Session.people().search(searchField.getText())));
        } catch (DataAccessException e) {
            Dialogs.error(e.getMessage());
        }
    }

    void clear() {
        table.getItems().clear();
    }

    void focusSearch() {
        searchField.requestFocus();
    }

    @FXML
    private void onAdd() {
        openForm(null);
    }

    @FXML
    private void onEdit() {
        Person selected = selected();
        if (selected != null) {
            openForm(selected);
        }
    }

    private void openForm(Person person) {
        SceneNavigator.Dialog<PersonFormController> dialog = SceneNavigator.dialog("person-form.fxml",
                person == null ? "Новый человек" : "Изменить данные", table.getScene().getWindow());
        dialog.controller().init(person);
        dialog.showAndWait();
        if (dialog.controller().getSaved() != null) {
            onDataChanged.run();
        }
    }

    @FXML
    private void onDelete() {
        Person selected = selected();
        if (selected == null) {
            return;
        }
        try {
            int debts = Session.people().countDebts(selected.getId());
            if (debts > 0) {
                Dialogs.error("Сначала удалите или закройте долги этого человека (" + debts + " шт.).");
                return;
            }
            if (Dialogs.confirm("Удалить " + selected.getFullName() + "?",
                    "Это действие нельзя отменить.", "Удалить")) {
                Session.people().delete(selected.getId());
                onDataChanged.run();
            }
        } catch (DataAccessException e) {
            Dialogs.error(e.getMessage());
        }
    }

    private Person selected() {
        Person person = table.getSelectionModel().getSelectedItem();
        if (person == null) {
            Dialogs.info("Сначала выберите человека в таблице.");
        }
        return person;
    }
}
