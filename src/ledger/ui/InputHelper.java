package ledger.ui;

import ledger.exception.InvalidInputException;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Scanner;

/**
 * 콘솔에서 값을 입력받는 도우미.
 * 잘못 입력하면 오류 메시지를 보여 주고 올바른 값이 들어올 때까지 다시 묻는다.
 */
public class InputHelper {

    private final Scanner scanner;

    public InputHelper(Scanner scanner) {
        this.scanner = scanner;
    }

    /** 한 줄 입력. 입력 스트림이 끝나면(Ctrl+D/Ctrl+Z) NoSuchElementException. */
    public String readLine(String prompt) {
        System.out.print(prompt);
        return scanner.nextLine().trim();
    }

    public String readNonEmpty(String prompt) {
        while (true) {
            String s = readLine(prompt);
            if (!s.isEmpty()) {
                return s;
            }
            printError("값을 입력하세요.");
        }
    }

    public int readInt(String prompt, int min, int max) {
        while (true) {
            try {
                return InputParser.parseInt(readLine(prompt), min, max);
            } catch (InvalidInputException e) {
                printError(e.getMessage());
            }
        }
    }

    /** 금액 입력. allowEmpty 이면 빈 입력 시 null (수정 시 "변경 안 함"). */
    public Long readAmount(String prompt, boolean allowEmpty) {
        while (true) {
            String s = readLine(prompt);
            if (s.isEmpty() && allowEmpty) {
                return null;
            }
            try {
                return InputParser.parseAmount(s);
            } catch (InvalidInputException e) {
                printError(e.getMessage());
            }
        }
    }

    /** 날짜 입력. 빈 입력이면 defaultValue 반환 (defaultValue 가 null 이면 null). */
    public LocalDate readDate(String prompt, LocalDate defaultValue) {
        while (true) {
            String s = readLine(prompt);
            if (s.isEmpty()) {
                return defaultValue;
            }
            try {
                return InputParser.parseDate(s);
            } catch (InvalidInputException e) {
                printError(e.getMessage());
            }
        }
    }

    /** 반드시 날짜를 받아야 하는 경우. */
    public LocalDate readRequiredDate(String prompt) {
        while (true) {
            LocalDate d = readDate(prompt, null);
            if (d != null) {
                return d;
            }
            printError("날짜를 입력하세요.");
        }
    }

    /** 월 입력. 빈 입력이면 defaultValue. */
    public YearMonth readYearMonth(String prompt, YearMonth defaultValue) {
        while (true) {
            String s = readLine(prompt);
            if (s.isEmpty()) {
                return defaultValue;
            }
            try {
                return InputParser.parseYearMonth(s);
            } catch (InvalidInputException e) {
                printError(e.getMessage());
            }
        }
    }

    public boolean confirm(String prompt) {
        while (true) {
            String s = readLine(prompt + " (y/n): ").toLowerCase();
            if (s.equals("y") || s.equals("yes") || s.equals("ㅛ")) return true;
            if (s.equals("n") || s.equals("no") || s.equals("ㅜ")) return false;
            printError("y 또는 n 을 입력하세요.");
        }
    }

    public static void printError(String message) {
        System.out.println("  [!] " + message);
    }
}
