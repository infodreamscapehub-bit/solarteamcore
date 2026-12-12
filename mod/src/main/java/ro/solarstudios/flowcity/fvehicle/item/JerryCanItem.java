package ro.solarstudios.flowcity.fvehicle.item;

import ro.solarstudios.flowcity.fvehicle.Config;
import ro.solarstudios.flowcity.fvehicle.client.util.ClientTooltipHelper;
import ro.solarstudios.flowcity.fvehicle.client.util.FluidClientUtils;
import ro.solarstudios.flowcity.fvehicle.util.FluidUtils;
import java.text.DecimalFormat;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.templates.FluidHandlerItemStack;
import net.minecraftforge.fml.DistExecutor;

public class JerryCanItem
extends Item {
    private final DecimalFormat FUEL_FORMAT = new DecimalFormat("0.#%");
    private final Supplier<Integer> capacitySupplier;

    public JerryCanItem(Supplier<Integer> capacity, Item.Properties properties) {
        super(properties);
        this.capacitySupplier = capacity;
    }

    public void appendHoverText(ItemStack stack, @Nullable Level worldIn, List<Component> tooltip, TooltipFlag flagIn) {
        if (worldIn != null && worldIn.isClientSide()) {
            int capacity = this.capacitySupplier.get();
            int currentFuel = this.getCurrentFuel(stack);
            DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> ClientTooltipHelper.addJerryCanTooltip(stack, tooltip, capacity, currentFuel));
        }
    }

    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Optional optional;
        LazyOptional lazyOptional;
        BlockEntity tileEntity = context.getLevel().getBlockEntity(context.getClickedPos());
        if (tileEntity != null && context.getPlayer() != null && (lazyOptional = tileEntity.getCapability(ForgeCapabilities.FLUID_HANDLER, context.getClickedFace())).isPresent() && (optional = lazyOptional.resolve()).isPresent()) {
            IFluidHandler source = (IFluidHandler)optional.get();
            Optional itemOptional = stack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).resolve();
            if (itemOptional.isPresent()) {
                if (context.getPlayer().isCrouching()) {
                    FluidUtils.transferFluid(source, (IFluidHandler)itemOptional.get(), this.getFillRate());
                } else {
                    FluidUtils.transferFluid((IFluidHandler)itemOptional.get(), source, this.getFillRate());
                }
                return InteractionResult.SUCCESS;
            }
        }
        return super.onItemUseFirst(stack, context);
    }

    public int getCurrentFuel(ItemStack stack) {
        Optional optional = stack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).resolve();
        return optional.map(handler -> handler.getFluidInTank(0).getAmount()).orElse(0);
    }

    public int getCapacity() {
        return this.capacitySupplier.get();
    }

    public int getFillRate() {
        return (Integer)Config.SERVER.jerryCanFillRate.get();
    }

    public boolean isBarVisible(ItemStack stack) {
        return this.getCurrentFuel(stack) < this.capacitySupplier.get();
    }

    public int getBarWidth(ItemStack stack) {
        return Math.round((float)this.getCurrentFuel(stack) * 13.0f / (float)this.capacitySupplier.get().intValue());
    }

    public int getBarColor(ItemStack stack) {
        if (this.getCurrentFuel(stack) <= 0) {
            return 0;
        }
        Optional optional = stack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).resolve();
        return optional.map(handler -> {
            int color = IClientFluidTypeExtensions.of((Fluid)handler.getFluidInTank(0).getFluid()).getTintColor();
            if (color == -1) {
                Fluid fluid = handler.getFluidInTank(0).getFluid();
                color = (Integer)DistExecutor.unsafeCallWhenOn((Dist)Dist.CLIENT, () -> () -> FluidClientUtils.getAverageFluidColor(fluid));
            }
            return color;
        }).orElse(0);
    }

    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged;
    }

    @Nullable
    public ICapabilityProvider initCapabilities(ItemStack stack, @Nullable CompoundTag nbt) {
        return new FluidHandlerItemStack(stack, this.capacitySupplier.get().intValue());
    }
}
