package ro.solarstudios.flowcity.gps;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.widget.TextFieldWidget;
import org.lwjgl.glfw.GLFW;
import ro.solarstudios.flowcity.cars.client.Sk;
import ro.solarstudios.flowcity.client.ui.FlowScreen;
import ro.solarstudios.flowcity.client.ui.Gfx;
import ro.solarstudios.flowcity.compat.GuiGraphics;

/**
 * EDITOR HARTA (doar pentru admini): locatii, zone (poligoane reale), iconite, categorii si straturi, totul din interfata.
 * Fiecare modificare se trimite serverului (mesajul "edit"), care re-verifica permisiunea, valideaza, face backup si salveaza,
 * apoi retrimite configul tuturor jucatorilor. Harta e aceeasi (GpsMap) ca in GPS; camera si desenul sunt proprii.
 */
public final class MapEditorScreen extends FlowScreen {
    private static final float M = 12f;
    private static final int VIOLET = GpsTheme.ORANGE;
    private static final int AMBER = GpsTheme.AMBER;
    /** Paleta plata, aceeasi ca bara laterala a GPS-ului. */
    static final int P_BG = 0xF6050608;
    static final int P_EDGE = 0xFF1C2028;
    static final int P_ROW = 0xFF0F1216;
    static final int P_ROW_HI = 0xFF181C22;
    static final int P_BOX = 0xFF0B0D10;
    static final int P_BOX_EDGE = 0xFF2A2F38;
    static final int P_TXT = 0xFFDCE1E8;
    static final int P_MUTED = 0xFF9AA0A8;
    static final int P_FAINT = 0xFF5C626B;
    static final int P_RED = 0xFFE5484D;
    private static final float ROW = 22f;
    private static final int T_LOC = 0;
    /** Fila locatiilor, pentru deschiderea directa pe o locatie. */
    public static final int TAB_LOC = 0;
    private static final int T_ZONE = 1;
    private static final int T_ICON = 2;
    private static final int T_CAT = 3;
    private static final int T_LAY = 4;
    static final int T_ROAD = 5;
    private static final String[] TABS = {"LOCAȚII", "ZONE", "ICONIȚE", "CATEG.", "STRATURI", "DRUMURI"};
    private static final String[] PALETTE = {
        "#4DA3FF", "#8B7BFF", "#2FBF71", "#E5484D", "#F5A524", "#35C6E0", "#FF8FB1", "#C9D4E4", "#F0584C", "#62D98F", "#C792FF", "#FFC857"
    };
    private static final int D_NONE = 0;
    private static final int D_PAN = 1;
    private static final int D_LOC = 2;
    private static final int D_VERT = 3;
    private static final int D_ZONE = 4;
    private static final int D_NODE = 5;

    /** Ciorna unei locatii in editare (textul nume/descriere/X/Z sta in campurile de text). */
    private static final class DLoc {
        boolean isNew;
        String id = "";
        String cat = "";
        String iconRaw = "";
        String colorRaw = "";
        String dim = "minecraft:overworld";
        double x;
        double z;
        int size = 100;
        boolean enabled = true;
        boolean hidden;
    }

    private static final class DZone {
        boolean isNew;
        boolean closed;
        String id = "";
        String type = "LEGAL";
        String colorRaw = "";
        String outlineRaw = "";
        String dim = "minecraft:overworld";
        int alpha = 22;
        boolean enabled = true;
        final List<double[]> pts = new ArrayList<>();
        float[] px = new float[0];
        float[] pz = new float[0];
        float[] tris = new float[0];
        boolean dirty = true;
    }

    private static final class DCat {
        boolean isNew;
        String id = "";
        String icon = "pin";
        String color = "#4DA3FF";
        boolean enabled = true;
    }

    private static final class IconItem {
        String id;
        String name;
        String cat;
        boolean custom;
    }

    // camera
    double camX;
    double camZ;
    private double tgtX;
    private double tgtZ;
    private boolean anim;
    float zoom;
    private long lastNs;
    private final long born = System.currentTimeMillis();

    // layout
    private float panelX;
    private float panelW;
    float areaRight;
    float areaLeft;
    float mapCx;
    float mapCy;
    float formLimit;

    // stare
    int tab = T_LOC;
    private int iconReturn = -1;
    private DLoc dLoc;
    private DZone dZone;
    private DCat dCat;
    private boolean placing;
    private boolean loading;
    private boolean dirtyLists = true;
    private boolean reloadPending;
    boolean pending;
    private long pendingUntil;
    private String note = "";
    private boolean noteOk = true;
    private long noteUntil;
    private String modalText;
    private Runnable modalYes;

    // import de waypoint-uri din fisierele jucatorului (vezi WaypointFiles)
    /** Fisierele gasite; nu e null cat timp e deschis selectorul. */
    private List<WaypointFiles.Source> impSources;
    private boolean impSearching;
    /** Ce a mai ramas de trimis din fisierul ales. */
    private List<WaypointFiles.Entry> impQueue;
    private String impLabel = "";
    private int impPart;
    private int impParts;

    private final List<GpsData.Loc> locRows = new ArrayList<>();
    private final List<GpsData.Zone> zoneRows = new ArrayList<>();
    private final List<GpsData.Cat> catRows = new ArrayList<>();
    private final List<IconItem> iconItems = new ArrayList<>();
    private int scrollLoc;
    private int scrollZone;
    private int scrollCat;
    private int scrollIcon;
    private int iconFilter;

    // mouse
    private boolean pressMap;
    private boolean moved;
    private double pressX;
    private double pressY;
    private double lastMx;
    private int dragKind = D_NONE;
    private int dragIdx = -1;
    private boolean sliderDrag;
    private float sliderX;
    private float sliderW = 1f;

    private final TextFieldWidget fSearch = field("Caută…", 40, s -> {
        dirtyLists = true;
        scrollLoc = 0;
        scrollZone = 0;
        scrollCat = 0;
    });
    private final TextFieldWidget fName = field("Nume", 40, null);
    private final TextFieldWidget fDesc = field("Descriere", 120, null);
    private final TextFieldWidget fX = field("X", 11, s -> xzTyped());
    private final TextFieldWidget fZ = field("Z", 11, s -> xzTyped());
    private final TextFieldWidget fY = field("Y", 6, null);
    private final TextFieldWidget fPerm = field("flowcity.perm", 48, null);
    private final TextFieldWidget fHex = field("#RRGGBB", 7, this::hexTyped);
    private final TextFieldWidget fGroup = field("Grup (filtru)", 24, null);
    final TextFieldWidget fStreet = field("Nume stradă", 32, null);
    private final RoadEditor road = new RoadEditor(this);

    public MapEditorScreen(double cx, double cz, float zoom) {
        super("Editor hartă", 520, 290);
        GpsPrefs.load();
        this.camX = cx;
        this.camZ = cz;
        this.zoom = Math.max(0.15f, Math.min(8f, zoom));
    }

    /** Deschide editorul direct pe o fila anume (ex. {@link #T_ZONE} din harta mare). */
    public MapEditorScreen(double cx, double cz, float zoom, int startTab) {
        this(cx, cz, zoom);
        this.tab = startTab;
    }

    /** Deschide editorul direct pe o locatie existenta (din meniul contextual al hartii). */
    public MapEditorScreen(double cx, double cz, float zoom, int startTab, String locId) {
        this(cx, cz, zoom, startTab);
        GpsData.Loc l = findLoc(locId);
        if (l != null) loadLoc(l);
    }

    /** Fila zonelor, pentru butonul de pe harta mare. */
    public static final int TAB_ZONE = T_ZONE;

    // ------------------------------------------------------------------ ciclu de viata

    @Override
    protected boolean framed() {
        return false;
    }

    @Override
    protected List<TextFieldWidget> fields() {
        List<TextFieldWidget> l = new ArrayList<>(6);
        if (modalText != null || impSources != null) return l;
        if (tab == T_LOC) {
            if (dLoc == null) {
                l.add(fSearch);
            } else {
                l.add(fName);
                l.add(fDesc);
                l.add(fX);
                l.add(fZ);
                l.add(fY);
                l.add(fPerm);
                l.add(fHex);
            }
        } else if (tab == T_ZONE) {
            if (dZone == null) {
                l.add(fSearch);
            } else {
                l.add(fName);
                l.add(fDesc);
            }
        } else if (tab == T_ICON) {
            l.add(fSearch);
        } else if (tab == T_ROAD) {
            l.add(fStreet);
        } else if (tab == T_CAT) {
            if (dCat == null) {
                l.add(fSearch);
            } else {
                l.add(fName);
                l.add(fGroup);
                l.add(fHex);
            }
        }
        return l;
    }

    @Override
    public void tick() {
        super.tick();
        if (pending && System.currentTimeMillis() > pendingUntil) pending = false;
    }

    @Override
    public void removed() {
        GpsPrefs.zoom = Math.min(6f, zoom);
        GpsPrefs.save();
        GpsMap.flush();
        super.removed();
    }

    private void back() {
        if (road.dirty && modalText == null) {
            confirm("Ai modificări nesalvate la drumuri. Ieși?", "DA, IEȘI", () -> Minecraft.getInstance().setScreen(new GpsScreen()));
            return;
        }
        Minecraft.getInstance().setScreen(new GpsScreen());
    }

    public void dataChanged() {
        dirtyLists = true;
        if (reloadPending) {
            reloadPending = false;
            if (dLoc != null && !dLoc.isNew) {
                GpsData.Loc l = findLoc(dLoc.id);
                if (l == null) dLoc = null;
                else loadLoc(l);
            }
            if (dZone != null && !dZone.isNew) {
                GpsData.Zone z = findZone(dZone.id);
                if (z == null) dZone = null;
                else loadZone(z);
            }
            if (dCat != null && !dCat.isNew) {
                GpsData.Cat c = GpsData.catById.get(dCat.id);
                if (c == null) dCat = null;
                else loadCat(c);
            }
        }
        if (dLoc != null && !dLoc.isNew && findLoc(dLoc.id) == null) dLoc = null;
        if (dZone != null && !dZone.isNew && findZone(dZone.id) == null) dZone = null;
        if (dCat != null && !dCat.isNew && !GpsData.catById.containsKey(dCat.id)) dCat = null;
    }

    /** Raspunsul serverului la o editare. */
    public void onResult(String op, boolean ok, String msg) {
        pending = false;
        say(msg, ok);
        if (op.startsWith("road.") || op.startsWith("scan.")) {
            road.onResult(op, ok, msg);
            return;
        }
        if (op.equals("loc.import")) {
            if (!ok) {
                impQueue = null;
            } else if (impQueue != null && !impQueue.isEmpty()) {
                say(msg + " (" + impPart + "/" + impParts + ")", true);
                sendImportBatch();
            } else {
                impQueue = null;
                say(msg + (impParts > 1 ? " — " + impLabel + ", " + impParts + " pachete" : " — " + impLabel), true);
            }
            dirtyLists = true;
            reloadPending = true;
            return;
        }
        if (!ok) {
            undoPendOp = null;
            return;
        }
        if (undoPendOp != null && (op.startsWith("loc.") || op.startsWith("zone."))) {
            undoOp = undoPendOp;
            undoData = undoPendData;
            undoLabel = undoPendLabel;
            undoPendOp = null;
        }
        if (op.endsWith(".add") || op.endsWith(".del")) {
            if (op.startsWith("loc.")) dLoc = null;
            else if (op.startsWith("zone.")) dZone = null;
            else if (op.startsWith("cat.")) dCat = null;
            placing = false;
        } else if (op.endsWith(".set")) {
            reloadPending = true;
        }
        dirtyLists = true;
    }

    void say(String s, boolean ok) {
        note = s;
        noteOk = ok;
        noteUntil = System.currentTimeMillis() + 3200;
    }

    void send(String op, JsonObject o) {
        long now = System.currentTimeMillis();
        if (pending && now < pendingUntil) {
            say("Se așteaptă răspunsul serverului…", false);
            return;
        }
        pending = true;
        pendingUntil = now + 5000;
        GpsClient.sendEdit(op, o);
    }

    void confirm(String text, Runnable yes) {
        confirm(text, "DA, ȘTERGE", yes);
    }

    void confirm(String text, String yesLabel, Runnable yes) {
        modalText = text;
        modalYes = yes;
        modalYesLabel = yesLabel;
    }

    private String modalYesLabel = "DA, ȘTERGE";

    // ---------------------------------------------------------------- anulare (o singura actiune)
    /** Operatia inversa pregatita inainte de trimitere; devine anulabila doar daca serverul confirma. */
    private String undoPendOp;
    private JsonObject undoPendData;
    private String undoPendLabel;
    private String undoOp;
    private JsonObject undoData;
    private String undoLabel;
    private boolean undoing;
    /** Textul de ajutor al elementului de sub mouse (desenat la final). */
    private String tipText;
    private float tipX;
    private float tipY;

    private void prepareUndo(String op, JsonObject data, String label) {
        if (undoing) return;
        undoPendOp = op;
        undoPendData = data;
        undoPendLabel = label;
    }

    private void undo() {
        if (undoOp == null || pending) return;
        String op = undoOp;
        JsonObject d = undoData;
        undoOp = null;
        undoData = null;
        undoing = true;
        undoPendOp = null;
        send(op, d);
        undoing = false;
        say("Se anulează: " + undoLabel, true);
    }

