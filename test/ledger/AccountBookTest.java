package ledger;

import ledger.exception.InvalidInputException;
import ledger.exception.TransactionNotFoundException;
import ledger.model.Expense;
import ledger.model.Income;
import ledger.model.Transaction;
import ledger.model.TransactionType;
import ledger.service.AccountBook;
import ledger.service.MonthlySummary;
import ledger.service.SortOption;
import ledger.storage.CsvBudgetStorage;
import ledger.storage.CsvTransactionStorage;
import ledger.storage.CsvUtil;
import ledger.ui.InputParser;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;

/**
 * 외부 라이브러리(JUnit) 없이 실행할 수 있는 간단한 자동 테스트.
 * 실행: java -cp out ledger.AccountBookTest
 */
public class AccountBookTest {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) throws Exception {
        System.out.println("=== 가계부 자동 테스트 ===");

        test("1. 내역 추가 및 ID 자동 증가", () -> {
            AccountBook b = sample();
            check(b.size() == 4, "4건이어야 함");
            Transaction t = b.add(TransactionType.EXPENSE, d("2026-12-10"), "식비", 5000, "");
            check(t.getId() == 5, "새 ID는 5");
            check(t instanceof Expense, "지출은 Expense 객체");
        });

        test("2. 수입/지출 부호와 잔액", () -> {
            AccountBook b = sample();
            check(b.getTotalBalance() == 2_500_000 + 300_000 - 12_000 - 55_000, "잔액 계산");
            check(new Income(1, d("2026-12-01"), "급여", 100, "").getSignedAmount() == 100, "수입 +");
            check(new Expense(1, d("2026-12-01"), "식비", 100, "").getSignedAmount() == -100, "지출 -");
        });

        test("3. 정렬 (날짜/금액)", () -> {
            AccountBook b = sample();
            List<Transaction> byAmount = b.getAll(SortOption.AMOUNT_DESC);
            check(byAmount.get(0).getAmount() == 2_500_000, "금액 큰 순 첫 번째");
            List<Transaction> byDateDesc = b.getAll(SortOption.DATE_DESC);
            check(byDateDesc.get(0).getDate().equals(d("2026-12-05")), "최신 날짜 첫 번째");
        });

        test("4. 수정 - 일부 항목만 변경", () -> {
            AccountBook b = sample();
            b.update(2, null, "교통", 15_000L, null);
            Transaction t = b.findById(2);
            check(t.getCategory().equals("교통") && t.getAmount() == 15_000, "카테고리·금액 변경");
            check(t.getMemo().equals("점심, 친구와"), "메모는 그대로");
        });

        test("5. 수정 - 잘못된 금액이면 아무것도 바뀌지 않음", () -> {
            AccountBook b = sample();
            expectThrows(IllegalArgumentException.class,
                    () -> b.update(2, d("2026-01-01"), null, -5L, null));
            check(b.findById(2).getDate().equals(d("2026-12-03")), "날짜가 바뀌면 안 됨");
        });

        test("6. 삭제 및 없는 ID 예외", () -> {
            AccountBook b = sample();
            b.delete(1);
            check(b.size() == 3, "3건 남음");
            expectThrows(TransactionNotFoundException.class, () -> b.findById(1));
            expectThrows(TransactionNotFoundException.class, () -> b.delete(999));
        });

        test("7. 검색 (카테고리/키워드/기간)", () -> {
            AccountBook b = sample();
            check(b.searchByCategory("식비").size() == 1, "카테고리 식비 1건");
            check(b.searchByKeyword("친구").size() == 1, "키워드 '친구' 1건");
            check(b.searchByPeriod(d("2026-11-01"), d("2026-11-30")).size() == 1, "11월 1건");
            expectThrows(IllegalArgumentException.class,
                    () -> b.searchByPeriod(d("2026-12-31"), d("2026-12-01")));
        });

