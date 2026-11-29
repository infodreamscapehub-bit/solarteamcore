package ro.solarstudios.flowcity.radio;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;
import ro.solarstudios.flowcity.client.ui.FScreen;
import ro.solarstudios.flowcity.client.ui.FUi;
import ro.solarstudios.flowcity.client.ui.FlowSounds;
import ro.solarstudios.flowcity.client.ui.Gfx;
import ro.solarstudios.flowcity.compat.GuiGraphics;
import ro.solarstudios.flowcity.module.JsonClientModule;

/**
 * Statia ca aparat: un walkie-talkie desenat procedural (fara texturi), lipit in dreapta, cu tastatura numerica cu click, ecran LCD,
 * butoane (pornit, canal +/-, volum, scan, mesaj, lista) si lista de statii cu favorite. Fiecare actiune merge la server (serie, drept,
 * statie existenta se valideaza acolo); ecranul doar arata starea primita. Apasarea PTT nu poate fi declansata din mod (cheia e a
 * Plasmo Voice): indicatorul TX arata ce zice serverul, iar butonul MSG trimite text pe statie.
 */
final class RadioDeviceScreen extends FScreen {
    private static final int W = 236;
    private static final int H = 470;
    private static final int AMBER = 0xFFFFB84A;
    private static final int AMBER_DIM = 0xFF7A5A22;
    private static final int LCD_BG = 0xFF14110A;
    private static final int LCD_BG2 = 0xFF1D180D;
    private static final int RED = 0xFFFF5A4D;
    private static final int GREEN = 0xFF4CD08A;

    private static final int M_MAIN = 0;
    private static final int M_PASS = 1;
    private static final int M_LIST = 2;
    private static final int M_MSG = 3;
    private static final String[] LTABS = {"FAV", "ALE MELE", "OFICIALE", "PUBLICE"};

    private int mode = M_MAIN;
    private String buf = "";
    private String passBuf = "";
    private String msgBuf = "";
    private String pendFreq = "";
    private long pendId = -1;
    private boolean connectPending;
    private String fb = "";
    private boolean fbErr;
    private long fbUntil;
    private int listTab;
    private int listScroll;
    private boolean scan;
    private long scanNext;
    private int ticks;
    private long lastActive = Long.MIN_VALUE;
    private final Map<String, Long> pressAt = new HashMap<>();
    private final Set<Long> favs = new HashSet<>();
    private int vol = 7;

    RadioDeviceScreen() {
        super("Stație", W, H);
        loadPrefs();
    }

    @Override
    protected boolean dockRight() {
        return true;
    }

    // ------------------------------------------------------------------ preferinte locale (volum UI, favorite)

    private static File prefsFile() {
        return new File(Minecraft.getInstance().gameDirectory, "config/flowcity_radio.properties");
    }

    private void loadPrefs() {
        File f = prefsFile();
        if (!f.isFile()) return;
        try (FileInputStream in = new FileInputStream(f)) {
            Properties p = new Properties();
            p.load(in);
            vol = Math.max(0, Math.min(10, Integer.parseInt(p.getProperty("vol", "7").trim())));
            for (String s : p.getProperty("fav", "").split(",")) {
                if (!s.trim().isEmpty()) favs.add(Long.parseLong(s.trim()));
            }
        } catch (Exception ex) {
            // fisier lipsa sau stricat: raman valorile implicite
        }
    }

    private void savePrefs() {
        try {
            File f = prefsFile();
            if (f.getParentFile() != null) f.getParentFile().mkdirs();
            Properties p = new Properties();
            p.setProperty("vol", Integer.toString(vol));
            StringBuilder sb = new StringBuilder();
            for (Long id : favs) sb.append(sb.length() > 0 ? "," : "").append(id);
            p.setProperty("fav", sb.toString());
            try (FileOutputStream out = new FileOutputStream(f)) {
                p.store(out, "FlowCity statie");
            }
        } catch (Exception ex) {
            // preferinte optionale: nu blocam ecranul
        }
    }

    // ------------------------------------------------------------------ stare

    private static JsonArray arr(JsonObject o, String k) {
        return o != null && o.has(k) && o.get(k).isJsonArray() ? o.getAsJsonArray(k) : new JsonArray();
    }

    private static String s(JsonObject o, String k) {
        return JsonClientModule.str(o, k, "");
    }

    private JsonObject st() {
        return RadioClient.state;
    }

