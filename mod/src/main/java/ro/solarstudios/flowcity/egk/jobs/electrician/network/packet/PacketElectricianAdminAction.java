package ro.solarstudios.flowcity.egk.jobs.electrician.network.packet;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.EJobs;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.network.packet.PacketShowNotification;
import ro.solarstudios.flowcity.egk.jobs.electrician.logic.ElectricianAdminMenuService;
import ro.solarstudios.flowcity.egk.jobs.electrician.logic.ElectricianRouteManager;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.EconomyConfig;

public final class PacketElectricianAdminAction {
    public static final int ACTION_TELEPORT_STATION = 1;
    public static final int ACTION_DELETE_STATION = 2;
    public static final int ACTION_TELEPORT_DESTINATION = 3;
    public static final int ACTION_DELETE_DESTINATION = 4;
    public static final int ACTION_SET_VEHICLE_FROM_CURRENT = 5;
    public static final int ACTION_RESET_VEHICLE = 6;
    private static final int MAX_NAME_LENGTH = 64;
    private static final Set<UUID> PENDING_DELETES = ConcurrentHashMap.newKeySet();
    private final int action;
    private final String name;

    public PacketElectricianAdminAction(int action, String name) {
        this.action = action;
        this.name = name == null ? "" : name;
    }

    public PacketElectricianAdminAction(FriendlyByteBuf buf) {
        this.action = buf.readVarInt();
        this.name = buf.readUtf(64);
        if (buf.isReadable()) {
            throw new IllegalArgumentException("Unexpected trailing electrician admin action data");
        }
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeVarInt(this.action);
        buf.writeUtf(this.name, 64);
    }

    public void handle(Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        if (context.getDirection() != NetworkDirection.PLAY_TO_SERVER) {
            context.setPacketHandled(true);
            return;
        }
        ServerPlayer sender = context.getSender();
        if (sender == null) {
            context.setPacketHandled(true);
            return;
        }
        context.enqueueWork(() -> this.handleOnServer(sender));
        context.setPacketHandled(true);
    }

    private void handleOnServer(ServerPlayer player) {
        if (!player.hasPermissions(2)) {
            ModNetwork.sendToPlayer(new PacketShowNotification("Nu ai permisiunea de admin!", true), player);
            return;
        }
        switch (this.action) {
            case 1: {
                this.teleportToStation(player);
                break;
            }
            case 2: {
                this.deleteStation(player);
                break;
            }
            case 3: {
                this.teleportToDestination(player);
                break;
            }
            case 4: {
                this.deleteDestination(player);
                break;
            }
            case 5: {
                this.setVehicleFromCurrent(player);
                break;
            }
            case 6: {
                this.resetVehicle(player);
                break;
            }
            default: {
                ModNetwork.sendToPlayer(new PacketShowNotification("Actiune administrativa invalida.", true), player);
            }
        }
    }

    private void teleportToStation(ServerPlayer player) {
        for (JobDatabase.ElectricianStationData station : ElectricianRouteManager.getStations()) {
            if (!station.name.equals(this.name)) continue;
            this.teleportToStoredLocation(player, station.world, station.x, station.y, station.z);
            return;
        }
        ModNetwork.sendToPlayer(new PacketShowNotification("Statia nu mai exista.", true), player);
    }

    private void teleportToDestination(ServerPlayer player) {
        for (JobDatabase.ElectricianDestinationData destination : ElectricianRouteManager.getDestinations()) {
            if (!destination.name.equals(this.name)) continue;
            this.teleportToStoredLocation(player, destination.world, destination.x, destination.y, destination.z);
            return;
        }
        ModNetwork.sendToPlayer(new PacketShowNotification("Locatia nu mai exista.", true), player);
    }

