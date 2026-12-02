package ro.solarstudios.flowcity.bridge.fjobs.act;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import ro.solarstudios.flowcity.bridge.auto.ModLink;
import ro.solarstudios.flowcity.bridge.fjobs.FJobDef;

/**
 * CURIER: la depozit ("depot", click dreapta) primesti un lot de colete fizice (iteme marcate) cu adresa si destinatarul scrise pe
 * eticheta. Duci coletele la adresele diferite ("address"); la usa verifici destinatarul (mini-joc: alegi persoana corecta dupa eticheta).
 * Cronometrul e optional (buton in panou): cu cronometru primesti bonus de livrare rapida. Plata = baza + pret pe distanta, validata pe
 * server (viteza maxima plauzibila, coletul trebuie sa fie in inventar).
 */
public final class CourierActivity extends BaseActivity<CourierActivity.St> {
    static final class Parcel {
        String id;
        FJobDef.Point to;
        String recipient;
        double dist;
        long deadline;   // 0 = fara cronometru
        boolean inVan;   // coletul e in compartimentul dubei (nu in inventar)
    }

    static final class St {
        final List<Parcel> parcels = new ArrayList<>();
        FJobDef.Point from;
        long loadedAt;
        int seq;
        int deliveredShift;
        final java.util.Map<String, Long> refused = new java.util.HashMap<>();
        boolean mg;
        double baseSum;
        double fastSum;
        double qualSum;
        long xpShift;
    }

    private static final String[] DEFAULT_NAMES = {"Ion Popescu", "Maria Ionescu", "Andrei Dumitru", "Elena Stan", "Vlad Marin", "Ana Radu", "Mihai Georgescu",
        "Ioana Matei", "Radu Constantin", "Cristina Popa", "Bogdan Ene", "Laura Dinu"};

    public CourierActivity(FJobsApi api) {
        super(api);
    }

    @Override
    public String kind() {
        return "courier";
    }

    @Override
    public List<String[]> stationKinds() {
        List<String[]> l = new ArrayList<>();
        l.add(new String[] {"depot", "Depozite de colete (ridicare)"});
        l.add(new String[] {"address", "Adrese de livrare"});
        return l;
    }

    @Override
    public String missing(FJobDef jd) {
        if (jd.stationList("depot").isEmpty()) return "seteaza cel putin un depozit de colete ('depot').";
        if (jd.stationList("address").size() < 2) return "seteaza cel putin 2 adrese de livrare ('address').";
        return null;
    }

    @Override
    protected St newState() {
        return new St();
    }

    @Override
    protected void onEnd(Player p, FJobDef jd, St s) {
        Items.removeTagged(api.plugin(), p, "fj_parcel");
        despawnVan(p.getUniqueId());
        double auto = api.claimHeld(p, jd, true);   // la sfarsitul turei nimic nu ramane nedecontat
        if (auto > 0) api.toast(p, jd.name, "Decontare automata in cont: +" + money(auto));
    }

    @Override
    protected void onQuit(Player p, St s) {
        if (p != null) {
            Items.removeTagged(api.plugin(), p, "fj_parcel");
            despawnVan(p.getUniqueId());
        }
    }

    @Override
    protected boolean busy(Player p, St s) {
        return !s.parcels.isEmpty();
    }

    private boolean timerOn(Player p, FJobDef jd) {
        return "on".equals(api.opt(p, jd, "timer", "off"));
    }

    private List<String> names(FJobDef jd) {
        List<String> n = jd.conf == null ? new ArrayList<String>() : jd.conf.getStringList("recipients");
        if (n.size() < 4) n = new ArrayList<>(java.util.Arrays.asList(DEFAULT_NAMES));
        return n;
    }

    private void giveParcel(Player p, Parcel c) {
        Items.give(p, Items.make(api.plugin(), Material.PAPER, "§6Colet #" + c.id,
            Items.lore("§7Adresa: §f" + c.to.name, "§7Destinatar: §f" + c.recipient, "§8Verifica destinatarul la livrare"), "fj_parcel", p.getUniqueId() + ":" + c.id));
    }

