package ledger.model;

/**
 * 거래 종류(수입/지출)를 나타내는 열거형.
 */
public enum TransactionType {
    INCOME("수입"),
    EXPENSE("지출");

    private final String label;

    TransactionType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    /**
     * "INCOME", "수입" 등 문자열을 열거형으로 변환한다.
     *
     * @throws IllegalArgumentException 알 수 없는 값일 때
     */
    public static TransactionType from(String text) {
        if (text != null) {
            String t = text.trim();
            for (TransactionType type : values()) {
                if (type.name().equalsIgnoreCase(t) || type.label.equals(t)) {
                    return type;
                }
            }
        }
        throw new IllegalArgumentException("알 수 없는 거래 종류: " + text);
    }
}
