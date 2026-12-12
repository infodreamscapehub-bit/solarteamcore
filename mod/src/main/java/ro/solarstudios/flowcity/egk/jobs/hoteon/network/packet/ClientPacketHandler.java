package ro.solarstudios.flowcity.egk.jobs.hoteon.network.packet;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import ro.solarstudios.flowcity.egk.jobs.hoteon.client.EonLocationScreen;
import ro.solarstudios.flowcity.egk.jobs.hoteon.client.EonLootScreen;
import ro.solarstudios.flowcity.egk.jobs.hoteon.client.EonThiefScreen;
import ro.solarstudios.flowcity.egk.jobs.hoteon.command.EonLocationManager;

public class ClientPacketHandler {
    public static void handleOpenScreen(BlockPos pos, int antennaTypeOrdinal) {
        Minecraft.getInstance().setScreen((Screen)new EonThiefScreen(pos, antennaTypeOrdinal));
    }

    public static void handleOpenLootScreen(List<ItemStack> loots) {
        Minecraft.getInstance().setScreen((Screen)new EonLootScreen(loots));
    }

    public static void handleOpenLocationScreen(List<EonLocationManager.EonLocation> locations) {
        Minecraft.getInstance().setScreen((Screen)new EonLocationScreen(locations));
    }
}
