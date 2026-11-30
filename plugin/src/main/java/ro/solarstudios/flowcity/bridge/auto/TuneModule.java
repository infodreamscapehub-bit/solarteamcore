package ro.solarstudios.flowcity.bridge.auto;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.permissions.PermissionDefault;
import ro.solarstudios.flowcity.bridge.core.Commands;
import ro.solarstudios.flowcity.bridge.fjobs.FJobsModule;
import ro.solarstudios.flowcity.bridge.module.JsonModule;
import ro.solarstudios.flowcity.bridge.notify.NotifyApi;
import ro.solarstudios.flowcity.bridge.notify.NotifyCategory;
import ro.solarstudios.flowcity.bridge.pay.PayModule;

/**
 * FLOWCITY CUSTOM GARAGE (partea de plugin): tuning vizual + performanta pe ce suporta REAL vehiculul (VehCaps), cu cost si efect
 * validate pe server, service (reparatie, inspectie), preseturi si comenzi catre mecanic cu factura confirmata de client.
 * Canal "tune": client -> server: refresh, quote, apply, repair, inspect, preset.save, preset.del, orders, order.take, order.done,
 * order.pay, order.cancel; server -> client: open, quote, res, report, orders, invoice. Banii: PayModule; masina: modul (TuneServer).
 */
public final class TuneModule extends JsonModule {
    public static volatile TuneModule instance;
    private final Map<UUID, Location> sessions = new HashMap<>();
    private final Map<UUID, Long> last = new HashMap<>();
    private AutoModule am;

    @Override
    public String id() {
        return "tune";
    }

    @Override
    protected void onEnable() {
        am = AutoModule.instance;
        if (am == null) return;
        instance = this;
        Commands.permission("flowcity.tuning.admin", "Custom Garage: deschidere atelier de la NPC", PermissionDefault.OP);
        Commands.permission("flowcity.tuning.mechanic", "Custom Garage: lucreaza ca mecanic fara tura FJobs", PermissionDefault.OP);
        Commands.register(plugin, "cgarage", "flowcity.tuning.admin", (s, c, l, a) -> {
            if (a.length >= 2 && "open".equalsIgnoreCase(a[0])) {
                Player t = Bukkit.getPlayerExact(a[1]);
                if (t != null) open(t);
                return true;
            }
            s.sendMessage("§7Folosire: /cgarage open <jucator>  (ZNPCs: CONSOLE cgarage open %player%)");
            return true;
        }, null);
        on("refresh", (p, j) -> open(p));
        on("quote", this::quote);
        on("apply", this::apply);
        on("repair", this::repair);
        on("inspect", this::inspect);
        on("preset.save", this::presetSave);
        on("preset.del", this::presetDel);
        on("orders", (p, j) -> sendOrders(p));
        on("order.take", this::take);
        on("order.done", this::done);
        on("order.pay", this::pay);
        on("order.cancel", this::cancel);
        Bukkit.getScheduler().runTaskTimer(plugin, this::expire, 1200L, 1200L);
    }

    @Override
    public void disable() {
        instance = null;
    }

    @Override
    public void onQuit(Player p) {
        sessions.remove(p.getUniqueId());
    }

    // ------------------------------------------------------------------ utilitare

    private boolean cfgOn() {
        return am != null && am.available() && am.cfg.getBoolean("tuning.enabled", true);
    }

    private boolean near(Player p) {
        Location s = sessions.get(p.getUniqueId());
        double r = Math.max(3, am.cfg.getDouble("tuning.npc-radius", 12));
        return s != null && s.getWorld() != null && s.getWorld().equals(p.getWorld()) && s.distanceSquared(p.getLocation()) <= r * r;
    }

    private boolean throttled(Player p, long ms) {
        long now = System.currentTimeMillis();
        if (now - last.getOrDefault(p.getUniqueId(), 0L) < ms) return true;
        last.put(p.getUniqueId(), now);
        return false;
    }

