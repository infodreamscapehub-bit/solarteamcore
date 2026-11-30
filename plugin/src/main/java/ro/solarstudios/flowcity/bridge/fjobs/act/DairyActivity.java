package ro.solarstudios.flowcity.bridge.fjobs.act;

import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Ageable;
import org.bukkit.entity.Cow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import ro.solarstudios.flowcity.bridge.fjobs.FJobDef;

/**
 * VACAR: click dreapta pe o vaca (cu galeata goala in inventar) deschide interfata de muls; la final primesti o galeata cu lapte (item cu
 * eticheta). Laptele il duci la cumparatorul (NPC) de la punctul "buyer" si il vinzi cu click dreapta. Totul e validat pe server: sesiune cu
 * token, timp minim pe mulsura, distanta fata de vaca, cooldown per vaca si per jucator. Banii trec doar prin {@link FJobsApi#pay}.
 */
public final class DairyActivity extends BaseActivity<DairyActivity.St> implements Listener {
    static final class St {
        String token;
        UUID cow;
        long startMs;
        int need;
        long deadline;
        int cowsMilked;
        int buckets;
        double earned;
        final Map<UUID, Long> cowCd = new HashMap<>();
    }

    private static final String TAG_MILK = "dairy_milk";
    private static final String TAG_BUYER = "dairy_buyer";
    private final Map<String, UUID> buyers = new HashMap<>();

    public DairyActivity(FJobsApi api) {
        super(api);
        Bukkit.getPluginManager().registerEvents(this, api.plugin());
    }

    @Override
    public String kind() {
        return "dairy";
    }

    @Override
    protected St newState() {
        return new St();
    }

    @Override
    public List<String[]> stationKinds() {
        List<String[]> l = new ArrayList<>();
        l.add(new String[] {"buyer", "Cumparator lapte (NPC, vinzi laptele)"});
        l.add(new String[] {"pasture", "Pasune (optional: vacile se mulg doar in raza)"});
        return l;
    }

    @Override
    public String missing(FJobDef jd) {
        if (jd.stationList("buyer").isEmpty()) return "seteaza cel putin un cumparator de lapte ('buyer').";
        return null;
    }

    @Override
    protected void onStart(Player p, FJobDef jd, St s) {
        if (!p.getInventory().contains(Material.BUCKET) && Items.tagged(api.plugin(), p, TAG_MILK).isEmpty()) {
            int n = Math.max(1, jd.ci("starter-buckets", 3));
            p.getInventory().addItem(new ItemStack(Material.BUCKET, n)).values().forEach(it -> p.getWorld().dropItemNaturally(p.getLocation(), it));
            api.toast(p, jd.name, "Ai primit " + n + " galeti goale. Mulge vacile (click dreapta) si du laptele la cumparator.");
        }
    }

    @Override
    public void shutdown() {
        super.shutdown();
        HandlerList.unregisterAll(this);
        for (UUID u : buyers.values()) {
            Entity e = Bukkit.getEntity(u);
            if (e != null) e.remove();
        }
        buyers.clear();
    }

    // ------------------------------------------------------------------ NPC cumparator

    private void ensureBuyers(FJobDef jd) {
        List<FJobDef.Point> l = pts(jd, "buyer");
        for (int i = 0; i < l.size(); i++) {
            FJobDef.Point pt = l.get(i);
            String key = jd.id + "#" + i + "@" + pt.world + "," + (int) pt.x + "," + (int) pt.z;
            UUID u = buyers.get(key);
            Entity e = u == null ? null : Bukkit.getEntity(u);
            if (e != null && !e.isDead()) continue;
            World w = Bukkit.getWorld(pt.world);
            if (w == null || !w.isChunkLoaded((int) Math.floor(pt.x) >> 4, (int) Math.floor(pt.z) >> 4)) continue;
            Location at = new Location(w, pt.x, pt.y, pt.z);
            Villager v = w.spawn(at, Villager.class, vv -> {
                vv.setAI(false);
                vv.setInvulnerable(true);
                vv.setSilent(true);
                vv.setPersistent(false);
                vv.setCollidable(false);
                vv.setCustomName("§6Cumparator de lapte");
                vv.setCustomNameVisible(true);
                vv.getPersistentDataContainer().set(Items.key(api.plugin(), TAG_BUYER), PersistentDataType.BYTE, (byte) 1);
            });
            buyers.put(key, v.getUniqueId());
        }
    }

    private boolean isBuyer(Entity e) {
        return e instanceof Villager && e.getPersistentDataContainer().has(Items.key(api.plugin(), TAG_BUYER), PersistentDataType.BYTE);
    }