    private boolean hasRadio() {
        return JsonClientModule.bool(st(), "radio", false);
    }

    private boolean powered() {
        return hasRadio() && JsonClientModule.bool(st(), "power", false);
    }

    private JsonObject active() {
        JsonObject st = st();
        return st.has("active") && st.get("active").isJsonObject() ? st.getAsJsonObject("active") : null;
    }

    private List<JsonObject> list(String key) {
        List<JsonObject> out = new ArrayList<>();
        for (JsonElement e : arr(st(), key)) if (e.isJsonObject()) out.add(e.getAsJsonObject());
        return out;
    }

    private boolean isMember(long id) {
        for (JsonObject o : list("mine")) if (JsonClientModule.num(o, "id", -1) == id) return true;
        for (JsonObject o : list("official")) if (JsonClientModule.num(o, "id", -1) == id && !JsonClientModule.bool(o, "locked", false)) return true;
        return false;
    }

    /** Aceeasi ordine ca la serverul "cycle": statiile mele + oficiale permise, sortate dupa id. */
    private List<Long> cycleIds() {
        Set<Long> ids = new java.util.TreeSet<>();
        for (JsonObject o : list("mine")) ids.add((long) JsonClientModule.num(o, "id", -1));
        for (JsonObject o : list("official")) if (!JsonClientModule.bool(o, "locked", false)) ids.add((long) JsonClientModule.num(o, "id", -1));
        return new ArrayList<>(ids);
    }

    private List<JsonObject> listRows() {
        List<JsonObject> out = new ArrayList<>();
        if (listTab == 0) {
            Set<Long> seen = new HashSet<>();
            for (String k : new String[] {"mine", "official", "public"}) {
                for (JsonObject o : list(k)) {
                    long id = (long) JsonClientModule.num(o, "id", -1);
                    if (favs.contains(id) && seen.add(id)) out.add(o);
                }
            }
        } else {
            for (JsonObject o : list(listTab == 1 ? "mine" : listTab == 2 ? "official" : "public")) out.add(o);
        }
        out.sort(Comparator.comparingDouble(o -> JsonClientModule.num(o, "id", 0)));
        return out;
    }

    // ------------------------------------------------------------------ feedback, sunete

    private void say(String text, boolean err) {
        fb = text;
        fbErr = err;
        fbUntil = System.currentTimeMillis() + 3500;
    }

    private void beep(float pitch) {
        if (vol <= 0) return;
        FlowSounds.play("notify", 0.05f * vol, pitch);
    }

    private void okSound() {
        if (vol > 0) FlowSounds.play("message", 0.05f * vol);
    }

    private void errSound() {
        if (vol > 0) FlowSounds.play("alert", 0.045f * vol);
    }

    /** Raspunsul serverului la ultima actiune (apelat din RadioClient). */
    void result(boolean ok, String msg) {
        if (!msg.isEmpty()) say(msg, !ok);
        if (ok) {
            okSound();
            if (connectPending) {
                buf = "";
                passBuf = "";
                pendFreq = "";
                pendId = -1;
                if (mode == M_PASS) mode = M_MAIN;
            }
            if (mode == M_MSG) msgBuf = "";
        } else {
            errSound();
            if (connectPending && msg.startsWith("Parolă necesară")) {
                mode = M_PASS;
                passBuf = "";
            }
        }
        connectPending = false;
    }

    // ------------------------------------------------------------------ logica butoanelor

    private void press(String id) {
        pressAt.put(id, System.currentTimeMillis());
    }

    private void stopScan() {
        scan = false;
    }

    private void addDigit(char c) {
        if (mode == M_PASS) {
            if (passBuf.length() < 16) passBuf += c;
        } else if (mode == M_MSG) {
            if (msgBuf.length() < 120) msgBuf += c;
        } else {
            if (mode == M_LIST) mode = M_MAIN;
            int dot = buf.indexOf('.');
            if (dot < 0 ? buf.length() < 4 : buf.length() - dot <= 1) buf += c;
        }
    }

    private void addDot() {
        if (mode == M_PASS) {
            if (passBuf.length() < 16) passBuf += '.';
        } else if (mode == M_MSG) {
            if (msgBuf.length() < 120) msgBuf += '.';
        } else if (!buf.isEmpty() && buf.indexOf('.') < 0) {
            buf += '.';
        }
    }

