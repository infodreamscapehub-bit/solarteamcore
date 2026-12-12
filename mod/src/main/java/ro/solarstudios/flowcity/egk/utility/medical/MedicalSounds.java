package ro.solarstudios.flowcity.egk.utility.medical;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Sunetele defibrilatorului (in EGK veneau din pachetul taserului). */
public final class MedicalSounds {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, "eutility");
    public static final RegistryObject<SoundEvent> TASER_SHOCK = reg("taser_shock");
    public static final RegistryObject<SoundEvent> CHARGER_CONNECT = reg("charger_connect");
    public static final RegistryObject<SoundEvent> CHARGER_DISCONNECT = reg("charger_disconnect");

    private MedicalSounds() {}

    private static RegistryObject<SoundEvent> reg(String id) {
        return SOUND_EVENTS.register(id, () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("eutility", id)));
    }
}
