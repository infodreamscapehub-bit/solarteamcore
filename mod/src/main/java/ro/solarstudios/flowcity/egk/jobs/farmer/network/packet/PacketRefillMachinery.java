package ro.solarstudios.flowcity.egk.jobs.farmer.network.packet;

import ro.solarstudios.flowcity.fvehicle.common.inventory.StorageInventory;
import ro.solarstudios.flowcity.fvehicle.entity.vehicle.trailer.SeederTrailerEntity;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.network.packet.PacketShowNotification;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.FarmerLandManager;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.FarmerVehicleManager;

public class PacketRefillMachinery {
    private final String cropType;
    private final float fillPercentage;

    public PacketRefillMachinery(String cropType, float fillPercentage) {
        this.cropType = cropType;
        this.fillPercentage = fillPercentage;
    }

    public PacketRefillMachinery(FriendlyByteBuf buf) {
        this.cropType = buf.readUtf(32);
        this.fillPercentage = buf.readFloat();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeUtf(this.cropType);
        buf.writeFloat(this.fillPercentage);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            Item fillItem;
            ServerPlayer player = ((NetworkEvent.Context)ctx.get()).getSender();
            if (player == null) {
                return;
            }
            BlockPos playerPos = player.blockPosition();
            String world = player.level().dimension().location().toString();
            FarmerLandManager.Station silo = FarmerLandManager.getNearestStation("SILO", world, playerPos, 10.0);
            if (silo == null) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Trebuie sa fii langa un Siloz pentru a incarca utilajul!", true), player);
                return;
            }
            SeederTrailerEntity seeder = null;
            double minDist = Double.MAX_VALUE;
            UUID playerUuid = player.getUUID();
            for (Entity e : player.serverLevel().getAllEntities()) {
                double dist;
                String ownerStr;
                SeederTrailerEntity s;
                if (!(e instanceof SeederTrailerEntity) || !(s = (SeederTrailerEntity)e).getPersistentData().contains("egk_owner_uuid") || !(ownerStr = s.getPersistentData().getString("egk_owner_uuid")).equals(playerUuid.toString()) || !((dist = player.distanceToSqr((Entity)s)) < minDist) || !(dist <= 225.0)) continue;
                minDist = dist;
                seeder = s;
            }
            if (seeder == null) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Nu s-a gasit nicio Semanatoare proprie in apropiere!", true), player);
                return;
            }
            double dx = Math.abs(seeder.getX() - silo.x);
            double dy = Math.abs(seeder.getY() - silo.y);
            double dz = Math.abs(seeder.getZ() - silo.z);
            if (dx > 3.0 || dy > 3.0 || dz > 3.0) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Semanatoarea trebuie sa fie in zona Silozului pentru a o incarca!", true), player);
                return;
            }
            if (!FarmerVehicleManager.isTractorNearby(playerUuid, player.serverLevel(), seeder)) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Tractorul tau trebuie sa fie langa Semanatoare (max 4 blocuri) pentru a o incarca!", true), player);
                return;
            }
            String cropName = switch (this.cropType.toUpperCase()) {
                case "POTATO" -> {
                    fillItem = Items.POTATO;
                    yield "Cartofi";
                }
                case "CARROT" -> {
                    fillItem = Items.CARROT;
                    yield "Morcovi";
                }
                default -> {
                    fillItem = Items.WHEAT_SEEDS;
                    yield "Seminte de Grau";
                }
            };
            StorageInventory inv = seeder.getInventory();
            if (inv != null) {
                int targetCount;
                ItemStack fillStack = new ItemStack((ItemLike)fillItem);
                int maxStack = fillStack.getMaxStackSize();
                int totalCapacity = inv.getContainerSize() * maxStack;
                int remaining = targetCount = (int)((float)totalCapacity * this.fillPercentage);
                for (int i = 0; i < inv.getContainerSize(); ++i) {
                    int currentCount;
                    int space;
                    int toAdd;
                    ItemStack current = inv.getItem(i);
                    if ((current.isEmpty() || current.getItem() == fillItem) && (toAdd = Math.min(space = maxStack - (currentCount = current.getCount()), remaining)) > 0) {
                        inv.setItem(i, new ItemStack((ItemLike)fillItem, currentCount + toAdd));
                        remaining -= toAdd;
                    }
                    if (remaining <= 0) break;
                }
                ModNetwork.sendToPlayer(new PacketShowNotification("Semanatoarea a fost incarcata cu " + targetCount + " " + cropName + "!", false), player);
            } else {
                ModNetwork.sendToPlayer(new PacketShowNotification("Utilajul nu are inventar!", true), player);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
