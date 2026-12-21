package kg.ecla.debttracker.controller;

import java.util.List;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.stage.Stage;
import kg.ecla.debttracker.SceneNavigator;
import kg.ecla.debttracker.db.DataAccessException;
import kg.ecla.debttracker.model.Debt;
import kg.ecla.debttracker.model.DebtStatus;
import kg.ecla.debttracker.model.Payment;
import kg.ecla.debttracker.service.Session;
import kg.ecla.debttracker.util.Dates;
import kg.ecla.debttracker.util.Dialogs;
import kg.ecla.debttracker.util.Money;

/** "Детали долга": the debt summary and its payments, with add and delete. */
public class DebtDetailsController {
    @FXML private Label titleLabel;
    @FXML private Label infoLabel;
    @FXML private Label paidLabel;
    @FXML private ProgressBar paidBar;
    @FXML private TableView<Payment> table;
    @FXML private TableColumn<Payment, String> colDate;
    @FXML private TableColumn<Payment, String> colAmount;
    @FXML private Button addButton;

    private Debt debt;
    private boolean changed;

    @FXML
    private void initialize() {
        colDate.setCellValueFactory(c -> new SimpleStringProperty(Dates.format(c.getValue().getPaidOn())));
        colAmount.setCellValueFactory(c -> new SimpleStringProperty(Money.format(c.getValue().getAmountTiyin())));
    }

    void init(Debt debt) {
        this.debt = debt;
        titleLabel.setText(debt.getPersonName() + " — " + debt.getDescription());
        String due = debt.getDueOn() == null ? "без срока" : "срок " + Dates.format(debt.getDueOn());
        infoLabel.setText(debt.getDirection().getLabel() + " · выдан " + Dates.format(debt.getIssuedOn())
                + " · " + due + (debt.getNote() == null ? "" : "\nЗаметка: " + debt.getNote()));
        reload();
    }

    /** True if a payment was added or deleted, so the main table must refresh. */
    boolean isChanged() {
        return changed;
    }

    /** Reads the payments again and recalculates paid / left. */
    private void reload() {
        List<Payment> payments = Session.payments().findByDebt(debt.getId());
        long paid = payments.stream().mapToLong(Payment::getAmountTiyin).sum();
        debt.setPaidTiyin(paid);
        debt.setStatus(paid >= debt.getAmountTiyin() ? DebtStatus.CLOSED : DebtStatus.OPEN);
        table.setItems(FXCollections.observableArrayList(payments));
        paidLabel.setText("Погашено " + Money.format(paid) + " из " + Money.withCurrency(debt.getAmountTiyin())
                + " · остаток " + Money.withCurrency(debt.getRemainingTiyin()));
        paidBar.setProgress((double) paid / debt.getAmountTiyin());   // only for the bar, not for money
        addButton.setDisable(debt.getRemainingTiyin() == 0);
    }

    @FXML
    private void onAddPayment() {
        SceneNavigator.Dialog<PaymentFormController> dialog = SceneNavigator.dialog("payment-form.fxml",
                "Новое погашение", table.getScene().getWindow());
        dialog.controller().init(debt);
        dialog.showAndWait();
        if (dialog.controller().isSaved()) {
            changed = true;
            reload();
        }
    }

    @FXML
    private void onDeletePayment() {
        Payment selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Dialogs.info("Сначала выберите погашение в таблице.");
            return;
        }
        String question = "Удалить погашение " + Money.withCurrency(selected.getAmountTiyin())
                + " от " + Dates.format(selected.getPaidOn()) + "?";
        if (!Dialogs.confirm(question, "Остаток по долгу снова увеличится.", "Удалить")) {
            return;
        }
        try {
            Session.payments().delete(selected);
            changed = true;
            reload();
        } catch (DataAccessException e) {
            Dialogs.error(e.getMessage());
        }
    }

    @FXML
    private void onClose() {
        ((Stage) table.getScene().getWindow()).close();
    }
}
