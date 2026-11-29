package ro.solarstudios.flowcity.payday;

import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import ro.solarstudios.flowcity.module.ClientModules;
import ro.solarstudios.flowcity.module.JsonClientModule;

/** Modulul client "payday": doar pentru ecranul de administrare (FAdmin > PayDay). Banii si mesajele vin de pe server. */
public final class PaydayClient extends JsonClientModule {
    private static PaydayClient instance;

    private PaydayClient() {
        on("adm", d -> PaydayState.apply(d));
    }

    @Override
    public String id() {
        return "payday";
    }

    /** Apelat din ClientInit.register(). */
    public static void register() {
        instance = new PaydayClient();
        ClientModules.register(instance);
    }

    public static void adminSend(String action, JsonObject body) {
        if (instance == null) return;
        instance.send(action, body == null ? new JsonObject() : body);
    }

    /** Apelat din FAdmin: cere datele si deschide ecranul. */
    public static void openAdmin() {
        adminSend("adm.get", null);
        Minecraft.getInstance().setScreen(new PaydayAdminScreen());
    }
}
