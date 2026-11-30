package ro.solarstudios.flowcity.bridge.charger;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import ro.solarstudios.flowcity.bridge.core.Commands;
import ro.solarstudios.flowcity.bridge.core.ModConfig;
import ro.solarstudios.flowcity.bridge.module.JsonModule;
import ro.solarstudios.flowcity.bridge.notify.NotifyModule;
import ro.solarstudios.flowcity.bridge.pay.PayModule;

/**
 * Statiile de incarcare EV (partea de plugin). Modul (clasa Chargers) deschide terminalul cu "fcchg open", iar aici sunt
 * tariful (global din charger.yml, sau al statiei, schimbat de admin din terminal), plata prin banca/cash (PayModule),
 * returnarea diferentei, jurnalul, notificarea si lista cablurilor pentru clienti.
 * Canal "charger": client -> server: buy, stop, set_tariff; server -> client: open, result, progress, cables.
 */
public final class ChargerModule extends JsonModule {
    private YamlConfiguration cfg;
    private YamlConfiguration data;
    private File dataFile;

    /** Ce vehicul a vazut jucatorul cand a deschis terminalul. */
    private static final class Offer {
        String key;
        int entity;
        double capUnits;
        double curUnits;
        boolean electric;
        long at;
    }

    /** O incarcare platita, in curs. */
    private static final class Charging {
        UUID player;
        String key;
        int entity;
        int tx;
        boolean card;
        double kwh;
        double paid;
        double price;
        double capUnits;
        double curUnits;
        double delivered;
        long touched = System.currentTimeMillis();
        boolean closed;
    }

    private final Map<UUID, Offer> offers = new HashMap<>();
    private final Map<UUID, Charging> charging = new HashMap<>();
    private final Map<UUID, Long> lastBuy = new HashMap<>();
    private int nextTx = 1;
    private boolean cablesSent;

    @Override
    public String id() {
        return "charger";
    }

    @Override
    protected void onEnable() {
        cfg = ModConfig.load(plugin, "charger");
        dataFile = new File(plugin.getDataFolder(), "charger-data.yml");
        data = YamlConfiguration.loadConfiguration(dataFile);
        on("buy", this::buy);
        on("stop", (p, j) -> {
            if (charging.containsKey(p.getUniqueId())) console("fcchgmod stop " + p.getName());
        });
        on("set_tariff", this::setTariff);
        Bukkit.getScheduler().runTaskTimer(plugin, this::tickCables, 20L, 20L);
        Bukkit.getScheduler().runTaskTimer(plugin, this::timeouts, 200L, 200L);
        Commands.register(plugin, "fcchg", null, (s, c, l, a) -> {
            // doar consola (modul): fcchg open|report|removed ...
            if (s instanceof Player) return true;
            try {
                if (a.length >= 9 && "open".equalsIgnoreCase(a[0])) {
                    open(a[1], a[2], Integer.parseInt(a[3]), Double.parseDouble(a[4]), Double.parseDouble(a[5]), "1".equals(a[6]), "1".equals(a[7]), a[8]);
                } else if (a.length >= 5 && "report".equalsIgnoreCase(a[0])) {
                    report(a[1], Integer.parseInt(a[2]), Integer.parseInt(a[3]), "1".equals(a[4]));
                } else if (a.length >= 2 && "removed".equalsIgnoreCase(a[0])) {
                    data.set("stations." + a[1].replace('.', '_'), null);
                    saveData();
                }
            } catch (NumberFormatException ignored) {
                // comanda invalida
            }
            return true;
        }, null);
    }

    // ------------------------------------------------------------------ configurare

    private String skey(String key) {
        return "stations." + key.replace(':', '_');
    }

    private double price(String key) {
        double p = data.getDouble(skey(key) + ".price", cfg.getDouble("price-per-kwh", 2.5));
        return ChargeTariff.clampPrice(p, cfg.getDouble("price-min", 0.1), cfg.getDouble("price-max", 50));
    }

    private double power(String key) {
        double p = data.getDouble(skey(key) + ".kw", cfg.getDouble("power-kw", 22));
        return ChargeTariff.clampPower(p, cfg.getDouble("power-min", 3.7), cfg.getDouble("power-max", 150));
    }

