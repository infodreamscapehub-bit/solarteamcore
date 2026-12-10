package ro.solarstudios.flowcity.interact;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;
import ro.solarstudios.flowcity.client.ui.Gfx;
import ro.solarstudios.flowcity.client.ui.Theme;
import ro.solarstudios.flowcity.client.ui.Ui;
import ro.solarstudios.flowcity.module.JsonClientModule;

/**
 * Meniul de interactiune (tasta G): panou glass intunecat, FlowCity, cu profilul jucatorului la stanga si actiunile pe categorii la dreapta.
 * Tranzitii: aparitia panoului si trecerea dintre meniu / introducere text / vizualizari. Ce actiuni apar si care sunt blocate
 * (si de ce) decide serverul; ecranul doar le deseneaza si trimite alegerea inapoi.
 */
public final class InteractScreen extends Screen {
    private enum Mode { MENU, INPUT, VIEW, PROFILE }

    private static final class Act {
        String id;
        String cat;
        String label;
        String icon;
        String input;
        String hint;
        boolean client;
        boolean enabled;
        String reason;
    }

    private static final class Hit {
        final int x;
        final int y;
        final int w;
        final int h;
        final Runnable run;

        Hit(int x, int y, int w, int h, Runnable run) {
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
            this.run = run;
        }
    }

    /** Actiunile al caror rezultat vine ca fereastra "view": ecranul ramane deschis ca sa o arate. */
    private static final Set<String> VIEW_ACTS = new HashSet<>();

    static {
        VIEW_ACTS.add("search");
        VIEW_ACTS.add("check_state");
        VIEW_ACTS.add("admin_info");
    }

    private JsonObject target = new JsonObject();
    private UUID targetId;
    private final List<Act> acts = new ArrayList<>();
    private final List<String[]> cats = new ArrayList<>();
    private String cat = "";
    private boolean canGive;

    private Mode mode = Mode.MENU;
    private long modeAt;
    private final long openedAt = System.currentTimeMillis();
    private Act input;
    private EditBox box;
    private int amount = 1;
    private JsonObject view = new JsonObject();
    private int scroll;
    private int maxScroll;

    private final List<Hit> hits = new ArrayList<>();
    private String toastText = "";
    private boolean toastBad;
    private long toastUntil;
    private String tip = "";
    private int tipX;
    private int tipY;

    private int px;
    private int py;
    private int pw;
    private int ph;

    public InteractScreen(JsonObject menu) {
        super(Component.literal("Interacțiune"));
        update(menu);
    }

    // ------------------------------------------------------------------ date

    void update(JsonObject menu) {
        target = menu.has("target") ? menu.getAsJsonObject("target") : new JsonObject();
        try {
            targetId = UUID.fromString(JsonClientModule.str(target, "uuid", ""));
        } catch (IllegalArgumentException e) {
            targetId = null;
        }
        canGive = JsonClientModule.bool(menu, "canGive", false);
        acts.clear();
        if (menu.has("actions")) {
            for (JsonElement el : menu.getAsJsonArray("actions")) {
                JsonObject o = el.getAsJsonObject();
                Act a = new Act();
                a.id = JsonClientModule.str(o, "id", "");
                a.cat = JsonClientModule.str(o, "cat", "");
                a.label = JsonClientModule.str(o, "label", a.id);
                a.icon = JsonClientModule.str(o, "icon", "");
                a.input = JsonClientModule.str(o, "input", "");
                a.hint = JsonClientModule.str(o, "hint", "");
                a.client = JsonClientModule.bool(o, "client", false);
                a.enabled = JsonClientModule.bool(o, "enabled", true);
                a.reason = JsonClientModule.str(o, "reason", "");
                acts.add(a);
            }
        }
        cats.clear();
        if (menu.has("cats")) {
            for (JsonElement el : menu.getAsJsonArray("cats")) {
                JsonObject o = el.getAsJsonObject();
                cats.add(new String[] {JsonClientModule.str(o, "id", ""), JsonClientModule.str(o, "label", "")});
            }
        }
        boolean keep = false;
        for (String[] c : cats) if (c[0].equals(cat)) keep = true;
        if (!keep) cat = cats.isEmpty() ? "" : cats.get(0)[0];
    }

