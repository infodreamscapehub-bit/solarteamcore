package ro.solarstudios.flowcity.menu.hub;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import org.lwjgl.glfw.GLFW;
import ro.solarstudios.flowcity.client.ui.Gfx;
import ro.solarstudios.flowcity.menu.MenuLayout.Rect;
import ro.solarstudios.flowcity.menu.MenuUi;
import ro.solarstudios.flowcity.menu.content.ContentStore;
import ro.solarstudios.flowcity.menu.content.ImageCache;
import ro.solarstudios.flowcity.menu.content.MenuContent;
import ro.solarstudios.flowcity.update.UpdateChecker;

/** COMMUNITY NEWS: filtre pe categorii, carduri cu imagine optionala, READ MORE (detaliu) si reincarcare manuala. */
public final class NewsPage extends HubPage {
    private static final int CARD_H = 178;
    private static final int IMG_H = 66;

    private final Scroller scroll = new Scroller();
    private final Scroller dScroll = new Scroller();
    private int filter = -1;
    private int detail = -1;
    private final List<int[]> cards = new ArrayList<>();
    private final List<int[]> chips = new ArrayList<>();
    private Rect refresh = new Rect(0, 0, 0, 0);
    private Rect viewport = new Rect(0, 0, 0, 0);
    private Rect dClose = new Rect(0, 0, 0, 0);
    private Rect dLink = new Rect(0, 0, 0, 0);
    private Rect dPanel = new Rect(0, 0, 0, 0);
    private float barX;
    private float barY;
    private float barH;
    private boolean overlayDrag;

    public NewsPage(Hub hub) {
        super(hub);
    }

    @Override
    public void onShow() {
        ContentStore.refresh(false);
        filter = -1;
        scroll.reset();
    }

    /** Lista afisata: postarile din continut + (daca exista) un update disponibil din GitHub. */
    static List<MenuContent.Post> posts() {
        List<MenuContent.Post> l = new ArrayList<>(ContentStore.get().news);
        if (UpdateChecker.updateAvailable()) {
            MenuContent.Post p = new MenuContent.Post();
            p.category = "UPDATE";
            p.title = "Update disponibil: build " + UpdateChecker.latestBuild;
            StringBuilder sb = new StringBuilder("O versiune nouă a modului este disponibilă. Instaleaz-o din Modpack > Update Center.");
            if (UpdateChecker.notes != null) for (String n : UpdateChecker.notes) sb.append("\n- ").append(n);
            p.text = sb.toString();
            p.pinned = true;
            l.add(0, p);
        }
        return l;
    }

    public void open(int index) {
        List<MenuContent.Post> l = posts();
        if (index >= 0 && index < l.size()) {
            detail = index;
            dScroll.reset();
        }
    }

    private List<MenuContent.Post> filtered(List<MenuContent.Post> all, List<Integer> idx) {
        List<MenuContent.Post> out = new ArrayList<>();
        for (int i = 0; i < all.size(); i++) {
            MenuContent.Post p = all.get(i);
            if (filter < 0 || MenuContent.Category.of(p.category).ordinal() == filter) {
                out.add(p);
                idx.add(i);
            }
        }
        return out;
    }

