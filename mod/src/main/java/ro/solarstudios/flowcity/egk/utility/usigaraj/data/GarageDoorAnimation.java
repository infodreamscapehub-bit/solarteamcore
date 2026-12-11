package ro.solarstudios.flowcity.egk.utility.usigaraj.data;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import ro.solarstudios.flowcity.egk.utility.usigaraj.data.GarageDoor;
import ro.solarstudios.flowcity.egk.utility.usigaraj.data.GarageDoorSaveData;

public class GarageDoorAnimation {
    private final GarageDoor door;
    private final boolean opening;
    private final ServerLevel level;
    private final List<List<BlockPos>> steps = new ArrayList<List<BlockPos>>();
    private int currentStep = 0;
    private int tickCounter = 0;
    private final int ticksPerStep = 2;

    public GarageDoorAnimation(GarageDoor door, boolean opening, ServerLevel level) {
        this.door = door;
        this.opening = opening;
        this.level = level;
        this.calculateSteps();
    }

    private void calculateSteps() {
        if (this.door.getBlockData().isEmpty()) {
            return;
        }
        int minX = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int minY = Integer.MAX_VALUE;
        int maxY = Integer.MIN_VALUE;
        int minZ = Integer.MAX_VALUE;
        int maxZ = Integer.MIN_VALUE;
        for (BlockPos pos : this.door.getBlockData().keySet()) {
            if (pos.getX() < minX) {
                minX = pos.getX();
            }
            if (pos.getX() > maxX) {
                maxX = pos.getX();
            }
            if (pos.getY() < minY) {
                minY = pos.getY();
            }
            if (pos.getY() > maxY) {
                maxY = pos.getY();
            }
            if (pos.getZ() < minZ) {
                minZ = pos.getZ();
            }
            if (pos.getZ() <= maxZ) continue;
            maxZ = pos.getZ();
        }
        int dx = maxX - minX;
        int dy = maxY - minY;
        int dz = maxZ - minZ;
        if (dy >= dx && dy >= dz) {
            TreeMap<Integer, List> grouped = new TreeMap<Integer, List>();
            for (BlockPos blockPos : this.door.getBlockData().keySet()) {
                grouped.computeIfAbsent(blockPos.getY(), k -> new ArrayList()).add(blockPos);
            }
            if (this.opening) {
                for (Map.Entry iterator : grouped.entrySet()) {
                    this.steps.add((List)iterator.getValue());
                }
            } else {
                ArrayList keys = new ArrayList(grouped.keySet());
                Collections.reverse(keys);
                Iterator iterator = keys.iterator();
                while (iterator.hasNext()) {
                    int y = (Integer)iterator.next();
                    this.steps.add((List)grouped.get(y));
                }
            }
        } else if (dx >= dz) {
            TreeMap<Integer, List> grouped = new TreeMap<Integer, List>();
            for (BlockPos blockPos : this.door.getBlockData().keySet()) {
                grouped.computeIfAbsent(blockPos.getX(), k -> new ArrayList()).add(blockPos);
            }
            if (this.opening) {
                for (Map.Entry entry : grouped.entrySet()) {
                    this.steps.add((List)entry.getValue());
                }
            } else {
                ArrayList keys = new ArrayList(grouped.keySet());
                Collections.reverse(keys);
                Iterator iterator = keys.iterator();
                while (iterator.hasNext()) {
                    int x = (Integer)iterator.next();
                    this.steps.add((List)grouped.get(x));
                }
            }
        } else {
            TreeMap<Integer, List> grouped = new TreeMap<Integer, List>();
            for (BlockPos blockPos : this.door.getBlockData().keySet()) {
                grouped.computeIfAbsent(blockPos.getZ(), k -> new ArrayList()).add(blockPos);
            }
            if (this.opening) {
                for (Map.Entry entry : grouped.entrySet()) {
                    this.steps.add((List)entry.getValue());
                }
            } else {
                ArrayList keys = new ArrayList(grouped.keySet());
                Collections.reverse(keys);
                Iterator iterator = keys.iterator();
                while (iterator.hasNext()) {
                    int z = (Integer)iterator.next();
                    this.steps.add((List)grouped.get(z));
                }
            }
        }
    }

    public boolean tick() {
        boolean finished;
        if (this.steps.isEmpty() || this.currentStep >= this.steps.size()) {
            this.finishAnimation();
            return true;
        }
        ++this.tickCounter;
        if (this.tickCounter >= 2) {
            this.tickCounter = 0;
            List<BlockPos> posList = this.steps.get(this.currentStep);
            for (BlockPos pos : posList) {
                if (this.opening) {
                    this.level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                    continue;
                }
                BlockState state = this.door.getBlockData().get(pos);
                if (state == null) continue;
                BlockState current = this.level.getBlockState(pos);
                if (!current.isAir() && current != state) {
                    this.level.destroyBlock(pos, true);
                }
                this.level.setBlock(pos, state, 3);
            }
            ++this.currentStep;
        }
        boolean bl = finished = this.currentStep >= this.steps.size();
        if (finished) {
            this.finishAnimation();
        }
        return finished;
    }

    private void finishAnimation() {
        this.door.setOpen(this.opening);
        GarageDoorSaveData.get(this.level).setDirty();
    }
}
