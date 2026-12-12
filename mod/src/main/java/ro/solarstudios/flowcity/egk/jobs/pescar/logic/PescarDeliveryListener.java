package ro.solarstudios.flowcity.egk.jobs.pescar.logic;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.ItemFishedEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.network.packet.PacketShowNotification;
import ro.solarstudios.flowcity.egk.jobs.pescar.logic.PescarRouteManager;
import ro.solarstudios.flowcity.egk.jobs.pescar.logic.PescarZone;
import ro.solarstudios.flowcity.egk.jobs.pescar.logic.PescarZoneManager;
import ro.solarstudios.flowcity.egk.jobs.pescar.network.packet.PacketOpenPescarMinigame;

@Mod.EventBusSubscriber(modid="flowcitycore")
public class PescarDeliveryListener {
    private static final Map<UUID, Long> lastWarningNotification = new ConcurrentHashMap<UUID, Long>();
    private static final long WARNING_COOLDOWN_MS = 2500L;

    private static void sendDutyWarning(ServerPlayer player) {
        UUID uuid = player.getUUID();
        long now = System.currentTimeMillis();
        Long last = lastWarningNotification.get(uuid);
        if (last == null || now - last > 2500L) {
            lastWarningNotification.put(uuid, now);
            ModNetwork.sendToPlayer(new PacketShowNotification("Nu ai intrat in tura de Pescar! Mergi la NPC pentru a incepe tura.", true), player);
        }
    }

    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        UUID uuid;
        BlockPos playerPos;
        String worldName;
        if (event.getLevel().isClientSide()) {
            return;
        }
        Player player = event.getEntity();
        if (!(player instanceof ServerPlayer)) {
            return;
        }
        ServerPlayer player2 = (ServerPlayer)player;
        ItemStack held = event.getItemStack();
        if (held.getItem() instanceof FishingRodItem && PescarZoneManager.isInsideAnyZone(worldName = player2.level().dimension().location().toString(), playerPos = player2.blockPosition()) && !PescarRouteManager.isOnDuty(uuid = player2.getUUID())) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
            PescarDeliveryListener.sendDutyWarning(player2);
        }
    }

    @SubscribeEvent
    public static void onItemFished(ItemFishedEvent event) {
        if (event.getEntity().level().isClientSide()) {
            return;
        }
        Player player = event.getEntity();
        if (!(player instanceof ServerPlayer)) {
            return;
        }
        ServerPlayer player2 = (ServerPlayer)player;
        UUID uuid = player2.getUUID();
        FishingHook oldHook = event.getHookEntity();
        if (oldHook == null) {
            return;
        }
        BlockPos hookPos = oldHook.blockPosition();
        BlockPos playerPos = player2.blockPosition();
        String worldName = player2.level().dimension().location().toString();
        PescarZone zone = PescarZoneManager.getZoneAt(worldName, hookPos);
        if (zone == null) {
            zone = PescarZoneManager.getZoneAt(worldName, playerPos);
        }
        if (zone != null) {
            if (!PescarRouteManager.isOnDuty(uuid)) {
                event.setCanceled(true);
                PescarDeliveryListener.sendDutyWarning(player2);
                return;
            }
            if (PescarRouteManager.getPendingCatch(uuid) != null) {
                event.setCanceled(true);
                return;
            }
            JobDatabase.PescarDropData drop = PescarZoneManager.getRandomDropForZone(zone.getName());
            if (drop == null) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Aceasta zona nu are drop-uri configurate! Contacteaza un admin.", true), player2);
                event.setCanceled(true);
                return;
            }
            PescarRouteManager.setPendingCatch(uuid, drop);
            event.setCanceled(true);
            player2.getServer().execute(() -> {
                if (player2.isRemoved() || player2.hasDisconnected()) {
                    return;
                }
                ItemStack rodStack = player2.getMainHandItem();
                if (!(rodStack.getItem() instanceof FishingRodItem)) {
                    rodStack = player2.getOffhandItem();
                }
                int luck = EnchantmentHelper.getFishingLuckBonus((ItemStack)rodStack);
                int speed = EnchantmentHelper.getFishingSpeedBonus((ItemStack)rodStack);
                FishingHook newHook = new FishingHook((Player)player2, player2.level(), luck, speed);
                newHook.setPos(oldHook.getX(), oldHook.getY(), oldHook.getZ());
                newHook.setDeltaMovement(0.0, -0.05, 0.0);
                player2.level().addFreshEntity((Entity)newHook);
                player.fishing = newHook;
            });
            int minigameType = player2.getRandom().nextInt(3) + 1;
            ModNetwork.sendToPlayer(new PacketOpenPescarMinigame(minigameType, drop.itemId, drop.minQty), player2);
        } else if (PescarRouteManager.isOnDuty(uuid)) {
            ModNetwork.sendToPlayer(new PacketShowNotification("Trebuie sa pescuiesti intr-o zona speciala de pescuit!", true), player2);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onPlayerDeath(LivingDeathEvent event) {
        LivingEntity livingEntity = event.getEntity();
        if (livingEntity instanceof ServerPlayer) {
            ServerPlayer player = (ServerPlayer)livingEntity;
            UUID uuid = player.getUUID();
            PescarRouteManager.clearPendingCatch(uuid);
            lastWarningNotification.remove(uuid);
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        Player player = event.getEntity();
        if (player instanceof ServerPlayer) {
            ServerPlayer player2 = (ServerPlayer)player;
            UUID uuid = player2.getUUID();
            PescarRouteManager.endDuty(uuid);
            lastWarningNotification.remove(uuid);
        }
    }
}
