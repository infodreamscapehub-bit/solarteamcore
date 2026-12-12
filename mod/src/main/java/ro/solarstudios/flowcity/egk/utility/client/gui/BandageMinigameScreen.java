package ro.solarstudios.flowcity.egk.utility.client.gui;

import com.mojang.blaze3d.vertex.PoseStack;
import java.io.ByteArrayOutputStream;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalCare;
import ro.solarstudios.flowcity.egk.utility.medical.client.MedicalChildScreen;
import ro.solarstudios.flowcity.egk.utility.network.ModNetwork;
import ro.solarstudios.flowcity.egk.utility.network.packet.C2S_MedicalMinigameResult;

public class BandageMinigameScreen
extends MedicalChildScreen {
    private final LivingEntity targetEntity;
    private final int tier;
    private final long token;
    private final ByteArrayOutputStream inputs = new ByteArrayOutputStream();
    private double pressure = 20.0;
    private int ticksInZone = 0;
    private boolean isSpacePressed = false;
    private boolean isCompleted = false;

    public BandageMinigameScreen(LivingEntity targetEntity, int tier, long token) {
        super((Component)Component.literal((String)"Calibrare Tensiune Bandaj"));
        this.targetEntity = targetEntity;
        this.tier = tier;
        this.token = token;
    }

    public BandageMinigameScreen(Player targetPlayer, int tier) {
        this((LivingEntity)targetPlayer, tier, 0L);
    }

    protected void init() {
        super.init();
    }

    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        int fillColor;
        String string;
        this.renderBackground(graphics);
        int centerX = this.width / 2;
        int centerY = this.height / 2;
        double guiScale = this.minecraft.getWindow().getGuiScale();
        float scale = (float)(Math.min(3.0, guiScale) / guiScale);
        PoseStack poseStack = graphics.pose();
        poseStack.pushPose();
        poseStack.translate((float)centerX, (float)centerY, 0.0f);
        poseStack.scale(scale, scale, 1.0f);
        graphics.fill(-120, -100, 120, 100, -803924708);
        graphics.renderOutline(-120, -100, 240, 200, -11751600);
        graphics.renderOutline(-118, -98, 236, 196, 0x30FFFFFF);
        LivingEntity livingEntity = this.targetEntity;
        if (livingEntity instanceof Player) {
            Player p = (Player)livingEntity;
            string = p.getGameProfile().getName();
        } else {
            string = this.targetEntity.getDisplayName().getString();
        }
        String targetName = string;
        graphics.drawCenteredString(this.font, "CALIBRARE BANDAJ", 0, -88, -11751600);
        graphics.drawCenteredString(this.font, "Tinta: " + targetName, 0, -76, -5592406);
        graphics.drawCenteredString(this.font, "Mentine presiunea in zona verde", 0, -64, -4473925);
        int gaugeX = -12;
        int gaugeY = -48;
        int gaugeWidth = 24;
        int gaugeHeight = 100;
        graphics.fill(gaugeX, gaugeY, gaugeX + gaugeWidth, gaugeY + gaugeHeight, -14544623);
        graphics.renderOutline(gaugeX - 1, gaugeY - 1, gaugeWidth + 2, gaugeHeight + 2, -12312030);
        int greenBottom = gaugeY + gaugeHeight - (int)(0.55 * (double)gaugeHeight);
        int greenTop = gaugeY + gaugeHeight - (int)(0.75 * (double)gaugeHeight);
        graphics.fill(gaugeX, greenTop, gaugeX + gaugeWidth, greenBottom, -2142458032);
        graphics.renderOutline(gaugeX, greenTop, gaugeWidth, greenBottom - greenTop, -11751600);
        int fillHeight = (int)(this.pressure / 100.0 * (double)gaugeHeight);
        int fillTop = gaugeY + gaugeHeight - fillHeight;
        fillColor = this.pressure >= 55.0 && this.pressure <= 75.0 ? -11141291 : -43691;
        if (fillHeight > 0) {
            graphics.fill(gaugeX + 2, fillTop, gaugeX + gaugeWidth - 2, gaugeY + gaugeHeight - 2, fillColor);
        }
        graphics.fill(gaugeX - 6, fillTop - 1, gaugeX + gaugeWidth + 6, fillTop + 1, -1);
        graphics.drawString(this.font, "MAX (100)", gaugeX + gaugeWidth + 8, gaugeY, -52429, false);
        graphics.drawString(this.font, "OPT (75)", gaugeX + gaugeWidth + 8, greenTop - 4, -11751600, false);
        graphics.drawString(this.font, "MIN (55)", gaugeX + gaugeWidth + 8, greenBottom - 4, -11751600, false);
        int progressX = -80;
        int progressY = 66;
        int progressWidth = 160;
        int progressHeight = 8;
        graphics.drawCenteredString(this.font, "CALIBRARE: " + String.format("%.0f%%", (double)this.ticksInZone / 60.0 * 100.0), 0, progressY - 11, -171);
        graphics.fill(progressX, progressY, progressX + progressWidth, progressY + progressHeight, -14540251);
        graphics.renderOutline(progressX - 1, progressY - 1, progressWidth + 2, progressHeight + 2, -11184800);
        int ticksFill = (int)((double)progressWidth * ((double)this.ticksInZone / 60.0));
        if (ticksFill > 0) {
            graphics.fill(progressX, progressY, progressX + ticksFill, progressY + progressHeight, -11751600);
        }
        int keyY = 81;
        int keyX = -60;
        int keyWidth = 120;
        int keyColor = this.isSpacePressed ? -11751600 : -12829626;
        int keyBorder = this.isSpacePressed ? -8271996 : -10724250;
        graphics.fill(keyX, keyY, keyX + keyWidth, keyY + 13, keyColor);
        graphics.renderOutline(keyX, keyY, keyWidth, 13, keyBorder);
        graphics.drawCenteredString(this.font, "TINE APASAT [SPACE]", 0, keyY + 3, -1);
        poseStack.popPose();
        super.render(graphics, mouseX, mouseY, partialTicks);
    }

    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 32) {
            this.isSpacePressed = true;
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 32) {
            this.isSpacePressed = false;
            return true;
        }
        return super.keyReleased(keyCode, scanCode, modifiers);
    }

    public void tick() {
        super.tick();
        if (this.minecraft != null && this.minecraft.player != null && this.targetEntity != null && (!this.targetEntity.isAlive() || (double)this.minecraft.player.distanceTo((Entity)this.targetEntity) > 2.0 && !MedicalCare.besideStretcher((Player)this.minecraft.player, this.targetEntity))) {
            this.onClose();
            return;
        }
        if (this.isCompleted) {
            return;
        }
        if (this.inputs.size() >= 600) {
            this.onClose();
            return;
        }
        this.inputs.write(this.isSpacePressed ? 1 : 0);
        this.pressure = this.isSpacePressed ? Math.min(100.0, this.pressure + 2.5) : Math.max(0.0, this.pressure - 1.5);
        if (this.pressure >= 100.0) {
            this.fail();
            return;
        }
        if (this.pressure >= 55.0 && this.pressure <= 75.0) {
            ++this.ticksInZone;
            if (this.ticksInZone >= 60) {
                this.win();
            }
        } else {
            this.ticksInZone = Math.max(0, this.ticksInZone - 1);
        }
    }

    private void win() {
        this.isCompleted = true;
        if (this.minecraft != null && this.minecraft.player != null) {
            this.minecraft.player.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.0f, 1.0f);
        }
        ModNetwork.sendToServer(new C2S_MedicalMinigameResult(this.targetEntity.getId(), false, this.tier, true, false, this.token, this.inputs.toByteArray()));
        this.onClose();
    }

    private void fail() {
        this.isCompleted = true;
        if (this.minecraft != null && this.minecraft.player != null) {
            this.minecraft.player.playSound(SoundEvents.ITEM_BREAK, 1.0f, 1.0f);
        }
        ModNetwork.sendToServer(new C2S_MedicalMinigameResult(this.targetEntity.getId(), false, this.tier, false, false, this.token, this.inputs.toByteArray()));
        this.onClose();
    }

    @Override
    public void onClose() {
        if (!this.isCompleted) {
            ModNetwork.sendToServer(new C2S_MedicalMinigameResult(this.targetEntity.getId(), false, this.tier, false, true, this.token, new byte[0]));
        }
        super.onClose();
    }

    public boolean isPauseScreen() {
        return false;
    }
}
