package kg.ecla.debttracker.model;

/**
 * Stored status of a debt. CLOSED means fully paid back.
 * "Overdue" is not stored: it is an OPEN debt whose due date has passed.
 */
public enum DebtStatus {
    OPEN("Открыт"),
    CLOSED("Закрыт");

    private final String label;

    DebtStatus(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}
