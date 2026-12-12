package ro.solarstudios.flowcity.egk.jobs.gunoier.logic;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityMountEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.network.packet.PacketShowNotification;
import ro.solarstudios.flowcity.egk.jobs.core.registries.ModItems;
import ro.solarstudios.flowcity.egk.jobs.gunoier.logic.GunoierRouteManager;
import ro.solarstudios.flowcity.egk.jobs.gunoier.logic.GunoierVehicleManager;

@Mod.EventBusSubscriber(modid="flowcitycore")
public class GunoierDeliveryListener {
    private static final Set<UUID> distanceWarnedPlayers = ConcurrentHashMap.newKeySet();
    private static final Set<UUID> insideZonePlayers = ConcurrentHashMap.newKeySet();

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        double dz;
        double dy;
        double dx;
        double distToDestSq;
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide) {
            return;
        }
        Player player = event.player;
        UUID uuid = player.getUUID();
        if (!GunoierRouteManager.isOnDuty(uuid)) {
            distanceWarnedPlayers.remove(uuid);
            insideZonePlayers.remove(uuid);
            return;
        }
        ServerPlayer serverPlayer = (ServerPlayer)player;
        GunoierRouteManager.GunoierRoute route = GunoierRouteManager.getActiveRoute(uuid);
        if (route == null) {
            return;
        }
        ServerLevel level = serverPlayer.serverLevel();
        Entity truck = GunoierVehicleManager.getSpawnedVehicle(serverPlayer);
        if (player.tickCount % 20 == 0) {
            boolean hasTruck = GunoierVehicleManager.hasSpawnedVehicle(uuid);
            if (hasTruck) {
                if (truck != null) {
                    double distSq = serverPlayer.distanceToSqr(truck);
                    double warnDistSq = 900.0;
                    double cancelDistSq = 2500.0;
                    if (distSq > cancelDistSq) {
                        GunoierVehicleManager.despawnVehicleEntity(uuid, level);
                        GunoierRouteManager.endRoute(uuid);
                        for (int i = 0; i < serverPlayer.getInventory().getContainerSize(); ++i) {
                            ItemStack stack = serverPlayer.getInventory().getItem(i);
                            if (stack.isEmpty() || !stack.is((Item)ModItems.GARBAGE_BAG_EMPTY.get()) && !stack.is((Item)ModItems.GARBAGE_BAG_FULL.get()) || !stack.hasTag() || !stack.getTag().getBoolean("IsJobItem")) continue;
                            serverPlayer.getInventory().setItem(i, ItemStack.EMPTY);
                        }
                        ModNetwork.sendToPlayer(new PacketShowNotification("Tura ta a fost anulata deoarece te-ai indepartat prea mult de camion!", true), serverPlayer);
                        GunoierRouteManager.syncGunoierData(serverPlayer);
                        distanceWarnedPlayers.remove(uuid);
                    } else if (distSq > warnDistSq) {
                        if (!distanceWarnedPlayers.contains(uuid)) {
                            distanceWarnedPlayers.add(uuid);
                            ModNetwork.sendToPlayer(new PacketShowNotification("Te-ai indepartat de camion! Intoarce-te, altfel tura va fi anulata si camionul sters (limita 50m)!", true), serverPlayer);
                        }
                    } else {
                        distanceWarnedPlayers.remove(uuid);
                    }
                } else {
                    GunoierVehicleManager.despawnVehicleEntity(uuid, level);
                    GunoierRouteManager.endRoute(uuid);
                    for (int i = 0; i < serverPlayer.getInventory().getContainerSize(); ++i) {
                        ItemStack stack = serverPlayer.getInventory().getItem(i);
                        if (stack.isEmpty() || !stack.is((Item)ModItems.GARBAGE_BAG_EMPTY.get()) && !stack.is((Item)ModItems.GARBAGE_BAG_FULL.get()) || !stack.hasTag() || !stack.getTag().getBoolean("IsJobItem")) continue;
                        serverPlayer.getInventory().setItem(i, ItemStack.EMPTY);
                    }
                    ModNetwork.sendToPlayer(new PacketShowNotification("Tura ta a fost anulata deoarece te-ai indepartat prea mult de camion!", true), serverPlayer);
                    GunoierRouteManager.syncGunoierData(serverPlayer);
                    distanceWarnedPlayers.remove(uuid);
                }
            } else {
                distanceWarnedPlayers.remove(uuid);
            }
        }
        if ((distToDestSq = (dx = route.destX - player.getX()) * dx + (dy = route.destY - player.getY()) * dy + (dz = route.destZ - player.getZ()) * dz) <= route.radius * route.radius) {
            if (!insideZonePlayers.contains(uuid)) {
                insideZonePlayers.add(uuid);
                if (route.currentDestinationName.equals("Rampa de gunoi")) {
                    ModNetwork.sendToPlayer(new PacketShowNotification("Ai ajuns la Rampa de Gunoi! Deschide camionul si goleste-l.", false), serverPlayer);
                } else {
                    ModNetwork.sendToPlayer(new PacketShowNotification("Ai ajuns la ghena! Preia un sac gol din camion si click stanga pe ghena.", false), serverPlayer);
                }
            }
        } else {
            insideZonePlayers.remove(uuid);
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        Player player = event.getEntity();
        if (player instanceof ServerPlayer) {
            ServerPlayer player2 = (ServerPlayer)player;
            UUID uuid = player2.getUUID();
            distanceWarnedPlayers.remove(uuid);
            insideZonePlayers.remove(uuid);
            GunoierVehicleManager.despawnVehicleEntity(uuid, player2.serverLevel());
            GunoierRouteManager.endRoute(uuid);
        }
    }

    @SubscribeEvent
    public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        Entity entity = event.getEntity();
        if (entity.getPersistentData().getBoolean("IsGunoierTruck") && !GunoierVehicleManager.isVehicleTracked(entity.getUUID())) {
            event.setCanceled(true);
            entity.discard();
        }
    }

    @SubscribeEvent
    public static void onEntityMount(EntityMountEvent event) {
        Entity entity;
        if (event.getEntityBeingMounted() != null && (entity = event.getEntityMounting()) instanceof ServerPlayer) {
            String ownerUuid;
            ServerPlayer player = (ServerPlayer)entity;
            Entity vehicle = event.getEntityBeingMounted();
            if (vehicle.getPersistentData().getBoolean("IsGunoierTruck") && !(ownerUuid = vehicle.getPersistentData().getString("egk_owner_uuid")).isEmpty() && !ownerUuid.equals(player.getUUID().toString()) && !player.hasPermissions(2)) {
                event.setCanceled(true);
                ModNetwork.sendToPlayer(new PacketShowNotification("Nu poti conduce vehiculul de job al altui jucator!", true), player);
            }
        }
    }
}
