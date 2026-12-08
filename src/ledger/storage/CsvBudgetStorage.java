package ledger.storage;

import ledger.exception.StorageException;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * 월별 예산을 CSV 파일로 저장/불러오기 한다.
 * 형식: month,budget  (예: 2026-12,500000)
 */
public class CsvBudgetStorage implements DataStorage<Map<YearMonth, Long>> {

    static final String HEADER = "month,budget";

    private final Path file;
    private final List<String> warnings = new ArrayList<>();

    public CsvBudgetStorage(Path file) {
        this.file = file;
    }

    @Override
    public Map<YearMonth, Long> load() throws StorageException {
        warnings.clear();
        Map<YearMonth, Long> result = new TreeMap<>();
        if (!Files.exists(file)) {
            return result;
        }
        List<String> lines = CsvUtil.readLines(file);
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            if (line.isBlank() || (i == 0 && line.startsWith("month,"))) {
                continue;
            }
            try {
                List<String> f = CsvUtil.parseLine(line);
                if (f.size() != 2) {
                    throw new IllegalArgumentException("항목 수가 2개가 아님");
                }
                long budget = Long.parseLong(f.get(1).trim());
                if (budget <= 0) {
                    throw new IllegalArgumentException("예산은 양수여야 함");
                }
                result.put(YearMonth.parse(f.get(0).trim()), budget);
            } catch (IllegalArgumentException | DateTimeParseException e) {
                warnings.add("예산 파일 " + (i + 1) + "번째 줄 형식 오류 → 건너뜀 (" + e.getMessage() + ")");
            }
        }
        return result;
    }

    @Override
    public void save(Map<YearMonth, Long> data) throws StorageException {
        List<String> lines = new ArrayList<>();
        lines.add(HEADER);
        new TreeMap<>(data).forEach((month, budget) ->
                lines.add(CsvUtil.join(month.toString(), String.valueOf(budget))));
        CsvUtil.writeLinesSafely(file, lines);
    }

    @Override
    public List<String> getWarnings() {
        return new ArrayList<>(warnings);
    }
}
