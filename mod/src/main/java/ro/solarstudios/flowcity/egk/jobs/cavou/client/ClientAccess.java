package ro.solarstudios.flowcity.egk.jobs.cavou.client;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import ro.solarstudios.flowcity.egk.jobs.cavou.client.CrowbarMinigameScreen;
import ro.solarstudios.flowcity.egk.jobs.cavou.client.GraveConfigScreen;
import ro.solarstudios.flowcity.egk.jobs.cavou.client.GraveJobScreen;
import ro.solarstudios.flowcity.egk.jobs.cavou.client.StoneCrackingMinigameScreen;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;

public class ClientAccess {
    public static void openMinigameScreen(BlockPos pos, int minigameType, List<ItemStack> previewItems) {
        if (minigameType == 1) {
            Minecraft.getInstance().setScreen((Screen)new StoneCrackingMinigameScreen(pos));
        } else {
            Minecraft.getInstance().setScreen((Screen)new CrowbarMinigameScreen(pos, previewItems));
        }
    }

    public static void openConfigScreen(List<JobDatabase.GraveLocationData> locations) {
        ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess.adminGraveLocations.clear();
        ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess.adminGraveLocations.addAll(locations);
        Minecraft.getInstance().setScreen((Screen)new GraveConfigScreen());
    }

    public static void openGraveJobScreen(boolean hasLicense, boolean isHired, int startHour, int endHour) {
        Minecraft.getInstance().setScreen((Screen)new GraveJobScreen(hasLicense, isHired, startHour, endHour));
    }
}
