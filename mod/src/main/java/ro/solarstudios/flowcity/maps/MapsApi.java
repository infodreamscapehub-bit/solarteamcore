package ro.solarstudios.flowcity.maps;

import net.minecraft.client.Minecraft;
import ro.solarstudios.flowcity.maps.client.ClientAccess;
import ro.solarstudios.flowcity.maps.client.gui.FullMapScreen;
import ro.solarstudios.flowcity.maps.network.packet.S2C_SyncWaypointsPacket;

/** Puntea dintre restul modului (telefon, tableta, Spital, notificari) si harta: deschidere, navigare, distanta. Doar client. */
public final class MapsApi {
    private MapsApi() {}

    public static void openMap() {
        Minecraft.getInstance().setScreen(new FullMapScreen());
    }

    public static boolean active() {
        return ClientAccess.activeGPSWaypoint != null;
    }

    public static String name() {
        S2C_SyncWaypointsPacket.WaypointEntry w = ClientAccess.activeGPSWaypoint;
        return w == null ? "" : ClientAccess.cleanWaypointName(w.name());
    }

    /** Distanta pana la destinatie in blocuri, sau -1 daca nu e navigare activa. */
    public static double distance() {
        return active() ? ClientAccess.getDistanceToActiveGPS() : -1;
    }

    public static String fmtDist(double d) {
        if (d < 0) return "";
        return d >= 1000 ? String.format(java.util.Locale.ROOT, "%.1f km", d / 1000.0) : (int) Math.round(d) + " m";
    }

    /** Porneste navigarea spre (x, z), ca un punct temporar (acelasi mecanism ca /gps set). */
    public static void navigate(String name, double x, double z) {
        Minecraft mc = Minecraft.getInstance();
        double y = mc.player == null ? 64 : mc.player.getY();
        ClientAccess.waypoints.removeIf(w -> w.id() == -999);
        S2C_SyncWaypointsPacket.WaypointEntry e = new S2C_SyncWaypointsPacket.WaypointEntry(-999, name, x, y, z, 0);
        ClientAccess.waypoints.add(e);
        ClientAccess.setGPSWaypoint(e);
    }
}
