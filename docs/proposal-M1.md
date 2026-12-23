# Capstone proposal (M1) — DebtTracker

**Student:** Uma Adisbek · **Course:** Java Programming Language, E|C LA, Fall 2026
**Repository:** https://github.com/ummsssadi-lang/project_java_2_umai_adisbek

## Topic

**DebtTracker («Кто кому должен»)** — a personal debt and loan tracker. One user records
whom they lent money to and whom they borrowed from, logs partial repayments, and sees what is
still owed, who is overdue, and the overall balance. This is personal financial data about the
user and third parties, so encrypting it is a natural requirement. Single currency: som (KGS).

## Tables and columns

| Table | Columns | Encrypted (AES-GCM) |
|---|---|---|
| `user` | id, username, password_hash (PBKDF2 `salt:hash`), key_salt, created_at | — (hash only) |
| `person` | id, full_name, phone_enc, note_enc, created_at | **phone, note** |
| `debt` | id, person_id → person(id), direction (OWED_TO_ME / I_OWE), amount_enc, description, note_enc, issued_on, due_on, status (OPEN / CLOSED), created_at, updated_at | **amount, note** |
| `payment` | id, debt_id → debt(id), amount_enc, paid_on, created_at | **amount** |

Relations: `person 1 — n debt 1 — n payment` (two foreign keys; RESTRICT on person, CASCADE on debt).
JOIN: the debt table is `debt JOIN person`; the people table uses `LEFT JOIN debt` with `COUNT`.
Main entity with full CRUD: **debt**. Names, descriptions, dates and status stay plain for search
and filtering; money totals are calculated in Java after decryption.

## Screens

1. Create account (first run only)
2. Login (lockout after 5 wrong passwords for 30 s)
3. Main window with menu (backup, restore, logout) and three tabs:
   - 3a. Debts — table, search, direction/status filters, totals
   - 3b. People — table, search by name
   - 3c. Reports — what I am owed / what I owe / net balance, counters, top 5 debtors, overdue list
4. Person form (modal)
5. Debt form (modal)
6. Debt details with its payments (modal)
7. Payment form (modal)

## Report

Balance cards (owed to me, I owe, net), counts by status, top 5 debtors by remaining amount,
overdue debts with days late.
