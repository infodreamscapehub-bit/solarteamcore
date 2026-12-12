package ro.solarstudios.flowcity.fvehicle.client.audio;

import ro.solarstudios.flowcity.fvehicle.audio.SportExhaustProfile;
import ro.solarstudios.flowcity.fvehicle.client.audio.SportExhaustController;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.PoweredVehicleEntity;
import java.lang.ref.WeakReference;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(value=Dist.CLIENT)
public final class SportExhaustLayerSound
extends AbstractTickableSoundInstance {
    private final WeakReference<PoweredVehicleEntity> vehicleRef;
    private final SportExhaustProfile profile;
    private final boolean riderMode;

    public SportExhaustLayerSound(PoweredVehicleEntity vehicle, SportExhaustProfile profile, SoundEvent soundEvent, boolean riderMode) {
        super(soundEvent, SoundSource.NEUTRAL, SoundInstance.createUnseededRandom());
        this.vehicleRef = new WeakReference<PoweredVehicleEntity>(vehicle);
        this.profile = profile;
        this.riderMode = riderMode;
        this.looping = true;
        this.delay = 0;
        this.volume = 0.0f;
        this.pitch = 1.0f;
        if (riderMode) {
            this.attenuation = SoundInstance.Attenuation.NONE;
            this.relative = true;
            this.x = 0.0;
            this.y = 0.0;
            this.z = 0.0;
        } else {
            this.attenuation = SoundInstance.Attenuation.LINEAR;
            this.relative = false;
            this.updateTailpipePosition(vehicle);
        }
    }

    public boolean isRiderMode() {
        return this.riderMode;
    }

    public void applyState(float targetVolume, float targetPitch) {
        this.volume = targetVolume;
        this.pitch = targetPitch;
    }

    public void stopNow() {
        this.stop();
    }

    public boolean canStartSilent() {
        return true;
    }

    public void tick() {
        PoweredVehicleEntity vehicle = (PoweredVehicleEntity)this.vehicleRef.get();
        if (vehicle == null || !vehicle.isAlive() || vehicle.isRemoved()) {
            this.stop();
            return;
        }
        if (!this.riderMode) {
            this.updateTailpipePosition(vehicle);
        }
    }

    private void updateTailpipePosition(PoweredVehicleEntity vehicle) {
        Vec3 worldPos = SportExhaustController.computeTailpipeWorldPosition(vehicle, this.profile);
        this.x = worldPos.x;
        this.y = worldPos.y;
        this.z = worldPos.z;
    }
}
