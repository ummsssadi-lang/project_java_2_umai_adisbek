package kg.ecla.debttracker.db;

import java.security.GeneralSecurityException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import kg.ecla.debttracker.model.Person;
import kg.ecla.debttracker.security.Crypto;

/**
 * SQL for the person table. phone and note are encrypted here on the way in
 * and decrypted on the way out, so the rest of the app only sees plain text.
 */
public class PersonDao {
    private final Database db;
    private final Crypto crypto;

    public PersonDao(Database db, Crypto crypto) {
        this.db = db;
        this.crypto = crypto;
    }

    public List<Person> findAll() {
        return search("");
    }

    /**
     * People whose name contains the text (any case, Cyrillic too), with the number
     * of their open debts. LEFT JOIN keeps people who have no debts (count 0).
     */
    public List<Person> search(String text) {
        String sql = """
                SELECT p.id, p.full_name, p.phone_enc, p.note_enc,
                       COUNT(d.id) AS open_debts
                FROM person p
                LEFT JOIN debt d ON d.person_id = p.id AND d.status = 'OPEN'
                WHERE ulower(p.full_name) LIKE ? ESCAPE '\\'
                GROUP BY p.id
                ORDER BY ulower(p.full_name)
                """;
        List<Person> people = new ArrayList<>();
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, DaoUtil.likePattern(text));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    people.add(readPerson(rs));
                }
            }
            return people;
        } catch (SQLException | GeneralSecurityException e) {
            throw new DataAccessException("Не удалось загрузить список людей", e);
        }
    }

    public void insert(Person p) {
        String sql = "INSERT INTO person (full_name, phone_enc, note_enc, created_at) VALUES (?, ?, ?, ?)";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, p.getFullName());
            ps.setString(2, crypto.encryptNullable(p.getPhone()));
            ps.setString(3, crypto.encryptNullable(p.getNote()));
            ps.setString(4, DaoUtil.now());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    p.setId(keys.getInt(1));
                }
            }
        } catch (SQLException | GeneralSecurityException e) {
            throw new DataAccessException("Не удалось сохранить человека", e);
        }
    }

    public void update(Person p) {
        String sql = "UPDATE person SET full_name = ?, phone_enc = ?, note_enc = ? WHERE id = ?";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, p.getFullName());
            ps.setString(2, crypto.encryptNullable(p.getPhone()));
            ps.setString(3, crypto.encryptNullable(p.getNote()));
            ps.setInt(4, p.getId());
            ps.executeUpdate();
        } catch (SQLException | GeneralSecurityException e) {
            throw new DataAccessException("Не удалось изменить данные человека", e);
        }
    }

    /** All debts of the person, open or closed (used before deleting). */
    public int countDebts(int personId) {
        String sql = "SELECT COUNT(*) FROM debt WHERE person_id = ?";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, personId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Не удалось посчитать долги", e);
        }
    }

    /**
     * Deletes a person. The foreign key is ON DELETE RESTRICT, so SQLite itself
     * refuses to delete someone who still has debts.
     */
    public void delete(int personId) {
        String sql = "DELETE FROM person WHERE id = ?";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, personId);
            ps.executeUpdate();
        } catch (SQLException e) {
            if (DaoUtil.isForeignKeyError(e)) {
                throw new DataAccessException("Сначала удалите долги этого человека.", e);
            }
            throw new DataAccessException("Не удалось удалить человека", e);
        }
    }

    private Person readPerson(ResultSet rs) throws SQLException, GeneralSecurityException {
        Person p = new Person(rs.getInt("id"), rs.getString("full_name"),
                crypto.decryptNullable(rs.getString("phone_enc")),
                crypto.decryptNullable(rs.getString("note_enc")));
        p.setOpenDebtCount(rs.getInt("open_debts"));
        return p;
    }
}
