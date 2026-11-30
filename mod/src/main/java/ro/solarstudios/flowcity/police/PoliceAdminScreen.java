package ro.solarstudios.flowcity.police;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.text.SimpleDateFormat;
import java.util.Date;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import ro.solarstudios.flowcity.client.ui.FScreen;
import ro.solarstudios.flowcity.client.ui.FTheme;
import ro.solarstudios.flowcity.client.ui.FUi;
import ro.solarstudios.flowcity.client.ui.Gfx;

/**
 * FAdmin > POLICE: BODYCAM MANAGEMENT (inregistrari, stocare pe ofiter, deblocare, stergere manuala cu motiv) si HANDCUFFS MANAGEMENT
 * (cine e incatusat acum, eliberare administrativa cu motiv, istoric). Serverul verifica dreptul si noteaza fiecare actiune in jurnalul FAdmin.
 */
public final class PoliceAdminScreen extends FScreen {
    private static final int W = 780;
    private static final int H = 450;
    private static final SimpleDateFormat DATE = new SimpleDateFormat("dd.MM HH:mm");

    private int tabIx;
    private int scroll;
    private long selSession;
    private String selUuid = "";

    public PoliceAdminScreen() {
        super("Police", W, H);
    }

    /** Apelat din FAdmin. */
    public static void open() {
        PoliceFxClient.admData = null;
        PoliceFxClient.evRequest("adm.get", null);
        Minecraft.getInstance().setScreen(new PoliceAdminScreen());
    }

    private static String s(JsonObject o, String k) {
        return o.has(k) && o.get(k).isJsonPrimitive() ? o.get(k).getAsString() : "";
    }

    private static long l(JsonObject o, String k) {
        return o.has(k) && o.get(k).isJsonPrimitive() ? o.get(k).getAsLong() : 0L;
    }

    private static boolean b(JsonObject o, String k) {
        return o.has(k) && o.get(k).isJsonPrimitive() && o.get(k).getAsBoolean();
    }

    private static JsonArray arr(JsonObject o, String k) {
        return o.has(k) && o.get(k).isJsonArray() ? o.getAsJsonArray(k) : new JsonArray();
    }

    private static String mb(long bytes) {
        return String.format(java.util.Locale.ROOT, "%.1f MB", bytes / 1048576.0);
    }

    @Override
    protected void paint(GuiGraphics g, int mx, int my) {
        shell(g);
        top(g, "POLICE", "Bodycam si catuse: dovezi, stocare, eliberari, istoric", mx, my);
        JsonObject d = PoliceFxClient.admData;
        if (d == null) {
            FUi.empty(g, "clock", "Se incarca...", "Daca nu apare nimic, nu ai dreptul flowcity.police.admin.", W / 2f, H / 2f, 320);
            return;
        }
        float cx = 18;
        cx += chipAt(g, "pa-t0", "BODYCAM", cx, 58, 18, tabIx == 0, mx, my, () -> select(0)) + 6;
        chipAt(g, "pa-t1", "CATUSE", cx, 58, 18, tabIx == 1, mx, my, () -> select(1));
        btn(g, "pa-ref", "REIMPROSPATEAZA", null, W - 170, 58, 150, 18, FUi.SOFT, true, mx, my, () -> PoliceFxClient.evRequest("adm.get", null));
        if (tabIx == 0) bodycam(g, d, mx, my);
        else cuffs(g, d, mx, my);
        drawModal(g, "Confirmi?", "Actiunea se noteaza in jurnalul FAdmin cu motivul scris.", "CONFIRMA", "RENUNTA", true, mx, my);
    }

    private void select(int t) {
        tabIx = t;
        scroll = 0;
        selSession = 0;
        selUuid = "";
    }

