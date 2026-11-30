package ro.solarstudios.flowcity.menu;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.util.text.StringTextComponent;
import org.lwjgl.glfw.GLFW;
import ro.solarstudios.flowcity.client.ui.Gfx;
import ro.solarstudios.flowcity.client.ui.Ui;
import ro.solarstudios.flowcity.compat.GuiGraphics;
import ro.solarstudios.flowcity.update.UpdateChecker;
import ro.solarstudios.flowcity.update.UpdateScreen;

/**
 * FLOWCITY MODPACK: versiune (din metadatele modului), componente (din ModList), verificare instalare, cautare update
 * (UpdateChecker existent), changelog si lista componentelor. REPAIR si ROLLBACK nu exista in aceasta versiune:
 * butoanele apar dezactivate cu motivul, nu sunt simulate.
 */
public final class ModpackScreen extends Screen {
    public static final String MANIFEST_FILE = "flowcity-modpack.json";
    private static final ExecutorService POOL = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "FlowCity-ModpackVerify");
        t.setDaemon(true);
        return t;
    });

    private static final int SECTION = 0;
    private static final int TEXT = 1;
    private static final int ITEM = 2;
    private static final int GAP = 3;

    private static final class Row {
        final int type;
        final String left;
        final String right;
        final int color;
        final int section;

        Row(int type, String left, String right, int color, int section) {
            this.type = type;
            this.left = left;
            this.right = right;
            this.color = color;
            this.section = section;
        }

        int height() {
            return type == SECTION ? 22 : (type == ITEM ? 12 : (type == TEXT ? 11 : 8));
        }
    }

    private static final class Btn {
        final String label;
        final String reason; // nenul = dezactivat
        final Runnable action;
        final boolean primary;
        int x;
        int y;
        int w;
        int h;

        Btn(String label, String reason, boolean primary, Runnable action) {
            this.label = label;
            this.reason = reason;
            this.primary = primary;
            this.action = action;
        }
    }

    private final Screen parent;
    private final SceneBackground scene = new SceneBackground();
    private final long born = System.currentTimeMillis();
    private final List<Row> rows = new ArrayList<>();
    private final List<Btn> btns = new ArrayList<>();
    private final boolean[] open = {true, true, false};
    private final List<GameInfo.Comp> comps = GameInfo.components();

    private volatile boolean verifying;
    private volatile boolean verified;
    private volatile boolean verifyOk;
    private volatile String verifySummary = "";
    private volatile List<String[]> verifyLines = new ArrayList<>();
    private volatile int verifyVer;
    private volatile String manifestNote = "";

    private String sig = "";
    private int scroll;
    private int scrollMax;
    private int totalH;
    private String hint = "";

    private int wx;
    private int wy;
    private int ww;
    private int wh;
    private int ltop;
    private int lbottom;

    public ModpackScreen(Screen parent) {
        super(new StringTextComponent("FlowCity Modpack"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        UpdateChecker.checkAsync(false);
        manifestNote = manifestSummary();
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ------------------------------------------------------------------ date

    private static File gameDir() {
        return Minecraft.getInstance().gameDirectory;
    }

    private static ModpackManifest loadManifest(File gd) {
        File f = new File(gd, MANIFEST_FILE);
        if (!f.isFile()) return null;
        try {
            return ModpackManifest.parse(new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8));
        } catch (java.io.IOException | RuntimeException e) {
            return null;
        }
    }

    private String manifestSummary() {
        File f = new File(gameDir(), MANIFEST_FILE);
        if (!f.isFile()) return "absent";
        ModpackManifest m = loadManifest(gameDir());
        return m == null ? "invalid" : (m.entries.size() + " componente declarate");
    }

    private void verify() {
        if (verifying) return;
        verifying = true;
        verified = false;
        verifyVer++;
        final File gd = gameDir();
        POOL.execute(() -> {
            List<String[]> lines = new ArrayList<>();
            boolean ok;
            String summary;
            try {
                ModpackManifest m = loadManifest(gd);
                if (m != null) {
                    ModpackManifest.Result r = m.verify(gd);
                    for (ModpackManifest.Check c : r.checks) {
                        String name = c.entry.name.isEmpty() ? c.entry.id : c.entry.name;
                        switch (c.status) {
                            case MISSING:
                                lines.add(new String[] {name, "LIPSEȘTE", "bad"});
                                break;
                            case MISMATCH:
                                lines.add(new String[] {name, "MODIFICAT", "bad"});
                                break;
                            case UNSAFE_PATH:
                                lines.add(new String[] {name, "CALE NESIGURĂ", "bad"});
                                break;
                            case UNVERIFIED:
                                lines.add(new String[] {name, "FĂRĂ HASH", "warn"});
                                break;
                            default:
                                break;
                        }
                    }
                    ok = r.ok();
                    summary = r.count(ModpackManifest.Status.OK) + " OK, " + r.count(ModpackManifest.Status.MISSING) + " lipsă, "
                        + r.count(ModpackManifest.Status.MISMATCH) + " modificate, " + r.count(ModpackManifest.Status.UNVERIFIED)
                        + " fără hash (manifest " + m.entries.size() + " componente)";
                } else {
                    List<String> miss = GameInfo.missingDependencies();
                    for (String id : miss) lines.add(new String[] {id, "DEPENDENȚĂ LIPSĂ", "bad"});
                    ok = miss.isEmpty();
                    summary = "Fără " + MANIFEST_FILE + ": doar dependențele declarate (" + GameInfo.componentCount()
                        + " componente încărcate). Nu se verifică fișiere / hash.";
                }
            } catch (RuntimeException e) {
                ok = false;
                summary = "Verificarea a eșuat: " + e.getClass().getSimpleName();
            }
            verifyLines = lines;
            verifyOk = ok;
            verifySummary = summary;
            verified = true;
            verifying = false;
            verifyVer++;
        });
    }

    // ------------------------------------------------------------------ randuri

    private void rebuild() {
        rows.clear();
        int textW = ww - 56;
        // VERIFICATION
        rows.add(new Row(SECTION, "VERIFICATION", open[0] ? "−" : "+", MenuUi.CYAN, 0));
        if (open[0]) {
            if (verifying) {
                rows.add(new Row(TEXT, "Se verifică...", "", MenuUi.MUTED, -1));
            } else if (!verified) {
                rows.add(new Row(TEXT, "Apasă VERIFY INSTALLATION pentru a verifica instalarea.", "", MenuUi.FAINT, -1));
            } else {
                rows.add(new Row(TEXT, verifyOk ? "INSTALARE CORECTĂ" : "PROBLEME GĂSITE", "", verifyOk ? MenuUi.GOOD : MenuUi.BAD, -1));
                for (String l : MenuUi.wrap(verifySummary, 6.6f, textW)) rows.add(new Row(TEXT, l, "", MenuUi.MUTED, -1));
                for (String[] l : verifyLines) {
                    rows.add(new Row(ITEM, l[0], l[1], "bad".equals(l[2]) ? MenuUi.BAD : MenuUi.WARN, -1));
                }
            }
        }
        rows.add(new Row(GAP, "", "", 0, -1));
        // CHANGELOG
        List<String> notes = UpdateChecker.notes;
        String ct = UpdateChecker.checkedOk && UpdateChecker.latestBuild > 0 ? "CHANGELOG  ·  BUILD " + UpdateChecker.latestBuild : "CHANGELOG";
        rows.add(new Row(SECTION, ct, open[1] ? "−" : "+", MenuUi.ORANGE, 1));
        if (open[1]) {
            boolean any = false;
            if (UpdateChecker.checkedOk && notes != null) {
                for (String n : notes) {
                    if (n == null || n.trim().isEmpty()) continue;
                    any = true;
                    boolean first = true;
                    for (String l : MenuUi.wrap(n.trim(), 6.8f, textW - 10)) {
                        rows.add(new Row(TEXT, (first ? "·  " : "    ") + l, "", MenuUi.MUTED, -1));
                        first = false;
                    }
                }
            }
            if (!any) {
                rows.add(new Row(TEXT, UpdateChecker.checkedOk ? "Nu există changelog pentru ultima versiune."
                    : "Indisponibil: rulează CHECK FOR UPDATES (necesită conexiune).", "", MenuUi.FAINT, -1));
            }
        }
        rows.add(new Row(GAP, "", "", 0, -1));
        // COMPONENTS
        rows.add(new Row(SECTION, "INCLUDED COMPONENTS  ·  " + comps.size(), open[2] ? "−" : "+", MenuUi.CYAN, 2));
        if (open[2]) {
            for (GameInfo.Comp c : comps) rows.add(new Row(ITEM, c.name, c.version, MenuUi.MUTED, -1));
        }
        totalH = 0;
        for (Row r : rows) totalH += r.height();
    }

    private String updateState() {
        if (UpdateChecker.checking) return "se verifică...";
        if (!UpdateChecker.checkedOk) return "necunoscut";
        return UpdateChecker.updateAvailable() ? "build " + UpdateChecker.latestBuild + " disponibil" : "la zi";
    }

    private int updateColor() {
        if (UpdateChecker.checking || !UpdateChecker.checkedOk) return MenuUi.MUTED;
        return UpdateChecker.updateAvailable() ? MenuUi.ORANGE : MenuUi.GOOD;
    }

    // ------------------------------------------------------------------ desen

    @Override
    public void render(com.mojang.blaze3d.matrix.MatrixStack poseIn, int mx, int my, float pt) {
        GuiGraphics g = new GuiGraphics(poseIn);
        ww = Math.min(width - 24, 780);
        wh = Math.min(height - 24, 440);
        wx = (width - ww) / 2;
        wy = (height - wh) / 2;

        scene.render(g, width, height);
        Gfx.rrect(g, 0, 0, width, height, 0f, 0xB0030810);
        Gfx.alpha = Math.min(1f, (System.currentTimeMillis() - born) / 250f);
        MenuUi.glass(g, wx, wy, ww, wh, MenuUi.ORANGE);

        Gfx.text(g, "FLOWCITY MODPACK", wx + 16, wy + 26, 10f, MenuUi.TEXT, 0, true, 1.6f);
        boolean xo = MenuUi.inside(mx, my, wx + ww - 32, wy + 10, 20, 20);
        Gfx.line(g, wx + ww - 27, wy + 15, wx + ww - 17, wy + 25, 1.5f, xo ? MenuUi.TEXT : MenuUi.MUTED);
        Gfx.line(g, wx + ww - 17, wy + 15, wx + ww - 27, wy + 25, 1.5f, xo ? MenuUi.TEXT : MenuUi.MUTED);

        // grila de informatii (versiuni reale)
        String[][] cells = {
            {"PACK VERSION", GameInfo.packVersion(), null},
            {"MINECRAFT", GameInfo.mcVersion(), null},
            {"LOADER", GameInfo.loader(), null},
            {"COMPONENTS", String.valueOf(GameInfo.componentCount()), null},
            {"MANIFEST", manifestNote, "m"},
            {"UPDATES", updateState(), "u"},
        };
        int cols = ww >= 520 ? 3 : 2;
        int cellW = (ww - 32) / cols;
        int rowsN = (cells.length + cols - 1) / cols;
        float gy = wy + 40;
        for (int i = 0; i < cells.length; i++) {
            float x = wx + 16 + (i % cols) * cellW;
            float y = gy + (i / cols) * 28;
            Gfx.text(g, cells[i][0], x, y + 8, 5.4f, MenuUi.FAINT, 0, true, 1.2f);
            int col = "u".equals(cells[i][2]) ? updateColor() : ("m".equals(cells[i][2]) && cells[i][1].equals("invalid") ? MenuUi.WARN : MenuUi.TEXT);
            Gfx.text(g, MenuUi.clip(cells[i][1], 8f, true, cellW - 12), x, y + 21, 8f, col, 0, true, 0.2f);
        }

        // butoane
        btns.clear();
        btns.add(new Btn("VERIFY INSTALLATION", verifying ? "Verificare în curs." : null, false, this::verify));
        btns.add(new Btn("CHECK FOR UPDATES", UpdateChecker.checking ? "Verificare în curs." : null, false, () -> UpdateChecker.checkAsync(true)));
        btns.add(new Btn("UPDATE CENTER", null, UpdateChecker.updateAvailable(), () -> minecraft.setScreen(new UpdateScreen(this))));
        btns.add(new Btn("REPAIR", "Indisponibil: necesită manifest de modpack și updater, neincluse în această versiune.", false, null));
        btns.add(new Btn("ROLLBACK", "Indisponibil: nu există istoric de versiuni salvate local în această versiune.", false, null));
        int bcols = ww >= 640 ? 5 : (ww >= 440 ? 3 : 2);
        int bw = (ww - 32 - 8 * (bcols - 1)) / bcols;
        float by = gy + rowsN * 28 + 6;
        hint = "";
        for (int i = 0; i < btns.size(); i++) {
            Btn b = btns.get(i);
            b.x = wx + 16 + (i % bcols) * (bw + 8);
            b.y = (int) (by + (i / bcols) * 28);
            b.w = bw;
            b.h = 24;
            boolean over = MenuUi.inside(mx, my, b.x, b.y, b.w, b.h);
            boolean en = b.reason == null && b.action != null;
            MenuUi.button(g, b.label, b.x, b.y, b.w, b.h, en, over && en, b.primary, b.primary ? MenuUi.ORANGE : MenuUi.CYAN);
            if (over && b.reason != null) hint = b.reason;
        }
        int brows = (btns.size() + bcols - 1) / bcols;
        ltop = (int) (by + brows * 28 + 4);
        lbottom = wy + wh - 28;
        Gfx.rrect(g, wx + 16, ltop - 2, ww - 32, 1f, 0f, 0x20FFFFFF);

        String s = ww + "|" + open[0] + open[1] + open[2] + "|" + verifyVer + "|" + UpdateChecker.checkedOk + UpdateChecker.latestBuild
            + (UpdateChecker.notes == null ? 0 : UpdateChecker.notes.size());
        if (!s.equals(sig)) {
            sig = s;
            rebuild();
        }
        scrollMax = Math.max(0, totalH - (lbottom - ltop));
        scroll = Math.max(0, Math.min(scroll, scrollMax));
        Ui.scissor(wx + 16, ltop, ww - 32, lbottom - ltop);
        int yy = ltop + 4 - scroll;
        for (Row r : rows) {
            int h = r.height();
            if (yy + h > ltop && yy < lbottom) {
                if (r.type == SECTION) {
                    Gfx.text(g, r.left, wx + 20, yy + 14, 7.4f, r.color, 0, true, 1.2f);
                    Gfx.text(g, r.right, wx + ww - 24, yy + 14, 8f, MenuUi.MUTED, 2, true, 0f);
                    Gfx.rrect(g, wx + 20, yy + 18, ww - 44, 1f, 0f, 0x14FFFFFF);
                } else if (r.type == TEXT) {
                    Gfx.text(g, r.left, wx + 24, yy + 8, 6.8f, r.color, 0);
                } else if (r.type == ITEM) {
                    float rw = Gfx.width(r.right, 6f, true) + 8;
                    Gfx.text(g, MenuUi.clip(r.left, 6.8f, false, ww - 80 - rw), wx + 24, yy + 9, 6.8f, MenuUi.TEXT, 0);
                    Gfx.text(g, r.right, wx + ww - 24, yy + 9, 6f, r.color, 2, true, 0.6f);
                }
            }
            yy += h;
        }
        Ui.endScissor();
        if (scrollMax > 0) {
            int trackH = lbottom - ltop;
            int thumb = Math.max(16, trackH * trackH / (totalH + 1));
            int ty = ltop + (trackH - thumb) * scroll / scrollMax;
            Gfx.rrect(g, wx + ww - 10, ltop, 3f, trackH, 1f, 0x20FFFFFF);
            Gfx.rrect(g, wx + ww - 10, ty, 3f, thumb, 1f, MenuUi.CYAN);
        }

        // linie de stare jos: motivul butonului dezactivat sau starea curenta
        String foot = !hint.isEmpty() ? hint : (verifying ? "Se verifică instalarea..." : (UpdateChecker.checking ? "Se caută update-uri..." : ""));
        Gfx.text(g, MenuUi.clip(foot, 6.2f, false, ww - 32), wx + 16, wy + wh - 11, 6.2f, !hint.isEmpty() ? MenuUi.WARN : MenuUi.MUTED, 0);
        Gfx.alpha = 1f;
    }

    // ------------------------------------------------------------------ input

    @Override
    public boolean mouseClicked(double dmx, double dmy, int button) {
        if (button != 0) return super.mouseClicked(dmx, dmy, button);
        if (MenuUi.inside(dmx, dmy, wx + ww - 32, wy + 10, 20, 20)) {
            onClose();
            return true;
        }
        for (Btn b : btns) {
            if (b.reason == null && b.action != null && MenuUi.inside(dmx, dmy, b.x, b.y, b.w, b.h)) {
                b.action.run();
                return true;
            }
        }
        if (dmy >= ltop && dmy < lbottom && dmx >= wx + 16 && dmx < wx + ww - 16) {
            int yy = ltop + 4 - scroll;
            for (Row r : rows) {
                int h = r.height();
                if (r.type == SECTION && dmy >= yy && dmy < yy + h) {
                    open[r.section] = !open[r.section];
                    return true;
                }
                yy += h;
            }
        }
        return super.mouseClicked(dmx, dmy, button);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == GLFW.GLFW_KEY_ESCAPE) {
            onClose();
            return true;
        }
        if (key == GLFW.GLFW_KEY_DOWN) scroll = Math.min(scrollMax, scroll + 20);
        else if (key == GLFW.GLFW_KEY_UP) scroll = Math.max(0, scroll - 20);
        else return super.keyPressed(key, scan, mods);
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        scroll = Math.max(0, Math.min(scrollMax, scroll - (int) (delta * 16)));
        return true;
    }
}
