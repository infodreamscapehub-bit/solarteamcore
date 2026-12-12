package ro.solarstudios.flowcity.egk.jobs.hoteon.client;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;
import ro.solarstudios.flowcity.egk.jobs.hoteon.block.AntennaType;
import ro.solarstudios.flowcity.egk.jobs.hoteon.item.ModItems;
import ro.solarstudios.flowcity.egk.jobs.hoteon.network.ModMessages;
import ro.solarstudios.flowcity.egk.jobs.hoteon.network.packet.ThiefActionPacket;

public class EonThiefScreen
extends Screen {
    private static final ResourceLocation CLOSED_PANEL_TEXTURE = new ResourceLocation("hoteon", "textures/gui/closed_panel.png");
    private static final ResourceLocation EMPTY_PANEL_TEXTURE = new ResourceLocation("hoteon", "textures/gui/empty_panel.png");
    private static final ResourceLocation COOLING_FAN_TEXTURE = new ResourceLocation("hoteon", "textures/gui/coling_fan.png");
    private static final ResourceLocation CPU_TEXTURE = new ResourceLocation("hoteon", "textures/gui/cpu_processor.png");
    private static final ResourceLocation HDD_TEXTURE = new ResourceLocation("hoteon", "textures/gui/hdd_top.png");
    private final BlockPos blockPos;
    private final AntennaType antennaType;
    private final ItemStack screwdriverStack;
    private final ItemStack pliersStack;
    private final ItemStack cpuStack;
    private final ItemStack hddStack;
    private final ItemStack coilStack;
    private final ItemStack batteryStack;
    private final Random randomInstance = new Random();
    private static final int GUI_WIDTH = 440;
    private static final int GUI_HEIGHT = 260;
    private static final float TARGET_PROPORTION = 0.8f;
    private int x;
    private int y;
    private int currentPhase = 0;
    private boolean screwdriverEquipped = false;
    private boolean pliersEquipped = false;
    private boolean panelCoverInInventory = false;
    private boolean isDraggingCover = false;
    private final int[][] boltCoords = new int[][]{{66, 50}, {269, 50}, {66, 225}, {269, 225}};
    private final boolean[] phase1Bolts = new boolean[4];
    private final boolean[] phase3Bolts = new boolean[4];
    private int selectedBolt = -1;
    private float boltProgress = 0.0f;
    private String feedbackMsg = "";
    private int feedbackTicks = 0;
    private String lastFeedbackMsg = "";
    private final boolean[] wireCut = new boolean[3];
    private final boolean[][] wireCuts = new boolean[3][2];
    private final List<Integer> wireColors = new ArrayList<Integer>();
    private final List<Integer> wireTargetOrder = new ArrayList<Integer>();
    private int wiresCutCount = 0;
    private final boolean[] cpuBolts = new boolean[4];
    private boolean cpuLeftClamp = false;
    private boolean cpuRightClamp = false;
    private boolean cpuTaken = false;
    private boolean isDraggingCpu = false;
    private int cpuDragY = 120;
    private boolean fanInInventory = false;
    private boolean fanReturned = false;
    private boolean isDraggingFan = false;
    private float hddPlayerFreq = 2.0f;
    private float hddPlayerAmp = 20.0f;
    private float hddTargetFreq = 3.5f;
    private float hddTargetAmp = 35.0f;
    private boolean hddUnlocked = false;
    private boolean hddSlidOut = false;
    private int hddSlideX = 85;
    private final boolean[] hddWiresCut = new boolean[2];
    private boolean hddSlidCompleted = false;
    private boolean isDraggingHddFromEdge = false;
    private boolean hddTaken = false;
    private boolean coilDischarged = false;
    private boolean isDraggingRod = false;
    private int rodX = 40;
    private int rodY = 180;
    private final boolean[] coilNuts = new boolean[3];
    private final float[] coilNutTargets = new float[]{45.0f, 135.0f, 270.0f};
    private float coilQteAngle = 0.0f;
    private boolean batteryBlackDisconnected = false;
    private boolean batteryRedDisconnected = false;
    private boolean isDraggingBlack = false;
    private boolean isDraggingRed = false;
    private float batteryTemperature = 25.0f;
    private float batteryN2Level = 100.0f;
    private boolean batteryBlackUnscrewed = false;
    private boolean batteryRedUnscrewed = false;
    private boolean batteryTaken = false;
    private boolean isDraggingBattery = false;

    public EonThiefScreen(BlockPos pos, int antennaTypeOrdinal) {
        super((Component)Component.literal((String)"E.ON Antenna Thief Screen"));
        this.blockPos = pos;
        this.antennaType = AntennaType.values()[antennaTypeOrdinal];
        this.screwdriverStack = new ItemStack((ItemLike)ModItems.SCREWDRIVER.get());
        this.pliersStack = new ItemStack((ItemLike)ModItems.PLIERS.get());
        this.cpuStack = new ItemStack((ItemLike)ModItems.EON_CPU.get());
        this.hddStack = new ItemStack((ItemLike)ModItems.EON_HARD_DRIVE.get());
        this.coilStack = new ItemStack((ItemLike)ModItems.COPPER_COIL.get());
        this.batteryStack = new ItemStack((ItemLike)ModItems.LITHIUM_BATTERY.get());
        this.wireColors.add(0);
        this.wireColors.add(1);
        this.wireColors.add(2);
        this.wireTargetOrder.addAll(this.wireColors);
        Collections.shuffle(this.wireTargetOrder);
        Random rand = new Random();
        this.hddTargetFreq = 1.0f + rand.nextFloat() * 4.0f;
        this.hddTargetAmp = 15.0f + rand.nextFloat() * 25.0f;
    }

    protected float getScale() {
        if (this.minecraft == null) {
            return 1.0f;
        }
        long windowWidth = this.minecraft.getWindow().getWidth();
        double guiScale = this.minecraft.getWindow().getGuiScale();
        float physicalTarget = (float)windowWidth * 0.8f;
        return physicalTarget / (440.0f * (float)guiScale);
    }

    protected void init() {
        super.init();
        float scale = this.getScale();
        int scaledW = (int)((float)this.width / scale);
        int scaledH = (int)((float)this.height / scale);
        this.x = (scaledW - 440) / 2;
        this.y = (scaledH - 260) / 2;
        this.screwdriverEquipped = false;
        this.pliersEquipped = false;
        this.panelCoverInInventory = false;
        this.feedbackMsg = "";
        this.feedbackTicks = 0;
        this.lastFeedbackMsg = "";
        this.hddSlidCompleted = false;
        this.isDraggingHddFromEdge = false;
        this.hddTaken = false;
        this.batteryTaken = false;
        this.isDraggingBattery = false;
    }

    public boolean isPauseScreen() {
        return false;
    }

    public void tick() {
        super.tick();
        if (this.feedbackTicks > 0) {
            --this.feedbackTicks;
            if (!this.feedbackMsg.isEmpty() && !this.feedbackMsg.equals(this.lastFeedbackMsg)) {
                this.lastFeedbackMsg = this.feedbackMsg;
                ClientAccess.showNotificationWithSound(this.feedbackMsg, true);
            }
        } else {
            this.lastFeedbackMsg = "";
        }
        if (this.selectedBolt != -1 && (this.currentPhase == 0 || this.currentPhase == 2)) {
            this.boltProgress += 0.03f;
            if (this.boltProgress >= 1.0f) {
                this.playClickSound();
                if (this.currentPhase == 0) {
                    this.phase1Bolts[this.selectedBolt] = true;
                    if (this.allBoltsDone(this.phase1Bolts)) {
                        this.currentPhase = 1;
                        this.panelCoverInInventory = true;
                    }
                } else if (this.currentPhase == 2) {
                    this.phase3Bolts[this.selectedBolt] = true;
                    if (this.allBoltsDone(this.phase3Bolts)) {
                        ModMessages.sendToServer(new ThiefActionPacket(this.blockPos, 2, this.antennaType.ordinal()));
                        this.onClose();
                    }
                }
                this.selectedBolt = -1;
                this.boltProgress = 0.0f;
            }
        }
        if (this.currentPhase == 1 && this.antennaType == AntennaType.CPU && this.selectedBolt != -1 && this.selectedBolt < 4) {
            this.boltProgress += 0.06f;
            if (this.boltProgress >= 1.0f) {
                this.playClickSound();
                if (!this.cpuTaken) {
                    this.cpuBolts[this.selectedBolt] = true;
                    if (this.allBoltsDone(this.cpuBolts)) {
                        this.fanInInventory = true;
                    }
                } else {
                    this.cpuBolts[this.selectedBolt] = true;
                    if (this.allBoltsDone(this.cpuBolts)) {
                        this.currentPhase = 2;
                    }
                }
                this.selectedBolt = -1;
                this.boltProgress = 0.0f;
            }
        }
        if (this.currentPhase == 1 && this.antennaType == AntennaType.BATTERY) {
            float heatingRate = 0.15f;
            if (this.isDraggingBlack || this.isDraggingRed || this.selectedBolt != -1 && this.selectedBolt >= 10) {
                heatingRate = 0.5f;
            }
            this.batteryTemperature += heatingRate;
            this.batteryN2Level = Math.min(100.0f, this.batteryN2Level + 0.25f);
            if (this.batteryTemperature >= 100.0f) {
                this.triggerFail();
            }
        }
        if (this.currentPhase == 1 && this.antennaType == AntennaType.BATTERY && this.selectedBolt != -1) {
            this.boltProgress += 0.04f;
            if (this.boltProgress >= 1.0f) {
                this.playClickSound();
                if (this.selectedBolt == 10) {
                    this.batteryBlackUnscrewed = true;
                } else if (this.selectedBolt == 11) {
                    this.batteryRedUnscrewed = true;
                }
                this.selectedBolt = -1;
                this.boltProgress = 0.0f;
            }
        }
        if (this.currentPhase == 1 && this.antennaType == AntennaType.COIL && this.coilDischarged) {
            this.coilQteAngle = (this.coilQteAngle + 4.5f) % 360.0f;
        }
    }

    private void playClickSound() {
        if (this.minecraft != null && this.minecraft.level != null) {
            this.minecraft.level.playSound(null, this.minecraft.player.getX(), this.minecraft.player.getY(), this.minecraft.player.getZ(), (SoundEvent)SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.8f, 1.2f);
        }
    }

    private void triggerFail() {
        ModMessages.sendToServer(new ThiefActionPacket(this.blockPos, 0, this.antennaType.ordinal()));
        this.onClose();
    }

    private boolean allBoltsDone(boolean[] array) {
        for (boolean b : array) {
            if (b) continue;
            return false;
        }
        return true;
    }

    private void checkWireFullyCut(int i) {
        if (this.wireCuts[i][0] && this.wireCuts[i][1]) {
            this.wireCut[i] = true;
            ++this.wiresCutCount;
            if (this.wiresCutCount >= 3) {
                this.pliersEquipped = false;
                this.currentPhase = 2;
            }
        }
    }

    private boolean checkHover(int x1, int y1, int w, int h, double mouseX, double mouseY) {
        return mouseX >= (double)x1 && mouseX < (double)(x1 + w) && mouseY >= (double)y1 && mouseY < (double)(y1 + h);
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
        guiGraphics.fillGradient(this.x, this.y, this.x + 440, this.y + 260, -435154410, -436075771);
        this.renderOutline(guiGraphics, this.x, this.y, 440, 260, -16723201);
        guiGraphics.drawString(this.font, "\u00a7b[E.ON] ANTENNA INTERFACE PANEL", this.x + 10, this.y + 8, -16723201, false);
        guiGraphics.blit(EMPTY_PANEL_TEXTURE, this.x + 5, this.y + 25, 0.0f, 0.0f, 325, 225, 325, 225);
        this.renderOutline(guiGraphics, this.x + 5, this.y + 25, 325, 225, 0x40FFFFFF);
        guiGraphics.fill(this.x + 335, this.y + 25, this.x + 435, this.y + 250, 0x1AFFFFFF);
        this.renderOutline(guiGraphics, this.x + 335, this.y + 25, 100, 225, 0x30FFFFFF);
        guiGraphics.drawCenteredString(this.font, "TRUSA SCULE", this.x + 385, this.y + 32, -7629666);
        this.renderSidebarSlots(guiGraphics, mx, my);
        guiGraphics.fill(this.x + 340, this.y + 172, this.x + 430, this.y + 173, 0x30FFFFFF);
        guiGraphics.drawCenteredString(this.font, "PANOU INFO", this.x + 385, this.y + 176, -7629666);
        int sy = this.y + 190;
        if (this.currentPhase == 0) {
            int untightened = 0;
            for (boolean b : this.phase1Bolts) {
                if (b) continue;
                ++untightened;
            }
            guiGraphics.drawCenteredString(this.font, "Deschidere", this.x + 385, sy, -1395960);
            guiGraphics.drawCenteredString(this.font, "Suruburi: " + untightened, this.x + 385, sy + 10, -5592406);
        } else if (this.currentPhase == 2) {
            if (this.panelCoverInInventory) {
                guiGraphics.drawCenteredString(this.font, "Pune capacul", this.x + 385, sy, -11141291);
                guiGraphics.drawCenteredString(this.font, "inapoi", this.x + 385, sy + 10, -11141291);
            } else {
                int untightened = 0;
                for (boolean b : this.phase3Bolts) {
                    if (b) continue;
                    ++untightened;
                }
                guiGraphics.drawCenteredString(this.font, "Inchidere", this.x + 385, sy, -11141291);
                guiGraphics.drawCenteredString(this.font, "Suruburi: " + untightened, this.x + 385, sy + 10, -5592406);
            }
        } else if (this.currentPhase == 1) {
            switch (this.antennaType) {
                case WIRE: {
                    guiGraphics.drawCenteredString(this.font, "Secventa:", this.x + 385, sy, -5592406);
                    for (int i = 0; i < 3; ++i) {
                        String name;
                        int c = this.wireTargetOrder.get(i);
                        String string = c == 0 ? "ROSU" : (name = c == 1 ? "ALBASTRU" : "VERDE");
                        int color = c == 0 ? -52429 : (c == 1 ? -13408513 : -13369549);
                        guiGraphics.drawCenteredString(this.font, i + 1 + ". " + name, this.x + 385, sy + 12 + i * 11, color);
                    }
                    break;
                }
                case CPU: {
                    boolean fanRemoved;
                    boolean bl = fanRemoved = this.cpuBolts[0] && this.cpuBolts[1] && this.cpuBolts[2] && this.cpuBolts[3];
                    if (!fanRemoved) {
                        int untightened = 0;
                        for (boolean b : this.cpuBolts) {
                            if (b) continue;
                            ++untightened;
                        }
                        guiGraphics.drawCenteredString(this.font, "Demontare fan", this.x + 385, sy, -1395960);
                        guiGraphics.drawCenteredString(this.font, "Suruburi: " + untightened, this.x + 385, sy + 10, -5592406);
                        break;
                    }
                    if (!this.cpuTaken) {
                        if (!this.cpuLeftClamp || !this.cpuRightClamp) {
                            guiGraphics.drawCenteredString(this.font, "Deschide", this.x + 385, sy, -1395960);
                            guiGraphics.drawCenteredString(this.font, "clapetele L/R", this.x + 385, sy + 10, -1395960);
                            break;
                        }
                        guiGraphics.drawCenteredString(this.font, "Extrage CPU", this.x + 385, sy, -11141291);
                        break;
                    }
                    if (!this.fanReturned) {
                        guiGraphics.drawCenteredString(this.font, "Pune la loc", this.x + 385, sy, -1395960);
                        guiGraphics.drawCenteredString(this.font, "ventilatorul", this.x + 385, sy + 10, -1395960);
                        break;
                    }
                    int untightened = 0;
                    for (boolean b : this.cpuBolts) {
                        if (b) continue;
                        ++untightened;
                    }
                    guiGraphics.drawCenteredString(this.font, "Strangere fan", this.x + 385, sy, -11141291);
                    guiGraphics.drawCenteredString(this.font, "Suruburi: " + untightened, this.x + 385, sy + 10, -5592406);
                    break;
                }
                case HDD: {
                    if (!this.hddUnlocked) {
                        guiGraphics.drawCenteredString(this.font, "Calibrare unda", this.x + 385, sy, -1395960);
                        guiGraphics.drawCenteredString(this.font, "A/D - Freq", this.x + 385, sy + 10, -5592406);
                        guiGraphics.drawCenteredString(this.font, "W/S - Amp", this.x + 385, sy + 20, -5592406);
                        break;
                    }
                    if (!this.hddWiresCut[0] || !this.hddWiresCut[1]) {
                        guiGraphics.drawCenteredString(this.font, "Taie firele", this.x + 385, sy, -1395960);
                        guiGraphics.drawCenteredString(this.font, "din dreapta", this.x + 385, sy + 10, -5592406);
                        break;
                    }
                    guiGraphics.drawCenteredString(this.font, "Extrage HDD", this.x + 385, sy, -11141291);
                    guiGraphics.drawCenteredString(this.font, "trage dreapta", this.x + 385, sy + 10, -5592406);
                    break;
                }
                case COIL: {
                    if (!this.coilDischarged) {
                        guiGraphics.drawCenteredString(this.font, "Descarcare", this.x + 385, sy, -1395960);
                        guiGraphics.drawCenteredString(this.font, "tensiune active", this.x + 385, sy + 10, -5592406);
                        break;
                    }
                    guiGraphics.drawCenteredString(this.font, "QTE sincron", this.x + 385, sy, -1395960);
                    guiGraphics.drawCenteredString(this.font, "Apasa SPACE", this.x + 385, sy + 10, -5592406);
                    break;
                }
                case BATTERY: {
                    int tColor = this.batteryTemperature >= 90.0f ? -52429 : (this.batteryTemperature > 60.0f ? -1395960 : -11141291);
                    guiGraphics.drawCenteredString(this.font, "Temp: " + (double)Math.round((double)this.batteryTemperature * 10.0) / 10.0 + " C", this.x + 385, sy, tColor);
                    guiGraphics.drawCenteredString(this.font, "N2: " + (int)this.batteryN2Level + "%", this.x + 385, sy + 10, -16723201);
                    if (!this.batteryBlackDisconnected) {
                        if (!this.batteryBlackUnscrewed) {
                            guiGraphics.drawCenteredString(this.font, "Desurubeaza", this.x + 385, sy + 22, -1395960);
                            guiGraphics.drawCenteredString(this.font, "borna (-)", this.x + 385, sy + 32, -5592406);
                            break;
                        }
                        guiGraphics.drawCenteredString(this.font, "Trage borna (-)", this.x + 385, sy + 22, -11141291);
                        guiGraphics.drawCenteredString(this.font, "cu clestele", this.x + 385, sy + 32, -5592406);
                        break;
                    }
                    if (this.batteryRedDisconnected) break;
                    if (!this.batteryRedUnscrewed) {
                        guiGraphics.drawCenteredString(this.font, "Desurubeaza", this.x + 385, sy + 22, -1395960);
                        guiGraphics.drawCenteredString(this.font, "borna (+)", this.x + 385, sy + 32, -5592406);
                        break;
                    }
                    guiGraphics.drawCenteredString(this.font, "Trage borna (+)", this.x + 385, sy + 22, -11141291);
                    guiGraphics.drawCenteredString(this.font, "cu clestele", this.x + 385, sy + 32, -5592406);
                }
            }
        }
        if (this.feedbackTicks > 0) {
            guiGraphics.drawCenteredString(this.font, "\u00a7c" + this.feedbackMsg, this.x + 167, this.y + 18, -1096636);
        }
        if (this.currentPhase == 0) {
            this.renderPhase1(guiGraphics, mx, my);
        } else if (this.currentPhase == 1) {
            this.renderPhase2(guiGraphics, mx, my);
        } else if (this.currentPhase == 2) {
            this.renderPhase3(guiGraphics, mx, my);
        }
        if (this.screwdriverEquipped) {
            guiGraphics.renderFakeItem(this.screwdriverStack, mx - 8, my - 8);
        } else if (this.pliersEquipped) {
            guiGraphics.renderFakeItem(this.pliersStack, mx - 8, my - 8);
        } else if (this.isDraggingCover) {
            guiGraphics.fill(mx - 15, my - 10, mx + 15, my + 10, -866822810);
            this.renderOutline(guiGraphics, mx - 15, my - 10, 30, 20, -5592406);
        } else if (this.isDraggingFan) {
            guiGraphics.blit(COOLING_FAN_TEXTURE, mx - 10, my - 10, 20, 20, 0.0f, 0.0f, 128, 128, 128, 128);
        } else if (this.isDraggingHddFromEdge) {
            guiGraphics.fill(mx - 40, my - 40, mx + 40, my + 40, -14013649);
            this.renderOutline(guiGraphics, mx - 40, my - 40, 80, 80, -7629666);
            guiGraphics.blit(HDD_TEXTURE, mx - 40, my - 40, 80, 80, 0.0f, 0.0f, 128, 128, 128, 128);
        } else if (this.isDraggingBattery) {
            guiGraphics.fill(mx - 40, my - 25, mx + 40, my + 25, -14013649);
            this.renderOutline(guiGraphics, mx - 40, my - 25, 80, 50, -7629666);
            guiGraphics.pose().pushPose();
            guiGraphics.pose().translate((float)(mx - 16), (float)(my - 16), 0.0f);
            guiGraphics.pose().scale(2.0f, 2.0f, 1.0f);
            guiGraphics.renderFakeItem(this.batteryStack, 0, 0);
            guiGraphics.pose().popPose();
        }
        guiGraphics.pose().popPose();
        super.render(guiGraphics, mouseX, mouseY, partialTick);
    }

    private void renderSidebarSlots(GuiGraphics graphics, int mx, int my) {
        boolean s1Hover;
        boolean s0Hover;
        int s0x = this.x + 373;
        int s0y = this.y + 48;
        boolean bl = s0Hover = mx >= s0x && mx < s0x + 24 && my >= s0y && my < s0y + 24;
        graphics.fill(s0x, s0y, s0x + 24, s0y + 24, this.screwdriverEquipped ? 0x6000FF00 : (s0Hover ? 0x40FFFFFF : 0x1AFFFFFF));
        this.renderOutline(graphics, s0x, s0y, 24, 24, this.screwdriverEquipped ? -11141291 : 0x50FFFFFF);
        graphics.renderFakeItem(this.screwdriverStack, s0x + 4, s0y + 4);
        int s1x = this.x + 373;
        int s1y = this.y + 96;
        boolean bl2 = s1Hover = mx >= s1x && mx < s1x + 24 && my >= s1y && my < s1y + 24;
        graphics.fill(s1x, s1y, s1x + 24, s1y + 24, this.pliersEquipped ? 0x6000FF00 : (s1Hover ? 0x40FFFFFF : 0x1AFFFFFF));
        this.renderOutline(graphics, s1x, s1y, 24, 24, this.pliersEquipped ? -11141291 : 0x50FFFFFF);
        graphics.renderFakeItem(this.pliersStack, s1x + 4, s1y + 4);
        int s2x = this.x + 373;
        int s2y = this.y + 144;
        boolean s2Hover = mx >= s2x && mx < s2x + 24 && my >= s2y && my < s2y + 24;
        graphics.fill(s2x, s2y, s2x + 24, s2y + 24, s2Hover ? 0x30FFFFFF : 0x1AFFFFFF);
        this.renderOutline(graphics, s2x, s2y, 24, 24, 0x40FFFFFF);
        if (this.currentPhase == 2 && this.panelCoverInInventory) {
            graphics.fill(s2x + 4, s2y + 4, s2x + 20, s2y + 20, -11184794);
            graphics.fill(s2x + 4, s2y + 4, s2x + 20, s2y + 20, -11184794);
            this.renderOutline(graphics, s2x + 4, s2y + 4, 16, 16, -5592406);
        } else if (this.antennaType == AntennaType.CPU && this.fanInInventory) {
            graphics.blit(COOLING_FAN_TEXTURE, s2x + 4, s2y + 4, 16, 16, 0.0f, 0.0f, 128, 128, 128, 128);
        } else if (this.antennaType == AntennaType.CPU && this.cpuTaken) {
            graphics.renderFakeItem(this.cpuStack, s2x + 4, s2y + 4);
        } else if (this.antennaType == AntennaType.HDD && this.hddTaken) {
            graphics.renderFakeItem(this.hddStack, s2x + 4, s2y + 4);
        } else if (this.antennaType == AntennaType.BATTERY && this.batteryTaken) {
            graphics.renderFakeItem(this.batteryStack, s2x + 4, s2y + 4);
        }
    }

    private void renderPhase1(GuiGraphics guiGraphics, int mx, int my) {
        guiGraphics.blit(CLOSED_PANEL_TEXTURE, this.x + 5, this.y + 25, 0.0f, 0.0f, 325, 225, 325, 225);
        guiGraphics.drawCenteredString(this.font, "ATENTIE - SURSE SUB TENSIUNE", this.x + 167, this.y + 137, -52429);
        for (int i = 0; i < 4; ++i) {
            int bx = this.x + this.boltCoords[i][0];
            int by = this.y + this.boltCoords[i][1];
            if (!this.phase1Bolts[i]) {
                guiGraphics.fill(bx - 6, by - 6, bx + 6, by + 6, -7829351);
                guiGraphics.fill(bx - 4, by - 4, bx + 4, by + 4, -3355444);
                double angle = 0.0;
                if (this.selectedBolt == i) {
                    angle = (double)this.boltProgress * Math.PI * 4.0;
                }
                double cos = Math.cos(angle);
                double sin = Math.sin(angle);
                for (double d = -3.0; d <= 3.0; d += 0.5) {
                    int px = (int)((double)bx + d * cos);
                    int py = (int)((double)by + d * sin);
                    guiGraphics.fill(px - 1, py - 1, px + 1, py + 1, -15658735);
                }
                if (this.selectedBolt != i) continue;
                guiGraphics.fill(bx - 6, by + 8, bx - 6 + (int)(12.0f * this.boltProgress), by + 11, -11141291);
                continue;
            }
            guiGraphics.fill(bx - 4, by - 4, bx + 4, by + 4, -15658735);
        }
    }

    private void renderPhase2(GuiGraphics guiGraphics, int mx, int my) {
        int ledColor = this.antennaType == AntennaType.WIRE && this.wiresCutCount >= 3 || this.antennaType == AntennaType.CPU && this.cpuTaken || this.antennaType == AntennaType.HDD && this.hddUnlocked && this.hddSlideX >= 195 || this.antennaType == AntennaType.COIL && this.allBoltsDone(this.coilNuts) || this.antennaType == AntennaType.BATTERY && this.batteryTaken ? -16711936 : -65536;
        guiGraphics.fill(this.x + 10, this.y + 30, this.x + 16, this.y + 36, ledColor);
        switch (this.antennaType) {
            case WIRE: {
                this.renderWireMinigame(guiGraphics);
                break;
            }
            case CPU: {
                this.renderCpuMinigame(guiGraphics, mx, my);
                break;
            }
            case HDD: {
                this.renderHddMinigame(guiGraphics);
                break;
            }
            case COIL: {
                this.renderCoilMinigame(guiGraphics);
                break;
            }
            case BATTERY: {
                this.renderBatteryMinigame(guiGraphics);
            }
        }
    }

    private void renderPhase3(GuiGraphics guiGraphics, int mx, int my) {
        if (this.panelCoverInInventory) {
            this.renderPhase2(guiGraphics, mx, my);
            this.renderOutline(guiGraphics, this.x + 5, this.y + 25, 325, 225, 0x5500FF00);
        } else {
            guiGraphics.blit(CLOSED_PANEL_TEXTURE, this.x + 5, this.y + 25, 0.0f, 0.0f, 325, 225, 325, 225);
            for (int i = 0; i < 4; ++i) {
                int bx = this.x + this.boltCoords[i][0];
                int by = this.y + this.boltCoords[i][1];
                if (this.phase3Bolts[i]) {
                    guiGraphics.fill(bx - 6, by - 6, bx + 6, by + 6, -7829351);
                    guiGraphics.fill(bx - 4, by - 4, bx + 4, by + 4, -3355444);
                    guiGraphics.fill(bx - 1, by - 3, bx + 1, by + 3, -15658735);
                    continue;
                }
                guiGraphics.fill(bx - 4, by - 4, bx + 4, by + 4, -15658735);
                if (this.selectedBolt == i) {
                    guiGraphics.fill(bx - 6, by - 6, bx + 6, by + 6, -7829351);
                    guiGraphics.fill(bx - 4, by - 4, bx + 4, by + 4, -3355444);
                    double angle = (double)this.boltProgress * Math.PI * 4.0;
                    double cos = Math.cos(angle);
                    double sin = Math.sin(angle);
                    for (double d = -3.0; d <= 3.0; d += 0.5) {
                        int px = (int)((double)bx + d * cos);
                        int py = (int)((double)by + d * sin);
                        guiGraphics.fill(px - 1, py - 1, px + 1, py + 1, -15658735);
                    }
                    guiGraphics.fill(bx - 6, by + 8, bx - 6 + (int)(12.0f * this.boltProgress), by + 11, -11141291);
                    continue;
                }
                guiGraphics.drawString(this.font, "+", bx - 3, by - 4, -11141291, false);
            }
        }
    }

    private void renderWireMinigame(GuiGraphics guiGraphics) {
        int[] wireY = new int[]{90, 135, 180};
        for (int i = 0; i < 3; ++i) {
            int wy = this.y + wireY[i];
            int color = this.wireColors.get(i);
            int hexColor = color == 0 ? -52429 : (color == 1 ? -13408513 : -13369549);
            boolean leftCut = this.wireCuts[i][0];
            boolean rightCut = this.wireCuts[i][1];
            if (!leftCut && !rightCut) {
                guiGraphics.fill(this.x + 60, wy - 4, this.x + 275, wy + 4, hexColor);
                guiGraphics.fill(this.x + 90, wy - 4, this.x + 120, wy + 4, -1395960);
                guiGraphics.drawString(this.font, "CUT", this.x + 96, wy - 4, -16777216, false);
                guiGraphics.fill(this.x + 200, wy - 4, this.x + 230, wy + 4, -1395960);
                guiGraphics.drawString(this.font, "CUT", this.x + 206, wy - 4, -16777216, false);
            } else if (leftCut && !rightCut) {
                guiGraphics.fill(this.x + 60, wy - 2, this.x + 90, wy + 2, hexColor);
                guiGraphics.fill(this.x + 120, wy - 4, this.x + 275, wy + 4, hexColor);
                guiGraphics.fill(this.x + 200, wy - 4, this.x + 230, wy + 4, -1395960);
                guiGraphics.drawString(this.font, "CUT", this.x + 206, wy - 4, -16777216, false);
            } else if (!leftCut && rightCut) {
                guiGraphics.fill(this.x + 60, wy - 4, this.x + 200, wy + 4, hexColor);
                guiGraphics.fill(this.x + 230, wy - 2, this.x + 275, wy + 2, hexColor);
                guiGraphics.fill(this.x + 90, wy - 4, this.x + 120, wy + 4, -1395960);
                guiGraphics.drawString(this.font, "CUT", this.x + 96, wy - 4, -16777216, false);
            } else {
                guiGraphics.fill(this.x + 60, wy - 2, this.x + 90, wy + 2, hexColor);
                guiGraphics.fill(this.x + 230, wy - 2, this.x + 275, wy + 2, hexColor);
            }
            guiGraphics.fill(this.x + 54, wy - 6, this.x + 61, wy + 6, -11184811);
            guiGraphics.fill(this.x + 274, wy - 6, this.x + 281, wy + 6, -11184811);
        }
    }

    private void renderCpuMinigame(GuiGraphics guiGraphics, int mx, int my) {
        block13: {
            block12: {
                boolean fanRemoved;
                boolean bl = fanRemoved = this.cpuBolts[0] && this.cpuBolts[1] && this.cpuBolts[2] && this.cpuBolts[3];
                if (fanRemoved) break block12;
                guiGraphics.blit(COOLING_FAN_TEXTURE, this.x + 117, this.y + 65, 100, 100, 0.0f, 0.0f, 128, 128, 128, 128);
                int[][] fanBolts = new int[][]{{132, 78}, {202, 78}, {132, 152}, {202, 152}};
                for (int i = 0; i < 4; ++i) {
                    int fbx = this.x + fanBolts[i][0];
                    int fby = this.y + fanBolts[i][1];
                    if (!this.cpuBolts[i]) {
                        guiGraphics.fill(fbx - 6, fby - 6, fbx + 6, fby + 6, -7629666);
                        guiGraphics.fill(fbx - 4, fby - 4, fbx + 4, fby + 4, -3355444);
                        double angle = 0.0;
                        if (this.selectedBolt == i) {
                            angle = (double)this.boltProgress * Math.PI * 4.0;
                        }
                        double cos = Math.cos(angle);
                        double sin = Math.sin(angle);
                        for (double d = -3.0; d <= 3.0; d += 0.5) {
                            int px = (int)((double)fbx + d * cos);
                            int py = (int)((double)fby + d * sin);
                            guiGraphics.fill(px - 1, py - 1, px + 1, py + 1, -15658735);
                        }
                        if (this.selectedBolt != i) continue;
                        guiGraphics.fill(fbx - 6, fby + 8, fbx - 6 + (int)(12.0f * this.boltProgress), fby + 11, -11141291);
                        continue;
                    }
                    guiGraphics.fill(fbx - 2, fby - 2, fbx + 2, fby + 2, -15658735);
                }
                break block13;
            }
            guiGraphics.fill(this.x + 127, this.y + 75, this.x + 207, this.y + 155, -14803166);
            this.renderOutline(guiGraphics, this.x + 127, this.y + 75, 80, 80, -11644581);
            if (!this.cpuTaken) {
                int cy = this.y + this.cpuDragY;
                guiGraphics.fill(this.x + 138, cy - 29, this.x + 196, cy + 29, -14013649);
                this.renderOutline(guiGraphics, this.x + 138, cy - 29, 58, 58, -7629666);
                guiGraphics.blit(CPU_TEXTURE, this.x + 143, cy - 24, 48, 48, 0.0f, 0.0f, 64, 64, 64, 64);
            }
            if (!this.cpuTaken) {
                int lC = this.cpuLeftClamp ? -11141291 : -43691;
                guiGraphics.fill(this.x + 115, this.y + 95, this.x + 122, this.y + 135, lC);
                guiGraphics.drawString(this.font, "L", this.x + 117, this.y + 110, -1, false);
                int rC = this.cpuRightClamp ? -11141291 : -43691;
                guiGraphics.fill(this.x + 212, this.y + 95, this.x + 219, this.y + 135, rC);
                guiGraphics.drawString(this.font, "R", this.x + 214, this.y + 110, -1, false);
            }
            if (!this.cpuLeftClamp || !this.cpuRightClamp || !this.cpuTaken) break block13;
            if (!this.fanReturned) {
                this.renderOutline(guiGraphics, this.x + 117, this.y + 65, 100, 100, 0x5500FF00);
            } else {
                guiGraphics.drawCenteredString(this.font, "Insurubeaza cele 4 suruburi ale ventilatorului!", this.x + 167, this.y + 175, -11141291);
                guiGraphics.blit(COOLING_FAN_TEXTURE, this.x + 117, this.y + 65, 100, 100, 0.0f, 0.0f, 128, 128, 128, 128);
                int[][] fanBolts = new int[][]{{132, 78}, {202, 78}, {132, 152}, {202, 152}};
                for (int i = 0; i < 4; ++i) {
                    int fbx = this.x + fanBolts[i][0];
                    int fby = this.y + fanBolts[i][1];
                    if (this.cpuBolts[i]) {
                        guiGraphics.fill(fbx - 6, fby - 6, fbx + 6, fby + 6, -7629666);
                        guiGraphics.fill(fbx - 4, fby - 4, fbx + 4, fby + 4, -3355444);
                        guiGraphics.fill(fbx - 1, fby - 3, fbx + 1, fby + 3, -15658735);
                        continue;
                    }
                    guiGraphics.fill(fbx - 2, fby - 2, fbx + 2, fby + 2, -15658735);
                    if (this.selectedBolt == i) {
                        guiGraphics.fill(fbx - 6, fby - 6, fbx + 6, fby + 6, -7629666);
                        guiGraphics.fill(fbx - 4, fby - 4, fbx + 4, fby + 4, -3355444);
                        double angle = (double)this.boltProgress * Math.PI * 4.0;
                        double cos = Math.cos(angle);
                        double sin = Math.sin(angle);
                        for (double d = -3.0; d <= 3.0; d += 0.5) {
                            int px = (int)((double)fbx + d * cos);
                            int py = (int)((double)fby + d * sin);
                            guiGraphics.fill(px - 1, py - 1, px + 1, py + 1, -15658735);
                        }
                        guiGraphics.fill(fbx - 6, fby + 8, fbx - 6 + (int)(12.0f * this.boltProgress), fby + 11, -11141291);
                        continue;
                    }
                    guiGraphics.drawString(this.font, "+", fbx - 3, fby - 4, -11141291, false);
                }
            }
        }
    }

    private void renderHddMinigame(GuiGraphics guiGraphics) {
        if (!this.hddUnlocked) {
            boolean matched;
            int wy;
            double angle;
            int dx;
            int ox = this.x + 60;
            int oy = this.y + 70;
            int ow = 210;
            int oh = 90;
            guiGraphics.fill(ox, oy, ox + ow, oy + oh, -16051430);
            this.renderOutline(guiGraphics, ox, oy, ow, oh, -14995907);
            for (int gx = 15; gx < ow; gx += 15) {
                guiGraphics.fill(ox + gx, oy, ox + gx + 1, oy + oh, 441418400);
            }
            for (int gy = 15; gy < oh; gy += 15) {
                guiGraphics.fill(ox, oy + gy, ox + ow, oy + gy + 1, 441418400);
            }
            for (dx = 0; dx < ow; ++dx) {
                angle = (double)((float)dx * this.hddTargetFreq) * 6.0;
                wy = (int)((float)(oy + oh / 2) + this.hddTargetAmp * Mth.sin((float)((float)(angle * (Math.PI / 180)))));
                if (wy < oy || wy >= oy + oh) continue;
                guiGraphics.fill(ox + dx, wy, ox + dx + 1, wy + 1, -1437204651);
            }
            for (dx = 0; dx < ow; ++dx) {
                angle = (double)((float)dx * this.hddPlayerFreq) * 6.0;
                wy = (int)((float)(oy + oh / 2) + this.hddPlayerAmp * Mth.sin((float)((float)(angle * (Math.PI / 180)))));
                if (wy < oy || wy >= oy + oh) continue;
                guiGraphics.fill(ox + dx, wy, ox + dx + 1, wy + 1, -1442786561);
            }
            int btnY = this.y + 172;
            guiGraphics.fill(this.x + 60, btnY, this.x + 80, btnY + 12, 0x30FFFFFF);
            this.renderOutline(guiGraphics, this.x + 60, btnY, 20, 12, 0x50FFFFFF);
            guiGraphics.drawCenteredString(this.font, "-", this.x + 70, btnY + 2, -1);
            guiGraphics.drawCenteredString(this.font, "FREQ: " + (double)Math.round((double)this.hddPlayerFreq * 10.0) / 10.0, this.x + 105, btnY + 2, -16723201);
            guiGraphics.fill(this.x + 130, btnY, this.x + 150, btnY + 12, 0x30FFFFFF);
            this.renderOutline(guiGraphics, this.x + 130, btnY, 20, 12, 0x50FFFFFF);
            guiGraphics.drawCenteredString(this.font, "+", this.x + 140, btnY + 2, -1);
            guiGraphics.fill(this.x + 180, btnY, this.x + 200, btnY + 12, 0x30FFFFFF);
            this.renderOutline(guiGraphics, this.x + 180, btnY, 20, 12, 0x50FFFFFF);
            guiGraphics.drawCenteredString(this.font, "-", this.x + 190, btnY + 2, -1);
            guiGraphics.drawCenteredString(this.font, "AMP: " + Math.round(this.hddPlayerAmp), this.x + 225, btnY + 2, -16723201);
            guiGraphics.fill(this.x + 250, btnY, this.x + 270, btnY + 12, 0x30FFFFFF);
            this.renderOutline(guiGraphics, this.x + 250, btnY, 20, 12, 0x50FFFFFF);
            guiGraphics.drawCenteredString(this.font, "+", this.x + 260, btnY + 2, -1);
            boolean bl = matched = Math.abs(this.hddPlayerFreq - this.hddTargetFreq) < 0.35f && Math.abs(this.hddPlayerAmp - this.hddTargetAmp) < 6.0f;
            if (matched) {
                guiGraphics.fill(this.x + 95, this.y + 95, this.x + 235, this.y + 125, -870136482);
                this.renderOutline(guiGraphics, this.x + 95, this.y + 95, 140, 30, -14498466);
                guiGraphics.drawCenteredString(this.font, "DEBLOCARE SECVENTA", this.x + 165, this.y + 106, -1);
            }
        } else {
            boolean bothCut;
            boolean bl = bothCut = this.hddWiresCut[0] && this.hddWiresCut[1];
            if (!bothCut) {
                guiGraphics.fill(this.x + 85, this.y + 133, this.x + 260, this.y + 141, -15197924);
                int hx = this.x + this.hddSlideX;
                guiGraphics.fill(hx - 40, this.y + 97, hx + 40, this.y + 177, -14013649);
                this.renderOutline(guiGraphics, hx - 40, this.y + 97, 80, 80, -7629666);
                guiGraphics.blit(HDD_TEXTURE, hx - 40, this.y + 97, 80, 80, 0.0f, 0.0f, 128, 128, 128, 128);
                guiGraphics.fill(this.x + 255, this.y + 107, this.x + 260, this.y + 167, -12303292);
                int wy1 = this.y + 117;
                if (!this.hddWiresCut[0]) {
                    guiGraphics.fill(hx + 40, wy1 - 3, this.x + 255, wy1 + 3, -43691);
                    guiGraphics.fill(this.x + 195, wy1 - 6, this.x + 225, wy1 + 6, -1395960);
                    guiGraphics.drawString(this.font, "CUT", this.x + 201, wy1 - 4, -16777216, false);
                } else {
                    guiGraphics.fill(hx + 40, wy1 - 3, hx + 55, wy1 + 8, -43691);
                    guiGraphics.fill(this.x + 245, wy1 - 3, this.x + 255, wy1 + 15, -43691);
                }
                int wy2 = this.y + 157;
                if (!this.hddWiresCut[1]) {
                    guiGraphics.fill(hx + 40, wy2 - 3, this.x + 255, wy2 + 3, -11184641);
                    guiGraphics.fill(this.x + 195, wy2 - 6, this.x + 225, wy2 + 6, -1395960);
                    guiGraphics.drawString(this.font, "CUT", this.x + 201, wy2 - 4, -16777216, false);
                } else {
                    guiGraphics.fill(hx + 40, wy2 - 3, hx + 55, wy2 + 8, -11184641);
                    guiGraphics.fill(this.x + 245, wy2 - 3, this.x + 255, wy2 + 15, -11184641);
                }
            } else {
                guiGraphics.fill(this.x + 85, this.y + 133, this.x + 260, this.y + 141, -15197924);
                guiGraphics.fill(this.x + 255, this.y + 107, this.x + 260, this.y + 167, -11141291);
                if (!this.hddSlidCompleted) {
                    int hx = this.x + this.hddSlideX;
                    guiGraphics.fill(hx - 40, this.y + 97, hx + 40, this.y + 177, -14013649);
                    this.renderOutline(guiGraphics, hx - 40, this.y + 97, 80, 80, -7629666);
                    guiGraphics.blit(HDD_TEXTURE, hx - 40, this.y + 97, 80, 80, 0.0f, 0.0f, 128, 128, 128, 128);
                } else if (!this.isDraggingHddFromEdge && !this.hddTaken) {
                    int hx = this.x + 255;
                    guiGraphics.fill(hx - 40, this.y + 97, hx + 40, this.y + 177, -14013649);
                    this.renderOutline(guiGraphics, hx - 40, this.y + 97, 80, 80, -7629666);
                    guiGraphics.blit(HDD_TEXTURE, hx - 40, this.y + 97, 80, 80, 0.0f, 0.0f, 128, 128, 128, 128);
                }
            }
        }
    }

    private void renderCoilMinigame(GuiGraphics guiGraphics) {
        if (!this.coilDischarged) {
            int bx = this.x + 240;
            int by = this.y + 100;
            guiGraphics.fill(bx - 25, by - 25, bx + 25, by + 25, -14803166);
            this.renderOutline(guiGraphics, bx - 25, by - 25, 50, 50, -11644581);
            guiGraphics.fill(bx - 18, by - 18, bx + 18, by + 18, -6743269);
            guiGraphics.fill(bx - 14, by - 14, bx + 14, by + 14, -1096636);
            guiGraphics.fill(bx - 6, by - 6, bx + 6, by + 6, -4959479);
            guiGraphics.fill(bx - 3, by - 3, bx + 3, by + 3, -680437);
            long time = System.currentTimeMillis() / 250L;
            int ledColor = time % 2L == 0L ? -65536 : -11206656;
            guiGraphics.fill(bx - 22, by - 22, bx - 18, by - 18, ledColor);
            guiGraphics.drawCenteredString(this.font, "PERICOL 10kV", bx, by + 28, -1096636);
            int rx = this.x + this.rodX;
            int ry = this.y + this.rodY;
            int gX = this.x + 30;
            int gY = this.y + 210;
            int midX = (rx + gX) / 2;
            int midY = Math.max(ry, gY) + 20;
            int wireSegments = 10;
            int prevCX = gX;
            int prevCY = gY;
            for (int i = 1; i <= wireSegments; ++i) {
                double t = (double)i / (double)wireSegments;
                int cx = (int)((1.0 - t) * (1.0 - t) * (double)gX + 2.0 * (1.0 - t) * t * (double)midX + t * t * (double)rx);
                int cy = (int)((1.0 - t) * (1.0 - t) * (double)gY + 2.0 * (1.0 - t) * t * (double)midY + t * t * (double)(ry + 25));
                int color = i % 2 == 0 ? -14498466 : -1395960;
                guiGraphics.fill(Math.min(prevCX, cx), Math.min(prevCY, cy), Math.max(prevCX, cx) + 2, Math.max(prevCY, cy) + 2, color);
                prevCX = cx;
                prevCY = cy;
            }
            guiGraphics.fill(gX - 6, gY - 6, gX + 6, gY + 6, -12102295);
            guiGraphics.fill(gX - 3, gY - 3, gX + 3, gY + 3, -1395960);
            guiGraphics.drawString(this.font, "GND", gX - 8, gY + 8, -10193781, false);
            double dx = bx - rx;
            double dy = by - (ry - 25);
            double dist = Math.hypot(dx, dy);
            if (dist < 65.0) {
                int sparkSegments = 5;
                int lastX = rx;
                int lastY = ry - 25;
                Random rand = this.randomInstance;
                for (int i = 1; i <= sparkSegments; ++i) {
                    double pct = (double)i / (double)sparkSegments;
                    int targetX = (int)((double)rx + dx * pct);
                    int targetY = (int)((double)(ry - 25) + dy * pct);
                    if (i < sparkSegments) {
                        targetX += rand.nextInt(11) - 5;
                        targetY += rand.nextInt(11) - 5;
                    }
                    int x1 = Math.min(lastX, targetX);
                    int y1 = Math.min(lastY, targetY);
                    int x2 = Math.max(lastX, targetX) + 1;
                    int y2 = Math.max(lastY, targetY) + 1;
                    guiGraphics.fill(x1, y1, x2, y2, -16723201);
                    guiGraphics.fill(x1 + 1, y1 + 1, x2 - 1, y2 - 1, -1);
                    lastX = targetX;
                    lastY = targetY;
                }
            }
            guiGraphics.fill(rx - 3, ry - 25, rx + 3, ry + 10, -7035976);
            guiGraphics.fill(rx - 2, ry - 25, rx + 2, ry + 10, -3418655);
            guiGraphics.fill(rx - 5, ry - 30, rx + 5, ry - 25, -2525434);
            guiGraphics.fill(rx - 3, ry - 28, rx + 3, ry - 25, -680437);
            guiGraphics.fill(rx - 6, ry + 10, rx + 6, ry + 30, -14800581);
            guiGraphics.fill(rx - 6, ry + 14, rx + 6, ry + 18, -1395960);
            guiGraphics.fill(rx - 6, ry + 22, rx + 6, ry + 26, -1395960);
            guiGraphics.fill(rx - 9, ry + 8, rx + 9, ry + 10, -65536);
        } else {
            guiGraphics.fill(this.x + 142, this.y + 102, this.x + 192, this.y + 148, -14013649);
            this.renderOutline(guiGraphics, this.x + 142, this.y + 102, 50, 46, -7629666);
            guiGraphics.renderFakeItem(this.coilStack, this.x + 159, this.y + 117);
            int[][] nutCoords = new int[][]{{90, 120}, {165, 180}, {240, 120}};
            for (int i = 0; i < 3; ++i) {
                int nx = this.x + nutCoords[i][0];
                int ny = this.y + nutCoords[i][1];
                if (!this.coilNuts[i]) {
                    guiGraphics.fill(nx - 6, ny - 6, nx + 6, ny + 6, -3355444);
                    double rad = Math.toRadians(this.coilQteAngle);
                    int lx = nx + (int)(16.0 * Math.sin(rad));
                    int ly = ny - (int)(16.0 * Math.cos(rad));
                    guiGraphics.fill(lx - 2, ly - 2, lx + 2, ly + 2, -52429);
                    double tRad = Math.toRadians(this.coilNutTargets[i]);
                    int tx = nx + (int)(16.0 * Math.sin(tRad));
                    int ty = ny - (int)(16.0 * Math.cos(tRad));
                    guiGraphics.fill(tx - 3, ty - 3, tx + 3, ty + 3, -11141291);
                    continue;
                }
                guiGraphics.fill(nx - 4, ny - 4, nx + 4, ny + 4, -15658735);
            }
        }
    }

    private void renderBatteryMinigame(GuiGraphics guiGraphics) {
        if (this.batteryTaken) {
            guiGraphics.fill(this.x + 75, this.y + 75, this.x + 255, this.y + 185, -14803166);
            this.renderOutline(guiGraphics, this.x + 75, this.y + 75, 180, 110, -11644581);
            return;
        }
        guiGraphics.fill(this.x + 75, this.y + 75, this.x + 255, this.y + 185, -14013649);
        this.renderOutline(guiGraphics, this.x + 75, this.y + 75, 180, 110, -7629666);
        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate((float)(this.x + 149), (float)(this.y + 114), 0.0f);
        guiGraphics.pose().scale(2.0f, 2.0f, 1.0f);
        guiGraphics.renderFakeItem(this.batteryStack, 0, 0);
        guiGraphics.pose().popPose();
        guiGraphics.fill(this.x + 120, this.y + 195, this.x + 210, this.y + 220, -16612153);
        int fillW = (int)(88.0f * (this.batteryN2Level / 100.0f));
        guiGraphics.fill(this.x + 121, this.y + 196, this.x + 121 + fillW, this.y + 219, 1426128844);
        this.renderOutline(guiGraphics, this.x + 120, this.y + 195, 90, 25, -16723201);
        guiGraphics.drawCenteredString(this.font, "RACIRE N2 (" + (int)this.batteryN2Level + "%)", this.x + 165, this.y + 203, -1);
        int bx = this.x + (this.isDraggingBlack ? 30 : 70);
        if (!this.batteryBlackDisconnected) {
            guiGraphics.fill(this.x + 75, this.y + 97, bx + 5, this.y + 98, -15658735);
            guiGraphics.fill(bx, this.y + 90, bx + 10, this.y + 105, -15658735);
            guiGraphics.drawString(this.font, "-", bx + 3, this.y + 92, -1, false);
            if (!this.batteryBlackUnscrewed) {
                guiGraphics.fill(bx + 2, this.y + 87, bx + 8, this.y + 90, -4959479);
                if (this.selectedBolt == 10) {
                    guiGraphics.fill(bx - 3, this.y + 82, bx - 3 + (int)(16.0f * this.boltProgress), this.y + 84, -11141291);
                }
            }
            if (this.pliersEquipped && this.batteryBlackUnscrewed) {
                guiGraphics.drawString(this.font, "<--", bx - 22, this.y + 93, -11141291, false);
            }
        }
        int rx = this.x + (this.isDraggingRed ? 300 : 260);
        if (!this.batteryRedDisconnected) {
            guiGraphics.fill(this.x + 255, this.y + 97, rx - 5, this.y + 98, -52429);
            guiGraphics.fill(rx - 10, this.y + 90, rx, this.y + 105, -52429);
            guiGraphics.drawString(this.font, "+", rx - 8, this.y + 92, -1, false);
            if (this.batteryBlackDisconnected && !this.batteryRedUnscrewed) {
                guiGraphics.fill(rx - 8, this.y + 87, rx - 2, this.y + 90, -4959479);
                if (this.selectedBolt == 11) {
                    guiGraphics.fill(rx - 13, this.y + 82, rx - 13 + (int)(16.0f * this.boltProgress), this.y + 84, -11141291);
                }
            }
            if (this.pliersEquipped && this.batteryBlackDisconnected && this.batteryRedUnscrewed) {
                guiGraphics.drawString(this.font, "-->", rx + 4, this.y + 93, -11141291, false);
            }
        }
        if (this.batteryBlackDisconnected && this.batteryRedDisconnected && !this.batteryTaken) {
            this.renderOutline(guiGraphics, this.x + 373 - 2, this.y + 144 - 2, 28, 28, 0x5500FF00);
        }
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int bx;
        int i;
        this.lastFeedbackMsg = "";
        float scale = this.getScale();
        int mx = (int)(mouseX / (double)scale);
        int my = (int)(mouseY / (double)scale);
        int rx = mx - this.x;
        int ry = my - this.y;
        if (this.checkHover(this.x + 373, this.y + 48, 24, 24, mx, my)) {
            this.playClickSound();
            this.screwdriverEquipped = !this.screwdriverEquipped;
            this.pliersEquipped = false;
            return true;
        }
        if (this.checkHover(this.x + 373, this.y + 96, 24, 24, mx, my)) {
            this.playClickSound();
            this.pliersEquipped = !this.pliersEquipped;
            this.screwdriverEquipped = false;
            return true;
        }
        if (this.checkHover(this.x + 373, this.y + 144, 24, 24, mx, my)) {
            if (this.currentPhase == 2 && this.panelCoverInInventory) {
                this.playClickSound();
                this.isDraggingCover = true;
                return true;
            }
            if (this.antennaType == AntennaType.CPU && this.cpuTaken && this.fanInInventory) {
                this.playClickSound();
                this.isDraggingFan = true;
                return true;
            }
        }
        if (this.currentPhase == 0) {
            for (i = 0; i < 4; ++i) {
                bx = this.boltCoords[i][0];
                int by = this.boltCoords[i][1];
                if (!(Math.hypot(rx - bx, ry - by) < 12.0) || this.phase1Bolts[i]) continue;
                if (this.screwdriverEquipped) {
                    this.selectedBolt = i;
                    this.boltProgress = 0.0f;
                } else {
                    this.feedbackMsg = "Echipeaza surubelnita din sidebar!";
                    this.feedbackTicks = 40;
                    this.playClickSound();
                }
                return true;
            }
        }
        if (this.currentPhase == 1) {
            switch (this.antennaType) {
                case WIRE: {
                    int[] wireY = new int[]{90, 135, 180};
                    for (int i2 = 0; i2 < 3; ++i2) {
                        int wy = wireY[i2];
                        if (Math.abs(ry - wy) >= 10 || this.wireCut[i2]) continue;
                        if (this.pliersEquipped) {
                            int expected = this.wireTargetOrder.get(this.wiresCutCount);
                            int current = this.wireColors.get(i2);
                            if (current == expected) {
                                if (rx >= 90 && rx <= 120 && !this.wireCuts[i2][0]) {
                                    this.playClickSound();
                                    this.wireCuts[i2][0] = true;
                                    this.checkWireFullyCut(i2);
                                    return true;
                                }
                                if (rx < 200 || rx > 230 || this.wireCuts[i2][1]) continue;
                                this.playClickSound();
                                this.wireCuts[i2][1] = true;
                                this.checkWireFullyCut(i2);
                                return true;
                            }
                            if ((rx < 90 || rx > 120) && (rx < 200 || rx > 230)) continue;
                            this.triggerFail();
                            return true;
                        }
                        if ((rx < 90 || rx > 120) && (rx < 200 || rx > 230)) continue;
                        this.feedbackMsg = "Echipeaza clestele din sidebar!";
                        this.feedbackTicks = 40;
                        this.playClickSound();
                        return true;
                    }
                    break;
                }
                case CPU: {
                    boolean fanRemoved;
                    boolean bl = fanRemoved = this.cpuBolts[0] && this.cpuBolts[1] && this.cpuBolts[2] && this.cpuBolts[3];
                    if (!fanRemoved) {
                        int[][] fanBolts = new int[][]{{132, 78}, {202, 78}, {132, 152}, {202, 152}};
                        for (i = 0; i < 4; ++i) {
                            fbx = fanBolts[i][0];
                            fby = fanBolts[i][1];
                            if (!(Math.hypot(rx - fbx, ry - fby) < 8.0) || this.cpuBolts[i]) continue;
                            if (this.screwdriverEquipped) {
                                this.selectedBolt = i;
                                this.boltProgress = 0.0f;
                            } else {
                                this.feedbackMsg = "Echipeaza surubelnita din sidebar!";
                                this.feedbackTicks = 40;
                                this.playClickSound();
                            }
                            return true;
                        }
                    } else {
                        if (!this.cpuTaken) {
                            if (this.screwdriverEquipped || this.pliersEquipped) {
                                this.feedbackMsg = "Desechipeaza uneltele din mana!";
                                this.feedbackTicks = 40;
                                return true;
                            }
                            if (rx >= 115 && rx <= 122 && ry >= 95 && ry <= 135) {
                                this.playClickSound();
                                this.cpuLeftClamp = !this.cpuLeftClamp;
                                return true;
                            }
                            if (rx >= 212 && rx <= 219 && ry >= 95 && ry <= 135) {
                                this.playClickSound();
                                this.cpuRightClamp = !this.cpuRightClamp;
                                return true;
                            }
                            if (!this.cpuLeftClamp || !this.cpuRightClamp || rx < 137 || rx > 197 || Math.abs(ry - this.cpuDragY) >= 30) break;
                            this.isDraggingCpu = true;
                            return true;
                        }
                        if (!this.fanReturned) break;
                        int[][] fanBolts = new int[][]{{132, 78}, {202, 78}, {132, 152}, {202, 152}};
                        for (i = 0; i < 4; ++i) {
                            fbx = fanBolts[i][0];
                            fby = fanBolts[i][1];
                            if (!(Math.hypot(rx - fbx, ry - fby) < 8.0) || this.cpuBolts[i]) continue;
                            if (this.screwdriverEquipped) {
                                this.selectedBolt = i;
                                this.boltProgress = 0.0f;
                            } else {
                                this.feedbackMsg = "Echipeaza surubelnita din sidebar!";
                                this.feedbackTicks = 40;
                                this.playClickSound();
                            }
                            return true;
                        }
                    }
                    break;
                }
                case HDD: {
                    boolean bothCut;
                    if (!this.hddUnlocked) {
                        boolean matched;
                        if (ry >= 172 && ry <= 184) {
                            if (rx >= 60 && rx <= 80) {
                                this.playClickSound();
                                this.hddPlayerFreq = Math.max(1.0f, this.hddPlayerFreq - 0.2f);
                                return true;
                            }
                            if (rx >= 130 && rx <= 150) {
                                this.playClickSound();
                                this.hddPlayerFreq = Math.min(5.0f, this.hddPlayerFreq + 0.2f);
                                return true;
                            }
                            if (rx >= 180 && rx <= 200) {
                                this.playClickSound();
                                this.hddPlayerAmp = Math.max(10.0f, this.hddPlayerAmp - 2.0f);
                                return true;
                            }
                            if (rx >= 250 && rx <= 270) {
                                this.playClickSound();
                                this.hddPlayerAmp = Math.min(40.0f, this.hddPlayerAmp + 2.0f);
                                return true;
                            }
                        }
                        boolean bl = matched = Math.abs(this.hddPlayerFreq - this.hddTargetFreq) < 0.35f && Math.abs(this.hddPlayerAmp - this.hddTargetAmp) < 6.0f;
                        if (!matched || rx < 95 || rx > 235 || ry < 95 || ry > 125) break;
                        this.playClickSound();
                        this.hddUnlocked = true;
                        return true;
                    }
                    boolean bl = bothCut = this.hddWiresCut[0] && this.hddWiresCut[1];
                    if (!bothCut) {
                        if (this.pliersEquipped) {
                            if (rx >= 195 && rx <= 225 && Math.abs(ry - 117) < 10 && !this.hddWiresCut[0]) {
                                this.playClickSound();
                                this.hddWiresCut[0] = true;
                                return true;
                            }
                            if (rx < 195 || rx > 225 || Math.abs(ry - 157) >= 10 || this.hddWiresCut[1]) break;
                            this.playClickSound();
                            this.hddWiresCut[1] = true;
                            return true;
                        }
                        if (rx < 195 || rx > 225 || Math.abs(ry - 117) >= 10 && Math.abs(ry - 157) >= 10) break;
                        this.feedbackMsg = "Echipeaza clestele din sidebar!";
                        this.feedbackTicks = 40;
                        return true;
                    }
                    if (!this.hddSlidCompleted) {
                        int hx = this.hddSlideX;
                        if (rx < hx - 40 || rx > hx + 40 || ry < 97 || ry > 177) break;
                        this.hddSlidOut = true;
                        return true;
                    }
                    if (this.hddTaken || rx < 215 || rx > 295 || ry < 97 || ry > 177) break;
                    this.isDraggingHddFromEdge = true;
                    return true;
                }
                case COIL: {
                    if (this.coilDischarged || Math.abs(rx - this.rodX) >= 15 || Math.abs(ry - this.rodY) >= 30) break;
                    this.isDraggingRod = true;
                    return true;
                }
                case BATTERY: {
                    if (rx >= 120 && rx <= 210 && ry >= 195 && ry <= 220) {
                        if (this.screwdriverEquipped || this.pliersEquipped) {
                            this.feedbackMsg = "Foloseste mana libera pentru a apasa butonul!";
                            this.feedbackTicks = 40;
                            return true;
                        }
                        if (this.batteryN2Level < 20.0f) {
                            this.feedbackMsg = "Presiune N2 insuficienta!";
                            this.feedbackTicks = 40;
                            return true;
                        }
                        this.playClickSound();
                        this.batteryTemperature = Math.max(20.0f, this.batteryTemperature - 30.0f);
                        this.batteryN2Level -= 20.0f;
                        return true;
                    }
                    if (!this.batteryBlackDisconnected && !this.batteryBlackUnscrewed && Math.hypot(rx - 70, ry - 97) < 16.0) {
                        if (this.screwdriverEquipped) {
                            this.selectedBolt = 10;
                            this.boltProgress = 0.0f;
                        } else {
                            this.feedbackMsg = "Echipeaza surubelnita din sidebar!";
                            this.feedbackTicks = 40;
                        }
                        return true;
                    }
                    if (this.batteryBlackDisconnected && !this.batteryRedDisconnected && !this.batteryRedUnscrewed && Math.hypot(rx - 260, ry - 97) < 16.0) {
                        if (this.screwdriverEquipped) {
                            this.selectedBolt = 11;
                            this.boltProgress = 0.0f;
                        } else {
                            this.feedbackMsg = "Echipeaza surubelnita din sidebar!";
                            this.feedbackTicks = 40;
                        }
                        return true;
                    }
                    if (!this.batteryBlackDisconnected && this.batteryBlackUnscrewed && Math.hypot(rx - 70, ry - 97) < 16.0) {
                        if (this.pliersEquipped) {
                            this.isDraggingBlack = true;
                        } else {
                            this.feedbackMsg = "Echipeaza clestele din sidebar!";
                            this.feedbackTicks = 40;
                        }
                        return true;
                    }
                    if (!this.batteryRedDisconnected && this.batteryBlackDisconnected && this.batteryRedUnscrewed && Math.hypot(rx - 260, ry - 97) < 16.0) {
                        if (this.pliersEquipped) {
                            this.isDraggingRed = true;
                        } else {
                            this.feedbackMsg = "Echipeaza clestele din sidebar!";
                            this.feedbackTicks = 40;
                        }
                        return true;
                    }
                    if (!this.batteryBlackDisconnected || !this.batteryRedDisconnected || this.batteryTaken || rx < 75 || rx > 255 || ry < 75 || ry > 185) break;
                    this.isDraggingBattery = true;
                    return true;
                }
            }
        }
        if (this.currentPhase == 2 && !this.panelCoverInInventory) {
            for (i = 0; i < 4; ++i) {
                bx = this.boltCoords[i][0];
                int by = this.boltCoords[i][1];
                if (!(Math.hypot(rx - bx, ry - by) < 12.0) || this.phase3Bolts[i]) continue;
                if (this.screwdriverEquipped) {
                    this.selectedBolt = i;
                    this.boltProgress = 0.0f;
                } else {
                    this.feedbackMsg = "Echipeaza surubelnita din sidebar!";
                    this.feedbackTicks = 40;
                    this.playClickSound();
                }
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        float scale = this.getScale();
        int mx = (int)(mouseX / (double)scale);
        int my = (int)(mouseY / (double)scale);
        int rx = mx - this.x;
        int ry = my - this.y;
        if (this.currentPhase == 2 && this.isDraggingCover) {
            if (rx >= 5 && rx <= 330 && ry >= 25 && ry <= 250) {
                this.playClickSound();
                this.panelCoverInInventory = false;
            }
            this.isDraggingCover = false;
        }
        if (this.antennaType == AntennaType.CPU && this.cpuTaken && this.isDraggingFan) {
            if (rx >= 117 && rx <= 217 && ry >= 65 && ry <= 165) {
                this.playClickSound();
                this.fanReturned = true;
                this.fanInInventory = false;
                for (int j = 0; j < 4; ++j) {
                    this.cpuBolts[j] = false;
                }
            }
            this.isDraggingFan = false;
        }
        this.selectedBolt = -1;
        this.boltProgress = 0.0f;
        this.isDraggingCpu = false;
        this.isDraggingRod = false;
        this.isDraggingFan = false;
        this.hddSlidOut = false;
        this.isDraggingBlack = false;
        this.isDraggingRed = false;
        if (this.antennaType == AntennaType.HDD && this.currentPhase == 1 && this.hddUnlocked && this.hddSlideX < 255 && !this.hddSlidCompleted) {
            this.hddSlideX = 85;
        }
        if (this.isDraggingHddFromEdge) {
            if (rx >= 363 && rx <= 407 && ry >= 134 && ry <= 178) {
                this.playClickSound();
                this.hddTaken = true;
                this.currentPhase = 2;
            }
            this.isDraggingHddFromEdge = false;
        }
        if (this.isDraggingBattery) {
            if (rx >= 363 && rx <= 407 && ry >= 134 && ry <= 178) {
                this.playClickSound();
                this.batteryTaken = true;
                this.currentPhase = 2;
            }
            this.isDraggingBattery = false;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        float scale = this.getScale();
        int mx = (int)(mouseX / (double)scale);
        int my = (int)(mouseY / (double)scale);
        int rx = mx - this.x;
        int ry = my - this.y;
        if (this.currentPhase == 1) {
            switch (this.antennaType) {
                case CPU: {
                    if (!this.isDraggingCpu) break;
                    this.cpuDragY = Math.max(30, Math.min(120, ry));
                    if (this.cpuDragY <= 50) {
                        this.playClickSound();
                        this.cpuTaken = true;
                        this.isDraggingCpu = false;
                    }
                    return true;
                }
                case HDD: {
                    boolean bothCut;
                    boolean bl = bothCut = this.hddWiresCut[0] && this.hddWiresCut[1];
                    if (!this.hddSlidOut || !bothCut) break;
                    this.hddSlideX = Math.max(85, Math.min(260, rx));
                    if (this.hddSlideX >= 255) {
                        this.playClickSound();
                        this.hddSlidCompleted = true;
                        this.hddSlidOut = false;
                    }
                    return true;
                }
                case COIL: {
                    if (!this.isDraggingRod) break;
                    this.rodX = Math.max(10, Math.min(320, rx));
                    this.rodY = Math.max(10, Math.min(220, ry));
                    if (this.rodX >= 210 && this.rodX <= 270 && this.rodY >= 70 && this.rodY <= 130) {
                        this.playClickSound();
                        this.coilDischarged = true;
                        this.isDraggingRod = false;
                    }
                    return true;
                }
                case BATTERY: {
                    if (this.isDraggingBlack) {
                        int bx = Math.max(30, Math.min(80, rx));
                        if (bx <= 45) {
                            this.playClickSound();
                            this.batteryBlackDisconnected = true;
                            this.isDraggingBlack = false;
                        }
                        return true;
                    }
                    if (this.isDraggingRed && this.batteryBlackDisconnected) {
                        int rxDrag = Math.max(250, Math.min(300, rx));
                        if (rxDrag >= 285) {
                            this.playClickSound();
                            this.batteryRedDisconnected = true;
                            this.isDraggingRed = false;
                        }
                        return true;
                    }
                    if (!this.isDraggingBattery) break;
                    return true;
                }
            }
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.minecraft == null) {
            return false;
        }
        if (this.minecraft.options.keyInventory.isActiveAndMatches(InputConstants.getKey((int)keyCode, (int)scanCode))) {
            this.onClose();
            return true;
        }
        int keyUp = this.minecraft.options.keyUp.getKey().getValue();
        int keyLeft = this.minecraft.options.keyLeft.getKey().getValue();
        int keyDown = this.minecraft.options.keyDown.getKey().getValue();
        int keyRight = this.minecraft.options.keyRight.getKey().getValue();
        int keyJump = this.minecraft.options.keyJump.getKey().getValue();
        if (this.currentPhase == 1 && this.antennaType == AntennaType.HDD && !this.hddUnlocked) {
            if (keyCode == keyLeft) {
                this.hddPlayerFreq = Math.max(1.0f, this.hddPlayerFreq - 0.1f);
                return true;
            }
            if (keyCode == keyRight) {
                this.hddPlayerFreq = Math.min(5.0f, this.hddPlayerFreq + 0.1f);
                return true;
            }
            if (keyCode == keyDown) {
                this.hddPlayerAmp = Math.max(10.0f, this.hddPlayerAmp - 1.0f);
                return true;
            }
            if (keyCode == keyUp) {
                this.hddPlayerAmp = Math.min(40.0f, this.hddPlayerAmp + 1.0f);
                return true;
            }
        }
        if (this.currentPhase == 1 && this.antennaType == AntennaType.COIL && this.coilDischarged && keyCode == keyJump) {
            int[][] nutCoords = new int[][]{{90, 120}, {165, 180}, {240, 120}};
            for (int i = 0; i < 3; ++i) {
                if (this.coilNuts[i]) continue;
                float target = this.coilNutTargets[i];
                if (Math.abs(this.coilQteAngle - target) < 18.0f) {
                    this.playClickSound();
                    this.coilNuts[i] = true;
                    boolean allDone = true;
                    for (boolean n : this.coilNuts) {
                        if (n) continue;
                        allDone = false;
                    }
                    if (!allDone) break;
                    this.currentPhase = 2;
                    break;
                }
                this.feedbackMsg = "Ai ratat sincronizarea piulitei!";
                this.feedbackTicks = 30;
                if (this.minecraft == null || this.minecraft.player == null) break;
                this.minecraft.level.playSound(null, this.minecraft.player.getX(), this.minecraft.player.getY(), this.minecraft.player.getZ(), SoundEvents.DISPENSER_FAIL, SoundSource.PLAYERS, 0.8f, 0.8f);
                break;
            }
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
}
