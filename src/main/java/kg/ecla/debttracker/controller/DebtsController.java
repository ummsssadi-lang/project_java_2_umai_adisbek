package kg.ecla.debttracker.controller;

import java.time.LocalDate;
import java.util.List;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import kg.ecla.debttracker.SceneNavigator;
import kg.ecla.debttracker.db.DataAccessException;
import kg.ecla.debttracker.model.Debt;
import kg.ecla.debttracker.model.DebtStatus;
import kg.ecla.debttracker.model.Direction;
import kg.ecla.debttracker.service.Session;
import kg.ecla.debttracker.util.Dates;
import kg.ecla.debttracker.util.Dialogs;
import kg.ecla.debttracker.util.Money;

/** "Долги" tab: the debt table (debt JOIN person), search, filters and the debt buttons. */
public class DebtsController {
    private static final String ALL = "Все";
    private static final String OPEN = "Открытые";
    private static final String CLOSED = "Закрытые";
    private static final String OVERDUE = "Просроченные";

    @FXML private TextField searchField;
    @FXML private ComboBox<String> directionFilter;
    @FXML private ComboBox<String> statusFilter;
    @FXML private TableView<Debt> table;
    @FXML private TableColumn<Debt, String> colPerson;
    @FXML private TableColumn<Debt, String> colDirection;
    @FXML private TableColumn<Debt, String> colDescription;
    @FXML private TableColumn<Debt, String> colAmount;
    @FXML private TableColumn<Debt, String> colPaid;
    @FXML private TableColumn<Debt, String> colRemaining;
    @FXML private TableColumn<Debt, String> colIssued;
    @FXML private TableColumn<Debt, String> colDue;
    @FXML private TableColumn<Debt, String> colStatus;
    @FXML private Label totalsLabel;

    private final ObservableList<Debt> debts = FXCollections.observableArrayList();
    private final FilteredList<Debt> filtered = new FilteredList<>(debts);
    private Runnable onDataChanged = () -> { };

