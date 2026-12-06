package ro.solarstudios.flowcity.bridge.tablet;

import com.google.gson.JsonObject;
import org.bukkit.entity.Player;
import ro.solarstudios.flowcity.bridge.module.JsonModule;

/** Tableta FlowCity: spune clientului ce profile are jucatorul (decise de permisiuni, nu de client). */
public final class TabletModule extends JsonModule {
    @Override
    public String id() {
        return "tablet";
    }

    @Override
    protected void onEnable() {
        on("profile", (p, j) -> send(p, "profile", profiles(p)));
    }

    static boolean has(Player p, String... perms) {
        for (String s : perms) if (p.hasPermission(s)) return true;
        return false;
    }

    static JsonObject profiles(Player p) {
        JsonObject o = new JsonObject();
        o.addProperty("civil", true);
        o.addProperty("police", has(p, "flowcity.mdt.use", "flowcity.mdt.admin"));
        o.addProperty("smurd", has(p, "flowcity.medical.staff", "flowcity.medical.doctor", "flowcity.medical.admin", "flowcity.ems.officer"));
        return o;
    }
}
