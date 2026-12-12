package ro.solarstudios.flowcity.fvehicle.entity;

import ro.solarstudios.flowcity.fvehicle.entity.IEngineType;
import net.minecraft.resources.ResourceLocation;

public enum EngineType implements IEngineType
{
    NONE(new ResourceLocation("fvehicle", "none")),
    SMALL_MOTOR(new ResourceLocation("fvehicle", "small_motor")),
    LARGE_MOTOR(new ResourceLocation("fvehicle", "large_motor")),
    ELECTRIC_MOTOR(new ResourceLocation("fvehicle", "electric_motor"));

    private final ResourceLocation id;

    private EngineType(ResourceLocation id) {
        this.id = id;
    }

    @Override
    public ResourceLocation getId() {
        return this.id;
    }
}
