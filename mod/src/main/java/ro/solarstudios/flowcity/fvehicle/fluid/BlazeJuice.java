package ro.solarstudios.flowcity.fvehicle.fluid;

import ro.solarstudios.flowcity.fvehicle.init.ModBlocks;
import ro.solarstudios.flowcity.fvehicle.init.ModFluidTypes;
import ro.solarstudios.flowcity.fvehicle.init.ModFluids;
import ro.solarstudios.flowcity.fvehicle.init.ModItems;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraftforge.fluids.ForgeFlowingFluid;

public abstract class BlazeJuice
extends ForgeFlowingFluid {
    public BlazeJuice() {
        super(new ForgeFlowingFluid.Properties(ModFluidTypes.BLAZE_JUICE, ModFluids.BLAZE_JUICE, ModFluids.FLOWING_BLAZE_JUICE).block(ModBlocks.BLAZE_JUICE));
    }

    public Item getBucket() {
        return (Item)ModItems.BLAZE_JUICE_BUCKET.get();
    }

    public static class Flowing
    extends BlazeJuice {
        protected void createFluidStateDefinition(StateDefinition.Builder<Fluid, FluidState> builder) {
            super.createFluidStateDefinition(builder);
            builder.add(new Property[]{LEVEL});
        }

        public int getAmount(FluidState state) {
            return (Integer)state.getValue((Property)LEVEL);
        }

        public boolean isSource(FluidState state) {
            return false;
        }
    }

    public static class Source
    extends BlazeJuice {
        public boolean isSource(FluidState state) {
            return true;
        }

        public int getAmount(FluidState state) {
            return 8;
        }
    }
}
