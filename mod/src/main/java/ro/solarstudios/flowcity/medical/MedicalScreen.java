package ro.solarstudios.flowcity.medical;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import ro.solarstudios.flowcity.client.ui.FlowScreen;
import ro.solarstudios.flowcity.client.ui.Theme;
import ro.solarstudios.flowcity.client.ui.Ui;

/** Ecranul SPITAL: donare, programari, farmacie, urgenta (toti) + SMURD, centru, pacienti (personal) + admin. */
public final class MedicalScreen extends FlowScreen {
    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("dd.MM HH:mm").withZone(ZoneId.systemDefault());
    private static final String[] FLOW = {"deschis", "alocat", "in drum", "la fata locului", "inchis"};

    /** Tipuri de interventie (id, eticheta): aceleasi ca in plugin (MedicalRules.KINDS). */
    private static final String[][] KINDS = {
        {"general", "Urgenta"}, {"rutier", "Accident rutier"}, {"gheata", "Pe gheata"}, {"zapada", "In zapada"},
        {"blocat", "Blocat izolat"}, {"montan", "Accident montan"}, {"transport", "Transport"}, {"ambulanta", "Ambulanta"},
    };

    static String startTab;
    private String callKind = "general";
    private String tab = "DONARE";
    private int center = 0;          // id centru selectat (0 = primul)
    private String blood = "";
    private boolean consent;
    private String kind = "donare";
    private int prio = 0;
    private int selCall = -1;
    private int selUnit = 0;
    private String recKind = "nota";
    private String wardOrReason = "";
    private final EditBox fName = field("Nume jucator", 16, null);
    private final EditBox fText = field("Text / descriere", 200, null);
    private final EditBox fDiag = field("Diagnostic", 80, null);
    private final EditBox fNum = field("Numar", 6, null);
    private final EditBox fUnit = field("Indicativ (ex SMURD-1)", 20, null);

    public MedicalScreen() {
        super("Spital FlowCity", 580, 372);
        if (startTab != null) {
            tab = startTab;
            startTab = null;
        }
    }

    @Override
    protected List<EditBox> fields() {
        return Arrays.asList(fName, fText, fDiag, fNum, fUnit);
    }

    // ------------------------------------------------------------------ date

    private static JsonObject S() {
        return MedicalClient.state;
    }

    private static JsonArray arr(JsonObject o, String k) {
        return o != null && o.has(k) && o.get(k).isJsonArray() ? o.getAsJsonArray(k) : new JsonArray();
    }

    private static List<JsonObject> list(JsonObject o, String k) {
        List<JsonObject> out = new ArrayList<>();
        for (JsonElement e : arr(o, k)) if (e.isJsonObject()) out.add(e.getAsJsonObject());
        return out;
    }

    private static String s(JsonObject o, String k) {
        return o != null && o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsString() : "";
    }

    private static String kindLabel(JsonObject c) {
        String id = c.has("kind") ? s(c, "kind") : "general";
        for (String[] k : KINDS) if (k[0].equals(id)) return k[1];
        return KINDS[0][1];
    }

    private static long n(JsonObject o, String k) {
        try {
            return o != null && o.has(k) ? (long) o.get(k).getAsDouble() : 0;
        } catch (RuntimeException e) {
            return 0;
        }
    }

    private static boolean perm(String k) {
        JsonObject p = S().has("perms") && S().get("perms").isJsonObject() ? S().getAsJsonObject("perms") : null;
        return p != null && p.has(k) && p.get(k).getAsBoolean();
    }

    private List<JsonObject> centers() {
        return list(S(), "centers");
    }

    private int centerId() {
        List<JsonObject> c = centers();
        for (JsonObject o : c) if (n(o, "id") == center) return center;
        return c.isEmpty() ? 0 : (int) n(c.get(0), "id");
    }

    private JsonObject centerObj() {
        for (JsonObject o : centers()) if (n(o, "id") == centerId()) return o;
        return null;
    }

    private static JsonObject obj(Object... kv) {
        JsonObject o = new JsonObject();
        for (int i = 0; i + 1 < kv.length; i += 2) {
            Object v = kv[i + 1];
            String k = (String) kv[i];
            if (v instanceof Number) o.addProperty(k, (Number) v);
            else if (v instanceof Boolean) o.addProperty(k, (Boolean) v);
            else o.addProperty(k, String.valueOf(v));
        }
        return o;
    }

