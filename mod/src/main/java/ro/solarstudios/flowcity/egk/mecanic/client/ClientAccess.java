package ro.solarstudios.flowcity.egk.mecanic.client;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import ro.solarstudios.flowcity.egk.mecanic.EMecanic;
import ro.solarstudios.flowcity.egk.mecanic.client.gui.AdminPricesScreen;
import ro.solarstudios.flowcity.egk.mecanic.client.gui.TuningScreen;

@OnlyIn(value=Dist.CLIENT)
@Mod.EventBusSubscriber(modid="flowcitycore", value={Dist.CLIENT})
public class ClientAccess {
    public static final Map<String, Double> CACHED_PRICES = new HashMap<String, Double>();
    public static volatile boolean HAS_OWNER_ACCESS = false;

    public static void openTuningGui(int vehicleEntityId, Map<String, Double> prices) {
        ClientAccess.openTuningGui(vehicleEntityId, prices, false);
    }

    public static void openTuningGui(int vehicleEntityId, Map<String, Double> prices, boolean ownerAccess) {
        CACHED_PRICES.clear();
        CACHED_PRICES.putAll(prices);
        HAS_OWNER_ACCESS = ownerAccess;
        Minecraft.getInstance().setScreen((Screen)new TuningScreen(vehicleEntityId));
    }

    public static void openAdminGui(Map<String, Double> prices) {
        CACHED_PRICES.clear();
        CACHED_PRICES.putAll(prices);
        Minecraft.getInstance().setScreen((Screen)new AdminPricesScreen());
    }

    @SubscribeEvent
    public static void onPlayerLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        CACHED_PRICES.clear();
        HAS_OWNER_ACCESS = false;
        EMecanic.LOGGER.debug("Am sters cache-ul de preturi eMecanic la logout.");
    }
}