    // ---- duba de serviciu (vehicul spawnat de modul) + compartiment de marfa
    private static final java.util.Map<java.util.UUID, java.util.UUID> VAN = new java.util.concurrent.ConcurrentHashMap<>();
    private static final java.util.Set<java.util.UUID> VAN_PENDING = java.util.concurrent.ConcurrentHashMap.newKeySet();

    private boolean hasVan(Player p) {
        return VAN.containsKey(p.getUniqueId()) || VAN_PENDING.contains(p.getUniqueId());
    }

    private void spawnVan(Player p, FJobDef jd) {
        despawnVan(p.getUniqueId());
        if (p.isInsideVehicle()) p.leaveVehicle();
        org.bukkit.Location l = p.getLocation();
        com.google.gson.JsonObject spec = new com.google.gson.JsonObject();
        spec.addProperty("player", p.getUniqueId().toString());
        spec.addProperty("type", jd.cs("van-entity", "vehicle:off_roader"));
        spec.addProperty("until", System.currentTimeMillis() + jd.cd("van-max-hours", 8) * 3600_000L);
        spec.addProperty("noreturn", true);
        com.google.gson.JsonObject at = new com.google.gson.JsonObject();
        at.addProperty("x", l.getX());
        at.addProperty("y", l.getY());
        at.addProperty("z", l.getZ());
        at.addProperty("yaw", l.getYaw());
        spec.add("at", at);
        spec.add("back", at);
        com.google.gson.JsonObject cfg = new com.google.gson.JsonObject();
        cfg.addProperty("color", (int) jd.cd("van-color", 0xFFFFFF));
        spec.add("config", cfg);
        com.google.gson.JsonObject r = ModLink.call("td.spawn", spec);
        if (!ModLink.ok(r)) {
            String why = r != null && r.has("msg") ? r.get("msg").getAsString() : "modul nu raspunde";
            api.toast(p, jd.name, "Nu am putut scoate duba: " + why);
            return;
        }
        VAN_PENDING.add(p.getUniqueId());
        org.bukkit.Bukkit.getScheduler().runTaskLater(api.plugin(), () -> {
            VAN_PENDING.remove(p.getUniqueId());
            org.bukkit.entity.Entity v = VehicleLink.drivenBy(p);
            if (v != null) VAN.put(p.getUniqueId(), v.getUniqueId());
        }, 10L);
        api.toast(p, jd.name, "Duba a fost scoasa din garaj.");
    }

    private void despawnVan(java.util.UUID u) {
        if (VAN.remove(u) == null && !VAN_PENDING.remove(u)) return;
        com.google.gson.JsonObject spec = new com.google.gson.JsonObject();
        spec.addProperty("player", u.toString());
        ModLink.call("td.end", spec);
    }

    private int inVan(St s) {
        int n = 0;
        for (Parcel c : s.parcels) if (c.inVan) n++;
        return n;
    }

    private void openVan(Player p, FJobDef jd, St s) {
        com.google.gson.JsonObject o = new com.google.gson.JsonObject();
        o.addProperty("inVan", inVan(s));
        o.addProperty("inInv", s.parcels.size() - inVan(s));
        o.addProperty("atDepot", nearest(p, pts(jd, "depot"), jd.cd("depot-radius", 5)) != null);
        o.addProperty("cap", (int) jd.cd("van-capacity", 20));
        api.send(p, "courier_van", o);
    }

    private void openDispatch(Player p, FJobDef jd, St s) {
        com.google.gson.JsonObject info = api.jobInfo(p);
        com.google.gson.JsonObject o = new com.google.gson.JsonObject();
        o.addProperty("onDuty", true);
        o.addProperty("hasVan", hasVan(p));
        o.addProperty("level", info.has("jobLevel") ? info.get("jobLevel").getAsInt() : 0);
        o.addProperty("xp", info.has("jobXp") ? info.get("jobXp").getAsLong() : 0);
        o.addProperty("xpNeed", info.has("jobXpNeed") ? info.get("jobXpNeed").getAsLong() : 100);
        o.addProperty("earned", api.held(p, jd));
        o.addProperty("delivered", api.counter(p, "courier.delivered"));
        o.addProperty("parcels", s.parcels.size());
        api.send(p, "courier_open", o);
    }

