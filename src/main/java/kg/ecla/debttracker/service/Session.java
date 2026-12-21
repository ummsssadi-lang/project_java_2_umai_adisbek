package kg.ecla.debttracker.service;

import kg.ecla.debttracker.db.Database;
import kg.ecla.debttracker.db.DebtDao;
import kg.ecla.debttracker.db.PaymentDao;
import kg.ecla.debttracker.db.PersonDao;
import kg.ecla.debttracker.model.User;
import kg.ecla.debttracker.security.Crypto;

/**
 * Everything that exists only while someone is logged in: the user,
 * the Crypto object that holds the AES key, and the DAOs that use it.
 *
 * There is at most one session. Logout and restore call clear(),
 * which wipes the key and drops every reference to decrypted data.
 */
public final class Session {
    private static User user;
    private static Crypto crypto;
    private static PersonDao personDao;
    private static DebtDao debtDao;
    private static PaymentDao paymentDao;

    private Session() { }

    /** Called by AuthService after the password was checked. */
    static void start(Database db, User loggedIn, Crypto key) {
        user = loggedIn;
        crypto = key;
        paymentDao = new PaymentDao(db, key);
        personDao = new PersonDao(db, key);
        debtDao = new DebtDao(db, key, paymentDao);
    }

    public static boolean isActive() {
        return crypto != null;
    }

    public static User user() {
        requireActive();
        return user;
    }

    public static PersonDao people() {
        requireActive();
        return personDao;
    }

    public static DebtDao debts() {
        requireActive();
        return debtDao;
    }

    public static PaymentDao payments() {
        requireActive();
        return paymentDao;
    }

    /** Overwrites the key bytes and forgets the user and the DAOs. */
    public static void clear() {
        if (crypto != null) {
            crypto.destroy();
        }
        crypto = null;
        user = null;
        personDao = null;
        debtDao = null;
        paymentDao = null;
    }

    private static void requireActive() {
        if (crypto == null) {
            throw new IllegalStateException("Not logged in");
        }
    }
}