    private boolean isMechanic(Player p) {
        if (p.hasPermission("flowcity.tuning.mechanic")) return true;
        String job = am.cfg.getString("tuning.mechanic-job", "mechanic");
        FJobsModule fj = FJobsModule.instance;
        if (fj == null) return false;
        if (am.cfg.getBoolean("tuning.mechanic-needs-shift", true)) return job.equalsIgnoreCase(FJobsModule.shiftJob(p));
        String cur = fj.adminJobOf(p.getUniqueId());
        return cur != null && cur.equalsIgnoreCase(job);
    }

    private void res(Player p, String act, boolean ok, String msg) {
        JsonObject o = new JsonObject();
        o.addProperty("act", act);
        o.addProperty("ok", ok);
        o.addProperty("msg", msg);
        send(p, "res", o);
    }

    private JsonObject carOf(Player p, String vuuid) {
        JsonObject spec = new JsonObject();
        spec.addProperty("owner", p.getUniqueId().toString());
        spec.addProperty("vuuid", vuuid);
        JsonObject r = ModLink.call("tune.state", spec);
        return ModLink.ok(r) ? r.getAsJsonObject("car") : null;
    }

    private static VehCfg nowCfg(JsonObject car) {
        VehCfg v = new VehCfg();
        JsonObject st = car.has("state") && car.get("state").isJsonObject() ? car.getAsJsonObject("state") : new JsonObject();
        if (st.has("color")) v.color = st.get("color").getAsInt() & 0xFFFFFF;
        if (st.has("rim")) v.rim = st.get("rim").getAsInt() & 0xFFFFFF;
        if (st.has("engine")) v.engine = VehCfg.clean(st.get("engine").getAsString());
        if (st.has("wheels")) v.wheels = VehCfg.clean(st.get("wheels").getAsString());
        v.plate = AutoStore.s(car, "plate");
        return v;
    }

    private JsonObject presetsOf(Player p) {
        JsonObject all = am.store.obj("presets");
        String u = p.getUniqueId().toString();
        if (!all.has(u) || !all.get(u).isJsonArray()) all.add(u, new JsonArray());
        JsonObject o = new JsonObject();
        o.add("list", all.getAsJsonArray(u));
        return o;
    }

    // ------------------------------------------------------------------ deschidere

    public boolean open(Player p) {
        if (!cfgOn()) return false;
        if (!plugin.channel().hasMod(p)) {
            p.sendMessage("§cAtelierul necesita modul FlowCity pe client.");
            return false;
        }
        sessions.put(p.getUniqueId(), p.getLocation().clone());
        JsonObject spec = new JsonObject();
        spec.addProperty("owner", p.getUniqueId().toString());
        JsonObject r = ModLink.call("tune.cars", spec);
        JsonObject o = new JsonObject();
        o.add("cars", ModLink.ok(r) && r.has("cars") ? r.getAsJsonArray("cars") : new JsonArray());
        o.addProperty("money", plugin.money().balance(p.getUniqueId()));
        o.addProperty("bank", plugin.bank().balance(p.getUniqueId()));
        o.addProperty("card", PayModule.instance != null && PayModule.instance.cardOk(p));
        o.addProperty("mechanic", isMechanic(p));
        o.addProperty("selfService", am.cfg.getBoolean("tuning.players-self-service", true));
        o.addProperty("advancedNeedsMechanic", am.cfg.getBoolean("tuning.advanced-needs-mechanic", true));
        o.addProperty("repairPerPercent", am.cfg.getDouble("tuning.repair-per-percent", 60));
        o.addProperty("diagnosticsFee", am.cfg.getDouble("tuning.diagnostics-fee", 200));
        o.addProperty("taxPct", am.cfg.getDouble("tuning.tax-percent", 19));
        o.addProperty("maxPresets", am.cfg.getInt("tuning.presets-max", 8));
        o.add("presets", presetsOf(p).get("list"));
        JsonObject opt = new JsonObject();
        UpgradeRules.Prices pr = am.prices();
        opt.addProperty("paint", pr.paint());
        opt.addProperty("rim", pr.rim());
        opt.addProperty("cosmetic", pr.cosmetic("", ""));
        JsonObject eng = new JsonObject();
        for (String t : UpgradeRules.ENGINE_ORDER) eng.addProperty(t, pr.engine(t));
        opt.add("engine", eng);
        JsonObject wh = new JsonObject();
        for (String w : new String[] {"standard", "sports", "off_road"}) wh.addProperty(w, pr.wheels(w));
        opt.add("wheels", wh);
        o.add("opt", opt);
        send(p, "open", o);
        return true;
    }

