package ro.solarstudios.flowcity.egk.jobs.padurar.logic;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import ro.solarstudios.flowcity.egk.jobs.padurar.logic.PadurarRouteManager;
import ro.solarstudios.flowcity.egk.jobs.padurar.logic.PadurarZoneManager;

@Mod.EventBusSubscriber(modid="flowcitycore")
public class PadurarDeliveryListener {
    @SubscribeEvent
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        BlockState state;
        ServerPlayer player;
        String worldName;
        Player player2 = event.getPlayer();
        if (player2 instanceof ServerPlayer && PadurarZoneManager.isInsideAnyZone(worldName = (player = (ServerPlayer)player2).level().dimension().location().toString(), event.getPos()) && PadurarZoneManager.isWoodBlockAllowed(state = event.getState()) && !PadurarRouteManager.isOnDuty(player.getUUID())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        BlockState state;
        ServerPlayer player;
        String worldName;
        if (event.getLevel().isClientSide) {
            return;
        }
        Player player2 = event.getEntity();
        if (player2 instanceof ServerPlayer && PadurarZoneManager.isInsideAnyZone(worldName = (player = (ServerPlayer)player2).level().dimension().location().toString(), event.getPos()) && PadurarZoneManager.isWoodBlockAllowed(state = player.level().getBlockState(event.getPos())) && !PadurarRouteManager.isOnDuty(player.getUUID())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        Player player = event.getEntity();
        if (player instanceof ServerPlayer) {
            ServerPlayer player2 = (ServerPlayer)player;
            PadurarRouteManager.endDuty(player2.getUUID());
        }
    }
}
