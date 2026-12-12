package ro.solarstudios.flowcity.egk.jobs.core.network.packet;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.maps.util.PermissionHelper;
import ro.solarstudios.flowcity.egk.core.util.PlaytimeBridge;
import ro.solarstudios.flowcity.egk.jobs.EJobs;
import ro.solarstudios.flowcity.egk.jobs.coca.MafiaDeliveryManager;
import ro.solarstudios.flowcity.egk.jobs.coca.PlayerJobDataTracker;
import ro.solarstudios.flowcity.egk.jobs.constructor.logic.ConstructorProgressManager;
import ro.solarstudios.flowcity.egk.jobs.core.command.JobsCommand;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.logic.JobConfigManager;
import ro.solarstudios.flowcity.egk.jobs.core.model.Job;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.network.packet.PacketShowNotification;
import ro.solarstudios.flowcity.egk.jobs.courier.logic.CourierRouteManager;
import ro.solarstudios.flowcity.egk.jobs.courier.logic.CourierVehicleManager;
import ro.solarstudios.flowcity.egk.jobs.electrician.logic.ElectricianDeliveryListener;
import ro.solarstudios.flowcity.egk.jobs.electrician.logic.ElectricianRouteManager;
import ro.solarstudios.flowcity.egk.jobs.electrician.logic.ElectricianVehicleManager;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.FarmerStatSyncManager;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.FarmerTeamManager;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.FarmerVehicleManager;
import ro.solarstudios.flowcity.egk.jobs.gunoier.logic.GunoierRouteManager;
import ro.solarstudios.flowcity.egk.jobs.gunoier.logic.GunoierVehicleManager;
import ro.solarstudios.flowcity.egk.jobs.hoteon.EonJobHelper;
import ro.solarstudios.flowcity.egk.jobs.miner.logic.MinerRouteManager;
import ro.solarstudios.flowcity.egk.jobs.padurar.logic.PadurarRouteManager;
import ro.solarstudios.flowcity.egk.jobs.pizzachef.logic.PizzaChefRouteManager;
import ro.solarstudios.flowcity.egk.jobs.pizzachef.logic.PizzaChefVehicleManager;
import ro.solarstudios.flowcity.egk.jobs.sudor.logic.SudorDeliveryListener;
import ro.solarstudios.flowcity.egk.jobs.sudor.logic.SudorRouteManager;
import ro.solarstudios.flowcity.egk.jobs.sudor.logic.SudorVehicleManager;
import ro.solarstudios.flowcity.egk.jobs.tirist.logic.TiristRouteManager;
import ro.solarstudios.flowcity.egk.jobs.tirist.logic.TiristVehicleManager;
import ro.solarstudios.flowcity.maps.network.packet.S2C_SetGPSRoutePacket;

public class PacketRequestJobAction {
    private final String jobId;
    private final int actionType;

    public PacketRequestJobAction(String jobId, int actionType) {
        this.jobId = jobId;
        this.actionType = actionType;
    }