    // ------------------------------------------------------------------ oferta

    private static final class Plan {
        JsonObject car;
        VehCaps caps;
        VehCfg want;
        UpgradeRules.Result up;
        UpgradeRules.Invoice inv;
        boolean needsMechanic;
    }

    private String plan(Player p, JsonObject j, Plan o) {
        String vuuid = str(j, "vuuid", "");
        o.car = carOf(p, vuuid);
        if (o.car == null) return "Vehiculul nu a fost gasit in garajul tau.";
        if (AutoStore.b(o.car, "out")) return "Parcheaza vehiculul in garaj inainte de tuning.";
        if (AutoStore.b(o.car, "pound")) return "Vehiculul e la pound.";
        o.caps = am.caps.get(AutoStore.s(o.car, "type"));
        if (o.caps == null) return "Vehiculul nu e raportat de modul de vehicule.";
        o.want = VehCfg.from(j.has("config") && j.get("config").isJsonObject() ? j.getAsJsonObject("config") : new JsonObject());
        o.want.plate = "";
        o.up = UpgradeRules.evaluate(o.caps, nowCfg(o.car), o.want, am.prices());
        if (o.up.error != null) return o.up.error;
        if (o.up.empty()) return "Nu ai schimbat nimic fata de starea actuala.";
        double labour = UpgradeRules.labour(o.up, am.cfg.getDouble("tuning.labour-per-line", 250), am.cfg.getDouble("tuning.labour-percent-of-parts", 8));
        o.inv = UpgradeRules.invoice(o.up.parts, labour, am.cfg.getDouble("tuning.tax-percent", 19));
        o.needsMechanic = o.up.advanced && am.cfg.getBoolean("tuning.advanced-needs-mechanic", true);
        if (!o.needsMechanic && !am.cfg.getBoolean("tuning.players-self-service", true)) o.needsMechanic = true;
        return null;
    }

    private JsonObject quoteJson(Plan o) {
        JsonObject q = new JsonObject();
        q.addProperty("ok", true);
        q.addProperty("vuuid", AutoStore.s(o.car, "vuuid"));
        JsonArray lines = new JsonArray();
        for (UpgradeRules.Line l : o.up.lines) {
            JsonArray r = new JsonArray();
            r.add(l.label);
            r.add(l.cost);
            lines.add(r);
        }
        q.add("lines", lines);
        q.addProperty("parts", o.inv.parts);
        q.addProperty("labour", o.inv.labour);
        q.addProperty("tax", o.inv.tax);
        q.addProperty("total", o.inv.total);
        q.addProperty("mechanic", o.needsMechanic);
        return q;
    }

    private void quote(Player p, JsonObject j) {
        if (!cfgOn() || !near(p)) return;
        if (throttled(p, 150)) return;
        Plan o = new Plan();
        String err = plan(p, j, o);
        if (err != null) {
            JsonObject q = new JsonObject();
            q.addProperty("ok", false);
            q.addProperty("msg", err);
            q.addProperty("vuuid", str(j, "vuuid", ""));
            send(p, "quote", q);
            return;
        }
        send(p, "quote", quoteJson(o));
    }

    // ------------------------------------------------------------------ aplicare

    private JsonObject history(String vuuid, String plate, Player by, String kind, String text, double total, String mechanic) {
        JsonObject h = new JsonObject();
        h.addProperty("ts", System.currentTimeMillis());
        h.addProperty("vuuid", vuuid);
        h.addProperty("plate", plate);
        h.addProperty("who", by.getName());
        h.addProperty("kind", kind);
        h.addProperty("text", text);
        h.addProperty("total", total);
        h.addProperty("mechanic", mechanic);
        am.store.append("tuning", h, 5000);
        return h;
    }

