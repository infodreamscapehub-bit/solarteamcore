package ro.solarstudios.flowcity.egk.mecanic.client.gui;

import ro.solarstudios.flowcity.fvehicle.init.ModItems;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import ro.solarstudios.flowcity.egk.mecanic.client.ClientAccess;
import ro.solarstudios.flowcity.egk.mecanic.network.ModNetwork;
import ro.solarstudios.flowcity.egk.mecanic.network.packet.C2S_SavePricesPacket;

public class AdminPricesScreen
extends Screen {
    private int guiLeft;
    private int guiTop;
    private static final int GUI_WIDTH = 300;
    private static final int GUI_HEIGHT = 220;
    private int viewportX;
    private int viewportY;
    private int viewportW;
    private int viewportH;
    private double scrollAmount = 0.0;
    private boolean isDraggingScrollbar = false;
    private static final int ROW_HEIGHT = 22;
    private final Map<String, EditBox> editBoxes = new HashMap<String, EditBox>();
    private final Map<String, Boolean> enabledStates = new HashMap<String, Boolean>();
    private final List<PriceRow> priceRows = new ArrayList<PriceRow>();
    private ItemStack hoveredItemStack = ItemStack.EMPTY;

    public AdminPricesScreen() {
        super((Component)Component.literal((String)"Configurare Preturi eMecanic"));
        this.priceRows.add(new PriceRow("Distan\u021b\u0103 Max Editare", "max_edit_distance", 30.0, new ItemStack((ItemLike)Items.COMPASS)));
        this.priceRows.add(new PriceRow("Schimbare Culoare", "color_change", 500.0, new ItemStack((ItemLike)ModItems.SPRAY_CAN.get())));
        this.priceRows.add(new PriceRow("Culoare Roti", "wheel_color_change", 300.0, new ItemStack((ItemLike)ModItems.SPRAY_CAN.get())));
        this.priceRows.add(new PriceRow("Motor Standard (Fier)", ((Item)ModItems.IRON_SMALL_ENGINE.get()).getDescriptionId(), 5000.0, new ItemStack((ItemLike)ModItems.IRON_SMALL_ENGINE.get())));
        this.priceRows.add(new PriceRow("Motor Cupru", ((Item)ModItems.COOPER_SMALL_ENGINE.get()).getDescriptionId(), 4000.0, new ItemStack((ItemLike)ModItems.COOPER_SMALL_ENGINE.get())));
        this.priceRows.add(new PriceRow("Motor Aur", ((Item)ModItems.GOLD_SMALL_ENGINE.get()).getDescriptionId(), 7500.0, new ItemStack((ItemLike)ModItems.GOLD_SMALL_ENGINE.get())));
        this.priceRows.add(new PriceRow("Motor Diamant", ((Item)ModItems.DIAMOND_SMALL_ENGINE.get()).getDescriptionId(), 12000.0, new ItemStack((ItemLike)ModItems.DIAMOND_SMALL_ENGINE.get())));
        this.priceRows.add(new PriceRow("Motor Smarald", ((Item)ModItems.EMERALD_SMALL_ENGINE.get()).getDescriptionId(), 15000.0, new ItemStack((ItemLike)ModItems.EMERALD_SMALL_ENGINE.get())));
        this.priceRows.add(new PriceRow("Motor Ametist", ((Item)ModItems.AMETHYST_SMALL_ENGINE.get()).getDescriptionId(), 18000.0, new ItemStack((ItemLike)ModItems.AMETHYST_SMALL_ENGINE.get())));
        this.priceRows.add(new PriceRow("Motor Netherite", ((Item)ModItems.NETHERITE_SMALL_ENGINE.get()).getDescriptionId(), 20000.0, new ItemStack((ItemLike)ModItems.NETHERITE_SMALL_ENGINE.get())));
        this.priceRows.add(new PriceRow("Motor Mare Fier", ((Item)ModItems.IRON_LARGE_ENGINE.get()).getDescriptionId(), 8000.0, new ItemStack((ItemLike)ModItems.IRON_LARGE_ENGINE.get())));
        this.priceRows.add(new PriceRow("Motor Mare Cupru", ((Item)ModItems.COOPER_LARGE_ENGINE.get()).getDescriptionId(), 6000.0, new ItemStack((ItemLike)ModItems.COOPER_LARGE_ENGINE.get())));
        this.priceRows.add(new PriceRow("Motor Mare Aur", ((Item)ModItems.GOLD_LARGE_ENGINE.get()).getDescriptionId(), 11000.0, new ItemStack((ItemLike)ModItems.GOLD_LARGE_ENGINE.get())));
        this.priceRows.add(new PriceRow("Motor Mare Diamant", ((Item)ModItems.DIAMOND_LARGE_ENGINE.get()).getDescriptionId(), 18000.0, new ItemStack((ItemLike)ModItems.DIAMOND_LARGE_ENGINE.get())));
        this.priceRows.add(new PriceRow("Motor Mare Smarald", ((Item)ModItems.EMERALD_LARGE_ENGINE.get()).getDescriptionId(), 22000.0, new ItemStack((ItemLike)ModItems.EMERALD_LARGE_ENGINE.get())));
        this.priceRows.add(new PriceRow("Motor Mare Ametist", ((Item)ModItems.AMETHYST_LARGE_ENGINE.get()).getDescriptionId(), 26000.0, new ItemStack((ItemLike)ModItems.AMETHYST_LARGE_ENGINE.get())));
        this.priceRows.add(new PriceRow("Motor Mare Netherite", ((Item)ModItems.NETHERITE_LARGE_ENGINE.get()).getDescriptionId(), 30000.0, new ItemStack((ItemLike)ModItems.NETHERITE_LARGE_ENGINE.get())));
        this.priceRows.add(new PriceRow("Motor Electric Fier", ((Item)ModItems.IRON_ELECTRIC_ENGINE.get()).getDescriptionId(), 6000.0, new ItemStack((ItemLike)ModItems.IRON_ELECTRIC_ENGINE.get())));
        this.priceRows.add(new PriceRow("Motor Electric Cupru", ((Item)ModItems.COOPER_ELECTRIC_ENGINE.get()).getDescriptionId(), 5000.0, new ItemStack((ItemLike)ModItems.COOPER_ELECTRIC_ENGINE.get())));
        this.priceRows.add(new PriceRow("Motor Electric Aur", ((Item)ModItems.GOLD_ELECTRIC_ENGINE.get()).getDescriptionId(), 9000.0, new ItemStack((ItemLike)ModItems.GOLD_ELECTRIC_ENGINE.get())));
        this.priceRows.add(new PriceRow("Motor Electric Diamant", ((Item)ModItems.DIAMOND_ELECTRIC_ENGINE.get()).getDescriptionId(), 15000.0, new ItemStack((ItemLike)ModItems.DIAMOND_ELECTRIC_ENGINE.get())));
        this.priceRows.add(new PriceRow("Motor Electric Smarald", ((Item)ModItems.EMERALD_ELECTRIC_ENGINE.get()).getDescriptionId(), 18000.0, new ItemStack((ItemLike)ModItems.EMERALD_ELECTRIC_ENGINE.get())));
        this.priceRows.add(new PriceRow("Motor Electric Ametist", ((Item)ModItems.AMETHYST_ELECTRIC_ENGINE.get()).getDescriptionId(), 22000.0, new ItemStack((ItemLike)ModItems.AMETHYST_ELECTRIC_ENGINE.get())));
        this.priceRows.add(new PriceRow("Motor Electric Netherite", ((Item)ModItems.NETHERITE_ELECTRIC_ENGINE.get()).getDescriptionId(), 25000.0, new ItemStack((ItemLike)ModItems.NETHERITE_ELECTRIC_ENGINE.get())));
        this.priceRows.add(new PriceRow("Roti Standard", ((Item)ModItems.STANDARD_WHEEL.get()).getDescriptionId(), 1000.0, new ItemStack((ItemLike)ModItems.STANDARD_WHEEL.get())));
        this.priceRows.add(new PriceRow("Roti Sport", ((Item)ModItems.SPORTS_WHEEL.get()).getDescriptionId(), 1500.0, new ItemStack((ItemLike)ModItems.SPORTS_WHEEL.get())));
        this.priceRows.add(new PriceRow("Roti Racing", ((Item)ModItems.RACING_WHEEL.get()).getDescriptionId(), 2000.0, new ItemStack((ItemLike)ModItems.RACING_WHEEL.get())));
        this.priceRows.add(new PriceRow("Roti Off-Road", ((Item)ModItems.OFF_ROAD_WHEEL.get()).getDescriptionId(), 1800.0, new ItemStack((ItemLike)ModItems.OFF_ROAD_WHEEL.get())));
        this.priceRows.add(new PriceRow("Roti Zapada", ((Item)ModItems.SNOW_WHEEL.get()).getDescriptionId(), 1600.0, new ItemStack((ItemLike)ModItems.SNOW_WHEEL.get())));
        this.priceRows.add(new PriceRow("Roti All-Terrain", ((Item)ModItems.ALL_TERRAIN_WHEEL.get()).getDescriptionId(), 2200.0, new ItemStack((ItemLike)ModItems.ALL_TERRAIN_WHEEL.get())));
        this.priceRows.add(new PriceRow("Roti Plastic", ((Item)ModItems.PLASTIC_WHEEL.get()).getDescriptionId(), 500.0, new ItemStack((ItemLike)ModItems.PLASTIC_WHEEL.get())));
        this.priceRows.add(new PriceRow("Roti Custom Dolar S1", ((Item)ModItems.WHEEL_DOLAR.get()).getDescriptionId(), 2500.0, new ItemStack((ItemLike)ModItems.WHEEL_DOLAR.get())));
        this.priceRows.add(new PriceRow("Roti Custom EGK S1", ((Item)ModItems.WHEEL_EGK.get()).getDescriptionId(), 2500.0, new ItemStack((ItemLike)ModItems.WHEEL_EGK.get())));
        this.priceRows.add(new PriceRow("Roti Custom Flower S1", ((Item)ModItems.WHEEL_FLOWER.get()).getDescriptionId(), 2500.0, new ItemStack((ItemLike)ModItems.WHEEL_FLOWER.get())));
        this.priceRows.add(new PriceRow("Roti Custom Hash S1", ((Item)ModItems.WHEEL_HASH.get()).getDescriptionId(), 2500.0, new ItemStack((ItemLike)ModItems.WHEEL_HASH.get())));
        this.priceRows.add(new PriceRow("Roti Custom Hexagon S1", ((Item)ModItems.WHEEL_HEXAGON.get()).getDescriptionId(), 2500.0, new ItemStack((ItemLike)ModItems.WHEEL_HEXAGON.get())));
        this.priceRows.add(new PriceRow("Roti Custom Mesh S1", ((Item)ModItems.WHEEL_MESH.get()).getDescriptionId(), 2500.0, new ItemStack((ItemLike)ModItems.WHEEL_MESH.get())));
        this.priceRows.add(new PriceRow("Roti Custom Ninja S1", ((Item)ModItems.WHEEL_NINJA.get()).getDescriptionId(), 2500.0, new ItemStack((ItemLike)ModItems.WHEEL_NINJA.get())));
        this.priceRows.add(new PriceRow("Roti Custom Octagon S1", ((Item)ModItems.WHEEL_OCTAGON_DUBLU.get()).getDescriptionId(), 2500.0, new ItemStack((ItemLike)ModItems.WHEEL_OCTAGON_DUBLU.get())));
        this.priceRows.add(new PriceRow("Roti Custom Original S1", ((Item)ModItems.WHEEL_ORIGINAL.get()).getDescriptionId(), 2500.0, new ItemStack((ItemLike)ModItems.WHEEL_ORIGINAL.get())));
        this.priceRows.add(new PriceRow("Roti Custom Zapada 2 S1", ((Item)ModItems.WHEEL_SNOW_2.get()).getDescriptionId(), 2500.0, new ItemStack((ItemLike)ModItems.WHEEL_SNOW_2.get())));
        this.priceRows.add(new PriceRow("Roti Custom Snowflake S1", ((Item)ModItems.WHEEL_SNOWFLAKE.get()).getDescriptionId(), 2500.0, new ItemStack((ItemLike)ModItems.WHEEL_SNOWFLAKE.get())));
        this.priceRows.add(new PriceRow("Roti Custom Spider S1", ((Item)ModItems.WHEEL_SPIDER.get()).getDescriptionId(), 2500.0, new ItemStack((ItemLike)ModItems.WHEEL_SPIDER.get())));
        this.priceRows.add(new PriceRow("Roti Custom Split 12 S1", ((Item)ModItems.WHEEL_SPLIT_12.get()).getDescriptionId(), 2500.0, new ItemStack((ItemLike)ModItems.WHEEL_SPLIT_12.get())));
        this.priceRows.add(new PriceRow("Roti Custom Turbofans S1", ((Item)ModItems.WHEEL_TURBOFANS.get()).getDescriptionId(), 2500.0, new ItemStack((ItemLike)ModItems.WHEEL_TURBOFANS.get())));
        this.priceRows.add(new PriceRow("Roti Custom Turbofans Low S1", ((Item)ModItems.WHEEL_TURBOFANS_LOW.get()).getDescriptionId(), 2500.0, new ItemStack((ItemLike)ModItems.WHEEL_TURBOFANS_LOW.get())));
        this.priceRows.add(new PriceRow("Roti Custom X S1", ((Item)ModItems.WHEEL_X.get()).getDescriptionId(), 2500.0, new ItemStack((ItemLike)ModItems.WHEEL_X.get())));
        this.priceRows.add(new PriceRow("Roti Custom Dolar S2", ((Item)ModItems.WHEEL_DOLAR_STAGE_2.get()).getDescriptionId(), 4000.0, new ItemStack((ItemLike)ModItems.WHEEL_DOLAR_STAGE_2.get())));
        this.priceRows.add(new PriceRow("Roti Custom EGK S2", ((Item)ModItems.WHEEL_EGK_STAGE_2.get()).getDescriptionId(), 4000.0, new ItemStack((ItemLike)ModItems.WHEEL_EGK_STAGE_2.get())));
        this.priceRows.add(new PriceRow("Roti Custom Flower S2", ((Item)ModItems.WHEEL_FLOWER_STAGE_2.get()).getDescriptionId(), 4000.0, new ItemStack((ItemLike)ModItems.WHEEL_FLOWER_STAGE_2.get())));
        this.priceRows.add(new PriceRow("Roti Custom Hash S2", ((Item)ModItems.WHEEL_HASH_STAGE_2.get()).getDescriptionId(), 4000.0, new ItemStack((ItemLike)ModItems.WHEEL_HASH_STAGE_2.get())));
        this.priceRows.add(new PriceRow("Roti Custom Hexagon S2", ((Item)ModItems.WHEEL_HEXAGON_STAGE_2.get()).getDescriptionId(), 4000.0, new ItemStack((ItemLike)ModItems.WHEEL_HEXAGON_STAGE_2.get())));
        this.priceRows.add(new PriceRow("Roti Custom Mesh S2", ((Item)ModItems.WHEEL_MESH_STAGE_2.get()).getDescriptionId(), 4000.0, new ItemStack((ItemLike)ModItems.WHEEL_MESH_STAGE_2.get())));
        this.priceRows.add(new PriceRow("Roti Custom Ninja S2", ((Item)ModItems.WHEEL_NINJA_STAGE_2.get()).getDescriptionId(), 4000.0, new ItemStack((ItemLike)ModItems.WHEEL_NINJA_STAGE_2.get())));
        this.priceRows.add(new PriceRow("Roti Custom Octagon S2", ((Item)ModItems.WHEEL_OCTAGON_DUBLU_STAGE_2.get()).getDescriptionId(), 4000.0, new ItemStack((ItemLike)ModItems.WHEEL_OCTAGON_DUBLU_STAGE_2.get())));
        this.priceRows.add(new PriceRow("Roti Custom Original S2", ((Item)ModItems.WHEEL_ORIGINAL_STAGE_2.get()).getDescriptionId(), 4000.0, new ItemStack((ItemLike)ModItems.WHEEL_ORIGINAL_STAGE_2.get())));
        this.priceRows.add(new PriceRow("Roti Custom Zapada 2 S2", ((Item)ModItems.WHEEL_SNOW_2_STAGE_2.get()).getDescriptionId(), 4000.0, new ItemStack((ItemLike)ModItems.WHEEL_SNOW_2_STAGE_2.get())));
        this.priceRows.add(new PriceRow("Roti Custom Snowflake S2", ((Item)ModItems.WHEEL_SNOWFLAKE_STAGE_2.get()).getDescriptionId(), 4000.0, new ItemStack((ItemLike)ModItems.WHEEL_SNOWFLAKE_STAGE_2.get())));
        this.priceRows.add(new PriceRow("Roti Custom Spider S2", ((Item)ModItems.WHEEL_SPIDER_STAGE_2.get()).getDescriptionId(), 4000.0, new ItemStack((ItemLike)ModItems.WHEEL_SPIDER_STAGE_2.get())));
        this.priceRows.add(new PriceRow("Roti Custom Split 12 S2", ((Item)ModItems.WHEEL_SPLIT_12_STAGE_2.get()).getDescriptionId(), 4000.0, new ItemStack((ItemLike)ModItems.WHEEL_SPLIT_12_STAGE_2.get())));
        this.priceRows.add(new PriceRow("Roti Custom Turbofans S2", ((Item)ModItems.WHEEL_TURBOFANS_STAGE_2.get()).getDescriptionId(), 4000.0, new ItemStack((ItemLike)ModItems.WHEEL_TURBOFANS_STAGE_2.get())));
        this.priceRows.add(new PriceRow("Roti Custom Turbofans Low S2", ((Item)ModItems.WHEEL_TURBOFANS_LOW_STAGE_2.get()).getDescriptionId(), 4000.0, new ItemStack((ItemLike)ModItems.WHEEL_TURBOFANS_LOW_STAGE_2.get())));
        this.priceRows.add(new PriceRow("Roti Custom X S2", ((Item)ModItems.WHEEL_X_STAGE_2.get()).getDescriptionId(), 4000.0, new ItemStack((ItemLike)ModItems.WHEEL_X_STAGE_2.get())));
        this.priceRows.add(new PriceRow("Roti Custom Dolar S3", ((Item)ModItems.WHEEL_DOLAR_STAGE_3.get()).getDescriptionId(), 6000.0, new ItemStack((ItemLike)ModItems.WHEEL_DOLAR_STAGE_3.get())));
        this.priceRows.add(new PriceRow("Roti Custom EGK S3", ((Item)ModItems.WHEEL_EGK_STAGE_3.get()).getDescriptionId(), 6000.0, new ItemStack((ItemLike)ModItems.WHEEL_EGK_STAGE_3.get())));
        this.priceRows.add(new PriceRow("Roti Custom Flower S3", ((Item)ModItems.WHEEL_FLOWER_STAGE_3.get()).getDescriptionId(), 6000.0, new ItemStack((ItemLike)ModItems.WHEEL_FLOWER_STAGE_3.get())));
        this.priceRows.add(new PriceRow("Roti Custom Hash S3", ((Item)ModItems.WHEEL_HASH_STAGE_3.get()).getDescriptionId(), 6000.0, new ItemStack((ItemLike)ModItems.WHEEL_HASH_STAGE_3.get())));
        this.priceRows.add(new PriceRow("Roti Custom Hexagon S3", ((Item)ModItems.WHEEL_HEXAGON_STAGE_3.get()).getDescriptionId(), 6000.0, new ItemStack((ItemLike)ModItems.WHEEL_HEXAGON_STAGE_3.get())));
        this.priceRows.add(new PriceRow("Roti Custom Mesh S3", ((Item)ModItems.WHEEL_MESH_STAGE_3.get()).getDescriptionId(), 6000.0, new ItemStack((ItemLike)ModItems.WHEEL_MESH_STAGE_3.get())));
        this.priceRows.add(new PriceRow("Roti Custom Ninja S3", ((Item)ModItems.WHEEL_NINJA_STAGE_3.get()).getDescriptionId(), 6000.0, new ItemStack((ItemLike)ModItems.WHEEL_NINJA_STAGE_3.get())));
        this.priceRows.add(new PriceRow("Roti Custom Octagon S3", ((Item)ModItems.WHEEL_OCTAGON_DUBLU_STAGE_3.get()).getDescriptionId(), 6000.0, new ItemStack((ItemLike)ModItems.WHEEL_OCTAGON_DUBLU_STAGE_3.get())));
        this.priceRows.add(new PriceRow("Roti Custom Original S3", ((Item)ModItems.WHEEL_ORIGINAL_STAGE_3.get()).getDescriptionId(), 6000.0, new ItemStack((ItemLike)ModItems.WHEEL_ORIGINAL_STAGE_3.get())));
        this.priceRows.add(new PriceRow("Roti Custom Zapada 2 S3", ((Item)ModItems.WHEEL_SNOW_2_STAGE_3.get()).getDescriptionId(), 6000.0, new ItemStack((ItemLike)ModItems.WHEEL_SNOW_2_STAGE_3.get())));
        this.priceRows.add(new PriceRow("Roti Custom Snowflake S3", ((Item)ModItems.WHEEL_SNOWFLAKE_STAGE_3.get()).getDescriptionId(), 6000.0, new ItemStack((ItemLike)ModItems.WHEEL_SNOWFLAKE_STAGE_3.get())));
        this.priceRows.add(new PriceRow("Roti Custom Spider S3", ((Item)ModItems.WHEEL_SPIDER_STAGE_3.get()).getDescriptionId(), 6000.0, new ItemStack((ItemLike)ModItems.WHEEL_SPIDER_STAGE_3.get())));
        this.priceRows.add(new PriceRow("Roti Custom Split 12 S3", ((Item)ModItems.WHEEL_SPLIT_12_STAGE_3.get()).getDescriptionId(), 6000.0, new ItemStack((ItemLike)ModItems.WHEEL_SPLIT_12_STAGE_3.get())));
        this.priceRows.add(new PriceRow("Roti Custom Turbofans S3", ((Item)ModItems.WHEEL_TURBOFANS_STAGE_3.get()).getDescriptionId(), 6000.0, new ItemStack((ItemLike)ModItems.WHEEL_TURBOFANS_STAGE_3.get())));
        this.priceRows.add(new PriceRow("Roti Custom Turbofans Low S3", ((Item)ModItems.WHEEL_TURBOFANS_LOW_STAGE_3.get()).getDescriptionId(), 6000.0, new ItemStack((ItemLike)ModItems.WHEEL_TURBOFANS_LOW_STAGE_3.get())));
        this.priceRows.add(new PriceRow("Roti Custom X S3", ((Item)ModItems.WHEEL_X_STAGE_3.get()).getDescriptionId(), 6000.0, new ItemStack((ItemLike)ModItems.WHEEL_X_STAGE_3.get())));
        this.priceRows.add(new PriceRow("Volan R-Line", ((Item)ModItems.VOLAN_R_LINE.get()).getDescriptionId(), 800.0, new ItemStack((ItemLike)ModItems.VOLAN_R_LINE.get())));
        this.priceRows.add(new PriceRow("Volan Yoke", ((Item)ModItems.VOLAN_YOKE.get()).getDescriptionId(), 1000.0, new ItemStack((ItemLike)ModItems.VOLAN_YOKE.get())));
        this.priceRows.add(new PriceRow("Volan Urban", ((Item)ModItems.VOLAN_URBAN.get()).getDescriptionId(), 600.0, new ItemStack((ItemLike)ModItems.VOLAN_URBAN.get())));
        this.priceRows.add(new PriceRow("Volan D-Spec", ((Item)ModItems.VOLAN_D_SPEC.get()).getDescriptionId(), 900.0, new ItemStack((ItemLike)ModItems.VOLAN_D_SPEC.get())));
        this.priceRows.add(new PriceRow("Volan Tuner", ((Item)ModItems.VOLAN_TUNER.get()).getDescriptionId(), 750.0, new ItemStack((ItemLike)ModItems.VOLAN_TUNER.get())));
        this.priceRows.add(new PriceRow("Spoiler Standard", ((Item)ModItems.SPOILER_STANDARD.get()).getDescriptionId(), 2000.0, new ItemStack((ItemLike)ModItems.SPOILER_STANDARD.get())));
        this.priceRows.add(new PriceRow("Spoiler 1", ((Item)ModItems.SPOILER_1.get()).getDescriptionId(), 2500.0, new ItemStack((ItemLike)ModItems.SPOILER_1.get())));
        this.priceRows.add(new PriceRow("Spoiler 2", ((Item)ModItems.SPOILER_2.get()).getDescriptionId(), 3000.0, new ItemStack((ItemLike)ModItems.SPOILER_2.get())));
        this.priceRows.add(new PriceRow("Spoiler 3", ((Item)ModItems.SPOILER_3.get()).getDescriptionId(), 3500.0, new ItemStack((ItemLike)ModItems.SPOILER_3.get())));
        this.priceRows.add(new PriceRow("Spoiler 4", ((Item)ModItems.SPOILER_4.get()).getDescriptionId(), 4000.0, new ItemStack((ItemLike)ModItems.SPOILER_4.get())));
        this.priceRows.add(new PriceRow("Claxon Standard 1", ((Item)ModItems.HORN1.get()).getDescriptionId(), 500.0, new ItemStack((ItemLike)ModItems.HORN1.get())));
        this.priceRows.add(new PriceRow("Claxon Standard 2", ((Item)ModItems.HORN2.get()).getDescriptionId(), 500.0, new ItemStack((ItemLike)ModItems.HORN2.get())));
        this.priceRows.add(new PriceRow("Claxon Standard 3", ((Item)ModItems.HORN3.get()).getDescriptionId(), 500.0, new ItemStack((ItemLike)ModItems.HORN3.get())));
        this.priceRows.add(new PriceRow("Claxon Standard 4", ((Item)ModItems.HORN4.get()).getDescriptionId(), 500.0, new ItemStack((ItemLike)ModItems.HORN4.get())));
        this.priceRows.add(new PriceRow("Claxon Standard 5", ((Item)ModItems.HORN5.get()).getDescriptionId(), 500.0, new ItemStack((ItemLike)ModItems.HORN5.get())));
        this.priceRows.add(new PriceRow("Claxon Standard 6", ((Item)ModItems.HORN6.get()).getDescriptionId(), 500.0, new ItemStack((ItemLike)ModItems.HORN6.get())));
    }

    private double getCustomScale() {
        return this.width > 0 ? 0.6 * (double)this.width / 300.0 : 1.0;
    }

    protected void init() {
        super.init();
        double scale = this.getCustomScale();
        int scaledWidth = (int)((double)this.width / scale);
        int scaledHeight = (int)((double)this.height / scale);
        this.guiLeft = (scaledWidth - 300) / 2;
        this.guiTop = (scaledHeight - 220) / 2;
        this.viewportX = this.guiLeft + 15;
        this.viewportY = this.guiTop + 35;
        this.viewportW = 270;
        this.viewportH = 142;
        this.editBoxes.clear();
        this.enabledStates.clear();
        for (int i = 0; i < this.priceRows.size(); ++i) {
            PriceRow row = this.priceRows.get(i);
            row.setShortLabel(this.font.plainSubstrByWidth(row.label(), 105));
            double currentPrice = ClientAccess.CACHED_PRICES.getOrDefault(row.itemId(), row.defaultPrice());
            boolean isEnabled = currentPrice >= 0.0;
            this.enabledStates.put(row.itemId(), isEnabled);
            EditBox editBox = new EditBox(this.font, this.guiLeft + 160, this.viewportY + i * 22 + 3, 48, 14, (Component)Component.literal((String)"Pret"));
            editBox.setMaxLength(8);
            editBox.setValue(String.format("%.0f", isEnabled ? currentPrice : row.defaultPrice()));
            editBox.setTextColor(-11141291);
            editBox.active = isEnabled;
            this.addWidget((GuiEventListener)editBox);
            this.editBoxes.put(row.itemId(), editBox);
        }
        this.addRenderableWidget((GuiEventListener)Button.builder((Component)Component.literal((String)"Salveaza Preturile"), button -> {
            HashMap<String, Double> newPrices = new HashMap<String, Double>();
            for (Map.Entry<String, EditBox> entry : this.editBoxes.entrySet()) {
                try {
                    double price = Double.parseDouble(entry.getValue().getValue().trim());
                    boolean isEnabled = this.enabledStates.getOrDefault(entry.getKey(), true);
                    if (isEnabled) {
                        newPrices.put(entry.getKey(), Math.abs(price));
                        continue;
                    }
                    newPrices.put(entry.getKey(), -1.0);
                }
                catch (NumberFormatException numberFormatException) {}
            }
            ModNetwork.sendToServer(new C2S_SavePricesPacket(newPrices));
            this.onClose();
        }).bounds(this.guiLeft + 15, this.guiTop + 185, 180, 20).build());
        // zonele de mecanic se administreaza tot din interfata (fara comenzi)
        this.addRenderableWidget((GuiEventListener)Button.builder((Component)Component.literal((String)"Zone mecanic"),
            button -> ModNetwork.sendToServer(new ro.solarstudios.flowcity.egk.mecanic.network.packet.C2S_ZoneActionPacket(2, "", 0.0)))
            .bounds(this.guiLeft + 199, this.guiTop + 185, 86, 20).build());
        this.clampScroll();
    }

    private int getMaxScroll() {
        int totalContentHeight = this.priceRows.size() * 22;
        return Math.max(0, totalContentHeight - this.viewportH);
    }

    private void clampScroll() {
        this.scrollAmount = Math.max(0.0, Math.min((double)this.getMaxScroll(), this.scrollAmount));
    }

    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.hoveredItemStack = ItemStack.EMPTY;
        this.renderBackground(guiGraphics);
        float scale = (float)this.getCustomScale();
        int adjMouseX = (int)((float)mouseX / scale);
        int adjMouseY = (int)((float)mouseY / scale);
        RenderSystem.setShaderColor((float)1.0f, (float)1.0f, (float)1.0f, (float)1.0f);
        guiGraphics.pose().pushPose();
        guiGraphics.pose().scale(scale, scale, 1.0f);
        guiGraphics.fillGradient(this.guiLeft, this.guiTop, this.guiLeft + 300, this.guiTop + 220, -234156263, -234682606);
        guiGraphics.renderOutline(this.guiLeft, this.guiTop, 300, 220, 0x33FFFFFF);
        guiGraphics.drawString(this.font, this.title, this.guiLeft + 15, this.guiTop + 12, -789258, false);
        guiGraphics.fill(this.viewportX, this.viewportY, this.viewportX + this.viewportW, this.viewportY + this.viewportH, 0x14000000);
        guiGraphics.renderOutline(this.viewportX - 1, this.viewportY - 1, this.viewportW + 2, this.viewportH + 2, 0x1AFFFFFF);
        guiGraphics.enableScissor((int)((float)this.viewportX * scale), (int)((float)this.viewportY * scale), (int)((float)(this.viewportX + this.viewportW) * scale), (int)((float)(this.viewportY + this.viewportH) * scale));
        int startY = this.viewportY - (int)this.scrollAmount;
        for (int i = 0; i < this.priceRows.size(); ++i) {
            PriceRow row = this.priceRows.get(i);
            int rowY = startY + i * 22;
            EditBox editBox = this.editBoxes.get(row.itemId());
            boolean isEnabled = this.enabledStates.getOrDefault(row.itemId(), true);
            if (rowY + 22 > this.viewportY && rowY < this.viewportY + this.viewportH) {
                boolean isHovered;
                if (editBox != null) {
                    editBox.setY(rowY + 3);
                    editBox.visible = true;
                    editBox.active = isEnabled;
                }
                boolean bl = isHovered = adjMouseX >= this.viewportX && adjMouseX < this.viewportX + this.viewportW - 110 && adjMouseY >= rowY && adjMouseY < rowY + 22;
                if (isHovered) {
                    guiGraphics.fill(this.viewportX + 2, rowY + 1, this.viewportX + this.viewportW - 115, rowY + 22 - 1, 0x14FFFFFF);
                    if (row.stack != null && !row.stack.isEmpty()) {
                        this.hoveredItemStack = row.stack;
                    }
                }
                if (row.stack != null && !row.stack.isEmpty()) {
                    guiGraphics.renderFakeItem(row.stack, this.viewportX + 4, rowY + 2);
                }
                String shortName = row.shortLabel();
                int textColor = isEnabled ? (isHovered ? -1 : -3025445) : -9735552;
                guiGraphics.drawString(this.font, shortName, this.viewportX + 26, rowY + 6, textColor, false);
                if (editBox != null) {
                    editBox.render(guiGraphics, adjMouseX, adjMouseY, partialTick);
                }
                int btnX = this.viewportX + 215;
                int btnY = rowY + 3;
                int btnW = 32;
                int btnH = 14;
                int btnBg = isEnabled ? -15681151 : -1096636;
                guiGraphics.fill(btnX, btnY, btnX + btnW, btnY + btnH, btnBg);
                guiGraphics.renderOutline(btnX, btnY, btnW, btnH, 0x4DFFFFFF);
                String statusStr = isEnabled ? "ON" : "OFF";
                guiGraphics.drawCenteredString(this.font, statusStr, btnX + btnW / 2, btnY + 3, -1);
                continue;
            }
            if (editBox == null) continue;
            if (editBox.isFocused()) {
                editBox.setFocused(false);
                this.setFocused(null);
            }
            editBox.visible = false;
            editBox.active = false;
        }
        guiGraphics.disableScissor();
        int maxScroll = this.getMaxScroll();
        if (maxScroll > 0) {
            int scrollBarX = this.viewportX + this.viewportW - 6;
            int totalContentHeight = this.priceRows.size() * 22;
            double ratio = (double)this.viewportH / (double)totalContentHeight;
            int thumbHeight = (int)Math.max(15.0, (double)this.viewportH * ratio);
            int thumbY = this.viewportY + (int)(this.scrollAmount / (double)maxScroll * (double)(this.viewportH - thumbHeight));
            guiGraphics.fill(scrollBarX, this.viewportY, scrollBarX + 4, this.viewportY + this.viewportH, 0x14FFFFFF);
            boolean isHoveredThumb = adjMouseX >= scrollBarX - 2 && adjMouseX < scrollBarX + 6 && adjMouseY >= thumbY && adjMouseY < thumbY + thumbHeight;
            int thumbColor = isHoveredThumb || this.isDraggingScrollbar ? -1711276033 : 0x4DFFFFFF;
            guiGraphics.fill(scrollBarX, thumbY, scrollBarX + 4, thumbY + thumbHeight, thumbColor);
        }
        super.render(guiGraphics, adjMouseX, adjMouseY, partialTick);
        if (!this.hoveredItemStack.isEmpty()) {
            guiGraphics.renderTooltip(this.font, this.hoveredItemStack, adjMouseX, adjMouseY);
        }
        guiGraphics.pose().popPose();
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        double scale = this.getCustomScale();
        double adjMouseX = mouseX / scale;
        double adjMouseY = mouseY / scale;
        if (adjMouseX >= (double)this.viewportX && adjMouseX < (double)(this.viewportX + this.viewportW) && adjMouseY >= (double)this.viewportY && adjMouseY < (double)(this.viewportY + this.viewportH)) {
            this.scrollAmount -= delta * 22.0;
            this.clampScroll();
            return true;
        }
        return super.mouseScrolled(adjMouseX, adjMouseY, delta);
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int clickedIndex;
        boolean clickInViewport;
        double scale = this.getCustomScale();
        double adjMouseX = mouseX / scale;
        double adjMouseY = mouseY / scale;
        int scrollBarX = this.viewportX + this.viewportW - 6;
        int maxScroll = this.getMaxScroll();
        if (maxScroll > 0 && adjMouseX >= (double)(scrollBarX - 2) && adjMouseX < (double)(scrollBarX + 6) && adjMouseY >= (double)this.viewportY && adjMouseY < (double)(this.viewportY + this.viewportH)) {
            this.isDraggingScrollbar = true;
            return true;
        }
        boolean bl = clickInViewport = adjMouseX >= (double)this.viewportX && adjMouseX < (double)(this.viewportX + this.viewportW) && adjMouseY >= (double)this.viewportY && adjMouseY < (double)(this.viewportY + this.viewportH);
        if (clickInViewport && (clickedIndex = (int)((adjMouseY - (double)this.viewportY + this.scrollAmount) / 22.0)) >= 0 && clickedIndex < this.priceRows.size() && adjMouseX >= (double)(this.viewportX + 215) && adjMouseX < (double)(this.viewportX + 247)) {
            String itemId = this.priceRows.get(clickedIndex).itemId();
            boolean newState = this.enabledStates.getOrDefault(itemId, true) == false;
            this.enabledStates.put(itemId, newState);
            EditBox editBox = this.editBoxes.get(itemId);
            if (editBox != null) {
                editBox.active = newState;
                if (!newState && editBox.isFocused()) {
                    editBox.setFocused(false);
                    this.setFocused(null);
                }
            }
            Minecraft.getInstance().getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((Holder)SoundEvents.UI_BUTTON_CLICK, (float)1.0f));
            return true;
        }
        HashMap<String, Boolean> previousActiveStates = new HashMap<String, Boolean>();
        if (!clickInViewport) {
            for (Map.Entry<String, EditBox> entry : this.editBoxes.entrySet()) {
                EditBox eb = entry.getValue();
                previousActiveStates.put(entry.getKey(), eb.active);
                eb.active = false;
            }
        }
        boolean result = super.mouseClicked(adjMouseX, adjMouseY, button);
        if (!clickInViewport) {
            for (Map.Entry<String, EditBox> entry : this.editBoxes.entrySet()) {
                EditBox eb = entry.getValue();
                eb.active = previousActiveStates.getOrDefault(entry.getKey(), eb.active);
            }
        }
        return result;
    }

    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        double scale = this.getCustomScale();
        double adjMouseX = mouseX / scale;
        double adjMouseY = mouseY / scale;
        if (button == 0) {
            this.isDraggingScrollbar = false;
        }
        return super.mouseReleased(adjMouseX, adjMouseY, button);
    }

    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        int maxScroll;
        double scale = this.getCustomScale();
        double adjMouseX = mouseX / scale;
        double adjMouseY = mouseY / scale;
        double adjDragX = dragX / scale;
        double adjDragY = dragY / scale;
        if (this.isDraggingScrollbar && button == 0 && (maxScroll = this.getMaxScroll()) > 0) {
            double ratio = (double)this.viewportH / (double)(this.priceRows.size() * 22);
            int thumbHeight = (int)Math.max(15.0, (double)this.viewportH * ratio);
            double deltaScroll = adjDragY / (double)(this.viewportH - thumbHeight) * (double)maxScroll;
            this.scrollAmount += deltaScroll;
            this.clampScroll();
            return true;
        }
        return super.mouseDragged(adjMouseX, adjMouseY, button, adjDragX, adjDragY);
    }

    public boolean isPauseScreen() {
        return false;
    }

    private static class PriceRow {
        private final String label;
        private final String itemId;
        private final double defaultPrice;
        private final ItemStack stack;
        private String shortLabel;

        public PriceRow(String label, String itemId, double defaultPrice, ItemStack stack) {
            this.label = label;
            this.itemId = itemId;
            this.defaultPrice = defaultPrice;
            this.stack = stack;
            this.shortLabel = "";
        }

        public String label() {
            return this.label;
        }

        public String itemId() {
            return this.itemId;
        }

        public double defaultPrice() {
            return this.defaultPrice;
        }

        public ItemStack stack() {
            return this.stack;
        }

        public String shortLabel() {
            return this.shortLabel;
        }

        public void setShortLabel(String shortLabel) {
            this.shortLabel = shortLabel;
        }
    }
}
