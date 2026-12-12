package ro.solarstudios.flowcity.fvehicle.client.screen;

import ro.solarstudios.flowcity.fvehicle.client.screen.GasPumpVisual;
import ro.solarstudios.flowcity.fvehicle.inventory.container.GasPumpMenu;
import ro.solarstudios.flowcity.fvehicle.network.PacketHandler;
import ro.solarstudios.flowcity.fvehicle.network.message.MessageGasPumpAction;
import ro.solarstudios.flowcity.fvehicle.network.message.MessageGasPumpAdminSave;
import ro.solarstudios.flowcity.fvehicle.tileentity.GasPumpTileEntity;
import ro.solarstudios.flowcity.fvehicle.util.GasPumpGlobalSettings;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.fluids.capability.templates.FluidTank;
import ro.solarstudios.flowcity.fvehicle.compat.MoneyHelper;

@OnlyIn(value=Dist.CLIENT)
public class GasPumpScreen
extends AbstractContainerScreen<GasPumpMenu> {
    private static final int PANEL_W = 712;
    private static final int PANEL_H = 429;
    private static final int[] DENOMINATIONS = new int[]{500, 200, 100, 50, 20, 10, 5, 1};
    private static final DecimalFormat DEC_TWO;
    private static final DecimalFormat DEC_ONE;
    private static final DecimalFormat DEC_INT;
    private int currentTab = 0;
    private boolean initializedSettings = false;
    private Map<Item, Integer> playerBills = Collections.emptyMap();
    private float scale = 1.0f;
    private float ox = 0.0f;
    private float oy = 0.0f;
    private double currentCustomPrice;
    private double currentCustomLimit;
    private double currentCustomCapacity;
    private boolean currentInfinite;
    private double currentGlobalPrice;
    private double currentGlobalLimit;
    private String tankStatusStr = "Gol";
    private int tankStatusColor = -10099278;
    private float fillRatio = 0.0f;
    private String priceValueStr = "0,00 lei/L";
    private String depositedValueStr = "0,00 lei";
    private String litersPaidValueStr = "0,00 L";
    private String earningsValueStr = "0,00 lei";
    private String localPriceStr = "Implicit";
    private String localLimitStr = "Implicit";
    private String localCapacityStr = "Implicit";
    private String globalPriceStr = "0,00 lei/L";
    private String globalLimitStr = "0 lei";
    private final int[] billCounts = new int[DENOMINATIONS.length];
    private Button tabFuelBtn;
    private Button tabAdminBtn;
    private final List<Button> fuelTabWidgets = new ArrayList<Button>();
    private final List<Button> adminTabWidgets = new ArrayList<Button>();
    private final Button[] billButtons = new Button[DENOMINATIONS.length];
    private Button extractRestBtn;
    private Button closeBtn;
    private Button withdrawProfitBtn;
    private Button infiniteToggleBtn;
    private Button saveSettingsBtn;
    private final List<Button> adminSettingEditWidgets = new ArrayList<Button>();

    public GasPumpScreen(GasPumpMenu container, Inventory playerInventory, Component title) {
        super((AbstractContainerMenu)container, playerInventory, title);
        this.imageWidth = 712;
        this.imageHeight = 429;
    }

    protected void init() {
        super.init();
        this.leftPos = 0;
        this.topPos = 0;
        GasPumpTileEntity gasPump = ((GasPumpMenu)this.menu).getGasPump();
        if (!this.initializedSettings && gasPump != null) {
            this.currentCustomPrice = gasPump.getCustomFuelPrice();
            this.currentCustomLimit = gasPump.getCustomMaxDeposit();
            this.currentCustomCapacity = gasPump.getCustomCapacity();
            this.currentInfinite = gasPump.isInfinite();
            this.currentGlobalPrice = GasPumpGlobalSettings.globalFuelPrice;
            this.currentGlobalLimit = GasPumpGlobalSettings.globalMaxDeposit;
            this.initializedSettings = true;
        }
        if (!this.canAccessAdmin() && this.currentTab == 1) {
            this.currentTab = 0;
        }
        this.computeTransform();
        GasPumpVisual.filtering();
        this.buildWidgets();
        this.refreshState();
    }

    private void computeTransform() {
        float maxW = Math.max(64.0f, (float)this.width - 24.0f);
        float maxH = Math.max(64.0f, Math.min((float)this.height - 20.0f, (float)this.height * 0.88f));
        this.scale = Math.max(0.05f, Math.min(maxW / 712.0f, maxH / 429.0f));
        double guiScale = this.minecraft != null && this.minecraft.getWindow() != null ? Math.max(1.0, this.minecraft.getWindow().getGuiScale()) : 1.0;
        this.ox = (float)((double)Math.round((double)((float)this.width - 712.0f * this.scale) * 0.5 * guiScale) / guiScale);
        this.oy = (float)((double)Math.round((double)((float)this.height - 429.0f * this.scale) * 0.5 * guiScale) / guiScale);
        GasPumpVisual.beginFrame(this.scale);
    }

    private boolean canAccessAdmin() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && ((GasPumpMenu)this.menu).canAccessAdmin((Player)mc.player);
    }

    private boolean canEditSettings() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && ((GasPumpMenu)this.menu).canEditSettings((Player)mc.player);
    }

    private void buildWidgets() {
        this.fuelTabWidgets.clear();
        this.adminTabWidgets.clear();
        this.adminSettingEditWidgets.clear();
        this.tabFuelBtn = (Button)this.addRenderableWidget(this.createTabButton(83, 53, 270, 34, "Alimentare", 0, () -> this.switchTab(0)));
        this.tabAdminBtn = (Button)this.addRenderableWidget(this.createTabButton(361, 53, 270, 34, "Administrare", 1, () -> {
            if (this.canAccessAdmin()) {
                this.switchTab(1);
            }
        }));
        int i = 0;
        while (true) {
            if (i >= DENOMINATIONS.length) {
                this.extractRestBtn = (Button)this.addRenderableWidget(this.createActionIconButton(242, 367, 246, 43, "coins_gold_icon", 25, "Extrage rest", "amber_button", "amber_button_hover", "amber_button_disabled", -1656206, -7702433, this::withdrawChange));
                this.fuelTabWidgets.add(this.extractRestBtn);
                this.closeBtn = (Button)this.addRenderableWidget(this.createActionIconButton(500, 367, 202, 43, "close_icon", 19, "Inchide", "slate_button", "slate_button_hover", "slate_button", -10589320, -10589320, () -> ((GasPumpScreen)this).onClose()));
                this.withdrawProfitBtn = (Button)this.addRenderableWidget(new Button(576, 115, 116, 30, (Component)Component.literal((String)"Retrage profit"), b -> this.withdrawEarnings(), supplier -> (MutableComponent)supplier.get()){

                    protected void renderWidget(GuiGraphics g, int mx, int my, float partial) {
                        String surf = !this.active ? "admin_withdraw_btn_disabled" : (this.isHoveredOrFocused() ? "admin_withdraw_btn_hover" : "admin_withdraw_btn");
                        GasPumpVisual.frame(g, surf, this.getX(), this.getY(), this.getWidth(), this.getHeight());
                        GasPumpVisual.boxCentered(g, "Retrage profit", this.getX(), this.getY(), this.getWidth(), this.getHeight(), 10.8f, this.active ? -1 : -8549479, true);
                    }
                });
                this.adminTabWidgets.add(this.withdrawProfitBtn);
                this.addChipRow(164, 38, new String[]{"-1,0", "-0,1", "+0,1", "+1,0", "R"}, new Runnable[]{() -> this.adjustLocalPrice(-1.0), () -> this.adjustLocalPrice(-0.1), () -> this.adjustLocalPrice(0.1), () -> this.adjustLocalPrice(1.0), () -> {
                    this.currentCustomPrice = -1.0;
                    this.refreshFormattedStrings();
                }});
                this.addChipRow(194, 38, new String[]{"-50", "-10", "+10", "+50", "R"}, new Runnable[]{() -> this.adjustLocalLimit(-50.0), () -> this.adjustLocalLimit(-10.0), () -> this.adjustLocalLimit(10.0), () -> this.adjustLocalLimit(50.0), () -> {
                    this.currentCustomLimit = -1.0;
                    this.refreshFormattedStrings();
                }});
                this.addChipRow(224, 35, new String[]{"-1000", "-100", "-10", "+10", "+100", "+1000", "R"}, new Runnable[]{() -> this.adjustLocalCapacity(-1000.0), () -> this.adjustLocalCapacity(-100.0), () -> this.adjustLocalCapacity(-10.0), () -> this.adjustLocalCapacity(10.0), () -> this.adjustLocalCapacity(100.0), () -> this.adjustLocalCapacity(1000.0), () -> {
                    this.currentCustomCapacity = -1.0;
                    this.refreshFormattedStrings();
                }});
                this.infiniteToggleBtn = (Button)this.addRenderableWidget(new Button(524, 256, 168, 20, (Component)Component.literal((String)"Rezervor nelimitat"), b -> {
                    this.currentInfinite = !this.currentInfinite;
                    this.refreshFormattedStrings();
                }, supplier -> (MutableComponent)supplier.get()){

                    protected void renderWidget(GuiGraphics g, int mx, int my, float partial) {
                        String txt;
                        String surf = GasPumpScreen.this.currentInfinite ? "toggle_on" : "toggle_off";
                        GasPumpVisual.frame(g, surf, this.getX(), this.getY(), this.getWidth(), this.getHeight());
                        if (this.active && this.isHoveredOrFocused()) {
                            g.fill(this.getX() + 3, this.getY() + 2, this.getX() + this.getWidth() - 3, this.getY() + this.getHeight() - 2, 0x18FFFFFF);
                        }
                        String string = txt = GasPumpScreen.this.currentInfinite ? "ACTIV (Nelimitat)" : "INACTIV (Limitat)";
                        int col = !this.active ? -8549479 : (GasPumpScreen.this.currentInfinite ? -1 : -2958106);
                        GasPumpVisual.boxCentered(g, txt, this.getX(), this.getY(), this.getWidth(), this.getHeight(), 9.8f, col, true);
                    }
                });
                this.adminTabWidgets.add(this.infiniteToggleBtn);
                this.adminSettingEditWidgets.add(this.infiniteToggleBtn);
                this.addChipRow(298, 38, new String[]{"-1,0", "-0,1", "+0,1", "+1,0"}, new Runnable[]{() -> {
                    this.currentGlobalPrice = GasPumpScreen.roundTwo(Math.max(0.1, this.currentGlobalPrice - 1.0));
                    this.refreshFormattedStrings();
                }, () -> {
                    this.currentGlobalPrice = GasPumpScreen.roundTwo(Math.max(0.1, this.currentGlobalPrice - 0.1));
                    this.refreshFormattedStrings();
                }, () -> {
                    this.currentGlobalPrice = GasPumpScreen.roundTwo(this.currentGlobalPrice + 0.1);
                    this.refreshFormattedStrings();
                }, () -> {
                    this.currentGlobalPrice = GasPumpScreen.roundTwo(this.currentGlobalPrice + 1.0);
                    this.refreshFormattedStrings();
                }});
                this.addChipRow(326, 38, new String[]{"-50", "-10", "+10", "+50"}, new Runnable[]{() -> {
                    this.currentGlobalLimit = Math.max(0.0, this.currentGlobalLimit - 50.0);
                    this.refreshFormattedStrings();
                }, () -> {
                    this.currentGlobalLimit = Math.max(0.0, this.currentGlobalLimit - 10.0);
                    this.refreshFormattedStrings();
                }, () -> {
                    this.currentGlobalLimit += 10.0;
                    this.refreshFormattedStrings();
                }, () -> {
                    this.currentGlobalLimit += 50.0;
                    this.refreshFormattedStrings();
                }});
                this.saveSettingsBtn = (Button)this.addRenderableWidget(this.createActionIconButton(242, 367, 246, 43, "check_icon", 19, "Salveaza setarile", "primary_button", "primary_button_hover", "primary_button_disabled", -8727297, -11378578, this::saveAdminSettings));
                this.adminTabWidgets.add(this.saveSettingsBtn);
                this.adminSettingEditWidgets.add(this.saveSettingsBtn);
                this.syncTabVisibility();
                return;
            }
            final int slotIdx = i;
            final int denom = DENOMINATIONS[i];
            int row = i / 4;
            int col = i % 4;
            int bx = 242 + col * 117;
            int by = 228 + row * 59;
            Button billBtn = new Button(bx, by, 109, 51, (Component)Component.literal((String)(denom == 1 ? "1 leu" : denom + " lei")), b -> this.depositBanknote(denom), supplier -> (MutableComponent)supplier.get()){

                protected void renderWidget(GuiGraphics g, int mx, int my, float partial) {
                    boolean hovered;
                    int count = GasPumpScreen.this.billCounts[slotIdx];
                    boolean bl = hovered = this.active && this.isHoveredOrFocused();
                    String surf = hovered ? "bill_card_hover" : (count > 0 ? "bill_card_available" : "bill_card");
                    GasPumpVisual.frame(g, surf, this.getX(), this.getY(), this.getWidth(), this.getHeight());
                    GasPumpVisual.spriteRect(g, "bill_" + denom, this.getX() + 6, this.getY() + 8, 44, 36);
                    String unit = denom == 1 ? "1 leu" : denom + " lei";
                    int titleCol = count > 0 ? -1 : -1642762;
                    int countCol = count > 0 ? -10099278 : -6575946;
                    GasPumpVisual.labelMidY(g, unit, (float)this.getX() + 54.0f, (float)this.getY() + 18.0f, 11.2f, titleCol, count > 0);
                    GasPumpVisual.labelMidY(g, "x" + count, (float)this.getX() + 54.0f, (float)this.getY() + 35.0f, 10.5f, countCol, count > 0);
                }
            };
            this.billButtons[i] = (Button)this.addRenderableWidget(billBtn);
            this.fuelTabWidgets.add(billBtn);
            ++i;
        }
    }

    private Button createTabButton(int x, int y, int w, int h, final String label, final int tabIdx, Runnable action) {
        return new Button(x, y, w, h, (Component)Component.literal((String)label), b -> action.run(), supplier -> (MutableComponent)supplier.get()){

            protected void renderWidget(GuiGraphics g, int mx, int my, float partial) {
                boolean hovered;
                boolean selected = GasPumpScreen.this.currentTab == tabIdx;
                boolean bl = hovered = this.active && this.isHoveredOrFocused();
                String surf = selected ? (hovered ? "tab_active_hover" : "tab_active") : (!this.active ? "tab_disabled" : (hovered ? "tab_inactive_hover" : "tab_inactive"));
                GasPumpVisual.frame(g, surf, this.getX(), this.getY(), this.getWidth(), this.getHeight());
                int textCol = selected ? -1 : (!this.active ? -7825756 : (hovered ? -1642505 : -5194552));
                GasPumpVisual.boxCentered(g, label, this.getX(), this.getY(), this.getWidth(), this.getHeight(), 13.5f, textCol, selected);
            }
        };
    }

    private Button createActionIconButton(int x, int y, int w, int h, final String iconName, final int iconSize, final String label, final String normalSurf, final String hoverSurf, final String disabledSurf, final int activeSepCol, final int disabledSepCol, Runnable action) {
        return new Button(x, y, w, h, (Component)Component.literal((String)label), b -> action.run(), supplier -> (MutableComponent)supplier.get()){

            protected void renderWidget(GuiGraphics g, int mx, int my, float partial) {
                String surf = !this.active ? disabledSurf : (this.isHoveredOrFocused() ? hoverSurf : normalSurf);
                GasPumpVisual.frame(g, surf, this.getX(), this.getY(), this.getWidth(), this.getHeight());
                float textSize = 14.0f;
                float textW = GasPumpVisual.textWidth(label, textSize, true);
                float gapLeft = 14.0f;
                float gapRight = 15.0f;
                float groupW = (float)iconSize + gapLeft + 1.0f + gapRight + textW;
                float startX = (float)this.getX() + ((float)this.getWidth() - groupW) * 0.5f;
                float cy = (float)this.getY() + (float)this.getHeight() * 0.5f;
                GasPumpVisual.spriteRect(g, iconName, Math.round(startX), Math.round(cy - (float)iconSize * 0.5f), iconSize, iconSize);
                int sepX = Math.round(startX + (float)iconSize + gapLeft);
                int sepCol = this.active ? activeSepCol : disabledSepCol;
                g.fill(sepX, this.getY() + 10, sepX + 1, this.getY() + this.getHeight() - 10, sepCol);
                int txtCol = this.active ? -1 : -6115654;
                GasPumpVisual.labelMidY(g, label, (float)sepX + 1.0f + gapRight, cy, textSize, txtCol, true);
            }
        };
    }

    private void addChipRow(int y, int chipW, String[] labels, Runnable[] actions) {
        int totalW = labels.length * chipW + (labels.length - 1) * 4;
        int startX = 692 - totalW;
        final float textSize = chipW <= 35 ? 8.6f : 9.2f;
        int i = 0;
        while (i < labels.length) {
            final String lbl = labels[i];
            Runnable act = actions[i];
            int cx = startX + i * (chipW + 4);
            Button chip = (Button)this.addRenderableWidget(new Button(cx, y, chipW, 20, (Component)Component.literal((String)lbl), b -> act.run(), supplier -> (MutableComponent)supplier.get()){

                protected void renderWidget(GuiGraphics g, int mx, int my, float partial) {
                    String surf = this.active && this.isHoveredOrFocused() ? "chip_btn_hover" : "chip_btn";
                    GasPumpVisual.frame(g, surf, this.getX(), this.getY(), this.getWidth(), this.getHeight());
                    int col = this.active ? -1511434 : -9536374;
                    GasPumpVisual.boxCentered(g, lbl, this.getX(), this.getY(), this.getWidth(), this.getHeight(), textSize, col, true);
                }
            });
            this.adminTabWidgets.add(chip);
            this.adminSettingEditWidgets.add(chip);
            ++i;
        }
        return;
    }

    private void switchTab(int tab) {
        if (tab == 1 && !this.canAccessAdmin()) {
            return;
        }
        this.currentTab = tab;
        this.setFocused(null);
        this.syncTabVisibility();
    }

    private void syncTabVisibility() {
        boolean fuel = this.currentTab == 0;
        for (Button b : this.fuelTabWidgets) {
            b.visible = fuel;
        }
        Iterator<Button> iterator = this.adminTabWidgets.iterator();
        while (iterator.hasNext()) {
            Button b;
            b = iterator.next();
            b.visible = !fuel;
        }
        return;
    }

    private static double roundTwo(double v) {
        return (double)Math.round(v * 100.0) / 100.0;
    }

    private void adjustLocalPrice(double delta) {
        double base = this.currentCustomPrice < 0.0 ? Math.max(0.1, this.currentGlobalPrice) : this.currentCustomPrice;
        this.currentCustomPrice = GasPumpScreen.roundTwo(Math.max(0.1, base + delta));
        this.refreshFormattedStrings();
    }

    private void adjustLocalLimit(double delta) {
        double base = this.currentCustomLimit < 0.0 ? Math.max(0.0, this.currentGlobalLimit) : this.currentCustomLimit;
        this.currentCustomLimit = Math.max(0.0, base + delta);
        this.refreshFormattedStrings();
    }

    private void adjustLocalCapacity(double delta) {
        GasPumpTileEntity pump = ((GasPumpMenu)this.menu).getGasPump();
        double defaultLiters = pump != null ? (double)pump.getActiveCapacityMB() / 1000.0 : 100.0;
        double base = this.currentCustomCapacity < 0.0 ? Math.max(10.0, defaultLiters) : this.currentCustomCapacity;
        this.currentCustomCapacity = Math.max(10.0, base + delta);
        this.refreshFormattedStrings();
    }

    private void depositBanknote(int denom) {
        GasPumpTileEntity gasPump = ((GasPumpMenu)this.menu).getGasPump();
        if (gasPump == null) {
            return;
        }
        PacketHandler.instance.sendToServer(new MessageGasPumpAction(gasPump.getBlockPos(), 0, denom));
    }

    private void withdrawChange() {
        GasPumpTileEntity gasPump = ((GasPumpMenu)this.menu).getGasPump();
        if (gasPump != null && !(gasPump.getDepositedMoney() <= 0.001)) {
            PacketHandler.instance.sendToServer(new MessageGasPumpAction(gasPump.getBlockPos(), 1, 0));
            return;
        }
    }

    private void withdrawEarnings() {
        GasPumpTileEntity gasPump = ((GasPumpMenu)this.menu).getGasPump();
        if (gasPump != null && !(gasPump.getAccumulatedEarnings() <= 0.001)) {
            PacketHandler.instance.sendToServer(new MessageGasPumpAction(gasPump.getBlockPos(), 2, 0));
            return;
        }
    }

    private void saveAdminSettings() {
        GasPumpTileEntity gasPump = ((GasPumpMenu)this.menu).getGasPump();
        if (gasPump != null && this.canEditSettings()) {
            PacketHandler.instance.sendToServer(new MessageGasPumpAdminSave(gasPump.getBlockPos(), this.currentCustomPrice, this.currentCustomLimit, this.currentCustomCapacity, this.currentInfinite, this.currentGlobalPrice, this.currentGlobalLimit));
            return;
        }
    }

    public void containerTick() {
        super.containerTick();
        this.refreshState();
    }

    private void refreshState() {
        Minecraft mc = Minecraft.getInstance();
        this.playerBills = mc.player != null ? MoneyHelper.getInventoryBills((Player)mc.player) : Collections.emptyMap();
        boolean adminAccess = this.canAccessAdmin();
        boolean settingsEdit = this.canEditSettings();
        if (this.tabAdminBtn != null) {
            this.tabAdminBtn.active = adminAccess;
        }
        if (!adminAccess && this.currentTab == 1) {
            this.switchTab(0);
        }
        for (int i = 0; i < DENOMINATIONS.length; ++i) {
            int count;
            Item billItem = (Item)MoneyHelper.LEI_VALUES.get(DENOMINATIONS[i]);
            this.billCounts[i] = count = billItem != null ? this.playerBills.getOrDefault(billItem, 0) : 0;
            if (this.billButtons[i] == null) continue;
            this.billButtons[i].active = count > 0;
        }
        GasPumpTileEntity gasPump = ((GasPumpMenu)this.menu).getGasPump();
        if (this.extractRestBtn != null) {
            boolean bl = this.extractRestBtn.active = gasPump != null && gasPump.getDepositedMoney() > 0.001;
        }
        if (this.withdrawProfitBtn != null) {
            this.withdrawProfitBtn.active = adminAccess && gasPump != null && gasPump.getAccumulatedEarnings() > 0.001;
        }
        Iterator<Button> iterator = this.adminSettingEditWidgets.iterator();
        while (true) {
            if (!iterator.hasNext()) {
                this.refreshFormattedStrings();
                return;
            }
            Button b = iterator.next();
            b.active = settingsEdit;
        }
    }

    private void refreshFormattedStrings() {
        GasPumpTileEntity gasPump = ((GasPumpMenu)this.menu).getGasPump();
        if (gasPump == null) {
            return;
        }
        if (gasPump.isInfinite()) {
            this.tankStatusStr = "Nelimitat";
            this.tankStatusColor = -10099278;
            this.fillRatio = 1.0f;
        } else {
            FluidTank tank = gasPump.getTank();
            if (tank != null && !tank.isEmpty() && tank.getCapacity() > 0) {
                double liters = (double)tank.getFluidAmount() / 1000.0;
                double capLiters = (double)tank.getCapacity() / 1000.0;
                this.tankStatusStr = DEC_ONE.format(liters) + " / " + DEC_INT.format(capLiters) + " L";
                this.fillRatio = Math.max(0.0f, Math.min(1.0f, (float)tank.getFluidAmount() / (float)tank.getCapacity()));
                this.tankStatusColor = this.fillRatio < 0.2f ? -278748 : -10099278;
            } else {
                this.tankStatusStr = "Fara carburant";
                this.tankStatusColor = -495247;
                this.fillRatio = 0.0f;
            }
        }
        double price = gasPump.getFuelPrice();
        double balance = gasPump.getDepositedMoney();
        double litersAffordable = price > 0.0 ? balance / price : 0.0;
        this.priceValueStr = DEC_TWO.format(price) + " lei/L";
        this.depositedValueStr = DEC_TWO.format(balance) + " lei";
        this.litersPaidValueStr = DEC_TWO.format(litersAffordable) + " L";
        this.earningsValueStr = DEC_TWO.format(gasPump.getAccumulatedEarnings()) + " lei";
        this.localPriceStr = this.currentCustomPrice >= 0.0 ? DEC_TWO.format(this.currentCustomPrice) + " lei/L" : "Implicit";
        this.localLimitStr = this.currentCustomLimit >= 0.0 ? DEC_INT.format(this.currentCustomLimit) + " lei" : "Implicit";
        this.localCapacityStr = this.currentCustomCapacity >= 0.0 ? DEC_INT.format(this.currentCustomCapacity) + " L" : "Implicit";
        this.globalPriceStr = DEC_TWO.format(this.currentGlobalPrice) + " lei/L";
        this.globalLimitStr = DEC_INT.format(this.currentGlobalLimit) + " lei";
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTicks) {
        this.computeTransform();
        this.renderBackground(g);
        g.fill(0, 0, this.width, this.height, -1341583851);
        int mx = (int)Math.floor(((float)mouseX - this.ox) / this.scale);
        int my = (int)Math.floor(((float)mouseY - this.oy) / this.scale);
        g.pose().pushPose();
        try {
            g.pose().translate(this.ox, this.oy, 0.0f);
            g.pose().scale(this.scale, this.scale, 1.0f);
            this.renderPanelContents(g);
            for (Renderable renderable : this.renderables) {
                renderable.render(g, mx, my, partialTicks);
            }
        }
        finally {
            g.pose().popPose();
        }
    }

    private void renderPanelContents(GuiGraphics g) {
        GasPumpVisual.frame(g, "outer", 0, 0, 712, 429);
        GasPumpVisual.spriteRect(g, "pump_icon", 36, 10, 25, 25);
        float egkX = 70.0f;
        GasPumpVisual.labelMidY(g, "EGK", egkX, 22.5f, 16.5f, -13981466, true);
        float egkW = GasPumpVisual.textWidth("EGK", 16.5f, true);
        float rpX = egkX + egkW + 5.5f;
        GasPumpVisual.labelMidY(g, "Roleplay", rpX, 22.5f, 16.5f, -920071, false);
        float rpW = GasPumpVisual.textWidth("Roleplay", 16.5f, false);
        int headerSepX = Math.round(rpX + rpW + 16.0f);
        g.fill(headerSepX, 11, headerSepX + 1, 34, -12036765);
        GasPumpVisual.labelMidY(g, "Pompa de carburant", (float)headerSepX + 18.0f, 22.5f, 17.0f, -1, true);
        GasPumpVisual.frame(g, "left_card", 10, 105, 220, 310);
        GasPumpVisual.spriteRect(g, "pump_hero", 14, 109, 212, 178);
        GasPumpVisual.spriteRect(g, "drum_icon", 26, 303, 25, 26);
        g.fill(61, 301, 62, 332, -12892075);
        GasPumpVisual.labelMidY(g, "Rezervor", 73.0f, 308.0f, 10.5f, -4536622, false);
        GasPumpVisual.fittedMidY(g, this.tankStatusStr, 73.0f, 325.0f, 145.0f, 14.5f, this.tankStatusColor, true);
        GasPumpVisual.progressBar(g, this.ox, this.oy, this.scale, 22, 339, 196, 11, this.fillRatio);
        GasPumpVisual.spriteRect(g, "coins_mint_icon", 26, 375, 25, 25);
        g.fill(61, 372, 62, 403, -12892075);
        GasPumpVisual.labelMidY(g, "Pret pe litru", 73.0f, 379.0f, 10.5f, -4536622, false);
        GasPumpVisual.fittedMidY(g, this.priceValueStr, 73.0f, 396.0f, 145.0f, 14.5f, -1, true);
        if (this.currentTab == 0) {
            this.renderFuelTabStatic(g);
        } else {
            this.renderAdminTabStatic(g);
        }
    }

    private void renderFuelTabStatic(GuiGraphics g) {
        GasPumpVisual.frame(g, "stat_card", 240, 108, 225, 66);
        GasPumpVisual.spriteRect(g, "cash_stack_icon", 258, 124, 38, 35);
        g.fill(313, 120, 314, 162, -12760489);
        GasPumpVisual.labelMidY(g, "Suma depusa", 327.0f, 126.0f, 11.0f, -3813415, false);
        GasPumpVisual.fittedMidY(g, this.depositedValueStr, 327.0f, 149.0f, 130.0f, 20.0f, -1, true);
        GasPumpVisual.frame(g, "stat_card", 477, 108, 225, 66);
        GasPumpVisual.spriteRect(g, "jerrycan_icon", 497, 122, 36, 37);
        g.fill(552, 120, 553, 162, -12760489);
        GasPumpVisual.labelMidY(g, "Litri achitati", 566.0f, 126.0f, 11.0f, -3813415, false);
        GasPumpVisual.fittedMidY(g, this.litersPaidValueStr, 566.0f, 149.0f, 128.0f, 20.0f, -1, true);
        g.fill(240, 186, 702, 187, -13747385);
        GasPumpVisual.spriteRect(g, "cash_stack_icon", 244, 196, 24, 22);
        g.fill(278, 197, 279, 217, -12760489);
        GasPumpVisual.labelMidY(g, "Depune bancnote din inventar", 289.0f, 207.0f, 13.5f, -1, true);
        g.fill(240, 354, 702, 355, -13747385);
    }

    private void renderAdminTabStatic(GuiGraphics g) {
        GasPumpVisual.frame(g, "admin_profit_card", 240, 108, 462, 44);
        GasPumpVisual.spriteRect(g, "coins_gold_icon", 254, 118, 24, 24);
        g.fill(288, 116, 289, 144, -12760489);
        GasPumpVisual.labelMidY(g, "Profit acumulat", 300.0f, 120.5f, 9.8f, -4536622, false);
        GasPumpVisual.fittedMidY(g, this.earningsValueStr, 300.0f, 137.0f, 266.0f, 14.5f, -10099278, true);
        GasPumpVisual.frame(g, "admin_section_card", 240, 158, 462, 128);
        GasPumpScreen.renderAdminSettingRow(g, "Pret local:", this.localPriceStr, 174.0f, 480.0f);
        GasPumpScreen.renderAdminSettingRow(g, "Limita locala:", this.localLimitStr, 204.0f, 480.0f);
        GasPumpScreen.renderAdminSettingRow(g, "Capacitate:", this.localCapacityStr, 234.0f, 416.0f);
        GasPumpVisual.labelMidY(g, "Rezervor nelimitat local:", 252.0f, 266.0f, 10.2f, -4536622, false);
        GasPumpVisual.frame(g, "admin_global_card", 240, 292, 462, 62);
        GasPumpScreen.renderAdminSettingRow(g, "Pret global:", this.globalPriceStr, 308.0f, 522.0f);
        GasPumpScreen.renderAdminSettingRow(g, "Limita globala:", this.globalLimitStr, 336.0f, 522.0f);
    }

    private static void renderAdminSettingRow(GuiGraphics g, String label, String value, float cy, float rightLimitX) {
        float labelX = 252.0f;
        GasPumpVisual.labelMidY(g, label, labelX, cy, 10.2f, -4536622, false);
        float labelW = GasPumpVisual.textWidth(label, 10.2f, false);
        float valX = Math.max(336.0f, labelX + labelW + 8.0f);
        float maxW = Math.max(24.0f, rightLimitX - valX);
        GasPumpVisual.fittedMidY(g, value, valX, cy, maxW, 10.8f, -1, true);
    }

    protected void renderBg(GuiGraphics g, float partialTicks, int mouseX, int mouseY) {
    }

    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
    }

    protected boolean isHovering(int x, int y, int width, int height, double mouseX, double mouseY) {
        return false;
    }

    protected boolean hasClickedOutside(double mouseX, double mouseY, int guiLeft, int guiTop, int mouseButton) {
        return false;
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        GuiEventListener child;
        this.computeTransform();
        double vx = (mouseX - (double)this.ox) / (double)this.scale;
        double vy = (mouseY - (double)this.oy) / (double)this.scale;
        Iterator iterator = this.children().iterator();
        do {
            if (iterator.hasNext()) continue;
            return false;
        } while (!(child = (GuiEventListener)iterator.next()).mouseClicked(vx, vy, button));
        this.setFocused(child);
        if (button == 0) {
            this.setDragging(true);
        }
        return true;
    }

    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        this.computeTransform();
        double vx = (mouseX - (double)this.ox) / (double)this.scale;
        double vy = (mouseY - (double)this.oy) / (double)this.scale;
        this.setDragging(false);
        return this.getFocused() != null && this.getFocused().mouseReleased(vx, vy, button);
    }

    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        this.computeTransform();
        double vx = (mouseX - (double)this.ox) / (double)this.scale;
        double vy = (mouseY - (double)this.oy) / (double)this.scale;
        return this.getFocused() != null && this.isDragging() && button == 0 && this.getFocused().mouseDragged(vx, vy, button, dragX / (double)this.scale, dragY / (double)this.scale);
    }

    public void removed() {
        GasPumpVisual.clearTextCache();
        super.removed();
    }

    static {
        DecimalFormatSymbols sym = new DecimalFormatSymbols(Locale.ROOT);
        sym.setDecimalSeparator(',');
        sym.setGroupingSeparator('.');
        DEC_TWO = new DecimalFormat("#,##0.00", sym);
        DEC_ONE = new DecimalFormat("#,##0.0", sym);
        DEC_INT = new DecimalFormat("#,##0", sym);
    }
}
