package ro.solarstudios.flowcity.fvehicle.init;

import ro.solarstudios.flowcity.fvehicle.block.EgkMotorsportSignBlock;
import ro.solarstudios.flowcity.fvehicle.block.EgkMotorsportSignDummyBlock;
import ro.solarstudios.flowcity.fvehicle.block.FluidExtractorBlock;
import ro.solarstudios.flowcity.fvehicle.block.FluidMixerBlock;
import ro.solarstudios.flowcity.fvehicle.block.FluidPipeBlock;
import ro.solarstudios.flowcity.fvehicle.block.FluidPumpBlock;
import ro.solarstudios.flowcity.fvehicle.block.FuelDrumBlock;
import ro.solarstudios.flowcity.fvehicle.block.GasPumpBlock;
import ro.solarstudios.flowcity.fvehicle.block.HondaCbrPaintingBlock;
import ro.solarstudios.flowcity.fvehicle.block.HondaCbrPaintingDummyBlock;
import ro.solarstudios.flowcity.fvehicle.block.HondaCbrStatueBlock;
import ro.solarstudios.flowcity.fvehicle.block.HondaCbrStatueDummyBlock;
import ro.solarstudios.flowcity.fvehicle.block.HondaCbrStatueVariant;
import ro.solarstudios.flowcity.fvehicle.block.IndustrialFuelDrumBlock;
import ro.solarstudios.flowcity.fvehicle.block.JackBlock;
import ro.solarstudios.flowcity.fvehicle.block.JackHeadBlock;
import ro.solarstudios.flowcity.fvehicle.block.ThreeByTwoWallPaintingBlock;
import ro.solarstudios.flowcity.fvehicle.block.ThreeByTwoWallPaintingDummyBlock;
import ro.solarstudios.flowcity.fvehicle.block.TrafficConeBlock;
import ro.solarstudios.flowcity.fvehicle.block.VehicleCrateBlock;
import ro.solarstudios.flowcity.fvehicle.block.WorkstationBlock;
import ro.solarstudios.flowcity.fvehicle.init.ModFluids;
import ro.solarstudios.flowcity.fvehicle.init.ModItems;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.RegistryObject;

