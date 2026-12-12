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

public class ScreenMinigameScreen
extends BaseElectricianMinigameScreen {
    private final boolean[] shardsCleared = new boolean[5];
    private final int[][] shardPositions = new int[5][2];
    private int draggingShardId = -1;
    private float binOpenProgress = 0.0f;
    private boolean screenCleaned = false;
    private float cleanProgress = 0.0f;
    private final float[] dirtProgress = new float[3];
    private final float[] dirtYOffset = new float[3];
    private final int[][] dirtPositions = new int[][]{{125, 70, 50, 20}, {155, 110, 50, 20}, {115, 120, 30, 20}};
    private float glueProgress = 0.0f;
    private boolean glueApplied = false;
    private boolean isDraggingGlue = false;
    private boolean newGlassPlaced = false;
    private boolean isDraggingNewScreen = false;
    private int calibrationStep = 0;
    private int dragX = 0;
    private int dragY = 0;

    public ScreenMinigameScreen() {
        super("screen");
    }

    @Override
    protected void initGame() {
        int i;
        this.screenCleaned = false;
        this.cleanProgress = 0.0f;
        this.glueProgress = 0.0f;
        this.glueApplied = false;
        this.newGlassPlaced = false;
        this.calibrationStep = 0;
        this.draggingShardId = -1;
        this.isDraggingNewScreen = false;
        this.isDraggingGlue = false;
        this.binOpenProgress = 0.0f;
        for (i = 0; i < 3; ++i) {
            this.dirtProgress[i] = 0.0f;
            this.dirtYOffset[i] = 0.0f;
        }
        for (i = 0; i < 5; ++i) {
            this.shardsCleared[i] = false;
        }
        this.shardPositions[0] = new int[]{this.x + 112, this.y + 65};
        this.shardPositions[1] = new int[]{this.x + 222, this.y + 65};
        this.shardPositions[2] = new int[]{this.x + 167, this.y + 105};
        this.shardPositions[3] = new int[]{this.x + 127, this.y + 135};
        this.shardPositions[4] = new int[]{this.x + 207, this.y + 135};
    }

    @Override
    protected void renderGame(GuiGraphics graphics, int mouseX, int mouseY) {
        Font font = this.font;
        if (this.getClearedShardsCount() < 5) {
            graphics.drawCenteredString(font, "Trage cioburile de sticla in cosul de gunoi:", this.x + 167, this.y + 30, -7629666);
            graphics.fill(this.x + 97, this.y + 50, this.x + 237, this.y + 160, -14735049);
            this.renderOutline(graphics, this.x + 97, this.y + 50, 140, 110, -13156015);
            for (int i = 0; i < 5; ++i) {
                if (this.shardsCleared[i]) continue;
                if (this.draggingShardId == i) {
                    this.drawShard(graphics, this.dragX, this.dragY, "" + (i + 1));
                    continue;
                }
                this.drawShard(graphics, this.shardPositions[i][0], this.shardPositions[i][1], "" + (i + 1));
            }
            int binW = 55;
            int binH = 50;
            int binX = this.x + 360;
            int binY = this.y + 265;
            boolean closeToBin = this.draggingShardId != -1 && this.checkHover(binX - 30, binY - 30, binW + 60, binH + 60, mouseX, mouseY);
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
        } else if (!this.screenCleaned) {
            graphics.drawCenteredString(font, "Sterge ecranul (drag click pe fiecare mizerie):", this.x + 167, this.y + 30, -7629666);
            graphics.fill(this.x + 97, this.y + 50, this.x + 237, this.y + 160, -14735049);
            this.renderOutline(graphics, this.x + 97, this.y + 50, 140, 110, -13156015);
            for (int i = 0; i < 3; ++i) {
                if (!(this.dirtProgress[i] < 1.0f)) continue;
                int spotX = this.x + this.dirtPositions[i][0];
                int spotY = this.y + this.dirtPositions[i][1] + (int)this.dirtYOffset[i];
                int spotW = this.dirtPositions[i][2];
                int spotH = this.dirtPositions[i][3];
                int alpha = (int)((1.0f - this.dirtProgress[i]) * 255.0f);
                alpha = Math.max(0, Math.min(255, alpha));
                int color = alpha << 24 | 0x78350F;
                graphics.fill(spotX, spotY, spotX + spotW, spotY + spotH, color);
            }
            int barW = 120;
            int barX = this.x + 107;
            int barY = this.y + 145;
            graphics.fill(barX, barY, barX + barW, barY + 6, -15656921);
            graphics.fill(barX, barY, barX + (int)((float)barW * this.cleanProgress), barY + 6, -16723201);
            this.renderOutline(graphics, barX, barY, barW, 6, -11840157);
            graphics.drawCenteredString(font, (int)(this.cleanProgress * 100.0f) + "% curat", this.x + 167, this.y + 132, -1);
        } else if (!this.glueApplied) {
            graphics.drawCenteredString(font, "Trage adezivul din stanga pe margini:", this.x + 167, this.y + 30, -7629666);
            graphics.fill(this.x + 97, this.y + 50, this.x + 237, this.y + 160, -14735049);
            this.renderOutline(graphics, this.x + 97, this.y + 50, 140, 110, -13156015);
            int glueColor = -1436506630;
            float topPct = Math.min(1.0f, this.glueProgress / 0.3f);
            if (topPct > 0.0f) {
                graphics.fill(this.x + 97, this.y + 50, this.x + 97 + (int)(140.0f * topPct), this.y + 54, glueColor);
            }
            if (this.glueProgress > 0.3f) {
                float rightPct = Math.min(1.0f, (this.glueProgress - 0.3f) / 0.25f);
                graphics.fill(this.x + 233, this.y + 50, this.x + 237, this.y + 50 + (int)(110.0f * rightPct), glueColor);
            }
            if (this.glueProgress > 0.55f) {
                float bottomPct = Math.min(1.0f, (this.glueProgress - 0.55f) / 0.3f);
                graphics.fill(this.x + 237 - (int)(140.0f * bottomPct), this.y + 156, this.x + 237, this.y + 160, glueColor);
            }
            if (this.glueProgress > 0.85f) {
                float leftPct = Math.min(1.0f, (this.glueProgress - 0.85f) / 0.15f);
                graphics.fill(this.x + 97, this.y + 160 - (int)(110.0f * leftPct), this.x + 101, this.y + 160, glueColor);
            }
            graphics.drawCenteredString(font, (int)(this.glueProgress * 100.0f) + "% adeziv", this.x + 167, this.y + 100, -10443270);
            if (this.isDraggingGlue) {
                this.drawGlueTube(graphics, this.dragX, this.dragY);
            } else {
                this.drawGlueTube(graphics, this.x + 35, this.y + 100);
            }
        } else if (!this.newGlassPlaced) {
            graphics.drawCenteredString(font, "Trage noul ecran pe tableta:", this.x + 167, this.y + 30, -7629666);
            graphics.fill(this.x + 97 - 2, this.y + 50 - 2, this.x + 237 + 2, this.y + 160 + 2, 571521409);
            this.renderOutline(graphics, this.x + 97 - 2, this.y + 50 - 2, 144, 114, -15681151);
            graphics.fill(this.x + 97, this.y + 50, this.x + 237, this.y + 160, -15920873);
            this.renderOutline(graphics, this.x + 97, this.y + 50, 140, 110, 1073795839);
            if (this.isDraggingNewScreen) {
                graphics.fill(this.dragX - 70, this.dragY - 55, this.dragX + 70, this.dragY + 55, -2137799171);
                this.renderOutline(graphics, this.dragX - 70, this.dragY - 55, 140, 110, -16723201);
            }
        } else {
            graphics.drawCenteredString(font, "Calibreaza prin click pe tintele rosii:", this.x + 167, this.y + 30, -7629666);
            graphics.fill(this.x + 97, this.y + 50, this.x + 237, this.y + 160, -16578798);
            this.renderOutline(graphics, this.x + 97, this.y + 50, 140, 110, -15681151);
            if (this.calibrationStep == 0) {
                this.drawTarget(graphics, this.x + 112, this.y + 65);
            }
            if (this.calibrationStep == 1) {
                this.drawTarget(graphics, this.x + 222, this.y + 65);
            }
            if (this.calibrationStep == 2) {
                this.drawTarget(graphics, this.x + 112, this.y + 145);
            }
            if (this.calibrationStep == 3) {
                this.drawTarget(graphics, this.x + 222, this.y + 145);
            }
        }
    }

    private void drawGlueTube(GuiGraphics graphics, int tx, int ty) {
        graphics.fill(tx - 8, ty - 15, tx + 8, ty + 15, -1906448);
        graphics.fill(tx - 8, ty - 5, tx + 8, ty + 5, -12877066);
        this.renderOutline(graphics, tx - 8, ty - 15, 16, 30, -7035976);
        graphics.fill(tx - 3, ty - 22, tx + 3, ty - 15, -920071);
        graphics.fill(tx - 1, ty - 27, tx + 1, ty - 22, -1096636);
        graphics.drawCenteredString(this.font, "ADEZIV", tx, ty - 4, -1);
    }

    private int getClearedShardsCount() {
        int c = 0;
        for (boolean b : this.shardsCleared) {
            if (!b) continue;
            ++c;
        }
        return c;
    }

    private void drawShard(GuiGraphics graphics, int sx, int sy, String text) {
        graphics.fill(sx - 12, sy - 6, sx + 12, sy + 6, -2137799171);
        graphics.fill(sx - 6, sy - 12, sx + 6, sy + 12, -2137799171);
        this.renderOutline(graphics, sx - 12, sy - 12, 24, 24, -1);
        graphics.drawCenteredString(this.font, text, sx, sy - 4, -1);
    }

    private void drawTarget(GuiGraphics graphics, int tx, int ty) {
        long time = System.currentTimeMillis();
        float pulse = (float)(Math.sin((double)time / 150.0) * 2.0 + 4.0);
        graphics.fill(tx - (int)pulse, ty - (int)pulse, tx + (int)pulse, ty + (int)pulse, -2131803068);
        graphics.fill(tx - 2, ty - 2, tx + 2, ty + 2, -1096636);
        this.renderOutline(graphics, tx - 5, ty - 5, 10, 10, -1);
    }

    @Override
    protected void tickGame() {
    }

    @Override
    protected boolean gameMouseClicked(int mouseX, int mouseY, int button) {
        if (this.getClearedShardsCount() < 5) {
            for (int i = 0; i < 5; ++i) {
                int sy;
                int sx;
                if (this.shardsCleared[i] || !this.checkHover((sx = this.shardPositions[i][0]) - 12, (sy = this.shardPositions[i][1]) - 12, 24, 24, mouseX, mouseY)) continue;
                this.draggingShardId = i;
                this.dragX = mouseX;
                this.dragY = mouseY;
                this.playSound(SoundEvents.ITEM_PICKUP, 1.0f);
                return true;
            }
        } else if (this.screenCleaned && !this.glueApplied) {
            if (this.checkHover(this.x + 35 - 8, this.y + 100 - 15, 16, 30, mouseX, mouseY)) {
                this.isDraggingGlue = true;
                this.dragX = mouseX;
                this.dragY = mouseY;
                this.playSound(SoundEvents.ITEM_PICKUP, 1.0f);
                return true;
            }
        } else if (this.glueApplied && !this.newGlassPlaced) {
            if (this.checkHover(this.x + 373, this.y + 92, 24, 24, mouseX, mouseY)) {
                this.isDraggingNewScreen = true;
                this.dragX = mouseX;
                this.dragY = mouseY;
                this.playSound(SoundEvents.ITEM_PICKUP, 1.0f);
                if (this.sidebarItems.size() > 1) {
                    this.sidebarItems.set(1, ItemStack.EMPTY);
                }
                return true;
            }
        } else if (this.newGlassPlaced) {
            if (this.calibrationStep == 0 && this.checkHover(this.x + 112 - 8, this.y + 65 - 8, 16, 16, mouseX, mouseY)) {
                this.calibrateStep(1);
                return true;
            }
            if (this.calibrationStep == 1 && this.checkHover(this.x + 222 - 8, this.y + 65 - 8, 16, 16, mouseX, mouseY)) {
                this.calibrateStep(2);
                return true;
            }
            if (this.calibrationStep == 2 && this.checkHover(this.x + 112 - 8, this.y + 145 - 8, 16, 16, mouseX, mouseY)) {
                this.calibrateStep(3);
                return true;
            }
            if (this.calibrationStep == 3 && this.checkHover(this.x + 222 - 8, this.y + 145 - 8, 16, 16, mouseX, mouseY)) {
                this.calibrateStep(4);
                return true;
            }
        }
        return false;
    }

    @Override
    protected boolean gameMouseReleased(int mouseX, int mouseY, int button) {
        if (this.draggingShardId != -1) {
            int id = this.draggingShardId;
            this.draggingShardId = -1;
            int binX = this.x + 360;
            int binY = this.y + 265;
            if (this.checkHover(binX - 10, binY - 10, 75, 70, mouseX, mouseY)) {
                this.playSound(SoundEvents.GLASS_BREAK, 1.2f);
                this.shardsCleared[id] = true;
            } else {
                this.playSound((Holder<SoundEvent>)SoundEvents.NOTE_BLOCK_BASS, 0.6f);
                this.triggerErrorShake();
            }
            return true;
        }
        if (this.isDraggingGlue) {
            this.isDraggingGlue = false;
            this.playSound(SoundEvents.ITEM_FRAME_REMOVE_ITEM, 1.0f);
            return true;
        }
        if (this.isDraggingNewScreen) {
            this.isDraggingNewScreen = false;
            if (this.checkHover(this.x + 97, this.y + 50, 140, 110, mouseX, mouseY)) {
                this.playSound(SoundEvents.GLASS_PLACE, 1.2f);
                this.newGlassPlaced = true;
            } else {
                this.playSound((Holder<SoundEvent>)SoundEvents.NOTE_BLOCK_BASS, 0.6f);
                this.triggerErrorShake();
                if (this.sidebarItems.size() > 1) {
                    this.sidebarItems.set(1, new ItemStack((ItemLike)ElectricityRegistry.SCREEN.get()));
                }
            }
            return true;
        }
        return false;
    }

    @Override
    protected boolean gameMouseDragged(int mouseX, int mouseY, int button, double dragX, double dragY) {
        if (this.draggingShardId != -1 || this.isDraggingNewScreen) {
            this.dragX = mouseX;
            this.dragY = mouseY;
            return true;
        }
        if (this.isDraggingGlue) {
            this.dragX = mouseX;
            this.dragY = mouseY;
            if (this.screenCleaned && !this.glueApplied) {
                boolean onBorder;
                onBorder = mouseX >= this.x + 97 && mouseX <= this.x + 237 && mouseY >= this.y + 50 && mouseY <= this.y + 160 && (mouseX < this.x + 107 || mouseX > this.x + 227 || mouseY < this.y + 60 || mouseY > this.y + 150);
                if (onBorder) {
                    this.glueProgress = Math.min(1.0f, this.glueProgress + 0.008f);
                    if (this.soundTicks % 4 == 0) {
                        this.playSound(SoundEvents.HONEY_BLOCK_PLACE, 1.2f);
                    }
                    if (this.glueProgress >= 1.0f) {
                        this.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.0f);
                        this.glueApplied = true;
                        this.isDraggingGlue = false;
                    }
                }
            }
            return true;
        }
        if (this.getClearedShardsCount() == 5 && !this.screenCleaned) {
            boolean moved = false;
            for (int i = 0; i < 3; ++i) {
                int spotH;
                int spotW;
                int spotY;
                int spotX;
                if (!(this.dirtProgress[i] < 1.0f) || !this.checkHover(spotX = this.x + this.dirtPositions[i][0], spotY = this.y + this.dirtPositions[i][1] + (int)this.dirtYOffset[i], spotW = this.dirtPositions[i][2], spotH = this.dirtPositions[i][3], mouseX, mouseY)) continue;
                this.dirtProgress[i] = Math.min(1.0f, this.dirtProgress[i] + 0.008f);
                this.dirtYOffset[i] = this.dirtProgress[i] * 35.0f;
                moved = true;
            }
            if (moved) {
                this.cleanProgress = (this.dirtProgress[0] + this.dirtProgress[1] + this.dirtProgress[2]) / 3.0f;
                if (this.soundTicks % 3 == 0) {
                    this.playSound(SoundEvents.WOOL_PLACE, 1.3f);
                }
                if (this.cleanProgress >= 1.0f) {
                    this.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.9f);
                    this.screenCleaned = true;
                }
                return true;
            }
        }
        return false;
    }

    private void calibrateStep(int nextStep) {
        this.playSound(SoundEvents.COMPARATOR_CLICK, 1.5f);
        this.calibrationStep = nextStep;
        if (this.calibrationStep >= 4) {
            this.playSound(SoundEvents.PLAYER_LEVELUP, 1.0f);
            this.completeMinigame();
        }
    }

    @Override
    protected String getMinigameTitle() {
        return "Reparare Ecran Dispecer";
    }
}
