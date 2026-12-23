package kg.ecla.debttracker.service;

import java.security.GeneralSecurityException;
import java.util.Base64;
import java.util.Optional;
import kg.ecla.debttracker.db.Database;
import kg.ecla.debttracker.db.UserDao;
import kg.ecla.debttracker.model.User;
import kg.ecla.debttracker.security.Crypto;
import kg.ecla.debttracker.security.LoginAttemptLimiter;
import kg.ecla.debttracker.security.PasswordUtil;

/**
 * Account creation and login. Controllers call this class; it shows
 * nothing on screen and never logs or prints a password.
 */
public class AuthService {
    /** Result of a login attempt. Wrong user and wrong password are the same result. */
    public enum LoginResult { SUCCESS, INVALID, LOCKED }

    /** Used when the username does not exist, so the answer takes as long as a real check. */
    private static final String DUMMY_HASH;

    static {
        try {
            DUMMY_HASH = PasswordUtil.hash("dummy-password".toCharArray());
        } catch (GeneralSecurityException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private final Database db;
    private final UserDao userDao;
    private final LoginAttemptLimiter limiter;

    public AuthService(Database db, LoginAttemptLimiter limiter) {
        this.db = db;
        this.userDao = new UserDao(db);
        this.limiter = limiter;
    }

    public boolean isFirstRun() {
        return userDao.count() == 0;
    }

    public LoginAttemptLimiter limiter() {
        return limiter;
    }

    /**
     * First-run setup: stores the PBKDF2 hash and a second, separate random salt
     * for the AES key. The key salt is not the hash salt, so the hash cannot give the key.
     */
    public void createAccount(String username, char[] password) throws GeneralSecurityException {
        String hash = PasswordUtil.hash(password);
        String keySalt = Base64.getEncoder().encodeToString(PasswordUtil.newSalt());
        userDao.insert(username, hash, keySalt);
    }

    /**
     * Checks the password. On success the AES key is derived (in memory only)
     * and the Session starts. The caller wipes the password array afterwards.
     */
    public LoginResult login(String username, char[] password) throws GeneralSecurityException {
        if (limiter.isLocked()) {
            return LoginResult.LOCKED;
        }
        Optional<User> found = userDao.findByUsername(username);
        String storedHash = found.map(User::getPasswordHash).orElse(DUMMY_HASH);
        boolean passwordOk = PasswordUtil.verify(password, storedHash);
        if (found.isEmpty() || !passwordOk) {
            limiter.fail();
            return limiter.isLocked() ? LoginResult.LOCKED : LoginResult.INVALID;
        }
        limiter.reset();
        User user = found.get();
        Crypto crypto = new Crypto(password, Base64.getDecoder().decode(user.getKeySalt()));
        Session.start(db, user, crypto);
        return LoginResult.SUCCESS;
    }

    /** Logout: the key is wiped and the session forgotten. */
    public void logout() {
        Session.clear();
    }
}
