package ledger.ui;

import ledger.exception.InvalidInputException;
import ledger.exception.StorageException;
import ledger.exception.TransactionNotFoundException;
import ledger.model.Transaction;
import ledger.model.TransactionType;
import ledger.service.AccountBook;
import ledger.service.MonthlySummary;
import ledger.service.SortOption;
import ledger.storage.DataStorage;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

import static ledger.ui.TextUtil.padLeft;
import static ledger.ui.TextUtil.padRight;
import static ledger.ui.TextUtil.won;

/**
 * 콘솔 메뉴 화면. 사용자 입력을 받아 AccountBook 의 기능을 호출하고 결과를 출력한다.
 * 데이터가 바뀔 때마다 자동으로 파일에 저장한다.
 */
public class ConsoleUI {

    private static final String LINE = "─".repeat(66);
    private static final int BAR_WIDTH = 20;

    private final AccountBook book;
    private final DataStorage<List<Transaction>> transactionStorage;
    private final DataStorage<Map<YearMonth, Long>> budgetStorage;
    private final InputHelper in;

    public ConsoleUI(AccountBook book,
                     DataStorage<List<Transaction>> transactionStorage,
                     DataStorage<Map<YearMonth, Long>> budgetStorage,
                     InputHelper in) {
        this.book = book;
        this.transactionStorage = transactionStorage;
        this.budgetStorage = budgetStorage;
        this.in = in;
    }

    // =====================================================================
    // 시작 / 메인 루프
    // =====================================================================

    public void run() {
        loadData();
        boolean running = true;
        while (running) {
            printMenu();
            try {
                int choice = in.readInt("메뉴 선택 > ", 0, 8);
                System.out.println();
                switch (choice) {
                    case 1: addTransaction(); break;
                    case 2: listTransactions(); break;
                    case 3: editTransaction(); break;
                    case 4: deleteTransaction(); break;
                    case 5: searchTransactions(); break;
                    case 6: showMonthlySummary(); break;
                    case 7: showCategoryAnalysis(); break;
                    case 8: setBudget(); break;
                    case 0: running = false; break;
                    default: break;
                }
            } catch (NoSuchElementException e) {
                // 입력 스트림 종료 (Ctrl+D / Ctrl+Z) → 저장 후 종료
                System.out.println();
                running = false;
            } catch (RuntimeException e) {
                // 예상하지 못한 오류가 나도 프로그램이 꺼지지 않도록 처리
                InputHelper.printError("처리 중 오류가 발생했습니다: " + e.getMessage());
            }
        }
        saveAll();
        System.out.println("가계부를 저장하고 종료합니다. 안녕히 가세요!");
    }

    private void printMenu() {
        System.out.println();
        System.out.println("╔══════════════ 개인 가계부 ══════════════╗");
        System.out.printf("  내역 %d건 | 전체 잔액 %s%n", book.size(), won(book.getTotalBalance()));
        System.out.println("  1. 내역 추가        2. 전체 내역 조회");
        System.out.println("  3. 내역 수정        4. 내역 삭제");
        System.out.println("  5. 내역 검색        6. 월별 합계·통계");
        System.out.println("  7. 카테고리 분석    8. 월 예산 설정");
        System.out.println("  0. 저장 후 종료");
        System.out.println("╚═════════════════════════════════════════╝");
    }

    // =====================================================================
    // 파일 입출력
    // =====================================================================

    private void loadData() {
        try {
            book.loadTransactions(transactionStorage.load());
            transactionStorage.getWarnings().forEach(InputHelper::printError);
        } catch (StorageException e) {
            InputHelper.printError(e.getMessage());
            InputHelper.printError("빈 가계부로 시작합니다.");
        }
        try {
            book.loadBudgets(budgetStorage.load());
            budgetStorage.getWarnings().forEach(InputHelper::printError);
        } catch (StorageException e) {
            InputHelper.printError(e.getMessage());
        }
        System.out.println("데이터 불러오기 완료: 내역 " + book.size() + "건");
    }

    /** 저장 실패 시에도 프로그램은 계속 동작한다 (메모리의 데이터는 유지). */
    private void saveAll() {
        try {
            transactionStorage.save(book.getAll(SortOption.DATE_ASC));
            budgetStorage.save(book.getBudgets());
        } catch (StorageException e) {
            InputHelper.printError(e.getMessage());
            InputHelper.printError("데이터가 저장되지 않았습니다. 파일 권한/경로를 확인하세요.");
        }
    }

