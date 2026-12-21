package kg.ecla.debttracker.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import kg.ecla.debttracker.db.DataAccessException;
import kg.ecla.debttracker.model.Person;
import kg.ecla.debttracker.service.Session;
import kg.ecla.debttracker.util.ValidationException;
import kg.ecla.debttracker.util.Validators;

/** Modal form to add or edit a person. */
public class PersonFormController {
    @FXML private TextField nameField;
    @FXML private TextField phoneField;
    @FXML private TextArea noteArea;
    @FXML private Label errorLabel;

    private Person person;      // null while adding
    private Person saved;       // set after a successful save

    /** person = null for a new person. */
    void init(Person person) {
        this.person = person;
        if (person != null) {
            nameField.setText(person.getFullName());
            phoneField.setText(person.getPhone());
            noteArea.setText(person.getNote());
        }
    }

    /** The saved person, or null if the form was cancelled. */
    Person getSaved() {
        return saved;
    }

    @FXML
    private void onSave() {
        try {
            Person p = new Person();    // a copy, so a cancelled edit does not change the table row
            p.setId(person == null ? 0 : person.getId());
            p.setFullName(Validators.required(nameField.getText(), "Имя", 100));
            p.setPhone(Validators.phone(phoneField.getText()));
            p.setNote(Validators.optional(noteArea.getText(), "Заметка", 500));
            if (person == null) {
                Session.people().insert(p);
            } else {
                Session.people().update(p);
            }
            saved = p;
            close();
        } catch (ValidationException | DataAccessException e) {
            errorLabel.setText(e.getMessage());     // the form stays open, nothing is lost
        }
    }

    @FXML
    private void onCancel() {
        close();
    }

    private void close() {
        ((Stage) nameField.getScene().getWindow()).close();
    }
}
