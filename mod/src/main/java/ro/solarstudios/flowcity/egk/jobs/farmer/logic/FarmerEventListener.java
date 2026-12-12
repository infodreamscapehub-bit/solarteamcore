package ro.solarstudios.flowcity.egk.jobs.farmer.logic;

import ro.solarstudios.flowcity.fvehicle.entity.vehentity.VehicleEntity;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.EntityMountEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import ro.solarstudios.flowcity.maps.util.PermissionHelper;
import ro.solarstudios.flowcity.egk.jobs.EJobs;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.network.packet.PacketShowNotification;
import ro.solarstudios.flowcity.egk.jobs.core.util.JobBoostHelper;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.FarmerEconomySync;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.FarmerLandManager;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.FarmerSafetyManager;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.FarmerStatSyncManager;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.FarmerTeam;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.FarmerTeamManager;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.FarmerVehicleManager;
import ro.solarstudios.flowcity.egk.jobs.farmer.network.packet.PacketOpenNPCDialog;

@Mod.EventBusSubscriber(modid="flowcitycore")
public class FarmerEventListener {
    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        Entity entity = event.getTarget();
        if (entity instanceof VehicleEntity && entity.getPersistentData().getBoolean("IsFarmerMachinery") && entity.getPersistentData().contains("egk_owner_uuid")) {
            boolean isTeammate;
            String ownerUuidStr = entity.getPersistentData().getString("egk_owner_uuid");
            Player player = event.getEntity();
            UUID ownerUuid = UUID.fromString(ownerUuidStr);
            FarmerTeam team = FarmerTeamManager.getPlayerTeam(player.getUUID());
            isTeammate = team != null && team.getMembers().contains(ownerUuid);
            if (!(ownerUuidStr.equals(player.getUUID().toString()) || player.hasPermissions(2) || isTeammate)) {
                event.setCanceled(true);
                if (!player.level().isClientSide && player instanceof ServerPlayer) {
                    ServerPlayer serverPlayer = (ServerPlayer)player;
                    ModNetwork.sendToPlayer(new PacketShowNotification("Acest utilaj apartine altui jucator!", true), serverPlayer);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onEntityMount(EntityMountEvent event) {
        if (event.getEntityBeingMounted() instanceof VehicleEntity && event.getEntityMounting() instanceof Player) {
            Entity vehicle = event.getEntityBeingMounted();
            Player player = (Player)event.getEntityMounting();
            if (vehicle.getPersistentData().getBoolean("IsFarmerMachinery") && vehicle.getPersistentData().contains("egk_owner_uuid")) {
                boolean isTeammate;
                String ownerUuidStr = vehicle.getPersistentData().getString("egk_owner_uuid");
                UUID ownerUuid = UUID.fromString(ownerUuidStr);
                FarmerTeam team = FarmerTeamManager.getPlayerTeam(player.getUUID());
                isTeammate = team != null && team.getMembers().contains(ownerUuid);
                if (!(ownerUuidStr.equals(player.getUUID().toString()) || player.hasPermissions(2) || isTeammate)) {
                    event.setCanceled(true);
                    if (!player.level().isClientSide && player instanceof ServerPlayer) {
                        ServerPlayer serverPlayer = (ServerPlayer)player;
                        ModNetwork.sendToPlayer(new PacketShowNotification("Nu poti conduce utilajul altui jucator!", true), serverPlayer);
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide) {
            return;
        }
        Player player = event.getEntity();
        if (player instanceof ServerPlayer) {
            ServerPlayer player2 = (ServerPlayer)player;
            if (!PermissionHelper.hasRawPermission(player2, "ejobs.job.farmer")) {
                return;
            }
            BlockPos pos = event.getPos();
            String world = player2.level().dimension().location().toString();
            FarmerLandManager.Station npc = FarmerLandManager.getNearestStation("NPC", world, pos, 3.5);
            if (npc != null) {
                event.setCanceled(true);
                UUID playerUuid = player2.getUUID();
                MinecraftServer server = player2.server;
                ((CompletableFuture)((CompletableFuture)FarmerStatSyncManager.syncPlayerToDatabase(playerUuid).thenCompose(v -> JobDatabase.getProgress(playerUuid))).thenAccept(progress -> server.execute(() -> {
                    ServerPlayer targetPlayer = server.getPlayerList().getPlayer(playerUuid);
                    if (targetPlayer == null || targetPlayer.isRemoved()) {
                        return;
                    }
                    int boost = JobBoostHelper.getBoostPercent(targetPlayer, "farmer");
                    ModNetwork.sendToPlayer(new PacketOpenNPCDialog(progress.level, progress.xp, progress.unpaidPlanted, progress.unpaidFertilized, progress.unpaidHarvested, progress.unpaidMoney, progress.unpaidXp, boost), targetPlayer);
                }))).exceptionally(throwable -> {
                    EJobs.LOGGER.error("Failed to fetch progress for NPC dialog click of " + String.valueOf(playerUuid), throwable);
                    return null;
                });
                return;
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        Player player = event.getEntity();
        if (player instanceof ServerPlayer) {
            ServerPlayer player2 = (ServerPlayer)player;
            FarmerSafetyManager.handlePlayerLogout(player2.getUUID());
            FarmerTeamManager.leaveTeam(player2.getUUID(), player2.server);
            FarmerVehicleManager.clearPlayerNotificationTimes(player2.getUUID());
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        Player player = event.getEntity();
        if (player instanceof ServerPlayer) {
            ServerPlayer player2 = (ServerPlayer)player;
            ((CompletableFuture)JobDatabase.getProgress(player2.getUUID()).thenAccept(progress -> {})).exceptionally(ex -> {
                EJobs.LOGGER.error("Failed to load/cache progress on login for player " + String.valueOf(player2.getUUID()), ex);
                return null;
            });
            FarmerEconomySync.syncEconomy(player2);
        }
    }
}
