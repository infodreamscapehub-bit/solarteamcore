package ro.solarstudios.flowcity.bridge.auto;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.Locale;
import java.util.Map;
import org.bukkit.entity.Player;

/** FAdmin: Dealership Management (catalog, showroom-uri, stoc, pozitii, contracte, achizitii, audit). Doar cu flowcity.auto.admin / OP. */
final class AutoAdmin {
    private AutoAdmin() {}

    private static String s(JsonObject j, String k) {
        return j.has(k) && !j.get(k).isJsonNull() ? j.get(k).getAsString() : "";
    }

    private static double d(JsonObject j, String k, double def) {
        try {
            return j.has(k) ? j.get(k).getAsDouble() : def;
        } catch (RuntimeException e) {
            return def;
        }
    }

    private static JsonArray tail(JsonArray a, int n) {
        JsonArray out = new JsonArray();
        for (int i = Math.max(0, a.size() - n); i < a.size(); i++) out.add(a.get(i));
        return out;
    }

    static void get(AutoModule m, Player p, JsonObject j) {
        if (!m.isAdmin(p)) return;
        JsonObject o = new JsonObject();
        o.addProperty("modOk", m.available());
        JsonArray cat = new JsonArray();
        for (AutoModule.Entry e : m.entries(false)) {
            JsonObject c = new JsonObject();
            c.addProperty("key", e.key);
            c.addProperty("name", e.name);
            c.addProperty("category", e.category);
            c.addProperty("price", e.price);
            c.addProperty("stock", e.stock);
            c.addProperty("enabled", e.enabled);
            c.addProperty("real", m.caps.containsKey(e.entity));
            cat.add(c);
        }
        o.add("catalog", cat);
        JsonArray srs = new JsonArray();
        for (AutoModule.Showroom sr : m.showrooms().values()) {
            JsonObject c = new JsonObject();
            c.addProperty("id", sr.id);
            c.addProperty("name", sr.name);
            c.addProperty("enabled", sr.enabled);
            c.addProperty("stock", sr.defStock);
            c.addProperty("garage", sr.garage);
            c.addProperty("radius", sr.radius);
            c.addProperty("td", sr.td != null);
            c.addProperty("ret", sr.ret != null);
            JsonArray cs = new JsonArray();
            for (String x : sr.categories) cs.add(x);
            c.add("categories", cs);
            srs.add(c);
        }
        o.add("showrooms", srs);
        o.add("purchases", tail(m.store.arr("purchases"), 60));
        o.add("contracts", tail(m.store.arr("contracts"), 60));
        o.add("tests", tail(m.store.arr("tests"), 40));
        o.add("audit", tail(m.store.arr("audit"), 80));
        o.add("orders", tail(m.store.arr("orders"), 60));
        o.add("tuning", tail(m.store.arr("tuning"), 80));
        UpgradeRules.Prices pr = m.prices();
        JsonObject prices = new JsonObject();
        prices.addProperty("paint", pr.paint());
        prices.addProperty("rim", pr.rim());
        prices.addProperty("cosmetic", pr.cosmetic("", ""));
        for (String t : UpgradeRules.ENGINE_ORDER) prices.addProperty("engine." + t, pr.engine(t));
        for (String w : new String[] {"standard", "sports", "off_road"}) prices.addProperty("wheels." + w, pr.wheels(w));
        o.add("prices", prices);
        JsonArray cats = new JsonArray();
        for (String c : AutoRules.CATEGORIES) cats.add(c);
        o.add("cats", cats);
        m.sendTo(p, "adm", o);
    }

