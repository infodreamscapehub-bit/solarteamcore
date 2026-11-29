package ro.solarstudios.flowcity.bridge.payday;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import ro.solarstudios.flowcity.bridge.core.Commands;
import ro.solarstudios.flowcity.bridge.core.ModConfig;
import ro.solarstudios.flowcity.bridge.hype.HypeModule;
import ro.solarstudios.flowcity.bridge.mdt.MdtModule;
import ro.solarstudios.flowcity.bridge.module.JsonModule;
import ro.solarstudios.flowcity.bridge.notify.NotifyAction;
import ro.solarstudios.flowcity.bridge.notify.NotifyApi;
import ro.solarstudios.flowcity.bridge.notify.NotifyCategory;
import ro.solarstudios.flowcity.bridge.notify.NotifyModule;
import ro.solarstudios.flowcity.bridge.payday.PaydayRules.Tier;

/**
 * PayDay FlowCity, emis de "Primaria FlowCity". Doua sisteme, ambele cu banii virati DIRECT in contul bancar (tip PAYDAY in
 * istoricul bancar), cu notificare laterala (NotifyApi) si mesaj stilizat in chat:
 *
 * <ul>
 *   <li><b>AUTOMAT</b>: la fiecare {@code interval-minutes}, doar daca sunt cel putin {@code automatic.min-players} jucatori ACTIVI
 *       (nemiscati = AFK nu se numara). Salariul de baza (grup / grad MDT / nivel de job) se inmulteste cu treapta atinsa
 *       (5, 10, 20... jucatori). Daca pragul nu e atins, plata se sare (log in consola + jurnal), fara spam in chat.</li>
 *   <li><b>MANUAL</b>: din FAdmin &gt; PayDay (nu din chat): tinta (toti cei online / grup / jucator), suma sau "salariul normal",
 *       motiv, previzualizare si confirmare. Cere {@code flowcity.payday.admin}; limitele si totul se valideaza pe server.</li>
 * </ul>
 * Jucatorii nu pot modifica nimic; clientul nu trimite niciodata sume catre jucatori, doar cere (si serverul decide).
 */
public final class PaydayModule extends JsonModule {
    private YamlConfiguration cfg;
    private final Map<UUID, Integer> minutes = new HashMap<>();
    private final Map<UUID, Integer> idle = new HashMap<>();
    private final Map<UUID, String> lastPos = new HashMap<>();
    private final Map<UUID, Long> lastManual = new HashMap<>();
    private int cycleLeft;
    private final List<JsonObject> journal = new ArrayList<>();

    @Override
    public String id() {
        return "payday";
    }

