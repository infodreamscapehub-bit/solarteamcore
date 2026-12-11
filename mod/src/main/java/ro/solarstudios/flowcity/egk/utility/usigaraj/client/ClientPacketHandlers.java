package ro.solarstudios.flowcity.egk.utility.usigaraj.client;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import ro.solarstudios.flowcity.egk.utility.usigaraj.client.gui.GarageDoorControlScreen;
import ro.solarstudios.flowcity.egk.utility.usigaraj.client.gui.GarageDoorPinScreen;
import ro.solarstudios.flowcity.egk.utility.usigaraj.client.gui.GarageDoorRemoteScreen;
import ro.solarstudios.flowcity.egk.utility.usigaraj.client.gui.GarageDoorShareScreen;
import ro.solarstudios.flowcity.egk.utility.usigaraj.client.gui.GarageDoorTransferScreen;
import ro.solarstudios.flowcity.egk.utility.usigaraj.network.packet.ClientboundOpenRemoteScreenPacket;
import org.lwjgl.glfw.GLFW;

public class ClientPacketHandlers {
    public static void setScreenAndKeepMouse(Screen screen) {
        Minecraft mc = Minecraft.getInstance();
        double x = mc.mouseHandler.xpos();
        double y = mc.mouseHandler.ypos();
        mc.setScreen(screen);
        GLFW.glfwSetCursorPos((long)mc.getWindow().getWindow(), (double)x, (double)y);
    }

    public static void handleOpenPinScreen(String doorId) {
        ClientPacketHandlers.setScreenAndKeepMouse(new GarageDoorPinScreen(doorId));
    }

    public static void handleOpenControlScreen(String doorId, boolean isOpen, boolean isOwner, String pin, boolean fromRemote) {
        ClientPacketHandlers.setScreenAndKeepMouse(new GarageDoorControlScreen(doorId, isOpen, isOwner, pin, fromRemote));
    }

    public static void handleOpenShareScreen(String doorId, List<String> sharedPlayers, boolean fromRemote) {
        ClientPacketHandlers.setScreenAndKeepMouse(new GarageDoorShareScreen(doorId, sharedPlayers, fromRemote));
    }

    public static void handleOpenRemoteScreen(List<ClientboundOpenRemoteScreenPacket.DoorInfo> doors) {
        Screen screen = Minecraft.getInstance().screen;
        if (screen instanceof GarageDoorRemoteScreen) {
            GarageDoorRemoteScreen existingScreen = (GarageDoorRemoteScreen)screen;
            existingScreen.updateDoors(doors);
        } else {
            ClientPacketHandlers.setScreenAndKeepMouse(new GarageDoorRemoteScreen(doors));
        }
    }

    public static void handleOpenTransferScreen(String doorId) {
        ClientPacketHandlers.setScreenAndKeepMouse(new GarageDoorTransferScreen(doorId));
    }
}
