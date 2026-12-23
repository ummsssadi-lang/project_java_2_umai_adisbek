package kg.ecla.debttracker.db;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import kg.ecla.debttracker.model.Debt;
import kg.ecla.debttracker.model.DebtStatus;
import kg.ecla.debttracker.model.Direction;
import kg.ecla.debttracker.model.Payment;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PaymentDaoTest {
    private static final LocalDate DAY = LocalDate.of(2026, 12, 1);

    @TempDir Path dir;
    private TestDb t;
    private Debt debt;

    @BeforeEach
    void setUp() throws Exception {
        t = new TestDb(dir);
        debt = t.addDebt(t.addPerson("Бакыт", null), Direction.OWED_TO_ME, 300_000, "Долг", DAY, null);
    }

    private Debt reload() {
        return t.debts.findAll().get(0);
    }

    @Test
    void fullPaymentClosesAndDeletingReopens() {
        t.payments.add(new Payment(0, debt.getId(), 100_000, DAY));
        assertEquals(DebtStatus.OPEN, reload().getStatus());
        assertEquals(200_000, reload().getRemainingTiyin());

        t.payments.add(new Payment(0, debt.getId(), 200_000, DAY.plusDays(1)));
        assertEquals(DebtStatus.CLOSED, reload().getStatus());

        Payment last = t.payments.findByDebt(debt.getId()).get(1);
        t.payments.delete(last);
        assertEquals(DebtStatus.OPEN, reload().getStatus());
    }

    @Test
    void overpaymentIsRefused() {
        assertThrows(DataAccessException.class,
                () -> t.payments.add(new Payment(0, debt.getId(), 300_001, DAY)));
        assertTrue(t.payments.findByDebt(debt.getId()).isEmpty());   // rolled back
    }

    @Test
    void deletingDebtDeletesItsPayments() throws Exception {
        t.payments.add(new Payment(0, debt.getId(), 1_000, DAY));
        t.debts.delete(debt.getId());
        try (Connection c = t.db.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM payment");
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            assertEquals(0, rs.getInt(1));       // ON DELETE CASCADE works (foreign keys are on)
        }
    }
}
