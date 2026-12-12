package ro.solarstudios.flowcity.egk.jobs.pescar.client.gui;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import ro.solarstudios.flowcity.egk.jobs.pescar.client.gui.PescarMinigameBaseScreen;

public class PescarTimingCircleScreen
extends PescarMinigameBaseScreen {
    private float m3RingSize = 150.0f;
    private final int[] m3Hits = new int[3];
    private int m3CurrentIndex = 0;
    private boolean m3TugPhase = false;
    private int m3TugCount = 0;
    private int m3TugDirection = 0;
    private int m3TugTimer = 100;
    private boolean m3Dragging = false;
    private float m3DragStartX = -999.0f;
    private float m3ElementOffsetX = 0.0f;
    private static final List<PescarMinigameBaseScreen.GuideStep> TIMING_GUIDE_STEPS = List.of(new PescarMinigameBaseScreen.GuideStep("SPACE / CLICK", -15817239, "Apasa tasta SPACE sau CLICK cand inelul dinamic atinge cercul verde."), new PescarMinigameBaseScreen.GuideStep("ZONA TINTA", -15681151, "Inelul devine alb stralucitor cand se afla in interiorul zonei corecte."), new PescarMinigameBaseScreen.GuideStep("OBIECTIV", -20448, "Reuseste 2 din cele 3 incercari pentru a trece la etapa de smucire."));
    private static final List<PescarMinigameBaseScreen.GuideStep> TUG_GUIDE_STEPS = List.of(new PescarMinigameBaseScreen.GuideStep("CLICK & TRAGE", -15817239, "Tine apasat click stanga pe peste si trage rapid mouse-ul in directia indicata."), new PescarMinigameBaseScreen.GuideStep("DIRECTIE", -1096636, "Urmareste sagetile de pe ecran (STANGA sau DREAPTA)."), new PescarMinigameBaseScreen.GuideStep("OBIECTIV", -15681151, "Finalizeaza cele 2 smuciri inainte ca timpul limita sa expire."));

    public PescarTimingCircleScreen(String itemId, int count) {
        super((Component)Component.literal((String)"Inel Acuratete"), itemId, count);
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.isGameOver) {
            this.tickTimingCircle();
        }
    }

    private void tickTimingCircle() {
        if (this.m3TugPhase) {
            --this.m3TugTimer;
            if (this.m3TugTimer <= 0) {
                this.completeGame(false);
                return;
            }
            if (this.m3Dragging && this.m3DragStartX != -999.0f) {
                double mouseX = Minecraft.getInstance().mouseHandler.xpos();
                float scaleX = (float)this.width / 640.0f;
                float virtualMouseX = (float)(mouseX / ((double)scaleX * Minecraft.getInstance().getWindow().getGuiScale()));
                float deltaX = virtualMouseX - this.m3DragStartX;
                this.m3ElementOffsetX = Math.max(-30.0f, Math.min(30.0f, deltaX));
                boolean hit = false;
                if (this.m3TugDirection == -1 && deltaX < -16.0f) {
                    hit = true;
                } else if (this.m3TugDirection == 1 && deltaX > 16.0f) {
                    hit = true;
                }
                if (hit) {
                    ++this.m3TugCount;
                    this.m3TugDirection = -this.m3TugDirection;
                    this.m3Dragging = false;
                    this.m3DragStartX = -999.0f;
                    this.m3ElementOffsetX = 0.0f;
                    this.m3TugTimer = Math.min(100, this.m3TugTimer + 25);
                    this.playUIActionSound(SoundEvents.FISHING_BOBBER_SPLASH, 1.4f);
                }
            } else {
                this.m3ElementOffsetX *= 0.7f;
            }
            if (this.m3TugCount >= 2) {
                this.completeGame(true);
            }
        } else {
            this.m3RingSize -= 2.0f;
            if (this.m3RingSize < 30.0f) {
                this.recordTimingHit(false);
                this.m3RingSize = 150.0f;
            }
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
            this.renderTimingCircle(guiGraphics);
        }
        guiGraphics.pose().popPose();
        super.render(guiGraphics, mouseX, mouseY, partialTick);
    }

    private void renderTimingCircle(GuiGraphics gui) {
        int stage = 0;
        int circleX = 320;
        int circleY = 180;
        if (this.m3TugPhase) {
            String directionText;
            int shakeX = this.m3TugTimer % 2 == 0 ? this.random.nextInt(3) - 1 : 0;
            int shakeY = this.m3TugTimer % 2 != 0 ? this.random.nextInt(3) - 1 : 0;
            int cx = circleX + shakeX;
            int cy = circleY + shakeY;
            long time = System.currentTimeMillis();
            if (this.m3TugDirection == -1) {
                stage = (int)(time / 150L % 3L);
                directionText = "\u25c0".repeat(stage + 1) + " TRAGE STANGA " + "\u25c0".repeat(stage + 1);
            } else {
                stage = (int)(time / 150L % 3L);
                directionText = "\u25b6".repeat(stage + 1) + " TRAGE DREAPTA " + "\u25b6".repeat(stage + 1);
            }
            int directionColor = this.m3TugDirection == -1 ? -16337196 : -1096636;
            this.drawCenteredScaledString(gui, directionText, cx, cy - 25, 0.85f, directionColor);
            if (Math.abs(this.m3ElementOffsetX) > 1.0f) {
                int x1 = cx;
                int x2 = cx + (int)this.m3ElementOffsetX;
                if (x1 > x2) {
                    int temp = x1;
                    x1 = x2;
                    x2 = temp;
                }
                float pct = Math.abs(this.m3ElementOffsetX) / 30.0f;
                int r = (int)(14.0f + 225.0f * pct);
                int g = (int)(165.0f - 97.0f * pct);
                int b = (int)(233.0f - 165.0f * pct);
                int dynamicColor = 0xAA000000 | r << 16 | g << 8 | b;
                gui.fill(x1, cy - 1, x2, cy + 1, dynamicColor);
            }
            this.drawCircleOutline(gui, cx, cy, 4.0f, 1712372097, 1.0f);
            int elementX = cx + (int)this.m3ElementOffsetX;
            int ringColor = this.m3Dragging ? -15681151 : -15817239;
            this.drawCircleOutline(gui, elementX, cy, 12.0f, ringColor, 2.5f);
            gui.renderFakeItem(this.getFishStack(), elementX - 8, cy - 8);
            int dotSize = 6;
            int gap = 8;
            int targetTugs = 2;
            int startX = cx - (targetTugs * dotSize + (targetTugs - 1) * gap) / 2;
            int dotY = cy + 16;
            for (int i = 0; i < targetTugs; ++i) {
                int dx = startX + i * (dotSize + gap);
                int color = i < this.m3TugCount ? -15681151 : 0x22FFFFFF;
                gui.fill(dx, dotY, dx + dotSize, dotY + dotSize, color);
                this.renderThinBorder(gui, dx, dotY, dotSize, dotSize, i < this.m3TugCount ? -1439378535 : 0x22FFFFFF);
            }
            int timerBarW = 100;
            int timerBarH = 3;
            int timerBarX = cx - timerBarW / 2;
            int timerBarY = cy + 30;
            gui.fill(timerBarX, timerBarY, timerBarX + timerBarW, timerBarY + timerBarH, 570557975);
            this.renderThinBorder(gui, timerBarX, timerBarY, timerBarW, timerBarH, 0x18FFFFFF);
            int fillW = (int)((float)timerBarW * ((float)this.m3TugTimer / 100.0f));
            if (fillW > 0) {
                gui.fill(timerBarX + 1, timerBarY + 1, timerBarX + fillW - 1, timerBarY + timerBarH - 1, -1096636);
            }
            this.drawCenteredScaledString(gui, "TIMP LIMITA", cx, timerBarY + 8, 0.35f, -7035976);
            this.renderGuidePanel(gui, 455, 65, 175, 230, "Ghid Pescuit", "Smucire Fir", TUG_GUIDE_STEPS);
        } else {
            float rTinta = 30.0f;
            for (float rOffset = -3.0f; rOffset <= 3.0f; rOffset += 0.5f) {
                this.drawCircleOutline(gui, circleX, circleY, rTinta + rOffset, -586106495, 1.0f);
            }
            if (this.m3RingSize > 30.0f) {
                boolean inTargetZone = this.m3RingSize >= 50.0f && this.m3RingSize <= 70.0f;
                int ringColor = inTargetZone ? -1 : -15817239;
                this.drawCircleOutline(gui, circleX, circleY, this.m3RingSize / 2.0f, ringColor, 1.5f);
                this.drawCircleOutline(gui, circleX, circleY, this.m3RingSize / 2.0f, ringColor & 0xFFFFFF | 0x44000000, 3.5f);
            }
            int dotSize = 4;
            int gap = 4;
            int startX = circleX - (3 * dotSize + 2 * gap) / 2;
            int dotY = circleY + 38;
            for (int i = 0; i < 3; ++i) {
                int dx = startX + i * (dotSize + gap);
                int color = 1435804600;
                if (this.m3Hits[i] == 1) {
                    color = -15681151;
                }
                if (this.m3Hits[i] == 2) {
                    color = -770210;
                }
                gui.fill(dx, dotY, dx + dotSize, dotY + dotSize, color);
                this.renderThinBorder(gui, dx, dotY, dotSize, dotSize, 0x33FFFFFF);
            }
            this.renderGuidePanel(gui, 455, 65, 175, 230, "Ghid Pescuit", "Sincronizare Inel", TIMING_GUIDE_STEPS);
        }
    }

    private void recordTimingHit(boolean success) {
        this.m3Hits[this.m3CurrentIndex] = success ? 1 : 2;
        ++this.m3CurrentIndex;
        if (success) {
            this.playUIActionSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.2f);
        } else {
            this.playUIActionSound(SoundEvents.ANVIL_LAND, 1.5f);
        }
        if (this.m3CurrentIndex >= 3) {
            int successCount = 0;
            for (int h : this.m3Hits) {
                if (h != 1) continue;
                ++successCount;
            }
            if (successCount >= 2) {
                this.m3TugPhase = true;
                this.m3TugCount = 0;
                this.m3TugDirection = this.random.nextBoolean() ? -1 : 1;
                this.m3TugTimer = 100;
                this.m3Dragging = false;
                this.m3DragStartX = -999.0f;
                this.m3ElementOffsetX = 0.0f;
                this.playUIActionSound(SoundEvents.FISHING_BOBBER_THROW, 1.2f);
            } else {
                this.completeGame(false);
            }
        }
    }

    private void evaluateTimingCircleHit() {
        if (this.m3TugPhase) {
            return;
        }
        boolean success = this.m3RingSize >= 50.0f && this.m3RingSize <= 70.0f;
        this.recordTimingHit(success);
        this.m3RingSize = 150.0f;
    }

    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.isGameOver) {
            return super.keyPressed(keyCode, scanCode, modifiers);
        }
        if (keyCode == 32) {
            this.evaluateTimingCircleHit();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (this.isGameOver) {
            return super.mouseClicked(mouseX, mouseY, button);
        }
        float scaleX = (float)this.width / 640.0f;
        float scaleY = (float)this.height / 360.0f;
        int mX = (int)(mouseX / (double)scaleX);
        int mY = (int)(mouseY / (double)scaleY);
        if (button == 0) {
            if (this.m3TugPhase) {
                int elementX = 320 + (int)this.m3ElementOffsetX;
                double distSq = (mX - elementX) * (mX - elementX) + (mY - 180) * (mY - 180);
                if (distSq <= 1296.0) {
                    this.m3Dragging = true;
                    double mxRaw = Minecraft.getInstance().mouseHandler.xpos();
                    this.m3DragStartX = (float)(mxRaw / ((double)scaleX * Minecraft.getInstance().getWindow().getGuiScale()));
                    return true;
                }
                return true;
            }
            int circleX = 320;
            int circleY = 180;
            double distSq = (mX - circleX) * (mX - circleX) + (mY - circleY) * (mY - circleY);
            if (distSq <= 3600.0) {
                this.evaluateTimingCircleHit();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0 && this.m3TugPhase) {
            this.m3Dragging = false;
            this.m3DragStartX = -999.0f;
            this.m3ElementOffsetX = 0.0f;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }
}