    // =====================================================================
    // 1. 추가
    // =====================================================================

    private void addTransaction() {
        System.out.println("[내역 추가]");
        TransactionType type = readType();
        LocalDate date = in.readDate("날짜 (예: 2026-12-07, Enter=오늘): ", LocalDate.now());
        String category = readCategory(type, false);
        long amount = in.readAmount("금액: ", false);
        String memo = in.readLine("메모 (선택): ");

        Transaction t = book.add(type, date, category, amount, memo);
        saveAll();
        System.out.println("  ✔ 추가되었습니다: " + t);
        warnIfOverBudget(t.getYearMonth());
    }

    private TransactionType readType() {
        int n = in.readInt("종류 (1: 수입, 2: 지출): ", 1, 2);
        return (n == 1) ? TransactionType.INCOME : TransactionType.EXPENSE;
    }

    /**
     * 기존 카테고리를 번호로 고르거나 새 이름을 입력한다.
     * allowEmpty 이면 빈 입력 시 null (수정 시 "변경 안 함").
     */
    private String readCategory(TransactionType type, boolean allowEmpty) {
        List<String> list = book.getCategories(type);
        StringBuilder sb = new StringBuilder("  카테고리: ");
        for (int i = 0; i < list.size(); i++) {
            sb.append(i + 1).append(".").append(list.get(i)).append("  ");
        }
        System.out.println(sb.toString().trim());
        while (true) {
            String s = in.readLine(allowEmpty
                    ? "카테고리 번호 또는 새 이름 (Enter=변경 안 함): "
                    : "카테고리 번호 또는 새 이름: ");
            if (s.isEmpty()) {
                if (allowEmpty) return null;
                InputHelper.printError("카테고리를 입력하세요.");
                continue;
            }
            if (s.matches("\\d+")) {
                int idx = Integer.parseInt(s);
                if (idx >= 1 && idx <= list.size()) {
                    return list.get(idx - 1);
                }
                InputHelper.printError("1 ~ " + list.size() + " 사이 번호를 입력하세요.");
                continue;
            }
            if (s.contains(",")) {
                InputHelper.printError("카테고리 이름에는 쉼표(,)를 쓸 수 없습니다.");
                continue;
            }
            return s;   // 새 카테고리
        }
    }

    // =====================================================================
    // 2. 조회
    // =====================================================================

    private void listTransactions() {
        System.out.println("[전체 내역 조회]");
        if (book.size() == 0) {
            System.out.println("  등록된 내역이 없습니다.");
            return;
        }
        SortOption[] options = SortOption.values();
        for (int i = 0; i < options.length; i++) {
            System.out.printf("  %d. %s%n", i + 1, options[i].getLabel());
        }
        int n = in.readInt("정렬 기준: ", 1, options.length);
        printTable(book.getAll(options[n - 1]));
    }

    private void printTable(List<Transaction> list) {
        if (list.isEmpty()) {
            System.out.println("  해당하는 내역이 없습니다.");
            return;
        }
        System.out.println(LINE);
        System.out.println(padRight("ID", 5) + padRight("날짜", 12) + padRight("구분", 6)
                + padRight("카테고리", 12) + padLeft("금액", 14) + "  메모");
        System.out.println(LINE);
        long income = 0;
        long expense = 0;
        for (Transaction t : list) {
            String sign = t.getType() == TransactionType.INCOME ? "+" : "-";
            System.out.println(padRight(String.valueOf(t.getId()), 5)
                    + padRight(t.getDate().toString(), 12)
                    + padRight(t.getType().getLabel(), 6)
                    + padRight(t.getCategory(), 12)
                    + padLeft(sign + won(t.getAmount()), 14)
                    + "  " + padRight(t.getMemo(), 22));
            if (t.getType() == TransactionType.INCOME) income += t.getAmount();
            else expense += t.getAmount();
        }
        System.out.println(LINE);
        System.out.printf("  %d건 | 수입 %s | 지출 %s | 합계 %s%n",
                list.size(), won(income), won(expense), won(income - expense));
    }

    // =====================================================================
    // 3. 수정
    // =====================================================================