    private boolean method(String m) {
        List<String> ms = cfg.getStringList("methods");
        if (ms.isEmpty()) return true;
        for (String s : ms) if (s.equalsIgnoreCase(m)) return true;
        return false;
    }

    private boolean isAdmin(Player p) {
        return p.isOp() || p.hasPermission(cfg.getString("admin-permission", "flowcity.charger.admin"));
    }

    private void saveData() {
        try {
            data.save(dataFile);
        } catch (IOException ex) {
            plugin.getLogger().warning("Nu pot salva charger-data.yml: " + ex);
        }
    }

    private void audit(String line) {
        plugin.getLogger().info("Incarcator: " + line);
        try {
            File f = new File(plugin.getDataFolder(), "charger-audit.log");
            Files.write(f.toPath(), (java.time.Instant.now() + " " + line + "\n").getBytes(StandardCharsets.UTF_8),
                StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException ignored) {
            // jurnalul din fisier e suplimentar
        }
    }

    private boolean console(String cmd) {
        try {
            return Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd);
        } catch (RuntimeException ex) {
            return false;
        }
    }

    // ------------------------------------------------------------------ terminal

    private void open(String name, String key, int entity, double capUnits, double curUnits, boolean electric, boolean active, String vname) {
        Player p = Bukkit.getPlayerExact(name);
        if (p == null) return;
        Offer o = new Offer();
        o.key = key;
        o.entity = entity;
        o.capUnits = capUnits;
        o.curUnits = curUnits;
        o.electric = electric;
        o.at = System.currentTimeMillis();
        if (entity >= 0) offers.put(p.getUniqueId(), o);
        else offers.remove(p.getUniqueId());
        JsonObject j = new JsonObject();
        j.addProperty("key", key);
        j.addProperty("entity", entity);
        j.addProperty("vehicle", vname.replace('_', ' ').trim());
        j.addProperty("capKwh", capUnits / 1000.0);
        j.addProperty("curKwh", curUnits / 1000.0);
        j.addProperty("electric", electric);
        j.addProperty("active", active || charging.containsKey(p.getUniqueId()));
        j.addProperty("price", price(key));
        j.addProperty("kw", power(key));
        j.addProperty("max", cfg.getDouble("max-kwh", 100));
        j.addProperty("cash", plugin.money().balance(p.getUniqueId()));
        j.addProperty("bank", plugin.bank().balance(p.getUniqueId()));
        j.addProperty("card", PayModule.instance != null && PayModule.instance.cardOk(p));
        j.addProperty("cashOk", method("cash"));
        j.addProperty("cardOk", method("card"));
        j.addProperty("admin", isAdmin(p));
        j.addProperty("pmin", cfg.getDouble("price-min", 0.1));
        j.addProperty("pmax", cfg.getDouble("price-max", 50));
        Charging c = charging.get(p.getUniqueId());
        if (c != null) {
            j.addProperty("bought", c.kwh);
            j.addProperty("done", c.delivered / 1000.0);
            j.addProperty("batt", ChargeTariff.batteryPercent(c.capUnits, c.curUnits, c.delivered));
        }
        send(p, "open", j);
    }

    private void setTariff(Player p, JsonObject j) {
        if (!isAdmin(p)) {
            reply(p, false, "Nu ai dreptul sa schimbi tariful.");
            return;
        }
        String key = str(j, "key", "");
        if (!key.matches("-?\\d+:-?\\d+:-?\\d+")) return;
        double oldP = price(key);
        double oldKw = power(key);
        double np = ChargeTariff.clampPrice(num(j, "price", oldP), cfg.getDouble("price-min", 0.1), cfg.getDouble("price-max", 50));
        double nk = ChargeTariff.clampPower(num(j, "kw", oldKw), cfg.getDouble("power-min", 3.7), cfg.getDouble("power-max", 150));
        data.set(skey(key) + ".price", np);
        data.set(skey(key) + ".kw", nk);
        saveData();
        audit(p.getName() + " a schimbat statia " + key + ": " + oldP + " -> " + np + " lei/kWh, " + oldKw + " -> " + nk + " kW");
        JsonObject o = new JsonObject();
        o.addProperty("ok", true);
        o.addProperty("msg", "Tarif salvat: " + np + " lei/kWh, " + nk + " kW.");
        o.addProperty("price", np);
        o.addProperty("kw", nk);
        o.addProperty("end", false);
        send(p, "result", o);
    }

