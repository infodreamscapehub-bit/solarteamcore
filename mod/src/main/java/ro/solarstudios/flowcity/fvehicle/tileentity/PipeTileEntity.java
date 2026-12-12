package ro.solarstudios.flowcity.fvehicle.tileentity;

import ro.solarstudios.flowcity.fvehicle.init.ModTileEntities;
import ro.solarstudios.flowcity.fvehicle.tileentity.TileEntitySynced;
import ro.solarstudios.flowcity.fvehicle.util.TileEntityUtil;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class PipeTileEntity
extends TileEntitySynced {
    protected Set<BlockPos> pumps = new HashSet<BlockPos>();
    protected boolean[] disabledConnections = new boolean[Direction.values().length];

    public PipeTileEntity(BlockPos pos, BlockState state) {
        super((BlockEntityType)ModTileEntities.FLUID_PIPE.get(), pos, state);
    }

    public PipeTileEntity(BlockEntityType<?> tileEntityType, BlockPos pos, BlockState state) {
        super(tileEntityType, pos, state);
    }

    public void addPump(BlockPos pos) {
        this.pumps.add(pos);
    }

    public void removePump(BlockPos pos) {
        this.pumps.remove(pos);
    }

    public Set<BlockPos> getPumps() {
        return this.pumps;
    }

    public boolean[] getDisabledConnections() {
        return this.disabledConnections;
    }

    public void setConnectionState(Direction direction, boolean state) {
        this.disabledConnections[direction.get3DDataValue()] = state;
        this.syncDisabledConnections();
    }

    public boolean isConnectionDisabled(Direction direction) {
        return this.disabledConnections[direction.get3DDataValue()];
    }

    public void syncDisabledConnections() {
        if (this.level != null && !this.level.isClientSide()) {
            CompoundTag compound = new CompoundTag();
            this.saveAdditional(compound);
            TileEntityUtil.sendUpdatePacket((BlockEntity)this, compound);
        }
    }

    public void load(CompoundTag compound) {
        super.load(compound);
        if (compound.contains("DisabledConnections", 7)) {
            byte[] connections = compound.getByteArray("DisabledConnections");
            for (int i = 0; i < connections.length; ++i) {
                this.disabledConnections[i] = connections[i] == 1;
            }
        }
    }

    public void saveAdditional(CompoundTag compound) {
        super.saveAdditional(compound);
        this.writeConnections(compound);
    }

    private void writeConnections(CompoundTag compound) {
        byte[] connections = new byte[this.disabledConnections.length];
        int i = 0;
        while (true) {
            if (i >= connections.length) {
                compound.putByteArray("DisabledConnections", connections);
                return;
            }
            connections[i] = (byte)(this.disabledConnections[i] ? 1 : 0);
            ++i;
        }
    }
}
