package ledger.exception;

/** 사용자 입력(금액, 날짜, 메뉴 번호 등)의 형식이 잘못되었을 때 발생한다. */
public class InvalidInputException extends Exception {

    public InvalidInputException(String message) {
        super(message);
    }
}
