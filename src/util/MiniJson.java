package util;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Parser dan penulis JSON sederhana tanpa pustaka tambahan.
 * Dipakai untuk penyimpanan lokal transaksi, antrean kirim,
 * katalog barang, dan data server simulasi.
 */
public final class MiniJson {

    private final String src;
    private int pos;

    private MiniJson(String src) {
        this.src = src;
    }

    public static Map<String, Object> parseObject(String json) {
        MiniJson p = new MiniJson(json);

        Object value = p.readValue();

        if (!(value instanceof Map)) {
            throw new IllegalArgumentException(
                "JSON harus berupa objek: " + json
            );
        }

        @SuppressWarnings("unchecked")
        Map<String, Object> hasil = (Map<String, Object>) value;

        return hasil;
    }

    public static List<Object> parseArray(String json) {
        MiniJson p = new MiniJson(json);

        Object value = p.readValue();

        if (!(value instanceof List)) {
            throw new IllegalArgumentException(
                "JSON harus berupa array: " + json
            );
        }

        @SuppressWarnings("unchecked")
        List<Object> hasil = (List<Object>) value;

        return hasil;
    }

    /** Membungkus teks menjadi string JSON yang aman. */
    public static String str(String teks) {

        if (teks == null) {
            return "null";
        }

        StringBuilder sb = new StringBuilder("\"");

        for (int i = 0; i < teks.length(); i++) {
            char c = teks.charAt(i);

            switch (c) {
                case '"':
                    sb.append("\\\"");
                    break;
                case '\\':
                    sb.append("\\\\");
                    break;
                case '\n':
                    sb.append("\\n");
                    break;
                case '\r':
                    sb.append("\\r");
                    break;
                case '\t':
                    sb.append("\\t");
                    break;
                default:
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
            }
        }

        sb.append('"');

        return sb.toString();
    }

    public static String number(double nilai) {

        if (nilai == Math.rint(nilai) && !Double.isInfinite(nilai)) {
            return String.valueOf((long) nilai);
        }

        return String.valueOf(nilai);
    }

    // ---------------------------------------------------------------
    // Pembacaan
    // ---------------------------------------------------------------

    private void skipWs() {
        while (pos < src.length()
                && Character.isWhitespace(src.charAt(pos))) {
            pos++;
        }
    }

    private Object readValue() {

        skipWs();

        if (pos >= src.length()) {
            throw new IllegalArgumentException("JSON terpotong");
        }

        char c = src.charAt(pos);

        switch (c) {
            case '{':
                return readObject();
            case '[':
                return readArray();
            case '"':
                return readString();
            case 't':
                expect("true");
                return Boolean.TRUE;
            case 'f':
                expect("false");
                return Boolean.FALSE;
            case 'n':
                expect("null");
                return null;
            default:
                return readNumber();
        }
    }

    private void expect(String kata) {

        if (!src.startsWith(kata, pos)) {
            throw new IllegalArgumentException(
                "JSON tidak valid pada posisi " + pos
            );
        }

        pos += kata.length();
    }

    private Map<String, Object> readObject() {

        Map<String, Object> map = new LinkedHashMap<>();

        pos++; // buang '{'
        skipWs();

        if (pos < src.length() && src.charAt(pos) == '}') {
            pos++;
            return map;
        }

        while (true) {

            skipWs();

            String key = readString();

            skipWs();

            if (pos >= src.length() || src.charAt(pos) != ':') {
                throw new IllegalArgumentException(
                    "JSON tidak valid: ':' tidak ditemukan"
                );
            }

            pos++;
            map.put(key, readValue());

            skipWs();

            if (pos >= src.length()) {
                throw new IllegalArgumentException("JSON terpotong");
            }

            char c = src.charAt(pos);
            pos++;

            if (c == '}') {
                return map;
            }

            if (c != ',') {
                throw new IllegalArgumentException(
                    "JSON tidak valid: pemisah objek salah"
                );
            }
        }
    }

    private List<Object> readArray() {

        List<Object> list = new ArrayList<>();

        pos++; // buang '['
        skipWs();

        if (pos < src.length() && src.charAt(pos) == ']') {
            pos++;
            return list;
        }

        while (true) {

            list.add(readValue());
            skipWs();

            if (pos >= src.length()) {
                throw new IllegalArgumentException("JSON terpotong");
            }

            char c = src.charAt(pos);
            pos++;

            if (c == ']') {
                return list;
            }

            if (c != ',') {
                throw new IllegalArgumentException(
                    "JSON tidak valid: pemisah array salah"
                );
            }
        }
    }

    private String readString() {

        skipWs();

        if (pos >= src.length() || src.charAt(pos) != '"') {
            throw new IllegalArgumentException(
                "JSON tidak valid: string diharapkan pada posisi " + pos
            );
        }

        pos++;

        StringBuilder sb = new StringBuilder();

        while (pos < src.length()) {

            char c = src.charAt(pos++);

            if (c == '"') {
                return sb.toString();
            }

            if (c != '\\') {
                sb.append(c);
                continue;
            }

            if (pos >= src.length()) {
                break;
            }

            char esc = src.charAt(pos++);

            switch (esc) {
                case '"':
                    sb.append('"');
                    break;
                case '\\':
                    sb.append('\\');
                    break;
                case '/':
                    sb.append('/');
                    break;
                case 'b':
                    sb.append('\b');
                    break;
                case 'f':
                    sb.append('\f');
                    break;
                case 'n':
                    sb.append('\n');
                    break;
                case 'r':
                    sb.append('\r');
                    break;
                case 't':
                    sb.append('\t');
                    break;
                case 'u':
                    if (pos + 4 <= src.length()) {
                        sb.append((char) Integer.parseInt(
                            src.substring(pos, pos + 4), 16
                        ));
                        pos += 4;
                    }
                    break;
                default:
                    sb.append(esc);
            }
        }

        throw new IllegalArgumentException("JSON terpotong: string");
    }

    private Object readNumber() {

        int start = pos;

        while (pos < src.length()) {

            char c = src.charAt(pos);

            if (Character.isDigit(c) || c == '-' || c == '+'
                    || c == '.' || c == 'e' || c == 'E') {
                pos++;
            } else {
                break;
            }
        }

        if (start == pos) {
            throw new IllegalArgumentException(
                "JSON tidak valid: angka diharapkan pada posisi " + pos
            );
        }

        return Double.parseDouble(src.substring(start, pos));
    }
}
