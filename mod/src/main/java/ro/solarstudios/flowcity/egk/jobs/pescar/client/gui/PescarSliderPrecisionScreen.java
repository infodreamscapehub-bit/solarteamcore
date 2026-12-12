package ro.solarstudios.flowcity.egk.jobs.pescar.client.gui;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import ro.solarstudios.flowcity.egk.jobs.pescar.client.gui.PescarMinigameBaseScreen;
import org.lwjgl.glfw.GLFW;

public class PescarSliderPrecisionScreen
extends PescarMinigameBaseScreen {
    private float m2BobberPos = 50.0f;
    private float m2BobberVelocity = 0.0f;
    private float m2TargetPos = 50.0f;
    private float m2TargetTargetPos = 50.0f;
    private float m2TargetSpeed = 0.05f;
    private int m2TargetChangeCooldown = 0;
    private float m2Progress = 30.0f;
    private final float m2TargetHeight = 40.0f;
    private boolean m2Pressed = false;
    private static final List<PescarMinigameBaseScreen.GuideStep> SLIDER_GUIDE_STEPS = List.of(new PescarMinigameBaseScreen.GuideStep("SPACE / CLICK", -15817239, "Apasa sau tine apasat pentru a ridica pluta in sus."), new PescarMinigameBaseScreen.GuideStep("ELIBEREAZA", -20448, "Elibereaza tasta sau click-ul pentru a lasa pluta sa coboare lin."), new PescarMinigameBaseScreen.GuideStep("ZONA VERDE", -15681151, "Mentine pluta in dreptul pestelui (zona verde marita) pentru a umple bara."), new PescarMinigameBaseScreen.GuideStep("PROGRES", -13058568, "Bara se umple rapid si nu scade cand pluta iese temporar din zona."));

    public PescarSliderPrecisionScreen(String itemId, int count) {
        super((Component)Component.literal((String)"Slider Precizie"), itemId, count);
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.isGameOver) {
            this.tickFloatBalancing();
        }
    }

    private void tickFloatBalancing() {
        boolean inZone;
        --this.m2TargetChangeCooldown;
        if (this.m2TargetChangeCooldown <= 0) {
            this.m2TargetTargetPos = 15.0f + this.random.nextFloat() * 70.0f;
            this.m2TargetChangeCooldown = 25 + this.random.nextInt(35);
            this.m2TargetSpeed = 0.04f + this.random.nextFloat() * 0.07f;
        }
        this.m2TargetPos += (this.m2TargetTargetPos - this.m2TargetPos) * this.m2TargetSpeed;
        boolean inputActive = this.m2Pressed || GLFW.glfwGetKey((long)Minecraft.getInstance().getWindow().getWindow(), (int)32) == 1;
        float gravity = 0.28f;
        float lift = -0.42f;
        this.m2BobberVelocity = inputActive ? (this.m2BobberVelocity += lift) : (this.m2BobberVelocity += gravity);
        this.m2BobberVelocity = Math.max(-3.5f, Math.min(3.5f, this.m2BobberVelocity));
        this.m2BobberPos += this.m2BobberVelocity;
        if (this.m2BobberPos < 0.0f) {
            this.m2BobberPos = 0.0f;
            this.m2BobberVelocity = 0.0f;
        } else if (this.m2BobberPos > 100.0f) {
            this.m2BobberPos = 100.0f;
            this.m2BobberVelocity = 0.0f;
        }
        float halfH = 20.0f;
        boolean bl = inZone = this.m2BobberPos >= this.m2TargetPos - halfH && this.m2BobberPos <= this.m2TargetPos + halfH;
        if (inZone) {
            this.m2Progress += 1.2f;
            if (this.random.nextInt(15) == 0) {
                this.playUIActionSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.6f);
            }
        }
        this.m2Progress = Math.max(0.0f, Math.min(100.0f, this.m2Progress));
        if (this.m2Progress >= 100.0f) {
            this.completeGame(true);
        } else if (this.m2Progress <= 0.0f) {
            this.completeGame(false);
        }
    }

    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        float scaleX = (float)this.width / 640.0f;
        float scaleY = (float)this.height / 360.0f;
        guiGraphics.pose().pushPose();
        guiGraphics.pose().scale(scaleX, scaleY, 1.0f);
        if (this.isGameOver) {
            this.renderStatusOverlay(guiGraphics);
        } else {
            this.renderFloatBalancing(guiGraphics);
        }
        guiGraphics.pose().popPose();
        super.render(guiGraphics, mouseX, mouseY, partialTick);
    }

    private void renderFloatBalancing(GuiGraphics gui) {
        int centerX = 320;
        int centerY = 180;
        int trackW = 8;
        int trackH = 120;
        int trackX = centerX - trackW / 2;
        int trackY = centerY - trackH / 2;
        this.fillGradientVertical(gui, trackX, trackY, trackX + trackW, trackY + trackH, 285652692, 856597993);
        this.renderThinBorder(gui, trackX, trackY, trackW, trackH, 0x18FFFFFF);
        for (int i = 0; i < 4; ++i) {
            long t = System.currentTimeMillis() + (long)(i * 600);
            int bubbleY = trackY + trackH - (int)(t / 7L % (long)trackH);
            int bubbleX = trackX + 1 + (int)(t / 15L % (long)(trackW - 2));
            gui.fill(bubbleX, bubbleY, bubbleX + 1, bubbleY + 1, 0x66FFFFFF);
        }
        int targetH = (int)(0.4f * (float)trackH);
        int targetY = trackY + (int)(this.m2TargetPos / 100.0f * (float)trackH) - targetH / 2;
        int alphaGreen = (int)(63.0 + 26.0 * Math.sin((double)System.currentTimeMillis() * 0.007));
        int greenColor = alphaGreen << 24 | 0x10B981;
        gui.fill(trackX + 1, targetY, trackX + trackW - 1, targetY + targetH, greenColor);
        this.renderThinBorder(gui, trackX, targetY, trackW, targetH, -1439378535);
        int bobberY = trackY + (int)(this.m2BobberPos / 100.0f * (float)trackH) - 8;
        gui.renderFakeItem(this.getFishStack(), trackX - 4, bobberY);
        int progW = 80;
        int progH = 3;
        int progX = centerX - progW / 2;
        int progY = centerY + trackH / 2 + 15;
        gui.fill(progX, progY, progX + progW, progY + progH, 570557975);
        this.renderThinBorder(gui, progX, progY, progW, progH, 0x22FFFFFF);
        int fillW = (int)((float)progW * (this.m2Progress / 100.0f));
        if (fillW > 0) {
            this.fillGradientVertical(gui, progX + 1, progY + 1, progX + fillW - 1, progY + progH - 1, -15681151, -16337196);
        }
        this.renderGuidePanel(gui, 455, 65, 175, 230, "Ghid Pescuit", "Echilibrare Pluta", SLIDER_GUIDE_STEPS);
    }

    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.isGameOver) {
            return super.keyPressed(keyCode, scanCode, modifiers);
        }
        if (keyCode == 32) {
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (this.isGameOver) {
            return super.mouseClicked(mouseX, mouseY, button);
        }
        if (button == 0) {
            this.m2Pressed = true;
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0) {
            this.m2Pressed = false;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }
}