    private static String dur(long ms) {
        long m = Math.max(0, ms / 60000);
        if (m >= 1440) return (m / 1440) + "z " + ((m % 1440) / 60) + "h";
        if (m >= 60) return (m / 60) + "h " + (m % 60) + "m";
        return Math.max(1, m) + " min";
    }

    // ------------------------------------------------------------------ desen

    @Override
    protected void draw(GuiGraphics ms, int mx, int my) {
        header(ms, "SPITAL", "FlowCity Medical", mx, my);
        List<String> tabs = new ArrayList<>(Arrays.asList("DONARE", "PROGRAMARI", "FARMACIE", "URGENTA"));
        if (perm("staff")) tabs.addAll(Arrays.asList("SMURD", "CENTRU", "PACIENTI"));
        if (perm("admin")) tabs.add("ADMIN");
        if (!tabs.contains(tab)) tab = tabs.get(0);
        int tx = px + 8;
        int tw = Math.min(78, (pw - 16) / tabs.size());
        for (String t : tabs) {
            final String tt = t;
            chip(ms, t, tx, py + HEAD + 3, tw, 16, mx, my, t.equals(tab), Theme.ACCENT, () -> {
                tab = tt;
                for (EditBox f : fields()) f.setValue("");
                if (tt.equals("PACIENTI")) MedicalClient.patient = null;
            });
            tx += tw;
        }
        Ui.rect(ms, px + 1, py + HEAD + 20, pw - 2, 1, Theme.LINE);
        int x0 = px + 12;
        int y0 = py + HEAD + 28;
        int cw = pw - 24;
        if (MedicalClient.procLeft > 0) {
            drawProc(ms, x0, y0, cw, mx, my);
            return;
        }
        switch (tab) {
            case "DONARE": donare(ms, x0, y0, cw, mx, my); break;
            case "PROGRAMARI": programari(ms, x0, y0, cw, mx, my); break;
            case "FARMACIE": farmacie(ms, x0, y0, cw, mx, my); break;
            case "URGENTA": urgenta(ms, x0, y0, cw, mx, my); break;
            case "SMURD": smurd(ms, x0, y0, cw, mx, my); break;
            case "CENTRU": centru(ms, x0, y0, cw, mx, my); break;
            case "PACIENTI": pacienti(ms, x0, y0, cw, mx, my); break;
            case "ADMIN": admin(ms, x0, y0, cw, mx, my); break;
            default: break;
        }
    }

    private void drawProc(GuiGraphics ms, int x, int y, int w, int mx, int my) {
        Ui.textCenter(ms, "DONARE IN CURS", px + pw / 2, y + 20, Theme.TEXT);
        Ui.textCenter(ms, MedicalClient.procCenter + (MedicalClient.procStaff.isEmpty() ? "" : "  |  asistent: " + MedicalClient.procStaff), px + pw / 2, y + 36, Theme.MUTED);
        float f = 1f - (float) MedicalClient.procLeft / Math.max(1, MedicalClient.procTotal);
        Ui.bar(ms, x + 40, y + 70, w - 80, 14, f, Theme.BAD);
        Ui.textCenter(ms, MedicalClient.procLeft + " s  |  " + MedicalClient.procMl + " ml", px + pw / 2, y + 90, Theme.TEXT);
        Ui.textCenter(ms, "Ramai langa centru. Daca te departezi, procedura se opreste fara consecinte.", px + pw / 2, y + 112, Theme.FAINT);
        ghost(ms, "ANULEAZA", px + pw / 2 - 45, y + 140, 90, 18, mx, my, () -> MedicalClient.act("donate_cancel"));
    }

    private int centerChips(GuiGraphics ms, int x, int y, int mx, int my) {
        int cx = x;
        for (JsonObject c : centers()) {
            final int id = (int) n(c, "id");
            String nm = s(c, "name");
            int w = Math.min(130, Ui.width(nm) + 16);
            chip(ms, nm, cx, y, w, 16, mx, my, id == centerId(), Theme.ACCENT, () -> center = id);
            cx += w + 4;
        }
        if (centers().isEmpty()) Ui.text(ms, "Niciun centru medical nu e configurat inca.", x, y + 4, Theme.FAINT);
        return y + 20;
    }

