package ro.solarstudios.flowcity.fvehicle.flowcars;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.LandVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.init.ModSounds;

/** O masina FlowCity (RYL sau pachetul FlowCity) pe fVehicle; datele vin din {@link FlowCars}. */
public class FlowCarEntity extends LandVehicleEntity {
    private final FlowCars.Spec spec;

    public FlowCarEntity(EntityType<? extends FlowCarEntity> type, Level level) {
        super(type, level);
        var key = ForgeRegistries.ENTITY_TYPES.getKey(type);
        FlowCars.Spec s = key == null ? null : FlowCars.get(key.getPath());
        this.spec = s;
        float power = s != null ? s.power : 18.0f;
        // aceeasi scara ca la masinile EGK (Duster: 1.4 acceleratie, ~61 viteza maxima)
        this.setAccelerationSpeed(Math.max(0.9f, 0.6f + power / 30.0f));
        this.setMaxSpeed(power * 2.6f);
        this.setFuelCapacity(s != null ? s.tank : 25000.0f);
    }

    public FlowCars.Spec getSpec() {
        return this.spec;
    }

    @Override
    public SoundEvent getEngineSound() {
        return this.spec != null && this.spec.power >= 22.0f ? (SoundEvent)ModSounds.SPORT_MOTOR.get() : (SoundEvent)ModSounds.ENTITY_SPEED_BOAT_ENGINE.get();
    }

    @Override
    public float getMinEnginePitch() {
        return 0.8f;
    }

    @Override
    public float getMaxEnginePitch() {
        return 1.6f;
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
    public int getTrunkRows() {
        return 3;
    }

    @Override
    public SoundEvent getSirenSound() {
        if (this.spec == null || !this.spec.siren) {
            return null;
        }
        // ambulanta FlowCity are sirena ei (wail), restul masinilor de interventie folosesc sirena standard
        return "ambulance".equals(this.spec.id) ? (SoundEvent)ModSounds.ENTITY_SIRENA_AMBULANTA.get() : (SoundEvent)ModSounds.ENTITY_SIRENA_MONO.get();
    }
}
