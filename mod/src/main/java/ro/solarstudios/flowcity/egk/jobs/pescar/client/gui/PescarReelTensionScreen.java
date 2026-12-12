package ro.solarstudios.flowcity.egk.jobs.pescar.client.gui;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import ro.solarstudios.flowcity.egk.jobs.pescar.client.gui.PescarMinigameBaseScreen;
import org.lwjgl.glfw.GLFW;

public class PescarReelTensionScreen
extends PescarMinigameBaseScreen {
    private float m1FishX = 0.0f;
    private float m1FishY = 0.0f;
    private float m1FishTargetX = 0.0f;
    private float m1FishTargetY = 0.0f;
    private float m1Progress = 0.0f;
    private boolean m1Pressed = false;
    private float m1Tension = 0.0f;
    private int m1DragLevel = 5;
    private float m1CurrentAngle = 0.0f;
    private float m1CurrentStrength = 1.0f;
    private int m1CurrentChangeTicks = 0;
    private boolean m1IsJumping = false;
    private int m1JumpTicks = 0;
    private int m1NextJumpCooldown = 150;
    private int m1TargetChangeTicks = 0;
    private static final List<PescarMinigameBaseScreen.GuideStep> REEL_GUIDE_STEPS = List.of(new PescarMinigameBaseScreen.GuideStep("CURSOR", -15817239, "Urmareste pestele cu cercul pentru a creste bara de progres."), new PescarMinigameBaseScreen.GuideStep("FRANA (5)", -15681151, "Frana este la maxim (5) pentru o captura cat mai rapida."), new PescarMinigameBaseScreen.GuideStep("ROTITA", -20448, "Poti ajusta nivelul franei cu rotita de la mouse daca doresti."), new PescarMinigameBaseScreen.GuideStep("SARITURA", -1096636, "Cand pestele sare, coboara mouse-ul jos pentru a scadea tensiunea."));

    public PescarReelTensionScreen(String itemId, int count) {
        super((Component)Component.literal((String)"Tensiune Fir"), itemId, count);
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.isGameOver) {
            this.tickReelTension();
        }
    }

    private void tickReelTension() {
        boolean isReeling;
        int virtualMouseY;
        float playerY;
        ++this.m1CurrentChangeTicks;
        if (this.m1CurrentChangeTicks > 100) {
            this.m1CurrentAngle = this.random.nextFloat() * (float)Math.PI * 2.0f;
            this.m1CurrentChangeTicks = 0;
        }
        if (this.m1IsJumping) {
            --this.m1JumpTicks;
            if (this.m1JumpTicks <= 0) {
                this.m1IsJumping = false;
                this.m1NextJumpCooldown = 200 + this.random.nextInt(150);
            }
        } else {
            --this.m1NextJumpCooldown;
            if (this.m1NextJumpCooldown <= 0) {
                this.m1IsJumping = true;
                this.m1JumpTicks = 30;
                this.playUIActionSound(SoundEvents.FISHING_BOBBER_SPLASH, 1.2f);
            }
        }
        double mouseX = Minecraft.getInstance().mouseHandler.xpos();
        double mouseY = Minecraft.getInstance().mouseHandler.ypos();
        float scaleX = (float)this.width / 640.0f;
        float scaleY = (float)this.height / 360.0f;
        int virtualMouseX = (int)(mouseX / ((double)scaleX * Minecraft.getInstance().getWindow().getGuiScale()));
        float playerX = virtualMouseX - 320;
        float distPlayer = (float)Math.sqrt(playerX * playerX + (playerY = (float)((virtualMouseY = (int)(mouseY / ((double)scaleY * Minecraft.getInstance().getWindow().getGuiScale()))) - 180)) * playerY);
        if (distPlayer > 60.0f) {
            playerX = playerX / distPlayer * 60.0f;
            playerY = playerY / distPlayer * 60.0f;
        }
        if (this.m1IsJumping) {
            this.m1FishY -= 4.0f;
            this.m1FishX += (this.random.nextFloat() - 0.5f) * 1.5f;
        } else {
            ++this.m1TargetChangeTicks;
            if (this.m1TargetChangeTicks > 45) {
                float angle = this.random.nextFloat() * (float)Math.PI * 2.0f;
                float radius = 15.0f + this.random.nextFloat() * 40.0f;
                this.m1FishTargetX = (float)Math.cos(angle) * radius;
                this.m1FishTargetY = (float)Math.sin(angle) * radius;
                this.m1TargetChangeTicks = 0;
            }
            float currentForceX = (float)Math.cos(this.m1CurrentAngle) * this.m1CurrentStrength;
            float currentForceY = (float)Math.sin(this.m1CurrentAngle) * this.m1CurrentStrength;
            this.m1FishX += (this.m1FishTargetX - this.m1FishX) * 0.12f + currentForceX;
            this.m1FishY += (this.m1FishTargetY - this.m1FishY) * 0.12f + currentForceY;
            float distFish = (float)Math.sqrt(this.m1FishX * this.m1FishX + this.m1FishY * this.m1FishY);
            if (distFish > 60.0f) {
                this.m1FishX = this.m1FishX / distFish * 60.0f;
                this.m1FishY = this.m1FishY / distFish * 60.0f;
            }
        }
        float dx = playerX - this.m1FishX;
        float dy = playerY - this.m1FishY;
        boolean inZone = dx * dx + dy * dy <= 256.0f;
        boolean bl = isReeling = this.m1Pressed || GLFW.glfwGetKey((long)Minecraft.getInstance().getWindow().getWindow(), (int)32) == 1;
        if (this.m1IsJumping) {
            boolean rodLowered;
            boolean bl2 = rodLowered = playerY > 30.0f;
            this.m1Tension = isReeling || !rodLowered ? (this.m1Tension += 2.0f) : (this.m1Tension -= 4.0f);
        } else {
            if (inZone) {
                this.m1Progress += 0.35f * (float)this.m1DragLevel;
                this.m1Tension -= 0.8f;
            } else if (isReeling) {
                this.m1Tension += 0.2f * (float)this.m1DragLevel;
            }
            this.m1Tension = isReeling ? (this.m1Tension += 0.05f * (float)this.m1DragLevel) : (this.m1Tension -= 3.0f / (float)this.m1DragLevel);
        }
        if (this.m1Progress < 0.0f) {
            this.m1Progress = 0.0f;
        }
        if (this.m1Tension < 0.0f) {
            this.m1Tension = 0.0f;
        }
        if (this.m1Tension > 40.0f && Minecraft.getInstance().player != null) {
            float shakeIntensity = (this.m1Tension - 40.0f) / 60.0f;
            float rx = (this.random.nextFloat() - 0.5f) * 0.6f * shakeIntensity;
            float ry = (this.random.nextFloat() - 0.5f) * 0.6f * shakeIntensity;
            float pullX = this.m1FishX / 60.0f * 0.06f * shakeIntensity * (float)this.m1DragLevel;
            float pullY = this.m1FishY / 60.0f * 0.06f * shakeIntensity * (float)this.m1DragLevel;
            Minecraft.getInstance().player.setXRot(Minecraft.getInstance().player.getXRot() + pullY + ry);
            Minecraft.getInstance().player.setYRot(Minecraft.getInstance().player.getYRot() - pullX + rx);
        }
        if (this.m1Tension >= 100.0f) {
            this.m1Tension = 100.0f;
            this.completeGame(false);
        } else if (this.m1Progress >= 100.0f) {
            this.m1Progress = 100.0f;
            this.completeGame(true);
        }
    }

    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        float scaleX = (float)this.width / 640.0f;
        float scaleY = (float)this.height / 360.0f;
        guiGraphics.pose().pushPose();
        guiGraphics.pose().scale(scaleX, scaleY, 1.0f);
        int virtualMouseX = (int)((float)mouseX / scaleX);
        int virtualMouseY = (int)((float)mouseY / scaleY);
        if (this.isGameOver) {
            this.renderStatusOverlay(guiGraphics);
        } else {
            this.renderReelTension(guiGraphics, virtualMouseX, virtualMouseY);
        }
        guiGraphics.pose().popPose();
        super.render(guiGraphics, mouseX, mouseY, partialTick);
    }

    private void renderReelTension(GuiGraphics gui, int mx, int my) {
        float dy;
        float dx;
        boolean inZone;
        int centerX = 320;
        int centerY = 180;
        float hudShakeX = 0.0f;
        float hudShakeY = 0.0f;
        if (this.m1Tension > 70.0f) {
            float intensity = (this.m1Tension - 70.0f) / 30.0f;
            hudShakeX = (this.random.nextFloat() - 0.5f) * 3.5f * intensity;
            hudShakeY = (this.random.nextFloat() - 0.5f) * 3.5f * intensity;
        }
        float cx = (float)centerX + hudShakeX;
        float cy = (float)centerY + hudShakeY;
        float pulse = (float)Math.sin((double)System.currentTimeMillis() * 0.005) * 0.05f + 0.95f;
        int circleColor = this.m1Tension > 70.0f ? 1441743940 : 856597993;
        this.drawCircleOutline(gui, cx, cy, 60.0f * pulse, circleColor, 1.5f);
        this.drawCircleOutline(gui, cx, cy, 40.0f, 0x15FFFFFF, 1.0f);
        this.drawCircleOutline(gui, cx, cy, 20.0f, 0x8FFFFFF, 1.0f);
        int arrowX = (int)((double)cx + Math.cos(this.m1CurrentAngle) * 20.0);
        int arrowY = (int)((double)cy + Math.sin(this.m1CurrentAngle) * 20.0);
        gui.fill((int)cx, (int)cy, arrowX, arrowY, 1712236009);
        this.drawCenteredScaledString(gui, "CURENT", arrowX, arrowY - 6, 0.35f, -1439121928);
        float playerX = mx - centerX;
        float playerY = my - centerY;
        float distPlayer = (float)Math.sqrt(playerX * playerX + playerY * playerY);
        if (distPlayer > 60.0f) {
            playerX = playerX / distPlayer * 60.0f;
            playerY = playerY / distPlayer * 60.0f;
        }
        boolean bl = inZone = (dx = playerX - this.m1FishX) * dx + (dy = playerY - this.m1FishY) * dy <= 256.0f;
        int ringColor = inZone ? -15681151 : (this.m1Tension > 70.0f ? -1096636 : -20448);
        this.drawCircleOutline(gui, cx + playerX, cy + playerY, 16.0f, ringColor, 1.5f);
        this.drawCircleOutline(gui, cx + playerX, cy + playerY, 17.5f, ringColor & 0xFFFFFF | 0x44000000, 1.0f);
        int fishDrawX = (int)(cx + this.m1FishX - 8.0f);
        int fishDrawY = (int)(cy + this.m1FishY - 8.0f);
        if (this.m1IsJumping) {
            gui.renderFakeItem(this.getFishStack(), fishDrawX, fishDrawY - 40);
            this.drawCenteredScaledString(gui, "\u26a1 SARITURA! \u26a1", centerX, centerY - 35, 0.75f, -1096636);
            this.drawCenteredScaledString(gui, "Coboara undita (mouse jos) & Elibereaza firul!", centerX, centerY - 25, 0.45f, -154449);
        } else {
            gui.renderFakeItem(this.getFishStack(), fishDrawX, fishDrawY);
        }
        int trackY = centerY - 50;
        int trackH = 100;
        int progDrawX = (int)((float)(centerX - 85) + hudShakeX);
        int progDrawY = (int)((float)trackY + hudShakeY);
        int progW = 6;
        gui.fill(progDrawX, progDrawY, progDrawX + progW, progDrawY + trackH, 570557975);
        this.renderThinBorder(gui, progDrawX, progDrawY, progW, trackH, 0x22FFFFFF);
        int fillH = (int)((float)trackH * (this.m1Progress / 100.0f));
        if (fillH > 0) {
            this.fillGradientVertical(gui, progDrawX + 1, progDrawY + trackH - fillH, progDrawX + progW - 1, progDrawY + trackH, -15681151, -16337196);
        }
        this.drawCenteredScaledString(gui, "OBOSEALA", progDrawX + 3, progDrawY - 8, 0.4f, -7035976);
        int tensDrawX = (int)((float)(centerX + 79) + hudShakeX);
        int tensDrawY = (int)((float)trackY + hudShakeY);
        int tensW = 6;
        gui.fill(tensDrawX, tensDrawY, tensDrawX + tensW, tensDrawY + trackH, 570557975);
        this.renderThinBorder(gui, tensDrawX, tensDrawY, tensW, trackH, 0x22FFFFFF);
        int tensH = (int)((float)trackH * (this.m1Tension / 100.0f));
        if (tensH > 0) {
            this.fillGradientVertical(gui, tensDrawX + 1, tensDrawY + trackH - tensH, tensDrawX + tensW - 1, tensDrawY + trackH, -1096636, -429290);
        }
        this.drawCenteredScaledString(gui, "TENSIUNE", tensDrawX + 3, tensDrawY - 8, 0.4f, -7035976);
        int dragDrawY = (int)((float)(centerY + 68) + hudShakeY);
        int dragDrawX = (int)((float)(centerX - 22) + hudShakeX);
        int dotColor = this.m1DragLevel >= 4 ? -1096636 : (this.m1DragLevel >= 3 ? -20448 : -15681151);
        for (int i = 0; i < 5; ++i) {
            int ledX = dragDrawX + i * 10;
            int color = i < this.m1DragLevel ? dotColor : 0x22FFFFFF;
            gui.fill(ledX, dragDrawY, ledX + 6, dragDrawY + 4, color);
            this.renderThinBorder(gui, ledX, dragDrawY, 6, 4, 0x33FFFFFF);
        }
        this.drawCenteredScaledString(gui, "FRANA", (int)((float)centerX + hudShakeX), dragDrawY - 6, 0.35f, -7035976);
        this.renderGuidePanel(gui, 455, 65, 175, 230, "Ghid Pescuit", "Control Fir & Tensiune", REEL_GUIDE_STEPS);
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (this.isGameOver) {
            return super.mouseClicked(mouseX, mouseY, button);
        }
        if (button == 0) {
            this.m1Pressed = true;
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0) {
            this.m1Pressed = false;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (!this.isGameOver) {
            if (delta > 0.0) {
                this.m1DragLevel = Math.min(5, this.m1DragLevel + 1);
                this.playUIActionSound((Holder<SoundEvent>)SoundEvents.UI_BUTTON_CLICK, 1.5f);
            } else if (delta < 0.0) {
                this.m1DragLevel = Math.max(1, this.m1DragLevel - 1);
                this.playUIActionSound((Holder<SoundEvent>)SoundEvents.UI_BUTTON_CLICK, 0.8f);
            }
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }
}
