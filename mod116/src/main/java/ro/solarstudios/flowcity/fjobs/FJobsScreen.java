package ro.solarstudios.flowcity.fjobs;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import ro.solarstudios.flowcity.cars.client.Sk;
import ro.solarstudios.flowcity.client.ui.FlowScreen;
import ro.solarstudios.flowcity.client.ui.Gfx;
import ro.solarstudios.flowcity.client.ui.Ui;
import ro.solarstudios.flowcity.compat.GuiGraphics;
import ro.solarstudios.flowcity.module.JsonClientModule;

/**
 * FlowCity Job Center: ecran complet, tema inchisa cyan/albastru, bara laterala (Acasa, Joburi disponibile, Joburile mele, Joburi speciale,
 * Profil profesional, Echipamente, Istoric activitate, Clasament angajati), carduri cu ilustratii vectoriale, fereastra de detalii si administrare
 * (doar pentru cei cu flowcity.fjobs.admin; serverul re-verifica). Clientul nu decide nimic: toate datele vin de la server (FJobsClient.data).
 * Layout propriu (design pe 640 x 360, scalat), inspirat doar ca structura de aplicatii de joburi, fara asset-uri copiate.
 */
public final class FJobsScreen extends FlowScreen {
    private static final int W = 640;
    private static final int H = 360;
    private static final int SIDE = 128;
    private static final int CX = SIDE + 14;           // inceputul zonei de continut
    private static final int CW = W - CX - 12;
    private static final int COLS = 3;
    private static final int GAP = 10;
    private static final int CARD_W = (CW - GAP * (COLS - 1)) / COLS;
    private static final int CARD_H = 128;
    private static final int TOP = 62;                 // sub antet
    private static final int VIEW_H = H - TOP - 10;
    /** Deschide direct detaliile unui job (NPC: fjobs open <jucator> <job>). */
    public void focus(String id) {
        page = 1;
        detail = id;
    }

    private String search = "";
    private boolean searchFocus;
    private String cat = "";

    private static final String[] NAV = {"Acasă", "Joburi disponibile", "Joburile mele", "Joburi speciale", "Profil profesional", "Echipamente", "Istoric activitate", "Clasament angajați"};
    private static final int P_HOME = 0;
    private static final int P_PROFILE = 4;
    private static final int P_GEAR = 5;
    private static final int P_HISTORY = 6;
    private static final int P_TOP = 7;
    private static final int BLUE = 0xFF3B82F6;
    private static final int VIOLET = 0xFFF59E0B;   // accent auriu FlowCity (numele ramane din versiunea veche)
    private static final int VIOLET_D = 0xFFB45309;
    private static final int BG_SIDE = 0xF0070C18;
    private static final int CARD = 0xFF161F33;
    private static final int CARD_HOT = 0xFF1E2942;

    private int page;
    private String detail = "";
    private boolean admin;
    private float scroll;
    private float scrollTarget;
    private float scale = 1f;
    private float offX;
    private float offY;
    private final long born = System.currentTimeMillis();

    public FJobsScreen() {
        super("Job Center", W, H);
    }

    @Override
    protected boolean framed() {
        return false;
    }

    @Override
    public void removed() {
        FJobsClient.closed();
    }

    // ------------------------------------------------------------------ date

    private static JsonObject data() {
        return FJobsClient.data;
    }

    private static JsonObject me() {
        JsonObject d = data();
        return d != null && d.has("me") && d.get("me").isJsonObject() ? d.getAsJsonObject("me") : new JsonObject();
    }

    private static List<JsonObject> jobs() {
        List<JsonObject> out = new ArrayList<>();
        JsonObject d = data();
        if (d == null || !d.has("jobs") || !d.get("jobs").isJsonArray()) return out;
        for (JsonElement e : d.getAsJsonArray("jobs")) if (e.isJsonObject()) out.add(e.getAsJsonObject());
        return out;
    }

    private static JsonObject jobById(String id) {
        for (JsonObject j : jobs()) if (id.equals(JsonClientModule.str(j, "id", ""))) return j;
        return null;
    }

    private static String s(JsonObject o, String k) {
        return JsonClientModule.str(o, k, "");
    }

    private static double n(JsonObject o, String k) {
        return JsonClientModule.num(o, k, 0);
    }

    private static boolean b(JsonObject o, String k) {
        return JsonClientModule.bool(o, k, false);
    }

    /** Categoria din filtrele Job Center: Transport, Tehnic, Construcții, Servicii, Alte ocupații. */
    private static String filterOf(JsonObject j) {
        String id = s(j, "id");
        if (id.equals("electrician") || id.equals("mechanic")) return "Tehnic";
        switch (s(j, "group")) {
            case "Transport": return "Transport";
            case "Constructii": return "Construcții";
            case "Servicii": return "Servicii";
            default: return "Alte ocupații";
        }
    }

    private boolean matches(JsonObject j) {
        if (!cat.isEmpty()) {
            if (!cat.equals(filterOf(j))) return false;
        }
        if (search.isEmpty()) return true;
        String q = search.toLowerCase(java.util.Locale.ROOT);
        return s(j, "name").toLowerCase(java.util.Locale.ROOT).contains(q) || s(j, "group").toLowerCase(java.util.Locale.ROOT).contains(q)
            || s(j, "desc").toLowerCase(java.util.Locale.ROOT).contains(q);
    }

    private List<JsonObject> pageJobs() {
        List<JsonObject> out = new ArrayList<>();
        String cur = s(me(), "job");
        for (JsonObject j : jobs()) {
            switch (page) {
                case 1:
                    if (matches(j)) out.add(j);
                    break;
                case 2:
                    if (s(j, "id").equals(cur) || n(j, "xp") > 0 || n(j, "level") > 0 || n(j, "shifts") > 0 || n(j, "earned") > 0) out.add(j);
                    break;
                case 3:
                    if ("special".equals(s(j, "category"))) out.add(j);
                    break;
                default:
                    break;
            }
        }
        return out;
    }

    private static int groupColor(String group, String category) {
        if ("special".equals(category)) return 0xFFF472B6;
        switch (group) {
            case "Resurse": return 0xFF34D399;
            case "Transport": return 0xFF4DA3FF;
            case "Servicii": return 0xFFFBBF24;
            case "Urgente": return 0xFFF87171;
            case "Constructii": return 0xFFFBBF24;
            case "Educatie": return 0xFF2DD4BF;
            default: return VIOLET;
        }
    }

    private static String statusLabel(JsonObject j) {
        if (!b(j, "active")) return "DEZACTIVAT";
        switch (s(j, "status")) {
            case "READY": return "FUNCȚIONAL";
            case "EXTERNAL": return "SISTEM EXTERN";
            default: return "ÎN PREGĂTIRE";
        }
    }

    private static int statusColor(JsonObject j) {
        if (!b(j, "active")) return Sk.BAD;
        switch (s(j, "status")) {
            case "READY": return Sk.GOOD;
            case "EXTERNAL": return Sk.ACC;
            default: return Sk.WARN;
        }
    }

    // ------------------------------------------------------------------ randare

    @Override
    protected void draw(GuiGraphics ms, int mx, int my) {
        float open = Math.min(1f, (System.currentTimeMillis() - born) / 280f);
        scale = Math.min(width / (float) W, height / (float) H);
        scale = Math.max(0.5f, Math.min(2.6f, scale));
        offX = width / 2f - W / 2f * scale;
        offY = height / 2f - H / 2f * scale;
        float lmx = (mx - offX) / scale;
        float lmy = (my - offY) / scale;
        admin = data() != null && b(data(), "admin");
        scroll += (scrollTarget - scroll) * 0.35f;
        ms.pose().pushPose();
        ms.pose().translate(offX, offY, 0);
        ms.pose().scale(scale, scale, scale);
        float l = -offX / scale;
        float t = -offY / scale;
        float r = (width - offX) / scale;
        float bt = (height - offY) / scale;
        Gfx.alpha = open;
        try {
            background(ms, l, t, r, bt);
            if (data() == null) {
                Gfx.text(ms, "Se încarcă Job Center...", W / 2f, H / 2f, 10, Sk.MUTED, 1, true, 0.5f);
                sidebar(ms, lmx, lmy, t, bt);
            } else {
                content(ms, lmx, lmy);
                sidebar(ms, lmx, lmy, t, bt);
                if (!detail.isEmpty()) detailModal(ms, lmx, lmy, l, t, r, bt);
            }
        } finally {
            Gfx.alpha = 1f;
            ms.pose().popPose();
        }
    }

    private void background(GuiGraphics ms, float l, float t, float r, float b) {
        Gfx.rrect(ms, l, t, r - l, b - t, 0, 0xFF0F172A, 0xFF050A1A);
        Gfx.scrim(ms, SIDE + 200, 0, 380, 190, 0x22F59E0B);
        Gfx.scrim(ms, W - 40, H, 300, 140, 0x12F59E0B);
        float tt = System.currentTimeMillis() / 1000f;
        for (int i = 0; i < 14; i++) {
            float x = l + ((i * 0.618f + 0.1f * (float) Math.sin(tt * 0.4f + i)) % 1f) * (r - l);
            float y = t + ((i * 0.37f + tt * (6f + (i % 5) * 3f) / (b - t)) % 1f) * (b - t);
            Gfx.disc(ms, x, y, 0.8f + (i % 3) * 0.5f, 0x22FFFFFF);
        }
    }

    private void sidebar(GuiGraphics ms, float lmx, float lmy, float t, float bt) {
        Gfx.rrect(ms, -offX / scale, t, SIDE + offX / scale, bt - t, 0, BG_SIDE);
        Gfx.rrect(ms, SIDE, t, 1, bt - t, 0, 0xFF222C42);
        Gfx.text(ms, "FLOWCITY", 16, 30, 6.4f, Sk.MUTED, 0, false, 1.6f);
        Gfx.text(ms, "Job Center", 16, 48, 15, Sk.WHITE, 0, true, 0f);
        for (int i = 0; i < NAV.length; i++) {
            float y = 62 + i * 27;
            boolean sel = page == i;
            boolean hot = Sk.in(lmx, lmy, 8, y, SIDE - 16, 26);
            if (sel) {
                Gfx.rrect(ms, 8, y, SIDE - 16, 26, 7, 0xFF2A2417, 0xFF211C12);
                Gfx.rrect(ms, 8, y + 5, 3, 16, 1.5f, VIOLET);
            } else if (hot) {
                Gfx.rrect(ms, 8, y, SIDE - 16, 26, 7, 0xFF18223A);
            }
            navIcon(ms, i, 24, y + 13, sel ? VIOLET : (hot ? Sk.WHITE : Sk.MUTED));
            Gfx.smallCaps(ms, NAV[i], 38, y + 16.5f, 7.6f, sel ? Sk.WHITE : (hot ? Sk.WHITE : Sk.MUTED), 0, false, 0.5f);
            final int pg = i;
            hitL(8, y, SIDE - 16, 26, () -> {
                if (pg == P_TOP) requestTop(topBy);
                if (pg == P_GEAR) requestShop();
                page = pg;
                scroll = 0;
                scrollTarget = 0;
                detail = "";
            });
        }
        JsonObject um = data() == null ? null : me();
        if (um != null) {
            String nm = s(um, "name");
            String cj0 = s(um, "job");
            JsonObject cjo = cj0.isEmpty() ? null : jobById(cj0);
            Gfx.rrect(ms, 8, H - 74, SIDE - 16, 32, 8, 0xFF121A2E);
            Gfx.disc(ms, 23, H - 58, 8, 0xFF2A2417);
            Gfx.ring(ms, 23, H - 58, 7, 8, VIOLET, VIOLET);
            Gfx.text(ms, nm.isEmpty() ? "?" : nm.substring(0, 1).toUpperCase(), 23, H - 55, 8, 0xFFFBBF24, 1, true, 0f);
            Gfx.text(ms, clip(nm, SIDE - 52, 7, true), 36, H - 60, 7, Sk.WHITE, 0, true, 0f);
            Gfx.text(ms, clip(cjo == null ? "fără job" : s(cjo, "name") + " · niv " + (int) n(um, "jobLevel"), SIDE - 52, 5.8f, false), 36, H - 50, 5.8f, Sk.MUTED, 0);
        }
        boolean hc = Sk.in(lmx, lmy, 12, H - 34, SIDE - 24, 22);
        Gfx.rrect(ms, 12, H - 34, SIDE - 24, 22, 7, hc ? 0xFF2C2719 : 0xFF1A2338);
        Gfx.text(ms, "ÎNCHIDE", SIDE / 2f, H - 19, 7.2f, hc ? Sk.WHITE : Sk.MUTED, 1, true, 0.8f);
        hitL(12, H - 34, SIDE - 24, 22, this::onClose);
    }