    @Override
    public void render(GuiGraphics g, Rect a, int mx, int my, float dt) {
        scroll.update(dt);
        dScroll.update(dt);
        List<MenuContent.Post> all = posts();
        String src = "Sursă: " + ContentStore.source() + " · " + (ContentStore.state() == ContentStore.State.LOADING ? "se actualizează…"
            : "actualizat " + Ui.ago(ContentStore.fetchedAt())) + " · " + all.size() + " postări";
        header(g, a, "COMMUNITY NEWS", src);
        float rw = 64f;
        refresh = new Rect(a.right() - (int) rw, a.y + 6, (int) rw, 18);
        button(g, "REFRESH", refresh, refresh.contains(mx, my) && detail < 0, false, MenuUi.CYAN);

        // filtre
        chips.clear();
        float cx = a.x;
        float cy = a.y + 50f;
        String[] names = new String[1 + MenuContent.Category.values().length];
        int[] cols = new int[names.length];
        names[0] = "ALL";
        cols[0] = 0xFFE8EEF6;
        for (MenuContent.Category c : MenuContent.Category.values()) {
            names[1 + c.ordinal()] = c.label;
            cols[1 + c.ordinal()] = c.color;
        }
        for (int i = 0; i < names.length; i++) {
            float w = Gfx.width(names[i], 5.4f, true) + 0.8f * names[i].length() + 16f;
            if (cx + w > a.right()) {
                cx = a.x;
                cy += 16f;
            }
            boolean sel = filter == i - 1;
            boolean over = new Rect(Math.round(cx), Math.round(cy), Math.round(w), 13).contains(mx, my) && detail < 0;
            Gfx.rrect(g, cx, cy, w, 13f, 3.5f, sel ? Ui.withAlpha(cols[i], 0.32f) : (over ? 0x40FFFFFF : 0x22FFFFFF));
            if (sel) Gfx.rrect(g, cx, cy + 11.5f, w, 1.5f, 0f, cols[i]);
            Gfx.text(g, names[i], cx + w / 2f, cy + 9f, 5.4f, sel ? 0xFFFFFFFF : MenuUi.MUTED, 1, true, 0.8f);
            chips.add(new int[] {Math.round(cx), Math.round(cy), Math.round(w), 13, i - 1});
            cx += w + 5f;
        }

        // zona cardurilor
        float top = cy + 22f;
        viewport = new Rect(a.x, Math.round(top), a.w, Math.round(a.bottom() - top));
        cards.clear();
        List<Integer> idx = new ArrayList<>();
        List<MenuContent.Post> list = filtered(all, idx);
        int cols2 = Math.max(1, Math.min(3, (viewport.w + 10) / 200));
        float gap = 10f;
        float cw = (viewport.w - 10f - gap * (cols2 - 1)) / cols2;
        int rows = (list.size() + cols2 - 1) / cols2;
        scroll.size(rows * (CARD_H + gap), viewport.h);

        if (list.isEmpty()) {
            String msg = ContentStore.state() == ContentStore.State.LOADING ? "Se încarcă știrile…"
                : (ContentStore.state() == ContentStore.State.ERROR ? "Nu s-a putut actualiza (" + ContentStore.error() + "). Se folosește ce era salvat."
                : "Nicio postare în această categorie.");
            Gfx.text(g, msg, viewport.x, viewport.y + 24f, 7.4f, MenuUi.MUTED, 0, false, 0f);
        } else {
            Ui.clip(g, hub.scale(), viewport.x, viewport.y, viewport.w, viewport.h);
            for (int i = 0; i < list.size(); i++) {
                int col = i % cols2;
                int row = i / cols2;
                float x = viewport.x + col * (cw + gap);
                float y = viewport.y + row * (CARD_H + gap) - scroll.off;
                if (y + CARD_H < viewport.y || y > viewport.bottom()) continue;
                boolean over = detail < 0 && mx >= x && mx <= x + cw && my >= Math.max(y, viewport.y) && my <= Math.min(y + CARD_H, viewport.bottom());
                card(g, list.get(i), x, y, cw, over, mx, my);
                cards.add(new int[] {Math.round(x), Math.round(y), Math.round(cw), CARD_H, idx.get(i)});
            }
            Ui.clipEnd(g);
            barX = viewport.right() - 4f;
            barY = viewport.y;
            barH = viewport.h;
            Ui.scrollbar(g, barX, barY, barH, scroll.off, scroll.max, scroll.view);
        }
        if (detail >= 0) detail(g, a, all, mx, my);
    }

