package ledger.storage;

import ledger.exception.StorageException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

/**
 * CSV 한 줄을 만들고 읽는 도구 클래스.
 * 메모에 쉼표(,)나 따옴표(")가 들어가도 깨지지 않도록 따옴표 처리를 한다.
 */
public final class CsvUtil {

    private CsvUtil() {
        // 인스턴스 생성 금지 (정적 메소드만 제공)
    }

    /** 필드 하나를 CSV 형식으로 변환. 쉼표/따옴표가 있으면 "..." 로 감싼다. */
    public static String escape(String field) {
        if (field == null) {
            return "";
        }
        if (field.contains(",") || field.contains("\"") || field.contains("\n")) {
            return "\"" + field.replace("\"", "\"\"") + "\"";
        }
        return field;
    }

    public static String join(String... fields) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < fields.length; i++) {
            if (i > 0) sb.append(',');
            sb.append(escape(fields[i]));
        }
        return sb.toString();
    }

    /** CSV 한 줄을 필드 목록으로 분리한다. */
    public static List<String> parseLine(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        cur.append('"');   // "" → "
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    cur.append(c);
                }
            } else if (c == '"') {
                inQuotes = true;
            } else if (c == ',') {
                fields.add(cur.toString());
                cur.setLength(0);
            } else {
                cur.append(c);
            }
        }
        fields.add(cur.toString());
        return fields;
    }

    /**
     * 여러 줄을 파일에 안전하게 쓴다.
     * 임시 파일에 먼저 쓴 뒤 교체하므로, 저장 도중 오류가 나도 기존 파일이 손상되지 않는다.
     */
    public static void writeLinesSafely(Path file, List<String> lines) throws StorageException {
        try {
            Path parent = file.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
            Files.write(tmp, lines, StandardCharsets.UTF_8);
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new StorageException("파일 저장 실패: " + file + " (" + e.getMessage() + ")", e);
        }
    }

    /** 파일의 모든 줄을 읽는다. UTF-8 BOM 이 있으면 제거한다. */
    public static List<String> readLines(Path file) throws StorageException {
        try {
            List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
            if (!lines.isEmpty() && lines.get(0).startsWith("﻿")) {
                lines.set(0, lines.get(0).substring(1));
            }
            return lines;
        } catch (IOException e) {
            throw new StorageException("파일 읽기 실패: " + file + " (" + e.getMessage() + ")", e);
        }
    }
}
