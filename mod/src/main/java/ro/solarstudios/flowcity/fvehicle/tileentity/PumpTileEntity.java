package ro.solarstudios.flowcity.fvehicle.tileentity;

import ro.solarstudios.flowcity.fvehicle.Config;
import ro.solarstudios.flowcity.fvehicle.block.FluidPipeBlock;
import ro.solarstudios.flowcity.fvehicle.block.FluidPumpBlock;
import ro.solarstudios.flowcity.fvehicle.common.FluidNetworkHandler;
import ro.solarstudios.flowcity.fvehicle.init.ModTileEntities;
import ro.solarstudios.flowcity.fvehicle.tileentity.PipeTileEntity;
import ro.solarstudios.flowcity.fvehicle.util.FluidUtils;
import ro.solarstudios.flowcity.fvehicle.util.TileEntityUtil;
import com.google.common.base.Preconditions;
import com.google.common.collect.ImmutableMap;
import java.lang.ref.WeakReference;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.ListIterator;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.capability.IFluidHandler;
import org.apache.commons.lang3.tuple.Pair;

public class PumpTileEntity
extends PipeTileEntity {
    private int lastHandlerIndex;
    private boolean validatedNetwork;
    private Map<BlockPos, PipeNode> fluidNetwork = new HashMap<BlockPos, PipeNode>();
    private List<Pair<BlockPos, Direction>> fluidHandlers = new ArrayList<Pair<BlockPos, Direction>>();
    private PowerMode powerMode = PowerMode.ALWAYS_ACTIVE;

    public PumpTileEntity(BlockPos pos, BlockState state) {
        super((BlockEntityType)ModTileEntities.FLUID_PUMP.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, PumpTileEntity blockEntity) {
        if (blockEntity.level != null && !blockEntity.level.isClientSide()) {
            if (!blockEntity.validatedNetwork) {
                blockEntity.validatedNetwork = true;
                blockEntity.generatePipeNetwork();
            }
            blockEntity.pumpFluid();
        }
    }

    public PowerMode getPowerMode() {
        return this.powerMode;
    }

    public Map<BlockPos, PipeNode> getFluidNetwork() {
        return ImmutableMap.copyOf(this.fluidNetwork);
    }

    public void invalidatePipeNetwork() {
        this.validatedNetwork = false;
    }

    private void pumpFluid() {
        if (this.fluidHandlers.isEmpty() || this.level == null) {
            return;
        }
        if (!this.powerMode.test(this)) {
            return;
        }
        List<IFluidHandler> handlers = this.getFluidInteractionHandlersOnNetwork(this.level);
        if (handlers.isEmpty()) {
            return;
        }
        Optional<IFluidHandler> source = this.getSourceFluidInteractionHandler(this.level);
        if (!source.isPresent()) {
            return;
        }
        IFluidHandler sourceInteractionHandler = source.get();
        int outputCount = handlers.size();
        int remainingAmount = Math.min(sourceInteractionHandler.getFluidInTank(0).getAmount(), (Integer)Config.SERVER.pumpTransferAmount.get());
        int splitAmount = remainingAmount / outputCount;
        if (splitAmount > 0) {
            ListIterator<IFluidHandler> it = handlers.listIterator();
            while (it.hasNext()) {
                int transferredAmount = FluidUtils.transferFluid(sourceInteractionHandler, (IFluidHandler)it.next(), splitAmount);
                remainingAmount -= transferredAmount;
                if (transferredAmount >= splitAmount) continue;
                it.remove();
            }
        }
        if (remainingAmount <= 0) {
            return;
        }
        if (handlers.size() == 1) {
            FluidUtils.transferFluid(sourceInteractionHandler, handlers.get(0), remainingAmount);
            return;
        }
        while (remainingAmount > 0 && !handlers.isEmpty()) {
            int index = this.lastHandlerIndex++ % handlers.size();
            int transferred = FluidUtils.transferFluid(sourceInteractionHandler, handlers.get(index), 1);
            remainingAmount -= transferred;
            if (transferred != 0) continue;
            --this.lastHandlerIndex;
            handlers.remove(index);
        }
    }

    private void generatePipeNetwork() {
        BlockPos relativePos;
        Direction direction;
        int n;
        int n2;
        Direction[] directionArray;
        BlockState state;
        Preconditions.checkNotNull(this.level);
        this.removePumpFromPipes();
        this.lastHandlerIndex = 0;
        this.fluidHandlers.clear();
        this.fluidNetwork.clear();
        if (!this.powerMode.test(this)) {
            return;
        }
        HashSet<BlockPos> visited = new HashSet<BlockPos>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<BlockPos>();
        queue.add(this.worldPosition);
        block0: while (true) {
            if (queue.isEmpty()) {
                visited.forEach(pos -> this.fluidNetwork.put((BlockPos)pos, new PipeNode()));
                this.fluidNetwork.forEach((pos, node) -> {
                    BlockState state = this.level.getBlockState(pos);
                    Direction[] directionArray = Direction.values();
                    int n = directionArray.length;
                    int n2 = 0;
                    while (n2 < n) {
                        Direction direction = directionArray[n2];
                        if (((Boolean)state.getValue((Property)FluidPipeBlock.CONNECTED_PIPES[direction.get3DDataValue()])).booleanValue()) {
                            BlockPos relativePos;
                            BlockEntity relativeTileEntity;
                            BlockEntity selfTileEntity = this.level.getBlockEntity(pos);
                            if (selfTileEntity instanceof PipeTileEntity) {
                                PipeTileEntity pipeTileEntity = (PipeTileEntity)selfTileEntity;
                                pipeTileEntity.addPump(this.worldPosition);
                                node.tileEntity = new WeakReference<PipeTileEntity>(pipeTileEntity);
                                FluidNetworkHandler.instance().addPipeForUpdate(pipeTileEntity);
                            }
                            if (!(!(state.getBlock() instanceof FluidPumpBlock) && this.level.hasNeighborSignal(pos) || state.getBlock() instanceof FluidPumpBlock && ((Boolean)state.getValue((Property)FluidPumpBlock.DISABLED)).booleanValue() || (relativeTileEntity = this.level.getBlockEntity(relativePos = pos.relative(direction))) == null || !relativeTileEntity.getCapability(ForgeCapabilities.FLUID_HANDLER, direction.getOpposite()).isPresent())) {
                                this.fluidHandlers.add((Pair<BlockPos, Direction>)Pair.of(relativePos, direction.getOpposite()));
                            }
                        }
                        ++n2;
                    }
                    return;
                });
                state = this.getBlockState();
                directionArray = Direction.values();
                n2 = directionArray.length;
                n = 0;
                break;
            }
            BlockPos pos2 = (BlockPos)queue.poll();
            directionArray = Direction.values();
            n2 = directionArray.length;
            n = 0;
            while (true) {
                BlockState relativeState;
                BlockState selfState;
                if (n >= n2) continue block0;
                direction = directionArray[n];
                relativePos = pos2.relative(direction);
                if (!(visited.contains(relativePos) || (selfState = this.level.getBlockState(pos2)).getBlock() instanceof FluidPipeBlock && (!(selfState.getBlock() instanceof FluidPumpBlock) && this.level.hasNeighborSignal(pos2) || !((Boolean)selfState.getValue((Property)FluidPipeBlock.CONNECTED_PIPES[direction.get3DDataValue()])).booleanValue() || selfState.getBlock() instanceof FluidPumpBlock && ((Boolean)selfState.getValue((Property)FluidPumpBlock.DISABLED)).booleanValue()) || relativePos.equals(this.worldPosition) || !((relativeState = this.level.getBlockState(relativePos)).getBlock() instanceof FluidPipeBlock) || !((Boolean)relativeState.getValue((Property)FluidPipeBlock.CONNECTED_PIPES[direction.getOpposite().get3DDataValue()])).booleanValue())) {
                    visited.add(relativePos);
                    queue.add(relativePos);
                }
                ++n;
            }
            break;
        }
        while (n < n2) {
            BlockEntity relativeTileEntity;
            direction = directionArray[n];
            if (direction != ((Direction)state.getValue((Property)FluidPumpBlock.DIRECTION)).getOpposite() && (relativeTileEntity = this.level.getBlockEntity(relativePos = this.worldPosition.relative(direction))) != null && relativeTileEntity.getCapability(ForgeCapabilities.FLUID_HANDLER, direction.getOpposite()).isPresent()) {
                this.fluidHandlers.add((Pair<BlockPos, Direction>)Pair.of(relativePos, direction.getOpposite()));
            }
            ++n;
        }
        return;
    }

    public void removePumpFromPipes() {
        this.fluidNetwork.forEach((pos, node) -> {
            PipeTileEntity tileEntity = (PipeTileEntity)((node.tileEntity.get()));
            if (tileEntity != null) {
                tileEntity.removePump(this.worldPosition);
                FluidNetworkHandler.instance().addPipeForUpdate(tileEntity);
            }
        });
    }

    public List<IFluidHandler> getFluidInteractionHandlersOnNetwork(Level world) {
        ArrayList<IFluidHandler> handlers = new ArrayList<IFluidHandler>();
        this.fluidHandlers.forEach(pair -> {
            LazyOptional lazyOptional;
            BlockEntity tileEntity;
            if (world.isLoaded((BlockPos)pair.getLeft()) && (tileEntity = world.getBlockEntity((BlockPos)pair.getLeft())) != null && (lazyOptional = tileEntity.getCapability(ForgeCapabilities.FLUID_HANDLER, (Direction)pair.getRight())).isPresent()) {
                Optional handler = lazyOptional.resolve();
                handler.ifPresent(handlers::add);
            }
        });
        return handlers;
    }

    public Optional<IFluidHandler> getSourceFluidInteractionHandler(Level world) {
        LazyOptional lazyOptional;
        Direction direction = (Direction)this.getBlockState().getValue((Property)FluidPumpBlock.DIRECTION);
        BlockEntity tileEntity = world.getBlockEntity(this.worldPosition.relative(direction.getOpposite()));
        if (tileEntity != null && (lazyOptional = tileEntity.getCapability(ForgeCapabilities.FLUID_HANDLER, direction)).isPresent()) {
            return lazyOptional.resolve();
        }
        return Optional.empty();
    }

    public void cyclePowerMode() {
        this.powerMode = PowerMode.values()[(this.powerMode.ordinal() + 1) % PowerMode.values().length];
        if (this.level != null && !this.level.isClientSide()) {
            CompoundTag compound = new CompoundTag();
            this.saveAdditional(compound);
            TileEntityUtil.sendUpdatePacket((BlockEntity)this, compound);
            BlockState state = this.getBlockState();
            state = ((FluidPumpBlock)state.getBlock()).getDisabledState(state, this.level, this.worldPosition);
            this.level.setBlock(this.worldPosition, state, 10);
        }
    }

    @Override
    public void load(CompoundTag compound) {
        super.load(compound);
        if (compound.contains("PowerMode", 3)) {
            this.powerMode = PowerMode.fromOrdinal(compound.getInt("PowerMode"));
        }
    }

    @Override
    public void saveAdditional(CompoundTag compound) {
        super.saveAdditional(compound);
        compound.putInt("PowerMode", this.powerMode.ordinal());
    }

    private void writePowerMode(CompoundTag compound) {
        compound.putInt("PowerMode", this.powerMode.ordinal());
    }

    public static enum PowerMode {
        ALWAYS_ACTIVE("always", input -> true),
        REQUIRES_SIGNAL_ON("on", input -> Objects.requireNonNull(((PumpTileEntity)input).level).hasNeighborSignal(((PumpTileEntity)input).worldPosition)),
        REQUIRES_SIGNAL_OFF("off", input -> !Objects.requireNonNull(((PumpTileEntity)input).level).hasNeighborSignal(((PumpTileEntity)input).worldPosition));

        private static final String LANG_KEY_CHAT_PREFIX = "vehicle.chat.pump.power";
        private String key;
        private Function<PumpTileEntity, Boolean> function;

        private PowerMode(String key, Function<PumpTileEntity, Boolean> function) {
            this.key = String.join((CharSequence)".", LANG_KEY_CHAT_PREFIX, key);
            this.function = function;
        }

        public boolean test(PumpTileEntity pump) {
            return this.function.apply(pump);
        }

        public String getKey() {
            return this.key;
        }

        @Nullable
        public static PowerMode fromOrdinal(int ordinal) {
            if (ordinal >= 0 && ordinal < PowerMode.values().length) {
                return PowerMode.values()[ordinal];
            }
            return null;
        }
    }

    private static class PipeNode {
        private WeakReference<PipeTileEntity> tileEntity;

        private PipeNode() {
        }
    }
}
