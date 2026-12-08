package ledger.exception;

/** 존재하지 않는 거래 ID를 조회/수정/삭제하려 할 때 발생한다. */
public class TransactionNotFoundException extends Exception {

    public TransactionNotFoundException(int id) {
        super("ID " + id + "번 내역을 찾을 수 없습니다.");
    }
}