    private void editTransaction() {
        System.out.println("[내역 수정]  (Enter 를 누르면 기존 값 유지)");
        int id = in.readInt("수정할 ID: ", 1, Integer.MAX_VALUE);
        try {
            Transaction t = book.findById(id);
            System.out.println("  현재: " + t);
            LocalDate date = in.readDate("새 날짜 [" + t.getDate() + "]: ", null);
            String category = readCategory(t.getType(), true);
            Long amount = in.readAmount("새 금액 [" + won(t.getAmount()) + "]: ", true);
            String memo = in.readLine("새 메모 [" + t.getMemo() + "] (지우려면 '-'): ");
            String newMemo = memo.isEmpty() ? null : (memo.equals("-") ? "" : memo);

            book.update(id, date, category, amount, newMemo);
            saveAll();
            System.out.println("  ✔ 수정되었습니다: " + t);
            warnIfOverBudget(t.getYearMonth());
        } catch (TransactionNotFoundException e) {
            InputHelper.printError(e.getMessage());
        } catch (IllegalArgumentException e) {
            InputHelper.printError("수정 실패: " + e.getMessage());
        }
    }

    // =====================================================================
    // 4. 삭제
    // =====================================================================

    private void deleteTransaction() {
        System.out.println("[내역 삭제]");
        int id = in.readInt("삭제할 ID: ", 1, Integer.MAX_VALUE);
        try {
            Transaction t = book.findById(id);
            System.out.println("  대상: " + t);
            if (in.confirm("정말 삭제할까요?")) {
                book.delete(id);
                saveAll();
                System.out.println("  ✔ 삭제되었습니다.");
            } else {
                System.out.println("  삭제를 취소했습니다.");
            }
        } catch (TransactionNotFoundException e) {
            InputHelper.printError(e.getMessage());
        }
    }

    // =====================================================================
    // 5. 검색
    // =====================================================================

    private void searchTransactions() {
        System.out.println("[내역 검색]");
        System.out.println("  1. 카테고리로 검색  2. 키워드(메모·카테고리)로 검색  3. 기간으로 검색");
        int n = in.readInt("검색 방법: ", 1, 3);
        List<Transaction> result;
        switch (n) {
            case 1:
                System.out.println("  수입 카테고리: " + book.getCategories(TransactionType.INCOME));
                System.out.println("  지출 카테고리: " + book.getCategories(TransactionType.EXPENSE));
                result = book.searchByCategory(in.readNonEmpty("카테고리 이름: "));
                break;
            case 2:
                result = book.searchByKeyword(in.readNonEmpty("키워드: "));
                break;
            default:
                LocalDate from = in.readRequiredDate("시작일 (예: 2026-12-01): ");
                LocalDate to = in.readDate("종료일 (Enter=오늘): ", LocalDate.now());
                if (from.isAfter(to)) {
                    InputHelper.printError("시작일이 종료일보다 늦습니다. 두 날짜를 바꿔서 검색합니다.");
                    LocalDate tmp = from;
                    from = to;
                    to = tmp;
                }
                result = book.searchByPeriod(from, to);
                break;
        }
        printTable(result);
    }

    // =====================================================================
    // 6. 월별 합계·통계
    // =====================================================================

    private void showMonthlySummary() {
        System.out.println("[월별 합계·통계]");
        YearMonth month = in.readYearMonth("조회할 월 (예: 2026-12, Enter=이번 달): ", YearMonth.now());
        MonthlySummary s = book.getMonthlySummary(month);

        System.out.println(LINE);
        System.out.printf("  %s 요약 (내역 %d건)%n", month, s.getCount());
        System.out.println("  총 수입 : " + padLeft(won(s.getTotalIncome()), 16));
        System.out.println("  총 지출 : " + padLeft(won(s.getTotalExpense()), 16));
        System.out.println("  잔    액: " + padLeft(won(s.getBalance()), 16));
        Long budget = book.getBudget(month);
        if (budget != null) {
            printBudgetStatus(budget, s.getTotalExpense());
        }

        Map<YearMonth, MonthlySummary> all = book.getAllMonthlySummaries();
        if (!all.isEmpty()) {
            System.out.println(LINE);
            System.out.println("  [월별 추이]");
            System.out.println("  " + padRight("월", 10) + padLeft("수입", 14)
                    + padLeft("지출", 14) + padLeft("잔액", 14));
            for (MonthlySummary m : all.values()) {
                System.out.println("  " + padRight(m.getMonth().toString(), 10)
                        + padLeft(won(m.getTotalIncome()), 14)
                        + padLeft(won(m.getTotalExpense()), 14)
                        + padLeft(won(m.getBalance()), 14));
            }
        }
        System.out.println(LINE);
    }