    private String summary(Plan o) {
        StringBuilder b = new StringBuilder();
        for (UpgradeRules.Line l : o.up.lines) b.append(b.length() == 0 ? "" : ", ").append(l.label);
        return b.toString();
    }

    private void apply(Player p, JsonObject j) {
        if (!cfgOn()) return;
        if (throttled(p, 1200)) return;
        if (!near(p)) {
            res(p, "apply", false, "Ai plecat de la atelier. Vorbeste din nou cu mecanicul.");
            return;
        }
        final Plan o = new Plan();
        String err = plan(p, j, o);
        if (err != null) {
            res(p, "apply", false, err);
            return;
        }
        final String vuuid = AutoStore.s(o.car, "vuuid");
        if (o.needsMechanic) {
            for (JsonElement e : am.store.arr("orders")) {
                JsonObject x = e.getAsJsonObject();
                if (vuuid.equals(AutoStore.s(x, "vuuid")) && isOpen(AutoStore.s(x, "status"))) {
                    res(p, "apply", false, "Ai deja o comanda deschisa pentru acest vehicul.");
                    return;
                }
            }
            int id = am.store.next("order");
            JsonObject ord = new JsonObject();
            ord.addProperty("id", "T" + id);
            ord.addProperty("ts", System.currentTimeMillis());
            ord.addProperty("customer", p.getUniqueId().toString());
            ord.addProperty("customerName", p.getName());
            ord.addProperty("vuuid", vuuid);
            ord.addProperty("plate", AutoStore.s(o.car, "plate"));
            ord.addProperty("vehicle", AutoStore.s(o.car, "name"));
            ord.add("config", o.want.toJson());
            ord.addProperty("summary", summary(o));
            ord.addProperty("status", "PENDING");
            am.store.append("orders", ord, 3000);
            am.store.touch();
            am.store.save();
            for (Player m : Bukkit.getOnlinePlayers()) {
                if (isMechanic(m)) NotifyApi.send(m, NotifyCategory.VEHICLE, NotifyCategory.Prio.NORMAL, "Comanda de tuning", p.getName() + ": " + AutoStore.s(o.car, "name") + " (" + summary(o) + ")");
            }
            res(p, "apply", true, "Comanda T" + id + " a fost trimisa mecanicilor. Vei primi factura spre confirmare.");
            sendOrders(p);
            return;
        }
        String method = "card".equals(str(j, "method", "cash")) ? "card" : "cash";
        runApply(p, o.car, o.want, o.inv.total, method, "Tuning " + AutoStore.s(o.car, "name"), "self", null, summary(o), true);
    }

    /** Ia banii, aplica pe vehicul (cu verificare in mod), iar daca ceva esueaza returneaza banii. */
    private boolean runApply(Player p, JsonObject car, VehCfg want, double total, String method, String label, String kind, Player mechanic, String text, boolean tell) {
        if (PayModule.instance == null) {
            if (tell) res(p, "apply", false, "Plata nu e disponibila.");
            return false;
        }
        PayModule.Charge c = PayModule.instance.charge(p, method, total, label);
        if (!c.ok) {
            if (tell) res(p, "apply", false, c.message);
            return false;
        }
        JsonObject spec = new JsonObject();
        spec.addProperty("owner", p.getUniqueId().toString());
        spec.addProperty("vuuid", AutoStore.s(car, "vuuid"));
        spec.add("config", want.toJson());
        JsonObject r = ModLink.call("tune.apply", spec);
        if (!ModLink.ok(r)) {
            PayModule.instance.refund(p.getUniqueId(), c.card, total);
            if (tell) res(p, "apply", false, (r != null && r.has("msg") ? r.get("msg").getAsString() : "Modul nu a raspuns") + " Banii au fost returnati.");
            return false;
        }
        history(AutoStore.s(car, "vuuid"), AutoStore.s(car, "plate"), p, kind, text, total, mechanic == null ? "" : mechanic.getName());
        am.store.touch();
        am.store.save();
        if (tell) res(p, "apply", true, "Gata! Modificarile sunt salvate pe vehicul (" + total + " lei).");
        NotifyApi.send(p, NotifyCategory.VEHICLE, NotifyCategory.Prio.NORMAL, "Tuning finalizat", AutoStore.s(car, "name") + ": " + text);
        open(p);
        return true;
    }

