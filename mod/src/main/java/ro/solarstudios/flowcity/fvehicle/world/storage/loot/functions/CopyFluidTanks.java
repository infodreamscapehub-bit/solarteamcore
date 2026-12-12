package ro.solarstudios.flowcity.fvehicle.world.storage.loot.functions;

import ro.solarstudios.flowcity.fvehicle.init.ModLootFunctions;
import ro.solarstudios.flowcity.fvehicle.tileentity.IFluidTankWriter;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.capability.FluidHandlerBlockEntity;
import net.minecraftforge.fluids.capability.templates.FluidTank;

public class CopyFluidTanks
extends LootItemConditionalFunction {
    private CopyFluidTanks(LootItemCondition[] conditionsIn) {
        super(conditionsIn);
    }

    protected ItemStack run(ItemStack stack, LootContext context) {
        BlockEntity tileEntity;
        BlockState state = (BlockState)context.getParamOrNull(LootContextParams.BLOCK_STATE);
        if (state != null && stack.getItem() == state.getBlock().asItem() && (tileEntity = (BlockEntity)context.getParamOrNull(LootContextParams.BLOCK_ENTITY)) != null) {
            IFluidTankWriter writer;
            CompoundTag tileEntityTag = new CompoundTag();
            if (tileEntity instanceof FluidHandlerBlockEntity) {
                LazyOptional handler = tileEntity.getCapability(ForgeCapabilities.FLUID_HANDLER);
                handler.ifPresent(h -> {
                    FluidTank tank = (FluidTank)h;
                    if (!tank.isEmpty()) {
                        tank.writeToNBT(tileEntityTag);
                    }
                });
            } else if (tileEntity instanceof IFluidTankWriter && !(writer = (IFluidTankWriter)tileEntity).areTanksEmpty()) {
                writer.writeTanks(tileEntityTag);
            }
            if (!tileEntityTag.isEmpty()) {
                CompoundTag compound = stack.getTag();
                if (compound == null) {
                    compound = new CompoundTag();
                }
                compound.put("BlockEntityTag", (Tag)tileEntityTag);
                stack.setTag(compound);
            }
        }
        return stack;
    }

    public LootItemFunctionType getType() {
        return (LootItemFunctionType)ModLootFunctions.COPY_FLUID_TANKS.get();
    }

    public static Builder copyFluidTanks() {
        return new Builder();
    }

    public static class Builder
    extends LootItemConditionalFunction.Builder<Builder> {
        private Builder() {
        }

        protected Builder getThis() {
            return this;
        }

        public LootItemFunction build() {
            return new CopyFluidTanks(this.getConditions());
        }
    }

    public static class Serializer
    extends LootItemConditionalFunction.Serializer<CopyFluidTanks> {
        public CopyFluidTanks deserialize(JsonObject object, JsonDeserializationContext deserializationContext, LootItemCondition[] conditionsIn) {
            return new CopyFluidTanks(conditionsIn);
        }
    }
}
