package kg.ecla.debttracker.db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;
import kg.ecla.debttracker.model.User;

/** SQL for the user table. Nothing here is encrypted: it holds only a hash and salts. */
public class UserDao {
    private final Database db;

    public UserDao(Database db) {
        this.db = db;
    }

    /** 0 on first run, before the account is created. */
    public int count() {
        String sql = "SELECT COUNT(*) FROM user";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            throw new DataAccessException("Не удалось прочитать таблицу пользователей", e);
        }
    }

    public Optional<User> findByUsername(String username) {
        String sql = "SELECT id, username, password_hash, key_salt FROM user WHERE username = ?";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                return Optional.of(new User(rs.getInt("id"), rs.getString("username"),
                        rs.getString("password_hash"), rs.getString("key_salt")));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Не удалось прочитать таблицу пользователей", e);
        }
    }

    public void insert(String username, String passwordHash, String keySalt) {
        String sql = "INSERT INTO user (username, password_hash, key_salt, created_at) VALUES (?, ?, ?, ?)";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setString(2, passwordHash);
            ps.setString(3, keySalt);
            ps.setString(4, DaoUtil.now());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Не удалось создать аккаунт", e);
        }
    }
}
