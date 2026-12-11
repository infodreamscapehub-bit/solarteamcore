package ro.solarstudios.flowcity.egk.utility.ecoinshop;

import java.io.ByteArrayOutputStream;
import java.io.OutputStream;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.registries.ForgeRegistries;
import ro.solarstudios.flowcity.egk.core.db.DatabaseManager;
import ro.solarstudios.flowcity.egk.utility.EUtility;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.ECoinShopRepository;

public final class ECoinShopVehicleService {
    private static final Set<String> IDENTITY_KEYS = Set.of("UUID", "UUIDMost", "UUIDLeast", "Pos", "Motion", "Rotation", "Passengers", "Leash", "PortalCooldown", "GarageOwner", "LicensePlate", "Owner", "OwnerUUID");

    private ECoinShopVehicleService() {
    }

    public static ECoinShopRepository.VehicleTemplate capture(ServerPlayer admin) {
        Entity entity = admin.getVehicle();
        if (entity == null) {
            throw new IllegalStateException("Adminul nu se afla intr-un vehicul");
        }
        ResourceLocation type = ForgeRegistries.ENTITY_TYPES.getKey(entity.getType());
        if (type == null) {
            throw new IllegalStateException("Tip de vehicul neinregistrat");
        }
        CompoundTag tag = new CompoundTag();
        entity.saveWithoutId(tag);
        ECoinShopVehicleService.sanitize(tag);
        return new ECoinShopRepository.VehicleTemplate(type.toString(), tag);
    }

    /** Garajele FlowCity nu au limita de locuri. */
    public static boolean isGarageFull(ServerPlayer player) {
        return false;
    }

    /** Pune masina cumparata in garajul FlowCity al jucatorului (GarageData), cu numar nou. */
    public static void deliver(ServerPlayer player, long purchaseId, long productId, Consumer<Boolean> done) {
        ECoinShopRepository.vehicleTemplate(productId).whenComplete((template, loadError) -> player.server.execute(() -> {
            ServerPlayer activePlayer = player.server.getPlayerList().getPlayer(player.getUUID());
            if (activePlayer == null) {
                done.accept(false);
                return;
            }
            if (loadError != null || template == null || template.isEmpty()) {
                done.accept(true);
                return;
            }
            ECoinShopRepository.VehicleTemplate value = template.get();
            CompoundTag tag = value.tag().copy();
            ECoinShopVehicleService.sanitize(tag);
            String plate = "EC " + (10 + new java.util.Random().nextInt(90)) + " " + (char) ('A' + new java.util.Random().nextInt(26)) + (char) ('A' + new java.util.Random().nextInt(26)) + (char) ('A' + new java.util.Random().nextInt(26));
            EntityType<?> type = ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation(value.entityType()));
            String name = type != null ? type.getDescription().getString() : "Vehicul";
            try {
                ro.solarstudios.flowcity.cars.GarageData.get(activePlayer.server).add(activePlayer.getUUID(), "", value.entityType(), name, plate, tag);
                done.accept(true);
            } catch (RuntimeException e) {
                EUtility.LOGGER.error("Nu am putut pune masina din E-Coin in garaj", e);
                done.accept(false);
            }
        }));
    }

    static void sanitize(CompoundTag tag) {
        for (String key : IDENTITY_KEYS) {
            tag.remove(key);
        }
        if (tag.contains("ForgeData", 10)) {
            CompoundTag forgeData = tag.getCompound("ForgeData");
            for (String key : IDENTITY_KEYS) {
                forgeData.remove(key);
            }
        }
    }
}
