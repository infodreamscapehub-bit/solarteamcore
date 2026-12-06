package ro.solarstudios.flowcity.phone.apps;

import net.minecraft.client.gui.screens.Screen;

/** Punte publica spre ecranele package-private ale aplicatiilor (telefonul e in alt pachet). */
public final class CalendarScreenAccess {
    public Screen make() {
        return new CalendarScreen();
    }

    public Screen gallery() {
        return new GalleryScreen();
    }
}
