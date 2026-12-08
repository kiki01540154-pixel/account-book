package ledger.model;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Objects;

/**
 * 가계부의 거래 한 건을 나타내는 추상 클래스.
 * 수입(Income)과 지출(Expense)이 이 클래스를 상속한다.
 */
public abstract class Transaction implements Comparable<Transaction> {

    private final int id;
    private LocalDate date;
    private String category;
    private long amount;   // 항상 양수로 저장 (부호는 getSignedAmount()에서 결정)
    private String memo;

    protected Transaction(int id, LocalDate date, String category, long amount, String memo) {
        if (id <= 0) {
            throw new IllegalArgumentException("ID는 1 이상이어야 합니다.");
        }
        this.id = id;
        setDate(date);
        setCategory(category);
        setAmount(amount);
        setMemo(memo);
    }

    /** 종류에 맞는 하위 클래스 객체를 생성하는 팩토리 메소드. */
    public static Transaction of(TransactionType type, int id, LocalDate date,
                                 String category, long amount, String memo) {
        Objects.requireNonNull(type, "거래 종류가 없습니다.");
        switch (type) {
            case INCOME:
                return new Income(id, date, category, amount, memo);
            case EXPENSE:
                return new Expense(id, date, category, amount, memo);
            default:
                throw new IllegalArgumentException("지원하지 않는 거래 종류: " + type);
        }
    }

    /** 거래 종류 (하위 클래스에서 구현). */
    public abstract TransactionType getType();

    /** 잔액 계산용 부호 있는 금액: 수입은 +, 지출은 -. */
    public abstract long getSignedAmount();

    // ---------- getter / setter (유효성 검사 포함) ----------

    public int getId() {
        return id;
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        if (date == null) {
            throw new IllegalArgumentException("날짜가 없습니다.");
        }
        this.date = date;
    }

    public YearMonth getYearMonth() {
        return YearMonth.from(date);
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        if (category == null || category.isBlank()) {
            throw new IllegalArgumentException("카테고리는 비어 있을 수 없습니다.");
        }
        this.category = category.trim();
    }

    public long getAmount() {
        return amount;
    }

    public void setAmount(long amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("금액은 0보다 커야 합니다.");
        }
        this.amount = amount;
    }

    public String getMemo() {
        return memo;
    }

    public void setMemo(String memo) {
        // 줄바꿈은 파일 저장 형식을 깨뜨리므로 공백으로 바꾼다.
        this.memo = (memo == null) ? "" : memo.replaceAll("[\\r\\n]+", " ").trim();
    }

    /** 기본 정렬: 날짜 오름차순, 같은 날짜면 ID 순. */
    @Override
    public int compareTo(Transaction other) {
        int cmp = this.date.compareTo(other.date);
        return (cmp != 0) ? cmp : Integer.compare(this.id, other.id);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Transaction)) return false;
        return id == ((Transaction) o).id;
    }

    @Override
    public int hashCode() {
        return Integer.hashCode(id);
    }

    @Override
    public String toString() {
        return String.format("#%d %s [%s] %s %,d원 %s",
                id, date, getType().getLabel(), category, amount, memo);
    }
}
