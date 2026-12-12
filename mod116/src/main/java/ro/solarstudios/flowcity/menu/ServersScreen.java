package ro.solarstudios.flowcity.menu;

import java.util.List;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.util.text.StringTextComponent;
import org.lwjgl.glfw.GLFW;
import ro.solarstudios.flowcity.client.ui.Gfx;
import ro.solarstudios.flowcity.compat.GuiGraphics;

/**
 * SERVERE: editorul listei de servere din meniul principal. Adaugi, editezi si stergi servere (nume + IP/port),
 * iar cel activ (bifat) e cel la care se conecteaza JOACA si al carui status apare in meniu. Totul se salveaza in
 * config/flowcity-menu.json. Validarea adresei se face aici (host[:port], port 1-65535).
 */
public final class ServersScreen extends Screen {
    private static final Pattern HOST = Pattern.compile("^[A-Za-z0-9]([A-Za-z0-9.\\-_]*[A-Za-z0-9])?(:\\d{1,5})?$");
    private static final int ROW_H = 30;

    private final Screen parent;
    private final MenuConfig cfg = MenuConfig.get();
    private final SceneBackground scene = new SceneBackground();
    private final long born = System.currentTimeMillis();

    private int selected;
    private int scroll;
    // editare: -1 = lista, altfel indexul editat (cfg.servers.size() = server nou)
    private int editing = -1;
    private final StringBuilder fName = new StringBuilder();
    private final StringBuilder fIp = new StringBuilder();
    private int focus; // 0 = nume, 1 = ip
    private String error = "";
    private boolean confirmDelete;

    // geometrie
    private int wx;
    private int wy;
    private int ww;
    private int wh;