    private void navIcon(GuiGraphics ms, int i, float cx, float cy, int c) {
        switch (i) {
            case 0: // casa
                Gfx.poly(ms, new float[] {cx - 6, cy, cx, cy - 6, cx + 6, cy}, c);
                Gfx.rrect(ms, cx - 4, cy, 8, 6, 1, c);
                break;
            case 1: // grila
                for (int a = 0; a < 2; a++) for (int k = 0; k < 2; k++) Gfx.rrect(ms, cx - 6 + a * 7, cy - 6 + k * 7, 5, 5, 1, c);
                break;
            case 2: // servieta
                Gfx.rrect(ms, cx - 6, cy - 3, 12, 8, 1.5f, c);
                Gfx.rrect(ms, cx - 2.5f, cy - 6, 5, 3, 1, c);
                break;
            case 3: // bifa
                Gfx.line(ms, cx - 5, cy, cx - 1.5f, cy + 4, 1.8f, c);
                Gfx.line(ms, cx - 1.5f, cy + 4, cx + 6, cy - 5, 1.8f, c);
                break;
            case 4: // profil
                Gfx.disc(ms, cx, cy - 3, 3.2f, c);
                Gfx.rrect(ms, cx - 5.5f, cy + 1.5f, 11, 5.5f, 2.5f, c);
                break;
            case 5: // cheie (echipament)
                Gfx.line(ms, cx - 5, cy + 5, cx + 2, cy - 2, 2f, c);
                Gfx.ring(ms, cx + 3, cy - 3, 1.5f, 3.6f, c, c);
                break;
            case 7: // stea (clasament)
                Gfx.poly(ms, new float[] {cx, cy - 7, cx + 2, cy - 2, cx + 7, cy - 2, cx + 3, cy + 1.5f, cx + 4.5f, cy + 6.5f, cx, cy + 3.5f, cx - 4.5f, cy + 6.5f, cx - 3, cy + 1.5f, cx - 7, cy - 2, cx - 2, cy - 2}, c);
                break;
            case 6: // ceas
                Gfx.ring(ms, cx, cy, 5, 7, c, c);
                Gfx.line(ms, cx, cy, cx, cy - 4, 1.4f, c);
                Gfx.line(ms, cx, cy, cx + 3, cy + 1, 1.4f, c);
                break;
            default: // grafic
                Gfx.rrect(ms, cx - 6, cy, 3, 6, 0.5f, c);
                Gfx.rrect(ms, cx - 1.5f, cy - 4, 3, 10, 0.5f, c);
                Gfx.rrect(ms, cx + 3, cy - 7, 3, 13, 0.5f, c);
                break;
        }
    }

    private void content(GuiGraphics ms, float lmx, float lmy) {
        JsonObject m = me();
        Gfx.smallCaps(ms, page == 1 ? "Alege-ți drumul" : NAV[page], CX, 36, page == 1 ? 19 : 17, Sk.WHITE, 0, true, 0.6f);
        Gfx.text(ms, "FLOWCITY  ›  " + NAV[page].toUpperCase(), CX, 20, 6.2f, Sk.FAINT, 0, false, 1.3f);
        // solduri
        float bx = W - 12;
        String cash = "$" + Ui.money(n(m, "cash"));
        float cw = Gfx.width(cash, 8.5f, true) + 28;
        Gfx.rrect(ms, bx - cw, 14, cw, 24, 8, 0xFF1A2338);
        Gfx.disc(ms, bx - cw + 12, 26, 4.5f, 0xFF34D399);
        Gfx.text(ms, cash, bx - cw + 22, 29.5f, 8.5f, Sk.WHITE, 0, true, 0f);
        String lv = "NIVEL " + (int) n(m, "level");
        float lw = Gfx.width(lv, 7.5f, true) + 20;
        Gfx.rrect(ms, bx - cw - 8 - lw, 14, lw, 24, 8, 0xFF2A2417);
        Gfx.text(ms, lv, bx - cw - 8 - lw / 2f, 29, 7.5f, 0xFFFBBF24, 1, true, 0.5f);
        JsonObject sl = data().has("slots") && data().get("slots").isJsonObject() ? data().getAsJsonObject("slots") : null;
        if (sl != null) {
            String st = "SLOT " + (int) n(sl, "used") + "/" + (int) n(sl, "max");
            float sw2 = Gfx.width(st, 7.5f, true) + 20;
            Gfx.rrect(ms, bx - cw - 8 - lw - 8 - sw2, 14, sw2, 24, 8, 0xFF1A2338);
            Gfx.text(ms, st, bx - cw - 8 - lw - 8 - sw2 / 2f, 29, 7.5f, n(sl, "used") >= n(sl, "max") ? Sk.WARN : Sk.MUTED, 1, true, 0.5f);
        }
        switch (page) {
            case P_HOME:
                home(ms, lmx, lmy);
                break;
            case P_HISTORY:
                history(ms, lmx, lmy);
                break;
            case P_PROFILE:
                stats(ms);
                break;
            case P_GEAR:
                gearPage(ms, lmx, lmy);
                break;
            case P_TOP:
                topPage(ms, lmx, lmy);
                break;
            default:
                grid(ms, lmx, lmy);
                break;
        }
    }

    // ---- Acasa

    private void home(GuiGraphics ms, float lmx, float lmy) {
        JsonObject m = me();
        String cur = s(m, "job");
        JsonObject cj = cur.isEmpty() ? null : jobById(cur);
        Gfx.smallCaps(ms, "Bun venit, " + s(m, "name") + "!", CX, 62, 9.5f, Sk.WHITE, 0, true, 0.5f);
        Gfx.text(ms, "Alege un job, începe tura și crește în nivel. Totul se validează pe server.", CX, 75, 6.8f, Sk.MUTED, 0);
        int avail = 0;
        for (JsonObject j : jobs()) if (b(j, "canHire")) avail++;
        float tw = (CW - GAP * 3) / 4f;
        tile(ms, CX, 86, tw, "JOBURI DISPONIBILE", String.valueOf(avail), VIOLET);
        tile(ms, CX + (tw + GAP), 86, tw, "JOB ACTUAL", cj == null ? "Niciunul" : s(cj, "name"), 0xFF4DA3FF);
        tile(ms, CX + (tw + GAP) * 2, 86, tw, "BANI CÂȘTIGAȚI", "$" + Ui.money(n(m, "totalEarned")), 0xFF34D399);
        tile(ms, CX + (tw + GAP) * 3, 86, tw, "XP TOTAL", String.valueOf((long) n(m, "totalXp")), 0xFFFBBF24);
        // job curent + tura
        Gfx.rrect(ms, CX, 142, CW, 52, 10, CARD);
        if (cj == null) {
            Gfx.text(ms, "Nu ai niciun job.", CX + 14, 164, 9, Sk.WHITE, 0, true, 0f);
            Gfx.text(ms, "Alege din Toate joburile sau din recomandările de mai jos.", CX + 14, 178, 6.8f, Sk.MUTED, 0);
        } else {
            int col = groupColor(s(cj, "group"), s(cj, "category"));
            art(ms, cj, CX + 8, 148, 40, 40, col);
            Gfx.text(ms, s(cj, "name"), CX + 56, 162, 9.5f, Sk.WHITE, 0, true, 0f);
            double need = n(m, "jobXpNeed");
            Gfx.text(ms, s(m, "jobRank") + "  ·  Nivel " + (int) n(m, "jobLevel") + (need > 0 ? "  ·  " + (long) n(m, "jobXp") + " / " + (long) need + " XP" : "  ·  MAX"), CX + 56, 175, 6.8f, Sk.MUTED, 0);
            Gfx.bar(ms, CX + 56, 181, 170, 5, need > 0 ? (float) (n(m, "jobXp") / need) : 1f, 0xFF222C42, VIOLET);
            boolean shift = b(m, "inShift");
            boolean paused = b(m, "paused");
            if (shift) {
                Gfx.text(ms, (paused ? "PAUZĂ  " + Ui.duration((long) n(m, "pauseSec")) : "TURĂ ACTIVĂ  " + Ui.duration((long) n(m, "shiftSec"))), CX + CW - 270, 160, 7, paused ? Sk.WARN : Sk.GOOD, 0, true, 0.4f);
                Gfx.text(ms, "+$" + Ui.money(n(m, "shiftEarned")) + "  ·  " + (int) n(m, "shiftMissions") + " activități", CX + CW - 270, 172, 6.8f, Sk.MUTED, 0);
                smallButton(ms, paused ? "RELUARE" : "PAUZĂ", CX + CW - 166, 156, 60, 24, lmx, lmy, true, false, () -> FJobsClient.request(paused ? "resume" : "pause", new JsonObject()));
            }
            smallButton(ms, shift ? "FINALIZEAZĂ" : "ÎNCEPE TURA", CX + CW - 100, 156, 88, 24, lmx, lmy, true, !shift, () -> FJobsClient.request(shift ? "end" : "start", new JsonObject()));
        }
        // recomandate + populare
        List<JsonObject> rec = byIds("recommended");
        List<JsonObject> pop = byIds("popular");
        Gfx.text(ms, "RECOMANDATE", CX, 210, 6.4f, Sk.MUTED, 0, false, 1.4f);
        miniRow(ms, lmx, lmy, rec, 216, "Nimic de recomandat acum.");
        Gfx.text(ms, "POPULARE", CX, 286, 6.4f, Sk.MUTED, 0, false, 1.4f);
        miniRow(ms, lmx, lmy, pop, 292, "Încă nu lucrează nimeni.");
    }

    private List<JsonObject> byIds(String key) {
        List<JsonObject> out = new ArrayList<>();
        JsonObject d = data();
        if (d == null || !d.has(key) || !d.get(key).isJsonArray()) return out;
        for (JsonElement e : d.getAsJsonArray(key)) {
            JsonObject j = jobById(e.getAsString());
            if (j != null) out.add(j);
        }
        return out;
    }

    private void tile(GuiGraphics ms, float x, float y, float w, String label, String value, int color) {
        Gfx.rrect(ms, x, y, w, 46, 10, CARD);
        Gfx.rrect(ms, x, y + 10, 3, 26, 1.5f, color);
        Gfx.text(ms, label, x + 12, y + 16, 5.8f, Sk.FAINT, 0, false, 1.1f);
        Gfx.text(ms, clip(value, w - 20, 10.5f, true), x + 12, y + 35, 10.5f, Sk.WHITE, 0, true, 0f);
    }

    private void miniRow(GuiGraphics ms, float lmx, float lmy, List<JsonObject> list, float y, String empty) {
        if (list.isEmpty()) {
            Gfx.rrect(ms, CX, y, CW, 56, 10, CARD);
            Gfx.text(ms, empty, CX + CW / 2f, y + 32, 7, Sk.FAINT, 1);
            return;
        }
        for (int i = 0; i < list.size() && i < COLS; i++) {
            JsonObject j = list.get(i);
            float x = CX + i * (CARD_W + GAP);
            boolean hot = Sk.in(lmx, lmy, x, y, CARD_W, 56);
            Gfx.rrect(ms, x, y, CARD_W, 56, 10, hot ? CARD_HOT : CARD);
            art(ms, j, x + 8, y + 8, 40, 40, groupColor(s(j, "group"), s(j, "category")));
            Gfx.text(ms, clip(s(j, "name"), CARD_W - 64, 8.5f, true), x + 56, y + 24, 8.5f, Sk.WHITE, 0, true, 0f);
            Gfx.text(ms, "≈ $" + (long) n(j, "estPay") + "/oră", x + 56, y + 37, 6.8f, Sk.GOOD, 0);
            Gfx.text(ms, s(j, "difficulty"), x + 56, y + 48, 6.2f, Sk.MUTED, 0);
            final String id = s(j, "id");
            hitL(x, y, CARD_W, 56, () -> detail = id);
        }
    }

