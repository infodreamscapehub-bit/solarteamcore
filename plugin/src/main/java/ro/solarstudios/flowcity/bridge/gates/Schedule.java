package ro.solarstudios.flowcity.bridge.gates;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;

/**
 * Programul de acces al unei porti: ferestre (zile + interval orar) in care telecomenzile/cardurile/vehiculele autorizate pot deschide.
 * In afara ferestrelor, doar proprietarul si staff-ul pot. Intervalele care trec de miezul noptii (22:00-06:00) sunt acceptate.
 */
public final class Schedule {
    public static final class Window {
        /** Bit 0 = luni ... bit 6 = duminica. */
        public int days = 0x7F;
        public int startMin;
        public int endMin = 24 * 60;

        public Window() {}

        public Window(int days, int startMin, int endMin) {
            this.days = days & 0x7F;
            this.startMin = Math.max(0, Math.min(24 * 60, startMin));
            this.endMin = Math.max(0, Math.min(24 * 60, endMin));
        }

        boolean covers(int day, int minute) {
            if (startMin <= endMin) return (days & (1 << day)) != 0 && minute >= startMin && minute < endMin;
            // interval peste miezul noptii: partea de seara apartine zilei, partea de dimineata zilei urmatoare
            if (minute >= startMin && (days & (1 << day)) != 0) return true;
            int prev = (day + 6) % 7;
            return minute < endMin && (days & (1 << prev)) != 0;
        }
    }

    public boolean enabled;
    public final List<Window> windows = new ArrayList<Window>();

    public boolean allows(int day, int minuteOfDay) {
        if (!enabled || windows.isEmpty()) return true;
        for (Window w : windows) if (w.covers(day, minuteOfDay)) return true;
        return false;
    }

    public static int parseHm(String s, int def) {
        try {
            String[] p = s.trim().split(":");
            int h = Integer.parseInt(p[0]);
            int m = p.length > 1 ? Integer.parseInt(p[1]) : 0;
            if (h < 0 || h > 24 || m < 0 || m > 59) return def;
            return h * 60 + m;
        } catch (RuntimeException e) {
            return def;
        }
    }

    public static String hm(int min) {
        return String.format("%02d:%02d", min / 60, min % 60);
    }

    public String describe() {
        if (!enabled || windows.isEmpty()) return "oricând";
        StringBuilder b = new StringBuilder();
        String[] names = {"L", "Ma", "Mi", "J", "V", "S", "D"};
        for (Window w : windows) {
            if (b.length() > 0) b.append("; ");
            if (w.days == 0x7F) b.append("zilnic");
            else {
                boolean first = true;
                for (int d = 0; d < 7; d++) {
                    if ((w.days & (1 << d)) == 0) continue;
                    if (!first) b.append(',');
                    b.append(names[d]);
                    first = false;
                }
            }
            b.append(' ').append(hm(w.startMin)).append('-').append(hm(w.endMin));
        }
        return b.toString();
    }

    public JsonObject toJson() {
        JsonObject o = new JsonObject();
        o.addProperty("enabled", enabled);
        JsonArray a = new JsonArray();
        for (Window w : windows) {
            JsonObject j = new JsonObject();
            j.addProperty("days", w.days);
            j.addProperty("start", w.startMin);
            j.addProperty("end", w.endMin);
            a.add(j);
        }
        o.add("windows", a);
        return o;
    }

    public static Schedule fromJson(JsonObject o) {
        Schedule s = new Schedule();
        if (o == null) return s;
        s.enabled = o.has("enabled") && o.get("enabled").getAsBoolean();
        if (o.has("windows") && o.get("windows").isJsonArray()) {
            for (com.google.gson.JsonElement e : o.getAsJsonArray("windows")) {
                JsonObject j = e.getAsJsonObject();
                s.windows.add(new Window(j.get("days").getAsInt(), j.get("start").getAsInt(), j.get("end").getAsInt()));
            }
        }
        return s;
    }
}
