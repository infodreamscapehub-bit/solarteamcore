package ro.solarstudios.flowcity.egk.utility.items.armor.ghiozdan;

import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import ro.solarstudios.flowcity.egk.utility.items.armor.ghiozdan.BackpackVisualState;

@Mod.EventBusSubscriber(modid="flowcitycore", value={Dist.CLIENT})
public final class BackpackVisualClientEvents {
    private BackpackVisualClientEvents() {
    }

    @SubscribeEvent
    public static void onEntityLeaveLevel(EntityLeaveLevelEvent event) {
        if (event.getEntity() instanceof Player) {
            BackpackVisualState.forget(event.getEntity().getId());
        }
    }
}
