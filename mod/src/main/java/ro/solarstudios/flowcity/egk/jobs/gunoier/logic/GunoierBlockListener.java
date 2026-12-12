package ro.solarstudios.flowcity.egk.jobs.gunoier.logic;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.network.packet.PacketShowNotification;
import ro.solarstudios.flowcity.egk.jobs.core.registries.ModItems;
import ro.solarstudios.flowcity.egk.jobs.core.registries.ModSounds;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.EconomyConfig;
import ro.solarstudios.flowcity.egk.jobs.gunoier.logic.GunoierRouteManager;
import ro.solarstudios.flowcity.egk.jobs.gunoier.network.packet.PacketOpenGunoierMinigame;
import ro.solarstudios.flowcity.egk.jobs.gunoier.network.packet.PacketOpenGunoierTruckGui;

@Mod.EventBusSubscriber(modid="flowcitycore")
public class GunoierBlockListener {
    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        double dz;
        double dy;
        if (event.getHand() != InteractionHand.MAIN_HAND) {
            return;
        }
        Player player = event.getEntity();
        if (!(player instanceof ServerPlayer)) {
            return;
        }
        ServerPlayer player2 = (ServerPlayer)player;
        UUID uuid = player2.getUUID();
        if (!GunoierRouteManager.isOnDuty(uuid)) {
            return;
        }
        GunoierRouteManager.GunoierRoute route = GunoierRouteManager.getActiveRoute(uuid);
        if (route == null) {
            return;
        }
        ItemStack heldItem = player2.getItemInHand(InteractionHand.MAIN_HAND);
        if (heldItem.isEmpty() || !heldItem.is((Item)ModItems.GARBAGE_BAG_EMPTY.get())) {
            return;
        }
        BlockPos clickedPos = event.getPos();
        double dx = route.destX - ((double)clickedPos.getX() + 0.5);
        double distSq = dx * dx + (dy = route.destY - (double)clickedPos.getY()) * dy + (dz = route.destZ - ((double)clickedPos.getZ() + 0.5)) * dz;
        if (distSq <= route.radius * route.radius * 2.0) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
            player2.level().playSound(null, (double)clickedPos.getX() + 0.5, (double)clickedPos.getY() + 0.5, (double)clickedPos.getZ() + 0.5, (SoundEvent)ModSounds.GARBAGEBIN_OPEN.get(), SoundSource.BLOCKS, 1.0f, 1.0f);
            ModNetwork.sendToPlayer(new PacketOpenGunoierMinigame(), player2);
        }
    }

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getHand() != InteractionHand.MAIN_HAND) {
            return;
        }
        Player player = event.getEntity();
        if (!(player instanceof ServerPlayer)) {
            return;
        }
        ServerPlayer player2 = (ServerPlayer)player;
        Entity target = event.getTarget();
        if (target.getPersistentData().getBoolean("IsGunoierTruck")) {
            UUID uuid = player2.getUUID();
            if (!GunoierRouteManager.isOnDuty(uuid)) {
                event.setCanceled(true);
                ModNetwork.sendToPlayer(new PacketShowNotification("Nu esti de serviciu!", true), player2);
                return;
            }
            String ownerUuid = target.getPersistentData().getString("egk_owner_uuid");
            if (!ownerUuid.equals(uuid.toString()) && !player2.hasPermissions(2)) {
                event.setCanceled(true);
                ModNetwork.sendToPlayer(new PacketShowNotification("Acesta nu este camionul tau de job!", true), player2);
                return;
            }
            ItemStack held = player2.getItemInHand(InteractionHand.MAIN_HAND);
            boolean holdingFullBag = !held.isEmpty() && held.is((Item)ModItems.GARBAGE_BAG_FULL.get());
            boolean isSneaking = player2.isSecondaryUseActive();
            if (holdingFullBag || isSneaking) {
                event.setCanceled(true);
                GunoierRouteManager.GunoierRoute route = GunoierRouteManager.getActiveRoute(uuid);
                if (route != null) {
                    int maxBags = EconomyConfig.getGunoierMaxBagsForLevel(route.level);
                    ModNetwork.sendToPlayer(new PacketOpenGunoierTruckGui(route.loadedBags, maxBags), player2);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onAttackEntity(AttackEntityEvent event) {
        Player player = event.getEntity();
        if (!(player instanceof ServerPlayer)) {
            return;
        }
        ServerPlayer player2 = (ServerPlayer)player;
        Entity target = event.getTarget();
        if (target.getPersistentData().getBoolean("IsGunoierTruck")) {
            UUID uuid = player2.getUUID();
            if (!GunoierRouteManager.isOnDuty(uuid)) {
                event.setCanceled(true);
                ModNetwork.sendToPlayer(new PacketShowNotification("Nu esti de serviciu!", true), player2);
                return;
            }
            String ownerUuid = target.getPersistentData().getString("egk_owner_uuid");
            if (!ownerUuid.equals(uuid.toString()) && !player2.hasPermissions(2)) {
                event.setCanceled(true);
                ModNetwork.sendToPlayer(new PacketShowNotification("Acesta nu este camionul tau de job!", true), player2);
                return;
            }
            event.setCanceled(true);
            GunoierRouteManager.GunoierRoute route = GunoierRouteManager.getActiveRoute(uuid);
            if (route != null) {
                int maxBags = EconomyConfig.getGunoierMaxBagsForLevel(route.level);
                ModNetwork.sendToPlayer(new PacketOpenGunoierTruckGui(route.loadedBags, maxBags), player2);
            }
        }
    }

    @SubscribeEvent
    public static void onGunoierBlockBreak(BlockEvent.BreakEvent event) {
        if (event.getLevel() == null || event.getLevel().isClientSide() || event.getPlayer() == null) {
            return;
        }
        BlockPos pos = event.getPos();
        String world = event.getPlayer().level().dimension().location().toString();
        for (JobDatabase.GunoierDestinationData dest : GunoierRouteManager.getDestinations()) {
            ServerPlayer sp;
            if (!world.equals(dest.world) || pos.getX() != (int)Math.floor(dest.x) || pos.getY() != (int)Math.floor(dest.y) || pos.getZ() != (int)Math.floor(dest.z)) continue;
            event.setCanceled(true);
            Player player = event.getPlayer();
            if (player instanceof ServerPlayer && (sp = (ServerPlayer)player).hasPermissions(2)) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Nu poti sparge acest bloc! Este setat ca ghena de gunoi. Sterge locatia mai intai.", true), sp);
            }
            return;
        }
        for (JobDatabase.GunoierStationData station : GunoierRouteManager.getStations()) {
            ServerPlayer sp;
            if (!world.equals(station.world) || pos.getX() != (int)Math.floor(station.x) || pos.getY() != (int)Math.floor(station.y) || pos.getZ() != (int)Math.floor(station.z)) continue;
            event.setCanceled(true);
            Player player = event.getPlayer();
            if (player instanceof ServerPlayer && (sp = (ServerPlayer)player).hasPermissions(2)) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Nu poti sparge acest bloc! Este setat ca statie de gunoi. Sterge locatia mai intai.", true), sp);
            }
            return;
        }
    }
}