    private void back() {
        if (mode == M_PASS) {
            if (!passBuf.isEmpty()) passBuf = passBuf.substring(0, passBuf.length() - 1);
            else mode = M_MAIN;
        } else if (mode == M_MSG) {
            if (!msgBuf.isEmpty()) msgBuf = msgBuf.substring(0, msgBuf.length() - 1);
            else mode = M_MAIN;
        } else if (!buf.isEmpty()) {
            buf = buf.substring(0, buf.length() - 1);
        }
    }

    private void enter() {
        if (!hasRadio()) {
            say("NU AI STAȚIE", true);
            errSound();
            return;
        }
        if (mode == M_MSG) {
            String t = msgBuf.trim();
            if (t.isEmpty()) return;
            JsonObject o = new JsonObject();
            o.addProperty("text", t);
            RadioClient.act("say", o);
            return;
        }
        JsonObject o = new JsonObject();
        if (mode == M_PASS) {
            o.addProperty("pass", passBuf);
            if (pendId >= 0) {
                o.addProperty("id", pendId);
                connectPending = true;
                RadioClient.act("join", o);
            } else {
                o.addProperty("freq", pendFreq);
                connectPending = true;
                RadioClient.act("joinfreq", o);
            }
            return;
        }
        String f = buf.endsWith(".") ? buf.substring(0, buf.length() - 1) : buf;
        if (f.isEmpty()) {
            say("INTRODU FRECVENȚA", true);
            errSound();
            return;
        }
        pendFreq = f;
        pendId = -1;
        o.addProperty("freq", f);
        o.addProperty("pass", "");
        connectPending = true;
        RadioClient.act("joinfreq", o);
    }

    private void pickStation(JsonObject r) {
        long id = (long) JsonClientModule.num(r, "id", -1);
        String name = s(r, "name");
        boolean member = isMember(id);
        if (member) {
            JsonObject o = new JsonObject();
            o.addProperty("id", id);
            RadioClient.act("tune", o);
            mode = M_MAIN;
            return;
        }
        if ("PRIVATE".equals(s(r, "type")) && !JsonClientModule.bool(r, "invited", false)) {
            say("ACCES INTERZIS — " + name, true);
            errSound();
            return;
        }
        pendId = id;
        pendFreq = s(r, "freq");
        JsonObject o = new JsonObject();
        o.addProperty("id", id);
        o.addProperty("pass", "");
        connectPending = true;
        RadioClient.act("join", o);
    }

    private void togglePower() {
        JsonObject o = new JsonObject();
        o.addProperty("on", !powered());
        RadioClient.act("power", o);
    }

    private void cycle(int dir) {
        JsonObject o = new JsonObject();
        o.addProperty("dir", dir);
        RadioClient.act("cycle", o);
    }

    private void changeVol(int d) {
        vol = Math.max(0, Math.min(10, vol + d));
        savePrefs();
        say("VOLUM " + vol + "/10", false);
        beep(0.8f + vol * 0.1f);
    }

    private void openManager() {
        RadioClient.act("refresh");
        Minecraft.getInstance().setScreen(new RadioScreen());
    }

    // ------------------------------------------------------------------ tick

    @Override
    public void tick() {
        super.tick();
        if (++ticks % 40 == 0) RadioClient.act("refresh");
        JsonObject a = active();
        long id = a == null ? -1 : (long) JsonClientModule.num(a, "id", -1);
        if (id != lastActive) {
            if (lastActive != Long.MIN_VALUE && a != null && powered()) {
                List<Long> ids = cycleIds();
                int pos = ids.indexOf(id);
                String ch = pos >= 0 ? String.format("%02d", pos + 1) : "--";
                say("CANAL " + ch + " — " + s(a, "name"), false);
            }
            lastActive = id;
        }
        if (scan) {
            if (!powered()) {
                scan = false;
            } else if (a != null && a.has("talking") && a.get("talking").isJsonArray() && a.getAsJsonArray("talking").size() > 0) {
                scan = false;
                say("SCAN OPRIT — ACTIVITATE", false);
            } else if (System.currentTimeMillis() >= scanNext) {
                scanNext = System.currentTimeMillis() + 1500;
                JsonObject o = new JsonObject();
                o.addProperty("dir", 1);
                RadioClient.act("cycle", o);
            }
        }
    }

    // ------------------------------------------------------------------ desen

