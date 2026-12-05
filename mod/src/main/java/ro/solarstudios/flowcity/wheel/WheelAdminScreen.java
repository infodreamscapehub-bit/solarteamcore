package ro.solarstudios.flowcity.wheel;

import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import ro.solarstudios.flowcity.cars.client.Sk;
import ro.solarstudios.flowcity.client.ui.FlowScreen;
import ro.solarstudios.flowcity.client.ui.Gfx;
import ro.solarstudios.flowcity.client.ui.Ui;

/**
 * Editorul Rotii Norocului (FAdmin > Roata): GENERAL, PREMII (grila de segmente + editor cu stoc, ponderi rapide, culori,
 * alegere item din inventar), ACCES &amp; COST, ISTORIC si SABLOANE (seturi gata facute). Tema FlowCity.
 */
public final class WheelAdminScreen extends FlowScreen {
    private static final int CELL_W = 98;
    private static final int CELL_H = 17;
    private static final int LIST_W = CELL_W * 2 + 4;
    private static final String[] TABS = {"GENERAL", "PREMII", "ACCES & COST", "ISTORIC", "SABLOANE"};
    private static final int[] TAB_W = {56, 52, 80, 54, 62};
    private static final String[][] TYPES = {
        {"item", "Item"}, {"money", "Cash"}, {"bank", "Banca"},
        {"xp", "XP"}, {"bpxp", "XP pass"}, {"bplevel", "Nivel"}, {"command", "Special"}
    };
    private static final int[] SWATCH = {0xFF13C7C0, 0xFF9B5CF6, 0xFFE0A526, 0xFFE0568A, 0xFF2F7FD6, 0xFF2FBF5B};
    /** id, titlu, descriere */
    private static final String[][] TEMPLATES = {
        {"standard", "STANDARD · 12 segmente", "Mix echilibrat: cash, banca, XP, iteme si doua jackpot-uri."},
        {"bani", "DOAR BANI · 8 segmente", "Numai cash, de la 100$ la jackpot 50.000$."},
        {"casino20", "CASINO · 20 segmente", "Roata plina: cash, banca, XP, XP pass, iteme rare si jackpot 100.000$."}
    };

    private final EditBox material = field("material (ex. DIAMOND)", 48, null);
    private final EditBox name = field("nume (gol = automat)", 24, null);
    private final EditBox descr = field("descriere (optional)", 48, null);
    private final EditBox amount = field("cantitate / suma", 10, null);
    private final EditBox weight = field("pondere (1-1000)", 4, null);
    private final EditBox stock = field("infinit", 7, null);
    private final EditBox color = field("#RRGGBB", 7, null);
    private final EditBox icon = field("iconita (ex. EMERALD)", 48, null);
    private final EditBox command = field("comanda, fara / (%player%)", 180, null);
    private final EditBox cCooldown = field("ore", 6, null);
    private final EditBox cCost = field("cost rotire", 10, null);
    private final EditBox cFree = field("gratuite/zi", 3, null);
    private final EditBox cMax = field("max/zi", 3, null);
    private final EditBox cAnim = field("secunde", 3, null);

    private final List<EditBox> all = new ArrayList<>();
    private long selected = -1;
    private String newType = "item";
    private boolean announce;
    private boolean enabled = true;
    private boolean cfgEnabled = true;
    private int tab = 1;
    private boolean cfgLoaded;
    private boolean picking;
    private String armedTpl = "";
    private long armedAt;

    public WheelAdminScreen() {
        super("Roata norocului", 560, 372);
        for (EditBox f : new EditBox[] {material, name, descr, amount, weight, stock, color, icon, command, cCooldown, cCost, cFree, cMax, cAnim}) {
            all.add(f);
        }
        weight.setValue("25");
    }

    @Override
    protected void init() {
        WheelClient.sendAction("admin_list", new JsonObject());
    }

    @Override
    protected List<EditBox> fields() {
        return all;
    }

    /** Date noi de la server. */
    public void refreshed() {
        if (selected >= 0 && find(selected) == null) selected = -1;
        if (!cfgLoaded) loadCfg();
    }

    private void loadCfg() {
        WheelState.Cfg c = WheelState.cfg;
        cCooldown.setValue(trimNum(c.cooldownHours));
        cCost.setValue(trimNum(c.cost));
        cFree.setValue(String.valueOf(c.freeSpins));
        cMax.setValue(String.valueOf(c.maxPerDay));
        cAnim.setValue(String.valueOf(c.animSeconds));
        cfgEnabled = c.enabled;
        cfgLoaded = true;
    }

