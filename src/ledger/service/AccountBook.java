package ledger.service;

import ledger.exception.TransactionNotFoundException;
import ledger.model.Transaction;
import ledger.model.TransactionType;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * 가계부의 핵심 로직(추가·조회·수정·삭제·검색·통계·예산)을 담당하는 클래스.
 * 화면 입출력이나 파일 처리와는 분리되어 있어 단독으로 테스트할 수 있다.
 */
public class AccountBook {

    private static final List<String> DEFAULT_INCOME_CATEGORIES =
            List.of("급여", "용돈", "아르바이트", "기타수입");
    private static final List<String> DEFAULT_EXPENSE_CATEGORIES =
            List.of("식비", "교통", "주거", "통신", "쇼핑", "문화", "교육", "의료", "기타지출");

    /** 전체 거래 내역 */
    private final List<Transaction> transactions = new ArrayList<>();
    /** 월별 예산 (예: 2026-12 → 500000) */
    private final Map<YearMonth, Long> budgets = new HashMap<>();
    /** 종류별 카테고리 목록 (중복 없이, 입력 순서 유지) */
    private final Map<TransactionType, Set<String>> categories = new EnumMap<>(TransactionType.class);

    private int nextId = 1;

    public AccountBook() {
        categories.put(TransactionType.INCOME, new LinkedHashSet<>(DEFAULT_INCOME_CATEGORIES));
        categories.put(TransactionType.EXPENSE, new LinkedHashSet<>(DEFAULT_EXPENSE_CATEGORIES));
    }

    // =====================================================================
    // 데이터 불러오기 (파일에서 읽은 데이터를 장부에 채움)
    // =====================================================================

    /** 기존 내역을 모두 지우고 주어진 내역으로 채운다. 다음 ID는 최대 ID + 1. */
    public void loadTransactions(Collection<Transaction> loaded) {
        transactions.clear();
        nextId = 1;
        for (Transaction t : loaded) {
            transactions.add(t);
            categories.get(t.getType()).add(t.getCategory());
            nextId = Math.max(nextId, t.getId() + 1);
        }
    }

    public void loadBudgets(Map<YearMonth, Long> loaded) {
        budgets.clear();
        budgets.putAll(loaded);
    }

    // =====================================================================
    // 기능 1~4: 추가 / 조회 / 수정 / 삭제 (CRUD)
    // =====================================================================

    public Transaction add(TransactionType type, LocalDate date, String category,
                           long amount, String memo) {
        Transaction t = Transaction.of(type, nextId, date, category, amount, memo);
        transactions.add(t);
        categories.get(type).add(t.getCategory());
        nextId++;
        return t;
    }

    public Transaction findById(int id) throws TransactionNotFoundException {
        for (Transaction t : transactions) {
            if (t.getId() == id) {
                return t;
            }
        }
        throw new TransactionNotFoundException(id);
    }

    /** 정렬 기준에 따라 전체 내역을 반환한다. (원본 보호를 위해 복사본) */
    public List<Transaction> getAll(SortOption sort) {
        List<Transaction> copy = new ArrayList<>(transactions);
        copy.sort(sort.getComparator());
        return copy;
    }

    /**
     * 내역을 수정한다. null 인 인자는 "변경하지 않음"을 뜻한다.
     * 유효하지 않은 값이면 IllegalArgumentException 이 발생하고 내역은 바뀌지 않는다.
     */
    public Transaction update(int id, LocalDate date, String category, Long amount, String memo)
            throws TransactionNotFoundException {
        Transaction t = findById(id);
        // 먼저 모든 값을 검증한 뒤 적용 → 일부만 바뀌는 상황 방지
        if (category != null && category.isBlank()) {
            throw new IllegalArgumentException("카테고리는 비어 있을 수 없습니다.");
        }
        if (amount != null && amount <= 0) {
            throw new IllegalArgumentException("금액은 0보다 커야 합니다.");
        }
        if (date != null) t.setDate(date);
        if (category != null) {
            t.setCategory(category);
            categories.get(t.getType()).add(t.getCategory());
        }
        if (amount != null) t.setAmount(amount);
        if (memo != null) t.setMemo(memo);
        return t;
    }

