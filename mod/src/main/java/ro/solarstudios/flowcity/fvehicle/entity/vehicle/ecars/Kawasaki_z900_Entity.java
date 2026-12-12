package ro.solarstudios.flowcity.fvehicle.entity.vehicle.ecars;

import ro.solarstudios.flowcity.fvehicle.entity.vehentity.MotorcycleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.PoweredVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.init.ModSounds;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class Kawasaki_z900_Entity
extends MotorcycleEntity {
    public static final int DEFAULT_PAINT_R = 26;
    public static final int DEFAULT_PAINT_G = 146;
    public static final int DEFAULT_PAINT_B = 152;
    public static final int DEFAULT_COLOR = 1741464;
    public static final MotorcycleEntity.HandlingProfile HANDLING_PROFILE = new MotorcycleEntity.HandlingProfile(9, 40, 0.7f, 1.45f, 0.72f, 82.0f, 55.0f, 0.32f, 25.0f);

    public Kawasaki_z900_Entity(EntityType<? extends Kawasaki_z900_Entity> type, Level worldIn) {
        super(type, worldIn);
        this.setMaxSpeed(78.0f);
        this.setAccelerationSpeed(1.95f);
        this.setFuelCapacity(20000.0f);
        this.setFuelConsumption(0.35f);
        this.setMaxUpStep(1.0f);
        this.setColorRGB(26, 146, 152);
    }

    @Override
    protected MotorcycleEntity.HandlingProfile getHandlingProfile() {
        return HANDLING_PROFILE;
    }

    @Override
    public boolean supportsPaddockStands() {
        return true;
    }

    @Override
    public boolean supportsMountDismountAnimation() {
        return true;
    }

    @Override
    public SoundEvent getEngineSound() {
        return (SoundEvent)ModSounds.SPORT_MOTOR.get();
    }

    @Override
    public float getMinEnginePitch() {
        return 0.95f;
    }

    @Override
    public float getMaxEnginePitch() {
        return 1.85f;
    }

    @Override
    public boolean shouldShowEngineSmoke() {
        return true;
    }

    @Override
    public Vec3 getEngineSmokePosition() {
        return new Vec3(-0.222, 0.35, -0.87);
    }

    @Override
    public boolean canBeColored() {
        return true;
    }

    @Override
    public boolean shouldRenderEngine() {
        return false;
    }

    @Override
    public PoweredVehicleEntity.FuelPortType getFuelPortType() {
        return PoweredVehicleEntity.FuelPortType.SMALL;
    }

    @Override
    public boolean isLockable() {
        return true;
    }

    @Override
    public int getTrunkRows() {
        return 1;
    }

    @Override
    public boolean canMountTrailer() {
        return false;
    }
}
