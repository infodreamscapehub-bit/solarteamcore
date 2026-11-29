package ro.solarstudios.flowcity.gates;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.block.BlockState;
import net.minecraft.command.CommandSource;
import net.minecraft.command.Commands;
import net.minecraft.entity.Entity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.RegistryKey;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.registry.Registry;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import ro.solarstudios.flowcity.cars.CarsServer;

/**
 * Partea de server a portilor. Pluginul Bridge e autoritatea; modulul doar executa:
 * <ul>
 *   <li>{@code fcgatemod set <0|1> <b64 "dim|x,y,z;x,y,z">}: pune/scoate ciocnirea blocurilor "poarta_bloc" (proprietatea OPEN). Fara teleportare de blocuri.</li>
 *   <li>{@code fcgatemod zones <b64 json>}: zonele de detectie a vehiculelor din jurul portilor.</li>
 *   <li>Raport catre plugin: {@code fcgate veh <poarta> <idMasina> <b64 placuta|proprietar|factiune|x|z>} - identitatea PERMANENTA a masinii din garajul FlowCity
 *       (id, placuta), nu UUID-ul entitatii.</li>
 * </ul>
 */
public final class GatesServer {
    private GatesServer() {}

    private static final class Zone {
        int id;
        String dim;
        int x0, y0, z0, x1, y1, z1;
    }

    private static volatile List<Zone> zones = new ArrayList<>();
    private static final Map<String, Long> LAST = new HashMap<>();

    static String unb64(String s) {
        return new String(Base64.getUrlDecoder().decode(s), StandardCharsets.UTF_8);
    }

    static ServerWorld level(MinecraftServer server, String dim) {
        try {
            return server.getLevel(RegistryKey.create(Registry.DIMENSION_REGISTRY, new ResourceLocation(dim)));
        } catch (RuntimeException e) {
            return null;
        }
    }

    // ------------------------------------------------------------------ comanda

    private static LiteralArgumentBuilder<CommandSource> command() {
        return Commands.literal("fcgatemod").requires(s -> s.hasPermission(2))
            .then(Commands.literal("set").then(Commands.argument("open", IntegerArgumentType.integer(0, 1))
                .then(Commands.argument("data", StringArgumentType.greedyString()).executes(c -> {
                    set(c.getSource().getServer(), IntegerArgumentType.getInteger(c, "open") == 1, StringArgumentType.getString(c, "data"));
                    return 1;
                }))))
            .then(Commands.literal("zones").then(Commands.argument("data", StringArgumentType.greedyString()).executes(c -> {
                setZones(StringArgumentType.getString(c, "data"));
                return 1;
            })));
    }

    private static void set(MinecraftServer server, boolean open, String b64) {
        String[] parts;
        try {
            parts = unb64(b64).split("\\|", 2);
        } catch (RuntimeException e) {
            return;
        }
        if (parts.length < 2) return;
        ServerWorld w = level(server, parts[0]);
        if (w == null) return;
        for (String p : parts[1].split(";")) {
            String[] c = p.split(",");
            if (c.length != 3) continue;
            try {
                BlockPos pos = new BlockPos(Integer.parseInt(c[0]), Integer.parseInt(c[1]), Integer.parseInt(c[2]));
                if (!w.hasChunkAt(pos)) continue;
                BlockState st = w.getBlockState(pos);
                if (st.getBlock() instanceof PoartaBlock && st.getValue(PoartaBlock.OPEN) != open) w.setBlock(pos, st.setValue(PoartaBlock.OPEN, open), 2 | 16);
            } catch (NumberFormatException ignored) {
                // coordonata invalida: o sarim
            }
        }
    }

    private static void setZones(String b64) {
        List<Zone> out = new ArrayList<>();
        try {
            JsonArray a = new JsonParser().parse(unb64(b64)).getAsJsonArray();
            for (JsonElement e : a) {
                JsonObject o = e.getAsJsonObject();
                Zone z = new Zone();
                z.id = o.get("id").getAsInt();
                z.dim = o.get("dim").getAsString();
                z.x0 = o.get("x0").getAsInt();
                z.y0 = o.get("y0").getAsInt();
                z.z0 = o.get("z0").getAsInt();
                z.x1 = o.get("x1").getAsInt();
                z.y1 = o.get("y1").getAsInt();
                z.z1 = o.get("z1").getAsInt();
                out.add(z);
            }
        } catch (RuntimeException e) {
            return;
        }
        zones = out;
    }

    // ------------------------------------------------------------------ detectie vehicule

    private static void scan(MinecraftServer server) {
        List<Zone> zs = zones;
        if (zs.isEmpty()) return;
        long now = System.currentTimeMillis();
        for (Zone z : zs) {
            ServerWorld w = level(server, z.dim);
            if (w == null || !w.hasChunkAt(new BlockPos(z.x0, z.y0, z.z0))) continue;
            AxisAlignedBB bb = new AxisAlignedBB(z.x0, z.y0, z.z0, z.x1 + 1, z.y1 + 1, z.z1 + 1);
            for (Entity v : w.getEntities((Entity) null, bb, e -> e.getPersistentData().contains("fcVehId"))) {
                String[] id = CarsServer.gateIdentity(server, v);
                if (id == null) continue;
                String key = z.id + ":" + id[0];
                Long last = LAST.get(key);
                if (last != null && now - last < 3000L) continue;
                LAST.put(key, now);
                String payload = id[1] + "|" + id[2] + "|" + id[3] + "|" + v.getX() + "|" + v.getZ();
                String b64 = Base64.getUrlEncoder().withoutPadding().encodeToString(payload.getBytes(StandardCharsets.UTF_8));
                try {
                    server.getCommands().performCommand(server.createCommandSourceStack(), "fcgate veh " + z.id + " " + id[0] + " " + b64);
                } catch (RuntimeException ex) {
                    // pluginul lipseste: nimic de raportat
                }
            }
        }
        if (LAST.size() > 1000) LAST.values().removeIf(t -> now - t > 60_000L);
    }

    // ------------------------------------------------------------------ evenimente

    public static final class GateEvents {
        private int ticks;

        @SubscribeEvent
        public void onCommands(RegisterCommandsEvent e) {
            e.getDispatcher().register(command());
        }

        @SubscribeEvent
        public void onTick(TickEvent.ServerTickEvent e) {
            if (e.phase != TickEvent.Phase.END) return;
            if (++ticks % 10 != 0) return;
            MinecraftServer server = net.minecraftforge.fml.server.ServerLifecycleHooks.getCurrentServer();
            if (server != null) scan(server);
        }
    }

    static StringTextComponent text(String s) {
        return new StringTextComponent(s);
    }
}
