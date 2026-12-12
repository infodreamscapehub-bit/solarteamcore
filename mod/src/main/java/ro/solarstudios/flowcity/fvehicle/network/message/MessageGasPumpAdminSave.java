package ro.solarstudios.flowcity.fvehicle.network.message;

import ro.solarstudios.flowcity.fvehicle.network.message.IMessage;
import ro.solarstudios.flowcity.fvehicle.tileentity.GasPumpTileEntity;
import ro.solarstudios.flowcity.fvehicle.util.GasPumpGlobalSettings;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.maps.util.PermissionHelper;

public class MessageGasPumpAdminSave
implements IMessage<MessageGasPumpAdminSave> {
    private BlockPos pos;
    private double customFuelPrice;
    private double customMaxDeposit;
    private double customCapacity;
    private boolean isInfinite;
    private double globalFuelPrice;
    private double globalMaxDeposit;

    public MessageGasPumpAdminSave() {
    }

    public MessageGasPumpAdminSave(BlockPos pos, double customFuelPrice, double customMaxDeposit, double customCapacity, boolean isInfinite, double globalFuelPrice, double globalMaxDeposit) {
        this.pos = pos;
        this.customFuelPrice = customFuelPrice;
        this.customMaxDeposit = customMaxDeposit;
        this.customCapacity = customCapacity;
        this.isInfinite = isInfinite;
        this.globalFuelPrice = globalFuelPrice;
        this.globalMaxDeposit = globalMaxDeposit;
    }

    @Override
    public void encode(MessageGasPumpAdminSave message, FriendlyByteBuf buffer) {
        buffer.writeBlockPos(message.pos);
        buffer.writeDouble(message.customFuelPrice);
        buffer.writeDouble(message.customMaxDeposit);
        buffer.writeDouble(message.customCapacity);
        buffer.writeBoolean(message.isInfinite);
        buffer.writeDouble(message.globalFuelPrice);
        buffer.writeDouble(message.globalMaxDeposit);
    }

    @Override
    public MessageGasPumpAdminSave decode(FriendlyByteBuf buffer) {
        return new MessageGasPumpAdminSave(buffer.readBlockPos(), buffer.readDouble(), buffer.readDouble(), buffer.readDouble(), buffer.readBoolean(), buffer.readDouble(), buffer.readDouble());
    }

    @Override
    public void handle(MessageGasPumpAdminSave message, Supplier<NetworkEvent.Context> supplier) {
        supplier.get().enqueueWork(() -> {
            ServerPlayer player = ((NetworkEvent.Context)supplier.get()).getSender();
            if (player != null && player.level().getBlockEntity(message.pos) instanceof GasPumpTileEntity) {
                boolean isAdmin;
                boolean bl = isAdmin = PermissionHelper.checkPermission((ServerPlayer)player, (String)"evehicle.gaspump.admin") || player.hasPermissions(2);
                if (!isAdmin) {
                    player.sendSystemMessage((Component)Component.literal((String)"\u00a7cNu ai permisiuni de administrator!"));
                    return;
                }
                if (!Double.isFinite(message.customFuelPrice) || Double.isNaN(message.customFuelPrice) || !Double.isFinite(message.customMaxDeposit) || Double.isNaN(message.customMaxDeposit) || !Double.isFinite(message.customCapacity) || Double.isNaN(message.customCapacity) || !Double.isFinite(message.globalFuelPrice) || Double.isNaN(message.globalFuelPrice) || !Double.isFinite(message.globalMaxDeposit) || Double.isNaN(message.globalMaxDeposit)) {
                    return;
                }
                if (message.customFuelPrice < 0.0 && message.customFuelPrice != -1.0) {
                    return;
                }
                if (message.customFuelPrice >= 0.0 && message.customFuelPrice < 0.01) {
                    return;
                }
                if (message.customMaxDeposit < 0.0 && message.customMaxDeposit != -1.0) {
                    return;
                }
                if (message.customCapacity < 0.0 && message.customCapacity != -1.0) {
                    return;
                }
                if (message.globalFuelPrice < 0.01) {
                    return;
                }
                if (message.globalMaxDeposit < 0.0) {
                    return;
                }
                GasPumpTileEntity gasPump = (GasPumpTileEntity)player.level().getBlockEntity(message.pos);
                gasPump.setCustomFuelPrice(message.customFuelPrice);
                gasPump.setCustomMaxDeposit(message.customMaxDeposit);
                gasPump.setCustomCapacity(message.customCapacity);
                gasPump.setInfinite(message.isInfinite);
                gasPump.updateTankCapacity();
                if (gasPump.getOwnerUuid() == null) {
                    gasPump.setOwnerUuid(player.getUUID());
                }
                GasPumpGlobalSettings.globalFuelPrice = message.globalFuelPrice;
                GasPumpGlobalSettings.globalMaxDeposit = message.globalMaxDeposit;
                GasPumpGlobalSettings.save();
                gasPump.syncToClient();
                player.level().playSound(null, message.pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.5f, 1.5f);
                player.sendSystemMessage((Component)Component.literal((String)"\u00a7aSetarile au fost salvate cu succes!"));
            }
        });
        supplier.get().setPacketHandled(true);
    }
}
