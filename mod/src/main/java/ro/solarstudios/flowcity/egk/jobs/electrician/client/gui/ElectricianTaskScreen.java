package ro.solarstudios.flowcity.egk.jobs.electrician.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.electrician.network.packet.PacketRequestElectricianAction;

public class ElectricianTaskScreen
extends Screen {
    private static final int GUI_WIDTH = 320;
    private static final int GUI_HEIGHT = 220;
    private static final float TARGET_PROPORTION = 0.4f;
    private int guiLeft;
    private int guiTop;
    private long lastClickTime = 0L;
    private long openTime = 0L;
    private boolean animationActive = true;

    public ElectricianTaskScreen() {
        super((Component)Component.literal((String)"Sarcini Electrician"));
    }

    private float getScale() {
        long windowWidth = Minecraft.getInstance().getWindow().getWidth();
        double guiScale = Minecraft.getInstance().getWindow().getGuiScale();
        float physicalTarget = (float)windowWidth * 0.4f;
        return physicalTarget / (320.0f * (float)guiScale);
    }

    protected void init() {
        super.init();
        float scale = this.getScale();
        int scaledW = (int)((float)this.width / scale);
        int scaledH = (int)((float)this.height / scale);
        this.guiLeft = (scaledW - 320) / 2;
        this.guiTop = (scaledH - 220) / 2;
        this.openTime = System.currentTimeMillis();
        this.animationActive = true;
    }

    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        this.renderBackground(graphics);
        float scale = this.getScale();
        int mx = (int)((float)mouseX / scale);
        int my = (int)((float)mouseY / scale);
        graphics.pose().pushPose();
        graphics.pose().scale(scale, scale, 1.0f);
        if (this.animationActive) {
            long elapsed = System.currentTimeMillis() - this.openTime;
            float progress = Math.min(1.0f, (float)elapsed / 150.0f);
            float animScale = 0.95f + 0.05f * progress;
            int scaledW = (int)((float)this.width / scale);
            int scaledH = (int)((float)this.height / scale);
            float cx = (float)scaledW / 2.0f;
            float cy = (float)scaledH / 2.0f;
            graphics.pose().translate(cx, cy, 0.0f);
            graphics.pose().scale(animScale, animScale, 1.0f);
            graphics.pose().translate(-cx, -cy, 0.0f);
            if (progress >= 1.0f) {
                this.animationActive = false;
            }
        }
        this.drawRoundedPanel(graphics, this.guiLeft - 1, this.guiTop - 1, 322, 222, 369025323, 0);
        this.drawRoundedGradientPanel(graphics, this.guiLeft, this.guiTop, 320, 220, -233562576, -234089952, 0x40FFFFFF);
        Font font = this.font;
        String titleText = "FISA DE LUCRU: ELECTRICIAN";
        int titleW = font.width(titleText) + 16;
        int titleX = this.guiLeft + (320 - titleW) / 2;
        this.drawRoundedPanel(graphics, titleX, this.guiTop - 8, titleW, 16, -15986144, -73429);
        graphics.drawCenteredString(font, titleText, this.guiLeft + 160, this.guiTop - 4, -73429);
        graphics.drawCenteredString(font, "Selecteaza o sarcina pentru a porni GPS-ul:", this.guiLeft + 160, this.guiTop + 16, -7035976);
        int totalTasks = ClientAccess.electricianTotalTasks;
        int startY = this.guiTop + 34;
        int itemH = 18;
        if (totalTasks <= 0) {
            graphics.drawCenteredString(font, "Nu ai nicio sarcina activa!", this.guiLeft + 160, this.guiTop + 80, -1096636);
        } else {
            int itemY;
            for (int i = 0; i < totalTasks && (itemY = startY + i * (itemH + 2)) + itemH <= this.guiTop + 220 - 25; ++i) {
                int badgeTextCol;
                int badgeBorder;
                int badgeBg;
                int textCol;
                int borderCol;
                int itemBg;
                boolean isHovered;
                boolean isCompleted = (ClientAccess.electricianCompletedBitmask & 1 << i) != 0;
                boolean isActive = i == ClientAccess.electricianActiveTaskIndex;
                isHovered = mx >= this.guiLeft + 15 && mx <= this.guiLeft + 320 - 15 && my >= itemY && my <= itemY + itemH;
                itemBg = isCompleted ? (isHovered ? 1611708801 : 806402433) : (isActive ? (isHovered ? 1627316523 : 822010155) : (isHovered ? 0x25FFFFFF : 0x10FFFFFF));
                borderCol = isCompleted ? (isHovered ? -13315175 : -16411031) : (isActive ? (isHovered ? -86 : -2525434) : (isHovered ? -1906448 : -12102295));
                textCol = isCompleted ? -3015963 : (isActive ? -68665 : (isHovered ? -920071 : -7035976));
                if (isHovered && isActive) {
                    this.drawRoundedPanel(graphics, this.guiLeft + 13, itemY - 1, 294, itemH + 2, 369025323, 0);
                } else if (isHovered && isCompleted) {
                    this.drawRoundedPanel(graphics, this.guiLeft + 13, itemY - 1, 294, itemH + 2, 353417601, 0);
                }
                this.drawRoundedPanel(graphics, this.guiLeft + 15, itemY, 290, itemH, itemBg, borderCol);
                int badgeW = 60;
                int badgeH = 12;
                int badgeX = this.guiLeft + 320 - 20 - badgeW;
                int badgeY = itemY + (itemH - badgeH) / 2;
                badgeBg = isCompleted ? -16359610 : (isActive ? -8899313 : -13418155);
                badgeBorder = isCompleted ? -15681151 : (isActive ? -680437 : -12102295);
                badgeTextCol = isCompleted ? -3015963 : (isActive ? -68665 : -1906448);
                String statusStr = isCompleted ? "Finalizat" : (isActive ? "Activ" : "Asteptare");
                this.drawRoundedPanel(graphics, badgeX, badgeY, badgeW, badgeH, badgeBg, badgeBorder);
                graphics.drawCenteredString(font, statusStr, badgeX + badgeW / 2, badgeY + (badgeH - 8) / 2, badgeTextCol);
                String minigameName = this.getFriendlyMinigameName(i);
                String taskText = "Locatia " + (i + 1) + ": " + minigameName;
                int maxTextWidth = badgeX - (this.guiLeft + 22) - 8;
                if (font.width(taskText) > maxTextWidth) {
                    taskText = font.plainSubstrByWidth(taskText, maxTextWidth - 10) + "...";
                }
                graphics.drawString(font, taskText, this.guiLeft + 22, itemY + 5, textCol, false);
            }
        }
        int btnW = 80;
        int btnH = 16;
        int btnX = this.guiLeft + (320 - btnW) / 2;
        int btnY = this.guiTop + 220 - 22;
        this.drawModernButton(graphics, btnX, btnY, btnW, btnH, "Inchide", -1096636, mx, my, true);
        super.render(graphics, mx, my, partialTicks);
        graphics.pose().popPose();
    }

    private String getFriendlyMinigameName(int index) {
        switch (index % 10) {
            case 0: {
                return "Lipire & Taiere Fire";
            }
            case 1: {
                return "Schimbare Procesor";
            }
            case 2: {
                return "Reparare Ecran Tableta";
            }
            case 3: {
                return "Sigurante & Calibrare";
            }
            case 4: {
                return "Izolatori Stalp";
            }
            case 5: {
                return "Bobinare Transformator";
            }
            case 6: {
                return "Echilibrare Faze Cabina";
            }
            case 7: {
                return "Rotor Turbina Eoliana";
            }
            case 8: {
                return "Logica Portilor Workbench";
            }
            case 9: {
                return "Conectare Retea Inalta Tensiune";
            }
        }
        return "Reparatii Generale";
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int itemY;
        int my;
        int btnW = 80;
        int btnX = this.guiLeft + (320 - btnW) / 2;
        int btnY = this.guiTop + 220 - 22;
        int btnH = 16;
        double scale = this.getScale();
        int mx = (int)(mouseX / scale);
        if (this.checkHover(btnX, btnY, btnW, btnH, mx, my = (int)(mouseY / scale))) {
            this.playClickSound();
            this.onClose();
            return true;
        }
        int totalTasks = ClientAccess.electricianTotalTasks;
        int startY = this.guiTop + 34;
        int itemH = 18;
        for (int i = 0; i < totalTasks && (itemY = startY + i * (itemH + 2)) + itemH <= this.guiTop + 220 - 25; ++i) {
            boolean isCompleted;
            isCompleted = (ClientAccess.electricianCompletedBitmask & 1 << i) != 0;
            if (isCompleted || !this.checkHover(this.guiLeft + 15, itemY, 290, itemH, mx, my)) continue;
            long now = System.currentTimeMillis();
            if (now - this.lastClickTime < 1500L) {
                return false;
            }
            this.lastClickTime = now;
            this.playClickSound();
            ModNetwork.sendToServer(new PacketRequestElectricianAction("SELECT_TASK:" + i));
            this.onClose();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private boolean checkHover(int bx, int by, int bw, int bh, double mx, double my) {
        return mx >= (double)bx && mx <= (double)(bx + bw) && my >= (double)by && my <= (double)(by + bh);
    }

    private void drawModernButton(GuiGraphics g, int bx, int by, int bw, int bh, String text, int color, int mx, int my, boolean enabled) {
        if (!enabled) {
            this.drawRoundedPanel(g, bx, by, bw, bh, -15066598, -14013910);
            g.drawCenteredString(this.font, text, bx + bw / 2, by + (bh - 8) / 2, -11840157);
            return;
        }
        boolean hover = this.checkHover(bx, by, bw, bh, mx, my);
        if (hover) {
            this.drawRoundedPanel(g, bx - 1, by - 1, bw + 2, bh + 2, 0x15FFFFFF, 0);
        }
        int bg = hover ? -14009771 : -14800326;
        int border = hover ? color : 0x40FFFFFF | color & 0xFFFFFF;
        this.drawRoundedPanel(g, bx, by, bw, bh, bg, border);
        g.fill(bx + 2, by + 1, bx + bw - 2, by + 2, color);
        int textCol = hover ? -1 : -3418655;
        g.drawCenteredString(this.font, text, bx + bw / 2, by + (bh - 8) / 2, textCol);
    }

    private void renderOutline(GuiGraphics graphics, int ox, int oy, int ow, int oh, int color) {
        graphics.fill(ox, oy, ox + ow, oy + 1, color);
        graphics.fill(ox, oy + oh - 1, ox + ow, oy + oh, color);
        graphics.fill(ox, oy + 1, ox + 1, oy + oh - 1, color);
        graphics.fill(ox + ow - 1, oy + 1, ox + ow, oy + oh - 1, color);
    }

    private void drawRoundedPanel(GuiGraphics graphics, int ox, int oy, int ow, int oh, int fillColor, int borderColor) {
        graphics.fill(ox + 2, oy, ox + ow - 2, oy + oh, fillColor);
        graphics.fill(ox, oy + 2, ox + ow, oy + oh - 2, fillColor);
        graphics.fill(ox + 1, oy + 1, ox + ow - 1, oy + oh - 1, fillColor);
        if ((borderColor & 0xFF000000) != 0) {
            graphics.fill(ox + 2, oy, ox + ow - 2, oy + 1, borderColor);
            graphics.fill(ox + 2, oy + oh - 1, ox + ow - 2, oy + oh, borderColor);
            graphics.fill(ox, oy + 2, ox + 1, oy + oh - 2, borderColor);
            graphics.fill(ox + ow - 1, oy + 2, ox + ow, oy + oh - 2, borderColor);
            graphics.fill(ox + 1, oy + 1, ox + 2, oy + 2, borderColor);
            graphics.fill(ox + ow - 2, oy + 1, ox + ow - 1, oy + 2, borderColor);
            graphics.fill(ox + 1, oy + oh - 2, ox + 2, oy + oh - 1, borderColor);
            graphics.fill(ox + ow - 2, oy + oh - 2, ox + ow - 1, oy + oh - 1, borderColor);
        }
    }

    private void drawRoundedGradientPanel(GuiGraphics graphics, int ox, int oy, int ow, int oh, int colorFrom, int colorTo, int borderColor) {
        graphics.fillGradient(ox + 2, oy, ox + ow - 2, oy + 1, colorFrom, colorFrom);
        graphics.fillGradient(ox + 1, oy + 1, ox + ow - 1, oy + 2, colorFrom, colorFrom);
        graphics.fillGradient(ox, oy + 2, ox + ow, oy + oh - 2, colorFrom, colorTo);
        graphics.fillGradient(ox + 1, oy + oh - 2, ox + ow - 1, oy + oh - 1, colorTo, colorTo);
        graphics.fillGradient(ox + 2, oy + oh - 1, ox + ow - 2, oy + oh, colorTo, colorTo);
        if ((borderColor & 0xFF000000) != 0) {
            graphics.fill(ox + 2, oy, ox + ow - 2, oy + 1, borderColor);
            graphics.fill(ox + 2, oy + oh - 1, ox + ow - 2, oy + oh, borderColor);
            graphics.fill(ox, oy + 2, ox + 1, oy + oh - 2, borderColor);
            graphics.fill(ox + ow - 1, oy + 2, ox + ow, oy + oh - 2, borderColor);
            graphics.fill(ox + 1, oy + 1, ox + 2, oy + 2, borderColor);
            graphics.fill(ox + ow - 2, oy + 1, ox + ow - 1, oy + 2, borderColor);
            graphics.fill(ox + 1, oy + oh - 2, ox + 2, oy + oh - 1, borderColor);
            graphics.fill(ox + ow - 2, oy + oh - 2, ox + ow - 1, oy + oh - 1, borderColor);
        }
    }

    private void playClickSound() {
        Minecraft.getInstance().getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((Holder)SoundEvents.UI_BUTTON_CLICK, (float)1.0f));
    }

    public boolean isPauseScreen() {
        return false;
    }
}
