package ledger.service;

import ledger.model.Transaction;

import java.util.Comparator;

/** 내역 목록 정렬 기준. */
public enum SortOption {
    DATE_ASC("날짜 오래된 순", Comparator.naturalOrder()),
    DATE_DESC("날짜 최신 순", Comparator.<Transaction>naturalOrder().reversed()),
    AMOUNT_DESC("금액 큰 순", Comparator.comparingLong(Transaction::getAmount).reversed()
            .thenComparing(Comparator.naturalOrder()));

    private final String label;
    private final Comparator<Transaction> comparator;

    SortOption(String label, Comparator<Transaction> comparator) {
        this.label = label;
        this.comparator = comparator;
    }

    public String getLabel() {
        return label;
    }

    public Comparator<Transaction> getComparator() {
        return comparator;
    }
}
