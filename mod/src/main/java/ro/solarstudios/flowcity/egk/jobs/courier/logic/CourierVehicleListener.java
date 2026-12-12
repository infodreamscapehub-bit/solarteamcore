package ro.solarstudios.flowcity.egk.jobs.courier.logic;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityMountEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.network.packet.PacketShowNotification;
import ro.solarstudios.flowcity.egk.jobs.core.registries.ModItems;
import ro.solarstudios.flowcity.egk.jobs.courier.logic.CourierChestListener;
import ro.solarstudios.flowcity.egk.jobs.courier.logic.CourierRouteManager;
import ro.solarstudios.flowcity.egk.jobs.courier.logic.CourierVehicleManager;
import ro.solarstudios.flowcity.egk.jobs.courier.network.packet.PacketOpenCourierVanGui;
import ro.solarstudios.flowcity.egk.jobs.courier.network.packet.PacketSyncCourierProgress;
import ro.solarstudios.flowcity.maps.network.packet.S2C_SetGPSRoutePacket;

@Mod.EventBusSubscriber(modid="flowcitycore")
public class CourierVehicleListener {
    private static final Map<UUID, CourierProgress> ACTIVE_PROGRESS = new ConcurrentHashMap<UUID, CourierProgress>();
    private static final Set<UUID> distanceWarnedPlayers = ConcurrentHashMap.newKeySet();

