package ro.solarstudios.flowcity.menu.hub;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import org.lwjgl.glfw.GLFW;
import ro.solarstudios.flowcity.client.ui.Gfx;
import ro.solarstudios.flowcity.menu.MenuLayout.Rect;
import ro.solarstudios.flowcity.menu.MenuUi;
import ro.solarstudios.flowcity.menu.content.ContentStore;
import ro.solarstudios.flowcity.menu.content.MenuContent;

/** CHANGELOGS: cronologie a versiunilor (stanga) si detaliul versiunii alese, pe categorii Added / Improved / Fixed / Removed. */
public final class ChangelogPage extends HubPage {
    private static final int[] COL = {0xFF5FD38D, 0xFF38C8E8, 0xFFE9A23B, 0xFFF0584C};
    private static final String[] NAME = {"ADDED", "IMPROVED", "FIXED", "REMOVED"};

    private final Scroller tScroll = new Scroller();
    private final Scroller dScroll = new Scroller();
    private int sel;
    private final List<int[]> nodes = new ArrayList<>();
    private Rect tView = new Rect(0, 0, 0, 0);
    private Rect dView = new Rect(0, 0, 0, 0);
    private float barX;
    private float barY;
    private float barH;

    public ChangelogPage(Hub hub) {
        super(hub);
    }

    @Override
    public void onShow() {
        ContentStore.refresh(false);
        sel = 0;
        tScroll.reset();
        dScroll.reset();
    }

    private static List<List<String>> sections(MenuContent.Release r) {
        List<List<String>> s = new ArrayList<>();
        s.add(r.added);
        s.add(r.improved);
        s.add(r.fixed);
        s.add(r.removed);
        return s;
    }