    private static String trimNum(double d) {
        return d == Math.rint(d) ? String.valueOf((long) d) : String.valueOf(d);
    }

    private WheelState.AdminPrize find(long id) {
        for (WheelState.AdminPrize p : WheelState.admin) if (p.id == id) return p;
        return null;
    }

    private int indexOf(long id) {
        for (int i = 0; i < WheelState.admin.size(); i++) if (WheelState.admin.get(i).id == id) return i;
        return -1;
    }

    private void select(WheelState.AdminPrize p) {
        selected = p.id;
        newType = p.type;
        material.setValue(p.material);
        name.setValue(p.name);
        descr.setValue(p.descr);
        amount.setValue(trimNum(p.amount));
        weight.setValue(String.valueOf(p.weight));
        stock.setValue(p.stock < 0 ? "" : String.valueOf(p.stock));
        color.setValue(p.color);
        icon.setValue(p.icon);
        command.setValue(p.command);
        announce = p.announce;
        enabled = p.enabled;
    }

    private void clearForm() {
        selected = -1;
        material.setValue("");
        name.setValue("");
        descr.setValue("");
        amount.setValue("");
        weight.setValue("25");
        stock.setValue("");
        color.setValue("");
        icon.setValue("");
        command.setValue("");
        announce = false;
        enabled = true;
    }

    private static int parse(String hex, int fallback) {
        try {
            String h = hex.startsWith("#") ? hex.substring(1) : hex;
            if (h.length() != 6) return fallback;
            return 0xFF000000 | Integer.parseInt(h, 16);
        } catch (RuntimeException e) {
            return fallback;
        }
    }

    private static ItemStack icon(String material) {
        if (material == null || material.isEmpty()) return ItemStack.EMPTY;
        String id = material.toLowerCase(Locale.ROOT);
        try {
            ResourceLocation rl = id.indexOf(':') > 0 ? new ResourceLocation(id) : new ResourceLocation("minecraft", id);
            Item it = ForgeRegistries.ITEMS.getValue(rl);
            return it == null ? ItemStack.EMPTY : new ItemStack(it);
        } catch (RuntimeException e) {
            return ItemStack.EMPTY;
        }
    }

    private static ItemStack prizeIcon(WheelState.AdminPrize p) {
        ItemStack st = icon(p.icon);
        if (!st.isEmpty()) return st;
        return "item".equals(p.type) ? icon(p.material) : ItemStack.EMPTY;
    }

    private static String typeShort(String type) {
        for (String[] t : TYPES) if (t[0].equals(type)) return t[1];
        return type;
    }

    private int stockVal() {
        try {
            int v = Integer.parseInt(stock.getValue().trim());
            return Math.max(-1, v);
        } catch (RuntimeException e) {
            return -1;
        }
    }

    private void fill(JsonObject o, boolean forAdd) {
        if (forAdd) o.addProperty("type", newType);
        if ("item".equals(newType) && !material.getValue().trim().isEmpty()) o.addProperty("material", material.getValue().trim());
        if (!amount.getValue().trim().isEmpty()) {
            o.addProperty("amount", Double.parseDouble(amount.getValue().trim().replace(',', '.')));
        }
        o.addProperty("name", name.getValue().trim());
        o.addProperty("descr", descr.getValue().trim());
        o.addProperty("icon", icon.getValue().trim());
        o.addProperty("command", command.getValue().trim());
        o.addProperty("weight", intOr(weight.getValue(), 25));
        o.addProperty("stock", stockVal());
        o.addProperty("color", color.getValue().trim());
        o.addProperty("announce", announce);
    }

    private void sendAdd() {
        JsonObject o = new JsonObject();
        try {
            fill(o, true);
        } catch (NumberFormatException e) {
            toast("Cantitate invalida.", true);
            return;
        }
        WheelClient.sendAction("admin_add", o);
    }

    private void sendSave() {
        if (selected < 0) return;
        JsonObject o = new JsonObject();
        o.addProperty("id", selected);
        try {
            fill(o, false);
        } catch (NumberFormatException e) {
            toast("Cantitate invalida.", true);
            return;
        }
        o.addProperty("enabled", enabled);
        WheelClient.sendAction("admin_update", o);
    }

