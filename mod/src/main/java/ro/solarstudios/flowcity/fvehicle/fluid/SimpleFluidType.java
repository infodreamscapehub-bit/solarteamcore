package ro.solarstudios.flowcity.fvehicle.fluid;

import java.util.function.Consumer;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.fluids.FluidType;

public class SimpleFluidType
extends FluidType {
    private final ResourceLocation still;
    private final ResourceLocation flowing;

    public SimpleFluidType(FluidType.Properties properties, ResourceLocation still, ResourceLocation flowing) {
        super(properties);
        this.still = still;
        this.flowing = flowing;
    }

    public void initializeClient(Consumer<IClientFluidTypeExtensions> consumer) {
        consumer.accept(new IClientFluidTypeExtensions(){

            public ResourceLocation getStillTexture() {
                return SimpleFluidType.this.still;
            }

            public ResourceLocation getFlowingTexture() {
                return SimpleFluidType.this.flowing;
            }
        });
    }
}
