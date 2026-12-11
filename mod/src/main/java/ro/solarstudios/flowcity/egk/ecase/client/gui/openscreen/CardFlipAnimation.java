package ro.solarstudios.flowcity.egk.ecase.client.gui.openscreen;

import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import ro.solarstudios.flowcity.egk.ecase.client.gui.openscreen.CrateAnimation;
import ro.solarstudios.flowcity.egk.ecase.client.gui.openscreen.CratesScreen;
import ro.solarstudios.flowcity.egk.ecase.core.Crate;
import ro.solarstudios.flowcity.egk.ecase.core.CrateReward;

public class CardFlipAnimation
implements CrateAnimation {
    private final List<FannedCard> cards = new ArrayList<FannedCard>();
    private FannedCard selectedCard = null;
    private long revealStartTime = 0L;
    private String animState = "DEALING";
    private long stateStartTime = 0L;
    private float flashOpacity = 0.0f;
    private final List<GuiParticle> guiParticles = new ArrayList<GuiParticle>();
    private boolean triggerImpact = false;
    private boolean triggerOthers = false;

    @Override
    public void start(CratesScreen screen, Crate crate, CrateReward winner, double randomShift) {
        this.cards.clear();
        this.selectedCard = null;
        this.animState = "DEALING";
        this.stateStartTime = System.currentTimeMillis();
        this.flashOpacity = 0.0f;
        this.guiParticles.clear();
        this.triggerImpact = false;
        this.triggerOthers = false;
        Random rand = new Random();
        int winnerIdx = rand.nextInt(3);
        ArrayList<CrateReward> pool = new ArrayList<CrateReward>(crate.getRewards());
        pool.remove(winner);
        CrateReward other1 = pool.isEmpty() ? winner : (CrateReward)pool.remove(rand.nextInt(pool.size()));
        CrateReward other2 = pool.isEmpty() ? winner : (CrateReward)pool.remove(rand.nextInt(pool.size()));
        this.cards.add(new FannedCard(0, -15.0f, -48.0f, 10.0f, winnerIdx == 0 ? winner : other1));
        this.cards.add(new FannedCard(1, 0.0f, 0.0f, 0.0f, winnerIdx == 1 ? winner : (winnerIdx == 0 ? other1 : other2)));
        this.cards.add(new FannedCard(2, 15.0f, 48.0f, 10.0f, winnerIdx == 2 ? winner : (winnerIdx == 0 ? other2 : other1)));
        screen.playSound(SoundEvents.BOOK_PAGE_TURN, 1.6f);
    }

    @Override
    public void tick(CratesScreen screen) {
        long now = System.currentTimeMillis();
        if ("DEALING".equals(this.animState)) {
            if (now - this.stateStartTime >= 1000L) {
                this.animState = "SELECTING";
                this.stateStartTime = now;
            }
        } else if ("REVEALING".equals(this.animState)) {
            long elapsed = now - this.revealStartTime;
            if (elapsed >= 500L && this.selectedCard != null && !this.selectedCard.isRevealed) {
                this.selectedCard.isRevealed = true;
            }
            if (elapsed >= 1000L && !this.triggerImpact) {
                this.triggerImpact = true;
                this.flashOpacity = 0.6f;
                screen.playSound(SoundEvents.PLAYER_LEVELUP, 1.0f);
                screen.playSound(SoundEvents.ITEM_PICKUP, 0.8f);
                int centerX = screen.guiX + screen.guiWidth / 2;
                int centerY = screen.guiY + screen.guiHeight / 2 - 15;
                int color = screen.winningReward != null ? screen.getRarityColor(screen.winningReward.getRarity()) : -16711766;
                Random rand = new Random();
                for (int i = 0; i < 30; ++i) {
                    double angle = rand.nextDouble() * 2.0 * Math.PI;
                    double speed = 1.0 + rand.nextDouble() * 3.0;
                    double dx = Math.cos(angle) * speed;
                    double dy = Math.sin(angle) * speed - 0.5;
                    this.guiParticles.add(new GuiParticle(centerX, centerY, dx, dy, color, 15 + rand.nextInt(12)));
                }
            }
            if (elapsed >= 1500L && !this.triggerOthers) {
                this.triggerOthers = true;
                screen.playSound(SoundEvents.WOODEN_TRAPDOOR_OPEN, 1.2f);
                for (FannedCard card : this.cards) {
                    if (card.isSelected) continue;
                    card.isRevealed = true;
                }
            }
            if (elapsed >= 3000L) {
                this.animState = "FINISHED";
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
        int centerX = screen.guiX + screen.guiWidth / 2;
        int centerY = screen.guiY + screen.guiHeight / 2;
        graphics.fill(screen.guiX + 4, screen.guiY + 24, screen.guiX + screen.guiWidth - 4, screen.guiY + screen.guiHeight - 4, -805306368);
        long now = System.currentTimeMillis();
        float dealProgress = "DEALING".equals(this.animState) ? (float)(now - this.stateStartTime) / 1000.0f : 1.0f;
        dealProgress = Math.max(0.0f, Math.min(1.0f, dealProgress));
        float easedDeal = 1.0f - (float)Math.pow(1.0 - (double)dealProgress, 3.0);
        if ("SELECTING".equals(this.animState)) {
            graphics.pose().pushPose();
            graphics.pose().translate((float)centerX, (float)(centerY - 64), 50.0f);
            float pulseScale = 1.0f + 0.05f * (float)Math.sin((double)now / 150.0);
            graphics.pose().scale(pulseScale, pulseScale, 1.0f);
            String title = "ALEGE O CARTE";
            int tw = screen.getFont().width(title);
            graphics.drawString(screen.getFont(), title, -tw / 2, 0, -16711766, true);
            graphics.pose().popPose();
        }
        ArrayList<FannedCard> sortedCards = new ArrayList<FannedCard>(this.cards);
        sortedCards.sort(Comparator.comparingDouble(this::getVisualZ));
        for (FannedCard card : sortedCards) {
            float angle;
            float y;
            float x;
            float scale = 1.0f;
            float alpha = 1.0f;
            if ("DEALING".equals(this.animState)) {
                x = this.lerp(centerX, (float)centerX + card.targetXOffset, easedDeal);
                y = this.lerp(centerY + 80, (float)centerY + card.targetYOffset, easedDeal);
                angle = this.lerp(0.0f, card.targetAngle, easedDeal);
            } else if ("SELECTING".equals(this.animState)) {
                float bob = (float)Math.sin((double)now / 200.0 + (double)card.index * 1.5) * 1.8f;
                boolean isHovered = this.isMouseOverCard(mouseX, mouseY, (float)centerX + card.targetXOffset, (float)centerY + card.targetYOffset + bob);
                card.hoverProgress = isHovered ? Math.min(1.0f, card.hoverProgress + 0.15f) : Math.max(0.0f, card.hoverProgress - 0.15f);
                boolean anyOtherHovered = false;
                for (FannedCard other : this.cards) {
                    if (other == card || !(other.hoverProgress > 0.01f)) continue;
                    anyOtherHovered = true;
                    break;
                }
                if (anyOtherHovered) {
                    alpha = 1.0f - 0.4f * this.getMaxOtherHoverProgress(card);
                }
                x = (float)centerX + card.targetXOffset + (card.targetXOffset > 0.0f ? 5.0f : (card.targetXOffset < 0.0f ? -5.0f : 0.0f)) * card.hoverProgress;
                y = (float)centerY + card.targetYOffset + bob - 14.0f * card.hoverProgress;
                angle = card.targetAngle * (1.0f - card.hoverProgress);
                scale = 1.0f + 0.15f * card.hoverProgress;
            } else {
                long revElapsed = now - this.revealStartTime;
                if (card.isSelected) {
                    float t = Math.min(1.0f, (float)revElapsed / 600.0f);
                    float eased = 1.0f - (float)Math.pow(1.0 - (double)t, 3.0);
                    x = this.lerp((float)centerX + card.targetXOffset, centerX, eased);
                    y = this.lerp((float)centerY + card.targetYOffset, centerY - 15, eased);
                    angle = this.lerp(card.targetAngle, 0.0f, eased);
                    scale = this.lerp(1.0f, 2.2f, eased);
                } else {
                    float t = Math.min(1.0f, (float)revElapsed / 800.0f);
                    float eased = 1.0f - (float)Math.pow(1.0 - (double)t, 3.0);
                    x = this.lerp((float)centerX + card.targetXOffset, (float)centerX + card.targetXOffset * 1.5f, eased);
                    y = this.lerp((float)centerY + card.targetYOffset, (float)centerY + card.targetYOffset + 40.0f, eased);
                    angle = card.targetAngle;
                    scale = this.lerp(1.0f, 0.9f, eased);
                    alpha = this.lerp(1.0f, 0.45f, eased);
                }
            }
            this.drawCard(graphics, card, x, y, angle, scale, alpha, screen);
        }
        this.renderParticles(graphics);
        if (this.flashOpacity > 0.001f) {
            int alpha = (int)(this.flashOpacity * 255.0f);
            int flashColor = alpha << 24 | 0xFFFFFF;
            graphics.fill(screen.guiX + 2, screen.guiY + 2, screen.guiX + screen.guiWidth - 2, screen.guiY + screen.guiHeight - 2, flashColor);
            this.flashOpacity *= 0.85f;
        }
    }

    @Override
    public boolean mouseClicked(CratesScreen screen, double mouseX, double mouseY, int button) {
        block4: {
            Iterator<FannedCard> iterator;
            boolean otherAssigned;
            CrateReward other2;
            CrateReward other1;
            block5: {
                if ("SELECTING".equals(this.animState)) {
                    long now = System.currentTimeMillis();
                    for (FannedCard card : this.cards) {
                        float cardX = (float)(screen.guiX + screen.guiWidth / 2) + card.targetXOffset;
                        float bob = (float)Math.sin((double)now / 200.0 + (double)card.index * 1.5) * 1.8f;
                        float cardY = (float)(screen.guiY + screen.guiHeight / 2) + card.targetYOffset + bob;
                        if (!this.isMouseOverCard((int)mouseX, (int)mouseY, cardX, cardY)) continue;
                        this.selectedCard = card;
                        card.isSelected = true;
                        this.animState = "REVEALING";
                        this.revealStartTime = now;
                        screen.playSound((SoundEvent)SoundEvents.UI_BUTTON_CLICK.get(), 1.0f);
                        CrateReward actualWinner = screen.winningReward;
                        if (actualWinner == null) break block4;
                        ArrayList<CrateReward> pool = new ArrayList<CrateReward>(screen.activeCrate.getRewards());
                        pool.removeIf(r -> r.getId() == actualWinner.getId());
                        Random rand = new Random();
                        other1 = pool.isEmpty() ? actualWinner : (CrateReward)pool.remove(rand.nextInt(pool.size()));
                        other2 = pool.isEmpty() ? actualWinner : (CrateReward)pool.remove(rand.nextInt(pool.size()));
                        card.reward = actualWinner;
                        otherAssigned = false;
                        iterator = this.cards.iterator();
                        break block5;
                    }
                }
                return false;
            }
            while (iterator.hasNext()) {
                FannedCard card;
                FannedCard otherCard = iterator.next();
                if (otherCard == card) continue;
                if (!otherAssigned) {
                    otherCard.reward = other1;
                    otherAssigned = true;
                    continue;
                }
                otherCard.reward = other2;
            }
        }
        return true;
    }

    private boolean isMouseOverCard(int mx, int my, float cx, float cy) {
        double dist = Math.sqrt(Math.pow((float)mx - cx, 2.0) + Math.pow((float)my - cy, 2.0));
        return dist <= 28.0;
    }

    private float getMaxOtherHoverProgress(FannedCard active) {
        float max = 0.0f;
        Iterator<FannedCard> iterator = this.cards.iterator();
        while (iterator.hasNext()) {
            FannedCard card = iterator.next();
            if (card == active) continue;
            max = Math.max(max, card.hoverProgress);
        }
        return max;
    }

    private float getVisualZ(FannedCard card) {
        float zOffset = 100.0f + (float)card.index;
        if (card.isSelected) {
            zOffset = 150.0f;
        } else if (card.hoverProgress > 0.01f) {
            zOffset = 120.0f + card.hoverProgress * 10.0f;
        }
        return zOffset;
    }

    private void drawCard(GuiGraphics graphics, FannedCard card, float x, float y, float angle, float scale, float alpha, CratesScreen screen) {
        int argbBg;
        int argbBorder;
        graphics.pose().pushPose();
        float zOffset = this.getVisualZ(card);
        graphics.pose().translate(x, y, zOffset);
        graphics.pose().scale(scale, scale, 1.0f);
        graphics.pose().mulPose(Axis.ZP.rotationDegrees(angle));
        float angleY = 0.0f;
        long elapsed;
        float t;
        if (card.isSelected && "REVEALING".equals(this.animState)) {
            elapsed = System.currentTimeMillis() - this.revealStartTime;
            angleY = elapsed < 1000L ? ((t = (float)elapsed / 1000.0f) < 0.5f ? t * 2.0f * 90.0f : 90.0f - (t - 0.5f) * 2.0f * 90.0f) : 0.0f;
        } else if (!card.isSelected && "REVEALING".equals(this.animState)) {
            elapsed = System.currentTimeMillis() - this.revealStartTime;
            angleY = elapsed >= 1200L ? ((t = Math.min(1.0f, (float)(elapsed - 1200L) / 600.0f)) < 0.5f ? t * 2.0f * 90.0f : 90.0f - (t - 0.5f) * 2.0f * 90.0f) : 0.0f;
        }
        graphics.pose().mulPose(Axis.YP.rotationDegrees(angleY));
        graphics.pose().translate(-22.0f, -33.0f, 0.0f);
        int alphaInt = (int)(alpha * 255.0f);
        int alphaBits = alphaInt << 24;
        if (card.isRevealed) {
            argbBorder = alphaBits | screen.getRarityColor(card.reward.getRarity()) & 0xFFFFFF;
            argbBg = alphaBits | 0x14141A;
        } else {
            argbBorder = alphaBits | 0xFFAA;
            argbBg = alphaBits | 0xA0A0F;
        }
        graphics.fill(0, 0, 44, 66, argbBg);
        screen.renderOutline(graphics, 0, 0, 44, 66, argbBorder);
        screen.renderOutline(graphics, 2, 2, 40, 62, alphaBits | 0x1E1F26);
        if (card.isRevealed) {
            graphics.pose().pushPose();
            graphics.pose().translate(22.0f, 28.0f, 5.0f);
            graphics.pose().scale(1.2f, 1.2f, 1.0f);
            graphics.pose().translate(-8.0f, -8.0f, 0.0f);
            graphics.renderFakeItem(card.reward.getItemStack(), 0, 0);
            graphics.pose().popPose();
            graphics.pose().pushPose();
            graphics.pose().translate(22.0f, 50.0f, 6.0f);
            graphics.pose().scale(0.5f, 0.5f, 1.0f);
            Object label = card.reward.getItemStack().getHoverName().getString();
            if (((String)label).length() > 14) {
                label = ((String)label).substring(0, 12) + "..";
            }
            int tw = screen.getFont().width((String)label);
            graphics.drawString(screen.getFont(), (String)label, -tw / 2, 0, alphaBits | 0xFFFFFF, false);
            graphics.pose().popPose();
        } else {
            graphics.pose().pushPose();
            graphics.pose().translate(22.0f, 24.0f, 5.0f);
            graphics.pose().scale(1.8f, 1.8f, 1.0f);
            int tw = screen.getFont().width("?");
            graphics.drawString(screen.getFont(), "?", -tw / 2, 0, alphaBits | 0xFFAA, false);
            graphics.pose().popPose();
        }
        graphics.pose().popPose();
    }

    private void renderOutline(GuiGraphics graphics, int x, int y, int w, int h, int color) {
        graphics.fill(x, y, x + w, y + 1, color);
        graphics.fill(x, y + h - 1, x + w, y + h, color);
        graphics.fill(x, y + 1, x + 1, y + h - 1, color);
        graphics.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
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

    private float lerp(float start, float end, float t) {
        return start + (end - start) * t;
    }

    public String getAnimState() {
        return this.animState;
    }

    private static class FannedCard {
        int index;
        float targetAngle;
        float targetXOffset;
        float targetYOffset;
        float hoverProgress = 0.0f;
        boolean isSelected = false;
        boolean isRevealed = false;
        CrateReward reward;

        public FannedCard(int index, float targetAngle, float targetXOffset, float targetYOffset, CrateReward reward) {
            this.index = index;
            this.targetAngle = targetAngle;
            this.targetXOffset = targetXOffset;
            this.targetYOffset = targetYOffset;
            this.reward = reward;
        }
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
