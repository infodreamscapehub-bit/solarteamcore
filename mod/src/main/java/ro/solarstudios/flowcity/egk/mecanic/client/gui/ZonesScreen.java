package ro.solarstudios.flowcity.egk.mecanic.client.gui;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import ro.solarstudios.flowcity.egk.mecanic.database.MecanicDatabase;
import ro.solarstudios.flowcity.egk.mecanic.network.ModNetwork;
import ro.solarstudios.flowcity.egk.mecanic.network.packet.C2S_ZoneActionPacket;

/** Zonele de mecanic (locurile unde se parcheaza masina pentru tuning), administrate din interfata. */
public class ZonesScreen extends Screen {
    private static final int W = 320;
    private static final int H = 236;
    private static final int ROW = 20;
    private static final int ROWS = 7;

    private final List<MecanicDatabase.MechanicZone> zones;
    private EditBox name;
    private EditBox radius;
    private int scroll;
    private int left;
    private int top;

    public ZonesScreen(List<MecanicDatabase.MechanicZone> zones) {
        super(Component.literal("Zone mecanic"));
        this.zones = new ArrayList<>(zones);
    }

    public static void show(List<MecanicDatabase.MechanicZone> zones) {
        Minecraft mc = Minecraft.getInstance();
        String keepName = mc.screen instanceof ZonesScreen z && z.name != null ? z.name.getValue() : "";
        String keepRadius = mc.screen instanceof ZonesScreen z2 && z2.radius != null ? z2.radius.getValue() : "4";
        ZonesScreen s = new ZonesScreen(zones);
        mc.setScreen(s);
        if (s.name != null) {
            s.name.setValue(keepName);
            s.radius.setValue(keepRadius);
        }
    }

    @Override
    protected void init() {
        this.left = (this.width - W) / 2;
        this.top = (this.height - H) / 2;
        this.name = new EditBox(this.font, this.left + 12, this.top + H - 50, 130, 18, Component.literal("Nume"));
        this.name.setMaxLength(32);
        this.name.setHint(Component.literal("nume zona (ex: service1)"));
        this.addRenderableWidget(this.name);
        this.radius = new EditBox(this.font, this.left + 148, this.top + H - 50, 40, 18, Component.literal("Raza"));
        this.radius.setMaxLength(4);
        this.radius.setValue("4");
        this.addRenderableWidget(this.radius);
        this.addRenderableWidget(Button.builder(Component.literal("Adaugă aici"), b -> {
            double r;
            try {
                r = Double.parseDouble(this.radius.getValue().trim().replace(',', '.'));
            } catch (NumberFormatException e) {
                r = 0;
            }
            ModNetwork.sendToServer(new C2S_ZoneActionPacket(0, this.name.getValue(), r));
        }).bounds(this.left + 194, this.top + H - 51, 114, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("Închide"), b -> this.onClose())
            .bounds(this.left + W / 2 - 50, this.top + H - 26, 100, 20).build());
        for (int i = 0; i < ROWS; i++) {
            final int slot = i;
            this.addRenderableWidget(Button.builder(Component.literal("Șterge"), b -> {
                int idx = this.scroll + slot;
                if (idx < this.zones.size()) ModNetwork.sendToServer(new C2S_ZoneActionPacket(1, this.zones.get(idx).name(), 0));
            }).bounds(this.left + W - 64, this.top + 34 + i * ROW, 52, 18).build());
        }
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        this.renderBackground(g);
        g.fill(this.left, this.top, this.left + W, this.top + H, 0xEE10141C);
        g.fill(this.left, this.top, this.left + W, this.top + 2, 0xFFE0A030);
        g.drawCenteredString(this.font, "Zone mecanic", this.left + W / 2, this.top + 10, 0xFFFFFF);
        g.drawCenteredString(this.font, "Mașina trebuie parcată într-o zonă ca să se deschidă tuning-ul.", this.left + W / 2, this.top + 21, 0x9AA3B2);
        if (this.zones.isEmpty()) {
            g.drawCenteredString(this.font, "Nu există nicio zonă. Stai pe locul dorit și apasă „Adaugă aici”.", this.left + W / 2, this.top + 80, 0xC8CED8);
        }
        for (int i = 0; i < ROWS; i++) {
            int idx = this.scroll + i;
            int y = this.top + 34 + i * ROW;
            boolean has = idx < this.zones.size();
            this.renderables.stream().filter(w -> w instanceof Button b && b.getMessage().getString().equals("Șterge") && b.getY() == y)
                .forEach(w -> ((Button) w).visible = has);
            if (!has) continue;
            MecanicDatabase.MechanicZone z = this.zones.get(idx);
            g.fill(this.left + 8, y - 1, this.left + W - 8, y + 18, (i & 1) == 0 ? 0x33FFFFFF : 0x1AFFFFFF);
            String world = z.world().replace("minecraft:", "");
            g.drawString(this.font, z.name(), this.left + 14, y + 1, 0xFFFFFF);
            g.drawString(this.font, String.format("%s  %.0f %.0f %.0f  r%.0f", world, z.x(), z.y(), z.z(), z.radius()), this.left + 14, y + 10, 0x9AA3B2);
        }
        g.drawString(this.font, "Raza:", this.left + 148, this.top + H - 61, 0x9AA3B2);
        super.render(g, mx, my, pt);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        int max = Math.max(0, this.zones.size() - ROWS);
        this.scroll = Math.max(0, Math.min(max, this.scroll - (int) Math.signum(delta)));
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
