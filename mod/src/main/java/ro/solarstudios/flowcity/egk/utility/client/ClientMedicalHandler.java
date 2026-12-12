package ro.solarstudios.flowcity.egk.utility.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import ro.solarstudios.flowcity.egk.utility.client.gui.BandageMinigameScreen;
import ro.solarstudios.flowcity.egk.utility.client.gui.MedicalAdminScreen;
import ro.solarstudios.flowcity.egk.utility.client.gui.MedicalRespawnAdminScreen;
import ro.solarstudios.flowcity.egk.utility.client.gui.MedkitMinigameScreen;

public class ClientMedicalHandler {
    public static void openMinigame(int targetEntityId, boolean isMedkit, int tier, long token) {
        ClientMedicalHandler.openMinigame(targetEntityId, isMedkit, tier, token, -1);
    }

    public static void openMinigame(int targetEntityId, boolean isMedkit, int tier, long token, int defibEntityId) {
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            Entity entity;
            if (mc.level != null && (entity = mc.level.getEntity(targetEntityId)) instanceof LivingEntity) {
                LivingEntity targetLiving = (LivingEntity)entity;
                if (isMedkit) {
                    mc.setScreen((Screen)new MedkitMinigameScreen(targetLiving, tier, token, defibEntityId));
                } else {
                    mc.setScreen((Screen)new BandageMinigameScreen(targetLiving, tier, token));
                }
            }
        });
    }

    public static void openAdminGui(String jsonConfig) {
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> mc.setScreen((Screen)new MedicalAdminScreen(jsonConfig)));
    }

    public static void openRespawnAdminGui(int withMedicsMinutes, int withoutMedicsMinutes, int earlyWindowMinutes) {
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> mc.setScreen((Screen)new MedicalRespawnAdminScreen(withMedicsMinutes, withoutMedicsMinutes, earlyWindowMinutes)));
    }
}
