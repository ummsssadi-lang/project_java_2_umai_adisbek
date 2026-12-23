package kg.ecla.debttracker.model;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * One loan, in either direction. Money is kept in tyiyn (1 som = 100 tyiyn)
 * as a long, so there are no rounding errors.
 * personName and paidTiyin are not columns of the debt table: the DAO fills
 * them from the JOIN with person and from the payments of this debt.
 */
public class Debt {
    private int id;
    private int personId;
    private String personName;
    private Direction direction;
    private long amountTiyin;          // stored encrypted
    private String description;
    private String note;               // stored encrypted, may be null
    private LocalDate issuedOn;
    private LocalDate dueOn;           // null when there is no deadline
    private DebtStatus status = DebtStatus.OPEN;
    private long paidTiyin;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getPersonId() { return personId; }
    public void setPersonId(int personId) { this.personId = personId; }
    public String getPersonName() { return personName; }
    public void setPersonName(String personName) { this.personName = personName; }
    public Direction getDirection() { return direction; }
    public void setDirection(Direction direction) { this.direction = direction; }
    public long getAmountTiyin() { return amountTiyin; }
    public void setAmountTiyin(long amountTiyin) { this.amountTiyin = amountTiyin; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
    public LocalDate getIssuedOn() { return issuedOn; }
    public void setIssuedOn(LocalDate issuedOn) { this.issuedOn = issuedOn; }
    public LocalDate getDueOn() { return dueOn; }
    public void setDueOn(LocalDate dueOn) { this.dueOn = dueOn; }
    public DebtStatus getStatus() { return status; }
    public void setStatus(DebtStatus status) { this.status = status; }
    public long getPaidTiyin() { return paidTiyin; }
    public void setPaidTiyin(long paidTiyin) { this.paidTiyin = paidTiyin; }

    /** What is still left to pay back; never below zero. */
    public long getRemainingTiyin() {
        return Math.max(0, amountTiyin - paidTiyin);
    }

    /** An open debt whose due date is before the given day. */
    public boolean isOverdueOn(LocalDate today) {
        return status == DebtStatus.OPEN && dueOn != null && dueOn.isBefore(today);
    }

    /** How many days late (0 when not overdue). */
    public long daysOverdue(LocalDate today) {
        return isOverdueOn(today) ? ChronoUnit.DAYS.between(dueOn, today) : 0;
    }

    /** Text for the "Статус" column: Открыт / Просрочен / Закрыт. */
    public String statusLabel(LocalDate today) {
        return isOverdueOn(today) ? "Просрочен" : status.toString();
    }
}
