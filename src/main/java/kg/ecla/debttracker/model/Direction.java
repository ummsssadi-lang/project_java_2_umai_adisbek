package kg.ecla.debttracker.model;

/** Which way the money went. Stored in the database as the enum name. */
public enum Direction {
    OWED_TO_ME("Мне должны"),
    I_OWE("Я должна");

    private final String label;

    Direction(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    @Override
    public String toString() {
        return label;
    }
}