    @Override
    public void render(GuiGraphics g, Rect a, int mx, int my, float dt) {
        tScroll.update(dt);
        dScroll.update(dt);
        List<MenuContent.Release> rel = ContentStore.get().changelog;
        header(g, a, "CHANGELOGS", "Istoricul versiunilor FlowCity: ce s-a adăugat, îmbunătățit, reparat și scos.");
        float top = a.y + 52f;
        float tw = Math.min(132f, a.w * 0.3f);
        tView = new Rect(a.x, Math.round(top), Math.round(tw), Math.round(a.bottom() - top));
        dView = new Rect(Math.round(a.x + tw + 14f), Math.round(top), Math.round(a.w - tw - 14f), Math.round(a.bottom() - top));
        nodes.clear();
        if (rel.isEmpty()) {
            Gfx.text(g, "Nu există încă niciun changelog publicat.", a.x, top + 20f, 7.4f, MenuUi.MUTED, 0, false, 0f);
            return;
        }
        if (sel >= rel.size()) sel = rel.size() - 1;

        // cronologie
        float rowH = 38f;
        tScroll.size(rel.size() * rowH + 8f, tView.h);
        Ui.clip(g, hub.scale(), tView.x, tView.y, tView.w, tView.h);
        float lx = tView.x + 9f;
        float y0 = tView.y + 6f - tScroll.off;
        Gfx.rrect(g, lx - 0.75f, y0 + 8f, 1.5f, (rel.size() - 1) * rowH, 0f, 0x38FFFFFF);
        for (int i = 0; i < rel.size(); i++) {
            float y = y0 + i * rowH;
            if (y + rowH < tView.y || y > tView.bottom()) continue;
            boolean on = i == sel;
            boolean over = mx >= tView.x && mx <= tView.right() && my >= y - 4f && my <= y + rowH - 6f && my >= tView.y && my <= tView.bottom();
            if (on) Gfx.disc(g, lx, y + 8f, 9f, 0x4038C8E8, 0x0038C8E8, 0, 0);
            Gfx.disc(g, lx, y + 8f, on ? 4.6f : 3.4f, on ? MenuUi.CYAN : (over ? 0xFFB8C6D8 : 0xFF5A6B80));
            if (on) Gfx.disc(g, lx, y + 8f, 1.8f, 0xFF0A1420);
            MenuContent.Release r = rel.get(i);
            Gfx.text(g, "v" + r.version, lx + 14f, y + 10f, 8.4f, on ? MenuUi.TEXT : (over ? MenuUi.TEXT : MenuUi.MUTED), 0, true, 0.4f);
            Gfx.text(g, Ui.date(r.date), lx + 14f, y + 21f, 5.8f, MenuUi.FAINT, 0, true, 0.4f);
            if (i == 0) Gfx.text(g, "LATEST", lx + 14f, y + 30f, 5f, MenuUi.GOOD, 0, true, 1f);
            nodes.add(new int[] {tView.x, Math.round(y - 4f), tView.w, Math.round(rowH - 2f), i});
        }
        Ui.clipEnd(g);
        barX = tView.right() - 2f;
        barY = tView.y;
        barH = tView.h;
        Ui.scrollbar(g, barX, barY, barH, tScroll.off, tScroll.max, tScroll.view);

        // detaliu
        MenuContent.Release r = rel.get(sel);
        float dw = dView.w - 14f;
        List<List<String>> sec = sections(r);
        float lh = 9.6f;
        float contentH = 52f;
        List<List<String>> wrapped = new ArrayList<>();
        for (List<String> items : sec) {
            List<String> ln = new ArrayList<>();
            for (String it : items) {
                List<String> w = MenuUi.wrap(it, 7f, dw - 16f);
                for (int k = 0; k < w.size(); k++) ln.add((k == 0 ? "•\u0001" : "\u0002") + w.get(k));
            }
            wrapped.add(ln);
            if (!ln.isEmpty()) contentH += 24f + ln.size() * lh + 6f;
        }
        dScroll.size(contentH, dView.h);
        Ui.clip(g, hub.scale(), dView.x, dView.y, dView.w, dView.h);
        float y = dView.y - dScroll.off;
        Gfx.text(g, "FLOWCITY UPDATE " + r.version, dView.x, y + 14f, 13f, MenuUi.TEXT, 0, true, 1.2f);
        String sub = Ui.date(r.date) + (r.title.isEmpty() ? "" : "  ·  " + r.title);
        Gfx.text(g, MenuUi.clip(sub, 6.8f, false, dw), dView.x, y + 28f, 6.8f, MenuUi.MUTED, 0, false, 0f);
        y += 46f;
        boolean any = false;
        for (int s = 0; s < 4; s++) {
            List<String> ln = wrapped.get(s);
            if (ln.isEmpty()) continue;
            any = true;
            Ui.chip(g, NAME[s], dView.x, y, COL[s]);
            y += 22f;
            for (String l : ln) {
                if (l.startsWith("•\u0001")) {
                    Gfx.disc(g, dView.x + 3f, y - 2.4f, 1.5f, COL[s]);
                    Gfx.text(g, l.substring(2), dView.x + 12f, y, 7f, 0xFFD3DEEB, 0, false, 0f);
                } else {
                    Gfx.text(g, l.substring(1), dView.x + 12f, y, 7f, 0xFFD3DEEB, 0, false, 0f);
                }
                y += lh;
            }
            y += 10f;
        }
        if (!any) Gfx.text(g, "Fără detalii pentru această versiune.", dView.x, y + 4f, 7.2f, MenuUi.MUTED, 0, false, 0f);
        Ui.clipEnd(g);
        Ui.scrollbar(g, dView.right() - 3f, dView.y, dView.h, dScroll.off, dScroll.max, dScroll.view);
    }

    @Override
    public boolean click(double mx, double my) {
        if (tScroll.press(mx, my, barX, barY, barH)) return true;
        for (int[] n : nodes) {
            if (mx >= n[0] && mx <= n[0] + n[2] && my >= n[1] && my <= n[1] + n[3] && tView.contains(mx, my)) {
                hub.click();
                sel = n[4];
                dScroll.reset();
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean drag(double mx, double my) {
        return tScroll.drag(my, barY, barH);
    }

    @Override
    public boolean release(double mx, double my) {
        return tScroll.release();
    }

    @Override
    public boolean scroll(double mx, double my, double delta) {
        if (tView.contains(mx, my)) {
            tScroll.wheel(delta);
            return true;
        }
        if (dView.contains(mx, my)) {
            dScroll.wheel(delta);
            return true;
        }
        return false;
    }

    @Override
    public boolean key(int key) {
        int n = ContentStore.get().changelog.size();
        if (n == 0) return false;
        if (key == GLFW.GLFW_KEY_DOWN && sel < n - 1) {
            sel++;
            dScroll.reset();
            return true;
        }
        if (key == GLFW.GLFW_KEY_UP && sel > 0) {
            sel--;
            dScroll.reset();
            return true;
        }
        return false;
    }
}