    private void sendCfg() {
        JsonObject o = new JsonObject();
        o.addProperty("enabled", cfgEnabled);
        try {
            o.addProperty("cooldown-hours", Double.parseDouble(cCooldown.getValue().trim().replace(',', '.')));
            o.addProperty("cost", Double.parseDouble(cCost.getValue().trim().replace(',', '.')));
        } catch (NumberFormatException e) {
            toast("Numar invalid.", true);
            return;
        }
        o.addProperty("free-spins", intOr(cFree.getValue(), 1));
        o.addProperty("max-per-day", intOr(cMax.getValue(), 1));
        o.addProperty("animation-seconds", intOr(cAnim.getValue(), 6));
        cfgLoaded = false;
        WheelClient.sendAction("admin_cfg", o);
    }

    private static int intOr(String s, int d) {
        try {
            return Integer.parseInt(s.trim());
        } catch (RuntimeException e) {
            return d;
        }
    }

    private void move(int dir) {
        if (selected < 0) return;
        JsonObject o = new JsonObject();
        o.addProperty("id", selected);
        o.addProperty("dir", dir);
        WheelClient.sendAction("admin_move", o);
    }

    private void addTo(EditBox f, double d) {
        double v = 0;
        try {
            v = Double.parseDouble(f.getValue().trim().replace(',', '.'));
        } catch (RuntimeException ignored) {
            // camp gol
        }
        f.setValue(trimNum(Math.max(0, v + d)));
    }

    // ------------------------------------------------------------------ cadru

    @Override
    protected boolean framed() {
        return false;
    }

    @Override
    protected void header(GuiGraphics ms, String title, String subtitle, int mx, int my) {
        Gfx.text(ms, title.toUpperCase(Locale.ROOT), px + 14, py + 17, 11, Sk.WHITE, 0, true, 0f);
        int tx = px + 24 + (int) Gfx.width(title.toUpperCase(Locale.ROOT), 11, true);
        for (int i = 0; i < TABS.length; i++) {
            final int fi = i;
            chip(ms, TABS[i], tx, py + 11, TAB_W[i], 15, mx, my, tab == i, Sk.WARN, () -> {
                tab = fi;
                picking = false;
                if (fi == 3 && !WheelState.statsLoaded) WheelClient.sendAction("admin_stats", new JsonObject());
            });
            tx += TAB_W[i] + 4;
        }
        // starea rotii
        int sx = px + pw - 104;
        Sk.slant(ms, sx, py + 11, 62, 15, 4f, cfgEnabled ? 0xFF1E5A38 : 0xFF6A2420);
        Ui.textCenter(ms, cfgEnabled ? "ACTIVA" : "OPRITA", sx + 32, py + 15, cfgEnabled ? Sk.GOOD : Sk.BAD);
        Gfx.rrect(ms, px + 10, py + HEAD, pw - 20, 1, 0, 0xFF22344D);
        Sk.close(ms, px + pw - 28, py + 2, mx, my);
        hit(px + pw - 28, py + 2, 20, 20, this::onClose);
    }

    @Override
    protected void button(GuiGraphics ms, String label, int x, int y, int w, int h, int mx, int my,
                          boolean enabled, int color, Runnable action) {
        boolean hover = enabled && Ui.in(mx, my, x, y, w, h);
        int bg;
        int fg = 0xFF061426;
        if (!enabled) {
            bg = 0xFF14202F;
            fg = Sk.FAINT;
        } else if (color == Sk.ACC) {
            bg = hover ? 0xFF7DBBFF : Sk.ACC;
        } else if (color == Sk.GOOD || color == Sk.BAD || color == Sk.WARN) {
            bg = Gfx.mixArgb(color, 0xFFFFFFFF, hover ? 0.18f : 0f);
        } else {
            bg = hover ? 0xFF22344D : 0xFF1B2839;
            fg = hover ? Sk.WHITE : 0xFFC9CBD0;
        }
        Sk.slant(ms, x, y, w, h, Math.min(5f, h / 3f), bg);
        Ui.textCenter(ms, Ui.clip(label, w - 6), x + w / 2 + 1, y + (h - 8) / 2, fg);
        if (enabled) hit(x, y, w, h, action);
    }

    @Override
    protected int chip(GuiGraphics ms, String label, int x, int y, int w, int h, int mx, int my,
                       boolean selected, int color, Runnable action) {
        boolean hover = Ui.in(mx, my, x, y, w, h);
        Sk.slant(ms, x, y, w, h, Math.min(4f, h / 3f), selected ? color : (hover ? Sk.ROW_HOT : Sk.ROW));
        Ui.textCenter(ms, Ui.clip(label, w - 4), x + w / 2 + 1, y + (h - 8) / 2, selected ? 0xFF061426 : (hover ? Sk.WHITE : Sk.MUTED));
        hit(x, y, w, h, action);
        return w;
    }