    // ------------------------------------------------------------------ interactiuni

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = false)
    public void onEntity(PlayerInteractEntityEvent e) {
        if (e.getHand() != EquipmentSlot.HAND) return;
        Player p = e.getPlayer();
        Entity t = e.getRightClicked();
        boolean cow = t instanceof Cow;
        boolean buyer = isBuyer(t);
        if (!cow && !buyer) return;
        FJobDef jd = api.working(p);
        if (jd == null || !"dairy".equals(jd.kind)) {
            if (buyer) {
                e.setCancelled(true);
                api.toast(p, "Cumparator de lapte", "Angajeaza-te ca Vacar si porneste tura ca sa vinzi lapte.");
            }
            return;
        }
        e.setCancelled(true);
        St s = state(p);
        if (buyer) {
            sell(p, jd, s);
            return;
        }
        startMilking(p, jd, s, (Cow) t);
    }

    private void startMilking(Player p, FJobDef jd, St s, Cow cow) {
        long now = System.currentTimeMillis();
        if (s.token != null && now < s.deadline) return; // deja in desfasurare
        if (!cow.isAdult()) {
            Fx.bar(p, "§cVitelul nu poate fi muls.");
            return;
        }
        if (!p.getInventory().contains(Material.BUCKET)) {
            Fx.bar(p, "§cAi nevoie de o galeata goala.");
            return;
        }
        List<FJobDef.Point> pas = pts(jd, "pasture");
        if (!pas.isEmpty()) {
            boolean in = false;
            double r = jd.cd("pasture-radius", 40);
            for (FJobDef.Point pt : pas) if (pt.world.equals(cow.getWorld().getName()) && nearLoc(cow.getLocation(), pt, r)) in = true;
            if (!in) {
                Fx.bar(p, "§cVaca asta nu e din pasunea fermei.");
                return;
            }
        }
        Long cd = s.cowCd.get(cow.getUniqueId());
        if (cd != null && now < cd) {
            Fx.bar(p, "§eVaca a fost mulsa de curand. Revino peste " + ((cd - now) / 1000 + 1) + " s.");
            return;
        }
        s.token = Long.toHexString(api.rnd().nextLong());
        s.cow = cow.getUniqueId();
        s.startMs = now;
        s.need = Math.max(3, Math.min(20, jd.ci("pulls", 8)));
        int secs = Math.max(8, jd.ci("milk-seconds", 22));
        s.deadline = now + secs * 1000L + 2500;
        JsonObject o = new JsonObject();
        o.addProperty("token", s.token);
        o.addProperty("need", s.need);
        o.addProperty("seconds", secs);
        o.addProperty("per", Math.max(500, jd.ci("pull-window-ms", 1700)));
        api.send(p, "dairy_open", o);
        Fx.sound(p, "ENTITY_COW_AMBIENT", 1f, 1f);
    }

    @Override
    public boolean action(Player p, FJobDef jd, String act, JsonObject j) {
        St s = state(p);
        if ("dairy_cancel".equals(act)) {
            s.token = null;
            return true;
        }
        if (!"dairy_done".equals(act)) return false;
        String tok = j.has("token") ? j.get("token").getAsString() : "";
        if (s.token == null || !s.token.equals(tok)) return false;
        s.token = null;
        long now = System.currentTimeMillis();
        int pulls = j.has("pulls") ? Math.max(0, Math.min(s.need, j.get("pulls").getAsInt())) : 0;
        long minMs = (long) pulls * jd.ci("min-ms-per-pull", 260);
        if (now > s.deadline + 3000 || now - s.startMs < minMs) {
            Fx.bar(p, "§cMulsul nu a fost valid.");
            return false;
        }
        Entity cow = s.cow == null ? null : Bukkit.getEntity(s.cow);
        if (cow == null || cow.isDead() || !cow.getWorld().equals(p.getWorld()) || cow.getLocation().distance(p.getLocation()) > 8) {
            Fx.bar(p, "§cTe-ai departat de vaca.");
            return false;
        }
        double q = pulls / (double) s.need;
        if (q < jd.cd("min-quality", 0.4)) {
            Fx.bar(p, "§eAi muls prea putin lapte, galeata ramane goala.");
            s.cowCd.put(s.cow, now + 20_000L);
            return true;
        }
        if (!p.getInventory().contains(Material.BUCKET)) return false;
        p.getInventory().removeItem(new ItemStack(Material.BUCKET, 1));
        List<String> lore = new ArrayList<>();
        lore.add("§7Calitate: " + (int) Math.round(q * 100) + "%");
        lore.add("§7Du-l la cumparator si vinde-l.");
        ItemStack milk = Items.make(api.plugin(), Material.MILK_BUCKET, "§fGaleata cu lapte proaspat", lore, TAG_MILK, String.format(Locale.US, "%.2f", q));
        p.getInventory().addItem(milk).values().forEach(it -> p.getWorld().dropItemNaturally(p.getLocation(), it));
        s.cowCd.put(s.cow, now + (long) (jd.cd("cow-cooldown-seconds", 120) * 1000));
        s.cowsMilked++;
        api.addCounter(p, "dairy.milked", 1);
        Fx.sound(p, "ENTITY_EXPERIENCE_ORB_PICKUP", 0.8f, 1.2f);
        api.toast(p, jd.name, "Ai muls o vaca: galeata cu lapte (" + (int) Math.round(q * 100) + "%). Du-o la cumparator.");
        return true;
    }

    private void sell(Player p, FJobDef jd, St s) {
        List<ItemStack> items = Items.tagged(api.plugin(), p, TAG_MILK);
        if (items.isEmpty()) {
            Fx.bar(p, "§eNu ai lapte de vandut. Mulge o vaca mai intai.");
            return;
        }
        double price = jd.cd("milk-price", 45);
        double total = 0;
        int count = 0;
        for (ItemStack it : items) {
            double q = 1;
            try {
                q = Double.parseDouble(Items.tag(api.plugin(), it, TAG_MILK));
            } catch (RuntimeException ignored) {
                // calitate implicita
            }
            total += price * (0.6 + 0.4 * q) * it.getAmount();
            count += it.getAmount();
        }
        long xp = Math.round(jd.cd("xp", 6) * count);
        double got = api.pay(p, jd, total, xp, false);
        if (got < 0) {
            api.toast(p, jd.name, "Ai atins limita de castig pe minut. Revino imediat, laptele ramane la tine.");
            return;
        }
        Items.removeTagged(api.plugin(), p, TAG_MILK);
        // galeti goale inapoi, ca sa poti continua
        p.getInventory().addItem(new ItemStack(Material.BUCKET, count)).values().forEach(it -> p.getWorld().dropItemNaturally(p.getLocation(), it));
        s.buckets += count;
        s.earned += got;
        api.addCounter(p, "dairy.sold", count);
        Fx.sound(p, "ENTITY_VILLAGER_YES", 1f, 1f);
        api.toast(p, "Cumparator de lapte", "Ai vandut " + count + " galeti: " + money(got) + ". Primesti galetile goale inapoi.");
    }

    // ------------------------------------------------------------------ ciclu

    @Override
    protected void tickJob(Player p, FJobDef jd, St s, long now) {
        ensureBuyers(jd);
        if (s.token != null && now > s.deadline + 4000) s.token = null;
        mark(p, pts(jd, "buyer"), "VILLAGER_HAPPY", 60);
    }

    @Override
    protected double hud(Player p, FJobDef jd, St s, List<String> lines) {
        int milk = 0;
        for (ItemStack it : Items.tagged(api.plugin(), p, TAG_MILK)) milk += it.getAmount();
        lines.add("Galeti cu lapte: " + milk);
        lines.add("Vandute: " + s.buckets + " · " + money(s.earned));
        lines.add("Vaci mulse: " + s.cowsMilked);
        return -1;
    }

    @Override
    protected void fillPanel(Player p, FJobDef jd, St s, Panel pn) {
        pn.status(s.token != null ? "Muls in curs" : "In tura");
        pn.obj("Click dreapta pe o vaca (ai nevoie de o galeata goala) si mulge-o in interfata.");
        pn.obj("Du galetile cu lapte la cumparator (NPC) si vinde-le cu click dreapta.");
        pn.stat("Vaci mulse (total)", String.valueOf(api.counter(p, "dairy.milked")));
        pn.stat("Galeti vandute (total)", String.valueOf(api.counter(p, "dairy.sold")));
        pn.stat("Cumparatori setati", String.valueOf(pts(jd, "buyer").size()));
        pn.reward("Pret: " + money(jd.cd("milk-price", 45)) + " / galeata (60-100% dupa calitate)");
        pn.tip("Calitatea depinde de cate apasari reusesti in interfata de muls.");
        pn.tip("Aceeasi vaca se poate mulge din nou dupa " + (int) jd.cd("cow-cooldown-seconds", 120) + " s.");
    }
}
