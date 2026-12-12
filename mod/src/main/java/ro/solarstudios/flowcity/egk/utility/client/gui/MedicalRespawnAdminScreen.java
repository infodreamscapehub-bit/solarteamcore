package ro.solarstudios.flowcity.egk.utility.client.gui;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.network.chat.Component;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalPackets;
import ro.solarstudios.flowcity.egk.utility.medical.client.MedicalChildScreen;
import ro.solarstudios.flowcity.egk.utility.network.ModNetwork;

public class MedicalRespawnAdminScreen
extends MedicalChildScreen {
    private static final int CARD_W = 300;
    private static final int CARD_H = 198;
    private final List<TimingRow> rows = new ArrayList<TimingRow>(3);
    private TimingRow withMedicsRow;
    private TimingRow withoutMedicsRow;
    private TimingRow earlyWindowRow;

    public MedicalRespawnAdminScreen(int withMedicsMinutes, int withoutMedicsMinutes, int earlyWindowMinutes) {
        super((Component)Component.literal((String)"Admin Timpi Medici"));
        this.withMedicsRow = new TimingRow("Timp cu medici online (min)", "Interval: 1 - 60 min (implicit 13)", 1, 60, MedicalRespawnAdminScreen.clamp(withMedicsMinutes, 1, 60));
        this.withoutMedicsRow = new TimingRow("Timp fara medici online (min)", "Interval: 1 - 60 min (implicit 5)", 1, 60, MedicalRespawnAdminScreen.clamp(withoutMedicsMinutes, 1, 60));
        this.earlyWindowRow = new TimingRow("Fereastra respawn [E] (min)", "0 = dezactivat; minim 30s asteptare", 0, 30, MedicalRespawnAdminScreen.clamp(earlyWindowMinutes, 0, 30));
        this.rows.add(this.withMedicsRow);
        this.rows.add(this.withoutMedicsRow);
        this.rows.add(this.earlyWindowRow);
    }

    protected void init() {
        int x = (this.width - 300) / 2;
        int y = (this.height - 198) / 2;
        int rowStartY = y + 34;
        int rowStep = 42;
        int ctrlX = x + 300 - 102;
        for (int i = 0; i < this.rows.size(); ++i) {
            TimingRow row = this.rows.get(i);
            int ry = rowStartY + i * rowStep + 4;
            row.labelY = rowStartY + i * rowStep;
            this.addRenderableWidget(Button.builder((Component)Component.literal((String)"-1"), btn -> this.adjustRow(row, -1)).bounds(ctrlX, ry, 24, 16).build());
            EditBox box = new EditBox(this.font, ctrlX + 27, ry, 36, 16, (Component)Component.literal((String)row.title));
            box.setMaxLength(2);
            box.setFilter(s -> s.matches("\\d*"));
            box.setValue(String.valueOf(row.current));
            row.box = (EditBox)this.addRenderableWidget(box);
            this.addRenderableWidget(Button.builder((Component)Component.literal((String)"+1"), btn -> this.adjustRow(row, 1)).bounds(ctrlX + 66, ry, 24, 16).build());
        }
        int btnY = y + 198 - 28;
        this.addRenderableWidget(Button.builder((Component)Component.literal((String)"Salveaza"), btn -> this.saveAndClose()).bounds(x + 12, btnY, 68, 18).build());
        this.addRenderableWidget(Button.builder((Component)Component.literal((String)"Implicit"), btn -> this.resetDefaults()).bounds(x + 84, btnY, 64, 18).build());
        this.addRenderableWidget(Button.builder((Component)Component.literal((String)"Consumabile"), btn -> this.openConsumables()).bounds(x + 152, btnY, 76, 18).build());
        this.addRenderableWidget(Button.builder((Component)Component.literal((String)"Inchide"), btn -> this.onClose()).bounds(x + 232, btnY, 56, 18).build());
    }

    private void adjustRow(TimingRow row, int delta) {
        int val;
        row.current = val = MedicalRespawnAdminScreen.clamp(MedicalRespawnAdminScreen.parseRow(row) + delta, row.min, row.max);
        if (row.box != null) {
            row.box.setValue(String.valueOf(val));
        }
    }

    private void resetDefaults() {
        MedicalRespawnAdminScreen.setRow(this.withMedicsRow, 13);
        MedicalRespawnAdminScreen.setRow(this.withoutMedicsRow, 5);
        MedicalRespawnAdminScreen.setRow(this.earlyWindowRow, 2);
    }

    private static void setRow(TimingRow row, int value) {
        row.current = MedicalRespawnAdminScreen.clamp(value, row.min, row.max);
        if (row.box != null) {
            row.box.setValue(String.valueOf(row.current));
        }
    }

    private void saveAndClose() {
        int withMedics = MedicalRespawnAdminScreen.clamp(MedicalRespawnAdminScreen.parseRow(this.withMedicsRow), this.withMedicsRow.min, this.withMedicsRow.max);
        int withoutMedics = MedicalRespawnAdminScreen.clamp(MedicalRespawnAdminScreen.parseRow(this.withoutMedicsRow), this.withoutMedicsRow.min, this.withoutMedicsRow.max);
        int earlyWindow = MedicalRespawnAdminScreen.clamp(MedicalRespawnAdminScreen.parseRow(this.earlyWindowRow), this.earlyWindowRow.min, this.earlyWindowRow.max);
        ModNetwork.sendToServer(new MedicalPackets.SaveRespawnTimings(withMedics, withoutMedics, earlyWindow));
        this.onClose();
    }

    private void openConsumables() {
        Minecraft mc = this.minecraft;
        this.onClose();
        if (mc != null && mc.player != null && mc.player.connection != null) {
            mc.player.connection.sendCommand("medadmin");
        }
    }

    private static int parseRow(TimingRow row) {
        if (row.box == null) {
            return row.current;
        }
        try {
            String text = row.box.getValue().trim();
            if (!text.isEmpty()) {
                return Integer.parseInt(text);
            }
        }
        catch (NumberFormatException numberFormatException) {
            // empty catch block
        }
        return row.current;
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    public void tick() {
        super.tick();
        for (TimingRow row : this.rows) {
            if (row.box == null) continue;
            row.box.tick();
        }
    }

    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        this.renderBackground(graphics);
        int x = (this.width - 300) / 2;
        int y = (this.height - 198) / 2;
        graphics.fill(x, y, x + 300, y + 198, -804253675);
        graphics.renderOutline(x, y, 300, 198, -11751600);
        graphics.renderOutline(x + 1, y + 1, 298, 196, 0x30FFFFFF);
        graphics.drawCenteredString(this.font, "MEDICI ADMIN - TIMPI RESPAWN", x + 150, y + 10, -11751600);
        graphics.fill(x + 12, y + 24, x + 300 - 12, y + 25, 0x40FFFFFF);
        for (TimingRow row : this.rows) {
            graphics.drawString(this.font, row.title, x + 14, row.labelY, -1, false);
            graphics.drawString(this.font, row.hint, x + 14, row.labelY + 12, -6379854, false);
        }
        super.render(graphics, mouseX, mouseY, partialTicks);
    }

    public boolean isPauseScreen() {
        return false;
    }

    private static final class TimingRow {
        final String title;
        final String hint;
        final int min;
        final int max;
        int current;
        int labelY;
        EditBox box;

        TimingRow(String title, String hint, int min, int max, int current) {
            this.title = title;
            this.hint = hint;
            this.min = min;
            this.max = max;
            this.current = current;
        }
    }
}