    @Override
    protected void drawField(GuiGraphics ms, EditBox f, int x, int y, int w, int h, int mx, int my) {
        Ui.rect(ms, x, y, w, h, 0xFF0B1422);
        Ui.rect(ms, x, y + h - 1, w, 1, f.isFocused() ? Sk.ACC : 0xFF22344D);
        f.setX(x + 5);
        f.setY(y + (h - 8) / 2);
        f.setWidth(w - 10);
        f.render(ms, mx, my, 0);
    }

    private void show(EditBox f) {
        f.setVisible(true);
    }

    private void label(GuiGraphics ms, String t, int x, int y) {
        Ui.text(ms, t, x, y, Sk.MUTED);
    }

    private void quick(GuiGraphics ms, String label, int x, int y, int w, int mx, int my, Runnable action) {
        button(ms, label, x, y, w, 15, mx, my, true, 0xFF1B2839, action);
    }

    @Override
    protected void draw(GuiGraphics ms, int mx, int my) {
        Sk.background(ms, 0, 0, width, height, 1f);
        Sk.cut(ms, px, py, pw, ph, 12f, Sk.PANEL);
        header(ms, "Roata norocului", "", mx, my);
        for (EditBox f : all) {
            f.setVisible(false);
            f.setX(-1000);
            f.setY(-1000);
        }
        switch (tab) {
            case 0:
                drawGeneral(ms, mx, my);
                break;
            case 1:
                if (picking) drawPicker(ms, mx, my);
                else drawPrizes(ms, mx, my);
                break;
            case 2:
                drawAccess(ms, mx, my);
                break;
            case 3:
                drawStats(ms, mx, my);
                break;
            default:
                drawTemplates(ms, mx, my);
                break;
        }
    }

    // ------------------------------------------------------------------ GENERAL

    private void drawGeneral(GuiGraphics ms, int mx, int my) {
        if (!cfgLoaded) loadCfg();
        int x = px + 16;
        int y = py + HEAD + 14;
        int w = (pw - 44) / 2;
        List<WheelState.AdminPrize> list = WheelState.admin;
        int on = 0;
        long total = 0;
        for (WheelState.AdminPrize p : list) {
            if (p.enabled && p.stock != 0) {
                on++;
                total += p.weight;
            }
        }
        Ui.text(ms, "Starea rotii se aplica imediat tuturor jucatorilor dupa SALVEAZA.", x, y, Sk.MUTED);
        y += 16;
        chip(ms, cfgEnabled ? "ROATA PORNITA" : "ROATA OPRITA", x, y, w, 18, mx, my, true, cfgEnabled ? Sk.GOOD : Sk.BAD, () -> cfgEnabled = !cfgEnabled);
        y += 28;
        label(ms, "Durata animatiei de rotire (secunde)", x, y);
        show(cAnim);
        drawField(ms, cAnim, x, y + 10, w, 16, mx, my);
        y += 38;
        Sk.slant(ms, x, y, pw - 32, 54, 5f, Sk.ROW);
        Ui.text(ms, list.size() + "/" + WheelState.adminMax + " segmente  ·  " + on + " active  ·  pondere totala " + total, x + 10, y + 9, Sk.WHITE);
        Ui.text(ms, "Segmentele fara stoc sau dezactivate nu mai pica, dar raman in lista.", x + 10, y + 23, Sk.MUTED);
        Ui.text(ms, "Roata 3D din lume se actualizeaza singura dupa cateva secunde.", x + 10, y + 35, Sk.MUTED);
        y += 70;
        button(ms, "SALVEAZA", x, y, w, 17, mx, my, true, Sk.GOOD, this::sendCfg);
    }

    // ------------------------------------------------------------------ ACCES & COST