    private void teleportToStoredLocation(ServerPlayer player, String world, double x, double y, double z) {
        if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z) || Math.abs(x) > 3.0E7 || Math.abs(z) > 3.0E7 || y < -64.0 || y > 320.0) {
            ModNetwork.sendToPlayer(new PacketShowNotification("Locatia salvata este invalida.", true), player);
            return;
        }
        ResourceLocation dimensionId = ResourceLocation.tryParse((String)world);
        if (dimensionId == null) {
            ModNetwork.sendToPlayer(new PacketShowNotification("Dimensiunea locatiei nu este valida.", true), player);
            return;
        }
        ServerLevel level = player.server.getLevel(ResourceKey.create((ResourceKey)Registries.DIMENSION, (ResourceLocation)dimensionId));
        if (level == null) {
            ModNetwork.sendToPlayer(new PacketShowNotification("Dimensiunea locatiei nu este disponibila.", true), player);
            return;
        }
        player.teleportTo(level, x, y, z, player.getYRot(), player.getXRot());
        ModNetwork.sendToPlayer(new PacketShowNotification("Te-ai teleportat cu succes!", false), player);
    }

    private void deleteStation(ServerPlayer player) {
        boolean exists = ElectricianRouteManager.getStations().stream().anyMatch(station -> station.name.equals(this.name));
        if (!exists) {
            ModNetwork.sendToPlayer(new PacketShowNotification("Statia nu mai exista.", true), player);
            return;
        }
        this.delete(player, () -> JobDatabase.deleteElectricianStation(this.name), "Statia a fost stearsa!");
    }

    private void deleteDestination(ServerPlayer player) {
        boolean exists = ElectricianRouteManager.getDestinations().stream().anyMatch(destination -> destination.name.equals(this.name));
        if (!exists) {
            ModNetwork.sendToPlayer(new PacketShowNotification("Locatia nu mai exista.", true), player);
            return;
        }
        this.delete(player, () -> JobDatabase.deleteElectricianDestination(this.name), "Locatia a fost stearsa!");
    }

    private void delete(ServerPlayer requester, Supplier<CompletableFuture<Void>> operation, String successMessage) {
        UUID playerId = requester.getUUID();
        if (!PENDING_DELETES.add(playerId)) {
            ModNetwork.sendToPlayer(new PacketShowNotification("Asteapta finalizarea actiunii anterioare.", true), requester);
            return;
        }
        MinecraftServer server = requester.server;
        operation.get().whenComplete((unused, error) -> server.execute(() -> {
            PENDING_DELETES.remove(playerId);
            ServerPlayer player = server.getPlayerList().getPlayer(playerId);
            if (player == null || !player.hasPermissions(2)) {
                return;
            }
            if (error != null) {
                EJobs.LOGGER.error("Failed to delete electrician admin entry", error);
                ModNetwork.sendToPlayer(new PacketShowNotification("Stergerea nu a putut fi finalizata.", true), player);
                return;
            }
            ElectricianRouteManager.reloadFromDatabase();
            ModNetwork.sendToPlayer(new PacketShowNotification(successMessage, false), player);
            ElectricianAdminMenuService.openFor(player);
        }));
    }

    private void setVehicleFromCurrent(ServerPlayer player) {
        int targetLvl;
        Entity vehicle = player.getVehicle();
        if (vehicle == null) {
            ModNetwork.sendToPlayer(new PacketShowNotification("Trebuie sa fii urcat intr-un vehicul pentru a-l seta!", true), player);
            return;
        }
        String entityTypeId = EntityType.getKey((EntityType)vehicle.getType()).toString();
        CompoundTag tag = new CompoundTag();
        vehicle.saveWithoutId(tag);
        tag.remove("UUID");
        tag.remove("Passengers");
        tag.remove("owner");
        tag.remove("ownerUuid");
        tag.remove("owner_uuid");
        tag.remove("lock");
        tag.remove("Pos");
        tag.remove("Rotation");
        tag.remove("Motion");
        String nbtString = tag.toString();
        try {
            targetLvl = Integer.parseInt(this.name);
        }
        catch (NumberFormatException e) {
            ModNetwork.sendToPlayer(new PacketShowNotification("Nivel selectat invalid!", true), player);
            return;
        }
        EconomyConfig.setElectricianLevelVehicle(targetLvl, entityTypeId, nbtString);
        ModNetwork.sendToPlayer(new PacketShowNotification("Vehiculul pentru nivelul " + targetLvl + " a fost salvat!", false), player);
        ElectricianAdminMenuService.openFor(player);
    }

    private void resetVehicle(ServerPlayer player) {
        int targetLvl;
        try {
            targetLvl = Integer.parseInt(this.name);
        }
        catch (NumberFormatException e) {
            ModNetwork.sendToPlayer(new PacketShowNotification("Nivel selectat invalid!", true), player);
            return;
        }
        EconomyConfig.setElectricianLevelVehicle(targetLvl, "vehicle:benson", "");
        ModNetwork.sendToPlayer(new PacketShowNotification("Vehiculul custom pentru nivelul " + targetLvl + " a fost sters!", false), player);
        ElectricianAdminMenuService.openFor(player);
    }
}
