package ledger.model;

import java.time.LocalDate;

/** 지출 거래. */
public class Expense extends Transaction {

    public Expense(int id, LocalDate date, String category, long amount, String memo) {
        super(id, date, category, amount, memo);
    }

    @Override
    public TransactionType getType() {
        return TransactionType.EXPENSE;
    }

    @Override
    public long getSignedAmount() {
        return -getAmount();
    }
}