    private void donare(GuiGraphics ms, int x, int y, int w, int mx, int my) {
        JsonObject d = S().has("donor") && S().get("donor").isJsonObject() ? S().getAsJsonObject("donor") : null;
        if (d == null) {
            Ui.text(ms, "Donarea de sange este voluntara. Inregistreaza-te pentru a putea dona.", x, y, Theme.TEXT);
            Ui.text(ms, "Grupa ta de sange:", x, y + 18, Theme.MUTED);
            int cx = x;
            for (JsonElement e : arr(S(), "bloods")) {
                final String b = e.getAsString();
                chip(ms, b, cx, y + 30, 40, 18, mx, my, b.equals(blood), Theme.ACCENT, () -> blood = b);
                cx += 44;
            }
            chip(ms, (consent ? "[x] " : "[ ] ") + "Sunt de acord cu inregistrarea ca donator voluntar", x, y + 62, 340, 16, mx, my, consent, Theme.ACCENT, () -> consent = !consent);
            button(ms, "INREGISTREAZA-MA", x, y + 90, 150, 20, mx, my, !blood.isEmpty() && consent, Theme.ACCENT,
                () -> MedicalClient.act("register", obj("blood", blood, "consent", true)));
            return;
        }
        long now = S().has("now") ? n(S(), "now") : System.currentTimeMillis();
        long cdMs = (long) (S().has("cooldownHours") ? S().get("cooldownHours").getAsDouble() * 3_600_000L : 0);
        long left = Math.max(0, n(d, "last") + cdMs - now);
        Ui.text(ms, "Grupa: " + s(d, "blood") + "   |   Donari: " + n(d, "total") + "   |   Total: " + n(d, "ml") + " ml", x, y, Theme.TEXT);
        Ui.text(ms, n(d, "last") == 0 ? "Nu ai donat inca." : "Ultima donare: " + DT.format(Instant.ofEpochMilli(n(d, "last"))), x, y + 12, Theme.MUTED);
        int cy = centerChips(ms, x, y + 28, mx, my);
        JsonObject co = centerObj();
        boolean can = co != null && n(co, "open") == 1 && left == 0 && !S().get("requireStaff").getAsBoolean();
        button(ms, left > 0 ? "PESTE " + dur(left) : "DONEAZA ACUM", x, cy + 4, 150, 20, mx, my, can, Theme.BAD,
            () -> MedicalClient.act("donate_start", obj("center", centerId())));
        ghost(ms, "RENUNTA LA INREGISTRARE", x + 160, cy + 4, 170, 20, mx, my, () -> MedicalClient.act("unregister"));
        if (S().has("requireStaff") && S().get("requireStaff").getAsBoolean()) {
            Ui.text(ms, "Procedura o porneste un membru al personalului medical, la centru.", x, cy + 28, Theme.FAINT);
        } else {
            Ui.text(ms, "Mergi langa centrul ales (" + (co == null ? "?" : (int) co.get("radius").getAsDouble() + " blocuri") + ") si apasa DONEAZA ACUM.", x, cy + 28, Theme.FAINT);
        }
        // stoc centru
        int sy = cy + 46;
        Ui.text(ms, "STOC CENTRU", x, sy, Theme.MUTED);
        int low = S().has("lowStock") ? (int) n(S(), "lowStock") : 3;
        int bx = x;
        for (JsonElement e : arr(S(), "bloods")) {
            String b = e.getAsString();
            long u = 0;
            for (JsonObject st : list(S(), "stock")) if (n(st, "center") == centerId() && b.equals(s(st, "blood"))) u = n(st, "units");
            Ui.text(ms, b, bx, sy + 12, Theme.MUTED);
            Ui.text(ms, String.valueOf(u), bx, sy + 23, u <= low ? Theme.BAD : Theme.OK);
            bx += 44;
        }
        // istoric
        int hy = sy + 42;
        Ui.text(ms, "ISTORICUL MEU", x, hy, Theme.MUTED);
        int i = 0;
        for (JsonObject o : list(S(), "myDonations")) {
            if (i >= 4) break;
            Ui.text(ms, DT.format(Instant.ofEpochMilli(n(o, "ts"))) + "  " + s(o, "center") + "  " + n(o, "ml") + " ml  " + s(o, "blood"), x, hy + 12 + i * 11, Theme.TEXT);
            i++;
        }
        if (i == 0) Ui.text(ms, "Nicio donare inregistrata.", x, hy + 12, Theme.FAINT);
    }