    /** Buton cu hover si apasare animata; actiunea se inregistreaza ca zona de click. */
    private void key(GuiGraphics g, String id, String label, String icon, float x, float y, float w, float h, int style, boolean lit, int mx, int my, Runnable action) {
        boolean over = inr(mx, my, x, y, w, h);
        float hv = FUi.hot("rd-" + id, over);
        Long at = pressAt.get(id);
        boolean down = at != null && System.currentTimeMillis() - at < 160;
        float dy = down ? 1.5f : 0f;
        int top;
        int bot;
        int fg;
        if (style == 1) { top = 0xFF2F8F5E; bot = 0xFF1F6A44; fg = 0xFFEFFFF6; }
        else if (style == 2) { top = 0xFF9A3A33; bot = 0xFF6D2420; fg = 0xFFFFEDEA; }
        else if (style == 3) { top = 0xFF3A3322; bot = 0xFF262013; fg = AMBER; }
        else { top = 0xFF3A3F48; bot = 0xFF292D34; fg = 0xFFE4E8EE; }
        top = Gfx.mixArgb(top, 0xFFFFFFFF, 0.10f * hv);
        bot = Gfx.mixArgb(bot, 0xFFFFFFFF, 0.07f * hv);
        if (down) {
            top = Gfx.mixArgb(top, 0xFF000000, 0.25f);
            bot = Gfx.mixArgb(bot, 0xFF000000, 0.25f);
        }
        Gfx.rrect(g, x, y + 2, w, h, 6, 0xAA05060A);
        Gfx.rrect(g, x, y + dy, w, h, 6, top, bot);
        if (lit) Gfx.rrect(g, x + 1, y + dy + 1, w - 2, 1.5f, 1, Gfx.fade(AMBER, 0.9f));
        float cy = y + dy + h / 2f;
        if (icon != null && (label == null || label.isEmpty())) {
            FUi.icon(g, icon, x + w / 2f, cy, Math.min(h * 0.55f, 14f), fg);
        } else if (label != null) {
            Gfx.text(g, label, x + w / 2f, mid(y + dy, h, 6.6f), 6.6f, fg, 1, true, 0.3f);
        }
        hit((int) x, (int) y, (int) w, (int) h, () -> {
            press(id);
            if (!id.equals("scan")) stopScan();
            action.run();
        });
    }

    private void keypadKey(GuiGraphics g, String lab, float x, float y, int mx, int my) {
        String id = "k" + lab;
        boolean over = inr(mx, my, x, y, 52, 30);
        float hv = FUi.hot("rd-" + id, over);
        Long at = pressAt.get(id);
        boolean down = at != null && System.currentTimeMillis() - at < 160;
        float dy = down ? 1.5f : 0f;
        boolean special = lab.equals("#") || lab.equals("*");
        int top = special ? (lab.equals("#") ? 0xFF2F8F5E : 0xFF3A3322) : 0xFF30343C;
        int bot = special ? (lab.equals("#") ? 0xFF1F6A44 : 0xFF262013) : 0xFF22262C;
        top = Gfx.mixArgb(top, 0xFFFFFFFF, 0.12f * hv);
        bot = Gfx.mixArgb(bot, 0xFFFFFFFF, 0.08f * hv);
        if (down) {
            top = Gfx.mixArgb(top, 0xFF000000, 0.28f);
            bot = Gfx.mixArgb(bot, 0xFF000000, 0.28f);
        }
        Gfx.rrect(g, x, y + 2, 52, 30, 8, 0xAA05060A);
        Gfx.rrect(g, x, y + dy, 52, 30, 8, top, bot);
        Gfx.rrect(g, x + 4, y + dy + 1, 44, 1.5f, 1, Gfx.fade(0xFFFFFFFF, 0.10f));
        int fg = lab.equals("#") ? 0xFFEFFFF6 : (lab.equals("*") ? AMBER : 0xFFEDEFF3);
        Gfx.text(g, lab, x + 26, mid(y + dy, 30, 12f), 12f, fg, 1, true, 0f);
        if (lab.equals("#")) Gfx.text(g, "CONECT", x + 26, y + dy + 27, 4.8f, Gfx.fade(fg, 0.7f), 1, true, 0.4f);
        else if (lab.equals("*")) Gfx.text(g, "PUNCT", x + 26, y + dy + 27, 4.8f, Gfx.fade(fg, 0.7f), 1, true, 0.4f);
        hit((int) x, (int) y, 52, 30, () -> {
            press(id);
            stopScan();
            beep(0.9f + "0123456789*#".indexOf(lab) * 0.06f);
            if (lab.equals("#")) enter();
            else if (lab.equals("*")) addDot();
            else addDigit(lab.charAt(0));
        });
    }