    // ---- Grila de carduri

    /** Pagina "Joburi disponibile": titlu editorial + cautare + filtre in zona fixa, apoi recomandarea si grila in zona derulabila. */
    private int gTop() {
        return page == 1 ? 82 : TOP;
    }

    private int gH() {
        return H - gTop() - 10;
    }

    private JsonObject featured() {
        if (page != 1 || !search.isEmpty() || !cat.isEmpty() || data() == null) return null;
        List<JsonObject> r = byIds("recommended");
        return r.isEmpty() ? null : r.get(0);
    }

    private float maxScroll(int count) {
        int rows = (count + COLS - 1) / COLS;
        float f = featured() != null ? 58 : 0;
        return Math.max(0, f + rows * (CARD_H + GAP) - gH());
    }

    private void grid(GuiGraphics ms, float lmx, float lmy) {
        List<JsonObject> list = pageJobs();
        int gt = gTop();
        int gh = gH();
        if (page == 1) heading(ms, lmx, lmy);
        if (page == 3) Gfx.text(ms, "Joburi speciale: necesita permisiune / factiune (politie, medic, instructori...).", CX, 54, 6.6f, Sk.MUTED, 0);
        JsonObject feat = featured();
        float fOff = feat != null ? 58 : 0;
        if (list.isEmpty()) {
            Gfx.rrect(ms, CX, gt, CW, 80, 12, CARD);
            String msg = page == 2 ? "Nu ai încă niciun job. Alege unul din Joburi disponibile." : page == 3 ? "Nu există joburi speciale configurate." : !search.isEmpty() || !cat.isEmpty() ? "Niciun job nu se potrivește căutării." : "Nu există joburi configurate.";
            Gfx.text(ms, msg, CX + CW / 2f, gt + 44, 7.5f, Sk.MUTED, 1);
            return;
        }
        scrollTarget = Math.max(0, Math.min(maxScroll(list.size()), scrollTarget));
        Ui.scissor(Math.round(offX + CX * scale - 2), Math.round(offY + gt * scale), Math.round((CW + 4) * scale), Math.round(gh * scale));
        try {
            if (feat != null) featuredBanner(ms, feat, CX, gt - scroll, lmx, lmy, gt, gh);
            for (int i = 0; i < list.size(); i++) {
                float x = CX + (i % COLS) * (CARD_W + GAP);
                float y = gt + fOff + (i / COLS) * (CARD_H + GAP) - scroll;
                if (y + CARD_H < gt || y > gt + gh) continue;
                card(ms, list.get(i), x, y, lmx, lmy);
            }
        } finally {
            Ui.endScissor();
        }
        float ms2 = maxScroll(list.size());
        if (ms2 > 0) {
            float th = Math.max(24, gh * gh / (gh + ms2));
            float ty = gt + (gh - th) * (scroll / ms2);
            Gfx.rrect(ms, W - 8, gt, 2.5f, gh, 1.2f, 0xFF1A2338);
            Gfx.rrect(ms, W - 8, ty, 2.5f, th, 1.2f, VIOLET);
        }
    }

    /** Titlu editorial, cautare si filtre pe categorii (zona fixa a paginii Joburi disponibile). */
    private void heading(GuiGraphics ms, float lmx, float lmy) {
        Gfx.text(ms, "Construiește-ți o carieră în FlowCity: alege un job, începe tura și crește în nivel.", CX, 54, 6.8f, Sk.MUTED, 0);
        float sw = 150;
        boolean hot = Sk.in(lmx, lmy, CX, 60, sw, 16);
        Gfx.rrect(ms, CX, 60, sw, 16, 8, searchFocus ? 0xFF222C42 : hot ? 0xFF1E2942 : 0xFF1A2338);
        if (searchFocus) Gfx.rrect(ms, CX, 75, sw, 1, 0, VIOLET);
        Gfx.ring(ms, CX + 9, 67.5f, 2.2f, 3.4f, Sk.MUTED, Sk.MUTED);
        Gfx.line(ms, CX + 11.4f, 70, CX + 13.5f, 72.4f, 1.2f, Sk.MUTED);
        String shown = search.isEmpty() ? (searchFocus ? "" : "Caută o profesie...") : search;
        boolean blink = searchFocus && (System.currentTimeMillis() / 500) % 2 == 0;
        Gfx.text(ms, clip(shown, sw - 30, 6.8f, false) + (blink ? "|" : ""), CX + 19, 71, 6.8f, search.isEmpty() ? Sk.FAINT : Sk.WHITE, 0);
        hitL(CX, 60, sw, 16, () -> searchFocus = true);
        // filtre
        java.util.LinkedHashSet<String> cats = new java.util.LinkedHashSet<>(java.util.Arrays.asList("Transport", "Tehnic", "Construcții", "Servicii", "Alte ocupații"));
        float x = CX + sw + 10;
        List<String> all = new ArrayList<>();
        all.add("");
        all.addAll(cats);
        for (String c : all) {
            String label = c.isEmpty() ? "Toate" : c;
            float w = Gfx.width(label, 6.4f, true) + 14;
            if (x + w > CX + CW) break;
            boolean on = cat.equals(c);
            boolean h = Sk.in(lmx, lmy, x, 60, w, 16);
            Gfx.rrect(ms, x, 60, w, 16, 8, on ? 0xFF2A2417 : h ? 0xFF1E2942 : 0xFF1A2338);
            if (on) Gfx.rrect(ms, x + 5, 75, w - 10, 1, 0, VIOLET);
            Gfx.text(ms, label, x + w / 2f, 71, 6.4f, on ? 0xFFFBBF24 : Sk.MUTED, 1, true, 0.2f);
            final String cc = c;
            hitL(x, 60, w, 16, () -> {
                cat = cc;
                searchFocus = false;
                scroll = 0;
                scrollTarget = 0;
            });
            x += w + 5;
        }
    }

    /** Jobul recomandat (cel mai bine platit pe care il poti lua acum) ca banner mai mare, cu aceeasi identitate a cardurilor. */
    private void featuredBanner(GuiGraphics ms, JsonObject j, float x, float y, float lmx, float lmy, int gt, int gh) {
        boolean inView = lmy >= gt && lmy <= gt + gh;
        boolean hot = inView && Sk.in(lmx, lmy, x, y, CW, 50);
        int col = groupColor(s(j, "group"), s(j, "category"));
        Gfx.rrect(ms, x, y, CW, 50, 11, hot ? 0xFF1E2942 : 0xFF161F33);
        Gfx.rrect(ms, x, y + 10, 3, 30, 1.5f, VIOLET);
        art(ms, j, x + 10, y + 5, 60, 40, col);
        Gfx.text(ms, "RECOMANDAT PENTRU TINE", x + 82, y + 15, 5.8f, VIOLET, 0, true, 1f);
        Gfx.text(ms, clip(s(j, "name"), 190, 10.5f, true), x + 82, y + 29, 10.5f, Sk.WHITE, 0, true, 0f);
        Gfx.text(ms, clip(s(j, "desc"), CW - 250, 6.4f, false), x + 82, y + 41, 6.4f, Sk.MUTED, 0);
        Gfx.text(ms, "≈ $" + (long) n(j, "estPay") + "/oră", x + CW - 122, y + 22, 8.2f, VIOLET, 2, true, 0f);
        Gfx.text(ms, "Nivel " + (int) n(j, "minLevel") + "+  ·  " + s(j, "difficulty"), x + CW - 122, y + 34, 6.2f, Sk.MUTED, 2);
        final String id = s(j, "id");
        smallButton(ms, "VEZI DETALII", x + CW - 112, y + 16, 100, 18, lmx, lmy, inView, true, () -> detail = id);
    }

    private void card(GuiGraphics ms, JsonObject j, float x, float y, float lmx, float lmy) {
        boolean inView = lmy >= gTop() && lmy <= gTop() + gH();
        boolean hot = inView && Sk.in(lmx, lmy, x, y, CARD_W, CARD_H);
        int col = groupColor(s(j, "group"), s(j, "category"));
        String cur = s(me(), "job");
        boolean mine = s(j, "id").equals(cur);
        Gfx.rrect(ms, x, y, CARD_W, CARD_H, 11, hot ? CARD_HOT : CARD);
        if (mine) Gfx.rrect(ms, x, y, CARD_W, 2.5f, 1.2f, VIOLET);
        art(ms, j, x + 6, y + 6, CARD_W - 12, 46, col);
        // status pe ilustratie
        String st = statusLabel(j);
        float sw = Gfx.width(st, 5.2f, true) + 10;
        Gfx.rrect(ms, x + CARD_W - 6 - sw - 4, y + 10, sw, 11, 5.5f, 0xCC0A0B0E);
        Gfx.disc(ms, x + CARD_W - 6 - sw + 1, y + 15.5f, 2, statusColor(j));
        Gfx.text(ms, st, x + CARD_W - 6 - sw / 2f - 1, y + 18.5f, 5.2f, Sk.WHITE, 1, true, 0.3f);
        if (b(j, "premium")) Gfx.text(ms, "PREMIUM", x + 12, y + 18.5f, 5.4f, 0xFFFBBF24, 0, true, 0.5f);
        Gfx.smallCaps(ms, clip(s(j, "name"), CARD_W - 16, 9, true), x + 8, y + 65, 9, Sk.WHITE, 0, true, 0.4f);
        Gfx.text(ms, s(j, "group") + "  ·  " + s(j, "difficulty"), x + 8, y + 76, 6.2f, Sk.MUTED, 0);
        Gfx.text(ms, "≈ $" + (long) n(j, "estPay") + "/oră  ·  " + (int) n(j, "estMinutes") + " min", x + 8, y + 87, 6.4f, Sk.GOOD, 0);
        int max = (int) n(j, "max");
        Gfx.text(ms, "Nivel " + (int) n(j, "minLevel") + "+  ·  " + (int) n(j, "employees") + (max > 0 ? "/" + max : "") + " angajați", x + 8, y + 97, 6.2f, Sk.FAINT, 0);
        float by = y + CARD_H - 24;
        final String id = s(j, "id");
        float half = (CARD_W - 20) / 2f;
        smallButton(ms, "VEZI DETALII", x + 8, by, half, 18, lmx, lmy, inView, false, () -> detail = id);
        if (mine) {
            smallButton(ms, "DEMISIONEAZĂ", x + 12 + half, by, half, 18, lmx, lmy, inView, false, () -> FJobsClient.request("quit", new JsonObject()));
        } else {
            boolean can = b(j, "canHire");
            smallButton(ms, "ANGAJEAZĂ-TE", x + 12 + half, by, half, 18, lmx, lmy, inView && can, true, () -> hire(id));
        }
    }

    private static void hire(String id) {
        JsonObject o = new JsonObject();
        o.addProperty("id", id);
        FJobsClient.request("hire", o);
    }

    // ---- Istoric / Statistici

    private int histScroll;
    private int histFilter; // 0 toate, 1 ture, 2 niveluri/recompense

