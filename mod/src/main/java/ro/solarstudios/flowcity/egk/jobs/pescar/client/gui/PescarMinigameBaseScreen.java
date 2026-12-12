package ro.solarstudios.flowcity.egk.jobs.pescar.client.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.List;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.registries.ForgeRegistries;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.pescar.network.packet.PacketRequestPescarAction;
import org.lwjgl.opengl.GL11;

public abstract class PescarMinigameBaseScreen
extends Screen {
    protected static final int VIRTUAL_WIDTH = 640;
    protected static final int VIRTUAL_HEIGHT = 360;
    protected final String catchItemId;
    protected final int catchQty;
    protected final Random random = new Random();
    protected boolean isGameOver = false;
    protected boolean isVictory = false;
    protected int statusOverlayTicks = 0;
    private boolean actionSent = false;
    private ItemStack cachedFishStack;

    public PescarMinigameBaseScreen(Component title, String itemId, int count) {
        super(title);
        this.catchItemId = itemId;
        this.catchQty = count;
    }

    public boolean isPauseScreen() {
        return false;
    }

    public void tick() {
        super.tick();
        if (this.isGameOver) {
            ++this.statusOverlayTicks;
            if (this.statusOverlayTicks > 25) {
                this.onClose();
            }
        }
    }

    public void onClose() {
        if (!this.actionSent) {
            this.actionSent = true;
            this.playUIActionSound(SoundEvents.FISHING_BOBBER_RETRIEVE, 0.5f);
            ModNetwork.sendToServer(new PacketRequestPescarAction("FAIL_MINIGAME"));
        }
        super.onClose();
    }

    protected ItemStack getFishStack() {
        if (this.cachedFishStack == null) {
            Item item = (Item)ForgeRegistries.ITEMS.getValue(new ResourceLocation(this.catchItemId));
            this.cachedFishStack = item != null ? new ItemStack((ItemLike)item) : new ItemStack((ItemLike)Items.COD);
        }
        return this.cachedFishStack;
    }

    protected void playUIActionSound(SoundEvent sound, float pitch) {
        if (Minecraft.getInstance().player != null) {
            Minecraft.getInstance().getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((SoundEvent)sound, (float)pitch));
        }
    }

    protected void playUIActionSound(Holder<SoundEvent> sound, float pitch) {
        if (Minecraft.getInstance().player != null) {
            Minecraft.getInstance().getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((SoundEvent)((SoundEvent)sound.value()), (float)pitch));
        }
    }

    protected void completeGame(boolean victory) {
        if (this.isGameOver) {
            return;
        }
        this.isGameOver = true;
        this.isVictory = victory;
        this.statusOverlayTicks = 0;
        if (!this.actionSent) {
            this.actionSent = true;
            if (victory) {
                this.playUIActionSound(SoundEvents.PLAYER_LEVELUP, 1.0f);
                ModNetwork.sendToServer(new PacketRequestPescarAction("COMPLETE_MINIGAME"));
            } else {
                this.playUIActionSound(SoundEvents.FISHING_BOBBER_RETRIEVE, 0.5f);
                ModNetwork.sendToServer(new PacketRequestPescarAction("FAIL_MINIGAME"));
            }
        }
    }

    protected void renderStatusOverlay(GuiGraphics gui) {
        int contentY = 170;
        if (this.isVictory) {
            this.drawCenteredScaledString(gui, "PRINS!", 320, contentY, 1.2f, -15681151);
        } else {
            this.drawCenteredScaledString(gui, "PESTELE A SCAPAT!", 320, contentY, 1.2f, -770210);
        }
    }

    protected void drawScaledString(GuiGraphics gui, String text, int x, int y, float scale, int color) {
        gui.pose().pushPose();
        gui.pose().translate((float)x, (float)y, 0.0f);
        gui.pose().scale(scale, scale, 1.0f);
        gui.drawString(this.font, text, 0, 0, color, false);
        gui.pose().popPose();
    }

    protected void drawCenteredScaledString(GuiGraphics gui, String text, int centerX, int y, float scale, int color) {
        gui.pose().pushPose();
        float textWidth = (float)this.font.width(text) * scale;
        float actualX = (float)centerX - textWidth / 2.0f;
        gui.pose().translate(actualX, (float)y, 0.0f);
        gui.pose().scale(scale, scale, 1.0f);
        gui.drawString(this.font, text, 0, 0, color, false);
        gui.pose().popPose();
    }

    protected void renderThinBorder(GuiGraphics gui, int x, int y, int width, int height, int color) {
        gui.fill(x, y, x + width, y + 1, color);
        gui.fill(x, y + height - 1, x + width, y + height, color);
        gui.fill(x, y + 1, x + 1, y + height - 1, color);
        gui.fill(x + width - 1, y + 1, x + width, y + height - 1, color);
    }

    protected void fillGradientVertical(GuiGraphics gui, int x1, int y1, int x2, int y2, int colorStart, int colorEnd) {
        gui.fillGradient(x1, y1, x2, y2, colorStart, colorEnd);
    }

    protected void drawCircleOutline(GuiGraphics gui, float cx, float cy, float radius, int color, float lineWidth) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder buffer = tesselator.getBuilder();
        GL11.glLineWidth((float)lineWidth);
        buffer.begin(VertexFormat.Mode.DEBUG_LINE_STRIP, DefaultVertexFormat.POSITION_COLOR);
        int segments = 40;
        int r = color >> 16 & 0xFF;
        int g = color >> 8 & 0xFF;
        int b = color & 0xFF;
        int a = color >> 24 & 0xFF;
        for (int i = 0; i <= segments; ++i) {
            double angle = (double)i * 2.0 * Math.PI / (double)segments;
            float x = cx + (float)Math.cos(angle) * radius;
            float y = cy + (float)Math.sin(angle) * radius;
            buffer.vertex(gui.pose().last().pose(), x, y, 0.0f).color(r, g, b, a).endVertex();
        }
        tesselator.end();
        GL11.glLineWidth((float)1.0f);
        RenderSystem.enableCull();
    }

    protected void renderGuidePanel(GuiGraphics gui, int x, int y, int width, int height, String subtitle, String title, List<GuideStep> steps) {
        gui.fill(x, y, x + width, y + height, -586477799);
        this.renderThinBorder(gui, x, y, width, height, 859356664);
        gui.fill(x + 1, y + 1, x + width - 1, y + 3, 1144569336);
        this.drawScaledString(gui, subtitle.toUpperCase(), x + 10, y + 8, 0.4f, -13058568);
        this.drawScaledString(gui, title, x + 10, y + 16, 0.65f, -1);
        gui.fill(x + 10, y + 26, x + width - 10, y + 27, 0x22FFFFFF);
        int currY = y + 32;
        float textScale = 0.48f;
        int maxTextWidth = (int)((float)(width - 20) / textScale);
        for (GuideStep step : steps) {
            if (currY + 20 > y + height) break;
            int badgeTextWidth = (int)((float)this.font.width(step.badge) * 0.42f);
            int badgeW = badgeTextWidth + 8;
            int badgeH = 9;
            gui.fill(x + 10, currY, x + 10 + badgeW, currY + badgeH, step.badgeColor & 0xFFFFFF | 0x22000000);
            this.renderThinBorder(gui, x + 10, currY, badgeW, badgeH, step.badgeColor & 0xFFFFFF | 0x77000000);
            this.drawScaledString(gui, step.badge, x + 14, currY + 2, 0.42f, step.badgeColor);
            currY += badgeH + 3;
            List<FormattedCharSequence> lines = this.font.split((FormattedText)Component.literal((String)step.description), maxTextWidth);
            for (FormattedCharSequence line : lines) {
                if (currY + 6 > y + height) break;
                gui.pose().pushPose();
                gui.pose().translate((float)(x + 10), (float)currY, 0.0f);
                gui.pose().scale(textScale, textScale, 1.0f);
                gui.drawString(this.font, line, 0, 0, -3418655, false);
                gui.pose().popPose();
                currY += 6;
            }
            currY += 5;
        }
    }

    public static class GuideStep {
        public final String badge;
        public final int badgeColor;
        public final String description;

        public GuideStep(String badge, int badgeColor, String description) {
            this.badge = badge;
            this.badgeColor = badgeColor;
            this.description = description;
        }
    }
}