    // ------------------------------------------------------------------ service

    private void repair(Player p, JsonObject j) {
        if (!cfgOn() || throttled(p, 1200)) return;
        if (!near(p)) {
            res(p, "repair", false, "Ai plecat de la atelier.");
            return;
        }
        JsonObject car = carOf(p, str(j, "vuuid", ""));
        if (car == null || AutoStore.b(car, "out")) {
            res(p, "repair", false, "Parcheaza vehiculul in garaj inainte de reparatie.");
            return;
        }
        JsonObject st = car.has("state") ? car.getAsJsonObject("state") : new JsonObject();
        double max = AutoStore.d(st, "maxHealth");
        double hp = AutoStore.d(st, "health");
        if (max <= 0 || hp >= max - 0.01) {
            res(p, "repair", false, "Vehiculul nu are nevoie de reparatie.");
            return;
        }
        double missing = (max - hp) / max * 100.0;
        double price = AutoRules.round(missing * Math.max(0, am.cfg.getDouble("tuning.repair-per-percent", 60)));
        UpgradeRules.Invoice inv = UpgradeRules.invoice(price, 0, am.cfg.getDouble("tuning.tax-percent", 19));
        String method = "card".equals(str(j, "method", "cash")) ? "card" : "cash";
        if (PayModule.instance == null) return;
        PayModule.Charge c = PayModule.instance.charge(p, method, inv.total, "Reparatie");
        if (!c.ok) {
            res(p, "repair", false, c.message);
            return;
        }
        JsonObject spec = new JsonObject();
        spec.addProperty("owner", p.getUniqueId().toString());
        spec.addProperty("vuuid", AutoStore.s(car, "vuuid"));
        JsonObject r = ModLink.call("tune.repair", spec);
        if (!ModLink.ok(r)) {
            PayModule.instance.refund(p.getUniqueId(), c.card, inv.total);
            res(p, "repair", false, (r != null && r.has("msg") ? r.get("msg").getAsString() : "Modul nu a raspuns") + " Banii au fost returnati.");
            return;
        }
        history(AutoStore.s(car, "vuuid"), AutoStore.s(car, "plate"), p, "repair", "Reparatie " + Math.round(missing) + "%", inv.total, "");
        am.store.touch();
        am.store.save();
        res(p, "repair", true, "Vehicul reparat (" + inv.total + " lei).");
        open(p);
    }

    private void inspect(Player p, JsonObject j) {
        if (!cfgOn() || throttled(p, 1200)) return;
        if (!near(p)) {
            res(p, "inspect", false, "Ai plecat de la atelier.");
            return;
        }
        JsonObject spec = new JsonObject();
        spec.addProperty("owner", p.getUniqueId().toString());
        spec.addProperty("vuuid", str(j, "vuuid", ""));
        JsonObject r = ModLink.call("tune.inspect", spec);
        if (!ModLink.ok(r)) {
            res(p, "inspect", false, "Vehiculul nu a fost gasit.");
            return;
        }
        double fee = Math.max(0, am.cfg.getDouble("tuning.diagnostics-fee", 200));
        String method = "card".equals(str(j, "method", "cash")) ? "card" : "cash";
        if (fee > 0 && PayModule.instance != null) {
            PayModule.Charge c = PayModule.instance.charge(p, method, fee, "Inspectie tehnica");
            if (!c.ok) {
                res(p, "inspect", false, c.message);
                return;
            }
        }
        JsonObject car = r.getAsJsonObject("car");
        JsonObject rep = new JsonObject();
        rep.add("car", car);
        rep.addProperty("at", System.currentTimeMillis());
        rep.addProperty("fee", fee);
        rep.addProperty("by", p.getName());
        JsonArray hist = new JsonArray();
        String vu = str(j, "vuuid", "");
        JsonArray all = am.store.arr("tuning");
        for (int i = all.size() - 1; i >= 0 && hist.size() < 12; i--) if (vu.equals(AutoStore.s(all.get(i).getAsJsonObject(), "vuuid"))) hist.add(all.get(i));
        rep.add("history", hist);
        history(vu, AutoStore.s(car, "plate"), p, "inspect", "Inspectie tehnica", fee, "");
        am.store.touch();
        send(p, "report", rep);
    }

