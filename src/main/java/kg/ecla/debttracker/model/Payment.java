package kg.ecla.debttracker.model;

import java.time.LocalDate;

/** A partial or full repayment of a debt. The amount is stored encrypted. */
public class Payment {
    private int id;
    private int debtId;
    private long amountTiyin;
    private LocalDate paidOn;

    public Payment() { }

    public Payment(int id, int debtId, long amountTiyin, LocalDate paidOn) {
        this.id = id;
        this.debtId = debtId;
        this.amountTiyin = amountTiyin;
        this.paidOn = paidOn;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getDebtId() { return debtId; }
    public void setDebtId(int debtId) { this.debtId = debtId; }
    public long getAmountTiyin() { return amountTiyin; }
    public void setAmountTiyin(long amountTiyin) { this.amountTiyin = amountTiyin; }
    public LocalDate getPaidOn() { return paidOn; }
    public void setPaidOn(LocalDate paidOn) { this.paidOn = paidOn; }
}