public class ModBlocks {
    public static final DeferredRegister<Block> REGISTER = DeferredRegister.create((IForgeRegistry)ForgeRegistries.BLOCKS, (String)"fvehicle");
    public static final RegistryObject<Block> TRAFFIC_CONE = REGISTER.register("traffic_cone", TrafficConeBlock::new);
    public static final RegistryObject<Block> FLUID_EXTRACTOR = REGISTER.register("fluid_extractor", FluidExtractorBlock::new);
    public static final RegistryObject<Block> FLUID_MIXER = REGISTER.register("fluid_mixer", FluidMixerBlock::new);
    public static final RegistryObject<Block> GAS_PUMP = REGISTER.register("gas_pump", GasPumpBlock::new);
    public static final RegistryObject<Block> FLUID_PIPE = REGISTER.register("fluid_pipe", FluidPipeBlock::new);
    public static final RegistryObject<Block> FLUID_PUMP = REGISTER.register("fluid_pump", FluidPumpBlock::new);
    public static final RegistryObject<FuelDrumBlock> FUEL_DRUM = REGISTER.register("fuel_drum", FuelDrumBlock::new);
    public static final RegistryObject<FuelDrumBlock> INDUSTRIAL_FUEL_DRUM = REGISTER.register("industrial_fuel_drum", IndustrialFuelDrumBlock::new);
    public static final RegistryObject<Block> WORKSTATION = REGISTER.register("workstation", WorkstationBlock::new);
    public static final RegistryObject<Block> VEHICLE_CRATE = REGISTER.register("vehicle_crate", VehicleCrateBlock::new);
    public static final RegistryObject<Block> JACK = REGISTER.register("jack", JackBlock::new);
    public static final RegistryObject<Block> JACK_HEAD = REGISTER.register("jack_head", JackHeadBlock::new);
    public static final RegistryObject<Block> HONDA_CBR_PAINTING = REGISTER.register("honda_cbr_painting", HondaCbrPaintingBlock::new);
    public static final RegistryObject<Block> HONDA_CBR_PAINTING_DUMMY = REGISTER.register("honda_cbr_painting_dummy", HondaCbrPaintingDummyBlock::new);
    public static final RegistryObject<Block> DUCATI_PANIGALE_PAINTING = REGISTER.register("ducati_panigale_painting", () -> new ThreeByTwoWallPaintingBlock((Supplier<? extends Block>)ModBlocks.DUCATI_PANIGALE_PAINTING_DUMMY, "tooltip.vehicle.ducati_panigale_painting.size"));
    public static final RegistryObject<Block> DUCATI_PANIGALE_PAINTING_DUMMY = REGISTER.register("ducati_panigale_painting_dummy", () -> new ThreeByTwoWallPaintingDummyBlock((Supplier<? extends Block>)DUCATI_PANIGALE_PAINTING, (Supplier<? extends Item>)ModItems.DUCATI_PANIGALE_PAINTING));
    public static final RegistryObject<Block> YAMAHA_R1_PAINTING = REGISTER.register("yamaha_r1_painting", () -> new ThreeByTwoWallPaintingBlock((Supplier<? extends Block>)ModBlocks.YAMAHA_R1_PAINTING_DUMMY, "tooltip.vehicle.yamaha_r1_painting.size"));
    public static final RegistryObject<Block> YAMAHA_R1_PAINTING_DUMMY = REGISTER.register("yamaha_r1_painting_dummy", () -> new ThreeByTwoWallPaintingDummyBlock((Supplier<? extends Block>)YAMAHA_R1_PAINTING, (Supplier<? extends Item>)ModItems.YAMAHA_R1_PAINTING));
    public static final RegistryObject<Block> EGK_MOTORSPORT_SIGN = REGISTER.register("egk_motorsport_sign", EgkMotorsportSignBlock::new);
    public static final RegistryObject<Block> EGK_MOTORSPORT_SIGN_DUMMY = REGISTER.register("egk_motorsport_sign_dummy", EgkMotorsportSignDummyBlock::new);
    public static final RegistryObject<Block> HONDA_CBR_STATUE_DUMMY = REGISTER.register("honda_cbr_statue_dummy", HondaCbrStatueDummyBlock::new);
    public static final Map<HondaCbrStatueVariant, RegistryObject<Block>> HONDA_CBR_STATUES = ModBlocks.registerHondaCbrStatues();
    public static final RegistryObject<LiquidBlock> FUELIUM = REGISTER.register("fuelium", () -> new LiquidBlock(ModFluids.FLOWING_FUELIUM, BlockBehaviour.Properties.of().noCollission().forceSolidOff().pushReaction(PushReaction.DESTROY).replaceable().liquid().strength(100.0f).noLootTable().mapColor(MapColor.WATER)));
    public static final RegistryObject<LiquidBlock> ENDER_SAP = REGISTER.register("ender_sap", () -> new LiquidBlock(ModFluids.FLOWING_ENDER_SAP, BlockBehaviour.Properties.of().noCollission().forceSolidOff().pushReaction(PushReaction.DESTROY).strength(100.0f).noLootTable().mapColor(MapColor.WATER)));
    public static final RegistryObject<LiquidBlock> BLAZE_JUICE = REGISTER.register("blaze_juice", () -> new LiquidBlock(ModFluids.FLOWING_BLAZE_JUICE, BlockBehaviour.Properties.of().noCollission().forceSolidOff().pushReaction(PushReaction.DESTROY).strength(100.0f).noLootTable().mapColor(MapColor.WATER)));

    private static Map<HondaCbrStatueVariant, RegistryObject<Block>> registerHondaCbrStatues() {
        EnumMap<HondaCbrStatueVariant, RegistryObject<Block>> map = new EnumMap<HondaCbrStatueVariant, RegistryObject<Block>>(HondaCbrStatueVariant.class);
        HondaCbrStatueVariant[] hondaCbrStatueVariantArray = HondaCbrStatueVariant.values();
        int n = hondaCbrStatueVariantArray.length;
        int n2 = 0;
        while (n2 < n) {
            HondaCbrStatueVariant variant = hondaCbrStatueVariantArray[n2];
            map.put(variant, REGISTER.register(variant.getBlockId(), () -> new HondaCbrStatueBlock(variant)));
            ++n2;
        }
        return Collections.unmodifiableMap(map);
    }
}
