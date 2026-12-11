package ro.solarstudios.flowcity.egk.ecase.core;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import ro.solarstudios.flowcity.egk.ecase.core.CrateManager;
import ro.solarstudios.flowcity.egk.ecase.core.block.CrateBlock;

@Mod.EventBusSubscriber(modid="flowcitycore")
public class ModEvents {
    @SubscribeEvent
    public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        Display.TextDisplay textDisplay;
        if (event.getLevel().isClientSide()) {
            return;
        }
        Entity entity = event.getEntity();
        if (entity instanceof Display.TextDisplay && (textDisplay = (Display.TextDisplay)entity).getTags().contains("ecase_hologram")) {
            BlockPos pos = new BlockPos((int)Math.floor(textDisplay.getX()), (int)Math.floor(textDisplay.getY() - 1.25), (int)Math.floor(textDisplay.getZ()));
            Level level = event.getLevel();
            BlockState state = level.getBlockState(pos);
            if (!(state.getBlock() instanceof CrateBlock)) {
                textDisplay.discard();
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        Player player = event.getEntity();
        if (player instanceof ServerPlayer) {
            ServerPlayer serverPlayer = (ServerPlayer)player;
            CrateManager.forceCompletePendingRoll(serverPlayer);
            CrateManager.clearCooldown(serverPlayer.getUUID());
        }
    }
}