    // ------------------------------------------------------------------ preseturi

    private void presetSave(Player p, JsonObject j) {
        if (!cfgOn()) return;
        String name = str(j, "name", "").trim();
        if (name.isEmpty() || name.length() > 24 || !name.matches("[\\p{L}0-9 _\\-.]+")) {
            res(p, "preset", false, "Nume invalid (litere, cifre, spatiu, max 24).");
            return;
        }
        VehCfg c = VehCfg.from(j.has("config") && j.get("config").isJsonObject() ? j.getAsJsonObject("config") : new JsonObject());
        c.plate = "";
        JsonArray list = presetsOf(p).getAsJsonArray("list");
        JsonArray out = new JsonArray();
        for (JsonElement e : list) if (!AutoStore.s(e.getAsJsonObject(), "name").equalsIgnoreCase(name)) out.add(e);
        if (out.size() >= Math.max(1, am.cfg.getInt("tuning.presets-max", 8))) {
            res(p, "preset", false, "Ai atins limita de preseturi.");
            return;
        }
        JsonObject pr = new JsonObject();
        pr.addProperty("name", name);
        pr.addProperty("type", str(j, "type", ""));
        pr.add("config", c.toJson());
        out.add(pr);
        am.store.obj("presets").add(p.getUniqueId().toString(), out);
        am.store.touch();
        am.store.save();
        res(p, "preset", true, "Preset salvat: " + name);
        open(p);
    }

    private void presetDel(Player p, JsonObject j) {
        String name = str(j, "name", "");
        JsonArray out = new JsonArray();
        for (JsonElement e : presetsOf(p).getAsJsonArray("list")) if (!AutoStore.s(e.getAsJsonObject(), "name").equalsIgnoreCase(name)) out.add(e);
        am.store.obj("presets").add(p.getUniqueId().toString(), out);
        am.store.touch();
        am.store.save();
        open(p);
    }

    // ------------------------------------------------------------------ comenzi catre mecanic

    private static boolean isOpen(String st) {
        return "PENDING".equals(st) || "TAKEN".equals(st) || "INVOICED".equals(st);
    }

    private JsonObject order(String id) {
        for (JsonElement e : am.store.arr("orders")) if (id.equals(AutoStore.s(e.getAsJsonObject(), "id"))) return e.getAsJsonObject();
        return null;
    }

    private void sendOrders(Player p) {
        boolean mech = isMechanic(p);
        String u = p.getUniqueId().toString();
        JsonArray list = new JsonArray();
        JsonArray all = am.store.arr("orders");
        for (int i = all.size() - 1; i >= 0 && list.size() < 30; i--) {
            JsonObject o = all.get(i).getAsJsonObject();
            boolean mine = u.equals(AutoStore.s(o, "customer"));
            boolean work = mech && ("PENDING".equals(AutoStore.s(o, "status")) || u.equals(AutoStore.s(o, "mechanic")));
            if (mine || work) list.add(o);
        }
        JsonObject o = new JsonObject();
        o.add("orders", list);
        o.addProperty("mechanic", mech);
        send(p, "orders", o);
    }