    void showView(JsonObject v) {
        view = v;
        scroll = 0;
        setMode(Mode.VIEW);
    }

    public void toast(String text, boolean bad) {
        toastText = text;
        toastBad = bad;
        toastUntil = System.currentTimeMillis() + 3500;
    }

    private void setMode(Mode m) {
        mode = m;
        modeAt = System.currentTimeMillis();
        scroll = 0;
    }

    // ------------------------------------------------------------------ ciclu de viata

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void tick() {
        if (box != null) box.tick();
        // tinta a plecat de langa tine / a iesit: inchidem
        Minecraft mc = Minecraft.getInstance();
        if (targetId != null && mc.level != null && mc.player != null) {
            net.minecraft.world.entity.player.Player p = mc.level.getPlayerByUUID(targetId);
            if (p == null || p.distanceTo(mc.player) > InteractClient.range + 3f) onClose();
        }
    }

    private static float ease(float t) {
        float c = Mth.clamp(t, 0f, 1f);
        return 1f - (1f - c) * (1f - c) * (1f - c);
    }

    // ------------------------------------------------------------------ desen

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        hits.clear();
        tip = "";
        long now = System.currentTimeMillis();
        float open = ease((now - openedAt) / 190f);
        pw = Math.min(width - 20, 424);
        ph = Math.min(height - 20, 256);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        try {
            Gfx.alpha = open;
            Ui.rect(g, 0, 0, width, height, 0x88050608);
            g.pose().pushPose();
            float sc = 0.95f + 0.05f * open;
            g.pose().translate(width / 2f, height / 2f, 0);
            g.pose().scale(sc, sc, 1f);
            g.pose().translate(-width / 2f, -height / 2f, 0);
            panel(g, mx, my, open, now);
            g.pose().popPose();
        } catch (RuntimeException ex) {
            org.apache.logging.log4j.LogManager.getLogger("FlowCity").error("Eroare la desenarea meniului de interactiune", ex);
            Ui.textCenter(g, "Eroare interfata (vezi latest.log). Apasa ESC.", width / 2, height / 2, Theme.BAD);
        } finally {
            Gfx.alpha = 1f;
        }
        if (!tip.isEmpty()) {
            int w = Ui.width(tip) + 12;
            int x = Math.min(width - w - 4, tipX + 10);
            int y = Math.min(height - 20, tipY + 12);
            Gfx.rrect(g, x, y, w, 16, 4, 0xF0101216);
            Ui.text(g, tip, x + 6, y + 4, Theme.WARN);
        }
    }

    private void panel(GuiGraphics g, int mx, int my, float open, long now) {
        // sticla: umbra, contur fin luminos, umplere in gradient usor translucida, linie de lumina sus
        Gfx.rrect(g, px - 3, py + 3, pw + 6, ph + 4, 14, 0x55000000);
        Gfx.rrect(g, px - 1, py - 1, pw + 2, ph + 2, 13, 0x30FFFFFF);
        Gfx.rrect(g, px, py, pw, ph, 12, 0xEB1D2128, 0xEB0F1217);
        Gfx.rrect(g, px + 14, py + 1, pw - 28, 1, 0, 0x40FFFFFF);
        // brand
        Gfx.disc(g, px + 17, py + 17, 4, Theme.ACCENT);
        Ui.smallCaps(g, "FlowCity", px + 27, py + 13, Theme.TEXT);
        Ui.text(g, "Interacțiune", px + 27 + Ui.smallCapsWidth("FlowCity") + 8, py + 13, Theme.FAINT);
        // inchidere
        int cx = px + pw - 26;
        boolean hov = Ui.in(mx, my, cx, py + 8, 18, 18);
        if (hov) Gfx.rrect(g, cx, py + 8, 18, 18, 6, 0x33FFFFFF);
        Gfx.line(g, cx + 5, py + 13, cx + 13, py + 21, 1.4f, hov ? Theme.BAD : Theme.MUTED);
        Gfx.line(g, cx + 13, py + 13, cx + 5, py + 21, 1.4f, hov ? Theme.BAD : Theme.MUTED);
        hits.add(new Hit(cx, py + 8, 18, 18, this::onClose));

        profileCard(g, now);

        // continutul din dreapta, cu tranzitie (alunecare + aparitie) la schimbarea modului
        float t = ease((now - modeAt) / 170f);
        int ax = px + 156;
        int ay = py + 34;
        int aw = pw - 168;
        int ah = ph - 46;
        float base = Gfx.alpha;
        Gfx.alpha = base * t;
        g.pose().pushPose();
        g.pose().translate((1f - t) * 14f, 0, 0);
        switch (mode) {
            case MENU:
                menu(g, mx, my, ax, ay, aw, ah);
                break;
            case INPUT:
                inputView(g, mx, my, ax, ay, aw, ah);
                break;
            case VIEW:
                viewPane(g, mx, my, ax, ay, aw, ah, JsonClientModule.str(view, "title", "Detalii"), false);
                break;
            default:
                viewPane(g, mx, my, ax, ay, aw, ah, "Profil jucător", true);
                break;
        }
        g.pose().popPose();
        Gfx.alpha = base;

        if (!toastText.isEmpty() && now < toastUntil) {
            int w = Math.min(aw, Ui.width(toastText) + 24);
            int x = ax + (aw - w) / 2;
            int y = py + ph - 26;
            Gfx.rrect(g, x, y, w, 18, 6, 0xF0101216);
            Gfx.rrect(g, x + 5, y + 5, 3, 8, 1, toastBad ? Theme.BAD : Theme.OK);
            Ui.text(g, Ui.clip(toastText, w - 22), x + 13, y + 5, Theme.TEXT);
        }
    }

    // ------------------------------------------------------------------ cardul jucatorului

    private void profileCard(GuiGraphics g, long now) {
        int x = px + 12;
        int y = py + 34;
        int w = 132;
        int h = ph - 46;
        Gfx.rrect(g, x - 1, y - 1, w + 2, h + 2, 11, 0x1EFFFFFF);
        Gfx.rrect(g, x, y, w, h, 10, 0x40141820, 0x400C0F13);
        int accent = InteractClient.roleColor(target);
        // fata + inel de accent
        int face = 38;
        int fx = x + (w - face) / 2;
        int fy = y + 10;
        Gfx.rrect(g, fx - 2, fy - 2, face + 4, face + 4, 8, accent);
        ResourceLocation skin = DefaultPlayerSkin.getDefaultSkin(targetId == null ? new UUID(0, 0) : targetId);
        Minecraft mc = Minecraft.getInstance();
        if (targetId != null && mc.getConnection() != null) {
            PlayerInfo pi = mc.getConnection().getPlayerInfo(targetId);
            if (pi != null) skin = pi.getSkinLocation();
        }
        PlayerFaceRenderer.draw(g, skin, fx, fy, face);
        String name = JsonClientModule.str(target, "name", "?");
        int ny = fy + face + 8;
        Ui.textCenter(g, Ui.clip(name, w - 10), x + w / 2, ny, Theme.TEXT);
        int id = JsonClientModule.integer(target, "id", 0);
        if (id > 0) {
            String idTxt = "ID " + id;
            int iw = Ui.width(idTxt) + 12;
            Gfx.rrect(g, x + (w - iw) / 2f, ny + 12, iw, 12, 6, 0x33FFFFFF);
            Ui.textCenter(g, idTxt, x + w / 2, ny + 14, Theme.MUTED);
        }
        int ry = ny + 32;
        ry = row(g, x + 10, ry, w - 20, "Job", orDash(JsonClientModule.str(target, "job", "")));
        ry = row(g, x + 10, ry, w - 20, "Facțiune", orDash(JsonClientModule.str(target, "faction", "")));
        ry = row(g, x + 10, ry, w - 20, "Grad", orDash(JsonClientModule.str(target, "rank", "")));
        // stare online + etichete de stare
        Gfx.disc(g, x + 13, ry + 4, 2.5f, JsonClientModule.bool(target, "online", true) ? Theme.OK : Theme.FAINT);
        Ui.text(g, JsonClientModule.bool(target, "online", true) ? "Online" : "Offline", x + 21, ry, Theme.MUTED);
        int sx = x + 10;
        int sy = ry + 14;
        if (target.has("state")) {
            for (JsonElement el : target.getAsJsonArray("state")) {
                String s = el.getAsString();
                String label = s.equals("cuffed") ? "Încătușat" : s.equals("downed") ? "La pământ" : s.equals("shift") ? "În tură" : s;
                int col = s.equals("shift") ? Theme.OK : Theme.BAD;
                int cw = Ui.width(label) + 10;
                if (sx + cw > x + w - 8) {
                    sx = x + 10;
                    sy += 14;
                }
                Gfx.rrect(g, sx, sy, cw, 12, 6, Theme.alpha(col, 0x40));
                Ui.text(g, label, sx + 5, sy + 2, col);
                sx += cw + 4;
            }
        }
        // insigna de rol, jos
        String[] order = {"founder", "police", "ems", "fire", "security", "mechanic", "staff"};
        String[] names = {"FONDATOR", "POLIȚIE", "EMS", "POMPIERI", "SECURITY", "MECANIC", "STAFF"};
        int[] cols = {0xFFE9A23B, 0xFF5B8DEF, 0xFFE5534B, 0xFFEE8A2E, 0xFFC9B458, 0xFF7FB38A, 0xFF9B8CFF};
        int bx = x + 10;
        int by = y + h - 22;
        for (int i = 0; i < order.length; i++) {
            if (!InteractClient.hasRole(target, order[i])) continue;
            int bw = Ui.width(names[i]) + 12;
            if (bx + bw > x + w - 8) break;
            Gfx.rrect(g, bx, by, bw, 13, 6, Theme.alpha(cols[i], 0x45));
            Ui.text(g, names[i], bx + 6, by + 3, cols[i]);
            bx += bw + 4;
        }
    }

    private int row(GuiGraphics g, int x, int y, int w, String k, String v) {
        Ui.text(g, k, x, y, Theme.FAINT);
        Ui.textRight(g, Ui.clip(v, w - Ui.width(k) - 8), x + w, y, Theme.TEXT);
        return y + 12;
    }

    private static String orDash(String s) {
        return s == null || s.isEmpty() ? "—" : s;
    }

    // ------------------------------------------------------------------ meniul principal

    private void menu(GuiGraphics g, int mx, int my, int x, int y, int w, int h) {
        // categorii
        int cx = x;
        for (String[] c : cats) {
            int cw = Ui.width(c[1]) + 20;
            boolean sel = c[0].equals(cat);
            boolean hov = Ui.in(mx, my, cx, y, cw, 20);
            if (sel) Gfx.rrect(g, cx, y, cw, 20, 8, Theme.alpha(Theme.ACCENT, 0x38));
            else if (hov) Gfx.rrect(g, cx, y, cw, 20, 8, 0x22FFFFFF);
            Ui.textCenter(g, c[1], cx + cw / 2, y + 6, sel ? Theme.ACCENT : hov ? Theme.TEXT : Theme.MUTED);
            final String id = c[0];
            hits.add(new Hit(cx, y, cw, 20, () -> {
                cat = id;
                scroll = 0;
                modeAt = System.currentTimeMillis();
            }));
            cx += cw + 4;
        }
        // grila de actiuni, 2 coloane, cu derulare
        List<Act> list = new ArrayList<>();
        for (Act a : acts) if (a.cat.equals(cat)) list.add(a);
        int gy = y + 28;
        int gh = h - 28 - 8;
        int cw = (w - 6) / 2;
        int rowH = 34;
        int rows = (list.size() + 1) / 2;
        int content = rows * rowH;
        maxScroll = Math.max(0, content - gh);
        scroll = Mth.clamp(scroll, 0, maxScroll);
        g.enableScissor(x - 2, gy - 2, x + w + 2, gy + gh);
        for (int i = 0; i < list.size(); i++) {
            Act a = list.get(i);
            int bx = x + (i % 2) * (cw + 6);
            int by = gy + (i / 2) * rowH - scroll;
            if (by + rowH < gy - 2 || by > gy + gh) continue;
            button(g, mx, my, a, bx, by, cw, rowH - 6, gy, gy + gh);
        }
        g.disableScissor();
        if (maxScroll > 0) {
            int th = Math.max(18, gh * gh / content);
            int ty = gy + (int) ((gh - th) * (scroll / (float) maxScroll));
            Gfx.rrect(g, x + w + 3, ty, 2, th, 1, 0x66FFFFFF);
        }
        if (list.isEmpty()) Ui.textCenter(g, "Nicio acțiune disponibilă.", x + w / 2, gy + 20, Theme.FAINT);
    }

    private void button(GuiGraphics g, int mx, int my, Act a, int x, int y, int w, int h, int clipTop, int clipBottom) {
        boolean inClip = my >= clipTop && my <= clipBottom;
        boolean hov = inClip && Ui.in(mx, my, x, y, w, h);
        int accent = Theme.ACCENT;
        int bg = !a.enabled ? 0x22FFFFFF : hov ? 0x4DFFFFFF : 0x30FFFFFF;
        Gfx.rrect(g, x, y, w, h, 8, bg, hov && a.enabled ? 0x30FFFFFF : bg);
        if (hov && a.enabled) {
            Gfx.rrect(g, x, y + 7, 2, h - 14, 1, accent);
            Gfx.rrect(g, x - 1, y - 1, w + 2, h + 2, 9, Theme.alpha(accent, 0x30));
            Gfx.rrect(g, x, y, w, h, 8, 0x45FFFFFF);
        }
        int ic = !a.enabled ? Theme.FAINT : hov ? accent : Theme.mix(Theme.MUTED, 0xFFFFFFFF, 0.35f);
        InteractIcons.draw(g, a.icon, x + 17, y + h / 2f, hov && a.enabled ? 8.2f : 7.2f, ic);
        Ui.text(g, Ui.clip(a.label, w - 40), x + 32, y + (h - 8) / 2, !a.enabled ? Theme.FAINT : hov ? Theme.TEXT : 0xFFD6D6D2);
        if (a.enabled) {
            if (inClip) hits.add(new Hit(x, y, w, h, () -> choose(a)));
        } else if (hov && !a.reason.isEmpty()) {
            tip = a.reason;
            tipX = mx;
            tipY = my;
        }
    }

    private void choose(Act a) {
        if (a.client) {
            setMode(Mode.PROFILE);
            return;
        }
        if (!a.input.isEmpty()) {
            input = a;
            amount = 1;
            box = new EditBox(Minecraft.getInstance().font, 0, 0, 100, 14, Component.empty());
            box.setBordered(false);
            box.setMaxLength(160);
            box.setTextColor(Theme.TEXT);
            if (!a.hint.isEmpty()) box.setSuggestion(a.hint);
            box.setResponder(s -> box.setSuggestion(s.isEmpty() && input != null && !input.hint.isEmpty() ? input.hint : null));
            box.setFocused(true);
            setMode(Mode.INPUT);
            return;
        }
        fire(a, "", 1);
    }

    private void fire(Act a, String text, int amt) {
        if (targetId == null) return;
        InteractClient.sendAct(targetId, a.id, text, amt);
        if (!VIEW_ACTS.contains(a.id)) onClose();
    }

    // ------------------------------------------------------------------ introducere text / cantitate

    private void inputView(GuiGraphics g, int mx, int my, int x, int y, int w, int h) {
        if (input == null) {
            setMode(Mode.MENU);
            return;
        }
        InteractIcons.draw(g, input.icon, x + 10, y + 9, 8f, Theme.ACCENT);
        Ui.text(g, input.label, x + 26, y + 5, Theme.TEXT);
        int fy = y + 30;
        if (input.input.equals("amount")) {
            int max = Math.max(1, Minecraft.getInstance().player == null ? 1 : Minecraft.getInstance().player.getMainHandItem().getCount());
            amount = Mth.clamp(amount, 1, max);
            Ui.text(g, "Câte bucăți dai (ai " + max + " în mână)", x, fy, Theme.MUTED);
            int by = fy + 16;
            stepper(g, mx, my, x, by, "−", () -> amount = Math.max(1, amount - 1));
            Gfx.rrect(g, x + 30, by, 60, 24, 8, 0x30FFFFFF);
            Ui.textCenter(g, String.valueOf(amount), x + 60, by + 8, Theme.TEXT);
            stepper(g, mx, my, x + 94, by, "+", () -> amount = Math.min(max, amount + 1));
            smallBtn(g, mx, my, x + 130, by, 44, 24, "Tot", false, () -> amount = max);
        } else {
            Ui.text(g, input.hint.isEmpty() ? "Text" : input.hint, x, fy, Theme.MUTED);
            int by = fy + 14;
            Gfx.rrect(g, x, by, w, 26, 8, 0x38FFFFFF);
            Gfx.rrect(g, x + 8, by + 23, w - 16, 1, 0, box != null && box.isFocused() ? Theme.ACCENT : 0x33FFFFFF);
            if (box != null) {
                box.setX(x + 10);
                box.setY(by + 9);
                box.setWidth(w - 20);
                box.render(g, mx, my, 0);
            }
        }
        int by = y + h - 36;
        smallBtn(g, mx, my, x, by, 70, 24, "Înapoi", false, () -> setMode(Mode.MENU));
        smallBtn(g, mx, my, x + w - 96, by, 96, 24, "Trimite", true, this::submit);
    }

    private void stepper(GuiGraphics g, int mx, int my, int x, int y, String label, Runnable r) {
        smallBtn(g, mx, my, x, y, 26, 24, label, false, r);
    }

    private void smallBtn(GuiGraphics g, int mx, int my, int x, int y, int w, int h, String label, boolean primary, Runnable r) {
        boolean hov = Ui.in(mx, my, x, y, w, h);
        int bg = primary ? (hov ? Theme.lighten(Theme.ACCENT, 14) : Theme.ACCENT) : (hov ? 0x4DFFFFFF : 0x30FFFFFF);
        Gfx.rrect(g, x, y, w, h, 8, bg);
        Ui.textCenter(g, label, x + w / 2, y + (h - 8) / 2, primary ? 0xFF1A1A1A : Theme.TEXT);
        hits.add(new Hit(x, y, w, h, r));
    }

    private void submit() {
        if (input == null) return;
        String text = box == null ? "" : box.getValue().trim();
        if (input.input.equals("text") && text.isEmpty()) {
            toast("Scrie ceva înainte să trimiți.", true);
            return;
        }
        Act a = input;
        input = null;
        box = null;
        fire(a, text, amount);
    }

    // ------------------------------------------------------------------ vizualizari (rezultate de la server / profil)

    private void viewPane(GuiGraphics g, int mx, int my, int x, int y, int w, int h, String title, boolean profile) {
        Ui.text(g, Ui.clip(title, w - 4), x, y + 5, Theme.TEXT);
        Gfx.rrect(g, x, y + 20, w, 1, 0, 0x22FFFFFF);
        List<String[]> rows = new ArrayList<>();
        if (profile) {
            rows.add(new String[] {"Utilizator", JsonClientModule.str(target, "name", "?")});
            rows.add(new String[] {"ID jucător", String.valueOf(JsonClientModule.integer(target, "id", 0))});
            rows.add(new String[] {"Job", orDash(JsonClientModule.str(target, "job", ""))});
            rows.add(new String[] {"Facțiune", orDash(JsonClientModule.str(target, "faction", ""))});
            rows.add(new String[] {"Grad", orDash(JsonClientModule.str(target, "rank", ""))});
            rows.add(new String[] {"Stare", JsonClientModule.bool(target, "online", true) ? "Online" : "Offline"});
            if (target.has("group")) rows.add(new String[] {"Grup", JsonClientModule.str(target, "group", "")});
            if (target.has("hasId")) rows.add(new String[] {"Buletin", JsonClientModule.bool(target, "hasId", false) ? "Valid" : "Lipsă / expirat"});
            if (target.has("hasLicense")) rows.add(new String[] {"Permis", JsonClientModule.bool(target, "hasLicense", false) ? "Valid" : "Lipsă / expirat"});
        } else {
            if (view.has("rows")) {
                for (JsonElement el : view.getAsJsonArray("rows")) {
                    JsonObject o = el.getAsJsonObject();
                    rows.add(new String[] {JsonClientModule.str(o, "k", ""), JsonClientModule.str(o, "v", "")});
                }
            }
            if (view.has("lines")) {
                for (JsonElement el : view.getAsJsonArray("lines")) rows.add(new String[] {"", el.getAsString()});
            }
        }
        int ly = y + 28;
        int lh = h - 28 - 40;
        int rowH = 15;
        maxScroll = Math.max(0, rows.size() * rowH - lh);
        scroll = Mth.clamp(scroll, 0, maxScroll);
        g.enableScissor(x, ly, x + w, ly + lh);
        for (int i = 0; i < rows.size(); i++) {
            int ry = ly + i * rowH - scroll;
            if (ry + rowH < ly || ry > ly + lh) continue;
            String[] r = rows.get(i);
            if (i % 2 == 0) Gfx.rrect(g, x, ry - 2, w, rowH, 4, 0x14FFFFFF);
            if (r[0].isEmpty()) {
                Ui.text(g, Ui.clip(r[1], w - 12), x + 6, ry + 2, Theme.TEXT);
            } else {
                Ui.text(g, r[0], x + 6, ry + 2, Theme.FAINT);
                Ui.textRight(g, Ui.clip(r[1], w - Ui.width(r[0]) - 24), x + w - 6, ry + 2, Theme.TEXT);
            }
        }
        g.disableScissor();
        smallBtn(g, mx, my, x, y + h - 36, 70, 24, "Înapoi", false, () -> setMode(Mode.MENU));
    }

    // ------------------------------------------------------------------ input

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0 && System.currentTimeMillis() - openedAt > 160) {
            if (mode == Mode.INPUT && box != null) box.mouseClicked(mx, my, button);
            for (int i = hits.size() - 1; i >= 0; i--) {
                Hit h = hits.get(i);
                if (mx >= h.x && mx < h.x + h.w && my >= h.y && my < h.y + h.h) {
                    Minecraft.getInstance().getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
                        net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1.2f, 0.6f));
                    h.run.run();
                    return true;
                }
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        if (mode == Mode.MENU || mode == Mode.VIEW || mode == Mode.PROFILE) {
            scroll = Mth.clamp(scroll - (int) (delta * 14), 0, maxScroll);
            return true;
        }
        return super.mouseScrolled(mx, my, delta);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (mode == Mode.INPUT) {
            if (key == GLFW.GLFW_KEY_ESCAPE) {
                setMode(Mode.MENU);
                return true;
            }
            if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
                submit();
                return true;
            }
            if (box != null && box.keyPressed(key, scan, mods)) return true;
            return true; // cat scrii, tastele nu inchid meniul
        }
        if (mode != Mode.MENU && key == GLFW.GLFW_KEY_ESCAPE) {
            setMode(Mode.MENU);
            return true;
        }
        if (InteractClient.open != null && InteractClient.open.matches(key, scan)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public boolean charTyped(char c, int mods) {
        if (mode == Mode.INPUT && box != null) return box.charTyped(c, mods);
        return super.charTyped(c, mods);
    }
}
