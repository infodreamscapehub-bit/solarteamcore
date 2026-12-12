package ro.solarstudios.flowcity.fvehicle.client.handler;

import ro.solarstudios.flowcity.fvehicle.client.ClientHandler;
import ro.solarstudios.flowcity.fvehicle.compat.Controllable;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.lwjgl.glfw.GLFW;

@OnlyIn(value=Dist.CLIENT)
public class ControllerHandler {
    public static boolean isRightClicking() {
        boolean isRightClicking;
        boolean bl = isRightClicking = GLFW.glfwGetMouseButton((long)Minecraft.getInstance().getWindow().getWindow(), (int)1) == 1;
        if (ClientHandler.isControllableLoaded()) {
            isRightClicking |= ControllableHelper.isLTriggerPressed();
        }
        return isRightClicking;
    }

    private static class ControllableHelper {
        private ControllableHelper() {
        }

        public static boolean isLTriggerPressed() {
            return Controllable.getController() != null && Controllable.getController().getLTriggerValue() != 0.0f;
        }
    }
}
