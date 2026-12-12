package ro.solarstudios.flowcity.fvehicle.client.audio;

import ro.solarstudios.flowcity.fvehicle.entity.vehentity.PoweredVehicleEntity;
import java.lang.ref.WeakReference;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(value=Dist.CLIENT)
public class MovingSoundSiren
extends AbstractTickableSoundInstance {
    private final WeakReference<PoweredVehicleEntity> vehicleRef;

    public MovingSoundSiren(PoweredVehicleEntity vehicle) {
        super(vehicle.getSirenSound(), SoundSource.NEUTRAL, SoundInstance.createUnseededRandom());
        this.vehicleRef = new WeakReference<PoweredVehicleEntity>(vehicle);
        this.looping = true;
        this.delay = 0;
        this.volume = 0.001f;
        this.pitch = 1.0f;
    }

    public void tick() {
        PoweredVehicleEntity vehicle = (PoweredVehicleEntity)this.vehicleRef.get();
        if (vehicle == null || Minecraft.getInstance().player == null) {
            this.stop();
            return;
        }
        if (vehicle.isAlive() && vehicle.getSiren()) {
            this.volume = 1.0f;
            LocalPlayer localPlayer = Minecraft.getInstance().player;
            this.x = (float)(vehicle.getX() + (localPlayer.getX() - vehicle.getX()) * 0.65);
            this.y = (float)(vehicle.getY() + (localPlayer.getY() - vehicle.getY()) * 0.65);
            this.z = (float)(vehicle.getZ() + (localPlayer.getZ() - vehicle.getZ()) * 0.65);
            return;
        }
        this.stop();
    }
}