    public PacketRequestJobAction(FriendlyByteBuf buf) {
        this.jobId = buf.readUtf(32);
        this.actionType = buf.readVarInt();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeUtf(this.jobId, 32);
        buf.writeVarInt(this.actionType);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        if (context.getDirection().getReceptionSide().isClient()) {
            context.setPacketHandled(true);
            return;
        }
        ServerPlayer player = context.getSender();
        if (player == null) {
            context.setPacketHandled(true);
            return;
        }
        context.enqueueWork(() -> {
            UUID uuid = player.getUUID();
            if (this.actionType == 1) {
                JobDatabase.getActiveJob(uuid).thenAccept(activeJob -> player.getServer().execute(() -> {
                    int requiredHours;
                    if (activeJob != null) {
                        ModNetwork.sendToPlayer(new PacketShowNotification("Ai deja o licenta activa! Trebuie sa demisionezi intai.", true), player);
                        return;
                    }
                    Job job = JobConfigManager.getJob(this.jobId);
                    if (job == null) {
                        ModNetwork.sendToPlayer(new PacketShowNotification("Jobul specificat nu exista!", true), player);
                        return;
                    }
                    if (!job.isActive) {
                        ModNetwork.sendToPlayer(new PacketShowNotification("Acest job este momentan inactiv!", true), player);
                        return;
                    }
                    int playtimeHours = PlaytimeBridge.getMinutes(uuid) / 60;
                    if (playtimeHours < (requiredHours = job.hoursRequired)) {
                        ModNetwork.sendToPlayer(new PacketShowNotification("Nu ai suficiente ore de joc pentru acest job! Necesita " + requiredHours + " h.", true), player);
                        return;
                    }
                    if (job.requiredLicense != null && !job.requiredLicense.isEmpty() && !PermissionHelper.checkPermission(player, job.requiredLicense)) {
                        ModNetwork.sendToPlayer(new PacketShowNotification("Nu detii permisiunea necesara pentru a lua aceasta licenta!", true), player);
                        return;
                    }
                    JobDatabase.setActiveJob(uuid, this.jobId).thenRun(() -> player.getServer().execute(() -> {
                        if (job.onLicenseAddCommands != null && !job.onLicenseAddCommands.isEmpty()) {
                            CommandSourceStack source = player.getServer().createCommandSourceStack().withPermission(4).withSuppressedOutput();
                            for (String cmd : job.onLicenseAddCommands) {
                                String finalCmd = cmd.replace("%player%", player.getScoreboardName());
                                if (finalCmd.startsWith("/")) {
                                    finalCmd = finalCmd.substring(1);
                                }
                                player.getServer().getCommands().performPrefixedCommand(source, finalCmd);
                            }
                        }
                        ModNetwork.sendToPlayer(new PacketShowNotification("Licenta de lucru obtinuta cu succes! " + job.icon, false), player);
                        JobsCommand.openJobsScreenForPlayer(player);
                    }));
                }));
            } else {
                MinecraftServer server = player.getServer();
                ((CompletableFuture)JobDatabase.getActiveJob(uuid).thenAccept(activeJob -> server.execute(() -> {
                    ServerPlayer targetPlayer = server.getPlayerList().getPlayer(uuid);
                    if (targetPlayer == null || targetPlayer.isRemoved()) {
                        return;
                    }
                    if (activeJob == null || activeJob.isEmpty()) {
                        ModNetwork.sendToPlayer(new PacketShowNotification("Nu ai o licenta activa la care sa renunti!", true), targetPlayer);
                        return;
                    }
                    ((CompletableFuture)JobDatabase.setActiveJob(uuid, null).thenRun(() -> server.execute(() -> {
                        ServerPlayer targetPlayer2 = server.getPlayerList().getPlayer(uuid);
                        if (targetPlayer2 == null || targetPlayer2.isRemoved()) {
                            return;
                        }
                        Job oldJobObj = JobConfigManager.getJob(activeJob);
                        if (oldJobObj != null && oldJobObj.onLicenseRemoveCommands != null && !oldJobObj.onLicenseRemoveCommands.isEmpty()) {
                            CommandSourceStack source = server.createCommandSourceStack().withPermission(4).withSuppressedOutput();
                            for (String cmd : oldJobObj.onLicenseRemoveCommands) {
                                String finalCmd = cmd.replace("%player%", targetPlayer2.getScoreboardName());
                                if (finalCmd.startsWith("/")) {
                                    finalCmd = finalCmd.substring(1);
                                }
                                server.getCommands().performPrefixedCommand(source, finalCmd);
                            }
                        }
                        if ("courier".equalsIgnoreCase((String)activeJob)) {
                            CourierRouteManager.endRoute(uuid);
                            CourierVehicleManager.despawnVanEntity(uuid, targetPlayer2.serverLevel());
                            CourierRouteManager.syncCourierData(targetPlayer2);
                        } else if ("electrician".equalsIgnoreCase((String)activeJob)) {
                            ElectricianRouteManager.endRoute(uuid);
                            ElectricianVehicleManager.despawnVehicleEntity(uuid, targetPlayer2.serverLevel());
                            ElectricianDeliveryListener.clearJobItems((Player)targetPlayer2);
                            ElectricianRouteManager.syncElectricianData(targetPlayer2);
                        } else if ("gunoier".equalsIgnoreCase((String)activeJob)) {
                            GunoierRouteManager.endRoute(uuid);
                            GunoierVehicleManager.despawnVehicleEntity(uuid, targetPlayer2.serverLevel());
                            GunoierRouteManager.syncGunoierData(targetPlayer2);
                        } else if ("pizzachef".equalsIgnoreCase((String)activeJob)) {
                            PizzaChefRouteManager.endRoute(uuid);
                            PizzaChefVehicleManager.despawnMopedEntity(uuid, targetPlayer2.serverLevel());
                            PizzaChefRouteManager.syncPizzaChefData(targetPlayer2);
                        } else if ("sudor".equalsIgnoreCase((String)activeJob)) {
                            SudorRouteManager.endRoute(uuid);
                            SudorVehicleManager.despawnVehicleEntity(uuid, targetPlayer2.serverLevel());
                            SudorDeliveryListener.clearJobItems((Player)targetPlayer2);
                            SudorRouteManager.syncSudorData(targetPlayer2);
                        } else if ("tirist".equalsIgnoreCase((String)activeJob)) {
                            TiristRouteManager.endRoute(uuid);
                            TiristVehicleManager.despawnTruckEntity(uuid, targetPlayer2.serverLevel());
                            TiristRouteManager.syncTiristData(targetPlayer2);
                        } else if ("padurar".equalsIgnoreCase((String)activeJob)) {
                            PadurarRouteManager.endDuty(uuid);
                            PadurarRouteManager.syncPadurarData(targetPlayer2);
                        } else if ("miner".equalsIgnoreCase((String)activeJob)) {
                            MinerRouteManager.endDuty(uuid);
                            MinerRouteManager.syncMinerData(targetPlayer2);
                        } else if ("fermier".equalsIgnoreCase((String)activeJob)) {
                            FarmerStatSyncManager.syncPlayerToDatabase(uuid);
                            FarmerTeamManager.leaveTeam(uuid, server);
                            FarmerVehicleManager.despawnAll(uuid, targetPlayer2.serverLevel());
                            FarmerVehicleManager.syncVehicleStatesToPlayer(targetPlayer2);
                        } else if ("facut_cocaina".equalsIgnoreCase((String)activeJob)) {
                            MafiaDeliveryManager.abandonDeliveryRun(targetPlayer2);
                            PlayerJobDataTracker.sync(targetPlayer2);
                        } else if ("constructor".equalsIgnoreCase((String)activeJob)) {
                            ConstructorProgressManager.setOnDuty(uuid, false);
                            ConstructorProgressManager.syncData(targetPlayer2);
                        } else if (EonJobHelper.isHoteonJob(activeJob)) {
                            CompoundTag data = targetPlayer2.getPersistentData();
                            data.remove("EonMinigameStartTime");
                            data.remove("EonMinigameX");
                            data.remove("EonMinigameY");
                            data.remove("EonMinigameZ");
                        }
                        ro.solarstudios.flowcity.maps.network.ModNetwork.sendToPlayer(new S2C_SetGPSRoutePacket("", 0.0, 0.0, 0.0, false), targetPlayer2);
                        ModNetwork.sendToPlayer(new PacketShowNotification("Ai renuntat la licenta de lucru. Esti din nou somer.", false), targetPlayer2);
                        JobsCommand.openJobsScreenForPlayer(targetPlayer2);
                    }))).exceptionally(ex -> {
                        EJobs.LOGGER.error("Failed to resign active job: " + String.valueOf(uuid), ex);
                        return null;
                    });
                }))).exceptionally(ex -> {
                    EJobs.LOGGER.error("Failed to fetch active job for resign check: " + String.valueOf(uuid), ex);
                    return null;
                });
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