    private static JsonObject locJson(GpsData.Loc l, boolean withId) {
        JsonObject o = new JsonObject();
        if (withId) o.addProperty("id", l.id);
        o.addProperty("name", l.name);
        o.addProperty("desc", l.desc);
        o.addProperty("cat", l.cat);
        o.addProperty("x", l.x);
        o.addProperty("z", l.z);
        if (l.hasY) o.addProperty("y", l.y);
        else o.add("y", com.google.gson.JsonNull.INSTANCE);
        o.addProperty("perm", l.perm == null ? "" : l.perm);
        o.addProperty("dim", l.dim);
        o.addProperty("icon", l.iconRaw);
        o.addProperty("color", l.colorRaw);
        o.addProperty("size", l.size);
        o.addProperty("enabled", l.enabled);
        o.addProperty("hidden", l.hidden);
        return o;
    }

    private static JsonObject zoneJson(GpsData.Zone z, boolean withId) {
        JsonObject o = new JsonObject();
        if (withId) o.addProperty("id", z.id);
        o.addProperty("name", z.name);
        o.addProperty("desc", z.desc);
        o.addProperty("type", z.type);
        o.addProperty("color", z.colorRaw);
        o.addProperty("outline", z.outlineRaw);
        o.addProperty("alpha", z.alpha);
        o.addProperty("enabled", z.enabled);
        o.addProperty("dim", z.dim);
        JsonArray pts = new JsonArray();
        for (int i = 0; i < z.px.length; i++) {
            JsonArray a = new JsonArray();
            a.add(Math.round(z.px[i]));
            a.add(Math.round(z.pz[i]));
            pts.add(a);
        }
        o.add("pts", pts);
        return o;
    }

    /** Deseneaza un dreptunghi plat (fara colturi taiate); raza e ignorata, pastrata pentru apelurile vechi. */
    static void flat(GuiGraphics g, float x, float y, float w, float h, float r, int fill) {
        Gfx.rrect(g, x, y, w, h, 0, fill);
    }

    /** Cutie plata cu margine de 1px. */
    static void box(GuiGraphics g, float x, float y, float w, float h, int fill, int edge) {
        Gfx.rrect(g, x, y, w, h, 0, edge);
        Gfx.rrect(g, x + 1f, y + 1f, w - 2f, h - 2f, 0, fill);
    }

    void tip(String text, float x, float y) {
        tipText = text;
        tipX = x;
        tipY = y;
    }

    private void drawTip(GuiGraphics g) {
        if (tipText == null) return;
        float tw = Gfx.width(tipText, 7f, false) + 14f;
        float x = Math.max(4f, Math.min(width - tw - 4f, tipX));
        float y = Math.max(4f, Math.min(height - 20f, tipY));
        box(g, x, y, tw, 16f, 0xF2050608, VIOLET);
        Gfx.text(g, tipText, x + 7f, y + 11f, 7f, P_TXT, 0);
        tipText = null;
    }

    GpsData.Loc locNear(float mx, float my) {
        return locAt(mx, my);
    }

    boolean overPanelPublic(double mx, double my) {
        return overPanel(mx, my);
    }

    /** Reteaua de pe server s-a schimbat. */
    public void roadsChanged() {
        road.liveChanged();
    }

    public void scanProgress(int pct) {
        road.scanProgress(pct);
    }

    public void scanResult(JsonObject o) {
        road.scanResult(o);
    }

    String dim() {
        return GpsData.dimOf(Minecraft.getInstance());
    }

    // ------------------------------------------------------------------ date

    private GpsData.Loc findLoc(String id) {
        for (GpsData.Loc l : GpsData.locs) if (l.id.equals(id)) return l;
        return null;
    }

    private GpsData.Zone findZone(String id) {
        for (GpsData.Zone z : GpsData.zones) if (z.id.equals(id)) return z;
        return null;
    }

    private String catName(String id) {
        GpsData.Cat c = GpsData.catById.get(id);
        return c == null ? "-" : c.name;
    }

    private String catIcon(String id) {
        GpsData.Cat c = GpsData.catById.get(id);
        return c == null ? "pin" : c.icon;
    }

    private int catColor(String id) {
        GpsData.Cat c = GpsData.catById.get(id);
        return c == null ? 0xFF4DA3FF : c.color;
    }

    private void rebuildLists() {
        dirtyLists = false;
        String q = GpsData.norm(fSearch.getValue().trim());
        String[] toks = q.isEmpty() ? new String[0] : q.split("\\s+");
        String dim = dim();
        locRows.clear();
        for (GpsData.Loc l : GpsData.locs) {
            if (!l.dim.equals(dim)) continue;
            if (!matches(GpsData.norm(l.name + " " + l.catName), toks)) continue;
            locRows.add(l);
        }
        zoneRows.clear();
        for (GpsData.Zone z : GpsData.zones) {
            if (!z.dim.equals(dim)) continue;
            if (!matches(GpsData.norm(z.name + " " + GpsData.typeLabel(z.type)), toks)) continue;
            zoneRows.add(z);
        }
        catRows.clear();
        for (GpsData.Cat c : GpsData.cats) {
            if (!matches(GpsData.norm(c.name + " " + c.id), toks)) continue;
            catRows.add(c);
        }
        iconItems.clear();
        for (String[] b : GpsIcons.BUILTIN) {
            if (!matches(GpsData.norm(b[1] + " " + b[0] + " " + b[2]), toks)) continue;
            IconItem it = new IconItem();
            it.id = b[0];
            it.name = b[1];
            it.cat = b[2];
            iconItems.add(it);
        }
        for (GpsData.CIcon ci : GpsData.customIcons.values()) {
            if (!matches(GpsData.norm(ci.name + " " + ci.id + " " + ci.category), toks)) continue;
            IconItem it = new IconItem();
            it.id = ci.id;
            it.name = ci.name;
            it.cat = ci.category;
            it.custom = true;
            iconItems.add(it);
        }
    }

    private static boolean matches(String key, String[] toks) {
        for (String t : toks) if (!key.contains(t)) return false;
        return true;
    }

    private List<String> iconFilters() {
        List<String> f = new ArrayList<>();
        f.add("TOATE");
        for (String c : GpsIcons.LIB_CATEGORIES) f.add(c);
        f.add("PERSONALIZATE");
        return f;
    }

    // ------------------------------------------------------------------ ciorne

    private void setField(TextFieldWidget f, String v) {
        loading = true;
        f.setValue(v == null ? "" : v);
        loading = false;
    }

    private void clearDrafts() {
        dLoc = null;
        dZone = null;
        dCat = null;
        placing = false;
    }

    private void setTab(int i) {
        if (tab == i) return;
        if (!(tab == T_ICON && i == iconReturn)) clearDrafts();
        iconReturn = -1;
        tab = i;
        setField(fSearch, "");
        dirtyLists = true;
    }

    private void loadLoc(GpsData.Loc l) {
        DLoc d = new DLoc();
        d.id = l.id;
        d.cat = l.cat;
        d.iconRaw = l.iconRaw;
        d.colorRaw = l.colorRaw;
        d.dim = l.dim;
        d.x = l.x;
        d.z = l.z;
        d.size = l.size;
        d.enabled = l.enabled;
        d.hidden = l.hidden;
        dLoc = d;
        setField(fName, l.name);
        setField(fDesc, l.desc);
        setField(fX, String.valueOf(Math.round(l.x)));
        setField(fZ, String.valueOf(Math.round(l.z)));
        setField(fY, l.hasY ? String.valueOf(Math.round(l.y)) : "");
        setField(fPerm, l.perm == null ? "" : l.perm);
        setField(fHex, l.colorRaw);
    }

    private void newLocAt(double wx, double wz) {
        DLoc d = new DLoc();
        d.isNew = true;
        d.x = Math.round(wx);
        d.z = Math.round(wz);
        d.dim = dim();
        d.cat = GpsData.cats.isEmpty() ? "" : GpsData.cats.get(0).id;
        dLoc = d;
        placing = false;
        setField(fName, "");
        setField(fDesc, "");
        setField(fX, String.valueOf(Math.round(d.x)));
        setField(fZ, String.valueOf(Math.round(d.z)));
        setField(fY, "");
        setField(fPerm, "");
        setField(fHex, "");
    }