    public Transaction delete(int id) throws TransactionNotFoundException {
        Transaction t = findById(id);
        transactions.remove(t);
        return t;
    }

    public int size() {
        return transactions.size();
    }

    // =====================================================================
    // 기능 5: 검색
    // =====================================================================

    /** 카테고리 이름이 정확히 일치하는 내역 (대소문자 무시). */
    public List<Transaction> searchByCategory(String category) {
        String key = category.trim();
        return transactions.stream()
                .filter(t -> t.getCategory().equalsIgnoreCase(key))
                .sorted()
                .collect(Collectors.toList());
    }

    /** 카테고리 또는 메모에 키워드가 포함된 내역. */
    public List<Transaction> searchByKeyword(String keyword) {
        String key = keyword.trim().toLowerCase();
        return transactions.stream()
                .filter(t -> t.getMemo().toLowerCase().contains(key)
                        || t.getCategory().toLowerCase().contains(key))
                .sorted()
                .collect(Collectors.toList());
    }

    /** from ~ to (양 끝 포함) 기간의 내역. */
    public List<Transaction> searchByPeriod(LocalDate from, LocalDate to) {
        if (from.isAfter(to)) {
            throw new IllegalArgumentException("시작일이 종료일보다 늦습니다.");
        }
        return transactions.stream()
                .filter(t -> !t.getDate().isBefore(from) && !t.getDate().isAfter(to))
                .sorted()
                .collect(Collectors.toList());
    }

    // =====================================================================
    // 기능 6~7: 월별 합계 · 통계
    // =====================================================================

    public MonthlySummary getMonthlySummary(YearMonth month) {
        long income = 0;
        long expense = 0;
        int count = 0;
        for (Transaction t : transactions) {
            if (t.getYearMonth().equals(month)) {
                count++;
                if (t.getType() == TransactionType.INCOME) {
                    income += t.getAmount();
                } else {
                    expense += t.getAmount();
                }
            }
        }
        return new MonthlySummary(month, income, expense, count);
    }

    /** 내역이 있는 모든 달의 요약 (오래된 달부터). */
    public Map<YearMonth, MonthlySummary> getAllMonthlySummaries() {
        Map<YearMonth, MonthlySummary> result = new TreeMap<>();
        for (Transaction t : transactions) {
            result.computeIfAbsent(t.getYearMonth(), this::getMonthlySummary);
        }
        return result;
    }

    /** 해당 월, 해당 종류의 카테고리별 합계 (금액 큰 순). */
    public Map<String, Long> getCategoryTotals(YearMonth month, TransactionType type) {
        Map<String, Long> totals = new HashMap<>();
        for (Transaction t : transactions) {
            if (t.getType() == type && t.getYearMonth().equals(month)) {
                totals.merge(t.getCategory(), t.getAmount(), Long::sum);
            }
        }
        // 금액 내림차순으로 정렬한 LinkedHashMap 으로 반환
        return totals.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue,
                        (a, b) -> a, LinkedHashMap::new));
    }

    /** 전체 기간 잔액 (수입 합계 - 지출 합계). */
    public long getTotalBalance() {
        return transactions.stream().mapToLong(Transaction::getSignedAmount).sum();
    }

    // =====================================================================
    // 기능 8: 월 예산
    // =====================================================================

    public void setBudget(YearMonth month, long amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("예산은 0 이상이어야 합니다.");
        }
        if (amount == 0) {
            budgets.remove(month);   // 0 입력 = 예산 해제
        } else {
            budgets.put(month, amount);
        }
    }

    /** 예산이 없으면 null. */
    public Long getBudget(YearMonth month) {
        return budgets.get(month);
    }

    public Map<YearMonth, Long> getBudgets() {
        return Collections.unmodifiableMap(budgets);
    }

    // =====================================================================
    // 기타
    // =====================================================================

    public List<String> getCategories(TransactionType type) {
        return new ArrayList<>(categories.get(type));
    }
}
