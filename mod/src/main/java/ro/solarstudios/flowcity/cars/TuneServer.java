package ro.solarstudios.flowcity.cars;

import com.google.gson.JsonObject;
import net.minecraft.server.MinecraftServer;

/** Operatii de tuning pe masini (stage 2): inspectie, aplicare configuratie, reparatie. */
final class TuneServer {
    private TuneServer() {}

    static JsonObject handle(MinecraftServer server, String sub, JsonObject in) {
        return AutoServer.fail("Subcomanda necunoscuta: " + sub);
    }
}
