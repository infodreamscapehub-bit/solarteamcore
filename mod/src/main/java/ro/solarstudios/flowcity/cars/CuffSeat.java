package ro.solarstudios.flowcity.cars;

import com.google.gson.JsonObject;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

/**
 * Transportul unui suspect incatusat in vehiculele REALE ale modului "vehicle": urcarea pe un loc de pasager liber (niciodata locul 0 = sofer)
 * si coborarea lui. Totul prin reflexie pe API-ul public al modului (SeatTracker); daca ceva lipseste, intoarce un motiv, nu crapa.
 */
public final class CuffSeat {
    private CuffSeat() {}

    private static JsonObject res(boolean ok, String msg) {
        JsonObject o = new JsonObject();
        o.addProperty("ok", ok);
        if (!ok) o.addProperty("msg", msg);
        return o;
    }

    private static Entity find(MinecraftServer server, UUID id) {
        for (ServerLevel l : server.getAllLevels()) {
            Entity e = l.getEntity(id);
            if (e != null) return e;
        }
        return null;
    }

    private static Object call0(Object o, String name) throws Exception {
        return o.getClass().getMethod(name).invoke(o);
    }

    /** Intoarce (ok, seat) - seat = indexul ales; sau ok=false cu motiv. */
    public static JsonObject seat(MinecraftServer server, JsonObject in) {
        try {
            Entity veh = find(server, UUID.fromString(in.get("vehicle").getAsString()));
            ServerPlayer p = server.getPlayerList().getPlayerByName(in.get("player").getAsString());
            if (veh == null || !veh.isAlive()) return res(false, "vehiculul nu mai exista");
            if (p == null) return res(false, "jucatorul nu e online");
            if (!VehicleApi.isVehicle(veh)) return res(false, "nu e un vehicul real");
            if (p.isPassenger()) return res(false, "suspectul e deja intr-un vehicul");
            Object props = call0(veh, "getProperties");
            int seats = ((java.util.List<?>) call0(props, "getSeats")).size();
            Object tracker = call0(veh, "getSeatTracker");
            java.lang.reflect.Method avail = tracker.getClass().getMethod("isSeatAvailable", int.class);
            int pick = -1;
            for (int i = 1; i < seats; i++) {
                if ((Boolean) avail.invoke(tracker, i)) {
                    pick = i;
                    break;
                }
            }
            if (pick < 0) return res(false, seats <= 1 ? "vehiculul are un singur loc" : "nu e loc liber de pasager");
            if (!p.startRiding(veh, true)) return res(false, "vehiculul nu a acceptat pasagerul");
            tracker.getClass().getMethod("setSeatIndex", int.class, UUID.class).invoke(tracker, pick, p.getUUID());
            JsonObject o = res(true, "");
            o.addProperty("seat", pick);
            return o;
        } catch (Throwable t) {
            return res(false, "API vehicul indisponibil: " + t.getClass().getSimpleName());
        }
    }

    /** Scoate suspectul din vehicul (langa vehicul, nu in el). */
    public static JsonObject unseat(MinecraftServer server, JsonObject in) {
        try {
            ServerPlayer p = server.getPlayerList().getPlayerByName(in.get("player").getAsString());
            if (p == null) return res(false, "jucatorul nu e online");
            Entity veh = p.getVehicle();
            if (veh == null) return res(false, "nu e intr-un vehicul");
            try {
                Object tracker = call0(veh, "getSeatTracker");
                tracker.getClass().getMethod("remove", UUID.class).invoke(tracker, p.getUUID());
            } catch (Throwable ignored) {
                // curatenia locului e best-effort
            }
            p.stopRiding();
            return res(true, "");
        } catch (Throwable t) {
            return res(false, "API vehicul indisponibil: " + t.getClass().getSimpleName());
        }
    }
}
