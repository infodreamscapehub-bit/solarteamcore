package ro.solarstudios.flowcity.egk.utility.client.event;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** Popup RP (titlu + subtitlu) aratat ca titlu pe ecran. */
public final class ClientEvents {
    /** Auto-tratamentul (bandaj/trusa pe tine): starea pentru bara de progres. */
    public static volatile boolean selfHealActive;
    public static volatile int selfHealTotalTicks;
    public static volatile boolean selfHealMedkit;
    public static volatile long selfHealStart;

    private ClientEvents() {}

    public static void setSelfHeal(boolean active, int totalTicks, boolean medkit) {
        selfHealActive = active;
        selfHealTotalTicks = totalTicks;
        selfHealMedkit = medkit;
        selfHealStart = System.currentTimeMillis();
        if (active) {
            Minecraft.getInstance().gui.setOverlayMessage(Component.literal((medkit ? "Folosesti trusa medicala" : "Iti pui bandajul") + "..."), false);
        }
    }

    public static void showPopup(Component title, Component subtitle) {
        showPopup(title == null ? "" : title.getString(), subtitle == null ? "" : subtitle.getString());
    }

    public static void showPopup(String title, String subtitle) {
        Minecraft mc = Minecraft.getInstance();
        mc.gui.setTimes(5, 50, 10);
        mc.gui.setTitle(Component.literal(title == null ? "" : title));
        mc.gui.setSubtitle(Component.literal(subtitle == null ? "" : subtitle));
    }
}
