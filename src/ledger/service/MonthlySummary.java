package ledger.service;

import java.time.YearMonth;

/** 한 달의 수입/지출 합계를 담는 불변 객체. */
public class MonthlySummary {

    private final YearMonth month;
    private final long totalIncome;
    private final long totalExpense;
    private final int count;

    public MonthlySummary(YearMonth month, long totalIncome, long totalExpense, int count) {
        this.month = month;
        this.totalIncome = totalIncome;
        this.totalExpense = totalExpense;
        this.count = count;
    }

    public YearMonth getMonth() {
        return month;
    }

    public long getTotalIncome() {
        return totalIncome;
    }

    public long getTotalExpense() {
        return totalExpense;
    }

    /** 수입 - 지출. */
    public long getBalance() {
        return totalIncome - totalExpense;
    }

    public int getCount() {
        return count;
    }
}