    private double payQHeld(Player p, FJobDef jd, double base, long xp, Diff d, double quality) {
        double q = Math.max(0, Math.min(1.2, quality));
        return api.payHeld(p, jd, base * d.pay * q, Math.round(xp * d.xp * (0.5 + 0.5 * Math.min(1.0, q))), true);
    }

    /** Ecranul de decontare: banii livrarilor din tura, de ridicat in cont sau cash. */
    private void openPayout(Player p, FJobDef jd, St s) {
        com.google.gson.JsonObject o = new com.google.gson.JsonObject();
        double held = api.held(p, jd);
        o.addProperty("money", held);
        o.addProperty("basePay", s.baseSum);
        o.addProperty("fastBonus", s.fastSum);
        o.addProperty("qualBonus", s.qualSum);
        o.addProperty("boost", Math.max(0, held - s.baseSum - s.fastSum - s.qualSum));
        o.addProperty("xp", s.xpShift);
        o.addProperty("delivered", s.deliveredShift);
        o.addProperty("total", api.counter(p, "courier.delivered"));
        o.addProperty("refused", api.counter(p, "courier.refused"));
        o.addProperty("base", jd.cd("base-pay", 12));
        o.addProperty("per100", jd.cd("per-100m", 5));
        api.send(p, "courier_payout", o);
    }

    private void load(Player p, FJobDef jd, St s, FJobDef.Point depot) {
        if (!s.parcels.isEmpty()) {
            Fx.bar(p, "§eMai ai colete de livrat.");
            return;
        }
        Diff d = diff(p, jd);
        List<FJobDef.Point> addr = new ArrayList<>();
        double minD = jd.cd("min-distance", 40);
        for (FJobDef.Point a : pts(jd, "address")) if (a.world.equals(depot.world) && a.dist(depot) >= minD) addr.add(a);
        if (addr.isEmpty()) for (FJobDef.Point a : pts(jd, "address")) if (a.world.equals(depot.world)) addr.add(a);
        if (addr.isEmpty()) {
            api.msg(p, false, "Nu exista adrese in aceeasi lume cu depozitul.");
            return;
        }
        Collections.shuffle(addr, api.rnd());
        int n = Math.min(addr.size(), Math.max(1, d.size));
        List<String> nm = names(jd);
        boolean timer = timerOn(p, jd);
        long now = System.currentTimeMillis();
        s.from = depot;
        s.loadedAt = now;
        for (int i = 0; i < n; i++) {
            Parcel c = new Parcel();
            c.id = Integer.toString(++s.seq, 36) + Integer.toString(api.rnd().nextInt(1296), 36);
            c.to = addr.get(i);
            c.recipient = nm.get(api.rnd().nextInt(nm.size()));
            c.dist = depot.dist(c.to);
            if (timer) c.deadline = now + (long) ((jd.cd("deadline-base-seconds", 45) + c.dist / 100.0 * jd.cd("deadline-seconds-per-100m", 14)) * 1000);
            s.parcels.add(c);
            if (hasVan(p)) c.inVan = true;
            else giveParcel(p, c);
        }
        api.gps(p, s.parcels.get(0).to);
        Fx.sound(p, "ENTITY_ITEM_PICKUP", 0.8f, 1f);
        api.toast(p, jd.name, "Ai primit " + n + " colete" + (timer ? " (cu cronometru)" : "") + ". Livreaza-le la adrese.");
        api.refreshPanel(p);
    }