    private void drawAccess(GuiGraphics ms, int mx, int my) {
        if (!cfgLoaded) loadCfg();
        int x = px + 16;
        int y = py + HEAD + 14;
        int w = (pw - 44) / 2;
        Ui.text(ms, "Cine poate invarti, cat costa si cat de des.", x, y, Sk.MUTED);
        y += 18;
        label(ms, "Cooldown intre rotiri (ore)", x, y);
        label(ms, "Cost rotire ($, 0 = gratuit)", x + w + 12, y);
        show(cCooldown);
        show(cCost);
        drawField(ms, cCooldown, x, y + 10, w, 16, mx, my);
        drawField(ms, cCost, x + w + 12, y + 10, w, 16, mx, my);
        y += 38;
        label(ms, "Rotiri gratuite pe zi", x, y);
        label(ms, "Maxim rotiri pe zi", x + w + 12, y);
        show(cFree);
        show(cMax);
        drawField(ms, cFree, x, y + 10, w, 16, mx, my);
        drawField(ms, cMax, x + w + 12, y + 10, w, 16, mx, my);
        y += 42;
        button(ms, "SALVEAZA", x, y, w, 17, mx, my, true, Sk.GOOD, this::sendCfg);
        y += 30;
        Ui.text(ms, "Primele rotiri ale zilei sunt gratuite (cate ai pus mai sus);", x, y, Sk.FAINT);
        Ui.text(ms, "dupa ele se plateste costul, pana la maximul zilnic.", x, y + 10, Sk.FAINT);
    }

    // ------------------------------------------------------------------ PREMII

