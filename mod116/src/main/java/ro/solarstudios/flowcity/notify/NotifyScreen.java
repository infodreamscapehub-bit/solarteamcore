package ro.solarstudios.flowcity.notify;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import ro.solarstudios.flowcity.client.ui.FScreen;
import ro.solarstudios.flowcity.client.ui.FTheme;
import ro.solarstudios.flowcity.client.ui.FUi;
import ro.solarstudios.flowcity.client.ui.Gfx;
import ro.solarstudios.flowcity.compat.GuiGraphics;

/**
 * Centrul de notificari (tasta N): istoricul pe categorii, necitite, marcare ca citite, stergere si butoanele de actiune
 * (executate de server, deci nu pot fi falsificate). Setarile jucatorului se deschid din butonul SETARI.
 */
public final class NotifyScreen extends FScreen {
    private static final int W = 540;
    private static final int H = 330;
    private static final int ROW = 42;
    private final long opened = System.currentTimeMillis();
    /** Setat de PhoneClient: deschide aplicatia potrivita din telefon la apasarea pe o notificare. */
    public static java.util.function.Consumer<String> openApp;
    private int scroll;
    /** "" = toate, "#unread" = necitite, altfel id-ul unui grup. */
    private String filter = "";
    private int sideScroll;

    public NotifyScreen() {
        super("Notificari", W, H);
    }

    private List<NotifyState.Item> filtered() {
        List<NotifyState.Item> out = new ArrayList<>();
        for (NotifyState.Item it : NotifyState.history) {
            if (filter.isEmpty()) out.add(it);
            else if (filter.equals("#unread")) {
                if (!it.read) out.add(it);
            } else if (it.category().group.equals(filter)) out.add(it);
        }
        return out;
    }

    @Override
    protected void paint(GuiGraphics g, int mx, int my) {
        float t = Math.min(1f, (System.currentTimeMillis() - opened) / 260f);
        float e = 1f - (1f - t) * (1f - t) * (1f - t);
        g.pose().pushPose();
        g.pose().translate(0, (1f - e) * 14f, 0);
        Gfx.alpha = e;
        try {
            body(g, mx, my);
        } finally {
            Gfx.alpha = 1f;
            g.pose().popPose();
        }
    }

    private void body(GuiGraphics g, int mx, int my) {
        shell(g);
        int unread = 0;
        for (NotifyState.Item it : NotifyState.history) if (!it.read) unread++;
        tx(g, "NOTIFICĂRI", 18, 30, 14f, FTheme.TEXT);
        t(g, NotifyState.history.size() + " în istoric" + (unread > 0 ? " · " + unread + " necitite" : ""), 19, 42, 7f, FTheme.MUTED);
        iconBtn(g, "nc-x", "close", W - 32, 14, 18, false, mx, my, this::onClose);
        float bx = W - 40 - 66;
        btn(g, "nc-set", "SETĂRI", "gear", bx, 15, 66, 16, FUi.SOFT, true, mx, my, () -> mc().setScreen(new NotifySettingsScreen(this)));
        bx -= 72;
        btn(g, "nc-clear", "ȘTERGE", "trash", bx, 15, 66, 16, FUi.GHOST, !NotifyState.history.isEmpty(), mx, my, NotifyClient::clearAll);
        bx -= 72;
        btn(g, "nc-read", "CITITE", "check", bx, 15, 66, 16, FUi.GHOST, unread > 0, mx, my, NotifyClient::markAll);
        FTheme.divider(g, 16, 52, W - 32);

        // coloana de filtre
        Map<String, Integer> groups = new LinkedHashMap<>();
        for (NotifyState.Item it : NotifyState.history) groups.merge(it.category().group, 1, Integer::sum);
        List<String[]> side = new ArrayList<>();
        side.add(new String[] {"", "Toate", String.valueOf(NotifyState.history.size())});
        side.add(new String[] {"#unread", "Necitite", String.valueOf(unread)});
        for (Map.Entry<String, Integer> en : groups.entrySet()) {
            String lab = NotifyCatalog.GROUPS.get(en.getKey());
            side.add(new String[] {en.getKey(), lab == null ? en.getKey() : lab, String.valueOf(en.getValue())});
        }
        int sideVis = (H - 12 - 60) / 20;
        sideScroll = Math.max(0, Math.min(sideScroll, Math.max(0, side.size() - sideVis)));
        float sy = 60;
        for (int i = sideScroll; i < Math.min(side.size(), sideScroll + sideVis); i++) {
            String[] s = side.get(i);
            boolean sel = s[0].equals(filter);
            FUi.chip(g, "nc-f" + s[0], clip(s[1], 84, FTheme.T_SMALL, true) + "  " + s[2], 16, sy, 128, 17, sel, 0, mx, my);
            final String id = s[0];
            hit(16, (int) sy, 128, 17, () -> {
                filter = id;
                scroll = 0;
            });
            sy += 20;
        }

        // lista
        List<NotifyState.Item> items = filtered();
        int x = 154;
        int w = W - 154 - 20;
        int top = 60;
        int bottom = H - 12;
        int vis = Math.max(1, (bottom - top) / ROW);
        scroll = Math.max(0, Math.min(scroll, Math.max(0, items.size() - vis)));
        if (items.isEmpty()) {
            FUi.empty(g, "bell", "Nicio notificare", "Aici apar notificările tale.", x + w / 2f, top + 80, 220);
        }
        float y = top;
        for (int i = scroll; i < Math.min(items.size(), scroll + vis); i++) {
            NotifyState.Item it = items.get(i);
            row(g, it, x, y, w, mx, my);
            y += ROW;
        }
        FUi.scrollbar(g, W - 16, top, bottom - top, items.size() * ROW, vis * ROW, scroll * ROW);
    }

