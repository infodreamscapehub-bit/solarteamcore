package ro.solarstudios.flowcity.notify;

import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import ro.solarstudios.flowcity.client.ui.FScreen;
import ro.solarstudios.flowcity.client.ui.FTheme;
import ro.solarstudios.flowcity.client.ui.FUi;
import ro.solarstudios.flowcity.client.ui.Gfx;
import ro.solarstudios.flowcity.client.ui.Ui;
import ro.solarstudios.flowcity.compat.GuiGraphics;

/**
 * FAdmin > Notificari (Notification Manager): pentru fiecare categorie se schimba pozitia, prioritatea, durata, sunetul,
 * volumul si activarea; limitele anti-spam; jurnalul si erorile. Totul se aplica pe server (nu se poate cere de la client
 * fara permisiune), iar jucatorii primesc imediat catalogul nou. Se poate previzualiza orice categorie.
 */
public final class NotifyAdminScreen extends FScreen {
    private static final int W = 580;
    private static final int H = 340;
    private static final String[] TABS = {"CATEGORII", "LIMITE", "JURNAL", "ERORI"};
    private static final String[] POS = {"TOP", "RIGHT", "LEFT", "CENTER", "COMPACT"};
    private static final String[] POS_L = {"SUS", "DREAPTA", "STÂNGA", "CENTRU", "COMPACT"};
    private static final String[] PRIO = {"LOW", "NORMAL", "IMPORTANT", "HIGH", "CRITICAL"};
    private static final String[] PRIO_L = {"LOW", "NORMAL", "IMPORTANT", "HIGH", "CRITICAL"};
    private static final String[] SND = {"notify", "message", "money", "alert", "payday", "ring", "none"};
    private static final float[] VOLS = {0f, 0.25f, 0.5f, 0.75f, 1f};
    private static final double[] RATE = {1, 2, 4, 8, 16};
    private static final double[] BURST = {4, 8, 16, 32};
    private static final long[] WINDOW = {2000, 4000, 8000, 15000};

    private int tab;
    private int scroll;
    private int logScroll;
    private String sel = "";
    private long lastPoll;

    private NotifyAdminScreen() {
        super("Notification Manager", W, H);
    }

    /** Apelat din FAdmin: cere datele si deschide ecranul. */
    public static void open() {
        NotifyClient.adminSend("adm.get", null);
        Minecraft.getInstance().setScreen(new NotifyAdminScreen());
    }

    @Override
    public void tick() {
        super.tick();
        long now = System.currentTimeMillis();
        if (tab >= 2 && now - lastPoll > 4000) {
            lastPoll = now;
            NotifyClient.adminSend("adm.get", null);
        }
    }

    private void set(String id, String field, String value) {
        JsonObject o = new JsonObject();
        o.addProperty("id", id);
        o.addProperty("f", field);
        o.addProperty("v", value);
        NotifyClient.adminSend("adm.set", o);
    }

    @Override
    protected void paint(GuiGraphics g, int mx, int my) {
        shell(g);
        top(g, "NOTIFICATION MANAGER", "Categorii, priorități, sunete și limite pentru tot serverul.", mx, my);
        float x = 18;
        for (int i = 0; i < TABS.length; i++) {
            final int k = i;
            x += chipAt(g, "na-t" + i, TABS[i], x, 58, 17, tab == i, mx, my, () -> tab = k);
        }
        if (!NotifyAdminState.loaded) {
            FUi.loading(g, W / 2f, H / 2f + 20, System.currentTimeMillis() / 1000f, FTheme.accent);
            return;
        }
        switch (tab) {
            case 0: categories(g, mx, my); break;
            case 1: limits(g, mx, my); break;
            case 2: entries(g, NotifyAdminState.log, mx, my); break;
            default: entries(g, NotifyAdminState.errors, mx, my); break;
        }
    }

    // ------------------------------------------------------------------ categorii

