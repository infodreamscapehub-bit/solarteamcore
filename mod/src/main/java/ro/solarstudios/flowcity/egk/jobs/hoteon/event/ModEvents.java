package ro.solarstudios.flowcity.egk.jobs.hoteon.event;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.network.packet.PacketShowNotification;
import ro.solarstudios.flowcity.egk.jobs.hoteon.EonJobHelper;
import ro.solarstudios.flowcity.egk.jobs.hoteon.command.EonLocationManager;
import ro.solarstudios.flowcity.egk.jobs.hoteon.command.ModCommands;
import ro.solarstudios.flowcity.egk.jobs.hoteon.item.ModItems;
import ro.solarstudios.flowcity.egk.jobs.hoteon.network.ModMessages;
import ro.solarstudios.flowcity.egk.jobs.hoteon.network.packet.OpenThiefScreenPacket;
import ro.solarstudios.flowcity.egk.jobs.hoteon.network.packet.ThiefActionPacket;

@Mod.EventBusSubscriber(modid="flowcitycore", bus=Mod.EventBusSubscriber.Bus.FORGE)
public class ModEvents {
    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        ModCommands.register((CommandDispatcher<CommandSourceStack>)event.getDispatcher());
    }

    @SubscribeEvent
    public static void onBlockClick(PlayerInteractEvent.RightClickBlock event) {
        BlockPos pos = event.getPos();
        String dimension = event.getLevel().dimension().location().toString();
        EonLocationManager.EonLocation loc = EonLocationManager.getLocation(pos.getX(), pos.getY(), pos.getZ(), dimension);
        if (loc != null) {
            Player player = event.getEntity();
            if (!event.getLevel().isClientSide && player instanceof ServerPlayer) {
                ServerPlayer serverPlayer = (ServerPlayer)player;
                JobDatabase.getActiveJob(serverPlayer.getUUID()).thenAccept(activeJob -> serverPlayer.getServer().execute(() -> {
                    long endTick;
                    if (serverPlayer.isRemoved()) {
                        return;
                    }
                    if (!serverPlayer.hasPermissions(2) && !EonJobHelper.isHoteonJob(activeJob)) {
                        return;
                    }
                    long currentTick = serverPlayer.level().getGameTime();
                    if (currentTick < (endTick = loc.getCooldownEndTick(serverPlayer.getUUID()))) {
                        long remainingTicks = endTick - currentTick;
                        long remainingSeconds = remainingTicks / 20L;
                        long mins = remainingSeconds / 60L;
                        long secs = remainingSeconds % 60L;
                        ModNetwork.sendToPlayer(new PacketShowNotification("[E.ON] Aceasta componenta a fost vandalizata recent. Mentenanta in curs: " + mins + " min " + secs + " sec.", true), serverPlayer);
                    } else if (serverPlayer.getItemInHand(InteractionHand.MAIN_HAND).is((Item)ModItems.PLIERS.get()) || serverPlayer.getItemInHand(InteractionHand.OFF_HAND).is((Item)ModItems.PLIERS.get())) {
                        int targetGuiType = loc.guiType;
                        if (targetGuiType == 5) {
                            targetGuiType = serverPlayer.level().getRandom().nextInt(5);
                        }
                        ThiefActionPacket.startSession(serverPlayer, pos);
                        ModMessages.sendToPlayer(new OpenThiefScreenPacket(pos, targetGuiType), serverPlayer);
                    } else {
                        ModNetwork.sendToPlayer(new PacketShowNotification("Ai nevoie de cleste in mana pentru a deschide!", true), serverPlayer);
                    }
                }));
            }
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onServerStarting(ServerAboutToStartEvent event) {
        EonLocationManager.load();
        EonLocationManager.loadLoot();
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        EonLocationManager.clearAll();
        ItemStack[] itemStackArray = ModCommands.customLoots;
        synchronized (ModCommands.customLoots) {
            for (int i = 0; i < 5; ++i) {
                ModCommands.customLoots[i] = ItemStack.EMPTY;
            }
            // ** MonitorExit[var1_1] (shouldn't be in output)
            return;
        }
    }
}