    private void history(GuiGraphics ms, float lmx, float lmy) {
        String[] fl = {"TOATE", "TURE", "NIVELURI"};
        float fx = CX + CW;
        for (int i = fl.length - 1; i >= 0; i--) {
            float w = Gfx.width(fl[i], 6.2f, true) + 16;
            fx -= w;
            final int k = i;
            smallButton(ms, fl[i], fx, 44, w, 14, lmx, lmy, true, histFilter == i, () -> {
                histFilter = k;
                histScroll = 0;
            });
            fx -= 4;
        }
        JsonArray h = data().has("history") && data().get("history").isJsonArray() ? data().getAsJsonArray("history") : new JsonArray();
        if (h.size() == 0) {
            Gfx.rrect(ms, CX, TOP, CW, 80, 12, CARD);
            Gfx.text(ms, "Nicio activitate încă. Angajează-te și începe o tură.", CX + CW / 2f, TOP + 44, 7.5f, Sk.MUTED, 1);
            return;
        }
        List<JsonObject> rows = new ArrayList<>();
        for (JsonElement el : h) {
            JsonObject e = el.getAsJsonObject();
            String ty = s(e, "type");
            if (histFilter == 1 && !"shift".equals(ty)) continue;
            if (histFilter == 2 && !("level".equals(ty) || "reward".equals(ty))) continue;
            rows.add(e);
        }
        int rowH = 26;
        int vis = 9;
        histScroll = Math.max(0, Math.min(histScroll, Math.max(0, rows.size() - vis)));
        if (rows.isEmpty()) Gfx.text(ms, "Nimic in aceasta categorie.", CX + CW / 2f, TOP + 30, 7.5f, Sk.MUTED, 1);
        for (int i = histScroll; i < rows.size() && i < histScroll + vis; i++) {
            JsonObject e = rows.get(i);
            float y = TOP + (i - histScroll) * (rowH + 4);
            Gfx.rrect(ms, CX, y, CW, rowH, 8, CARD);
            String type = s(e, "type");
            int c = "shift".equals(type) ? Sk.GOOD : "level".equals(type) ? 0xFFFBBF24 : "hire".equals(type) ? VIOLET : Sk.MUTED;
            Gfx.rrect(ms, CX, y + 5, 3, rowH - 10, 1.5f, c);
            Gfx.text(ms, clip(s(e, "text"), CW - 150, 7.2f, false), CX + 12, y + 16.5f, 7.2f, Sk.WHITE, 0);
            Gfx.text(ms, ago((long) n(e, "ageSec")), CX + CW - 10, y + 11, 6, Sk.FAINT, 2);
            if (n(e, "money") > 0) {
                boolean buy = "buy".equals(type);
                Gfx.text(ms, (buy ? "-$" : "+$") + Ui.money(n(e, "money")), CX + CW - 10, y + 21, 7, buy ? Sk.BAD : Sk.GOOD, 2, true, 0f);
            }
        }
    }

    private static String ago(long sec) {
        if (sec < 60) return "acum";
        if (sec < 3600) return (sec / 60) + " min";
        if (sec < 86400) return (sec / 3600) + " h";
        return (sec / 86400) + " zile";
    }

    private void stats(GuiGraphics ms) {
        JsonObject m = me();
        timeline(ms, TOP + 186);
        // carte de vizita: nume, job, rang
        String cur = s(m, "job");
        JsonObject cj = cur.isEmpty() ? null : jobById(cur);
        Gfx.rrect(ms, CX, TOP - 18, CW, 14, 0, 0x00000000);
        Gfx.text(ms, s(m, "name") + "  ·  " + (cj == null ? "fara job" : s(cj, "name")) + "  ·  " + s(m, "rank").toUpperCase(), CX, TOP - 8, 7.4f, VIOLET, 0, true, 0.4f);
        float tw = (CW - GAP * 3) / 4f;
        double hours = n(m, "seconds") / 3600.0;
        tile(ms, CX, TOP - 2, tw, "BANI CÂȘTIGAȚI", "$" + Ui.money(n(m, "totalEarned")), 0xFF34D399);
        tile(ms, CX + tw + GAP, TOP - 2, tw, "ORE LUCRATE", String.format(java.util.Locale.ROOT, "%.1f h", hours), 0xFFFBBF24);
        tile(ms, CX + (tw + GAP) * 2, TOP - 2, tw, "ACTIVITĂȚI / TURE", (int) n(m, "missions") + " / " + (int) n(m, "shifts"), BLUE);
        String perf = hours >= 0.05 ? "$" + Ui.money(n(m, "totalEarned") / hours) + "/h" : "-";
        tile(ms, CX + (tw + GAP) * 3, TOP - 2, tw, "PERFORMANȚĂ", perf, VIOLET);
        Gfx.rrect(ms, CX, TOP + 52, CW, 46, 10, CARD);
        Gfx.text(ms, "NIVEL PROFESIONAL " + (int) n(m, "level") + "  ·  " + s(m, "rank").toUpperCase() + "  ·  " + (long) n(m, "totalXp") + " XP TOTAL", CX + 12, TOP + 70, 7.5f, Sk.WHITE, 0, true, 0.4f);
        double need = n(m, "xpNeed");
        Gfx.text(ms, need > 0 ? (long) n(m, "xp") + " / " + (long) need + " XP" : "NIVEL MAXIM", CX + CW - 12, TOP + 70, 7, Sk.MUTED, 2);
        Gfx.bar(ms, CX + 12, TOP + 78, CW - 24, 7, need > 0 ? (float) (n(m, "xp") / need) : 1f, 0xFF222C42, VIOLET);
        Gfx.text(ms, "CÂȘTIGURI PE JOB", CX, TOP + 114, 6.4f, Sk.MUTED, 0, false, 1.4f);
        List<JsonObject> js = new ArrayList<>();
        double top = 1;
        for (JsonObject j : jobs()) {
            if (n(j, "earned") > 0) {
                js.add(j);
                top = Math.max(top, n(j, "earned"));
            }
        }
        if (js.isEmpty()) {
            Gfx.text(ms, "Nu ai câștiguri înregistrate încă.", CX, TOP + 134, 7, Sk.FAINT, 0);
            return;
        }
        js.sort((a, c) -> Double.compare(n(c, "earned"), n(a, "earned")));
        for (int i = 0; i < js.size() && i < 3; i++) {
            JsonObject j = js.get(i);
            float y = TOP + 120 + i * 20;
            Gfx.text(ms, clip(s(j, "name"), 110, 7, false), CX, y + 9, 7, Sk.WHITE, 0);
            Gfx.bar(ms, CX + 120, y + 2, CW - 240, 7, (float) (n(j, "earned") / top), 0xFF222C42, groupColor(s(j, "group"), s(j, "category")));
            Gfx.text(ms, "$" + Ui.money(n(j, "earned")) + "  ·  niv " + (int) n(j, "level"), CX + CW, y + 9, 6.8f, Sk.MUTED, 2);
        }
    }

    /** Cronologia carierei: nivelurile cu rang si recompensele de nivel ale jobului curent (valori din config, serverul le plateste). */
    private void timeline(GuiGraphics ms, float y0) {
        JsonObject d = data();
        JsonObject m = me();
        int cur = m.has("jobLevel") ? (int) n(m, "jobLevel") : 0;
        java.util.TreeMap<Integer, String> ranks = new java.util.TreeMap<>();
        java.util.TreeMap<Integer, Double> rew = new java.util.TreeMap<>();
        for (com.google.gson.JsonElement e : arr(d, "ranks")) if (e.isJsonObject()) ranks.put((int) n(e.getAsJsonObject(), "level"), s(e.getAsJsonObject(), "name"));
        for (com.google.gson.JsonElement e : arr(d, "levelRewards")) if (e.isJsonObject()) rew.put((int) n(e.getAsJsonObject(), "level"), n(e.getAsJsonObject(), "money"));
        java.util.TreeSet<Integer> lv = new java.util.TreeSet<>();
        lv.addAll(ranks.keySet());
        lv.addAll(rew.keySet());
        if (lv.isEmpty()) return;
        int max = Math.max(50, lv.last());
        Gfx.text(ms, "CRONOLOGIA CARIEREI" + (m.has("jobLevel") ? "  ·  NIVEL JOB " + cur : "  ·  alege un job ca să o urmărești"), CX, y0, 6.4f, Sk.MUTED, 0, false, 1.4f);
        float lx = CX + 14;
        float lw = CW - 28;
        float ly = y0 + 24;
        Gfx.rrect(ms, lx, ly - 1, lw, 2, 1, 0xFF222C42);
        Gfx.rrect(ms, lx, ly - 1, Math.min(lw, lw * Math.min(cur, max) / max), 2, 1, VIOLET);
        for (int l : lv) {
            float x = lx + lw * Math.min(l, max) / max;
            boolean done = m.has("jobLevel") && cur >= l;
            Gfx.disc(ms, x, ly, 4.5f, done ? VIOLET : 0xFF222C42);
            if (!done) Gfx.ring(ms, x, ly, 3.5f, 4.5f, 0xFF334155, 0xFF334155);
            Gfx.text(ms, "NIV " + l, x, ly + 14, 5.6f, done ? Sk.WHITE : Sk.FAINT, 1, true, 0.3f);
            if (ranks.containsKey(l)) Gfx.text(ms, clip(ranks.get(l), 44, 5.8f, false), x, ly - 9, 5.8f, done ? 0xFFFBBF24 : Sk.MUTED, 1);
            if (rew.containsKey(l)) Gfx.text(ms, "+$" + (long) (double) rew.get(l), x, ly + 23, 5.8f, done ? Sk.GOOD : Sk.FAINT, 1, true, 0f);
        }
    }

    // ---- Echipamente: inventar profesional, magazin profesional, istoric achizitii

    private int gearTab; // 0 inventar, 1 magazin, 2 istoric
    private String shopJob = "";
    private String confirmBuy = "";
    private int confirmQty = 1;

    private static void requestShop() {
        FJobsClient.request("shop", new JsonObject());
    }

    private static JsonArray arr(JsonObject o, String k) {
        return o != null && o.has(k) && o.get(k).isJsonArray() ? o.getAsJsonArray(k) : new JsonArray();
    }

    private void gearPage(GuiGraphics ms, float lmx, float lmy) {
        JsonObject sh = FJobsClient.shop;
        if (sh == null) {
            requestShop();
            FJobsClient.shop = new JsonObject();
            sh = FJobsClient.shop;
        }
        String[] tabs = {"INVENTAR PROFESIONAL", "MAGAZIN PROFESIONAL", "ISTORIC ACHIZIȚII"};
        float tx = CX;
        for (int i = 0; i < tabs.length; i++) {
            float w = Gfx.width(tabs[i], 6.2f, true) + 18;
            final int k = i;
            smallButton(ms, tabs[i], tx, 44, w, 14, lmx, lmy, true, gearTab == i, () -> {
                gearTab = k;
                confirmBuy = "";
                requestShop();
            });
            tx += w + 4;
        }
        Gfx.text(ms, "$" + Ui.money(n(sh, "cash")), CX + CW, 54, 7.5f, Sk.GOOD, 2, true, 0f);
        if (gearTab == 2) {
            purchaseHistory(ms, sh);
            return;
        }
        String cur = s(sh, "current");
        List<JsonObject> js = new ArrayList<>();
        for (JsonElement e : arr(sh, "jobs")) js.add(e.getAsJsonObject());
        if (gearTab == 0) {
            JsonObject mj = null;
            for (JsonObject j : js) if (s(j, "id").equals(cur)) mj = j;
            if (mj == null) {
                Gfx.rrect(ms, CX, TOP, CW, 80, 12, CARD);
                Gfx.text(ms, cur.isEmpty() ? "Angajeaza-te intr-un job ca sa ai echipament profesional." : "Jobul tau nu are echipament dedicat.", CX + CW / 2f, TOP + 44, 7.5f, Sk.MUTED, 1);
                return;
            }
            itemList(ms, mj, CX, TOP + 2, CW, lmx, lmy, true);
            return;
        }
        // magazin: categorii (joburi) in stanga, articole in dreapta
        if (shopJob.isEmpty() && !js.isEmpty()) shopJob = cur.isEmpty() ? s(js.get(0), "id") : cur;
        float lw = 118;
        for (int i = 0; i < js.size() && i < 15; i++) {
            JsonObject j = js.get(i);
            float y = TOP + 2 + i * 17;
            boolean sel = s(j, "id").equals(shopJob);
            boolean hot = Sk.in(lmx, lmy, CX, y, lw, 15);
            Gfx.rrect(ms, CX, y, lw, 15, 5, sel ? 0xFF2A2417 : (hot ? 0xFF18223A : CARD));
            if (sel) Gfx.rrect(ms, CX, y + 3, 2, 9, 1, VIOLET);
            Gfx.text(ms, clip(s(j, "name"), lw - 24, 6.6f, sel), CX + 7, y + 10, 6.6f, sel ? Sk.WHITE : Sk.MUTED, 0, sel, 0f);
            if (b(j, "mine")) Gfx.disc(ms, CX + lw - 8, y + 7.5f, 2.2f, Sk.GOOD);
            final String id = s(j, "id");
            hitL(CX, y, lw, 15, () -> {
                shopJob = id;
                confirmBuy = "";
            });
        }
        JsonObject sj = null;
        for (JsonObject j : js) if (s(j, "id").equals(shopJob)) sj = j;
        if (sj != null) itemList(ms, sj, CX + lw + 8, TOP + 2, CW - lw - 8, lmx, lmy, false);
    }

