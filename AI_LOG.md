# AI Use Log

Capstone project *DebtTracker*, Java Programming Language, E|C LA, Fall 2026.
Student: Uma Adisbek.

This course is in the **AI-Integral** tier. Most of the code in this repository was
written by an AI coding assistant from the requirements (SRS) and the project brief.
My part: choosing the topic, approving the plan, running and testing the app, looking for
mistakes, and studying the code until I can explain every part of it. Each entry below says
honestly who did what and how the result was checked.

**Tool:** Claude Code with Claude Opus 5.5 (Anthropic), used inside a claude.ai project.

**APA reference:**
Anthropic. (2026). *Claude* (Opus 5.5) [Large language model]. https://claude.ai

Entry format: date · tool · purpose · prompt · what was kept / changed · how it was checked.

---

## 2026-12-21 — Topic, SRS and plan

- **Tool:** Claude (Opus 5.5) in a claude.ai project
- **Purpose:** choose a topic that fits the rubric, write the SRS, plan the days until 25 December.
- **Prompt (summary, translated from Russian):** "I need to build this whole project, push it to
  GitHub and get at least 90 points. I have until 25 December. Explain what I need to do."
  Then: "Plan. Split the SRS into phases. Write what has to be done each day until the 25th.
  And write what should be in the AI log." (The project brief PDF was attached.)
- **Kept:** topic 1 of 5 suggested — debt and loan tracker (tables person, debt, payment;
  encrypted amount, phone, note). The SRS with requirement IDs, data model, screens, tests and a
  day-by-day plan.
- **Changed / decided by me:** picked the debt tracker topic; Russian interface.
- **Checked:** compared the SRS with every point of brief §3–§5 and the rubric (§8).
  The AI pointed out that the rubric needs commits on 10+ different days and that only
  21–25 December are left, so that item will get partial credit; commit dates are not faked.

## 2026-12-21 — Project skeleton, security, data layer, screens

- **Tool:** Claude Code (Opus 5.5)
- **Purpose:** build the application from the SRS.
- **Prompt (summary):** "Build the Debt & Loan Tracker meeting every requirement of the brief:
  Java 25, JavaFX FXML, SQLite JDBC, Maven wrapper, groupId kg.ecla, PBKDF2, lockout, AES-GCM
  with the key only in memory, PreparedStatement only, DAO layer, CRUD + JOIN + search + report,
  backup/restore with FileChooser, data folder in the user's home, Launcher class,
  jpackage build-installer.bat. Follow the SRS."
- **Kept:** Maven project, 4 tables, `PasswordUtil` and `Crypto` adapted from brief §4.3,
  DAO classes, 10 FXML screens, `ReportService`, `BackupService`, 50 JUnit tests.
- **Checked:**
  - `mvnw test`: 50 tests pass (hashing, encryption, lockout with a fake clock, money parsing,
    validation, DAO CRUD on a temporary database, payments and status, the SRS 7.6 control data
    set, backup → delete → restore).
  - The app was started under a virtual display and driven through: account creation with a too
    short password (rejected), wrong login (one general message), login, all three tabs,
    payment larger than the rest (rejected), "abc" as amount (rejected), full payment closes
    the debt, Ctrl+L logout returns to login. The report numbers matched SRS 7.6
    (11 000 / 10 000 / +1 000 som).
  - Opened the `.db` file directly: `amount_enc`, `phone_enc`, `note_enc` are Base64 ciphertext,
    the `user` table has only `salt:hash` and a different `key_salt`.
  - Built an app image with `jpackage --type app-image` on Linux with the same `--input`,
    `--main-jar` and `--main-class` as the Windows script: it starts from the bundled runtime
    and creates the database in the home folder. The real `.exe` still has to be built on Windows.

### Where the AI was wrong, and how it was fixed

1. **Backup path quoting (unsafe advice in the SRS).** The SRS (also AI-written, SEC-10) said to
   escape a `'` in the backup path by doubling it: `backup to 'C:\it''s.db'`. The sqlite-jdbc driver
   does not support that: its pattern for the command is `'[^']*'`, so a quote in the path would end
   the string early. Found by reading the driver source (`ExtendedCommand.java`).
   **Fix:** `BackupService.quote()` refuses any path that contains a quote.
   **Check:** test `BackupServiceTest.pathWithQuoteIsRefused`; a path with spaces still works
   (`backupDeleteRestoreBringsDataBack` uses `my backups/copy 1.db`).