    private void categories(GuiGraphics g, int mx, int my) {
        List<String[]> rows = new ArrayList<>();
        String lastGroup = "";
        for (NotifyCatalog.Cat c : NotifyCatalog.CATS.values()) {
            if (!c.group.equals(lastGroup)) {
                lastGroup = c.group;
                String lab = NotifyCatalog.GROUPS.get(c.group);
                rows.add(new String[] {"#", lab == null ? c.group : lab});
            }
            rows.add(new String[] {c.id, c.label});
        }
        if (sel.isEmpty() && !NotifyCatalog.CATS.isEmpty()) sel = NotifyCatalog.CATS.keySet().iterator().next();
        float top = 84;
        int vis = (int) ((H - 12 - top) / 17);
        scroll = Math.max(0, Math.min(scroll, Math.max(0, rows.size() - vis)));
        FTheme.panel(g, 14, top - 4, 200, H - 12 - top + 4, 10f, FTheme.BG2, FTheme.LINE);
        float y = top;
        for (int i = scroll; i < Math.min(rows.size(), scroll + vis); i++) {
            String[] r = rows.get(i);
            if (r[0].equals("#")) {
                t(g, r[1].toUpperCase(), 24, y + 11, 5.8f, FTheme.FAINT);
            } else {
                NotifyCatalog.Cat c = NotifyCatalog.get(r[0]);
                boolean on = r[0].equals(sel);
                if (on) Gfx.rrect(g, 18, y, 192, 16, 6, FTheme.alpha(FTheme.accent, 46));
                else if (FUi.in(mx, my, 18, y, 192, 16)) Gfx.rrect(g, 18, y, 192, 16, 6, FTheme.alpha(0xFFFFFF, 12));
                Gfx.disc(g, 29, y + 8, 3f, c.argb());
                t(g, clip(c.label, 120, 7.4f, true), 38, y + 11, 7.4f, c.enabled ? FTheme.TEXT : FTheme.FAINT);
                t(g, c.pos.substring(0, Math.min(3, c.pos.length())), 196, y + 11, 5.6f, FTheme.FAINT);
                final String id = r[0];
                hit(18, (int) y, 192, 16, () -> sel = id);
            }
            y += 17;
        }
        FUi.scrollbar(g, 210, top, vis * 17, rows.size() * 17, vis * 17, scroll * 17);
        if (!sel.isEmpty()) detail(g, NotifyCatalog.get(sel), mx, my);
    }

    private void detail(GuiGraphics g, NotifyCatalog.Cat c, int mx, int my) {
        float x = 228;
        float w = W - x - 18;
        FTheme.panel(g, x - 6, 80, w + 12, H - 92, 10f, FTheme.BG2, FTheme.LINE);
        NotifyIcons.badge(g, c.icon, x + 16, 102, 11f, c.argb(), 1f);
        tx(g, clip(c.label, w - 150, 10f, true), x + 36, 100, 10f, FTheme.TEXT);
        t(g, c.id + " · " + c.group, x + 36, 111, 6.2f, FTheme.FAINT);
        // activare
        float tg = x + w - 44;
        if (c.mandatory) {
            FUi.icon(g, "lock", tg + 17, 100, 12, FTheme.FAINT);
            t(g, "OBLIGATORIE", tg - 30, 120, 5.6f, FTheme.FAINT);
        } else {
            FUi.toggle(g, "na-en", tg, 92, c.enabled, mx, my);
            hit((int) tg - 2, 90, 38, 22, () -> set(c.id, "enabled", String.valueOf(!c.enabled)));
        }
        float y = 124;
        y = chips(g, "pos", "POZIȚIE", y, x, POS_L, indexOf(POS, c.pos), mx, my, i -> set(c.id, "pos", POS[i]));
        y = chips(g, "pri", "PRIORITATE", y, x, PRIO_L, c.prio, mx, my, i -> set(c.id, "prio", PRIO[i]));
        // durata
        t(g, "DURATĂ PE ECRAN", x, y + 8, 5.8f, FTheme.FAINT);
        float by = y + 12;
        btn(g, "na-dm", "-", null, x, by, 24, 16, FUi.SOFT, c.ms > 1500, mx, my, () -> set(c.id, "ms", String.valueOf(Math.max(1500, c.ms - 500))));
        tc(g, String.format(java.util.Locale.ROOT, "%.1f s", c.ms / 1000f), x + 54, by + 11.4f, 8f, FTheme.TEXT);
        btn(g, "na-dp", "+", null, x + 84, by, 24, 16, FUi.SOFT, c.ms < 30000, mx, my, () -> set(c.id, "ms", String.valueOf(Math.min(30000, c.ms + 500))));
        y += 38;
        y = chips(g, "snd", "SUNET", y, x, SND, indexOf(SND, c.snd), mx, my, i -> set(c.id, "sound", SND[i]));
        String[] vl = {"0%", "25%", "50%", "75%", "100%"};
        int vi = 0;
        for (int i = 0; i < VOLS.length; i++) if (Math.abs(VOLS[i] - c.vol) < Math.abs(VOLS[vi] - c.vol)) vi = i;
        y = chips(g, "vol", "VOLUM", y, x, vl, vi, mx, my, i -> set(c.id, "vol", String.valueOf(VOLS[i])));
        btn(g, "na-test", "TEST", "bell", x, H - 36, 70, 18, FUi.PRIMARY, true, mx, my, () -> {
            JsonObject o = new JsonObject();
            o.addProperty("id", c.id);
            NotifyClient.adminSend("adm.test", o);
        });
        btn(g, "na-reset", "RESETARE", null, x + 76, H - 36, 80, 18, FUi.GHOST, true, mx, my, () -> {
            JsonObject o = new JsonObject();
            o.addProperty("id", c.id);
            NotifyClient.adminSend("adm.reset", o);
        });
    }

