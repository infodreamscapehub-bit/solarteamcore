package ro.solarstudios.flowcity.fvehicle.client.util;

import ro.solarstudios.flowcity.fvehicle.client.util.RenderUtil;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;

@OnlyIn(value=Dist.CLIENT)
public class ClientTooltipHelper {
    public static void addTooltip(List<Component> list, String translationKey) {
        if (Screen.hasShiftDown()) {
            list.addAll(RenderUtil.lines((FormattedText)Component.translatable((String)translationKey), 150));
        } else {
            list.add((Component)Component.translatable((String)"vehicle.info_help").withStyle(ChatFormatting.YELLOW));
        }
    }

    public static void addJerryCanTooltip(ItemStack stack, List<Component> tooltip, int capacity, int currentFuel) {
        if (Screen.hasShiftDown()) {
            tooltip.addAll(RenderUtil.lines((FormattedText)Component.translatable((String)(stack.getItem().getDescriptionId() + ".info")), 150));
        } else {
            stack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).ifPresent(handler -> {
                FluidStack fluidStack = handler.getFluidInTank(0);
                if (!fluidStack.isEmpty()) {
                    tooltip.add((Component)Component.translatable((String)fluidStack.getTranslationKey()).withStyle(ChatFormatting.BLUE));
                    tooltip.add((Component)Component.literal((String)(currentFuel + " / " + capacity + "mb")).withStyle(ChatFormatting.GRAY));
                } else {
                    tooltip.add((Component)Component.translatable((String)"item.fvehicle.jerry_can.empty").withStyle(ChatFormatting.RED));
                }
            });
            tooltip.add((Component)Component.translatable((String)"vehicle.info_help").withStyle(ChatFormatting.YELLOW));
        }
    }

    public static void addSprayCanTooltip(ItemStack stack, List<Component> tooltip, boolean hasColor, int color, String descriptionId) {
        if (Screen.hasShiftDown()) {
            tooltip.addAll(RenderUtil.lines((FormattedText)Component.translatable((String)(descriptionId + ".info")), 150));
        } else {
            if (hasColor) {
                tooltip.add((Component)Component.literal((String)String.format("#%06X", color)).withStyle(ChatFormatting.BLUE));
            } else {
                tooltip.add((Component)Component.translatable((String)(descriptionId + ".empty")).withStyle(ChatFormatting.RED));
            }
            tooltip.add((Component)Component.translatable((String)"vehicle.info_help").withStyle(ChatFormatting.YELLOW));
        }
    }

    public static boolean isShiftDown() {
        return Screen.hasShiftDown();
    }

    public static void addLines(List<Component> list, String translationKey, int width, Object ... args) {
        list.addAll(RenderUtil.lines((FormattedText)Component.translatable((String)translationKey, (Object[])args), width));
    }
}
