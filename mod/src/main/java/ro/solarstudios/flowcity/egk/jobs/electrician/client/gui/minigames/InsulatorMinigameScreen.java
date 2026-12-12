package ro.solarstudios.flowcity.egk.jobs.electrician.client.gui.minigames;

import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import ro.solarstudios.flowcity.egk.jobs.core.registries.ElectricityRegistry;
import ro.solarstudios.flowcity.egk.jobs.electrician.client.gui.minigames.BaseElectricianMinigameScreen;

public class InsulatorMinigameScreen
extends BaseElectricianMinigameScreen {
    private int unboltedCount = 0;
    private final boolean[] bolts = new boolean[3];
    private final float[] boltRotations = new float[3];
    private final int[] unscrewTimers = new int[3];
    private final boolean[][] rustPatches = new boolean[5][5];
    private boolean brushedClean = false;
    private boolean wrenchEquipped = false;
    private final List<RustDebris> debrisList = new ArrayList<RustDebris>();
    private boolean oldInsulatorRemoved = false;
    private boolean isDraggingOldInsulator = false;
    private boolean newInsulatorPlaced = false;
    private boolean isDraggingNewInsulator = false;
    private float binOpenProgress = 0.0f;
    private int dragX = 0;
    private int dragY = 0;
    private int wireWinds = 0;
    private final List<WindingDot> activeDots = new ArrayList<WindingDot>();
    private int spawnCooldown = 0;

    public InsulatorMinigameScreen() {
        super("insulator");
    }

    @Override
    protected void initGame() {
        this.unboltedCount = 0;
        this.brushedClean = false;
        this.wrenchEquipped = false;
        this.oldInsulatorRemoved = false;
        this.isDraggingOldInsulator = false;
        this.newInsulatorPlaced = false;
        this.isDraggingNewInsulator = false;
        this.binOpenProgress = 0.0f;
        this.wireWinds = 0;
        this.spawnCooldown = 0;
        this.debrisList.clear();
        this.activeDots.clear();
        for (int i = 0; i < 3; ++i) {
            this.bolts[i] = false;
            this.boltRotations[i] = 0.0f;
            this.unscrewTimers[i] = 0;
        }
        for (int r = 0; r < 5; ++r) {
            for (int c = 0; c < 5; ++c) {
                this.rustPatches[r][c] = true;
            }
        }
    }

    private int getRustPatchCount() {
        int count = 0;
        for (int r = 0; r < 5; ++r) {
            for (int c = 0; c < 5; ++c) {
                if (!this.rustPatches[r][c]) continue;
                ++count;
            }
        }
        return count;
    }

    @Override
    protected void renderGame(GuiGraphics graphics, int mouseX, int mouseY) {
        Font font = this.font;
        int plateX = this.x + 127;
        int plateY = this.y + 90;
        if (this.unboltedCount < 3) {
            graphics.drawCenteredString(font, "Desurubeaza piulitele suportului (click pe ele):", this.x + 167, this.y + 30, -7629666);
            graphics.fill(plateX, plateY, plateX + 80, plateY + 90, -13156015);
            this.renderOutline(graphics, plateX, plateY, 80, 90, -11840157);
            for (int i = 0; i < 3; ++i) {
                int sx = i == 0 ? plateX + 15 : (i == 1 ? plateX + 65 : plateX + 40);
                int sy = i < 2 ? plateY + 20 : plateY + 70;
                this.drawScrew(graphics, sx, sy, this.bolts[i], this.boltRotations[i]);
                if (this.unscrewTimers[i] <= 0) continue;
                graphics.fill(sx - 8, sy + 7, sx + 8, sy + 9, -15656921);
                int progressW = (int)(16.0f * (1.0f - (float)this.unscrewTimers[i] / 40.0f));
                graphics.fill(sx - 8, sy + 7, sx - 8 + progressW, sy + 9, -16723201);
            }
        } else if (!this.brushedClean) {
            graphics.drawCenteredString(font, "Curata rugina (echipeaza ranga si trage peste):", this.x + 167, this.y + 30, -7629666);
            graphics.fill(plateX, plateY, plateX + 80, plateY + 90, -11840157);
            this.renderOutline(graphics, plateX, plateY, 80, 90, -13156015);
            for (int r = 0; r < 5; ++r) {
                for (int c = 0; c < 5; ++c) {
                    if (!this.rustPatches[r][c]) continue;
                    int px = plateX + c * 16;
                    int py = plateY + r * 18;
                    graphics.fill(px + 1, py + 1, px + 15, py + 17, -8899313);
                    graphics.fill(px + 3, py + 3, px + 13, py + 15, -7192562);
                }
            }
            for (RustDebris d : this.debrisList) {
                graphics.fill((int)d.x - 2, (int)d.y - 2, (int)d.x + 2, (int)d.y + 2, -7192562);
                this.renderOutline(graphics, (int)d.x - 2, (int)d.y - 2, 4, 4, -8899313);
            }
            float cleanProgress = (25.0f - (float)this.getRustPatchCount()) / 25.0f;
            graphics.drawCenteredString(font, (int)(cleanProgress * 100.0f) + "% curat", this.x + 167, this.y + 68, -278748);
        } else if (!this.oldInsulatorRemoved) {
            graphics.drawCenteredString(font, "Trage izolatorul defect in cosul de gunoi:", this.x + 167, this.y + 30, -7629666);
            graphics.fill(plateX, plateY, plateX + 80, plateY + 90, -11840157);
            this.renderOutline(graphics, plateX, plateY, 80, 90, -13156015);
            if (this.isDraggingOldInsulator) {
                this.drawInsulatorBody(graphics, this.dragX - 30, this.dragY - 40, 60, 80, -8446691, -1096636);
            } else {
                this.drawInsulatorBody(graphics, plateX + 10, plateY + 5, 60, 80, -8446691, -1096636);
            }
            int binW = 55;
            int binH = 50;
            int binX = this.x + 360;
            int binY = this.y + 265;
            boolean closeToBin = this.isDraggingOldInsulator && this.checkHover(binX - 30, binY - 30, binW + 60, binH + 60, mouseX, mouseY);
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
        } else if (!this.newInsulatorPlaced) {
            graphics.drawCenteredString(font, "Trage noul izolator din dreapta pe suport:", this.x + 167, this.y + 30, -7629666);
            graphics.fill(plateX + 10 - 2, plateY + 5 - 2, plateX + 70 + 2, plateY + 85 + 2, 571521409);
            this.renderOutline(graphics, plateX + 10 - 2, plateY + 5 - 2, 64, 84, -15681151);
            graphics.fill(plateX, plateY, plateX + 80, plateY + 90, -11840157);
            this.renderOutline(graphics, plateX, plateY, 80, 90, -13156015);
            if (this.isDraggingNewInsulator) {
                this.drawInsulatorBody(graphics, this.dragX - 30, this.dragY - 40, 60, 80, -13156015, -9735552);
            }
        } else {
            graphics.drawCenteredString(font, "Trage mouse-ul peste puncte pentru bobinare:", this.x + 167, this.y + 26, -7629666);
            graphics.drawCenteredString(font, "Bobinare sarma: " + this.wireWinds + " / 6", this.x + 167, this.y + 38, -278748);
            graphics.fill(plateX, plateY, plateX + 80, plateY + 90, -11840157);
            this.renderOutline(graphics, plateX, plateY, 80, 90, -13156015);
            this.drawInsulatorBody(graphics, plateX + 10, plateY + 5, 60, 80, -13156015, -9735552);
            for (int i = 0; i < this.wireWinds; ++i) {
                graphics.fill(plateX + 5, plateY + 15 + i * 12, plateX + 75, plateY + 21 + i * 12, -278748);
                this.renderOutline(graphics, plateX + 5, plateY + 15 + i * 12, 70, 6, -2525434);
            }
            if (this.wireWinds < 6) {
                for (WindingDot dot : this.activeDots) {
                    if (!dot.active) continue;
                    graphics.fill((int)dot.x - 3, (int)dot.y - 3, (int)dot.x + 3, (int)dot.y + 3, -278748);
                    this.renderOutline(graphics, (int)dot.x - 3, (int)dot.y - 3, 6, 6, -2525434);
                }
            }
        }
        if (this.wrenchEquipped) {
            graphics.renderFakeItem(new ItemStack((ItemLike)ElectricityRegistry.POWER_WRENCH.get()), mouseX - 8, mouseY - 8);
        }
    }

    private void drawInsulatorBody(GuiGraphics graphics, int bx, int by, int bw, int bh, int primary, int secondary) {
        graphics.fill(bx + 15, by, bx + bw - 15, by + bh, primary);
        graphics.fill(bx, by + 15, bx + bw, by + 25, secondary);
        this.renderOutline(graphics, bx, by + 15, bw, 10, primary);
        graphics.fill(bx, by + 35, bx + bw, by + 45, secondary);
        this.renderOutline(graphics, bx, by + 35, bw, 10, primary);
        graphics.fill(bx, by + 55, bx + bw, by + 65, secondary);
        this.renderOutline(graphics, bx, by + 55, bw, 10, primary);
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
        int plateX = this.x + 127;
        int plateY = this.y + 90;
        for (int i = 0; i < 3; ++i) {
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
        }
        Iterator<RustDebris> it = this.debrisList.iterator();
        while (it.hasNext()) {
            RustDebris d = it.next();
            d.y += d.vy;
            --d.life;
            if (d.life > 0) continue;
            it.remove();
        }
        if (this.newInsulatorPlaced && this.wireWinds < 6) {
            Iterator<WindingDot> dotIt = this.activeDots.iterator();
            while (dotIt.hasNext()) {
                WindingDot dot = dotIt.next();
                dot.x -= dot.speed;
                if (!(dot.x < (float)(this.x + 65)) && dot.active) continue;
                dotIt.remove();
            }
            if (this.spawnCooldown > 0) {
                --this.spawnCooldown;
            } else {
                float spawnY = plateY + 20 + this.wireWinds * 12;
                this.activeDots.add(new WindingDot(this.x + 240, spawnY, 2.0f));
                this.spawnCooldown = 25;
            }
        }
    }

    @Override
    protected boolean gameMouseClicked(int mouseX, int mouseY, int button) {
        if (this.checkElectrocution()) {
            return true;
        }
        int plateX = this.x + 127;
        int plateY = this.y + 90;
        if (this.unboltedCount < 3) {
            boolean anyActive;
            anyActive = this.unscrewTimers[0] > 0 || this.unscrewTimers[1] > 0 || this.unscrewTimers[2] > 0;
            if (!anyActive) {
                if (this.checkHover(plateX + 15 - 6, plateY + 20 - 6, 12, 12, mouseX, mouseY) && !this.bolts[0] && this.unscrewTimers[0] == 0) {
                    this.unscrewTimers[0] = 40;
                    this.playSound(SoundEvents.SPYGLASS_USE, 1.4f);
                    return true;
                }
                if (this.checkHover(plateX + 65 - 6, plateY + 20 - 6, 12, 12, mouseX, mouseY) && !this.bolts[1] && this.unscrewTimers[1] == 0) {
                    this.unscrewTimers[1] = 40;
                    this.playSound(SoundEvents.SPYGLASS_USE, 1.4f);
                    return true;
                }
                if (this.checkHover(plateX + 40 - 6, plateY + 70 - 6, 12, 12, mouseX, mouseY) && !this.bolts[2] && this.unscrewTimers[2] == 0) {
                    this.unscrewTimers[2] = 40;
                    this.playSound(SoundEvents.SPYGLASS_USE, 1.4f);
                    return true;
                }
            }
        } else if (!this.brushedClean) {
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
            if (this.wrenchEquipped && this.checkHover(plateX, plateY, 80, 90, mouseX, mouseY)) {
                int col = (mouseX - plateX) / 16;
                int row = (mouseY - plateY) / 18;
                if (col >= 0 && col < 5 && row >= 0 && row < 5 && this.rustPatches[row][col]) {
                    this.rustPatches[row][col] = false;
                    this.playSound(SoundEvents.GRINDSTONE_USE, 0.7f);
                    int px = plateX + col * 16 + 8;
                    int py = plateY + row * 18 + 9;
                    for (int k = 0; k < 4; ++k) {
                        this.debrisList.add(new RustDebris(px, py));
                    }
                    if (this.getRustPatchCount() == 0) {
                        this.brushedClean = true;
                        this.wrenchEquipped = false;
                        if (this.sidebarItems.size() > 0) {
                            this.sidebarItems.set(0, new ItemStack((ItemLike)ElectricityRegistry.POWER_WRENCH.get()));
                        }
                        this.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.0f);
                    }
                }
                return true;
            }
        } else if (!this.oldInsulatorRemoved) {
            if (this.checkHover(plateX + 10, plateY + 5, 60, 80, mouseX, mouseY)) {
                this.isDraggingOldInsulator = true;
                this.dragX = mouseX;
                this.dragY = mouseY;
                this.playSound(SoundEvents.ITEM_PICKUP, 1.0f);
                return true;
            }
        } else if (!this.newInsulatorPlaced && this.checkHover(this.x + 373, this.y + 92, 24, 24, mouseX, mouseY)) {
            this.isDraggingNewInsulator = true;
            this.dragX = mouseX;
            this.dragY = mouseY;
            this.playSound(SoundEvents.ITEM_PICKUP, 1.0f);
            if (this.sidebarItems.size() > 1) {
                this.sidebarItems.set(1, ItemStack.EMPTY);
            }
            return true;
        }
        return false;
    }

    @Override
    protected boolean gameMouseReleased(int mouseX, int mouseY, int button) {
        int plateX = this.x + 127;
        int plateY = this.y + 90;
        if (this.isDraggingOldInsulator) {
            this.isDraggingOldInsulator = false;
            int binX = this.x + 360;
            int binY = this.y + 265;
            if (this.checkHover(binX - 10, binY - 10, 75, 70, mouseX, mouseY)) {
                this.playSound(SoundEvents.ARMOR_EQUIP_IRON, 1.2f);
                this.oldInsulatorRemoved = true;
            } else {
                this.playSound((Holder<SoundEvent>)SoundEvents.NOTE_BLOCK_BASS, 0.6f);
                this.triggerErrorShake();
            }
            return true;
        }
        if (this.isDraggingNewInsulator) {
            this.isDraggingNewInsulator = false;
            if (this.checkHover(plateX + 10, plateY + 5, 60, 80, mouseX, mouseY)) {
                this.playSound(SoundEvents.STONE_PLACE, 1.1f);
                this.newInsulatorPlaced = true;
            } else {
                this.playSound((Holder<SoundEvent>)SoundEvents.NOTE_BLOCK_BASS, 0.6f);
                this.triggerErrorShake();
                if (this.sidebarItems.size() > 1) {
                    this.sidebarItems.set(1, new ItemStack((ItemLike)ElectricityRegistry.INSULATOR.get()));
                }
            }
            return true;
        }
        return false;
    }

    @Override
    protected boolean gameMouseDragged(int mouseX, int mouseY, int button, double dragX, double dragY) {
        int plateX = this.x + 127;
        int plateY = this.y + 90;
        if (this.isDraggingOldInsulator || this.isDraggingNewInsulator) {
            this.dragX = mouseX;
            this.dragY = mouseY;
            return true;
        }
        if (this.unboltedCount == 3 && !this.brushedClean && this.wrenchEquipped && this.checkHover(plateX, plateY, 80, 90, mouseX, mouseY)) {
            int col = (mouseX - plateX) / 16;
            int row = (mouseY - plateY) / 18;
            if (col >= 0 && col < 5 && row >= 0 && row < 5 && this.rustPatches[row][col]) {
                this.rustPatches[row][col] = false;
                this.playSound(SoundEvents.GRINDSTONE_USE, 0.7f);
                int px = plateX + col * 16 + 8;
                int py = plateY + row * 18 + 9;
                for (int k = 0; k < 4; ++k) {
                    this.debrisList.add(new RustDebris(px, py));
                }
                if (this.getRustPatchCount() == 0) {
                    this.brushedClean = true;
                    this.wrenchEquipped = false;
                    if (this.sidebarItems.size() > 0) {
                        this.sidebarItems.set(0, new ItemStack((ItemLike)ElectricityRegistry.POWER_WRENCH.get()));
                    }
                    this.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.0f);
                }
            }
            return true;
        }
        if (this.newInsulatorPlaced && this.wireWinds < 6) {
            for (WindingDot dot : this.activeDots) {
                double dy;
                double dx;
                double distSq;
                if (!dot.active || !((distSq = (dx = (double)((float)mouseX - dot.x)) * dx + (dy = (double)((float)mouseY - dot.y)) * dy) < 144.0)) continue;
                dot.active = false;
                ++this.wireWinds;
                float pitch = 0.8f + (float)this.wireWinds / 6.0f * 0.8f;
                this.playSound((Holder<SoundEvent>)SoundEvents.NOTE_BLOCK_CHIME, pitch);
                if (this.wireWinds >= 6) {
                    this.playSound(SoundEvents.PLAYER_LEVELUP, 1.0f);
                    this.completeMinigame();
                }
                return true;
            }
        }
        return false;
    }

    @Override
    protected double getMeasurement(int mouseX, int mouseY, String mode) {
        int plateX = this.x + 127;
        int plateY = this.y + 90;
        if (this.checkHover(plateX + 10, plateY + 5, 60, 80, mouseX, mouseY) && mode.equals("R")) {
            if (this.oldInsulatorRemoved) {
                return 999.9;
            }
            return 120.0;
        }
        return -1.0;
    }

    @Override
    protected String getMinigameTitle() {
        return "Izolatori Utilitati Stalp";
    }

    private static class RustDebris {
        float x;
        float y;
        float vy;
        int life;

        RustDebris(float x, float y) {
            this.x = x;
            this.y = y;
            this.vy = 1.0f + new Random().nextFloat() * 1.5f;
            this.life = 20 + new Random().nextInt(15);
        }
    }

    private static class WindingDot {
        float x;
        float y;
        float speed;
        boolean active = true;

        WindingDot(float x, float y, float speed) {
            this.x = x;
            this.y = y;
            this.speed = speed;
        }
    }
}
