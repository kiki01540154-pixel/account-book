package ledger.storage;

import ledger.exception.StorageException;

import java.util.List;

/**
 * 데이터를 파일 등에 저장하고 불러오는 기능의 공통 인터페이스.
 * 제네릭 T 로 저장할 데이터의 형태(거래 목록, 예산 맵 등)를 지정한다.
 */
public interface DataStorage<T> {

    /** 저장된 데이터를 불러온다. 파일이 없으면 빈 데이터를 반환한다. */
    T load() throws StorageException;

    /** 데이터를 저장한다. */
    void save(T data) throws StorageException;

    /** 마지막 load() 때 건너뛴 잘못된 줄에 대한 경고 메시지. */
    List<String> getWarnings();
}