    private void row(GuiGraphics g, NotifyState.Item it, int x, float y, int w, int mx, int my) {
        NotifyCatalog.Cat c = it.category();
        int col = c.argb();
        boolean hov = FUi.in(mx, my, x, y, w, ROW - 5);
        FTheme.panel(g, x, y, w, ROW - 5, 10f, hov ? FTheme.PANEL_HI : FTheme.BG2, it.read ? FTheme.LINE : FTheme.alpha(col, 120));
        Gfx.rrect(g, x + 7, y + 8, 3, ROW - 21, 1, col);
        NotifyIcons.badge(g, c.icon, x + 28, y + (ROW - 5) / 2f, 11f, col, 1f);
        float tx = x + 48;
        float right = x + w - 12;
        boolean act = it.hasAction();
        float actW = act ? Gfx.width(it.actLabel, FTheme.T_BODY, true) + 22 : 0;
        float textMax = w - 60 - (act ? actW + 8 : 0) - 54;
        tx(g, clip(it.title, textMax, 8.6f, true), tx, y + 15, 8.6f, FTheme.TEXT);
        List<String> l = NotifyUi.wrap(it.text, 7.4f, textMax + 30, 1);
        if (!l.isEmpty()) t(g, l.get(0), tx, y + 27, 7.2f, FTheme.MUTED);
        t(g, c.label.toUpperCase(), tx, y + 35, 5.4f, FTheme.alpha(col, 200));
        tr(g, ro.solarstudios.flowcity.client.ui.Ui.time(it.ts), right, y + 14, 6.4f, FTheme.FAINT);
        if (it.cnt > 1) tr(g, "x" + it.cnt, right, y + 24, 6.4f, col);
        if (!it.read) Gfx.disc(g, right - 2, y + 31, 2.4f, col);
        final long id = it.id;
        final String target = it.targetApp();
        hit(x, (int) y, w, ROW - 5, () -> {
            NotifyClient.markRead(id);
            if (!act && !target.isEmpty()) {
                if (openApp != null) openApp.accept(target);
                else ro.solarstudios.flowcity.phone.PhoneScreen.openFor(target);
            }
        });
        if (act) {
            btn(g, "nc-a" + id, it.actLabel, null, right - actW - 40, y + (ROW - 5) / 2f - 8, actW, 16, FUi.PRIMARY, true, mx, my, () -> NotifyClient.act(id));
        }
    }

    private static net.minecraft.client.Minecraft mc() {
        return net.minecraft.client.Minecraft.getInstance();
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        if (mx < ox + 150 * sc) sideScroll -= (int) Math.signum(delta);
        else scroll -= (int) Math.signum(delta);
        return true;
    }
}
