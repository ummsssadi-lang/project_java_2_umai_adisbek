package kg.ecla.debttracker.model;

/**
 * The single account of the app.
 * passwordHash is "salt:hash" from PBKDF2; keySalt is the separate salt
 * used to derive the AES key. Neither is the password itself.
 */
public class User {
    private int id;
    private String username;
    private String passwordHash;
    private String keySalt;

    public User(int id, String username, String passwordHash, String keySalt) {
        this.id = id;
        this.username = username;
        this.passwordHash = passwordHash;
        this.keySalt = keySalt;
    }

    public int getId() { return id; }
    public String getUsername() { return username; }
    public String getPasswordHash() { return passwordHash; }
    public String getKeySalt() { return keySalt; }
}
