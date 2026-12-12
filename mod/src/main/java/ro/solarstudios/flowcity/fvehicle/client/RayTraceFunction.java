package ro.solarstudios.flowcity.fvehicle.client;

import ro.solarstudios.flowcity.fvehicle.Config;
import ro.solarstudios.flowcity.fvehicle.client.EntityRayTracer;
import ro.solarstudios.flowcity.fvehicle.client.handler.ControllerHandler;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.PoweredVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.init.ModDataKeys;
import ro.solarstudios.flowcity.fvehicle.item.JerryCanItem;
import ro.solarstudios.flowcity.fvehicle.network.PacketHandler;
import ro.solarstudios.flowcity.fvehicle.network.message.MessageFuelVehicle;
import ro.solarstudios.flowcity.fvehicle.tileentity.GasPumpTankTileEntity;
import ro.solarstudios.flowcity.fvehicle.tileentity.GasPumpTileEntity;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
import net.minecraftforge.fluids.capability.templates.FluidTank;
import net.minecraftforge.registries.ForgeRegistries;

public interface RayTraceFunction {
    public static final RayTraceFunction FUNCTION_FUELING = (rayTracer, result, player) -> {
        ItemStack stack;
        Entity entity = result.getEntity();
        if (!(entity instanceof PoweredVehicleEntity)) {
            return null;
        }
        PoweredVehicleEntity poweredVehicle = (PoweredVehicleEntity)entity;
        if (!poweredVehicle.requiresFuel() || poweredVehicle.getCurrentFuel() >= poweredVehicle.getFuelCapacity()) {
            return null;
        }
        if (((Optional)ModDataKeys.GAS_PUMP.getValue(player)).isPresent() && ControllerHandler.isRightClicking()) {
            GasPumpTankTileEntity gasPumpTank;
            FluidTank tank;
            net.minecraftforge.fluids.FluidStack fluidStack;
            BlockPos pos = (BlockPos)((Optional)ModDataKeys.GAS_PUMP.getValue(player)).get();
            BlockEntity tileEntity = player.level().getBlockEntity(pos);
            if (tileEntity instanceof GasPumpTileEntity && (tileEntity = player.level().getBlockEntity(pos.below())) instanceof GasPumpTankTileEntity && !(fluidStack = (tank = (gasPumpTank = (GasPumpTankTileEntity)tileEntity).getFluidTank()).getFluid()).isEmpty() && ((List)Config.SERVER.validFuels.get()).contains(ForgeRegistries.FLUIDS.getKey(fluidStack.getFluid()).toString())) {
                if (rayTracer.getContinuousInteractionTickCounter() % 2 == 0) {
                    PacketHandler.instance.sendToServer(new MessageFuelVehicle(result.getEntity().getId(), InteractionHand.MAIN_HAND));
                }
                return InteractionHand.MAIN_HAND;
            }
        }
        InteractionHand[] interactionHandArray = InteractionHand.values();
        int n = interactionHandArray.length;
        int n2 = 0;
        while (n2 < n) {
            IFluidHandlerItem handler;
            FluidStack fluidStack;
            Optional optional;
            InteractionHand hand = interactionHandArray[n2];
            stack = player.getItemInHand(hand);
            if (!stack.isEmpty() && stack.getItem() instanceof JerryCanItem && ControllerHandler.isRightClicking() && (optional = stack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).resolve()).isPresent() && !(fluidStack = (handler = (IFluidHandlerItem)optional.get()).getFluidInTank(0)).isEmpty() && ((List)Config.SERVER.validFuels.get()).contains(ForgeRegistries.FLUIDS.getKey(fluidStack.getFluid()).toString())) {
                if (rayTracer.getContinuousInteractionTickCounter() % 2 == 0) {
                    PacketHandler.instance.sendToServer(new MessageFuelVehicle(entity.getId(), hand));
                }
                return hand;
            }
            ++n2;
        }
        return null;
    };

    public InteractionHand apply(EntityRayTracer var1, EntityRayTracer.RayTraceResultRotated var2, Player var3);
}