    @Override
    public void onInteract(Player p, FJobDef jd, PlayerInteractEvent e) {
        if (e.getAction() != Action.RIGHT_CLICK_BLOCK || e.getHand() != EquipmentSlot.HAND) return;
        St s = state(p);
        if (s.mg || api.challenges().has(p)) return;
        FJobDef.Point depot = nearest(p, pts(jd, "depot"), jd.cd("depot-radius", 5));
        if (depot != null) {
            e.setCancelled(true);
            if (cooling(p, "load", 2000)) return;
            if (p.isSneaking()) {
                openDispatch(p, jd, s);
                return;
            }
            load(p, jd, s, depot);
            return;
        }
        long now = System.currentTimeMillis();
        for (Parcel c : s.parcels) {
            if (!near(p, c.to, jd.cd("address-radius", 4))) continue;
            e.setCancelled(true);
            if (cooling(p, "verify", 1500)) return;
            Long until = s.refused.get(c.id);
            if (until != null && until > now) {
                Fx.bar(p, "§cClientul a refuzat coletul. Reincearca peste " + ((until - now) / 1000 + 1) + " s.");
                return;
            }
            if (c.inVan) {
                Fx.bar(p, "§eColetul #" + c.id + " e in duba. Descarca-l din Compartiment Marfa.");
                return;
            }
            if (!Items.has(api.plugin(), p, "fj_parcel", p.getUniqueId() + ":" + c.id)) {
                Fx.bar(p, "§cNu ai coletul #" + c.id + " la tine.");
                return;
            }
            verify(p, jd, s, c);
            return;
        }
    }

    private void verify(Player p, FJobDef jd, St s, Parcel c) {
        Diff d = diff(p, jd);
        List<String> pool = new ArrayList<>(names(jd));
        pool.remove(c.recipient);
        Collections.shuffle(pool, api.rnd());
        List<String> opts = new ArrayList<>(pool.subList(0, Math.min(pool.size(), Math.max(2, d.size))));
        opts.add(c.recipient);
        Collections.shuffle(opts, api.rnd());
        Challenges.Spec sp = Challenges.pick("Verificare destinatar", c.to.name, "Cine e destinatarul de pe eticheta coletului #" + c.id + "? Citeste eticheta din inventar.", opts, opts.indexOf(c.recipient));
        sp.attempts = 2;
        sp.limitMs = 40_000;
        s.mg = true;
        if (!api.challenges().start(p, sp, (pl, ok, q) -> done(pl, jd, c, ok, q))) s.mg = false;
    }

    private void done(Player p, FJobDef jd, Parcel c, boolean ok, double q) {
        St s = state(p);
        s.mg = false;
        long now = System.currentTimeMillis();
        if (!s.parcels.contains(c)) return;
        if (!ok) {
            s.refused.put(c.id, now + 20_000);
            api.toast(p, jd.name, "Destinatar gresit: clientul a refuzat coletul.");
            api.addCounter(p, "courier.refused", 1);
            return;
        }
        if (!Items.removeOne(api.plugin(), p, "fj_parcel", p.getUniqueId() + ":" + c.id)) return;
        s.parcels.remove(c);
        Diff d = diff(p, jd);
        long minMs = (long) (c.dist / Math.max(5, jd.cd("max-speed", 30)) * 1000);
        if (now - s.loadedAt < minMs) {
            api.toast(p, jd.name, "Livrare prea rapida pentru distanta: nu a fost platita.");
            return;
        }
        double base = jd.cd("base-pay", 12) + jd.cd("per-100m", 5) * (c.dist / 100.0);
        double fast = 1.0;
        String note = "";
        if (c.deadline > 0) {
            if (now <= c.deadline) {
                double left = (double) (c.deadline - now) / Math.max(1, c.deadline - s.loadedAt);
                fast = 1.0 + Math.min(jd.cd("fast-bonus-max", 0.5), left * jd.cd("fast-bonus-max", 0.5) * 1.4);
                note = " (bonus rapid x" + (Math.round(fast * 100) / 100.0) + ")";
            } else {
                note = " (peste termen)";
            }
        }
        double qq = Math.max(0.5, q);
        double pay = payQHeld(p, jd, base * fast, Math.round(jd.cd("xp", 6)), d, qq);
        if (pay >= 0) {
            s.baseSum += base;
            s.fastSum += base * (fast - 1.0);
            s.qualSum += Math.max(0, base * fast * (d.pay * Math.min(1.2, qq) - 1.0));
            s.xpShift += Math.round(Math.round(jd.cd("xp", 6)) * d.xp * (0.5 + 0.5 * Math.min(1.0, qq)));
        }
        s.deliveredShift++;
        api.addCounter(p, "courier.delivered", 1);
        Fx.sound(p, "ENTITY_PLAYER_LEVELUP", 0.6f, 1.5f);
        api.toast(p, "Colet livrat: " + c.to.name, "+" + money(Math.max(0, pay)) + note);
        if (s.parcels.isEmpty()) {
            api.toast(p, jd.name, "Lot terminat. Intoarce-te la depozit pentru unul nou.");
            if (!pts(jd, "depot").isEmpty()) api.gps(p, pts(jd, "depot").get(0));
        } else {
            api.gps(p, s.parcels.get(0).to);
        }
        api.refreshPanel(p);
    }

