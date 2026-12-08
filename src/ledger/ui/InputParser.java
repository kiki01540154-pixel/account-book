package ledger.ui;

import ledger.exception.InvalidInputException;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;

/**
 * 사용자가 입력한 문자열을 숫자/날짜 등으로 변환하고 검증한다.
 * 잘못된 입력은 InvalidInputException 으로 알린다. (Scanner 와 분리되어 있어 테스트 가능)
 */
public final class InputParser {

    /** 금액 상한: 1조 원 */
    public static final long MAX_AMOUNT = 1_000_000_000_000L;

    private InputParser() {
    }

    public static int parseInt(String text, int min, int max) throws InvalidInputException {
        try {
            int value = Integer.parseInt(text.trim());
            if (value < min || value > max) {
                throw new InvalidInputException(min + " ~ " + max + " 사이의 숫자를 입력하세요.");
            }
            return value;
        } catch (NumberFormatException e) {
            throw new InvalidInputException("숫자를 입력하세요: '" + text + "'");
        }
    }

    /** "15000", "15,000", "15,000원" 모두 허용. 0 이하·상한 초과는 오류. */
    public static long parseAmount(String text) throws InvalidInputException {
        String cleaned = text.replace(",", "").replace("원", "").trim();
        if (cleaned.isEmpty()) {
            throw new InvalidInputException("금액을 입력하세요.");
        }
        long value;
        try {
            value = Long.parseLong(cleaned);
        } catch (NumberFormatException e) {
            throw new InvalidInputException("금액은 숫자로 입력하세요: '" + text + "'");
        }
        if (value <= 0) {
            throw new InvalidInputException("금액은 0보다 커야 합니다.");
        }
        if (value > MAX_AMOUNT) {
            throw new InvalidInputException("금액이 너무 큽니다. (최대 1조 원)");
        }
        return value;
    }

    /** "2026-12-07", "2026.12.07", "2026/12/07", "20261207" 허용. */
    public static LocalDate parseDate(String text) throws InvalidInputException {
        String t = text.trim().replace('.', '-').replace('/', '-');
        if (t.matches("\\d{8}")) {
            t = t.substring(0, 4) + "-" + t.substring(4, 6) + "-" + t.substring(6);
        }
        try {
            return LocalDate.parse(t);
        } catch (DateTimeParseException e) {
            throw new InvalidInputException("날짜 형식이 올바르지 않습니다. 예) 2026-12-07 : '" + text + "'");
        }
    }

    /** "2026-12", "2026.12", "202612" 허용. */
    public static YearMonth parseYearMonth(String text) throws InvalidInputException {
        String t = text.trim().replace('.', '-').replace('/', '-');
        if (t.matches("\\d{6}")) {
            t = t.substring(0, 4) + "-" + t.substring(4);
        }
        try {
            return YearMonth.parse(t);
        } catch (DateTimeParseException e) {
            throw new InvalidInputException("월 형식이 올바르지 않습니다. 예) 2026-12 : '" + text + "'");
        }
    }
}
