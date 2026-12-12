package ro.solarstudios.flowcity.fvehicle.common;

import ro.solarstudios.flowcity.fvehicle.block.FluidPipeBlock;
import ro.solarstudios.flowcity.fvehicle.tileentity.PipeTileEntity;
import ro.solarstudios.flowcity.fvehicle.tileentity.PumpTileEntity;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public class FluidNetworkHandler {
    private static FluidNetworkHandler instance;
    private boolean dirty = false;
    private Map<ResourceKey<Level>, Set<BlockPos>> pipeUpdateMap = new HashMap<ResourceKey<Level>, Set<BlockPos>>();

    public static FluidNetworkHandler instance() {
        if (instance == null) {
            instance = new FluidNetworkHandler();
        }
        return instance;
    }

    private FluidNetworkHandler() {
    }

    public void addPipeForUpdate(PipeTileEntity tileEntity) {
        if (!(tileEntity instanceof PumpTileEntity)) {
            this.dirty = true;
            this.pipeUpdateMap.computeIfAbsent((ResourceKey<Level>)tileEntity.getLevel().dimension(), key -> new HashSet()).add(tileEntity.getBlockPos());
        }
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.LevelTickEvent event) {
        if (!this.dirty) {
            return;
        }
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Set<BlockPos> positions = this.pipeUpdateMap.remove(event.level.dimension());
        if (positions != null) {
            positions.forEach(pos -> {
                BlockEntity tileEntity = event.level.getBlockEntity(pos);
                if (tileEntity instanceof PipeTileEntity) {
                    PipeTileEntity pipeTileEntity = (PipeTileEntity)tileEntity;
                    BlockState state = pipeTileEntity.getBlockState();
                    boolean disabled = pipeTileEntity.getPumps().isEmpty() || event.level.hasNeighborSignal(pos);
                    event.level.setBlock(pos, (BlockState)state.setValue((Property)FluidPipeBlock.DISABLED, (Comparable)Boolean.valueOf(disabled)), 10);
                }
            });
        }
        if (this.pipeUpdateMap.isEmpty()) {
            this.dirty = false;
        }
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        this.dirty = false;
    }

    @SubscribeEvent
    public void onServerStopping(ServerStoppingEvent event) {
        this.pipeUpdateMap.clear();
        this.dirty = false;
    }
}