    public ServersScreen(Screen parent) {
        super(new StringTextComponent("Servere"));
        this.parent = parent;
        cfg.normalize();
        this.selected = cfg.active;
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private void geo() {
        ww = Math.min(width - 24, 380);
        wh = Math.min(height - 24, 250);
        wx = (width - ww) / 2;
        wy = (height - wh) / 2;
    }

    private int listTop() {
        return wy + 46;
    }

    private int listBottom() {
        return wy + wh - 50;
    }

    private int visibleRows() {
        return Math.max(1, (listBottom() - listTop()) / ROW_H);
    }

    private int maxScroll() {
        return Math.max(0, cfg.servers.size() - visibleRows());
    }

    // ------------------------------------------------------------------ actiuni

    private void startEdit(int idx) {
        editing = idx;
        confirmDelete = false;
        error = "";
        fName.setLength(0);
        fIp.setLength(0);
        if (idx < cfg.servers.size()) {
            fName.append(cfg.servers.get(idx).name);
            fIp.append(cfg.servers.get(idx).ip);
        }
        focus = idx < cfg.servers.size() ? 1 : 0;
    }

    /** Valideaza campurile; intoarce mesajul de eroare sau "" daca e totul bine. */
    private String validate() {
        String name = fName.toString().trim();
        String ip = fIp.toString().trim();
        if (name.isEmpty()) return "Scrie un nume pentru server.";
        if (ip.isEmpty()) return "Scrie adresa serverului (ex: play.exemplu.ro:25565).";
        if (!HOST.matcher(ip).matches()) return "Adresă invalidă. Format: host sau host:port (fără spații).";
        int c = ip.lastIndexOf(':');
        if (c >= 0) {
            int port;
            try {
                port = Integer.parseInt(ip.substring(c + 1));
            } catch (NumberFormatException e) {
                return "Port invalid.";
            }
            if (port < 1 || port > 65535) return "Portul trebuie să fie între 1 și 65535.";
        }
        List<MenuConfig.Entry> list = cfg.servers;
        for (int i = 0; i < list.size(); i++) {
            if (i != editing && list.get(i).ip.equalsIgnoreCase(ip)) return "Această adresă e deja în listă (" + list.get(i).name + ").";
        }
        return "";
    }

    private void saveEdit() {
        error = validate();
        if (!error.isEmpty()) return;
        MenuConfig.Entry e = new MenuConfig.Entry(fName.toString().trim(), fIp.toString().trim());
        if (editing >= cfg.servers.size()) {
            cfg.servers.add(e);
            selected = cfg.servers.size() - 1;
        } else {
            cfg.servers.set(editing, e);
            selected = editing;
        }
        cfg.save();
        editing = -1;
        scroll = Math.max(0, Math.min(maxScroll(), selected - visibleRows() + 1));
    }

    private void setActive(int i) {
        if (i < 0 || i >= cfg.servers.size()) return;
        cfg.active = i;
        selected = i;
        cfg.save();
    }

    private void deleteSelected() {
        if (cfg.servers.size() <= 1) {
            error = "Trebuie să rămână cel puțin un server.";
            confirmDelete = false;
            return;
        }
        cfg.servers.remove(selected);
        if (cfg.active >= selected) cfg.active = Math.max(0, cfg.active - (cfg.active == selected ? 0 : 1));
        selected = Math.max(0, Math.min(selected, cfg.servers.size() - 1));
        cfg.save();
        confirmDelete = false;
        error = "";
        scroll = Math.min(scroll, maxScroll());
    }

    // ------------------------------------------------------------------ desen

    @Override
    public void render(com.mojang.blaze3d.matrix.MatrixStack poseIn, int mx, int my, float pt) {
        GuiGraphics g = new GuiGraphics(poseIn);
        geo();
        scene.render(g, width, height);
        Gfx.rrect(g, 0, 0, width, height, 0f, 0xB0030810);
        Gfx.alpha = Math.min(1f, (System.currentTimeMillis() - born) / 250f);
        MenuUi.glass(g, wx, wy, ww, wh, MenuUi.ORANGE);
        Gfx.text(g, "SERVERE", wx + 16, wy + 24, 10f, MenuUi.TEXT, 0, true, 1.6f);
        Gfx.text(g, "Adaugă și editează adresele (IP). Serverul bifat e cel la care te conectezi cu JOACĂ.", wx + 16, wy + 36, 5.6f, MenuUi.MUTED, 0);
        if (editing >= 0) drawEditor(g, mx, my);
        else drawList(g, mx, my);
        Gfx.alpha = 1f;
    }

    private void drawList(GuiGraphics g, int mx, int my) {
        int top = listTop();
        int vis = visibleRows();
        for (int k = 0; k < vis; k++) {
            int i = scroll + k;
            if (i >= cfg.servers.size()) break;
            MenuConfig.Entry e = cfg.servers.get(i);
            float y = top + k * ROW_H;
            boolean sel = i == selected;
            boolean over = MenuUi.inside(mx, my, wx + 12, y, ww - 24, ROW_H - 4);
            Gfx.rrect(g, wx + 12, y, ww - 24, ROW_H - 4, 4f, sel ? 0xDC1D3248 : (over ? 0xB0142238 : 0x900E1826));
            Gfx.rrect(g, wx + 12, y + 3, sel ? 3f : 2f, ROW_H - 10, 0f, i == cfg.active ? MenuUi.GOOD : (sel ? MenuUi.ORANGE : 0x30FFFFFF));
            Gfx.text(g, MenuUi.clip(e.name, 8.4f, true, ww - 150), wx + 24, y + 12, 8.4f, MenuUi.TEXT, 0, true, 0.4f);
            Gfx.text(g, MenuUi.clip(e.ip, 6.4f, false, ww - 150), wx + 24, y + 22, 6.4f, MenuUi.MUTED, 0);
            if (i == cfg.active) {
                float w = Gfx.width("ACTIV", 5.6f, true) + 12;
                Gfx.rrect(g, wx + ww - 24 - w, y + 8, w, 12, 6f, 0x335FD38D);
                Gfx.text(g, "ACTIV", wx + ww - 24 - w / 2f, y + 16.5f, 5.6f, MenuUi.GOOD, 1, true, 0.8f);
            } else if (over || sel) {
                float w = Gfx.width("FOLOSEȘTE", 5.6f, true) + 12;
                Gfx.rrect(g, wx + ww - 24 - w, y + 8, w, 12, 6f, 0x33FF8A3D);
                Gfx.text(g, "FOLOSEȘTE", wx + ww - 24 - w / 2f, y + 16.5f, 5.6f, MenuUi.ORANGE, 1, true, 0.8f);
            }
        }
        if (maxScroll() > 0) {
            float th = (listBottom() - top);
            float bh = Math.max(14f, th * vis / cfg.servers.size());
            float by = top + (th - bh) * (scroll / (float) maxScroll());
            Gfx.rrect(g, wx + ww - 9, top, 2f, th, 1f, 0x22FFFFFF);
            Gfx.rrect(g, wx + ww - 9, by, 2f, bh, 1f, MenuUi.ORANGE);
        }
        // butoane
        float by = wy + wh - 40;
        float bw = (ww - 24 - 3 * 6) / 4f;
        String[] lab = {"ADAUGĂ", "EDITEAZĂ", confirmDelete ? "CONFIRMĂ" : "ȘTERGE", "ÎNAPOI"};
        for (int i = 0; i < 4; i++) {
            float bx = wx + 12 + i * (bw + 6);
            int accent = i == 2 ? MenuUi.BAD : (i == 0 ? MenuUi.ORANGE : MenuUi.CYAN);
            MenuUi.button(g, lab[i], bx, by, bw, 26, true, MenuUi.inside(mx, my, bx, by, bw, 26), i == 0, accent);
        }
        if (!error.isEmpty()) Gfx.text(g, MenuUi.clip(error, 6f, false, ww - 24), wx + 14, by - 6, 6f, MenuUi.WARN, 0);
    }

    private void drawEditor(GuiGraphics g, int mx, int my) {
        boolean isNew = editing >= cfg.servers.size();
        Gfx.text(g, isNew ? "SERVER NOU" : "EDITEAZĂ SERVERUL", wx + 16, wy + 62, 7f, MenuUi.ORANGE, 0, true, 1.2f);
        field(g, "NUME", fName, wx + 16, wy + 74, ww - 32, focus == 0, "ex: FlowCity");
        field(g, "ADRESĂ (IP SAU DOMENIU : PORT)", fIp, wx + 16, wy + 118, ww - 32, focus == 1, "ex: solarcityplugins.falixsrv.me");
        if (!error.isEmpty()) Gfx.text(g, MenuUi.clip(error, 6f, false, ww - 32), wx + 16, wy + 168, 6f, MenuUi.WARN, 0);
        float by = wy + wh - 40;
        float bw = (ww - 24 - 6) / 2f;
        MenuUi.button(g, "SALVEAZĂ", wx + 12, by, bw, 26, true, MenuUi.inside(mx, my, wx + 12, by, bw, 26), true, MenuUi.ORANGE);
        MenuUi.button(g, "ANULEAZĂ", wx + 18 + bw, by, bw, 26, true, MenuUi.inside(mx, my, wx + 18 + bw, by, bw, 26), false, MenuUi.CYAN);
    }

    private void field(GuiGraphics g, String label, StringBuilder val, float x, float y, float w, boolean on, String hint) {
        Gfx.text(g, label, x, y, 5.4f, MenuUi.FAINT, 0, true, 1.2f);
        Gfx.rrect(g, x, y + 4, w, 24, 4f, on ? 0xDC1D3248 : 0xA00E1826);
        Gfx.rrect(g, x, y + 27, w, on ? 2f : 1f, 0f, on ? MenuUi.ORANGE : MenuUi.EDGE);
        boolean blink = on && (System.currentTimeMillis() / 500) % 2 == 0;
        String s = val.toString();
        if (s.isEmpty() && !on) Gfx.text(g, hint, x + 10, y + 20, 7f, MenuUi.FAINT, 0);
        else Gfx.text(g, MenuUi.clip(s, 7.6f, false, w - 24) + (blink ? "|" : ""), x + 10, y + 20, 7.6f, MenuUi.TEXT, 0);
    }

    // ------------------------------------------------------------------ input

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0) return super.mouseClicked(mx, my, button);
        if (editing >= 0) {
            if (MenuUi.inside(mx, my, wx + 16, wy + 78, ww - 32, 24)) focus = 0;
            else if (MenuUi.inside(mx, my, wx + 16, wy + 122, ww - 32, 24)) focus = 1;
            float by = wy + wh - 40;
            float bw = (ww - 24 - 6) / 2f;
            if (MenuUi.inside(mx, my, wx + 12, by, bw, 26)) saveEdit();
            else if (MenuUi.inside(mx, my, wx + 18 + bw, by, bw, 26)) editing = -1;
            return true;
        }
        int top = listTop();
        for (int k = 0; k < visibleRows(); k++) {
            int i = scroll + k;
            if (i >= cfg.servers.size()) break;
            float y = top + k * ROW_H;
            if (MenuUi.inside(mx, my, wx + 12, y, ww - 24, ROW_H - 4)) {
                selected = i;
                confirmDelete = false;
                error = "";
                setActive(i);
                return true;
            }
        }
        float by = wy + wh - 40;
        float bw = (ww - 24 - 3 * 6) / 4f;
        for (int i = 0; i < 4; i++) {
            float bx = wx + 12 + i * (bw + 6);
            if (!MenuUi.inside(mx, my, bx, by, bw, 26)) continue;
            if (i == 0) startEdit(cfg.servers.size());
            else if (i == 1) startEdit(selected);
            else if (i == 2) {
                if (confirmDelete) deleteSelected();
                else {
                    confirmDelete = true;
                    error = "Apasă încă o dată CONFIRMĂ ca să ștergi „" + cfg.servers.get(selected).name + "”.";
                }
            } else onClose();
            return true;
        }
        confirmDelete = false;
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        if (editing < 0) scroll = Math.max(0, Math.min(maxScroll(), scroll - (int) Math.signum(delta)));
        return true;
    }

    @Override
    public boolean charTyped(char c, int mods) {
        if (editing >= 0 && c >= 32 && c != 127) {
            StringBuilder f = focus == 0 ? fName : fIp;
            int cap = focus == 0 ? 24 : 80;
            if (f.length() < cap && !(focus == 1 && c == ' ')) f.append(c);
            error = "";
            return true;
        }
        return super.charTyped(c, mods);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == GLFW.GLFW_KEY_ESCAPE) {
            if (editing >= 0) editing = -1;
            else onClose();
            return true;
        }
        if (editing >= 0) {
            StringBuilder f = focus == 0 ? fName : fIp;
            if (key == GLFW.GLFW_KEY_BACKSPACE) {
                if (f.length() > 0) f.setLength(f.length() - 1);
                error = "";
            } else if (key == GLFW.GLFW_KEY_TAB) focus = 1 - focus;
            else if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
                if (focus == 0) focus = 1;
                else saveEdit();
            } else if (key == GLFW.GLFW_KEY_V && (mods & GLFW.GLFW_MOD_CONTROL) != 0) {
                String clip = Minecraft.getInstance().keyboardHandler.getClipboard();
                if (clip != null) {
                    for (char c : clip.toCharArray()) {
                        int cap = focus == 0 ? 24 : 80;
                        if (c >= 32 && c != 127 && f.length() < cap && !(focus == 1 && c == ' ')) f.append(c);
                    }
                }
                error = "";
            } else return super.keyPressed(key, scan, mods);
            return true;
        }
        if (key == GLFW.GLFW_KEY_DELETE) {
            confirmDelete = true;
            return true;
        }
        if (key == GLFW.GLFW_KEY_DOWN) selected = Math.min(cfg.servers.size() - 1, selected + 1);
        else if (key == GLFW.GLFW_KEY_UP) selected = Math.max(0, selected - 1);
        else if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) setActive(selected);
        else return super.keyPressed(key, scan, mods);
        if (selected < scroll) scroll = selected;
        if (selected >= scroll + visibleRows()) scroll = selected - visibleRows() + 1;
        return true;
    }
}
