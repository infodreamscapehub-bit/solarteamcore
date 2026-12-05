package ro.solarstudios.flowcity.menu.hub;

import net.minecraft.client.gui.GuiGraphics;
import ro.solarstudios.flowcity.client.ui.Gfx;
import ro.solarstudios.flowcity.menu.MenuLayout.Rect;
import ro.solarstudios.flowcity.menu.MenuUi;

/** O pagina a meniului (HOME, PLAY, NEWS...). Coordonatele sunt cele logice ale meniului. */
public abstract class HubPage {
    protected final Hub hub;

    protected HubPage(Hub hub) {
        this.hub = hub;
    }

    /** Apelat de fiecare data cand pagina devine vizibila. */
    public void onShow() {}

    public boolean wantsRight() {
        return false;
    }

    public abstract void render(GuiGraphics g, Rect a, int mx, int my, float dt);

    public boolean click(double mx, double my) {
        return false;
    }

    public boolean release(double mx, double my) {
        return false;
    }

    public boolean drag(double mx, double my) {
        return false;
    }

    public boolean scroll(double mx, double my, double delta) {
        return false;
    }

    /** true daca pagina a folosit tasta. */
    public boolean key(int key) {
        return false;
    }

    /** true daca are un panou deschis peste pagina (ESC il inchide). */
    public boolean closeOverlay() {
        return false;
    }

    // ------------------------------------------------------------------ ajutoare de desen

    protected static void header(GuiGraphics g, Rect a, String title, String sub) {
        Gfx.text(g, title, a.x, a.y + 18f, 16f, MenuUi.TEXT, 0, true, 2.2f);
        Gfx.rrect(g, a.x, a.y + 25f, 26f, 2f, 0f, MenuUi.CYAN);
        Gfx.rrect(g, a.x + 30f, a.y + 25f, 8f, 2f, 0f, 0xFF8B7BFF);
        if (sub != null && !sub.isEmpty()) {
            Gfx.text(g, MenuUi.clip(sub, 6.6f, false, a.w), a.x, a.y + 38f, 6.6f, MenuUi.MUTED, 0, false, 0f);
        }
    }

    /** Paragraf pe randuri (maxim maxLines); returneaza y-ul de dupa ultimul rand. */
    protected static float para(GuiGraphics g, String text, float x, float y, float w, float size, int color, int maxLines, float lh) {
        java.util.List<String> lines = MenuUi.wrap(text, size, w);
        int n = Math.min(maxLines, lines.size());
        for (int i = 0; i < n; i++) {
            String ln = lines.get(i);
            if (i == n - 1 && lines.size() > n) ln = MenuUi.clip(ln + " ...", size, false, w);
            Gfx.text(g, ln, x, y, size, color, 0, false, 0f);
            y += lh;
        }
        return y;
    }

    /** Buton cu accent (ca in meniul vechi, dar cu hover animat de pagina). */
    protected static void button(GuiGraphics g, String label, Rect r, boolean hot, boolean primary, int accent) {
        MenuUi.button(g, label, r.x, r.y, r.w, r.h, true, hot, primary, accent);
    }

    /** Buton principal (umplut, cu strălucire la hover). */
    protected static void cta(GuiGraphics g, String label, float x, float y, float w, float h, boolean hot, float pulse) {
        int a = hot ? 0xFF4FD6F2 : 0xFF38C8E8;
        int b = hot ? 0xFF7A68F0 : 0xFF5B4FE0;
        if (pulse > 0f) Gfx.rrect(g, x - 2f, y - 2f, w + 4f, h + 4f, 7f, Ui.withAlpha(0xFF38C8E8, 0.10f + 0.10f * pulse));
        Gfx.rrect(g, x, y, w, h, 5f, a, b);
        Gfx.rrect(g, x, y, w, 1f, 0f, 0x55FFFFFF);
        Gfx.text(g, label, x + w / 2f, y + h / 2f + 3.4f, 8.6f, 0xFFFFFFFF, 1, true, 2f);
    }
}
