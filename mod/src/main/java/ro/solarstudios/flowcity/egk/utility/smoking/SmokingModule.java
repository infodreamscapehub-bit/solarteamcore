package ro.solarstudios.flowcity.egk.utility.smoking;

import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.world.item.Item;

/** Fumatul EGK nu e adus: nu exista muc de tigara de aruncat la cos. */
public final class SmokingModule {
    private SmokingModule() {}

    public static final Optional<Supplier<Item>> BUTT_OPT = Optional.empty();
    public static final net.minecraftforge.registries.RegistryObject<Item> BUTT = net.minecraftforge.registries.RegistryObject.createOptional(new net.minecraft.resources.ResourceLocation("egk", "cigarette_butt"), net.minecraftforge.registries.ForgeRegistries.ITEMS.getRegistryKey(), "flowcitycore");
}