    private void programari(GuiGraphics ms, int x, int y, int w, int mx, int my) {
        int cy = centerChips(ms, x, y, mx, my);
        chip(ms, "DONARE", x, cy, 70, 16, mx, my, kind.equals("donare"), Theme.ACCENT, () -> kind = "donare");
        chip(ms, "CONSULTATIE", x + 74, cy, 90, 16, mx, my, kind.equals("consultatie"), Theme.ACCENT, () -> kind = "consultatie");
        Ui.text(ms, "Alege ora:", x, cy + 24, Theme.MUTED);
        int cap = S().has("capacity") ? (int) n(S(), "capacity") : 1;
        int i = 0;
        for (JsonElement e : arr(S(), "slots")) {
            final long slot = e.getAsLong();
            long taken = 0;
            for (JsonObject t : list(S(), "taken")) if (n(t, "center") == centerId() && n(t, "slot") == slot) taken = n(t, "n");
            boolean free = taken < cap;
            int bx = x + (i % 5) * 108;
            int by = cy + 36 + (i / 5) * 22;
            button(ms, DT.format(Instant.ofEpochMilli(slot)) + (free ? "" : " (plin)"), bx, by, 104, 18, mx, my, free && centerObj() != null, Theme.PANEL_3,
                () -> MedicalClient.act("book", obj("center", centerId(), "kind", kind, "slot", slot)));
            i++;
        }
        int ly = cy + 36 + 2 * 22 + 8;
        Ui.text(ms, "PROGRAMARILE MELE", x, ly, Theme.MUTED);
        int k = 0;
        for (JsonObject a : list(S(), "myAppts")) {
            if (k >= 5) break;
            int yy = ly + 12 + k * 15;
            String st = s(a, "status");
            Ui.text(ms, DT.format(Instant.ofEpochMilli(n(a, "slot"))) + "  " + s(a, "center") + "  " + s(a, "kind") + "  [" + st + "]", x, yy + 3, Theme.TEXT);
            if (st.equals("pending") || st.equals("confirmed")) {
                final long id = n(a, "id");
                ghost(ms, "ANULEAZA", x + w - 70, yy, 70, 13, mx, my, () -> MedicalClient.act("appt_cancel", obj("id", id)));
            }
            k++;
        }
        if (k == 0) Ui.text(ms, "Nicio programare.", x, ly + 12, Theme.FAINT);
    }

    private void farmacie(GuiGraphics ms, int x, int y, int w, int mx, int my) {
        int i = 0;
        for (JsonObject p : list(S(), "pharmacy")) {
            int yy = y + i * 24;
            Ui.round(ms, x, yy, w, 20, Theme.PANEL_2);
            Ui.text(ms, s(p, "name") + (p.get("staffOnly").getAsBoolean() ? "  (personal)" : ""), x + 8, yy + 6, Theme.TEXT);
            final String id = s(p, "id");
            button(ms, Ui.money(p.get("price").getAsDouble()) + "  CUMPARA", x + w - 130, yy + 2, 124, 16, mx, my, true, Theme.ACCENT,
                () -> MedicalClient.act("pharm_buy", obj("id", id)));
            i++;
        }
        if (i == 0) Ui.text(ms, "Farmacia nu are produse configurate.", x, y, Theme.FAINT);
    }

    private void urgenta(GuiGraphics ms, int x, int y, int w, int mx, int my) {
        JsonObject c = S().has("myCall") && S().get("myCall").isJsonObject() ? S().getAsJsonObject("myCall") : null;
        if (c != null) {
            Ui.text(ms, "Apel activ #" + n(c, "id") + " [" + kindLabel(c) + "]: " + s(c, "text"), x, y, Theme.TEXT);
            Ui.text(ms, "Stare: " + s(c, "status") + "  |  ramai pe loc, un echipaj a fost anuntat.", x, y + 14, Theme.WARN);
            return;
        }
        Ui.text(ms, "URGENTA MEDICALA - alege tipul interventiei. Locatia ta se trimite automat.", x, y, Theme.TEXT);
        int kw = (w - 6) / 4;
        for (int i = 0; i < KINDS.length; i++) {
            final String id = KINDS[i][0];
            chip(ms, KINDS[i][1], x + (i % 4) * (kw + 2), y + 14 + (i / 4) * 18, kw, 16, mx, my, callKind.equals(id), Theme.BAD, () -> callKind = id);
        }
        Ui.text(ms, "Descriere (optional pentru tipurile de mai sus):", x, y + 54, Theme.MUTED);
        drawField(ms, fText, x, y + 66, w, 18, mx, my);
        Ui.text(ms, "Prioritate:", x, y + 94, Theme.MUTED);
        String[] pl = {"AUTO", "1 USOARA", "2 MEDIE", "3 CRITICA"};
        for (int i = 0; i < 4; i++) {
            final int p = i;
            chip(ms, pl[i], x + 60 + i * 84, y + 90, 80, 16, mx, my, prio == p, Theme.BAD, () -> prio = p);
        }
        boolean can = !fText.getValue().trim().isEmpty() || !callKind.equals("general");
        button(ms, "SUNA SMURD", x, y + 114, 130, 22, mx, my, can, Theme.BAD, () -> {
            MedicalClient.act("call", obj("text", fText.getValue().trim(), "priority", prio, "kind", callKind));
            fText.setValue("");
        });
        Ui.text(ms, "Folosit abuziv, apelul poate fi sanctionat de staff.", x, y + 144, Theme.FAINT);
    }

