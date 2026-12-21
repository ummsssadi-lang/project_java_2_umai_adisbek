package kg.ecla.debttracker.db;

import java.security.GeneralSecurityException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import kg.ecla.debttracker.model.Debt;
import kg.ecla.debttracker.model.DebtStatus;
import kg.ecla.debttracker.model.Direction;
import kg.ecla.debttracker.security.Crypto;

/**
 * SQL for the debt table, the main entity. The amount and the note are encrypted,
 * so totals cannot be calculated with SUM() in SQL: ReportService adds them up in Java.
 */
public class DebtDao {
    private final Database db;
    private final Crypto crypto;
    private final PaymentDao paymentDao;

    public DebtDao(Database db, Crypto crypto, PaymentDao paymentDao) {
        this.db = db;
        this.crypto = crypto;
        this.paymentDao = paymentDao;
    }

    public List<Debt> findAll() {
        return search("");
    }

    /**
     * Debts joined with the person's name, filtered by name or description
     * (any case, Cyrillic too). Each debt also gets the total paid back so far.
     */
    public List<Debt> search(String text) {
        String sql = """
                SELECT d.id, d.person_id, p.full_name, d.direction, d.amount_enc, d.description,
                       d.note_enc, d.issued_on, d.due_on, d.status
                FROM debt d
                JOIN person p ON p.id = d.person_id
                WHERE ulower(p.full_name) LIKE ? ESCAPE '\\'
                   OR ulower(d.description) LIKE ? ESCAPE '\\'
                ORDER BY d.issued_on DESC, d.id DESC
                """;
        String pattern = DaoUtil.likePattern(text);
        List<Debt> debts = new ArrayList<>();
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, pattern);
            ps.setString(2, pattern);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    debts.add(readDebt(rs));
                }
            }
            Map<Integer, Long> paid = paymentDao.paidPerDebt(conn);
            debts.forEach(d -> d.setPaidTiyin(paid.getOrDefault(d.getId(), 0L)));
            return debts;
        } catch (SQLException | GeneralSecurityException e) {
            throw new DataAccessException("Не удалось загрузить долги", e);
        }
    }

    public void insert(Debt d) {
        String sql = """
                INSERT INTO debt (person_id, direction, amount_enc, description, note_enc,
                                  issued_on, due_on, status, created_at, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, 'OPEN', ?, ?)
                """;
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            fillCommonParams(ps, d);
            ps.setString(8, DaoUtil.now());
            ps.setString(9, DaoUtil.now());
            ps.executeUpdate();
        } catch (SQLException | GeneralSecurityException e) {
            throw new DataAccessException("Не удалось сохранить долг", e);
        }
    }

    /**
     * Saves the edited fields. The new amount may not be less than what was already
     * paid; the status is recalculated in the same transaction.
     */
    public void update(Debt d) {
        String sql = """
                UPDATE debt SET person_id = ?, direction = ?, amount_enc = ?, description = ?,
                                note_enc = ?, issued_on = ?, due_on = ?, updated_at = ?
                WHERE id = ?
                """;
        try (Connection conn = db.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                long paid = paymentDao.paidForDebt(conn, d.getId());
                if (d.getAmountTiyin() < paid) {
                    throw new DataAccessException("Сумма не может быть меньше уже погашенной.");
                }
                fillCommonParams(ps, d);
                ps.setString(8, DaoUtil.now());
                ps.setInt(9, d.getId());
                ps.executeUpdate();
                paymentDao.refreshStatus(conn, d.getId());
                conn.commit();
            } catch (SQLException | GeneralSecurityException | RuntimeException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException | GeneralSecurityException e) {
            throw new DataAccessException("Не удалось изменить долг", e);
        }
    }

    /** Deletes the debt; its payments are deleted by SQLite too (ON DELETE CASCADE). */
    public void delete(int debtId) {
        String sql = "DELETE FROM debt WHERE id = ?";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, debtId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Не удалось удалить долг", e);
        }
    }

    /** How many debts are OPEN and CLOSED (COUNT + GROUP BY on the plain status column). */
    public Map<DebtStatus, Integer> countByStatus() {
        String sql = "SELECT status, COUNT(*) AS n FROM debt GROUP BY status";
        Map<DebtStatus, Integer> counts = new EnumMap<>(DebtStatus.class);
        for (DebtStatus s : DebtStatus.values()) {
            counts.put(s, 0);
        }
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                counts.put(DebtStatus.valueOf(rs.getString("status")), rs.getInt("n"));
            }
            return counts;
        } catch (SQLException e) {
            throw new DataAccessException("Не удалось посчитать долги", e);
        }
    }

    /** Open debts whose due date is before today. Dates are YYYY-MM-DD, so text comparison works. */
    public int countOverdue(LocalDate today) {
        String sql = "SELECT COUNT(*) FROM debt WHERE status = 'OPEN' AND due_on IS NOT NULL AND due_on < ?";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, DaoUtil.toText(today));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Не удалось посчитать просроченные долги", e);
        }
    }

    /** Parameters 1-7, the same for insert and update. */
    private void fillCommonParams(PreparedStatement ps, Debt d) throws SQLException, GeneralSecurityException {
        ps.setInt(1, d.getPersonId());
        ps.setString(2, d.getDirection().name());
        ps.setString(3, crypto.encrypt(Long.toString(d.getAmountTiyin())));
        ps.setString(4, d.getDescription());
        ps.setString(5, crypto.encryptNullable(d.getNote()));
        ps.setString(6, DaoUtil.toText(d.getIssuedOn()));
        ps.setString(7, DaoUtil.toText(d.getDueOn()));
    }

    private Debt readDebt(ResultSet rs) throws SQLException, GeneralSecurityException {
        Debt d = new Debt();
        d.setId(rs.getInt("id"));
        d.setPersonId(rs.getInt("person_id"));
        d.setPersonName(rs.getString("full_name"));
        d.setDirection(Direction.valueOf(rs.getString("direction")));
        d.setAmountTiyin(Long.parseLong(crypto.decrypt(rs.getString("amount_enc"))));
        d.setDescription(rs.getString("description"));
        d.setNote(crypto.decryptNullable(rs.getString("note_enc")));
        d.setIssuedOn(DaoUtil.toDate(rs.getString("issued_on")));
        d.setDueOn(DaoUtil.toDate(rs.getString("due_on")));
        d.setStatus(DebtStatus.valueOf(rs.getString("status")));
        return d;
    }
}
