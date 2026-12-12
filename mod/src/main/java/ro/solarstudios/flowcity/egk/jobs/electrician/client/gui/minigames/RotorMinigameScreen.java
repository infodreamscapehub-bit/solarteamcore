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

public class RotorMinigameScreen
extends BaseElectricianMinigameScreen {
    private final boolean[] bolts = new boolean[4];
    private final float[] boltRotations = new float[4];
    private final int[] unscrewTimers = new int[4];
    private int unboltedCount = 0;
    private boolean generatorCoverRemoved = false;
    private float greaseProgress = 0.0f;
    private boolean bearingsGreased = false;
    private boolean oldRotorRemoved = false;
    private boolean isDraggingOldRotor = false;
    private float binOpenProgress = 0.0f;
    private boolean newCorePlaced = false;
    private boolean isDraggingNewCore = false;
    private boolean newCasingPlaced = false;
    private boolean isDraggingNewCasing = false;
    private float rotorAlignmentAngle = 45.0f;
    private boolean wrenchEquipped = false;
    private int dragX = 0;
    private int dragY = 0;
    private String feedbackMsg = "";
    private int feedbackTicks = 0;

    public RotorMinigameScreen() {
        super("rotor");
    }

    @Override
    protected void initGame() {
        this.unboltedCount = 0;
        this.generatorCoverRemoved = false;
        this.greaseProgress = 0.0f;
        this.bearingsGreased = false;
        this.oldRotorRemoved = false;
        this.isDraggingOldRotor = false;
        this.binOpenProgress = 0.0f;
        this.newCorePlaced = false;
        this.isDraggingNewCore = false;
        this.newCasingPlaced = false;
        this.isDraggingNewCasing = false;
        this.rotorAlignmentAngle = 45.0f;
        this.wrenchEquipped = false;
        this.feedbackMsg = "";
        this.feedbackTicks = 0;
        for (int i = 0; i < 4; ++i) {
            this.bolts[i] = false;
            this.boltRotations[i] = 0.0f;
            this.unscrewTimers[i] = 0;
        }
    }

    @Override
    protected void renderGame(GuiGraphics graphics, int mouseX, int mouseY) {
        Font font = this.font;
        if (this.feedbackTicks > 0) {
            graphics.drawCenteredString(font, this.feedbackMsg, this.x + 167, this.y + 232, -1096636);
        }
        if (this.unboltedCount < 4) {
            graphics.drawCenteredString(font, "Desurubeaza capacul (echipeaza cheia):", this.x + 167, this.y + 30, -7629666);
            graphics.fill(this.x + 97, this.y + 50, this.x + 237, this.y + 160, -11840157);
            this.renderOutline(graphics, this.x + 97, this.y + 50, 140, 110, -9735552);
            graphics.drawCenteredString(font, "CAPAC GENERATOR", this.x + 167, this.y + 100, -920071);
            for (int i = 0; i < 4; ++i) {
                int sx = i % 2 == 0 ? this.x + 107 : this.x + 227;
                int sy = i < 2 ? this.y + 60 : this.y + 150;
                this.drawScrew(graphics, sx, sy, this.bolts[i], this.boltRotations[i]);
                if (this.unscrewTimers[i] <= 0) continue;
                graphics.fill(sx - 8, sy + 7, sx + 8, sy + 9, -15656921);
                int progressW = (int)(16.0f * (1.0f - (float)this.unscrewTimers[i] / 40.0f));
                graphics.fill(sx - 8, sy + 7, sx - 8 + progressW, sy + 9, -16723201);
            }
        } else if (!this.generatorCoverRemoved) {
            graphics.drawCenteredString(font, "Click pe capac pentru a-l indeparta:", this.x + 167, this.y + 30, -7629666);
            graphics.fill(this.x + 97, this.y + 50, this.x + 237, this.y + 160, -11840157);
            this.renderOutline(graphics, this.x + 97, this.y + 50, 140, 110, -9735552);
            graphics.drawCenteredString(font, "CAPAC GENERATOR", this.x + 167, this.y + 100, -920071);
            graphics.drawCenteredString(font, "(CLICK PENTRU DESCHIDERE)", this.x + 167, this.y + 115, -6511697);
        } else if (!this.bearingsGreased) {
            graphics.drawCenteredString(font, "Lubrifiaza cele 2 lagare (drag click):", this.x + 167, this.y + 30, -7629666);
            graphics.fill(this.x + 97, this.y + 50, this.x + 237, this.y + 160, -14735049);
            this.renderOutline(graphics, this.x + 97, this.y + 50, 140, 110, -13156015);
            graphics.fill(this.x + 164, this.y + 55, this.x + 170, this.y + 155, -6511697);
            boolean upHover = this.checkHover(this.x + 159, this.y + 68, 16, 16, mouseX, mouseY);
            boolean lowHover = this.checkHover(this.x + 159, this.y + 118, 16, 16, mouseX, mouseY);
            graphics.fill(this.x + 159, this.y + 68, this.x + 175, this.y + 84, upHover ? 1727774500 : 0x33FFFFFF);
            this.renderOutline(graphics, this.x + 159, this.y + 68, 16, 16, -2008328861);
            graphics.fill(this.x + 159, this.y + 118, this.x + 175, this.y + 134, lowHover ? 1727774500 : 0x33FFFFFF);
            this.renderOutline(graphics, this.x + 159, this.y + 118, 16, 16, -2008328861);
            if (this.greaseProgress > 0.0f) {
                int upG = (int)(8.0f * this.greaseProgress);
                graphics.fill(this.x + 161, this.y + 74, this.x + 161 + upG, this.y + 78, -278748);
                graphics.fill(this.x + 161, this.y + 124, this.x + 161 + upG, this.y + 128, -278748);
            }
            graphics.drawCenteredString(font, (int)(this.greaseProgress * 100.0f) + "% vaselina", this.x + 167, this.y + 142, -278748);
        } else if (!this.oldRotorRemoved) {
            graphics.drawCenteredString(font, "Trage rotorul defect in cosul de gunoi:", this.x + 167, this.y + 30, -7629666);
            graphics.fill(this.x + 97, this.y + 50, this.x + 237, this.y + 160, -14735049);
            this.renderOutline(graphics, this.x + 97, this.y + 50, 140, 110, -13156015);
            if (this.isDraggingOldRotor) {
                this.drawRotorBody(graphics, this.dragX - 30, this.dragY - 45, 60, 90, -8446691, -15656921);
            } else {
                this.drawRotorBody(graphics, this.x + 137, this.y + 60, 60, 90, -8446691, -15656921);
            }
            int binW = 55;
            int binH = 50;
            int binX = this.x + 360;
            int binY = this.y + 265;
            boolean closeToBin = this.isDraggingOldRotor && this.checkHover(binX - 30, binY - 30, binW + 60, binH + 60, mouseX, mouseY);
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
        } else if (!this.newCorePlaced) {
            graphics.drawCenteredString(font, "Trage noul Motor Core pe axul lagarului:", this.x + 167, this.y + 30, -7629666);
            graphics.fill(this.x + 137 - 2, this.y + 60 - 2, this.x + 197 + 2, this.y + 150 + 2, 571521409);
            this.renderOutline(graphics, this.x + 137 - 2, this.y + 60 - 2, 64, 94, -15681151);
            graphics.fill(this.x + 97, this.y + 50, this.x + 237, this.y + 160, -14735049);
            this.renderOutline(graphics, this.x + 97, this.y + 50, 140, 110, -13156015);
            graphics.fill(this.x + 164, this.y + 55, this.x + 170, this.y + 155, -6511697);
            if (this.isDraggingNewCore) {
                this.drawRotorBody(graphics, this.dragX - 30, this.dragY - 45, 60, 90, -2525434, -11840157);
            }
        } else if (!this.newCasingPlaced) {
            graphics.drawCenteredString(font, "Trage noua carcasa metalica pe generator:", this.x + 167, this.y + 30, -7629666);
            graphics.fill(this.x + 97 - 2, this.y + 50 - 2, this.x + 237 + 2, this.y + 160 + 2, 571521409);
            this.renderOutline(graphics, this.x + 97 - 2, this.y + 50 - 2, 144, 114, -15681151);
            graphics.fill(this.x + 97, this.y + 50, this.x + 237, this.y + 160, -14735049);
            this.renderOutline(graphics, this.x + 97, this.y + 50, 140, 110, -13156015);
            this.drawRotorBody(graphics, this.x + 137, this.y + 60, 60, 90, -2525434, -11840157);
            if (this.isDraggingNewCasing) {
                graphics.fill(this.dragX - 70, this.dragY - 55, this.dragX + 70, this.dragY + 55, -867478173);
                this.renderOutline(graphics, this.dragX - 70, this.dragY - 55, 140, 110, -9735552);
            }
        } else {
            graphics.drawCenteredString(font, "Aliniaza cu rotita mouse-ului la 90 grade:", this.x + 167, this.y + 30, -7629666);
            graphics.drawCenteredString(font, "Unghi: " + (int)this.rotorAlignmentAngle + " / Tinta: 90", this.x + 167, this.y + 42, -278748);
            graphics.fill(this.x + 97, this.y + 50, this.x + 237, this.y + 160, -11840157);
            this.renderOutline(graphics, this.x + 97, this.y + 50, 140, 110, -9735552);
            this.drawRotorBody(graphics, this.x + 137, this.y + 60, 60, 90, -2525434, -11840157);
            double angleRad = Math.toRadians(this.rotorAlignmentAngle);
            int dialCX = this.x + 167;
            int dialCY = this.y + 105;
            int lineX = (int)((double)dialCX + Math.cos(angleRad) * 35.0);
            int lineY = (int)((double)dialCY + Math.sin(angleRad) * 35.0);
            graphics.fill(dialCX - 1, dialCY - 1, lineX, lineY, -16723201);
            graphics.fill(dialCX, dialCY - 35, dialCX + 1, dialCY + 35, 1074837889);
        }
        if (this.wrenchEquipped) {
            graphics.renderFakeItem(new ItemStack((ItemLike)ElectricityRegistry.POWER_WRENCH.get()), mouseX - 8, mouseY - 8);
        }
    }

    private void drawRotorBody(GuiGraphics graphics, int rx, int ry, int rw, int rh, int coilCol, int coreCol) {
        graphics.fill(rx + rw / 2 - 4, ry, rx + rw / 2 + 4, ry + rh, -6511697);
        graphics.fill(rx + 10, ry + 15, rx + rw - 10, ry + rh - 15, coreCol);
        graphics.fill(rx, ry + 25, rx + rw, ry + 35, coilCol);
        graphics.fill(rx, ry + 55, rx + rw, ry + 65, coilCol);
    }

    private void drawScrew(GuiGraphics graphics, int sx, int sy, boolean removed, float rotation) {
        if (removed) {
            graphics.fill(sx - 3, sy - 3, sx + 3, sy + 3, -15656921);
            this.renderOutline(graphics, sx - 3, sy - 3, 6, 6, -13156015);
        } else {
            graphics.fill(sx - 5, sy - 5, sx + 5, sy + 5, -6511697);
            graphics.fill(sx - 4, sy - 4, sx + 4, sy + 4, -3025445);
            double rad = Math.toRadians(rotation);
            int cosOffset = (int)(Math.cos(rad) * 4.0);
            int sinOffset = (int)(Math.sin(rad) * 4.0);
            graphics.fill(sx - cosOffset, sy - sinOffset, sx + cosOffset, sy + sinOffset, -13156015);
            graphics.fill(sx + sinOffset, sy - cosOffset, sx - sinOffset, sy + cosOffset, -13156015);
        }
    }

    @Override
    protected void tickGame() {
        if (this.feedbackTicks > 0) {
            --this.feedbackTicks;
        }
        for (int i = 0; i < 4; ++i) {
            if (this.unscrewTimers[i] <= 0) continue;
            int n = i;
            this.unscrewTimers[n] = this.unscrewTimers[n] - 1;
            int n2 = i;
            this.boltRotations[n2] = this.boltRotations[n2] + 15.0f;
            if (this.unscrewTimers[i] % 10 == 0) {
                this.playSound(SoundEvents.SPYGLASS_USE, 1.4f);
            }
            if (this.unscrewTimers[i] != 0) continue;
            this.bolts[i] = true;
            ++this.unboltedCount;
            this.playSound(SoundEvents.ITEM_FRAME_REMOVE_ITEM, 1.2f);
            if (this.unboltedCount < 4 || !this.wrenchEquipped) continue;
            this.wrenchEquipped = false;
            if (this.sidebarItems.size() <= 0) continue;
            this.sidebarItems.set(0, new ItemStack((ItemLike)ElectricityRegistry.POWER_WRENCH.get()));
        }
    }

    @Override
    protected boolean gameMouseClicked(int mouseX, int mouseY, int button) {
        if (this.unboltedCount < 4) {
            if (this.checkHover(this.x + 373, this.y + 48, 24, 24, mouseX, mouseY)) {
                this.wrenchEquipped = !this.wrenchEquipped;
                this.playSound(SoundEvents.ITEM_PICKUP, 1.0f);
                if (this.wrenchEquipped) {
                    if (this.sidebarItems.size() > 0) {
                        this.sidebarItems.set(0, ItemStack.EMPTY);
                    }
                } else if (this.sidebarItems.size() > 0) {
                    this.sidebarItems.set(0, new ItemStack((ItemLike)ElectricityRegistry.POWER_WRENCH.get()));
                }
                return true;
            }
            if (this.wrenchEquipped) {
                boolean anyActive = false;
                for (int t : this.unscrewTimers) {
                    if (t <= 0) continue;
                    anyActive = true;
                }
                if (!anyActive) {
                    for (int i = 0; i < 4; ++i) {
                        int sy;
                        int sx = i % 2 == 0 ? this.x + 107 : this.x + 227;
                        sy = i < 2 ? this.y + 60 : this.y + 150;
                        if (this.bolts[i] || this.unscrewTimers[i] != 0 || !this.checkHover(sx - 6, sy - 6, 12, 12, mouseX, mouseY)) continue;
                        this.unscrewTimers[i] = 40;
                        this.playSound(SoundEvents.SPYGLASS_USE, 1.4f);
                        return true;
                    }
                }
            } else {
                for (int i = 0; i < 4; ++i) {
                    int sy;
                    int sx = i % 2 == 0 ? this.x + 107 : this.x + 227;
                    sy = i < 2 ? this.y + 60 : this.y + 150;
                    if (this.bolts[i] || !this.checkHover(sx - 6, sy - 6, 12, 12, mouseX, mouseY)) continue;
                    this.playSound((Holder<SoundEvent>)SoundEvents.NOTE_BLOCK_BASS, 0.5f);
                    this.feedbackMsg = "Echipeaza cheia din dreapta mai intai!";
                    this.feedbackTicks = 35;
                    return true;
                }
            }
        } else if (!this.generatorCoverRemoved) {
            if (this.checkHover(this.x + 97, this.y + 50, 140, 110, mouseX, mouseY)) {
                this.playSound(SoundEvents.WOODEN_TRAPDOOR_OPEN, 1.1f);
                this.generatorCoverRemoved = true;
                return true;
            }
        } else if (this.bearingsGreased && !this.oldRotorRemoved) {
            if (this.checkHover(this.x + 137, this.y + 60, 60, 90, mouseX, mouseY)) {
                this.isDraggingOldRotor = true;
                this.dragX = mouseX;
                this.dragY = mouseY;
                this.playSound(SoundEvents.ITEM_PICKUP, 1.0f);
                return true;
            }
        } else if (this.oldRotorRemoved && !this.newCorePlaced) {
            if (this.checkHover(this.x + 373, this.y + 92, 24, 24, mouseX, mouseY)) {
                this.isDraggingNewCore = true;
                this.dragX = mouseX;
                this.dragY = mouseY;
                this.playSound(SoundEvents.ITEM_PICKUP, 1.0f);
                if (this.sidebarItems.size() > 1) {
                    this.sidebarItems.set(1, ItemStack.EMPTY);
                }
                return true;
            }
        } else if (this.newCorePlaced && !this.newCasingPlaced && this.checkHover(this.x + 373, this.y + 136, 24, 24, mouseX, mouseY)) {
            this.isDraggingNewCasing = true;
            this.dragX = mouseX;
            this.dragY = mouseY;
            this.playSound(SoundEvents.ITEM_PICKUP, 1.0f);
            if (this.sidebarItems.size() > 2) {
                this.sidebarItems.set(2, ItemStack.EMPTY);
            }
            return true;
        }
        return false;
    }

    @Override
    protected boolean gameMouseReleased(int mouseX, int mouseY, int button) {
        if (this.isDraggingOldRotor) {
            this.isDraggingOldRotor = false;
            int binX = this.x + 360;
            int binY = this.y + 265;
            if (this.checkHover(binX - 10, binY - 10, 75, 70, mouseX, mouseY)) {
                this.playSound(SoundEvents.ARMOR_EQUIP_IRON, 1.2f);
                this.oldRotorRemoved = true;
            } else {
                this.playSound((Holder<SoundEvent>)SoundEvents.NOTE_BLOCK_BASS, 0.6f);
                this.triggerErrorShake();
            }
            return true;
        }
        if (this.isDraggingNewCore) {
            this.isDraggingNewCore = false;
            if (this.checkHover(this.x + 137, this.y + 60, 60, 90, mouseX, mouseY)) {
                this.playSound(SoundEvents.ARMOR_EQUIP_IRON, 1.4f);
                this.newCorePlaced = true;
            } else {
                this.playSound((Holder<SoundEvent>)SoundEvents.NOTE_BLOCK_BASS, 0.6f);
                this.triggerErrorShake();
                if (this.sidebarItems.size() > 1) {
                    this.sidebarItems.set(1, new ItemStack((ItemLike)ElectricityRegistry.MOTOR_CORE.get()));
                }
            }
            return true;
        }
        if (this.isDraggingNewCasing) {
            this.isDraggingNewCasing = false;
            if (this.checkHover(this.x + 97, this.y + 50, 140, 110, mouseX, mouseY)) {
                this.playSound(SoundEvents.ANVIL_PLACE, 1.0f);
                this.newCasingPlaced = true;
            } else {
                this.playSound((Holder<SoundEvent>)SoundEvents.NOTE_BLOCK_BASS, 0.6f);
                this.triggerErrorShake();
                if (this.sidebarItems.size() > 2) {
                    this.sidebarItems.set(2, new ItemStack((ItemLike)ElectricityRegistry.METAL_CASING.get()));
                }
            }
            return true;
        }
        return false;
    }

    @Override
    protected boolean gameMouseDragged(int mouseX, int mouseY, int button, double dragX, double dragY) {
        if (this.isDraggingOldRotor || this.isDraggingNewCore || this.isDraggingNewCasing) {
            this.dragX = mouseX;
            this.dragY = mouseY;
            return true;
        }
        if (this.generatorCoverRemoved && !this.bearingsGreased) {
            boolean upper = this.checkHover(this.x + 159, this.y + 68, 16, 16, mouseX, mouseY);
            boolean lower = this.checkHover(this.x + 159, this.y + 118, 16, 16, mouseX, mouseY);
            if (upper || lower) {
                this.greaseProgress = Math.min(1.0f, this.greaseProgress + 0.03f);
                if (this.soundTicks % 4 == 0) {
                    this.playSound(SoundEvents.HONEY_BLOCK_PLACE, 1.1f);
                }
                if (this.greaseProgress >= 1.0f) {
                    this.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.0f);
                    this.bearingsGreased = true;
                }
                return true;
            }
        }
        return false;
    }

    @Override
    protected boolean gameMouseScrolled(int mouseX, int mouseY, double delta) {
        if (this.newCasingPlaced) {
            this.rotorAlignmentAngle = (this.rotorAlignmentAngle + (float)delta * 5.0f + 360.0f) % 360.0f;
            this.playSound(SoundEvents.COMPARATOR_CLICK, 1.2f);
            if (Math.abs(this.rotorAlignmentAngle - 90.0f) < 4.0f) {
                this.playSound(SoundEvents.PLAYER_LEVELUP, 1.0f);
                this.completeMinigame();
            }
            return true;
        }
        return false;
    }

    @Override
    protected String getMinigameTitle() {
        return "Asamblare Rotor Turbina";
    }
}
