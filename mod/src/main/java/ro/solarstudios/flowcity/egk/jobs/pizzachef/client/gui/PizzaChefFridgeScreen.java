package ro.solarstudios.flowcity.egk.jobs.pizzachef.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.pizzachef.network.packet.PacketBuySupply;

public class PizzaChefFridgeScreen
extends Screen {
    private final int guiWidth = 260;
    private final int guiHeight = 180;
    private int x;
    private int y;
    private int lastStockDough = -1;
    private String cachedDoughStr = "";
    private int lastStockSauce = -1;
    private String cachedSauceStr = "";
    private int lastStockCheese = -1;
    private String cachedCheeseStr = "";
    private int lastStockToppings = -1;
    private String cachedToppingsStr = "";

    public PizzaChefFridgeScreen() {
        super((Component)Component.literal((String)"Frigider Ingrediente"));
    }

    protected void init() {
        float globalScale = 1.35f;
        int scaledWidth = (int)((float)this.width / globalScale);
        int scaledHeight = (int)((float)this.height / globalScale);
        this.x = (scaledWidth - this.guiWidth) / 2;
        this.y = (scaledHeight - this.guiHeight) / 2;
    }

    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTicks) {
        int toppingsStock;
        int cheeseStock;
        int sauceStock;
        this.renderBackground(g);
        float globalScale = 1.35f;
        g.pose().pushPose();
        g.pose().scale(globalScale, globalScale, 1.0f);
        int mX = (int)((float)mouseX / globalScale);
        int mY = (int)((float)mouseY / globalScale);
        int bgColor = -13822449;
        int outlineColor = -678365;
        g.fill(this.x, this.y, this.x + 260, this.y + 180, bgColor);
        this.renderOutline(g, this.x, this.y, 260, 180, outlineColor);
        g.drawCenteredString(this.font, "Aprovizionare Frigider", this.x + 130, this.y + 10, outlineColor);
        g.drawCenteredString(this.font, "Ia ingrediente proaspete pentru pizza (Gratis)", this.x + 130, this.y + 22, -13144);
        int startY = this.y + 40;
        int rowH = 26;
        int doughStock = ClientAccess.pizzaChefStockDough;
        if (doughStock != this.lastStockDough) {
            this.lastStockDough = doughStock;
            this.cachedDoughStr = "Aluat (Stoc: " + doughStock + ")";
        }
        if ((sauceStock = ClientAccess.pizzaChefStockSauce) != this.lastStockSauce) {
            this.lastStockSauce = sauceStock;
            this.cachedSauceStr = "Sos Rosii (Stoc: " + sauceStock + ")";
        }
        if ((cheeseStock = ClientAccess.pizzaChefStockCheese) != this.lastStockCheese) {
            this.lastStockCheese = cheeseStock;
            this.cachedCheeseStr = "Mozzarella (Stoc: " + cheeseStock + ")";
        }
        if ((toppingsStock = ClientAccess.pizzaChefStockToppings) != this.lastStockToppings) {
            this.lastStockToppings = toppingsStock;
            this.cachedToppingsStr = "Toppings (Stoc: " + toppingsStock + ")";
        }
        this.renderIngredientRow(g, startY, this.cachedDoughStr, "Gratis", mX, mY);
        this.renderIngredientRow(g, startY + rowH, this.cachedSauceStr, "Gratis", mX, mY);
        this.renderIngredientRow(g, startY + rowH * 2, this.cachedCheeseStr, "Gratis", mX, mY);
        this.renderIngredientRow(g, startY + rowH * 3, this.cachedToppingsStr, "Gratis", mX, mY);
        int closeBtnW = 60;
        int closeBtnH = 14;
        int closeBtnX = this.x + 130 - closeBtnW / 2;
        int closeBtnY = this.y + 180 - 20;
        this.drawButton(g, closeBtnX, closeBtnY, closeBtnW, closeBtnH, "Inchide", -7667712, mX, mY, true);
        int xBtnX = this.x + 260 - 15;
        int xBtnY = this.y + 5;
        this.drawButton(g, xBtnX, xBtnY, 10, 10, "X", -7667712, mX, mY, true);
        g.pose().popPose();
        super.render(g, mouseX, mouseY, partialTicks);
    }

    private void renderIngredientRow(GuiGraphics g, int rowY, String labelAndStock, String priceText, int mx, int my) {
        g.fill(this.x + 10, rowY, this.x + 260 - 10, rowY + 22, -15070715);
        this.renderOutline(g, this.x + 10, rowY, 240, 22, -7720930);
        g.drawString(this.font, labelAndStock, this.x + 15, rowY + 7, -2320, false);
        g.drawString(this.font, priceText, this.x + 135, rowY + 7, -11141291, false);
        int btn1X = this.x + 175;
        int btn1Y = rowY + 4;
        this.drawButton(g, btn1X, btn1Y, 32, 14, "+1", -13726889, mx, my, true);
        int btn10X = this.x + 210;
        int btn10Y = rowY + 4;
        this.drawButton(g, btn10X, btn10Y, 35, 14, "+10", -13726889, mx, my, true);
    }

    public boolean mouseClicked(double rawMx, double rawMy, int button) {
        float globalScale = 1.35f;
        double mx = rawMx / (double)globalScale;
        double my = rawMy / (double)globalScale;
        int startY = this.y + 40;
        int rowH = 26;
        if (this.checkRowClicks(startY, "DOUGH", mx, my)) {
            return true;
        }
        if (this.checkRowClicks(startY + rowH, "SAUCE", mx, my)) {
            return true;
        }
        if (this.checkRowClicks(startY + rowH * 2, "CHEESE", mx, my)) {
            return true;
        }
        if (this.checkRowClicks(startY + rowH * 3, "TOPPINGS", mx, my)) {
            return true;
        }
        int closeBtnW = 60;
        int closeBtnX = this.x + 130 - closeBtnW / 2;
        int closeBtnY = this.y + 180 - 20;
        int closeBtnH = 14;
        if (this.checkHover(closeBtnX, closeBtnY, closeBtnW, closeBtnH, mx, my)) {
            this.playClickSound();
            this.onClose();
            return true;
        }
        int xBtnX = this.x + 260 - 15;
        int xBtnY = this.y + 5;
        if (this.checkHover(xBtnX, xBtnY, 10, 10, mx, my)) {
            this.playClickSound();
            this.onClose();
            return true;
        }
        return super.mouseClicked(rawMx, rawMy, button);
    }

    private boolean checkRowClicks(int rowY, String type, double mx, double my) {
        int btn1X = this.x + 175;
        int btn1Y = rowY + 4;
        if (this.checkHover(btn1X, btn1Y, 32, 14, mx, my)) {
            this.playClickSound();
            ModNetwork.sendToServer(new PacketBuySupply(type, 1));
            return true;
        }
        int btn10X = this.x + 210;
        int btn10Y = rowY + 4;
        if (this.checkHover(btn10X, btn10Y, 35, 14, mx, my)) {
            this.playClickSound();
            ModNetwork.sendToServer(new PacketBuySupply(type, 10));
            return true;
        }
        return false;
    }

    private boolean checkHover(int bx, int by, int bw, int bh, double mx, double my) {
        return mx >= (double)bx && mx <= (double)(bx + bw) && my >= (double)by && my <= (double)(by + bh);
    }

    private void drawButton(GuiGraphics graphics, int bx, int by, int bw, int bh, String text, int color, int mx, int my, boolean enabled) {
        boolean hover = enabled && this.checkHover(bx, by, bw, bh, mx, my);
        int finalColor = hover ? color : color & Integer.MAX_VALUE | Integer.MIN_VALUE;
        graphics.fill(bx, by, bx + bw, by + bh, finalColor);
        this.renderOutline(graphics, bx, by, bw, bh, -678365);
        graphics.drawCenteredString(this.font, text, bx + bw / 2, by + (bh - 8) / 2, -2320);
    }

    private void renderOutline(GuiGraphics graphics, int ox, int oy, int ow, int oh, int color) {
        graphics.fill(ox, oy, ox + ow, oy + 1, color);
        graphics.fill(ox, oy + oh - 1, ox + ow, oy + oh, color);
        graphics.fill(ox, oy + 1, ox + 1, oy + oh - 1, color);
        graphics.fill(ox + ow - 1, oy + 1, ox + ow, oy + oh - 1, color);
    }

    private void playClickSound() {
        Minecraft.getInstance().getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((Holder)SoundEvents.UI_BUTTON_CLICK, (float)1.0f));
    }

    public boolean isPauseScreen() {
        return false;
    }
}
