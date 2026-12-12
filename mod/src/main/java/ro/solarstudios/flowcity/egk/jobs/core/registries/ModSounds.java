package ro.solarstudios.flowcity.egk.jobs.core.registries;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.RegistryObject;

public class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create((IForgeRegistry)ForgeRegistries.SOUND_EVENTS, (String)"ejobs");
    public static final RegistryObject<SoundEvent> GARBAGEBIN_OPEN = SOUND_EVENTS.register("garbagebin_open", () -> SoundEvent.createVariableRangeEvent((ResourceLocation)new ResourceLocation("ejobs", "garbagebin_open")));
    public static final RegistryObject<SoundEvent> GARBAGEBIN_CLOSE = SOUND_EVENTS.register("garbagebin_close", () -> SoundEvent.createVariableRangeEvent((ResourceLocation)new ResourceLocation("ejobs", "garbagebin_close")));

    public static void register(IEventBus eventBus) {
        SOUND_EVENTS.register(eventBus);
    }
}
