package kg.ecla.debttracker.controller;

import java.time.LocalDate;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import kg.ecla.debttracker.SceneNavigator;
import kg.ecla.debttracker.db.DataAccessException;
import kg.ecla.debttracker.model.Debt;
import kg.ecla.debttracker.model.Direction;
import kg.ecla.debttracker.model.Person;
import kg.ecla.debttracker.service.Session;
import kg.ecla.debttracker.util.Dates;
import kg.ecla.debttracker.util.Money;
import kg.ecla.debttracker.util.ValidationException;
import kg.ecla.debttracker.util.Validators;

/** Modal form to create or edit a debt. */
public class DebtFormController {
    @FXML private ComboBox<Person> personBox;
    @FXML private RadioButton owedToMeRadio;
    @FXML private RadioButton iOweRadio;
    @FXML private TextField amountField;
    @FXML private TextField descriptionField;
    @FXML private DatePicker issuedPicker;
    @FXML private DatePicker duePicker;
    @FXML private TextArea noteArea;
    @FXML private Label errorLabel;

    private Debt debt;          // null while creating
    private boolean saved;

    @FXML
    private void initialize() {
        Dates.setUp(issuedPicker);
        Dates.setUp(duePicker);
        issuedPicker.setValue(LocalDate.now());
    }

    /** debt = null for a new debt. */
    void init(Debt debt) {
        this.debt = debt;
        personBox.setItems(FXCollections.observableArrayList(Session.people().findAll()));
        if (debt == null) {
            return;
        }
        personBox.getItems().stream().filter(p -> p.getId() == debt.getPersonId())
                .findFirst().ifPresent(personBox::setValue);
        (debt.getDirection() == Direction.I_OWE ? iOweRadio : owedToMeRadio).setSelected(true);
        amountField.setText(Money.toInput(debt.getAmountTiyin()));
        descriptionField.setText(debt.getDescription());
        issuedPicker.setValue(debt.getIssuedOn());
        duePicker.setValue(debt.getDueOn());
        noteArea.setText(debt.getNote());
    }

    boolean isSaved() {
        return saved;
    }

    /** "+" next to the person list: add a person without leaving the form. */
    @FXML
    private void onNewPerson() {
        SceneNavigator.Dialog<PersonFormController> dialog = SceneNavigator.dialog("person-form.fxml",
                "Новый человек", personBox.getScene().getWindow());
        dialog.controller().init(null);
        dialog.showAndWait();
        Person added = dialog.controller().getSaved();
        if (added != null) {
            personBox.getItems().add(added);
            personBox.setValue(added);
        }
    }

    @FXML
    private void onSave() {
        try {
            Debt d = readForm();
            if (debt == null) {
                Session.debts().insert(d);
            } else {
                Session.debts().update(d);
            }
            saved = true;
            close();
        } catch (ValidationException | DataAccessException e) {
            errorLabel.setText(e.getMessage());
        }
    }

    /** Checks every field and builds the Debt; throws with the first problem found. */
    private Debt readForm() throws ValidationException {
        Person person = personBox.getValue();
        if (person == null) {
            throw new ValidationException("Выберите человека (или добавьте нового кнопкой «+»).");
        }
        long amount = Money.parse(amountField.getText());
        if (debt != null && amount < debt.getPaidTiyin()) {
            throw new ValidationException("Сумма не может быть меньше уже погашенной ("
                    + Money.withCurrency(debt.getPaidTiyin()) + ").");
        }
        LocalDate issued = Validators.requiredDate(Dates.read(issuedPicker, "Дата выдачи"), "Дата выдачи");
        Validators.notInFuture(issued, "Дата выдачи", LocalDate.now());
        LocalDate due = Dates.read(duePicker, "Срок возврата");
        Validators.notBefore(due, issued, "Срок возврата не может быть раньше даты выдачи.");

        Debt d = new Debt();        // a copy, so a cancelled edit does not change the table row
        d.setId(debt == null ? 0 : debt.getId());
        d.setPersonId(person.getId());
        d.setDirection(iOweRadio.isSelected() ? Direction.I_OWE : Direction.OWED_TO_ME);
        d.setAmountTiyin(amount);
        d.setDescription(Validators.required(descriptionField.getText(), "Описание", 200));
        d.setIssuedOn(issued);
        d.setDueOn(due);
        d.setNote(Validators.optional(noteArea.getText(), "Заметка", 500));
        return d;
    }

    @FXML
    private void onCancel() {
        close();
    }

    private void close() {
        ((Stage) amountField.getScene().getWindow()).close();
    }
}