    private void bodycam(GuiGraphics g, JsonObject d, int mx, int my) {
        JsonArray rows = arr(d, "bodycam");
        t(g, "INREGISTRARI (" + rows.size() + ")   Limita pe ofiter: " + (l(d, "limitMb") <= 0 ? "fara" : l(d, "limitMb") + " MB"), 18, 96, 6f, FTheme.FAINT);
        int vis = 13;
        scroll = Math.max(0, Math.min(scroll, Math.max(0, rows.size() - vis)));
        for (int r = 0; r < vis && scroll + r < rows.size(); r++) {
            final JsonObject o = rows.get(scroll + r).getAsJsonObject();
            final long sid = l(o, "session");
            float y = 102 + r * 22;
            Gfx.rrect(g, 18, y, 480, 20, 6f, sid == selSession ? FTheme.alpha(FTheme.OK, 40) : FTheme.BG2);
            boolean del = b(o, "deleted");
            Gfx.disc(g, 28, y + 10, 3f, del ? FTheme.FAINT : "COMPLETE".equals(s(o, "status")) ? FTheme.OK : FTheme.DANGER);
            t(g, "#" + sid + "  " + clip(s(o, "officer"), 90, 6.6f, true), 38, y + 13, 6.6f, del ? FTheme.FAINT : FTheme.TEXT);
            t(g, (l(o, "ms") / 60000) + ":" + String.format("%02d", (l(o, "ms") / 1000) % 60) + "  " + mb(l(o, "bytes")), 190, y + 13, 6.2f, FTheme.MUTED);
            t(g, DATE.format(new Date(l(o, "ts"))), 290, y + 13, 6f, FTheme.FAINT);
            tr(g, del ? "STERS" : b(o, "locked") ? "BLOCAT " + clip(s(o, "ref"), 50, 5.6f, true) : s(o, "status"), 492, y + 13, 5.8f, b(o, "locked") ? FTheme.WARN : FTheme.MUTED);
            hit(18, (int) y, 480, 20, () -> selSession = sid);
        }
        FUi.scrollbar(g, 500, 102, vis * 22, rows.size() * 22, vis * 22, scroll * 22);
        // stocare pe ofiter
        t(g, "STOCARE PE OFITER", 526, 96, 6f, FTheme.FAINT);
        JsonArray use = arr(d, "usage");
        for (int i = 0; i < Math.min(8, use.size()); i++) {
            JsonObject u = use.get(i).getAsJsonObject();
            t(g, clip(s(u, "officer"), 110, 6.4f, true), 526, 116 + i * 14, 6.4f, FTheme.TEXT);
            tr(g, l(u, "count") + " / " + mb(l(u, "bytes")), 762, 116 + i * 14, 6f, FTheme.MUTED);
        }
        // actiuni
        t(g, selSession > 0 ? "DOVADA #" + selSession : "Alege o inregistrare", 526, 262, 6.6f, FTheme.TEXT);
        input(g, "rs", "motiv (obligatoriu)", 526, 270, 236, 18, 80, mx, my);
        btn(g, "pa-unlock", "DEBLOCHEAZA", null, 526, 296, 114, 20, FUi.SOFT, selSession > 0, mx, my, () -> post("adm.unlock", "session", selSession));
        btn(g, "pa-del", "STERGE", null, 648, 296, 114, 20, FUi.DANGER, selSession > 0, mx, my, () -> openModal(() -> post("adm.delete", "session", selSession)));
        t(g, "Videoclipul real ramane pe calculatorul ofiterului; stergerea il scoate si de acolo la urmatoarea lui conectare.", 526, 336, 5.6f, FTheme.FAINT);
    }

    private void cuffs(GuiGraphics g, JsonObject d, int mx, int my) {
        JsonArray rows = arr(d, "cuffs");
        t(g, "INCATUSATI ACUM (" + rows.size() + ")", 18, 96, 6f, FTheme.FAINT);
        int vis = 6;
        for (int r = 0; r < Math.min(vis, rows.size()); r++) {
            final JsonObject o = rows.get(r).getAsJsonObject();
            final String uid = s(o, "uuid");
            float y = 102 + r * 22;
            Gfx.rrect(g, 18, y, 480, 20, 6f, uid.equals(selUuid) ? FTheme.alpha(FTheme.OK, 40) : FTheme.BG2);
            Gfx.disc(g, 28, y + 10, 3f, b(o, "online") ? FTheme.OK : FTheme.FAINT);
            t(g, clip(s(o, "name"), 110, 6.6f, true), 38, y + 13, 6.6f, FTheme.TEXT);
            t(g, "de " + clip(s(o, "by"), 80, 6.2f, true), 170, y + 13, 6.2f, FTheme.MUTED);
            t(g, DATE.format(new Date(l(o, "since"))), 280, y + 13, 6f, FTheme.FAINT);
            tr(g, b(o, "escort") ? "ESCORTAT" : "", 492, y + 13, 5.8f, FTheme.WARN);
            hit(18, (int) y, 480, 20, () -> selUuid = uid);
        }
        if (rows.size() == 0) t(g, "Nimeni nu e incatusat in acest moment.", 18, 120, 6.6f, FTheme.FAINT);
        t(g, "ELIBERARE ADMINISTRATIVA", 526, 96, 6f, FTheme.FAINT);
        input(g, "rr", "motiv (obligatoriu)", 526, 104, 236, 18, 80, mx, my);
        btn(g, "pa-rel", "ELIBEREAZA", null, 526, 130, 236, 20, FUi.DANGER, !selUuid.isEmpty(), mx, my, () -> openModal(() -> {
            JsonObject b = new JsonObject();
            b.addProperty("uuid", selUuid);
            b.addProperty("reason", text("rr"));
            PoliceFxClient.evRequest("adm.release", b);
        }));
        t(g, "ISTORIC (ultimele evenimente)", 18, 252, 6f, FTheme.FAINT);
        JsonArray h = arr(d, "hist");
        for (int i = 0; i < Math.min(8, h.size()); i++) {
            JsonObject e = h.get(i).getAsJsonObject();
            float y = 258 + i * 21;
            Gfx.rrect(g, 18, y, 744, 19, 6f, FTheme.BG2);
            t(g, DATE.format(new Date(l(e, "ts"))), 26, y + 12.5f, 5.8f, FTheme.FAINT);
            t(g, s(e, "event"), 84, y + 12.5f, 6.2f, FTheme.TEXT);
            t(g, clip(s(e, "target") + "  /  " + s(e, "officer"), 260, 6.2f, true), 190, y + 12.5f, 6.2f, FTheme.MUTED);
            tr(g, clip(s(e, "detail"), 220, 5.8f, true), 754, y + 12.5f, 5.8f, FTheme.FAINT);
        }
    }

    private void post(String action, String key, long val) {
        JsonObject b = new JsonObject();
        b.addProperty(key, val);
        b.addProperty("reason", text("rs"));
        PoliceFxClient.evRequest(action, b);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        scroll -= (int) Math.signum(delta);
        return true;
    }
}
