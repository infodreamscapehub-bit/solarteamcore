package ro.solarstudios.flowcity.bridge.auto;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.logging.Logger;

/**
 * Persistenta dealerului si a atelierului: un singur fisier JSON (auto-data.json), scris atomic (fisier temporar + mutare),
 * ca o oprire a serverului in mijlocul scrierii sa nu corupa datele. Sectiuni: catalog, showrooms, stock, purchases, ownership,
 * contracts, tests, favs, audit, inv (facturi), svc (istoric service), parts (componente instalate), presets, seq.
 * Doar thread-ul principal scrie aici.
 */
public final class AutoStore {
    private final File file;
    private final Logger log;
    private JsonObject root = new JsonObject();
    private boolean dirty;
    private static final Gson GSON = new GsonBuilder().create();

    public AutoStore(File file, Logger log) {
        this.file = file;
        this.log = log;
    }

    public synchronized void load() {
        if (!file.exists()) return;
        try {
            String s = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
            JsonElement e = new JsonParser().parse(s);
            if (e.isJsonObject()) root = e.getAsJsonObject();
        } catch (IOException | RuntimeException ex) {
            File bad = new File(file.getParentFile(), file.getName() + ".corrupt-" + System.currentTimeMillis());
            if (file.renameTo(bad)) log.warning("auto-data.json corupt, salvat ca " + bad.getName() + ": " + ex);
            root = new JsonObject();
        }
    }

    public synchronized void save() {
        if (!dirty) return;
        try {
            File dir = file.getParentFile();
            if (dir != null) dir.mkdirs();
            File tmp = new File(dir, file.getName() + ".tmp");
            Files.write(tmp.toPath(), GSON.toJson(root).getBytes(StandardCharsets.UTF_8));
            try {
                Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException atomic) {
                Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING);
            }
            dirty = false;
        } catch (IOException ex) {
            log.warning("Nu pot salva auto-data.json: " + ex);
        }
    }

    public synchronized void touch() {
        dirty = true;
    }

    public synchronized JsonObject obj(String name) {
        JsonElement e = root.get(name);
        if (e == null || !e.isJsonObject()) {
            e = new JsonObject();
            root.add(name, e);
            dirty = true;
        }
        return e.getAsJsonObject();
    }

    public synchronized JsonArray arr(String name) {
        JsonElement e = root.get(name);
        if (e == null || !e.isJsonArray()) {
            e = new JsonArray();
            root.add(name, e);
            dirty = true;
        }
        return e.getAsJsonArray();
    }

    /** Id-uri secventiale (nu se refolosesc niciodata). */
    public synchronized int next(String seq) {
        JsonObject s = obj("seq");
        int n = s.has(seq) ? s.get(seq).getAsInt() + 1 : 1;
        s.addProperty(seq, n);
        dirty = true;
        return n;
    }

    /** Adauga la finalul unui jurnal si il taie la max intrari. */
    public synchronized void append(String name, JsonObject o, int max) {
        JsonArray a = arr(name);
        a.add(o);
        while (a.size() > max) a.remove(0);
        dirty = true;
    }

    public synchronized void audit(String actor, String action, String target, String details) {
        JsonObject o = new JsonObject();
        o.addProperty("ts", System.currentTimeMillis());
        o.addProperty("actor", actor);
        o.addProperty("action", action);
        o.addProperty("target", target == null ? "" : target);
        o.addProperty("details", details == null ? "" : (details.length() > 200 ? details.substring(0, 200) : details));
        append("audit", o, 1000);
    }

    // ------------------------------------------------------------------ contracte (JSON <-> Financing.Contract)

    public static JsonObject toJson(Financing.Contract c) {
        JsonObject o = new JsonObject();
        o.addProperty("id", c.id);
        o.addProperty("vuuid", c.vuuid);
        o.addProperty("buyer", c.buyer);
        o.addProperty("vehicle", c.vehicle);
        o.addProperty("price", c.price);
        o.addProperty("down", c.down);
        o.addProperty("financed", c.financed);
        o.addProperty("interest", c.interest);
        o.addProperty("total", c.total);
        o.addProperty("months", c.months);
        o.addProperty("created", c.created);
        o.addProperty("status", c.status);
        o.addProperty("missed", c.missed);
        JsonArray a = new JsonArray();
        for (Financing.Installment i : c.items) {
            JsonObject j = new JsonObject();
            j.addProperty("n", i.n);
            j.addProperty("due", i.due);
            j.addProperty("amount", i.amount);
            j.addProperty("fee", i.fee);
            j.addProperty("status", i.status);
            j.addProperty("paidAt", i.paidAt);
            j.addProperty("tx", i.tx);
            j.addProperty("reminded", i.reminded);
            a.add(j);
        }
        o.add("items", a);
        return o;
    }

    public static Financing.Contract contractFrom(JsonObject o) {
        Financing.Contract c = new Financing.Contract();
        c.id = s(o, "id");
        c.vuuid = s(o, "vuuid");
        c.buyer = s(o, "buyer");
        c.vehicle = s(o, "vehicle");
        c.price = d(o, "price");
        c.down = d(o, "down");
        c.financed = d(o, "financed");
        c.interest = d(o, "interest");
        c.total = d(o, "total");
        c.months = (int) d(o, "months");
        c.created = (long) d(o, "created");
        c.status = s(o, "status");
        c.missed = (int) d(o, "missed");
        if (o.has("items")) {
            for (JsonElement e : o.getAsJsonArray("items")) {
                JsonObject j = e.getAsJsonObject();
                Financing.Installment i = new Financing.Installment();
                i.n = (int) d(j, "n");
                i.due = (long) d(j, "due");
                i.amount = d(j, "amount");
                i.fee = d(j, "fee");
                i.status = s(j, "status");
                i.paidAt = (long) d(j, "paidAt");
                i.tx = s(j, "tx");
                i.reminded = j.has("reminded") && j.get("reminded").getAsBoolean();
                c.items.add(i);
            }
        }
        return c;
    }

    public static String s(JsonObject o, String k) {
        return o != null && o.has(k) && o.get(k).isJsonPrimitive() ? o.get(k).getAsString() : "";
    }

    public static boolean b(JsonObject o, String k) {
        return o != null && o.has(k) && o.get(k).isJsonPrimitive() && o.get(k).getAsBoolean();
    }

    public static double d(JsonObject o, String k) {
        try {
            return o != null && o.has(k) && o.get(k).isJsonPrimitive() ? o.get(k).getAsDouble() : 0;
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
