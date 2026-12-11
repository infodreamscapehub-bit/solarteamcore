package ro.solarstudios.flowcity.egk.utility.items;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import ro.solarstudios.flowcity.egk.core.init.ModMenuTypes;
import ro.solarstudios.flowcity.egk.utility.items.armor.ghiozdan.BackpackRenderLayer;
import ro.solarstudios.flowcity.egk.utility.items.armor.ghiozdan.GhiozdanScreen;

/** Partea de client a itemelor EGK: meniul ghiozdanului si ghiozdanul vizibil pe spate. */
public final class EgkItemsClient {
    private EgkItemsClient() {}

    public static void init(IEventBus bus) {
        bus.addListener(EgkItemsClient::setup);
        bus.addListener(EgkItemsClient::layers);
    }

    private static void setup(FMLClientSetupEvent e) {
        e.enqueueWork(() -> MenuScreens.register(ModMenuTypes.GHIOZDAN_MENU.get(), GhiozdanScreen::new));
    }

    private static void layers(EntityRenderersEvent.AddLayers e) {
        for (String skin : e.getSkins()) {
            LivingEntityRenderer<?, ?> r = e.getSkin(skin);
            if (r instanceof PlayerRenderer pr) pr.addLayer(new BackpackRenderLayer(pr));
        }
    }
}
