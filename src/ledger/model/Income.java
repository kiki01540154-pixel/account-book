package ledger.model;

import java.time.LocalDate;

/** 수입 거래. */
public class Income extends Transaction {

    public Income(int id, LocalDate date, String category, long amount, String memo) {
        super(id, date, category, amount, memo);
    }

    @Override
    public TransactionType getType() {
        return TransactionType.INCOME;
    }

    @Override
    public long getSignedAmount() {
        return getAmount();
    }
}
