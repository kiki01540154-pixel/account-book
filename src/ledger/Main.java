    package ledger;

import ledger.service.AccountBook;
import ledger.storage.CsvBudgetStorage;
import ledger.storage.CsvTransactionStorage;
import ledger.ui.ConsoleUI;
import ledger.ui.InputHelper;

import java.io.Console;
import java.nio.charset.Charset;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Scanner;

/**
 * 프로그램 시작점.
 * 사용법: java -cp out ledger.Main [데이터폴더]   (기본: data)
 */
public class Main {

    public static void main(String[] args) {
        Path dataDir = Paths.get(args.length > 0 ? args[0] : "data");

        AccountBook book = new AccountBook();
        CsvTransactionStorage txStorage = new CsvTransactionStorage(dataDir.resolve("transactions.csv"));
        CsvBudgetStorage budgetStorage = new CsvBudgetStorage(dataDir.resolve("budgets.csv"));

        // Windows 콘솔에서 한글 입력이 깨지지 않도록 콘솔의 문자 인코딩을 사용한다.
        Console console = System.console();
        Charset inputCharset = (console != null) ? console.charset() : Charset.defaultCharset();
        Scanner scanner = new Scanner(System.in, inputCharset);

        System.out.println("데이터 폴더: " + dataDir.toAbsolutePath());
        new ConsoleUI(book, txStorage, budgetStorage, new InputHelper(scanner)).run();
    }
}
