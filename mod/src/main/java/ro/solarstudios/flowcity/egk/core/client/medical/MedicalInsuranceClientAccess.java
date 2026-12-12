package ro.solarstudios.flowcity.egk.core.client.medical;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import ro.solarstudios.flowcity.egk.core.client.gui.screen.MedicalInsuranceViewScreen;

@OnlyIn(value=Dist.CLIENT)
public final class MedicalInsuranceClientAccess {
    private MedicalInsuranceClientAccess() {
    }

    public static void openViewScreen(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return;
        }
        Minecraft.getInstance().setScreen((Screen)new MedicalInsuranceViewScreen(stack));
    }
}