    static void op(AutoModule m, Player p, JsonObject j) {
        if (!m.isAdmin(p)) return;
        String op = s(j, "op");
        String msg;
        switch (op) {
            case "catalog.set": {
                String key = s(j, "key").toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_]", "");
                if (key.isEmpty()) {
                    msg = "Cheie invalida.";
                    break;
                }
                JsonObject ov = m.store.obj("catalog");
                JsonObject o = ov.has(key) ? ov.getAsJsonObject(key) : new JsonObject();
                o.remove("removed");
                if (j.has("price")) o.addProperty("price", Math.max(0, d(j, "price", 0)));
                if (j.has("stock")) o.addProperty("stock", Math.max(0, (int) d(j, "stock", 0)));
                if (j.has("enabled")) o.addProperty("enabled", j.get("enabled").getAsBoolean());
                if (j.has("name")) o.addProperty("name", s(j, "name"));
                if (j.has("category")) {
                    String c = s(j, "category").toUpperCase(Locale.ROOT);
                    if (!AutoRules.validCategory(c)) {
                        msg = "Categorie invalida.";
                        break;
                    }
                    o.addProperty("category", c);
                }
                ov.add(key, o);
                m.store.audit(p.getName(), "CATALOG_SET", key, o.toString());
                msg = "Catalog actualizat: " + key;
                break;
            }
            case "catalog.remove": {
                String key = s(j, "key");
                JsonObject o = new JsonObject();
                o.addProperty("removed", true);
                m.store.obj("catalog").add(key, o);
                m.store.audit(p.getName(), "CATALOG_REMOVE", key, "");
                msg = "Scos din catalog: " + key;
                break;
            }
            case "stock.set": {
                AutoModule.Showroom sr = m.showroom(s(j, "showroom"));
                AutoModule.Entry e = m.entry(s(j, "key"));
                if (sr == null || e == null) {
                    msg = "Showroom/vehicul negasit.";
                    break;
                }
                int n = Math.max(0, (int) d(j, "n", 0));
                m.setStock(sr, e, n);
                m.store.audit(p.getName(), "STOCK_SET", sr.id + "/" + e.key, "n=" + n);
                msg = "Stoc " + e.name + " = " + n;
                break;
            }
            case "showroom.set": {
                String id = s(j, "id").toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_]", "");
                if (id.isEmpty()) {
                    msg = "Id invalid.";
                    break;
                }
                JsonObject ov = m.store.obj("showrooms");
                JsonObject o = ov.has(id) ? ov.getAsJsonObject(id) : new JsonObject();
                o.remove("removed");
                if (j.has("name")) o.addProperty("name", s(j, "name"));
                if (j.has("enabled")) o.addProperty("enabled", j.get("enabled").getAsBoolean());
                if (j.has("garage")) o.addProperty("garage", (int) d(j, "garage", 0));
                if (j.has("radius")) o.addProperty("radius", d(j, "radius", 12));
                if (j.has("stock")) o.addProperty("stock", (int) d(j, "stock", 5));
                if (j.has("categories") && j.get("categories").isJsonArray()) {
                    JsonArray a = new JsonArray();
                    for (JsonElement x : j.getAsJsonArray("categories")) if (AutoRules.validCategory(x.getAsString().toUpperCase(Locale.ROOT))) a.add(x.getAsString().toUpperCase(Locale.ROOT));
                    o.add("categories", a);
                }
                ov.add(id, o);
                m.store.audit(p.getName(), "SHOWROOM_SET", id, o.toString());
                msg = "Showroom salvat: " + id;
                break;
            }
            case "showroom.remove": {
                String id = s(j, "id");
                JsonObject o = new JsonObject();
                o.addProperty("removed", true);
                m.store.obj("showrooms").add(id, o);
                m.store.audit(p.getName(), "SHOWROOM_REMOVE", id, "");
                msg = "Showroom sters: " + id;
                break;
            }
            case "showroom.pos": {
                String id = s(j, "id");
                String kind = "ret".equals(s(j, "kind")) ? "ret" : "td";
                JsonObject ov = m.store.obj("showrooms");
                JsonObject o = ov.has(id) ? ov.getAsJsonObject(id) : new JsonObject();
                o.add(kind, AutoModule.locToJson(p.getLocation()));
                ov.add(id, o);
                m.store.audit(p.getName(), "SHOWROOM_POS", id, kind);
                msg = ("td".equals(kind) ? "Punct start test drive" : "Punct returnare test drive") + " setat aici.";
                break;
            }
            case "contract.forgive": {
                String id = s(j, "id");
                msg = "Contract negasit.";
                JsonArray a = m.store.arr("contracts");
                for (int i = 0; i < a.size(); i++) {
                    JsonObject c = a.get(i).getAsJsonObject();
                    if (!id.equals(s(c, "id"))) continue;
                    c.addProperty("status", Financing.PAID);
                    m.store.audit(p.getName(), "CONTRACT_FORGIVE", id, "");
                    msg = "Contract " + id + " marcat achitat.";
                }
                break;
            }
            case "price.set": {
                String key = s(j, "key");
                if (!key.matches("paint|rim|cosmetic|engine\\.(iron|gold|diamond|netherite)|wheels\\.(standard|sports|off_road)")) {
                    msg = "Optiune necunoscuta.";
                    break;
                }
                double v = Math.max(0, Math.min(10_000_000, d(j, "value", 0)));
                m.store.obj("prices").addProperty(key, v);
                m.store.audit(p.getName(), "PRICE_SET", key, "value=" + v);
                msg = "Pret " + key + " = " + v;
                break;
            }
            case "order.cancel": {
                String id = s(j, "id");
                msg = "Comanda negasita.";
                JsonArray a = m.store.arr("orders");
                for (int i = 0; i < a.size(); i++) {
                    JsonObject c = a.get(i).getAsJsonObject();
                    if (!id.equals(s(c, "id"))) continue;
                    c.addProperty("status", "CANCELLED");
                    m.store.audit(p.getName(), "ORDER_CANCEL", id, "");
                    msg = "Comanda " + id + " anulata.";
                }
                break;
            }
            case "reload": {
                m.reload();
                m.store.audit(p.getName(), "RELOAD", "", "");
                msg = "Reincarcat (" + m.caps.size() + " vehicule reale).";
                break;
            }
            default:
                return;
        }
        m.store.touch();
        m.store.save();
        JsonObject r = new JsonObject();
        r.addProperty("msg", msg);
        m.sendTo(p, "adm.res", r);
        get(m, p, new JsonObject());
    }
}