    @Override
    protected void paint(GuiGraphics g, int mx, int my) {
        // antena
        Gfx.rrect(g, 187, 2, 9, 44, 4, 0xFF2A2D33, 0xFF16181C);
        Gfx.rrect(g, 189, 4, 2.5f, 38, 1, Gfx.fade(0xFFFFFFFF, 0.12f));
        // corp
        Gfx.rrect(g, 12, 32, 212, 436, 17, 0xFF0A0B0E);
        Gfx.rrect(g, 13, 33, 210, 434, 16, 0xFF3B4048, 0xFF1D2025);
        Gfx.rrect(g, 15, 35, 206, 430, 14, 0xFF2A2D33, 0xFF181A1E);
        drawTop(g, mx, my);
        drawLcd(g, mx, my);
        drawButtons(g, mx, my);
        drawKeypad(g, mx, my);
        drawBottom(g, mx, my);
        // difuzor
        for (int i = 0; i < 5; i++) Gfx.rrect(g, 56, 438 + i * 5.5f, 124, 2.4f, 1.2f, 0xFF0C0D10, 0xFF1B1D22);
        drawToast(g);
    }

    private void drawToast(GuiGraphics g) {
        // mesajele serverului apar pe LCD; toast-ul FScreen ramane pentru erori fara LCD
    }

    private void drawTop(GuiGraphics g, int mx, int my) {
        JsonObject a = active();
        boolean tx = powered() && RadioClient.ownTalking();
        boolean rx = powered() && !tx && a != null && a.has("talking") && a.get("talking").isJsonArray() && a.getAsJsonArray("talking").size() > 0;
        led(g, 34, 56, tx ? RED : 0xFF3A1A18, tx);
        led(g, 50, 56, rx ? GREEN : 0xFF14301F, rx);
        Gfx.text(g, "FLOWCITY", 112, 59.5f, 7.4f, 0xFFB9BFCA, 1, true, 2.2f);
        // buton volum (rotativ): stanga scade, dreapta creste
        float cx = 198;
        float cy = 56;
        boolean over = inr(mx, my, cx - 13, cy - 13, 26, 26);
        float hv = FUi.hot("rd-vol", over);
        Gfx.disc(g, cx, cy, 13, 0xFF0A0B0E);
        Gfx.disc(g, cx, cy, 11.5f, Gfx.mixArgb(0xFF4A4F58, 0xFF6A707B, hv), 0xFF22252A, 0, 0);
        double ang = Math.toRadians(135 + vol * 27);
        Gfx.line(g, cx, cy, cx + (float) Math.cos(ang) * 8.5f, cy + (float) Math.sin(ang) * 8.5f, 1.6f, AMBER);
        hit((int) cx - 13, (int) cy - 13, 26, 26, () -> {
            press("vol");
            stopScan();
            changeVol(lastMx >= 198 ? 1 : -1);
        });
    }

    private int lastMx;

    private static void led(GuiGraphics g, float cx, float cy, int color, boolean on) {
        if (on) Gfx.disc(g, cx, cy, 7, Gfx.fade(color, 0.30f));
        Gfx.disc(g, cx, cy, 4.4f, 0xFF0A0B0E);
        Gfx.disc(g, cx, cy, 3.4f, color);
    }

