package ro.solarstudios.flowcity.egk.ecase.client.gui.openscreen;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import ro.solarstudios.flowcity.egk.ecase.client.gui.openscreen.CrateAnimation;
import ro.solarstudios.flowcity.egk.ecase.client.gui.openscreen.CratesScreen;
import ro.solarstudios.flowcity.egk.ecase.core.Crate;
import ro.solarstudios.flowcity.egk.ecase.core.CrateManager;
import ro.solarstudios.flowcity.egk.ecase.core.CrateReward;

public class RadialSpinAnimation
implements CrateAnimation {
    private final List<CrateReward> wheelItems = new ArrayList<CrateReward>();
    private double currentRotation = 0.0;
    private double targetRotation = 0.0;
    private double randomShift = 0.0;
    private int lastTickBoundary = 0;
    private int winnerIdx = 0;

    @Override
    public void start(CratesScreen screen, Crate crate, CrateReward winner, double randomShift) {
        this.wheelItems.clear();
        this.currentRotation = 0.0;
        this.randomShift = randomShift;
        this.lastTickBoundary = 0;
        Random rand = new Random();
        List<CrateReward> pool = crate.getRewards();
        this.winnerIdx = rand.nextInt(10);
        int i = 0;
        while (true) {
            if (i >= 10) {
                this.targetRotation = 1260.0 - (double)this.winnerIdx * 36.0 + randomShift * 0.5;
                screen.playSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.get(), 1.0f);
                return;
            }
            if (i == this.winnerIdx) {
                this.wheelItems.add(winner);
            } else {
                CrateReward r = CrateManager.rollReward(crate);
                this.wheelItems.add(r != null ? r : winner);
            }
            ++i;
        }
    }

    @Override
    public void tick(CratesScreen screen) {
        if (screen.isSpinning) {
            int tickIdx;
            long duration;
            double oldRotation = this.currentRotation;
            long elapsed = System.currentTimeMillis() - screen.spinStartTime;
            float progress = (float)elapsed / (float)(duration = screen.getSpinDuration());
            if (progress > 1.0f) {
                progress = 1.0f;
            }
            float eased = 1.0f - (float)Math.pow(1.0 - (double)progress, 4.0);
            this.currentRotation = (double)eased * this.targetRotation;
            for (int i = 0; i < 10; ++i) {
                CrateReward newReward;
                int oldRev;
                int newRev;
                if (i == this.winnerIdx || (newRev = (int)((this.currentRotation + (double)i * 36.0) / 360.0)) <= (oldRev = (int)((oldRotation + (double)i * 36.0) / 360.0)) || (newReward = CrateManager.rollReward(screen.activeCrate)) == null) continue;
                this.wheelItems.set(i, newReward);
            }
            if (progress >= 1.0f) {
                screen.isSpinning = false;
                screen.showWinnerModal = true;
                this.currentRotation = this.targetRotation;
                screen.playSound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0f);
            }
            if ((tickIdx = (int)((this.currentRotation + 18.0) / 36.0)) > this.lastTickBoundary) {
                screen.playSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.get(), 1.4f);
                this.lastTickBoundary = tickIdx;
            }
        }
    }

    @Override
    public void render(GuiGraphics graphics, CratesScreen screen, int mouseX, int mouseY, float partialTicks, long elapsed, float progress) {
        int centerX = screen.guiX + screen.guiWidth / 2;
        int centerY = screen.guiY + screen.guiHeight / 2 - 10;
        graphics.fill(screen.guiX + 4, screen.guiY + 24, screen.guiX + screen.guiWidth - 4, screen.guiY + screen.guiHeight - 4, -805306368);
        int rx = 76;
        int ry = 42;
        double time = (double)System.currentTimeMillis() / 1000.0;
        int rarityColor = screen.winningReward != null ? screen.getRarityColor(screen.winningReward.getRarity()) : -16711766;
        int r = rarityColor >> 16 & 0xFF;
        int g = rarityColor >> 8 & 0xFF;
        int b = rarityColor & 0xFF;
        for (int angleDeg = 0; angleDeg < 360; angleDeg += 12) {
            double rad = Math.toRadians((double)angleDeg + this.currentRotation);
            int px = centerX + (int)((double)rx * Math.sin(rad));
            int py = centerY - (int)((double)ry * Math.cos(rad));
            float factor = (float)((Math.cos(rad) + 1.0) / 2.0);
            int alpha = (int)(30.0f + 100.0f * factor);
            int color = alpha << 24 | r << 16 | g << 8 | b;
            graphics.fill(px - 1, py - 1, px + 2, py + 2, color);
        }
        ArrayList<Integer> sortedIndices = new ArrayList<Integer>();
        for (int i = 0; i < 10; ++i) {
            sortedIndices.add(i);
        }
        sortedIndices.sort((a, b_idx) -> {
            double radA = Math.toRadians(this.currentRotation + (double)a.intValue() * 36.0);
            double radB = Math.toRadians(this.currentRotation + (double)b_idx.intValue() * 36.0);
            return Double.compare(Math.cos(radB), Math.cos(radA));
        });
        Iterator i = sortedIndices.iterator();
        while (i.hasNext()) {
            int idx = (Integer)i.next();
            CrateReward reward = this.wheelItems.get(idx);
            double rad = Math.toRadians(this.currentRotation + (double)idx * 36.0);
            int cardX = centerX + (int)((double)rx * Math.sin(rad));
            int cardY = centerY - (int)((double)ry * Math.cos(rad));
            float factor = (float)((Math.cos(rad) + 1.0) / 2.0);
            float scale = 0.7f + 0.6f * (1.0f - factor);
            float alpha = 0.4f + 0.6f * (1.0f - factor);
            float zOffset = 100.0f + (1.0f - factor) * 30.0f;
            this.drawSlotCard(graphics, reward, cardX, cardY, scale, alpha, zOffset, screen);
        }
        int pointerX = centerX;
        int pointerY = centerY + ry + 22;
        float pulse = (float)(Math.sin(time * 6.0) + 1.0) / 2.0f;
        int pointerCol = 0xFF000000 | r << 16 | g << 8 | b;
        if (pulse > 0.5f) {
            pointerCol = -1;
        }
        graphics.fill(pointerX - 4, pointerY + 3, pointerX + 5, pointerY + 4, pointerCol);
        graphics.fill(pointerX - 3, pointerY + 2, pointerX + 4, pointerY + 3, pointerCol);
        graphics.fill(pointerX - 2, pointerY + 1, pointerX + 3, pointerY + 2, pointerCol);
        graphics.fill(pointerX - 1, pointerY, pointerX + 2, pointerY + 1, pointerCol);
        graphics.fill(pointerX, pointerY - 1, pointerX + 1, pointerY, pointerCol);
    }

    private void drawSlotCard(GuiGraphics graphics, CrateReward reward, int x, int y, float scale, float alpha, float zOffset, CratesScreen screen) {
        int cardW = 28;
        int cardH = 28;
        graphics.pose().pushPose();
        graphics.pose().translate((float)x, (float)y, zOffset);
        graphics.pose().scale(scale, scale, 1.0f);
        graphics.pose().translate((double)(-cardW) / 2.0, (double)(-cardH) / 2.0, 0.0);
        int alphaInt = (int)(alpha * 255.0f);
        int alphaBits = alphaInt << 24;
        int borderCol = alphaBits | screen.getRarityColor(reward.getRarity()) & 0xFFFFFF;
        int bgCol = alphaBits | 0x14141A;
        graphics.fill(0, 0, cardW, cardH, bgCol);
        screen.renderOutline(graphics, 0, 0, cardW, cardH, borderCol);
        graphics.pose().pushPose();
        graphics.pose().translate((double)cardW / 2.0, (double)cardH / 2.0, 5.0);
        graphics.pose().scale(0.85f, 0.85f, 1.0f);
        graphics.pose().translate(-8.0f, -8.0f, 0.0f);
        graphics.renderFakeItem(reward.getItemStack(), 0, 0);
        graphics.pose().popPose();
        graphics.pose().popPose();
    }
}
