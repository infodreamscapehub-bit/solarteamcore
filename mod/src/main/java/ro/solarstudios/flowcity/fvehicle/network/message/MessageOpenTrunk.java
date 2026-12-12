package ro.solarstudios.flowcity.fvehicle.network.message;

import ro.solarstudios.flowcity.fvehicle.entity.vehentity.PoweredVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehicle.ecars.AmbulanceEntity;
import ro.solarstudios.flowcity.fvehicle.inventory.container.StorageContainer;
import ro.solarstudios.flowcity.fvehicle.network.message.IMessage;
import ro.solarstudios.flowcity.fvehicle.util.CommonUtils;
import ro.solarstudios.flowcity.fvehicle.compat.GarageManager;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkHooks;
import ro.solarstudios.flowcity.fvehicle.compat.CementCarryManager;

public class MessageOpenTrunk
implements IMessage<MessageOpenTrunk> {
    private int entityId;

    public MessageOpenTrunk() {
    }

    public MessageOpenTrunk(int entityId) {
        this.entityId = entityId;
    }

    @Override
    public void encode(MessageOpenTrunk message, FriendlyByteBuf buffer) {
        buffer.writeInt(message.entityId);
    }

    @Override
    public MessageOpenTrunk decode(FriendlyByteBuf buffer) {
        return new MessageOpenTrunk(buffer.readInt());
    }

    @Override
    public void handle(MessageOpenTrunk message, Supplier<NetworkEvent.Context> supplier) {
        supplier.get().enqueueWork(() -> {
            ServerPlayer player = ((NetworkEvent.Context)supplier.get()).getSender();
            if (player != null) {
                if (player.getPersistentData().getBoolean("eutility.is_downed") || player.getPersistentData().getBoolean("eutility.is_handcuffed")) {
                    return;
                }
                if (CementCarryManager.hasCementBag((Player)player)) {
                    player.displayClientMessage((Component)Component.literal((String)"[Santier] Nu poti accesa portbagajul cat timp cari sacul de ciment!"), true);
                    return;
                }
                Level world = player.level();
                Entity targetEntity = world.getEntity(message.entityId);
                if (targetEntity instanceof PoweredVehicleEntity) {
                    boolean isLocked;
                    PoweredVehicleEntity poweredVehicle = (PoweredVehicleEntity)targetEntity;
                    if (poweredVehicle instanceof AmbulanceEntity) {
                        return;
                    }
                    if (poweredVehicle.getPersistentData().getBoolean("IsJobVehicle") || poweredVehicle.getPersistentData().getBoolean("IsFarmerMachinery") || poweredVehicle.getPersistentData().getBoolean("IsTestDrive")) {
                        return;
                    }
                    if (GarageManager.isVehiclePendingDespawn((Entity)poweredVehicle)) {
                        player.displayClientMessage((Component)Component.literal((String)"\u00a7c[eGarages] Vehiculul se depoziteaza in garaj! Portbagajul este blocat."), true);
                        return;
                    }
                    if (!poweredVehicle.hasTrunk()) {
                        CommonUtils.sendInfoMessage((Player)player, "vehicle.status.no_trunk");
                        return;
                    }
                    float reachDistance = (float)player.getAttribute((Attribute)ForgeMod.ENTITY_REACH.get()).getValue() + 2.0f;
                    if (player.distanceTo((Entity)poweredVehicle) > reachDistance) {
                        return;
                    }
                    boolean bl = isLocked = poweredVehicle.getPersistentData().contains("IsTrunkLocked") ? poweredVehicle.getPersistentData().getBoolean("IsTrunkLocked") : true;
                    if (isLocked) {
                        boolean hasAccess = false;
                        if (player.hasPermissions(2)) {
                            hasAccess = true;
                        } else {
                            UUID garageOwner;
                            UUID uUID = garageOwner = poweredVehicle.getPersistentData().hasUUID("GarageOwner") ? poweredVehicle.getPersistentData().getUUID("GarageOwner") : poweredVehicle.getOwner();
                            if (player.getUUID().equals(garageOwner)) {
                                hasAccess = true;
                            } else if (poweredVehicle.getPersistentData().contains("TrustedTrunkPlayers", 9)) {
                                ListTag list = poweredVehicle.getPersistentData().getList("TrustedTrunkPlayers", 8);
                                for (int i = 0; i < list.size(); ++i) {
                                    if (!list.getString(i).equalsIgnoreCase(player.getUUID().toString())) continue;
                                    hasAccess = true;
                                    break;
                                }
                            }
                        }
                        if (!hasAccess) {
                            CommonUtils.sendInfoMessage((Player)player, "vehicle.status.trunk_locked");
                            return;
                        }
                    }
                    if (poweredVehicle.getInventory() != null && poweredVehicle.getInventory() != null) {
                        StorageContainer.wipeConstructorItems((Container)poweredVehicle.getInventory());
                    }
                    NetworkHooks.openScreen((ServerPlayer)player, (MenuProvider)poweredVehicle.getStorageContainerProvider(), buffer -> buffer.writeVarInt(message.entityId));
                }
            }
        });
        supplier.get().setPacketHandled(true);
    }
}