    private void drawLcd(GuiGraphics g, int mx, int my) {
        lastMx = mx;
        final float x = 26;
        final float y = 74;
        final float w = 184;
        final float h = 108;
        Gfx.rrect(g, x - 3, y - 3, w + 6, h + 6, 9, 0xFF08090B, 0xFF2C3037);
        Gfx.rrect(g, x, y, w, h, 7, LCD_BG, LCD_BG2);
        boolean on = powered();
        int fg = on ? AMBER : AMBER_DIM;
        JsonObject a = active();
        // bara de stare
        Gfx.disc(g, x + 10, y + 11, 3, on ? GREEN : 0xFF5A3A36);
        Gfx.text(g, on ? "ON" : "OFF", x + 17, y + 14, 6.2f, fg, 0, true, 0.8f);
        boolean tx = on && RadioClient.ownTalking();
        boolean rx = on && !tx && a != null && a.has("talking") && a.get("talking").isJsonArray() && a.getAsJsonArray("talking").size() > 0;
        Gfx.text(g, tx ? "TX" : rx ? "RX" : "", x + 62, y + 14, 6.4f, tx ? RED : GREEN, 0, true, 0.8f);
        int bars = !on || a == null ? 0 : (JsonClientModule.bool(st(), "voice", false) ? 4 : 2);
        for (int i = 0; i < 4; i++) {
            float bh = 3 + i * 2.5f;
            Gfx.rrect(g, x + w - 30 + i * 6, y + 15 - bh, 4, bh, 1, i < bars ? fg : Gfx.fade(AMBER_DIM, 0.5f));
        }
        Gfx.rrect(g, x + 6, y + 20, w - 12, 1, 0, Gfx.fade(AMBER_DIM, 0.55f));
        if (mode == M_LIST) {
            drawList(g, x, y, w, h, mx, my);
            return;
        }
        if (!hasRadio()) {
            Gfx.text(g, "FĂRĂ STAȚIE", x + w / 2f, y + 60, 11f, AMBER_DIM, 1, true, 1f);
            Gfx.text(g, "Ține o stație portabilă la tine.", x + w / 2f, y + 78, 6.2f, AMBER_DIM, 1);
            return;
        }
        if (mode == M_PASS) {
            Gfx.text(g, "PAROLĂ NECESARĂ", x + w / 2f, y + 38, 8f, AMBER, 1, true, 1f);
            Gfx.text(g, (pendId >= 0 ? pendFreq : pendFreq) + " MHz", x + w / 2f, y + 52, 6.6f, AMBER_DIM, 1, true, 0f);
            StringBuilder m = new StringBuilder();
            for (int i = 0; i < passBuf.length(); i++) m.append("• ");
            boolean caret = (System.currentTimeMillis() / 500) % 2 == 0;
            Gfx.text(g, m + (caret ? "|" : " "), x + w / 2f, y + 76, 11f, AMBER, 1, true, 0f);
            Gfx.text(g, "# conectează · ȘTERGE corectează", x + w / 2f, y + 98, 6f, AMBER_DIM, 1);
            return;
        }
        if (mode == M_MSG) {
            Gfx.text(g, "MESAJ PE STAȚIE", x + 8, y + 33, 6.8f, AMBER, 0, true, 1f);
            String shown = msgBuf + ((System.currentTimeMillis() / 500) % 2 == 0 ? "|" : " ");
            while (shown.length() > 1 && Gfx.width(shown, 7.4f, false) > w - 16) shown = shown.substring(1);
            Gfx.text(g, shown, x + 8, y + 56, 7.4f, AMBER, 0);
            Gfx.text(g, "scrie, Enter / # trimite · ȘTERGE", x + 8, y + 92, 6f, AMBER_DIM, 0);
            if (!fb.isEmpty() && System.currentTimeMillis() < fbUntil) Gfx.text(g, clip(fb, w - 16, 6.6f, true), x + 8, y + 76, 6.6f, fbErr ? RED : GREEN, 0, true, 0f);
            return;
        }
        // frecventa mare / tastata
        boolean typing = !buf.isEmpty();
        String big;
        if (typing) {
            big = buf + ((System.currentTimeMillis() / 500) % 2 == 0 ? "|" : " ");
        } else {
            big = a == null ? "---.-" : s(a, "freq");
        }
        Gfx.text(g, big, x + 10, y + 56, 24f, typing ? 0xFFFFD27A : fg, 0, true, 0f);
        Gfx.text(g, "MHz", x + w - 8, y + 56, 7f, AMBER_DIM, 2, true, 0.6f);
        if (a != null) {
            List<Long> ids = cycleIds();
            int pos = ids.indexOf((long) JsonClientModule.num(a, "id", -1));
            String ch = pos >= 0 ? "CH " + String.format("%02d", pos + 1) + "/" + String.format("%02d", ids.size()) : "CH --";
            Gfx.text(g, clip(s(a, "name"), w - 70, 8f, true), x + 10, y + 72, 8f, fg, 0, true, 0f);
            Gfx.text(g, ch, x + w - 8, y + 72, 6.6f, fg, 2, true, 0.6f);
            StringBuilder who = new StringBuilder();
            if (a.has("talking") && a.get("talking").isJsonArray()) {
                for (JsonElement n : a.getAsJsonArray("talking")) who.append(who.length() > 0 ? ", " : "").append(n.getAsString());
            }
            int inCh = JsonClientModule.integer(a, "tunedCount", 0);
            if (who.length() > 0) Gfx.text(g, clip("VORBEȘTE: " + who, w - 16, 6.4f, false), x + 10, y + 86, 6.4f, GREEN, 0);
            else Gfx.text(g, inCh + " în canal" + (scan ? " · SCAN" : ""), x + 10, y + 86, 6.4f, AMBER_DIM, 0);
        } else {
            Gfx.text(g, on ? "NECONECTAT" : "STAȚIE OPRITĂ", x + 10, y + 72, 8f, AMBER_DIM, 0, true, 0f);
            Gfx.text(g, on ? "Tastează o frecvență și apasă #" : "Apasă PORNIT", x + 10, y + 86, 6.2f, AMBER_DIM, 0);
        }
        if (!fb.isEmpty() && System.currentTimeMillis() < fbUntil) {
            Gfx.text(g, clip(fb, w - 16, 6.8f, true), x + w / 2f, y + 101, 6.8f, fbErr ? RED : GREEN, 1, true, 0f);
        }
    }

