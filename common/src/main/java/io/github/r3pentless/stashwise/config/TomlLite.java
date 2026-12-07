package io.github.r3pentless.stashwise.config;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Minimalny parser i zapis plaskiego TOML: {@code klucz = wartosc}, komentarze {@code #}, wartosci logiczne,
 * liczby calkowite, napisy w cudzyslowie i tablice napisow lub liczb. Bez sekcji i bez zaleznosci,
 * bo config moda ma kilkanascie plaskich pol.
 */
public final class TomlLite {

    private TomlLite() {
    }

    /** Blad skladni z numerem linii. */
    public static final class ParseException extends Exception {
        public ParseException(int line, String message) {
            super("linia " + line + ": " + message);
        }
    }

    /** Wynik parsowania: klucz -> Boolean, Long, String albo List (elementy String lub Long). */
    public static Map<String, Object> parse(String text) throws ParseException {
        Map<String, Object> result = new LinkedHashMap<>();
        String[] lines = text.split("\\r?\\n", -1);
        for (int i = 0; i < lines.length; i++) {
            String line = stripComment(lines[i]).trim();
            if (line.isEmpty()) {
                continue;
            }
            if (line.startsWith("[")) {
                throw new ParseException(i + 1, "sekcje nie sa obslugiwane");
            }
            int eq = line.indexOf('=');
            if (eq <= 0) {
                throw new ParseException(i + 1, "oczekiwano 'klucz = wartosc'");
            }
            String key = line.substring(0, eq).trim();
            if (!key.matches("[A-Za-z0-9_\\-]+")) {
                throw new ParseException(i + 1, "niepoprawny klucz '" + key + "'");
            }
            result.put(key, parseValue(line.substring(eq + 1).trim(), i + 1));
        }
        return result;
    }

    private static String stripComment(String line) {
        boolean inString = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"' && (i == 0 || line.charAt(i - 1) != '\\')) {
                inString = !inString;
            } else if (c == '#' && !inString) {
                return line.substring(0, i);
            }
        }
        return line;
    }

    private static Object parseValue(String raw, int line) throws ParseException {
        if (raw.isEmpty()) {
            throw new ParseException(line, "brak wartosci");
        }
        if (raw.equals("true") || raw.equals("false")) {
            return Boolean.parseBoolean(raw);
        }
        if (raw.startsWith("\"")) {
            return parseString(raw, line);
        }
        if (raw.startsWith("[")) {
            if (!raw.endsWith("]")) {
                throw new ParseException(line, "tablica musi konczyc sie w tej samej linii");
            }
            List<Object> list = new ArrayList<>();
            for (String part : splitArray(raw.substring(1, raw.length() - 1), line)) {
                Object v = parseValue(part, line);
                if (v instanceof List || v instanceof Boolean) {
                    throw new ParseException(line, "tablica moze zawierac tylko napisy lub liczby");
                }
                list.add(v);
            }
            return list;
        }
        try {
            return Long.parseLong(raw.replace("_", ""));
        } catch (NumberFormatException e) {
            throw new ParseException(line, "niepoprawna wartosc '" + raw + "'");
        }
    }

    private static List<String> splitArray(String inner, int line) throws ParseException {
        List<String> parts = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inString = false;
        for (int i = 0; i < inner.length(); i++) {
            char c = inner.charAt(i);
            if (c == '"' && (i == 0 || inner.charAt(i - 1) != '\\')) {
                inString = !inString;
            }
            if (c == ',' && !inString) {
                addPart(parts, current);
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        if (inString) {
            throw new ParseException(line, "niezamkniety napis");
        }
        addPart(parts, current);
        return parts;
    }

    private static void addPart(List<String> parts, StringBuilder current) {
        String p = current.toString().trim();
        if (!p.isEmpty()) {
            parts.add(p);
        }
    }

    private static String parseString(String raw, int line) throws ParseException {
        if (raw.length() < 2 || !raw.endsWith("\"")) {
            throw new ParseException(line, "niezamkniety napis");
        }
        String body = raw.substring(1, raw.length() - 1);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < body.length(); i++) {
            char c = body.charAt(i);
            if (c == '\\' && i + 1 < body.length()) {
                char next = body.charAt(++i);
                switch (next) {
                    case 'n' -> sb.append('\n');
                    case 't' -> sb.append('\t');
                    case '"' -> sb.append('"');
                    case '\\' -> sb.append('\\');
                    default -> throw new ParseException(line, "nieznana sekwencja \\" + next);
                }
            } else if (c == '"') {
                throw new ParseException(line, "niepoprawny napis");
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    /** Zapis wartosci w skladni TOML. */
    public static String format(Object value) {
        if (value instanceof String s) {
            return "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\t", "\\t") + "\"";
        }
        if (value instanceof List<?> list) {
            List<String> parts = new ArrayList<>();
            for (Object o : list) {
                parts.add(format(o));
            }
            return "[" + String.join(", ", parts) + "]";
        }
        return String.valueOf(value);
    }
}