    private void take(Player p, JsonObject j) {
        if (!cfgOn() || throttled(p, 600)) return;
        JsonObject o = order(str(j, "id", ""));
        if (o == null || !"PENDING".equals(AutoStore.s(o, "status"))) {
            res(p, "order", false, "Comanda nu mai e disponibila.");
            return;
        }
        if (!isMechanic(p)) {
            res(p, "order", false, "Doar mecanicii (in tura) pot prelua comenzi.");
            return;
        }
        if (p.getUniqueId().toString().equals(AutoStore.s(o, "customer"))) {
            res(p, "order", false, "Nu iti poti prelua propria comanda.");
            return;
        }
        o.addProperty("status", "TAKEN");
        o.addProperty("mechanic", p.getUniqueId().toString());
        o.addProperty("mechanicName", p.getName());
        am.store.touch();
        am.store.save();
        res(p, "order", true, "Ai preluat comanda " + AutoStore.s(o, "id") + ".");
        notifyCustomer(o, "Comanda preluata", "Mecanicul " + p.getName() + " lucreaza la " + AutoStore.s(o, "vehicle") + ".");
        sendOrders(p);
    }

    private void notifyCustomer(JsonObject o, String title, String msg) {
        try {
            NotifyApi.send(UUID.fromString(AutoStore.s(o, "customer")), NotifyCategory.VEHICLE, NotifyCategory.Prio.IMPORTANT, title, msg);
        } catch (IllegalArgumentException ignored) {
            // uuid invalid
        }
    }

    private void done(Player p, JsonObject j) {
        if (!cfgOn() || throttled(p, 800)) return;
        JsonObject o = order(str(j, "id", ""));
        if (o == null || !"TAKEN".equals(AutoStore.s(o, "status")) || !p.getUniqueId().toString().equals(AutoStore.s(o, "mechanic"))) {
            res(p, "order", false, "Comanda nu e a ta sau nu e in lucru.");
            return;
        }
        if (!isMechanic(p)) {
            res(p, "order", false, "Trebuie sa fii mecanic in tura.");
            return;
        }
        Player cust = Bukkit.getPlayer(UUID.fromString(AutoStore.s(o, "customer")));
        if (cust == null) {
            res(p, "order", false, "Clientul nu e online: factura nu poate fi confirmata acum.");
            return;
        }
        Plan pl = new Plan();
        JsonObject req = new JsonObject();
        req.addProperty("vuuid", AutoStore.s(o, "vuuid"));
        req.add("config", o.getAsJsonObject("config"));
        String err = plan(cust, req, pl);
        if (err != null) {
            res(p, "order", false, err);
            return;
        }
        o.addProperty("status", "INVOICED");
        o.addProperty("parts", pl.inv.parts);
        o.addProperty("labour", pl.inv.labour);
        o.addProperty("tax", pl.inv.tax);
        o.addProperty("total", pl.inv.total);
        o.addProperty("invoiceAt", System.currentTimeMillis());
        am.store.touch();
        am.store.save();
        res(p, "order", true, "Factura " + AutoStore.s(o, "id") + " a fost trimisa clientului.");
        JsonObject inv = new JsonObject();
        inv.add("order", o);
        inv.add("lines", quoteJson(pl).get("lines"));
        send(cust, "invoice", inv);
        notifyCustomer(o, "Factura de tuning", AutoStore.s(o, "id") + ": " + pl.inv.total + " lei. Confirma in atelier (Comenzi).");
        sendOrders(p);
    }

