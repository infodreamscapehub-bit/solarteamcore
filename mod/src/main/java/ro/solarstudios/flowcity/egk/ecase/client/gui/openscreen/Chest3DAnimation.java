package ro.solarstudios.flowcity.egk.ecase.client.gui.openscreen;

import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import ro.solarstudios.flowcity.egk.ecase.client.gui.openscreen.CrateAnimation;
import ro.solarstudios.flowcity.egk.ecase.client.gui.openscreen.CratesScreen;
import ro.solarstudios.flowcity.egk.ecase.core.Crate;
import ro.solarstudios.flowcity.egk.ecase.core.CrateReward;
import ro.solarstudios.flowcity.egk.ecase.core.block.ModBlocks;

public class Chest3DAnimation
implements CrateAnimation {
    private float flashOpacity = 0.0f;
    private final List<GuiParticle> guiParticles = new ArrayList<GuiParticle>();
    private boolean triggerImpact = false;

    @Override
    public void start(CratesScreen screen, Crate crate, CrateReward winner, double randomShift) {
        this.flashOpacity = 0.0f;
        this.guiParticles.clear();
        this.triggerImpact = false;
    }

    @Override
    public void tick(CratesScreen screen) {
        if (screen.isSpinning) {
            long elapsed = System.currentTimeMillis() - screen.spinStartTime;
            long duration = screen.getSpinDuration();
            float progress = (float)elapsed / (float)duration;
            float elapsedSeconds = (float)elapsed / 1000.0f;
            float shakePhaseEnd = 1.5f;
            if (elapsedSeconds < shakePhaseEnd && elapsed % 180L < 20L) {
                screen.playSound(SoundEvents.CHEST_LOCKED, 1.2f + elapsedSeconds / shakePhaseEnd * 0.4f);
            }
            if (elapsedSeconds >= shakePhaseEnd && !this.triggerImpact) {
                this.triggerImpact = true;
                this.flashOpacity = 0.7f;
                screen.playSound(SoundEvents.CHEST_OPEN, 1.0f);
                screen.playSound(SoundEvents.PLAYER_LEVELUP, 0.8f);
                int centerX = screen.guiX + screen.guiWidth / 2;
                int centerY = screen.guiY + screen.guiHeight / 2;
                int color = screen.winningReward != null ? screen.getRarityColor(screen.winningReward.getRarity()) : -16711766;
                Random rand = new Random();
                for (int i = 0; i < 35; ++i) {
                    double angle = rand.nextDouble() * 2.0 * Math.PI;
                    double speed = 1.5 + rand.nextDouble() * 3.5;
                    double dx = Math.cos(angle) * speed;
                    double dy = Math.sin(angle) * speed - 1.0;
                    this.guiParticles.add(new GuiParticle(centerX, centerY, dx, dy, color, 20 + rand.nextInt(15)));
                }
            }
            if (progress >= 1.0f) {
                screen.isSpinning = false;
                screen.showWinnerModal = true;
                screen.playSound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0f);
            }
        }
        this.guiParticles.removeIf(p -> {
            p.tick();
            return p.isDead();
        });
    }

    @Override
    public void render(GuiGraphics graphics, CratesScreen screen, int mouseX, int mouseY, float partialTicks, long elapsed, float progress) {
        float bob;
        int centerX = screen.guiX + screen.guiWidth / 2;
        int centerY = screen.guiY + screen.guiHeight / 2;
        graphics.fill(screen.guiX + 4, screen.guiY + 24, screen.guiX + screen.guiWidth - 4, screen.guiY + screen.guiHeight - 4, -805306368);
        float shakePhaseEnd = 1.5f;
        float elapsedSeconds = (float)elapsed / 1000.0f;
        float shakeX = 0.0f;
        float shakeY = 0.0f;
        if (elapsedSeconds < shakePhaseEnd) {
            float intensity = elapsedSeconds / shakePhaseEnd;
            shakeX = (float)Math.sin(elapsedSeconds * 60.0f) * 2.5f * intensity;
            shakeY = (float)Math.cos(elapsedSeconds * 55.0f) * 1.5f * intensity;
        }
        float itemOffsetProgress = 0.0f;
        if (elapsedSeconds >= shakePhaseEnd && (itemOffsetProgress = (elapsedSeconds - shakePhaseEnd) / 2.0f) > 1.0f) {
            itemOffsetProgress = 1.0f;
        }
        float floatY = -45.0f * itemOffsetProgress;
        float f = bob = elapsedSeconds >= shakePhaseEnd ? (float)Math.sin((double)System.currentTimeMillis() / 200.0) * 3.0f : 0.0f;
        if (elapsedSeconds >= shakePhaseEnd && screen.winningReward != null) {
            graphics.pose().pushPose();
            graphics.pose().translate((float)centerX, (float)centerY + floatY + bob, 50.0f);
            int glowColor = screen.getRarityColor(screen.winningReward.getRarity());
            this.drawGlowAura(graphics, glowColor);
            graphics.pose().popPose();
        }
        if (elapsedSeconds < shakePhaseEnd) {
            graphics.pose().pushPose();
            float crateScale = 3.0f;
            graphics.pose().translate((float)centerX + shakeX, (float)(centerY + 10) + shakeY, 150.0f);
            graphics.pose().scale(crateScale, crateScale, 1.0f);
            graphics.pose().translate(-8.0f, -8.0f, 0.0f);
            graphics.renderFakeItem(new ItemStack((ItemLike)ModBlocks.CRATE_BLOCK_ITEM.get()), 0, 0);
            graphics.pose().popPose();
        }
        if (elapsedSeconds >= shakePhaseEnd && screen.winningReward != null) {
            float easeScale = 1.0f;
            if (itemOffsetProgress < 1.0f) {
                float t = itemOffsetProgress;
                float c1 = 1.70158f;
                float c3 = c1 + 1.0f;
                easeScale = 1.0f + c3 * (float)Math.pow(t - 1.0f, 3.0) + c1 * (float)Math.pow(t - 1.0f, 2.0);
            }
            float itemScale = easeScale * 2.8f;
            graphics.pose().pushPose();
            graphics.pose().translate((float)centerX, (float)centerY + floatY + bob, 200.0f);
            graphics.pose().scale(itemScale, itemScale, 1.0f);
            float tilt = (float)Math.sin((double)System.currentTimeMillis() / 400.0) * 8.0f;
            graphics.pose().mulPose(Axis.ZP.rotationDegrees(tilt));
            graphics.pose().translate(-8.0f, -8.0f, 0.0f);
            graphics.renderFakeItem(screen.winningReward.getItemStack(), 0, 0);
            graphics.pose().popPose();
            String rewardName = screen.winningReward.getItemStack().getHoverName().getString();
            int nameColor = screen.getRarityColor(screen.winningReward.getRarity());
            int tw = screen.getFont().width(rewardName);
            graphics.drawString(screen.getFont(), rewardName, centerX - tw / 2, centerY + 28, nameColor, true);
        }
        this.renderParticles(graphics);
        if (this.flashOpacity > 0.001f) {
            int alpha = (int)(this.flashOpacity * 255.0f);
            int flashColor = alpha << 24 | 0xFFFFFF;
            graphics.fill(screen.guiX + 2, screen.guiY + 2, screen.guiX + screen.guiWidth - 2, screen.guiY + screen.guiHeight - 2, flashColor);
            this.flashOpacity *= 0.85f;
        }
    }

    private void drawGlowAura(GuiGraphics graphics, int color) {
        int r = color >> 16 & 0xFF;
        int g = color >> 8 & 0xFF;
        int b = color & 0xFF;
        int i = 0;
        while (i < 6) {
            int size = 20 + i * 10;
            int alpha = 35 - i * 5;
            int argb = alpha << 24 | r << 16 | g << 8 | b;
            graphics.fill(-size / 2, -size / 2, size / 2, size / 2, argb);
            ++i;
        }
        return;
    }

    private void renderParticles(GuiGraphics graphics) {
        Iterator<GuiParticle> iterator = this.guiParticles.iterator();
        while (iterator.hasNext()) {
            GuiParticle p = iterator.next();
            float alpha = 1.0f - (float)p.age / (float)p.maxAge;
            int alphaBits = (int)(alpha * 255.0f) << 24;
            int baseCol = p.color & 0xFFFFFF;
            int finalCol = alphaBits | baseCol;
            int size = Math.max(1, (int)(p.scale * (1.0f - 0.5f * ((float)p.age / (float)p.maxAge))));
            graphics.fill((int)p.x, (int)p.y, (int)p.x + size, (int)p.y + size, finalCol);
        }
        return;
    }

    private static class GuiParticle {
        double x;
        double y;
        double dx;
        double dy;
        int color;
        int age;
        int maxAge;
        float scale;

        public GuiParticle(double x, double y, double dx, double dy, int color, int maxAge) {
            this.x = x;
            this.y = y;
            this.dx = dx;
            this.dy = dy;
            this.color = color;
            this.maxAge = maxAge;
            this.age = 0;
            this.scale = 1.0f + new Random().nextFloat() * 1.5f;
        }

        public void tick() {
            this.x += this.dx;
            this.y += this.dy;
            this.dy += 0.15;
            this.dx *= 0.98;
            ++this.age;
        }

        public boolean isDead() {
            return this.age >= this.maxAge;
        }
    }
}
