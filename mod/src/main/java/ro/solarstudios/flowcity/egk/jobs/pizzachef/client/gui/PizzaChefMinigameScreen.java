package ro.solarstudios.flowcity.egk.jobs.pizzachef.client.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.registries.ModItems;
import ro.solarstudios.flowcity.egk.jobs.pizzachef.client.gui.PizzaChefCatalogScreen;
import ro.solarstudios.flowcity.egk.jobs.pizzachef.network.packet.PacketRequestPizzaChefAction;
import org.joml.Matrix4f;

public class PizzaChefMinigameScreen
extends Screen {
    private static final ResourceLocation ICON_CLIPBOARD = new ResourceLocation("egk", "textures/item/icons/clipboard.png");
    private static final ResourceLocation ICON_TIMER = new ResourceLocation("egk", "textures/item/icons/timer.png");
    private static final ResourceLocation ICON_PACKAGE = new ResourceLocation("egk", "textures/item/icons/package.png");
    private static final ResourceLocation ICON_PIZZA = new ResourceLocation("egk", "textures/item/icons/pizza_delivery.png");
    private final int minigameType;
    private int guiWidth = 280;
    private int guiHeight = 200;
    private int x;
    private int y;
    private boolean isDragging = false;
    private int dragStartX;
    private int dragStartY;
    private int lastDoughRadius = -1;
    private String cachedDoughRadiusStr = "";
    private String lastSelectedToppingType = null;
    private String cachedSelectedToppingTypeStr = "";
    private String lastActivePizzaName = null;
    private String cachedActivePizzaNameStr = "";
    private String cachedTargetRecipeStr = "";
    private String cachedTargetTempStr = "";
    private String cachedTargetTimeStr = "";
    private String cachedTargetTempBakeStr = "";
    private int lastOvenFuel = -1;
    private String cachedOvenFuelStr = "";
    private int lastSetTempInt = -1;
    private String cachedSetTempStr = "";
    private int lastSetTimeInt = -1;
    private String cachedSetTimeStr = "";
    private int lastBakeTempInt = -1;
    private ItemStack cachedPizzaStack;
    private String cachedBakeOvenTempStr = "";
    private int lastBakeFuelInt = -1;
    private String cachedBakeOvenFuelStr = "";
    private int lastOvenRemainingSeconds = -1;
    private String cachedOvenRemainingTimeStr = "";
    private String cachedRecipeNameWithPrefixStr = "";
    private int lastOvenFuelDone = -1;
    private String cachedOvenFuelDoneStr = "";
    private int lastPizzaQualityDone = -1;
    private String cachedPizzaQualityDoneStr = "";
    private float doughRadius = 5.0f;
    private final float targetDoughRadius = 50.0f;
    private int pinX;
    private int pinY;
    private int pinW = 60;
    private int pinH = 14;
    private final List<PlacedTopping> placedToppings = new ArrayList<PlacedTopping>();
    private final List<ToppingChoice> availableChoices = new ArrayList<ToppingChoice>();
    private String selectedToppingType = "";
    private int selectedToppingColor = 0;
    private boolean toppingsInitialized = false;
    private float setTemp = 150.0f;
    private float setTime = 10.0f;
    private int activeDial = 0;
    private boolean ovenStarted = false;
    private int ovenProgressTicks = 0;
    private int totalOvenDurationTicks = 0;
    private float currentOvenTemp = 150.0f;
    private float clientOvenFuel = 50.0f;
    private boolean leftFlapFolded = false;
    private boolean rightFlapFolded = false;
    private boolean bottomFlapFolded = false;
    private boolean lidFolded = false;
    private int flapDragIndex = 0;

    public PizzaChefMinigameScreen(int minigameType) {
        super((Component)Component.literal((String)"Minigame Bucatarie"));
        this.minigameType = minigameType;
    }

    protected void init() {
        float globalScale = 1.35f;
        int scaledWidth = (int)((float)this.width / globalScale);
        int scaledHeight = (int)((float)this.height / globalScale);
        this.x = (scaledWidth - this.guiWidth) / 2;
        this.y = (scaledHeight - this.guiHeight) / 2;
        this.doughRadius = 5.0f;
        this.pinX = this.x + this.guiWidth / 2 - this.pinW / 2;
        this.pinY = this.y + this.guiHeight / 2 - 45;
        if (!this.toppingsInitialized) {
            this.placedToppings.clear();
            this.toppingsInitialized = true;
        }
        this.selectedToppingType = "";
        this.leftFlapFolded = false;
        this.rightFlapFolded = false;
        this.bottomFlapFolded = false;
        this.lidFolded = false;
        this.availableChoices.clear();
        String pizzaName = ClientAccess.pizzaChefActivePizzaName;
        if (pizzaName == null) {
            pizzaName = "";
        }
        if (pizzaName.equalsIgnoreCase("Margherita")) {
            this.availableChoices.add(new ToppingChoice("Sos Rosii", -7667712, "SAUCE"));
            this.availableChoices.add(new ToppingChoice("Mozzarella", -10526881, "CHEESE"));
            this.availableChoices.add(new ToppingChoice("Busuioc", -14789071, "TOPPINGS"));
            this.availableChoices.add(new ToppingChoice("Ulei Masline", -2838729, "TOPPINGS"));
            this.availableChoices.add(new ToppingChoice("Rosii Cherry", -2092705, "TOPPINGS"));
        } else if (pizzaName.equalsIgnoreCase("Pepperoni")) {
            this.availableChoices.add(new ToppingChoice("Sos Rosii", -7667712, "SAUCE"));
            this.availableChoices.add(new ToppingChoice("Mozzarella", -10526881, "CHEESE"));
            this.availableChoices.add(new ToppingChoice("Salam Pepperoni", -8388608, "TOPPINGS"));
            this.availableChoices.add(new ToppingChoice("Ardei Iute", -5103070, "TOPPINGS"));
            this.availableChoices.add(new ToppingChoice("Usturoi", -657956, "TOPPINGS"));
            this.availableChoices.add(new ToppingChoice("Oregano", -11179217, "TOPPINGS"));
        } else if (pizzaName.equalsIgnoreCase("Quattro Formaggi")) {
            this.availableChoices.add(new ToppingChoice("Sos Rosii", -7667712, "SAUCE"));
            this.availableChoices.add(new ToppingChoice("Mozzarella", -10526881, "CHEESE"));
            this.availableChoices.add(new ToppingChoice("Gorgonzola", -12156236, "CHEESE"));
            this.availableChoices.add(new ToppingChoice("Parmezan", -4684277, "CHEESE"));
            this.availableChoices.add(new ToppingChoice("Cheddar", -29696, "CHEESE"));
            this.availableChoices.add(new ToppingChoice("Emmental", -32, "CHEESE"));
        } else {
            this.availableChoices.add(new ToppingChoice("Sos Rosii", -7667712, "SAUCE"));
            this.availableChoices.add(new ToppingChoice("Mozzarella", -10526881, "CHEESE"));
            this.availableChoices.add(new ToppingChoice("Sunca", -3318692, "TOPPINGS"));
            this.availableChoices.add(new ToppingChoice("Ciuperci", -7644629, "TOPPINGS"));
            this.availableChoices.add(new ToppingChoice("Masline", -14013910, "TOPPINGS"));
            this.availableChoices.add(new ToppingChoice("Porumb", -10496, "TOPPINGS"));
            this.availableChoices.add(new ToppingChoice("Bacon", -2937041, "TOPPINGS"));
        }
        if (this.minigameType == 3) {
            this.clientOvenFuel = ClientAccess.pizzaChefOvenFuel;
            if (ClientAccess.pizzaChefOvenCooking) {
                this.ovenStarted = true;
                this.setTemp = ClientAccess.pizzaChefOvenSetTemp;
                this.setTime = ClientAccess.pizzaChefOvenSetTime;
                this.totalOvenDurationTicks = (int)(this.setTime * 20.0f);
                long elapsedMs = System.currentTimeMillis() - ClientAccess.pizzaChefOvenStartTime;
                this.ovenProgressTicks = (int)Math.min((long)this.totalOvenDurationTicks, elapsedMs / 50L);
                float elapsedSec = (float)elapsedMs / 1000.0f;
                this.currentOvenTemp = Math.min(this.setTemp, 150.0f + (this.setTemp - 150.0f) * Math.min(1.0f, elapsedSec / (this.setTime * 0.4f)));
            } else {
                this.ovenStarted = false;
                this.ovenProgressTicks = 0;
            }
            if (ClientAccess.pizzaChefOvenCookingDone) {
                this.ovenStarted = false;
            }
        }
    }

    private int getStockForTopping(ToppingChoice choice) {
        if (choice.stockType.equals("SAUCE")) {
            return ClientAccess.pizzaChefStockSauce;
        }
        if (choice.stockType.equals("CHEESE")) {
            return ClientAccess.pizzaChefStockCheese;
        }
        return ClientAccess.pizzaChefStockToppings;
    }

    private void decrementStockForTopping(ToppingChoice choice) {
        if (choice.stockType.equals("SAUCE")) {
            --ClientAccess.pizzaChefStockSauce;
        } else if (choice.stockType.equals("CHEESE")) {
            --ClientAccess.pizzaChefStockCheese;
        } else {
            --ClientAccess.pizzaChefStockToppings;
        }
    }

    public void tick() {
        super.tick();
        if (this.minigameType == 3) {
            if (ClientAccess.pizzaChefOvenCookingDone) {
                this.ovenStarted = false;
                return;
            }
            if (this.ovenStarted) {
                ++this.ovenProgressTicks;
                this.clientOvenFuel = Math.max(0.0f, this.clientOvenFuel - 0.1f);
                if (this.clientOvenFuel > 0.0f) {
                    double noise = (Math.random() - 0.5) * 6.0;
                    this.currentOvenTemp = (float)((double)this.currentOvenTemp + ((double)((this.setTemp - this.currentOvenTemp) * 0.05f) + noise));
                } else {
                    this.currentOvenTemp = Math.max(20.0f, this.currentOvenTemp - 2.5f);
                }
            }
        }
    }

    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTicks) {
        this.renderBackground(g);
        float globalScale = 1.35f;
        g.pose().pushPose();
        g.pose().scale(globalScale, globalScale, 1.0f);
        int mX = (int)((float)mouseX / globalScale);
        int mY = (int)((float)mouseY / globalScale);
        this.drawRadialGlow(g, this.x + 40, this.y + 40, 100.0f, 183871011);
        this.drawRadialGlow(g, this.x + this.guiWidth - 40, this.y + this.guiHeight - 40, 100.0f, 183452740);
        this.fillGradientVertical(g, this.x, this.y, this.x + this.guiWidth, this.y + this.guiHeight, -299035121, -98956537);
        this.renderThinBorder(g, this.x, this.y, this.guiWidth, this.guiHeight, 586524195);
        g.fill(this.x + 1, this.y + 1, this.x + this.guiWidth - 1, this.y + 32, 572401979);
        g.fill(this.x, this.y + 32, this.x + this.guiWidth, this.y + 33, 871736867);
        g.fill(this.x, this.y + 33, this.x + this.guiWidth, this.y + 34, 361377822);
        String title = "Minigame Pizza";
        String subtitle = "";
        ResourceLocation currentIcon = ICON_PIZZA;
        switch (this.minigameType) {
            case 1: {
                title = "INTINDEREA ALUATULUI";
                subtitle = "Trage de sucitor cu mouse-ul pentru a intinde blatul";
                currentIcon = ICON_PIZZA;
                break;
            }
            case 2: {
                title = "ADAUGARE INGREDIENTE";
                subtitle = "Trage ingredientele din dreapta pe blat (stoc limitat)";
                currentIcon = ICON_CLIPBOARD;
                break;
            }
            case 3: {
                title = "COACERE PIZZA IN CUPTOR";
                subtitle = "Ajusteaza temperatura si timpul. Nu o uita in cuptor!";
                currentIcon = ICON_TIMER;
                break;
            }
            case 4: {
                title = "AMBALARE PIZZA CURENTA";
                subtitle = "Trage colturile cutiei pentru a le plia complet";
                currentIcon = ICON_PACKAGE;
            }
        }
        int iconFrameX = this.x + 8;
        int iconFrameY = this.y + 6;
        g.fill(iconFrameX, iconFrameY, iconFrameX + 20, iconFrameY + 20, 452306467);
        this.renderThinBorder(g, iconFrameX, iconFrameY, 20, 20, 871736867);
        this.drawIcon(g, currentIcon, iconFrameX + 2, iconFrameY + 2, 16);
        this.drawScaledString(g, title, this.x + 34, this.y + 8, 0.44f, -678365);
        this.drawScaledString(g, subtitle, this.x + 34, this.y + 18, 0.58f, -7035976);
        int closeBtnSize = 20;
        int closeBtnX = this.x + this.guiWidth - 6 - closeBtnSize;
        int closeBtnY = this.y + 6;
        boolean hoverClose = mX >= closeBtnX && mX <= closeBtnX + closeBtnSize && mY >= closeBtnY && mY <= closeBtnY + closeBtnSize;
        int closeBgCol = hoverClose ? 871318596 : 336533290;
        int closeBorderCol = hoverClose ? 1089422404 : 0x1AFFFFFF;
        g.fill(closeBtnX, closeBtnY, closeBtnX + closeBtnSize, closeBtnY + closeBtnSize, closeBgCol);
        this.renderThinBorder(g, closeBtnX, closeBtnY, closeBtnSize, closeBtnSize, closeBorderCol);
        float xScale = 1.15f;
        float xTextX = (float)closeBtnX + ((float)closeBtnSize - (float)this.font.width("\u2716") * xScale) / 2.0f;
        float xTextY = (float)closeBtnY + ((float)closeBtnSize - 9.0f * xScale) / 2.0f;
        this.drawScaledString(g, "\u2716", (int)xTextX, (int)xTextY, xScale, hoverClose ? -495247 : -7035976);
        int centerAreaY = this.y + 36;
        int centerAreaH = 135;
        g.fill(this.x + 10, centerAreaY, this.x + this.guiWidth - 10, centerAreaY + centerAreaH, 570557975);
        this.renderThinBorder(g, this.x + 10, centerAreaY, this.guiWidth - 20, centerAreaH, 445263902);
        switch (this.minigameType) {
            case 1: {
                this.renderDoughMinigame(g, mX, mY);
                break;
            }
            case 2: {
                this.renderIngredientsMinigame(g, mX, mY);
                break;
            }
            case 3: {
                this.renderOvenMinigame(g, mX, mY);
                break;
            }
            case 4: {
                this.renderPackagingMinigame(g, mX, mY);
            }
        }
        g.pose().popPose();
        super.render(g, mouseX, mouseY, partialTicks);
    }

    private void renderDoughMinigame(GuiGraphics g, int mx, int my) {
        int centerX = this.x + this.guiWidth / 2;
        int centerY = this.y + 105;
        this.renderThinBorder(g, centerX - 50, centerY - 50, 100, 100, 1727374883);
        g.fill(centerX - 50, centerY - 1, centerX + 50, centerY + 1, 553498958);
        g.fill(centerX - 1, centerY - 50, centerX + 1, centerY + 50, 553498958);
        int r = (int)this.doughRadius;
        g.fill(centerX - r, centerY - r, centerX + r, centerY + r, -861022);
        this.renderThinBorder(g, centerX - r, centerY - r, r * 2, r * 2, -2639235);
        g.fill(this.pinX, this.pinY, this.pinX + this.pinW, this.pinY + this.pinH, -2968436);
        g.fill(this.pinX - 8, this.pinY + 4, this.pinX, this.pinY + 10, -7644629);
        g.fill(this.pinX + this.pinW, this.pinY + 4, this.pinX + this.pinW + 8, this.pinY + 10, -7644629);
        this.renderThinBorder(g, this.pinX, this.pinY, this.pinW, this.pinH, -7644629);
        int btnW = 90;
        int btnH = 16;
        int btnX = this.x + this.guiWidth / 2 - btnW / 2;
        int btnY = this.y + 173;
        this.drawButton(g, btnX, btnY, btnW, btnH, "Gata Blatul", -13726889, mx, my, this.doughRadius > 45.0f);
    }

    private void renderIngredientsMinigame(GuiGraphics g, int mx, int my) {
        int pizzaX = this.x + 25;
        int pizzaY = this.y + 42;
        int pizzaW = 100;
        int pizzaH = 100;
        int pizzaCX = pizzaX + 50;
        int pizzaCY = pizzaY + 50;
        int pSize = ClientAccess.pizzaChefPizzaSize;
        ItemStack held = Minecraft.getInstance().player.getItemInHand(InteractionHand.MAIN_HAND);
        if (held.is((Item)ModItems.PIZZA.get()) && held.getTag() != null) {
            pSize = held.getTag().getInt("pizza_size");
        }
        int r = (int)(50.0f * ((float)pSize / 100.0f));
        g.fill(pizzaX, pizzaY, pizzaX + pizzaW, pizzaY + pizzaH, -15661822);
        this.renderOutline(g, pizzaX, pizzaY, pizzaW, pizzaH, -11920880);
        g.fill(pizzaCX - r, pizzaCY - r, pizzaCX + r, pizzaCY + r, -861022);
        this.renderOutline(g, pizzaCX - r, pizzaCY - r, r * 2, r * 2, -2639235);
        for (PlacedTopping t : this.placedToppings) {
            g.fill(t.tx - 2, t.ty - 2, t.tx + 3, t.ty + 3, t.color);
        }
        int trayX = this.x + 140;
        int trayY = this.y + 54;
        int itemW = 115;
        int itemH = 14;
        this.drawScaledString(g, "Ingrediente:", trayX + 4, this.y + 42, 0.75f, -149170);
        for (int i = 0; i < this.availableChoices.size(); ++i) {
            ToppingChoice choice = this.availableChoices.get(i);
            int stock = this.getStockForTopping(choice);
            if (stock != choice.lastStock) {
                choice.lastStock = stock;
                choice.cachedBtnText = choice.name + " (" + stock + ")";
            }
            int btnY = trayY + i * (itemH + 2);
            this.drawButton(g, trayX, btnY, itemW, itemH, choice.cachedBtnText, choice.color, mx, my, true);
        }
        if (this.selectedToppingType != this.lastSelectedToppingType) {
            this.lastSelectedToppingType = this.selectedToppingType;
            this.cachedSelectedToppingTypeStr = !this.selectedToppingType.isEmpty() ? "Selectat: " + this.selectedToppingType : "Alege ingredient";
        }
        if (!this.selectedToppingType.isEmpty()) {
            this.drawScaledString(g, this.cachedSelectedToppingTypeStr, this.x + 20, this.y + 158, 0.65f, this.selectedToppingColor);
            g.fill(mx - 3, my - 3, mx + 4, my + 4, this.selectedToppingColor);
        } else {
            this.drawScaledString(g, this.cachedSelectedToppingTypeStr, this.x + 20, this.y + 158, 0.65f, -7829368);
        }
        String activePizza = ClientAccess.pizzaChefActivePizzaName;
        if (activePizza == null) {
            activePizza = "";
        }
        if (!activePizza.equals(this.lastActivePizzaName)) {
            this.lastActivePizzaName = activePizza;
            this.cachedActivePizzaNameStr = activePizza;
            this.cachedRecipeNameWithPrefixStr = "Reteta: " + activePizza;
        }
        this.drawScaledString(g, this.cachedRecipeNameWithPrefixStr, this.x + 20, this.y + 148, 0.65f, -2320);
        this.drawButton(g, this.x + 25, this.y + 173, 80, 16, "Catalog", -13726889, mx, my, true);
        this.drawButton(g, this.x + 155, this.y + 173, 100, 16, "Gata Ingrediente", -13726889, mx, my, this.placedToppings.size() >= 2);
    }

    private void renderOvenMinigame(GuiGraphics g, int mx, int my) {
        int setTempInt;
        float targetTemp = this.getTargetTempForPizza(ClientAccess.pizzaChefActivePizzaName);
        float targetTime = this.getTargetTimeForPizza(ClientAccess.pizzaChefActivePizzaName);
        String activePizza = ClientAccess.pizzaChefActivePizzaName;
        if (activePizza == null) {
            activePizza = "";
        }
        if (!activePizza.equals(this.lastActivePizzaName)) {
            this.lastActivePizzaName = activePizza;
            this.cachedActivePizzaNameStr = "Reteta: " + activePizza;
            this.cachedTargetTempBakeStr = "";
        }
        if ((setTempInt = (int)this.setTemp) != this.lastSetTempInt) {
            this.lastSetTempInt = setTempInt;
            this.cachedSetTempStr = setTempInt + " \u00b0C";
        }
        if (ClientAccess.pizzaChefOvenCookingDone) {
            int qualVal;
            int fuelVal = ClientAccess.pizzaChefOvenFuel;
            if (fuelVal != this.lastOvenFuelDone) {
                this.lastOvenFuelDone = fuelVal;
                this.cachedOvenFuelDoneStr = "Combustibil: Infinit";
            }
            if ((qualVal = ClientAccess.pizzaChefQuality) != this.lastPizzaQualityDone) {
                this.lastPizzaQualityDone = qualVal;
                this.cachedPizzaQualityDoneStr = "Calitate pizza: " + qualVal + " stele";
            }
            int panelX = this.x + 30;
            int panelY = this.y + 45;
            int panelW = this.guiWidth - 60;
            int panelH = 85;
            g.fill(panelX, panelY, panelX + panelW, panelY + panelH, 571521409);
            this.renderThinBorder(g, panelX, panelY, panelW, panelH, 859100057);
            g.fill(panelX, panelY, panelX + 3, panelY + panelH, -15681151);
            this.drawCenteredScaledString(g, "PIZZA S-A COPT COMPLET!", panelX + panelW / 2, panelY + 12, 0.85f, -13315175);
            this.drawCenteredScaledString(g, this.cachedOvenFuelDoneStr, panelX + panelW / 2, panelY + 30, 0.75f, -2320);
            this.drawCenteredScaledString(g, this.cachedPizzaQualityDoneStr, panelX + panelW / 2, panelY + 48, 0.85f, -149170);
            int btnW = 140;
            int btnH = 20;
            int btnX = this.x + this.guiWidth / 2 - btnW / 2;
            int btnY = this.y + 142;
            this.drawButton(g, btnX, btnY, btnW, btnH, "Scoate Pizza din Cuptor", -13726889, mx, my, true);
            return;
        }
        if (!this.ovenStarted) {
            int fuelVal;
            int setTimeInt = (int)this.setTime;
            if (setTimeInt != this.lastSetTimeInt) {
                this.lastSetTimeInt = setTimeInt;
                this.cachedSetTimeStr = setTimeInt + " s";
            }
            if ((fuelVal = ClientAccess.pizzaChefOvenFuel) != this.lastOvenFuel) {
                this.lastOvenFuel = fuelVal;
                this.cachedOvenFuelStr = "Combustibil cuptor: Infinit";
            }
            int fuelBarX = this.x + 35;
            int fuelBarY = this.y + 44;
            int fuelBarW = this.guiWidth - 70;
            int fuelBarH = 10;
            g.fill(fuelBarX, fuelBarY, fuelBarX + fuelBarW, fuelBarY + fuelBarH, -16644585);
            this.renderThinBorder(g, fuelBarX, fuelBarY, fuelBarW, fuelBarH, 0x1AFFFFFF);
            float fuelPct = 1.0f;
            this.fillGradientHorizontal(g, fuelBarX + 1, fuelBarY + 1, fuelBarX + 1 + (int)((float)(fuelBarW - 2) * fuelPct), fuelBarY + fuelBarH - 1, -1096636, -678365);
            this.drawCenteredScaledString(g, this.cachedOvenFuelStr, this.x + this.guiWidth / 2, fuelBarY + 2, 0.52f, -1);
            int dial1X = this.x + 35;
            int dial1Y = this.y + 62;
            int dialW = 80;
            int dialH = 48;
            boolean active1 = this.activeDial == 1;
            g.fill(dial1X, dial1Y, dial1X + dialW, dial1Y + dialH, active1 ? 0x22FFFFFF : 0x14FFFFFF);
            this.renderThinBorder(g, dial1X, dial1Y, dialW, dialH, active1 ? 871736867 : 0xDFFFFFF);
            g.fill(dial1X, dial1Y, dial1X + 3, dial1Y + dialH, active1 ? -678365 : -7720930);
            this.drawCenteredScaledString(g, "Temperatura", dial1X + dialW / 2, dial1Y + 5, 0.65f, -7035976);
            this.drawCenteredScaledString(g, this.cachedSetTempStr, dial1X + dialW / 2, dial1Y + 18, 0.95f, -149170);
            this.drawCenteredScaledString(g, "(Trage)", dial1X + dialW / 2, dial1Y + 34, 0.52f, -10193781);
            int dial2X = this.x + this.guiWidth - 35 - dialW;
            boolean active2 = this.activeDial == 2;
            g.fill(dial2X, dial1Y, dial2X + dialW, dial1Y + dialH, active2 ? 0x22FFFFFF : 0x14FFFFFF);
            this.renderThinBorder(g, dial2X, dial1Y, dialW, dialH, active2 ? 871736867 : 0xDFFFFFF);
            g.fill(dial2X, dial1Y, dial2X + 3, dial1Y + dialH, active2 ? -678365 : -7720930);
            this.drawCenteredScaledString(g, "Timp coacere", dial2X + dialW / 2, dial1Y + 5, 0.65f, -7035976);
            this.drawCenteredScaledString(g, this.cachedSetTimeStr, dial2X + dialW / 2, dial1Y + 18, 0.95f, -149170);
            this.drawCenteredScaledString(g, "(Trage)", dial2X + dialW / 2, dial1Y + 34, 0.52f, -10193781);
            this.drawButton(g, this.x + 25, this.y + 155, 80, 20, "Catalog", -13726889, mx, my, true);
            this.drawButton(g, this.x + 155, this.y + 155, 100, 20, "Start Cuptor", -13726889, mx, my, true);
        } else {
            int remainingSec;
            int fuelInt;
            int currentOvenTempInt = (int)(this.currentOvenTemp * 10.0f);
            if (currentOvenTempInt != this.lastBakeTempInt) {
                this.lastBakeTempInt = currentOvenTempInt;
                this.cachedBakeOvenTempStr = String.format("%.1f \u00b0C", Float.valueOf(this.currentOvenTemp));
            }
            if ((fuelInt = (int)this.clientOvenFuel) != this.lastBakeFuelInt) {
                this.lastBakeFuelInt = fuelInt;
                this.cachedBakeOvenFuelStr = "Combustibil: Infinit";
            }
            if ((remainingSec = (this.totalOvenDurationTicks - this.ovenProgressTicks) / 20) != this.lastOvenRemainingSeconds) {
                this.lastOvenRemainingSeconds = remainingSec;
                this.cachedOvenRemainingTimeStr = "Timp ramas: " + Math.max(0, remainingSec) + "s";
            }
            this.drawCenteredScaledString(g, "PIZZA SE COACE IN CUPTOR...", this.x + this.guiWidth / 2, this.y + 42, 0.75f, -149170);
            int ovenWindowX = this.x + 45;
            int ovenWindowY = this.y + 54;
            int ovenWindowSize = 52;
            g.fill(ovenWindowX, ovenWindowY, ovenWindowX + ovenWindowSize, ovenWindowY + ovenWindowSize, -15398395);
            this.fillGradientVertical(g, ovenWindowX + 1, ovenWindowY + 1, ovenWindowX + ovenWindowSize - 1, ovenWindowY + ovenWindowSize - 1, 2012169284, 871736867);
            this.renderThinBorder(g, ovenWindowX, ovenWindowY, ovenWindowSize, ovenWindowSize, -7720930);
            int pizzaCX = ovenWindowX + ovenWindowSize / 2;
            int pizzaCY = ovenWindowY + ovenWindowSize / 2;
            String bState = ClientAccess.pizzaChefBakedState;
            float pSize = ClientAccess.pizzaChefPizzaSize;
            float scale = 2.5f * (pSize / 100.0f);
            int drawX = (int)((float)pizzaCX - 16.0f * scale / 2.0f);
            int drawY = (int)((float)pizzaCY - 16.0f * scale / 2.0f);
            ItemStack pizzaStack = this.getPizzaStack(ClientAccess.pizzaChefActivePizzaName, 2, bState);
            g.pose().pushPose();
            g.pose().translate((float)drawX, (float)drawY, 100.0f);
            g.pose().scale(scale, scale, 1.0f);
            g.renderFakeItem(pizzaStack, 0, 0);
            g.pose().popPose();
            int statX = this.x + 125;
            int statY = this.y + 58;
            int statW = 110;
            int statH = 46;
            g.fill(statX, statY, statX + statW, statY + statH, 0x14FFFFFF);
            this.renderThinBorder(g, statX, statY, statW, statH, 0xDFFFFFF);
            g.fill(statX, statY, statX + 3, statY + statH, -678365);
            this.drawScaledString(g, "TEMP CUPTOR", statX + 8, statY + 5, 0.44f, -7035976);
            int tempColor = Math.abs(this.currentOvenTemp - targetTemp) <= 20.0f ? -13315175 : -495247;
            this.drawScaledString(g, this.cachedBakeOvenTempStr, statX + 8, statY + 12, 0.85f, tempColor);
            int fuelColValBake = this.clientOvenFuel > 20.0f ? -2320 : -495247;
            this.drawScaledString(g, this.cachedBakeOvenFuelStr, statX + 8, statY + 28, 0.58f, fuelColValBake);
            int barX = this.x + 20;
            int barY = this.y + 115;
            int barW = this.guiWidth - 40;
            int barH = 10;
            float pct = (float)this.ovenProgressTicks / (float)this.totalOvenDurationTicks;
            g.fill(barX, barY, barX + barW, barY + barH, -16644585);
            this.renderThinBorder(g, barX, barY, barW, barH, 0x1AFFFFFF);
            if (pct > 0.0f) {
                this.fillGradientHorizontal(g, barX + 1, barY + 1, barX + 1 + (int)((float)(barW - 2) * pct), barY + barH - 1, -15681151, -13315175);
            }
            this.drawCenteredScaledString(g, this.cachedOvenRemainingTimeStr, this.x + this.guiWidth / 2, barY + 12, 0.65f, -1906448);
        }
    }

    private void renderPackagingMinigame(GuiGraphics g, int mx, int my) {
        int centerX = this.x + this.guiWidth / 2;
        int centerY = this.y + 100;
        int baseSize = 40;
        int baseLeft = centerX - baseSize / 2;
        int baseTop = centerY - baseSize / 2;
        g.fill(baseLeft, baseTop, baseLeft + baseSize, baseTop + baseSize, -7644629);
        this.renderOutline(g, baseLeft, baseTop, baseSize, baseSize, -2968436);
        if (!this.lidFolded) {
            int pSize = ClientAccess.pizzaChefPizzaSize;
            String bState = ClientAccess.pizzaChefBakedState;
            ItemStack held = Minecraft.getInstance().player.getItemInHand(InteractionHand.MAIN_HAND);
            if (held.is((Item)ModItems.PIZZA.get()) && held.getTag() != null) {
                pSize = held.getTag().getInt("pizza_size");
                bState = held.getTag().getString("baked_state");
            }
            float scale = 2.2f * ((float)pSize / 100.0f);
            int drawX = (int)((float)centerX - 16.0f * scale / 2.0f);
            int drawY = (int)((float)centerY - 16.0f * scale / 2.0f);
            ItemStack pizzaStack = this.getPizzaStack(ClientAccess.pizzaChefActivePizzaName, 3, bState);
            g.pose().pushPose();
            g.pose().translate((float)drawX, (float)drawY, 100.0f);
            g.pose().scale(scale, scale, 1.0f);
            g.renderFakeItem(pizzaStack, 0, 0);
            g.pose().popPose();
        }
        int lfx = baseLeft - 25;
        int lfy = baseTop + 5;
        int lfw = 20;
        int lfh = 30;
        if (this.leftFlapFolded) {
            g.fill(baseLeft + 2, baseTop + 5, baseLeft + 12, baseTop + 35, -6262720);
        } else {
            g.fill(lfx, lfy, lfx + lfw, lfy + lfh, -7644629);
            this.renderOutline(g, lfx, lfy, lfw, lfh, -2968436);
            this.drawVisualArrow(g, lfx + lfw / 2, lfy + lfh / 2, "RIGHT", -149170);
        }
        int rfx = baseLeft + baseSize + 5;
        int rfy = baseTop + 5;
        int rfw = 20;
        int rfh = 30;
        if (this.rightFlapFolded) {
            g.fill(baseLeft + baseSize - 12, baseTop + 5, baseLeft + baseSize - 2, baseTop + 35, -6262720);
        } else {
            g.fill(rfx, rfy, rfx + rfw, rfy + rfh, -7644629);
            this.renderOutline(g, rfx, rfy, rfw, rfh, -2968436);
            this.drawVisualArrow(g, rfx + rfw / 2, rfy + rfh / 2, "LEFT", -149170);
        }
        int bfx = baseLeft + 5;
        int bfy = baseTop + baseSize + 5;
        int bfw = 30;
        int bfh = 20;
        if (this.bottomFlapFolded) {
            g.fill(baseLeft + 5, baseTop + baseSize - 12, baseLeft + 35, baseTop + baseSize - 2, -6262720);
        } else {
            g.fill(bfx, bfy, bfx + bfw, bfy + bfh, -7644629);
            this.renderOutline(g, bfx, bfy, bfw, bfh, -2968436);
            this.drawVisualArrow(g, bfx + bfw / 2, bfy + bfh / 2, "UP", -149170);
        }
        int lidY = baseTop - 25;
        if (this.lidFolded) {
            g.fill(baseLeft, baseTop, baseLeft + baseSize, baseTop + baseSize, -10733033);
            g.drawCenteredString(this.font, "PIZZA", centerX, baseTop + 16, -149170);
        } else {
            g.fill(baseLeft + 5, lidY, baseLeft + 35, lidY + 20, -7644629);
            this.renderOutline(g, baseLeft + 5, lidY, 30, 20, -2968436);
            this.drawVisualArrow(g, baseLeft + 20, lidY + 10, "DOWN", -149170);
        }
        g.drawString(this.font, "Trage clapele spre centru cu mouse-ul", this.x + 20, this.y + 155, -13144, false);
        int btnW = 90;
        int btnH = 16;
        int btnX = this.x + this.guiWidth / 2 - btnW / 2;
        int btnY = this.y + 173;
        this.drawButton(g, btnX, btnY, btnW, btnH, "Sigileaza Cutia", -13726889, mx, my, this.lidFolded);
    }

    private void drawVisualArrow(GuiGraphics g, int centerX, int centerY, String dir, int color) {
        if (dir.equals("RIGHT")) {
            g.fill(centerX - 6, centerY - 2, centerX + 1, centerY + 3, color);
            g.fill(centerX + 1, centerY - 4, centerX + 2, centerY + 5, color);
            g.fill(centerX + 2, centerY - 3, centerX + 3, centerY + 4, color);
            g.fill(centerX + 3, centerY - 2, centerX + 4, centerY + 3, color);
            g.fill(centerX + 4, centerY - 1, centerX + 5, centerY + 2, color);
            g.fill(centerX + 5, centerY, centerX + 6, centerY + 1, color);
        } else if (dir.equals("LEFT")) {
            g.fill(centerX - 1, centerY - 2, centerX + 6, centerY + 3, color);
            g.fill(centerX, centerY - 4, centerX + 1, centerY + 5, color);
            g.fill(centerX - 1, centerY - 3, centerX, centerY + 4, color);
            g.fill(centerX - 2, centerY - 2, centerX - 1, centerY + 3, color);
            g.fill(centerX - 3, centerY - 1, centerX - 2, centerY + 2, color);
            g.fill(centerX - 4, centerY, centerX - 3, centerY + 1, color);
        } else if (dir.equals("UP")) {
            g.fill(centerX - 2, centerY - 1, centerX + 3, centerY + 6, color);
            g.fill(centerX - 4, centerY, centerX + 5, centerY + 1, color);
            g.fill(centerX - 3, centerY - 1, centerX + 4, centerY, color);
            g.fill(centerX - 2, centerY - 2, centerX + 3, centerY - 1, color);
            g.fill(centerX - 1, centerY - 3, centerX + 2, centerY - 2, color);
            g.fill(centerX, centerY - 4, centerX + 1, centerY - 3, color);
        } else if (dir.equals("DOWN")) {
            g.fill(centerX - 2, centerY - 6, centerX + 3, centerY + 1, color);
            g.fill(centerX - 4, centerY, centerX + 5, centerY + 1, color);
            g.fill(centerX - 3, centerY + 1, centerX + 4, centerY + 2, color);
            g.fill(centerX - 2, centerY + 2, centerX + 3, centerY + 3, color);
            g.fill(centerX - 1, centerY + 3, centerX + 2, centerY + 4, color);
            g.fill(centerX, centerY + 4, centerX + 1, centerY + 5, color);
        }
    }

    private float getTargetTempForPizza(String pizzaName) {
        if (pizzaName.equalsIgnoreCase("Margherita")) {
            return 350.0f;
        }
        if (pizzaName.equalsIgnoreCase("Pepperoni")) {
            return 380.0f;
        }
        if (pizzaName.equalsIgnoreCase("Quattro Formaggi")) {
            return 400.0f;
        }
        return 420.0f;
    }

    private float getTargetTimeForPizza(String pizzaName) {
        if (pizzaName.equalsIgnoreCase("Margherita")) {
            return 15.0f;
        }
        if (pizzaName.equalsIgnoreCase("Pepperoni")) {
            return 20.0f;
        }
        if (pizzaName.equalsIgnoreCase("Quattro Formaggi")) {
            return 25.0f;
        }
        return 30.0f;
    }

    private int calculateToppingsScore() {
        int sauceCount = 0;
        int mozzarellaCount = 0;
        int basilCount = 0;
        int pepperoniCount = 0;
        int chiliCount = 0;
        int gorgonzolaCount = 0;
        int parmesanCount = 0;
        int hamCount = 0;
        int mushroomCount = 0;
        int oliveCount = 0;
        int oliveOilCount = 0;
        int cherryTomatoCount = 0;
        int garlicCount = 0;
        int oreganoCount = 0;
        int cheddarCount = 0;
        int emmentalCount = 0;
        int cornCount = 0;
        int baconCount = 0;
        for (PlacedTopping t : this.placedToppings) {
            if (t.type.equals("Sos Rosii")) {
                ++sauceCount;
                continue;
            }
            if (t.type.equals("Mozzarella")) {
                ++mozzarellaCount;
                continue;
            }
            if (t.type.equals("Busuioc")) {
                ++basilCount;
                continue;
            }
            if (t.type.equals("Salam Pepperoni")) {
                ++pepperoniCount;
                continue;
            }
            if (t.type.equals("Ardei Iute")) {
                ++chiliCount;
                continue;
            }
            if (t.type.equals("Gorgonzola")) {
                ++gorgonzolaCount;
                continue;
            }
            if (t.type.equals("Parmezan")) {
                ++parmesanCount;
                continue;
            }
            if (t.type.equals("Sunca")) {
                ++hamCount;
                continue;
            }
            if (t.type.equals("Ciuperci")) {
                ++mushroomCount;
                continue;
            }
            if (t.type.equals("Masline")) {
                ++oliveCount;
                continue;
            }
            if (t.type.equals("Ulei Masline")) {
                ++oliveOilCount;
                continue;
            }
            if (t.type.equals("Rosii Cherry")) {
                ++cherryTomatoCount;
                continue;
            }
            if (t.type.equals("Usturoi")) {
                ++garlicCount;
                continue;
            }
            if (t.type.equals("Oregano")) {
                ++oreganoCount;
                continue;
            }
            if (t.type.equals("Cheddar")) {
                ++cheddarCount;
                continue;
            }
            if (t.type.equals("Emmental")) {
                ++emmentalCount;
                continue;
            }
            if (t.type.equals("Porumb")) {
                ++cornCount;
                continue;
            }
            if (!t.type.equals("Bacon")) continue;
            ++baconCount;
        }
        String pizzaName = ClientAccess.pizzaChefActivePizzaName;
        if (pizzaName == null) {
            pizzaName = "";
        }
        int deviation = 0;
        if (pizzaName.equalsIgnoreCase("Margherita")) {
            deviation += this.getIngredientDeviation(sauceCount, 2, 4);
            deviation += this.getIngredientDeviation(mozzarellaCount, 2, 4);
            deviation += this.getIngredientDeviation(basilCount, 1, 3);
            deviation += this.getIngredientDeviation(oliveOilCount, 1, 2);
            deviation += this.getIngredientDeviation(cherryTomatoCount, 1, 3);
            deviation += pepperoniCount + chiliCount + gorgonzolaCount + parmesanCount + hamCount + mushroomCount + oliveCount + garlicCount + oreganoCount + cheddarCount + emmentalCount + cornCount + baconCount;
        } else if (pizzaName.equalsIgnoreCase("Pepperoni")) {
            deviation += this.getIngredientDeviation(sauceCount, 2, 4);
            deviation += this.getIngredientDeviation(mozzarellaCount, 2, 4);
            deviation += this.getIngredientDeviation(pepperoniCount, 3, 6);
            deviation += this.getIngredientDeviation(chiliCount, 1, 3);
            deviation += this.getIngredientDeviation(garlicCount, 1, 2);
            deviation += this.getIngredientDeviation(oreganoCount, 1, 3);
            deviation += basilCount + gorgonzolaCount + parmesanCount + hamCount + mushroomCount + oliveCount + oliveOilCount + cherryTomatoCount + cheddarCount + emmentalCount + cornCount + baconCount;
        } else if (pizzaName.equalsIgnoreCase("Quattro Formaggi")) {
            deviation += this.getIngredientDeviation(sauceCount, 1, 2);
            deviation += this.getIngredientDeviation(mozzarellaCount, 2, 4);
            deviation += this.getIngredientDeviation(gorgonzolaCount, 2, 4);
            deviation += this.getIngredientDeviation(parmesanCount, 2, 4);
            deviation += this.getIngredientDeviation(cheddarCount, 1, 3);
            deviation += this.getIngredientDeviation(emmentalCount, 1, 3);
            deviation += basilCount + pepperoniCount + chiliCount + hamCount + mushroomCount + oliveCount + oliveOilCount + cherryTomatoCount + garlicCount + oreganoCount + cornCount + baconCount;
        } else {
            deviation += this.getIngredientDeviation(sauceCount, 2, 4);
            deviation += this.getIngredientDeviation(mozzarellaCount, 2, 4);
            deviation += this.getIngredientDeviation(hamCount, 2, 4);
            deviation += this.getIngredientDeviation(mushroomCount, 2, 4);
            deviation += this.getIngredientDeviation(oliveCount, 2, 4);
            deviation += this.getIngredientDeviation(cornCount, 1, 3);
            deviation += this.getIngredientDeviation(baconCount, 1, 3);
            deviation += basilCount + pepperoniCount + chiliCount + gorgonzolaCount + parmesanCount + oliveOilCount + cherryTomatoCount + garlicCount + oreganoCount + cheddarCount + emmentalCount;
        }
        if (deviation == 0) {
            return 5;
        }
        if (deviation <= 1) {
            return 4;
        }
        if (deviation <= 2) {
            return 3;
        }
        if (deviation <= 4) {
            return 2;
        }
        return 1;
    }

    private int getIngredientDeviation(int count, int min, int max) {
        if (count < min) {
            return min - count;
        }
        if (count > max) {
            return count - max;
        }
        return 0;
    }

    public boolean mouseClicked(double rawMx, double rawMy, int button) {
        int btnY;
        int btnY2;
        int btnX;
        int btnH;
        int btnW;
        int closeBtnX = this.x + this.guiWidth - 15;
        int closeBtnY = this.y + 6;
        float globalScale = 1.35f;
        double mx = rawMx / (double)globalScale;
        double my = rawMy / (double)globalScale;
        if (this.checkHover(closeBtnX, closeBtnY, 10, 10, mx, my)) {
            this.playClickSound();
            this.onClose();
            return true;
        }
        if (this.minigameType == 1) {
            if (this.checkHover(this.pinX, this.pinY, this.pinW, this.pinH, mx, my)) {
                this.isDragging = true;
                this.dragStartX = (int)mx;
                this.dragStartY = (int)my;
                return true;
            }
            btnW = 90;
            btnH = 16;
            btnX = this.x + this.guiWidth / 2 - btnW / 2;
            btnY2 = this.y + 173;
            if (this.doughRadius > 45.0f && this.checkHover(btnX, btnY2, btnW, btnH, mx, my)) {
                float diff;
                this.playClickSound();
                int score = this.doughRadius >= 50.0f ? ((diff = this.doughRadius - 50.0f) <= 3.0f ? 5 : (diff <= 6.0f ? 4 : (diff <= 9.0f ? 3 : (diff <= 12.0f ? 2 : 1)))) : ((diff = 50.0f - this.doughRadius) <= 1.0f ? 5 : (diff <= 2.0f ? 4 : (diff <= 3.0f ? 3 : (diff <= 4.0f ? 2 : 1))));
                this.finishMinigame(score);
                return true;
            }
        }
        if (this.minigameType == 2) {
            int trayX = this.x + 140;
            int trayY = this.y + 54;
            int itemW = 115;
            int itemH = 14;
            for (int i = 0; i < this.availableChoices.size(); ++i) {
                ToppingChoice choice = this.availableChoices.get(i);
                btnY = trayY + i * (itemH + 2);
                if (!this.checkHover(trayX, btnY, itemW, itemH, mx, my)) continue;
                int stock = this.getStockForTopping(choice);
                if (stock > 0) {
                    this.playClickSound();
                    this.selectedToppingType = choice.name;
                    this.selectedToppingColor = choice.color;
                }
                return true;
            }
            int pizzaX = this.x + 25;
            int pizzaY = this.y + 42;
            if (!this.selectedToppingType.isEmpty() && this.checkHover(pizzaX, pizzaY, 100, 100, mx, my)) {
                ToppingChoice matchingChoice = null;
                for (ToppingChoice choice : this.availableChoices) {
                    if (!choice.name.equals(this.selectedToppingType)) continue;
                    matchingChoice = choice;
                    break;
                }
                if (matchingChoice != null && this.getStockForTopping(matchingChoice) > 0) {
                    this.playClickSound();
                    this.decrementStockForTopping(matchingChoice);
                    this.placedToppings.add(new PlacedTopping(this.selectedToppingType, (int)mx, (int)my, this.selectedToppingColor));
                    if (this.getStockForTopping(matchingChoice) <= 0) {
                        this.selectedToppingType = "";
                    }
                }
                return true;
            }
            if (this.checkHover(this.x + 25, this.y + 173, 80, 16, mx, my)) {
                this.playClickSound();
                Minecraft.getInstance().setScreen((Screen)new PizzaChefCatalogScreen(this));
                return true;
            }
            if (this.placedToppings.size() >= 2 && this.checkHover(this.x + 155, this.y + 173, 100, 16, mx, my)) {
                this.playClickSound();
                int score = this.calculateToppingsScore();
                this.finishMinigame(score);
                return true;
            }
        }
        if (this.minigameType == 3) {
            if (ClientAccess.pizzaChefOvenCookingDone) {
                btnW = 120;
                btnX = this.x + this.guiWidth / 2 - btnW / 2;
                btnY2 = this.y + 140;
                btnH = 20;
                if (this.checkHover(btnX, btnY2, btnW, btnH, mx, my)) {
                    this.playClickSound();
                    ModNetwork.sendToServer(new PacketRequestPizzaChefAction("FINISH_STAGE_OVEN_TAKE_OUT"));
                    this.onClose();
                    return true;
                }
            } else if (!ClientAccess.pizzaChefOvenCooking) {
                int dial1X = this.x + 35;
                int dial1Y = this.y + 60;
                if (this.checkHover(dial1X, dial1Y, 80, 45, mx, my)) {
                    this.activeDial = 1;
                    this.isDragging = true;
                    this.dragStartY = (int)my;
                    return true;
                }
                int dial2X = this.x + this.guiWidth - 115;
                if (this.checkHover(dial2X, dial1Y, 80, 45, mx, my)) {
                    this.activeDial = 2;
                    this.isDragging = true;
                    this.dragStartY = (int)my;
                    return true;
                }
                if (this.checkHover(this.x + 25, this.y + 155, 80, 20, mx, my)) {
                    this.playClickSound();
                    Minecraft.getInstance().setScreen((Screen)new PizzaChefCatalogScreen(this));
                    return true;
                }
                if (this.checkHover(this.x + 155, this.y + 155, 100, 20, mx, my)) {
                    this.playClickSound();
                    this.ovenStarted = true;
                    this.currentOvenTemp = 150.0f;
                    this.totalOvenDurationTicks = (int)(this.setTime * 20.0f);
                    this.ovenProgressTicks = 0;
                    ModNetwork.sendToServer(new PacketRequestPizzaChefAction("START_OVEN_COOKING:" + (int)this.setTemp + ":" + (int)this.setTime));
                    return true;
                }
            }
        }
        if (this.minigameType == 4) {
            int baseSize = 40;
            int baseLeft = this.x + this.guiWidth / 2 - baseSize / 2;
            int baseTop = this.y + 100 - baseSize / 2;
            if (!this.leftFlapFolded && this.checkHover(baseLeft - 25, baseTop + 5, 20, 30, mx, my)) {
                this.flapDragIndex = 1;
                this.isDragging = true;
                this.dragStartX = (int)mx;
                return true;
            }
            if (this.leftFlapFolded && !this.rightFlapFolded && this.checkHover(baseLeft + baseSize + 5, baseTop + 5, 20, 30, mx, my)) {
                this.flapDragIndex = 2;
                this.isDragging = true;
                this.dragStartX = (int)mx;
                return true;
            }
            if (this.rightFlapFolded && !this.bottomFlapFolded && this.checkHover(baseLeft + 5, baseTop + baseSize + 5, 30, 20, mx, my)) {
                this.flapDragIndex = 3;
                this.isDragging = true;
                this.dragStartY = (int)my;
                return true;
            }
            if (this.bottomFlapFolded && !this.lidFolded && this.checkHover(baseLeft + 5, baseTop - 25, 30, 20, mx, my)) {
                this.flapDragIndex = 4;
                this.isDragging = true;
                this.dragStartY = (int)my;
                return true;
            }
            int btnW2 = 90;
            int btnH2 = 16;
            int btnX2 = this.x + this.guiWidth / 2 - btnW2 / 2;
            btnY = this.y + 173;
            if (this.lidFolded && this.checkHover(btnX2, btnY, btnW2, btnH2, mx, my)) {
                this.playClickSound();
                this.finishMinigame(5);
                return true;
            }
        }
        return super.mouseClicked(rawMx, rawMy, button);
    }

    public boolean mouseReleased(double rawMx, double rawMy, int button) {
        float globalScale = 1.35f;
        double mx = rawMx / (double)globalScale;
        double my = rawMy / (double)globalScale;
        this.isDragging = false;
        this.activeDial = 0;
        this.flapDragIndex = 0;
        return super.mouseReleased(rawMx, rawMy, button);
    }

    public boolean mouseDragged(double rawMx, double rawMy, int button, double rawDx, double rawDy) {
        float globalScale = 1.35f;
        double mx = rawMx / (double)globalScale;
        double my = rawMy / (double)globalScale;
        double dx = rawDx / (double)globalScale;
        double dy = rawDy / (double)globalScale;
        if (this.isDragging) {
            if (this.minigameType == 1) {
                float delta = (float)(Math.abs(dx) + Math.abs(dy));
                this.doughRadius = Math.min(65.0f, this.doughRadius + delta * 0.015f);
                this.pinX = (int)mx - this.pinW / 2;
                this.pinY = (int)my - this.pinH / 2;
                return true;
            }
            if (this.minigameType == 3 && !ClientAccess.pizzaChefOvenCooking) {
                float delta = (float)(-dy);
                if (this.activeDial == 1) {
                    this.setTemp = Math.max(100.0f, Math.min(450.0f, this.setTemp + delta * 1.5f));
                } else if (this.activeDial == 2) {
                    this.setTime = Math.max(5.0f, Math.min(60.0f, this.setTime + delta * 0.2f));
                }
                return true;
            }
            if (this.minigameType == 4) {
                int baseSize = 40;
                int baseLeft = this.x + this.guiWidth / 2 - baseSize / 2;
                int baseTop = this.y + 100 - baseSize / 2;
                if (this.flapDragIndex == 1 && mx > (double)(baseLeft - 10)) {
                    this.leftFlapFolded = true;
                    this.isDragging = false;
                    this.playClickSound();
                } else if (this.flapDragIndex == 2 && mx < (double)(baseLeft + baseSize + 10)) {
                    this.rightFlapFolded = true;
                    this.isDragging = false;
                    this.playClickSound();
                } else if (this.flapDragIndex == 3 && my < (double)(baseTop + baseSize + 10)) {
                    this.bottomFlapFolded = true;
                    this.isDragging = false;
                    this.playClickSound();
                } else if (this.flapDragIndex == 4 && my > (double)(baseTop - 10)) {
                    this.lidFolded = true;
                    this.isDragging = false;
                    this.playClickSound();
                }
                return true;
            }
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    private void finishMinigame(int score) {
        if (this.minigameType == 2) {
            int sauceCount = 0;
            int cheeseCount = 0;
            int toppingsCount = 0;
            block0: for (PlacedTopping t : this.placedToppings) {
                for (ToppingChoice choice : this.availableChoices) {
                    if (!choice.name.equals(t.type)) continue;
                    if (choice.stockType.equals("SAUCE")) {
                        ++sauceCount;
                        continue block0;
                    }
                    if (choice.stockType.equals("CHEESE")) {
                        ++cheeseCount;
                        continue block0;
                    }
                    if (!choice.stockType.equals("TOPPINGS")) continue block0;
                    ++toppingsCount;
                    continue block0;
                }
            }
            ModNetwork.sendToServer(new PacketRequestPizzaChefAction("FINISH_STAGE_INGREDIENTS:" + sauceCount + ":" + cheeseCount + ":" + toppingsCount + ":" + score));
        } else {
            ModNetwork.sendToServer(new PacketRequestPizzaChefAction("FINISH_STAGE:" + score));
        }
        this.onClose();
    }

    private boolean checkHover(int bx, int by, int bw, int bh, double mx, double my) {
        return mx >= (double)bx && mx <= (double)(bx + bw) && my >= (double)by && my <= (double)(by + bh);
    }

    private void drawButton(GuiGraphics graphics, int bx, int by, int bw, int bh, String text, int color, int mx, int my, boolean enabled) {
        boolean hover = enabled && this.checkHover(bx, by, bw, bh, mx, my);
        int startCol = hover ? color : color & Integer.MAX_VALUE | Integer.MIN_VALUE;
        int endCol = hover ? color | 0x333333 : color & Integer.MAX_VALUE | 0x50000000;
        this.fillGradientHorizontal(graphics, bx, by, bx + bw, by + bh, startCol, endCol);
        this.renderThinBorder(graphics, bx, by, bw, bh, hover ? -1 : 0x40FFFFFF);
        float btnScale = 0.65f;
        float btnTextY = (float)by + ((float)bh - 9.0f * btnScale) / 2.0f;
        this.drawCenteredScaledString(graphics, text, bx + bw / 2, (int)btnTextY, btnScale, -1);
    }

    private void renderThinBorder(GuiGraphics gui, int x, int y, int w, int h, int color) {
        gui.fill(x, y, x + w, y + 1, color);
        gui.fill(x, y + h - 1, x + w, y + h, color);
        gui.fill(x, y, x + 1, y + h, color);
        gui.fill(x + w - 1, y, x + w, y + h, color);
    }

    private void renderOutline(GuiGraphics graphics, int ox, int oy, int ow, int oh, int color) {
        this.renderThinBorder(graphics, ox, oy, ow, oh, color);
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

    private void drawIcon(GuiGraphics gui, ResourceLocation loc, int x, int y, int size) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        gui.blit(loc, x, y, 0.0f, 0.0f, size, size, size, size);
        RenderSystem.disableBlend();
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

    private void playClickSound() {
        Minecraft.getInstance().getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((Holder)SoundEvents.UI_BUTTON_CLICK, (float)1.0f));
    }

    private int getBakedColor(String state) {
        if (state == null) {
            return -861022;
        }
        if (state.equalsIgnoreCase("perfect")) {
            return -18340;
        }
        if (state.equalsIgnoreCase("burnt")) {
            return -12968176;
        }
        return -861022;
    }

    private int getBakedOutlineColor(String state) {
        if (state == null) {
            return -2639235;
        }
        if (state.equalsIgnoreCase("perfect")) {
            return -2913497;
        }
        if (state.equalsIgnoreCase("burnt")) {
            return -14873081;
        }
        return -2639235;
    }

    public boolean isPauseScreen() {
        return false;
    }

    private ItemStack getPizzaStack(String name, int stage, String bakedState) {
        if (this.cachedPizzaStack == null) {
            this.cachedPizzaStack = new ItemStack((ItemLike)ModItems.PIZZA.get());
        }
        CompoundTag tag = this.cachedPizzaStack.getOrCreateTag();
        String currentName = tag.getString("pizza_name");
        int currentStage = tag.getInt("stage");
        String currentBakedState = tag.getString("baked_state");
        if (name == null) {
            name = "";
        }
        if (bakedState == null) {
            bakedState = "";
        }
        if (!name.equals(currentName) || stage != currentStage || !bakedState.equals(currentBakedState)) {
            tag.putString("pizza_name", name);
            tag.putInt("stage", stage);
            tag.putString("baked_state", bakedState);
        }
        return this.cachedPizzaStack;
    }

    private static class ToppingChoice {
        final String name;
        final int color;
        final String stockType;
        int lastStock = -1;
        String cachedBtnText = "";

        ToppingChoice(String name, int color, String stockType) {
            this.name = name;
            this.color = color;
            this.stockType = stockType;
        }
    }

    private static class PlacedTopping {
        final String type;
        final int tx;
        final int ty;
        final int color;

        PlacedTopping(String type, int tx, int ty, int color) {
            this.type = type;
            this.tx = tx;
            this.ty = ty;
            this.color = color;
        }
    }
}