    private void smurd(GuiGraphics ms, int x, int y, int w, int mx, int my) {
        List<JsonObject> calls = list(S(), "calls");
        List<JsonObject> units = list(S(), "units");
        int lw = 250;
        Ui.text(ms, "APELURI DESCHISE (" + calls.size() + ")", x, y, Theme.MUTED);
        if (selCall >= calls.size()) selCall = -1;
        for (int i = 0; i < Math.min(8, calls.size()); i++) {
            final int idx = i;
            JsonObject c = calls.get(i);
            int yy = y + 12 + i * 22;
            boolean sel = i == selCall;
            Ui.round(ms, x, yy, lw, 20, sel ? Theme.PANEL_3 : Theme.PANEL_2);
            Ui.rect(ms, x, yy, 3, 20, n(c, "priority") >= 3 ? Theme.BAD : n(c, "priority") == 2 ? Theme.WARN : Theme.OK);
            Ui.text(ms, Ui.clip("#" + n(c, "id") + " [" + kindLabel(c) + "] " + s(c, "name") + ": " + s(c, "text"), lw - 12), x + 8, yy + 6, Theme.TEXT);
            hit(x, yy, lw, 20, () -> selCall = idx);
        }
        // detaliu
        int dx = x + lw + 14;
        int dw = w - lw - 14;
        if (selCall >= 0 && selCall < calls.size()) {
            JsonObject c = calls.get(selCall);
            final long id = n(c, "id");
            Ui.text(ms, "Apel #" + id + "  |  " + s(c, "status") + "  |  " + DT.format(Instant.ofEpochMilli(n(c, "ts"))), dx, y, Theme.TEXT);
            Ui.text(ms, Ui.clip(s(c, "name") + " @ " + (int) c.get("x").getAsDouble() + ", " + (int) c.get("y").getAsDouble() + ", " + (int) c.get("z").getAsDouble(), dw), dx, y + 12, Theme.MUTED);
            String by = c.has("by_name") ? s(c, "by_name") : "";
            Ui.text(ms, Ui.clip(kindLabel(c) + "  |  prioritate " + n(c, "priority") + (by.isEmpty() ? "" : "  |  preluat: " + by), dw), dx, y + 24, Theme.WARN);
            Ui.text(ms, "Unitate:", dx, y + 42, Theme.MUTED);
            int ux = dx + 44;
            for (JsonObject u : units) {
                final int uid = (int) n(u, "id");
                int uw = Ui.width(s(u, "callsign")) + 12;
                chip(ms, s(u, "callsign"), ux, y + 38, uw, 14, mx, my, uid == selUnit, Theme.ACCENT, () -> selUnit = uid);
                ux += uw + 2;
            }
            final double cx = c.get("x").getAsDouble();
            final double cz = c.get("z").getAsDouble();
            button(ms, "ACCEPTA", dx, y + 58, 92, 20, mx, my, !s(c, "status").equals("inchis"), Theme.OK,
                () -> MedicalClient.act("call_update", obj("id", id, "status", "alocat", "unit", selUnit, "report", "")));
            button(ms, "PE HARTA", dx + 96, y + 58, 92, 20, mx, my, true, Theme.ACCENT, () -> {
                ro.solarstudios.flowcity.gps.GpsNav.set("apel" + id, "Apel #" + id, cx, cz, "minecraft:overworld", 0xFFE0645B);
                net.minecraft.client.Minecraft.getInstance().setScreen(new ro.solarstudios.flowcity.gps.WorldMapScreen());
            });
            for (int i = 2; i < FLOW.length; i++) {
                final String st = FLOW[i];
                button(ms, st.toUpperCase(), dx + ((i - 2) % 3) * 96, y + 82, 92, 18, mx, my, true, st.equals("inchis") ? Theme.BAD : Theme.PANEL_3,
                    () -> MedicalClient.act("call_update", obj("id", id, "status", st, "unit", selUnit, "report", fText.getValue().trim())));
            }
            drawField(ms, fText, dx, y + 106, dw, 16, mx, my);
            Ui.text(ms, "Raport (se salveaza cu starea)", dx, y + 124, Theme.FAINT);
        } else {
            Ui.text(ms, "Alege un apel din stanga.", dx, y, Theme.FAINT);
        }
        // unitati
        int uy = y + 12 + 8 * 22 + 4;
        Ui.text(ms, "UNITATI:", x, uy, Theme.MUTED);
        int ux = x + 56;
        for (JsonObject u : units) {
            String st = s(u, "status");
            ux = tag(ms, s(u, "callsign") + " (" + st + ")", ux, uy - 2, st.equals("disponibila") ? Theme.OK : st.equals("ocupata") ? Theme.WARN : Theme.FAINT);
        }
        drawField(ms, fUnit, x, uy + 12, 140, 16, mx, my);
        button(ms, "ADAUGA UNITATE", x + 146, uy + 12, 110, 16, mx, my, !fUnit.getValue().trim().isEmpty(), Theme.PANEL_3, () -> {
            MedicalClient.act("unit_save", obj("callsign", fUnit.getValue().trim()));
            fUnit.setValue("");
        });
        if (perm("admin") && selUnit > 0) {
            ghost(ms, "STERGE UNITATEA SELECTATA", x + 262, uy + 12, 150, 16, mx, my, () -> {
                MedicalClient.act("unit_delete", obj("id", selUnit));
                selUnit = 0;
            });
        }
    }

