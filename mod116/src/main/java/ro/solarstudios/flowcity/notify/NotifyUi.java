package ro.solarstudios.flowcity.notify;

import java.util.ArrayList;
import java.util.List;
import ro.solarstudios.flowcity.client.ui.Gfx;
import ro.solarstudios.flowcity.compat.GuiGraphics;

/** Elemente comune pentru toast-uri si istoric: iconite desenate din cod (nu litere) si impartirea textului. */
public final class NotifyUi {
    private NotifyUi() {}

    public static String clip(String s, float size, float maxW) {
        if (s == null) return "";
        if (Gfx.width(s, size, false) <= maxW) return s;
        String t = s;
        while (t.length() > 1 && Gfx.width(t + "...", size, false) > maxW) t = t.substring(0, t.length() - 1);
        return t + "...";
    }

    /** Imparte textul pe randuri de cel mult maxW pixeli; ultimul rand se termina cu "..." daca textul nu incape. */
    public static List<String> wrap(String text, float size, float maxW, int maxLines) {
        List<String> out = new ArrayList<>();
        if (text == null) return out;
        String[] words = text.replace('\n', ' ').trim().split("\\s+");
        StringBuilder cur = new StringBuilder();
        for (String w : words) {
            if (w.isEmpty()) continue;
            String tryLine = cur.length() == 0 ? w : cur + " " + w;
            if (Gfx.width(tryLine, size, false) <= maxW) {
                cur = new StringBuilder(tryLine);
            } else {
                if (cur.length() > 0) out.add(cur.toString());
                cur = new StringBuilder(Gfx.width(w, size, false) <= maxW ? w : clip(w, size, maxW));
            }
        }
        if (cur.length() > 0) out.add(cur.toString());
        if (out.size() > maxLines) {
            List<String> cut = new ArrayList<>(out.subList(0, maxLines));
            cut.set(maxLines - 1, clip(cut.get(maxLines - 1) + "...", size, maxW));
            return cut;
        }
        return out;
    }

    /** Insigna rotunda cu pictograma unui tip vechi (OK, WARN, BAD, MONEY, JOB, NEWS, PAYDAY, INFO). r = raza insignei. */
    public static void icon(GuiGraphics g, String type, float cx, float cy, float r, int color, float alpha) {
        NotifyIcons.badge(g, NotifyCatalog.legacy(type).icon, cx, cy, r, color, alpha);
    }
}
