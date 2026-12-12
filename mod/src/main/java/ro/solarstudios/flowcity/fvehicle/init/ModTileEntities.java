package ro.solarstudios.flowcity.fvehicle.init;

import ro.solarstudios.flowcity.fvehicle.init.ModBlocks;
import ro.solarstudios.flowcity.fvehicle.tileentity.BoostTileEntity;
import ro.solarstudios.flowcity.fvehicle.tileentity.EgkMotorsportSignBlockEntity;
import ro.solarstudios.flowcity.fvehicle.tileentity.FluidExtractorTileEntity;
import ro.solarstudios.flowcity.fvehicle.tileentity.FluidMixerTileEntity;
import ro.solarstudios.flowcity.fvehicle.tileentity.FuelDrumTileEntity;
import ro.solarstudios.flowcity.fvehicle.tileentity.GasPumpTankTileEntity;
import ro.solarstudios.flowcity.fvehicle.tileentity.GasPumpTileEntity;
import ro.solarstudios.flowcity.fvehicle.tileentity.IndustrialFuelDrumTileEntity;
import ro.solarstudios.flowcity.fvehicle.tileentity.JackTileEntity;
import ro.solarstudios.flowcity.fvehicle.tileentity.PipeTileEntity;
import ro.solarstudios.flowcity.fvehicle.tileentity.PumpTileEntity;
import ro.solarstudios.flowcity.fvehicle.tileentity.VehicleCrateTileEntity;
import ro.solarstudios.flowcity.fvehicle.tileentity.WorkstationTileEntity;
import java.util.function.Supplier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.RegistryObject;

public class ModTileEntities {
    public static final DeferredRegister<BlockEntityType<?>> REGISTER = DeferredRegister.create((IForgeRegistry)ForgeRegistries.BLOCK_ENTITY_TYPES, (String)"fvehicle");
    public static final RegistryObject<BlockEntityType<FluidExtractorTileEntity>> FLUID_EXTRACTOR = ModTileEntities.register("fluid_extractor", FluidExtractorTileEntity::new, () -> new Block[]{(Block)ModBlocks.FLUID_EXTRACTOR.get()});
    public static final RegistryObject<BlockEntityType<PipeTileEntity>> FLUID_PIPE = ModTileEntities.register("fluid_pipe", PipeTileEntity::new, () -> new Block[]{(Block)ModBlocks.FLUID_PIPE.get()});
    public static final RegistryObject<BlockEntityType<PumpTileEntity>> FLUID_PUMP = ModTileEntities.register("fluid_pump", PumpTileEntity::new, () -> new Block[]{(Block)ModBlocks.FLUID_PUMP.get()});
    public static final RegistryObject<BlockEntityType<FuelDrumTileEntity>> FUEL_DRUM = ModTileEntities.register("fuel_drum", FuelDrumTileEntity::new, () -> new Block[]{(Block)ModBlocks.FUEL_DRUM.get()});
    public static final RegistryObject<BlockEntityType<IndustrialFuelDrumTileEntity>> INDUSTRIAL_FUEL_DRUM = ModTileEntities.register("industrial_fuel_drum", IndustrialFuelDrumTileEntity::new, () -> new Block[]{(Block)ModBlocks.INDUSTRIAL_FUEL_DRUM.get()});
    public static final RegistryObject<BlockEntityType<FluidMixerTileEntity>> FLUID_MIXER = ModTileEntities.register("fluid_mixer", FluidMixerTileEntity::new, () -> new Block[]{(Block)ModBlocks.FLUID_MIXER.get()});
    public static final RegistryObject<BlockEntityType<VehicleCrateTileEntity>> VEHICLE_CRATE = ModTileEntities.register("vehicle_crate", VehicleCrateTileEntity::new, () -> new Block[]{(Block)ModBlocks.VEHICLE_CRATE.get()});
    public static final RegistryObject<BlockEntityType<WorkstationTileEntity>> WORKSTATION = ModTileEntities.register("workstation", WorkstationTileEntity::new, () -> new Block[]{(Block)ModBlocks.WORKSTATION.get()});
    public static final RegistryObject<BlockEntityType<JackTileEntity>> JACK = ModTileEntities.register("jack", JackTileEntity::new, () -> new Block[]{(Block)ModBlocks.JACK.get()});
    public static final RegistryObject<BlockEntityType<BoostTileEntity>> BOOST = ModTileEntities.register("boost", BoostTileEntity::new, () -> new Block[0]);
    public static final RegistryObject<BlockEntityType<GasPumpTileEntity>> GAS_PUMP = ModTileEntities.register("gas_pump", GasPumpTileEntity::new, () -> new Block[]{(Block)ModBlocks.GAS_PUMP.get()});
    public static final RegistryObject<BlockEntityType<GasPumpTankTileEntity>> GAS_PUMP_TANK = ModTileEntities.register("gas_pump_tank", GasPumpTankTileEntity::new, () -> new Block[]{(Block)ModBlocks.GAS_PUMP.get()});
    public static final RegistryObject<BlockEntityType<EgkMotorsportSignBlockEntity>> EGK_MOTORSPORT_SIGN = ModTileEntities.register("egk_motorsport_sign", EgkMotorsportSignBlockEntity::new, () -> new Block[]{(Block)ModBlocks.EGK_MOTORSPORT_SIGN.get()});

    private static <T extends BlockEntity> RegistryObject<BlockEntityType<T>> register(String id, BlockEntityType.BlockEntitySupplier<T> factoryIn, Supplier<Block[]> validBlocksSupplier) {
        return REGISTER.register(id, () -> BlockEntityType.Builder.of((BlockEntityType.BlockEntitySupplier)factoryIn, (Block[])((Block[])validBlocksSupplier.get())).build(null));
    }
}