    private void centru(GuiGraphics ms, int x, int y, int w, int mx, int my) {
        int cy = centerChips(ms, x, y, mx, my);
        Ui.text(ms, "PROGRAMARI URMATOARE", x, cy, Theme.MUTED);
        int i = 0;
        for (JsonObject a : list(S(), "queue")) {
            if (i >= 7) break;
            int yy = cy + 12 + i * 17;
            final long id = n(a, "id");
            Ui.round(ms, x, yy, w, 15, Theme.PANEL_2);
            Ui.text(ms, Ui.clip(DT.format(Instant.ofEpochMilli(n(a, "slot"))) + "  " + s(a, "name") + "  " + s(a, "kind") + "  " + s(a, "blood") + "  [" + s(a, "status") + "]  " + s(a, "center"), w - 250), x + 6, yy + 4, Theme.TEXT);
            int bx = x + w - 244;
            button(ms, "CONFIRMA", bx, yy + 1, 62, 13, mx, my, true, Theme.PANEL_3, () -> MedicalClient.act("appt_status", obj("id", id, "status", "confirmed")));
            button(ms, "FINALIZAT", bx + 64, yy + 1, 62, 13, mx, my, true, Theme.OK, () -> MedicalClient.act("appt_status", obj("id", id, "status", "done")));
            button(ms, "ABSENT", bx + 128, yy + 1, 54, 13, mx, my, true, Theme.PANEL_3, () -> MedicalClient.act("appt_status", obj("id", id, "status", "noshow")));
            final String nm = s(a, "name");
            if (s(a, "kind").equals("donare")) {
                button(ms, "DONEAZA", bx + 184, yy + 1, 58, 13, mx, my, true, Theme.BAD, () -> MedicalClient.act("donate_for", obj("name", nm, "center", centerId())));
            }
            i++;
        }
        if (i == 0) Ui.text(ms, "Nicio programare in urmatoarele 3 zile.", x, cy + 12, Theme.FAINT);
        int sy = cy + 12 + 7 * 17 + 6;
        Ui.text(ms, "FOLOSESTE DIN STOC (transfuzie):", x, sy, Theme.MUTED);
        int bx = x;
        for (JsonElement e : arr(S(), "bloods")) {
            final String b = e.getAsString();
            long u = 0;
            for (JsonObject st : list(S(), "stock")) if (n(st, "center") == centerId() && b.equals(s(st, "blood"))) u = n(st, "units");
            button(ms, b + " (" + u + ")", bx, sy + 12, 56, 16, mx, my, u > 0, Theme.PANEL_3,
                () -> MedicalClient.act("stock_use", obj("center", centerId(), "blood", b, "units", 1, "reason", fText.getValue().trim().isEmpty() ? "transfuzie" : fText.getValue().trim())));
            bx += 60;
        }
        drawField(ms, fText, x, sy + 34, 260, 16, mx, my);
    }

