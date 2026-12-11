package ro.solarstudios.flowcity.egk.core.init;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Sunetele EGK (fermoarul ghiozdanului). */
public final class ModSounds {
    private ModSounds() {}

    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, "egk");
    public static final RegistryObject<SoundEvent> GHIOZDAN_OPEN = SOUND_EVENTS.register("ghiozdan.open", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("egk", "ghiozdan.open")));
    public static final RegistryObject<SoundEvent> GHIOZDAN_CLOSE = SOUND_EVENTS.register("ghiozdan.close", () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("egk", "ghiozdan.close")));

    public static void register(IEventBus bus) {
        SOUND_EVENTS.register(bus);
    }
}