    /** Lista de echipamente ale unui job: detinut, uzura, cerinte, pret si cumparare (cu confirmare). */
    private void itemList(GuiGraphics ms, JsonObject j, float x, float y, float w, float lmx, float lmy, boolean inventory) {
        boolean mine = b(j, "mine");
        Gfx.text(ms, s(j, "name") + "  ·  " + s(j, "group") + (mine ? "  ·  jobul tau (nivel " + (int) n(j, "level") + ")" : "  ·  doar angajatii pot cumpara"), x, y + 6, 6.6f, mine ? VIOLET : Sk.MUTED, 0, true, 0.2f);
        y += 12;
        JsonArray items = arr(j, "items");
        if (items.size() == 0) Gfx.text(ms, "Nimic de afisat.", x + w / 2f, y + 30, 7, Sk.MUTED, 1);
        for (int i = 0; i < items.size() && i < 8; i++) {
            JsonObject it = items.get(i).getAsJsonObject();
            float ry = y + i * 33;
            boolean req = b(it, "required");
            boolean cons = b(it, "consumable");
            int owned = (int) n(it, "owned");
            Gfx.rrect(ms, x, ry, w, 30, 8, CARD);
            Gfx.rrect(ms, x, ry + 6, 3, 18, 1.5f, req ? Sk.WARN : cons ? Sk.GOOD : VIOLET);
            Gfx.text(ms, clip(s(it, "name"), w * 0.45f, 7.4f, true), x + 10, ry + 11, 7.4f, Sk.WHITE, 0, true, 0f);
            String tags = (req ? "OBLIGATORIU" : cons ? "CONSUMABIL" : "UNEALTĂ") + ((int) n(it, "minLevel") > 0 ? "  ·  NIVEL " + (int) n(it, "minLevel") : "")
                + (n(it, "bonusPay") > 0 ? "  ·  +" + Math.round(n(it, "bonusPay") * 100) + "% PLATĂ" : "") + (n(it, "bonusXp") > 0 ? "  ·  +" + Math.round(n(it, "bonusXp") * 100) + "% XP" : "");
            Gfx.text(ms, clip(tags, w * 0.6f, 5.6f, true), x + 10, ry + 19.5f, 5.6f, req ? Sk.WARN : Sk.FAINT, 0, true, 0.3f);
            Gfx.text(ms, clip(s(it, "desc"), w * 0.6f, 5.8f, false), x + 10, ry + 27, 5.8f, Sk.MUTED, 0);
            // stare / uzura
            float sx = x + w * 0.62f;
            String own = owned > 0 ? "DEȚII " + owned + (cons ? "/" + (int) n(it, "max") : "") : "NU DEȚII";
            Gfx.text(ms, own, sx, ry + 11, 6.4f, owned > 0 ? Sk.GOOD : (req ? Sk.BAD : Sk.MUTED), 0, true, 0.3f);
            int uses = (int) n(it, "uses");
            int left = (int) n(it, "usesLeft");
            if (uses > 0 && owned > 0 && left >= 0) {
                float frac = Math.max(0, Math.min(1, left / (float) uses));
                Gfx.bar(ms, sx, ry + 16, 60, 4, frac, 0xFF222C42, frac < 0.25f ? Sk.BAD : frac < 0.5f ? Sk.WARN : Sk.GOOD);
                Gfx.text(ms, left + "/" + uses, sx + 64, ry + 20, 5.6f, Sk.MUTED, 0);
            } else if (uses > 0) {
                Gfx.text(ms, "Durabilitate: " + uses + " utilizari", sx, ry + 21, 5.6f, Sk.FAINT, 0);
            }
            final String id = s(it, "id");
            final String job = s(j, "id");
            boolean locked = b(it, "locked");
            boolean canBuy = mine && !locked && (cons ? owned < n(it, "max") : owned < Math.max(1, n(it, "max")));
            String key = job + ":" + id;
            float bx = x + w - 74;
            if (confirmBuy.equals(key)) {
                double price = n(it, "price") * (cons ? confirmQty : 1);
                if (cons) {
                    smallButton(ms, "-", bx - 46, ry + 7, 14, 16, lmx, lmy, confirmQty > 1, false, () -> confirmQty = Math.max(1, confirmQty - 1));
                    Gfx.text(ms, "x" + confirmQty, bx - 24, ry + 18, 6.6f, Sk.WHITE, 1, true, 0f);
                    smallButton(ms, "+", bx - 16, ry + 7, 14, 16, lmx, lmy, confirmQty < 8, false, () -> confirmQty = Math.min(8, confirmQty + 1));
                }
                smallButton(ms, "PLĂTEȘTE $" + Ui.money(price), bx, ry + 7, 70, 16, lmx, lmy, true, true, () -> {
                    JsonObject o = new JsonObject();
                    o.addProperty("job", job);
                    o.addProperty("id", id);
                    o.addProperty("qty", confirmQty);
                    FJobsClient.request("shop_buy", o);
                    confirmBuy = "";
                });
            } else {
                String lab = owned > 0 && !cons ? (inventory ? "ÎNLOCUIEȘTE" : "DEȚINUT") : "$" + Ui.money(n(it, "price")) + (n(it, "pack") > 1 ? " x" + (int) n(it, "pack") : "");
                boolean en = canBuy || (inventory && owned > 0 && !cons && mine && !locked);
                smallButton(ms, locked ? "NIVEL " + (int) n(it, "minLevel") : lab, bx, ry + 7, 70, 16, lmx, lmy, en && !(owned > 0 && !cons && !inventory), false, () -> {
                    confirmBuy = key;
                    confirmQty = 1;
                });
            }
        }
        if (inventory) {
            float by = y + Math.min(8, items.size()) * 33 + 4;
            Gfx.text(ms, "„Înlocuiește” cumpără un exemplar nou dacă cel vechi e uzat sau pierdut (în limita maximă). Echipamentul OBLIGATORIU e cerut la începutul turei.", x, by + 6, 5.8f, Sk.FAINT, 0);
        }
    }

    private void purchaseHistory(GuiGraphics ms, JsonObject sh) {
        JsonArray h = arr(sh, "history");
        if (h.size() == 0) {
            Gfx.rrect(ms, CX, TOP, CW, 60, 12, CARD);
            Gfx.text(ms, "Nu ai cumparat inca echipament.", CX + CW / 2f, TOP + 34, 7.5f, Sk.MUTED, 1);
            return;
        }
        for (int i = 0; i < h.size() && i < 10; i++) {
            JsonObject e = h.get(i).getAsJsonObject();
            float y = TOP + 2 + i * 26;
            Gfx.rrect(ms, CX, y, CW, 22, 7, CARD);
            Gfx.text(ms, clip(s(e, "text"), CW - 140, 7, false), CX + 10, y + 14, 7, Sk.WHITE, 0);
            Gfx.text(ms, ago((long) n(e, "ageSec")), CX + CW - 80, y + 14, 6, Sk.FAINT, 2);
            Gfx.text(ms, "-$" + Ui.money(n(e, "money")), CX + CW - 10, y + 14, 7, Sk.BAD, 2, true, 0f);
        }
    }

    // ---- Clasament

    private String topBy = "earned";

    private void requestTop(String by) {
        topBy = by;
        JsonObject o = new JsonObject();
        o.addProperty("by", by);
        FJobsClient.request("top", o);
    }

    private void topPage(GuiGraphics ms, float lmx, float lmy) {
        String[][] modes = {{"earned", "BANI"}, {"missions", "ACTIVITĂȚI"}, {"xp", "XP"}};
        float fx = CX + CW;
        for (int i = modes.length - 1; i >= 0; i--) {
            float w = Gfx.width(modes[i][1], 6.2f, true) + 16;
            fx -= w;
            final String k = modes[i][0];
            smallButton(ms, modes[i][1], fx, 44, w, 14, lmx, lmy, true, topBy.equals(k), () -> requestTop(k));
            fx -= 4;
        }
        JsonObject t = FJobsClient.top;
        if (t == null) {
            Gfx.text(ms, "Se încarcă clasamentul...", CX + CW / 2f, TOP + 40, 7.5f, Sk.MUTED, 1);
            return;
        }
        JsonArray items = t.has("items") && t.get("items").isJsonArray() ? t.getAsJsonArray("items") : new JsonArray();
        Gfx.text(ms, "#", CX + 10, TOP + 6, 6, Sk.FAINT, 0, true, 0.6f);
        Gfx.text(ms, "ANGAJAT", CX + 32, TOP + 6, 6, Sk.FAINT, 0, true, 0.6f);
        Gfx.text(ms, "JOB / RANG", CX + 170, TOP + 6, 6, Sk.FAINT, 0, true, 0.6f);
        Gfx.text(ms, "BANI", CX + CW - 150, TOP + 6, 6, Sk.FAINT, 2, true, 0.6f);
        Gfx.text(ms, "ACTIV.", CX + CW - 80, TOP + 6, 6, Sk.FAINT, 2, true, 0.6f);
        Gfx.text(ms, "XP", CX + CW - 12, TOP + 6, 6, Sk.FAINT, 2, true, 0.6f);
        if (items.size() == 0) Gfx.text(ms, "Încă nu a lucrat nimeni.", CX + CW / 2f, TOP + 40, 7.5f, Sk.MUTED, 1);
        for (int i = 0; i < items.size() && i < 12; i++) {
            JsonObject e = items.get(i).getAsJsonObject();
            float y = TOP + 12 + i * 21;
            boolean me = b(e, "me");
            Gfx.rrect(ms, CX, y, CW, 18, 6, me ? 0xFF2C2719 : CARD);
            int pos = (int) n(e, "pos");
            int pc = pos == 1 ? 0xFFFBBF24 : pos == 2 ? 0xFFCBD5E1 : pos == 3 ? 0xFFD97706 : Sk.MUTED;
            Gfx.text(ms, String.valueOf(pos), CX + 12, y + 12, 8, pc, 1, true, 0f);
            Gfx.text(ms, clip(s(e, "name"), 130, 7.4f, true), CX + 32, y + 12, 7.4f, Sk.WHITE, 0, true, 0f);
            Gfx.text(ms, clip(s(e, "job") + "  ·  " + s(e, "rank") + " (niv " + (int) n(e, "level") + ")", 170, 6.6f, false), CX + 170, y + 12, 6.6f, Sk.MUTED, 0);
            Gfx.text(ms, "$" + Ui.money(n(e, "earned")), CX + CW - 150, y + 12, 7, Sk.GOOD, 2, true, 0f);
            Gfx.text(ms, String.valueOf((int) n(e, "missions")), CX + CW - 80, y + 12, 7, Sk.WHITE, 2);
            Gfx.text(ms, String.valueOf((long) n(e, "xp")), CX + CW - 12, y + 12, 7, VIOLET, 2);
        }
        int mine = (int) n(t, "mine");
        Gfx.text(ms, mine > 0 ? "Locul tău: " + mine + " din " + (int) n(t, "total") : "Nu apari încă în clasament.", CX, H - 14, 6.6f, Sk.MUTED, 0);
    }