    private void pacienti(GuiGraphics ms, int x, int y, int w, int mx, int my) {
        drawField(ms, fName, x, y, 180, 16, mx, my);
        button(ms, "CAUTA FISA", x + 186, y, 90, 16, mx, my, !fName.getValue().trim().isEmpty(), Theme.ACCENT,
            () -> MedicalClient.act("patient", obj("name", fName.getValue().trim())));
        JsonObject p = MedicalClient.patient;
        if (p == null) {
            Ui.text(ms, "Scrie numele jucatorului si cauta fisa lui.", x, y + 26, Theme.FAINT);
        } else {
            Ui.text(ms, "Pacient: " + s(p, "name") + (p.has("donor") ? "  |  grupa " + s(p.getAsJsonObject("donor"), "blood") : "  |  nu e donator"), x, y + 24, Theme.TEXT);
            int i = 0;
            for (JsonObject r : list(p, "records")) {
                if (i >= 6) break;
                Ui.text(ms, Ui.clip(DT.format(Instant.ofEpochMilli(n(r, "ts"))) + " " + s(r, "author") + " [" + s(r, "kind") + "] " + s(r, "diagnosis") + " " + s(r, "text"), w), x, y + 38 + i * 11, Theme.MUTED);
                i++;
            }
            if (i == 0) Ui.text(ms, "Fisa e goala.", x, y + 38, Theme.FAINT);
            int ay = y + 38 + 6 * 11 + 6;
            Ui.text(ms, "INTRARE NOUA:", x, ay, Theme.MUTED);
            int cx = x + 86;
            for (JsonElement e : arr(S(), perm("doctor") ? "kinds" : "staffKinds")) {
                final String k = e.getAsString();
                int kw = Ui.width(k) + 12;
                chip(ms, k, cx, ay - 3, kw, 14, mx, my, k.equals(recKind), Theme.ACCENT, () -> recKind = k);
                cx += kw + 2;
            }
            drawField(ms, fDiag, x, ay + 12, 170, 16, mx, my);
            drawField(ms, fText, x + 176, ay + 12, w - 176 - 94, 16, mx, my);
            final String pn = s(p, "name");
            button(ms, "ADAUGA", x + w - 88, ay + 12, 88, 16, mx, my, true, Theme.ACCENT, () -> {
                MedicalClient.act("record_add", obj("name", pn, "kind", recKind, "diagnosis", fDiag.getValue().trim(), "text", fText.getValue().trim()));
                fDiag.setValue("");
                fText.setValue("");
            });
            if (perm("doctor")) {
                button(ms, "INTERNEAZA (text = motiv)", x, ay + 34, 170, 16, mx, my, true, Theme.WARN,
                    () -> MedicalClient.act("admit", obj("name", pn, "center", centerId(), "reason", fText.getValue().trim())));
            }
        }
        // internati
        int iy = y + 38 + 6 * 11 + 6 + 56;
        Ui.text(ms, "INTERNATI:", x, iy, Theme.MUTED);
        int k = 0;
        for (JsonObject a : list(S(), "admissions")) {
            if (k >= 3) break;
            final long id = n(a, "id");
            Ui.text(ms, Ui.clip(s(a, "name") + " - " + s(a, "center") + " - " + s(a, "reason"), w - 100), x, iy + 12 + k * 14 + 3, Theme.TEXT);
            if (perm("doctor")) button(ms, "EXTERNEAZA", x + w - 90, iy + 12 + k * 14, 90, 13, mx, my, true, Theme.OK,
                () -> MedicalClient.act("discharge", obj("id", id, "summary", fText.getValue().trim())));
            k++;
        }
        if (k == 0) Ui.text(ms, "Nimeni internat.", x + 66, iy, Theme.FAINT);
    }

