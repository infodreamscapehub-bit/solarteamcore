package ro.solarstudios.flowcity.client.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

/** Sunetele FlowCity (tonuri de notificare in stil telefon): notify, message, money, alert. Redate local, fara pozitie. */
public final class FlowSounds {
    private FlowSounds() {}

    /** Multiplicator global de volum (setat din telefon > Setari). */
    public static float volume = 1.0F;

    public static void play(String name, float vol) {
        play(name, vol, 1.0F);
    }

    /** Ca play(name, vol), dar cu inaltime (pitch 0.5..2): din cele cateva sunete se obtin tonuri diferite pe categorii. */
    public static void play(String name, float vol, float pitch) {
        if (name == null || name.isEmpty() || "none".equals(name)) return;
        pitch = Math.max(0.5F, Math.min(2.0F, pitch));
        if (FlowSounds.volume <= 0.01F) return;
        vol *= FlowSounds.volume;
        Minecraft mc = Minecraft.getInstance();
        if (mc.getSoundManager() == null) return;
        mc.getSoundManager().play(new SimpleSoundInstance(new ResourceLocation("flowcitycore", name), SoundSource.MASTER,
            vol, pitch, RandomSource.create(), false, 0, SoundInstance.Attenuation.NONE, 0.0D, 0.0D, 0.0D, true));
    }
}
