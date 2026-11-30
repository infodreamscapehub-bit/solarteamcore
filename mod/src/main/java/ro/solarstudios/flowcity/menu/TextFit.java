package ro.solarstudios.flowcity.menu;

import java.util.ArrayList;
import java.util.List;

/** Taiere si impartire pe randuri a textului dupa latimea masurata (logica pura: masura vine din exterior). */
public final class TextFit {
    private TextFit() {}

    public interface Measure {
        float width(String s);
    }

    /** Taie textul cu "..." astfel incat sa nu depaseasca maxW. */
    public static String clip(String s, float maxW, Measure m) {
        if (s == null || s.isEmpty()) return "";
        if (m.width(s) <= maxW) return s;
        String ell = "...";
        if (m.width(ell) > maxW) return "";
        int n = s.length();
        while (n > 0 && m.width(s.substring(0, n).trim() + ell) > maxW) n--;
        return n <= 0 ? ell : s.substring(0, n).trim() + ell;
    }

    /** Imparte pe cuvinte in randuri de maxim maxW; cuvintele mai late decat un rand sunt rupte. */
    public static List<String> wrap(String text, float maxW, Measure m) {
        List<String> out = new ArrayList<>();
        if (text == null) return out;
        for (String para : text.replace("\r", "").split("\n", -1)) {
            if (para.trim().isEmpty()) {
                out.add("");
                continue;
            }
            StringBuilder line = new StringBuilder();
            for (String word : para.trim().split("\\s+")) {
                String cand = line.length() == 0 ? word : line + " " + word;
                if (m.width(cand) <= maxW) {
                    line.setLength(0);
                    line.append(cand);
                    continue;
                }
                if (line.length() > 0) {
                    out.add(line.toString());
                    line.setLength(0);
                }
                String w = word;
                while (m.width(w) > maxW && w.length() > 1) {
                    int n = w.length();
                    while (n > 1 && m.width(w.substring(0, n)) > maxW) n--;
                    out.add(w.substring(0, n));
                    w = w.substring(n);
                }
                line.append(w);
            }
            if (line.length() > 0) out.add(line.toString());
        }
        return out;
    }
}