    private float chips(GuiGraphics g, String id, String label, float y, float x, String[] labels, int sel, int mx, int my, java.util.function.IntConsumer pick) {
        t(g, label, x, y + 8, 5.8f, FTheme.FAINT);
        float cx = x;
        for (int i = 0; i < labels.length; i++) {
            final int k = i;
            float cw = FUi.chipWidth(labels[i], 15, false);
            FUi.chip(g, "na-" + id + i, labels[i], cx, y + 12, cw, 15, i == sel, 0, mx, my);
            hit((int) cx, (int) y + 12, (int) cw, 15, () -> pick.accept(k));
            cx += cw + 3;
        }
        return y + 36;
    }

    private static int indexOf(String[] a, String v) {
        for (int i = 0; i < a.length; i++) if (a[i].equalsIgnoreCase(v)) return i;
        return 0;
    }

    // ------------------------------------------------------------------ limite

    private void limits(GuiGraphics g, int mx, int my) {
        float y = 92;
        tx(g, "LIMITE ANTI-SPAM", 18, y, 9f, FTheme.TEXT);
        t(g, "Se aplică pe jucător. Alertele critice trec mereu.", 18, y + 11, 6.4f, FTheme.MUTED);
        y += 26;
        String[] rl = new String[RATE.length];
        for (int i = 0; i < RATE.length; i++) rl[i] = (int) RATE[i] + "/s";
        int ri = 0;
        for (int i = 0; i < RATE.length; i++) if (Math.abs(RATE[i] - NotifyAdminState.perSecond) < Math.abs(RATE[ri] - NotifyAdminState.perSecond)) ri = i;
        y = chips(g, "rate", "NOTIFICĂRI PE SECUNDĂ", y, 18, rl, ri, mx, my, i -> limit(RATE[i], NotifyAdminState.burst, NotifyAdminState.window));
        String[] bl = new String[BURST.length];
        for (int i = 0; i < BURST.length; i++) bl[i] = String.valueOf((int) BURST[i]);
        int bi = 0;
        for (int i = 0; i < BURST.length; i++) if (Math.abs(BURST[i] - NotifyAdminState.burst) < Math.abs(BURST[bi] - NotifyAdminState.burst)) bi = i;
        y = chips(g, "burst", "RAFALĂ MAXIMĂ", y, 18, bl, bi, mx, my, i -> limit(NotifyAdminState.perSecond, BURST[i], NotifyAdminState.window));
        String[] wl = new String[WINDOW.length];
        for (int i = 0; i < WINDOW.length; i++) wl[i] = (WINDOW[i] / 1000) + " s";
        int wi = 0;
        for (int i = 0; i < WINDOW.length; i++) if (Math.abs(WINDOW[i] - NotifyAdminState.window) < Math.abs(WINDOW[wi] - NotifyAdminState.window)) wi = i;
        y = chips(g, "win", "FEREASTRĂ DE GRUPARE (aceleași mesaje devin un singur xN)", y, 18, wl, wi, mx, my, i -> limit(NotifyAdminState.perSecond, NotifyAdminState.burst, WINDOW[i]));
        float cx = 18;
        cx = stat(g, "Trimise", NotifyAdminState.sent, cx, y + 6);
        cx = stat(g, "Grupate", NotifyAdminState.grouped, cx, y + 6);
        cx = stat(g, "Limitate", NotifyAdminState.limited, cx, y + 6);
        stat(g, "Fără afișare", NotifyAdminState.quiet, cx, y + 6);
    }