    @SubscribeEvent
    public static void onVehicleInteractSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
        Entity target = event.getTarget();
        if (target.level().isClientSide) {
            return;
        }
        if (target.getPersistentData().getBoolean("IsCourierVan")) {
            String ownerStr;
            Player player = event.getEntity();
            UUID playerUuid = player.getUUID();
            if (target.getPersistentData().contains("egk_owner_uuid") && !(ownerStr = target.getPersistentData().getString("egk_owner_uuid")).equals(playerUuid.toString()) && !player.hasPermissions(2)) {
                event.setCanceled(true);
                if (player instanceof ServerPlayer) {
                    ServerPlayer serverPlayer = (ServerPlayer)player;
                    ModNetwork.sendToPlayer(new PacketShowNotification("Aceasta duba nu iti apartine!", true), serverPlayer);
                }
                return;
            }
        }
    }

    @SubscribeEvent
    public static void onVehicleInteract(PlayerInteractEvent.EntityInteract event) {
        Entity target = event.getTarget();
        if (target.level().isClientSide) {
            return;
        }
        if (target.getPersistentData().getBoolean("IsCourierVan")) {
            String ownerStr;
            Player player = event.getEntity();
            UUID playerUuid = player.getUUID();
            if (target.getPersistentData().contains("egk_owner_uuid") && !(ownerStr = target.getPersistentData().getString("egk_owner_uuid")).equals(playerUuid.toString()) && !player.hasPermissions(2)) {
                event.setCanceled(true);
                if (player instanceof ServerPlayer) {
                    ServerPlayer serverPlayer = (ServerPlayer)player;
                    ModNetwork.sendToPlayer(new PacketShowNotification("Aceasta duba nu iti apartine!", true), serverPlayer);
                }
                return;
            }
        }
    }

    @SubscribeEvent
    public static void onVehicleAttack(AttackEntityEvent event) {
        Entity target = event.getTarget();
        if (target.level().isClientSide) {
            return;
        }
        if (target.getPersistentData().getBoolean("IsCourierVan")) {
            String ownerStr;
            Player player = event.getEntity();
            UUID playerUuid = player.getUUID();
            if (target.getPersistentData().contains("egk_owner_uuid") && !(ownerStr = target.getPersistentData().getString("egk_owner_uuid")).equals(playerUuid.toString()) && !player.hasPermissions(2)) {
                event.setCanceled(true);
                if (player instanceof ServerPlayer) {
                    ServerPlayer serverPlayer = (ServerPlayer)player;
                    ModNetwork.sendToPlayer(new PacketShowNotification("Aceasta duba nu iti apartine!", true), serverPlayer);
                }
                return;
            }
            if (CourierRouteManager.isOnDuty(playerUuid)) {
                event.setCanceled(true);
                CourierRouteManager.CourierRoute route = CourierRouteManager.getActiveRoute(playerUuid);
                if (route == null) {
                    return;
                }
                if (player instanceof ServerPlayer) {
                    double dDistSq;
                    ServerPlayer serverPlayer = (ServerPlayer)player;
                    boolean isAtLoadStation = CourierRouteManager.isAtStation("LOAD", target.level().dimension().location().toString(), target.getX(), target.getY(), target.getZ(), 64.0);
                    int packagesRemainingAtDest = 0;
                    if (!route.currentDestinationName.isEmpty() && (dDistSq = player.distanceToSqr(route.destX, route.destY, route.destZ)) <= 1600.0) {
                        packagesRemainingAtDest = route.packagesRemainingAtCurrentDest;
                    }
                    ModNetwork.sendToPlayer(new PacketOpenCourierVanGui(route.loadedPackages, route.maxPackages, isAtLoadStation, packagesRemainingAtDest), serverPlayer);
                }
            }
        }
    }

    public static void requestLoadPackage(ServerPlayer player) {
        UUID uuid = player.getUUID();
        if (!CourierRouteManager.isOnDuty(uuid)) {
            return;
        }
        CourierRouteManager.CourierRoute route = CourierRouteManager.getActiveRoute(uuid);
        if (route == null) {
            return;
        }
        Entity van = CourierVehicleManager.getSpawnedVan(player);
        if (van == null) {
            ModNetwork.sendToPlayer(new PacketShowNotification("Nu ai nicio duba pe harta!", true), player);
            return;
        }
        if (player.distanceToSqr(van) > 25.0) {
            ModNetwork.sendToPlayer(new PacketShowNotification("Trebuie sa fii langa duba pentru a incarca!", true), player);
            return;
        }
        boolean isAtLoadStation = CourierRouteManager.isAtStation("LOAD", van.level().dimension().location().toString(), van.getX(), van.getY(), van.getZ(), 64.0);
        if (!isAtLoadStation) {
            ModNetwork.sendToPlayer(new PacketShowNotification("Duba trebuie sa fie in zona de incarcare!", true), player);
            return;
        }
        if (route.isFullyLoaded()) {
            ModNetwork.sendToPlayer(new PacketShowNotification("Duba este deja plina!", true), player);
            return;
        }
        ItemStack targetPackage = null;
        String foundPackageId = null;
        for (int i = 0; i < player.getInventory().getContainerSize(); ++i) {
            CompoundTag tag;
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.isEmpty() || stack.getItem() != ModItems.COURIER_PACKAGE.get() || !stack.hasTag() || (tag = stack.getTag()) == null || !tag.contains("courier_package_id") || !tag.contains("courier_owner_uuid")) continue;
            String pOwner = tag.getString("courier_owner_uuid");
            String pId = tag.getString("courier_package_id");
            if (!pOwner.equals(uuid.toString()) || !route.validChestPackageIds.contains(pId)) continue;
            targetPackage = stack;
            foundPackageId = pId;
            break;
        }
        if (targetPackage == null) {
            ModNetwork.sendToPlayer(new PacketShowNotification("Nu ai niciun colet valid in inventar! Poti incarca doar coletele luate de la depozit.", true), player);
            return;
        }
        if (ACTIVE_PROGRESS.containsKey(uuid)) {
            return;
        }
        ACTIVE_PROGRESS.put(uuid, new CourierProgress(uuid, van.getUUID(), "LOAD", 60));
    }

    public static void requestUnloadPackage(ServerPlayer player) {
        UUID uuid = player.getUUID();
        if (!CourierRouteManager.isOnDuty(uuid)) {
            return;
        }
        CourierRouteManager.CourierRoute route = CourierRouteManager.getActiveRoute(uuid);
        if (route == null) {
            return;
        }
        Entity van = CourierVehicleManager.getSpawnedVan(player);
        if (van == null) {
            ModNetwork.sendToPlayer(new PacketShowNotification("Nu ai nicio duba pe harta!", true), player);
            return;
        }
        if (player.distanceToSqr(van) > 25.0) {
            ModNetwork.sendToPlayer(new PacketShowNotification("Trebuie sa fii langa duba pentru a descarca!", true), player);
            return;
        }
        if (route.currentDestinationName.isEmpty()) {
            ModNetwork.sendToPlayer(new PacketShowNotification("Nu ai o destinatie activa!", true), player);
            return;
        }
        double dDistSq = player.distanceToSqr(route.destX, route.destY, route.destZ);
        if (dDistSq > 1600.0) {
            ModNetwork.sendToPlayer(new PacketShowNotification("Trebuie sa fii in apropierea destinatiei pentru a descarca!", true), player);
            return;
        }
        if (route.loadedPackages <= 0) {
            ModNetwork.sendToPlayer(new PacketShowNotification("Duba nu are colete incarcate!", true), player);
            return;
        }
        int remainingToUnload = route.packagesRemainingAtCurrentDest - route.validDeliveryPackageIds.size();
        if (remainingToUnload <= 0) {
            ModNetwork.sendToPlayer(new PacketShowNotification("Ai descarcat deja suficiente colete pentru aceasta locatie! Livreaza-le mai intai pe cele scoase.", true), player);
            return;
        }
        if (CourierChestListener.countPackagesInInventory((Player)player) > 0) {
            ModNetwork.sendToPlayer(new PacketShowNotification("Ai deja un colet in inventar! Livreaza-l inainte sa scoti altul.", true), player);
            return;
        }
        if (ACTIVE_PROGRESS.containsKey(uuid)) {
            return;
        }
        ACTIVE_PROGRESS.put(uuid, new CourierProgress(uuid, van.getUUID(), "UNLOAD", 60));
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide) {
            return;
        }
        Player player = event.player;
        UUID uuid = player.getUUID();
        ServerPlayer serverPlayer = (ServerPlayer)player;
        if (player.tickCount % 20 == 0 && !CourierRouteManager.isOnDuty(uuid)) {
            CourierVehicleListener.removeCourierPackages(serverPlayer);
        }
        if (player.tickCount % 20 == 0 && CourierRouteManager.isOnDuty(uuid)) {
            Entity van = CourierVehicleManager.getSpawnedVan(serverPlayer);
            if (van != null) {
                double distSq = player.distanceToSqr(van);
                double warnDistSq = 900.0;
                double cancelDistSq = 2500.0;
                if (distSq > cancelDistSq) {
                    CourierVehicleManager.despawnVanEntity(uuid, serverPlayer.serverLevel());
                    CourierRouteManager.endRoute(uuid);
                    CourierVehicleListener.removeCourierPackages(serverPlayer);
                    ModNetwork.sendToPlayer(new PacketShowNotification("Tura de curierat a fost anulata deoarece te-ai indepartat prea mult de duba!", true), serverPlayer);
                    CourierRouteManager.syncCourierData(serverPlayer);
                    distanceWarnedPlayers.remove(uuid);
                } else if (distSq > warnDistSq) {
                    if (!distanceWarnedPlayers.contains(uuid)) {
                        distanceWarnedPlayers.add(uuid);
                        ModNetwork.sendToPlayer(new PacketShowNotification("Te-ai indepartat de duba! Intoarce-te, altfel tura va fi anulata si duba stearsa (limita 50m)!", true), serverPlayer);
                    }
                } else {
                    distanceWarnedPlayers.remove(uuid);
                }
            } else {
                distanceWarnedPlayers.remove(uuid);
            }
        }
        if (ACTIVE_PROGRESS.containsKey(uuid)) {
            CourierProgress progress = ACTIVE_PROGRESS.get(uuid);
            Entity vehicle = serverPlayer.serverLevel().getEntity(progress.vehicleUuid);
            if (vehicle == null || player.distanceToSqr(vehicle) > 25.0) {
                ACTIVE_PROGRESS.remove(uuid);
                ModNetwork.sendToPlayer(new PacketSyncCourierProgress(-1, -1, ""), serverPlayer);
                ModNetwork.sendToPlayer(new PacketShowNotification("Actiune anulata! Te-ai indepartat de duba.", true), serverPlayer);
                return;
            }
            CourierRouteManager.CourierRoute route = CourierRouteManager.getActiveRoute(uuid);
            if (route == null) {
                ACTIVE_PROGRESS.remove(uuid);
                ModNetwork.sendToPlayer(new PacketSyncCourierProgress(-1, -1, ""), serverPlayer);
                return;
            }
            if (progress.actionType.equals("LOAD")) {
                boolean hasValidPkg = false;
                for (int i = 0; i < player.getInventory().getContainerSize(); ++i) {
                    CompoundTag tag;
                    ItemStack stack = player.getInventory().getItem(i);
                    if (stack.isEmpty() || stack.getItem() != ModItems.COURIER_PACKAGE.get() || !stack.hasTag() || (tag = stack.getTag()) == null || !tag.contains("courier_package_id") || !tag.contains("courier_owner_uuid")) continue;
                    String pOwner = tag.getString("courier_owner_uuid");
                    String pId = tag.getString("courier_package_id");
                    if (!pOwner.equals(uuid.toString()) || !route.validChestPackageIds.contains(pId)) continue;
                    hasValidPkg = true;
                    break;
                }
                boolean atLoad = CourierRouteManager.isAtStation("LOAD", vehicle.level().dimension().location().toString(), vehicle.getX(), vehicle.getY(), vehicle.getZ(), 64.0);
                if (!hasValidPkg || route.isFullyLoaded() || !atLoad) {
                    ACTIVE_PROGRESS.remove(uuid);
                    ModNetwork.sendToPlayer(new PacketSyncCourierProgress(-1, -1, ""), serverPlayer);
                    ModNetwork.sendToPlayer(new PacketShowNotification("Incarcare anulata! Conditiile nu mai sunt indeplinite.", true), serverPlayer);
                    return;
                }
            } else if (progress.actionType.equals("UNLOAD")) {
                int currentInvPackages = CourierChestListener.countPackagesInInventory(player);
                double distSq = player.distanceToSqr(route.destX, route.destY, route.destZ);
                int remainingToUnload = route.packagesRemainingAtCurrentDest - route.validDeliveryPackageIds.size();
                if (route.loadedPackages <= 0 || currentInvPackages > 0 || distSq > 1600.0 || remainingToUnload <= 0) {
                    ACTIVE_PROGRESS.remove(uuid);
                    ModNetwork.sendToPlayer(new PacketSyncCourierProgress(-1, -1, ""), serverPlayer);
                    ModNetwork.sendToPlayer(new PacketShowNotification("Descarcare anulata! Conditiile nu mai sunt indeplinite.", true), serverPlayer);
                    return;
                }
            }
            --progress.ticksRemaining;
            ModNetwork.sendToPlayer(new PacketSyncCourierProgress(progress.ticksRemaining, progress.totalTicks, progress.actionType), serverPlayer);
            if (progress.ticksRemaining <= 0) {
                ACTIVE_PROGRESS.remove(uuid);
                ModNetwork.sendToPlayer(new PacketSyncCourierProgress(-1, -1, ""), serverPlayer);
                if (progress.actionType.equals("LOAD")) {
                    ItemStack targetPackage = null;
                    String foundPackageId = null;
                    for (int i = 0; i < player.getInventory().getContainerSize(); ++i) {
                        CompoundTag tag;
                        ItemStack stack = player.getInventory().getItem(i);
                        if (stack.isEmpty() || stack.getItem() != ModItems.COURIER_PACKAGE.get() || !stack.hasTag() || (tag = stack.getTag()) == null || !tag.contains("courier_package_id") || !tag.contains("courier_owner_uuid")) continue;
                        String pOwner = tag.getString("courier_owner_uuid");
                        String pId = tag.getString("courier_package_id");
                        if (!pOwner.equals(uuid.toString()) || !route.validChestPackageIds.contains(pId)) continue;
                        targetPackage = stack;
                        foundPackageId = pId;
                        break;
                    }
                    if (targetPackage != null && foundPackageId != null) {
                        targetPackage.shrink(1);
                        ++route.loadedPackages;
                        route.validChestPackageIds.remove(foundPackageId);
                        route.validVanPackageIds.add(foundPackageId);
                        ModNetwork.sendToPlayer(new PacketShowNotification("Colet incarcat cu succes! (" + route.loadedPackages + "/" + route.maxPackages + ")", false), serverPlayer);
                        if (route.isFullyLoaded()) {
                            CourierRouteManager.selectNextDestination(route);
                            ModNetwork.sendToPlayer(new PacketShowNotification("Toate coletele au fost incarcate! GPS setat catre " + route.currentDestinationName, false), serverPlayer);
                            ro.solarstudios.flowcity.maps.network.ModNetwork.sendToPlayer(new S2C_SetGPSRoutePacket("Livrare", route.destX, route.destY, route.destZ, true), serverPlayer);
                        }
                        CourierRouteManager.syncCourierData(serverPlayer);
                    }
                } else if (progress.actionType.equals("UNLOAD") && route.loadedPackages > 0) {
                    String packageId = null;
                    if (!route.validVanPackageIds.isEmpty()) {
                        packageId = route.validVanPackageIds.iterator().next();
                        route.validVanPackageIds.remove(packageId);
                    } else {
                        packageId = UUID.randomUUID().toString();
                    }
                    --route.loadedPackages;
                    route.validDeliveryPackageIds.add(packageId);
                    ItemStack packageStack = new ItemStack((ItemLike)ModItems.COURIER_PACKAGE.get());
                    packageStack.getOrCreateTag().putString("courier_owner_uuid", uuid.toString());
                    packageStack.getOrCreateTag().putString("courier_package_id", packageId);
                    packageStack.getOrCreateTag().putString("courier_destination", route.currentDestinationName);
                    packageStack.getOrCreateTag().putBoolean("IsJobItem", true);
                    if (player.getInventory().add(packageStack)) {
                        ModNetwork.sendToPlayer(new PacketShowNotification("Ai scos un colet din duba! Livreaza-l la locatia marcata.", false), serverPlayer);
                        CourierRouteManager.syncCourierData(serverPlayer);
                    } else {
                        player.drop(packageStack, false);
                        ModNetwork.sendToPlayer(new PacketShowNotification("Inventar plin! Coletul a fost aruncat pe jos.", false), serverPlayer);
                        CourierRouteManager.syncCourierData(serverPlayer);
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public static void onEntityMount(EntityMountEvent event) {
        if (event.getEntityBeingMounted() != null && event.getEntityMounting() instanceof Player) {
            Entity vehicle = event.getEntityBeingMounted();
            Player player = (Player)event.getEntityMounting();
            if (vehicle.getPersistentData().getBoolean("IsCourierVan")) {
                String ownerUuidStr;
                UUID playerUuid = player.getUUID();
                if (vehicle.getPersistentData().contains("egk_owner_uuid") && !(ownerUuidStr = vehicle.getPersistentData().getString("egk_owner_uuid")).equals(playerUuid.toString()) && !player.hasPermissions(2)) {
                    event.setCanceled(true);
                    if (!player.level().isClientSide && player instanceof ServerPlayer) {
                        ServerPlayer serverPlayer = (ServerPlayer)player;
                        ModNetwork.sendToPlayer(new PacketShowNotification("Nu poti conduce duba de courier a altui jucator!", true), serverPlayer);
                    }
                    return;
                }
                if (!player.level().isClientSide && player instanceof ServerPlayer) {
                    ServerLevel level;
                    JobDatabase.CourierStationData warehouseStation;
                    ServerPlayer serverPlayer = (ServerPlayer)player;
                    CourierRouteManager.CourierRoute route = CourierRouteManager.getActiveRoute(playerUuid);
                    if (route != null && "Duba".equals(route.currentDestinationName) && (warehouseStation = CourierRouteManager.getClosestStation("WAREHOUSE", (level = serverPlayer.serverLevel()).dimension().location().toString(), vehicle.getX(), vehicle.getY(), vehicle.getZ())) != null) {
                        route.currentDestinationName = "Hala Depozit (Incarcare)";
                        route.destX = warehouseStation.x;
                        route.destY = warehouseStation.y;
                        route.destZ = warehouseStation.z;
                        route.radius = 8.0;
                        route.packagesRemainingAtCurrentDest = 0;
                        ro.solarstudios.flowcity.maps.network.ModNetwork.sendToPlayer(new S2C_SetGPSRoutePacket("Depozit (Incarcare)", warehouseStation.x, warehouseStation.y, warehouseStation.z, true), serverPlayer);
                        CourierRouteManager.syncCourierData(serverPlayer);
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        Player player = event.getEntity();
        if (!player.level().isClientSide && player instanceof ServerPlayer) {
            ServerPlayer serverPlayer = (ServerPlayer)player;
            UUID uuid = player.getUUID();
            CourierVehicleManager.despawnVanEntity(uuid, serverPlayer.serverLevel());
            CourierRouteManager.endRoute(uuid);
            ACTIVE_PROGRESS.remove(uuid);
            distanceWarnedPlayers.remove(uuid);
            CourierVehicleListener.removeCourierPackages(serverPlayer);
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        Player player = event.getEntity();
        if (!player.level().isClientSide && player instanceof ServerPlayer) {
            ServerPlayer serverPlayer = (ServerPlayer)player;
            UUID uuid = player.getUUID();
            if (!CourierRouteManager.isOnDuty(uuid)) {
                CourierVehicleListener.removeCourierPackages(serverPlayer);
            }
        }
    }

    public static void removeCourierPackages(ServerPlayer player) {
        if (player == null) {
            return;
        }
        boolean changed = false;
        for (int i = 0; i < player.getInventory().getContainerSize(); ++i) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.isEmpty() || stack.getItem() != ModItems.COURIER_PACKAGE.get() || !stack.hasTag() || !stack.getTag().getBoolean("IsJobItem")) continue;
            player.getInventory().setItem(i, ItemStack.EMPTY);
            changed = true;
        }
        if (changed) {
            player.containerMenu.broadcastChanges();
        }
    }

    @SubscribeEvent
    public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        UUID entityUuid;
        boolean isActive;
        Entity entity = event.getEntity();
        if (entity.level().isClientSide) {
            return;
        }
        if (entity.getPersistentData().getBoolean("IsCourierVan") && !(isActive = CourierVehicleManager.isVanTracked(entityUuid = entity.getUUID()))) {
            event.setCanceled(true);
            entity.discard();
        }
    }

    public static class CourierProgress {
        public final UUID playerUuid;
        public final UUID vehicleUuid;
        public final String actionType;
        public int ticksRemaining;
        public final int totalTicks;

        public CourierProgress(UUID playerUuid, UUID vehicleUuid, String actionType, int totalTicks) {
            this.playerUuid = playerUuid;
            this.vehicleUuid = vehicleUuid;
            this.actionType = actionType;
            this.ticksRemaining = totalTicks;
            this.totalTicks = totalTicks;
        }
    }
}