    private void admin(GuiGraphics ms, int x, int y, int w, int mx, int my) {
        Ui.text(ms, "CENTRE MEDICALE (locatia = pozitia ta cand apesi SALVEAZA AICI)", x, y, Theme.MUTED);
        int i = 0;
        for (JsonObject c : centers()) {
            if (i >= 4) break;
            final int id = (int) n(c, "id");
            int yy = y + 12 + i * 17;
            Ui.round(ms, x, yy, w, 15, id == centerId() ? Theme.PANEL_3 : Theme.PANEL_2);
            Ui.text(ms, s(c, "name") + "  (" + (int) c.get("x").getAsDouble() + ", " + (int) c.get("y").getAsDouble() + ", " + (int) c.get("z").getAsDouble() + ")  r=" + (int) c.get("radius").getAsDouble() + (n(c, "open") == 1 ? "" : "  [inchis]"), x + 6, yy + 4, Theme.TEXT);
            hit(x, yy, w - 160, 15, () -> center = id);
            final String nm = s(c, "name");
            final boolean open = n(c, "open") == 1;
            button(ms, open ? "INCHIDE" : "DESCHIDE", x + w - 156, yy + 1, 56, 13, mx, my, true, Theme.PANEL_3,
                () -> MedicalClient.act("center_save", obj("id", id, "name", nm, "radius", c.get("radius").getAsDouble(), "open", !open, "reward", c.get("reward").getAsDouble(), "here", false)));
            button(ms, "MUTA AICI", x + w - 96, yy + 1, 56, 13, mx, my, true, Theme.PANEL_3,
                () -> MedicalClient.act("center_save", obj("id", id, "name", nm, "radius", c.get("radius").getAsDouble(), "open", open, "reward", c.get("reward").getAsDouble(), "here", true)));
            button(ms, "STERGE", x + w - 38, yy + 1, 38, 13, mx, my, true, Theme.BAD, () -> MedicalClient.act("center_delete", obj("id", id)));
            i++;
        }
        int ny = y + 12 + 4 * 17 + 4;
        drawField(ms, fName, x, ny, 170, 16, mx, my);
        button(ms, "CENTRU NOU AICI", x + 176, ny, 120, 16, mx, my, !fName.getValue().trim().isEmpty(), Theme.ACCENT, () -> {
            MedicalClient.act("center_save", obj("id", 0, "name", fName.getValue().trim(), "radius", 6, "open", true, "reward", -1, "here", true));
            fName.setValue("");
        });
        // ajustare stoc
        int sy = ny + 24;
        Ui.text(ms, "AJUSTEAZA STOC (centrul selectat; cantitate in camp):", x, sy, Theme.MUTED);
        drawField(ms, fNum, x, sy + 12, 60, 16, mx, my);
        int bx = x + 68;
        for (JsonElement e : arr(S(), "bloods")) {
            final String b = e.getAsString();
            button(ms, b, bx, sy + 12, 36, 16, mx, my, true, Theme.PANEL_3, () -> {
                int v = 1;
                try {
                    v = Integer.parseInt(fNum.getValue().trim());
                } catch (NumberFormatException ignored) {
                    // ramane 1
                }
                MedicalClient.act("stock_adjust", obj("center", centerId(), "blood", b, "delta", v));
            });
            bx += 38;
        }
        Ui.text(ms, "Cantitate negativa scade stocul (ex -2).", x, sy + 32, Theme.FAINT);
        // setari
        JsonObject cf = S().has("cfg") && S().get("cfg").isJsonObject() ? S().getAsJsonObject("cfg") : new JsonObject();
        int cy = sy + 46;
        Ui.text(ms, "Pauza intre donari: " + n(cf, "cooldownHours") + "h  |  procedura: " + n(cf, "procedureSeconds") + "s  |  recompensa: " + n(cf, "rewardMoney") + "$  |  walk-in: " + (cf.has("walkIn") && cf.get("walkIn").getAsBoolean() ? "da" : "nu"), x, cy, Theme.MUTED);
        Ui.text(ms, "Setari fine si grade: medical.yml + /spital reload. Personal: LuckPerms flowcity.medical.staff / doctor / admin.", x, cy + 12, Theme.FAINT);
        // personal
        Ui.text(ms, "GRADE PERSONAL (nume in campul de sus):", x, cy + 28, Theme.MUTED);
        int rx = x;
        for (JsonObject r : list(S(), "ranks")) {
            final String rid = s(r, "id");
            int rw = Ui.width(s(r, "label")) + 14;
            button(ms, s(r, "label"), rx, cy + 40, rw, 15, mx, my, !fName.getValue().trim().isEmpty(), Theme.PANEL_3,
                () -> MedicalClient.act("staff_set", obj("name", fName.getValue().trim(), "rank", rid, "center", centerId())));
            rx += rw + 3;
        }
        ghost(ms, "SCOATE DIN PERSONAL", rx + 4, cy + 40, 120, 15, mx, my, () -> MedicalClient.act("staff_remove", obj("name", fName.getValue().trim())));
    }
}
