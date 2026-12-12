package ro.solarstudios.flowcity.egk.jobs.cavou.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import ro.solarstudios.flowcity.egk.jobs.cavou.ModItems;
import ro.solarstudios.flowcity.egk.jobs.cavou.network.ServerboundPryCompletePacket;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import org.joml.Matrix4f;

@OnlyIn(value=Dist.CLIENT)
public class StoneCrackingMinigameScreen
extends Screen {
    private static final float VIRTUAL_WIDTH = 640.0f;
    private static final float VIRTUAL_HEIGHT = 360.0f;
    private static final Component TITLE_TEXT = Component.literal((String)"SPARGERE CAPAC CAVOU").withStyle(new ChatFormatting[]{ChatFormatting.DARK_RED, ChatFormatting.BOLD});
    private static final Component SUBTITLE_TEXT = Component.literal((String)"Loveste capacul cu ranga pentru a-l sparge si a lua loot-ul!").withStyle(ChatFormatting.GRAY);
    private static final Component EYES_TEXT = Component.literal((String)"\ud83d\udc41 \ud83d\udc41").withStyle(ChatFormatting.RED);
    private final ItemStack crowbarStack = new ItemStack((ItemLike)ModItems.CROWBAR.get());
    private final Random random = new Random();
    private final BlockPos pos;
    private final int slabWidth = 220;
    private final int slabHeight = 130;
    private int totalHits = 0;
    private final int maxHits = 8;
    private int crowbarDamageConsumed = 0;
    private boolean completed = false;
    private int shakeTicks = 0;
    private float currentShakeX = 0.0f;
    private float currentShakeY = 0.0f;
    private int swingTicks = 0;
    private int closeTimer = 0;
    private float targetX = -1.0f;
    private float targetY = -1.0f;
    private float targetRingRadius = 0.0f;
    private int targetSpawnCooldown = 30;
    private int eyesTimer = 0;
    private float eyesX = 0.0f;
    private float eyesY = 0.0f;
    private Component cachedProgressComponent = null;
    private int lastPercent = -1;
    private final List<CrackPoint> crackPoints = new ArrayList<CrackPoint>();
    private final List<FloatingText> floatingTexts = new ArrayList<FloatingText>();
    private final List<GuiParticle> particles = new ArrayList<GuiParticle>();

    public StoneCrackingMinigameScreen(BlockPos pos) {
        super((Component)Component.literal((String)"Fortare Cavou Slab"));
        this.pos = pos;
    }

    public void tick() {
        super.tick();
        if (this.shakeTicks > 0) {
            --this.shakeTicks;
            this.currentShakeX = (this.random.nextFloat() - 0.5f) * 4.0f;
            this.currentShakeY = (this.random.nextFloat() - 0.5f) * 4.0f;
        } else {
            this.currentShakeX = 0.0f;
            this.currentShakeY = 0.0f;
        }
        if (this.swingTicks > 0) {
            --this.swingTicks;
        }
        this.particles.removeIf(p -> {
            p.tick();
            return p.lifetime <= 0;
        });
        this.floatingTexts.removeIf(ft -> {
            ft.tick();
            return ft.age <= 0;
        });
        if (this.eyesTimer > 0) {
            --this.eyesTimer;
        } else if (this.totalHits >= 3 && !this.completed && this.random.nextInt(120) < 2 && !this.crackPoints.isEmpty()) {
            CrackPoint cp = this.crackPoints.get(this.random.nextInt(this.crackPoints.size()));
            this.eyesX = cp.x;
            this.eyesY = cp.y;
            this.eyesTimer = 22;
        }
        if (!this.completed) {
            if (this.targetX < 0.0f) {
                if (this.targetSpawnCooldown > 0) {
                    --this.targetSpawnCooldown;
                } else {
                    this.targetX = 25.0f + this.random.nextFloat() * 170.0f;
                    this.targetY = 25.0f + this.random.nextFloat() * 80.0f;
                    this.targetRingRadius = 30.0f;
                }
            } else {
                this.targetRingRadius -= 1.0f;
                if (this.targetRingRadius <= 0.0f) {
                    this.targetX = -1.0f;
                    this.targetY = -1.0f;
                    this.targetSpawnCooldown = 30;
                }
            }
        }
        if (this.completed) {
            ++this.closeTimer;
            if (this.closeTimer >= 22) {
                ModNetwork.sendToServer(new ServerboundPryCompletePacket(this.pos, this.crowbarDamageConsumed));
                this.onClose();
            }
        }
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && !this.completed) {
            float scaleX = (float)this.width / 640.0f;
            float scaleY = (float)this.height / 360.0f;
            double mx = mouseX / (double)scaleX;
            double my = mouseY / (double)scaleY;
            int centerX = 320;
            int centerY = 180;
            float dx = (float)(mx - (double)centerX) / (float)centerX;
            float dy = (float)(my - (double)centerY) / (float)centerY;
            int slabX = centerX - 110 + (int)(dx * 4.0f) + (int)this.currentShakeX;
            int slabY = centerY - 65 - 5 + (int)(dy * 4.0f) + (int)this.currentShakeY;
            if (mx >= (double)slabX && mx <= (double)(slabX + 220) && my >= (double)slabY && my <= (double)(slabY + 130)) {
                this.tryHit((float)(mx - (double)slabX), (float)(my - (double)slabY));
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void tryHit(float rx, float ry) {
        double distance;
        this.shakeTicks = 4;
        this.swingTicks = 6;
        boolean hitSweetSpot = false;
        boolean isCritical = false;
        if (this.targetX >= 0.0f && (distance = Math.sqrt(Math.pow(rx - this.targetX, 2.0) + Math.pow(ry - this.targetY, 2.0))) <= 16.0) {
            hitSweetSpot = true;
            if (this.targetRingRadius >= 4.0f && this.targetRingRadius <= 9.0f) {
                isCritical = true;
            }
        }
        int damage = 1;
        int hitColor = -3355444;
        String text = "+1";
        int durabilityCost = 2;
        if (hitSweetSpot) {
            if (isCritical) {
                damage = 2;
                text = "+2 CRITIC!";
                hitColor = -22016;
                durabilityCost = 1;
                if (Minecraft.getInstance().level != null) {
                    Minecraft.getInstance().level.playLocalSound(this.pos, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.7f, 1.6f, false);
                }
            } else if (Minecraft.getInstance().level != null) {
                Minecraft.getInstance().level.playLocalSound(this.pos, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.BLOCKS, 0.6f, 1.0f, false);
            }
            this.targetX = -1.0f;
            this.targetY = -1.0f;
            this.targetSpawnCooldown = 35;
        }
        this.totalHits += damage;
        this.crowbarDamageConsumed += durabilityCost;
        if (this.totalHits > 8) {
            this.totalHits = 8;
        }
        this.floatingTexts.add(new FloatingText(text, rx, ry - 8.0f, hitColor));
        if (Minecraft.getInstance().level != null && !isCritical) {
            Minecraft.getInstance().level.playLocalSound(this.pos, SoundEvents.STONE_BREAK, SoundSource.BLOCKS, 0.8f, 0.75f + this.random.nextFloat() * 0.4f, false);
        }
        int particleCount = isCritical ? 25 : 12;
        int centerX = 320;
        int centerY = 180;
        float particleOriginX = (float)(centerX - 110) + rx;
        float particleOriginY = (float)(centerY - 65 - 5) + ry;
        float scaleX = (float)this.width / 640.0f;
        float scaleY = (float)this.height / 360.0f;
        for (int i = 0; i < particleCount; ++i) {
            float vx = (this.random.nextFloat() - 0.5f) * 5.0f;
            float vy = -1.0f - this.random.nextFloat() * 3.5f;
            int size = 1 + this.random.nextInt(3);
            int color = this.random.nextBoolean() ? -22016 : -8750470;
            this.particles.add(new GuiParticle(particleOriginX, particleOriginY, vx, vy, size, color, 12 + this.random.nextInt(10)));
        }
        ArrayList<CrackSegment> segments = new ArrayList<CrackSegment>();
        int branches = 3 + this.random.nextInt(3);
        for (int i = 0; i < branches; ++i) {
            float angle = this.random.nextFloat() * 360.0f;
            float length = 12.0f + this.random.nextFloat() * 15.0f;
            float x2 = rx + (float)Math.cos(Math.toRadians(angle)) * length;
            float y2 = ry + (float)Math.sin(Math.toRadians(angle)) * length;
            segments.add(new CrackSegment(rx, ry, x2, y2));
            if (!this.random.nextBoolean()) continue;
            float subAngle = angle + (this.random.nextFloat() - 0.5f) * 80.0f;
            float subLength = 8.0f + this.random.nextFloat() * 10.0f;
            float x3 = x2 + (float)Math.cos(Math.toRadians(subAngle)) * subLength;
            float y3 = y2 + (float)Math.sin(Math.toRadians(subAngle)) * subLength;
            segments.add(new CrackSegment(x2, y2, x3, y3));
        }
        this.crackPoints.add(new CrackPoint(rx, ry, segments));
        if (this.totalHits >= 8) {
            this.completed = true;
            if (Minecraft.getInstance().level != null) {
                Minecraft.getInstance().level.playLocalSound(this.pos, SoundEvents.STONE_BREAK, SoundSource.BLOCKS, 1.2f, 0.55f, false);
            }
            int baseSlabX = centerX - 110;
            int baseSlabY = centerY - 65 - 5;
            for (int i = 0; i < 60; ++i) {
                float px = (float)baseSlabX + this.random.nextFloat() * 220.0f;
                float py = (float)baseSlabY + this.random.nextFloat() * 130.0f;
                float vx = (this.random.nextFloat() - 0.5f) * 6.5f;
                float vy = -3.0f - this.random.nextFloat() * 5.0f;
                int size = 2 + this.random.nextInt(4);
                int color = this.random.nextBoolean() ? -8750470 : -10987432;
                this.particles.add(new GuiParticle(px, py, vx, vy, size, color, 30 + this.random.nextInt(15)));
            }
        }
    }

    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(guiGraphics);
        int centerX = 320;
        int centerY = 180;
        float scaleX = (float)this.width / 640.0f;
        float scaleY = (float)this.height / 360.0f;
        float progressRatio = (float)this.totalHits / 8.0f;
        int maxAlpha = (int)(progressRatio * 180.0f);
        if (maxAlpha > 0) {
            int vignetteColor = maxAlpha << 24 | 0x1A0022;
            guiGraphics.fillGradient(0, 0, this.width, 32, vignetteColor, 1703970);
            guiGraphics.fillGradient(0, this.height - 32, this.width, this.height, 1703970, vignetteColor);
        }
        guiGraphics.pose().pushPose();
        guiGraphics.pose().scale(scaleX, scaleY, 1.0f);
        int pX1 = centerX - 180;
        int pY1 = centerY - 110;
        int pX2 = centerX + 180;
        int pY2 = centerY + 110;
        guiGraphics.fillGradient(pX1, pY1, pX2, pY2, -301265646, -100531451);
        int cyanGlow = 856078036;
        guiGraphics.fill(pX1, pY1, pX2, pY1 + 1, cyanGlow);
        guiGraphics.fill(pX1, pY2 - 1, pX2, pY2, cyanGlow);
        guiGraphics.fill(pX1, pY1, pX1 + 1, pY2, cyanGlow);
        guiGraphics.fill(pX2 - 1, pY1, pX2, pY2, cyanGlow);
        guiGraphics.drawCenteredString(this.font, TITLE_TEXT, centerX, pY1 + 15, 0xFFFFFF);
        guiGraphics.drawCenteredString(this.font, SUBTITLE_TEXT, centerX, pY1 + 28, 0xAAAAAA);
        int mx = (int)((float)mouseX / scaleX);
        int my = (int)((float)mouseY / scaleY);
        float dx = (float)(mx - centerX) / (float)centerX;
        float dy = (float)(my - centerY) / (float)centerY;
        int slabX = centerX - 110;
        int slabY = centerY - 65 + 15;
        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate(dx * 4.0f, dy * 4.0f, 0.0f);
        if (this.shakeTicks > 0) {
            guiGraphics.pose().translate(this.currentShakeX, this.currentShakeY, 0.0f);
        }
        guiGraphics.fill(slabX, slabY, slabX + 220, slabY + 130, -16250872);
        if (!this.completed) {
            guiGraphics.fill(slabX, slabY, slabX + 220, slabY + 130, -8750470);
            guiGraphics.fill(slabX, slabY, slabX + 220, slabY + 2, -5000269);
            guiGraphics.fill(slabX, slabY, slabX + 2, slabY + 130, -5000269);
            guiGraphics.fill(slabX + 220 - 2, slabY, slabX + 220, slabY + 130, -11711155);
            guiGraphics.fill(slabX, slabY + 130 - 2, slabX + 220, slabY + 130, -11711155);
            guiGraphics.fill(slabX + 10, slabY + 10, slabX + 220 - 10, slabY + 12, -10987432);
            guiGraphics.fill(slabX + 10, slabY + 130 - 12, slabX + 220 - 10, slabY + 130 - 10, -10987432);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            Tesselator tesselator = Tesselator.getInstance();
            BufferBuilder bufferbuilder = tesselator.getBuilder();
            bufferbuilder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            Matrix4f matrix4f = guiGraphics.pose().last().pose();
            for (CrackPoint cp : this.crackPoints) {
                for (CrackSegment seg : cp.segments) {
                    for (int i = 0; i < seg.xOffsets.length; ++i) {
                        int px = slabX + seg.xOffsets[i];
                        int py = slabY + seg.yOffsets[i];
                        float a = 1.0f;
                        float r = 0.16470589f;
                        float g = 0.16470589f;
                        float b = 0.16470589f;
                        bufferbuilder.vertex(matrix4f, (float)px, (float)(py + 2), 0.0f).color(r, g, b, a).endVertex();
                        bufferbuilder.vertex(matrix4f, (float)(px + 2), (float)(py + 2), 0.0f).color(r, g, b, a).endVertex();
                        bufferbuilder.vertex(matrix4f, (float)(px + 2), (float)py, 0.0f).color(r, g, b, a).endVertex();
                        bufferbuilder.vertex(matrix4f, (float)px, (float)py, 0.0f).color(r, g, b, a).endVertex();
                    }
                }
            }
            tesselator.end();
            RenderSystem.disableBlend();
            if (this.eyesTimer > 0) {
                guiGraphics.drawString(this.font, EYES_TEXT, (int)((float)slabX + this.eyesX - 10.0f), (int)((float)slabY + this.eyesY - 4.0f), 0xFFFFFF);
            }
            if (this.targetX >= 0.0f) {
                int ringColor;
                int tx = (int)((float)slabX + this.targetX);
                int ty = (int)((float)slabY + this.targetY);
                int r = (int)this.targetRingRadius;
                int n = ringColor = this.targetRingRadius >= 4.0f && this.targetRingRadius <= 9.0f ? -16711936 : -22016;
                if (r > 0) {
                    guiGraphics.fill(tx - r, ty - r, tx + r, ty - r + 1, ringColor);
                    guiGraphics.fill(tx - r, ty + r - 1, tx + r, ty + r, ringColor);
                    guiGraphics.fill(tx - r, ty - r, tx - r + 1, ty + r, ringColor);
                    guiGraphics.fill(tx + r - 1, ty - r, tx + r, ty + r, ringColor);
                }
                guiGraphics.fill(tx - 1, ty - 1, tx + 2, ty + 2, -16711936);
            }
            for (FloatingText ft : this.floatingTexts) {
                guiGraphics.drawString(this.font, ft.text, (int)((float)slabX + ft.rx), (int)((float)slabY + ft.ry), ft.color);
            }
        }
        guiGraphics.pose().popPose();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Tesselator tesselatorPart = Tesselator.getInstance();
        BufferBuilder bufferbuilderPart = tesselatorPart.getBuilder();
        bufferbuilderPart.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        Matrix4f matrixPart = guiGraphics.pose().last().pose();
        for (GuiParticle p : this.particles) {
            float a = (float)(p.color >> 24 & 0xFF) / 255.0f;
            float r = (float)(p.color >> 16 & 0xFF) / 255.0f;
            float g = (float)(p.color >> 8 & 0xFF) / 255.0f;
            float b = (float)(p.color & 0xFF) / 255.0f;
            float px = p.x;
            float py = p.y;
            bufferbuilderPart.vertex(matrixPart, px, py + (float)p.size, 0.0f).color(r, g, b, a).endVertex();
            bufferbuilderPart.vertex(matrixPart, px + (float)p.size, py + (float)p.size, 0.0f).color(r, g, b, a).endVertex();
            bufferbuilderPart.vertex(matrixPart, px + (float)p.size, py, 0.0f).color(r, g, b, a).endVertex();
            bufferbuilderPart.vertex(matrixPart, px, py, 0.0f).color(r, g, b, a).endVertex();
        }
        tesselatorPart.end();
        RenderSystem.disableBlend();
        if (!this.completed) {
            int percent = (8 - this.totalHits) * 100 / 8;
            if (percent != this.lastPercent || this.cachedProgressComponent == null) {
                this.lastPercent = percent;
                this.cachedProgressComponent = Component.literal((String)"Integritate capac: ").withStyle(ChatFormatting.WHITE).append((Component)Component.literal((String)(percent + "%")).withStyle(ChatFormatting.RED));
            }
            guiGraphics.drawCenteredString(this.font, this.cachedProgressComponent, centerX, centerY + 82, 0xFFFFFF);
        }
        if (this.swingTicks > 0) {
            guiGraphics.pose().pushPose();
            guiGraphics.pose().translate((float)mx, (float)my, 100.0f);
            float rot = -40.0f + (float)(6 - this.swingTicks) * 10.0f;
            guiGraphics.pose().mulPose(Axis.ZP.rotationDegrees(rot));
            guiGraphics.pose().translate(-8.0f, -8.0f, 0.0f);
            guiGraphics.renderFakeItem(this.crowbarStack, 0, 0);
            guiGraphics.pose().popPose();
        } else {
            guiGraphics.pose().pushPose();
            guiGraphics.pose().translate(0.0f, 0.0f, 100.0f);
            guiGraphics.renderFakeItem(this.crowbarStack, mx - 8, my - 8);
            guiGraphics.pose().popPose();
        }
        guiGraphics.pose().popPose();
        super.render(guiGraphics, mouseX, mouseY, partialTick);
    }

    public boolean isPauseScreen() {
        return false;
    }

    private static class CrackPoint {
        float x;
        float y;
        List<CrackSegment> segments;

        CrackPoint(float x, float y, List<CrackSegment> segments) {
            this.x = x;
            this.y = y;
            this.segments = segments;
        }
    }

    private static class FloatingText {
        String text;
        float rx;
        float ry;
        int color;
        int age;

        FloatingText(String text, float rx, float ry, int color) {
            this.text = text;
            this.rx = rx;
            this.ry = ry;
            this.color = color;
            this.age = 20;
        }

        void tick() {
            this.ry -= 0.8f;
            --this.age;
        }
    }

    private static class GuiParticle {
        float x;
        float y;
        float vx;
        float vy;
        int size;
        int color;
        int lifetime;

        GuiParticle(float x, float y, float vx, float vy, int size, int color, int lifetime) {
            this.x = x;
            this.y = y;
            this.vx = vx;
            this.vy = vy;
            this.size = size;
            this.color = color;
            this.lifetime = lifetime;
        }

        void tick() {
            this.x += this.vx;
            this.y += this.vy;
            this.vy += 0.32f;
            --this.lifetime;
        }
    }

    private static class CrackSegment {
        final int[] xOffsets;
        final int[] yOffsets;

        CrackSegment(float x1, float y1, float x2, float y2) {
            float dx = x2 - x1;
            float dy = y2 - y1;
            float distance = (float)Math.sqrt(dx * dx + dy * dy);
            int steps = Math.max(1, (int)(distance / 6.0f));
            this.xOffsets = new int[steps + 1];
            this.yOffsets = new int[steps + 1];
            for (int i = 0; i <= steps; ++i) {
                float t = (float)i / (float)steps;
                this.xOffsets[i] = (int)(x1 + dx * t);
                this.yOffsets[i] = (int)(y1 + dy * t);
            }
        }
    }
}
