package ro.solarstudios.flowcity.egk.ecase.client.gui.openscreen;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import ro.solarstudios.flowcity.egk.ecase.client.gui.openscreen.CrateAnimation;
import ro.solarstudios.flowcity.egk.ecase.client.gui.openscreen.CratesScreen;
import ro.solarstudios.flowcity.egk.ecase.core.Crate;
import ro.solarstudios.flowcity.egk.ecase.core.CrateReward;

public class RouletteAnimation
implements CrateAnimation {
    private final List<CrateReward> spinItems = new ArrayList<CrateReward>();
    private double currentOffset = 0.0;
    private double randomShift = 0.0;
    private int lastTickBoundary = 0;

    @Override
    public void start(CratesScreen screen, Crate crate, CrateReward winner, double randomShift) {
        this.spinItems.clear();
        this.currentOffset = 0.0;
        this.randomShift = randomShift;
        this.lastTickBoundary = 0;
        Random rand = new Random();
        List<CrateReward> pool = crate.getRewards();
        int i = 0;
        while (i < 60) {
            if (i == 45) {
                this.spinItems.add(winner);
            } else {
                this.spinItems.add(pool.get(rand.nextInt(pool.size())));
            }
            ++i;
        }
        return;
    }

    @Override
    public void tick(CratesScreen screen) {
        if (screen.isSpinning) {
            int tickIdx;
            long duration;
            long elapsed = System.currentTimeMillis() - screen.spinStartTime;
            float progress = (float)elapsed / (float)(duration = screen.getSpinDuration());
            if (progress > 1.0f) {
                progress = 1.0f;
            }
            int itemW = 38;
            int gap = 4;
            int itemTotal = itemW + gap;
            int winnerIdx = 45;
            double targetX = (double)(-(winnerIdx * itemTotal)) + this.randomShift;
            float eased = 1.0f - (float)Math.pow(1.0 - (double)progress, 4.0);
            this.currentOffset = (double)eased * targetX;
            if (progress >= 1.0f) {
                screen.isSpinning = false;
                screen.showWinnerModal = true;
                this.currentOffset = targetX;
                screen.playSound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0f);
            }
            if ((tickIdx = (int)(Math.abs(this.currentOffset) / (double)itemTotal)) > this.lastTickBoundary) {
                screen.playSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.get(), 1.6f);
                this.lastTickBoundary = tickIdx;
            }
        }
    }

    @Override
    public void render(GuiGraphics graphics, CratesScreen screen, int mouseX, int mouseY, float partialTicks, long elapsed, float progress) {
        int spinX = screen.guiX + 10;
        int spinY = screen.guiY + screen.guiHeight / 2 - 35;
        int spinW = screen.guiWidth - 20;
        int spinH = 54;
        graphics.fill(screen.guiX + 4, screen.guiY + 24, screen.guiX + screen.guiWidth - 4, screen.guiY + screen.guiHeight - 4, -805306368);
        graphics.fill(spinX, spinY, spinX + spinW, spinY + spinH, 0x50050508);
        screen.renderOutline(graphics, spinX, spinY, spinW, spinH, -13882059);
        int markerX = spinX + spinW / 2;
        if (!this.spinItems.isEmpty()) {
            int i;
            int itemW = 38;
            int itemH = 38;
            int gap = 4;
            int itemTotal = itemW + gap;
            int clipX1 = (int)((float)spinX * screen.scaleFactor);
            int clipY1 = (int)((float)spinY * screen.scaleFactor);
            int clipX2 = (int)((float)(spinX + spinW) * screen.scaleFactor);
            int clipY2 = (int)((float)(spinY + spinH) * screen.scaleFactor);
            graphics.enableScissor(clipX1, clipY1, clipX2, clipY2);
            int drawY = spinY + (spinH - itemH) / 2;
            int centerIdx = -1;
            double minDist = Double.MAX_VALUE;
            for (i = 0; i < this.spinItems.size(); ++i) {
                double cardCenterX = (double)(markerX + i * itemTotal) + this.currentOffset;
                double distance = Math.abs(cardCenterX - (double)markerX);
                if (!(distance < minDist)) continue;
                minDist = distance;
                centerIdx = i;
            }
            for (i = 0; i < this.spinItems.size(); ++i) {
                if (i == centerIdx) continue;
                this.drawCard(graphics, i, markerX, drawY, itemW, itemH, itemTotal, false, screen);
            }
            if (centerIdx != -1) {
                this.drawCard(graphics, centerIdx, markerX, drawY, itemW, itemH, itemTotal, true, screen);
            }
            graphics.disableScissor();
        }
        graphics.fill(markerX - 4, spinY - 2, markerX + 5, spinY - 1, -16711766);
        graphics.fill(markerX - 3, spinY - 1, markerX + 4, spinY, -16711766);
        graphics.fill(markerX - 2, spinY, markerX + 3, spinY + 1, -16711766);
        graphics.fill(markerX - 1, spinY + 1, markerX + 2, spinY + 2, -16711766);
        graphics.fill(markerX, spinY + 2, markerX + 1, spinY + 3, -16711766);
        graphics.fill(markerX - 4, spinY + spinH + 1, markerX + 5, spinY + spinH + 2, -16711766);
        graphics.fill(markerX - 3, spinY + spinH, markerX + 4, spinY + spinH + 1, -16711766);
        graphics.fill(markerX - 2, spinY + spinH - 1, markerX + 3, spinY + spinH, -16711766);
        graphics.fill(markerX - 1, spinY + spinH - 2, markerX + 2, spinY + spinH - 1, -16711766);
        graphics.fill(markerX, spinY + spinH - 3, markerX + 1, spinY + spinH - 2, -16711766);
    }

    private void drawCard(GuiGraphics graphics, int i, int markerX, int drawY, int itemW, int itemH, int itemTotal, boolean isCenter, CratesScreen screen) {
        CrateReward r = this.spinItems.get(i);
        double cardCenterX = (double)(markerX + i * itemTotal) + this.currentOffset;
        double cardX = cardCenterX - (double)itemW / 2.0;
        int drawX = (int)cardX;
        double distance = Math.abs(cardCenterX - (double)markerX);
        double zoom = 1.0;
        if (distance < (double)itemTotal) {
            double t = 1.0 - distance / (double)itemTotal;
            zoom = 1.0 + 0.3 * t;
        }
        graphics.pose().pushPose();
        graphics.pose().translate((double)drawX + (double)itemW / 2.0, (double)drawY + (double)itemH / 2.0, isCenter ? 20.0 : 10.0);
        graphics.pose().scale((float)zoom, (float)zoom, 1.0f);
        graphics.pose().translate((double)(-itemW) / 2.0, (double)(-itemH) / 2.0, isCenter ? -20.0 : -10.0);
        graphics.fill(0, 0, itemW, itemH, -15461350);
        screen.renderOutline(graphics, 0, 0, itemW, itemH, screen.getRarityColor(r.getRarity()));
        graphics.renderFakeItem(r.getItemStack(), itemW / 2 - 8, itemH / 2 - 8);
        graphics.pose().popPose();
    }
}
