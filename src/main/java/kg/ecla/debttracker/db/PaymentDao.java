package kg.ecla.debttracker.db;

import java.security.GeneralSecurityException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import kg.ecla.debttracker.model.Payment;
import kg.ecla.debttracker.security.Crypto;

/**
 * SQL for the payment table. Adding or deleting a payment also updates the
 * debt's status (CLOSED when nothing is left), in one transaction.
 */
public class PaymentDao {
    private final Database db;
    private final Crypto crypto;

    public PaymentDao(Database db, Crypto crypto) {
        this.db = db;
        this.crypto = crypto;
    }

    public List<Payment> findByDebt(int debtId) {
        String sql = "SELECT id, debt_id, amount_enc, paid_on FROM payment WHERE debt_id = ? ORDER BY paid_on, id";
        List<Payment> payments = new ArrayList<>();
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, debtId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    payments.add(new Payment(rs.getInt("id"), rs.getInt("debt_id"),
                            decryptAmount(rs.getString("amount_enc")),
                            DaoUtil.toDate(rs.getString("paid_on"))));
                }
            }
            return payments;
        } catch (SQLException | GeneralSecurityException e) {
            throw new DataAccessException("Не удалось загрузить погашения", e);
        }
    }

    /**
     * Adds a payment. In one transaction: check it is not more than what is left,
     * insert it, and close the debt if it is now fully paid.
     */
    public void add(Payment p) {
        String sql = "INSERT INTO payment (debt_id, amount_enc, paid_on, created_at) VALUES (?, ?, ?, ?)";
        try (Connection conn = db.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                long left = debtAmount(conn, p.getDebtId()) - paidForDebt(conn, p.getDebtId());
                if (p.getAmountTiyin() > left) {
                    throw new DataAccessException("Погашение больше остатка по долгу.");
                }
                ps.setInt(1, p.getDebtId());
                ps.setString(2, crypto.encrypt(Long.toString(p.getAmountTiyin())));
                ps.setString(3, DaoUtil.toText(p.getPaidOn()));
                ps.setString(4, DaoUtil.now());
                ps.executeUpdate();
                refreshStatus(conn, p.getDebtId());
                conn.commit();
            } catch (SQLException | GeneralSecurityException | RuntimeException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException | GeneralSecurityException e) {
            throw new DataAccessException("Не удалось сохранить погашение", e);
        }
    }

    /** Deletes a payment and reopens the debt if something is owed again. */
    public void delete(Payment p) {
        String sql = "DELETE FROM payment WHERE id = ?";
        try (Connection conn = db.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, p.getId());
                ps.executeUpdate();
                refreshStatus(conn, p.getDebtId());
                conn.commit();
            } catch (SQLException | GeneralSecurityException | RuntimeException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException | GeneralSecurityException e) {
            throw new DataAccessException("Не удалось удалить погашение", e);
        }
    }

    /** Number of payments of a debt (shown in the delete confirmation). */
    public int countForDebt(int debtId) {
        String sql = "SELECT COUNT(*) FROM payment WHERE debt_id = ?";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, debtId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Не удалось посчитать погашения", e);
        }
    }

    /** Sets status to CLOSED when the debt is fully paid, otherwise OPEN. Uses the caller's transaction. */
    void refreshStatus(Connection conn, int debtId) throws SQLException, GeneralSecurityException {
        boolean paidOff = paidForDebt(conn, debtId) >= debtAmount(conn, debtId);
        try (PreparedStatement ps = conn.prepareStatement("UPDATE debt SET status = ? WHERE id = ?")) {
            ps.setString(1, paidOff ? "CLOSED" : "OPEN");
            ps.setInt(2, debtId);
            ps.executeUpdate();
        }
    }

    /** Total paid back for one debt, in tyiyn. */
    long paidForDebt(Connection conn, int debtId) throws SQLException, GeneralSecurityException {
        long total = 0;
        try (PreparedStatement ps = conn.prepareStatement("SELECT amount_enc FROM payment WHERE debt_id = ?")) {
            ps.setInt(1, debtId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    total += decryptAmount(rs.getString("amount_enc"));
                }
            }
        }
        return total;
    }

    /** Total paid back for every debt, keyed by debt id (one query for the whole table). */
    Map<Integer, Long> paidPerDebt(Connection conn) throws SQLException, GeneralSecurityException {
        Map<Integer, Long> totals = new HashMap<>();
        try (PreparedStatement ps = conn.prepareStatement("SELECT debt_id, amount_enc FROM payment");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                totals.merge(rs.getInt("debt_id"), decryptAmount(rs.getString("amount_enc")), Long::sum);
            }
        }
        return totals;
    }

    private long debtAmount(Connection conn, int debtId) throws SQLException, GeneralSecurityException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT amount_enc FROM debt WHERE id = ?")) {
            ps.setInt(1, debtId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new DataAccessException("Долг не найден (возможно, он уже удалён).");
                }
                return decryptAmount(rs.getString("amount_enc"));
            }
        }
    }

    private long decryptAmount(String stored) throws GeneralSecurityException {
        return Long.parseLong(crypto.decrypt(stored));
    }
}