    private void drawPrizes(GuiGraphics ms, int mx, int my) {
        List<WheelState.AdminPrize> list = WheelState.admin;
        int lx = px + 8;
        int ly = py + HEAD + 8;
        int on = 0;
        for (WheelState.AdminPrize p : list) if (p.enabled && p.stock != 0) on++;
        Ui.text(ms, list.size() + "/" + WheelState.adminMax + " segmente · " + on + " active", lx, ly, Sk.MUTED);
        ly += 13;
        int slots = Math.max(WheelState.adminMax, list.size());
        for (int i = 0; i < slots; i++) {
            int x = lx + (i % 2) * (CELL_W + 4);
            int y = ly + (i / 2) * (CELL_H + 2);
            if (i < list.size()) {
                WheelState.AdminPrize p = list.get(i);
                boolean sel = p.id == selected;
                boolean hover = Ui.in(mx, my, x, y, CELL_W, CELL_H);
                boolean dead = !p.enabled || p.stock == 0;
                Sk.slant(ms, x, y, CELL_W, CELL_H, 4f, sel ? 0xFF8A5A12 : (hover ? Sk.ROW_HOT : Sk.ROW));
                Ui.rect(ms, x + 3, y + 2, 3, CELL_H - 4, dead ? 0xFF3A4150 : parse(p.color, Sk.ACC));
                Ui.text(ms, String.format(Locale.ROOT, "#%02d", i + 1), x + 10, y + 5, sel ? Sk.WARN : Sk.MUTED);
                Ui.text(ms, Ui.clip(p.name, CELL_W - 66), x + 30, y + 5, dead ? Sk.FAINT : Sk.WHITE);
                Ui.textRight(ms, dead ? "oprit" : String.format(Locale.US, "%.1f%%", p.pct), x + CELL_W - 5, y + 5, Sk.MUTED);
                final WheelState.AdminPrize fp = p;
                hit(x, y, CELL_W, CELL_H, () -> select(fp));
            } else {
                boolean hover = Ui.in(mx, my, x, y, CELL_W, CELL_H);
                Sk.slant(ms, x, y, CELL_W, CELL_H, 4f, hover ? Sk.ROW_HOT : 0x60101A28);
                Ui.text(ms, String.format(Locale.ROOT, "#%02d", i + 1) + "  + liber", x + 10, y + 5, Sk.FAINT);
                hit(x, y, CELL_W, CELL_H, this::clearForm);
            }
        }
        int by = py + ph - 24;
        button(ms, "REINCARCA", lx, by, 98, 15, mx, my, true, 0xFF1B2839, () -> WheelClient.sendAction("admin_list", new JsonObject()));
        button(ms, "INCHIDE", lx + 102, by, 98, 15, mx, my, true, Sk.BAD, this::onClose);

        int rx = px + LIST_W + 20;
        int rw = pw - LIST_W - 28;
        int y = py + HEAD + 8;
        int idx = indexOf(selected);
        Ui.text(ms, selected >= 0 ? "SEGMENT #" + (idx + 1) + " / " + WheelState.adminMax : "SEGMENT NOU", rx, y, Sk.WARN);
        y += 12;
        int cx = rx;
        for (String[] t : TYPES) {
            final String ft = t[0];
            chip(ms, t[1], cx, y, 44, 13, mx, my, newType.equals(t[0]), Sk.WARN, () -> {
                if (selected < 0) newType = ft;
                else toast("Tipul nu se schimba la un segment existent (sterge-l si adauga altul).", true);
            });
            cx += 47;
        }
        y += 17;
        // previzualizare
        WheelState.AdminPrize cur = find(selected);
        int tint = parse(color.getValue(), 0xFF13C7C0);
        Sk.slant(ms, rx, y, rw, 24, 5f, Gfx.mixArgb(tint, 0xFF0A1420, 0.72f));
        ItemStack pv = cur != null ? prizeIcon(cur) : ("item".equals(newType) ? icon(material.getValue().trim()) : ItemStack.EMPTY);
        if (!pv.isEmpty()) ms.renderItem(pv, rx + 6, y + 4);
        String pvName = name.getValue().trim().isEmpty() ? "Premiu" : name.getValue().trim();
        Ui.text(ms, Ui.clip(pvName, rw - 60), rx + 30, y + 4, Sk.WHITE);
        String pct = cur == null ? "-" : String.format(Locale.US, "%.2f%%", cur.pct);
        int sv = stockVal();
        Ui.text(ms, "Sansa: " + pct + "  ·  Pondere: " + intOr(weight.getValue(), 0) + "  ·  Stoc: " + (sv < 0 ? "Infinit" : String.valueOf(sv)), rx + 30, y + 14, Sk.MUTED);
        y += 28;

        boolean isItem = "item".equals(newType);
        boolean isCmd = "command".equals(newType);
        int half = (rw - 6) / 2;
        label(ms, "Eticheta (nume pe roata)", rx, y);
        label(ms, "Iconita (item, optional)", rx + half + 6, y);
        show(name);
        show(icon);
        drawField(ms, name, rx, y + 9, half, 15, mx, my);
        drawField(ms, icon, rx + half + 6, y + 9, half, 15, mx, my);
        y += 26;
        if (isCmd) {
            label(ms, "Comanda de consola (fara /, %player%, %amount%)", rx, y);
            show(command);
            drawField(ms, command, rx, y + 9, rw, 15, mx, my);
        } else {
            label(ms, isItem ? "Material (gol = itemul din mana)" : "Material (doar la tip Item)", rx, y);
            if (isItem) {
                show(material);
                drawField(ms, material, rx, y + 9, rw - 112, 15, mx, my);
                button(ms, "ALEGE DIN INVENTAR", rx + rw - 108, y + 9, 108, 15, mx, my, true, Sk.ACC, () -> picking = true);
            } else {
                Ui.rect(ms, rx, y + 9, rw, 15, 0xFF0B1422);
                Ui.text(ms, hintFor(newType), rx + 5, y + 13, Sk.FAINT);
            }
        }
        y += 26;
        label(ms, isCmd ? "Valoare (%amount%)" : (isItem ? "Cantitate" : "Suma"), rx, y);
        show(amount);
        drawField(ms, amount, rx, y + 9, 92, 15, mx, my);
        double[] d = isItem || "xp".equals(newType) || "bpxp".equals(newType) || "bplevel".equals(newType)
            ? new double[] {1, 5, 16, 64} : new double[] {100, 500, 1000, 5000};
        for (int i = 0; i < 4; i++) {
            final double dv = d[i];
            quick(ms, "+" + (long) dv, rx + 98 + i * 58, y + 9, 54, mx, my, () -> addTo(amount, dv));
        }
        y += 26;
        label(ms, "Pondere", rx, y);
        show(weight);
        drawField(ms, weight, rx, y + 9, 70, 15, mx, my);
        String[][] wp = {{"Comun (100)", "100"}, {"Rar (25)", "25"}, {"Epic (5)", "5"}, {"Leg. (1)", "1"}};
        for (int i = 0; i < 4; i++) {
            final String v = wp[i][1];
            quick(ms, wp[i][0], rx + 76 + i * 64, y + 9, 60, mx, my, () -> weight.setValue(v));
        }
        y += 26;
        label(ms, "Stoc", rx, y);
        show(stock);
        drawField(ms, stock, rx, y + 9, 70, 15, mx, my);
        quick(ms, "Infinit", rx + 76, y + 9, 50, mx, my, () -> stock.setValue(""));
        quick(ms, "1 buc", rx + 128, y + 9, 46, mx, my, () -> stock.setValue("1"));
        quick(ms, "2 buc", rx + 176, y + 9, 46, mx, my, () -> stock.setValue("2"));
        quick(ms, "5 buc", rx + 224, y + 9, 46, mx, my, () -> stock.setValue("5"));
        quick(ms, "+1", rx + 272, y + 9, 40, mx, my, () -> {
            int c = stockVal();
            stock.setValue(String.valueOf(c < 0 ? 1 : c + 1));
        });
        y += 26;
        label(ms, "Culoare HEX", rx, y);
        show(color);
        drawField(ms, color, rx, y + 9, 80, 15, mx, my);
        Ui.rect(ms, rx + 84, y + 9, 15, 15, parse(color.getValue(), 0xFF13C7C0));
        for (int i = 0; i < SWATCH.length; i++) {
            final int sw = SWATCH[i];
            int sx = rx + 106 + i * 24;
            Ui.rect(ms, sx, y + 9, 20, 15, sw);
            if (Ui.in(mx, my, sx, y + 9, 20, 15)) Ui.rect(ms, sx, y + 22, 20, 2, 0xFFFFFFFF);
            hit(sx, y + 9, 20, 15, () -> color.setValue(String.format("#%06X", sw & 0xFFFFFF)));
        }
        y += 26;
        label(ms, "Descriere (optional)", rx, y);
        show(descr);
        drawField(ms, descr, rx, y + 9, rw - 168, 15, mx, my);
        chip(ms, announce ? "Anunt: DA" : "Anunt: NU", rx + rw - 164, y + 9, 80, 15, mx, my, announce, Sk.WARN, () -> announce = !announce);
        if (selected >= 0) {
            chip(ms, enabled ? "ACTIV" : "OPRIT", rx + rw - 80, y + 9, 80, 15, mx, my, enabled, Sk.GOOD, () -> enabled = !enabled);
        }
        y += 28;
        int bw = (rw - 6) / 3;
        button(ms, "ADAUGA", rx, y, bw, 15, mx, my, selected < 0, Sk.GOOD, this::sendAdd);
        button(ms, "SALVEAZA", rx + bw + 3, y, bw, 15, mx, my, selected >= 0, Sk.GOOD, this::sendSave);
        button(ms, "NOU", rx + 2 * (bw + 3), y, bw, 15, mx, my, true, 0xFF1B2839, this::clearForm);
        y += 19;
        button(ms, "STERGE", rx, y, bw, 15, mx, my, selected >= 0, Sk.BAD, () -> {
            JsonObject o = new JsonObject();
            o.addProperty("id", selected);
            WheelClient.sendAction("admin_delete", o);
        });
        button(ms, "SUS", rx + bw + 3, y, bw, 15, mx, my, selected >= 0, 0xFF1B2839, () -> move(-1));
        button(ms, "JOS", rx + 2 * (bw + 3), y, bw, 15, mx, my, selected >= 0, 0xFF1B2839, () -> move(1));
        y += 20;
        Ui.text(ms, "Modifica valorile si apasa SALVEAZA. Pondere mare = pica des; % se calculeaza din segmentele active.", rx, y, Sk.FAINT);
    }

