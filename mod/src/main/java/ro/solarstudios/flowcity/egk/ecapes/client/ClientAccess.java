package ro.solarstudios.flowcity.egk.ecapes.client;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import ro.solarstudios.flowcity.egk.ecapes.client.gui.CapesScreen;

@OnlyIn(value=Dist.CLIENT)
@Mod.EventBusSubscriber(modid="flowcitycore", value={Dist.CLIENT})
public class ClientAccess {
    public static final Map<UUID, String> activeCapes = new HashMap<UUID, String>();
    private static final Map<String, ResourceLocation> CAPE_TEXTURE_CACHE = new HashMap<String, ResourceLocation>();

    public static ResourceLocation getCapeTexture(String capeId) {
        return CAPE_TEXTURE_CACHE.computeIfAbsent(capeId, id -> new ResourceLocation("flowcitycore", "textures/capes/" + id + ".png"));
    }

    public static void updateCapes(Map<UUID, String> capes) {
        activeCapes.clear();
        activeCapes.putAll(capes);
    }

    public static void setPlayerCape(UUID player, String capeId) {
        if (capeId == null || capeId.isEmpty() || capeId.equals("none")) {
            activeCapes.remove(player);
        } else {
            activeCapes.put(player, capeId);
        }
    }

    @SubscribeEvent
    public static void onPlayerLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        activeCapes.clear();
    }

    public static void openCapesGui() {
        Minecraft.getInstance().setScreen((Screen)new CapesScreen());
    }
}
