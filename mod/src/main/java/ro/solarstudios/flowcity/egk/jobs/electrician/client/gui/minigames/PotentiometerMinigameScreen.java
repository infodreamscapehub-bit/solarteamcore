package ro.solarstudios.flowcity.egk.jobs.electrician.client.gui.minigames;

import com.mojang.math.Axis;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import ro.solarstudios.flowcity.egk.jobs.core.registries.ElectricityRegistry;
import ro.solarstudios.flowcity.egk.jobs.electrician.client.gui.minigames.BaseElectricianMinigameScreen;

public class PotentiometerMinigameScreen
extends BaseElectricianMinigameScreen {
    private boolean boardInstalled = false;
    private boolean isDraggingBoard = false;
    private boolean oldFuseRemoved = false;
    private boolean isDraggingOldFuse = false;
    private boolean fuseReplaced = false;
    private String selectedFuseType = "";
    private boolean isDraggingNewFuse = false;
    private String draggingNewFuseType = "";
    private float dialAngle = 0.0f;
    private double voltage = 120.0;
    private int voltageHoldTicks = 0;
    private float binOpenProgress = 0.0f;
    private int dragX = 0;
    private int dragY = 0;
    private String feedbackMsg = "";
    private int feedbackTicks = 0;

    public PotentiometerMinigameScreen() {
        super("potentiometer");
    }

    @Override
    protected void initGame() {
        this.boardInstalled = false;
        this.isDraggingBoard = false;
        this.oldFuseRemoved = false;
        this.isDraggingOldFuse = false;
        this.fuseReplaced = false;
        this.selectedFuseType = "";
        this.isDraggingNewFuse = false;
        this.draggingNewFuseType = "";
        this.dialAngle = 0.0f;
        this.voltage = 120.0;
        this.voltageHoldTicks = 0;
        this.feedbackMsg = "";
        this.feedbackTicks = 0;
        this.binOpenProgress = 0.0f;
    }

    @Override
    protected void renderGame(GuiGraphics graphics, int mouseX, int mouseY) {
        Font font = this.font;
        if (this.feedbackTicks > 0) {
            graphics.drawCenteredString(font, this.feedbackMsg, this.x + 167, this.y + 232, -1096636);
        }
        if (!this.boardInstalled) {
            graphics.drawCenteredString(font, "Trage placa pe controller:", this.x + 167, this.y + 30, -7629666);
            graphics.fill(this.x + 117, this.y + 90, this.x + 217, this.y + 150, 0x11FFFFFF);
            this.renderOutline(graphics, this.x + 117, this.y + 90, 100, 60, 0x30FFFFFF);
            graphics.drawCenteredString(font, "[ SOCL PLACA ]", this.x + 167, this.y + 116, 0x40FFFFFF);
            if (this.isDraggingBoard) {
                graphics.renderFakeItem(new ItemStack((ItemLike)ElectricityRegistry.CIRCUIT_BOARD.get()), this.dragX - 8, this.dragY - 8);
            }
        } else if (!this.oldFuseRemoved) {
            graphics.drawCenteredString(font, "Trage siguranta arsa in cosul de gunoi:", this.x + 167, this.y + 30, -7629666);
            if (this.isDraggingOldFuse) {
                this.drawFuse(graphics, this.dragX, this.dragY - 22, false, "25A");
            } else {
                this.drawFuse(graphics, this.x + 167, this.y + 60, false, "25A");
            }
            int binW = 55;
            int binH = 50;
            int binX = this.x + 360;
            int binY = this.y + 265;
            boolean closeToBin = this.isDraggingOldFuse && this.checkHover(binX - 30, binY - 30, binW + 60, binH + 60, mouseX, mouseY);
            this.binOpenProgress = closeToBin ? Math.min(1.0f, this.binOpenProgress + 0.12f) : Math.max(0.0f, this.binOpenProgress - 0.12f);
            this.drawRoundedPanel(graphics, binX, binY, binW, binH, -14800581, closeToBin ? -1096636 : -10193781);
            for (int sy = binY + 12; sy < binY + binH - 8; sy += 10) {
                graphics.fill(binX + 8, sy, binX + binW - 8, sy + 2, -15788246);
            }
            graphics.drawCenteredString(font, "GUNOI", binX + binW / 2, binY + binH / 2 - 4, closeToBin ? -1096636 : -7035976);
            graphics.pose().pushPose();
            graphics.pose().translate((float)binX + (float)binW / 2.0f, (float)binY + 2.0f, 0.0f);
            graphics.pose().translate(-this.binOpenProgress * 20.0f, -this.binOpenProgress * 5.0f, 0.0f);
            graphics.pose().mulPose(Axis.ZP.rotationDegrees(-this.binOpenProgress * 25.0f));
            graphics.fill(-binW / 2 - 4, -4, binW / 2 + 4, 0, -12102295);
            graphics.fill(-binW / 2, -4, binW / 2, -2, -13418155);
            graphics.fill(-6, -8, 6, -4, -14800581);
            graphics.pose().popPose();
        } else if (!this.fuseReplaced) {
            graphics.drawCenteredString(font, "Siguranta arsa avea valoarea de 25A:", this.x + 167, this.y + 26, -7629666);
            graphics.drawCenteredString(font, "Trage siguranta identica (25A) in soclul liber:", this.x + 167, this.y + 38, -6511697);
            graphics.fill(this.x + 167 - 12, this.y + 60, this.x + 167 + 12, this.y + 60 + 45, 437303681);
            this.renderOutline(graphics, this.x + 167 - 12, this.y + 60, 24, 45, -15681151);
            int trayX = this.x + 67;
            int trayY = this.y + 135;
            graphics.fill(trayX, trayY, trayX + 200, trayY + 58, -14735049);
            this.renderOutline(graphics, trayX, trayY, 200, 58, -13156015);
            if (!(this.selectedFuseType.equals("16A") || this.isDraggingNewFuse && this.draggingNewFuseType.equals("16A"))) {
                this.drawFuse(graphics, trayX + 35, trayY + 6, true, "16A");
            }
            if (!(this.selectedFuseType.equals("25A") || this.isDraggingNewFuse && this.draggingNewFuseType.equals("25A"))) {
                this.drawFuse(graphics, trayX + 100, trayY + 6, true, "25A");
            }
            if (!(this.selectedFuseType.equals("32A") || this.isDraggingNewFuse && this.draggingNewFuseType.equals("32A"))) {
                this.drawFuse(graphics, trayX + 165, trayY + 6, true, "32A");
            }
            if (this.isDraggingNewFuse) {
                this.drawFuse(graphics, this.dragX, this.dragY - 22, true, this.draggingNewFuseType);
            }
        } else {
            graphics.drawCenteredString(font, "Calibreaza potentiometrul la 230V:", this.x + 167, this.y + 30, -7629666);
            this.drawFuse(graphics, this.x + 85, this.y + 90, true, "25A");
            int textCol = Math.abs(this.voltage - 230.0) < 4.0 ? -15681151 : -1096636;
            String voltStr = String.format("%.1f V", this.voltage);
            graphics.fill(this.x + 117, this.y + 50, this.x + 217, this.y + 75, -16578798);
            this.renderOutline(graphics, this.x + 117, this.y + 50, 100, 25, -14735049);
            graphics.drawCenteredString(font, voltStr, this.x + 167, this.y + 58, textCol);
            int dialCX = this.x + 167;
            int dialCY = this.y + 125;
            graphics.fill(dialCX - 22, dialCY - 22, dialCX + 22, dialCY + 22, -13156015);
            graphics.fill(dialCX - 20, dialCY - 20, dialCX + 20, dialCY + 20, -14735049);
            this.renderOutline(graphics, dialCX - 20, dialCY - 20, 40, 40, -6511697);
            double angleRad = Math.toRadians(this.dialAngle);
            int dialLineX = (int)((double)dialCX + Math.cos(angleRad) * 16.0);
            int dialLineY = (int)((double)dialCY + Math.sin(angleRad) * 16.0);
            graphics.fill(dialLineX - 2, dialLineY - 2, dialLineX + 2, dialLineY + 2, -16723201);
            int barW = 180;
            int barX = this.x + 77;
            int barY = this.y + 185;
            graphics.fill(barX, barY, barX + barW, barY + 8, -15656921);
            graphics.fill(barX, barY, barX + (int)((double)barW * ((double)this.voltageHoldTicks / 30.0)), barY + 8, -15681151);
            this.renderOutline(graphics, barX, barY, barW, 8, -13156015);
            graphics.drawCenteredString(font, "Asteapta stabilizare...", this.x + 167, this.y + 172, -6511697);
        }
    }

    private void drawFuse(GuiGraphics graphics, int fx, int fy, boolean working, String label) {
        Font font = this.font;
        graphics.fill(fx - 12, fy, fx + 12, fy + 45, 0x40FFFFFF);
        graphics.fill(fx - 12, fy, fx + 12, fy + 8, -6511697);
        graphics.fill(fx - 12, fy + 37, fx + 12, fy + 45, -6511697);
        if (working) {
            graphics.fill(fx - 1, fy + 8, fx + 1, fy + 37, -137590);
        } else {
            graphics.fill(fx - 1, fy + 8, fx + 1, fy + 18, -15656921);
            graphics.fill(fx - 1, fy + 27, fx + 1, fy + 37, -15656921);
            graphics.fill(fx - 4, fy + 18, fx + 4, fy + 27, -1442840576);
        }
        int ledCol = working ? -15681151 : -8446691;
        graphics.fill(fx - 3, fy + 20, fx + 3, fy + 26, ledCol);
        this.renderOutline(graphics, fx - 3, fy + 20, 6, 6, working ? -13315175 : -1096636);
        graphics.drawCenteredString(font, label, fx, fy + 48, -920071);
    }

    @Override
    protected void tickGame() {
        if (this.feedbackTicks > 0) {
            --this.feedbackTicks;
        }
        if (this.fuseReplaced) {
            if (Math.abs(this.voltage - 230.0) < 4.0) {
                ++this.voltageHoldTicks;
                if (this.soundTicks % 6 == 0) {
                    this.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.8f);
                }
                if (this.voltageHoldTicks >= 30) {
                    this.playSound(SoundEvents.PLAYER_LEVELUP, 1.0f);
                    this.completeMinigame();
                }
            } else {
                this.voltageHoldTicks = 0;
            }
        }
    }

    @Override
    protected boolean gameMouseClicked(int mouseX, int mouseY, int button) {
        if (this.checkElectrocution()) {
            return true;
        }
        if (!this.boardInstalled && this.checkHover(this.x + 373, this.y + 92, 24, 24, mouseX, mouseY)) {
            this.isDraggingBoard = true;
            this.dragX = mouseX;
            this.dragY = mouseY;
            this.playSound(SoundEvents.ITEM_PICKUP, 1.0f);
            if (this.sidebarItems.size() > 1) {
                this.sidebarItems.set(1, ItemStack.EMPTY);
            }
            return true;
        }
        if (this.boardInstalled && !this.oldFuseRemoved && this.checkHover(this.x + 167 - 12, this.y + 60, 24, 45, mouseX, mouseY)) {
            this.isDraggingOldFuse = true;
            this.dragX = mouseX;
            this.dragY = mouseY;
            this.playSound(SoundEvents.ITEM_PICKUP, 1.0f);
            return true;
        }
        if (this.oldFuseRemoved && !this.fuseReplaced && !this.isDraggingNewFuse) {
            int trayX = this.x + 67;
            int trayY = this.y + 135;
            if (this.checkHover(trayX + 35 - 12, trayY + 6, 24, 45, mouseX, mouseY)) {
                this.startDraggingFuse("16A");
                return true;
            }
            if (this.checkHover(trayX + 100 - 12, trayY + 6, 24, 45, mouseX, mouseY)) {
                this.startDraggingFuse("25A");
                return true;
            }
            if (this.checkHover(trayX + 165 - 12, trayY + 6, 24, 45, mouseX, mouseY)) {
                this.startDraggingFuse("32A");
                return true;
            }
        }
        return false;
    }

    private void startDraggingFuse(String type) {
        this.isDraggingNewFuse = true;
        this.draggingNewFuseType = type;
        this.dragX = this.x + 167;
        this.dragY = this.y + 100;
        this.playSound(SoundEvents.ITEM_PICKUP, 1.0f);
    }

    @Override
    protected boolean gameMouseReleased(int mouseX, int mouseY, int button) {
        if (this.isDraggingBoard) {
            this.isDraggingBoard = false;
            if (this.checkHover(this.x + 117, this.y + 90, 100, 60, mouseX, mouseY)) {
                this.playSound(SoundEvents.ARMOR_EQUIP_IRON, 1.1f);
                this.boardInstalled = true;
            } else {
                this.playSound((Holder<SoundEvent>)SoundEvents.NOTE_BLOCK_BASS, 0.6f);
                this.triggerErrorShake();
                if (this.sidebarItems.size() > 1) {
                    this.sidebarItems.set(1, new ItemStack((ItemLike)ElectricityRegistry.CIRCUIT_BOARD.get()));
                }
            }
            return true;
        }
        if (this.isDraggingOldFuse) {
            this.isDraggingOldFuse = false;
            int binX = this.x + 360;
            int binY = this.y + 265;
            if (this.checkHover(binX - 10, binY - 10, 75, 70, mouseX, mouseY)) {
                this.playSound(SoundEvents.ITEM_FRAME_REMOVE_ITEM, 1.2f);
                this.oldFuseRemoved = true;
            } else {
                this.playSound((Holder<SoundEvent>)SoundEvents.NOTE_BLOCK_BASS, 0.6f);
                this.triggerErrorShake();
            }
            return true;
        }
        if (this.isDraggingNewFuse) {
            this.isDraggingNewFuse = false;
            if (this.checkHover(this.x + 167 - 12, this.y + 60, 24, 45, mouseX, mouseY)) {
                if (this.draggingNewFuseType.equals("25A")) {
                    this.playSound(SoundEvents.LEVER_CLICK, 1.4f);
                    this.fuseReplaced = true;
                } else {
                    this.playSound(SoundEvents.GENERIC_EXPLODE, 1.2f);
                    this.feedbackMsg = "Siguranta gresita s-a ars instant! Alege-o pe cea de 25A.";
                    this.feedbackTicks = 45;
                    this.triggerErrorShake();
                }
            } else {
                this.playSound((Holder<SoundEvent>)SoundEvents.NOTE_BLOCK_BASS, 0.6f);
                this.triggerErrorShake();
            }
            return true;
        }
        return false;
    }

    @Override
    protected boolean gameMouseDragged(int mouseX, int mouseY, int button, double dragX, double dragY) {
        if (this.isDraggingBoard || this.isDraggingOldFuse || this.isDraggingNewFuse) {
            this.dragX = mouseX;
            this.dragY = mouseY;
            return true;
        }
        if (this.checkElectrocution()) {
            return true;
        }
        if (this.fuseReplaced) {
            double dx = mouseX - (this.x + 167);
            double dy = mouseY - (this.y + 125);
            this.dialAngle = (float)Math.toDegrees(Math.atan2(dy, dx));
            float normAngle = (this.dialAngle + 360.0f) % 360.0f;
            this.voltage = 100.0 + (double)normAngle / 360.0 * 250.0;
            if (this.soundTicks % 4 == 0) {
                this.playSound(SoundEvents.COMPARATOR_CLICK, 1.0f);
            }
            return true;
        }
        return false;
    }

    @Override
    protected double getMeasurement(int mouseX, int mouseY, String mode) {
        if (!this.boardInstalled) {
            return -1.0;
        }
        if (!this.fuseReplaced) {
            if (this.checkHover(this.x + 167 - 12, this.y + 60, 24, 45, mouseX, mouseY)) {
                if (mode.equals("R")) {
                    return 999.9;
                }
                if (mode.equals("V")) {
                    return this.mainPowerOn ? 220.0 : 0.0;
                }
                return 0.0;
            }
        } else if (this.checkHover(this.x + 167 - 25, this.y + 125 - 25, 50, 50, mouseX, mouseY)) {
            if (mode.equals("V")) {
                return this.mainPowerOn ? this.voltage : 0.0;
            }
            if (mode.equals("A")) {
                return this.mainPowerOn ? 5500.0 / this.voltage : 0.0;
            }
            if (mode.equals("R")) {
                return this.voltage / 5.0;
            }
        }
        return -1.0;
    }

    @Override
    protected String getMinigameTitle() {
        return "Calibrare & Sigurante Box";
    }
}
