package ro.solarstudios.flowcity.fvehicle.client.audio;

import ro.solarstudios.flowcity.fvehicle.client.audio.TireRepairPumpSoundInstance;
import ro.solarstudios.flowcity.fvehicle.entity.TireRepairKitEntity;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(value=Dist.CLIENT)
public final class TireRepairKitClientHelper {
    private static final Map<Integer, TireRepairPumpSoundInstance> ACTIVE_SOUNDS = new ConcurrentHashMap<Integer, TireRepairPumpSoundInstance>();

    private TireRepairKitClientHelper() {
    }

    public static void ensurePumpSound(TireRepairKitEntity kit) {
        if (kit == null || !kit.isAlive() || !kit.isInflating()) {
            return;
        }
        int id = kit.getId();
        TireRepairPumpSoundInstance existing = ACTIVE_SOUNDS.get(id);
        Minecraft mc = Minecraft.getInstance();
        if (existing != null && !existing.isStopped() && mc.getSoundManager().isActive((SoundInstance)existing)) {
            return;
        }
        TireRepairPumpSoundInstance sound = new TireRepairPumpSoundInstance(kit);
        ACTIVE_SOUNDS.put(id, sound);
        mc.getSoundManager().play((SoundInstance)sound);
        ACTIVE_SOUNDS.entrySet().removeIf(entry -> (Integer)entry.getKey() != id && ((TireRepairPumpSoundInstance)((entry.getValue()))).isStopped());
    }
}
