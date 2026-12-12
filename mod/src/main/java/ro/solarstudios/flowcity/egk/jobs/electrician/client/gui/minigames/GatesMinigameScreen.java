package ro.solarstudios.flowcity.egk.jobs.electrician.client.gui.minigames;

import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import ro.solarstudios.flowcity.egk.jobs.core.registries.ElectricityRegistry;
import ro.solarstudios.flowcity.egk.jobs.electrician.client.gui.minigames.BaseElectricianMinigameScreen;
import ro.solarstudios.flowcity.egk.jobs.electrician.logic.ElectricianDeliveryListener;

public class GatesMinigameScreen
extends BaseElectricianMinigameScreen {
    private boolean boardInstalled = false;
    private boolean isDraggingBoard = false;
    private boolean wrenchEquipped = false;
    private boolean gateOutputSolved = false;
    private float solderProgress = 0.0f;
    private boolean tracesComplete = false;
    private int dragX = 0;
    private int dragY = 0;
    private String feedbackMsg = "";
    private int feedbackTicks = 0;
    private float currentTuning = 20.0f;
    private float targetTuning = 65.0f;
    private float stableProgress = 0.0f;
    private float fluctuationOffset = 0.0f;
    private boolean isDraggingSlider = false;

    public GatesMinigameScreen() {
        super("gates");
    }

    @Override
    protected void initSidebarItems() {
        this.sidebarItems.clear();
        this.sidebarItems.add(new ItemStack((ItemLike)ElectricityRegistry.WIRE.get()));
        List<Item> req = ElectricianDeliveryListener.getRequiredItemsForMinigame(this.minigameType);
        for (Item item : req) {
            this.sidebarItems.add(new ItemStack((ItemLike)item));
        }
    }

    @Override
    protected void initGame() {
        this.boardInstalled = false;
        this.isDraggingBoard = false;
        this.wrenchEquipped = false;
        this.gateOutputSolved = false;
        this.tracesComplete = false;
        this.feedbackMsg = "";
        this.feedbackTicks = 0;
        this.solderProgress = 0.0f;
        this.currentTuning = 15.0f + (float)Math.random() * 15.0f;
        this.targetTuning = 45.0f + (float)Math.random() * 40.0f;
        this.stableProgress = 0.0f;
        this.fluctuationOffset = 0.0f;
        this.isDraggingSlider = false;
    }

    @Override
    protected void renderGame(GuiGraphics graphics, int mouseX, int mouseY) {
        Font font = this.font;
        int boardX = this.x + 50;
        int boardY = this.y + 70;
        if (this.feedbackTicks > 0) {
            graphics.drawCenteredString(font, this.feedbackMsg, this.x + 167, this.y + 232, -1096636);
        }
        if (!this.boardInstalled) {
            graphics.drawCenteredString(font, "Trage placa de circuit pe masa pentru reparatii:", this.x + 167, this.y + 30, -7629666);
            graphics.fill(boardX, boardY, boardX + 230, boardY + 135, 0x11FFFFFF);
            this.renderOutline(graphics, boardX, boardY, 230, 135, 0x30FFFFFF);
            graphics.drawCenteredString(font, "[ MASA DE LUCRU ]", this.x + 167, this.y + 125, 0x40FFFFFF);
            if (this.isDraggingBoard) {
                graphics.renderFakeItem(new ItemStack((ItemLike)ElectricityRegistry.CIRCUIT_BOARD.get()), this.dragX - 8, this.dragY - 8);
            }
        } else if (!this.tracesComplete) {
            graphics.drawCenteredString(font, "Traseaza firul pe arhitectura respectiva:", this.x + 167, this.y + 29, -7629666);
            graphics.drawCenteredString(font, "(Nu atinge marginile traseului!):", this.x + 167, this.y + 41, -6511697);
            graphics.fill(boardX, boardY, boardX + 230, boardY + 135, -15445203);
            this.renderOutline(graphics, boardX, boardY, 230, 135, -15368131);
            this.drawSolderedPath(graphics, boardX, boardY, 845.0f, -12381177);
            this.drawSolderedPath(graphics, boardX, boardY, this.solderProgress, -1906448);
            graphics.fill(boardX + 15 - 4, boardY + 20 - 4, boardX + 15 + 4, boardY + 20 + 4, -278748);
            graphics.drawString(font, "START", boardX + 24, boardY + 16, -278748, false);
            graphics.fill(boardX + 15 - 4, boardY + 115 - 4, boardX + 15 + 4, boardY + 115 + 4, -15681151);
            graphics.drawString(font, "TINTA", boardX + 24, boardY + 111, -15681151, false);
            int pct = (int)(this.solderProgress / 845.0f * 100.0f);
            graphics.drawCenteredString(font, "Progres: " + pct + "%", boardX + 115, boardY + 123, -13315175);
        } else {
            graphics.drawCenteredString(font, "Regleaza tensiunea pentru a stabiliza circuitul:", this.x + 167, this.y + 29, -7629666);
            graphics.drawCenteredString(font, "(Trage de cursor pana cand voltajul devine stabil):", this.x + 167, this.y + 41, -6511697);
            graphics.fill(boardX, boardY, boardX + 230, boardY + 135, -15445203);
            this.renderOutline(graphics, boardX, boardY, 230, 135, -15368131);
            int screenX = boardX + 15;
            int screenY = boardY + 15;
            int screenW = 200;
            int screenH = 55;
            graphics.fill(screenX, screenY, screenX + screenW, screenY + screenH, -15788246);
            this.renderOutline(graphics, screenX, screenY, screenW, screenH, -13418155);
            float currentValue = this.currentTuning + this.fluctuationOffset;
            float currentVolts = 180.0f + currentValue * 1.0f;
            float targetVolts = 180.0f + this.targetTuning * 1.0f;
            graphics.drawString(font, "VOLTAJ ACTUAL:", screenX + 10, screenY + 8, -7035976, false);
            String voltStr = String.format(Locale.US, "%.1f V", Float.valueOf(currentVolts));
            int voltCol = Math.abs(currentValue - this.targetTuning) <= 3.5f ? -15681151 : -1096636;
            graphics.drawString(font, voltStr, screenX + 110, screenY + 8, voltCol, false);
            graphics.drawString(font, "VOLTAJ TINTA:", screenX + 10, screenY + 22, -7035976, false);
            String targetStr = String.format(Locale.US, "%.1f V", Float.valueOf(targetVolts));
            graphics.drawString(font, targetStr, screenX + 110, screenY + 22, -16723201, false);
            graphics.drawString(font, "STABILIZARE:", screenX + 10, screenY + 38, -7035976, false);
            graphics.fill(screenX + 90, screenY + 39, screenX + 190, screenY + 45, -14800581);
            int progressW = (int)this.stableProgress;
            graphics.fill(screenX + 90, screenY + 39, screenX + 90 + progressW, screenY + 45, -15681151);
            this.renderOutline(graphics, screenX + 90, screenY + 39, 100, 6, -12102295);
            int sliderX = boardX + 20;
            int sliderY = boardY + 95;
            int sliderW = 190;
            int sliderH = 10;
            graphics.fill(sliderX, sliderY, sliderX + sliderW, sliderY + sliderH, -15788246);
            this.renderOutline(graphics, sliderX, sliderY, sliderW, sliderH, -13418155);
            int targetZoneX = sliderX + (int)((this.targetTuning - 3.5f) / 100.0f * (float)(sliderW - 12));
            int targetZoneW = (int)(0.07f * (float)(sliderW - 12));
            targetZoneW = Math.max(targetZoneW, 6);
            graphics.fill(targetZoneX, sliderY + 1, targetZoneX + targetZoneW, sliderY + sliderH - 1, 1343273345);
            int knobX = sliderX + (int)(this.currentTuning / 100.0f * (float)(sliderW - 12));
            graphics.fill(knobX, sliderY - 3, knobX + 12, sliderY + sliderH + 3, -7035976);
            graphics.fill(knobX + 1, sliderY - 2, knobX + 11, sliderY + sliderH + 2, -1906448);
            this.renderOutline(graphics, knobX, sliderY - 3, 12, sliderH + 6, -12102295);
            graphics.fill(knobX + 5, sliderY - 1, knobX + 7, sliderY + sliderH + 1, -13418155);
        }
        if (this.wrenchEquipped) {
            graphics.renderFakeItem(new ItemStack((ItemLike)ElectricityRegistry.WIRE.get()), mouseX - 8, mouseY - 8);
        }
    }

    private int[] getPathPoint(int boardX, int boardY, float progress) {
        int targetY;
        int targetX;
        if (progress < 200.0f) {
            targetX = boardX + 15 + (int)progress;
            targetY = boardY + 20;
        } else if (progress < 230.0f) {
            targetX = boardX + 215;
            targetY = boardY + 20 + (int)(progress - 200.0f);
        } else if (progress < 405.0f) {
            targetX = boardX + 215 - (int)(progress - 230.0f);
            targetY = boardY + 50;
        } else if (progress < 440.0f) {
            targetX = boardX + 40;
            targetY = boardY + 50 + (int)(progress - 405.0f);
        } else if (progress < 615.0f) {
            targetX = boardX + 40 + (int)(progress - 440.0f);
            targetY = boardY + 85;
        } else if (progress < 645.0f) {
            targetX = boardX + 215;
            targetY = boardY + 85 + (int)(progress - 615.0f);
        } else {
            targetX = boardX + 215 - (int)(progress - 645.0f);
            targetY = boardY + 115;
        }
        return new int[]{targetX, targetY};
    }

    private void drawSolderedPath(GuiGraphics graphics, int boardX, int boardY, float progress, int color) {
        float seg6;
        float seg5;
        float seg4;
        float seg3;
        float seg2;
        float seg1;
        if (progress <= 0.0f) {
            return;
        }
        float seg0 = Math.min(progress, 200.0f);
        if (seg0 > 0.0f) {
            graphics.fill(boardX + 15 - 2, boardY + 20 - 2, boardX + 15 + (int)seg0 + 2, boardY + 20 + 2, color);
        }
        if ((seg1 = Math.min(Math.max(0.0f, progress - 200.0f), 30.0f)) > 0.0f) {
            graphics.fill(boardX + 215 - 2, boardY + 20 - 2, boardX + 215 + 2, boardY + 20 + (int)seg1 + 2, color);
        }
        if ((seg2 = Math.min(Math.max(0.0f, progress - 230.0f), 175.0f)) > 0.0f) {
            graphics.fill(boardX + 215 - (int)seg2 - 2, boardY + 50 - 2, boardX + 215 + 2, boardY + 50 + 2, color);
        }
        if ((seg3 = Math.min(Math.max(0.0f, progress - 405.0f), 35.0f)) > 0.0f) {
            graphics.fill(boardX + 40 - 2, boardY + 50 - 2, boardX + 40 + 2, boardY + 50 + (int)seg3 + 2, color);
        }
        if ((seg4 = Math.min(Math.max(0.0f, progress - 440.0f), 175.0f)) > 0.0f) {
            graphics.fill(boardX + 40 - 2, boardY + 85 - 2, boardX + 40 + (int)seg4 + 2, boardY + 85 + 2, color);
        }
        if ((seg5 = Math.min(Math.max(0.0f, progress - 615.0f), 30.0f)) > 0.0f) {
            graphics.fill(boardX + 215 - 2, boardY + 85 - 2, boardX + 215 + 2, boardY + 85 + (int)seg5 + 2, color);
        }
        if ((seg6 = Math.min(Math.max(0.0f, progress - 645.0f), 200.0f)) > 0.0f) {
            graphics.fill(boardX + 215 - (int)seg6 - 2, boardY + 115 - 2, boardX + 215 + 2, boardY + 115 + 2, color);
        }
    }

    private void drawGateSlot(GuiGraphics graphics, int gx, int gy, String type, boolean active) {
        Font font = this.font;
        graphics.fill(gx, gy, gx + 40, gy + 30, active ? -14800581 : -15788246);
        this.renderOutline(graphics, gx, gy, 40, 30, active ? -16723201 : -12102295);
        for (int py = gy + 4; py < gy + 30; py += 6) {
            graphics.fill(gx - 2, py, gx, py + 2, -7035976);
            graphics.fill(gx + 40, py, gx + 42, py + 2, -7035976);
        }
        graphics.drawCenteredString(font, type, gx + 20, gy + 11, -1);
    }

    private void drawWireLine(GuiGraphics graphics, int x1, int y1, int x2, int y2, int color) {
        int midX = x1 + (x2 - x1) / 2;
        graphics.fill(x1, y1 - 1, midX, y1 + 1, color);
        if (y1 < y2) {
            graphics.fill(midX - 1, y1, midX + 1, y2, color);
        } else {
            graphics.fill(midX - 1, y2, midX + 1, y1, color);
        }
        graphics.fill(midX, y2 - 1, x2, y2 + 1, color);
    }

    @Override
    protected void tickGame() {
        if (this.feedbackTicks > 0) {
            --this.feedbackTicks;
        }
        if (this.tracesComplete && !this.gateOutputSolved) {
            this.fluctuationOffset = (float)Math.sin((float)this.soundTicks * 0.45f) * 2.8f;
            float currentValue = this.currentTuning + this.fluctuationOffset;
            if (Math.abs(currentValue - this.targetTuning) <= 3.5f) {
                this.stableProgress = Math.min(100.0f, this.stableProgress + 2.0f);
                if (this.stableProgress >= 100.0f) {
                    this.gateOutputSolved = true;
                    this.playSound(SoundEvents.PLAYER_LEVELUP, 1.0f);
                    this.completeMinigame();
                }
            } else {
                this.stableProgress = Math.max(0.0f, this.stableProgress - 1.2f);
            }
        }
    }

    @Override
    protected boolean gameMouseClicked(int mouseX, int mouseY, int button) {
        int sliderY;
        int sliderW;
        int sliderX;
        int knobX;
        int boardX = this.x + 50;
        int boardY = this.y + 70;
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
        if (this.boardInstalled && !this.tracesComplete && this.checkHover(this.x + 373, this.y + 48, 24, 24, mouseX, mouseY)) {
            this.wrenchEquipped = !this.wrenchEquipped;
            this.playSound(SoundEvents.ITEM_PICKUP, 1.0f);
            if (this.wrenchEquipped) {
                if (this.sidebarItems.size() > 0) {
                    this.sidebarItems.set(0, ItemStack.EMPTY);
                }
            } else if (this.sidebarItems.size() > 0) {
                this.sidebarItems.set(0, new ItemStack((ItemLike)ElectricityRegistry.WIRE.get()));
            }
            return true;
        }
        if (this.boardInstalled && !this.tracesComplete && this.wrenchEquipped && this.checkHover(boardX, boardY, 230, 135, mouseX, mouseY)) {
            int[] target = this.getPathPoint(boardX, boardY, this.solderProgress);
            double dist = Math.sqrt(Math.pow(mouseX - target[0], 2.0) + Math.pow(mouseY - target[1], 2.0));
            if (dist <= 16.0) {
                this.playSound(SoundEvents.FIRE_EXTINGUISH, 1.0f);
            } else {
                this.playSound((Holder<SoundEvent>)SoundEvents.NOTE_BLOCK_BASS, 0.5f);
                this.feedbackMsg = "Incepe din punctul marcat!";
                this.feedbackTicks = 35;
                this.triggerErrorShake();
            }
            return true;
        }
        if (this.tracesComplete && !this.gateOutputSolved && (this.checkHover((knobX = (sliderX = boardX + 20) + (int)(this.currentTuning / 100.0f * (float)((sliderW = 190) - 12))) - 4, (sliderY = boardY + 95) - 5, 20, 20, mouseX, mouseY) || this.checkHover(sliderX, sliderY - 3, sliderW, 16, mouseX, mouseY))) {
            this.isDraggingSlider = true;
            this.updateSliderTuning(mouseX, sliderX, sliderW);
            this.playSound(SoundEvents.LEVER_CLICK, 0.8f);
            return true;
        }
        return false;
    }

    @Override
    protected boolean gameMouseReleased(int mouseX, int mouseY, int button) {
        int boardX = this.x + 50;
        int boardY = this.y + 70;
        if (this.isDraggingBoard) {
            this.isDraggingBoard = false;
            if (this.checkHover(boardX, boardY, 230, 135, mouseX, mouseY)) {
                this.playSound(SoundEvents.ANVIL_PLACE, 1.1f);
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
        if (this.isDraggingSlider) {
            this.isDraggingSlider = false;
            this.playSound(SoundEvents.LEVER_CLICK, 0.6f);
            return true;
        }
        return false;
    }

    @Override
    protected boolean gameMouseDragged(int mouseX, int mouseY, int button, double dragX, double dragY) {
        int boardX = this.x + 50;
        int boardY = this.y + 70;
        if (this.isDraggingBoard) {
            this.dragX = mouseX;
            this.dragY = mouseY;
            return true;
        }
        if (this.boardInstalled && !this.tracesComplete) {
            if (this.wrenchEquipped) {
                int[] target = this.getPathPoint(boardX, boardY, this.solderProgress);
                double dist = Math.sqrt(Math.pow(mouseX - target[0], 2.0) + Math.pow(mouseY - target[1], 2.0));
                double dev = 0.0;
                dev = this.solderProgress < 200.0f ? (double)Math.abs(mouseY - (boardY + 20)) : (this.solderProgress < 230.0f ? (double)Math.abs(mouseX - (boardX + 215)) : (this.solderProgress < 405.0f ? (double)Math.abs(mouseY - (boardY + 50)) : (this.solderProgress < 440.0f ? (double)Math.abs(mouseX - (boardX + 40)) : (this.solderProgress < 615.0f ? (double)Math.abs(mouseY - (boardY + 85)) : (this.solderProgress < 645.0f ? (double)Math.abs(mouseX - (boardX + 215)) : (double)Math.abs(mouseY - (boardY + 115)))))));
                if (dev > 14.0) {
                    if (this.feedbackTicks == 0) {
                        this.playSound((Holder<SoundEvent>)SoundEvents.NOTE_BLOCK_BASS, 0.6f);
                        this.feedbackMsg = "Abatere de la traseu!";
                        this.feedbackTicks = 35;
                        this.triggerErrorShake();
                        this.solderProgress = Math.max(0.0f, this.solderProgress - 40.0f);
                    }
                    return true;
                }
                if (dist <= 20.0) {
                    float delta = 0.0f;
                    if (this.solderProgress < 200.0f) {
                        if (mouseX > target[0]) {
                            delta = mouseX - target[0];
                        }
                    } else if (this.solderProgress < 230.0f) {
                        if (mouseY > target[1]) {
                            delta = mouseY - target[1];
                        }
                    } else if (this.solderProgress < 405.0f) {
                        if (mouseX < target[0]) {
                            delta = target[0] - mouseX;
                        }
                    } else if (this.solderProgress < 440.0f) {
                        if (mouseY > target[1]) {
                            delta = mouseY - target[1];
                        }
                    } else if (this.solderProgress < 615.0f) {
                        if (mouseX > target[0]) {
                            delta = mouseX - target[0];
                        }
                    } else if (this.solderProgress < 645.0f) {
                        if (mouseY > target[1]) {
                            delta = mouseY - target[1];
                        }
                    } else if (mouseX < target[0]) {
                        delta = target[0] - mouseX;
                    }
                    if (delta > 0.0f) {
                        delta = Math.min(delta, 10.0f);
                        this.solderProgress = Math.min(845.0f, this.solderProgress + delta);
                        if (this.soundTicks % 3 == 0) {
                            this.playSound(SoundEvents.FIRE_EXTINGUISH, 1.2f);
                        }
                    }
                }
                if (this.solderProgress >= 845.0f) {
                    this.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.0f);
                    this.tracesComplete = true;
                    this.wrenchEquipped = false;
                    if (this.sidebarItems.size() > 0) {
                        this.sidebarItems.set(0, new ItemStack((ItemLike)ElectricityRegistry.WIRE.get()));
                    }
                }
                return true;
            }
            if (this.checkHover(boardX, boardY, 230, 135, mouseX, mouseY)) {
                if (this.feedbackTicks == 0) {
                    this.playSound((Holder<SoundEvent>)SoundEvents.NOTE_BLOCK_BASS, 0.5f);
                    this.feedbackMsg = "Echipeaza firul (din dreapta) mai intai!";
                    this.feedbackTicks = 35;
                }
                return true;
            }
        }
        if (this.tracesComplete && !this.gateOutputSolved && this.isDraggingSlider) {
            int sliderX = boardX + 20;
            int sliderW = 190;
            this.updateSliderTuning(mouseX, sliderX, sliderW);
            return true;
        }
        return false;
    }

    private void updateSliderTuning(int mouseX, int sliderX, int sliderW) {
        float pct = (float)(mouseX - (sliderX + 6)) / (float)(sliderW - 12);
        this.currentTuning = Math.max(0.0f, Math.min(100.0f, pct * 100.0f));
    }

    @Override
    protected String getMinigameTitle() {
        return "Logic Circuit Etching";
    }

    @Override
    protected String getSidebarSlotDesc(int slotIndex) {
        return slotIndex == 0 ? "Fir" : "Piesa";
    }
}
