package ro.solarstudios.flowcity.maps.logic;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import ro.solarstudios.flowcity.maps.command.MapCommand;
import ro.solarstudios.flowcity.maps.logic.StreetGraphManager;
import ro.solarstudios.flowcity.maps.network.ModNetwork;
import ro.solarstudios.flowcity.maps.registry.ModBlocks;

@Mod.EventBusSubscriber(modid="flowcitycore")
public class StreetEvents {
    @SubscribeEvent
    public static void onBlockPlace(BlockEvent.EntityPlaceEvent event) {
        LevelAccessor level = event.getLevel();
        if (level.isClientSide()) {
            return;
        }
        BlockState state = event.getPlacedBlock();
        if (StreetEvents.isGpsBlock(state)) {
            String string;
            BlockPos pos = event.getPos();
            if (level instanceof Level) {
                Level world = (Level)level;
                string = world.dimension().location().toString();
            } else {
                string = "minecraft:overworld";
            }
            String dimension = string;
            StreetGraphManager.registerNode(pos.immutable(), state, dimension);
            if (level instanceof ServerLevel) {
                ServerLevel serverLevel = (ServerLevel)level;
                ModNetwork.syncStreetGraphToAll(serverLevel.getServer());
            }
        }
    }

    @SubscribeEvent
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        LevelAccessor level = event.getLevel();
        if (level.isClientSide()) {
            return;
        }
        BlockState state = event.getState();
        if (StreetEvents.isGpsBlock(state)) {
            String string;
            ServerPlayer serverPlayer;
            Player player = event.getPlayer();
            if (player instanceof ServerPlayer && !MapCommand.debugPlayers.containsKey((serverPlayer = (ServerPlayer)player).getUUID())) {
                event.setCanceled(true);
                if (serverPlayer.hasPermissions(2)) {
                    serverPlayer.sendSystemMessage((Component)Component.literal((String)"\u00a7cNu poti sparge blocurile GPS fara modul Debug (/emaps debug-streets)!"));
                }
                return;
            }
            BlockPos pos = event.getPos();
            if (level instanceof Level) {
                Level world = (Level)level;
                string = world.dimension().location().toString();
            } else {
                string = "minecraft:overworld";
            }
            String dimension = string;
            StreetGraphManager.removeNode(pos.immutable(), dimension);
            if (level instanceof ServerLevel) {
                ServerLevel serverLevel = (ServerLevel)level;
                ModNetwork.syncStreetGraphToAll(serverLevel.getServer());
            }
        }
    }

    private static boolean isGpsBlock(BlockState state) {
        return state.is((Block)ModBlocks.GPS_INTERSECTION.get()) || state.is((Block)ModBlocks.GPS_PATH.get()) || state.is((Block)ModBlocks.GPS_ONEWAY.get()) || state.is((Block)ModBlocks.GPS_TWOWAY.get());
    }
}
