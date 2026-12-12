package ro.solarstudios.flowcity.fvehicle.entity.vehicle.ecars;

import ro.solarstudios.flowcity.fvehicle.entity.vehentity.ArticulatedVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.ArticulatedVehicleSpec;
import ro.solarstudios.flowcity.fvehicle.init.ModSounds;
import ro.solarstudios.flowcity.fvehicle.util.CommonUtils;
import ro.solarstudios.flowcity.fvehicle.compat.FactionGarageManager;
import ro.solarstudios.flowcity.fvehicle.compat.GarageManager;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializer;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.MinecraftServer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import ro.solarstudios.flowcity.fvehicle.compat.VehicleData;

public class Dacia_1310_v2_Entity
extends ArticulatedVehicleEntity {
    public static final int DEFAULT_COLOR = 7772588;
    public static final float DOOR_FL_HINGE_X = -10.55f;
    public static final float DOOR_FL_HINGE_Z = 9.4f;
    public static final float DOOR_FR_HINGE_X = 10.55f;
    public static final float DOOR_FR_HINGE_Z = 9.4f;
    public static final float DOOR_RL_HINGE_X = -10.55f;
    public static final float DOOR_RL_HINGE_Z = -2.35f;
    public static final float DOOR_RR_HINGE_X = 10.55f;
    public static final float DOOR_RR_HINGE_Z = -2.35f;
    public static final float HOOD_HINGE_Y = 9.05f;
    public static final float HOOD_HINGE_Z = 10.2f;
    public static final float TRUNK_HINGE_Y = 9.05f;
    public static final float TRUNK_HINGE_Z = -19.2f;
    public static final float DOOR_OPEN_MAX_DEG = 66.0f;
    public static final float HOOD_OPEN_MAX_DEG = 52.0f;
    public static final float TRUNK_OPEN_MAX_DEG = 58.0f;
    public static final float WINDOW_DOWN_MAX_UNITS = 7.03f;
    public static final float AUTO_CLOSE_SPEED_THRESHOLD = 15.0f;
    private static final double SPEC_BODY_SCALE = 1.25;
    private static final double SPEC_WHEEL_OFFSET = 5.2;
    public static final ArticulatedVehicleSpec SPEC = Dacia_1310_v2_Entity.buildSpec();
    private static final EntityDataAccessor<Boolean> HAS_ROOF_RACK = SynchedEntityData.defineId(Dacia_1310_v2_Entity.class, (EntityDataSerializer)EntityDataSerializers.BOOLEAN);
    private float prevTreeRollDeg;
    private float treeRollDeg;
    private float treeRollVel;
    private float prevTreePitchDeg;
    private float treePitchDeg;
    private float treePitchVel;

    private static ArticulatedVehicleSpec buildSpec() {
        ArticulatedVehicleSpec.Builder b = ArticulatedVehicleSpec.builder("[Dacia 1310]", 1.25, 5.2).autoCloseSpeedThreshold(15.0f).windowDownMaxUnits(7.03f).softSuspension(true).customStandardWheels(true);
        b.addDoor(new ArticulatedVehicleSpec.DoorSpec(0, 0, true, -10.55f, 9.4f, 66.0f, -9.86, 9.02, b.geoBox(-10.9, 0.7, -1.9, -9.38, 16.6, 9.35), b.geoBox(-9.36, 6.68, 3.95, -8.62, 7.5, 5.6), b.geoBox(-9.36, 5.05, 2.3, -8.5, 6.66, 5.45), List.of(b.geoBox(-8.7, -0.1, -2.6, -2.0, 2.7, 3.3), b.geoBox(-8.55, 2.25, -4.35, -2.15, 11.75, -0.8))));
        b.addDoor(new ArticulatedVehicleSpec.DoorSpec(1, 1, false, 10.55f, 9.4f, 66.0f, 9.86, 9.02, b.geoBox(9.38, 0.7, -1.9, 10.9, 16.6, 9.35), b.geoBox(8.62, 6.68, 3.95, 9.36, 7.5, 5.6), b.geoBox(8.5, 5.05, 2.3, 9.36, 6.66, 5.45), List.of(b.geoBox(2.0, -0.1, -2.6, 8.7, 2.7, 3.3), b.geoBox(2.15, 2.25, -4.35, 8.55, 11.75, -0.8))));
        b.addDoor(new ArticulatedVehicleSpec.DoorSpec(2, 2, true, -10.55f, -2.35f, 66.0f, -9.86, 9.02, b.geoBox(-10.9, 0.7, -13.5, -9.38, 16.6, -2.4), b.geoBox(-9.36, 6.68, -5.9, -8.62, 7.5, -4.25), b.geoBox(-9.36, 5.05, -7.5, -8.5, 6.66, -4.4), List.of(b.geoBox(-8.9, -0.1, -11.1, -0.05, 2.85, -5.5), b.geoBox(-8.9, 2.4, -13.65, -0.05, 8.95, -9.9))));
        b.addDoor(new ArticulatedVehicleSpec.DoorSpec(3, 3, false, 10.55f, -2.35f, 66.0f, 9.86, 9.02, b.geoBox(9.38, 0.7, -13.5, 10.9, 16.6, -2.4), b.geoBox(8.62, 6.68, -5.9, 9.36, 7.5, -4.25), b.geoBox(8.5, 5.05, -7.5, 9.36, 6.66, -4.4), List.of(b.geoBox(0.05, -0.1, -11.1, 8.9, 2.85, -5.5), b.geoBox(0.05, 2.4, -13.65, 8.9, 8.95, -9.9))));
        b.hood(new ArticulatedVehicleSpec.HingedPanelSpec(9.05f, 10.2f, 52.0f, false, b.geoBox(-9.2, 7.35, 10.2, 9.2, 9.65, 27.15)), b.geoBox(-5.2, 0.8, 11.5, 5.2, 7.6, 24.4), b.geoBox(5.3, 3.0, 14.0, 8.2, 7.2, 22.8), b.geoBox(-9.15, 4.2, 6.65, -7.65, 5.2, 7.8), new Vec3(0.0, 0.85, 1.35), new Vec3(0.508, 0.441, -2.234));
        b.trunk(new ArticulatedVehicleSpec.HingedPanelSpec(9.05f, -19.2f, 58.0f, true, b.geoBox(-9.2, 5.87, -28.18, 9.2, 9.25, -19.15)), b.geoBox(-8.9, 2.5, -27.2, 8.9, 8.4, -14.4));
        b.hasWindows(true);
        b.roofRack(b.geoBox(-9.1, 16.5, -12.6, 9.1, 19.75, 2.5));
        b.steeringWheelBox(b.geoBox(-7.1, 5.65, 4.65, -3.5, 8.95, 6.25));
        b.interiorLights(new ArticulatedVehicleSpec.InteriorLightsSpec(b.geoBox(-1.68, 7.04, 5.82, -0.58, 7.66, 6.36), b.geoBox(-0.54, 7.04, 5.82, 0.54, 7.66, 6.36), b.geoBox(0.58, 7.04, 5.82, 1.68, 7.66, 6.36), b.geoBox(-1.68, 6.32, 5.78, -0.14, 6.96, 6.32), b.geoBox(0.14, 6.32, 5.78, 1.68, 6.96, 6.32)));
        b.interiorCabinBox(b.geoBox(-10.0, 0.0, -14.0, 10.0, 17.0, 9.0));
        int i = 0;
        while (i < 4) {
            b.wheelZone(Dacia_1310_v2_Entity.getLocalWheelCenter(i), Dacia_1310_v2_Entity.getLocalWheelAabb(i));
            ++i;
        }
        return b.build();
    }

    public Dacia_1310_v2_Entity(EntityType<? extends Dacia_1310_v2_Entity> type, Level worldIn) {
        super(type, worldIn);
        this.setAccelerationSpeed(1.18f);
        this.setMaxSpeed(60.0f);
        this.setFuelCapacity(26000.0f);
        this.setMaxTurnAngle(28);
        this.setColor(7772588);
    }

    @Override
    public ArticulatedVehicleSpec getArticulatedSpec() {
        return SPEC;
    }

    @Override
    protected String getMissingEngineReminder() {
        return "[Dacia 1310] Lipseste motorul! Deschide capota si monteaza un motor Large Motor.";
    }

    @Override
    public void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(HAS_ROOF_RACK, false);
    }

    @Override
    public boolean supportsEditInventory() {
        return false;
    }

    @Override
    public SoundEvent getEngineSound() {
        return (SoundEvent)ModSounds.SPORT_MOTOR.get();
    }

    @Override
    public float getMinEnginePitch() {
        return 0.76f;
    }

    @Override
    public float getMaxEnginePitch() {
        return 1.52f;
    }

    @Override
    public boolean canBeColored() {
        return true;
    }

    @Override
    public boolean canMountTrailer() {
        return false;
    }

    @Override
    public boolean hasTrunk() {
        return true;
    }

    @Override
    public int getTrunkRows() {
        return this.hasRoofRack() ? 4 : 3;
    }

    public boolean hasRoofRack() {
        return (Boolean)this.entityData.get(HAS_ROOF_RACK);
    }

    public void setHasRoofRack(boolean hasRoofRack) {
        boolean changed = this.hasRoofRack() != hasRoofRack;
        this.entityData.set(HAS_ROOF_RACK, hasRoofRack);
        if (changed && !this.level().isClientSide() && this.trunkInventory != null) {
            this.initTrunkInventory();
        }
    }

    public float getMirrorTreeRollDegrees(float partialTicks) {
        return Mth.lerp((float)partialTicks, (float)this.prevTreeRollDeg, (float)this.treeRollDeg);
    }

    public float getMirrorTreePitchDegrees(float partialTicks) {
        return Mth.lerp((float)partialTicks, (float)this.prevTreePitchDeg, (float)this.treePitchDeg);
    }

    @Override
    public void tick() {
        super.tick();
        float speedNorm = Mth.clamp((float)(this.currentSpeed / Math.max(1.0f, this.getMaxSpeed())), (float)-1.0f, (float)1.2f);
        float steerNorm = Mth.clamp((float)(this.turnAngle / 45.0f), (float)-1.0f, (float)1.0f);
        float deltaSpeed = this.lastSpeedDelta;
        this.prevTreeRollDeg = this.treeRollDeg;
        this.prevTreePitchDeg = this.treePitchDeg;
        float latImpulse = steerNorm * speedNorm * 6.5f;
        float longImpulse = -deltaSpeed * 2.8f;
        this.treeRollVel = (this.treeRollVel + (latImpulse - this.treeRollDeg) * 0.22f) * 0.78f;
        this.treePitchVel = (this.treePitchVel + (longImpulse - this.treePitchDeg) * 0.22f) * 0.78f;
        this.treeRollDeg = Mth.clamp((float)(this.treeRollDeg + this.treeRollVel), (float)-24.0f, (float)24.0f);
        this.treePitchDeg = Mth.clamp((float)(this.treePitchDeg + this.treePitchVel), (float)-20.0f, (float)20.0f);
    }

    public boolean hasItemsInRoofRackRow() {
        if (this.trunkInventory == null || this.trunkInventory.getContainerSize() <= 27) {
            return false;
        }
        int slot = 27;
        while (slot < this.trunkInventory.getContainerSize()) {
            if (!this.trunkInventory.getItem(slot).isEmpty()) {
                return true;
            }
            ++slot;
        }
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag compound) {
        boolean hasPerWheelStacks;
        if (compound.contains("HasRoofRack", 1)) {
            this.entityData.set(HAS_ROOF_RACK, compound.getBoolean("HasRoofRack"));
        }
        if (compound.contains("DaciaPanelMask", 1)) {
            this.setPanelMask(compound.getByte("DaciaPanelMask"));
        }
        if (compound.contains("DaciaWindowMask", 1)) {
            this.setWindowMask(compound.getByte("DaciaWindowMask"));
        }
        if (compound.contains("DaciaLightFlags", 1)) {
            this.setLightFlags((byte)(compound.getByte("DaciaLightFlags") & 0x3B));
        }
        super.readAdditionalSaveData(compound);
        boolean bl = hasPerWheelStacks = compound.getBoolean("DaciaHasPerWheelStacks") || compound.contains("DaciaWheelStack0", 10) || compound.contains("DaciaWheelStack1", 10) || compound.contains("DaciaWheelStack2", 10) || compound.contains("DaciaWheelStack3", 10);
        if (!compound.contains("RoadWheelSlots", 10) && hasPerWheelStacks) {
            for (int i = 0; i < 4; ++i) {
                ItemStack slotWheel = CommonUtils.readItemStackFromTag(compound, "DaciaWheelStack" + i);
                this.setWheelStack(i, slotWheel);
            }
        }
        if (!compound.contains("RoadWheelSlots", 10) && compound.contains("DaciaWheelDamageMask", 1)) {
            this.setWheelDamageMask(compound.getByte("DaciaWheelDamageMask"));
        }
        this.refreshCargoFillLevel();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag compound) {
        compound.putBoolean("HasRoofRack", this.hasRoofRack());
        compound.putByte("DaciaPanelMask", this.getPanelMask());
        compound.putByte("DaciaWindowMask", this.getWindowMask());
        compound.putByte("DaciaLightFlags", (byte)(this.getLightFlags() & 0x3B));
        super.addAdditionalSaveData(compound);
    }

    @Override
    public void syncTrunkToGarage() {
        block7: {
            super.syncTrunkToGarage();
            if (this.level().isClientSide()) {
                return;
            }
            if (this.getPersistentData().getBoolean("IsJobVehicle") || this.getPersistentData().getBoolean("IsFarmerMachinery") || this.getPersistentData().getBoolean("IsTestDrive")) {
                return;
            }
            try {
                String faction;
                boolean roofRack = this.hasRoofRack();
                UUID garageOwner = this.getPersistentData().hasUUID("GarageOwner") ? this.getPersistentData().getUUID("GarageOwner") : this.getOwner();
                UUID garageId = this.getPersistentData().hasUUID("GarageId") ? this.getPersistentData().getUUID("GarageId") : null;
                String string = faction = this.getPersistentData().contains("FactionOwner") ? this.getPersistentData().getString("FactionOwner") : null;
                if (garageId == null || this.getServer() == null) break block7;
                if (faction != null && !faction.isEmpty()) {
                    var list = FactionGarageManager.getFactionVehicles((String)faction);
                    for (VehicleData vd : (Iterable<VehicleData>)(Iterable)list) {
                        if (!vd.getGarageId().equals(garageId) || vd.getVehicleTag() == null) continue;
                        vd.getVehicleTag().putBoolean("HasRoofRack", roofRack);
                        FactionGarageManager.save();
                        break block7;
                    }
                    break block7;
                }
                if (garageOwner != null) {
                    GarageManager.executeWithGarage((MinecraftServer)this.getServer(), (UUID)garageOwner, garage -> {
                        VehicleData vd = garage.getVehicle(garageId);
                        if (vd != null && vd.getVehicleTag() != null) {
                            vd.getVehicleTag().putBoolean("HasRoofRack", roofRack);
                        }
                    });
                }
            }
            catch (Throwable throwable) {
                // empty catch block
            }
        }
    }

    public byte getWheelDamageMask() {
        int mask = 0;
        int i = 0;
        while (i < 4) {
            mask |= this.getWheelDamageState(i) << 2 * i;
            ++i;
        }
        return (byte)mask;
    }

    public void setWheelDamageMask(byte mask) {
        int i = 0;
        while (i < 4) {
            this.setWheelDamageState(i, mask >> 2 * i & 3);
            ++i;
        }
        return;
    }

    public static Vec3 getLocalWheelCenter(int wheelIndex) {
        double signX = wheelIndex % 2 == 0 ? 1.0 : -1.0;
        double x = signX * 1.25 * 9.1 * 0.0625;
        double y = 0.40625;
        double z = wheelIndex < 2 ? 1.3125 : -1.296875;
        return new Vec3(x, y, z);
    }

    public static AABB getLocalWheelAabb(int wheelIndex) {
        boolean isLeft = wheelIndex % 2 == 0;
        boolean isFront = wheelIndex < 2;
        double minXAbs = 0.52734375;
        double maxXAbs = 0.89453125;
        double minX = isLeft ? minXAbs : -maxXAbs;
        double maxX = isLeft ? maxXAbs : -minXAbs;
        double minY = -0.007812499999999972;
        double maxY = 0.82421875;
        double minZ = isFront ? 0.890625 : -1.71875;
        double maxZ = isFront ? 1.734375 : -0.875;
        return new AABB(minX, minY, minZ, maxX, maxY, maxZ);
    }

    public static Vec3 worldToLocal(Vec3 entityPos, float yRotDeg, Vec3 worldPoint) {
        double dx = worldPoint.x - entityPos.x;
        double dy = worldPoint.y - entityPos.y;
        double dz = worldPoint.z - entityPos.z;
        double rad = Math.toRadians(-yRotDeg);
        double cos = Math.cos(rad);
        double sin = Math.sin(rad);
        double lx = cos * dx - sin * dz;
        double lz = sin * dx + cos * dz;
        return new Vec3(lx, dy, lz);
    }

    public static int raycastWheelIndex(Vec3 entityPos, float yRotDeg, Vec3 worldStart, Vec3 worldEnd) {
        Vec3 localStart = Dacia_1310_v2_Entity.worldToLocal(entityPos, yRotDeg, worldStart);
        Vec3 localEnd = Dacia_1310_v2_Entity.worldToLocal(entityPos, yRotDeg, worldEnd);
        int bestWheel = -1;
        double bestDistSq = Double.MAX_VALUE;
        int i = 0;
        while (i < 4) {
            double d2;
            AABB box = Dacia_1310_v2_Entity.getLocalWheelAabb(i);
            Optional<Vec3> hit = box.clip(localStart, localEnd);
            if (hit.isEmpty() && box.contains(localStart)) {
                hit = Optional.of(localStart);
            }
            if (hit.isPresent() && (d2 = ((Vec3)hit.get()).distanceToSqr(localStart)) < bestDistSq) {
                bestDistSq = d2;
                bestWheel = i;
            }
            ++i;
        }
        return bestWheel;
    }
}