    private float stat(GuiGraphics g, String label, long v, float x, float y) {
        FScreen.card(g, x, y, 120, 44);
        tx(g, num(v), x + 12, y + 24, 13f, FTheme.TEXT);
        t(g, label.toUpperCase(), x + 12, y + 36, 5.8f, FTheme.FAINT);
        return x + 128;
    }

    private static void limit(double ps, double burst, long window) {
        JsonObject o = new JsonObject();
        o.addProperty("perSecond", ps);
        o.addProperty("burst", burst);
        o.addProperty("window", window);
        NotifyClient.adminSend("adm.limits", o);
    }

    // ------------------------------------------------------------------ jurnal / erori

    private void entries(GuiGraphics g, List<NotifyAdminState.Entry> list, int mx, int my) {
        btn(g, "na-clr", "ȘTERGE JURNAL", "trash", W - 18 - 112, 58, 112, 17, FUi.GHOST, !list.isEmpty(), mx, my, () -> NotifyClient.adminSend("adm.clearlog", null));
        float top = 84;
        int rowH = 17;
        int vis = (int) ((H - 12 - top) / rowH);
        logScroll = Math.max(0, Math.min(logScroll, Math.max(0, list.size() - vis)));
        FTheme.panel(g, 14, top - 4, W - 28, H - 12 - top + 4, 10f, FTheme.BG2, FTheme.LINE);
        if (list.isEmpty()) {
            FUi.empty(g, "list", "Nimic de afișat", "Aici apar ultimele notificări trimise sau erori.", W / 2f, top + 70, 260);
            return;
        }
        float y = top;
        for (int i = logScroll; i < Math.min(list.size(), logScroll + vis); i++) {
            NotifyAdminState.Entry e = list.get(i);
            t(g, Ui.time(e.ts), 24, y + 11, 6.4f, FTheme.FAINT);
            t(g, clip(e.who, 70, 6.8f, true), 66, y + 11, 6.8f, FTheme.MUTED);
            NotifyCatalog.Cat c = NotifyCatalog.get(e.cat);
            Gfx.disc(g, 146, y + 8, 2.6f, c.argb());
            t(g, clip(e.cat, 80, 6.4f, true), 154, y + 11, 6.4f, FTheme.MUTED);
            t(g, clip(e.title, 190, 7f, true), 244, y + 11, 7f, FTheme.TEXT);
            tr(g, clip(e.out, 120, 6.4f, true), W - 30, y + 11, 6.4f, e.out.startsWith("LIMIT") || e.out.startsWith("DEZ") ? FTheme.WARN : FTheme.OK);
            y += rowH;
        }
        FUi.scrollbar(g, W - 20, top, vis * rowH, list.size() * rowH, vis * rowH, logScroll * rowH);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        int d = (int) Math.signum(delta);
        if (tab == 0 && mx < ox + 216 * sc) scroll -= d;
        else if (tab >= 2) logScroll -= d * 2;
        return true;
    }
}