    private void pay(Player p, JsonObject j) {
        if (!cfgOn() || throttled(p, 1200)) return;
        if (!near(p)) {
            res(p, "order", false, "Trebuie sa fii la atelier ca sa confirmi factura.");
            return;
        }
        JsonObject o = order(str(j, "id", ""));
        if (o == null || !"INVOICED".equals(AutoStore.s(o, "status")) || !p.getUniqueId().toString().equals(AutoStore.s(o, "customer"))) {
            res(p, "order", false, "Factura nu mai e valabila.");
            return;
        }
        long ttl = Math.max(1, am.cfg.getInt("tuning.invoice-expire-minutes", 10)) * 60_000L;
        if (System.currentTimeMillis() - (long) AutoStore.d(o, "invoiceAt") > ttl) {
            o.addProperty("status", "EXPIRED");
            am.store.touch();
            res(p, "order", false, "Factura a expirat.");
            return;
        }
        Plan pl = new Plan();
        JsonObject req = new JsonObject();
        req.addProperty("vuuid", AutoStore.s(o, "vuuid"));
        req.add("config", o.getAsJsonObject("config"));
        String err = plan(p, req, pl);
        if (err != null) {
            res(p, "order", false, err);
            return;
        }
        if (Math.abs(pl.inv.total - AutoStore.d(o, "total")) > 0.01) {
            o.addProperty("status", "CANCELLED");
            am.store.touch();
            res(p, "order", false, "Pretul s-a schimbat: comanda a fost anulata. Cere o factura noua.");
            return;
        }
        String method = "card".equals(str(j, "method", "cash")) ? "card" : "cash";
        Player mech = null;
        try {
            mech = Bukkit.getPlayer(UUID.fromString(AutoStore.s(o, "mechanic")));
        } catch (IllegalArgumentException ignored) {
            // mecanic offline
        }
        if (!runApply(p, pl.car, pl.want, pl.inv.total, method, "Tuning " + AutoStore.s(o, "id"), "mechanic", mech, summary(pl), true)) return;
        double share = Math.max(0, Math.min(100, am.cfg.getDouble("tuning.mechanic-labour-share-percent", 70)));
        double pay = AutoRules.round(pl.inv.labour * share / 100.0);
        if (pay > 0) plugin.money().deposit(UUID.fromString(AutoStore.s(o, "mechanic")), pay);
        o.addProperty("status", "PAID");
        o.addProperty("paidAt", System.currentTimeMillis());
        o.addProperty("mechanicPay", pay);
        am.store.touch();
        am.store.save();
        try {
            NotifyApi.send(UUID.fromString(AutoStore.s(o, "mechanic")), NotifyCategory.VEHICLE, NotifyCategory.Prio.NORMAL, "Factura platita", AutoStore.s(o, "id") + ": ai primit " + pay + " lei manopera.");
        } catch (IllegalArgumentException ignored) {
            // nimic
        }
        sendOrders(p);
    }

    private void cancel(Player p, JsonObject j) {
        JsonObject o = order(str(j, "id", ""));
        if (o == null || !isOpen(AutoStore.s(o, "status"))) return;
        boolean mine = p.getUniqueId().toString().equals(AutoStore.s(o, "customer"));
        boolean mechOwn = p.getUniqueId().toString().equals(AutoStore.s(o, "mechanic"));
        if (!mine && !mechOwn) return;
        o.addProperty("status", "CANCELLED");
        am.store.touch();
        am.store.save();
        res(p, "order", true, "Comanda " + AutoStore.s(o, "id") + " a fost anulata.");
        if (!mine) notifyCustomer(o, "Comanda anulata", "Mecanicul a anulat comanda " + AutoStore.s(o, "id") + ".");
        sendOrders(p);
    }

    /** Comenzile nepreluate expira dupa ora; facturile dupa tuning.invoice-expire-minutes (nimic nu e incasat inainte de confirmare). */
    private void expire() {
        if (am == null || am.store == null) return;
        long now = System.currentTimeMillis();
        long ttl = Math.max(1, am.cfg.getInt("tuning.invoice-expire-minutes", 10)) * 60_000L;
        boolean ch = false;
        for (JsonElement e : am.store.arr("orders")) {
            JsonObject o = e.getAsJsonObject();
            String st = AutoStore.s(o, "status");
            if ("PENDING".equals(st) && now - (long) AutoStore.d(o, "ts") > 3600_000L) {
                o.addProperty("status", "EXPIRED");
                ch = true;
            } else if ("INVOICED".equals(st) && now - (long) AutoStore.d(o, "invoiceAt") > ttl) {
                o.addProperty("status", "EXPIRED");
                ch = true;
            }
        }
        if (ch) am.store.touch();
    }
}
