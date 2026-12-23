package kg.ecla.debttracker.db;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.util.List;
import kg.ecla.debttracker.model.Debt;
import kg.ecla.debttracker.model.Direction;
import kg.ecla.debttracker.model.Person;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class DebtDaoTest {
    private static final LocalDate DAY = LocalDate.of(2026, 12, 1);

    @TempDir Path dir;
    private TestDb t;
    private Person aibek;

    @BeforeEach
    void setUp() throws Exception {
        t = new TestDb(dir);
        aibek = t.addPerson("Айбек", "+996 555 111 222");
    }

    @Test
    void createReadUpdateDelete() {
        Debt d = t.addDebt(aibek, Direction.OWED_TO_ME, 1_000_000, "За ноутбук", DAY, null);
        assertEquals("Айбек", d.getPersonName());           // filled by the JOIN
        assertEquals(1_000_000, d.getAmountTiyin());

        d.setAmountTiyin(1_250_050);
        d.setDescription("За ноутбук и сумку");
        t.debts.update(d);
        Debt reloaded = t.debts.findAll().get(0);
        assertEquals(1_250_050, reloaded.getAmountTiyin());
        assertEquals("За ноутбук и сумку", reloaded.getDescription());

        t.debts.delete(d.getId());
        assertTrue(t.debts.findAll().isEmpty());
    }

    @Test
    void amountAndPhoneAreNotStoredAsPlainText() throws Exception {
        t.addDebt(aibek, Direction.OWED_TO_ME, 777_700, "Тест", DAY, null);
        try (Connection c = t.db.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT d.amount_enc, p.phone_enc FROM debt d JOIN person p ON p.id = d.person_id");
             ResultSet rs = ps.executeQuery()) {
            assertTrue(rs.next());
            assertFalse(rs.getString(1).contains("777700"));
            assertFalse(rs.getString(2).contains("555"));
        }
    }

    @Test
    void searchIgnoresCaseForCyrillic() {
        t.addDebt(aibek, Direction.OWED_TO_ME, 100, "До зарплаты", DAY, null);
        assertEquals(1, t.debts.search("айб").size());
        assertEquals(1, t.debts.search("ЗАРПЛ").size());
        assertEquals(0, t.debts.search("Асель").size());
    }

    @Test
    void searchTreatsQuotesAndPercentAsText() {
        t.addDebt(aibek, Direction.OWED_TO_ME, 100, "Обычный", DAY, null);
        assertEquals(0, t.debts.search("' OR 1=1 --").size());   // no SQL injection
        assertEquals(0, t.debts.search("%").size());
    }

    @Test
    void personWithDebtsCannotBeDeleted() {
        t.addDebt(aibek, Direction.OWED_TO_ME, 100, "Долг", DAY, null);
        assertThrows(DataAccessException.class, () -> t.people.delete(aibek.getId()));
        assertEquals(1, t.people.countDebts(aibek.getId()));
    }

    @Test
    void amountCannotBeSetBelowWhatWasPaid() {
        Debt d = t.addDebt(aibek, Direction.OWED_TO_ME, 10_000, "Долг", DAY, null);
        t.payments.add(new kg.ecla.debttracker.model.Payment(0, d.getId(), 6_000, DAY));
        d.setAmountTiyin(5_000);
        assertThrows(DataAccessException.class, () -> t.debts.update(d));
    }

    @Test
    void countsByStatusAndOverdue() {
        t.addDebt(aibek, Direction.OWED_TO_ME, 100, "Старый", DAY, DAY.plusDays(5));
        t.addDebt(aibek, Direction.I_OWE, 100, "Новый", DAY, DAY.plusDays(50));
        assertEquals(2, t.debts.countByStatus().get(kg.ecla.debttracker.model.DebtStatus.OPEN));
        assertEquals(1, t.debts.countOverdue(DAY.plusDays(10)));
    }

    @Test
    void peopleSearchCountsOpenDebts() {
        t.addPerson("Асель", null);
        t.addDebt(aibek, Direction.OWED_TO_ME, 100, "Долг", DAY, null);
        List<Person> all = t.people.findAll();
        assertEquals(2, all.size());
        assertEquals(1, t.people.search("АЙБ").get(0).getOpenDebtCount());
        assertEquals(0, t.people.search("асель").get(0).getOpenDebtCount());
    }
}