        test("8. 월별 합계", () -> {
            AccountBook b = sample();
            MonthlySummary s = b.getMonthlySummary(YearMonth.of(2026, 12));
            check(s.getTotalIncome() == 2_500_000, "12월 수입");
            check(s.getTotalExpense() == 67_000, "12월 지출");
            check(s.getBalance() == 2_433_000, "12월 잔액");
            check(b.getMonthlySummary(YearMonth.of(2020, 1)).getCount() == 0, "내역 없는 달");
            check(b.getAllMonthlySummaries().size() == 2, "11월, 12월 두 달");
        });

        test("9. 카테고리별 합계 (금액 큰 순)", () -> {
            AccountBook b = sample();
            b.add(TransactionType.EXPENSE, d("2026-12-06"), "식비", 8_000, "");
            Map<String, Long> m = b.getCategoryTotals(YearMonth.of(2026, 12), TransactionType.EXPENSE);
            check(m.get("식비") == 20_000, "식비 합계 20,000");
            check(m.keySet().iterator().next().equals("쇼핑"), "가장 큰 항목은 쇼핑");
        });

        test("10. 예산 설정/해제와 음수 예외", () -> {
            AccountBook b = sample();
            YearMonth dec = YearMonth.of(2026, 12);
            b.setBudget(dec, 50_000);
            check(b.getBudget(dec) == 50_000, "예산 저장");
            b.setBudget(dec, 0);
            check(b.getBudget(dec) == null, "0 이면 해제");
            expectThrows(IllegalArgumentException.class, () -> b.setBudget(dec, -1));
        });

        test("11. 잘못된 객체 생성 차단", () -> {
            expectThrows(IllegalArgumentException.class,
                    () -> new Expense(1, d("2026-12-01"), "식비", 0, ""));
            expectThrows(IllegalArgumentException.class,
                    () -> new Expense(1, d("2026-12-01"), "  ", 100, ""));
            expectThrows(IllegalArgumentException.class,
                    () -> new Expense(1, null, "식비", 100, ""));
        });

        test("12. 입력 파싱 - 정상", () -> {
            check(InputParser.parseAmount("15,000원") == 15_000, "쉼표·원 허용");
            check(InputParser.parseDate("2026.12.07").equals(d("2026-12-07")), "점 구분 날짜");
            check(InputParser.parseDate("20261207").equals(d("2026-12-07")), "8자리 날짜");
            check(InputParser.parseYearMonth("202612").equals(YearMonth.of(2026, 12)), "6자리 월");
            check(InputParser.parseInt(" 3 ", 0, 8) == 3, "공백 포함 숫자");
        });

        test("13. 입력 파싱 - 오류", () -> {
            expectThrows(InvalidInputException.class, () -> InputParser.parseAmount("abc"));
            expectThrows(InvalidInputException.class, () -> InputParser.parseAmount("-500"));
            expectThrows(InvalidInputException.class, () -> InputParser.parseAmount("0"));
            expectThrows(InvalidInputException.class, () -> InputParser.parseAmount("9999999999999"));
            expectThrows(InvalidInputException.class, () -> InputParser.parseDate("2026-13-40"));
            expectThrows(InvalidInputException.class, () -> InputParser.parseYearMonth("12월"));
            expectThrows(InvalidInputException.class, () -> InputParser.parseInt("9", 0, 8));
            expectThrows(InvalidInputException.class, () -> InputParser.parseInt("하나", 0, 8));
        });

        test("14. CSV 따옴표 처리", () -> {
            String line = CsvUtil.join("1", "메모, 쉼표", "따옴표\"포함");
            List<String> f = CsvUtil.parseLine(line);
            check(f.size() == 3, "필드 3개");
            check(f.get(1).equals("메모, 쉼표") && f.get(2).equals("따옴표\"포함"), "원래 값 복원");
        });

