package ro.solarstudios.flowcity.fvehicle.util;

import java.util.EnumMap;
import java.util.stream.Stream;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

public class FluidUtils {
    public static int transferFluid(IFluidHandler source, IFluidHandler target, int maxAmount) {
        int filled;
        FluidStack drained = source.drain(maxAmount, IFluidHandler.FluidAction.SIMULATE);
        if (drained.getAmount() > 0 && (filled = target.fill(drained, IFluidHandler.FluidAction.SIMULATE)) > 0) {
            drained = source.drain(filled, IFluidHandler.FluidAction.EXECUTE);
            return target.fill(drained, IFluidHandler.FluidAction.EXECUTE);
        }
        return 0;
    }

    public static void fillJerryCan(ItemStack stack, Fluid fluid) {
        stack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).ifPresent(handler -> handler.fill(new FluidStack(fluid, handler.getTankCapacity(0)), IFluidHandler.FluidAction.EXECUTE));
    }

    public static class FluidSides {
        private final EnumMap<Direction, Boolean> map = new EnumMap(Direction.class);

        public FluidSides(Direction ... sides) {
            Stream.of(Direction.values()).forEach(direction -> this.map.put((Direction)direction, false));
            Stream.of(sides).forEach(direction -> this.map.put((Direction)direction, true));
        }

        public boolean test(Direction direction) {
            return this.map.get(direction);
        }
    }
}
