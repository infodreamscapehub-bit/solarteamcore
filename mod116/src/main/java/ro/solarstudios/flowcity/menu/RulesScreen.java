package ro.solarstudios.flowcity.menu;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.util.text.StringTextComponent;
import org.lwjgl.glfw.GLFW;
import ro.solarstudios.flowcity.client.ui.Gfx;
import ro.solarstudios.flowcity.client.ui.Ui;
import ro.solarstudios.flowcity.compat.GuiGraphics;

/**
 * FLOWCITY RULEBOOK: categorii, cautare, articole, versiune si data ultimei actualizari. Continutul vine din
 * config/flowcity-regulament.json (sau din flowcity-rules.txt / textul implicit). Confirmarea de citire exista doar
 * cand jucatorul nu a acceptat inca versiunea curenta (sistemul de acceptare {@link Rules}) sau cand ecranul e deschis
 * inainte de conectare.
 */
public final class RulesScreen extends Screen {
    private static final int HEAD = 0;
    private static final int TITLE = 1;
    private static final int TEXT = 2;
    private static final int GAP = 3;

    private static final class Row {
        final int type;
        final String a;
        final String b;

        Row(int type, String a, String b) {
            this.type = type;
            this.a = a;
            this.b = b;
        }

        int height() {
            return type == HEAD ? 20 : (type == TITLE ? 12 : (type == TEXT ? 10 : 7));
        }
    }

    private final Screen parent;
    private final Runnable onAccept;
    private final SceneBackground scene = new SceneBackground();
    private final Rulebook rb = Rules.book();
    private final List<Row> rows = new ArrayList<>();
    private final StringBuilder query = new StringBuilder();
    private final long born = System.currentTimeMillis();
    private boolean searchFocus;
    private boolean checked;
    private int selCat = -1; // -1 = toate
    private int scroll;
    private int scrollMax;
    private int catScroll;
    private int builtW = -1;
    private String builtQuery = null;
    private int builtCat = -2;
    private int totalH;

    // geometrie (recalculata la fiecare cadru din dimensiunea ecranului)
    private int wx;
    private int wy;
    private int ww;
    private int wh;
    private int lw;
    private int cx;
    private int cw;
    private int ctop;
    private int cbottom;
    private int ftop;