    private static String hintFor(String type) {
        switch (type) {
            case "bpxp":
                return "XP de battlepass (nu XP de Minecraft)";
            case "bplevel":
                return "Niveluri intregi de battlepass";
            case "xp":
                return "Experienta vanilla, data direct jucatorului";
            case "bank":
                return "Intra in contul bancar";
            default:
                return "Cash: intra in buzunar";
        }
    }

    // ------------------------------------------------------------------ alegere item din inventar

    private void drawPicker(GuiGraphics ms, int mx, int my) {
        int x = px + 16;
        int y = py + HEAD + 12;
        Ui.text(ms, "ALEGE UN ITEM DIN INVENTAR", x, y, Sk.WARN);
        Ui.text(ms, "Se pot alege doar iteme vanilla (minecraft:). Click pe item ca sa-l folosesti.", x, y + 11, Sk.MUTED);
        y += 28;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            int cell = 26;
            for (int i = 0; i < 36; i++) {
                int slot = i < 27 ? i + 9 : i - 27; // inventarul de sus, apoi hotbar-ul
                int sx = x + (i % 9) * (cell + 2);
                int sy = y + (i / 9) * (cell + 2) + (i >= 27 ? 6 : 0);
                ItemStack st = mc.player.getInventory().getItem(slot);
                boolean hover = Ui.in(mx, my, sx, sy, cell, cell);
                Sk.slant(ms, sx, sy, cell, cell, 4f, hover ? Sk.ROW_HOT : Sk.ROW);
                if (st.isEmpty()) continue;
                ms.renderItem(st, sx + 5, sy + 5);
                if (st.getCount() > 1) ms.renderItemDecorations(mc.font, st, sx + 5, sy + 5);
                final ItemStack fs = st;
                hit(sx, sy, cell, cell, () -> pick(fs));
            }
        }
        button(ms, "ANULEAZA", x, py + ph - 26, 110, 15, mx, my, true, 0xFF1B2839, () -> picking = false);
    }

    private void pick(ItemStack st) {
        ResourceLocation key = ForgeRegistries.ITEMS.getKey(st.getItem());
        if (key == null || !"minecraft".equals(key.getNamespace())) {
            toast("Doar iteme vanilla pot fi premiu.", true);
            return;
        }
        material.setValue(key.getPath().toUpperCase(Locale.ROOT));
        if (amount.getValue().trim().isEmpty()) amount.setValue(String.valueOf(Math.max(1, st.getCount())));
        picking = false;
    }

    // ------------------------------------------------------------------ SABLOANE

    private void drawTemplates(GuiGraphics ms, int mx, int my) {
        int x = px + 16;
        int y = py + HEAD + 14;
        int w = pw - 32;
        Ui.text(ms, "Seturi gata facute. Aplicarea INLOCUIESTE toate segmentele curente.", x, y, Sk.MUTED);
        y += 18;
        long now = System.currentTimeMillis();
        for (String[] t : TEMPLATES) {
            Sk.slant(ms, x, y, w, 40, 6f, Sk.ROW);
            Ui.text(ms, t[1], x + 12, y + 9, Sk.WHITE);
            Ui.text(ms, t[2], x + 12, y + 23, Sk.MUTED);
            final String id = t[0];
            boolean armed = id.equals(armedTpl) && now - armedAt < 4000L;
            button(ms, armed ? "SIGUR? CLICK DIN NOU" : "APLICA", x + w - 150, y + 12, 138, 16, mx, my, true, armed ? Sk.WARN : Sk.ACC, () -> {
                long n = System.currentTimeMillis();
                if (id.equals(armedTpl) && n - armedAt < 4000L) {
                    JsonObject o = new JsonObject();
                    o.addProperty("id", id);
                    WheelClient.sendAction("admin_template", o);
                    armedTpl = "";
                    selected = -1;
                    tab = 1;
                } else {
                    armedTpl = id;
                    armedAt = n;
                }
            });
            y += 48;
        }
        Ui.text(ms, "Dupa aplicare poti edita fiecare segment din fila PREMII (nume, pondere, stoc, culoare).", x, y + 4, Sk.FAINT);
    }

    // ------------------------------------------------------------------ ISTORIC

    private void drawStats(GuiGraphics ms, int mx, int my) {
        int x = px + 16;
        int y = py + HEAD + 12;
        if (!WheelState.statsLoaded) {
            Ui.text(ms, "Se incarca...", x, y, Sk.MUTED);
            return;
        }
        Ui.text(ms, "Total rotiri: " + WheelState.statSpins + "   ·   jucatori: " + WheelState.statPlayers, x, y, Sk.WHITE);
        y += 16;
        int half = (pw - 44) / 2;
        Ui.text(ms, "CELE MAI CASTIGATE", x, y, Sk.ACC);
        Ui.text(ms, "ULTIMELE CASTIGURI", x + half + 12, y, Sk.ACC);
        y += 12;
        for (int i = 0; i < WheelState.statTop.size() && i < 8; i++) {
            WheelState.Stat s = WheelState.statTop.get(i);
            int yy = y + i * 13;
            Sk.slant(ms, x, yy, half, 12, 3f, Sk.ROW);
            Ui.text(ms, Ui.clip(s.name, half - 38), x + 6, yy + 2, Sk.WHITE);
            Ui.textRight(ms, String.valueOf(s.n), x + half - 6, yy + 2, Sk.WARN);
        }
        for (int i = 0; i < WheelState.statLast.size() && i < 8; i++) {
            WheelState.Stat s = WheelState.statLast.get(i);
            int yy = y + i * 13;
            int sx = x + half + 12;
            Sk.slant(ms, sx, yy, half, 12, 3f, Sk.ROW);
            Ui.text(ms, Ui.clip(s.who, 54), sx + 6, yy + 2, Sk.WHITE);
            Ui.textRight(ms, Ui.clip(s.name, half - 70), sx + half - 6, yy + 2, Sk.MUTED);
        }
        int by = py + ph - 26;
        button(ms, "REIMPROSPATEAZA", x, by, 110, 15, mx, my, true, 0xFF1B2839,
            () -> WheelClient.sendAction("admin_stats", new JsonObject()));
    }

    @Override
    public boolean mouseScrolled(double x, double y, double delta) {
        return true;
    }
}
