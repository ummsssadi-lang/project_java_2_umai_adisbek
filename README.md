# DebtTracker — «Кто кому должен»

A desktop app for keeping track of personal debts and loans: who owes me, whom I owe,
how much is already paid back, and which debts are overdue. Built for the capstone of
*Java Programming Language*, E|C LA, Fall 2026.

The app opens with a login screen, keeps its data in a SQLite database where amounts,
phone numbers and notes are encrypted with AES-GCM, can back up and restore that data,
and ships as a Windows installer. The interface is in Russian.

![Debts tab](docs/screenshots/debts.png)

| People | Reports |
|---|---|
| ![People](docs/screenshots/people.png) | ![Reports](docs/screenshots/reports.png) |

## Features

- **First-run setup and login.** Account with username and password (8+ characters).
  Only a salted PBKDF2 hash is stored. One error message for a wrong username or password.
  5 wrong passwords in a row lock login for 30 seconds. Logout wipes the key from memory.
- **People** — name, phone, note; search by name; a person with debts cannot be deleted.
- **Debts (main entity, full CRUD)** — direction (*Мне должны* / *Я должна*), amount,
  description, issue date, due date, note. The table is built with `debt JOIN person`.
  Search by name or description (Cyrillic, any case), filters by direction and status,
  overdue rows highlighted, totals under the table.
- **Payments** — partial or full repayments; the remaining amount and the status
  (open / closed) update automatically, in one transaction.
- **Reports** — what I am owed, what I owe, net balance, counters by status,
  top 5 debtors, overdue list with days late.
- **Backup and restore** — *Файл → Создать резервную копию…* / *Восстановить из копии…*
  with a FileChooser. Restore checks the file, asks for confirmation, saves the current
  data to `~/.debttracker/backups/` first, then returns to the login screen.
- **Validation everywhere** — empty fields, wrong formats and out-of-range values give a
  message next to the form, never a crash.
- Keyboard: `Ctrl+N` new debt, `Ctrl+F` search, `Delete` delete selected, `Ctrl+L` logout.

## Security

| What | How |
|---|---|
| Password | PBKDF2WithHmacSHA256, 600 000 iterations, 16-byte random salt, stored as `salt:hash` (Base64). Compared with `MessageDigest.isEqual`. |
| Encryption key | Derived at login from the password and a **second** salt (`user.key_salt`), kept only in the `Crypto` object in memory, wiped at logout. Never written to disk. |
| Encrypted columns | `person.phone_enc`, `person.note_enc`, `debt.amount_enc`, `debt.note_enc`, `payment.amount_enc` — AES-256-GCM, new 12-byte IV per value, stored as Base64 text. |
| SQL | Every value goes through `PreparedStatement` with `?`. The only built strings are the driver commands `backup to` / `restore from`, where the path comes from the FileChooser and a path with quotes is refused. |
| Forgotten password | Data cannot be recovered without the password. Backups protect against losing the computer, not the password. |

Because amounts are encrypted, totals cannot be computed with `SUM()` in SQL; they are
added up in Java (`ReportService`) after decryption. Money is a `long` number of tyiyn
(1 som = 100 tyiyn), never `double`.

## Database design

```
user (id, username, password_hash, key_salt, created_at)

person (id, full_name, phone_enc*, note_enc*, created_at)
   │ 1
   │ n   FK person_id → person(id) ON DELETE RESTRICT
debt (id, person_id, direction, amount_enc*, description, note_enc*,
      issued_on, due_on, status OPEN|CLOSED, created_at, updated_at)
   │ 1
   │ n   FK debt_id → debt(id) ON DELETE CASCADE
payment (id, debt_id, amount_enc*, paid_on, created_at)

* = encrypted with AES-GCM; dates are TEXT in YYYY-MM-DD form
```

The DDL is in [`Schema.java`](src/main/java/kg/ecla/debttracker/db/Schema.java).
`PRAGMA foreign_keys = ON` is set on every connection.

The database lives in the user's home folder: `C:\Users\<name>\.debttracker\debttracker.db`
(log: `...\.debttracker\logs\app.log`). Uninstalling the app does not delete it.

## Project structure

```
src/main/java/kg/ecla/debttracker/
├── App.java, Launcher.java       start-up (Launcher is the installer's main class)
├── SceneNavigator.java           switching screens, opening dialogs
├── AppPaths.java, AppLog.java    data folder in the user's home, log file
├── controller/   Setup, Login, Main, Debts, People, Reports, DebtForm,
│                 PersonForm, DebtDetails, PaymentForm
├── model/        User, Person, Debt, Payment, Direction, DebtStatus
├── db/           Database, Schema, UserDao, PersonDao, DebtDao, PaymentDao
├── security/     PasswordUtil (PBKDF2), Crypto (AES-GCM), LoginAttemptLimiter
├── service/      AuthService, Session, ReportService, BackupService
└── util/         Money, Validators, Dates, Dialogs
src/main/resources/kg/ecla/debttracker/   10 FXML files + app.css
```

SQL lives only in the DAO classes; encryption and decryption happen only in the DAOs,
so controllers work with plain values.

## Build and run from source

Requirements: **JDK 25**. Maven is not needed — the wrapper downloads it.

```bash
./mvnw javafx:run          # run the app      (Windows: mvnw.cmd javafx:run)
./mvnw test                # 50 JUnit tests
./mvnw clean package       # build target/debttracker-1.0.jar
```

## Build the Windows installer

On Windows, with JDK 25 and [WiX Toolset 3.14](https://github.com/wixtoolset/wix3/releases)
(its `bin` folder on `PATH`):

```bat
build-installer.bat
```

The script runs `mvnw.cmd clean package dependency:copy-dependencies`, copies the app jar
into `target\libs`, and calls `jpackage --type exe` with `Launcher` as the main class.
The result is `dist\DebtTracker-1.0.0.exe`: it bundles a Java runtime, so the user does not
need Java, and it adds a Start-menu entry and a desktop shortcut.

## Documents

- [User guide (PDF)](docs/user-guide/DebtTracker-User-Guide.pdf) — draft, Windows screenshots to follow
- [M1 proposal](docs/proposal-M1.md)
- Screencast: *link will be added*
- [Screencast script (Russian)](docs/screencast-script-ru.md) — scene-by-scene plan covering every item in brief §5
- [AI Use Log](AI_LOG.md)

## Known limitations

- The lockout counter is kept in memory, so restarting the app resets it.
- The password cannot be changed (it would need re-encrypting all data).
- One account per database, one currency (som).
