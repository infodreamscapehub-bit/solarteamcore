package ro.solarstudios.flowcity.menu.hub;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import ro.solarstudios.flowcity.client.ui.Gfx;
import ro.solarstudios.flowcity.menu.MenuLayout.Rect;
import ro.solarstudios.flowcity.menu.MenuUi;
import ro.solarstudios.flowcity.menu.content.ContentStore;
import ro.solarstudios.flowcity.menu.content.MenuContent;

/** COMMUNITY: Discord, ultimele anunturi, evenimente, informatii server si linkuri sociale. */
public final class CommunityPage extends HubPage {
    private final Scroller scroll = new Scroller();
    private Rect view = new Rect(0, 0, 0, 0);
    private final List<Object[]> hits = new ArrayList<>(); // {Rect, Runnable}
    private float barX;
    private float barY;
    private float barH;

    public CommunityPage(Hub hub) {
        super(hub);
    }

    @Override
    public void onShow() {
        scroll.reset();
    }

    private void hit(Rect r, Runnable run) {
        hits.add(new Object[] {r, run});
    }

    @Override
    public void render(GuiGraphics g, Rect a, int mx, int my, float dt) {
        scroll.update(dt);
        hits.clear();
        header(g, a, "COMMUNITY", "Alătură-te comunității FlowCity.");
        float top = a.y + 52f;
        view = new Rect(a.x, Math.round(top), a.w, Math.round(a.bottom() - top));
        MenuContent c = ContentStore.get();
        float w = Math.min(view.w - 10f, 520f);
        float y = view.y - scroll.off;
        float start = y;
        Ui.clip(g, hub.scale(), view.x, view.y, view.w, view.h);

        // Discord
        float dh = 64f;
        MenuUi.glass(g, view.x, y, w, dh, 0);
        Gfx.rrect(g, view.x, y, 3f, dh, 0f, 0xFF7A68F0);
        Gfx.text(g, "DISCORD", view.x + 14f, y + 20f, 9f, MenuUi.TEXT, 0, true, 1.4f);
        Gfx.text(g, MenuUi.clip("Suport, anunțuri, evenimente și comunitatea FlowCity.", 6.4f, false, w - 140f), view.x + 14f, y + 34f, 6.4f, MenuUi.MUTED, 0, false, 0f);
        Rect dj = new Rect(Math.round(view.x + w - 112f), Math.round(y + 20f), 98, 24);
        boolean dv = my >= view.y && my <= view.bottom();
        cta(g, "JOIN", dj.x, dj.y, dj.w, dj.h, dv && dj.contains(mx, my), 0f);
        if (dv) hit(dj, hub::openDiscord);
        y += dh + 10f;

        // Informatii server
        float ih = 52f;
        MenuUi.glass(g, view.x, y, w, ih, 0);
        MenuUi.label(g, "SERVER", view.x + 12f, y + 15f);
        Gfx.text(g, hub.ip(), view.x + 12f, y + 30f, 8f, MenuUi.TEXT, 0, true, 0.4f);
        String sv = c.serverVersion == null || c.serverVersion.isEmpty() ? "Minecraft 1.20.1" : "Minecraft " + c.serverVersion;
        Gfx.text(g, sv, view.x + 12f, y + 43f, 6f, MenuUi.FAINT, 0, false, 0f);
        y += ih + 10f;

        // Anunturi recente
        MenuUi.label(g, "ULTIMELE ANUNȚURI", view.x, y + 8f);
        y += 16f;
        int shown = 0;
        for (int i = 0; i < c.news.size() && shown < 3; i++) {
            MenuContent.Post p = c.news.get(i);
            float ph = 38f;
            Rect r = new Rect(Math.round(view.x), Math.round(y), Math.round(w), Math.round(ph));
            boolean over = r.contains(mx, my) && my >= view.y && my <= view.bottom();
            Gfx.rrect(g, view.x, y, w, ph, 5f, over ? 0x48182A40 : 0x30101C2C);
            MenuContent.Category cat = MenuContent.Category.of(p.category);
            Gfx.rrect(g, view.x, y + 6f, 2.5f, ph - 12f, 0f, cat.color);
            Gfx.text(g, cat.label, view.x + 12f, y + 13f, 5.4f, cat.color, 0, true, 1f);
            Gfx.text(g, MenuUi.clip(p.title, 7.4f, true, w - 90f), view.x + 12f, y + 26f, 7.4f, MenuUi.TEXT, 0, true, 0.2f);
            Gfx.text(g, Ui.date(p.date), view.x + w - 10f, y + 13f, 5.6f, MenuUi.FAINT, 2, false, 0f);
            final int idx = i;
            if (my >= view.y && my <= view.bottom()) hit(r, () -> hub.openPost(idx));
            y += ph + 4f;
            shown++;
        }
        if (shown == 0) {
            Gfx.text(g, "Niciun anunț încă.", view.x, y + 10f, 6.6f, MenuUi.FAINT, 0, false, 0f);
            y += 18f;
        }
        y += 8f;

        // Evenimente
        MenuUi.label(g, "EVENIMENTE", view.x, y + 8f);
        y += 16f;
        if (c.events.isEmpty()) {
            Gfx.text(g, "Niciun eveniment programat.", view.x, y + 10f, 6.6f, MenuUi.FAINT, 0, false, 0f);
            y += 18f;
        }
        for (int i = 0; i < c.events.size() && i < 4; i++) {
            MenuContent.Event e = c.events.get(i);
            float eh = 40f;
            Gfx.rrect(g, view.x, y, w, eh, 5f, 0x30101C2C);
            Gfx.text(g, MenuUi.clip(e.title, 7.4f, true, w - 24f), view.x + 12f, y + 15f, 7.4f, MenuUi.TEXT, 0, true, 0.2f);
            String meta = Ui.date(e.date) + (e.time.isEmpty() ? "" : "  ·  " + e.time) + (e.place.isEmpty() ? "" : "  ·  " + e.place);
            Gfx.text(g, MenuUi.clip(meta, 6f, false, w - 24f), view.x + 12f, y + 28f, 6f, MenuUi.MUTED, 0, false, 0f);
            y += eh + 4f;
        }
        y += 8f;

        // Social
        MenuUi.label(g, "LINKURI", view.x, y + 8f);
        y += 16f;
        float sx = view.x;
        if (c.social.isEmpty()) {
            Gfx.text(g, "Niciun link adăugat.", view.x, y + 10f, 6.6f, MenuUi.FAINT, 0, false, 0f);
            y += 18f;
        } else {
            for (MenuContent.Social s : c.social) {
                float bw = Math.max(70f, s.name.length() * 5.6f + 26f);
                if (sx + bw > view.x + w) {
                    sx = view.x;
                    y += 28f;
                }
                Rect r = new Rect(Math.round(sx), Math.round(y), Math.round(bw), 22);
                button(g, s.name.toUpperCase(java.util.Locale.ROOT), r, r.contains(mx, my) && my >= view.y && my <= view.bottom(), false, MenuUi.CYAN);
                final String url = s.url;
                if (my >= view.y && my <= view.bottom()) hit(r, () -> hub.openUrl(url));
                sx += bw + 6f;
            }
            y += 30f;
        }
        Ui.clipEnd(g);
        scroll.size(y - start, view.h);
        barX = view.right() - 4f;
        barY = view.y;
        barH = view.h;
        Ui.scrollbar(g, barX, barY, barH, scroll.off, scroll.max, scroll.view);
    }

    @Override
    public boolean click(double mx, double my) {
        if (!view.contains(mx, my)) return false;
        if (scroll.press(mx, my, barX, barY, barH)) return true;
        for (Object[] h : hits) {
            if (((Rect) h[0]).contains(mx, my)) {
                hub.click();
                ((Runnable) h[1]).run();
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean drag(double mx, double my) {
        return scroll.drag(my, barY, barH);
    }

    @Override
    public boolean release(double mx, double my) {
        return scroll.release();
    }

    @Override
    public boolean scroll(double mx, double my, double delta) {
        if (!view.contains(mx, my)) return false;
        scroll.wheel(delta);
        return true;
    }
}