    @FXML
    private void initialize() {
        setUpColumns();
        setUpRows();
        directionFilter.setItems(FXCollections.observableArrayList(
                ALL, Direction.OWED_TO_ME.getLabel(), Direction.I_OWE.getLabel()));
        statusFilter.setItems(FXCollections.observableArrayList(ALL, OPEN, CLOSED, OVERDUE));
        directionFilter.setValue(ALL);
        statusFilter.setValue(ALL);
        table.setItems(filtered);
        // Search goes to the database (LIKE ?), the two filters work on the loaded list.
        searchField.textProperty().addListener((obs, old, now) -> refresh());
        directionFilter.valueProperty().addListener((obs, old, now) -> applyFilters());
        statusFilter.valueProperty().addListener((obs, old, now) -> applyFilters());
        table.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.DELETE) {
                onDelete();
            }
        });
    }

    void setOnDataChanged(Runnable callback) {
        this.onDataChanged = callback;
    }

    private void setUpColumns() {
        LocalDate today = LocalDate.now();
        colPerson.setCellValueFactory(c -> text(c.getValue().getPersonName()));
        colDirection.setCellValueFactory(c -> text(c.getValue().getDirection().getLabel()));
        colDescription.setCellValueFactory(c -> text(c.getValue().getDescription()));
        colAmount.setCellValueFactory(c -> text(Money.format(c.getValue().getAmountTiyin())));
        colPaid.setCellValueFactory(c -> text(Money.format(c.getValue().getPaidTiyin())));
        colRemaining.setCellValueFactory(c -> text(Money.format(c.getValue().getRemainingTiyin())));
        colIssued.setCellValueFactory(c -> text(Dates.format(c.getValue().getIssuedOn())));
        colDue.setCellValueFactory(c -> text(Dates.format(c.getValue().getDueOn())));
        colStatus.setCellValueFactory(c -> text(c.getValue().statusLabel(today)));
    }

    /** Overdue rows are highlighted, closed ones dimmed (app.css); double-click opens details. */
    private void setUpRows() {
        table.setRowFactory(t -> {
            TableRow<Debt> row = new TableRow<>() {
                @Override
                protected void updateItem(Debt debt, boolean empty) {
                    super.updateItem(debt, empty);
                    getStyleClass().removeAll("overdue", "closed");
                    if (!empty && debt != null) {
                        if (debt.isOverdueOn(LocalDate.now())) {
                            getStyleClass().add("overdue");
                        } else if (debt.getStatus() == DebtStatus.CLOSED) {
                            getStyleClass().add("closed");
                        }
                    }
                }
            };
            row.setOnMouseClicked(e -> {
                if (e.getClickCount() == 2 && !row.isEmpty()) {
                    onDetails();
                }
            });
            return row;
        });
    }

    private static SimpleStringProperty text(String value) {
        return new SimpleStringProperty(value == null ? "" : value);
    }

    // ------------------------------------------------------------ loading

    /** Reloads from the database with the current search text. */
    void refresh() {
        if (!Session.isActive()) {
            return;
        }
        try {
            debts.setAll(Session.debts().search(searchField.getText()));
            applyFilters();
        } catch (DataAccessException e) {
            Dialogs.error(e.getMessage());
        }
    }

    private void applyFilters() {
        LocalDate today = LocalDate.now();
        String direction = directionFilter.getValue();
        String status = statusFilter.getValue();
        filtered.setPredicate(d -> matchesDirection(d, direction) && matchesStatus(d, status, today));
        updateTotals();
    }

    private static boolean matchesDirection(Debt d, String filter) {
        return ALL.equals(filter) || d.getDirection().getLabel().equals(filter);
    }

    private static boolean matchesStatus(Debt d, String filter, LocalDate today) {
        return switch (filter) {
            case OPEN -> d.getStatus() == DebtStatus.OPEN;
            case CLOSED -> d.getStatus() == DebtStatus.CLOSED;
            case OVERDUE -> d.isOverdueOn(today);
            default -> true;
        };
    }

    /** "Показано N долгов · Мне должны X · Я должна Y" for the rows that are visible. */
    private void updateTotals() {
        long owedToMe = remainingOf(filtered, Direction.OWED_TO_ME);
        long iOwe = remainingOf(filtered, Direction.I_OWE);
        totalsLabel.setText("Показано долгов: " + filtered.size()
                + "   ·   Мне должны: " + Money.withCurrency(owedToMe)
                + "   ·   Я должна: " + Money.withCurrency(iOwe));
    }

    private static long remainingOf(List<Debt> list, Direction direction) {
        return list.stream().filter(d -> d.getDirection() == direction)
                .mapToLong(Debt::getRemainingTiyin).sum();
    }

    void clear() {
        debts.clear();
    }

    void focusSearch() {
        searchField.requestFocus();
    }

    // ------------------------------------------------------------ buttons

    @FXML
    void onNewDebt() {
        openForm(null);
    }

    @FXML
    private void onEdit() {
        Debt selected = selected();
        if (selected != null) {
            openForm(selected);
        }
    }

    private void openForm(Debt debt) {
        SceneNavigator.Dialog<DebtFormController> dialog = SceneNavigator.dialog("debt-form.fxml",
                debt == null ? "Новый долг" : "Изменить долг", table.getScene().getWindow());
        dialog.controller().init(debt);
        dialog.showAndWait();
        if (dialog.controller().isSaved()) {
            onDataChanged.run();
        }
    }

    @FXML
    private void onDelete() {
        Debt selected = selected();
        if (selected == null) {
            return;
        }
        try {
            int payments = Session.payments().countForDebt(selected.getId());
            String question = "Удалить долг «" + selected.getDescription() + "» ("
                    + selected.getPersonName() + ")?";
            String details = payments == 0 ? "Это действие нельзя отменить."
                    : "Вместе с ним удалятся погашения: " + payments + ". Это действие нельзя отменить.";
            if (Dialogs.confirm(question, details, "Удалить")) {
                Session.debts().delete(selected.getId());
                onDataChanged.run();
            }
        } catch (DataAccessException e) {
            Dialogs.error(e.getMessage());
        }
    }

    @FXML
    private void onDetails() {
        Debt selected = selected();
        if (selected == null) {
            return;
        }
        SceneNavigator.Dialog<DebtDetailsController> dialog = SceneNavigator.dialog("debt-details.fxml",
                "Погашения: " + selected.getPersonName(), table.getScene().getWindow());
        dialog.controller().init(selected);
        dialog.showAndWait();
        if (dialog.controller().isChanged()) {
            onDataChanged.run();
        }
    }

    /** The selected row, or null after asking the user to pick one. */
    private Debt selected() {
        Debt debt = table.getSelectionModel().getSelectedItem();
        if (debt == null) {
            Dialogs.info("Сначала выберите долг в таблице.");
        }
        return debt;
    }
}