    private void card(GuiGraphics g, MenuContent.Post p, float x, float y, float w, boolean over, int mx, int my) {
        MenuContent.Category c = MenuContent.Category.of(p.category);
        MenuUi.glass(g, x, y, w, CARD_H, over ? c.color : 0);
        ImageCache.Img img = ImageCache.get(p.image);
        if (img != null) {
            image(g, img, Math.round(x) + 1, Math.round(y) + 1, Math.round(w) - 2, IMG_H);
            Gfx.rrect(g, x + 1f, y + IMG_H - 18f, w - 2f, 19f, 0f, 0x00050B16, 0xA0050B16);
        } else {
            Gfx.rrect(g, x + 1f, y + 1f, w - 2f, IMG_H, 0f, Ui.withAlpha(c.color, 0.30f), 0x30050B16);
            for (int k = 0; k < 5; k++) Gfx.line(g, x + w - 14f - k * 14f, y + IMG_H, x + w + 20f - k * 14f, y + 2f, 1.2f, Ui.withAlpha(c.color, 0.10f));
            Gfx.text(g, c.label.substring(0, 1), x + 16f, y + IMG_H - 10f, 30f, Ui.withAlpha(c.color, 0.55f), 0, true, 0f);
        }
        Gfx.rrect(g, x + 1f, y + 1f, w - 2f, 1.5f, 0f, c.color);
        float pad = 10f;
        float ty = y + IMG_H + 15f;
        Ui.chip(g, c.label, x + pad, ty - 9.5f, c.color);
        String d = Ui.date(p.date);
        if (!d.isEmpty()) Gfx.text(g, d, x + w - pad, ty - 1.2f, 5.8f, MenuUi.FAINT, 2, true, 0.4f);
        java.util.List<String> tl = MenuUi.wrap(p.title, 8.2f, w - 2 * pad);
        float yy = ty + 13f;
        for (int i = 0; i < Math.min(2, tl.size()); i++) {
            String ln = tl.get(i);
            if (i == 1 && tl.size() > 2) ln = MenuUi.clip(ln + " ...", 8.2f, true, w - 2 * pad);
            Gfx.text(g, ln, x + pad, yy, 8.2f, MenuUi.TEXT, 0, true, 0.2f);
            yy += 10.5f;
        }
        para(g, p.text.replace('\n', ' '), x + pad, yy + 3f, w - 2 * pad, 6.3f, MenuUi.MUTED, tl.size() > 1 ? 2 : 3, 8.6f);
        Rect rb = new Rect(Math.round(x + w - pad - 66f), Math.round(y + CARD_H - 22f), 66, 15);
        boolean hot = over && rb.contains(mx, my);
        Gfx.rrect(g, rb.x, rb.y, rb.w, rb.h, 4f, hot ? Ui.withAlpha(c.color, 0.45f) : Ui.withAlpha(c.color, 0.20f));
        Gfx.text(g, "READ MORE", rb.x + rb.w / 2f, rb.y + 10.4f, 5.6f, hot ? 0xFFFFFFFF : c.color, 1, true, 0.9f);
    }

    /** Deseneaza o imagine "cover" (decupata la raportul zonei, centrat). */
    static void image(GuiGraphics g, ImageCache.Img img, int x, int y, int w, int h) {
        float target = w / (float) h;
        float ia = img.w / (float) img.h;
        int rw = img.w;
        int rh = img.h;
        int u = 0;
        int v = 0;
        if (ia > target) {
            rw = Math.max(1, Math.round(img.h * target));
            u = (img.w - rw) / 2;
        } else {
            rh = Math.max(1, Math.round(img.w / target));
            v = (img.h - rh) / 2;
        }
        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(1f, 1f, 1f, Gfx.alpha);
        g.blit(img.tex, x, y, w, h, (float) u, (float) v, rw, rh, img.w, img.h);
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
    }

