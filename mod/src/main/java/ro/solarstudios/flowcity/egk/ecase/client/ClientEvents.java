package ro.solarstudios.flowcity.egk.ecase.client;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import ro.solarstudios.flowcity.egk.ecase.client.ClientAccess;

@Mod.EventBusSubscriber(modid="flowcitycore", value={Dist.CLIENT})
public class ClientEvents {
    @SubscribeEvent
    public static void onClientLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientAccess.SYNCED_CRATES.clear();
        ClientAccess.SYNCED_SAVED_ITEMS.clear();
    }
}