    @Override
    protected void onEnable() {
        cfg = ModConfig.load(plugin, "payday");
        loadJournal();
        if (!cfg.getBoolean("enabled", true)) return;
        cycleLeft = Math.max(1, cfg.getInt("interval-minutes", 60));
        Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 20L * 60, 20L * 60);
        on("adm.get", (p, j) -> {
            if (admin(p)) sendState(p, null);
        });
        on("adm.auto", (p, j) -> adminAuto(p, j));
        on("adm.cfg", (p, j) -> adminCfg(p, j));
        on("adm.preview", (p, j) -> adminManual(p, j, false));
        on("adm.send", (p, j) -> adminManual(p, j, true));
        Commands.register(plugin, "payday", null, (s, c, l, a) -> {
            if (a.length >= 1 && "reload".equalsIgnoreCase(a[0]) && s.hasPermission("flowcity.payday.admin")) {
                cfg = ModConfig.load(plugin, "payday");
                s.sendMessage("§aPayDay reincarcat.");
                return true;
            }
            if (a.length >= 1 && "auto".equalsIgnoreCase(a[0]) && s.hasPermission("flowcity.payday.admin")) {
                boolean ran = runAutomatic(s.getName());
                s.sendMessage(ran ? "§aPayDay automat rulat." : "§ePayDay sarit (prag de jucatori neatins) — vezi consola.");
                return true;
            }
            if (a.length >= 1 && ("test".equalsIgnoreCase(a[0]) || "now".equalsIgnoreCase(a[0])) && s.hasPermission("flowcity.payday.admin")) {
                Player t = a.length >= 2 ? Bukkit.getPlayerExact(a[1]) : (s instanceof Player ? (Player) s : null);
                if (t == null) {
                    s.sendMessage("§cFolosire: /payday " + a[0] + " <jucator> (jucatorul trebuie sa fie online)");
                    return true;
                }
                int gross = salary(t);
                int tax = PaydayRules.tax(gross, cfg.getDouble("tax-percent", 5));
                if ("now".equalsIgnoreCase(a[0])) {
                    credit(t, gross, tax, "MANUAL", "Plata de test", "", null, online().size());
                    s.sendMessage("§aPayDay platit acum lui " + t.getName() + ".");
                } else {
                    announce(t, gross - tax, gross, tax, plugin.bank().balance(t.getUniqueId()), "MANUAL", "Notificare de test", "", true);
                    s.sendMessage("§aNotificare PayDay de test trimisa lui " + t.getName() + " (fara bani).");
                }
                return true;
            }
            if (!(s instanceof Player)) return true;
            Player p = (Player) s;
            int act = activePlayers().size();
            int min = cfg.getInt("automatic.min-players", 5);
            Tier t = PaydayRules.tierFor(act, tiers());
            int gross = PaydayRules.automatic(salary(p), t);
            String state = !autoOn() ? "§coprit" : (PaydayRules.shouldRun(act, min) ? "§aactiv" : "§eastept " + min + " jucatori activi");
            p.sendMessage("§6[Primăria FlowCity] §fPayDay: §a" + PaydayRules.money(gross) + " lei brut §7| urmatorul peste §f" + cycleLeft
                + " min §7| jucatori activi §f" + act + "/" + min + " §7| " + state);
            return true;
        }, null, "salariu");
    }

    private boolean autoOn() {
        return cfg.getBoolean("automatic.enabled", true);
    }

    private static boolean admin(Player p) {
        return p.isOp() || p.hasPermission("flowcity.payday.admin");
    }

    private List<Tier> tiers() {
        return PaydayRules.parseTiers(cfg.getMapList("automatic.tiers"));
    }

    // ------------------------------------------------------------------ salariu

    /** Salariul brut: grupul cel mai bine platit, plus gradul de politie si nivelul profesional, daca sunt pornite. */
    private int salary(Player p) {
        int best = cfg.getInt("base-salary", 200);
        ConfigurationSection g = cfg.getConfigurationSection("groups");
        if (g != null) {
            for (String k : g.getKeys(false)) {
                if (p.hasPermission("flowcity.payday." + k)) best = Math.max(best, g.getInt(k));
            }
        }
        if (cfg.getBoolean("bonuses.use-mdt-rank", true) && MdtModule.instance != null) {
            best = Math.max(best, Math.max(0, MdtModule.instance.rankSalary(p)));
        }
        int perLevel = cfg.getInt("bonuses.per-job-level", 0);
        int maxLevel = cfg.getInt("bonuses.max-job-level", 20);
        if (perLevel > 0) {
            int lvl = Math.min(maxLevel, Math.max(0, jobLevel(p)));
            best += perLevel * lvl;
        }
        return Math.max(0, best);
    }

    /** Nivelul profesional din FJobs la jobul curent (0 daca nu are job sau modulul lipseste). */
    private int jobLevel(Player p) {
        try {
            ro.solarstudios.flowcity.bridge.fjobs.FJobsModule f = ro.solarstudios.flowcity.bridge.fjobs.FJobsModule.instance;
            return f == null ? 0 : f.currentJobLevel(p);
        } catch (RuntimeException | NoClassDefFoundError ex) {
            return 0;
        }
    }

    /** Conditiile din config pentru plata automata: permisiune obligatorie si salariu minim. */
    private boolean eligible(Player p, int gross) {
        String perm = cfg.getString("require-permission", "");
        if (perm != null && !perm.isEmpty() && !p.hasPermission(perm)) return false;
        return gross >= cfg.getInt("min-salary", 1);
    }

    // ------------------------------------------------------------------ ceas + automat

    private List<Player> online() {
        return new ArrayList<>(Bukkit.getOnlinePlayers());
    }

    /** Jucatorii online care nu sunt AFK. */
    private List<Player> activePlayers() {
        int afk = cfg.getInt("afk-minutes", 5);
        List<Player> out = new ArrayList<>();
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (idle.getOrDefault(p.getUniqueId(), 0) < afk) out.add(p);
        }
        return out;
    }

    private void tick() {
        int afk = cfg.getInt("afk-minutes", 5);
        for (Player p : Bukkit.getOnlinePlayers()) {
            UUID u = p.getUniqueId();
            org.bukkit.Location l = p.getLocation();
            String pos = l.getBlockX() + "," + l.getBlockY() + "," + l.getBlockZ() + "," + (int) (l.getYaw() / 15);
            if (pos.equals(lastPos.get(u))) idle.merge(u, 1, Integer::sum);
            else idle.put(u, 0);
            lastPos.put(u, pos);
            if (idle.getOrDefault(u, 0) >= afk) continue;
            minutes.merge(u, 1, Integer::sum);
        }
        minutes.keySet().removeIf(u -> Bukkit.getPlayer(u) == null);
        idle.keySet().removeIf(u -> Bukkit.getPlayer(u) == null);
        lastPos.keySet().removeIf(u -> Bukkit.getPlayer(u) == null);
        if (!autoOn()) return;
        cycleLeft--;
        if (cycleLeft <= 0) runAutomatic("automat");
    }

    /** O runda de payday automat. Fals daca s-a sarit (prea putini jucatori activi). */
    private boolean runAutomatic(String by) {
        int interval = Math.max(1, cfg.getInt("interval-minutes", 60));
        int retry = cfg.getInt("automatic.retry-minutes", 5);
        int min = cfg.getInt("automatic.min-players", 5);
        List<Player> act = activePlayers();
        if (!PaydayRules.shouldRun(act.size(), min)) {
            String msg = "Payday sarit: sunt " + act.size() + "/" + min + " jucatori activi";
            plugin.getLogger().info(msg);
            record("SKIP", by, "toti activi", 0, 0, msg);
            cycleLeft = retry > 0 ? retry : interval;
            return false;
        }
        Tier t = PaydayRules.tierFor(act.size(), tiers());
        int need = cfg.getInt("automatic.require-active-minutes", 10);
        int paid = 0;
        long total = 0;
        for (Player p : act) {
            if (minutes.getOrDefault(p.getUniqueId(), 0) < need) continue;
            int gross = PaydayRules.automatic(salary(p), t);
            if (!eligible(p, gross)) continue;
            int tax = PaydayRules.tax(gross, cfg.getDouble("tax-percent", 5));
            if (credit(p, gross, tax, "AUTOMAT", tierText(t), "", t, act.size())) {
                paid++;
                total += gross - tax;
                minutes.put(p.getUniqueId(), 0);
            }
        }
        String note = "treapta " + (t.min > 0 ? t.min + "+" : "baza") + " (" + PaydayRules.mult(t.mult) + (t.flat > 0 ? " +" + t.flat : "") + ")"
            + ", " + act.size() + " activi";
        plugin.getLogger().info("Payday automat: " + paid + " jucatori, " + PaydayRules.money(total) + " lei, " + note);
        record("AUTO", by, "activi >= " + min, paid, total, note);
        cycleLeft = interval;
        return true;
    }

    private static String tierText(Tier t) {
        String base = t.min > 0 ? "Treapta " + t.min + "+ jucatori (" + PaydayRules.mult(t.mult) + (t.flat > 0 ? ", +" + t.flat + " lei" : "") + ")"
            : "Treapta de baza (x1)";
        return t.label.isEmpty() ? base : base + " · " + t.label;
    }

    // ------------------------------------------------------------------ plata

    /** Vireaza net = brut - impozit in cont, il trece in istoric si anunta jucatorul (notificare + chat). */
    private boolean credit(Player p, int gross, int tax, String kind, String detail, String reason, Tier tier, int players) {
        int net = gross - tax;
        if (net <= 0) return false;
        UUID u = p.getUniqueId();
        if (plugin.bank() == null || !plugin.bank().deposit(u, net)) {
            p.sendMessage("§cPayDay: nu am putut vira salariul in cont.");
            return false;
        }
        double balance = plugin.bank().balance(u);
        String issuer = cfg.getString("chat.issuer", "Primăria FlowCity");
        if (HypeModule.instance != null) HypeModule.instance.logTx(u, "PAYDAY", net, issuer);
        if (plugin.service() != null) {
            plugin.service().logTransaction(u, "PAYDAY", net, issuer, "PayDay " + kind + ", brut " + gross + ", impozit " + tax);
        }
        announce(p, net, gross, tax, balance, kind, detail, reason, false);
        return true;
    }

    /** Notificarea laterala (NotifyApi) + mesajul stilizat din chat, "Primaria FlowCity". */
    private void announce(Player p, int net, int gross, int tax, double balance, String kind, String detail, String reason, boolean test) {
        String issuer = cfg.getString("chat.issuer", "Primăria FlowCity");
        String title = cfg.getString("messages.title", issuer);
        String source = cfg.getString("messages.source", "PayDay");
        String type = "PayDay " + kind;
        String text = (test ? "TEST " : "") + "+" + PaydayRules.money(net) + " lei"
            + "|" + issuer + " · " + type
            + "|Sold nou: " + PaydayRules.money(balance) + " lei"
            + (tax > 0 ? "|Brut " + PaydayRules.money(gross) + " lei, impozit " + PaydayRules.money(tax) + " lei" : "")
            + (reason.isEmpty() ? "" : "|" + reason);
        if (NotifyApi.ready()) {
            NotifyApi.to(p).category(NotifyCategory.PAYDAY).title(title).text(text).sound("payday")
                .action(NotifyAction.open("app:bank", "Vezi tranzacția")).send();
        } else if (plugin.notifications() != null) {
            plugin.notifications().send(p.getUniqueId(), NotifyModule.Type.PAYDAY, title, text, "payday", "bank");
        }
        if (!cfg.getBoolean("chat.enabled", true)) return;
        Map<String, String> v = new LinkedHashMap<>();
        v.put("issuer", issuer);
        v.put("source", source);
        v.put("type", type);
        v.put("kind", kind);
        v.put("net", PaydayRules.money(net));
        v.put("gross", PaydayRules.money(gross));
        v.put("tax", PaydayRules.money(tax));
        v.put("balance", PaydayRules.money(balance));
        v.put("detail", detail == null ? "" : detail);
        v.put("reason", reason == null ? "" : reason);
        List<String> lines = PaydayRules.chatLines(cfg.getStringList("chat.lines"), v);
        if (lines.isEmpty() && cfg.getStringList("chat.lines").isEmpty()) {
            p.sendMessage("§6[" + issuer + "] §f" + type + ": §a+" + PaydayRules.money(net) + " lei §7(sold " + PaydayRules.money(balance) + ")");
            return;
        }
        for (String s : lines) p.sendMessage(s);
    }

    // ------------------------------------------------------------------ manual (din FAdmin)

    private enum Kind { ALL, GROUP, PLAYER }

    /** Rezultatul unei cereri manuale: destinatarii si sumele brute individuale. */
    private static final class Plan {
        final List<Player> to = new ArrayList<>();
        final List<Integer> gross = new ArrayList<>();
        long total;
        long maxOne;
        String error;
        String label = "";
    }

    private Plan plan(JsonObject j) {
        Plan pl = new Plan();
        Kind kind;
        try {
            kind = Kind.valueOf(str(j, "kind", "ALL").toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            pl.error = "Tinta invalida.";
            return pl;
        }
        String arg = str(j, "target", "").trim();
        List<Player> targets = new ArrayList<>();
        switch (kind) {
            case ALL:
                targets.addAll(Bukkit.getOnlinePlayers());
                pl.label = "toti cei online";
                break;
            case GROUP: {
                String key = arg.toLowerCase(Locale.ROOT);
                ConfigurationSection g = cfg.getConfigurationSection("groups");
                if (g == null || !g.contains(key)) {
                    pl.error = "Grup necunoscut: " + arg;
                    return pl;
                }
                for (Player p : Bukkit.getOnlinePlayers()) if (p.hasPermission("flowcity.payday." + key)) targets.add(p);
                pl.label = "grup " + key;
                break;
            }
            default: {
                Player p = Bukkit.getPlayerExact(arg);
                if (p == null) {
                    pl.error = "Jucatorul \"" + arg + "\" nu e online.";
                    return pl;
                }
                targets.add(p);
                pl.label = p.getName();
            }
        }
        boolean normal = "normal".equalsIgnoreCase(str(j, "mode", "fixed"));
        long amount = (long) num(j, "amount", 0);
        if (!normal && amount > Integer.MAX_VALUE / 4) amount = Integer.MAX_VALUE / 4;
        double taxPct = cfg.getDouble("manual.tax-percent", 0);
        for (Player p : targets) {
            int g = normal ? salary(p) : (int) amount;
            if (g <= 0) continue;
            pl.to.add(p);
            pl.gross.add(g);
            int net = g - PaydayRules.tax(g, taxPct);
            pl.total += net;
            pl.maxOne = Math.max(pl.maxOne, g);
        }
        pl.error = PaydayRules.checkManual(pl.maxOne, pl.total, pl.to.size(), cfg.getLong("manual.max-per-player", 5000),
            cfg.getLong("manual.max-total", 100000));
        return pl;
    }

    private void adminManual(Player admin, JsonObject j, boolean send) {
        if (!admin(admin)) return;
        Plan pl = plan(j);
        JsonObject res = new JsonObject();
        res.addProperty("send", send);
        if (pl.error != null) {
            res.addProperty("ok", false);
            res.addProperty("msg", pl.error);
            sendState(admin, res);
            return;
        }
        if (!send) {
            res.addProperty("ok", true);
            res.addProperty("count", pl.to.size());
            res.addProperty("total", pl.total);
            res.addProperty("max", pl.maxOne);
            JsonArray names = new JsonArray();
            for (int i = 0; i < Math.min(8, pl.to.size()); i++) names.add(pl.to.get(i).getName());
            res.add("names", names);
            res.addProperty("msg", "Previzualizare: " + pl.to.size() + " jucatori, total " + PaydayRules.money(pl.total) + " lei (net).");
            sendState(admin, res);
            return;
        }
        long expect = (long) num(j, "expect", -1);
        if (expect != pl.total) {
            res.addProperty("ok", false);
            res.addProperty("msg", "Datele s-au schimbat de la previzualizare. Apasa din nou PREVIZUALIZEAZA.");
            sendState(admin, res);
            return;
        }
        long now = System.currentTimeMillis();
        long cool = cfg.getLong("manual.cooldown-seconds", 5) * 1000L;
        if (now - lastManual.getOrDefault(admin.getUniqueId(), 0L) < cool) {
            res.addProperty("ok", false);
            res.addProperty("msg", "Asteapta cateva secunde intre doua plati.");
            sendState(admin, res);
            return;
        }
        lastManual.put(admin.getUniqueId(), now);
        String reason = PaydayRules.cleanReason(str(j, "reason", ""), 60);
        double taxPct = cfg.getDouble("manual.tax-percent", 0);
        int paid = 0;
        long total = 0;
        int online = online().size();
        for (int i = 0; i < pl.to.size(); i++) {
            Player p = pl.to.get(i);
            if (!p.isOnline()) continue;
            int g = pl.gross.get(i);
            int tax = PaydayRules.tax(g, taxPct);
            String detail = "Plata manuala de la " + (cfg.getBoolean("manual.show-admin", false) ? admin.getName() : "administratie");
            if (credit(p, g, tax, "MANUAL", detail, reason, null, online)) {
                paid++;
                total += g - tax;
            }
        }
        String note = pl.label + (reason.isEmpty() ? "" : " · " + reason);
        plugin.getLogger().info("Payday manual de " + admin.getName() + ": " + paid + " jucatori, " + PaydayRules.money(total) + " lei (" + note + ")");
        record("MANUAL", admin.getName(), pl.label, paid, total, reason);
        res.addProperty("ok", true);
        res.addProperty("sent", true);
        res.addProperty("msg", "Trimis: " + paid + " jucatori, " + PaydayRules.money(total) + " lei (net).");
        sendState(admin, res);
    }

    private void adminAuto(Player p, JsonObject j) {
        if (!admin(p)) return;
        String op = str(j, "op", "");
        JsonObject res = new JsonObject();
        res.addProperty("ok", true);
        if ("toggle".equals(op)) {
            boolean on = !autoOn();
            cfg.set("automatic.enabled", on);
            ModConfig.save(cfg, plugin, "payday");
            cycleLeft = Math.max(1, cfg.getInt("interval-minutes", 60));
            record("CONFIG", p.getName(), "automat", 0, 0, on ? "pornit" : "oprit");
            res.addProperty("msg", "PayDay automat " + (on ? "pornit." : "oprit."));
        } else if ("run".equals(op)) {
            boolean ran = runAutomatic(p.getName());
            res.addProperty("ok", ran);
            res.addProperty("msg", ran ? "PayDay automat rulat acum." : "Sarit: prea putini jucatori activi.");
        }
        sendState(p, res);
    }

    /** Reglaje din GUI (pasi +/-): prag, interval, timp activ, limite manuale si treptele. Toate valorile se limiteaza pe server. */
    private void adminCfg(Player p, JsonObject j) {
        if (!admin(p)) return;
        String key = str(j, "key", "");
        int d = (int) PaydayRules.clamp((long) num(j, "delta", 0), -100000, 100000);
        switch (key) {
            case "min":
                cfg.set("automatic.min-players", (int) PaydayRules.clamp(cfg.getInt("automatic.min-players", 5) + d, 1, 100));
                break;
            case "interval": {
                int v = (int) PaydayRules.clamp(cfg.getInt("interval-minutes", 60) + d, 5, 720);
                cfg.set("interval-minutes", v);
                cycleLeft = Math.min(cycleLeft, v);
                break;
            }
            case "retry":
                cfg.set("automatic.retry-minutes", (int) PaydayRules.clamp(cfg.getInt("automatic.retry-minutes", 5) + d, 0, 120));
                break;
            case "active":
                cfg.set("automatic.require-active-minutes", (int) PaydayRules.clamp(cfg.getInt("automatic.require-active-minutes", 10) + d, 0, 120));
                break;
            case "maxPer":
                cfg.set("manual.max-per-player", PaydayRules.clamp(cfg.getLong("manual.max-per-player", 5000) + d, 0, 10_000_000));
                break;
            case "maxTotal":
                cfg.set("manual.max-total", PaydayRules.clamp(cfg.getLong("manual.max-total", 100000) + d, 0, 100_000_000));
                break;
            case "tier":
            case "tier.add":
            case "tier.del":
                editTier(key, (int) num(j, "i", -1), str(j, "f", ""), d);
                break;
            default:
                return;
        }
        ModConfig.save(cfg, plugin, "payday");
        sendState(p, null);
    }

    private void editTier(String key, int idx, String field, int d) {
        List<Map<String, Object>> list = new ArrayList<>();
        for (Tier t : tiers()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("players", t.min);
            m.put("multiplier", t.mult);
            m.put("flat", t.flat);
            m.put("label", t.label);
            list.add(m);
        }
        if ("tier.add".equals(key)) {
            if (list.size() >= 12) return;
            Map<String, Object> last = list.isEmpty() ? null : list.get(list.size() - 1);
            int pl = last == null ? 5 : Math.min(200, ((Number) last.get("players")).intValue() + 5);
            for (Map<String, Object> m : list) if (((Number) m.get("players")).intValue() == pl) return;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("players", pl);
            m.put("multiplier", last == null ? 1.0 : last.get("multiplier"));
            m.put("flat", last == null ? 0 : last.get("flat"));
            m.put("label", "");
            list.add(m);
        } else if (idx < 0 || idx >= list.size()) {
            return;
        } else if ("tier.del".equals(key)) {
            list.remove(idx);
        } else {
            Map<String, Object> m = list.get(idx);
            switch (field) {
                case "players": {
                    int v = (int) PaydayRules.clamp(((Number) m.get("players")).intValue() + d, 1, 200);
                    for (int i = 0; i < list.size(); i++) if (i != idx && ((Number) list.get(i).get("players")).intValue() == v) return;
                    m.put("players", v);
                    break;
                }
                case "mult":
                    m.put("multiplier", PaydayRules.stepMult(((Number) m.get("multiplier")).doubleValue(), d));
                    break;
                case "flat":
                    m.put("flat", (int) PaydayRules.clamp(((Number) m.get("flat")).intValue() + d, 0, 100000));
                    break;
                default:
                    return;
            }
        }
        list.sort((a, b) -> ((Number) a.get("players")).intValue() - ((Number) b.get("players")).intValue());
        cfg.set("automatic.tiers", list);
    }

    // ------------------------------------------------------------------ stare pentru GUI + jurnal

    private void sendState(Player p, JsonObject result) {
        JsonObject o = new JsonObject();
        JsonObject a = new JsonObject();
        List<Player> act = activePlayers();
        int min = cfg.getInt("automatic.min-players", 5);
        Tier t = PaydayRules.tierFor(act.size(), tiers());
        a.addProperty("enabled", autoOn());
        a.addProperty("minPlayers", min);
        a.addProperty("interval", cfg.getInt("interval-minutes", 60));
        a.addProperty("left", cycleLeft);
        a.addProperty("active", act.size());
        a.addProperty("online", Bukkit.getOnlinePlayers().size());
        a.addProperty("ready", PaydayRules.shouldRun(act.size(), min));
        a.addProperty("tier", tierText(t));
        a.addProperty("mult", PaydayRules.mult(t.mult));
        a.addProperty("needActive", cfg.getInt("automatic.require-active-minutes", 10));
        a.addProperty("retry", cfg.getInt("automatic.retry-minutes", 5));
        o.add("auto", a);
        JsonArray ts = new JsonArray();
        for (Tier x : tiers()) {
            JsonObject e = new JsonObject();
            e.addProperty("min", x.min);
            e.addProperty("mult", PaydayRules.mult(x.mult));
            e.addProperty("flat", x.flat);
            e.addProperty("label", x.label);
            ts.add(e);
        }
        o.add("tiers", ts);
        JsonObject m = new JsonObject();
        m.addProperty("maxPer", cfg.getLong("manual.max-per-player", 5000));
        m.addProperty("maxTotal", cfg.getLong("manual.max-total", 100000));
        m.addProperty("tax", cfg.getDouble("manual.tax-percent", 0));
        o.add("manual", m);
        List<Map.Entry<String, Integer>> gl = new ArrayList<>();
        ConfigurationSection g = cfg.getConfigurationSection("groups");
        if (g != null) for (String k : g.getKeys(false)) gl.add(new java.util.AbstractMap.SimpleEntry<>(k, g.getInt(k)));
        gl.sort((x, y) -> y.getValue() - x.getValue());
        JsonArray ga = new JsonArray();
        for (Map.Entry<String, Integer> e : gl) {
            JsonObject r = new JsonObject();
            r.addProperty("key", e.getKey());
            r.addProperty("salary", e.getValue());
            ga.add(r);
        }
        o.add("groups", ga);
        JsonArray la = new JsonArray();
        synchronized (journal) {
            for (int i = 0; i < Math.min(60, journal.size()); i++) la.add(journal.get(i));
        }
        o.add("log", la);
        if (result != null) o.add("result", result);
        send(p, "adm", o);
    }

    private void record(String type, String by, String target, int count, long total, String note) {
        JsonObject e = new JsonObject();
        e.addProperty("ts", System.currentTimeMillis());
        e.addProperty("type", type);
        e.addProperty("by", by);
        e.addProperty("target", target);
        e.addProperty("n", count);
        e.addProperty("total", total);
        e.addProperty("note", note == null ? "" : note);
        synchronized (journal) {
            journal.add(0, e);
            while (journal.size() > 200) journal.remove(journal.size() - 1);
        }
        saveJournal();
    }

    private Path journalFile() {
        return plugin.getDataFolder().toPath().resolve("payday-log.json");
    }

    private void loadJournal() {
        try {
            Path f = journalFile();
            if (!Files.exists(f)) return;
            JsonElement e = new JsonParser().parse(new String(Files.readAllBytes(f), StandardCharsets.UTF_8));
            if (e.isJsonArray()) {
                for (JsonElement x : e.getAsJsonArray()) if (x.isJsonObject()) journal.add(x.getAsJsonObject());
            }
        } catch (IOException | RuntimeException ex) {
            plugin.getLogger().warning("PayDay: nu am putut citi jurnalul: " + ex.getMessage());
        }
    }

    private void saveJournal() {
        try {
            Files.createDirectories(plugin.getDataFolder().toPath());
            JsonArray a = new JsonArray();
            synchronized (journal) {
                for (JsonObject o : journal) a.add(o);
            }
            Files.write(journalFile(), a.toString().getBytes(StandardCharsets.UTF_8));
        } catch (IOException ex) {
            plugin.getLogger().warning("PayDay: nu am putut salva jurnalul: " + ex.getMessage());
        }
    }

    private static String str(JsonObject j, String k, String def) {
        return j.has(k) && !j.get(k).isJsonNull() ? j.get(k).getAsString() : def;
    }

    private static double num(JsonObject j, String k, double def) {
        try {
            return j.has(k) && !j.get(k).isJsonNull() ? j.get(k).getAsDouble() : def;
        } catch (RuntimeException e) {
            return def;
        }
    }
}