    private void drawList(GuiGraphics g, float x, float y, float w, float h, int mx, int my) {
        float tx = x + 5;
        for (int i = 0; i < LTABS.length; i++) {
            float tw = Gfx.width(LTABS[i], 5.6f, true) + 10;
            boolean sel = i == listTab;
            int idx = i;
            Gfx.rrect(g, tx, y + 24, tw, 12, 4, sel ? AMBER : Gfx.fade(AMBER_DIM, 0.35f));
            Gfx.text(g, LTABS[i], tx + tw / 2f, y + 32.5f, 5.6f, sel ? LCD_BG : AMBER, 1, true, 0.3f);
            hit((int) tx, (int) y + 24, (int) tw, 12, () -> {
                listTab = idx;
                listScroll = 0;
                beep(1.4f);
            });
            tx += tw + 3;
        }
        List<JsonObject> rows = listRows();
        int per = 4;
        listScroll = Math.max(0, Math.min(listScroll, Math.max(0, rows.size() - per)));
        if (rows.isEmpty()) {
            Gfx.text(g, listTab == 0 ? "Nicio favorită" : "Nicio stație", x + w / 2f, y + 72, 7f, AMBER_DIM, 1, true, 0f);
        }
        for (int i = 0; i < per && listScroll + i < rows.size(); i++) {
            JsonObject r = rows.get(listScroll + i);
            long id = (long) JsonClientModule.num(r, "id", -1);
            float ry = y + 40 + i * 16;
            boolean over = inr(mx, my, x + 4, ry, w - 8, 15);
            float hv = FUi.hot("rd-r" + id, over);
            boolean cur = a0() == id;
            Gfx.rrect(g, x + 4, ry, w - 8, 15, 4, Gfx.fade(AMBER, 0.06f + 0.16f * hv + (cur ? 0.14f : 0f)));
            boolean member = isMember(id);
            boolean lock = !member && ("PRIVATE".equals(s(r, "type")) || JsonClientModule.bool(r, "locked", false));
            if (lock) FUi.icon(g, "lock", x + 13, ry + 7.5f, 8, "PRIVATE".equals(s(r, "type")) ? RED : AMBER);
            Gfx.text(g, clip(s(r, "name"), w - 78, 6.8f, true), x + 22, ry + 10.4f, 6.8f, lock ? AMBER_DIM : AMBER, 0, true, 0f);
            Gfx.text(g, s(r, "freq"), x + w - 24, ry + 10.4f, 6.2f, AMBER_DIM, 2, true, 0f);
            hit((int) x + 4, (int) ry, (int) w - 30, 15, () -> pickStation(r));
            boolean fav = favs.contains(id);
            FUi.icon(g, fav ? "star" : "star-line", x + w - 13, ry + 7.5f, 8, fav ? 0xFFFFD27A : AMBER_DIM);
            hit((int) (x + w - 22), (int) ry, 18, 15, () -> {
                if (!favs.add(id)) favs.remove(id);
                savePrefs();
                beep(1.6f);
            });
        }
        if (!fb.isEmpty() && System.currentTimeMillis() < fbUntil) {
            Gfx.text(g, clip(fb, w - 16, 6.4f, true), x + w / 2f, y + h - 3, 6.4f, fbErr ? RED : GREEN, 1, true, 0f);
        }
    }

