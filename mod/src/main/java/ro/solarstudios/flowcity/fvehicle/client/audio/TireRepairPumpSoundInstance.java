package ro.solarstudios.flowcity.fvehicle.client.audio;

import ro.solarstudios.flowcity.fvehicle.entity.TireRepairKitEntity;
import ro.solarstudios.flowcity.fvehicle.init.ModSounds;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

public class TireRepairPumpSoundInstance
extends AbstractTickableSoundInstance {
    private final TireRepairKitEntity kit;

    public TireRepairPumpSoundInstance(TireRepairKitEntity kit) {
        super((SoundEvent)ModSounds.ITEM_TIRE_REPAIR_KIT_PUMP.get(), SoundSource.PLAYERS, SoundInstance.createUnseededRandom());
        this.kit = kit;
        this.looping = true;
        this.delay = 0;
        this.volume = 0.72f;
        this.pitch = 0.94f;
        this.x = kit.getX();
        this.y = kit.getY();
        this.z = kit.getZ();
    }

    public void tick() {
        if (this.kit.isAlive() && !this.kit.isRemoved() && this.kit.isInflating()) {
            this.x = this.kit.getX();
            this.y = this.kit.getY();
            this.z = this.kit.getZ();
            float progress = this.kit.getInflationProgress(1.0f);
            this.pitch = 0.94f + 0.22f * progress;
            return;
        }
        this.stop();
    }
}