    private void printBudgetStatus(long budget, long expense) {
        int percent = (int) Math.round(expense * 100.0 / budget);
        System.out.printf("  예산 사용: %s / %s (%d%%) %s%n",
                won(expense), won(budget), percent, bar(Math.min(percent, 100), 100));
        if (expense > budget) {
            System.out.println("  ⚠ 예산을 " + won(expense - budget) + " 초과했습니다!");
        } else {
            System.out.println("  남은 예산: " + won(budget - expense));
        }
    }

    private void warnIfOverBudget(YearMonth month) {
        Long budget = book.getBudget(month);
        if (budget == null) return;
        long expense = book.getMonthlySummary(month).getTotalExpense();
        if (expense > budget) {
            System.out.println("  ⚠ " + month + " 지출이 예산(" + won(budget) + ")을 "
                    + won(expense - budget) + " 초과했습니다!");
        } else if (expense >= budget * 0.8) {
            System.out.println("  ⚠ " + month + " 예산의 80% 이상을 사용했습니다. (남은 예산 "
                    + won(budget - expense) + ")");
        }
    }

    // =====================================================================
    // 7. 카테고리 분석
    // =====================================================================

    private void showCategoryAnalysis() {
        System.out.println("[카테고리별 분석]");
        YearMonth month = in.readYearMonth("분석할 월 (예: 2026-12, Enter=이번 달): ", YearMonth.now());
        TransactionType type = readType();
        Map<String, Long> totals = book.getCategoryTotals(month, type);
        if (totals.isEmpty()) {
            System.out.println("  " + month + " " + type.getLabel() + " 내역이 없습니다.");
            return;
        }
        long sum = totals.values().stream().mapToLong(Long::longValue).sum();
        System.out.println(LINE);
        System.out.printf("  %s %s 카테고리별 합계 (총 %s)%n", month, type.getLabel(), won(sum));
        System.out.println(LINE);
        for (Map.Entry<String, Long> e : totals.entrySet()) {
            double ratio = e.getValue() * 100.0 / sum;
            System.out.println("  " + padRight(e.getKey(), 12)
                    + padLeft(won(e.getValue()), 14)
                    + padLeft(String.format("%.1f%%", ratio), 8) + "  "
                    + bar(ratio, 100));
        }
        System.out.println(LINE);
        String top = totals.keySet().iterator().next();
        System.out.println("  가장 큰 " + type.getLabel() + " 항목: " + top);
    }

    private static String bar(double value, double max) {
        int filled = (int) Math.round(value / max * BAR_WIDTH);
        return "■".repeat(filled) + "□".repeat(BAR_WIDTH - filled);
    }

    // =====================================================================
    // 8. 예산 설정
    // =====================================================================

    private void setBudget() {
        System.out.println("[월 예산 설정]");
        YearMonth month = in.readYearMonth("예산을 설정할 월 (Enter=이번 달): ", YearMonth.now());
        Long current = book.getBudget(month);
        System.out.println("  현재 예산: " + (current == null ? "없음" : won(current)));
        long amount = readBudgetAmount();
        book.setBudget(month, amount);
        saveAll();
        if (amount == 0) {
            System.out.println("  ✔ " + month + " 예산을 해제했습니다.");
        } else {
            System.out.println("  ✔ " + month + " 예산을 " + won(amount) + "으로 설정했습니다.");
            printBudgetStatus(amount, book.getMonthlySummary(month).getTotalExpense());
        }
    }

    /** 예산 금액 입력 (0 = 해제). 올바른 값이 들어올 때까지 다시 묻는다. */
    private long readBudgetAmount() {
        while (true) {
            String s = in.readLine("새 예산 금액 (0 입력 시 예산 해제): ");
            if (s.replace(",", "").replace("원", "").trim().equals("0")) {
                return 0;
            }
            try {
                return InputParser.parseAmount(s);
            } catch (InvalidInputException e) {
                InputHelper.printError(e.getMessage());
            }
        }
    }
}
