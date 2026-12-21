package kg.ecla.debttracker.controller;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import kg.ecla.debttracker.db.DataAccessException;
import kg.ecla.debttracker.model.Debt;
import kg.ecla.debttracker.model.DebtStatus;
import kg.ecla.debttracker.service.ReportService;
import kg.ecla.debttracker.service.ReportService.Balance;
import kg.ecla.debttracker.service.ReportService.DebtorRow;
import kg.ecla.debttracker.service.Session;
import kg.ecla.debttracker.util.Dates;
import kg.ecla.debttracker.util.Dialogs;
import kg.ecla.debttracker.util.Money;

/** "Отчёты" tab: balance cards, counters, top 5 debtors and the overdue list. */
public class ReportsController {
    @FXML private Label owedToMeLabel;
    @FXML private Label iOweLabel;
    @FXML private Label netLabel;
    @FXML private Label totalCountLabel;
    @FXML private Label openCountLabel;
    @FXML private Label closedCountLabel;
    @FXML private Label overdueCountLabel;

    @FXML private TableView<DebtorRow> topTable;
    @FXML private TableColumn<DebtorRow, String> colTopName;
    @FXML private TableColumn<DebtorRow, Number> colTopCount;
    @FXML private TableColumn<DebtorRow, String> colTopRemaining;

    @FXML private TableView<Debt> overdueTable;
    @FXML private TableColumn<Debt, String> colOverduePerson;
    @FXML private TableColumn<Debt, String> colOverdueDescription;
    @FXML private TableColumn<Debt, String> colOverdueDue;
    @FXML private TableColumn<Debt, Number> colOverdueDays;
    @FXML private TableColumn<Debt, String> colOverdueRemaining;

    private final ReportService reports = new ReportService();

    @FXML
    private void initialize() {
        colTopName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().name()));
        colTopCount.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().openDebts()));
        colTopRemaining.setCellValueFactory(c -> new SimpleStringProperty(Money.format(c.getValue().remaining())));

        colOverduePerson.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getPersonName()));
        colOverdueDescription.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDescription()));
        colOverdueDue.setCellValueFactory(c -> new SimpleStringProperty(Dates.format(c.getValue().getDueOn())));
        colOverdueDays.setCellValueFactory(c ->
                new ReadOnlyObjectWrapper<>(c.getValue().daysOverdue(LocalDate.now())));
        colOverdueRemaining.setCellValueFactory(c ->
                new SimpleStringProperty(Money.format(c.getValue().getRemainingTiyin())));
    }

    @FXML
    void refresh() {
        if (!Session.isActive()) {
            return;
        }
        try {
            LocalDate today = LocalDate.now();
            List<Debt> debts = Session.debts().findAll();
            showBalance(reports.balance(debts));
            showCounts(Session.debts().countByStatus(), Session.debts().countOverdue(today));
            topTable.setItems(FXCollections.observableArrayList(reports.topDebtors(debts, 5)));
            overdueTable.setItems(FXCollections.observableArrayList(reports.overdue(debts, today)));
        } catch (DataAccessException e) {
            Dialogs.error(e.getMessage());
        }
    }

    private void showBalance(Balance balance) {
        owedToMeLabel.setText(Money.withCurrency(balance.owedToMe()));
        iOweLabel.setText(Money.withCurrency(balance.iOwe()));
        netLabel.setText((balance.net() > 0 ? "+" : "") + Money.withCurrency(balance.net()));
        netLabel.getStyleClass().removeAll("positive", "negative");
        netLabel.getStyleClass().add(balance.net() < 0 ? "negative" : "positive");
    }

    private void showCounts(Map<DebtStatus, Integer> byStatus, int overdue) {
        int open = byStatus.get(DebtStatus.OPEN);
        int closed = byStatus.get(DebtStatus.CLOSED);
        totalCountLabel.setText(String.valueOf(open + closed));
        openCountLabel.setText(String.valueOf(open));
        closedCountLabel.setText(String.valueOf(closed));
        overdueCountLabel.setText(String.valueOf(overdue));
    }

    void clear() {
        topTable.getItems().clear();
        overdueTable.getItems().clear();
        for (Label l : List.of(owedToMeLabel, iOweLabel, netLabel, totalCountLabel,
                openCountLabel, closedCountLabel, overdueCountLabel)) {
            l.setText("");
        }
    }
}
