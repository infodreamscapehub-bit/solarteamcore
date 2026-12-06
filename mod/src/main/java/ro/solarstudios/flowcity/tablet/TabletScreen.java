package ro.solarstudios.flowcity.tablet;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import ro.solarstudios.flowcity.client.ui.FlowScreen;
import ro.solarstudios.flowcity.client.ui.Theme;
import ro.solarstudios.flowcity.client.ui.Ui;

/**
 * Tableta FlowCity: ecran landscape cu rame rotunjite, bara de stare, grila de aplicatii si dock. Aplicatiile sunt cele deja existente
 * in mod (Radio, MDT, Spital); profilul (Civil / Politie / SMURD) decide ce aplicatii apar, iar serverul verifica permisiunile din nou
 * la fiecare operatie. PTT-ul radio ramane tasta Plasmo Voice (nu o poate declansa modul).
 */
public final class TabletScreen extends FlowScreen {
    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm");
    private static String profile = "CIVIL";

    private static final class App {
        final String name;
        final String sub;
        final int color;
        final Runnable open;

        App(String name, String sub, int color, Runnable open) {
            this.name = name;
            this.sub = sub;
            this.color = color;
            this.open = open;
        }
    }

    public TabletScreen() {
        super("Tableta FlowCity", 520, 330);
    }

    @Override
    protected boolean framed() {
        return false;
    }

    private List<String> profiles() {
        List<String> l = new ArrayList<>();
        l.add("CIVIL");
        if (TabletClient.police) l.add("POLITIE");
        if (TabletClient.smurd) l.add("SMURD");
        return l;
    }

    private List<App> apps() {
        List<App> a = new ArrayList<>();
        Runnable radio = () -> ro.solarstudios.flowcity.radio.RadioClient.openDevice();
        switch (profile) {
            case "POLITIE":
                a.add(new App("MDT", "terminal politie", 0xFF3B6FD6, () -> ro.solarstudios.flowcity.mdt.MdtClient.requestOpen()));
                a.add(new App("Radio", "statie + PTT", 0xFFE9A23B, radio));
                a.add(new App("Spital", "donare, urgente", 0xFFDA5F55, ro.solarstudios.flowcity.medical.MedicalClient::open));
                break;
            case "SMURD":
                a.add(new App("SMURD", "apeluri, unitati", 0xFFDA5F55, ro.solarstudios.flowcity.medical.MedicalClient::open));
                a.add(new App("Radio", "statie + PTT", 0xFFE9A23B, radio));
                a.add(new App("Pacienti", "fise, internari", 0xFF3FA796, ro.solarstudios.flowcity.medical.MedicalClient::open));
                break;
            default:
                a.add(new App("Spital", "donare, urgente", 0xFFDA5F55, ro.solarstudios.flowcity.medical.MedicalClient::open));
                a.add(new App("Radio", "statie + PTT", 0xFFE9A23B, radio));
                break;
        }
        return a;
    }

    @Override
    protected void draw(GuiGraphics ms, int mx, int my) {
        // fundal estompat + corp tableta (rama neagra rotunjita, ecran inauntru)
        Ui.rect(ms, 0, 0, width, height, Theme.DIM);
        Ui.round(ms, px - 8, py - 8, pw + 16, ph + 16, 0xFF0B0C0E);
        Ui.round(ms, px - 7, py - 7, pw + 14, ph + 14, 0xFF2A2C31);
        Ui.round(ms, px - 5, py - 5, pw + 10, ph + 10, 0xFF0B0C0E);
        Ui.round(ms, px, py, pw, ph, 0xFF10141C);
        Ui.gradient(ms, px + 2, py + 12, pw - 4, ph - 14, 0xFF1B2433, 0xFF0F1219);
        // bara de stare
        Ui.text(ms, LocalTime.now().format(CLOCK), px + 10, py + 3, Theme.TEXT);
        Ui.textRight(ms, "FlowCity  " + profile, px + pw - 10, py + 3, Theme.MUTED);
        // profile
        int cx = px + pw / 2 - profiles().size() * 45;
        for (String pr : profiles()) {
            final String p = pr;
            chip(ms, pr, cx, py + 18, 90, 16, mx, my, pr.equals(profile), Theme.ACCENT, () -> profile = p);
            cx += 90;
        }
        // grila aplicatii
        List<App> apps = apps();
        int cols = 3;
        int cellW = 110;
        int gx = px + (pw - cols * cellW) / 2;
        int gy = py + 70;
        for (int i = 0; i < apps.size(); i++) {
            App a = apps.get(i);
            int x = gx + (i % cols) * cellW;
            int y = gy + (i / cols) * 100;
            boolean hover = Ui.in(mx, my, x, y, cellW - 10, 90);
            Ui.round(ms, x + 15, y, 64, 64, hover ? Theme.lighten(a.color, 16) : a.color);
            Ui.rect(ms, x + 17, y + 60, 60, 2, 0x33000000);
            Ui.textCenter(ms, a.name.substring(0, 1), x + 47, y + 28, 0xFFFFFFFF);
            Ui.textCenter(ms, a.name, x + 47, y + 70, Theme.TEXT);
            Ui.textCenter(ms, a.sub, x + 47, y + 80, Theme.FAINT);
            hit(x, y, cellW - 10, 90, a.open);
        }
        // dock
        Ui.round(ms, px + pw / 2 - 90, py + ph - 26, 180, 18, 0x66FFFFFF & 0x66202630 | 0x66000000);
        Ui.textCenter(ms, "ESC = inchide", px + pw / 2, py + ph - 21, Theme.FAINT);
    }
}
