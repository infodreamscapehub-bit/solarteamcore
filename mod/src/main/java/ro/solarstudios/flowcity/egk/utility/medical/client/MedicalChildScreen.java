package ro.solarstudios.flowcity.egk.utility.medical.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import ro.solarstudios.flowcity.egk.utility.medical.client.MedicalScreen;

public abstract class MedicalChildScreen
extends Screen {
    MedicalScreen parent;

    protected MedicalChildScreen(Component title) {
        super(title);
        Screen screen = Minecraft.getInstance().screen;
        if (screen instanceof MedicalScreen) {
            MedicalScreen tablet;
            this.parent = tablet = (MedicalScreen)screen;
            tablet.suspended = true;
        }
    }

    public void onClose() {
        if (this.parent == null) {
            super.onClose();
            return;
        }
        this.parent.suspended = false;
        this.minecraft.setScreen((Screen)this.parent);
        this.parent.refresh();
    }
}