    // ------------------------------------------------------------------ fereastra de detalii + administrare

    private boolean adminOpen;
    private int group = 1;

    private void detailModal(GuiGraphics ms, float lmx, float lmy, float l, float t, float r, float bt) {
        JsonObject j = jobById(detail);
        if (j == null) {
            detail = "";
            return;
        }
        Gfx.rrect(ms, l, t, r - l, bt - t, 0, 0xB0050A14);
        hitL(l, t, r - l, bt - t, () -> {}); // blocheaza click-urile din spate
        float mw = 420;
        float mh = adminOpen && admin ? 300 : 262;
        float mx0 = (W - mw) / 2f;
        float my0 = (H - mh) / 2f;
        Gfx.rrect(ms, mx0, my0, mw, mh, 14, 0xFF161F33, 0xFF0F172A);
        int col = groupColor(s(j, "group"), s(j, "category"));
        art(ms, j, mx0 + 12, my0 + 12, 96, 70, col);
        Gfx.text(ms, s(j, "name"), mx0 + 120, my0 + 30, 14, Sk.WHITE, 0, true, 0f);
        Gfx.text(ms, s(j, "group") + "  ·  " + ("special".equals(s(j, "category")) ? "Job special" : "Job civil") + "  ·  " + s(j, "difficulty"), mx0 + 120, my0 + 43, 6.8f, Sk.MUTED, 0);
        String st = statusLabel(j);
        Gfx.disc(ms, mx0 + 123, my0 + 53, 2.5f, statusColor(j));
        Gfx.text(ms, st, mx0 + 130, my0 + 56, 6.6f, statusColor(j), 0, true, 0.4f);
        if (j.has("loc") && j.get("loc").isJsonObject()) {
            JsonObject lo = j.getAsJsonObject("loc");
            String where = "LOCAȚIE  " + (int) n(lo, "x") + ", " + (int) n(lo, "y") + ", " + (int) n(lo, "z");
            if (Minecraft.getInstance().player != null) {
                double dx = Minecraft.getInstance().player.getX() - n(lo, "x");
                double dz = Minecraft.getInstance().player.getZ() - n(lo, "z");
                where += "  ·  " + (int) Math.sqrt(dx * dx + dz * dz) + " m";
            }
            Gfx.text(ms, clip(where, 170, 6.4f, true), mx0 + mw - 40, my0 + 56, 6.4f, VIOLET, 2, true, 0.3f);
        }
        wrap(ms, s(j, "desc"), mx0 + 120, my0 + 69, mw - 132, 6.8f, Sk.MUTED, 2);
        boolean close = Sk.close(ms, mx0 + mw - 30, my0 + 8, lmx, lmy);
        hitL(mx0 + mw - 30, my0 + 8, 20, 20, () -> {
            detail = "";
            adminOpen = false;
        });
        if (adminOpen && admin && j.has("kind")) {
            adminCustom(ms, j, mx0, my0 + 86, mw, lmx, lmy);
            actionButtons(ms, j, mx0, my0 + mh - 34, mw, lmx, lmy);
            return;
        }
        // statistici
        float sy = my0 + 92;
        float cw = (mw - 24 - 8 * 3) / 4f;
        int max = (int) n(j, "max");
        miniStat(ms, mx0 + 12, sy, cw, "SALARIU EST.", "$" + (long) n(j, "estPay") + "/h");
        miniStat(ms, mx0 + 12 + (cw + 8), sy, cw, "DURATĂ", (int) n(j, "estMinutes") + " min");
        miniStat(ms, mx0 + 12 + (cw + 8) * 2, sy, cw, "NIVEL MINIM", String.valueOf((int) n(j, "minLevel")));
        miniStat(ms, mx0 + 12 + (cw + 8) * 3, sy, cw, "ANGAJAȚI", (int) n(j, "employees") + (max > 0 ? "/" + max : ""));
        // taskuri
        float ty = sy + 44;
        Gfx.text(ms, "RESPONSABILITĂȚI", mx0 + 12, ty, 6.2f, Sk.FAINT, 0, false, 1.3f);
        // echipamente obligatorii + cerinte (coloana dreapta)
        float ex = mx0 + mw / 2f + 10;
        Gfx.text(ms, "ECHIPAMENTE OBLIGATORII", ex, ty, 6.2f, Sk.FAINT, 0, false, 1.3f);
        JsonArray gl = j.has("gear") && j.get("gear").isJsonArray() ? j.getAsJsonArray("gear") : new JsonArray();
        int gi = 0;
        for (JsonElement ge : gl) {
            JsonObject go = ge.getAsJsonObject();
            if (!b(go, "required")) continue;
            if (gi >= 3) break;
            Gfx.disc(ms, ex + 4, ty + 11 + gi * 11 - 2.5f, 1.8f, Sk.WARN);
            Gfx.text(ms, clip(s(go, "name") + "  ·  $" + (long) n(go, "price"), mw / 2f - 30, 6.6f, false), ex + 12, ty + 11 + gi * 11, 6.6f, Sk.WHITE, 0);
            gi++;
        }
        if (gi == 0) Gfx.text(ms, "Nimic obligatoriu.", ex + 4, ty + 11, 6.6f, Sk.MUTED, 0);
        Gfx.text(ms, "CERINȚE: nivel profesional " + (int) n(j, "minLevel") + "+" + ("special".equals(s(j, "category")) ? " · permisiune" : ""), ex, ty + 46, 6f, Sk.MUTED, 0);
        JsonArray tasks = j.has("tasks") && j.get("tasks").isJsonArray() ? j.getAsJsonArray("tasks") : new JsonArray();
        for (int i = 0; i < tasks.size() && i < 4; i++) {
            Gfx.disc(ms, mx0 + 16, ty + 11 + i * 11 - 2.5f, 1.8f, col);
            Gfx.text(ms, clip(tasks.get(i).getAsString(), mw / 2f - 24, 6.8f, false), mx0 + 24, ty + 11 + i * 11, 6.8f, Sk.WHITE, 0);
        }
        // progres in job
        float py2 = ty + 58;
        double need = n(j, "xpNeed");
        Gfx.text(ms, s(j, "rank").toUpperCase() + "  ·  NIVELUL TĂU: " + (int) n(j, "level") + (need > 0 ? "   " + (long) n(j, "xp") + " / " + (long) need + " XP" : "   MAX"), mx0 + 12, py2, 6.6f, Sk.MUTED, 0, true, 0.3f);
        Gfx.bar(ms, mx0 + 12, py2 + 5, mw - 24, 5, need > 0 ? (float) (n(j, "xp") / need) : 1f, 0xFF222C42, VIOLET);
        String why = s(j, "why");
        if (!why.isEmpty() && !s(j, "id").equals(s(me(), "job"))) Gfx.text(ms, clip(why, mw - 24, 6.6f, false), mx0 + 12, py2 + 21, 6.6f, Sk.WARN, 0);
        else if (!s(j, "note").isEmpty()) Gfx.text(ms, clip(s(j, "note"), mw - 24, 6.6f, false), mx0 + 12, py2 + 21, 6.6f, Sk.MUTED, 0);
        // butoane
        float by = my0 + (adminOpen && admin ? 0 : mh) - 34;
        if (!(adminOpen && admin)) {
            actionButtons(ms, j, mx0, by, mw, lmx, lmy);
        } else {
            adminPanel(ms, j, mx0, my0 + 198, mw, lmx, lmy);
            actionButtons(ms, j, mx0, my0 + mh - 34, mw, lmx, lmy);
        }
    }

    private void actionButtons(GuiGraphics ms, JsonObject j, float mx0, float by, float mw, float lmx, float lmy) {
        final String id = s(j, "id");
        JsonObject m = me();
        boolean mine = id.equals(s(m, "job"));
        boolean shift = b(m, "inShift");
        float x = mx0 + 12;
        if (mine) {
            boolean paused = b(m, "paused");
            smallButton(ms, shift ? "FINALIZEAZĂ" : "ÎNCEPE TURA", x, by, 84, 24, lmx, lmy, true, !shift, () -> FJobsClient.request(shift ? "end" : "start", new JsonObject()));
            float nx = x + 90;
            if (shift) {
                smallButton(ms, paused ? "RELUARE" : "PAUZĂ", nx, by, 62, 24, lmx, lmy, true, false, () -> FJobsClient.request(paused ? "resume" : "pause", new JsonObject()));
                nx += 68;
            } else {
                smallButton(ms, "DEMISIONEAZĂ", nx, by, 84, 24, lmx, lmy, true, false, () -> FJobsClient.request("quit", new JsonObject()));
                nx += 90;
            }
            if ((j.has("kind") || b(j, "hasGear")) && "READY".equals(s(j, "status"))) smallButton(ms, "PANOU JOB", nx, by, 70, 24, lmx, lmy, true, false, FJobsClient::openPanel);
        } else {
            smallButton(ms, "ANGAJEAZĂ-TE", x, by, 118, 24, lmx, lmy, b(j, "canHire"), true, () -> hire(id));
        }
        if (admin) smallButton(ms, adminOpen ? "ASCUNDE ADMIN" : "ADMINISTRARE", mx0 + mw - 12 - 90, by, 90, 24, lmx, lmy, true, false, () -> adminOpen = !adminOpen);
    }

    /** Administrare pentru joburile cu activitate proprie: parametri generali + puncte pe tipuri (statii), adaugate unde stai in joc. */
    private void adminCustom(GuiGraphics ms, JsonObject j, float x0, float y0, float mw, float lmx, float lmy) {
        final String id = s(j, "id");
        Gfx.rrect(ms, x0 + 8, y0 - 2, mw - 16, 176, 8, 0xFF07101C);
        Gfx.text(ms, "ADMINISTRARE (server validează)", x0 + 14, y0 + 8, 5.8f, 0xFFFBBF24, 0, false, 1.1f);
        float x = x0 + 14;
        float y = y0 + 12;
        stepper(ms, "Salariu", (long) n(j, "estPay") + "", x, y, lmx, lmy, "estPay", id, n(j, "estPay"), 50);
        stepper(ms, "Nivel min", (int) n(j, "minLevel") + "", x + 100, y, lmx, lmy, "minLevel", id, n(j, "minLevel"), 1);
        stepper(ms, "Locuri", (int) n(j, "max") + "", x + 200, y, lmx, lmy, "max", id, n(j, "max"), 1);
        stepper(ms, "Mult. plata", String.format(java.util.Locale.ROOT, "%.2f", n(j, "payMult")), x + 300, y, lmx, lmy, "payMult", id, n(j, "payMult"), 0.1);
        float ty = y + 34;
        toggle(ms, "Activ", b(j, "active"), x, ty, lmx, lmy, "active", id);
        toggle(ms, "Premium", b(j, "premium"), x + 70, ty, lmx, lmy, "premium", id);
        Gfx.text(ms, "GRUP / LINIE / RUTĂ NR.", x + 150, ty + 9, 5.2f, Sk.FAINT, 0, false, 0.7f);
        smallButton(ms, "-", x + 262, ty - 4, 16, 18, lmx, lmy, group > 1, false, () -> group = Math.max(1, group - 1));
        Gfx.text(ms, String.valueOf(group), x + 292, ty + 9, 8, Sk.WHITE, 1, true, 0f);
        smallButton(ms, "+", x + 306, ty - 4, 16, 18, lmx, lmy, group < 99, false, () -> group = Math.min(99, group + 1));
        JsonArray sk = j.has("stations") && j.get("stations").isJsonArray() ? j.getAsJsonArray("stations") : new JsonArray();
        float ry = ty + 26;
        Gfx.text(ms, "PUNCTE (stai în joc unde vrei punctul, apoi apasă ADAUGĂ AICI)", x, ry, 5.4f, Sk.FAINT, 0, false, 0.6f);
        ry += 6;
        for (int i = 0; i < sk.size() && i < 4; i++) {
            JsonObject so = sk.get(i).getAsJsonObject();
            final String kind = s(so, "k");
            float yy = ry + i * 22;
            Gfx.text(ms, clip(s(so, "label") + " (" + (int) n(so, "n") + ")", 150, 6.6f, false), x, yy + 12, 6.6f, Sk.WHITE, 0);
            smallButton(ms, "+ ADAUGĂ AICI", x + 156, yy, 96, 18, lmx, lmy, true, true, () -> point(id, kind, "add", group));
            smallButton(ms, "- ULTIMUL", x + 256, yy, 70, 18, lmx, lmy, n(so, "n") > 0, false, () -> point(id, kind, "pop", group));
            smallButton(ms, "GOLEȘTE", x + 330, yy, 64, 18, lmx, lmy, n(so, "n") > 0, false, () -> point(id, kind, "clear", group));
        }
        String note = s(j, "note");
        if (!note.isEmpty()) Gfx.text(ms, clip(note, mw - 36, 5.8f, false), x, y0 + 166, 5.8f, Sk.WARN, 0);
    }

