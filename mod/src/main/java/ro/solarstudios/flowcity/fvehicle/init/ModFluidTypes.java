package ro.solarstudios.flowcity.fvehicle.init;

import ro.solarstudios.flowcity.fvehicle.fluid.SimpleFluidType;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraftforge.common.SoundActions;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModFluidTypes {
    public static final DeferredRegister<FluidType> REGISTER = DeferredRegister.create((ResourceKey)ForgeRegistries.Keys.FLUID_TYPES, (String)"fvehicle");
    public static final RegistryObject<FluidType> FUELIUM = REGISTER.register("fuelium", () -> new SimpleFluidType(FluidType.Properties.create().density(900).viscosity(900).sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL).sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_EMPTY), new ResourceLocation("fvehicle", "block/fuelium_still"), new ResourceLocation("fvehicle", "block/fuelium_flowing")));
    public static final RegistryObject<FluidType> ENDER_SAP = REGISTER.register("ender_sap", () -> new SimpleFluidType(FluidType.Properties.create().viscosity(3000).sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL).sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_EMPTY), new ResourceLocation("fvehicle", "block/blaze_juice_still"), new ResourceLocation("fvehicle", "block/blaze_juice_flowing")));
    public static final RegistryObject<FluidType> BLAZE_JUICE = REGISTER.register("blaze_juice", () -> new SimpleFluidType(FluidType.Properties.create().viscosity(800).sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL).sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_EMPTY), new ResourceLocation("fvehicle", "block/ender_sap_still"), new ResourceLocation("fvehicle", "block/ender_sap_flowing")));
}
