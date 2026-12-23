package kg.ecla.debttracker.model;

/**
 * Someone I lend money to or borrow money from.
 * phone and note are stored encrypted; the DAO decrypts them,
 * so this class always holds plain values.
 */
public class Person {
    private int id;
    private String fullName;
    private String phone;          // null when not given
    private String note;           // null when not given
    private int openDebtCount;     // filled by the JOIN in PersonDao.search

    public Person() { }

    public Person(int id, String fullName, String phone, String note) {
        this.id = id;
        this.fullName = fullName;
        this.phone = phone;
        this.note = note;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
    public int getOpenDebtCount() { return openDebtCount; }
    public void setOpenDebtCount(int openDebtCount) { this.openDebtCount = openDebtCount; }

    /** Shown in the person ComboBox of the debt form. */
    @Override
    public String toString() {
        return fullName;
    }
}
