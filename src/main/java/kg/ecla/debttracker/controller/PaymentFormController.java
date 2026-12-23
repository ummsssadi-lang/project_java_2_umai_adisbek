package kg.ecla.debttracker.controller;

import java.time.LocalDate;
import javafx.fxml.FXML;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import kg.ecla.debttracker.db.DataAccessException;
import kg.ecla.debttracker.model.Debt;
import kg.ecla.debttracker.model.Payment;
import kg.ecla.debttracker.service.Session;
import kg.ecla.debttracker.util.Dates;
import kg.ecla.debttracker.util.Money;
import kg.ecla.debttracker.util.ValidationException;
import kg.ecla.debttracker.util.Validators;

/** Modal form for one payment: amount (not more than what is left) and date. */
public class PaymentFormController {
    @FXML private Label hintLabel;
    @FXML private TextField amountField;
    @FXML private DatePicker datePicker;
    @FXML private Label errorLabel;

    private Debt debt;
    private boolean saved;

    @FXML
    private void initialize() {
        Dates.setUp(datePicker);
        datePicker.setValue(LocalDate.now());
    }

    void init(Debt debt) {
        this.debt = debt;
        hintLabel.setText("Остаток: " + Money.withCurrency(debt.getRemainingTiyin()));
    }

    boolean isSaved() {
        return saved;
    }

    /** "Погасить полностью" puts the whole remaining amount into the field. */
    @FXML
    private void onPayAll() {
        amountField.setText(Money.toInput(debt.getRemainingTiyin()));
    }

    @FXML
    private void onSave() {
        try {
            long amount = Money.parse(amountField.getText());
            if (amount > debt.getRemainingTiyin()) {
                throw new ValidationException("Остаток по долгу — " + Money.withCurrency(debt.getRemainingTiyin()) + ".");
            }
            LocalDate date = Validators.requiredDate(Dates.read(datePicker, "Дата"), "Дата");
            Validators.notInFuture(date, "Дата", LocalDate.now());
            Validators.notBefore(date, debt.getIssuedOn(), "Дата погашения не может быть раньше даты выдачи долга ("
                    + Dates.format(debt.getIssuedOn()) + ").");
            Session.payments().add(new Payment(0, debt.getId(), amount, date));
            saved = true;
            close();
        } catch (ValidationException | DataAccessException e) {
            errorLabel.setText(e.getMessage());
        }
    }

    @FXML
    private void onCancel() {
        close();
    }

    private void close() {
        ((Stage) amountField.getScene().getWindow()).close();
    }
}
