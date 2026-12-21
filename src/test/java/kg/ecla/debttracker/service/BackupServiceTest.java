package kg.ecla.debttracker.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import kg.ecla.debttracker.db.DataAccessException;
import kg.ecla.debttracker.db.TestDb;
import kg.ecla.debttracker.db.UserDao;
import kg.ecla.debttracker.model.Direction;
import kg.ecla.debttracker.model.Person;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class BackupServiceTest {
    @TempDir Path dir;
    private TestDb t;
    private BackupService backup;

    @BeforeEach
    void setUp() throws Exception {
        t = new TestDb(dir);
        new UserDao(t.db).insert("uma", "salt:hash", "keysalt");
        Path safety = Files.createDirectories(dir.resolve("safety"));
        backup = new BackupService(t.db, safety);
    }

    @Test
    void backupDeleteRestoreBringsDataBack() throws Exception {
        Person p = t.addPerson("Тест Бэкап", "+996 700 000 000");
        t.addDebt(p, Direction.OWED_TO_ME, 500_000, "Проверка", LocalDate.of(2026, 12, 1), null);

        Path file = dir.resolve("my backups").resolve("copy 1.db");   // spaces in the path
        Files.createDirectories(file.getParent());
        backup.backupTo(file);

        t.debts.delete(t.debts.findAll().get(0).getId());
        t.people.delete(p.getId());
        assertTrue(t.debts.findAll().isEmpty());

        Path safetyCopy = backup.restoreFrom(file);
        assertEquals(1, t.debts.findAll().size());
        assertEquals(500_000, t.debts.findAll().get(0).getAmountTiyin());
        assertEquals("+996 700 000 000", t.people.findAll().get(0).getPhone());
        assertTrue(Files.exists(safetyCopy), "current data is saved before restoring");
    }

    @Test
    void textFileIsNotAcceptedAsBackup() throws Exception {
        Path txt = Files.writeString(dir.resolve("notes.txt"), "hello");
        assertThrows(DataAccessException.class, () -> backup.validateBackup(txt));
        assertThrows(DataAccessException.class, () -> backup.restoreFrom(txt));
    }

    @Test
    void foreignSqliteFileIsNotAcceptedAsBackup() throws Exception {
        Path other = dir.resolve("other.db");
        try (var c = java.sql.DriverManager.getConnection("jdbc:sqlite:" + other);
             var st = c.createStatement()) {
            st.executeUpdate("CREATE TABLE something (id INTEGER)");
        }
        assertThrows(DataAccessException.class, () -> backup.validateBackup(other));
    }

    @Test
    void pathWithQuoteIsRefused() {
        assertThrows(DataAccessException.class, () -> backup.backupTo(dir.resolve("it's.db")));
    }
}