    /** @param onAccept ce se intampla dupa ACCEPT (de obicei conectarea); null = doar inchide ecranul. */
    public RulesScreen(Screen parent, Runnable onAccept) {
        super(new StringTextComponent("Regulament"));
        this.parent = parent;
        this.onAccept = onAccept;
        this.checked = Rules.accepted();
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private boolean needsAccept() {
        return !Rules.accepted() || onAccept != null;
    }

    private void geo() {
        ww = Math.min(width - 24, 780);
        wh = Math.min(height - 24, 440);
        wx = (width - ww) / 2;
        wy = (height - wh) / 2;
        lw = Math.max(110, Math.min(190, ww * 30 / 100));
        cx = wx + lw + 24;
        cw = wx + ww - 16 - cx;
        ftop = wy + wh - 44;
        ctop = wy + 44;
        cbottom = ftop - 8;
    }

    private void rebuild() {
        String q = query.toString();
        rows.clear();
        List<Rulebook.Hit> hits = rb.search(q);
        Rulebook.Category last = null;
        int textW = cw - 16;
        for (Rulebook.Hit h : hits) {
            if (q.isEmpty() && selCat >= 0 && rb.categories.get(selCat) != h.category) continue;
            if (h.category != last) {
                if (last != null) rows.add(new Row(GAP, "", ""));
                rows.add(new Row(HEAD, h.category.title, ""));
                last = h.category;
            }
            String t = h.article.title.isEmpty() ? h.article.id : h.article.id + "  " + h.article.title;
            rows.add(new Row(TITLE, t, ""));
            for (String line : MenuUi.wrap(h.article.text, 7f, textW)) rows.add(new Row(TEXT, line, ""));
            rows.add(new Row(GAP, "", ""));
        }
        if (rows.isEmpty()) rows.add(new Row(TEXT, "Niciun articol nu corespunde căutării.", ""));
        totalH = 0;
        for (Row r : rows) totalH += r.height();
        builtW = cw;
        builtQuery = q;
        builtCat = selCat;
        scroll = 0;
    }

    @Override
    public void render(com.mojang.blaze3d.matrix.MatrixStack poseIn, int mx, int my, float pt) {
        GuiGraphics g = new GuiGraphics(poseIn);
        geo();
        if (builtW != cw || !query.toString().equals(builtQuery) || builtCat != selCat) rebuild();
        scene.render(g, width, height);
        Gfx.rrect(g, 0, 0, width, height, 0f, 0xB0030810);
        float in = Math.min(1f, (System.currentTimeMillis() - born) / 250f);
        Gfx.alpha = in;
        MenuUi.glass(g, wx, wy, ww, wh, MenuUi.CYAN);

        // antet
        Gfx.text(g, "FLOWCITY RULEBOOK", wx + 16, wy + 26, 10f, MenuUi.TEXT, 0, true, 1.6f);
        String meta = (rb.version.isEmpty() ? "" : "VERSION " + rb.version) + (!rb.version.isEmpty() && !rb.updated.isEmpty() ? "  ·  " : "")
            + (rb.updated.isEmpty() ? "" : "UPDATED " + rb.updated);
        if (!meta.isEmpty()) Gfx.text(g, MenuUi.clip(meta, 5.8f, true, ww - 200f), wx + ww - 44, wy + 25, 5.8f, MenuUi.FAINT, 2, true, 1f);
        boolean xo = MenuUi.inside(mx, my, wx + ww - 32, wy + 10, 20, 20);
        Gfx.line(g, wx + ww - 27, wy + 15, wx + ww - 17, wy + 25, 1.5f, xo ? MenuUi.TEXT : MenuUi.MUTED);
        Gfx.line(g, wx + ww - 17, wy + 15, wx + ww - 27, wy + 25, 1.5f, xo ? MenuUi.TEXT : MenuUi.MUTED);

        // cautare
        float sy = wy + 40;
        Gfx.rrect(g, wx + 16, sy, lw, 20, 4f, searchFocus ? 0xDC1D3248 : 0xA00E1826);
        Gfx.rrect(g, wx + 16, sy + 17, lw, 1.5f, 0f, searchFocus ? MenuUi.CYAN : 0x30FFFFFF);
        boolean caret = searchFocus && (System.currentTimeMillis() / 500) % 2 == 0;
        String shown = query.length() == 0 && !searchFocus ? "Caută în regulament..." : query + (caret ? "|" : "");
        Gfx.text(g, tail(shown, 7f, lw - 16), wx + 24, sy + 13.5f, 7f, query.length() == 0 && !searchFocus ? MenuUi.FAINT : MenuUi.TEXT, 0);

        // categorii
        float cy = sy + 28;
        float catBottom = ftop - 8;
        int rowH = 18;
        int visible = Math.max(1, (int) ((catBottom - cy) / rowH));
        int total = rb.categories.size() + 1;
        catScroll = Math.max(0, Math.min(catScroll, Math.max(0, total - visible)));
        for (int i = 0; i < visible && catScroll + i < total; i++) {
            int idx = catScroll + i - 1; // -1 = toate
            float ry = cy + i * rowH;
            boolean on = query.length() == 0 && selCat == idx;
            boolean over = MenuUi.inside(mx, my, wx + 16, (int) ry, lw, rowH - 2);
            if (on) Gfx.rrect(g, wx + 16, ry, lw, rowH - 2, 3f, 0xA01D3248);
            else if (over) Gfx.rrect(g, wx + 16, ry, lw, rowH - 2, 3f, 0x60142234);
            if (on) Gfx.rrect(g, wx + 16, ry + 3, 2f, rowH - 8, 0f, MenuUi.ORANGE);
            String label = idx < 0 ? "TOATE" : rb.categories.get(idx).title;
            String cnt = String.valueOf(idx < 0 ? rb.articleCount() : rb.categories.get(idx).articles.size());
            float cwid = Gfx.width(cnt, 5.8f, true) + 4;
            Gfx.text(g, MenuUi.clip(label, 7f, false, lw - 24 - cwid), wx + 24, ry + 11.5f, 7f, on || over ? MenuUi.TEXT : MenuUi.MUTED, 0);
            Gfx.text(g, cnt, wx + 16 + lw - 8, ry + 11.5f, 5.8f, MenuUi.FAINT, 2, true, 0f);
        }
        Gfx.rrect(g, wx + lw + 20, wy + 40, 1f, ftop - wy - 48, 0f, 0x20FFFFFF);

        // continut
        scrollMax = Math.max(0, totalH - (cbottom - ctop));
        scroll = Math.max(0, Math.min(scroll, scrollMax));
        Ui.scissor(cx - 4, ctop, cw + 8, cbottom - ctop);
        int yy = ctop - scroll;
        for (Row r : rows) {
            int h = r.height();
            if (yy + h > ctop && yy < cbottom) {
                if (r.type == HEAD) {
                    Gfx.text(g, MenuUi.clip(r.a.toUpperCase(java.util.Locale.ROOT), 8f, true, cw - 8), cx, yy + 13, 8f, MenuUi.CYAN, 0, true, 1.2f);
                } else if (r.type == TITLE) {
                    Gfx.text(g, MenuUi.clip(r.a, 7.4f, true, cw - 8), cx, yy + 9, 7.4f, MenuUi.TEXT, 0, true, 0.3f);
                } else if (r.type == TEXT) {
                    Gfx.text(g, r.a, cx + 8, yy + 8, 7f, MenuUi.MUTED, 0);
                }
            }
            yy += h;
        }
        Ui.endScissor();
        if (scrollMax > 0) {
            int trackH = cbottom - ctop;
            int thumb = Math.max(16, trackH * trackH / (totalH + 1));
            int ty = ctop + (trackH - thumb) * scroll / scrollMax;
            Gfx.rrect(g, wx + ww - 10, ctop, 3f, trackH, 1f, 0x20FFFFFF);
            Gfx.rrect(g, wx + ww - 10, ty, 3f, thumb, 1f, MenuUi.CYAN);
        }

        // subsol: confirmare + butoane
        Gfx.rrect(g, wx + 16, ftop, ww - 32, 1f, 0f, 0x20FFFFFF);
        float by = ftop + 10;
        int bw = Math.min(110, ww / 4);
        MenuUi.button(g, "ÎNAPOI", wx + ww - 16 - bw, by, bw, 24, true, MenuUi.inside(mx, my, wx + ww - 16 - bw, (int) by, bw, 24), false, MenuUi.CYAN);
        if (needsAccept()) {
            int aw = Math.min(160, ww / 3);
            int ax = wx + ww - 16 - bw - 8 - aw;
            boolean can = checked;
            MenuUi.button(g, onAccept != null ? "ACCEPT ȘI INTRĂ" : "ACCEPT", ax, by, aw, 24, can, can && MenuUi.inside(mx, my, ax, (int) by, aw, 24), true, MenuUi.ORANGE);
            Gfx.rrect(g, wx + 16, by + 5, 14, 14, 3f, 0xA00E1826);
            Gfx.rrect(g, wx + 16, by + 5, 14, 1f, 0f, checked ? MenuUi.GOOD : 0x40FFFFFF);
            if (checked) {
                Gfx.line(g, wx + 19, by + 12, wx + 22, by + 15, 1.6f, MenuUi.GOOD);
                Gfx.line(g, wx + 22, by + 15, wx + 27, by + 9, 1.6f, MenuUi.GOOD);
            }
            String txt = "Am citit regulamentul și accept termenii.";
            Gfx.text(g, MenuUi.clip(txt, 7f, false, ax - (wx + 38) - 8), wx + 38, by + 16, 7f, checked ? MenuUi.TEXT : MenuUi.MUTED, 0);
        } else {
            Gfx.disc(g, wx + 21, by + 12, 2.6f, MenuUi.GOOD);
            Gfx.text(g, "ACCEPTAT  ·  versiunea curentă a regulamentului", wx + 30, by + 15, 6.2f, MenuUi.GOOD, 0, true, 0.8f);
        }
        Gfx.alpha = 1f;
    }

    /** Sfarsitul textului care incape (ca sa se vada ce scrie jucatorul in campul de cautare). */
    private static String tail(String s, float size, float maxW) {
        if (Gfx.width(s, size, false) <= maxW) return s;
        int i = 0;
        while (i < s.length() - 1 && Gfx.width(s.substring(i), size, false) > maxW) i++;
        return s.substring(i);
    }

    @Override
    public boolean mouseClicked(double dmx, double dmy, int button) {
        if (button != 0) return super.mouseClicked(dmx, dmy, button);
        int mx = (int) dmx;
        int my = (int) dmy;
        if (MenuUi.inside(mx, my, wx + ww - 32, wy + 10, 20, 20)) {
            onClose();
            return true;
        }
        searchFocus = MenuUi.inside(mx, my, wx + 16, wy + 40, lw, 20);
        if (searchFocus) return true;
        float cy = wy + 68;
        int rowH = 18;
        int visible = Math.max(1, (int) ((ftop - 8 - cy) / rowH));
        for (int i = 0; i < visible && catScroll + i < rb.categories.size() + 1; i++) {
            if (MenuUi.inside(mx, my, wx + 16, (int) (cy + i * rowH), lw, rowH - 2)) {
                selCat = catScroll + i - 1;
                query.setLength(0);
                return true;
            }
        }
        float by = ftop + 10;
        int bw = Math.min(110, ww / 4);
        if (MenuUi.inside(mx, my, wx + ww - 16 - bw, (int) by, bw, 24)) {
            onClose();
            return true;
        }
        if (needsAccept()) {
            int aw = Math.min(160, ww / 3);
            int ax = wx + ww - 16 - bw - 8 - aw;
            if (MenuUi.inside(mx, my, wx + 16, (int) by, ax - wx - 24, 24) && !MenuUi.inside(mx, my, ax, (int) by, aw, 24)) {
                checked = !checked;
                return true;
            }
            if (checked && MenuUi.inside(mx, my, ax, (int) by, aw, 24)) {
                Rules.accept();
                if (onAccept != null) onAccept.run();
                else onClose();
                return true;
            }
        }
        return super.mouseClicked(dmx, dmy, button);
    }

    @Override
    public boolean charTyped(char c, int mods) {
        if (searchFocus && c >= 32 && c != 127 && query.length() < 40) {
            query.append(c);
            return true;
        }
        return super.charTyped(c, mods);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == GLFW.GLFW_KEY_ESCAPE) {
            if (searchFocus || query.length() > 0) {
                query.setLength(0);
                searchFocus = false;
                return true;
            }
            onClose();
            return true;
        }
        if (searchFocus && key == GLFW.GLFW_KEY_BACKSPACE) {
            if (query.length() > 0) query.setLength(query.length() - 1);
            return true;
        }
        if (key == GLFW.GLFW_KEY_PAGE_DOWN) scroll = Math.min(scrollMax, scroll + (cbottom - ctop));
        else if (key == GLFW.GLFW_KEY_PAGE_UP) scroll = Math.max(0, scroll - (cbottom - ctop));
        else if (key == GLFW.GLFW_KEY_DOWN && !searchFocus) scroll = Math.min(scrollMax, scroll + 20);
        else if (key == GLFW.GLFW_KEY_UP && !searchFocus) scroll = Math.max(0, scroll - 20);
        else return super.keyPressed(key, scan, mods);
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        if (mx < wx + lw + 20) catScroll = Math.max(0, catScroll - (int) Math.signum(delta));
        else scroll = Math.max(0, Math.min(scrollMax, scroll - (int) (delta * 16)));
        return true;
    }
}
