package kg.ecla.debttracker.service;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import kg.ecla.debttracker.model.Debt;
import kg.ecla.debttracker.model.DebtStatus;
import kg.ecla.debttracker.model.Direction;

/**
 * Calculations for the Reports tab. Amounts are encrypted in the database,
 * so SUM() in SQL is impossible: the totals are added up here, in Java,
 * from the already decrypted debts. All money is long tyiyn, never double.
 */
public class ReportService {

    /** The three balance cards. */
    public record Balance(long owedToMe, long iOwe) {
        public long net() {
            return owedToMe - iOwe;
        }
    }

    /** One row of the "Top 5 debtors" table. */
    public record DebtorRow(String name, long openDebts, long remaining) { }

    /** Sums of what is left on open debts, per direction. */
    public Balance balance(List<Debt> debts) {
        long owedToMe = remainingSum(debts, Direction.OWED_TO_ME);
        long iOwe = remainingSum(debts, Direction.I_OWE);
        return new Balance(owedToMe, iOwe);
    }

    /** The people who owe me the most, largest remaining amount first. */
    public List<DebtorRow> topDebtors(List<Debt> debts, int limit) {
        Map<Integer, List<Debt>> byPerson = openDebts(debts, Direction.OWED_TO_ME)
                .collect(Collectors.groupingBy(Debt::getPersonId));
        return byPerson.values().stream()
                .map(list -> new DebtorRow(list.get(0).getPersonName(), list.size(),
                        list.stream().mapToLong(Debt::getRemainingTiyin).sum()))
                .sorted(Comparator.comparingLong(DebtorRow::remaining).reversed())
                .limit(limit)
                .toList();
    }

    /** Open debts past their due date, the most days late first. */
    public List<Debt> overdue(List<Debt> debts, LocalDate today) {
        return debts.stream()
                .filter(d -> d.isOverdueOn(today))
                .sorted(Comparator.comparingLong((Debt d) -> d.daysOverdue(today)).reversed())
                .toList();
    }

    private long remainingSum(List<Debt> debts, Direction direction) {
        return openDebts(debts, direction).mapToLong(Debt::getRemainingTiyin).sum();
    }

    private Stream<Debt> openDebts(List<Debt> debts, Direction direction) {
        return debts.stream()
                .filter(d -> d.getStatus() == DebtStatus.OPEN && d.getDirection() == direction);
    }
}
