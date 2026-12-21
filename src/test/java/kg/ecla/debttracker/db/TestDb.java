package kg.ecla.debttracker.db;

import java.nio.file.Path;
import java.time.LocalDate;
import kg.ecla.debttracker.model.Debt;
import kg.ecla.debttracker.model.Direction;
import kg.ecla.debttracker.model.Person;
import kg.ecla.debttracker.security.Crypto;
import kg.ecla.debttracker.security.PasswordUtil;

/** A fresh database in a temp folder with the three DAOs, for tests. */
public final class TestDb {
    private static Crypto sharedCrypto;    // deriving a key takes ~0.5 s, so tests share one

    public final Database db;
    public final Crypto crypto;
    public final PersonDao people;
    public final PaymentDao payments;
    public final DebtDao debts;

    public TestDb(Path dir) throws Exception {
        db = new Database(dir.resolve("test.db"));
        db.initSchema();
        crypto = crypto();
        people = new PersonDao(db, crypto);
        payments = new PaymentDao(db, crypto);
        debts = new DebtDao(db, crypto, payments);
    }

    private static synchronized Crypto crypto() throws Exception {
        if (sharedCrypto == null) {
            sharedCrypto = new Crypto("test-password".toCharArray(), PasswordUtil.newSalt());
        }
        return sharedCrypto;
    }

    public Person addPerson(String name, String phone) {
        Person p = new Person(0, name, phone, null);
        people.insert(p);
        return p;
    }

    public Debt addDebt(Person p, Direction dir, long tiyin, String description, LocalDate issued, LocalDate due) {
        Debt d = new Debt();
        d.setPersonId(p.getId());
        d.setDirection(dir);
        d.setAmountTiyin(tiyin);
        d.setDescription(description);
        d.setIssuedOn(issued);
        d.setDueOn(due);
        debts.insert(d);
        return debts.findAll().stream()
                .filter(x -> x.getDescription().equals(description)).findFirst().orElseThrow();
    }
}