    private void adminPanel(GuiGraphics ms, JsonObject j, float x0, float y0, float mw, float lmx, float lmy) {
        final String id = s(j, "id");
        Gfx.rrect(ms, x0 + 8, y0 - 2, mw - 16, 66, 8, 0xFF07101C);
        Gfx.text(ms, "ADMINISTRARE (server validează)", x0 + 14, y0 + 8, 5.8f, 0xFFFBBF24, 0, false, 1.1f);
        float x = x0 + 14;
        float y = y0 + 14;
        stepper(ms, "Salariu", (long) n(j, "estPay") + "", x, y, lmx, lmy, "estPay", id, n(j, "estPay"), 50);
        stepper(ms, "Nivel min", (int) n(j, "minLevel") + "", x + 100, y, lmx, lmy, "minLevel", id, n(j, "minLevel"), 1);
        stepper(ms, "Locuri", (int) n(j, "max") + "", x + 200, y, lmx, lmy, "max", id, n(j, "max"), 1);
        stepper(ms, "Mult. plata", String.format(java.util.Locale.ROOT, "%.2f", n(j, "payMult")), x + 300, y, lmx, lmy, "payMult", id, n(j, "payMult"), 0.1);
        float ty = y + 30;
        toggle(ms, "Activ", b(j, "active"), x, ty, lmx, lmy, "active", id);
        toggle(ms, "Premium", b(j, "premium"), x + 70, ty, lmx, lmy, "premium", id);
        String act = s(j, "activity");
        if ("delivery".equals(act)) {
            smallButton(ms, "+RIDICARE (" + (int) n(j, "pickups") + ")", x + 150, ty - 4, 92, 18, lmx, lmy, true, false, () -> point(id, "pickups", "add"));
            smallButton(ms, "+LIVRARE (" + (int) n(j, "drops") + ")", x + 246, ty - 4, 92, 18, lmx, lmy, true, false, () -> point(id, "drops", "add"));
            smallButton(ms, "ȘTERGE", x + 342, ty - 4, 52, 18, lmx, lmy, true, false, () -> {
                point(id, "pickups", "clear");
                point(id, "drops", "clear");
            });
        } else if ("route".equals(act)) {
            smallButton(ms, "+CHECKPOINT (" + (int) n(j, "route") + ")", x + 150, ty - 4, 120, 18, lmx, lmy, true, false, () -> point(id, "route", "add"));
            smallButton(ms, "ȘTERGE TOATE", x + 276, ty - 4, 96, 18, lmx, lmy, true, false, () -> point(id, "route", "clear"));
        }
    }

    private void stepper(GuiGraphics ms, String label, String value, float x, float y, float lmx, float lmy, String field, String id, double cur, double step) {
        Gfx.text(ms, label.toUpperCase(), x, y + 8, 5.4f, Sk.FAINT, 0, false, 0.8f);
        smallButton(ms, "-", x, y + 11, 16, 14, lmx, lmy, true, false, () -> set(id, field, Math.max(0, cur - step)));
        Gfx.text(ms, value, x + 34, y + 22, 7.5f, Sk.WHITE, 1, true, 0f);
        smallButton(ms, "+", x + 52, y + 11, 16, 14, lmx, lmy, true, false, () -> set(id, field, cur + step));
    }

    private void toggle(GuiGraphics ms, String label, boolean on, float x, float y, float lmx, float lmy, String field, String id) {
        smallButton(ms, label + ": " + (on ? "DA" : "NU"), x, y - 4, 64, 18, lmx, lmy, true, on, () -> {
            JsonObject o = new JsonObject();
            o.addProperty("id", id);
            o.addProperty("field", field);
            o.addProperty("value", !on);
            FJobsClient.request("adm_set", o);
        });
    }

    private static void set(String id, String field, double value) {
        JsonObject o = new JsonObject();
        o.addProperty("id", id);
        o.addProperty("field", field);
        o.addProperty("value", value);
        FJobsClient.request("adm_set", o);
    }

    private static void point(String id, String kind, String op) {
        point(id, kind, op, 1);
    }

    private static void point(String id, String kind, String op, int group) {
        JsonObject o = new JsonObject();
        o.addProperty("id", id);
        o.addProperty("kind", kind);
        o.addProperty("op", op);
        o.addProperty("group", group);
        FJobsClient.request("adm_point", o);
    }

    private void miniStat(GuiGraphics ms, float x, float y, float w, String label, String value) {
        Gfx.rrect(ms, x, y, w, 36, 8, 0xFF0C1626);
        Gfx.text(ms, label, x + 8, y + 13, 5.4f, Sk.FAINT, 0, false, 0.9f);
        Gfx.text(ms, clip(value, w - 12, 9, true), x + 8, y + 28, 9, Sk.WHITE, 0, true, 0f);
    }

    // ------------------------------------------------------------------ componente comune

    private void smallButton(GuiGraphics ms, String label, float x, float y, float w, float h, float lmx, float lmy, boolean enabled, boolean filled, Runnable action) {
        boolean hot = enabled && Sk.in(lmx, lmy, x, y, w, h);
        int bg = !enabled ? 0xFF121A2E : filled ? (hot ? 0xFFFBBF24 : VIOLET) : (hot ? 0xFF263250 : 0xFF1E2942);
        int fg = !enabled ? Sk.FAINT : filled ? 0xFF17130A : (hot ? Sk.WHITE : 0xFFC9CBE0);
        Gfx.rrect(ms, x, y, w, h, Math.min(7, h / 2.5f), bg);
        Gfx.text(ms, label, x + w / 2f, y + h / 2f + 2.6f, Math.min(6.4f, h * 0.36f + 1.2f), fg, 1, true, 0.3f);
        if (enabled) hitL(x, y, w, h, action);
    }

    private void hitL(float x, float y, float w, float h, Runnable r) {
        hit(Math.round(offX + x * scale), Math.round(offY + y * scale), Math.max(1, Math.round(w * scale)), Math.max(1, Math.round(h * scale)), r);
    }

    private static String clip(String s, float max, float size, boolean xl) {
        if (Gfx.width(s, size, xl) <= max) return s;
        String r = s;
        while (r.length() > 1 && Gfx.width(r + "…", size, xl) > max) r = r.substring(0, r.length() - 1);
        return r.trim() + "…";
    }

    private void wrap(GuiGraphics ms, String text, float x, float y, float w, float size, int color, int maxLines) {
        String[] words = text.split(" ");
        StringBuilder line = new StringBuilder();
        int n = 0;
        for (String word : words) {
            String t = line.length() == 0 ? word : line + " " + word;
            if (Gfx.width(t, size, false) > w && line.length() > 0) {
                Gfx.text(ms, line.toString(), x, y + n * (size + 3.5f), size, color, 0);
                line = new StringBuilder(word);
                if (++n >= maxLines) return;
            } else {
                line = new StringBuilder(t);
            }
        }
        if (line.length() > 0 && n < maxLines) Gfx.text(ms, line.toString(), x, y + n * (size + 3.5f), size, color, 0);
    }

    // ------------------------------------------------------------------ ilustratii vectoriale (desenate din forme, fara texturi)

    private void art(GuiGraphics ms, JsonObject j, float x, float y, float w, float h, int col) {
        Gfx.rrect(ms, x, y, w, h, 9, Gfx.mixArgb(0xFF11162C, col, 0.38f), Gfx.mixArgb(0xFF0B0F20, col, 0.12f));
        float cx = x + w / 2f;
        float cy = y + h / 2f;
        Gfx.disc(ms, cx, cy, Math.min(w, h) * 0.46f, Gfx.fade(col, 0.22f));
        Gfx.disc(ms, x + w * 0.14f, y + h * 0.2f, 2.2f, 0x33FFFFFF);
        Gfx.disc(ms, x + w * 0.86f, y + h * 0.78f, 1.6f, 0x33FFFFFF);
        glyph(ms, s(j, "icon"), cx, cy, Math.min(w, h) * 0.32f, 0xFFFFFFFF, col);
    }