    private long a0() {
        JsonObject a = active();
        return a == null ? -1 : (long) JsonClientModule.num(a, "id", -1);
    }

    private void drawButtons(GuiGraphics g, int mx, int my) {
        boolean on = powered();
        float[] xs = {26, 74, 122, 170};
        key(g, "pwr", on ? "OPRIT" : "PORNIT", null, xs[0], 192, 40, 24, on ? 2 : 1, false, mx, my, () -> {
            beep(on ? 0.9f : 1.7f);
            togglePower();
        });
        key(g, "chm", "CH-", null, xs[1], 192, 40, 24, 0, false, mx, my, () -> {
            beep(1.3f);
            cycle(-1);
        });
        key(g, "chp", "CH+", null, xs[2], 192, 40, 24, 0, false, mx, my, () -> {
            beep(1.7f);
            cycle(1);
        });
        key(g, "lst", "LISTĂ", null, xs[3], 192, 40, 24, 3, mode == M_LIST, mx, my, () -> {
            beep(1.5f);
            mode = mode == M_LIST ? M_MAIN : M_LIST;
            if (mode == M_LIST) RadioClient.act("refresh");
        });
        key(g, "vlm", "VOL-", null, xs[0], 222, 40, 24, 0, false, mx, my, () -> changeVol(-1));
        key(g, "vlp", "VOL+", null, xs[1], 222, 40, 24, 0, false, mx, my, () -> changeVol(1));
        key(g, "scan", "SCAN", null, xs[2], 222, 40, 24, 3, scan, mx, my, () -> {
            if (!powered()) {
                say("PORNEȘTE STAȚIA", true);
                errSound();
                return;
            }
            scan = !scan;
            scanNext = 0;
            say(scan ? "SCAN PORNIT" : "SCAN OPRIT", false);
            beep(scan ? 1.8f : 1.1f);
        });
        key(g, "msg", "MSG", null, xs[3], 222, 40, 24, 3, mode == M_MSG, mx, my, () -> {
            beep(1.5f);
            mode = mode == M_MSG ? M_MAIN : M_MSG;
        });
    }

    private void drawKeypad(GuiGraphics g, int mx, int my) {
        String[][] rows = {{"1", "2", "3"}, {"4", "5", "6"}, {"7", "8", "9"}, {"*", "0", "#"}};
        for (int r = 0; r < 4; r++) {
            for (int c = 0; c < 3; c++) keypadKey(g, rows[r][c], 26 + c * 66, 256 + r * 36, mx, my);
        }
    }

    private void drawBottom(GuiGraphics g, int mx, int my) {
        key(g, "del", "ȘTERGE", null, 26, 404, 56, 24, 0, false, mx, my, () -> {
            beep(0.8f);
            back();
        });
        key(g, "mng", "STAȚII", null, 90, 404, 56, 24, 3, false, mx, my, this::openManager);
        key(g, "cls", "ÎNCHIDE", null, 154, 404, 56, 24, 2, false, mx, my, this::onClose);
    }

    // ------------------------------------------------------------------ tastatura fizica si rotita

    @Override
    public boolean charTyped(char c, int mods) {
        if (c >= '0' && c <= '9') {
            addDigit(c);
            stopScan();
            beep(0.9f + (c - '0') * 0.06f);
            return true;
        }
        if (c == '.' || c == ',') {
            addDot();
            return true;
        }
        if ((mode == M_PASS || mode == M_MSG) && c >= 32 && c != 127) {
            if (mode == M_PASS && passBuf.length() < 16) passBuf += c;
            if (mode == M_MSG && msgBuf.length() < 120) msgBuf += c;
            return true;
        }
        return super.charTyped(c, mods);
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int mods) {
        if (key == GLFW.GLFW_KEY_ESCAPE) {
            if (mode != M_MAIN) {
                mode = M_MAIN;
                return true;
            }
            return super.keyPressed(key, scanCode, mods);
        }
        if (key == GLFW.GLFW_KEY_BACKSPACE) {
            back();
            return true;
        }
        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
            if (mode != M_LIST) enter();
            return true;
        }
        if (mode == M_PASS || mode == M_MSG) return true; // cat scrii, tastele nu declanseaza alte actiuni (ex. chatul)
        return super.keyPressed(key, scanCode, mods);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        int d = (int) Math.signum(delta);
        if (mode == M_LIST) listScroll = Math.max(0, listScroll - d);
        else changeVol(d);
        return true;
    }
}
