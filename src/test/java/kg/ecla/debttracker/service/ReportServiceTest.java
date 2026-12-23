package kg.ecla.debttracker.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import kg.ecla.debttracker.db.TestDb;
import kg.ecla.debttracker.model.Debt;
import kg.ecla.debttracker.model.DebtStatus;
import kg.ecla.debttracker.model.Direction;
import kg.ecla.debttracker.model.Payment;
import kg.ecla.debttracker.model.Person;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The control data set from SRS section 7.6. */
class ReportServiceTest {
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 21);
    private static final long SOM = 100;   // tyiyn in one som

    @TempDir Path dir;

    @Test
    void controlDataSetGivesExpectedTotals() throws Exception {
        TestDb t = new TestDb(dir);
        Person aibek = t.addPerson("Айбек", null);
        Person asel = t.addPerson("Асель", null);
        Person bakyt = t.addPerson("Бакыт", null);
        Person mama = t.addPerson("Мама", null);
        LocalDate issued = TODAY.minusDays(40);

        pay(t, t.addDebt(aibek, Direction.OWED_TO_ME, 10_000 * SOM, "a1", issued, TODAY.minusDays(1)), 4_000 * SOM);
        t.addDebt(aibek, Direction.OWED_TO_ME, 2_500 * SOM, "a2", issued, TODAY.plusDays(10));
        pay(t, t.addDebt(asel, Direction.OWED_TO_ME, 7_000 * SOM, "as", issued, null), 7_000 * SOM);
        pay(t, t.addDebt(bakyt, Direction.OWED_TO_ME, 3_000 * SOM, "b", issued, null), 500 * SOM);
        pay(t, t.addDebt(mama, Direction.I_OWE, 15_000 * SOM, "m", issued, TODAY.plusDays(30)), 5_000 * SOM);

        List<Debt> debts = t.debts.findAll();
        ReportService reports = new ReportService();

        ReportService.Balance balance = reports.balance(debts);
        assertEquals(11_000 * SOM, balance.owedToMe());
        assertEquals(10_000 * SOM, balance.iOwe());
        assertEquals(1_000 * SOM, balance.net());

        List<ReportService.DebtorRow> top = reports.topDebtors(debts, 5);
        assertEquals(2, top.size());
        assertEquals("Айбек", top.get(0).name());
        assertEquals(8_500 * SOM, top.get(0).remaining());
        assertEquals(2, top.get(0).openDebts());
        assertEquals("Бакыт", top.get(1).name());
        assertEquals(2_500 * SOM, top.get(1).remaining());

        List<Debt> overdue = reports.overdue(debts, TODAY);
        assertEquals(1, overdue.size());
        assertEquals(1, overdue.get(0).daysOverdue(TODAY));
        assertEquals(6_000 * SOM, overdue.get(0).getRemainingTiyin());

        assertEquals(4, t.debts.countByStatus().get(DebtStatus.OPEN));
        assertEquals(1, t.debts.countByStatus().get(DebtStatus.CLOSED));
        assertEquals(1, t.debts.countOverdue(TODAY));
    }

    private static void pay(TestDb t, Debt d, long tiyin) {
        t.payments.add(new Payment(0, d.getId(), tiyin, d.getIssuedOn()));
    }
}
