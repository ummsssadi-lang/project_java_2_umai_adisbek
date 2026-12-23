package kg.ecla.debttracker.db;

import java.util.List;

/**
 * The database design: the user table plus person -> debt -> payment,
 * linked by two foreign keys. Columns ending in _enc hold AES-GCM ciphertext
 * as Base64 text. Dates are TEXT in YYYY-MM-DD form.
 */
final class Schema {
    private Schema() { }

    static final List<String> TABLES = List.of("user", "person", "debt", "payment");

    static final List<String> DDL = List.of(
        """
        CREATE TABLE IF NOT EXISTS user (
            id            INTEGER PRIMARY KEY AUTOINCREMENT,
            username      TEXT NOT NULL UNIQUE,
            password_hash TEXT NOT NULL,              -- PBKDF2 "salt:hash" (Base64)
            key_salt      TEXT NOT NULL,              -- second salt, for the AES key
            created_at    TEXT NOT NULL
        )""",
        """
        CREATE TABLE IF NOT EXISTS person (
            id         INTEGER PRIMARY KEY AUTOINCREMENT,
            full_name  TEXT NOT NULL,
            phone_enc  TEXT,                          -- encrypted
            note_enc   TEXT,                          -- encrypted
            created_at TEXT NOT NULL
        )""",
        """
        CREATE TABLE IF NOT EXISTS debt (
            id          INTEGER PRIMARY KEY AUTOINCREMENT,
            person_id   INTEGER NOT NULL REFERENCES person(id) ON DELETE RESTRICT,
            direction   TEXT NOT NULL CHECK (direction IN ('OWED_TO_ME', 'I_OWE')),
            amount_enc  TEXT NOT NULL,                -- encrypted, amount in tyiyn
            description TEXT NOT NULL,
            note_enc    TEXT,                         -- encrypted
            issued_on   TEXT NOT NULL,
            due_on      TEXT,
            status      TEXT NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'CLOSED')),
            created_at  TEXT NOT NULL,
            updated_at  TEXT NOT NULL
        )""",
        """
        CREATE TABLE IF NOT EXISTS payment (
            id         INTEGER PRIMARY KEY AUTOINCREMENT,
            debt_id    INTEGER NOT NULL REFERENCES debt(id) ON DELETE CASCADE,
            amount_enc TEXT NOT NULL,                 -- encrypted, amount in tyiyn
            paid_on    TEXT NOT NULL,
            created_at TEXT NOT NULL
        )""",
        "CREATE INDEX IF NOT EXISTS idx_debt_person ON debt(person_id)",
        "CREATE INDEX IF NOT EXISTS idx_debt_status_due ON debt(status, due_on)",
        "CREATE INDEX IF NOT EXISTS idx_payment_debt ON payment(debt_id)",
        "CREATE INDEX IF NOT EXISTS idx_person_name ON person(full_name)"
    );
}
