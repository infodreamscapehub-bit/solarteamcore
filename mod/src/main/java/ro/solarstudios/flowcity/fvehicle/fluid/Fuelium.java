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

public abstract class Fuelium
extends ForgeFlowingFluid {
    public Fuelium() {
        super(new ForgeFlowingFluid.Properties(ModFluidTypes.FUELIUM, ModFluids.FUELIUM, ModFluids.FLOWING_FUELIUM).block(ModBlocks.FUELIUM));
    }

    public Item getBucket() {
        return (Item)ModItems.FUELIUM_BUCKET.get();
    }

    public static class Flowing
    extends Fuelium {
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
    extends Fuelium {
        public boolean isSource(FluidState state) {
            return true;
        }

        public int getAmount(FluidState state) {
            return 8;
        }
    }
}
