package ro.solarstudios.flowcity.egk.jobs.farmer.logic;

import net.minecraft.core.BlockPos;

public class FarmerLand {
    private final String name;
    private final String world;
    private final int x1;
    private final int y1;
    private final int z1;
    private final int x2;
    private final int y2;
    private final int z2;

    public FarmerLand(String name, String world, int x1, int y1, int z1, int x2, int y2, int z2) {
        this.name = name;
        this.world = world;
        this.x1 = Math.min(x1, x2);
        this.y1 = Math.min(y1, y2);
        this.z1 = Math.min(z1, z2);
        this.x2 = Math.max(x1, x2);
        this.y2 = Math.max(y1, y2);
        this.z2 = Math.max(z1, z2);
    }

    public String getName() {
        return this.name;
    }

    public String getWorld() {
        return this.world;
    }

    public int getX1() {
        return this.x1;
    }

    public int getY1() {
        return this.y1;
    }

    public int getZ1() {
        return this.z1;
    }

    public int getX2() {
        return this.x2;
    }

    public int getY2() {
        return this.y2;
    }

    public int getZ2() {
        return this.z2;
    }

    public boolean contains(String worldName, BlockPos pos) {
        if (!this.world.equals(worldName)) {
            return false;
        }
        int px = pos.getX();
        int py = pos.getY();
        int pz = pos.getZ();
        return px >= this.x1 && px <= this.x2 && py >= this.y1 - 16 && py <= this.y2 + 16 && pz >= this.z1 && pz <= this.z2;
    }

    public double getDistance(String worldName, BlockPos pos) {
        if (!this.world.equals(worldName)) {
            return Double.MAX_VALUE;
        }
        int px = pos.getX();
        int py = pos.getY();
        int pz = pos.getZ();
        int cx = Math.max(this.x1, Math.min(px, this.x2));
        int cy = Math.max(this.y1, Math.min(py, this.y2));
        int cz = Math.max(this.z1, Math.min(pz, this.z2));
        double dx = px - cx;
        double dy = py - cy;
        double dz = pz - cz;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }
}