    @Override
    protected void tickJob(Player p, FJobDef jd, St s, long now) {
        List<FJobDef.Point> tg = new ArrayList<>();
        for (Parcel c : s.parcels) tg.add(c.to);
        mark(p, tg, "VILLAGER_HAPPY", 40);
        mark(p, pts(jd, "depot"), "END_ROD", 40);
        for (Iterator<Parcel> it = s.parcels.iterator(); it.hasNext(); ) {
            Parcel c = it.next();
            if (c.deadline > 0 && now > c.deadline + (long) (jd.cd("expire-after-seconds", 180) * 1000)) {
                it.remove();
                Items.removeOne(api.plugin(), p, "fj_parcel", p.getUniqueId() + ":" + c.id);
                api.toast(p, jd.name, "Coletul #" + c.id + " a expirat si a fost returnat.");
            }
        }
    }

    @Override
    protected double hud(Player p, FJobDef jd, St s, List<String> lines) {
        if (s.parcels.isEmpty()) {
            lines.add("Mergi la depozit pentru un lot");
            lines.add("Livrate in tura: " + s.deliveredShift);
            return -1;
        }
        long now = System.currentTimeMillis();
        lines.add("Colete de livrat: " + s.parcels.size());
        Parcel c = s.parcels.get(0);
        lines.add("Urmatorul: " + c.to.name + " (" + Math.round(dist(p, c.to)) + " m)");
        lines.add("Destinatar: " + c.recipient);
        if (c.deadline > 0) {
            long left = (c.deadline - now) / 1000;
            lines.add(left >= 0 ? "Timp ramas: " + time(left) : "Termen depasit");
            return Math.max(0, Math.min(1.0, (double) (c.deadline - now) / Math.max(1, c.deadline - s.loadedAt)));
        }
        return -1;
    }

    @Override
    protected void fillPanel(Player p, FJobDef jd, St s, Panel pn) {
        boolean t = timerOn(p, jd);
        pn.status(s.parcels.isEmpty() ? "Fara colete" : s.parcels.size() + " colete de livrat");
        if (s.parcels.isEmpty()) {
            pn.obj("Mergi la un depozit si da click dreapta pentru a primi un lot.");
        } else {
            for (Parcel c : s.parcels) pn.obj("#" + c.id + " -> " + c.to.name + " (" + c.recipient + ", " + Math.round(c.dist) + " m)");
        }
        pn.stat("De decontat", money(api.held(p, jd)));
        pn.stat("Colete livrate", String.valueOf(api.counter(p, "courier.delivered")));
        pn.stat("Refuzate", String.valueOf(api.counter(p, "courier.refused")));
        pn.stat("Cronometru", t ? "pornit" : "oprit");
        pn.stat("Adrese setate", String.valueOf(pts(jd, "address").size()));
        pn.btn("dispatch", "Dispecerat", true);
        pn.btn("payout", "Decontare (ridica banii)", true);
        pn.btn("gps", "Navigheaza la urmatoarea adresa", !s.parcels.isEmpty());
        pn.btn("timer", t ? "Opreste cronometrul" : "Porneste cronometrul (bonus rapid)", s.parcels.isEmpty());
        pn.reward("Baza " + money(jd.cd("base-pay", 12)) + " + " + money(jd.cd("per-100m", 5)) + " / 100 m");
        pn.reward("Bonus livrare rapida cu cronometru: pana la +" + (int) (jd.cd("fast-bonus-max", 0.5) * 100) + "%");
        pn.tip("Verifica destinatarul de pe eticheta coletului (inventar).");
        pn.tip("Un destinatar gresit inseamna refuz si 20 s de asteptare.");
    }

