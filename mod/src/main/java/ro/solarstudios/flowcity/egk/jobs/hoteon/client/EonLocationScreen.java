package ro.solarstudios.flowcity.egk.jobs.hoteon.client;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;
import ro.solarstudios.flowcity.egk.jobs.hoteon.command.EonLocationManager;
import ro.solarstudios.flowcity.egk.jobs.hoteon.network.ModMessages;
import ro.solarstudios.flowcity.egk.jobs.hoteon.network.packet.RemoveLocationPacket;

public class EonLocationScreen
extends Screen {
    private static final int GUI_WIDTH = 420;
    private static final int GUI_HEIGHT = 220;
    private static final float TARGET_PROPORTION = 0.8f;
    private int x;
    private int y;
    private final List<EonLocationManager.EonLocation> locations;
    private int currentPage = 0;

    public EonLocationScreen(List<EonLocationManager.EonLocation> locations) {
        super((Component)Component.literal((String)"E.ON Hacking Locations"));
        this.locations = locations;
    }

    protected float getScale() {
        if (this.minecraft == null) {
            return 1.0f;
        }
        long windowWidth = this.minecraft.getWindow().getWidth();
        double guiScale = this.minecraft.getWindow().getGuiScale();
        float physicalTarget = (float)windowWidth * 0.8f;
        return physicalTarget / (420.0f * (float)guiScale);
    }

    protected void init() {
        super.init();
        float scale = this.getScale();
        int scaledW = (int)((float)this.width / scale);
        int scaledH = (int)((float)this.height / scale);
        this.x = (scaledW - 420) / 2;
        this.y = (scaledH - 220) / 2;
    }

    public boolean isPauseScreen() {
        return false;
    }

    private void playClickSound() {
        if (this.minecraft != null && this.minecraft.level != null) {
            this.minecraft.level.playSound(null, this.minecraft.player.getX(), this.minecraft.player.getY(), this.minecraft.player.getZ(), (SoundEvent)SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.8f, 1.2f);
        }
    }

    private void renderOutline(GuiGraphics graphics, int x1, int y1, int w, int h, int color) {
        graphics.fill(x1, y1, x1 + w, y1 + 1, color);
        graphics.fill(x1, y1 + h - 1, x1 + w, y1 + h, color);
        graphics.fill(x1, y1, x1 + 1, y1 + h, color);
        graphics.fill(x1 + w - 1, y1, x1 + w, y1 + h, color);
    }

    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(guiGraphics);
        float scale = this.getScale();
        int mx = (int)((float)mouseX / scale);
        int my = (int)((float)mouseY / scale);
        guiGraphics.pose().pushPose();
        guiGraphics.pose().scale(scale, scale, 1.0f);
        guiGraphics.fillGradient(this.x, this.y, this.x + 420, this.y + 220, -435154410, -436075771);
        this.renderOutline(guiGraphics, this.x, this.y, 420, 220, -43691);
        guiGraphics.drawString(this.font, "[E.ON] LOCATII HACKING REGISTRATE", this.x + 10, this.y + 8, -43691, false);
        int totalEntries = this.locations.size();
        int maxPages = Math.max(1, (int)Math.ceil((double)totalEntries / 6.0));
        if (this.currentPage >= maxPages) {
            this.currentPage = maxPages - 1;
        }
        if (this.currentPage < 0) {
            this.currentPage = 0;
        }
        guiGraphics.drawString(this.font, "Nume", this.x + 15, this.y + 25, -7629666);
        guiGraphics.drawString(this.font, "Tip GUI", this.x + 105, this.y + 25, -7629666);
        guiGraphics.drawString(this.font, "Coordonate", this.x + 155, this.y + 25, -7629666);
        guiGraphics.drawString(this.font, "Bloc", this.x + 240, this.y + 25, -7629666);
        guiGraphics.drawString(this.font, "Cooldown", this.x + 330, this.y + 25, -7629666);
        int startIdx = this.currentPage * 6;
        int endIdx = Math.min(startIdx + 6, totalEntries);
        for (int i = startIdx; i < endIdx; ++i) {
            EonLocationManager.EonLocation loc = this.locations.get(i);
            int rowY = this.y + 40 + (i - startIdx) * 25;
            guiGraphics.fill(this.x + 10, rowY, this.x + 420 - 10, rowY + 20, 0x1AFFFFFF);
            this.renderOutline(guiGraphics, this.x + 10, rowY, 400, 20, 0x30FFFFFF);
            String displayName = loc.name.length() > 14 ? loc.name.substring(0, 12) + ".." : loc.name;
            guiGraphics.drawString(this.font, displayName, this.x + 15, rowY + 6, -1, false);
            String guiTypeStr = loc.guiType == 5 ? "random" : "gui" + (loc.guiType + 1);
            guiGraphics.drawString(this.font, guiTypeStr, this.x + 105, rowY + 6, -13312, false);
            String coords = String.format("%d,%d,%d", loc.x, loc.y, loc.z);
            guiGraphics.drawString(this.font, coords, this.x + 155, rowY + 6, -7629666, false);
            int colonIdx = loc.blockId.indexOf(58);
            String blockShort = colonIdx != -1 ? loc.blockId.substring(colonIdx + 1) : loc.blockId;
            String displayBlock = blockShort.length() > 12 ? blockShort.substring(0, 10) + ".." : blockShort;
            guiGraphics.drawString(this.font, displayBlock, this.x + 240, rowY + 6, -16711732, false);
            String cdText = (loc.cooldownSeconds > 0 ? loc.cooldownSeconds : 600) + "s";
            guiGraphics.drawString(this.font, cdText, this.x + 330, rowY + 6, -11141291, false);
            int btnX = this.x + 385;
            int btnY = rowY + 4;
            boolean hover = mx >= btnX && mx < btnX + 15 && my >= btnY && my < btnY + 12;
            guiGraphics.fill(btnX, btnY, btnX + 15, btnY + 12, hover ? -52429 : -1426115789);
            this.renderOutline(guiGraphics, btnX, btnY, 15, 12, -1);
            guiGraphics.drawCenteredString(this.font, "-", btnX + 8, btnY + 2, -1);
        }
        int footerY = this.y + 195;
        guiGraphics.drawCenteredString(this.font, String.format("Pagina %d din %d", this.currentPage + 1, maxPages), this.x + 210, footerY + 2, -1);
        boolean prevHover = mx >= this.x + 130 && mx < this.x + 145 && my >= footerY && my < footerY + 12;
        guiGraphics.fill(this.x + 130, footerY, this.x + 145, footerY + 12, prevHover ? 0x60FFFFFF : 0x20FFFFFF);
        this.renderOutline(guiGraphics, this.x + 130, footerY, 15, 12, 0x40FFFFFF);
        guiGraphics.drawCenteredString(this.font, "<", this.x + 138, footerY + 2, -1);
        boolean nextHover = mx >= this.x + 275 && mx < this.x + 290 && my >= footerY && my < footerY + 12;
        guiGraphics.fill(this.x + 275, footerY, this.x + 290, footerY + 12, nextHover ? 0x60FFFFFF : 0x20FFFFFF);
        this.renderOutline(guiGraphics, this.x + 275, footerY, 15, 12, 0x40FFFFFF);
        guiGraphics.drawCenteredString(this.font, ">", this.x + 283, footerY + 2, -1);
        guiGraphics.pose().popPose();
        super.render(guiGraphics, mouseX, mouseY, partialTick);
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        float scale = this.getScale();
        int mx = (int)(mouseX / (double)scale);
        int my = (int)(mouseY / (double)scale);
        int totalEntries = this.locations.size();
        int maxPages = Math.max(1, (int)Math.ceil((double)totalEntries / 6.0));
        int footerY = this.y + 195;
        if (mx >= this.x + 130 && mx < this.x + 145 && my >= footerY && my < footerY + 12) {
            if (this.currentPage > 0) {
                this.playClickSound();
                --this.currentPage;
            }
            return true;
        }
        if (mx >= this.x + 275 && mx < this.x + 290 && my >= footerY && my < footerY + 12) {
            if (this.currentPage < maxPages - 1) {
                this.playClickSound();
                ++this.currentPage;
            }
            return true;
        }
        int startIdx = this.currentPage * 6;
        int endIdx = Math.min(startIdx + 6, totalEntries);
        for (int i = startIdx; i < endIdx; ++i) {
            int rowY = this.y + 40 + (i - startIdx) * 25;
            int btnX = this.x + 385;
            int btnY = rowY + 4;
            if (mx < btnX || mx >= btnX + 15 || my < btnY || my >= btnY + 12) continue;
            this.playClickSound();
            EonLocationManager.EonLocation loc = this.locations.get(i);
            ModMessages.sendToServer(new RemoveLocationPacket(loc.x, loc.y, loc.z, loc.dimension));
            ClientAccess.showNotificationWithSound("Locatie stearsa: " + loc.name, false);
            this.locations.remove(i);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.minecraft != null && this.minecraft.options.keyInventory.isActiveAndMatches(InputConstants.getKey((int)keyCode, (int)scanCode))) {
            this.onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
}
