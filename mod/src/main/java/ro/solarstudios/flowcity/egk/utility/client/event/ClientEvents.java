package ro.solarstudios.flowcity.egk.utility.client.event;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** Popup RP (titlu + subtitlu) aratat ca titlu pe ecran. */
public final class ClientEvents {
    private ClientEvents() {}

    public static void showPopup(String title, String subtitle) {
        Minecraft mc = Minecraft.getInstance();
        mc.gui.setTimes(5, 50, 10);
        mc.gui.setTitle(Component.literal(title == null ? "" : title));
        mc.gui.setSubtitle(Component.literal(subtitle == null ? "" : subtitle));
    }
}
