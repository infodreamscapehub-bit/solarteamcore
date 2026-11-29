package ro.solarstudios.flowcity.city;

import java.util.ArrayList;
import java.util.List;
import ro.solarstudios.flowcity.client.ui.FScreen;
import ro.solarstudios.flowcity.client.ui.Gfx;

/** Mici ajutoare de afisare comune ecranelor Serviciilor. */
final class CityUi {
    private CityUi() {}

    /** Imparte textul pe randuri dupa latimea reala a fontului Inter. */
    static List<String> wrap(String text, float maxW, float size, int maxLines) {
        List<String> out = new ArrayList<>();
        if (text == null || text.isEmpty()) return out;
        StringBuilder cur = new StringBuilder();
        for (String w : text.split(" ")) {
            String t = cur.length() == 0 ? w : cur + " " + w;
            if (Gfx.width(t, size, true) <= maxW || cur.length() == 0) {
                cur.setLength(0);
                cur.append(t);
            } else {
                out.add(cur.toString());
                cur.setLength(0);
                cur.append(w);
                if (out.size() >= maxLines) break;
            }
        }
        if (out.size() < maxLines && cur.length() > 0) out.add(cur.toString());
        if (out.size() > maxLines) out = out.subList(0, maxLines);
        return out;
    }

    static String kindLabel(String kind) {
        switch (kind) {
            case "RENEW": return "Reînnoire";
            case "DUPLICATE": return "Duplicat";
            default: return "Cerere nouă";
        }
    }

    static String stateLabel(String st) {
        switch (st) {
            case "PENDING_EXAM": return "EXAMEN";
            case "PENDING_APPROVAL": return "APROBARE";
            case "APPROVED": return "APROBAT";
            case "REJECTED": return "RESPINS";
            default: return "ANULAT";
        }
    }

    static int stateColor(String st) {
        switch (st) {
            case "PENDING_EXAM": return 0xFF38BDF8;
            case "PENDING_APPROVAL": return 0xFFF59E0B;
            case "APPROVED": return 0xFF22C55E;
            case "REJECTED": return 0xFFEF4444;
            default: return 0xFF6B7280;
        }
    }

    static String money(double v) {
        return FScreen.lei(v);
    }
}