2. **Search did not work for Cyrillic.** The first version of `PersonDao` searched with
   `p.name LIKE ?`. SQLite's LIKE ignores case only for Latin letters, so "айб" would not find
   "Айбек" — and almost every name in this app is Cyrillic.
   **Fix:** `Database.getConnection()` registers a small SQL function `ulower()` that uses Java's
   `toLowerCase`, and the DAOs search with `ulower(full_name) LIKE ?`. Still a `?` parameter.
   **Check:** test `DebtDaoTest.searchIgnoresCaseForCyrillic` ("айб", "ЗАРПЛ").
3. **A cancelled edit changed the table.** The first version of the edit forms wrote the new values
   straight into the object shown in the table before saving. If saving failed or the user pressed
   Cancel after an error, the table showed values that were never saved.
   **Fix:** the forms build a new `Debt` / `Person` and only the DAO result is shown after reload.
   **Check:** code review of `DebtFormController.readForm` and `PersonFormController.onSave`.
4. **Smaller problems found by looking at screenshots / files:** form labels were cut to "…"
   (fixed with `ColumnConstraints`), the progress bar in the payments window had zero height,
   and the log file was created as `app.log.0` instead of `app.log`. All fixed and re-checked
   by running the app again.

**My check (Uma):** _to be written by me after I run the app and read the code._

## 2026-12-22 — User guide draft, M1 proposal, small UI fix

- **Tool:** Claude Code (Opus 5.5)
- **Purpose:** day-2 work from the plan: the user guide (brief §5), the one-page M1 proposal,
  and checking the screens again.
- **Prompt (summary):** scheduled follow-up from the plan: "Write the user guide draft in Russian
  following brief §5 with screenshots, the M1 proposal page, and an AI_LOG entry for today."
- **Kept:** `docs/user-guide/user-guide.md` → `DebtTracker-User-Guide.pdf` (10 pages: install and
  uninstall, account and login, every feature, backup and restore, forgotten password, common
  problems), built with `docs/user-guide/build-pdf.sh`; `docs/proposal-M1.md`.
- **Changed:** the login and setup windows were taller than their content (empty space at the
  bottom in the screenshots), so their height was reduced.
- **Checked:** while taking the screenshots the app was driven again: 5 wrong passwords showed the
  30-second countdown with the button disabled; typing «айб» in search found both of Айбек's debts;
  the «Просроченные» filter showed only the overdue debt; deleting a person with debts showed
  «Сначала удалите или закройте долги этого человека (2 шт.)». The PDF was opened page by page.
- **Still open:** the screenshots are from Linux; the final guide needs Windows screenshots,
  including the installer and the FileChooser, after the `.exe` is built.

## 2026-12-23 — Presentation slides and screencast script

- **Tool:** Claude Code (Opus 5.5)
- **Purpose:** day-3 work from the plan: the 8–10 slide presentation (brief §5, §7) and a
  screencast script that covers every item the brief lists for the video.
- **Prompt (summary):** scheduled follow-up from the plan: "Make the presentation slides with an
  honest AI slide and a 5–8 minute screencast script, and add an AI_LOG entry for today."
- **Kept:** a 10-slide deck in Russian (problem, main screen, features, database, security,
  backup/installer, tests, AI use, results) with speaker notes, made as a Claude slides artifact
  from the repository screenshots; `docs/screencast-script-ru.md` (9 scenes with timings and
  what to say).
- **Changed:** the first version of the AI slide listed only the AI's mistakes; the brief (§5)
  asks for what worked, what went wrong and how it was checked, so a "what worked" line was added.
  The first screencast draft used button names from memory («Резервная копия», «Добавить платёж»);
  they were corrected to the real labels from the FXML files («Создать резервную копию…»,
  «Добавить погашение», «Восстановить из копии…»).
- **Checked:** every screencast item against the brief §5 list (install from .exe, first-run
  account, wrong password, every feature, encrypted columns in a DB viewer, backup → delete →
  restore, a short look at the code); the numbers on the tests slide against `ReportServiceTest`
  (SRS 7.6 control set); the slides were looked at as rendered images.
- **Still open:** the AI slide has a placeholder for what I checked myself; the screencast must be
  recorded on Windows after the installer is built.
