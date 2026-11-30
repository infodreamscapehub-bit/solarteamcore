package ro.solarstudios.updater;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** JSON minimal (fara dependinte): parseaza in Map/List/String/Double/Boolean/null si scrie JSON indentat. */
public final class Json {
    private Json() {}

    public static final class JsonException extends RuntimeException {
        public JsonException(String m) {
            super(m);
        }
    }

    public static Object parse(String s) {
        P p = new P(s);
        p.ws();
        Object v = p.value(0);
        p.ws();
        if (p.i != s.length()) throw new JsonException("text in plus dupa JSON la " + p.i);
        return v;
    }

    private static final class P {
        final String s;
        int i;

        P(String s) {
            this.s = s;
        }

        void ws() {
            while (i < s.length() && " \t\r\n﻿".indexOf(s.charAt(i)) >= 0) i++;
        }

        char peek() {
            if (i >= s.length()) throw new JsonException("JSON incomplet");
            return s.charAt(i);
        }

        Object value(int depth) {
            if (depth > 64) throw new JsonException("JSON prea adanc");
            char c = peek();
            if (c == '{') {
                i++;
                Map<String, Object> m = new LinkedHashMap<>();
                ws();
                if (peek() == '}') {
                    i++;
                    return m;
                }
                while (true) {
                    ws();
                    if (peek() != '"') throw new JsonException("cheie asteptata la " + i);
                    String k = str();
                    ws();
                    if (peek() != ':') throw new JsonException(": asteptat la " + i);
                    i++;
                    ws();
                    m.put(k, value(depth + 1));
                    ws();
                    char d = peek();
                    i++;
                    if (d == '}') return m;
                    if (d != ',') throw new JsonException(", asteptata la " + (i - 1));
                }
            }
            if (c == '[') {
                i++;
                List<Object> l = new ArrayList<>();
                ws();
                if (peek() == ']') {
                    i++;
                    return l;
                }
                while (true) {
                    ws();
                    l.add(value(depth + 1));
                    ws();
                    char d = peek();
                    i++;
                    if (d == ']') return l;
                    if (d != ',') throw new JsonException(", asteptata la " + (i - 1));
                }
            }
            if (c == '"') return str();
            if (s.startsWith("true", i)) {
                i += 4;
                return Boolean.TRUE;
            }
            if (s.startsWith("false", i)) {
                i += 5;
                return Boolean.FALSE;
            }
            if (s.startsWith("null", i)) {
                i += 4;
                return null;
            }
            int st = i;
            while (i < s.length() && "+-0123456789.eE".indexOf(s.charAt(i)) >= 0) i++;
            if (st == i) throw new JsonException("caracter neasteptat la " + i);
            try {
                return Double.valueOf(s.substring(st, i));
            } catch (NumberFormatException e) {
                throw new JsonException("numar invalid la " + st);
            }
        }

        String str() {
            i++;
            StringBuilder b = new StringBuilder();
            while (true) {
                char c = peek();
                i++;
                if (c == '"') return b.toString();
                if (c == '\\') {
                    char e = peek();
                    i++;
                    switch (e) {
                        case 'n': b.append('\n'); break;
                        case 't': b.append('\t'); break;
                        case 'r': b.append('\r'); break;
                        case 'b': b.append('\b'); break;
                        case 'f': b.append('\f'); break;
                        case '/': case '\\': case '"': b.append(e); break;
                        case 'u':
                            if (i + 4 > s.length()) throw new JsonException("escape \\u incomplet");
                            try {
                                b.append((char) Integer.parseInt(s.substring(i, i + 4), 16));
                            } catch (NumberFormatException ex) {
                                throw new JsonException("escape \\u invalid");
                            }
                            i += 4;
                            break;
                        default: throw new JsonException("escape invalid");
                    }
                } else b.append(c);
            }
        }
    }

    public static String write(Object o) {
        StringBuilder b = new StringBuilder();
        w(b, o, 0);
        return b.append('\n').toString();
    }

    private static void nl(StringBuilder b, int d) {
        b.append('\n');
        for (int i = 0; i < d; i++) b.append("  ");
    }

    @SuppressWarnings("unchecked")
    private static void w(StringBuilder b, Object o, int d) {
        if (o == null) b.append("null");
        else if (o instanceof String) q(b, (String) o);
        else if (o instanceof Boolean) b.append(o);
        else if (o instanceof Number) {
            double v = ((Number) o).doubleValue();
            if (v == Math.rint(v) && Math.abs(v) < 1e15) b.append((long) v);
            else b.append(v);
        } else if (o instanceof Map) {
            Map<String, Object> m = (Map<String, Object>) o;
            if (m.isEmpty()) {
                b.append("{}");
                return;
            }
            b.append('{');
            boolean first = true;
            for (Map.Entry<String, Object> e : m.entrySet()) {
                if (!first) b.append(',');
                first = false;
                nl(b, d + 1);
                q(b, e.getKey());
                b.append(": ");
                w(b, e.getValue(), d + 1);
            }
            nl(b, d);
            b.append('}');
        } else if (o instanceof List) {
            List<Object> l = (List<Object>) o;
            if (l.isEmpty()) {
                b.append("[]");
                return;
            }
            b.append('[');
            for (int i = 0; i < l.size(); i++) {
                if (i > 0) b.append(',');
                nl(b, d + 1);
                w(b, l.get(i), d + 1);
            }
            nl(b, d);
            b.append(']');
        } else throw new JsonException("tip nesuportat: " + o.getClass());
    }

    private static void q(StringBuilder b, String s) {
        b.append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"': b.append("\\\""); break;
                case '\\': b.append("\\\\"); break;
                case '\n': b.append("\\n"); break;
                case '\r': b.append("\\r"); break;
                case '\t': b.append("\\t"); break;
                default:
                    if (c < 0x20) b.append(String.format("\\u%04x", (int) c));
                    else b.append(c);
            }
        }
        b.append('"');
    }
}
