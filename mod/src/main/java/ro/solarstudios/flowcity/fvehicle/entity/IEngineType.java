package ro.solarstudios.flowcity.fvehicle.entity;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

public interface IEngineType {
    public ResourceLocation getId();

    public int hashCode();

    default public Component getEngineName() {
        return Component.translatable((String)(this.getId().getNamespace() + ".engine_type." + this.getId().getPath() + ".name"));
    }
}
