package ro.solarstudios.flowcity.fvehicle.util;

import ro.solarstudios.flowcity.fvehicle.block.VehicleCrateBlock;
import ro.solarstudios.flowcity.fvehicle.common.VehicleRegistry;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.VehicleEntity;
import java.util.function.BiFunction;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.Level;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class VehicleUtil {
    public static <T extends VehicleEntity> RegistryObject<EntityType<T>> createEntityType(DeferredRegister<EntityType<?>> deferredRegister, String name, BiFunction<EntityType<T>, Level, T> function, float width, float height) {
        return VehicleUtil.createEntityType(deferredRegister, name, function, width, height, true);
    }

    public static <T extends VehicleEntity> RegistryObject<EntityType<T>> createEntityType(DeferredRegister<EntityType<?>> deferredRegister, String name, BiFunction<EntityType<T>, Level, T> function, float width, float height, boolean includeCrate) {
        String modId = (String)ObfuscationReflectionHelper.getPrivateValue(DeferredRegister.class, deferredRegister, (String)"modid");
        ResourceLocation id = new ResourceLocation(modId, name);
        RegistryObject type = deferredRegister.register(name, () -> VehicleUtil.buildVehicleType(id, function, width, height));
        VehicleRegistry.registerVehicleType((RegistryObject<EntityType<? extends VehicleEntity>>)type);
        if (includeCrate) {
            VehicleCrateBlock.registerVehicle(id);
        }
        return type;
    }

    @Nullable
    public static <T extends VehicleEntity> RegistryObject<EntityType<T>> createModDependentEntityType(DeferredRegister<EntityType<?>> deferredRegister, String modId, String id, BiFunction<EntityType<T>, Level, T> function, float width, float height, boolean registerCrate) {
        if (ModList.get().isLoaded(modId)) {
            return VehicleUtil.createEntityType(deferredRegister, id, function, width, height, registerCrate);
        }
        return null;
    }

    private static <T extends Entity> EntityType<T> buildVehicleType(ResourceLocation id, BiFunction<EntityType<T>, Level, T> function, float width, float height) {
        return EntityType.Builder.of(function::apply, (MobCategory)MobCategory.MISC).sized(width, height).setTrackingRange(16).setUpdateInterval(1).fireImmune().setShouldReceiveVelocityUpdates(true).build(id.toString());
    }
}
