package ro.solarstudios.flowcity.egk.jobs.padurar.client.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.padurar.network.packet.PacketRequestPadurarAction;
import org.joml.Matrix4f;

public class PadurarDeliveryScreen
extends Screen {
    private static final float VIRTUAL_WIDTH = 640.0f;
    private static final float VIRTUAL_HEIGHT = 360.0f;
    private static final ResourceLocation ICON_LUMBERJACK = new ResourceLocation("egk", "textures/item/icons/lumberjack.png");
    private long lastActionTime = 0L;
    private static final long DEBOUNCE_TIME = 1500L;

    public PadurarDeliveryScreen() {
        super((Component)Component.literal((String)"Sistem Predare Job - Padurar"));
    }

    protected void init() {
        super.init();
    }

    public boolean isPauseScreen() {
        return false;
    }

    private void playClickSound() {
        Minecraft.getInstance().getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((Holder)SoundEvents.UI_BUTTON_CLICK, (float)1.0f));
    }

    private void playSuccessSound() {
        Minecraft.getInstance().getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((SoundEvent)SoundEvents.PLAYER_LEVELUP, (float)0.8f));
    }

    private void playCloseSound() {
        Minecraft.getInstance().getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((Holder)SoundEvents.NOTE_BLOCK_BASS, (float)0.5f));
    }

    private int countLogsInInventory() {
        if (this.minecraft == null || this.minecraft.player == null) {
            return 0;
        }
        int count = 0;
        for (int i = 0; i < this.minecraft.player.getInventory().getContainerSize(); ++i) {
            ItemStack stack = this.minecraft.player.getInventory().getItem(i);
            if (stack.isEmpty() || !stack.hasTag() || !stack.getTag().getBoolean("IsPadurarWood")) continue;
            count += stack.getCount();
        }
        return count;
    }

    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        int btnTextCol;
        String btnText;
        int btnBorder;
        boolean hoverBtn;
        int logCount = this.countLogsInInventory();
        double totalRate = ClientAccess.padurarMoneyPerLog + ClientAccess.padurarLevelBonus;
        double estimatedPay = (double)logCount * totalRate;
        int estimatedXp = logCount * ClientAccess.padurarXpPerLog;
        float scaleX = (float)this.width / 640.0f;
        float scaleY = (float)this.height / 360.0f;
        int virtualMouseX = (int)((float)mouseX / scaleX);
        int virtualMouseY = (int)((float)mouseY / scaleY);
        this.renderBackground(guiGraphics);
        guiGraphics.pose().pushPose();
        guiGraphics.pose().scale(scaleX, scaleY, 1.0f);
        this.drawRadialGlow(guiGraphics, 150.0f, 100.0f, 180.0f, 168138345);
        this.drawRadialGlow(guiGraphics, 490.0f, 260.0f, 180.0f, 212358647);
        int cardX = 80;
        int cardY = 45;
        int cardW = 480;
        int cardH = 250;
        this.fillGradientVertical(guiGraphics, cardX, cardY, cardX + cardW, cardY + cardH, -301131986, -100333030);
        this.renderThinBorder(guiGraphics, cardX, cardY, cardW, cardH, 0x22FFFFFF);
        guiGraphics.fill(cardX + 1, cardY + 1, cardX + cardW - 1, cardY + 36, 572401979);
        guiGraphics.fill(cardX, cardY + 36, cardX + cardW, cardY + 37, 866618362);
        guiGraphics.fill(cardX, cardY + 37, cardX + cardW, cardY + 38, 361454838);
        int iconFrameX = cardX + 12;
        int iconFrameY = cardY + 4;
        guiGraphics.fill(iconFrameX, iconFrameY, iconFrameX + 28, iconFrameY + 28, 445340918);
        this.renderThinBorder(guiGraphics, iconFrameX, iconFrameY, 28, 28, 866618362);
        this.drawIcon(guiGraphics, new ResourceLocation("egk", "textures/item/icons/document.png"), iconFrameX + 4, iconFrameY + 4, 20);
        this.drawScaledString(guiGraphics, "DEPOZIT SILVIC", cardX + 46, cardY + 10, 0.44f, -4160260);
        this.drawScaledString(guiGraphics, "Predare Busteni Padurar", cardX + 46, cardY + 19, 0.85f, -1);
        int closeBtnX = cardX + cardW - 32;
        int closeBtnY = cardY + 8;
        boolean hoverClose = virtualMouseX >= closeBtnX && virtualMouseX <= closeBtnX + 20 && virtualMouseY >= closeBtnY && virtualMouseY <= closeBtnY + 20;
        int closeBgCol = hoverClose ? 871318596 : 336533290;
        int closeBorderCol = hoverClose ? 1089422404 : 0x1AFFFFFF;
        guiGraphics.fill(closeBtnX, closeBtnY, closeBtnX + 20, closeBtnY + 20, closeBgCol);
        this.renderThinBorder(guiGraphics, closeBtnX, closeBtnY, 20, 20, closeBorderCol);
        float xScale = 1.1f;
        float xTextX = (float)closeBtnX + (20.0f - (float)this.font.width("\u2716") * xScale) / 2.0f;
        float xTextY = (float)closeBtnY + (20.0f - 9.0f * xScale) / 2.0f;
        this.drawScaledString(guiGraphics, "\u2716", (int)xTextX, (int)xTextY, xScale, hoverClose ? -495247 : -7035976);
        int col1X = cardX + 12;
        int col1Y = cardY + 48;
        int col1W = 168;
        int col1H = 154;
        guiGraphics.fill(col1X, col1Y, col1X + col1W, col1Y + col1H, 570557975);
        this.renderThinBorder(guiGraphics, col1X, col1Y, col1W, col1H, 529226998);
        this.drawIcon(guiGraphics, new ResourceLocation("egk", "textures/item/icons/list.png"), col1X + 8, col1Y + 6, 12);
        this.drawScaledString(guiGraphics, "DETALII INVENTAR", col1X + 24, col1Y + 8, 0.58f, -7035976);
        int rowY = col1Y + 18;
        this.drawRow(guiGraphics, "Busteni forestieri:", String.valueOf(logCount) + " buc", col1X + 8, rowY, -7035976, -1906448);
        this.drawRow(guiGraphics, "Tip lemn:", "Lemn de job", col1X + 8, rowY += 13, -7035976, -13315175);
        this.drawRow(guiGraphics, "Pret de baza:", this.formatCurrency(ClientAccess.padurarMoneyPerLog), col1X + 8, rowY += 13, -7035976, -13315175);
        this.drawRow(guiGraphics, "Bonus nivel:", "+ " + this.formatCurrency(ClientAccess.padurarLevelBonus), col1X + 8, rowY += 13, -7035976, -13315175);
        this.drawRow(guiGraphics, "XP unitar:", ClientAccess.padurarXpPerLog + " XP", col1X + 8, rowY += 13, -7035976, -13315175);
        this.drawRow(guiGraphics, "Stare incarcare:", logCount > 0 ? "Pregatit" : "Gol", col1X + 8, rowY += 13, -7035976, logCount > 0 ? -13315175 : -495247);
        guiGraphics.fill(col1X + 8, col1Y + 98, col1X + col1W - 8, col1Y + 99, 0xDFFFFFF);
        int brutY = col1Y + 106;
        this.drawScaledString(guiGraphics, "VALOARE ESTIMATA BRUTA", col1X + 8, brutY, 0.44f, -10193781);
        this.drawScaledString(guiGraphics, this.formatCurrency(estimatedPay), col1X + 8, brutY + 7, 0.75f, -1);
        int badgeX = col1X + col1W - 54;
        int badgeY = brutY + 6;
        guiGraphics.fill(badgeX, badgeY, badgeX + 46, badgeY + 11, 571521409);
        this.renderThinBorder(guiGraphics, badgeX, badgeY, 46, 11, 859100057);
        this.drawCenteredScaledString(guiGraphics, "VERIFICAT", badgeX + 23, badgeY + 3, 0.42f, -13315175);
        int col2X = cardX + 192;
        int col2Y = cardY + 48;
        int col2W = 276;
        int cardSpacing = 8;
        int itemCardH = 46;
        int rc1Y = col2Y;
        boolean hoverCard1 = virtualMouseX >= col2X && virtualMouseX <= col2X + col2W && virtualMouseY >= rc1Y && virtualMouseY <= rc1Y + itemCardH;
        guiGraphics.fill(col2X, rc1Y, col2X + col2W, rc1Y + itemCardH, hoverCard1 ? 620076555 : 351641099);
        this.renderThinBorder(guiGraphics, col2X, rc1Y, col2W, itemCardH, hoverCard1 ? 989576996 : 452304395);
        guiGraphics.fill(col2X, rc1Y, col2X + 3, rc1Y + itemCardH, -680437);
        this.drawScaledString(guiGraphics, "Busteni in Inventar", col2X + 12, rc1Y + 7, 0.5f, -7035976);
        this.drawScaledString(guiGraphics, logCount + " unitati", col2X + 12, rc1Y + 18, 1.0f, -278748);
        int f1X = col2X + col2W - 38;
        int f1Y = rc1Y + 8;
        guiGraphics.fill(f1X, f1Y, f1X + 30, f1Y + 30, hoverCard1 ? 871734795 : 452304395);
        this.renderThinBorder(guiGraphics, f1X, f1Y, 30, 30, hoverCard1 ? 1727774500 : 872136484);
        this.drawIcon(guiGraphics, ICON_LUMBERJACK, f1X + 7, f1Y + 7, 16);
        int rc2Y = rc1Y + itemCardH + cardSpacing;
        boolean hoverCard2 = virtualMouseX >= col2X && virtualMouseX <= col2X + col2W && virtualMouseY >= rc2Y && virtualMouseY <= rc2Y + itemCardH;
        guiGraphics.fill(col2X, rc2Y, col2X + col2W, rc2Y + itemCardH, hoverCard2 ? 605075841 : 336640385);
        this.renderThinBorder(guiGraphics, col2X, rc2Y, col2W, itemCardH, hoverCard2 ? 976540569 : 437303681);
        guiGraphics.fill(col2X, rc2Y, col2X + 3, rc2Y + itemCardH, -15681151);
        this.drawScaledString(guiGraphics, "Plata Estimata", col2X + 12, rc2Y + 7, 0.5f, -7035976);
        this.drawScaledString(guiGraphics, this.formatCurrency(estimatedPay), col2X + 12, rc2Y + 18, 1.0f, -13315175);
        int f2X = col2X + col2W - 38;
        int f2Y = rc2Y + 8;
        guiGraphics.fill(f2X, f2Y, f2X + 30, f2Y + 30, hoverCard2 ? 856734081 : 437303681);
        this.renderThinBorder(guiGraphics, f2X, f2Y, 30, 30, hoverCard2 ? 1714738073 : 859100057);
        this.drawIcon(guiGraphics, new ResourceLocation("egk", "textures/item/icons/cash.png"), f2X + 7, f2Y + 7, 16);
        int rc3Y = rc2Y + itemCardH + cardSpacing;
        boolean hoverCard3 = virtualMouseX >= col2X && virtualMouseX <= col2X + col2W && virtualMouseY >= rc3Y && virtualMouseY <= rc3Y + itemCardH;
        guiGraphics.fill(col2X, rc3Y, col2X + col2W, rc3Y + itemCardH, hoverCard3 ? 607879926 : 339444470);
        this.renderThinBorder(guiGraphics, col2X, rc3Y, col2W, itemCardH, hoverCard3 ? 979412474 : 440107766);
        guiGraphics.fill(col2X, rc3Y, col2X + 3, rc3Y + itemCardH, -12877066);
        this.drawScaledString(guiGraphics, "XP Estimativ", col2X + 12, rc3Y + 7, 0.5f, -7035976);
        this.drawScaledString(guiGraphics, String.format(Locale.US, "%,d XP", estimatedXp), col2X + 12, rc3Y + 18, 1.0f, -10443270);
        int f3X = col2X + col2W - 38;
        int f3Y = rc3Y + 8;
        guiGraphics.fill(f3X, f3Y, f3X + 30, f3Y + 30, hoverCard3 ? 859538166 : 440107766);
        this.renderThinBorder(guiGraphics, f3X, f3Y, 30, 30, hoverCard3 ? 1717609978 : 861971962);
        this.drawIcon(guiGraphics, new ResourceLocation("egk", "textures/item/icons/star.png"), f3X + 7, f3Y + 7, 16);
        int footerDivY = cardY + cardH - 36;
        guiGraphics.fill(cardX, footerDivY, cardX + cardW, footerDivY + 1, 0x12FFFFFF);
        int footTextY = footerDivY + 8;
        this.drawScaledString(guiGraphics, "Predati bustenii marcati pentru a fi contorizati la payout.", cardX + 12, footTextY, 0.48f, -7035976);
        this.drawScaledString(guiGraphics, "ID Depozitare Forestiera: D-5049-F", cardX + 12, footTextY + 10, 0.42f, -10193781);
        int btnW = 180;
        int btnH = 22;
        int btnX = cardX + cardW - btnW - 12;
        int btnY = footerDivY + 7;
        boolean bl = hoverBtn = virtualMouseX >= btnX && virtualMouseX <= btnX + btnW && virtualMouseY >= btnY && virtualMouseY <= btnY + btnH;
        if (logCount <= 0) {
            int btnBg = 522070331;
            guiGraphics.fill(btnX, btnY, btnX + btnW, btnY + btnH, btnBg);
            btnBorder = 0x12FFFFFF;
            btnText = "INVENTAR GOL";
            btnTextCol = -10193781;
        } else {
            int startColor;
            boolean canClick;
            boolean bl2 = canClick = System.currentTimeMillis() - this.lastActionTime > 1500L;
            int n = canClick ? (hoverBtn ? -16411031 : -872049047) : (startColor = 522070331);
            int endColor = canClick ? (hoverBtn ? -15887224 : -871525240) : 522070331;
            this.fillGradientHorizontal(guiGraphics, btnX, btnY, btnX + btnW, btnY + btnH, startColor, endColor);
            btnBorder = canClick ? (hoverBtn ? -13315175 : -15681151) : 0x12FFFFFF;
            btnText = "PREDA BUSTENII";
            btnTextCol = canClick ? -1 : -10193781;
        }
        this.renderThinBorder(guiGraphics, btnX, btnY, btnW, btnH, btnBorder);
        float btnScale = 0.58f;
        float btnTextY = (float)btnY + ((float)btnH - 9.0f * btnScale) / 2.0f;
        this.drawCenteredScaledString(guiGraphics, btnText, btnX + btnW / 2, (int)btnTextY, btnScale, btnTextCol);
        guiGraphics.pose().popPose();
        super.render(guiGraphics, mouseX, mouseY, partialTick);
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            float scaleX = (float)this.width / 640.0f;
            float scaleY = (float)this.height / 360.0f;
            int mX = (int)(mouseX / (double)scaleX);
            int mY = (int)(mouseY / (double)scaleY);
            int cardX = 80;
            int cardY = 45;
            int cardW = 480;
            int cardH = 250;
            int closeBtnX = cardX + cardW - 32;
            int closeBtnY = cardY + 8;
            if (mX >= closeBtnX && mX <= closeBtnX + 20 && mY >= closeBtnY && mY <= closeBtnY + 20) {
                this.playCloseSound();
                this.onClose();
                return true;
            }
            int footerDivY = cardY + cardH - 36;
            int btnW = 180;
            int btnH = 22;
            int btnX = cardX + cardW - btnW - 12;
            int btnY = footerDivY + 7;
            if (mX >= btnX && mX <= btnX + btnW && mY >= btnY && mY <= btnY + btnH) {
                int logCount = this.countLogsInInventory();
                if (logCount <= 0) {
                    this.playClickSound();
                    return true;
                }
                long now = System.currentTimeMillis();
                if (now - this.lastActionTime > 1500L) {
                    this.lastActionTime = now;
                    this.playSuccessSound();
                    ModNetwork.sendToServer(new PacketRequestPadurarAction("DELIVER_LOGS"));
                    this.onClose();
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 256) {
            this.playCloseSound();
            this.onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void drawRow(GuiGraphics gui, String label, String value, int x, int y, int labelColor, int valueColor) {
        this.drawScaledString(gui, label, x, y, 0.54f, labelColor);
        int valWidth = (int)((float)this.font.width(value) * 0.54f);
        this.drawScaledString(gui, value, x + 152 - valWidth, y, 0.54f, valueColor);
    }

    private String formatCurrency(double val) {
        return String.format(Locale.US, "%,.2f Lei", val).replace(",", "X").replace(".", ",").replace("X", ".");
    }

    private void drawScaledString(GuiGraphics gui, String text, int x, int y, float scale, int color) {
        gui.pose().pushPose();
        gui.pose().translate((float)x, (float)y, 0.0f);
        gui.pose().scale(scale, scale, 1.0f);
        gui.drawString(this.font, text, 0, 0, color, false);
        gui.pose().popPose();
    }

    private void drawCenteredScaledString(GuiGraphics gui, String text, int cx, int y, float scale, int color) {
        gui.pose().pushPose();
        int width = (int)((float)this.font.width(text) * scale);
        gui.pose().translate((float)cx - (float)width / 2.0f, (float)y, 0.0f);
        gui.pose().scale(scale, scale, 1.0f);
        gui.drawString(this.font, text, 0, 0, color, false);
        gui.pose().popPose();
    }

    private void renderThinBorder(GuiGraphics gui, int x, int y, int w, int h, int color) {
        gui.fill(x, y, x + w, y + 1, color);
        gui.fill(x, y + h - 1, x + w, y + h, color);
        gui.fill(x, y, x + 1, y + h, color);
        gui.fill(x + w - 1, y, x + w, y + h, color);
    }

    private void drawRadialGlow(GuiGraphics gui, float cx, float cy, float radius, int color) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder buffer = tesselator.getBuilder();
        buffer.begin(VertexFormat.Mode.TRIANGLE_FAN, DefaultVertexFormat.POSITION_COLOR);
        Matrix4f matrix = gui.pose().last().pose();
        float alpha = (float)(color >> 24 & 0xFF) / 255.0f;
        float red = (float)(color >> 16 & 0xFF) / 255.0f;
        float green = (float)(color >> 8 & 0xFF) / 255.0f;
        float blue = (float)(color & 0xFF) / 255.0f;
        buffer.vertex(matrix, cx, cy, 0.0f).color(red, green, blue, alpha).endVertex();
        int steps = 24;
        for (int i = 0; i <= steps; ++i) {
            float angle = (float)((double)(i * 2) * Math.PI / (double)steps);
            float x = cx + (float)Math.cos(angle) * radius;
            float y = cy + (float)Math.sin(angle) * radius;
            buffer.vertex(matrix, x, y, 0.0f).color(red, green, blue, 0.0f).endVertex();
        }
        tesselator.end();
        RenderSystem.disableBlend();
    }

    private void fillGradientVertical(GuiGraphics gui, int x1, int y1, int x2, int y2, int colorTop, int colorBottom) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder buffer = tesselator.getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        Matrix4f matrix = gui.pose().last().pose();
        float aT = (float)(colorTop >> 24 & 0xFF) / 255.0f;
        float rT = (float)(colorTop >> 16 & 0xFF) / 255.0f;
        float gT = (float)(colorTop >> 8 & 0xFF) / 255.0f;
        float bT = (float)(colorTop & 0xFF) / 255.0f;
        float aB = (float)(colorBottom >> 24 & 0xFF) / 255.0f;
        float rB = (float)(colorBottom >> 16 & 0xFF) / 255.0f;
        float gB = (float)(colorBottom >> 8 & 0xFF) / 255.0f;
        float bB = (float)(colorBottom & 0xFF) / 255.0f;
        buffer.vertex(matrix, (float)x2, (float)y1, 0.0f).color(rT, gT, bT, aT).endVertex();
        buffer.vertex(matrix, (float)x1, (float)y1, 0.0f).color(rT, gT, bT, aT).endVertex();
        buffer.vertex(matrix, (float)x1, (float)y2, 0.0f).color(rB, gB, bB, aB).endVertex();
        buffer.vertex(matrix, (float)x2, (float)y2, 0.0f).color(rB, gB, bB, aB).endVertex();
        tesselator.end();
        RenderSystem.disableBlend();
    }

    private void fillGradientHorizontal(GuiGraphics gui, int x1, int y1, int x2, int y2, int colorLeft, int colorRight) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder buffer = tesselator.getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        Matrix4f matrix = gui.pose().last().pose();
        float aL = (float)(colorLeft >> 24 & 0xFF) / 255.0f;
        float rL = (float)(colorLeft >> 16 & 0xFF) / 255.0f;
        float gL = (float)(colorLeft >> 8 & 0xFF) / 255.0f;
        float bL = (float)(colorLeft & 0xFF) / 255.0f;
        float aR = (float)(colorRight >> 24 & 0xFF) / 255.0f;
        float rR = (float)(colorRight >> 16 & 0xFF) / 255.0f;
        float gR = (float)(colorRight >> 8 & 0xFF) / 255.0f;
        float bR = (float)(colorRight & 0xFF) / 255.0f;
        buffer.vertex(matrix, (float)x2, (float)y1, 0.0f).color(rR, gR, bR, aR).endVertex();
        buffer.vertex(matrix, (float)x1, (float)y1, 0.0f).color(rL, gL, bL, aL).endVertex();
        buffer.vertex(matrix, (float)x1, (float)y2, 0.0f).color(rL, gL, bL, aL).endVertex();
        buffer.vertex(matrix, (float)x2, (float)y2, 0.0f).color(rR, gR, bR, aR).endVertex();
        tesselator.end();
        RenderSystem.disableBlend();
    }

    private void drawIcon(GuiGraphics gui, ResourceLocation loc, int x, int y, int size) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        gui.blit(loc, x, y, 0.0f, 0.0f, size, size, size, size);
    }
}