    private void detail(GuiGraphics g, Rect a, List<MenuContent.Post> all, int mx, int my) {
        if (detail >= all.size()) {
            detail = -1;
            return;
        }
        MenuContent.Post p = all.get(detail);
        MenuContent.Category c = MenuContent.Category.of(p.category);
        Gfx.rrect(g, a.x - 6f, a.y - 6f, a.w + 12f, a.h + 12f, 0f, 0xC8050B16);
        float w = Math.min(a.w, 520f);
        float h = Math.min(a.h, 340f);
        float x = a.x + (a.w - w) / 2f;
        float y = a.y + (a.h - h) / 2f;
        dPanel = new Rect(Math.round(x), Math.round(y), Math.round(w), Math.round(h));
        MenuUi.glass(g, x, y, w, h, c.color);
        float pad = 16f;
        float cy = y + pad;
        ImageCache.Img img = ImageCache.get(p.image);
        if (img != null) {
            int ih = Math.round(Math.min(110f, h * 0.32f));
            image(g, img, Math.round(x) + 1, Math.round(y) + 1, Math.round(w) - 2, ih);
            cy = y + ih + 12f;
        }
        Ui.chip(g, c.label, x + pad, cy, c.color);
        String d = Ui.date(p.date);
        if (!d.isEmpty()) Gfx.text(g, d, x + w - pad, cy + 8f, 6.2f, MenuUi.FAINT, 2, true, 0.4f);
        float ty = cy + 26f;
        List<String> tl = MenuUi.wrap(p.title, 12f, w - 2 * pad);
        for (int i = 0; i < Math.min(2, tl.size()); i++) {
            Gfx.text(g, tl.get(i), x + pad, ty, 12f, MenuUi.TEXT, 0, true, 0.3f);
            ty += 14f;
        }
        float bodyTop = ty + 4f;
        float bodyBottom = y + h - 44f;
        List<String> lines = new ArrayList<>();
        for (String par : p.text.split("\n")) {
            if (par.trim().isEmpty()) lines.add("");
            else lines.addAll(MenuUi.wrap(par, 7.2f, w - 2 * pad - 8f));
        }
        float lh = 10.4f;
        dScroll.size(lines.size() * lh, bodyBottom - bodyTop);
        Ui.clip(g, hub.scale(), x + pad, bodyTop, w - 2 * pad, bodyBottom - bodyTop);
        for (int i = 0; i < lines.size(); i++) {
            float ly = bodyTop + 8f + i * lh - dScroll.off;
            if (ly < bodyTop - 4f || ly > bodyBottom + 4f) continue;
            Gfx.text(g, lines.get(i), x + pad, ly, 7.2f, 0xFFC9D6E6, 0, false, 0f);
        }
        Ui.clipEnd(g);
        Ui.scrollbar(g, x + w - pad + 2f, bodyTop, bodyBottom - bodyTop, dScroll.off, dScroll.max, dScroll.view);
        dClose = new Rect(Math.round(x + pad), Math.round(y + h - 32f), 90, 20);
        button(g, "ÎNCHIDE", dClose, dClose.contains(mx, my), false, MenuUi.CYAN);
        if (MenuContent.safeUrl(p.url)) {
            dLink = new Rect(Math.round(x + w - pad - 130f), Math.round(y + h - 32f), 130, 20);
            button(g, "DESCHIDE LINK", dLink, dLink.contains(mx, my), true, c.color);
        } else {
            dLink = new Rect(0, 0, 0, 0);
        }
    }

    @Override
    public boolean closeOverlay() {
        if (detail >= 0) {
            detail = -1;
            return true;
        }
        return false;
    }

    @Override
    public boolean click(double mx, double my) {
        List<MenuContent.Post> all = posts();
        if (detail >= 0) {
            if (dClose.contains(mx, my) || !dPanel.contains(mx, my)) {
                hub.click();
                detail = -1;
            } else if (dLink.contains(mx, my) && detail < all.size()) {
                hub.click();
                hub.openUrl(all.get(detail).url);
            }
            return true;
        }
        if (refresh.contains(mx, my)) {
            hub.click();
            ContentStore.refresh(true);
            return true;
        }
        for (int[] c : chips) {
            if (mx >= c[0] && mx <= c[0] + c[2] && my >= c[1] && my <= c[1] + c[3]) {
                hub.click();
                filter = c[4];
                scroll.reset();
                return true;
            }
        }
        if (scroll.press(mx, my, barX, barY, barH)) return true;
        if (viewport.contains(mx, my)) {
            for (int[] c : cards) {
                if (mx >= c[0] && mx <= c[0] + c[2] && my >= c[1] && my <= c[1] + c[3]) {
                    hub.click();
                    open(c[4]);
                    return true;
                }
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
        if (detail >= 0) {
            dScroll.wheel(delta);
            return true;
        }
        if (viewport.contains(mx, my)) {
            scroll.wheel(delta);
            return true;
        }
        return false;
    }

    @Override
    public boolean key(int key) {
        if (key == GLFW.GLFW_KEY_ESCAPE) return closeOverlay();
        return false;
    }
}
