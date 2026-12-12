package ro.solarstudios.flowcity.egk.jobs.cavou.network;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.cavou.ModBlocks;
import ro.solarstudios.flowcity.egk.jobs.cavou.block.CavouBlock;
import ro.solarstudios.flowcity.egk.jobs.cavou.block.entity.CavouBlockEntity;

public class ServerboundPryCompletePacket {
    private final BlockPos pos;
    private final int crowbarDamage;

    public ServerboundPryCompletePacket(BlockPos pos) {
        this.pos = pos;
        this.crowbarDamage = 5;
    }

    public ServerboundPryCompletePacket(BlockPos pos, int crowbarDamage) {
        this.pos = pos;
        this.crowbarDamage = crowbarDamage;
    }

    public ServerboundPryCompletePacket(FriendlyByteBuf buf) {
        this.pos = buf.readBlockPos();
        this.crowbarDamage = buf.readInt();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeBlockPos(this.pos);
        buf.writeInt(this.crowbarDamage);
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player != null) {
                ServerLevel level = player.serverLevel();
                long currentTime = level.getGameTime();
                CompoundTag forgeData = player.getPersistentData();
                CompoundTag persistentData = forgeData.getCompound("PlayerPersisted");
                if (!persistentData.getBoolean("IsGraveRobber")) {
                    return;
                }
                long lastPryPacketTick = persistentData.getLong("LastPryPacketTick");
                if (lastPryPacketTick > 0L && currentTime - lastPryPacketTick < 20L) {
                    return;
                }
                long startTick = persistentData.getLong("MinigameStartTick");
                String startPosStr = persistentData.getString("MinigameStartPos");
                BlockState checkState = level.getBlockState(this.pos);
                BlockPos targetMainPos = this.pos;
                if (checkState.is((Block)ModBlocks.CAVOU_BLOCK.get()) && checkState.hasProperty(CavouBlock.PART)) {
                    targetMainPos = checkState.getValue(CavouBlock.PART) == BedPart.FOOT ? this.pos : this.pos.relative(((Direction)checkState.getValue((Property)CavouBlock.FACING)).getOpposite());
                }
                String expectedPosStr = targetMainPos.getX() + "," + targetMainPos.getY() + "," + targetMainPos.getZ();
                if (startTick <= 0L || !expectedPosStr.equals(startPosStr) || currentTime - startTick < 50L) {
                    return;
                }
                persistentData.remove("MinigameStartTick");
                persistentData.remove("MinigameStartPos");
                persistentData.putLong("LastPryPacketTick", currentTime);
                forgeData.put("PlayerPersisted", (Tag)persistentData);
                if (!level.isLoaded(this.pos)) {
                    return;
                }
                if (player.distanceToSqr((double)this.pos.getX() + 0.5, (double)this.pos.getY() + 0.5, (double)this.pos.getZ() + 0.5) > 40.0) {
                    return;
                }
                if (level.isDay()) {
                    return;
                }
                BlockState state = level.getBlockState(this.pos);
                BlockPos mainPos = this.pos;
                if (state.is((Block)ModBlocks.CAVOU_BLOCK.get()) && state.hasProperty(CavouBlock.PART)) {
                    mainPos = state.getValue(CavouBlock.PART) == BedPart.FOOT ? this.pos : this.pos.relative(((Direction)state.getValue((Property)CavouBlock.FACING)).getOpposite());
                }
                double maxDistSqr = 36.0;
                if (player.distanceToSqr((double)mainPos.getX() + 0.5, (double)mainPos.getY() + 0.5, (double)mainPos.getZ() + 0.5) > maxDistSqr) {
                    return;
                }
                BlockEntity blockEntity = level.getBlockEntity(mainPos);
                if (blockEntity instanceof CavouBlockEntity) {
                    CavouBlockEntity cavouBE = (CavouBlockEntity)blockEntity;
                    if (cavouBE.isGhostDefeated() || cavouBE.isGhostActive() || currentTime - cavouBE.getLastPryTime() < 20L && cavouBE.getLastPryTime() > 0L) {
                        return;
                    }
                    int safeDamage = Math.max(5, this.crowbarDamage);
                    cavouBE.completeMinigame(player, safeDamage);
                }
            }
        });
        context.setPacketHandled(true);
        return true;
    }
}