    @Override
    public boolean action(Player p, FJobDef jd, String act, com.google.gson.JsonObject j) {
        St s = state(p);
        if ("dispatch".equals(act)) {
            openDispatch(p, jd, s);
            return true;
        }
        if ("van_open".equals(act)) {
            openVan(p, jd, s);
            return true;
        }
        if ("van_spawn".equals(act)) {
            spawnVan(p, jd);
            org.bukkit.Bukkit.getScheduler().runTaskLater(api.plugin(), () -> openDispatch(p, jd, s), 14L);
            return true;
        }
        if ("van_despawn".equals(act)) {
            despawnVan(p.getUniqueId());
            for (Parcel c : s.parcels) {
                if (c.inVan) {
                    c.inVan = false;
                    giveParcel(p, c);
                }
            }
            openDispatch(p, jd, s);
            return true;
        }
        if ("LOAD_PACKAGE".equals(act) || "UNLOAD_PACKAGE".equals(act) || "REPORT_LOST".equals(act)) {
            if (cooling(p, "van", 700)) return true;
            boolean load = "LOAD_PACKAGE".equals(act);
            if ("REPORT_LOST".equals(act)) {
                if (s.parcels.isEmpty()) return true;
                Parcel c = s.parcels.remove(s.parcels.size() - 1);
                if (!c.inVan) Items.removeOne(api.plugin(), p, "fj_parcel", p.getUniqueId() + ":" + c.id);
                long held = api.counter(p, jd.id + ".held");
                long pen = Math.round(held * jd.cd("lost-penalty", 0.1));
                if (pen > 0) api.addCounter(p, jd.id + ".held", -pen);
                api.addCounter(p, "courier.refused", 1);
                api.toast(p, jd.name, "Colet pierdut: penalizare " + money(pen / 100.0));
            } else {
                for (Parcel c : s.parcels) {
                    if (load && !c.inVan && Items.removeOne(api.plugin(), p, "fj_parcel", p.getUniqueId() + ":" + c.id)) {
                        c.inVan = true;
                        break;
                    }
                    if (!load && c.inVan) {
                        c.inVan = false;
                        giveParcel(p, c);
                        break;
                    }
                }
            }
            openVan(p, jd, s);
            api.refreshPanel(p);
            return true;
        }
        if ("payout".equals(act)) {
            openPayout(p, jd, s);
            return true;
        }
        if ("claim_bank".equals(act) || "claim_cash".equals(act)) {
            double got = api.claimHeld(p, jd, "claim_bank".equals(act));
            if (got > 0) {
                s.baseSum = 0;
                s.fastSum = 0;
                s.qualSum = 0;
            }
            api.toast(p, jd.name, got > 0 ? "Decontare: +" + money(got) + ("claim_bank".equals(act) ? " in cont" : " cash") : "Nu ai nimic de ridicat.");
            openPayout(p, jd, s);
            return true;
        }
        if ("gps".equals(act) && !s.parcels.isEmpty()) {
            api.gps(p, s.parcels.get(0).to);
            return true;
        }
        if ("timer".equals(act) && s.parcels.isEmpty()) {
            api.setOpt(p, jd, "timer", timerOn(p, jd) ? "off" : "on");
            return true;
        }
        return false;
    }
}
