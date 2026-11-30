package ro.solarstudios.flowcity.cars;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Partea de mod a kiturilor (1.20.1): verifica ID-urile in registrele REALE (Forge + TaCZ), cauta itemi pentru editorul din FAdmin si
 * acorda continutul unui kit ATOMIC (fie toate stivele, fie nimic: capacitatea inventarului se simuleaza inainte). Apelat doar de plugin,
 * prin /fccars kit &lt;sub&gt; &lt;tx&gt; [b64json]; raspunsul sincron vine tot prin /fcauto rep. Fara dependenta de compilare pe TaCZ (reflexie).
 */
public final class KitServer {
    private static final Logger LOG = LoggerFactory.getLogger("FlowCity/Kits");

    private KitServer() {}

    public static LiteralArgumentBuilder<CommandSourceStack> command() {
        return Commands.literal("kit").then(Commands.argument("sub", StringArgumentType.word())
            .then(Commands.argument("tx", IntegerArgumentType.integer(0))
                .executes(c -> run(c, ""))
                .then(Commands.argument("args", StringArgumentType.greedyString()).executes(c -> run(c, StringArgumentType.getString(c, "args"))))));
    }

    private static int run(CommandContext<CommandSourceStack> c, String args) {
        MinecraftServer server = c.getSource().getServer();
        String sub = StringArgumentType.getString(c, "sub");
        int tx = IntegerArgumentType.getInteger(c, "tx");
        JsonObject out;
        try {
            JsonObject in = new JsonObject();
            if (!args.isEmpty()) in = JsonParser.parseString(new String(Base64.getUrlDecoder().decode(args.trim()), StandardCharsets.UTF_8)).getAsJsonObject();
            out = handle(server, sub, in);
        } catch (Throwable ex) {
            LOG.warn("kit " + sub + " a esuat", ex);
            out = fail("ERR", "Eroare în mod: " + ex);
        }
        String b64 = Base64.getUrlEncoder().withoutPadding().encodeToString(out.toString().getBytes(StandardCharsets.UTF_8));
        try {
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "fcauto rep " + tx + " " + b64);
        } catch (RuntimeException ex) {
            LOG.warn("kit reply {}: {}", tx, ex.toString());
        }
        return 1;
    }

    private static JsonObject fail(String code, String msg) {
        JsonObject o = new JsonObject();
        o.addProperty("ok", false);
        o.addProperty("code", code);
        o.addProperty("msg", msg);
        return o;
    }

    private static JsonObject handle(MinecraftServer server, String sub, JsonObject in) {
        switch (sub) {
            case "ping": {
                JsonObject o = new JsonObject();
                o.addProperty("ok", true);
                return o;
            }
            case "scan":
                return scan(in);
            case "search":
                return search(in);
            case "give":
                return give(server, in);
            default:
                return fail("ERR", "Comandă necunoscută: " + sub);
        }
    }

    // ------------------------------------------------------------------ rezolvare in registre

    private static ResourceLocation rl(String id) {
        return id == null ? null : ResourceLocation.tryParse(id.trim().toLowerCase(Locale.ROOT));
    }

    /** Item real din registrul Forge, sau null. */
    private static Item item(ResourceLocation id) {
        if (id == null || !ForgeRegistries.ITEMS.containsKey(id)) return null;
        Item it = ForgeRegistries.ITEMS.getValue(id);
        return it == null || it == Items.AIR ? null : it;
    }

    /** "@backpack.small|medium|large" -> primul item de rucsac gasit in registru (modul de rucsaci), sau null. */
    static ResourceLocation backpack(String token) {
        String size = token.substring(token.indexOf('.') + 1).toLowerCase(Locale.ROOT);
        List<ResourceLocation> hits = new ArrayList<>();
        for (ResourceLocation k : ForgeRegistries.ITEMS.getKeys()) {
            if (k.getNamespace().contains("backpack") && k.getPath().contains(size)) hits.add(k);
        }
        hits.sort(null);
        return hits.isEmpty() ? null : hits.get(0);
    }

    private static Class<?> tacz(String name) {
        try {
            return Class.forName(name);
        } catch (Throwable e) {
            return null;
        }
    }

    private static Optional<?> taczIndex(String method, ResourceLocation id) {
        try {
            Class<?> api = tacz("com.tacz.guns.api.TimelessAPI");
            if (api == null) return Optional.empty();
            Method m = api.getMethod(method, ResourceLocation.class);
            return (Optional<?>) m.invoke(null, id);
        } catch (Throwable e) {
            return Optional.empty();
        }
    }

    private static String indexMethod(String type) {
        switch (type) {
            case "GUN":
                return "getCommonGunIndex";
            case "AMMO":
                return "getCommonAmmoIndex";
            default:
                return "getCommonAttachmentIndex";
        }
    }

    private static String type(JsonObject o) {
        return o.has("type") ? o.get("type").getAsString().toUpperCase(Locale.ROOT) : "ITEM";
    }

    private static String str(JsonObject o, String k) {
        return o.has(k) && o.get(k).isJsonPrimitive() ? o.get(k).getAsString() : "";
    }

    /** null = exista; altfel motivul. */
    private static String missing(JsonObject row) {
        String t = type(row);
        String id = str(row, "id");
        if ("ITEM".equals(t)) {
            if (id.startsWith("@backpack.")) {
                return backpack(id) == null ? "Rucsac: modulul de rucsaci nu e instalat pe server" : null;
            }
            ResourceLocation r = rl(id);
            return item(r) == null ? "Item inexistent în registru: " + id : null;
        }
        if (tacz("com.tacz.guns.api.TimelessAPI") == null) return "TaCZ nu e instalat (" + id + ")";
        ResourceLocation r = rl(id);
        if (r == null || !taczIndex(indexMethod(t), r).isPresent()) return "Nu există în TaCZ (" + t.toLowerCase(Locale.ROOT) + "): " + id;
        return null;
    }

    private static JsonObject scan(JsonObject in) {
        JsonObject miss = new JsonObject();
        if (in.has("items")) {
            for (com.google.gson.JsonElement e : in.getAsJsonArray("items")) {
                if (!e.isJsonObject()) continue;
                JsonObject row = e.getAsJsonObject();
                String why = missing(row);
                if (why != null) miss.addProperty(type(row) + ":" + str(row, "id"), why);
            }
        }
        JsonObject o = new JsonObject();
        o.addProperty("ok", true);
        o.add("missing", miss);
        return o;
    }

    // ------------------------------------------------------------------ cautare pentru editor

    private static JsonObject search(JsonObject in) {
        String q = str(in, "q").trim().toLowerCase(Locale.ROOT);
        String t = type(in);
        JsonArray rows = new JsonArray();
        if ("ITEM".equals(t)) {
            List<ResourceLocation> keys = new ArrayList<>(ForgeRegistries.ITEMS.getKeys());
            keys.sort(null);
            for (ResourceLocation k : keys) {
                if (rows.size() >= 40) break;
                Item it = item(k);
                if (it == null) continue;
                String name = new ItemStack(it).getHoverName().getString();
                if (q.isEmpty() || k.toString().contains(q) || name.toLowerCase(Locale.ROOT).contains(q)) addRow(rows, k.toString(), name);
            }
        } else {
            try {
                Class<?> api = tacz("com.tacz.guns.api.TimelessAPI");
                if (api != null) {
                    String m = "GUN".equals(t) ? "getAllCommonGunIndex" : "AMMO".equals(t) ? "getAllCommonAmmoIndex" : "getAllCommonAttachmentIndex";
                    java.util.Set<?> all = (java.util.Set<?>) api.getMethod(m).invoke(null);
                    List<String> ids = new ArrayList<>();
                    for (Object e : all) ids.add(((ResourceLocation) ((java.util.Map.Entry<?, ?>) e).getKey()).toString());
                    ids.sort(null);
                    for (String id : ids) {
                        if (rows.size() >= 40) break;
                        if (q.isEmpty() || id.contains(q)) addRow(rows, id, id.substring(id.indexOf(':') + 1).replace('_', ' '));
                    }
                }
            } catch (Throwable e) {
                LOG.warn("kit search TaCZ: {}", e.toString());
            }
        }
        JsonObject o = new JsonObject();
        o.addProperty("ok", true);
        o.add("rows", rows);
        return o;
    }

    private static void addRow(JsonArray rows, String id, String name) {
        JsonObject r = new JsonObject();
        r.addProperty("id", id);
        r.addProperty("name", name);
        rows.add(r);
    }

    // ------------------------------------------------------------------ acordare atomica

    /** Construieste stivele unui rand (sparte pe marimea maxima a stivei) sau arunca IllegalStateException cu motivul. */
    private static List<ItemStack> build(JsonObject row) {
        String t = type(row);
        String id = str(row, "id");
        int count = Math.max(1, Math.min(2304, row.has("count") ? row.get("count").getAsInt() : 1));
        List<ItemStack> out = new ArrayList<>();
        String why = missing(row);
        if (why != null) throw new IllegalStateException(why);
        if ("ITEM".equals(t)) {
            ResourceLocation r = id.startsWith("@backpack.") ? backpack(id) : rl(id);
            Item it = item(r);
            int max = Math.max(1, new ItemStack(it).getMaxStackSize());
            for (int left = count; left > 0; left -= max) out.add(new ItemStack(it, Math.min(max, left)));
            return out;
        }
        ResourceLocation r = rl(id);
        try {
            if ("GUN".equals(t)) {
                Class<?> b = tacz("com.tacz.guns.api.item.builder.GunItemBuilder");
                int ammo = row.has("ammo") ? row.get("ammo").getAsInt() : -1;
                if (ammo < 0) ammo = fullMag(r);
                for (int i = 0; i < Math.min(count, 16); i++) {
                    Object bd = b.getMethod("create").invoke(null);
                    bd = b.getMethod("setId", ResourceLocation.class).invoke(bd, r);
                    bd = b.getMethod("setCount", int.class).invoke(bd, 1);
                    bd = b.getMethod("setAmmoCount", int.class).invoke(bd, ammo);
                    bd = b.getMethod("setAmmoInBarrel", boolean.class).invoke(bd, ammo > 0);
                    out.add((ItemStack) b.getMethod("build").invoke(bd));
                }
            } else {
                boolean ammo = "AMMO".equals(t);
                Class<?> b = tacz(ammo ? "com.tacz.guns.api.item.builder.AmmoItemBuilder" : "com.tacz.guns.api.item.builder.AttachmentItemBuilder");
                // munitia TaCZ se stivuieste dupa marimea stivei itemului de baza; construim o stiva, apoi o spargem
                Object bd = b.getMethod("create").invoke(null);
                bd = b.getMethod("setId", ResourceLocation.class).invoke(bd, r);
                bd = b.getMethod("setCount", int.class).invoke(bd, 1);
                ItemStack one = (ItemStack) b.getMethod("build").invoke(bd);
                int max = Math.max(1, one.getMaxStackSize());
                for (int left = count; left > 0; left -= max) {
                    ItemStack s = one.copy();
                    s.setCount(Math.min(max, left));
                    out.add(s);
                }
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            throw new IllegalStateException("Nu pot construi " + id + ": " + e);
        }
        for (ItemStack s : out) if (s.isEmpty()) throw new IllegalStateException("Item gol pentru " + id);
        return out;
    }

    private static int fullMag(ResourceLocation gun) {
        try {
            Object idx = taczIndex("getCommonGunIndex", gun).get();
            Object data = idx.getClass().getMethod("getGunData").invoke(idx);
            return (Integer) data.getClass().getMethod("getAmmoAmount").invoke(data);
        } catch (Throwable e) {
            return 0;
        }
    }

    /** Simuleaza adaugarea stivelor in cele 36 de sloturi principale; true = incap toate. */
    private static boolean fits(Inventory inv, List<ItemStack> stacks) {
        List<ItemStack> sim = new ArrayList<>();
        for (ItemStack s : inv.items) sim.add(s.copy());
        for (ItemStack add : stacks) {
            ItemStack left = add.copy();
            for (ItemStack s : sim) {
                if (left.isEmpty()) break;
                if (!s.isEmpty() && ItemStack.isSameItemSameTags(s, left) && s.getCount() < s.getMaxStackSize()) {
                    int mv = Math.min(left.getCount(), s.getMaxStackSize() - s.getCount());
                    s.grow(mv);
                    left.shrink(mv);
                }
            }
            for (int i = 0; i < sim.size() && !left.isEmpty(); i++) {
                if (sim.get(i).isEmpty()) {
                    sim.set(i, left.copy());
                    left.setCount(0);
                }
            }
            if (!left.isEmpty()) return false;
        }
        return true;
    }

    private static JsonObject give(MinecraftServer server, JsonObject in) {
        UUID u;
        try {
            u = UUID.fromString(str(in, "player"));
        } catch (IllegalArgumentException e) {
            return fail("ERR", "UUID invalid.");
        }
        ServerPlayer p = server.getPlayerList().getPlayer(u);
        if (p == null) return fail("OFFLINE", "Jucătorul nu e conectat.");
        JsonObject bundle = in.has("bundle") && in.get("bundle").isJsonObject() ? in.getAsJsonObject("bundle") : new JsonObject();
        List<ItemStack> all = new ArrayList<>();
        List<String> lines = new ArrayList<>();
        try {
            if (bundle.has("items")) {
                for (com.google.gson.JsonElement e : bundle.getAsJsonArray("items")) {
                    if (!e.isJsonObject()) continue;
                    List<ItemStack> part = build(e.getAsJsonObject());
                    all.addAll(part);
                    int n = 0;
                    for (ItemStack s : part) n += s.getCount();
                    lines.add(n + "× " + part.get(0).getHoverName().getString());
                }
            }
        } catch (IllegalStateException ex) {
            return fail("MISSING", ex.getMessage());
        }
        Inventory inv = p.getInventory();
        if (!fits(inv, all)) return fail("FULL", "Inventar plin.");
        for (ItemStack s : all) {
            ItemStack rest = s.copy();
            inv.add(rest);
            if (!rest.isEmpty()) { // nu ar trebui sa se intample dupa simulare; nu pierdem itemul
                LOG.warn("Kit: rest neasteptat la {} ({}), il las pe jos", p.getGameProfile().getName(), rest);
                p.drop(rest, false);
            }
        }
        p.containerMenu.broadcastChanges();
        JsonObject o = new JsonObject();
        o.addProperty("ok", true);
        o.addProperty("code", "OK");
        JsonArray la = new JsonArray();
        for (String l : lines) la.add(new com.google.gson.JsonPrimitive(l));
        o.add("lines", la);
        return o;
    }
}