    /** „Adauga locatia de aici": X, Y, Z din lumea Minecraft a administratorului. */
    private void newLocHere() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        newLocAt(mc.player.getX(), mc.player.getZ());
        setField(fY, String.valueOf(Math.round(mc.player.getY())));
        focusOn(mc.player.getX(), mc.player.getZ());
        say("Coordonatele tale au fost preluate. Alege numele și categoria.", true);
    }

    /** Export: JSON complet + fisier de waypoint-uri (se poate reimporta cu IMPORTĂ din flowcity/waypoints.txt). */
    private void exportLocs() {
        try {
            java.nio.file.Path dir = net.minecraftforge.fml.loading.FMLPaths.GAMEDIR.get().resolve("flowcity");
            java.nio.file.Files.createDirectories(dir);
            JsonArray arr = new JsonArray();
            StringBuilder txt = new StringBuilder("#FlowCity GPS export\n");
            for (GpsData.Loc l : GpsData.locs) {
                JsonObject o = new JsonObject();
                o.addProperty("id", l.id);
                o.addProperty("name", l.name);
                o.addProperty("cat", l.cat);
                o.addProperty("desc", l.desc);
                o.addProperty("x", l.x);
                if (l.hasY) o.addProperty("y", l.y);
                o.addProperty("z", l.z);
                o.addProperty("dim", l.dim);
                o.addProperty("icon", l.iconRaw);
                o.addProperty("color", l.colorRaw);
                o.addProperty("size", l.size);
                o.addProperty("enabled", l.enabled);
                o.addProperty("hidden", l.hidden);
                if (l.perm != null && !l.perm.isEmpty()) o.addProperty("perm", l.perm);
                arr.add(o);
                String nm = l.name.replace(":", "^col^");
                String ini = nm.isEmpty() ? "L" : nm.substring(0, 1).toUpperCase();
                int ci = 0;
                int bd = Integer.MAX_VALUE;
                for (int i = 0; i < GpsWps.PALETTE.length; i++) {
                    int p = GpsWps.PALETTE[i];
                    int dr = ((p >> 16) & 255) - ((l.color >> 16) & 255);
                    int dg = ((p >> 8) & 255) - ((l.color >> 8) & 255);
                    int db = (p & 255) - (l.color & 255);
                    int dd = dr * dr + dg * dg + db * db;
                    if (dd < bd) {
                        bd = dd;
                        ci = i;
                    }
                }
                txt.append("waypoint:").append(nm).append(':').append(ini).append(':').append(Math.round(l.x)).append(':')
                    .append(l.hasY ? Math.round(l.y) : 64).append(':').append(Math.round(l.z)).append(':').append(ci)
                    .append(':').append(l.enabled ? "false" : "true").append(":0:gui.xaero_default:false:0:0:false\n");
            }
            java.nio.file.Files.write(dir.resolve("gps-export.json"), new com.google.gson.GsonBuilder().setPrettyPrinting().create().toJson(arr)
                .getBytes(java.nio.charset.StandardCharsets.UTF_8));
            java.nio.file.Files.write(dir.resolve("gps-export.txt"), txt.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
            say("Exportat " + GpsData.locs.size() + " locații în flowcity/gps-export.json și gps-export.txt", true);
        } catch (java.io.IOException | RuntimeException e) {
            say("Export eșuat: " + e.getMessage(), false);
        }
    }

    private void loadZone(GpsData.Zone z) {
        DZone d = new DZone();
        d.id = z.id;
        d.type = z.type;
        d.colorRaw = z.colorRaw;
        d.outlineRaw = z.outlineRaw;
        d.dim = z.dim;
        d.alpha = z.alpha;
        d.enabled = z.enabled;
        d.closed = true;
        for (int i = 0; i < z.px.length; i++) d.pts.add(new double[] {z.px[i], z.pz[i]});
        dZone = d;
        setField(fName, z.name);
        setField(fDesc, z.desc);
    }

    private void newZone() {
        DZone d = new DZone();
        d.isNew = true;
        d.dim = dim();
        dZone = d;
        setField(fName, "");
        setField(fDesc, "");
    }

    private void loadCat(GpsData.Cat c) {
        DCat d = new DCat();
        d.id = c.id;
        d.icon = c.icon;
        d.color = String.format("#%06X", c.color & 0xFFFFFF);
        d.enabled = c.enabled;
        dCat = d;
        setField(fName, c.name);
        setField(fGroup, c.group);
        setField(fHex, d.color);
    }

    private void newCat() {
        DCat d = new DCat();
        d.isNew = true;
        dCat = d;
        setField(fName, "");
        setField(fGroup, "");
        setField(fHex, d.color);
    }

    private void xzTyped() {
        if (loading || dLoc == null) return;
        try {
            dLoc.x = Double.parseDouble(fX.getValue().trim());
        } catch (NumberFormatException ignored) {
            // lasam valoarea veche pana devine valida
        }
        try {
            dLoc.z = Double.parseDouble(fZ.getValue().trim());
        } catch (NumberFormatException ignored) {
            // la fel
        }
    }

    private static boolean isHex(String s) {
        return s != null && s.matches("#[0-9A-Fa-f]{6}");
    }

    private void hexTyped(String s) {
        if (loading || !isHex(s)) return;
        String h = s.toUpperCase();
        if (tab == T_LOC && dLoc != null) dLoc.colorRaw = h;
        else if (tab == T_CAT && dCat != null) dCat.color = h;
    }

    // ------------------------------------------------------------------ salvare

    private void saveLoc() {
        DLoc d = dLoc;
        if (d == null) return;
        String name = fName.getValue().trim();
        if (name.isEmpty()) {
            say("Numele e obligatoriu.", false);
            return;
        }
        if (d.cat.isEmpty()) {
            say("Alege o categorie (creeaz-o în tab-ul CATEG.).", false);
            return;
        }
        double x;
        double z;
        try {
            x = Double.parseDouble(fX.getValue().trim());
            z = Double.parseDouble(fZ.getValue().trim());
        } catch (NumberFormatException e) {
            say("Coordonate invalide.", false);
            return;
        }
        JsonObject o = new JsonObject();
        if (!d.isNew) o.addProperty("id", d.id);
        o.addProperty("name", name);
        o.addProperty("desc", fDesc.getValue().trim());
        o.addProperty("cat", d.cat);
        o.addProperty("x", x);
        o.addProperty("z", z);
        String ys = fY.getValue().trim();
        if (ys.isEmpty()) {
            o.add("y", com.google.gson.JsonNull.INSTANCE);
        } else {
            try {
                o.addProperty("y", Double.parseDouble(ys));
            } catch (NumberFormatException e) {
                say("Înălțime Y invalidă.", false);
                return;
            }
        }
        o.addProperty("perm", fPerm.getValue().trim());
        o.addProperty("dim", d.dim);
        o.addProperty("icon", d.iconRaw);
        o.addProperty("color", d.colorRaw);
        o.addProperty("size", d.size);
        o.addProperty("enabled", d.enabled);
        o.addProperty("hidden", d.hidden);
        if (!d.isNew) {
            GpsData.Loc old = findLoc(d.id);
            if (old != null) prepareUndo("loc.set", locJson(old, true), "modificarea locației " + old.name);
        } else {
            undoPendOp = null;
        }
        send(d.isNew ? "loc.add" : "loc.set", o);
    }

    private void saveZone() {
        DZone d = dZone;
        if (d == null) return;
        if (d.pts.size() < 3) {
            say("Zona are nevoie de minim 3 puncte.", false);
            return;
        }
        String name = fName.getValue().trim();
        if (name.isEmpty()) {
            say("Numele e obligatoriu.", false);
            return;
        }
        d.closed = true;
        d.dirty = true;
        JsonObject o = new JsonObject();
        if (!d.isNew) o.addProperty("id", d.id);
        o.addProperty("name", name);
        o.addProperty("desc", fDesc.getValue().trim());
        o.addProperty("type", d.type);
        o.addProperty("color", d.colorRaw);
        o.addProperty("outline", d.outlineRaw);
        o.addProperty("alpha", d.alpha);
        o.addProperty("enabled", d.enabled);
        o.addProperty("dim", d.dim);
        JsonArray pts = new JsonArray();
        for (double[] p : d.pts) {
            JsonArray a = new JsonArray();
            a.add(Math.round(p[0]));
            a.add(Math.round(p[1]));
            pts.add(a);
        }
        o.add("pts", pts);
        if (!d.isNew) {
            GpsData.Zone old = findZone(d.id);
            if (old != null) prepareUndo("zone.set", zoneJson(old, true), "modificarea zonei " + old.name);
        } else {
            undoPendOp = null;
        }
        send(d.isNew ? "zone.add" : "zone.set", o);
    }

    private void saveCat() {
        DCat d = dCat;
        if (d == null) return;
        String name = fName.getValue().trim();
        if (name.isEmpty()) {
            say("Numele e obligatoriu.", false);
            return;
        }
        String hex = fHex.getValue().trim();
        if (isHex(hex)) d.color = hex.toUpperCase();
        if (!isHex(d.color)) {
            say("Culoare invalidă (#RRGGBB).", false);
            return;
        }
        String group = fGroup.getValue().trim();
        if (d.isNew && ("pin".equals(d.icon) || d.icon.isEmpty())) {
            // categorie noua fara iconita aleasa: o deducem din nume (ex. „Farmacie" -> farmacie)
            String sug = GpsIcons.suggest(name);
            if (sug != null) {
                d.icon = sug;
                if ("#4DA3FF".equalsIgnoreCase(d.color)) d.color = String.format("#%06X", GpsIcons.defaultColor(sug, 0xFF4DA3FF) & 0xFFFFFF);
                if (group.isEmpty()) group = GpsIcons.groupOf(sug);
            }
        }
        JsonObject o = new JsonObject();
        if (!d.isNew) o.addProperty("id", d.id);
        o.addProperty("name", name);
        o.addProperty("group", group);
        o.addProperty("icon", d.icon);
        o.addProperty("color", d.color);
        o.addProperty("enabled", d.enabled);
        send(d.isNew ? "cat.add" : "cat.set", o);
    }

    private void sendSetting(String key, double v) {
        JsonObject o = new JsonObject();
        o.addProperty(key, v);
        send("settings.set", o);
    }

    // ------------------------------------------------------------------ transformari

    float sx(double wx) {
        return (float) (mapCx + (wx - camX) * zoom);
    }

    float sy(double wz) {
        return (float) (mapCy + (wz - camZ) * zoom);
    }

    double wx(double sx) {
        return camX + (sx - mapCx) / zoom;
    }

    double wz(double sy) {
        return camZ + (sy - mapCy) / zoom;
    }

    void hitF(float x, float y, float w, float h, Runnable r) {
        hit(Math.round(x), Math.round(y), Math.max(1, Math.round(w)), Math.max(1, Math.round(h)), r);
    }

    private static float ease(float t) {
        t = Math.max(0f, Math.min(1f, t));
        float u = 1f - t;
        return 1f - u * u * u;
    }

    static String clip(String s, float size, boolean xl, float maxW) {
        if (s == null) return "";
        if (Gfx.width(s, size, xl) <= maxW) return s;
        String t = s;
        while (t.length() > 1 && Gfx.width(t + "...", size, xl) > maxW) t = t.substring(0, t.length() - 1);
        return t + "...";
    }

    private void zoomBy(float factor, float px0, float py0) {
        double ax = wx(px0);
        double az = wz(py0);
        zoom = Math.max(0.15f, Math.min(8f, zoom * factor));
        camX = ax - (px0 - mapCx) / zoom;
        camZ = az - (py0 - mapCy) / zoom;
        anim = false;
    }

    private void centerOnPlayer() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        tgtX = mc.player.getX();
        tgtZ = mc.player.getZ();
        anim = true;
    }

    private void focusOn(double x, double z) {
        tgtX = x;
        tgtZ = z;
        anim = true;
    }

    private boolean overPanel(double mx, double my) {
        return mx < areaLeft;
    }

    // ------------------------------------------------------------------ input

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        lastMx = mx;
        if (modalText != null || impSources != null) return super.mouseClicked(mx, my, button);
        if (button == 0) {
            if (super.mouseClicked(mx, my, button)) return true;
            if (overPanel(mx, my)) return true;
            pressMap = true;
            moved = false;
            pressX = mx;
            pressY = my;
            dragKind = D_PAN;
            if (tab == T_LOC && dLoc != null && !placing) {
                float dx = sx(dLoc.x) - (float) mx;
                float dy = sy(dLoc.z) - (float) my;
                if (dx * dx + dy * dy < 14f * 14f) dragKind = D_LOC;
            } else if (tab == T_ROAD) {
                if (road.press(mx, my)) dragKind = D_NODE;
            } else if (tab == T_ZONE && dZone != null && dZone.closed) {
                int v = vertAt((float) mx, (float) my);
                if (v >= 0) {
                    dragKind = D_VERT;
                    dragIdx = v;
                } else {
                    int e = midAt((float) mx, (float) my);
                    if (e >= 0) {
                        double[] a = dZone.pts.get(e);
                        double[] b = dZone.pts.get((e + 1) % dZone.pts.size());
                        dZone.pts.add(e + 1, new double[] {(a[0] + b[0]) / 2.0, (a[1] + b[1]) / 2.0});
                        dZone.dirty = true;
                        dragKind = D_VERT;
                        dragIdx = e + 1;
                    } else {
                        refreshZone(dZone);
                        if (GpsData.inside(dZone.px, dZone.pz, (float) wx(mx), (float) wz(my))) dragKind = D_ZONE;
                    }
                }
            }
            return true;
        }
        if (button == 1 && !overPanel(mx, my)) {
            if (tab == T_ROAD) {
                road.rightClick(mx, my);
                return true;
            }
            if (tab == T_ZONE && dZone != null) {
                if (!dZone.closed) {
                    if (!dZone.pts.isEmpty()) {
                        dZone.pts.remove(dZone.pts.size() - 1);
                        dZone.dirty = true;
                    }
                } else {
                    int v = vertAt((float) mx, (float) my);
                    if (v >= 0) {
                        if (dZone.pts.size() > 3) {
                            dZone.pts.remove(v);
                            dZone.dirty = true;
                        } else {
                            say("O zonă are minim 3 puncte.", false);
                        }
                    }
                }
            }
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (modalText != null) return true;
        if (sliderDrag && button == 0) {
            alphaFrom((float) mx);
            return true;
        }
        if (pressMap && button == 0) {
            if (Math.abs(mx - pressX) + Math.abs(my - pressY) > 4) moved = true;
            if (moved) {
                if (dragKind == D_LOC && dLoc != null) {
                    dLoc.x = Math.round(wx(mx));
                    dLoc.z = Math.round(wz(my));
                    setField(fX, String.valueOf(Math.round(dLoc.x)));
                    setField(fZ, String.valueOf(Math.round(dLoc.z)));
                } else if (dragKind == D_NODE) {
                    road.drag(mx, my);
                } else if (dragKind == D_VERT && dZone != null && dragIdx >= 0 && dragIdx < dZone.pts.size()) {
                    double[] p = dZone.pts.get(dragIdx);
                    p[0] = Math.round(wx(mx));
                    p[1] = Math.round(wz(my));
                    dZone.dirty = true;
                } else if (dragKind == D_ZONE && dZone != null) {
                    for (double[] p : dZone.pts) {
                        p[0] += dx / zoom;
                        p[1] += dy / zoom;
                    }
                    dZone.dirty = true;
                } else {
                    camX -= dx / zoom;
                    camZ -= dy / zoom;
                    anim = false;
                }
            }
            return true;
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (sliderDrag && button == 0) {
            sliderDrag = false;
            return true;
        }
        if (pressMap && button == 0) {
            pressMap = false;
            if (dragKind == D_NODE) road.release();
            if (!moved && modalText == null) mapClick((float) mx, (float) my);
            dragKind = D_NONE;
            return true;
        }
        return super.mouseReleased(mx, my, button);
    }

    private void mapClick(float mx, float my) {
        if (tab == T_ROAD) {
            road.click(mx, my);
            return;
        }
        if (tab == T_LOC) {
            if (placing) {
                newLocAt(wx(mx), wz(my));
                return;
            }
            if (dLoc != null && dLoc.isNew) {
                dLoc.x = Math.round(wx(mx));
                dLoc.z = Math.round(wz(my));
                setField(fX, String.valueOf(Math.round(dLoc.x)));
                setField(fZ, String.valueOf(Math.round(dLoc.z)));
                return;
            }
            GpsData.Loc best = locAt(mx, my);
            if (best != null) loadLoc(best);
        } else if (tab == T_ZONE) {
            if (dZone != null && !dZone.closed) {
                if (dZone.pts.size() >= 3) {
                    double[] f = dZone.pts.get(0);
                    float dx = sx(f[0]) - mx;
                    float dy = sy(f[1]) - my;
                    if (dx * dx + dy * dy < 11f * 11f) {
                        dZone.closed = true;
                        dZone.dirty = true;
                        say("Poligon închis. Ajustează punctele și salvează.", true);
                        return;
                    }
                }
                if (dZone.pts.size() >= 96) {
                    say("Maxim 96 de puncte.", false);
                    return;
                }
                dZone.pts.add(new double[] {Math.round(wx(mx)), Math.round(wz(my))});
                dZone.dirty = true;
            } else if (dZone == null) {
                GpsData.Zone z = zoneAt(mx, my);
                if (z != null) loadZone(z);
            }
        }
    }

    private GpsData.Loc locAt(float mx, float my) {
        String dim = dim();
        GpsData.Loc best = null;
        float bd = 14f * 14f;
        for (GpsData.Loc l : GpsData.locs) {
            if (!l.dim.equals(dim) || (!l.enabled && !GpsPrefs.showDisabled)) continue;
            if (!GpsPrefs.layerOn("locations") || !GpsPrefs.layerOn(GpsData.locLayer(l))) continue;
            float dx = sx(l.x) - mx;
            float dy = sy(l.z) - my;
            float d = dx * dx + dy * dy;
            if (d < bd) {
                bd = d;
                best = l;
            }
        }
        return best;
    }

    private GpsData.Zone zoneAt(float mx, float my) {
        String dim = dim();
        float x = (float) wx(mx);
        float z = (float) wz(my);
        for (int i = GpsData.zones.size() - 1; i >= 0; i--) {
            GpsData.Zone q = GpsData.zones.get(i);
            if (!q.dim.equals(dim) || (!q.enabled && !GpsPrefs.showDisabled) || !GpsPrefs.layerOn(GpsData.zoneLayer(q))) continue;
            if (x < q.minX || x > q.maxX || z < q.minZ || z > q.maxZ) continue;
            if (GpsData.inside(q.px, q.pz, x, z)) return q;
        }
        return null;
    }

    private int vertAt(float mx, float my) {
        if (dZone == null) return -1;
        for (int i = 0; i < dZone.pts.size(); i++) {
            double[] p = dZone.pts.get(i);
            float dx = sx(p[0]) - mx;
            float dy = sy(p[1]) - my;
            if (dx * dx + dy * dy < 9f * 9f) return i;
        }
        return -1;
    }

    private int midAt(float mx, float my) {
        if (dZone == null || dZone.pts.size() < 2) return -1;
        int n = dZone.pts.size();
        for (int i = 0; i < n; i++) {
            double[] a = dZone.pts.get(i);
            double[] b = dZone.pts.get((i + 1) % n);
            float dx = sx((a[0] + b[0]) / 2.0) - mx;
            float dy = sy((a[1] + b[1]) / 2.0) - my;
            if (dx * dx + dy * dy < 8f * 8f) return i;
        }
        return -1;
    }

    private void alphaFrom(float mx) {
        if (dZone == null) return;
        float f = Math.max(0f, Math.min(1f, (mx - sliderX) / sliderW));
        dZone.alpha = 5 + Math.round(f * 85f);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        if (modalText != null || impSources != null) return true;
        if (overPanel(mx, my)) {
            int d = -(int) Math.signum(delta) * 2;
            if (tab == T_LOC) scrollLoc = Math.max(0, scrollLoc + d);
            else if (tab == T_ZONE) scrollZone = Math.max(0, scrollZone + d);
            else if (tab == T_CAT) scrollCat = Math.max(0, scrollCat + d);
            else if (tab == T_ICON) scrollIcon = Math.max(0, scrollIcon + (d > 0 ? 1 : -1));
            else if (tab == T_ROAD) road.scrollBy(d * 14);
        } else {
            zoomBy(delta > 0 ? 1.2f : 1f / 1.2f, (float) mx, (float) my);
        }
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        boolean fieldFocused = false;
        for (TextFieldWidget f : fields()) if (f.isFocused()) fieldFocused = true;
        if (impSources != null) {
            if (key == GLFW.GLFW_KEY_ESCAPE) impSources = null;
            return true;
        }
        if (modalText != null) {
            if (key == GLFW.GLFW_KEY_ESCAPE) {
                modalText = null;
                modalYes = null;
            }
            return true;
        }
        if (!fieldFocused) {
            if (tab == T_ROAD && road.key(key, mods)) return true;
            if (key == GLFW.GLFW_KEY_ESCAPE) {
                if (tab == T_ROAD && road.escape()) return true;
                if (placing || dLoc != null || dZone != null || dCat != null) {
                    clearDrafts();
                } else {
                    back();
                }
                return true;
            }
            if (GpsClient.key != null && GpsClient.key.matches(key, scan)) {
                back();
                return true;
            }
            if (key == GLFW.GLFW_KEY_Z && (mods & GLFW.GLFW_MOD_CONTROL) != 0 && tab != T_ROAD) {
                undo();
                return true;
            }
            if (key == GLFW.GLFW_KEY_G) {
                GpsPrefs.grid = !GpsPrefs.grid;
                return true;
            }
            if (key == GLFW.GLFW_KEY_C) {
                centerOnPlayer();
                return true;
            }
        }
        return super.keyPressed(key, scan, mods);
    }

    // ------------------------------------------------------------------ desen

    private void refreshZone(DZone z) {
        if (!z.dirty) return;
        z.dirty = false;
        int n = z.pts.size();
        z.px = new float[n];
        z.pz = new float[n];
        for (int i = 0; i < n; i++) {
            z.px[i] = (float) z.pts.get(i)[0];
            z.pz[i] = (float) z.pts.get(i)[1];
        }
        z.tris = z.closed && n >= 3 ? GpsData.triangulate(z.px, z.pz) : new float[0];
    }

    @Override
    protected void draw(GuiGraphics g, int mx, int my) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        long ns = System.nanoTime();
        float dt = lastNs == 0 ? 0.016f : Math.min(0.1f, (ns - lastNs) / 1e9f);
        lastNs = ns;
        float t = (System.currentTimeMillis() - born) / 1000f;
        panelW = Math.max(250f, Math.min(320f, width * 0.27f));
        panelX = 0f;
        areaLeft = panelW;
        areaRight = width;
        mapCx = (areaLeft + areaRight) / 2f;
        mapCy = height / 2f;
        if (anim) {
            camX += (tgtX - camX) * Math.min(1f, dt * 7f);
            camZ += (tgtZ - camZ) * Math.min(1f, dt * 7f);
            if (Math.abs(tgtX - camX) < 0.3 && Math.abs(tgtZ - camZ) < 0.3) anim = false;
        }
        if (dirtyLists) rebuildLists();

        g.fill(0, 0, width, height, 0xFF0A0B0D);
        GpsMap.draw(g, camX, camZ, zoom, mapCx, mapCy, width, height, 1f);
        drawGrid(g);
        drawZones(g);
        road.drawMap(g, mx, my, t);
        drawLocs(g, t);
        drawPlayer(g, mc, t);
        drawMapUi(g, mc, mx, my);
        drawPanel(g, mx, my, t);
        drawModal(g, mx, my);
        drawImportPicker(g, mx, my);
        drawTip(g);
    }

    private void drawGrid(GuiGraphics g) {
        if (zoom < 2.2f && !GpsPrefs.grid) return;
        double base = 16.0;
        while (base * zoom < 40.0) base *= 2.0;
        float step = (float) (base * zoom);
        float x0 = (float) (mapCx + (Math.floor((camX - mapCx / zoom) / base) * base - camX) * zoom);
        float y0 = (float) (mapCy + (Math.floor((camZ - mapCy / zoom) / base) * base - camZ) * zoom);
        int col = GpsPrefs.grid ? 0x2AFFFFFF : 0x0CFFFFFF;
        for (float x = x0; x < width; x += step) g.fill(Math.round(x), 0, Math.round(x) + 1, height, col);
        for (float y = y0; y < height; y += step) g.fill(0, Math.round(y), width, Math.round(y) + 1, col);
    }

    private static int withAlpha(int rgb, float a) {
        return (rgb & 0xFFFFFF) | (Math.max(0, Math.min(255, Math.round(a * 255f))) << 24);
    }

    private void drawZones(GuiGraphics g) {
        String dim = dim();
        for (GpsData.Zone z : GpsData.zones) {
            if (!z.dim.equals(dim)) continue;
            if (dZone != null && !dZone.isNew && z.id.equals(dZone.id)) continue;
            if (!z.enabled && !GpsPrefs.showDisabled) continue;
            if (!GpsPrefs.layerOn(GpsData.zoneLayer(z))) continue;
            float x0 = sx(z.minX);
            float x1 = sx(z.maxX);
            float y0 = sy(z.minZ);
            float y1 = sy(z.maxZ);
            if (x1 < 0 || y1 < 0 || x0 > width || y0 > height) continue;
            float k = z.enabled ? 1f : 0.4f;
            int fill = withAlpha(z.color, z.alpha / 100f * k);
            int edge = withAlpha(z.outline, 0.88f * k);
            float[] tr = z.tris;
            for (int i = 0; i + 5 < tr.length; i += 6) {
                Gfx.poly(g, new float[] {sx(tr[i]), sy(tr[i + 1]), sx(tr[i + 2]), sy(tr[i + 3]), sx(tr[i + 4]), sy(tr[i + 5])}, fill);
            }
            int n = z.px.length;
            for (int i = 0; i < n; i++) {
                int j = (i + 1) % n;
                Gfx.line(g, sx(z.px[i]), sy(z.pz[i]), sx(z.px[j]), sy(z.pz[j]), 1.6f, edge);
            }
            if (zoom >= 0.45f && x1 - x0 > 50) {
                Gfx.textS(g, clip(z.name, 7.4f, true, x1 - x0 - 8), (x0 + x1) / 2f, (y0 + y1) / 2f + 3f, 7.4f, withAlpha(z.outline, k), 1, true, 0.6f);
            }
        }
        if (dZone != null) drawDraftZone(g);
    }

    private void drawDraftZone(GuiGraphics g) {
        DZone d = dZone;
        refreshZone(d);
        int base = GpsData.color(d.colorRaw, GpsData.typeColor(d.type));
        int outline = GpsData.color(d.outlineRaw, base);
        int fill = withAlpha(base, d.alpha / 100f);
        int edge = withAlpha(outline, 0.95f);
        float[] tr = d.tris;
        for (int i = 0; i + 5 < tr.length; i += 6) {
            Gfx.poly(g, new float[] {sx(tr[i]), sy(tr[i + 1]), sx(tr[i + 2]), sy(tr[i + 3]), sx(tr[i + 4]), sy(tr[i + 5])}, fill);
        }
        int n = d.px.length;
        int segs = d.closed ? n : n - 1;
        for (int i = 0; i < segs; i++) {
            int j = (i + 1) % n;
            Gfx.line(g, sx(d.px[i]), sy(d.pz[i]), sx(d.px[j]), sy(d.pz[j]), 2f, edge);
        }
        for (int i = 0; i < n; i++) {
            float x = sx(d.px[i]);
            float y = sy(d.pz[i]);
            boolean first = i == 0 && !d.closed && n >= 3;
            Gfx.disc(g, x, y, 5.5f, 0xFF081018);
            Gfx.disc(g, x, y, 4f, first ? 0xFF62D98F : 0xFFFFFFFF);
            Gfx.disc(g, x, y, 2f, outline);
        }
        if (d.closed && n >= 2) {
            for (int i = 0; i < n; i++) {
                int j = (i + 1) % n;
                float x = sx((d.px[i] + d.px[j]) / 2f);
                float y = sy((d.pz[i] + d.pz[j]) / 2f);
                Gfx.disc(g, x, y, 3.4f, 0xCC081018);
                Gfx.line(g, x - 2f, y, x + 2f, y, 1.2f, 0xFFC9D4E4);
                Gfx.line(g, x, y - 2f, x, y + 2f, 1.2f, 0xFFC9D4E4);
            }
        }
    }

    private void drawLocs(GuiGraphics g, float t) {
        String dim = dim();
        float r = Math.max(6.5f, Math.min(10f, 5f + zoom * 1.6f));
        boolean allOn = GpsPrefs.layerOn("locations");
        for (GpsData.Loc l : GpsData.locs) {
            if (!l.dim.equals(dim)) continue;
            if (dLoc != null && !dLoc.isNew && l.id.equals(dLoc.id)) continue;
            if (!l.enabled && !GpsPrefs.showDisabled) continue;
            if (!allOn || !GpsPrefs.layerOn(GpsData.locLayer(l))) continue;
            float x = sx(l.x);
            float y = sy(l.z);
            if (x < -20 || y < -20 || x > width + 20 || y > height + 20) continue;
            float a = !l.enabled ? 0.35f : (l.hidden ? 0.5f : 1f);
            GpsIcons.badge(g, l.icon, x, y, r * l.size / 100f, l.color, a, false);
            if (zoom >= 1.5f) Gfx.textS(g, clip(l.name, 7.2f, true, 110f), x, y + r + 9f, 7.2f, withAlpha(0xFFFFFF, a), 1, true, 0.3f);
        }
        if (dLoc != null) {
            DLoc d = dLoc;
            float x = sx(d.x);
            float y = sy(d.z);
            String icon = d.iconRaw.isEmpty() ? catIcon(d.cat) : d.iconRaw;
            int color = GpsData.color(d.colorRaw, catColor(d.cat));
            float ph = (t % 1.6f) / 1.6f;
            float rr = r * d.size / 100f;
            Gfx.ring(g, x, y, rr + 3f + ph * 12f, rr + 4f + ph * 12f, Gfx.fade(VIOLET, 0.8f * (1f - ph)), Gfx.fade(VIOLET, 0.8f * (1f - ph)));
            GpsIcons.badge(g, icon, x, y, rr + 2f, color, 1f, true);
            String nm = fName.getValue().trim();
            if (!nm.isEmpty()) Gfx.textS(g, clip(nm, 8f, true, 140f), x, y + rr + 12f, 8f, Sk.WHITE, 1, true, 0.3f);
        }
    }

    private void drawPlayer(GuiGraphics g, Minecraft mc, float t) {
        float x = sx(mc.player.getX());
        float y = sy(mc.player.getZ());
        if (x < -20 || y < -20 || x > width + 20 || y > height + 20) return;
        Gfx.disc(g, x, y, 8.5f, 0x88000000);
        double ang = Math.PI + Math.toRadians(mc.player.yRot);
        GpsIcons.arrow(g, x, y, 7.5f, ang, 0xFFFFFFFF, 0xFF1B6FD1);
    }

    // ------------------------------------------------------------------ butoane


    void btn(GuiGraphics g, String label, float x, float y, float w, float h, int style, int mx, int my, Runnable r) {
        btn(g, label, x, y, w, h, style, mx, my, r, null);
    }

    /**
     * Buton plat. Stiluri: 0 principal (portocaliu), 1 secundar, 2 periculos, 3 dezactivat, 4 activ (comutat).
     * Daca are tooltip, il arata la hover.
     */
    void btn(GuiGraphics g, String label, float x, float y, float w, float h, int style, int mx, int my, Runnable r, String tooltip) {
        boolean disabled = style == 3;
        boolean hov = Sk.in(mx, my, x, y, w, h);
        int fill;
        int edge;
        int fg;
        if (disabled) {
            fill = P_BOX;
            edge = 0xFF15181D;
            fg = P_FAINT;
        } else if (style == 0) {
            fill = hov ? 0xFFFF8F3D : VIOLET;
            edge = fill;
            fg = 0xFF0A0B0D;
        } else if (style == 2) {
            fill = hov ? P_RED : 0xFF1E0D0E;
            edge = P_RED;
            fg = hov ? 0xFF0A0B0D : 0xFFFF8A8A;
        } else if (style == 4) {
            fill = 0xFF2A1A0C;
            edge = VIOLET;
            fg = AMBER;
        } else {
            fill = hov ? P_ROW_HI : P_BOX;
            edge = hov ? VIOLET : P_BOX_EDGE;
            fg = hov ? Sk.WHITE : P_TXT;
        }
        box(g, x, y, w, h, fill, edge);
        float fs = h < 22f ? 6.8f : 7.4f;
        Gfx.text(g, clip(label, fs, true, w - 10f), x + w / 2f, y + h / 2f + fs * 0.38f, fs, fg, 1, true, 0.4f);
        if (hov && tooltip != null) tip(tooltip, x, y + h + 3f);
        if (!disabled) hitF(x, y, w, h, r);
    }


    private void sq(GuiGraphics g, float x, float y, float s, int mx, int my, Runnable r) {
        boolean hov = Sk.in(mx, my, x, y, s, s);
        box(g, x, y, s, s, hov ? 0xF0181C22 : 0xE60B0D10, hov ? VIOLET : P_BOX_EDGE);
        hitF(x, y, s, s, r);
    }


    void fld(GuiGraphics g, TextFieldWidget f, float x, float y, float w, float h, int mx, int my) {
        if (y + h > formLimit) {
            f.x = -1000;
            f.y = -1000;
            return;
        }
        boolean hov = Sk.in(mx, my, x, y, w, h);
        box(g, x, y, w, h, f.isFocused() ? 0xFF101317 : P_BOX, f.isFocused() ? VIOLET : hov ? 0xFF4A5261 : P_BOX_EDGE);
        f.x = Math.round(x + 7);
        f.y = Math.round(y + (h - 8f) / 2f);
        f.setWidth(Math.round(w - 14));
        f.render(g.pose(), mx, my, 0f);
        hitF(x, y, w, h, () -> focus(f, true));
    }


    void label(GuiGraphics g, String s, float x, float y) {
        if (y > formLimit) return;
        Gfx.text(g, s, x, y + 7f, 6.2f, P_MUTED, 0, true, 0.6f);
    }


    void toggle(GuiGraphics g, String label, float x, float y, float w, boolean on, int mx, int my, Runnable r) {
        if (y + 20f > formLimit) return;
        boolean hv = Sk.in(mx, my, x, y, w, 20);
        if (hv) Gfx.rrect(g, x, y, w, 20, 0, P_ROW_HI);
        box(g, x + 4, y + 4, 12, 12, on ? VIOLET : P_BOX, on ? VIOLET : (hv ? 0xFF4A5261 : P_BOX_EDGE));
        if (on) {
            Gfx.line(g, x + 6.5f, y + 10, x + 9.5f, y + 13, 1.6f, 0xFF0A0B0D);
            Gfx.line(g, x + 9.5f, y + 13, x + 14, y + 7, 1.6f, 0xFF0A0B0D);
        }
        Gfx.text(g, clip(label, 7.6f, true, w - 28f), x + 22, y + 13, 7.6f, on ? Sk.WHITE : P_MUTED, 0, true, 0f);
        hitF(x, y, w, 20, r);
    }

    private void arrowTri(GuiGraphics g, float cx, float cy, boolean right, int color) {
        if (right) Gfx.poly(g, new float[] {cx + 4f, cy, cx - 3f, cy - 5f, cx - 3f, cy + 5f}, color);
        else Gfx.poly(g, new float[] {cx - 4f, cy, cx + 3f, cy - 5f, cx + 3f, cy + 5f}, color);
    }


    void selector(GuiGraphics g, String title, String value, float x, float y, float w, int mx, int my, Runnable prev, Runnable next) {
        if (y + 30f > formLimit) return;
        label(g, title, x, y);
        float by = y + 10f;
        box(g, x, by, w, 20, P_BOX, P_BOX_EDGE);
        boolean hp = Sk.in(mx, my, x, by, 22, 20);
        boolean hn = Sk.in(mx, my, x + w - 22, by, 22, 20);
        if (hp) Gfx.rrect(g, x + 1, by + 1, 21, 18, 0, P_ROW_HI);
        if (hn) Gfx.rrect(g, x + w - 22, by + 1, 21, 18, 0, P_ROW_HI);
        arrowTri(g, x + 11, by + 10, false, hp ? AMBER : P_MUTED);
        arrowTri(g, x + w - 11, by + 10, true, hn ? AMBER : P_MUTED);
        Gfx.text(g, clip(value, 7.8f, true, w - 52f), x + w / 2f, by + 13.5f, 7.8f, Sk.WHITE, 1, true, 0f);
        hitF(x, by, 22, 20, prev);
        hitF(x + w - 22, by, 22, 20, next);
    }

    /** Paleta de culori: 12 culori + "implicit" (gol). Intoarce inaltimea folosita. */

    private float swatches(GuiGraphics g, float x, float y, float w, String current, boolean allowDefault, int mx, int my, java.util.function.Consumer<String> pick) {
        if (y + 14f > formLimit) return 16f;
        float s = 14f;
        float gap = 3f;
        float cx = x;
        int total = PALETTE.length + (allowDefault ? 1 : 0);
        for (int i = 0; i < total; i++) {
            boolean isDef = allowDefault && i == 0;
            String hex = isDef ? "" : PALETTE[i - (allowDefault ? 1 : 0)];
            boolean sel = current == null ? isDef : current.equalsIgnoreCase(hex);
            boolean hv = Sk.in(mx, my, cx, y, s, s);
            if (sel || hv) Gfx.rrect(g, cx - 2f, y - 2f, s + 4f, s + 4f, 0, sel ? 0xFFFFFFFF : 0xFF4A5261);
            if (isDef) {
                box(g, cx, y, s, s, P_BOX, P_BOX_EDGE);
                Gfx.line(g, cx + 3, y + s - 3, cx + s - 3, y + 3, 1.2f, P_MUTED);
            } else {
                Gfx.rrect(g, cx, y, s, s, 0, GpsData.color(hex, 0xFFFFFFFF));
            }
            final String ph = hex;
            if (hv) tip(isDef ? "Culoarea categoriei" : hex, cx, y + s + 4f);
            hitF(cx, y, s, s, () -> pick.accept(ph));
            cx += s + gap;
            if (cx + s > x + w + 1f) break;
        }
        return s + 4f;
    }

    // ------------------------------------------------------------------ interfata de pe harta


    private void drawMapUi(GuiGraphics g, Minecraft mc, int mx, int my) {
        float l = areaLeft + 8f;
        btn(g, "< ÎNAPOI LA GPS", l, 8f, 112f, 20f, 1, mx, my, this::back, "Închide editorul (ESC)");

        // jos-stanga: cursorul pe harta (ca in GPS)
        String cur = overPanel(mx, my)
            ? "Tu: " + Math.round(mc.player.getX()) + ", " + Math.round(mc.player.getZ())
            : "Cursor: " + Math.round(wx(mx)) + ", " + Math.round(wz(my));
        float cw = Gfx.width(cur, 7f, false) + 14f;
        box(g, l, height - 24f, cw, 16f, 0xE6050608, P_EDGE);
        Gfx.text(g, cur, l + 7f, height - 13f, 7f, P_TXT, 0);
        String zl = String.format("Zoom %.2f", zoom);
        float zw = Gfx.width(zl, 7f, false) + 14f;
        box(g, l + cw + 4f, height - 24f, zw, 16f, 0xE6050608, P_EDGE);
        Gfx.text(g, zl, l + cw + 11f, height - 13f, 7f, P_MUTED, 0);

        // jos-dreapta: zoom, centrare, grila
        float sz = 22f;
        float x0 = areaRight - 8f - sz;
        float y4 = height - 8f - sz;
        float y3 = y4 - sz - 3f;
        float y2 = y3 - sz - 3f;
        float y1 = y2 - sz - 3f;
        sq(g, x0, y1, sz, mx, my, () -> zoomBy(1.3f, mapCx, mapCy));
        Gfx.line(g, x0 + 7, y1 + sz / 2f, x0 + sz - 7, y1 + sz / 2f, 1.6f, Sk.WHITE);
        Gfx.line(g, x0 + sz / 2f, y1 + 7, x0 + sz / 2f, y1 + sz - 7, 1.6f, Sk.WHITE);
        if (Sk.in(mx, my, x0, y1, sz, sz)) tip("Mărește (rotiță)", x0 - 90f, y1 + 4f);
        sq(g, x0, y2, sz, mx, my, () -> zoomBy(1f / 1.3f, mapCx, mapCy));
        Gfx.line(g, x0 + 7, y2 + sz / 2f, x0 + sz - 7, y2 + sz / 2f, 1.6f, Sk.WHITE);
        if (Sk.in(mx, my, x0, y2, sz, sz)) tip("Micșorează (rotiță)", x0 - 100f, y2 + 4f);
        sq(g, x0, y3, sz, mx, my, this::centerOnPlayer);
        Gfx.ring(g, x0 + sz / 2f, y3 + sz / 2f, 4.5f, 5.8f, Sk.WHITE, Sk.WHITE);
        Gfx.disc(g, x0 + sz / 2f, y3 + sz / 2f, 1.8f, VIOLET);
        if (Sk.in(mx, my, x0, y3, sz, sz)) tip("Centrează pe tine (C)", x0 - 110f, y3 + 4f);
        sq(g, x0, y4, sz, mx, my, () -> GpsPrefs.grid = !GpsPrefs.grid);
        int gc = GpsPrefs.grid ? AMBER : Sk.WHITE;
        Gfx.line(g, x0 + 8, y4 + 5, x0 + 8, y4 + sz - 5, 1.2f, gc);
        Gfx.line(g, x0 + sz - 8, y4 + 5, x0 + sz - 8, y4 + sz - 5, 1.2f, gc);
        Gfx.line(g, x0 + 5, y4 + 8, x0 + sz - 5, y4 + 8, 1.2f, gc);
        Gfx.line(g, x0 + 5, y4 + sz - 8, x0 + sz - 5, y4 + sz - 8, 1.2f, gc);
        if (Sk.in(mx, my, x0, y4, sz, sz)) tip("Grilă (G)", x0 - 56f, y4 + 4f);

        // indicii contextuale (bara plata jos, centrata pe harta)
        String hint = null;
        if (placing) hint = "Click pe hartă pentru a alege punctul locației  ·  ESC: renunță";
        else if (tab == T_ROAD) hint = road.hint();
        else if (tab == T_ZONE && dZone != null && !dZone.closed) hint = "Click: adaugă punct  ·  click pe primul punct: închide  ·  click dreapta: șterge ultimul";
        else if (tab == T_ZONE && dZone != null) hint = "Trage punctele sau zona  ·  click pe + : punct nou  ·  click dreapta pe punct: șterge";
        else if (tab == T_LOC && dLoc != null) hint = dLoc.isNew ? "Click pe hartă mută punctul  ·  trage marcajul pentru a-l muta" : "Trage marcajul ca să muți locația, apoi SALVEAZĂ";
        if (hint != null) {
            float maxW = areaRight - areaLeft - 260f;
            float hw = Math.min(Math.max(160f, maxW), Gfx.width(hint, 7f, false) + 22f);
            float hx = mapCx - hw / 2f;
            float hy = height - 26f;
            box(g, hx, hy, hw, 18f, 0xF0050608, P_EDGE);
            Gfx.rrect(g, hx, hy, 2f, 18f, 0, VIOLET);
            Gfx.text(g, clip(hint, 7f, false, hw - 16f), mapCx, hy + 12f, 7f, P_TXT, 1);
        }
        if (placing && !overPanel(mx, my)) {
            Gfx.line(g, mx - 9, my, mx - 3, my, 1.2f, VIOLET);
            Gfx.line(g, mx + 3, my, mx + 9, my, 1.2f, VIOLET);
            Gfx.line(g, mx, my - 9, mx, my - 3, 1.2f, VIOLET);
            Gfx.line(g, mx, my + 3, mx, my + 9, 1.2f, VIOLET);
        }
        if (System.currentTimeMillis() < noteUntil) {
            float nw = Gfx.width(note, 7.6f, false) + 22f;
            float nx = mapCx - nw / 2f;
            box(g, nx, 8f, nw, 20f, 0xF0050608, P_EDGE);
            Gfx.rrect(g, nx, 8f, 2f, 20f, 0, noteOk ? Sk.GOOD : P_RED);
            Gfx.text(g, note, mapCx + 1f, 21f, 7.6f, Sk.WHITE, 1);
        }
    }

    // ------------------------------------------------------------------ panou


    private void drawPanel(GuiGraphics g, int mx, int my, float t) {
        float x = panelX;
        float w = panelW;
        float h = height;
        Gfx.rrect(g, x, 0, w, h, 0, P_BG);
        Gfx.rrect(g, x + w - 1f, 0, 1f, h, 0, P_EDGE);
        hitF(x, 0, w, h, () -> {});

        // antet
        Gfx.text(g, "ADMIN EDIT", x + 10, 17f, 9f, Sk.WHITE, 0, true, 1.2f);
        Gfx.text(g, pending ? "se salvează…" : "editor hartă", x + 10, 28f, 6.4f, pending ? AMBER : P_FAINT, 0);
        boolean canUndo = undoOp != null && !pending;
        btn(g, "ANULEAZĂ", x + w - 74f, 9f, 64f, 18f, canUndo ? 1 : 3, mx, my, this::undo,
            canUndo ? "Anulează: " + undoLabel + " (Ctrl+Z)" : null);
        Gfx.rrect(g, x, 36f, w - 1f, 1f, 0, P_EDGE);

        // file (tab-uri) plate, cu linie portocalie sub cea activa
        float tw = (w - 1f) / TABS.length;
        for (int i = 0; i < TABS.length; i++) {
            float tx = x + i * tw;
            boolean sel = tab == i;
            boolean hv = Sk.in(mx, my, tx, 37f, tw, 20f);
            if (sel || hv) Gfx.rrect(g, tx, 37f, tw, 20f, 0, sel ? 0xFF14100B : P_ROW_HI);
            if (sel) Gfx.rrect(g, tx + 2f, 55f, tw - 4f, 2f, 0, VIOLET);
            Gfx.text(g, clip(TABS[i], 6.2f, true, tw - 4f), tx + tw / 2f, 50f, 6.2f, sel ? AMBER : (hv ? Sk.WHITE : P_MUTED), 1, true, 0.3f);
            final int ti = i;
            hitF(tx, 37f, tw, 20f, () -> setTab(ti));
        }
        Gfx.rrect(g, x, 57f, w - 1f, 1f, 0, P_EDGE);

        float cx = x + 10;
        float cw = w - 21;
        float cy = 66f;
        float bottom = h - 10f;
        formLimit = bottom - 36f;
        switch (tab) {
            case T_LOC:
                if (dLoc == null) drawLocList(g, cx, cy, cw, bottom, mx, my);
                else drawLocForm(g, cx, cy, cw, bottom, mx, my);
                break;
            case T_ZONE:
                if (dZone == null) drawZoneList(g, cx, cy, cw, bottom, mx, my);
                else drawZoneForm(g, cx, cy, cw, bottom, mx, my);
                break;
            case T_ICON:
                drawIconTab(g, cx, cy, cw, bottom, mx, my);
                break;
            case T_ROAD:
                road.drawPanel(g, cx, cy, cw, bottom, mx, my);
                break;
            case T_CAT:
                if (dCat == null) drawCatList(g, cx, cy, cw, bottom, mx, my);
                else drawCatForm(g, cx, cy, cw, bottom, mx, my);
                break;
            default:
                drawLayerTab(g, cx, cy, cw, bottom, mx, my);
                break;
        }
    }

    /** Rand dens de lista, ca in bara GPS: bara de culoare pe stanga, nume, detaliu si o valoare la dreapta. */
    private boolean listRow(GuiGraphics g, float x, float ry, float w, int color, String name, String sub, String right, boolean dim, int mx, int my) {
        float rh = ROW - 2f;
        boolean hv = Sk.in(mx, my, x, ry, w, rh);
        Gfx.rrect(g, x, ry, w, rh, 0, hv ? P_ROW_HI : P_ROW);
        Gfx.rrect(g, x, ry, 2f, rh, 0, 0xFF000000 | (dim ? (Gfx.fade(color, 0.4f) & 0xFFFFFF) : (color & 0xFFFFFF)));
        float rw = right == null ? 0f : Gfx.width(right, 6.2f, false) + 10f;
        Gfx.text(g, clip(name, 7.4f, true, w - 34f - rw), x + 24f, ry + 9f, 7.4f, dim ? P_MUTED : (hv ? Sk.WHITE : P_TXT), 0, true, 0f);
        if (sub != null) Gfx.text(g, clip(sub, 6f, false, w - 34f - rw), x + 24f, ry + 17.5f, 6f, P_FAINT, 0);
        if (right != null) Gfx.text(g, right, x + w - 6f, ry + 13f, 6.2f, P_MUTED, 2);
        return hv;
    }

    private int visibleRows(float top, float bottomList) {
        return Math.max(1, (int) ((bottomList - top) / ROW));
    }

    private void drawLocList(GuiGraphics g, float x, float y, float w, float bottom, int mx, int my) {
        formLimit = Float.MAX_VALUE;
        fld(g, fSearch, x, y, w, 20, mx, my);
        float top = y + 26;
        float listBottom = bottom - 34f;
        int rows = visibleRows(top, listBottom);
        scrollLoc = Math.max(0, Math.min(scrollLoc, Math.max(0, locRows.size() - rows)));
        if (locRows.isEmpty()) Gfx.text(g, GpsData.locs.isEmpty() ? "Nicio locație încă" : "Nicio locație găsită", x + w / 2f, top + 20, 7.4f, P_MUTED, 1);
        for (int i = 0; i < rows; i++) {
            int idx = scrollLoc + i;
            if (idx >= locRows.size()) break;
            final GpsData.Loc l = locRows.get(idx);
            float ry = top + i * ROW;
            listRow(g, x, ry, w, l.color, l.name, l.catName + (l.enabled ? "" : " · inactiv") + (l.hidden ? " · ascunsă" : ""),
                Math.round(l.x) + ", " + Math.round(l.z), !l.enabled, mx, my);
            GpsIcons.badge(g, l.icon, x + 13f, ry + (ROW - 2f) / 2f, 5.5f, l.color, l.enabled ? 1f : 0.4f, false);
            hitF(x, ry, w, ROW - 2, () -> {
                loadLoc(l);
                focusOn(l.x, l.z);
            });
        }
        Gfx.text(g, locRows.size() + " locații", x, listBottom + 8, 6.4f, P_FAINT, 0);
        float bw2 = (w - 6f) / 2f;
        float bw4 = (w - 18f) / 4f;
        btn(g, "+ HARTĂ", x, bottom - 24, bw4, 24, placing ? 4 : 0, mx, my, () -> {
            placing = true;
            say("Click pe hartă pentru a alege punctul.", true);
        }, "Alege punctul cu un click pe hartă");
        btn(g, "+ AICI", x + bw4 + 6f, bottom - 24, bw4, 24, 0, mx, my, this::newLocHere, "Locație nouă la poziția ta (X, Y, Z)");
        btn(g, "IMPORTĂ", x + (bw4 + 6f) * 2f, bottom - 24, bw4, 24, impSearching ? 3 : 1, mx, my, this::startImport, "Waypoint-uri Xaero / flowcity/waypoints.txt");
        btn(g, "EXPORT", x + (bw4 + 6f) * 3f, bottom - 24, bw4, 24, 1, mx, my, this::exportLocs, "Scrie flowcity/gps-export.json și .txt");
    }

    /** Cate waypoint-uri intr-un mesaj catre server (serverul accepta pana la 300). */
    private static final int IMP_BATCH = 150;

    /** Cauta fisierele de waypoint-uri ale jucatorului; daca nu gaseste, incearca fisierul de pe server. */
    private void startImport() {
        if (impSearching || impQueue != null) return;
        impSearching = true;
        say("Caut fișiere de waypoint-uri…", true);
        Thread t = new Thread(() -> {
            final List<WaypointFiles.Source> found = WaypointFiles.find();
            Minecraft.getInstance().execute(() -> {
                impSearching = false;
                if (Minecraft.getInstance().screen != this) return;
                if (found.isEmpty()) {
                    // nimic local: ramane varianta veche, fisierul pus pe server
                    say("Niciun fișier local (XaeroWaypoints/ sau flowcity/waypoints.txt lângă joc); "
                        + "încerc fișierul de pe server…", false);
                    send("import.locs", new JsonObject());
                    return;
                }
                impSources = found;
            });
        }, "FlowCity-waypoints");
        t.setDaemon(true);
        t.start();
    }

    /** Porneste trimiterea waypoint-urilor dintr-un fisier ales. */
    private void beginImport(WaypointFiles.Source s) {
        impSources = null;
        impQueue = new ArrayList<>(s.entries);
        impLabel = s.label;
        impPart = 0;
        impParts = (impQueue.size() + IMP_BATCH - 1) / IMP_BATCH;
        sendImportBatch();
    }

    /** Trimite urmatorul pachet; serverul valideaza si raspunde, apoi continuam din {@link #onResult}. */
    private void sendImportBatch() {
        if (impQueue == null) return;
        if (impQueue.isEmpty()) {
            impQueue = null;
            return;
        }
        int n = Math.min(IMP_BATCH, impQueue.size());
        JsonArray items = new JsonArray();
        for (int i = 0; i < n; i++) {
            WaypointFiles.Entry e = impQueue.get(i);
            JsonObject o = new JsonObject();
            o.addProperty("n", e.name);
            o.addProperty("x", e.x);
            if (!Double.isNaN(e.y)) o.addProperty("y", e.y);
            o.addProperty("z", e.z);
            if (e.color >= 0) o.addProperty("c", e.color);
            if (!e.label.isEmpty()) o.addProperty("l", e.label);
            if (e.disabled) o.addProperty("d", true);
            items.add(o);
        }
        impQueue.subList(0, n).clear();
        impPart++;
        JsonObject msg = new JsonObject();
        msg.add("items", items);
        msg.addProperty("part", impPart);
        msg.addProperty("parts", impParts);
        pending = false; // pachetele merg unul dupa altul, raspunsul tocmai a sosit
        send("loc.import", msg);
    }

    /** Selectorul de fisiere de waypoint-uri gasite pe calculatorul jucatorului. */
    private void drawImportPicker(GuiGraphics g, int mx, int my) {
        if (impSources == null) return;
        g.fill(0, 0, width, height, 0xB0000000);
        hitF(0, 0, width, height, () -> {});
        int rows = Math.min(impSources.size(), 8);
        float w = 380f;
        float h = 96f + rows * 30f;
        float x = (width - w) / 2f;
        float y = (height - h) / 2f;
        box(g, x, y, w, h, 0xFA07080A, P_BOX_EDGE);
        Gfx.rrect(g, x, y, w, 2f, 0, VIOLET);
        Gfx.text(g, "IMPORTĂ WAYPOINT-URI", x + 20, y + 28, 8f, AMBER, 0, true, 1.2f);
        Gfx.text(g, "Alege fișierul de pe calculatorul tău:", x + 20, y + 48, 7.6f, P_MUTED, 0);
        float ry = y + 58;
        for (int i = 0; i < rows; i++) {
            final WaypointFiles.Source s = impSources.get(i);
            boolean hov = Sk.in(mx, my, x + 16, ry, w - 32, 28);
            box(g, x + 16, ry, w - 32, 28, hov ? P_ROW_HI : P_ROW, hov ? VIOLET : P_EDGE);
            Gfx.text(g, clip(s.label, 8f, false, w - 110f), x + 26, ry + 18, 8f, Sk.WHITE, 0);
            Gfx.text(g, s.entries.size() + " wp", x + w - 26, ry + 18, 7.6f, AMBER, 2);
            hitF(x + 16, ry, w - 32, 28, () -> beginImport(s));
            ry += 30;
        }
        btn(g, "ANULEAZĂ", x + 20, y + h - 44, 140, 32, 1, mx, my, () -> impSources = null);
        btn(g, "DE PE SERVER", x + w - 180, y + h - 44, 160, 32, 1, mx, my, () -> {
            impSources = null;
            say("Se importă din gps/import/waypoints.txt…", true);
            send("import.locs", new JsonObject());
        });
    }

    private void drawLocForm(GuiGraphics g, float x, float y, float w, float bottom, int mx, int my) {
        final DLoc d = dLoc;
        btn(g, "< ÎNAPOI", x, y, 64, 18, 1, mx, my, this::clearDrafts);
        Gfx.text(g, d.isNew ? "LOCAȚIE NOUĂ" : "EDITARE LOCAȚIE", x + w, y + 12.5f, 7f, AMBER, 2, true, 0.8f);
        y += 26;
        label(g, "NUME", x, y);
        fld(g, fName, x, y + 10, w, 20, mx, my);
        y += 34;
        label(g, "DESCRIERE", x, y);
        fld(g, fDesc, x, y + 10, w, 20, mx, my);
        y += 34;
        final List<GpsData.Cat> cs = GpsData.cats;
        float halfC = (w - 8f) / 2f;
        selector(g, "CATEGORIE", catName(d.cat), x, y, halfC, mx, my, () -> d.cat = cycleCat(cs, d.cat, -1), () -> d.cat = cycleCat(cs, d.cat, 1));
        selector(g, "DIMENSIUNE", dimLabel(d.dim), x + halfC + 8f, y, halfC, mx, my, () -> d.dim = cycleDim(d.dim, -1), () -> d.dim = cycleDim(d.dim, 1));
        y += 34;
        // sugestie de categorie dupa nume (aceleasi reguli ca la import, din gps.yml)
        final String sug = GpsNameRules.suggest(GpsData.rules, fName.getValue());
        if (!sug.isEmpty() && !sug.equals(d.cat) && GpsData.catById.containsKey(sug)) {
            Gfx.text(g, "SUGESTIE: " + clip(catName(sug), 7f, true, w - 96f), x, y + 12f, 7f, AMBER, 0, true, 0.8f);
            btn(g, "APLICĂ", x + w - 80, y + 2, 80, 18, 1, mx, my, () -> d.cat = sug);
            y += 24;
        }
        // iconita + marime
        float half = (w - 10f) / 2f;
        if (y + 34f <= formLimit) {
            label(g, "ICONIȚĂ", x, y);
            String icon = d.iconRaw.isEmpty() ? catIcon(d.cat) : d.iconRaw;
            GpsIcons.badge(g, icon, x + 14, y + 22, 10f, GpsData.color(d.colorRaw, catColor(d.cat)), 1f, false);
            btn(g, d.iconRaw.isEmpty() ? "ALEGE" : "SCHIMBĂ", x + 32, y + 10, half - 32, 24, 1, mx, my, () -> {
                iconReturn = T_LOC;
                tab = T_ICON;
                scrollIcon = 0;
            });
            label(g, "MĂRIME " + d.size + "%", x + half + 10, y);
            btn(g, "-", x + half + 10, y + 10, 30, 24, 1, mx, my, () -> d.size = Math.max(50, d.size - 10));
            btn(g, "+", x + w - 30, y + 10, 30, 24, 1, mx, my, () -> d.size = Math.min(200, d.size + 10));
            Gfx.rrect(g, x + half + 44, y + 20, w - half - 78, 3, 0, P_BOX_EDGE);
            Gfx.rrect(g, x + half + 44, y + 20, (w - half - 78) * (d.size - 50) / 150f, 3, 0, VIOLET);
        }
        y += 42;
        label(g, "CULOARE", x, y);
        float used = swatches(g, x, y + 10, w, d.colorRaw, true, mx, my, h -> {
            d.colorRaw = h;
            setField(fHex, h);
        });
        y += 10 + used + 2;
        fld(g, fHex, x, y, half, 20, mx, my);
        y += 30;
        label(g, "X", x, y);
        label(g, "Z", x + half + 10, y);
        fld(g, fX, x, y + 10, half, 20, mx, my);
        fld(g, fZ, x + half + 10, y + 10, half, 20, mx, my);
        y += 34;
        if (y + 34f <= formLimit) {
            label(g, "Y (TELEPORTARE, OPȚIONAL)", x, y);
            label(g, "VIZIBIL DOAR CU PERMISIUNEA", x + half + 10, y);
            fld(g, fY, x, y + 10, half, 20, mx, my);
            fld(g, fPerm, x + half + 10, y + 10, half, 20, mx, my);
            y += 34;
        }
        toggle(g, "Activă", x, y, half, d.enabled, mx, my, () -> d.enabled = !d.enabled);
        toggle(g, "Ascunsă pe hartă", x + half + 10, y, half, d.hidden, mx, my, () -> d.hidden = !d.hidden);
        // butoane fixe jos
        float by = bottom - 24;
        if (d.isNew) {
            btn(g, "ADAUGĂ LOCAȚIA", x, by, w * 0.62f, 24, pending ? 3 : 0, mx, my, this::saveLoc);
            btn(g, "ANULEAZĂ", x + w * 0.62f + 6, by, w * 0.38f - 6, 24, 1, mx, my, this::clearDrafts);
        } else {
            btn(g, "SALVEAZĂ", x, by, w * 0.5f - 3, 24, pending ? 3 : 0, mx, my, this::saveLoc);
            btn(g, "ȘTERGE", x + w * 0.5f + 3, by, w * 0.5f - 3, 24, 2, mx, my, () -> confirm("Ștergi locația '" + fName.getValue().trim() + "'?", () -> {
                JsonObject o = new JsonObject();
                o.addProperty("id", d.id);
                GpsData.Loc old = findLoc(d.id);
                if (old != null) prepareUndo("loc.add", locJson(old, false), "ștergerea locației " + old.name);
                send("loc.del", o);
            }));
        }
    }

    private static final String[] DIMS = {"minecraft:overworld", "minecraft:the_nether", "minecraft:the_end"};

    private static String dimLabel(String dim) {
        if ("minecraft:the_nether".equals(dim)) return "Nether";
        if ("minecraft:the_end".equals(dim)) return "End";
        if ("minecraft:overworld".equals(dim)) return "Lumea";
        int i = dim == null ? -1 : dim.indexOf(':');
        return i >= 0 ? dim.substring(i + 1) : String.valueOf(dim);
    }

    private static String cycleDim(String cur, int dir) {
        int i = -1;
        for (int k = 0; k < DIMS.length; k++) if (DIMS[k].equals(cur)) i = k;
        if (i < 0) return DIMS[0];
        return DIMS[(i + dir + DIMS.length) % DIMS.length];
    }

    private static String cycleCat(List<GpsData.Cat> cs, String cur, int dir) {
        if (cs.isEmpty()) return cur;
        int i = -1;
        for (int k = 0; k < cs.size(); k++) if (cs.get(k).id.equals(cur)) i = k;
        i = (i + dir + cs.size()) % cs.size();
        return cs.get(i).id;
    }

    private void drawZoneList(GuiGraphics g, float x, float y, float w, float bottom, int mx, int my) {
        formLimit = Float.MAX_VALUE;
        fld(g, fSearch, x, y, w, 20, mx, my);
        float top = y + 26;
        float listBottom = bottom - 34f;
        int rows = visibleRows(top, listBottom);
        scrollZone = Math.max(0, Math.min(scrollZone, Math.max(0, zoneRows.size() - rows)));
        if (zoneRows.isEmpty()) Gfx.text(g, GpsData.zones.isEmpty() ? "Nicio zonă încă" : "Nicio zonă găsită", x + w / 2f, top + 20, 7.4f, P_MUTED, 1);
        for (int i = 0; i < rows; i++) {
            int idx = scrollZone + i;
            if (idx >= zoneRows.size()) break;
            final GpsData.Zone z = zoneRows.get(idx);
            float ry = top + i * ROW;
            listRow(g, x, ry, w, z.color, z.name, GpsData.typeLabel(z.type) + (z.enabled ? "" : " · inactivă"), z.px.length + " pct", !z.enabled, mx, my);
            Gfx.rrect(g, x + 8f, ry + 5f, 10f, 10f, 0, z.enabled ? z.color : Gfx.fade(z.color, 0.35f));
            hitF(x, ry, w, ROW - 2, () -> {
                loadZone(z);
                focusOn((z.minX + z.maxX) / 2.0, (z.minZ + z.maxZ) / 2.0);
            });
        }
        Gfx.text(g, zoneRows.size() + " zone", x, listBottom + 8, 6.4f, P_FAINT, 0);
        btn(g, "+ ZONĂ NOUĂ (DESENEAZĂ)", x, bottom - 24, w, 24, 0, mx, my, () -> {
            newZone();
            say("Click pe hartă pentru a marca punctele zonei.", true);
        });
    }

    private void drawZoneForm(GuiGraphics g, float x, float y, float w, float bottom, int mx, int my) {
        final DZone d = dZone;
        btn(g, "< ÎNAPOI", x, y, 64, 18, 1, mx, my, this::clearDrafts);
        Gfx.text(g, d.isNew ? "ZONĂ NOUĂ" : "EDITARE ZONĂ", x + w, y + 12.5f, 7f, AMBER, 2, true, 0.8f);
        y += 26;
        label(g, "NUME", x, y);
        fld(g, fName, x, y + 10, w, 20, mx, my);
        y += 34;
        label(g, "DESCRIERE", x, y);
        fld(g, fDesc, x, y + 10, w, 20, mx, my);
        y += 34;
        selector(g, "TIP ZONĂ", GpsData.typeLabel(d.type), x, y, w, mx, my, () -> d.type = cycleType(d.type, -1), () -> d.type = cycleType(d.type, 1));
        y += 34;
        label(g, "CULOARE INTERIOR", x, y);
        float u1 = swatches(g, x, y + 10, w, d.colorRaw, true, mx, my, h -> d.colorRaw = h);
        y += 10 + u1 + 4;
        label(g, "CULOARE CONTUR", x, y);
        float u2 = swatches(g, x, y + 10, w, d.outlineRaw, true, mx, my, h -> d.outlineRaw = h);
        y += 10 + u2 + 4;
        if (y + 30f <= formLimit) {
            label(g, "TRANSPARENȚĂ " + d.alpha + "%", x, y);
            sliderX = x;
            sliderW = w;
            Gfx.rrect(g, x, y + 17, w, 3, 0, P_BOX_EDGE);
            float f = (d.alpha - 5) / 85f;
            int base = GpsData.color(d.colorRaw, GpsData.typeColor(d.type));
            Gfx.rrect(g, x, y + 17, Math.max(3f, w * f), 3, 0, base);
            box(g, x + w * f - 3f, y + 13f, 6f, 11f, 0xFFFFFFFF, VIOLET);
            hitF(x - 4, y + 10, w + 8, 18, () -> {
                sliderDrag = true;
                alphaFrom((float) lastMx);
            });
        }
        y += 34;
        toggle(g, "Activă", x, y, w * 0.4f, d.enabled, mx, my, () -> d.enabled = !d.enabled);
        // unelte poligon
        if (y + 26f <= formLimit) {
            float bx = x + w * 0.4f + 6f;
            float bw = (w - w * 0.4f - 6f - 12f) / 3f;
            if (!d.closed) {
                btn(g, "ÎNCHIDE", bx, y - 1, bw, 24, d.pts.size() >= 3 ? 4 : 3, mx, my, () -> {
                    d.closed = true;
                    d.dirty = true;
                });
                btn(g, "ANULEAZĂ PUNCT", bx + bw + 6, y - 1, bw * 2 + 6, 24, d.pts.isEmpty() ? 3 : 1, mx, my, () -> {
                    d.pts.remove(d.pts.size() - 1);
                    d.dirty = true;
                });
            } else {
                btn(g, "-10%", bx, y - 1, bw, 24, 1, mx, my, () -> scaleZone(d, 0.9));
                btn(g, "+10%", bx + bw + 6, y - 1, bw, 24, 1, mx, my, () -> scaleZone(d, 1.1));
                btn(g, "REDESENEAZĂ", bx + 2 * bw + 12, y - 1, bw, 24, 1, mx, my, () -> {
                    d.pts.clear();
                    d.closed = false;
                    d.dirty = true;
                    say("Marchează punctele din nou.", true);
                });
            }
        }
        y += 30;
        if (y + 14f <= formLimit) {
            Gfx.text(g, d.pts.size() + " puncte  ·  arie ~" + Math.round(Math.abs(area(d))) + " blocuri²", x, y + 8, 7.4f, P_MUTED, 0);
        }
        float by = bottom - 24;
        if (d.isNew) {
            btn(g, "SALVEAZĂ ZONA", x, by, w * 0.62f, 24, pending || d.pts.size() < 3 ? 3 : 0, mx, my, this::saveZone);
            btn(g, "ANULEAZĂ", x + w * 0.62f + 6, by, w * 0.38f - 6, 24, 1, mx, my, this::clearDrafts);
        } else {
            btn(g, "SALVEAZĂ", x, by, w * 0.5f - 3, 24, pending ? 3 : 0, mx, my, this::saveZone);
            btn(g, "ȘTERGE", x + w * 0.5f + 3, by, w * 0.5f - 3, 24, 2, mx, my, () -> confirm("Ștergi zona '" + fName.getValue().trim() + "'?", () -> {
                JsonObject o = new JsonObject();
                o.addProperty("id", d.id);
                GpsData.Zone old = findZone(d.id);
                if (old != null) prepareUndo("zone.add", zoneJson(old, false), "ștergerea zonei " + old.name);
                send("zone.del", o);
            }));
        }
    }

    private static double area(DZone d) {
        double a = 0;
        int n = d.pts.size();
        for (int i = 0, k = n - 1; i < n; k = i++) a += d.pts.get(k)[0] * d.pts.get(i)[1] - d.pts.get(i)[0] * d.pts.get(k)[1];
        return a / 2.0;
    }

    private void scaleZone(DZone d, double f) {
        if (d.pts.isEmpty()) return;
        double cx = 0;
        double cz = 0;
        for (double[] p : d.pts) {
            cx += p[0];
            cz += p[1];
        }
        cx /= d.pts.size();
        cz /= d.pts.size();
        for (double[] p : d.pts) {
            p[0] = Math.round(cx + (p[0] - cx) * f);
            p[1] = Math.round(cz + (p[1] - cz) * f);
        }
        d.dirty = true;
    }

    private static String cycleType(String cur, int dir) {
        int i = 0;
        for (int k = 0; k < GpsData.ZONE_TYPES.length; k++) if (GpsData.ZONE_TYPES[k].equals(cur)) i = k;
        i = (i + dir + GpsData.ZONE_TYPES.length) % GpsData.ZONE_TYPES.length;
        return GpsData.ZONE_TYPES[i];
    }

    private void drawIconTab(GuiGraphics g, float x, float y, float w, float bottom, int mx, int my) {
        formLimit = Float.MAX_VALUE;
        String target = dLoc != null ? "locația " + clip(fName.getValue().trim().isEmpty() ? "nouă" : fName.getValue().trim(), 8f, true, 140f)
            : dCat != null ? "categoria " + clip(fName.getValue().trim().isEmpty() ? "nouă" : fName.getValue().trim(), 8f, true, 140f) : null;
        if (target != null) Gfx.text(g, "Aplică pe: " + target, x, y + 8, 8f, Sk.WHITE, 0, true, 0f);
        else Gfx.text(g, "Alege întâi o locație sau o categorie", x, y + 8, 8f, Sk.WARN, 0, true, 0f);
        y += 16;
        fld(g, fSearch, x, y, w, 20, mx, my);
        y += 26;
        final List<String> filters = iconFilters();
        if (iconFilter >= filters.size()) iconFilter = 0;
        selector(g, "CATEGORIE ICONIȚE", filters.get(iconFilter), x, y, w, mx, my, () -> {
            iconFilter = (iconFilter - 1 + filters.size()) % filters.size();
            scrollIcon = 0;
        }, () -> {
            iconFilter = (iconFilter + 1) % filters.size();
            scrollIcon = 0;
        });
        y += 40;
        List<IconItem> shown = new ArrayList<>();
        String f = filters.get(iconFilter);
        for (IconItem it : iconItems) {
            if ("TOATE".equals(f) || ("PERSONALIZATE".equals(f) && it.custom) || f.equals(it.cat)) shown.add(it);
        }
        float tile = 48f;
        int cols = Math.max(1, (int) ((w + 6f) / (tile + 6f)));
        float listBottom = bottom - 42f;
        int rowsVis = Math.max(1, (int) ((listBottom - y) / (tile + 6f)));
        int total = shown.size() + (dLoc != null ? 1 : 0);
        int rowsTotal = (total + cols - 1) / cols;
        scrollIcon = Math.max(0, Math.min(scrollIcon, Math.max(0, rowsTotal - rowsVis)));
        for (int i = 0; i < rowsVis * cols; i++) {
            int idx = scrollIcon * cols + i;
            if (idx >= total) break;
            float tx = x + (i % cols) * (tile + 6f);
            float ty = y + (i / cols) * (tile + 6f);
            boolean implicit = dLoc != null && idx == 0;
            IconItem it = implicit ? null : shown.get(idx - (dLoc != null ? 1 : 0));
            boolean hv = Sk.in(mx, my, tx, ty, tile, tile);
            String curIcon = dLoc != null ? dLoc.iconRaw : dCat != null ? dCat.icon : "";
            boolean sel = implicit ? curIcon.isEmpty() : it.id.equals(curIcon);
            box(g, tx, ty, tile, tile, sel ? 0xFF2A1A0C : hv ? P_ROW_HI : P_ROW, sel ? VIOLET : hv ? 0xFF4A5261 : P_EDGE);
            if (implicit) {
                Gfx.text(g, "IMPLICIT", tx + tile / 2f + 2, ty + 28, 6.8f, P_MUTED, 1, true, 0.4f);
                Gfx.text(g, "(categorie)", tx + tile / 2f + 2, ty + 40, 6f, P_FAINT, 1);
            } else {
                int col = dLoc != null ? GpsData.color(dLoc.colorRaw, catColor(dLoc.cat)) : dCat != null ? GpsData.color(dCat.color, 0xFF4DA3FF) : 0xFF4DA3FF;
                GpsIcons.badge(g, it.id, tx + tile / 2f + 2, ty + 22, 13f, col, 1f, false);
                Gfx.text(g, clip(it.name, 6.4f, true, tile - 6f), tx + tile / 2f + 2, ty + tile - 8, 6.4f, it.custom ? VIOLET : P_MUTED, 1, true, 0f);
            }
            final String pickId = implicit ? "" : it.id;
            hitF(tx, ty, tile, tile, () -> applyIcon(pickId));
        }
        Gfx.text(g, shown.size() + " iconițe · biblioteca FlowCity (" + GpsIcons.BUILTIN.length + ") + personalizate", x, listBottom + 12, 6.8f, P_FAINT, 0);
        btn(g, "REÎNCARCĂ ICONIȚE DIN FIȘIER (icons.json)", x, bottom - 24, w, 24, pending ? 3 : 1, mx, my, () -> send("reload", new JsonObject()));
    }

    private void applyIcon(String id) {
        if (dLoc != null) {
            dLoc.iconRaw = id;
        } else if (dCat != null) {
            if (id.isEmpty()) return;
            dCat.icon = id;
            if (dCat.isNew) {
                // categorie noua: iconita aleasa aduce si culoarea si grupul ei (daca nu le-a ales deja adminul)
                if ("#4DA3FF".equalsIgnoreCase(dCat.color) && GpsIcons.known(id)) {
                    dCat.color = String.format("#%06X", GpsIcons.defaultColor(id, 0xFF4DA3FF) & 0xFFFFFF);
                    setField(fHex, dCat.color);
                }
                if (fGroup.getValue().trim().isEmpty() && !GpsIcons.groupOf(id).isEmpty()) setField(fGroup, GpsIcons.groupOf(id));
            }
        } else {
            say("Selectează întâi o locație sau o categorie.", false);
            return;
        }
        if (iconReturn >= 0) {
            tab = iconReturn;
            iconReturn = -1;
        }
    }

    private void drawCatList(GuiGraphics g, float x, float y, float w, float bottom, int mx, int my) {
        formLimit = Float.MAX_VALUE;
        fld(g, fSearch, x, y, w, 20, mx, my);
        float top = y + 26;
        float listBottom = bottom - 34f;
        int rows = visibleRows(top, listBottom);
        scrollCat = Math.max(0, Math.min(scrollCat, Math.max(0, catRows.size() - rows)));
        if (catRows.isEmpty()) Gfx.text(g, "Nicio categorie", x + w / 2f, top + 20, 7.4f, P_MUTED, 1);
        for (int i = 0; i < rows; i++) {
            int idx = scrollCat + i;
            if (idx >= catRows.size()) break;
            final GpsData.Cat c = catRows.get(idx);
            float ry = top + i * ROW;
            int n = 0;
            for (GpsData.Loc l : GpsData.locs) if (l.cat.equals(c.id)) n++;
            listRow(g, x, ry, w, c.color, c.name, (c.group.isEmpty() ? "fără grup" : c.group) + (c.enabled ? "" : " · ascunsă"), n + " loc.", !c.enabled, mx, my);
            GpsIcons.badge(g, c.icon, x + 13f, ry + (ROW - 2f) / 2f, 5.5f, c.color, c.enabled ? 1f : 0.4f, false);
            hitF(x, ry, w, ROW - 2, () -> loadCat(c));
        }
        Gfx.text(g, catRows.size() + " categorii", x, listBottom + 8, 6.4f, P_FAINT, 0);
        btn(g, "+ CATEGORIE NOUĂ", x, bottom - 24, w, 24, 0, mx, my, this::newCat);
    }

    private void drawCatForm(GuiGraphics g, float x, float y, float w, float bottom, int mx, int my) {
        final DCat d = dCat;
        btn(g, "< ÎNAPOI", x, y, 64, 18, 1, mx, my, this::clearDrafts);
        Gfx.text(g, d.isNew ? "CATEGORIE NOUĂ" : "EDITARE CATEGORIE", x + w, y + 12.5f, 7f, AMBER, 2, true, 0.8f);
        y += 26;
        label(g, "NUME", x, y);
        fld(g, fName, x, y + 10, w, 20, mx, my);
        y += 34;
        label(g, "GRUP (FILTRU ÎN PANOUL GPS)", x, y);
        fld(g, fGroup, x, y + 10, w, 20, mx, my);
        y += 34;
        float half = (w - 10f) / 2f;
        if (y + 34f <= formLimit) {
            label(g, "ICONIȚĂ", x, y);
            GpsIcons.badge(g, d.icon, x + 14, y + 22, 10f, GpsData.color(d.color, 0xFF4DA3FF), 1f, false);
            btn(g, "SCHIMBĂ", x + 32, y + 10, half - 32, 24, 1, mx, my, () -> {
                iconReturn = T_CAT;
                tab = T_ICON;
                scrollIcon = 0;
            });
        }
        y += 42;
        label(g, "CULOARE", x, y);
        float used = swatches(g, x, y + 10, w, d.color, false, mx, my, h -> {
            d.color = h;
            setField(fHex, h);
        });
        y += 10 + used + 2;
        fld(g, fHex, x, y, half, 20, mx, my);
        y += 32;
        toggle(g, "Afișată pe hartă și în listă", x, y, w, d.enabled, mx, my, () -> d.enabled = !d.enabled);
        float by = bottom - 24;
        if (d.isNew) {
            btn(g, "ADAUGĂ CATEGORIA", x, by, w * 0.62f, 24, pending ? 3 : 0, mx, my, this::saveCat);
            btn(g, "ANULEAZĂ", x + w * 0.62f + 6, by, w * 0.38f - 6, 24, 1, mx, my, this::clearDrafts);
        } else {
            btn(g, "SALVEAZĂ", x, by, w * 0.5f - 3, 24, pending ? 3 : 0, mx, my, this::saveCat);
            btn(g, "ȘTERGE", x + w * 0.5f + 3, by, w * 0.5f - 3, 24, 2, mx, my, () -> confirm("Ștergi categoria '" + fName.getValue().trim() + "'? (doar dacă nu are locații)", () -> {
                JsonObject o = new JsonObject();
                o.addProperty("id", d.id);
                send("cat.del", o);
            }));
        }
    }

    private void drawLayerTab(GuiGraphics g, float x, float y, float w, float bottom, int mx, int my) {
        formLimit = Float.MAX_VALUE;
        Gfx.text(g, "STRATURI HARTĂ", x, y + 8, 6.6f, AMBER, 0, true, 1.2f);
        y += 16;
        float half = (w - 8f) / 2f;
        for (int i = 0; i < GpsScreen.LAYERS.length; i++) {
            final String id = GpsScreen.LAYERS[i][0];
            float tx = x + (i % 2) * (half + 8f);
            float ty = y + (i / 2) * 26f;
            toggle(g, GpsScreen.LAYERS[i][1], tx, ty, half, GpsPrefs.layerOn(id), mx, my, () -> GpsPrefs.toggleLayer(id));
        }
        y += ((GpsScreen.LAYERS.length + 1) / 2) * 26f + 8f;
        toggle(g, "Grilă pe hartă (G)", x, y, half, GpsPrefs.grid, mx, my, () -> GpsPrefs.grid = !GpsPrefs.grid);
        toggle(g, "Arată dezactivatele", x + half + 8f, y, half, GpsPrefs.showDisabled, mx, my, () -> GpsPrefs.showDisabled = !GpsPrefs.showDisabled);
        y += 36;
        Gfx.text(g, "SETĂRI HARTĂ (pentru toți jucătorii)", x, y + 8, 6.6f, AMBER, 0, true, 1.2f);
        y += 18;
        Gfx.text(g, "Distanță de sosire: " + Math.round(GpsData.arrive) + " blocuri", x, y + 15, 8.2f, Sk.WHITE, 0, true, 0f);
        btn(g, "-", x + w - 66, y, 30, 22, 1, mx, my, () -> sendSetting("arrive", Math.max(2, GpsData.arrive - 2)));
        btn(g, "+", x + w - 30, y, 30, 22, 1, mx, my, () -> sendSetting("arrive", Math.min(100, GpsData.arrive + 2)));
        y += 28;
        Gfx.text(g, "Zoom implicit: " + String.format("%.1f", GpsData.defaultZoom), x, y + 15, 8.2f, Sk.WHITE, 0, true, 0f);
        btn(g, "-", x + w - 66, y, 30, 22, 1, mx, my, () -> sendSetting("zoom", Math.max(0.2, Math.round((GpsData.defaultZoom - 0.2) * 10.0) / 10.0)));
        btn(g, "+", x + w - 30, y, 30, 22, 1, mx, my, () -> sendSetting("zoom", Math.min(6, Math.round((GpsData.defaultZoom + 0.2) * 10.0) / 10.0)));
        y += 28;
        toggle(g, "Zone RP vizibile implicit", x, y, w, GpsData.showZonesDefault, mx, my, () -> {
            JsonObject o = new JsonObject();
            o.addProperty("showZones", !GpsData.showZonesDefault);
            send("settings.set", o);
        });
        y += 30;
        Gfx.text(g, "Datele se salvează pe server în plugins/FlowCityBridge/gps/ (cu backup automat).", x, y + 8, 6.6f, P_FAINT, 0);
        btn(g, "REÎNCARCĂ DIN FIȘIERE", x, bottom - 24, w, 24, pending ? 3 : 1, mx, my, () -> send("reload", new JsonObject()));
    }

    // ------------------------------------------------------------------ confirmare


    private void drawModal(GuiGraphics g, int mx, int my) {
        if (modalText == null) return;
        g.fill(0, 0, width, height, 0xB0000000);
        hitF(0, 0, width, height, () -> {});
        float w = 300f;
        float h = 96f;
        float x = (width - w) / 2f;
        float y = (height - h) / 2f;
        box(g, x, y, w, h, 0xFA07080A, P_BOX_EDGE);
        Gfx.rrect(g, x, y, w, 2f, 0, P_RED);
        Gfx.text(g, "CONFIRMARE", x + 14, y + 20, 7.4f, P_RED, 0, true, 1.2f);
        Gfx.text(g, clip(modalText, 8f, true, w - 28f), x + 14, y + 42, 8f, Sk.WHITE, 0, true, 0f);
        btn(g, "ANULEAZĂ", x + 14, y + h - 34, 110, 22, 1, mx, my, () -> {
            modalText = null;
            modalYes = null;
        });
        btn(g, modalYesLabel, x + w - 134, y + h - 34, 120, 22, 2, mx, my, () -> {
            Runnable r = modalYes;
            modalText = null;
            modalYes = null;
            if (r != null) r.run();
        });
    }
}