    // ------------------------------------------------------------------ plata si incarcare

    private void reply(Player p, boolean ok, String msg) {
        JsonObject o = new JsonObject();
        o.addProperty("ok", ok);
        o.addProperty("msg", msg);
        o.addProperty("end", false);
        send(p, "result", o);
    }

    private void buy(Player p, JsonObject j) {
        long now = System.currentTimeMillis();
        UUID u = p.getUniqueId();
        if (now - lastBuy.getOrDefault(u, 0L) < 1200) return;
        lastBuy.put(u, now);
        if (charging.containsKey(u)) {
            reply(p, false, "Incarci deja un vehicul: opreste-l sau asteapta sa se termine.");
            return;
        }
        Offer o = offers.get(u);
        String key = str(j, "key", "");
        if (o == null || !o.key.equals(key) || now - o.at > 120_000L) {
            reply(p, false, "Apropie-te de incarcator si deschide din nou terminalul.");
            return;
        }
        if (!o.electric) {
            reply(p, false, "Acest vehicul nu e electric.");
            return;
        }
        String method = "card".equals(str(j, "method", "cash")) ? "card" : "cash";
        if (!method(method)) {
            reply(p, false, "Metoda de plata nu e acceptata aici.");
            return;
        }
        double free = Math.max(0, o.capUnits - o.curUnits) / 1000.0;
        double kwh = ChargeTariff.buyable(num(j, "kwh", 0), cfg.getDouble("max-kwh", 100), free);
        if (kwh < 0.1) {
            reply(p, false, free < 0.1 ? "Bateria este deja plina." : "Alege cati kWh vrei.");
            return;
        }
        double price = price(key);
        double cost = ChargeTariff.cost(kwh, price);
        PayModule.Charge ch = PayModule.instance.charge(p, method, cost, "Incarcare " + kwh + " kWh");
        if (!ch.ok) {
            reply(p, false, ch.message);
            return;
        }
        int tx = nextTx++;
        int ups = ChargeTariff.unitsPerSecond(power(key), cfg.getDouble("time-scale", 60));
        boolean started = console("fcchgmod start " + p.getName() + " " + key + " " + (int) Math.round(kwh * 1000) + " " + tx + " " + ups);
        if (!started) {
            PayModule.instance.refund(p, ch.card, cost);
            reply(p, false, "Incarcatorul nu poate porni acum. Banii au fost returnati.");
            return;
        }
        Charging c = new Charging();
        c.player = u;
        c.key = key;
        c.entity = o.entity;
        c.tx = tx;
        c.card = ch.card;
        c.kwh = kwh;
        c.paid = cost;
        c.price = price;
        c.capUnits = o.capUnits;
        c.curUnits = o.curUnits;
        charging.put(u, c);
        audit(p.getName() + " tx#" + tx + " statia " + key + ": " + kwh + " kWh, " + cost + " lei (" + method + ")");
        JsonObject r = new JsonObject();
        r.addProperty("ok", true);
        r.addProperty("end", false);
        r.addProperty("msg", "Plata acceptata. Cablul s-a conectat.");
        r.addProperty("kwh", kwh);
        r.addProperty("cost", cost);
        send(p, "result", r);
    }

    /** Raport de la mod: unitati livrate pana acum (1 kWh = 1000). La final returnam ce nu s-a livrat. */
    private void report(String playerName, int tx, int units, boolean done) {
        Player p = Bukkit.getPlayerExact(playerName);
        UUID u = p != null ? p.getUniqueId() : Bukkit.getOfflinePlayer(playerName).getUniqueId();
        Charging c = charging.get(u);
        if (c == null || c.tx != tx || c.closed) return;
        c.delivered = Math.max(c.delivered, Math.min(c.kwh * 1000.0, units));
        c.touched = System.currentTimeMillis();
        if (done) {
            close(c, p);
            return;
        }
        if (p == null) return;
        JsonObject o = new JsonObject();
        o.addProperty("bought", c.kwh);
        o.addProperty("done", c.delivered / 1000.0);
        o.addProperty("cost", ChargeTariff.cost(c.delivered / 1000.0, c.price));
        o.addProperty("batt", ChargeTariff.batteryPercent(c.capUnits, c.curUnits, c.delivered));
        o.addProperty("end", false);
        send(p, "progress", o);
    }

