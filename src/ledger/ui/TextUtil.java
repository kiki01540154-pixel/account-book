package ledger.ui;

/**
 * 콘솔 표 정렬용 도구.
 * 한글은 화면에서 영문보다 두 칸을 차지하므로 String.format 만으로는 줄이 맞지 않는다.
 */
public final class TextUtil {

    private TextUtil() {
    }

    /** 화면에 표시되는 폭 (한글 등 전각 문자는 2칸). */
    public static int displayWidth(String s) {
        int width = 0;
        for (int i = 0; i < s.length(); i++) {
            width += isWide(s.charAt(i)) ? 2 : 1;
        }
        return width;
    }

    private static boolean isWide(char c) {
        return (c >= 0x1100 && c <= 0x115F)      // 한글 자모
                || (c >= 0x2E80 && c <= 0xA4CF)  // CJK, 호환 자모
                || (c >= 0xAC00 && c <= 0xD7A3)  // 한글 음절
                || (c >= 0xF900 && c <= 0xFAFF)
                || (c >= 0xFF00 && c <= 0xFF60);
    }

    /** 왼쪽 정렬 + 폭 맞추기. 너무 길면 잘라서 '…' 표시. */
    public static String padRight(String s, int width) {
        String text = truncate(s, width);
        return text + " ".repeat(Math.max(0, width - displayWidth(text)));
    }

    /** 오른쪽 정렬 + 폭 맞추기. */
    public static String padLeft(String s, int width) {
        String text = truncate(s, width);
        return " ".repeat(Math.max(0, width - displayWidth(text))) + text;
    }

    private static String truncate(String s, int width) {
        if (displayWidth(s) <= width) {
            return s;
        }
        StringBuilder sb = new StringBuilder();
        int w = 0;
        for (char c : s.toCharArray()) {
            int cw = isWide(c) ? 2 : 1;
            if (w + cw > width - 1) break;
            sb.append(c);
            w += cw;
        }
        return sb.append('…').toString();
    }

    public static String won(long amount) {
        return String.format("%,d원", amount);
    }
}