    private void glyph(GuiGraphics ms, String icon, float cx, float cy, float u, int c, int acc) {
        switch (icon) {
            case "pickaxe":
                Gfx.line(ms, cx - u * 0.8f, cy + u * 0.9f, cx + u * 0.7f, cy - u * 0.7f, u * 0.22f, 0xFFD6B58A);
                Gfx.poly(ms, new float[] {cx - u, cy - u * 0.3f, cx, cy - u * 1.1f, cx + u * 1.1f, cy - u * 0.3f, cx + u * 0.9f, cy - u * 0.6f, cx, cy - u * 0.8f, cx - u * 0.8f, cy - u * 0.6f}, c);
                break;
            case "axe":
                Gfx.line(ms, cx - u * 0.7f, cy + u, cx + u * 0.5f, cy - u * 0.8f, u * 0.22f, 0xFFD6B58A);
                Gfx.poly(ms, new float[] {cx + u * 0.1f, cy - u * 1.0f, cx + u * 1.1f, cy - u * 0.7f, cx + u * 1.0f, cy + u * 0.2f, cx + u * 0.3f, cy - u * 0.3f}, c);
                break;
            case "fish":
                Gfx.poly(ms, new float[] {cx - u * 1.1f, cy, cx - u * 0.3f, cy - u * 0.7f, cx + u * 0.7f, cy - u * 0.2f, cx + u * 0.7f, cy + u * 0.2f, cx - u * 0.3f, cy + u * 0.7f}, c);
                Gfx.poly(ms, new float[] {cx + u * 0.6f, cy, cx + u * 1.3f, cy - u * 0.6f, cx + u * 1.3f, cy + u * 0.6f}, c);
                Gfx.disc(ms, cx - u * 0.6f, cy - u * 0.15f, u * 0.12f, acc);
                break;
            case "wheat":
                Gfx.line(ms, cx, cy + u, cx, cy - u * 0.9f, u * 0.14f, c);
                for (int i = 0; i < 3; i++) {
                    float yy = cy - u * 0.6f + i * u * 0.5f;
                    Gfx.poly(ms, new float[] {cx, yy, cx - u * 0.6f, yy - u * 0.4f, cx - u * 0.3f, yy + u * 0.1f}, c);
                    Gfx.poly(ms, new float[] {cx, yy, cx + u * 0.6f, yy - u * 0.4f, cx + u * 0.3f, yy + u * 0.1f}, c);
                }
                break;
            case "trash":
                Gfx.rrect(ms, cx - u * 0.7f, cy - u * 0.5f, u * 1.4f, u * 1.5f, u * 0.15f, c);
                Gfx.rrect(ms, cx - u * 0.9f, cy - u * 0.8f, u * 1.8f, u * 0.25f, u * 0.1f, c);
                Gfx.rrect(ms, cx - u * 0.3f, cy - u * 1.0f, u * 0.6f, u * 0.2f, u * 0.1f, c);
                for (int i = -1; i <= 1; i++) Gfx.line(ms, cx + i * u * 0.35f, cy - u * 0.2f, cx + i * u * 0.35f, cy + u * 0.7f, u * 0.1f, acc);
                break;
            case "hammer":
                Gfx.line(ms, cx - u * 0.8f, cy + u * 0.9f, cx + u * 0.5f, cy - u * 0.4f, u * 0.22f, 0xFFD6B58A);
                Gfx.rrect(ms, cx - u * 0.1f, cy - u * 1.0f, u * 1.3f, u * 0.6f, u * 0.1f, c);
                break;
            case "bolt":
                Gfx.poly(ms, new float[] {cx + u * 0.3f, cy - u * 1.1f, cx - u * 0.7f, cy + u * 0.1f, cx - u * 0.05f, cy + u * 0.1f, cx - u * 0.3f, cy + u * 1.1f, cx + u * 0.7f, cy - u * 0.2f, cx + u * 0.05f, cy - u * 0.2f}, 0xFFFBBF24);
                break;
            case "box":
            case "pallet":
                Gfx.rrect(ms, cx - u * 0.9f, cy - u * 0.6f, u * 1.8f, u * 1.5f, u * 0.12f, c);
                Gfx.rrect(ms, cx - u * 0.9f, cy - u * 0.6f, u * 1.8f, u * 0.4f, u * 0.1f, acc);
                Gfx.rrect(ms, cx - u * 0.12f, cy - u * 0.6f, u * 0.24f, u * 1.5f, 0, acc);
                break;
            case "mail":
                Gfx.rrect(ms, cx - u, cy - u * 0.6f, u * 2f, u * 1.3f, u * 0.14f, c);
                Gfx.line(ms, cx - u, cy - u * 0.55f, cx, cy + u * 0.15f, u * 0.14f, acc);
                Gfx.line(ms, cx + u, cy - u * 0.55f, cx, cy + u * 0.15f, u * 0.14f, acc);
                break;
            case "pizza":
                Gfx.poly(ms, new float[] {cx - u * 0.95f, cy - u * 0.7f, cx + u * 0.95f, cy - u * 0.7f, cx, cy + u * 1.0f}, 0xFFFBBF24);
                Gfx.rrect(ms, cx - u * 0.95f, cy - u * 0.85f, u * 1.9f, u * 0.25f, u * 0.12f, 0xFFD6935A);
                Gfx.disc(ms, cx - u * 0.2f, cy - u * 0.2f, u * 0.16f, 0xFFF87171);
                Gfx.disc(ms, cx + u * 0.25f, cy + u * 0.05f, u * 0.16f, 0xFFF87171);
                break;
            case "truck":
                Gfx.rrect(ms, cx - u * 1.1f, cy - u * 0.7f, u * 1.4f, u * 1.1f, u * 0.1f, c);
                Gfx.poly(ms, new float[] {cx + u * 0.4f, cy - u * 0.3f, cx + u * 0.8f, cy - u * 0.3f, cx + u * 1.1f, cy + u * 0.1f, cx + u * 1.1f, cy + u * 0.4f, cx + u * 0.4f, cy + u * 0.4f}, c);
                Gfx.disc(ms, cx - u * 0.6f, cy + u * 0.55f, u * 0.28f, acc);
                Gfx.disc(ms, cx + u * 0.7f, cy + u * 0.55f, u * 0.28f, acc);
                break;
            case "bus":
            case "taxi":
                Gfx.rrect(ms, cx - u * 1.1f, cy - u * 0.7f, u * 2.2f, u * 1.4f, u * 0.25f, "taxi".equals(icon) ? 0xFFFBBF24 : c);
                Gfx.rrect(ms, cx - u * 0.9f, cy - u * 0.5f, u * 1.8f, u * 0.55f, u * 0.1f, 0xFF1B2A4A);
                Gfx.disc(ms, cx - u * 0.6f, cy + u * 0.75f, u * 0.26f, 0xFF0B0F20);
                Gfx.disc(ms, cx + u * 0.6f, cy + u * 0.75f, u * 0.26f, 0xFF0B0F20);
                break;
            case "anchor":
                Gfx.ring(ms, cx, cy - u * 0.8f, u * 0.2f, u * 0.38f, c, c);
                Gfx.line(ms, cx, cy - u * 0.5f, cx, cy + u * 0.9f, u * 0.2f, c);
                Gfx.line(ms, cx - u * 0.5f, cy - u * 0.2f, cx + u * 0.5f, cy - u * 0.2f, u * 0.2f, c);
                Gfx.line(ms, cx - u * 0.9f, cy + u * 0.3f, cx, cy + u * 0.95f, u * 0.2f, c);
                Gfx.line(ms, cx + u * 0.9f, cy + u * 0.3f, cx, cy + u * 0.95f, u * 0.2f, c);
                break;
            case "window":
                Gfx.rrect(ms, cx - u * 0.8f, cy - u * 0.9f, u * 1.6f, u * 1.8f, u * 0.15f, c);
                Gfx.rrect(ms, cx - u * 0.65f, cy - u * 0.75f, u * 1.3f, u * 1.5f, u * 0.1f, 0xFF4DA3FF);
                Gfx.line(ms, cx, cy - u * 0.75f, cx, cy + u * 0.75f, u * 0.1f, c);
                Gfx.line(ms, cx - u * 0.65f, cy, cx + u * 0.65f, cy, u * 0.1f, c);
                break;
            case "flame":
                Gfx.poly(ms, new float[] {cx, cy - u * 1.2f, cx + u * 0.7f, cy - u * 0.1f, cx + u * 0.6f, cy + u * 0.7f, cx, cy + u * 1.0f, cx - u * 0.6f, cy + u * 0.7f, cx - u * 0.7f, cy - u * 0.1f, cx - u * 0.2f, cy - u * 0.4f}, 0xFFF87171);
                Gfx.poly(ms, new float[] {cx, cy - u * 0.3f, cx + u * 0.35f, cy + u * 0.3f, cx, cy + u * 0.8f, cx - u * 0.35f, cy + u * 0.3f}, 0xFFFBBF24);
                break;
            case "lifebuoy":
                Gfx.ring(ms, cx, cy, u * 0.45f, u * 1.0f, 0xFFF87171, 0xFFF87171);
                for (int i = 0; i < 4; i++) {
                    double a = Math.PI / 4 + i * Math.PI / 2;
                    Gfx.line(ms, cx + (float) Math.cos(a) * u * 0.5f, cy + (float) Math.sin(a) * u * 0.5f, cx + (float) Math.cos(a) * u * 0.95f, cy + (float) Math.sin(a) * u * 0.95f, u * 0.3f, i % 2 == 0 ? c : 0xFFF87171);
                }
                break;
            case "broom":
                Gfx.line(ms, cx + u * 0.9f, cy - u * 0.9f, cx - u * 0.2f, cy + u * 0.3f, u * 0.18f, 0xFFD6B58A);
                Gfx.poly(ms, new float[] {cx - u * 0.1f, cy + u * 0.1f, cx - u * 0.9f, cy + u * 0.9f, cx + u * 0.3f, cy + u * 0.8f, cx + u * 0.4f, cy + u * 0.3f}, c);
                break;
            case "wrench":
                Gfx.line(ms, cx - u * 0.8f, cy + u * 0.8f, cx + u * 0.4f, cy - u * 0.4f, u * 0.26f, c);
                Gfx.ring(ms, cx + u * 0.6f, cy - u * 0.6f, u * 0.28f, u * 0.55f, c, c);
                break;
            case "cross":
                Gfx.rrect(ms, cx - u * 0.35f, cy - u * 1.0f, u * 0.7f, u * 2.0f, u * 0.12f, 0xFFF87171);
                Gfx.rrect(ms, cx - u * 1.0f, cy - u * 0.35f, u * 2.0f, u * 0.7f, u * 0.12f, 0xFFF87171);
                break;
            case "shield":
                Gfx.poly(ms, new float[] {cx - u * 0.9f, cy - u * 0.9f, cx + u * 0.9f, cy - u * 0.9f, cx + u * 0.9f, cy + u * 0.1f, cx, cy + u * 1.1f, cx - u * 0.9f, cy + u * 0.1f}, 0xFF4DA3FF);
                Gfx.poly(ms, new float[] {cx, cy - u * 0.5f, cx + u * 0.25f, cy, cx + u * 0.6f, cy, cx + u * 0.3f, cy + u * 0.3f, cx + u * 0.4f, cy + u * 0.7f, cx, cy + u * 0.45f, cx - u * 0.4f, cy + u * 0.7f, cx - u * 0.3f, cy + u * 0.3f, cx - u * 0.6f, cy, cx - u * 0.25f, cy}, 0xFFFBBF24);
                break;
            case "steering":
                Gfx.ring(ms, cx, cy, u * 0.8f, u * 1.0f, c, c);
                Gfx.line(ms, cx - u * 0.8f, cy, cx + u * 0.8f, cy, u * 0.16f, c);
                Gfx.line(ms, cx, cy, cx, cy + u * 0.9f, u * 0.16f, c);
                Gfx.disc(ms, cx, cy, u * 0.25f, acc);
                break;
            case "plane":
                Gfx.poly(ms, new float[] {cx - u * 1.1f, cy, cx + u * 1.1f, cy - u * 0.15f, cx + u * 1.1f, cy + u * 0.15f}, c);
                Gfx.poly(ms, new float[] {cx - u * 0.1f, cy, cx - u * 0.6f, cy - u * 0.9f, cx + u * 0.1f, cy - u * 0.9f, cx + u * 0.5f, cy}, c);
                Gfx.poly(ms, new float[] {cx - u * 0.1f, cy, cx - u * 0.6f, cy + u * 0.9f, cx + u * 0.1f, cy + u * 0.9f, cx + u * 0.5f, cy}, c);
                break;
            case "fuel":
                Gfx.rrect(ms, cx - u * 0.7f, cy - u * 0.9f, u * 1.1f, u * 1.8f, u * 0.14f, c);
                Gfx.rrect(ms, cx - u * 0.5f, cy - u * 0.7f, u * 0.7f, u * 0.5f, u * 0.08f, acc);
                Gfx.line(ms, cx + u * 0.4f, cy - u * 0.4f, cx + u * 0.9f, cy - u * 0.1f, u * 0.14f, c);
                Gfx.line(ms, cx + u * 0.9f, cy - u * 0.1f, cx + u * 0.9f, cy + u * 0.6f, u * 0.14f, c);
                break;
            default: // servieta generica
                Gfx.rrect(ms, cx - u * 1.0f, cy - u * 0.5f, u * 2.0f, u * 1.4f, u * 0.18f, c);
                Gfx.rrect(ms, cx - u * 0.35f, cy - u * 0.9f, u * 0.7f, u * 0.4f, u * 0.1f, c);
                Gfx.rrect(ms, cx - u * 1.0f, cy + u * 0.05f, u * 2.0f, u * 0.14f, 0, acc);
                break;
        }
    }

    // ------------------------------------------------------------------ input

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        if (page == P_HISTORY) {
            histScroll += delta > 0 ? -1 : 1;
            return true;
        }
        if (!detail.isEmpty() || page == 0 || page > 3) return true;
        scrollTarget = Math.max(0, Math.min(maxScroll(pageJobs().size()), scrollTarget - (float) delta * 40f));
        return true;
    }

    @Override
    public boolean charTyped(char c, int mods) {
        if (searchFocus && page == 1 && detail.isEmpty() && c >= 32 && c != 127 && search.length() < 24) {
            search += c;
            scroll = 0;
            scrollTarget = 0;
            return true;
        }
        return super.charTyped(c, mods);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (searchFocus && detail.isEmpty()) {
            if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_BACKSPACE) {
                if (!search.isEmpty()) search = search.substring(0, search.length() - 1);
                return true;
            }
            if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE || key == org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER) {
                searchFocus = false;
                return true;
            }
        }
        if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE && !detail.isEmpty()) {
            detail = "";
            adminOpen = false;
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(null);
    }
}
