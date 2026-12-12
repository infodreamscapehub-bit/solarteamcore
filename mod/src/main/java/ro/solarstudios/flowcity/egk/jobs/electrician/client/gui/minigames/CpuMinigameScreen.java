package ro.solarstudios.flowcity.egk.jobs.electrician.client.gui.minigames;

import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import ro.solarstudios.flowcity.egk.jobs.core.registries.ElectricityRegistry;
import ro.solarstudios.flowcity.egk.jobs.electrician.client.gui.minigames.BaseElectricianMinigameScreen;

public class CpuMinigameScreen
extends BaseElectricianMinigameScreen {
    private int unscrewedCount = 0;
    private final boolean[] screws = new boolean[4];
    private final float[] screwRotations = new float[4];
    private boolean socketOpen = false;
    private boolean cpuRemoved = false;
    private boolean newCpuPlaced = false;
    private float thermalPasteProgress = 0.0f;
    private boolean thermalPasteApplied = false;
    private boolean cpuLocked = false;
    private final boolean[] tightenedScrews = new boolean[4];
    private final float[] tightenScrewRotations = new float[4];
    private final int[] unscrewTimers = new int[4];
    private boolean isDraggingCpuOut = false;
    private boolean isDraggingCpuIn = false;
    private int dragCpuX = 0;
    private int dragCpuY = 0;
    private boolean isDraggingSyringe = false;
    private final boolean[] screwsPlaced = new boolean[4];
    private final int[] tightenTimers = new int[4];
    private boolean isDraggingScrew = false;
    private float binOpenProgress = 0.0f;
    private final List<GuiParticle> particles = new ArrayList<GuiParticle>();

    public CpuMinigameScreen() {
        super("cpu");
    }

    @Override
    protected void initGame() {
        this.unscrewedCount = 0;
        this.socketOpen = false;
        this.cpuRemoved = false;
        this.newCpuPlaced = false;
        this.thermalPasteProgress = 0.0f;
        this.thermalPasteApplied = false;
        this.cpuLocked = false;
        this.isDraggingCpuOut = false;
        this.isDraggingCpuIn = false;
        this.isDraggingSyringe = false;
        this.isDraggingScrew = false;
        this.binOpenProgress = 0.0f;
        this.particles.clear();
        for (int i = 0; i < 4; ++i) {
            this.screws[i] = false;
            this.screwRotations[i] = 0.0f;
            this.tightenedScrews[i] = false;
            this.tightenScrewRotations[i] = 0.0f;
            this.screwsPlaced[i] = false;
            this.unscrewTimers[i] = 0;
            this.tightenTimers[i] = 0;
        }
    }

    @Override
    protected void renderGame(GuiGraphics graphics, int mouseX, int mouseY) {
        int px = 0;
        int py = 0;
        int pasteColor = 0;
        Font font = this.font;
        int baseX = this.x + 87;
        int baseY = this.y + 75;
        int socketBaseX = this.x + 107;
        int socketBaseY = this.y + 85;
        if (this.unscrewedCount < 4) {
            graphics.drawCenteredString(font, "Desurubeaza capacul metalic (tine click):", this.x + 167, this.y + 30, -7629666);
            graphics.fill(baseX, baseY, baseX + 160, baseY + 120, -11840157);
            this.renderOutline(graphics, baseX, baseY, 160, 120, -6511697);
            for (int offset = 0; offset < 160; offset += 30) {
                graphics.fill(baseX + offset, baseY, baseX + offset + 5, baseY + 5, 0x30000000);
            }
            for (int i = 0; i < 4; ++i) {
                int sx = i % 2 == 0 ? baseX + 10 : baseX + 150;
                int sy = i < 2 ? baseY + 10 : baseY + 110;
                this.drawScrew(graphics, sx, sy, this.screws[i], false, this.screwRotations[i]);
                if (this.unscrewTimers[i] <= 0) continue;
                graphics.fill(sx - 8, sy + 7, sx + 8, sy + 9, -15656921);
                int progressW = (int)(16.0f * (1.0f - (float)this.unscrewTimers[i] / 60.0f));
                graphics.fill(sx - 8, sy + 7, sx - 8 + progressW, sy + 9, -16723201);
            }
        } else if (!this.socketOpen) {
            graphics.drawCenteredString(font, "Deschide soclul CPU (click pe clapeta rosie):", this.x + 167, this.y + 30, -7629666);
            graphics.fill(socketBaseX, socketBaseY, socketBaseX + 120, socketBaseY + 100, -14735049);
            this.renderOutline(graphics, socketBaseX, socketBaseY, 120, 100, -13156015);
            graphics.fill(socketBaseX + 35, socketBaseY + 20, socketBaseX + 85, socketBaseY + 70, -11840157);
            this.renderOutline(graphics, socketBaseX + 35, socketBaseY + 20, 50, 50, -9735552);
            graphics.fill(socketBaseX + 42, socketBaseY + 27, socketBaseX + 78, socketBaseY + 63, -15656921);
            graphics.drawCenteredString(font, "ARS", socketBaseX + 60, socketBaseY + 41, -1096636);
            graphics.fill(socketBaseX + 97, socketBaseY + 15, socketBaseX + 100, socketBaseY + 60, -4934216);
            graphics.fill(socketBaseX + 98, socketBaseY + 15, socketBaseX + 99, socketBaseY + 60, -1906448);
            graphics.fill(socketBaseX + 95, socketBaseY + 60, socketBaseX + 103, socketBaseY + 68, -1096636);
            this.renderOutline(graphics, socketBaseX + 95, socketBaseY + 60, 8, 8, -4645860);
            graphics.fill(socketBaseX + 93, socketBaseY + 63, socketBaseX + 105, socketBaseY + 65, -11840157);
        } else if (!this.cpuRemoved) {
            graphics.drawCenteredString(font, "Arunca CPU-ul defect in cosul de gunoi:", this.x + 167, this.y + 30, -7629666);
            graphics.fill(socketBaseX, socketBaseY, socketBaseX + 120, socketBaseY + 100, -14735049);
            this.renderOutline(graphics, socketBaseX, socketBaseY, 120, 100, -13156015);
            graphics.fill(socketBaseX + 5, socketBaseY + 20, socketBaseX + 35, socketBaseY + 70, -11840157);
            this.renderOutline(graphics, socketBaseX + 5, socketBaseY + 20, 30, 50, -9735552);
            graphics.fill(socketBaseX + 97, socketBaseY - 10, socketBaseX + 100, socketBaseY + 45, -4934216);
            graphics.fill(socketBaseX + 98, socketBaseY - 10, socketBaseX + 99, socketBaseY + 45, -1906448);
            graphics.fill(socketBaseX + 95, socketBaseY - 18, socketBaseX + 103, socketBaseY - 10, -1096636);
            this.renderOutline(graphics, socketBaseX + 95, socketBaseY - 18, 8, 8, -4645860);
            if (this.isDraggingCpuOut) {
                graphics.fill(socketBaseX + 40, socketBaseY + 25, socketBaseX + 80, socketBaseY + 65, -15656921);
                this.renderOutline(graphics, socketBaseX + 40, socketBaseY + 25, 40, 40, -13156015);
                for (py = socketBaseY + 29; py < socketBaseY + 65; py += 6) {
                    graphics.fill(socketBaseX + 42, py, socketBaseX + 78, py + 1, 0x44FFFFFF);
                }
                this.drawCpuItem(graphics, this.dragCpuX - 20, this.dragCpuY - 20, "DEFECT", -8446691, -1096636);
            } else {
                this.drawCpuItem(graphics, socketBaseX + 40, socketBaseY + 25, "DEFECT", -8446691, -1096636);
            }
            int binW = 55;
            int binH = 50;
            int binX = this.x + 360;
            int binY = this.y + 265;
            boolean closeToBin = this.isDraggingCpuOut && this.checkHover(binX - 30, binY - 30, binW + 60, binH + 60, mouseX, mouseY);
            this.binOpenProgress = closeToBin ? Math.min(1.0f, this.binOpenProgress + 0.12f) : Math.max(0.0f, this.binOpenProgress - 0.12f);
            this.drawRoundedPanel(graphics, binX, binY, binW, binH, -14800581, closeToBin ? -1096636 : -10193781);
            for (int sy = binY + 12; sy < binY + binH - 8; sy += 10) {
                graphics.fill(binX + 8, sy, binX + binW - 8, sy + 2, -15788246);
            }
            graphics.drawCenteredString(font, "GUNOI", binX + binW / 2, binY + binH / 2 - 4, closeToBin ? -1096636 : -7035976);
            graphics.pose().pushPose();
            graphics.pose().translate((float)(binX + binW / 2), (float)binY, 0.0f);
            graphics.pose().translate(0.0f, -2.0f - 10.0f * this.binOpenProgress, 0.0f);
            graphics.pose().mulPose(Axis.ZP.rotationDegrees(-25.0f * this.binOpenProgress));
            graphics.fill(-binW / 2 - 4, -4, binW / 2 + 4, 0, -13418155);
            this.renderOutline(graphics, -binW / 2 - 4, -4, binW + 8, 4, -10193781);
            graphics.fill(-4, -7, 4, -4, -12102295);
            graphics.pose().popPose();
        } else if (!this.newCpuPlaced) {
            graphics.drawCenteredString(font, "Trage noul CPU in soclul gol:", this.x + 167, this.y + 30, -7629666);
            graphics.fill(socketBaseX + 40 - 2, socketBaseY + 25 - 2, socketBaseX + 80 + 2, socketBaseY + 65 + 2, 571521409);
            this.renderOutline(graphics, socketBaseX + 40 - 2, socketBaseY + 25 - 2, 44, 44, -15681151);
            graphics.fill(socketBaseX, socketBaseY, socketBaseX + 120, socketBaseY + 100, -15656921);
            this.renderOutline(graphics, socketBaseX, socketBaseY, 120, 100, -13156015);
            graphics.fill(socketBaseX + 5, socketBaseY + 20, socketBaseX + 35, socketBaseY + 70, -11840157);
            this.renderOutline(graphics, socketBaseX + 5, socketBaseY + 20, 30, 50, -9735552);
            graphics.fill(socketBaseX + 40, socketBaseY + 25, socketBaseX + 80, socketBaseY + 65, -16578798);
            this.renderOutline(graphics, socketBaseX + 40, socketBaseY + 25, 40, 40, 1073795839);
            for (py = socketBaseY + 29; py < socketBaseY + 65; py += 6) {
                graphics.fill(socketBaseX + 42, py, socketBaseX + 78, py + 1, 0x22FFFFFF);
            }
            graphics.fill(socketBaseX + 97, socketBaseY - 10, socketBaseX + 100, socketBaseY + 45, -4934216);
            graphics.fill(socketBaseX + 98, socketBaseY - 10, socketBaseX + 99, socketBaseY + 45, -1906448);
            graphics.fill(socketBaseX + 95, socketBaseY - 18, socketBaseX + 103, socketBaseY - 10, -1096636);
            this.renderOutline(graphics, socketBaseX + 95, socketBaseY - 18, 8, 8, -4645860);
            if (this.isDraggingCpuIn) {
                this.drawCpuItem(graphics, this.dragCpuX - 20, this.dragCpuY - 20, "", -1, -1);
            }
        } else if (!this.thermalPasteApplied) {
            graphics.drawCenteredString(font, "Trage pasta din tava de jos si intinde pe CPU:", this.x + 167, this.y + 30, -7629666);
            graphics.fill(socketBaseX, socketBaseY, socketBaseX + 120, socketBaseY + 100, -14735049);
            this.renderOutline(graphics, socketBaseX, socketBaseY, 120, 100, -13156015);
            graphics.fill(socketBaseX + 5, socketBaseY + 20, socketBaseX + 35, socketBaseY + 70, -11840157);
            this.renderOutline(graphics, socketBaseX + 5, socketBaseY + 20, 30, 50, -9735552);
            this.drawCpuItem(graphics, socketBaseX + 40, socketBaseY + 25, "", -1, -1);
            if (this.thermalPasteProgress > 0.0f) {
                graphics.pose().pushPose();
                graphics.pose().translate(0.0f, 0.0f, 300.0f);
                px = socketBaseX + 60;
                py = socketBaseY + 45;
                pasteColor = -421535002;
                int centerSize = (int)(14.0f * this.thermalPasteProgress);
                int cornerSize = (int)(8.0f * this.thermalPasteProgress);
                int offset = (int)(12.0f * this.thermalPasteProgress);
                if (centerSize > 0) {
                    graphics.fill(px - centerSize, py - centerSize, px + centerSize, py + centerSize, pasteColor);
                }
                if (cornerSize > 0) {
                    graphics.fill(px - offset - cornerSize, py - offset - cornerSize, px - offset + cornerSize, py - offset + cornerSize, pasteColor);
                    graphics.fill(px + offset - cornerSize, py - offset - cornerSize, px + offset + cornerSize, py - offset + cornerSize, pasteColor);
                    graphics.fill(px - offset - cornerSize, py + offset - cornerSize, px - offset + cornerSize, py + offset + cornerSize, pasteColor);
                    graphics.fill(px + offset - cornerSize, py + offset - cornerSize, px + offset + cornerSize, py + offset + cornerSize, pasteColor);
                }
                graphics.pose().popPose();
            }
            graphics.fill(socketBaseX + 97, socketBaseY - 10, socketBaseX + 100, socketBaseY + 45, -4934216);
            graphics.fill(socketBaseX + 98, socketBaseY - 10, socketBaseX + 99, socketBaseY + 45, -1906448);
            graphics.fill(socketBaseX + 95, socketBaseY - 18, socketBaseX + 103, socketBaseY - 10, -1096636);
            this.renderOutline(graphics, socketBaseX + 95, socketBaseY - 18, 8, 8, -4645860);
            int trayX = this.x + 15;
            int trayY = this.y + 215;
            graphics.fill(trayX, trayY, trayX + 50, trayY + 24, -13156015);
            this.renderOutline(graphics, trayX, trayY, 50, 24, -14735049);
            graphics.drawString(font, "Pasta", trayX + 12, trayY - 10, -6511697, false);
            if (!this.isDraggingSyringe) {
                this.drawSyringeItem(graphics, trayX + 13, trayY + 1);
            } else {
                this.drawSyringeItem(graphics, this.dragCpuX - 12, this.dragCpuY - 12);
            }
        } else if (!this.cpuLocked) {
            graphics.drawCenteredString(font, "Inchide clapeta soclului (click pe clapeta):", this.x + 167, this.y + 30, -7629666);
            graphics.fill(socketBaseX, socketBaseY, socketBaseX + 120, socketBaseY + 100, -14735049);
            this.renderOutline(graphics, socketBaseX, socketBaseY, 120, 100, -13156015);
            graphics.fill(socketBaseX + 5, socketBaseY + 20, socketBaseX + 35, socketBaseY + 70, -11840157);
            this.renderOutline(graphics, socketBaseX + 5, socketBaseY + 20, 30, 50, -9735552);
            this.drawCpuItem(graphics, socketBaseX + 40, socketBaseY + 25, "", -1, -1);
            graphics.pose().pushPose();
            graphics.pose().translate(0.0f, 0.0f, 300.0f);
            px = socketBaseX + 60;
            py = socketBaseY + 45;
            pasteColor = -421535002;
            graphics.fill(px - 14, py - 14, px + 14, py + 14, pasteColor);
            graphics.fill(px - 12 - 8, py - 12 - 8, px - 12 + 8, py - 12 + 8, pasteColor);
            graphics.fill(px + 12 - 8, py - 12 - 8, px + 12 + 8, py - 12 + 8, pasteColor);
            graphics.fill(px - 12 - 8, py + 12 - 8, px - 12 + 8, py + 12 + 8, pasteColor);
            graphics.fill(px + 12 - 8, py + 12 - 8, px + 12 + 8, py + 12 + 8, pasteColor);
            graphics.pose().popPose();
            graphics.fill(socketBaseX + 97, socketBaseY - 10, socketBaseX + 100, socketBaseY + 45, -4934216);
            graphics.fill(socketBaseX + 98, socketBaseY - 10, socketBaseX + 99, socketBaseY + 45, -1906448);
            graphics.fill(socketBaseX + 95, socketBaseY - 18, socketBaseX + 103, socketBaseY - 10, -1096636);
            this.renderOutline(graphics, socketBaseX + 95, socketBaseY - 18, 8, 8, -4645860);
        } else {
            int placedCount = this.getScrewsPlacedCount();
            if (placedCount < 4) {
                graphics.drawCenteredString(font, "Trage suruburile din tava pe colturi:", this.x + 167, this.y + 30, -7629666);
            } else {
                graphics.drawCenteredString(font, "Strange suruburile (tine click):", this.x + 167, this.y + 30, -7629666);
            }
            graphics.fill(baseX, baseY, baseX + 160, baseY + 120, -11840157);
            this.renderOutline(graphics, baseX, baseY, 160, 120, -6511697);
            for (int i = 0; i < 4; ++i) {
                int sy;
                int sx = i % 2 == 0 ? baseX + 10 : baseX + 150;
                sy = i < 2 ? baseY + 10 : baseY + 110;
                if (this.screwsPlaced[i]) {
                    this.drawScrew(graphics, sx, sy, false, this.tightenedScrews[i], this.tightenScrewRotations[i]);
                    if (this.tightenTimers[i] <= 0) continue;
                    graphics.fill(sx - 8, sy + 7, sx + 8, sy + 9, -15656921);
                    int progressW = (int)(16.0f * (1.0f - (float)this.tightenTimers[i] / 60.0f));
                    graphics.fill(sx - 8, sy + 7, sx - 8 + progressW, sy + 9, -15681151);
                    continue;
                }
                graphics.fill(sx - 3, sy - 3, sx + 3, sy + 3, -15656921);
                this.renderOutline(graphics, sx - 3, sy - 3, 6, 6, -13156015);
            }
            int trayX = this.x + 15;
            int trayY = this.y + 215;
            graphics.fill(trayX, trayY, trayX + 50, trayY + 24, -13156015);
            this.renderOutline(graphics, trayX, trayY, 50, 24, -14735049);
            graphics.drawString(font, "Suruburi", trayX + 4, trayY - 10, -6511697, false);
            int remaining = 4 - placedCount;
            for (int i = 0; i < remaining; ++i) {
                int rx = trayX + 8 + i * 11;
                int ry = trayY + 12;
                this.drawScrewHead(graphics, rx, ry);
            }
            if (this.isDraggingScrew) {
                this.drawScrewHead(graphics, this.dragCpuX, this.dragCpuY);
            }
        }
        if (this.socketOpen && !this.cpuRemoved) {
            double dpy;
            double dpx;
            if (this.isDraggingCpuOut) {
                dpx = this.dragCpuX;
                dpy = this.dragCpuY;
            } else {
                dpx = socketBaseX + 60;
                dpy = socketBaseY + 45;
            }
            if (Math.random() < 0.35) {
                double vx = (Math.random() - 0.5) * 0.7;
                double vy = -Math.random() * 0.5 - 0.2;
                int maxAge = 15 + (int)(Math.random() * 15.0);
                float pSize = 2.0f + (float)Math.random() * 2.5f;
                this.particles.add(new GuiParticle(dpx, dpy, vx, vy, maxAge, -2003000401, pSize));
            }
        }
        ArrayList<GuiParticle> toRemove = new ArrayList<GuiParticle>();
        for (GuiParticle p : this.particles) {
            p.tick();
            if (p.isDead()) {
                toRemove.add(p);
                continue;
            }
            float lifePercent = 1.0f - (float)p.age / (float)p.maxAge;
            int alpha = (int)(lifePercent * 200.0f);
            int pColor = alpha << 24 | p.color & 0xFFFFFF;
            int px1 = (int)(p.x - (double)(p.size / 2.0f));
            int py1 = (int)(p.y - (double)(p.size / 2.0f));
            int px2 = (int)(p.x + (double)(p.size / 2.0f));
            int py2 = (int)(p.y + (double)(p.size / 2.0f));
            graphics.fill(px1, py1, px2, py2, pColor);
        }
        this.particles.removeAll(toRemove);
    }

    private void drawCpuItem(GuiGraphics graphics, int bx, int by, String label, int borderCol, int fontCol) {
        Font font = this.font;
        this.drawRoundedPanel(graphics, bx, by, 40, 40, -14735049, borderCol);
        graphics.pose().pushPose();
        graphics.pose().translate((float)(bx + 20), (float)(by + 20), 0.0f);
        graphics.pose().scale(2.2f, 2.2f, 1.0f);
        graphics.pose().translate(-8.0f, -8.0f, 0.0f);
        graphics.renderFakeItem(new ItemStack((ItemLike)ElectricityRegistry.CPU.get()), 0, 0);
        graphics.pose().popPose();
        if (!label.isEmpty()) {
            graphics.pose().pushPose();
            graphics.pose().translate(0.0f, 0.0f, 300.0f);
            graphics.drawCenteredString(font, label, bx + 20, by + 27, fontCol);
            graphics.pose().popPose();
        }
    }

    private void drawSyringeItem(GuiGraphics graphics, int sx, int sy) {
        graphics.fill(sx + 4, sy + 16, sx + 8, sy + 22, -3025445);
        graphics.fill(sx + 8, sy + 6, sx + 16, sy + 18, -1710101);
        this.renderOutline(graphics, sx + 8, sy + 6, 8, 12, -6511697);
        graphics.fill(sx + 10, sy + 8, sx + 14, sy + 14, -6511697);
        graphics.fill(sx + 6, sy + 2, sx + 18, sy + 6, -11840157);
    }

    private void drawScrewHead(GuiGraphics graphics, int sx, int sy) {
        graphics.fill(sx - 4, sy - 4, sx + 4, sy + 4, -6511697);
        graphics.fill(sx - 3, sy - 3, sx + 3, sy + 3, -3025445);
        graphics.fill(sx - 2, sy - 1, sx + 2, sy + 1, -13156015);
    }

    private int getScrewsPlacedCount() {
        int count = 0;
        for (boolean b : this.screwsPlaced) {
            if (!b) continue;
            ++count;
        }
        return count;
    }

    private void drawScrew(GuiGraphics graphics, int sx, int sy, boolean removed, boolean tightened, float rotation) {
        if (removed) {
            graphics.fill(sx - 3, sy - 3, sx + 3, sy + 3, -15656921);
            this.renderOutline(graphics, sx - 3, sy - 3, 6, 6, -13156015);
        } else {
            int radius = tightened ? 4 : 5;
            int innerRadius = tightened ? 3 : 4;
            graphics.fill(sx - radius, sy - radius, sx + radius, sy + radius, -6511697);
            graphics.fill(sx - innerRadius, sy - innerRadius, sx + innerRadius, sy + innerRadius, -3025445);
            double rad = Math.toRadians(rotation);
            int cosOffset = (int)(Math.cos(rad) * (double)innerRadius);
            int sinOffset = (int)(Math.sin(rad) * (double)innerRadius);
            graphics.fill(sx - cosOffset, sy - sinOffset, sx + cosOffset, sy + sinOffset, -13156015);
            graphics.fill(sx + sinOffset, sy - cosOffset, sx - sinOffset, sy + cosOffset, -13156015);
            if (tightened) {
                this.renderOutline(graphics, sx - radius - 1, sy - radius - 1, (radius + 1) * 2, (radius + 1) * 2, -871319167);
            }
        }
    }

    @Override
    protected void tickGame() {
        int i;
        for (i = 0; i < 4; ++i) {
            if (this.unscrewTimers[i] <= 0) continue;
            int n = i;
            this.unscrewTimers[n] = this.unscrewTimers[n] - 1;
            int n2 = i;
            this.screwRotations[n2] = this.screwRotations[n2] + 12.0f;
            if (this.unscrewTimers[i] % 10 == 0 && this.unscrewTimers[i] > 0) {
                this.playSound(SoundEvents.SPYGLASS_USE, 1.4f);
            }
            if (this.unscrewTimers[i] != 0) continue;
            this.screws[i] = true;
            ++this.unscrewedCount;
            this.playSound(SoundEvents.ITEM_FRAME_REMOVE_ITEM, 1.2f);
        }
        for (i = 0; i < 4; ++i) {
            if (this.tightenTimers[i] <= 0) continue;
            int n = i;
            this.tightenTimers[n] = this.tightenTimers[n] - 1;
            int n3 = i;
            this.tightenScrewRotations[n3] = this.tightenScrewRotations[n3] - 12.0f;
            if (this.tightenTimers[i] % 10 == 0 && this.tightenTimers[i] > 0) {
                this.playSound(SoundEvents.SPYGLASS_STOP_USING, 1.4f);
            }
            if (this.tightenTimers[i] != 0) continue;
            this.tightenedScrews[i] = true;
            this.playSound(SoundEvents.ITEM_FRAME_ADD_ITEM, 1.2f);
            this.checkCpuCompletion();
        }
    }

    @Override
    protected boolean gameMouseClicked(int mouseX, int mouseY, int button) {
        block26: {
            int socketBaseY;
            int socketBaseX;
            int baseY;
            int baseX;
            block25: {
                if (this.checkElectrocution()) {
                    return true;
                }
                baseX = this.x + 87;
                baseY = this.y + 75;
                socketBaseX = this.x + 107;
                socketBaseY = this.y + 85;
                if (this.unscrewedCount >= 4) break block25;
                boolean anyActive = false;
                for (int t : this.unscrewTimers) {
                    if (t <= 0) continue;
                    anyActive = true;
                }
                if (anyActive) break block26;
                for (int i = 0; i < 4; ++i) {
                    int sy;
                    int sx = i % 2 == 0 ? baseX + 10 : baseX + 150;
                    sy = i < 2 ? baseY + 10 : baseY + 110;
                    if (this.screws[i] || this.unscrewTimers[i] != 0 || !this.checkHover(sx - 6, sy - 6, 12, 12, mouseX, mouseY)) continue;
                    this.unscrewTimers[i] = 60;
                    this.playSound(SoundEvents.SPYGLASS_USE, 1.4f);
                    return true;
                }
                break block26;
            }
            if (!this.socketOpen) {
                if (this.checkHover(socketBaseX + 95, socketBaseY + 10, 10, 60, mouseX, mouseY)) {
                    this.playSound(SoundEvents.IRON_TRAPDOOR_OPEN, 1.6f);
                    this.socketOpen = true;
                    return true;
                }
            } else if (!this.cpuRemoved) {
                if (this.checkHover(socketBaseX + 40, socketBaseY + 25, 40, 40, mouseX, mouseY)) {
                    this.isDraggingCpuOut = true;
                    this.dragCpuX = mouseX;
                    this.dragCpuY = mouseY;
                    this.playSound(SoundEvents.ITEM_PICKUP, 1.0f);
                    return true;
                }
            } else if (!this.newCpuPlaced) {
                if (this.checkHover(this.x + 373, this.y + 92, 24, 24, mouseX, mouseY)) {
                    this.isDraggingCpuIn = true;
                    this.dragCpuX = mouseX;
                    this.dragCpuY = mouseY;
                    this.playSound(SoundEvents.ITEM_PICKUP, 1.0f);
                    if (this.sidebarItems.size() > 1) {
                        this.sidebarItems.set(1, ItemStack.EMPTY);
                    }
                    return true;
                }
            } else if (!this.thermalPasteApplied) {
                if (this.checkHover(this.x + 15, this.y + 215, 50, 24, mouseX, mouseY)) {
                    this.isDraggingSyringe = true;
                    this.dragCpuX = mouseX;
                    this.dragCpuY = mouseY;
                    this.playSound(SoundEvents.ITEM_PICKUP, 1.0f);
                    return true;
                }
            } else if (!this.cpuLocked) {
                if (this.checkHover(socketBaseX + 95, socketBaseY - 18, 10, 65, mouseX, mouseY)) {
                    this.playSound(SoundEvents.IRON_TRAPDOOR_CLOSE, 1.6f);
                    this.cpuLocked = true;
                    return true;
                }
            } else {
                int placedCount = this.getScrewsPlacedCount();
                if (placedCount < 4) {
                    if (this.checkHover(this.x + 15, this.y + 215, 50, 24, mouseX, mouseY)) {
                        this.isDraggingScrew = true;
                        this.dragCpuX = mouseX;
                        this.dragCpuY = mouseY;
                        this.playSound(SoundEvents.ITEM_PICKUP, 1.1f);
                        return true;
                    }
                } else {
                    boolean anyActive = false;
                    for (int t : this.tightenTimers) {
                        if (t <= 0) continue;
                        anyActive = true;
                    }
                    if (!anyActive) {
                        for (int i = 0; i < 4; ++i) {
                            int sy;
                            int sx = i % 2 == 0 ? baseX + 10 : baseX + 150;
                            sy = i < 2 ? baseY + 10 : baseY + 110;
                            if (!this.screwsPlaced[i] || this.tightenedScrews[i] || this.tightenTimers[i] != 0 || !this.checkHover(sx - 6, sy - 6, 12, 12, mouseX, mouseY)) continue;
                            this.startTightening(i);
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    @Override
    protected boolean gameMouseReleased(int mouseX, int mouseY, int button) {
        int baseX = this.x + 87;
        int baseY = this.y + 75;
        int socketBaseX = this.x + 107;
        int socketBaseY = this.y + 85;
        if (this.isDraggingCpuOut) {
            this.isDraggingCpuOut = false;
            int binX = this.x + 360;
            int binY = this.y + 265;
            int binW = 55;
            int binH = 50;
            if (this.checkHover(binX, binY, binW, binH, mouseX, mouseY)) {
                this.playSound(SoundEvents.ARMOR_EQUIP_IRON, 1.2f);
                this.playSound(SoundEvents.ITEM_PICKUP, 0.5f);
                this.cpuRemoved = true;
            } else {
                this.playSound((Holder<SoundEvent>)SoundEvents.NOTE_BLOCK_BASS, 0.6f);
                this.triggerErrorShake();
            }
            return true;
        }
        if (this.isDraggingCpuIn) {
            this.isDraggingCpuIn = false;
            if (this.checkHover(socketBaseX + 40, socketBaseY + 25, 40, 40, mouseX, mouseY)) {
                this.playSound(SoundEvents.ARMOR_EQUIP_IRON, 1.4f);
                this.newCpuPlaced = true;
            } else {
                this.playSound((Holder<SoundEvent>)SoundEvents.NOTE_BLOCK_BASS, 0.6f);
                this.triggerErrorShake();
                if (this.sidebarItems.size() > 1) {
                    this.sidebarItems.set(1, new ItemStack((ItemLike)ElectricityRegistry.CPU.get()));
                }
            }
            return true;
        }
        if (this.isDraggingSyringe) {
            this.isDraggingSyringe = false;
            this.playSound((Holder<SoundEvent>)SoundEvents.NOTE_BLOCK_BASS, 0.6f);
            return true;
        }
        if (this.isDraggingScrew) {
            this.isDraggingScrew = false;
            boolean placed = false;
            for (int i = 0; i < 4; ++i) {
                int sy;
                int sx = i % 2 == 0 ? baseX + 10 : baseX + 150;
                sy = i < 2 ? baseY + 10 : baseY + 110;
                if (this.screwsPlaced[i] || !this.checkHover(sx - 12, sy - 12, 24, 24, mouseX, mouseY)) continue;
                this.screwsPlaced[i] = true;
                this.playSound(SoundEvents.METAL_PLACE, 1.2f);
                placed = true;
                break;
            }
            if (!placed) {
                this.playSound((Holder<SoundEvent>)SoundEvents.NOTE_BLOCK_BASS, 0.6f);
                this.triggerErrorShake();
            }
            return true;
        }
        return false;
    }

    @Override
    protected boolean gameMouseDragged(int mouseX, int mouseY, int button, double dragX, double dragY) {
        int socketBaseX = this.x + 107;
        int socketBaseY = this.y + 85;
        if (this.isDraggingCpuOut || this.isDraggingCpuIn || this.isDraggingSyringe || this.isDraggingScrew) {
            this.dragCpuX = mouseX;
            this.dragCpuY = mouseY;
            if (this.isDraggingSyringe && this.checkHover(socketBaseX + 40, socketBaseY + 25, 40, 40, mouseX, mouseY)) {
                this.thermalPasteProgress = Math.min(1.0f, this.thermalPasteProgress + 0.0033f);
                if (this.soundTicks % 5 == 0) {
                    this.playSound(SoundEvents.WOOL_PLACE, 1.0f);
                }
                if (this.thermalPasteProgress >= 1.0f && !this.thermalPasteApplied) {
                    this.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.1f);
                    this.thermalPasteApplied = true;
                    this.isDraggingSyringe = false;
                }
            }
            return true;
        }
        return false;
    }

    private void startTightening(int screwId) {
        this.tightenTimers[screwId] = 60;
        this.playSound(SoundEvents.SPYGLASS_STOP_USING, 1.4f);
    }

    private void checkCpuCompletion() {
        boolean allTight = true;
        for (boolean b : this.tightenedScrews) {
            if (b) continue;
            allTight = false;
        }
        if (allTight) {
            this.playSound(SoundEvents.PLAYER_LEVELUP, 1.0f);
            this.completeMinigame();
        }
    }

    @Override
    protected double getMeasurement(int mouseX, int mouseY, String mode) {
        int socketBaseX = this.x + 107;
        int socketBaseY = this.y + 85;
        if (this.checkHover(socketBaseX + 40, socketBaseY + 25, 40, 40, mouseX, mouseY)) {
            if (mode.equals("V")) {
                return this.mainPowerOn ? 1.2 : 0.0;
            }
            if (mode.equals("R")) {
                return this.cpuRemoved ? 999.9 : (this.newCpuPlaced ? 15.2 : 0.2);
            }
        }
        return -1.0;
    }

    @Override
    protected String getMinigameTitle() {
        return "Inlocuire Control Unit CPU";
    }

    private static class GuiParticle {
        double x;
        double y;
        double vx;
        double vy;
        int age;
        int maxAge;
        int color;
        float size;

        GuiParticle(double x, double y, double vx, double vy, int maxAge, int color, float size) {
            this.x = x;
            this.y = y;
            this.vx = vx;
            this.vy = vy;
            this.age = 0;
            this.maxAge = maxAge;
            this.color = color;
            this.size = size;
        }

        void tick() {
            this.x += this.vx;
            this.y += this.vy;
            this.vy -= 0.04;
            ++this.age;
        }

        boolean isDead() {
            return this.age >= this.maxAge;
        }
    }
}