        test("15. 파일 저장 → 다시 불러오기", () -> {
            Path dir = Files.createTempDirectory("ledger-test");
            try {
                AccountBook b = sample();
                b.setBudget(YearMonth.of(2026, 12), 500_000);
                CsvTransactionStorage ts = new CsvTransactionStorage(dir.resolve("transactions.csv"));
                CsvBudgetStorage bs = new CsvBudgetStorage(dir.resolve("budgets.csv"));
                ts.save(b.getAll(SortOption.DATE_ASC));
                bs.save(b.getBudgets());

                AccountBook loaded = new AccountBook();
                loaded.loadTransactions(ts.load());
                loaded.loadBudgets(bs.load());
                check(loaded.size() == 4, "4건 복원");
                check(loaded.findById(2).getMemo().equals("점심, 친구와"), "쉼표 메모 복원");
                check(loaded.getTotalBalance() == b.getTotalBalance(), "잔액 동일");
                check(loaded.getBudget(YearMonth.of(2026, 12)) == 500_000, "예산 복원");
                check(loaded.add(TransactionType.INCOME, d("2026-12-20"), "용돈", 1, "").getId() == 5,
                        "불러온 뒤 다음 ID는 5");
            } finally {
                deleteDir(dir);
            }
        });

        test("16. 손상된 파일 - 잘못된 줄만 건너뜀", () -> {
            Path dir = Files.createTempDirectory("ledger-test");
            try {
                Path f = dir.resolve("transactions.csv");
                Files.write(f, List.of(
                        "id,date,type,category,amount,memo",
                        "1,2026-12-01,INCOME,급여,1000,정상",
                        "2,2026-99-01,EXPENSE,식비,500,날짜오류",
                        "3,2026-12-02,EXPENSE,식비,abc,금액오류",
                        "4,2026-12-02,UNKNOWN,식비,500,종류오류",
                        "이상한 줄",
                        "1,2026-12-03,EXPENSE,식비,500,중복ID",
                        "",
                        "7,2026-12-04,지출,식비,700,한글 종류도 허용"), StandardCharsets.UTF_8);
                CsvTransactionStorage ts = new CsvTransactionStorage(f);
                List<Transaction> list = ts.load();
                check(list.size() == 2, "정상 2건만 로드 (실제 " + list.size() + ")");
                check(ts.getWarnings().size() == 5, "경고 5개 (실제 " + ts.getWarnings().size() + ")");
            } finally {
                deleteDir(dir);
            }
        });

        test("17. 파일이 없으면 빈 가계부", () -> {
            Path dir = Files.createTempDirectory("ledger-test");
            try {
                check(new CsvTransactionStorage(dir.resolve("none.csv")).load().isEmpty(), "빈 목록");
                check(new CsvBudgetStorage(dir.resolve("none.csv")).load().isEmpty(), "빈 예산");
            } finally {
                deleteDir(dir);
            }
        });

        System.out.println("==========================");
        System.out.printf("결과: 통과 %d / 실패 %d%n", passed, failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    // ---------------- 테스트용 도구 ----------------

    private static AccountBook sample() {
        AccountBook b = new AccountBook();
        b.add(TransactionType.INCOME, d("2026-12-01"), "급여", 2_500_000, "12월 월급");
        b.add(TransactionType.EXPENSE, d("2026-12-03"), "식비", 12_000, "점심, 친구와");
        b.add(TransactionType.EXPENSE, d("2026-12-05"), "쇼핑", 55_000, "겨울 장갑");
        b.add(TransactionType.INCOME, d("2026-11-20"), "아르바이트", 300_000, "");
        return b;
    }

    private static LocalDate d(String s) {
        return LocalDate.parse(s);
    }

    interface TestBody {
        void run() throws Exception;
    }

    private static void test(String name, TestBody body) {
        try {
            body.run();
            passed++;
            System.out.println("[PASS] " + name);
        } catch (Throwable e) {
            failed++;
            System.out.println("[FAIL] " + name + " → " + e.getMessage());
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void expectThrows(Class<? extends Throwable> type, TestBody body) {
        try {
            body.run();
        } catch (Throwable e) {
            if (type.isInstance(e)) {
                return;
            }
            throw new AssertionError(type.getSimpleName() + " 예상, 실제 " + e.getClass().getSimpleName());
        }
        throw new AssertionError(type.getSimpleName() + " 가 발생해야 함");
    }

    private static void deleteDir(Path dir) throws Exception {
        try (var walk = Files.walk(dir)) {
            walk.sorted((a, b) -> b.compareTo(a)).forEach(p -> p.toFile().delete());
        }
    }
}
