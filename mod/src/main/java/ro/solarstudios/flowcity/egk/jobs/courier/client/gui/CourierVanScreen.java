package ro.solarstudios.flowcity.egk.jobs.courier.client.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.registries.ModItems;
import ro.solarstudios.flowcity.egk.jobs.courier.network.packet.PacketRequestCourierAction;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;

public class CourierVanScreen
extends Screen {
    private static final float VIRTUAL_WIDTH = 640.0f;
    private static final float VIRTUAL_HEIGHT = 360.0f;
    private final boolean isAtLoadStation;
    private int cachedPackages = -1;
    private int ticksSinceLastScan = 0;
    private boolean showLostConfirm = false;
    private long lastClickTime = 0L;

    public CourierVanScreen(boolean isAtLoadStation) {
        super((Component)Component.literal((String)"Compartiment Marfa"));
        this.isAtLoadStation = isAtLoadStation;
    }

    protected void init() {
        super.init();
    }

    private int countPackagesInInventory() {
        if (Minecraft.getInstance().player == null) {
            return 0;
        }
        int count = 0;
        Inventory inv = Minecraft.getInstance().player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); ++i) {
            ItemStack stack = inv.getItem(i);
            if (stack.isEmpty() || stack.getItem() != ModItems.COURIER_PACKAGE.get()) continue;
            count += stack.getCount();
        }
        return count;
    }

    public boolean isPauseScreen() {
        return false;
    }

    private void playClickSound() {
        Minecraft.getInstance().getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((Holder)SoundEvents.UI_BUTTON_CLICK, (float)1.0f));
    }

    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        boolean isActionActive;
        int badgeTxtCol;
        int badgeBrd;
        int badgeBg;
        Object statusStr;
        if (this.ticksSinceLastScan++ % 20 == 0 || this.cachedPackages == -1) {
            this.cachedPackages = this.countPackagesInInventory();
        }
        int invPackages = this.cachedPackages;
        float scaleX = (float)this.width / 640.0f;
        float scaleY = (float)this.height / 360.0f;
        int virtualMouseX = (int)((float)mouseX / scaleX);
        int virtualMouseY = (int)((float)mouseY / scaleY);
        this.renderBackground(guiGraphics);
        guiGraphics.pose().pushPose();
        guiGraphics.pose().scale(scaleX, scaleY, 1.0f);
        this.drawRadialGlow(guiGraphics, 320.0f, 180.0f, 160.0f, 184526080);
        int cardW = 340;
        int cardH = 220;
        int cardX = (int)((640.0f - (float)cardW) / 2.0f);
        int cardY = (int)((360.0f - (float)cardH) / 2.0f);
        this.fillGradientVertical(guiGraphics, cardX, cardY, cardX + cardW, cardY + cardH, -301000918, -100333030);
        this.renderThinBorder(guiGraphics, cardX, cardY, cardW, cardH, 0x22FFFFFF);
        guiGraphics.fill(cardX + 1, cardY + 1, cardX + cardW - 1, cardY + 40, 572401979);
        guiGraphics.fill(cardX, cardY + 40, cardX + cardW, cardY + 41, 872391936);
        guiGraphics.fill(cardX, cardY + 41, cardX + cardW, cardY + 42, 366573318);
        int iconFrameX = cardX + 10;
        int iconFrameY = cardY + 8;
        guiGraphics.fill(iconFrameX, iconFrameY, iconFrameX + 24, iconFrameY + 24, 452961536);
        this.renderThinBorder(guiGraphics, iconFrameX, iconFrameY, 24, 24, 871734795);
        this.drawIcon(guiGraphics, new ResourceLocation("egk", "textures/item/icons/package.png"), iconFrameX + 4, iconFrameY + 4, 16);
        this.drawScaledString(guiGraphics, "COMPARTIMENT MARFA", cardX + 40, cardY + 10, 0.44f, -23296);
        this.drawScaledString(guiGraphics, "Vehicul Curierat Cargo", cardX + 40, cardY + 20, 0.8f, -1);
        if (this.isAtLoadStation) {
            statusStr = "DEPOZIT";
            badgeBg = 571521409;
            badgeBrd = 859100057;
            badgeTxtCol = -13315175;
        } else if (ClientAccess.courierVanGuiRemainingAtDest > 0) {
            statusStr = "LIVRARE (" + ClientAccess.courierVanGuiRemainingAtDest + ")";
            badgeBg = 574325494;
            badgeBrd = 861971962;
            badgeTxtCol = -10443270;
        } else {
            statusStr = "TRANZIT";
            badgeBg = 580166584;
            badgeBrd = 865379256;
            badgeTxtCol = -7035976;
        }
        int closeBtnSize = 20;
        int closeBtnX = cardX + cardW - 10 - closeBtnSize;
        int closeBtnY = cardY + (40 - closeBtnSize) / 2;
        int badgeW = 75;
        int badgeH = 16;
        int badgeX = closeBtnX - 6 - badgeW;
        int badgeY = cardY + (40 - badgeH) / 2;
        guiGraphics.fill(badgeX, badgeY, badgeX + badgeW, badgeY + badgeH, badgeBg);
        this.renderThinBorder(guiGraphics, badgeX, badgeY, badgeW, badgeH, badgeBrd);
        float badgeScale = 0.55f;
        float badgeTxtY = (float)badgeY + ((float)badgeH - 9.0f * badgeScale) / 2.0f;
        this.drawCenteredScaledString(guiGraphics, (String)statusStr, badgeX + badgeW / 2, (int)badgeTxtY, badgeScale, badgeTxtCol);
        boolean hoverClose = virtualMouseX >= closeBtnX && virtualMouseX <= closeBtnX + closeBtnSize && virtualMouseY >= closeBtnY && virtualMouseY <= closeBtnY + closeBtnSize;
        int closeBgCol = hoverClose ? 871318596 : 336533290;
        int closeBorderCol = hoverClose ? 1089422404 : 0x1AFFFFFF;
        guiGraphics.fill(closeBtnX, closeBtnY, closeBtnX + closeBtnSize, closeBtnY + closeBtnSize, closeBgCol);
        this.renderThinBorder(guiGraphics, closeBtnX, closeBtnY, closeBtnSize, closeBtnSize, closeBorderCol);
        float xScale = 1.3f;
        float xTextX = (float)closeBtnX + ((float)closeBtnSize - (float)this.font.width("\u2716") * xScale) / 2.0f;
        float xTextY = (float)closeBtnY + ((float)closeBtnSize - 9.0f * xScale) / 2.0f;
        this.drawScaledString(guiGraphics, "\u2716", (int)xTextX, (int)xTextY, xScale, hoverClose ? -495247 : -7035976);
        int contentY = cardY + 50;
        isActionActive = ClientAccess.courierActionTicksRemaining > 0 && !ClientAccess.courierActionType.isEmpty();
        if (isActionActive) {
            int totalTicks = ClientAccess.courierActionTotalTicks > 0 ? ClientAccess.courierActionTotalTicks : 60;
            int ticksRemaining = ClientAccess.courierActionTicksRemaining;
            int progressPercent = (int)((double)(totalTicks - ticksRemaining) / (double)totalTicks * 100.0);
            progressPercent = Math.max(0, Math.min(100, progressPercent));
            String actionWord = ClientAccess.courierActionType.equalsIgnoreCase("LOAD") ? "Incarcare" : "Descarcare";
            String actionTitle = actionWord + " colet in curs...";
            this.drawCenteredScaledString(guiGraphics, actionTitle, cardX + cardW / 2, contentY + 25, 0.9f, -23296);
            int pBarW = 240;
            int pBarH = 14;
            int pBarX = cardX + (cardW - pBarW) / 2;
            int pBarY = contentY + 50;
            guiGraphics.fill(pBarX, pBarY, pBarX + pBarW, pBarY + pBarH, -16644585);
            this.renderThinBorder(guiGraphics, pBarX, pBarY, pBarW, pBarH, 0x1AFFFFFF);
            int fillW = (int)((double)(pBarW - 2) * ((double)progressPercent / 100.0));
            if (fillW > 0) {
                this.fillGradientHorizontal(guiGraphics, pBarX + 1, pBarY + 1, pBarX + 1 + fillW, pBarY + pBarH - 1, -23296, -680437);
            }
            this.drawCenteredScaledString(guiGraphics, progressPercent + "%", cardX + cardW / 2, pBarY + 3, 0.7f, -1);
            String tipText = "Te rugam sa ramai langa duba pana la finalizare.";
            this.drawCenteredScaledString(guiGraphics, tipText, cardX + cardW / 2, pBarY + 24, 0.55f, -7035976);
        } else {
            int statBoxW = 310;
            int statBoxH = 48;
            int statBoxX = cardX + (cardW - statBoxW) / 2;
            int statBoxY = contentY + 5;
            guiGraphics.fill(statBoxX, statBoxY, statBoxX + statBoxW, statBoxY + statBoxH, 0x14FFFFFF);
            this.renderThinBorder(guiGraphics, statBoxX, statBoxY, statBoxW, statBoxH, 0xDFFFFFF);
            guiGraphics.fill(statBoxX, statBoxY, statBoxX + 3, statBoxY + statBoxH, -23296);
            this.drawIcon(guiGraphics, new ResourceLocation("egk", "textures/item/icons/package.png"), statBoxX + 15, statBoxY + 16, 16);
            this.drawScaledString(guiGraphics, "Colete in duba:", statBoxX + 38, statBoxY + 12, 0.58f, -7035976);
            String dubaCargo = ClientAccess.courierLoadedPackages + " / " + ClientAccess.courierMaxPackages;
            this.drawScaledString(guiGraphics, dubaCargo, statBoxX + 38, statBoxY + 22, 0.9f, -1);
            this.drawIcon(guiGraphics, new ResourceLocation("egk", "textures/item/icons/user.png"), statBoxX + 175, statBoxY + 16, 16);
            this.drawScaledString(guiGraphics, "Colete in inventar:", statBoxX + 198, statBoxY + 12, 0.58f, -7035976);
            String invCargo = String.valueOf(invPackages);
            this.drawScaledString(guiGraphics, invCargo, statBoxX + 198, statBoxY + 22, 0.9f, -1);
            int btnW = 145;
            int btnH = 24;
            int btn1X = cardX + 20;
            int btn1Y = contentY + 68;
            int btn2X = cardX + cardW - 20 - btnW;
            int btn2Y = contentY + 68;
            boolean canLoad = this.isAtLoadStation && ClientAccess.courierLoadedPackages < ClientAccess.courierMaxPackages && invPackages > 0;
            this.drawActionButton(guiGraphics, btn1X, btn1Y, btnW, btnH, "Incarca Colet", -15681151, -16411031, virtualMouseX, virtualMouseY, canLoad);
            boolean canUnload = ClientAccess.courierLoadedPackages > 0 && ClientAccess.courierVanGuiRemainingAtDest > 0;
            this.drawActionButton(guiGraphics, btn2X, btn2Y, btnW, btnH, "Descarca Colet", -12877066, -14326805, virtualMouseX, virtualMouseY, canUnload);
            int btn3X = cardX + (cardW - btnW) / 2;
            int btn3Y = contentY + 102;
            boolean canReportLost = ClientAccess.courierVanGuiRemainingAtDest > 0;
            this.drawActionButton(guiGraphics, btn3X, btn3Y, btnW, btnH, "Colet Pierdut", -1096636, -2349530, virtualMouseX, virtualMouseY, canReportLost);
        }
        if (this.showLostConfirm) {
            guiGraphics.fill(cardX, cardY, cardX + cardW, cardY + cardH, -872084966);
            int boxW = 200;
            int boxH = 90;
            int boxX = cardX + (cardW - boxW) / 2;
            int boxY = cardY + (cardH - boxH) / 2;
            this.fillGradientVertical(guiGraphics, boxX, boxY, boxX + boxW, boxY + boxH, -14800581, -15788246);
            this.renderThinBorder(guiGraphics, boxX, boxY, boxW, boxH, -1096636);
            this.drawCenteredScaledString(guiGraphics, "RAPORTARE COLET PIERDUT", boxX + boxW / 2, boxY + 12, 0.65f, -1096636);
            this.drawCenteredScaledString(guiGraphics, "Confirmi pierderea coletului?", boxX + boxW / 2, boxY + 28, 0.75f, -1);
            this.drawCenteredScaledString(guiGraphics, "(Vei fi penalizat la plata)", boxX + boxW / 2, boxY + 40, 0.6f, -7035976);
            int subBtnW = 60;
            int subBtnH = 18;
            int yesX = boxX + 30;
            int yesY = boxY + 58;
            int noX = boxX + boxW - 30 - subBtnW;
            int noY = boxY + 58;
            this.drawActionButton(guiGraphics, yesX, yesY, subBtnW, subBtnH, "Da", -1096636, -2349530, virtualMouseX, virtualMouseY, true);
            this.drawActionButton(guiGraphics, noX, noY, subBtnW, subBtnH, "Nu", -12102295, -13418155, virtualMouseX, virtualMouseY, true);
        }
        this.drawScaledString(guiGraphics, "COURIER SYSTEM \u2022 SECURED TERMINAL", cardX + 12, cardY + cardH - 12, 0.4f, -10193781);
        guiGraphics.pose().popPose();
        super.render(guiGraphics, mouseX, mouseY, partialTick);
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            boolean isActionActive;
            float scaleX = (float)this.width / 640.0f;
            float scaleY = (float)this.height / 360.0f;
            int mX = (int)(mouseX / (double)scaleX);
            int mY = (int)(mouseY / (double)scaleY);
            int cardW = 340;
            int cardH = 220;
            int cardX = (int)((640.0f - (float)cardW) / 2.0f);
            int cardY = (int)((360.0f - (float)cardH) / 2.0f);
            int closeBtnSize = 20;
            int closeBtnX = cardX + cardW - 10 - closeBtnSize;
            int closeBtnY = cardY + (40 - closeBtnSize) / 2;
            if (mX >= closeBtnX && mX <= closeBtnX + closeBtnSize && mY >= closeBtnY && mY <= closeBtnY + closeBtnSize) {
                this.playClickSound();
                this.onClose();
                return true;
            }
            if (this.showLostConfirm) {
                int boxW = 200;
                int boxH = 90;
                int boxX = cardX + (cardW - boxW) / 2;
                int boxY = cardY + (cardH - boxH) / 2;
                int subBtnW = 60;
                int subBtnH = 18;
                int yesX = boxX + 30;
                int yesY = boxY + 58;
                int noX = boxX + boxW - 30 - subBtnW;
                int noY = boxY + 58;
                if (mX >= yesX && mX <= yesX + subBtnW && mY >= yesY && mY <= yesY + subBtnH) {
                    this.playClickSound();
                    this.showLostConfirm = false;
                    ModNetwork.sendToServer(new PacketRequestCourierAction("REPORT_LOST"));
                    this.onClose();
                    return true;
                }
                if (mX >= noX && mX <= noX + subBtnW && mY >= noY && mY <= noY + subBtnH) {
                    this.playClickSound();
                    this.showLostConfirm = false;
                    return true;
                }
                return true;
            }
            isActionActive = ClientAccess.courierActionTicksRemaining > 0 && !ClientAccess.courierActionType.isEmpty();
            if (!isActionActive) {
                boolean canReportLost;
                boolean canUnload;
                boolean canLoad;
                int contentY = cardY + 50;
                int btnW = 145;
                int btnH = 24;
                int btn1X = cardX + 20;
                int btn1Y = contentY + 68;
                int btn2X = cardX + cardW - 20 - btnW;
                int btn2Y = contentY + 68;
                int btn3X = cardX + (cardW - btnW) / 2;
                int btn3Y = contentY + 102;
                int invPackages = this.cachedPackages != -1 ? this.cachedPackages : this.countPackagesInInventory();
                canLoad = this.isAtLoadStation && ClientAccess.courierLoadedPackages < ClientAccess.courierMaxPackages && invPackages > 0;
                if (canLoad && mX >= btn1X && mX <= btn1X + btnW && mY >= btn1Y && mY <= btn1Y + btnH) {
                    long now = System.currentTimeMillis();
                    if (now - this.lastClickTime < 1000L) {
                        return false;
                    }
                    this.lastClickTime = now;
                    this.playClickSound();
                    ModNetwork.sendToServer(new PacketRequestCourierAction("LOAD_PACKAGE"));
                    return true;
                }
                canUnload = ClientAccess.courierLoadedPackages > 0 && ClientAccess.courierVanGuiRemainingAtDest > 0;
                if (canUnload && mX >= btn2X && mX <= btn2X + btnW && mY >= btn2Y && mY <= btn2Y + btnH) {
                    long now = System.currentTimeMillis();
                    if (now - this.lastClickTime < 1000L) {
                        return false;
                    }
                    this.lastClickTime = now;
                    this.playClickSound();
                    ModNetwork.sendToServer(new PacketRequestCourierAction("UNLOAD_PACKAGE"));
                    return true;
                }
                canReportLost = ClientAccess.courierVanGuiRemainingAtDest > 0;
                if (canReportLost && mX >= btn3X && mX <= btn3X + btnW && mY >= btn3Y && mY <= btn3Y + btnH) {
                    this.playClickSound();
                    this.showLostConfirm = true;
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 256) {
            this.playClickSound();
            this.onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void drawActionButton(GuiGraphics gui, int bx, int by, int bw, int bh, String text, int colorStart, int colorEnd, int mx, int my, boolean enabled) {
        int textCol;
        int borderCol;
        int finalColorEnd;
        int finalColorStart;
        boolean pressed;
        boolean hover = enabled && mx >= bx && mx <= bx + bw && my >= by && my <= by + bh;
        pressed = hover && GLFW.glfwGetMouseButton((long)Minecraft.getInstance().getWindow().getWindow(), (int)0) == 1;
        finalColorStart = enabled ? (pressed ? this.darkenColor(colorStart) : (hover ? colorStart : colorStart & Integer.MAX_VALUE | 0x33000000)) : (522070331);
        finalColorEnd = enabled ? (pressed ? this.darkenColor(colorEnd) : (hover ? colorEnd : colorEnd & Integer.MAX_VALUE | 0x33000000)) : (522070331);
        borderCol = enabled ? (hover ? -1 : 0x33FFFFFF) : (0x12FFFFFF);
        textCol = enabled ? (hover ? -1 : -4473925) : (-10193781);
        int btnRenderY = hover ? (pressed ? by + 1 : by - 1) : by;
        this.fillGradientHorizontal(gui, bx, btnRenderY, bx + bw, btnRenderY + bh, finalColorStart, finalColorEnd);
        this.renderThinBorder(gui, bx, btnRenderY, bw, bh, borderCol);
        float textScale = 0.58f;
        float textY = (float)btnRenderY + ((float)bh - 9.0f * textScale) / 2.0f;
        this.drawCenteredScaledString(gui, text, bx + bw / 2, (int)textY, textScale, textCol);
    }

    private int darkenColor(int color) {
        int a = color >> 24 & 0xFF;
        int r = (int)((double)(color >> 16 & 0xFF) * 0.75);
        int g = (int)((double)(color >> 8 & 0xFF) * 0.75);
        int b = (int)((double)(color & 0xFF) * 0.75);
        return a << 24 | r << 16 | g << 8 | b;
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
        RenderSystem.disableBlend();
    }
}
