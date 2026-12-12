package ro.solarstudios.flowcity.fvehicle.init;

import ro.solarstudios.flowcity.fvehicle.common.inventory.IStorage;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.PoweredVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.inventory.container.EditVehicleContainer;
import ro.solarstudios.flowcity.fvehicle.inventory.container.FluidExtractorContainer;
import ro.solarstudios.flowcity.fvehicle.inventory.container.FluidMixerContainer;
import ro.solarstudios.flowcity.fvehicle.inventory.container.GasPumpMenu;
import ro.solarstudios.flowcity.fvehicle.inventory.container.StorageContainer;
import ro.solarstudios.flowcity.fvehicle.inventory.container.WorkstationContainer;
import ro.solarstudios.flowcity.fvehicle.tileentity.FluidExtractorTileEntity;
import ro.solarstudios.flowcity.fvehicle.tileentity.FluidMixerTileEntity;
import ro.solarstudios.flowcity.fvehicle.tileentity.GasPumpTileEntity;
import ro.solarstudios.flowcity.fvehicle.tileentity.WorkstationTileEntity;
import net.minecraft.world.Container;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.RegistryObject;

public class ModContainers {
    public static final DeferredRegister<MenuType<?>> REGISTER = DeferredRegister.create((IForgeRegistry)ForgeRegistries.MENU_TYPES, (String)"fvehicle");
    public static final RegistryObject<MenuType<FluidExtractorContainer>> FLUID_EXTRACTOR = ModContainers.register("fluid_extractor", (windowId, playerInventory, data) -> {
        FluidExtractorTileEntity fluidExtractor = (FluidExtractorTileEntity)playerInventory.player.level().getBlockEntity(data.readBlockPos());
        return new FluidExtractorContainer(windowId, (Container)playerInventory, fluidExtractor);
    });
    public static final RegistryObject<MenuType<FluidMixerContainer>> FLUID_MIXER = ModContainers.register("fluid_mixer", (windowId, playerInventory, data) -> {
        FluidMixerTileEntity fluidMixer = (FluidMixerTileEntity)playerInventory.player.level().getBlockEntity(data.readBlockPos());
        return new FluidMixerContainer(windowId, playerInventory, fluidMixer);
    });
    public static final RegistryObject<MenuType<EditVehicleContainer>> EDIT_VEHICLE = ModContainers.register("edit_vehicle", (windowId, playerInventory, data) -> {
        PoweredVehicleEntity entity = (PoweredVehicleEntity)playerInventory.player.level().getEntity(data.readInt());
        return new EditVehicleContainer(windowId, (Container)entity.getVehicleInventory(), entity, playerInventory.player, playerInventory);
    });
    public static final RegistryObject<MenuType<WorkstationContainer>> WORKSTATION = ModContainers.register("workstation", (windowId, playerInventory, data) -> {
        WorkstationTileEntity workstation = (WorkstationTileEntity)playerInventory.player.level().getBlockEntity(data.readBlockPos());
        return new WorkstationContainer(windowId, (Container)playerInventory, workstation);
    });
    public static final RegistryObject<MenuType<StorageContainer>> STORAGE = ModContainers.register("storage", (windowId, playerInventory, data) -> {
        IStorage storage = (IStorage)playerInventory.player.level().getEntity(data.readVarInt());
        return new StorageContainer(windowId, (Container)playerInventory, storage, playerInventory.player);
    });
    public static final RegistryObject<MenuType<GasPumpMenu>> GAS_PUMP = ModContainers.register("gas_pump", (windowId, playerInventory, data) -> {
        GasPumpTileEntity gasPump = (GasPumpTileEntity)playerInventory.player.level().getBlockEntity(data.readBlockPos());
        return new GasPumpMenu(windowId, playerInventory, gasPump);
    });

    private static <T extends AbstractContainerMenu> RegistryObject<MenuType<T>> register(String id, net.minecraftforge.network.IContainerFactory<T> factory) {
        return REGISTER.register(id, () -> net.minecraftforge.common.extensions.IForgeMenuType.create(factory));
    }
}
