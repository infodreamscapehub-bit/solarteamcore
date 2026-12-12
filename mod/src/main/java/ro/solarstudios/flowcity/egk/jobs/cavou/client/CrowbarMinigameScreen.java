package ro.solarstudios.flowcity.egk.jobs.cavou.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import ro.solarstudios.flowcity.egk.jobs.cavou.ModItems;
import ro.solarstudios.flowcity.egk.jobs.cavou.network.ServerboundPryCompletePacket;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import org.joml.Matrix4f;

@OnlyIn(value=Dist.CLIENT)
public class CrowbarMinigameScreen
extends Screen {
    private static final float VIRTUAL_WIDTH = 640.0f;
    private static final float VIRTUAL_HEIGHT = 360.0f;
    private static final Component TITLE_TEXT = Component.literal((String)"JAF CAVOU").withStyle(new ChatFormatting[]{ChatFormatting.DARK_RED, ChatFormatting.BOLD});
    private static final Component SUBTITLE_TEXT = Component.literal((String)"Foloseste ranga pentru a distruge cele 4 puncte de rezistenta!").withStyle(ChatFormatting.GRAY);
    private static final Component UNPRIED_CRACK_SYMBOL = Component.literal((String)"\u2738").withStyle(ChatFormatting.RED);
    private static final Component PRIED_CRACK_SYMBOL = Component.literal((String)"\u2736").withStyle(ChatFormatting.DARK_GRAY);
    private final ItemStack crowbarStack = new ItemStack((ItemLike)ModItems.CROWBAR.get());
    private final Random random = new Random();
    private final BlockPos pos;
    private final int slabWidth = 160;
    private final int slabHeight = 100;
    private float currentLidOffset = 0.0f;
    private float prevLidOffset = 0.0f;
    private float targetLidOffset = 0.0f;
    private static final int CRACK_TOP_LEFT_X = 25;
    private static final int CRACK_TOP_LEFT_Y = 20;
    private static final int CRACK_TOP_RIGHT_X = 135;
    private static final int CRACK_TOP_RIGHT_Y = 25;
    private static final int CRACK_BOTTOM_LEFT_X = 30;
    private static final int CRACK_BOTTOM_LEFT_Y = 75;
    private static final int CRACK_BOTTOM_RIGHT_X = 130;
    private static final int CRACK_BOTTOM_RIGHT_Y = 70;
    private final Crack[] cracks = new Crack[]{new Crack(25, 20), new Crack(135, 25), new Crack(30, 75), new Crack(130, 70)};
    private int priedCount = 0;
    private boolean completed = false;
    private int shakeTicks = 0;
    private float currentShakeX = 0.0f;
    private float currentShakeY = 0.0f;
    private final List<GuiParticle> particles = new ArrayList<GuiParticle>();
    private final List<ScreenItem> screenItems = new ArrayList<ScreenItem>();

    public CrowbarMinigameScreen(BlockPos pos) {
        this(pos, Collections.emptyList());
    }

    public CrowbarMinigameScreen(BlockPos pos, List<ItemStack> previewItems) {
        super((Component)Component.literal((String)"Fortare Cavou"));
        this.pos = pos;
        this.random.setSeed(this.pos.asLong());
        if (previewItems != null) {
            for (ItemStack stack : previewItems) {
                if (stack.isEmpty()) continue;
                int x = 15 + this.random.nextInt(110);
                int y = 15 + this.random.nextInt(55);
                float rotation = this.random.nextFloat() * 360.0f;
                this.screenItems.add(new ScreenItem(stack, x, y, rotation));
            }
        }
    }

    public void tick() {
        super.tick();
        if (this.shakeTicks > 0) {
            --this.shakeTicks;
            this.currentShakeX = (this.random.nextFloat() - 0.5f) * 3.0f;
            this.currentShakeY = (this.random.nextFloat() - 0.5f) * 3.0f;
        } else {
            this.currentShakeX = 0.0f;
            this.currentShakeY = 0.0f;
        }
        this.prevLidOffset = this.currentLidOffset;
        if (this.currentLidOffset < this.targetLidOffset) {
            this.currentLidOffset += (this.targetLidOffset - this.currentLidOffset) * 0.15f;
            if (this.targetLidOffset - this.currentLidOffset < 0.5f) {
                this.currentLidOffset = this.targetLidOffset;
            }
        }
        this.particles.removeIf(p -> {
            p.tick();
            return p.lifetime <= 0;
        });
        if (this.priedCount == 4 && this.currentLidOffset >= 159.0f && !this.completed) {
            this.completed = true;
            ModNetwork.sendToServer(new ServerboundPryCompletePacket(this.pos));
            this.onClose();
        }
    }

    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(guiGraphics);
        float scaleX = (float)this.width / 640.0f;
        float scaleY = (float)this.height / 360.0f;
        int centerX = 320;
        int centerY = 180;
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
        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate(dx * 4.0f, dy * 4.0f, 0.0f);
        if (this.shakeTicks > 0) {
            guiGraphics.pose().translate(this.currentShakeX, this.currentShakeY, 0.0f);
        }
        int baseSlabX = centerX - 80;
        int baseSlabY = centerY - 50 + 15;
        guiGraphics.fill(baseSlabX, baseSlabY, baseSlabX + 160, baseSlabY + 100, -16119286);
        for (ScreenItem item : this.screenItems) {
            int drawX = baseSlabX + item.x;
            int drawY = baseSlabY + item.y;
            guiGraphics.renderFakeItem(item.stack, drawX, drawY);
        }
        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate(0.0f, 0.0f, 250.0f);
        float lerpedOffset = Mth.lerp((float)partialTick, (float)this.prevLidOffset, (float)this.currentLidOffset);
        int slabX = baseSlabX + (int)lerpedOffset;
        int slabY = baseSlabY;
        guiGraphics.fill(slabX, slabY, slabX + 160, slabY + 100, -8750470);
        guiGraphics.fill(slabX, slabY, slabX + 160, slabY + 2, -5000269);
        guiGraphics.fill(slabX, slabY, slabX + 2, slabY + 100, -5000269);
        guiGraphics.fill(slabX + 160 - 2, slabY, slabX + 160, slabY + 100, -11711155);
        guiGraphics.fill(slabX, slabY + 100 - 2, slabX + 160, slabY + 100, -11711155);
        for (Crack crack : this.cracks) {
            int cx = slabX + crack.x;
            int cy = slabY + crack.y;
            guiGraphics.drawCenteredString(this.font, crack.pried ? PRIED_CRACK_SYMBOL : UNPRIED_CRACK_SYMBOL, cx, cy - 4, 0xFFFFFF);
        }
        guiGraphics.pose().popPose();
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
            bufferbuilderPart.vertex(matrixPart, p.x, p.y + (float)p.size, 0.0f).color(r, g, b, a).endVertex();
            bufferbuilderPart.vertex(matrixPart, p.x + (float)p.size, p.y + (float)p.size, 0.0f).color(r, g, b, a).endVertex();
            bufferbuilderPart.vertex(matrixPart, p.x + (float)p.size, p.y, 0.0f).color(r, g, b, a).endVertex();
            bufferbuilderPart.vertex(matrixPart, p.x, p.y, 0.0f).color(r, g, b, a).endVertex();
        }
        tesselatorPart.end();
        RenderSystem.disableBlend();
        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate(0.0f, 0.0f, 350.0f);
        guiGraphics.renderItem(this.crowbarStack, mx - 4, my - 14);
        guiGraphics.pose().popPose();
        guiGraphics.pose().popPose();
        super.render(guiGraphics, mouseX, mouseY, partialTick);
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && !this.completed) {
            float scaleX = (float)this.width / 640.0f;
            float scaleY = (float)this.height / 360.0f;
            double mx = mouseX / (double)scaleX;
            double my = mouseY / (double)scaleY;
            int centerX = 320;
            int centerY = 180;
            int baseSlabX = centerX - 80;
            int baseSlabY = centerY - 50 + 15;
            int slabX = baseSlabX + (int)this.currentLidOffset;
            int slabY = baseSlabY;
            for (Crack crack : this.cracks) {
                if (crack.pried) continue;
                float dx = (float)(mx - (double)centerX) / (float)centerX;
                float dy = (float)(my - (double)centerY) / (float)centerY;
                int cx = slabX + crack.x + (int)(dx * 4.0f) + (int)this.currentShakeX;
                int cy = slabY + crack.y + (int)(dy * 4.0f) + (int)this.currentShakeY;
                double distance = Math.sqrt(Math.pow(mx - (double)cx, 2.0) + Math.pow(my - (double)cy, 2.0));
                if (!(distance <= 12.0)) continue;
                crack.pried = true;
                ++this.priedCount;
                this.targetLidOffset = (float)this.priedCount * 40.0f;
                this.shakeTicks = 4;
                for (int i = 0; i < 15; ++i) {
                    float vx = (this.random.nextFloat() - 0.5f) * 4.0f;
                    float vy = -1.0f - this.random.nextFloat() * 3.0f;
                    int size = 1 + this.random.nextInt(3);
                    int color = this.random.nextBoolean() ? -22016 : -8750470;
                    this.particles.add(new GuiParticle((float)mx, (float)my, vx, vy, size, color, 15 + this.random.nextInt(10)));
                }
                if (this.minecraft != null && this.minecraft.player != null) {
                    this.minecraft.player.playSound(SoundEvents.STONE_BREAK, 0.8f, 0.8f + (float)this.priedCount * 0.1f);
                    this.minecraft.player.playSound(SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, 0.5f, 1.2f);
                }
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    public boolean isPauseScreen() {
        return false;
    }

    private static class Crack {
        final int x;
        final int y;
        boolean pried = false;

        Crack(int x, int y) {
            this.x = x;
            this.y = y;
        }
    }

    private static class ScreenItem {
        ItemStack stack;
        int x;
        int y;
        float rotation;

        ScreenItem(ItemStack stack, int x, int y, float rotation) {
            this.stack = stack;
            this.x = x;
            this.y = y;
            this.rotation = rotation;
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
            this.vy += 0.3f;
            --this.lifetime;
        }
    }
}
