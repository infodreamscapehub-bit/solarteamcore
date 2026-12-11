package ro.solarstudios.flowcity.egk.utility.items.armor.ghiozdan;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import ro.solarstudios.flowcity.egk.utility.items.armor.ghiozdan.GhiozdanItem;
import ro.solarstudios.flowcity.egk.net.EgkNet;
import ro.solarstudios.flowcity.egk.utility.network.packet.S2C_SyncBackpackVisual;

@Mod.EventBusSubscriber(modid="flowcitycore")
public final class BackpackVisualSync {
    private static final int VISUAL_POLL_INTERVAL_TICKS = 5;
    private static final Map<UUID, Visual> LAST_SYNCED = new HashMap<UUID, Visual>();

    private BackpackVisualSync() {
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        ServerPlayer player;
        block2: {
            block3: {
                block1: {
                    Player player2;
                    if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide || !((player2 = event.player) instanceof ServerPlayer)) break block1;
                    player = (ServerPlayer)player2;
                    if (player.tickCount % 5 == 0) break block2;
                    break block3;
                }
                return;
            }
            return;
        }
        Visual current = Visual.from(player);
        if (!current.equals(LAST_SYNCED.put(player.getUUID(), current))) {
            EgkNet.sendToAllTracking(current.toPacket(player.getId()), (Entity)player);
        }
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        Player player = event.getEntity();
        if (player instanceof ServerPlayer) {
            ServerPlayer receiver = (ServerPlayer)player;
            net.minecraft.world.entity.Entity target = event.getTarget();
            if (target instanceof ServerPlayer) {
                ServerPlayer trackedPlayer = (ServerPlayer)target;
                EgkNet.sendToPlayer(Visual.from(trackedPlayer).toPacket(trackedPlayer.getId()), receiver);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        LAST_SYNCED.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        LAST_SYNCED.clear();
    }

    private record Visual(int backpackItemId, int color) {
        private static final int NO_BACKPACK = -1;

        private static Visual from(ServerPlayer player) {
            Visual visual;
            block3: {
                block1: {
                    int itemId;
                    GhiozdanItem backpack;
                    ItemStack stack;
                    block2: {
                        block0: {
                            Item item;
                            stack = GhiozdanItem.getFirstBackpack((Player)player);
                            if (stack.isEmpty() || !((item = stack.getItem()) instanceof GhiozdanItem)) break block0;
                            backpack = (GhiozdanItem)item;
                            itemId = BuiltInRegistries.ITEM.getId(stack.getItem());
                            if (itemId < 0) break block1;
                            break block2;
                        }
                        return new Visual(-1, 0);
                    }
                    visual = new Visual(itemId, backpack.getColor(stack) & 0xFFFFFF);
                    break block3;
                }
                visual = new Visual(-1, 0);
            }
            return visual;
        }

        private S2C_SyncBackpackVisual toPacket(int playerId) {
            return new S2C_SyncBackpackVisual(playerId, this.backpackItemId, this.color);
        }
    }
}