    private void close(Charging c, Player p) {
        if (c.closed) return;
        c.closed = true;
        charging.remove(c.player);
        double delivered = ChargeTariff.kwh(c.delivered / 1000.0);
        double used = Math.min(c.paid, ChargeTariff.cost(c.delivered / 1000.0, c.price));
        used = ChargeTariff.money(used);
        double back = ChargeTariff.refund(c.paid, c.delivered / 1000.0, c.price);
        if (back > 0.009) {
            if (p != null) PayModule.instance.refund(p, c.card, back);
            else PayModule.instance.refund(c.player, c.card, back);
        }
        if (used > 0.009) {
            plugin.service().logTransaction(c.player, c.card ? "EV_CARD" : "EV_CASH", used, "Incarcator EV", delivered + " kWh");
        }
        audit("tx#" + c.tx + " inchis: " + delivered + " kWh, " + used + " lei, returnat " + back);
        if (plugin.notifications() != null) {
            plugin.notifications().send(c.player, NotifyModule.Type.MONEY, "Incarcare EV",
                "Ai incarcat " + delivered + " kWh pentru " + used + " lei" + (back > 0.009 ? " (returnat " + back + " lei)" : "") + ".", "money");
        }
        if (p == null) return;
        JsonObject o = new JsonObject();
        o.addProperty("ok", true);
        o.addProperty("end", true);
        o.addProperty("kwh", delivered);
        o.addProperty("cost", used);
        o.addProperty("back", back);
        o.addProperty("bought", c.kwh);
        o.addProperty("batt", ChargeTariff.batteryPercent(c.capUnits, c.curUnits, c.delivered));
        o.addProperty("msg", back > 0.009
            ? "Incarcare oprita: " + delivered + " kWh pentru " + used + " lei. Ti-am returnat " + back + " lei."
            : "Ai incarcat " + delivered + " kWh pentru " + used + " lei.");
        send(p, "result", o);
        send(p, "progress", endProgress(delivered, used));
    }

    private JsonObject endProgress(double kwh, double cost) {
        JsonObject o = new JsonObject();
        o.addProperty("bought", kwh);
        o.addProperty("done", kwh);
        o.addProperty("cost", cost);
        o.addProperty("end", true);
        return o;
    }

    /** Daca modul nu mai raporteaza (oprit, crash), inchidem dupa un timp si returnam ce nu s-a livrat. */
    private void timeouts() {
        long now = System.currentTimeMillis();
        for (Charging c : new ArrayList<>(charging.values())) {
            if (now - c.touched > 60_000L) close(c, Bukkit.getPlayer(c.player));
        }
        offers.values().removeIf(o -> now - o.at > 600_000L);
    }

    /** Trimite clientilor cablurile active ca sa le deseneze (la fiecare secunda, si o lista goala la final). */
    private void tickCables() {
        if (charging.isEmpty() && !cablesSent) return;
        JsonArray arr = new JsonArray();
        for (Charging c : charging.values()) {
            String[] k = c.key.split(":");
            if (k.length != 3) continue;
            JsonObject o = new JsonObject();
            o.addProperty("x", Integer.parseInt(k[0]));
            o.addProperty("y", Integer.parseInt(k[1]));
            o.addProperty("z", Integer.parseInt(k[2]));
            o.addProperty("e", c.entity);
            o.addProperty("p", Math.min(1.0, c.delivered / Math.max(1.0, c.kwh * 1000.0)));
            arr.add(o);
        }
        JsonObject msg = new JsonObject();
        msg.add("c", arr);
        for (Player p : Bukkit.getOnlinePlayers()) send(p, "cables", msg);
        cablesSent = !charging.isEmpty();
    }

    @Override
    public void disable() {
        for (Charging c : new ArrayList<>(charging.values())) close(c, Bukkit.getPlayer(c.player));
    }
}
