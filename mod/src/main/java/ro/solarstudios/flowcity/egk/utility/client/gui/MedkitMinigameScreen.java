package ro.solarstudios.flowcity.egk.utility.client.gui;

import com.mojang.blaze3d.vertex.PoseStack;
import java.io.ByteArrayOutputStream;
import java.util.Random;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalCare;
import ro.solarstudios.flowcity.egk.utility.medical.MedkitDefibEntity;
import ro.solarstudios.flowcity.egk.utility.medical.TreatmentInputs;
import ro.solarstudios.flowcity.egk.utility.medical.client.MedicalChildScreen;
import ro.solarstudios.flowcity.egk.utility.network.ModNetwork;
import ro.solarstudios.flowcity.egk.utility.network.packet.C2S_MedicalMinigameResult;
import ro.solarstudios.flowcity.egk.utility.network.packet.C2S_MedkitShockPulse;

public class MedkitMinigameScreen
extends MedicalChildScreen {
    private final LivingEntity targetEntity;
    private final int tier;
    private final long token;
    private final int defibEntityId;
    private final Random random;
    private final ByteArrayOutputStream inputs = new ByteArrayOutputStream(12);
    private final long startTime;
    private int successes = 0;
    private final int requiredSuccesses = 5;
    private double nodeX;
    private boolean isCompleted = false;
    private boolean spacePressed = false;
    private long lastInputElapsed = -1L;
    private int mistakes = 0;
    private long lastShockRenderMs = 0L;
    private final double sweepSpeed;
    private final double tolerance;

    public MedkitMinigameScreen(LivingEntity targetEntity, int tier, long token) {
        this(targetEntity, tier, token, -1);
    }

    public MedkitMinigameScreen(LivingEntity targetEntity, int tier, long token, int defibEntityId) {
        super((Component)Component.literal((String)(defibEntityId > 0 ? "Defibrilator Electrosoc" : "Sutura Ritm Cardiac")));
        this.targetEntity = targetEntity;
        this.tier = tier;
        this.token = token;
        this.defibEntityId = defibEntityId;
        this.random = token == 0L ? new Random() : new Random(token);
        this.startTime = System.currentTimeMillis();
        this.sweepSpeed = TreatmentInputs.speed(tier);
        this.tolerance = TreatmentInputs.tolerance(tier);
        this.generateNode();
    }

    public MedkitMinigameScreen(Player targetPlayer, int tier) {
        this((LivingEntity)targetPlayer, tier, 0L, -1);
    }

    private void generateNode() {
        this.nodeX = this.random.nextDouble() * 90.0 - 45.0;
    }

    private double getNeedleX() {
        long elapsed = System.currentTimeMillis() - this.startTime;
        double cycle = (double)elapsed * 0.001 * this.sweepSpeed % 2.0;
        return (cycle > 1.0 ? 2.0 - cycle : cycle) * 100.0 - 50.0;
    }

    protected void init() {
        super.init();
    }

    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        String string;
        boolean defibHud;
        defibHud = this.defibEntityId > 0;
        if (!defibHud) {
            this.renderBackground(graphics);
        }
        int centerX = this.width / 2;
        int centerY = this.height / 2;
        double guiScale = this.minecraft.getWindow().getGuiScale();
        float scale = (float)(Math.min(3.0, guiScale) / guiScale);
        double needleX = this.getNeedleX();
        LivingEntity livingEntity = this.targetEntity;
        if (livingEntity instanceof Player) {
            Player p = (Player)livingEntity;
            string = p.getGameProfile().getName();
        } else {
            string = this.targetEntity.getDisplayName().getString();
        }
        String targetName = string;
        PoseStack poseStack = graphics.pose();
        poseStack.pushPose();
        if (defibHud) {
            int topAnchorY = Math.min(Math.round(62.0f * scale) + 8, Math.max(Math.round(54.0f * scale), this.height / 3));
            poseStack.translate((float)centerX, (float)topAnchorY, 0.0f);
            poseStack.scale(scale, scale, 1.0f);
            this.renderCompactDefibHud(graphics, targetName, needleX);
        } else {
            poseStack.translate((float)centerX, (float)centerY, 0.0f);
            poseStack.scale(scale, scale, 1.0f);
            this.renderClassicSuturePanel(graphics, targetName, needleX);
        }
        poseStack.popPose();
        super.render(graphics, mouseX, mouseY, partialTicks);
    }

    private void renderCompactDefibHud(GuiGraphics graphics, String targetName, double needleX) {
        long time = System.currentTimeMillis();
        long sinceShock = time - this.lastShockRenderMs;
        boolean flash = this.lastShockRenderMs > 0L && sinceShock >= 0L && sinceShock < 340L;
        float flashFade = flash ? 1.0f - (float)sinceShock / 340.0f : 0.0f;
        int borderColor = flash ? -2033665 : -13058568;
        graphics.fill(-116, -54, 116, 54, -1207364830);
        graphics.renderOutline(-116, -54, 232, 108, borderColor);
        graphics.renderOutline(-114, -52, 228, 104, 712889340);
        graphics.drawCenteredString(this.font, "DEFIBRILATOR / ELECTROSOC", 0, -47, flash ? -1 : -13058568);
        graphics.drawCenteredString(this.font, "Pacient: " + targetName, 0, -37, -3418655);
        int ekgY = -25;
        int ekgHeight = 16;
        graphics.fill(-96, ekgY, 96, ekgY + ekgHeight, -16314340);
        graphics.renderOutline(-96, ekgY, 192, ekgHeight, flash ? -4528387 : -14796193);
        int traceColor = flash ? -2033665 : -14494738;
        for (int x = -94; x < 94; ++x) {
            double wave = Math.sin(((double)x + (double)time * 0.06) * 0.22);
            if (((long)x + time / 18L) % 36L == 0L) {
                wave += (2.2 + 2.4 * (double)flashFade) * Math.sin((double)x * 1.6);
            }
            int py = ekgY + ekgHeight / 2 + (int)Math.max(-6.0, Math.min(6.0, wave * 2.0));
            graphics.fill(x, py, x + 1, py + 1, traceColor);
        }
        int barY = -2;
        int barWidth = 160;
        int barHeight = 8;
        graphics.fill(-80, barY, 80, barY + barHeight, -15788246);
        graphics.renderOutline(-81, barY - 1, barWidth + 2, barHeight + 2, -13418155);
        int nodePixelX = (int)(this.nodeX * 1.5);
        int nodeWidth = (int)(this.tolerance * 1.5 * 2.0);
        graphics.fill(nodePixelX - nodeWidth / 2, barY, nodePixelX + nodeWidth / 2, barY + barHeight, -2145201170);
        graphics.renderOutline(nodePixelX - nodeWidth / 2, barY, nodeWidth, barHeight, -13058568);
        int needlePixelX = (int)(needleX * 1.5);
        graphics.fill(needlePixelX - 1, barY - 3, needlePixelX + 1, barY + barHeight + 3, -1);
        graphics.drawString(this.font, "SOCURI: " + this.successes + "/5", -96, 13, -8530948, false);
        graphics.drawString(this.font, "GRESELI: " + this.mistakes + "/1", 34, 13, this.mistakes > 0 ? -495247 : -7035976, false);
        int dotSize = 5;
        int spacing = 10;
        int startX = -(4 * spacing) / 2;
        for (int i = 0; i < 5; ++i) {
            int dx = startX + i * spacing;
            int dy = 26;
            int color = i < this.successes ? -14494738 : -14800581;
            graphics.fill(dx - dotSize / 2, dy - dotSize / 2, dx + dotSize / 2, dy + dotSize / 2, color);
            graphics.renderOutline(dx - dotSize / 2, dy - dotSize / 2, dotSize, dotSize, i < this.successes ? -4528387 : -12102295);
        }
        graphics.fill(-98, 35, 98, 48, flash ? -15829872 : -14800581);
        graphics.renderOutline(-98, 35, 196, 13, flash ? -8530948 : -13058568);
        graphics.drawCenteredString(this.font, "[SPACE] DESCARCA SOC CAND ACUL E PE NOD", 0, 38, -1);
    }

    private void renderClassicSuturePanel(GuiGraphics graphics, String targetName, double needleX) {
        graphics.fill(-120, -90, 120, 90, -803924708);
        graphics.renderOutline(-120, -90, 240, 180, -2080704);
        graphics.renderOutline(-118, -88, 236, 176, 0x30FFFFFF);
        graphics.drawCenteredString(this.font, "SUTURA CHIRURGICALA", 0, -80, -2080704);
        graphics.drawCenteredString(this.font, "Tinta: " + targetName, 0, -68, -5592406);
        graphics.drawCenteredString(this.font, "Apasa [SPACE] cand acul trece pe nod", 0, -56, -4473925);
        int ekgY = -35;
        int ekgHeight = 25;
        graphics.fill(-90, ekgY, 90, ekgY + ekgHeight, -15724523);
        graphics.renderOutline(-90, ekgY, 180, ekgHeight, -13290176);
        long time = System.currentTimeMillis();
        for (int x = -89; x < 89; ++x) {
            double pulse = Math.sin(((double)x + (double)time * 0.05) * 0.2);
            if (((long)x + time / 20L) % 40L == 0L) {
                pulse += 3.0 * Math.sin((double)x * 1.5);
            }
            int py = ekgY + ekgHeight / 2 + (int)(pulse * 3.0);
            graphics.fill(x, py, x + 1, py + 1, 0x50FF0000);
        }
        int barY = 5;
        int barWidth = 160;
        int barHeight = 8;
        graphics.fill(-80, barY, 80, barY + barHeight, -14543595);
        graphics.renderOutline(-81, barY - 1, barWidth + 2, barHeight + 2, -12311259);
        int nodePixelX = (int)(this.nodeX * 1.5);
        int nodeWidth = (int)(this.tolerance * 1.5 * 2.0);
        graphics.fill(nodePixelX - nodeWidth / 2, barY, nodePixelX + nodeWidth / 2, barY + barHeight, -2141847723);
        graphics.renderOutline(nodePixelX - nodeWidth / 2, barY, nodeWidth, barHeight, -11141291);
        int needlePixelX = (int)(needleX * 1.5);
        graphics.fill(needlePixelX - 1, barY - 4, needlePixelX + 1, barY + barHeight + 4, -1);
        int progressY = 28;
        graphics.drawCenteredString(this.font, "SUTURI REUSITE: " + this.successes + " / 5", 0, progressY, -171);
        int dotSize = 6;
        int spacing = 12;
        int startX = -(4 * spacing) / 2;
        for (int i = 0; i < 5; ++i) {
            int dx = startX + i * spacing;
            int dy = progressY + 11;
            int color = i < this.successes ? -11751600 : -13290176;
            graphics.fill(dx - dotSize / 2, dy - dotSize / 2, dx + dotSize / 2, dy + dotSize / 2, color);
            graphics.renderOutline(dx - dotSize / 2, dy - dotSize / 2, dotSize, dotSize, i < this.successes ? -8271996 : -11184800);
        }
        int mistakesY = progressY + 20;
        graphics.drawCenteredString(this.font, "GRESELI: " + this.mistakes + " / 1", 0, mistakesY, this.mistakes > 0 ? -43691 : -5592406);
        int keyY = 62;
        int keyX = -90;
        int keyWidth = 180;
        graphics.fill(keyX, keyY, keyX + keyWidth, keyY + 13, -12829626);
        graphics.renderOutline(keyX, keyY, keyWidth, 13, -10724250);
        graphics.drawCenteredString(this.font, "[SPACE] CAND ACUL E PE NOD", 0, keyY + 3, -1);
    }

    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 32 && !this.isCompleted) {
            boolean hit;
            if (this.spacePressed) {
                return true;
            }
            this.spacePressed = true;
            long elapsed = System.currentTimeMillis() - this.startTime;
            if (elapsed > 30000L) {
                this.onClose();
                return true;
            }
            if (elapsed <= this.lastInputElapsed) {
                return true;
            }
            this.lastInputElapsed = elapsed;
            this.inputs.write((int)(elapsed >> 8));
            this.inputs.write((int)elapsed);
            double needleX = TreatmentInputs.needle(elapsed, this.sweepSpeed);
            hit = Math.abs(needleX - this.nodeX) <= this.tolerance;
            if (this.defibEntityId > 0) {
                this.lastShockRenderMs = System.currentTimeMillis();
                ModNetwork.sendToServer(new C2S_MedkitShockPulse(this.targetEntity.getId(), this.token, hit));
            }
            if (hit) {
                ++this.successes;
                if (this.minecraft != null && this.minecraft.player != null) {
                    this.minecraft.player.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.7f, 1.3f);
                }
                if (this.successes >= 5) {
                    this.win();
                } else {
                    this.generateNode();
                }
            } else {
                ++this.mistakes;
                if (this.mistakes < 2) {
                    if (this.minecraft != null && this.minecraft.player != null) {
                        this.minecraft.player.playSound((SoundEvent)SoundEvents.NOTE_BLOCK_BASS.value(), 1.3f, 0.5f);
                    }
                    this.generateNode();
                } else {
                    this.fail();
                }
            }
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 32) {
            this.spacePressed = false;
            return true;
        }
        return super.keyReleased(keyCode, scanCode, modifiers);
    }

    public void tick() {
        super.tick();
        if (this.minecraft != null && this.minecraft.player != null && this.targetEntity != null) {
            if (!this.targetEntity.isAlive()) {
                this.onClose();
                return;
            }
            double patientDistanceSq = this.minecraft.player.distanceToSqr((Entity)this.targetEntity);
            if (this.defibEntityId > 0 && this.minecraft.level != null) {
                MedkitDefibEntity defib;
                Entity ent = this.minecraft.level.getEntity(this.defibEntityId);
                if (!(ent instanceof MedkitDefibEntity) || !(defib = (MedkitDefibEntity)ent).canKeepMinigameOpen(patientDistanceSq)) {
                    this.onClose();
                }
            } else if (patientDistanceSq > 4.0 && !MedicalCare.besideStretcher((Player)this.minecraft.player, this.targetEntity)) {
                this.onClose();
            }
        }
    }

    private void win() {
        this.isCompleted = true;
        if (this.minecraft != null && this.minecraft.player != null) {
            this.minecraft.player.playSound(SoundEvents.PLAYER_LEVELUP, 1.0f, 1.0f);
        }
        ModNetwork.sendToServer(new C2S_MedicalMinigameResult(this.targetEntity.getId(), true, this.tier, true, false, this.token, this.inputs.toByteArray()));
        this.onClose();
    }

    private void fail() {
        this.isCompleted = true;
        if (this.minecraft != null && this.minecraft.player != null) {
            this.minecraft.player.playSound(SoundEvents.ITEM_BREAK, 1.0f, 0.8f);
        }
        ModNetwork.sendToServer(new C2S_MedicalMinigameResult(this.targetEntity.getId(), true, this.tier, false, false, this.token, this.inputs.toByteArray()));
        this.onClose();
    }

    @Override
    public void onClose() {
        if (!this.isCompleted) {
            ModNetwork.sendToServer(new C2S_MedicalMinigameResult(this.targetEntity.getId(), true, this.tier, false, true, this.token, new byte[0]));
        }
        super.onClose();
    }

    public boolean isPauseScreen() {
        return false;
    }
}
