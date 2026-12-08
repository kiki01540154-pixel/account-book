package ledger.storage;

import ledger.exception.StorageException;
import ledger.model.Transaction;
import ledger.model.TransactionType;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 거래 내역을 CSV 파일로 저장/불러오기 한다.
 * 형식: id,date,type,category,amount,memo
 */
public class CsvTransactionStorage implements DataStorage<List<Transaction>> {

    static final String HEADER = "id,date,type,category,amount,memo";

    private final Path file;
    private final List<String> warnings = new ArrayList<>();

    public CsvTransactionStorage(Path file) {
        this.file = file;
    }

    @Override
    public List<Transaction> load() throws StorageException {
        warnings.clear();
        List<Transaction> result = new ArrayList<>();
        if (!Files.exists(file)) {
            return result;   // 처음 실행: 빈 가계부
        }
        Set<Integer> seenIds = new HashSet<>();
        List<String> lines = CsvUtil.readLines(file);
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            int lineNo = i + 1;
            if (line.isBlank() || (i == 0 && line.startsWith("id,"))) {
                continue;   // 빈 줄, 헤더 건너뛰기
            }
            try {
                Transaction t = parse(line);
                if (!seenIds.add(t.getId())) {
                    warnings.add(lineNo + "번째 줄: 중복 ID " + t.getId() + " → 건너뜀");
                    continue;
                }
                result.add(t);
            } catch (IllegalArgumentException | DateTimeParseException e) {
                // 한 줄이 잘못되어도 나머지 데이터는 살린다.
                warnings.add(lineNo + "번째 줄 형식 오류 → 건너뜀 (" + e.getMessage() + ")");
            }
        }
        return result;
    }

    private Transaction parse(String line) {
        List<String> f = CsvUtil.parseLine(line);
        if (f.size() != 6) {
            throw new IllegalArgumentException("항목 수가 6개가 아님(" + f.size() + "개)");
        }
        int id = Integer.parseInt(f.get(0).trim());
        LocalDate date = LocalDate.parse(f.get(1).trim());
        TransactionType type = TransactionType.from(f.get(2));
        String category = f.get(3);
        long amount = Long.parseLong(f.get(4).trim());
        String memo = f.get(5);
        return Transaction.of(type, id, date, category, amount, memo);
    }

    @Override
    public void save(List<Transaction> data) throws StorageException {
        List<String> lines = new ArrayList<>();
        lines.add(HEADER);
        for (Transaction t : data) {
            lines.add(CsvUtil.join(
                    String.valueOf(t.getId()),
                    t.getDate().toString(),
                    t.getType().name(),
                    t.getCategory(),
                    String.valueOf(t.getAmount()),
                    t.getMemo()));
        }
        CsvUtil.writeLinesSafely(file, lines);
    }

    @Override
    public List<String> getWarnings() {
        return new ArrayList<>(warnings);
    }

    public Path getFile() {
        return file;
    }
}
