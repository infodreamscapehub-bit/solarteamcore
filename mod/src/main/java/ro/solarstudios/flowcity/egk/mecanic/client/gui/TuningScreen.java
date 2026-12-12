package ro.solarstudios.flowcity.egk.mecanic.client.gui;

import ro.solarstudios.flowcity.fvehicle.entity.IEngineTier;
import ro.solarstudios.flowcity.fvehicle.entity.IEngineType;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.PoweredVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.WheeledVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehicle.ecars.HondaCbrRrEntity;
import ro.solarstudios.flowcity.fvehicle.init.ModItems;
import ro.solarstudios.flowcity.fvehicle.item.EngineItem;
import ro.solarstudios.flowcity.fvehicle.item.IDyeable;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import ro.solarstudios.flowcity.egk.mecanic.client.ClientAccess;
import ro.solarstudios.flowcity.egk.mecanic.network.ModNetwork;
import ro.solarstudios.flowcity.egk.mecanic.network.packet.C2S_ApplyTuningPacket;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.lwjgl.glfw.GLFW;

public class TuningScreen
extends Screen {
    private static final ResourceLocation ICON_CAR_SERVICE = new ResourceLocation("egk", "textures/item/icons/car_service.png");
    private static final ResourceLocation ICON_USER = new ResourceLocation("egk", "textures/item/icons/user.png");
    private static final ResourceLocation ICON_BANK = new ResourceLocation("egk", "textures/item/icons/bank.png");
    private static final ResourceLocation ICON_LIST = new ResourceLocation("egk", "textures/item/icons/list.png");
    private static final ResourceLocation ICON_TRASH_CAN = new ResourceLocation("egk", "textures/item/icons/trash_can.png");
    private static final int[] COLOR_PRESETS = new int[]{0xFFFFFF, 0x111111, 0xFF0000, 255, 65280, 0xFFFF00, 0xFF7F00, 0x7F00FF};
    private ItemStack lastEngine = ItemStack.EMPTY;
    private ItemStack lastWheel = ItemStack.EMPTY;
    private int lastCartWheelColor = -1;
    private ItemStack lastSteeringWheel = ItemStack.EMPTY;
    private ItemStack lastSpoiler = ItemStack.EMPTY;
    private ItemStack lastHorn = ItemStack.EMPTY;
    private int lastColor = -1;
    private final List<CartEntry> premiumUpgradesList = new ArrayList<CartEntry>();
    private int upgradesCount = 0;
    private double totalCost = 0.0;
    private final int vehicleEntityId;
    private PoweredVehicleEntity vehicle;
    private static final float VIRTUAL_WIDTH = 640.0f;
    private static final float VIRTUAL_HEIGHT = 360.0f;
    private int guiLeft;
    private int guiTop;
    private int selectedColor;
    private ItemStack selectedEngine;
    private ItemStack selectedWheel;
    private ItemStack selectedSteeringWheel;
    private ItemStack selectedSpoiler;
    private ItemStack selectedHorn;
    private ItemStack originalEngine = ItemStack.EMPTY;
    private ItemStack originalWheel = ItemStack.EMPTY;
    private ItemStack originalSteering = ItemStack.EMPTY;
    private ItemStack originalSpoiler = ItemStack.EMPTY;
    private ItemStack originalHorn = ItemStack.EMPTY;
    private int originalColor;
    private double startX;
    private double startY;
    private double startZ;
    private int tickCounter = 0;
    private int activeCategory = 0;
    private int activeTab = 5;
    private int colorTarget = 0;
    private Button btnCheckout;
    private Button btnReset;
    private Button btnConfirmPurchase;
    private Button btnCancelPurchase;
    private Button btnCloseScreen;
    private boolean showConfirmationModal = false;
    private final List<ReceiptItem> receiptItemsList = new ArrayList<ReceiptItem>();
    private double receiptTotalCost = 0.0;
    private final List<ItemStack> availableEngines = new ArrayList<ItemStack>();
    private final List<ItemStack> availableWheels = new ArrayList<ItemStack>();
    private final List<ItemStack> availableSteeringWheels = new ArrayList<ItemStack>();
    private final List<ItemStack> availableSpoilers = new ArrayList<ItemStack>();
    private final List<ItemStack> availableHorns = new ArrayList<ItemStack>();
    private final List<ItemStack> rawEngines = new ArrayList<ItemStack>();
    private final List<ItemStack> rawWheels = new ArrayList<ItemStack>();
    private final List<ItemStack> rawSteeringWheels = new ArrayList<ItemStack>();
    private final List<ItemStack> rawSpoilers = new ArrayList<ItemStack>();
    private final List<ItemStack> rawHorns = new ArrayList<ItemStack>();
    private double optionScrollAmount = 0.0;
    private double targetOptionScroll = 0.0;
    private boolean isDraggingOptionScrollbar = false;
    private double cartScrollAmount = 0.0;
    private double targetCartScroll = 0.0;
    private EditBox hexEditBox;
    private float currentHue = 0.0f;
    private float currentSaturation = 1.0f;
    private float currentBrightness = 1.0f;
    private int activeColorSlider = -1;
    private int selectedWheelColor;
    private float rotationYaw = 202.5f;
    private float rotationPitch = -15.0f;
    private boolean isDraggingVehicle = false;
    private double lastDragX;
    private double lastDragY;
    private float baseMaxSpeed = 0.0f;
    private float baseAccelTime = 0.0f;
    private float baseBrakingVal = 0.0f;
    private float baseHandlingVal = 0.0f;
    private float currentMaxSpeed = 0.0f;
    private float currentAccelTime = 0.0f;
    private float currentBrakingVal = 0.0f;
    private float currentHandlingVal = 0.0f;
    private ItemStack hoveredItemStack = ItemStack.EMPTY;
    private ItemStack lastBaseWheel = null;
    private int lastWheelColor = -1;
    private ItemStack cachedPreviewWheel = ItemStack.EMPTY;
    private final Map<Item, String> shortNamesCache = new HashMap<Item, String>();
    private final Map<Item, String> formattedPricesCache = new HashMap<Item, String>();
    private String cachedVehicleName = "";
    private double lastTotalCost = -1.0;
    private String cachedTotalCostText = "";
    private static final List<ColantCard> CBR_COLANT_CARDS = List.of(new ColantCard("Honda", "Colant Honda", 15603239, 0, 0, -1997169141, -1, false), new ColantCard("Red Bull", "Colant Red Bull", 663117, -2349530, -340971, -2009547272, -2034946, false), new ColantCard("HRC", "Colant HRC", 1706766, -2349530, -460036, -1997585340, -1, false), new ColantCard("EGK", "Colant EGK", 2497285, -1395960, -14735049, -1996829675, -69494, false), new ColantCard("R1", "Colant R1", 2361611, -1096636, -1710101, -1996983951, -1, false), new ColantCard("Shark", "Colant Shark", 1968140, -2349530, -1, -1996708443, -1, false), new ColantCard("Monster", "Colant Monster", 665104, -14498466, -15198181, -2008359296, -2294553, false), new ColantCard("Hell", "Colant Hell", 2819851, -2349530, -15198181, -1997585340, -79158, false), new ColantCard("Craciun", "Colant Craciun", 1320989, -2349530, -680437, -1997169141, -137590, true));

    private void recalculateCartIfDirty() {
        boolean dirty;
        boolean bl = dirty = this.selectedEngine.getItem() != this.lastEngine.getItem() || this.selectedWheel.getItem() != this.lastWheel.getItem() || this.selectedWheelColor != this.lastCartWheelColor || this.selectedSteeringWheel.getItem() != this.lastSteeringWheel.getItem() || this.selectedSpoiler.getItem() != this.lastSpoiler.getItem() || this.selectedHorn.getItem() != this.lastHorn.getItem() || this.selectedColor != this.lastColor;
        if (dirty) {
            this.lastEngine = this.selectedEngine.copy();
            this.lastWheel = this.selectedWheel.copy();
            this.lastCartWheelColor = this.selectedWheelColor;
            this.lastSteeringWheel = this.selectedSteeringWheel.copy();
            this.lastSpoiler = this.selectedSpoiler.copy();
            this.lastHorn = this.selectedHorn.copy();
            this.lastColor = this.selectedColor;
            this.premiumUpgradesList.clear();
            if (this.selectedEngine.getItem() != this.vehicle.getEngineStack().getItem() && !this.selectedEngine.isEmpty()) {
                this.premiumUpgradesList.add(new CartEntry("Motor Nou", this.getItemPrice(this.selectedEngine), "Motor", this.selectedEngine, -1));
            }
            ItemStack currentWheel = this.vehicle.getWheelStack();
            if (this.selectedWheel.getItem() != currentWheel.getItem() && !this.selectedWheel.isEmpty()) {
                this.premiumUpgradesList.add(new CartEntry("Jante Noi", this.getItemPrice(this.selectedWheel), "Jante", this.selectedWheel, -1));
            } else {
                int currentWheelColor;
                int n = currentWheelColor = currentWheel.isEmpty() ? -1 : IDyeable.getColorFromStack(currentWheel);
                if (this.selectedWheelColor != currentWheelColor && !currentWheel.isEmpty()) {
                    this.premiumUpgradesList.add(new CartEntry("Vopsire Jante", ClientAccess.CACHED_PRICES.getOrDefault("wheel_color_change", 300.0), "Culoare Jante", ItemStack.EMPTY, this.selectedWheelColor));
                }
            }
            if (this.selectedSteeringWheel.getItem() != this.vehicle.getSteeringWheelStack().getItem() && !this.selectedSteeringWheel.isEmpty()) {
                this.premiumUpgradesList.add(new CartEntry("Volan Custom", this.getItemPrice(this.selectedSteeringWheel), "Volan", this.selectedSteeringWheel, -1));
            }
            if (this.selectedSpoiler.getItem() != this.vehicle.getSpoilerStack().getItem() && !this.selectedSpoiler.isEmpty()) {
                this.premiumUpgradesList.add(new CartEntry("Eleron Nou", this.getItemPrice(this.selectedSpoiler), "Spoiler", this.selectedSpoiler, -1));
            }
            if (this.selectedHorn.getItem() != this.vehicle.getHornStack().getItem() && !this.selectedHorn.isEmpty()) {
                this.premiumUpgradesList.add(new CartEntry("Claxon Nou", this.getItemPrice(this.selectedHorn), "Claxon", this.selectedHorn, -1));
            }
            if (this.vehicle.getColor() != this.selectedColor) {
                String[] paintMeta = TuningScreen.resolvePaintCartMeta(this.vehicle, this.selectedColor);
                this.premiumUpgradesList.add(new CartEntry(paintMeta[0], ClientAccess.CACHED_PRICES.getOrDefault("color_change", 500.0), paintMeta[1], ItemStack.EMPTY, this.selectedColor));
            }
            this.upgradesCount = 0;
            this.totalCost = 0.0;
            for (CartEntry e : this.premiumUpgradesList) {
                if (!(e.price > 0.0)) continue;
                this.totalCost += e.price;
                ++this.upgradesCount;
            }
        }
    }

    public TuningScreen(int vehicleEntityId) {
        super((Component)Component.literal((String)"Atelier Mecanic"));
        this.vehicleEntityId = vehicleEntityId;
        this.initAvailableParts();
    }

    private void initAvailableParts() {
        this.rawEngines.add(ItemStack.EMPTY);
        this.rawEngines.add(new ItemStack((ItemLike)ModItems.IRON_SMALL_ENGINE.get()));
        this.rawEngines.add(new ItemStack((ItemLike)ModItems.GOLD_SMALL_ENGINE.get()));
        this.rawEngines.add(new ItemStack((ItemLike)ModItems.DIAMOND_SMALL_ENGINE.get()));
        this.rawEngines.add(new ItemStack((ItemLike)ModItems.NETHERITE_SMALL_ENGINE.get()));
        this.rawEngines.add(new ItemStack((ItemLike)ModItems.COOPER_SMALL_ENGINE.get()));
        this.rawEngines.add(new ItemStack((ItemLike)ModItems.EMERALD_SMALL_ENGINE.get()));
        this.rawEngines.add(new ItemStack((ItemLike)ModItems.AMETHYST_SMALL_ENGINE.get()));
        this.rawEngines.add(new ItemStack((ItemLike)ModItems.IRON_LARGE_ENGINE.get()));
        this.rawEngines.add(new ItemStack((ItemLike)ModItems.GOLD_LARGE_ENGINE.get()));
        this.rawEngines.add(new ItemStack((ItemLike)ModItems.DIAMOND_LARGE_ENGINE.get()));
        this.rawEngines.add(new ItemStack((ItemLike)ModItems.NETHERITE_LARGE_ENGINE.get()));
        this.rawEngines.add(new ItemStack((ItemLike)ModItems.COOPER_LARGE_ENGINE.get()));
        this.rawEngines.add(new ItemStack((ItemLike)ModItems.EMERALD_LARGE_ENGINE.get()));
        this.rawEngines.add(new ItemStack((ItemLike)ModItems.AMETHYST_LARGE_ENGINE.get()));
        this.rawEngines.add(new ItemStack((ItemLike)ModItems.IRON_ELECTRIC_ENGINE.get()));
        this.rawEngines.add(new ItemStack((ItemLike)ModItems.GOLD_ELECTRIC_ENGINE.get()));
        this.rawEngines.add(new ItemStack((ItemLike)ModItems.DIAMOND_ELECTRIC_ENGINE.get()));
        this.rawEngines.add(new ItemStack((ItemLike)ModItems.NETHERITE_ELECTRIC_ENGINE.get()));
        this.rawEngines.add(new ItemStack((ItemLike)ModItems.COOPER_ELECTRIC_ENGINE.get()));
        this.rawEngines.add(new ItemStack((ItemLike)ModItems.EMERALD_ELECTRIC_ENGINE.get()));
        this.rawEngines.add(new ItemStack((ItemLike)ModItems.AMETHYST_ELECTRIC_ENGINE.get()));
        this.rawWheels.add(ItemStack.EMPTY);
        this.rawWheels.add(new ItemStack((ItemLike)ModItems.STANDARD_WHEEL.get()));
        this.rawWheels.add(new ItemStack((ItemLike)ModItems.SPORTS_WHEEL.get()));
        this.rawWheels.add(new ItemStack((ItemLike)ModItems.RACING_WHEEL.get()));
        this.rawWheels.add(new ItemStack((ItemLike)ModItems.OFF_ROAD_WHEEL.get()));
        this.rawWheels.add(new ItemStack((ItemLike)ModItems.SNOW_WHEEL.get()));
        this.rawWheels.add(new ItemStack((ItemLike)ModItems.ALL_TERRAIN_WHEEL.get()));
        this.rawWheels.add(new ItemStack((ItemLike)ModItems.PLASTIC_WHEEL.get()));
        this.rawWheels.add(new ItemStack((ItemLike)ModItems.WHEEL_DOLAR.get()));
        this.rawWheels.add(new ItemStack((ItemLike)ModItems.WHEEL_EGK.get()));
        this.rawWheels.add(new ItemStack((ItemLike)ModItems.WHEEL_FLOWER.get()));
        this.rawWheels.add(new ItemStack((ItemLike)ModItems.WHEEL_HASH.get()));
        this.rawWheels.add(new ItemStack((ItemLike)ModItems.WHEEL_HEXAGON.get()));
        this.rawWheels.add(new ItemStack((ItemLike)ModItems.WHEEL_MESH.get()));
        this.rawWheels.add(new ItemStack((ItemLike)ModItems.WHEEL_NINJA.get()));
        this.rawWheels.add(new ItemStack((ItemLike)ModItems.WHEEL_OCTAGON_DUBLU.get()));
        this.rawWheels.add(new ItemStack((ItemLike)ModItems.WHEEL_ORIGINAL.get()));
        this.rawWheels.add(new ItemStack((ItemLike)ModItems.WHEEL_SNOW_2.get()));
        this.rawWheels.add(new ItemStack((ItemLike)ModItems.WHEEL_SNOWFLAKE.get()));
        this.rawWheels.add(new ItemStack((ItemLike)ModItems.WHEEL_SPIDER.get()));
        this.rawWheels.add(new ItemStack((ItemLike)ModItems.WHEEL_SPLIT_12.get()));
        this.rawWheels.add(new ItemStack((ItemLike)ModItems.WHEEL_TURBOFANS.get()));
        this.rawWheels.add(new ItemStack((ItemLike)ModItems.WHEEL_TURBOFANS_LOW.get()));
        this.rawWheels.add(new ItemStack((ItemLike)ModItems.WHEEL_X.get()));
        this.rawWheels.add(new ItemStack((ItemLike)ModItems.WHEEL_DOLAR_STAGE_2.get()));
        this.rawWheels.add(new ItemStack((ItemLike)ModItems.WHEEL_EGK_STAGE_2.get()));
        this.rawWheels.add(new ItemStack((ItemLike)ModItems.WHEEL_FLOWER_STAGE_2.get()));
        this.rawWheels.add(new ItemStack((ItemLike)ModItems.WHEEL_HASH_STAGE_2.get()));
        this.rawWheels.add(new ItemStack((ItemLike)ModItems.WHEEL_HEXAGON_STAGE_2.get()));
        this.rawWheels.add(new ItemStack((ItemLike)ModItems.WHEEL_MESH_STAGE_2.get()));
        this.rawWheels.add(new ItemStack((ItemLike)ModItems.WHEEL_NINJA_STAGE_2.get()));
        this.rawWheels.add(new ItemStack((ItemLike)ModItems.WHEEL_OCTAGON_DUBLU_STAGE_2.get()));
        this.rawWheels.add(new ItemStack((ItemLike)ModItems.WHEEL_ORIGINAL_STAGE_2.get()));
        this.rawWheels.add(new ItemStack((ItemLike)ModItems.WHEEL_SNOW_2_STAGE_2.get()));
        this.rawWheels.add(new ItemStack((ItemLike)ModItems.WHEEL_SNOWFLAKE_STAGE_2.get()));
        this.rawWheels.add(new ItemStack((ItemLike)ModItems.WHEEL_SPIDER_STAGE_2.get()));
        this.rawWheels.add(new ItemStack((ItemLike)ModItems.WHEEL_SPLIT_12_STAGE_2.get()));
        this.rawWheels.add(new ItemStack((ItemLike)ModItems.WHEEL_TURBOFANS_STAGE_2.get()));
        this.rawWheels.add(new ItemStack((ItemLike)ModItems.WHEEL_TURBOFANS_LOW_STAGE_2.get()));
        this.rawWheels.add(new ItemStack((ItemLike)ModItems.WHEEL_X_STAGE_2.get()));
        this.rawWheels.add(new ItemStack((ItemLike)ModItems.WHEEL_DOLAR_STAGE_3.get()));
        this.rawWheels.add(new ItemStack((ItemLike)ModItems.WHEEL_EGK_STAGE_3.get()));
        this.rawWheels.add(new ItemStack((ItemLike)ModItems.WHEEL_FLOWER_STAGE_3.get()));
        this.rawWheels.add(new ItemStack((ItemLike)ModItems.WHEEL_HASH_STAGE_3.get()));
        this.rawWheels.add(new ItemStack((ItemLike)ModItems.WHEEL_HEXAGON_STAGE_3.get()));
        this.rawWheels.add(new ItemStack((ItemLike)ModItems.WHEEL_MESH_STAGE_3.get()));
        this.rawWheels.add(new ItemStack((ItemLike)ModItems.WHEEL_NINJA_STAGE_3.get()));
        this.rawWheels.add(new ItemStack((ItemLike)ModItems.WHEEL_OCTAGON_DUBLU_STAGE_3.get()));
        this.rawWheels.add(new ItemStack((ItemLike)ModItems.WHEEL_ORIGINAL_STAGE_3.get()));
        this.rawWheels.add(new ItemStack((ItemLike)ModItems.WHEEL_SNOW_2_STAGE_3.get()));
        this.rawWheels.add(new ItemStack((ItemLike)ModItems.WHEEL_SNOWFLAKE_STAGE_3.get()));
        this.rawWheels.add(new ItemStack((ItemLike)ModItems.WHEEL_SPIDER_STAGE_3.get()));
        this.rawWheels.add(new ItemStack((ItemLike)ModItems.WHEEL_SPLIT_12_STAGE_3.get()));
        this.rawWheels.add(new ItemStack((ItemLike)ModItems.WHEEL_TURBOFANS_STAGE_3.get()));
        this.rawWheels.add(new ItemStack((ItemLike)ModItems.WHEEL_TURBOFANS_LOW_STAGE_3.get()));
        this.rawWheels.add(new ItemStack((ItemLike)ModItems.WHEEL_X_STAGE_3.get()));
        this.rawSteeringWheels.add(ItemStack.EMPTY);
        this.rawSteeringWheels.add(new ItemStack((ItemLike)ModItems.VOLAN_R_LINE.get()));
        this.rawSteeringWheels.add(new ItemStack((ItemLike)ModItems.VOLAN_YOKE.get()));
        this.rawSteeringWheels.add(new ItemStack((ItemLike)ModItems.VOLAN_URBAN.get()));
        this.rawSteeringWheels.add(new ItemStack((ItemLike)ModItems.VOLAN_D_SPEC.get()));
        this.rawSteeringWheels.add(new ItemStack((ItemLike)ModItems.VOLAN_TUNER.get()));
        this.rawSpoilers.add(ItemStack.EMPTY);
        this.rawSpoilers.add(new ItemStack((ItemLike)ModItems.SPOILER_STANDARD.get()));
        this.rawSpoilers.add(new ItemStack((ItemLike)ModItems.SPOILER_1.get()));
        this.rawSpoilers.add(new ItemStack((ItemLike)ModItems.SPOILER_2.get()));
        this.rawSpoilers.add(new ItemStack((ItemLike)ModItems.SPOILER_3.get()));
        this.rawSpoilers.add(new ItemStack((ItemLike)ModItems.SPOILER_4.get()));
        this.rawHorns.add(ItemStack.EMPTY);
        this.rawHorns.add(new ItemStack((ItemLike)ModItems.HORN1.get()));
        this.rawHorns.add(new ItemStack((ItemLike)ModItems.HORN2.get()));
        this.rawHorns.add(new ItemStack((ItemLike)ModItems.HORN3.get()));
        this.rawHorns.add(new ItemStack((ItemLike)ModItems.HORN4.get()));
        this.rawHorns.add(new ItemStack((ItemLike)ModItems.HORN5.get()));
        this.rawHorns.add(new ItemStack((ItemLike)ModItems.HORN6.get()));
    }

    private float getScale() {
        Minecraft mc = Minecraft.getInstance();
        double guiScale = mc.getWindow().getGuiScale();
        if (guiScale == 0.0) {
            guiScale = 1.0;
        }
        int winW = mc.getWindow().getWidth();
        int winH = mc.getWindow().getHeight();
        float scaleW = (float)winW / (640.0f * (float)guiScale);
        float scaleH = (float)winH / (360.0f * (float)guiScale);
        float scale = Math.min(scaleW, scaleH);
        return Math.max(0.4f, Math.min(scale, 2.0f));
    }

    private boolean isItemEnabled(ItemStack stack) {
        if (stack.isEmpty()) {
            return true;
        }
        String descId = stack.getItem().getDescriptionId();
        double price = ClientAccess.CACHED_PRICES.getOrDefault(descId, this.getItemDefaultPrice(stack));
        return price >= 0.0;
    }

    private boolean hasOwnerColantAccess() {
        String team;
        if (ClientAccess.HAS_OWNER_ACCESS) {
            return true;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.player == null) {
            return false;
        }
        if (mc.hasSingleplayerServer()) {
            return true;
        }
        for (String tag : mc.player.getTags()) {
            String lower = tag.toLowerCase(Locale.ROOT);
            if (!lower.equals("owner") && !lower.equals("s_owner") && !lower.equals("fondator") && !lower.equals("server_owner") && !lower.equals("emecanic.colant.owner")) continue;
            return true;
        }
        if (mc.player.getTeam() != null && ((team = mc.player.getTeam().getName().toLowerCase(Locale.ROOT)).contains("s_owner") || team.contains("owner") || team.contains("fondator"))) {
            return true;
        }
        return mc.player.hasPermissions(4);
    }

    private static String[] resolvePaintCartMeta(PoweredVehicleEntity targetVehicle, int color) {
        if (targetVehicle instanceof HondaCbrRrEntity) {
            int rgb = color & 0xFFFFFF;
            for (ColantCard card : CBR_COLANT_CARDS) {
                if (rgb != card.color()) continue;
                return new String[]{card.cartName(), "Colant Caroserie"};
            }
        }
        return new String[]{"Vopsea Caroserie", "Culoare Caroserie"};
    }

    private boolean hasCbrColantRow() {
        return this.vehicle instanceof HondaCbrRrEntity && this.colorTarget == 0;
    }

    private int sanitizeManualPaintColor(int color) {
        int masked = color & 0xFFFFFF;
        if (this.hasCbrColantRow() && HondaCbrRrEntity.isSpecialLiveryColor(masked)) {
            return masked ^ 1;
        }
        return masked;
    }

    private int visibleCbrCardCount() {
        int count = 0;
        boolean owner = this.hasOwnerColantAccess();
        for (ColantCard card : CBR_COLANT_CARDS) {
            if (card.ownerOnly() && !owner) continue;
            ++count;
        }
        return count;
    }

    @Nullable
    private ColantCard colantCardAtPresetIndex(int index) {
        int cardIdx = index - COLOR_PRESETS.length;
        if (cardIdx < 0) {
            return null;
        }
        boolean owner = this.hasOwnerColantAccess();
        int seen = 0;
        for (ColantCard card : CBR_COLANT_CARDS) {
            if (card.ownerOnly() && !owner) continue;
            if (seen == cardIdx) {
                return card;
            }
            ++seen;
        }
        return null;
    }

    private int paintPresetCount() {
        return COLOR_PRESETS.length + (this.hasCbrColantRow() ? this.visibleCbrCardCount() : 0);
    }

    private int paintPresetColor(int index) {
        ColantCard card = this.colantCardAtPresetIndex(index);
        return card != null ? card.color() : COLOR_PRESETS[index];
    }

    private int paintPresetWidth(int index) {
        if (!this.hasCbrColantRow()) {
            return 10;
        }
        if (index < COLOR_PRESETS.length) {
            return 18;
        }
        int cardIdx = index - COLOR_PRESETS.length;
        if (cardIdx < 4) {
            return switch (cardIdx) {
                case 0, 2 -> 45;
                case 1 -> 55;
                default -> 46;
            };
        }
        int row2Count = this.visibleCbrCardCount() - 4;
        if (row2Count <= 2) {
            return 98;
        }
        if (row2Count == 3) {
            return cardIdx == 4 ? 64 : 65;
        }
        if (row2Count == 4) {
            return switch (cardIdx) {
                case 4 -> 40;
                case 5 -> 48;
                case 6 -> 55;
                default -> 48;
            };
        }
        return switch (cardIdx) {
            case 4 -> 28;
            case 5 -> 38;
            case 6 -> 48;
            case 7 -> 33;
            default -> 41;
        };
    }

    private int paintPresetX(int gridX, int index) {
        if (!this.hasCbrColantRow()) {
            return gridX + 6 + index * 15;
        }
        if (index < COLOR_PRESETS.length) {
            return gridX + 6 + index * 26;
        }
        int cardIdx = index - COLOR_PRESETS.length;
        if (cardIdx < 4) {
            return switch (cardIdx) {
                case 0 -> gridX + 6;
                case 1 -> gridX + 54;
                case 2 -> gridX + 112;
                default -> gridX + 160;
            };
        }
        int row2Count = this.visibleCbrCardCount() - 4;
        if (row2Count <= 2) {
            return cardIdx == 4 ? gridX + 6 : gridX + 108;
        }
        if (row2Count == 3) {
            return switch (cardIdx) {
                case 4 -> gridX + 6;
                case 5 -> gridX + 73;
                default -> gridX + 141;
            };
        }
        if (row2Count == 4) {
            return switch (cardIdx) {
                case 4 -> gridX + 6;
                case 5 -> gridX + 49;
                case 6 -> gridX + 100;
                default -> gridX + 158;
            };
        }
        return switch (cardIdx) {
            case 4 -> gridX + 6;
            case 5 -> gridX + 37;
            case 6 -> gridX + 78;
            case 7 -> gridX + 129;
            default -> gridX + 165;
        };
    }

    private int paintPresetY(int gridY, int index) {
        if (!this.hasCbrColantRow()) {
            return gridY + 94;
        }
        if (index < COLOR_PRESETS.length) {
            return gridY + 63;
        }
        return index - COLOR_PRESETS.length < 4 ? gridY + 83 : gridY + 95;
    }

    private int paintPresetHeight(int index) {
        if (!this.hasCbrColantRow()) {
            return 10;
        }
        return index < COLOR_PRESETS.length ? 9 : 10;
    }

    private boolean isColorChangeEnabled() {
        double price = ClientAccess.CACHED_PRICES.getOrDefault("color_change", 500.0);
        return price >= 0.0;
    }

    protected void init() {
        int initialWheelCol;
        super.init();
        float scale = this.getScale();
        int scaledWidth = (int)((float)this.width / scale);
        int scaledHeight = (int)((float)this.height / scale);
        this.guiLeft = (scaledWidth - 640) / 2;
        this.guiTop = (scaledHeight - 360) / 2;
        Entity entity = Minecraft.getInstance().level.getEntity(this.vehicleEntityId);
        if (entity instanceof PoweredVehicleEntity) {
            this.vehicle = (PoweredVehicleEntity)entity;
            this.startX = this.vehicle.getX();
            this.startY = this.vehicle.getY();
            this.startZ = this.vehicle.getZ();
            this.originalColor = this.vehicle.getColor();
            this.originalEngine = this.vehicle.getEngineStack().copy();
            this.originalWheel = this.vehicle.getWheelStack().copy();
            this.originalSteering = this.vehicle.getSteeringWheelStack().copy();
            this.originalSpoiler = this.vehicle.getSpoilerStack().copy();
            this.originalHorn = this.vehicle.getHornStack().copy();
            this.selectedColor = this.originalColor;
            float[] hsb = TuningScreen.rgbToHsb(this.selectedColor >> 16 & 0xFF, this.selectedColor >> 8 & 0xFF, this.selectedColor & 0xFF);
            this.currentHue = hsb[0];
            this.currentSaturation = hsb[1];
            this.currentBrightness = hsb[2];
            this.selectedEngine = this.originalEngine.copy();
            this.selectedWheel = this.originalWheel.copy();
            initialWheelCol = -1;
            if (!this.selectedWheel.isEmpty() && this.selectedWheel.getItem() instanceof IDyeable) {
                initialWheelCol = IDyeable.getColorFromStack(this.selectedWheel);
            }
        } else {
            this.onClose();
            return;
        }
        this.selectedWheelColor = initialWheelCol;
        this.selectedSteeringWheel = this.originalSteering.copy();
        this.selectedSpoiler = this.originalSpoiler.copy();
        this.selectedHorn = this.originalHorn.copy();
        this.availableEngines.clear();
        this.availableEngines.add(ItemStack.EMPTY);
        ItemStack equippedEngine = this.vehicle.getEngineStack();
        if (this.vehicle.getProperties() != null) {
            IEngineType vehicleEngineType = this.vehicle.getProperties().getEngineType();
            for (ItemStack itemStack : this.rawEngines) {
                EngineItem engineItem;
                Item item;
                if (itemStack.isEmpty() || !this.isItemEnabled(itemStack) || !((item = itemStack.getItem()) instanceof EngineItem) || (engineItem = (EngineItem)item).getEngineType() != vehicleEngineType || itemStack.getItem() == equippedEngine.getItem()) continue;
                this.availableEngines.add(itemStack);
            }
        }
        this.availableWheels.clear();
        this.availableWheels.add(ItemStack.EMPTY);
        ItemStack equippedWheel = this.vehicle.getWheelStack();
        for (ItemStack itemStack : this.rawWheels) {
            if (itemStack.isEmpty() || !this.isItemEnabled(itemStack) || itemStack.getItem() == equippedWheel.getItem()) continue;
            this.availableWheels.add(itemStack);
        }
        this.availableSteeringWheels.clear();
        this.availableSteeringWheels.add(ItemStack.EMPTY);
        ItemStack equippedSteering = this.vehicle.getSteeringWheelStack();
        for (ItemStack itemStack : this.rawSteeringWheels) {
            if (itemStack.isEmpty() || !this.isItemEnabled(itemStack) || itemStack.getItem() == equippedSteering.getItem()) continue;
            this.availableSteeringWheels.add(itemStack);
        }
        this.availableSpoilers.clear();
        this.availableSpoilers.add(ItemStack.EMPTY);
        ItemStack itemStack = this.vehicle.getSpoilerStack();
        for (ItemStack itemStack2 : this.rawSpoilers) {
            if (itemStack2.isEmpty() || !this.isItemEnabled(itemStack2) || itemStack2.getItem() == itemStack.getItem()) continue;
            this.availableSpoilers.add(itemStack2);
        }
        this.availableHorns.clear();
        this.availableHorns.add(ItemStack.EMPTY);
        ItemStack itemStack3 = this.vehicle.getHornStack();
        for (ItemStack s : this.rawHorns) {
            if (s.isEmpty() || !this.isItemEnabled(s) || s.getItem() == itemStack3.getItem()) continue;
            this.availableHorns.add(s);
        }
        int n = this.guiLeft + 408;
        int colY = this.guiTop + 90;
        this.hexEditBox = new EditBox(this.font, n + 24, colY + 85, 46, 12, (Component)Component.literal((String)"HEX"));
        this.hexEditBox.setMaxLength(6);
        this.hexEditBox.setValue(String.format("%06X", this.selectedColor));
        this.hexEditBox.setTextColor(-1);
        this.hexEditBox.setResponder(text -> {
            try {
                String clean = text.replace("#", "").trim();
                if (clean.length() == 6) {
                    int activeCol;
                    int parsed = Integer.parseInt(clean, 16);
                    if (this.colorTarget == 0 && parsed != this.selectedColor) {
                        parsed = this.sanitizeManualPaintColor(parsed);
                    }
                    int n = this.colorTarget == 0 ? this.selectedColor : (activeCol = this.selectedWheelColor != -1 ? this.selectedWheelColor : 0xFFFFFF);
                    if (parsed != activeCol) {
                        if (this.colorTarget == 0) {
                            this.selectedColor = parsed;
                        } else {
                            this.selectedWheelColor = parsed;
                        }
                        float[] hsb = TuningScreen.rgbToHsb(parsed >> 16 & 0xFF, parsed >> 8 & 0xFF, parsed & 0xFF);
                        this.currentHue = hsb[0];
                        this.currentSaturation = hsb[1];
                        this.currentBrightness = hsb[2];
                    }
                }
            }
            catch (NumberFormatException numberFormatException) {
                // empty catch block
            }
        });
        this.hexEditBox.visible = false;
        this.hexEditBox.active = false;
        this.addWidget((GuiEventListener)this.hexEditBox);
        this.btnReset = (Button)this.addRenderableWidget((GuiEventListener)new Button(this.guiLeft + 412, this.guiTop + 326, 60, 18, (Component)Component.literal((String)"RESETEAZA"), btn -> {
            this.resetAllModifications();
            this.playClickSound();
        }, msg -> (MutableComponent)msg.get()){

            public void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
                int bg;
                boolean pressed;
                boolean hovered = this.isHoveredOrFocused();
                boolean active = this.active;
                int renderY = this.getY();
                if (hovered && active) {
                    --renderY;
                }
                boolean bl = pressed = hovered && active && GLFW.glfwGetMouseButton((long)Minecraft.getInstance().getWindow().getWindow(), (int)0) == 1;
                int n = active ? (pressed ? 0x44EF4444 : (hovered ? 586105924 : 0x14FFFFFF)) : (bg = 0x8FFFFFF);
                int border = active ? (pressed ? -1096636 : (hovered ? -1096636 : 0x20FFFFFF)) : 0x10FFFFFF;
                int textColor = active ? -1 : -10193781;
                guiGraphics.fill(this.getX(), renderY, this.getX() + this.width, renderY + this.height, bg);
                TuningScreen.this.renderThinBorder(guiGraphics, this.getX(), renderY, this.width, this.height, border);
                float textScale = 0.54f;
                String label = this.getMessage().getString();
                int textW = (int)((float)TuningScreen.this.font.width(label) * textScale);
                int tx = this.getX() + (this.width - textW) / 2;
                int ty = renderY + (this.height - (int)(9.0f * textScale)) / 2;
                if (pressed) {
                    ++tx;
                    ++ty;
                }
                TuningScreen.this.drawScaledString(guiGraphics, label, tx, ty, textScale, textColor);
            }
        });
        this.btnCheckout = (Button)this.addRenderableWidget((GuiEventListener)new Button(this.guiLeft + 476, this.guiTop + 326, 60, 18, (Component)Component.literal((String)"CUMPARA"), btn -> this.prepareCheckoutConfirmation(), msg -> (MutableComponent)msg.get()){

            public void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
                int bg;
                boolean pressed;
                boolean hovered = this.isHoveredOrFocused();
                boolean active = this.active;
                int renderY = this.getY();
                if (hovered && active) {
                    --renderY;
                }
                boolean bl = pressed = hovered && active && GLFW.glfwGetMouseButton((long)Minecraft.getInstance().getWindow().getWindow(), (int)0) == 1;
                int n = active ? (pressed ? 1141946753 : (hovered ? 571521409 : 0x14FFFFFF)) : (bg = 0x8FFFFFF);
                int border = active ? (pressed ? -15681151 : (hovered ? -15681151 : 0x20FFFFFF)) : 0x10FFFFFF;
                int textColor = active ? -1 : -10193781;
                guiGraphics.fill(this.getX(), renderY, this.getX() + this.width, renderY + this.height, bg);
                TuningScreen.this.renderThinBorder(guiGraphics, this.getX(), renderY, this.width, this.height, border);
                float textScale = 0.54f;
                String label = this.getMessage().getString();
                int textW = (int)((float)TuningScreen.this.font.width(label) * textScale);
                int tx = this.getX() + (this.width - textW) / 2;
                int ty = renderY + (this.height - (int)(9.0f * textScale)) / 2;
                if (pressed) {
                    ++tx;
                    ++ty;
                }
                TuningScreen.this.drawScaledString(guiGraphics, label, tx, ty, textScale, textColor);
            }
        });
        int closeBtnSize = 16;
        int closeBtnX = this.guiLeft + 640 - 8 - closeBtnSize;
        int closeBtnY = this.guiTop + (40 - closeBtnSize) / 2;
        this.btnCloseScreen = (Button)this.addRenderableWidget((GuiEventListener)new Button(closeBtnX, closeBtnY, closeBtnSize, closeBtnSize, (Component)Component.literal((String)"x"), btn -> this.onClose(), msg -> (MutableComponent)msg.get()){

            public void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
                boolean hovered = this.isHoveredOrFocused();
                int bg = hovered ? 871318596 : 336533290;
                int border = hovered ? 1089422404 : 0x1AFFFFFF;
                int textColor = hovered ? -495247 : -10193781;
                guiGraphics.fill(this.getX(), this.getY(), this.getX() + this.width, this.getY() + this.height, bg);
                TuningScreen.this.renderThinBorder(guiGraphics, this.getX(), this.getY(), this.width, this.height, border);
                int txtW = TuningScreen.this.font.width("x");
                int tx = this.getX() + (this.width - txtW) / 2;
                int ty = this.getY() + (this.height - 9) / 2;
                guiGraphics.drawString(TuningScreen.this.font, "x", tx, ty, textColor, false);
            }
        });
        int popW = 240;
        int popH = 180;
        int popX = this.guiLeft + (640 - popW) / 2;
        int popY = this.guiTop + (360 - popH) / 2;
        this.btnConfirmPurchase = (Button)this.addRenderableWidget((GuiEventListener)new Button(popX + 12, popY + popH - 24, 100, 18, (Component)Component.literal((String)"CONFIRMA"), btn -> {
            this.executePurchaseTransaction();
            this.onClose();
        }, msg -> (MutableComponent)msg.get()){

            public void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
                int bg;
                boolean pressed;
                boolean hovered = this.isHoveredOrFocused();
                boolean active = this.active;
                int renderY = this.getY();
                if (hovered && active) {
                    --renderY;
                }
                boolean bl = pressed = hovered && active && GLFW.glfwGetMouseButton((long)Minecraft.getInstance().getWindow().getWindow(), (int)0) == 1;
                int n = active ? (pressed ? 1141946753 : (hovered ? 571521409 : 0x14FFFFFF)) : (bg = 0x8FFFFFF);
                int border = active ? (pressed ? -15681151 : (hovered ? -15681151 : 0x20FFFFFF)) : 0x10FFFFFF;
                int textColor = active ? -1 : -10193781;
                guiGraphics.fill(this.getX(), renderY, this.getX() + this.width, renderY + this.height, bg);
                TuningScreen.this.renderThinBorder(guiGraphics, this.getX(), renderY, this.width, this.height, border);
                float textScale = 0.54f;
                String label = this.getMessage().getString();
                int textW = (int)((float)TuningScreen.this.font.width(label) * textScale);
                int tx = this.getX() + (this.width - textW) / 2;
                int ty = renderY + (this.height - (int)(9.0f * textScale)) / 2;
                if (pressed) {
                    ++tx;
                    ++ty;
                }
                TuningScreen.this.drawScaledString(guiGraphics, label, tx, ty, textScale, textColor);
            }
        });
        this.btnCancelPurchase = (Button)this.addRenderableWidget((GuiEventListener)new Button(popX + 128, popY + popH - 24, 100, 18, (Component)Component.literal((String)"ANULEAZA"), btn -> {
            this.showConfirmationModal = false;
            this.updateButtonStates();
            this.playCloseSound();
        }, msg -> (MutableComponent)msg.get()){

            public void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
                int bg;
                boolean pressed;
                boolean hovered = this.isHoveredOrFocused();
                boolean active = this.active;
                int renderY = this.getY();
                if (hovered && active) {
                    --renderY;
                }
                boolean bl = pressed = hovered && active && GLFW.glfwGetMouseButton((long)Minecraft.getInstance().getWindow().getWindow(), (int)0) == 1;
                int n = active ? (pressed ? 0x44EF4444 : (hovered ? 586105924 : 0x14FFFFFF)) : (bg = 0x8FFFFFF);
                int border = active ? (pressed ? -1096636 : (hovered ? -1096636 : 0x20FFFFFF)) : 0x10FFFFFF;
                int textColor = active ? -1 : -10193781;
                guiGraphics.fill(this.getX(), renderY, this.getX() + this.width, renderY + this.height, bg);
                TuningScreen.this.renderThinBorder(guiGraphics, this.getX(), renderY, this.width, this.height, border);
                float textScale = 0.54f;
                String label = this.getMessage().getString();
                int textW = (int)((float)TuningScreen.this.font.width(label) * textScale);
                int tx = this.getX() + (this.width - textW) / 2;
                int ty = renderY + (this.height - (int)(9.0f * textScale)) / 2;
                if (pressed) {
                    ++tx;
                    ++ty;
                }
                TuningScreen.this.drawScaledString(guiGraphics, label, tx, ty, textScale, textColor);
            }
        });
        this.selectCategory(0);
        this.calculateBaseStats();
        this.updatePerformanceStats();
        this.updateButtonStates();
        this.shortNamesCache.clear();
        this.formattedPricesCache.clear();
        ArrayList<ItemStack> allAvailable = new ArrayList<ItemStack>();
        allAvailable.addAll(this.availableEngines);
        allAvailable.addAll(this.availableWheels);
        allAvailable.addAll(this.availableSteeringWheels);
        allAvailable.addAll(this.availableSpoilers);
        allAvailable.addAll(this.availableHorns);
        if (this.vehicle != null) {
            allAvailable.add(this.vehicle.getEngineStack());
            allAvailable.add(this.vehicle.getWheelStack());
            allAvailable.add(this.vehicle.getSteeringWheelStack());
            allAvailable.add(this.vehicle.getSpoilerStack());
            allAvailable.add(this.vehicle.getHornStack());
            this.cachedVehicleName = this.font.plainSubstrByWidth(this.vehicle.getName().getString(), 180);
        }
        for (ItemStack s : allAvailable) {
            if (s.isEmpty()) continue;
            Item item = s.getItem();
            if (!this.shortNamesCache.containsKey(item)) {
                this.shortNamesCache.put(item, this.font.plainSubstrByWidth(s.getHoverName().getString(), 70));
            }
            if (this.formattedPricesCache.containsKey(item)) continue;
            double price = this.getItemPrice(s);
            this.formattedPricesCache.put(item, price == 0.0 ? "GRATUIT" : String.format(Locale.US, "%,.0f Lei", price).replace(",", "."));
        }
        this.lastTotalCost = -1.0;
    }

    private double getItemDefaultPrice(ItemStack stack) {
        if (stack.isEmpty()) {
            return 0.0;
        }
        String descId = stack.getItem().getDescriptionId();
        if (descId.contains("large_engine")) {
            return 8000.0;
        }
        if (descId.contains("electric_engine")) {
            return 6000.0;
        }
        if (descId.contains("engine")) {
            return 5000.0;
        }
        if (descId.contains("stage_3")) {
            return 6000.0;
        }
        if (descId.contains("stage_2")) {
            return 4000.0;
        }
        if (descId.contains("wheel_dolar") || descId.contains("wheel_egk") || descId.contains("wheel_flower") || descId.contains("wheel_hash") || descId.contains("wheel_hexagon") || descId.contains("wheel_mesh") || descId.contains("wheel_ninja") || descId.contains("wheel_octagon") || descId.contains("wheel_original") || descId.contains("wheel_snow_2") || descId.contains("wheel_snowflake") || descId.contains("wheel_spider") || descId.contains("wheel_split") || descId.contains("wheel_turbofans") || descId.contains("wheel_x")) {
            return 2500.0;
        }
        if (descId.contains("wheel")) {
            return 1000.0;
        }
        if (descId.contains("volan")) {
            return 800.0;
        }
        if (descId.contains("spoiler")) {
            return 2000.0;
        }
        if (descId.contains("horn")) {
            return 500.0;
        }
        return 0.0;
    }

    private double getItemPrice(ItemStack stack) {
        if (stack.isEmpty()) {
            return 0.0;
        }
        String descId = stack.getItem().getDescriptionId();
        double cached = ClientAccess.CACHED_PRICES.getOrDefault(descId, -1.0);
        if (cached >= 0.0) {
            return cached;
        }
        return this.getItemDefaultPrice(stack);
    }

    private double calculateTotalCost() {
        if (this.vehicle == null) {
            return 0.0;
        }
        double total = 0.0;
        if (this.selectedEngine.getItem() != this.vehicle.getEngineStack().getItem() && !this.selectedEngine.isEmpty()) {
            total += this.getItemPrice(this.selectedEngine);
        }
        ItemStack currentWheel = this.vehicle.getWheelStack();
        if (this.selectedWheel.getItem() != currentWheel.getItem()) {
            if (!this.selectedWheel.isEmpty()) {
                total += this.getItemPrice(this.selectedWheel);
            }
        } else {
            int currentWheelColor;
            int n = currentWheelColor = currentWheel.isEmpty() ? -1 : IDyeable.getColorFromStack(currentWheel);
            if (this.selectedWheelColor != currentWheelColor && !currentWheel.isEmpty()) {
                total += ClientAccess.CACHED_PRICES.getOrDefault("wheel_color_change", 300.0).doubleValue();
            }
        }
        if (this.selectedSteeringWheel.getItem() != this.vehicle.getSteeringWheelStack().getItem() && !this.selectedSteeringWheel.isEmpty()) {
            total += this.getItemPrice(this.selectedSteeringWheel);
        }
        if (this.selectedSpoiler.getItem() != this.vehicle.getSpoilerStack().getItem() && !this.selectedSpoiler.isEmpty()) {
            total += this.getItemPrice(this.selectedSpoiler);
        }
        if (this.selectedHorn.getItem() != this.vehicle.getHornStack().getItem() && !this.selectedHorn.isEmpty()) {
            total += this.getItemPrice(this.selectedHorn);
        }
        if (this.vehicle.getColor() != this.selectedColor) {
            total += ClientAccess.CACHED_PRICES.getOrDefault("color_change", 500.0).doubleValue();
        }
        return total;
    }

    private int getActiveListSize() {
        if (this.activeTab == 1 && !this.vehicle.getProperties().canChangeWheels()) {
            return 1;
        }
        if (this.activeTab == 3 && !this.vehicle.getProperties().canAttachSpoiler()) {
            return 1;
        }
        switch (this.activeTab) {
            case 0: {
                return this.availableEngines.size();
            }
            case 1: {
                return this.availableWheels.size();
            }
            case 2: {
                return this.availableSteeringWheels.size();
            }
            case 3: {
                return this.availableSpoilers.size();
            }
            case 4: {
                return this.availableHorns.size();
            }
        }
        return 0;
    }

    private int getMaxOptionScroll() {
        int listSize = this.getActiveListSize();
        int rows = (listSize + 1) / 2;
        int totalHeight = rows * 36;
        return Math.max(0, totalHeight - 112);
    }

    private void clampOptionScroll() {
        this.targetOptionScroll = Math.max(0.0, Math.min((double)this.getMaxOptionScroll(), this.targetOptionScroll));
    }

    private int getCartItemsCount() {
        if (this.vehicle == null) {
            return 0;
        }
        int count = 0;
        if (this.selectedEngine.getItem() != this.vehicle.getEngineStack().getItem() && !this.selectedEngine.isEmpty()) {
            ++count;
        }
        ItemStack currentWheel = this.vehicle.getWheelStack();
        if (this.selectedWheel.getItem() != currentWheel.getItem() && !this.selectedWheel.isEmpty()) {
            ++count;
        } else {
            int currentWheelColor;
            int n = currentWheelColor = currentWheel.isEmpty() ? -1 : IDyeable.getColorFromStack(currentWheel);
            if (this.selectedWheelColor != currentWheelColor && !currentWheel.isEmpty()) {
                ++count;
            }
        }
        if (this.selectedSteeringWheel.getItem() != this.vehicle.getSteeringWheelStack().getItem() && !this.selectedSteeringWheel.isEmpty()) {
            ++count;
        }
        if (this.selectedSpoiler.getItem() != this.vehicle.getSpoilerStack().getItem() && !this.selectedSpoiler.isEmpty()) {
            ++count;
        }
        if (this.selectedHorn.getItem() != this.vehicle.getHornStack().getItem() && !this.selectedHorn.isEmpty()) {
            ++count;
        }
        if (this.vehicle.getColor() != this.selectedColor) {
            ++count;
        }
        return count;
    }

    private int getMaxCartScroll() {
        return Math.max(0, this.getCartItemsCount() * 22 - 68);
    }

    private void clampCartScroll() {
        this.targetCartScroll = Math.max(0.0, Math.min((double)this.getMaxCartScroll(), this.targetCartScroll));
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        Object accTxt;
        this.hoveredItemStack = ItemStack.EMPTY;
        this.optionScrollAmount += (this.targetOptionScroll - this.optionScrollAmount) * 0.25;
        if (Math.abs(this.targetOptionScroll - this.optionScrollAmount) < 0.05) {
            this.optionScrollAmount = this.targetOptionScroll;
        }
        this.clampCartScroll();
        this.cartScrollAmount += (this.targetCartScroll - this.cartScrollAmount) * 0.25;
        if (Math.abs(this.targetCartScroll - this.cartScrollAmount) < 0.05) {
            this.cartScrollAmount = this.targetCartScroll;
        }
        this.renderBackground(guiGraphics);
        float scale = this.getScale();
        int adjMouseX = (int)((float)mouseX / scale);
        int adjMouseY = (int)((float)mouseY / scale);
        RenderSystem.setShaderColor((float)1.0f, (float)1.0f, (float)1.0f, (float)1.0f);
        guiGraphics.pose().pushPose();
        guiGraphics.pose().scale(scale, scale, 1.0f);
        this.drawRadialGlow(guiGraphics, this.guiLeft + 60, this.guiTop + 60, 150.0f, 184120086);
        this.drawRadialGlow(guiGraphics, this.guiLeft + 580, this.guiTop + 300, 150.0f, 167798527);
        this.fillGradientVertical(guiGraphics, this.guiLeft, this.guiTop, this.guiLeft + 640, this.guiTop + 360, -301265127, -100464878);
        this.renderThinBorder(guiGraphics, this.guiLeft, this.guiTop, 640, 360, 586773270);
        guiGraphics.fill(this.guiLeft + 1, this.guiTop + 1, this.guiLeft + 639, this.guiTop + 40, 572401979);
        guiGraphics.fill(this.guiLeft, this.guiTop + 40, this.guiLeft + 640, this.guiTop + 41, 871985942);
        int iconX = this.guiLeft + 12;
        int iconY = this.guiTop + 8;
        guiGraphics.fill(iconX, iconY, iconX + 24, iconY + 24, 452555542);
        this.renderThinBorder(guiGraphics, iconX, iconY, 24, 24, 871985942);
        this.drawIcon(guiGraphics, ICON_CAR_SERVICE, iconX + 4, iconY + 4, 16);
        this.drawScaledString(guiGraphics, "EGK ROLEPLAY", this.guiLeft + 42, this.guiTop + 11, 0.45f, -429290);
        this.drawScaledString(guiGraphics, "Tuning & Customization Workshop", this.guiLeft + 42, this.guiTop + 21, 0.85f, -7035976);
        String mecanicName = Minecraft.getInstance().getUser().getName();
        float mecanicScale = 1.08f;
        String mecanicLabel = "Mecanic: ";
        int mecanicLabelW = (int)((float)this.font.width(mecanicLabel) * mecanicScale);
        int mecanicNameW = (int)((float)this.font.width(mecanicName) * mecanicScale);
        int mecanicTotalTextW = mecanicLabelW + mecanicNameW;
        int mecanicIconSize = 12;
        int mecanicGap = 4;
        int mecanicPadding = 6;
        int mecanicBoxW = mecanicIconSize + mecanicGap + mecanicTotalTextW + mecanicPadding * 2;
        int stat2X = this.guiLeft + 472;
        int stat1X = stat2X - 8 - mecanicBoxW;
        int mecanicBoxH = 20;
        int mecanicBoxY = this.guiTop + 9;
        guiGraphics.fill(stat1X, mecanicBoxY, stat1X + mecanicBoxW, mecanicBoxY + mecanicBoxH, 336533290);
        this.renderThinBorder(guiGraphics, stat1X, mecanicBoxY, mecanicBoxW, mecanicBoxH, 0x1AFFFFFF);
        int mecanicStartX = stat1X + mecanicPadding;
        int mecanicIconY = mecanicBoxY + (mecanicBoxH - mecanicIconSize) / 2;
        int mecanicTextY = mecanicBoxY + (mecanicBoxH - (int)(9.0f * mecanicScale)) / 2;
        this.drawIcon(guiGraphics, ICON_USER, mecanicStartX, mecanicIconY, mecanicIconSize);
        this.drawScaledString(guiGraphics, mecanicLabel, mecanicStartX + mecanicIconSize + mecanicGap, mecanicTextY, mecanicScale, -1);
        this.drawScaledString(guiGraphics, mecanicName, mecanicStartX + mecanicIconSize + mecanicGap + mecanicLabelW, mecanicTextY, mecanicScale, -429290);
        double walletBalance = org.egk.core.client.ClientAccess.atmBalance;
        String walletText = String.format(Locale.US, "%,.0f Lei", walletBalance).replace(",", ".");
        int budgetBoxH = 20;
        int budgetBoxY = this.guiTop + 9;
        guiGraphics.fill(stat2X, budgetBoxY, stat2X + 140, budgetBoxY + budgetBoxH, 336533290);
        this.renderThinBorder(guiGraphics, stat2X, budgetBoxY, 140, budgetBoxH, 0x1AFFFFFF);
        float budgetScale = 1.08f;
        String budgetLabel = "BUGET: ";
        int labelW = (int)((float)this.font.width(budgetLabel) * budgetScale);
        int valW = (int)((float)this.font.width(walletText) * budgetScale);
        int totalTextW = labelW + valW;
        int iconSize = 12;
        int gap = 4;
        int totalW = iconSize + gap + totalTextW;
        int startX = stat2X + (140 - totalW) / 2;
        int budgetIconY = budgetBoxY + (budgetBoxH - iconSize) / 2;
        int textY = budgetBoxY + (budgetBoxH - (int)(9.0f * budgetScale)) / 2;
        this.drawIcon(guiGraphics, ICON_BANK, startX, budgetIconY, iconSize);
        this.drawScaledString(guiGraphics, budgetLabel, startX + iconSize + gap, textY, budgetScale, -1);
        this.drawScaledString(guiGraphics, walletText, startX + iconSize + gap + labelW, textY, budgetScale, -13315175);
        int navX = this.guiLeft + 12;
        int navY = this.guiTop + 44;
        int navH = 22;
        String[] catLabels = new String[]{"CAROSERIE", "JANTE", "CULOARE J.", "SPOILER", "MOTOR", "VOLAN", "CLAXON"};
        ItemStack[] catItemIcons = new ItemStack[]{new ItemStack((ItemLike)ModItems.SPRAY_CAN.get()), new ItemStack((ItemLike)ModItems.STANDARD_WHEEL.get()), new ItemStack((ItemLike)ModItems.SPRAY_CAN.get()), new ItemStack((ItemLike)ModItems.SPOILER_STANDARD.get()), new ItemStack((ItemLike)ModItems.IRON_SMALL_ENGINE.get()), new ItemStack((ItemLike)ModItems.VOLAN_R_LINE.get()), new ItemStack((ItemLike)ModItems.HORN1.get())};
        for (int i = 0; i < 7; ++i) {
            int border;
            int bg;
            boolean isHover;
            int btnX = navX + i * 88;
            boolean isCurrent = this.activeCategory == i;
            boolean bl = isHover = adjMouseX >= btnX && adjMouseX < btnX + 85 && adjMouseY >= navY && adjMouseY < navY + navH;
            int n = isCurrent ? 871985942 : (bg = isHover ? 0x22FFFFFF : 0x14FFFFFF);
            int n2 = isCurrent ? -429290 : (border = isHover ? 0x33FFFFFF : 0x10FFFFFF);
            int textColor = isCurrent ? -1 : (isHover ? -1906448 : -7035976);
            guiGraphics.fill(btnX, navY, btnX + 85, navY + navH, bg);
            this.renderThinBorder(guiGraphics, btnX, navY, 85, navH, border);
            guiGraphics.renderFakeItem(catItemIcons[i], btnX + 4, navY + 3);
            float textScale = 0.85f;
            String boldText = "\u00a7l" + catLabels[i];
            int textW = (int)((float)this.font.width(boldText) * textScale);
            int tx = btnX + 22 + (59 - textW) / 2;
            int ty = navY + (navH - (int)(9.0f * textScale)) / 2;
            this.drawScaledString(guiGraphics, boldText, tx, ty, textScale, textColor);
        }
        int leftColX = this.guiLeft + 12;
        int leftColY = this.guiTop + 72;
        int leftColW = 384;
        int viewH = 200;
        guiGraphics.fill(leftColX, leftColY, leftColX + leftColW, leftColY + viewH, 0xAFFFFFF);
        this.renderThinBorder(guiGraphics, leftColX, leftColY, leftColW, viewH, 0xDFFFFFF);
        int overlayY = leftColY + 8;
        String overlayText = "Vizionare vehicul";
        float overlayTextScale = 0.5f;
        int overlayTextW = (int)((float)this.font.width(overlayText) * overlayTextScale);
        int overlayDotSize = 4;
        int overlayGap = 4;
        int overlayContentW = overlayDotSize + overlayGap + overlayTextW;
        int overlayPadding = 6;
        int overlayW = overlayContentW + overlayPadding * 2;
        guiGraphics.fill(leftColX + 8, overlayY, leftColX + 8 + overlayW, overlayY + 14, -871558109);
        this.renderThinBorder(guiGraphics, leftColX + 8, overlayY, overlayW, 14, 586773270);
        int overlayStartX = leftColX + 8 + overlayPadding;
        int overlayDotY = overlayY + (14 - overlayDotSize) / 2;
        int overlayTextY = overlayY + (14 - (int)(9.0f * overlayTextScale)) / 2;
        boolean pulse = System.currentTimeMillis() / 500L % 2L == 0L;
        guiGraphics.fill(overlayStartX, overlayDotY, overlayStartX + overlayDotSize, overlayDotY + overlayDotSize, pulse ? -15681151 : -16484265);
        this.drawScaledString(guiGraphics, overlayText, overlayStartX + overlayDotSize + overlayGap, overlayTextY, overlayTextScale, -1906448);
        if (this.vehicle != null) {
            ItemStack baseWheel;
            WheeledVehicleEntity road;
            int origColor = this.vehicle.getColor();
            ItemStack origEngine = this.vehicle.getEngineStack();
            ItemStack origWheel = this.vehicle.getWheelStack();
            PoweredVehicleEntity poweredVehicleEntity = this.vehicle;
            WheeledVehicleEntity roadVehicle = poweredVehicleEntity instanceof WheeledVehicleEntity ? (road = (WheeledVehicleEntity)poweredVehicleEntity) : null;
            CompoundTag wheelState = roadVehicle == null ? null : roadVehicle.copyWheelState();
            ItemStack origSteering = this.vehicle.getSteeringWheelStack();
            ItemStack origSpoiler = this.vehicle.getSpoilerStack();
            ItemStack itemStack = baseWheel = this.selectedWheel.isEmpty() ? origWheel : this.selectedWheel;
            if (baseWheel != this.lastBaseWheel || this.selectedWheelColor != this.lastWheelColor) {
                this.lastBaseWheel = baseWheel;
                this.lastWheelColor = this.selectedWheelColor;
                if (!baseWheel.isEmpty()) {
                    this.cachedPreviewWheel = baseWheel.copy();
                    if (this.cachedPreviewWheel.getItem() instanceof IDyeable && this.selectedWheelColor != -1) {
                        ((IDyeable)this.cachedPreviewWheel.getItem()).setColor(this.cachedPreviewWheel, this.selectedWheelColor);
                    }
                } else {
                    this.cachedPreviewWheel = ItemStack.EMPTY;
                }
            }
            try {
                this.vehicle.setColor(this.selectedColor);
                this.vehicle.setEngineStack(this.selectedEngine.isEmpty() ? origEngine : this.selectedEngine);
                boolean previewWheelDiffers = this.hasWheelPreviewOverride(origWheel);
                if (roadVehicle == null || previewWheelDiffers) {
                    this.vehicle.setWheelStack(this.cachedPreviewWheel);
                }
                this.vehicle.setSteeringWheelStack(this.selectedSteeringWheel.isEmpty() ? origSteering : this.selectedSteeringWheel);
                this.vehicle.setSpoilerStack(this.selectedSpoiler.isEmpty() ? origSpoiler : this.selectedSpoiler);
                int centerX = leftColX + leftColW / 2;
                int centerY = leftColY + viewH / 2 + 35;
                int vehicleScale = 33;
                Quaternionf pose = new Quaternionf().rotateZ((float)Math.PI).rotateX((float)Math.toRadians(this.rotationPitch)).rotateY((float)Math.toRadians(this.rotationYaw));
                TuningScreen.renderVehiclePreview(guiGraphics, centerX, centerY, vehicleScale, pose, this.vehicle);
            }
            finally {
                this.vehicle.setColor(origColor);
                this.vehicle.setEngineStack(origEngine);
                this.vehicle.setWheelStack(origWheel);
                if (roadVehicle != null) {
                    roadVehicle.restoreWheelState(wheelState);
                }
                this.vehicle.setSteeringWheelStack(origSteering);
                this.vehicle.setSpoilerStack(origSpoiler);
            }
        }
        int telY = leftColY + 204;
        int telH = 72;
        guiGraphics.fill(leftColX, telY, leftColX + leftColW, telY + telH, 336533290);
        this.renderThinBorder(guiGraphics, leftColX, telY, leftColW, telH, 0xDFFFFFF);
        String statTitle = "\u00a7lSTATISTICI IN TIMP REAL";
        float titleScale = 0.65f;
        int titleW = (int)((float)this.font.width(statTitle) * titleScale);
        int titleX = leftColX + (leftColW - titleW) / 2;
        this.drawScaledString(guiGraphics, statTitle, titleX, telY + 5, titleScale, -429290);
        guiGraphics.fill(leftColX + 6, telY + 16, leftColX + leftColW - 6, telY + 17, 0x12FFFFFF);
        int gridColW = leftColW / 2;
        this.drawScaledString(guiGraphics, "Viteza de Top", leftColX + 8, telY + 22, 0.54f, -7035976);
        Object speedTxt = String.format(Locale.US, "%.1f km/h", Float.valueOf(this.currentMaxSpeed));
        if (this.currentMaxSpeed > this.baseMaxSpeed) {
            speedTxt = (String)speedTxt + String.format(Locale.US, " (+%.1f)", Float.valueOf(this.currentMaxSpeed - this.baseMaxSpeed));
        } else if (this.currentMaxSpeed < this.baseMaxSpeed) {
            speedTxt = (String)speedTxt + String.format(Locale.US, " (%.1f)", Float.valueOf(this.currentMaxSpeed - this.baseMaxSpeed));
        }
        int speedW = (int)((float)this.font.width((String)speedTxt) * 0.5f);
        int speedColor = this.currentMaxSpeed > this.baseMaxSpeed ? -13315175 : (this.currentMaxSpeed < this.baseMaxSpeed ? -1096636 : -1906448);
        this.drawScaledString(guiGraphics, (String)speedTxt, leftColX + gridColW - 8 - speedW, telY + 23, 0.5f, speedColor);
        guiGraphics.fill(leftColX + 8, telY + 31, leftColX + gridColW - 8, telY + 33, -15920093);
        float spBasePct = Math.min(1.0f, this.baseMaxSpeed / 180.0f);
        float spCurPct = Math.min(1.0f, this.currentMaxSpeed / 180.0f);
        int spBaseW = (int)((float)(gridColW - 16) * spBasePct);
        int spCurW = (int)((float)(gridColW - 16) * spCurPct);
        if (this.currentMaxSpeed >= this.baseMaxSpeed) {
            guiGraphics.fill(leftColX + 8, telY + 31, leftColX + 8 + spBaseW, telY + 33, -10193781);
            if (spCurW > spBaseW) {
                guiGraphics.fill(leftColX + 8 + spBaseW, telY + 31, leftColX + 8 + spCurW, telY + 33, -15681151);
            }
        } else {
            guiGraphics.fill(leftColX + 8, telY + 31, leftColX + 8 + spCurW, telY + 33, -10193781);
            guiGraphics.fill(leftColX + 8 + spCurW, telY + 31, leftColX + 8 + spBaseW, telY + 33, -1096636);
        }
        this.drawScaledString(guiGraphics, "Acceleratie 0-100", leftColX + gridColW + 8, telY + 22, 0.54f, -7035976);
        Object object = accTxt = this.currentAccelTime >= 60.0f ? "N/A" : String.format(Locale.US, "%.1fs (0-60)", Float.valueOf(this.currentAccelTime));
        if (this.currentAccelTime < this.baseAccelTime && this.currentAccelTime < 60.0f) {
            accTxt = (String)accTxt + String.format(Locale.US, " (-%.1fs)", Float.valueOf(this.baseAccelTime - this.currentAccelTime));
        } else if (this.currentAccelTime > this.baseAccelTime && this.currentAccelTime < 60.0f) {
            accTxt = (String)accTxt + String.format(Locale.US, " (+%.1fs)", Float.valueOf(this.currentAccelTime - this.baseAccelTime));
        }
        int accW = (int)((float)this.font.width((String)accTxt) * 0.5f);
        int accColor = this.currentAccelTime < this.baseAccelTime ? -13315175 : (this.currentAccelTime > this.baseAccelTime ? -1096636 : -1906448);
        this.drawScaledString(guiGraphics, (String)accTxt, leftColX + leftColW - 8 - accW, telY + 23, 0.5f, accColor);
        guiGraphics.fill(leftColX + gridColW + 8, telY + 31, leftColX + leftColW - 8, telY + 33, -15920093);
        float acBasePct = Math.max(0.0f, Math.min(1.0f, 1.0f - this.baseAccelTime / 10.0f));
        float acCurPct = Math.max(0.0f, Math.min(1.0f, 1.0f - this.currentAccelTime / 10.0f));
        int acBaseW = (int)((float)(gridColW - 16) * acBasePct);
        int acCurW = (int)((float)(gridColW - 16) * acCurPct);
        if (acCurPct >= acBasePct) {
            guiGraphics.fill(leftColX + gridColW + 8, telY + 31, leftColX + gridColW + 8 + acBaseW, telY + 33, -10193781);
            if (acCurW > acBaseW) {
                guiGraphics.fill(leftColX + gridColW + 8 + acBaseW, telY + 31, leftColX + gridColW + 8 + acCurW, telY + 33, -15681151);
            }
        } else {
            guiGraphics.fill(leftColX + gridColW + 8, telY + 31, leftColX + gridColW + 8 + acCurW, telY + 33, -10193781);
            guiGraphics.fill(leftColX + gridColW + 8 + acCurW, telY + 31, leftColX + gridColW + 8 + acBaseW, telY + 33, -1096636);
        }
        this.drawScaledString(guiGraphics, "Forta de Franare", leftColX + 8, telY + 44, 0.54f, -7035976);
        Object brkTxt = String.format(Locale.US, "%.1f / 10", Float.valueOf(this.currentBrakingVal * 10.0f));
        if (this.currentBrakingVal > this.baseBrakingVal) {
            brkTxt = (String)brkTxt + String.format(Locale.US, " (+%.1f)", Float.valueOf((this.currentBrakingVal - this.baseBrakingVal) * 10.0f));
        } else if (this.currentBrakingVal < this.baseBrakingVal) {
            brkTxt = (String)brkTxt + String.format(Locale.US, " (%.1f)", Float.valueOf((this.currentBrakingVal - this.baseBrakingVal) * 10.0f));
        }
        int brkW = (int)((float)this.font.width((String)brkTxt) * 0.5f);
        int brakeColor = this.currentBrakingVal > this.baseBrakingVal ? -13315175 : (this.currentBrakingVal < this.baseBrakingVal ? -1096636 : -1906448);
        this.drawScaledString(guiGraphics, (String)brkTxt, leftColX + gridColW - 8 - brkW, telY + 45, 0.5f, brakeColor);
        guiGraphics.fill(leftColX + 8, telY + 53, leftColX + gridColW - 8, telY + 55, -15920093);
        int brBaseW = (int)((float)(gridColW - 16) * this.baseBrakingVal);
        int brCurW = (int)((float)(gridColW - 16) * this.currentBrakingVal);
        if (this.currentBrakingVal >= this.baseBrakingVal) {
            guiGraphics.fill(leftColX + 8, telY + 53, leftColX + 8 + brBaseW, telY + 55, -10193781);
            if (brCurW > brBaseW) {
                guiGraphics.fill(leftColX + 8 + brBaseW, telY + 53, leftColX + 8 + brCurW, telY + 55, -15681151);
            }
        } else {
            guiGraphics.fill(leftColX + 8, telY + 53, leftColX + 8 + brCurW, telY + 55, -10193781);
            guiGraphics.fill(leftColX + 8 + brCurW, telY + 53, leftColX + 8 + brBaseW, telY + 55, -1096636);
        }
        this.drawScaledString(guiGraphics, "Manevrabilitate (Tractiune)", leftColX + gridColW + 8, telY + 44, 0.54f, -7035976);
        Object trcTxt = String.format(Locale.US, "%.1f / 10", Float.valueOf(this.currentHandlingVal * 10.0f));
        if (this.currentHandlingVal > this.baseHandlingVal) {
            trcTxt = (String)trcTxt + String.format(Locale.US, " (+%.1f)", Float.valueOf((this.currentHandlingVal - this.baseHandlingVal) * 10.0f));
        } else if (this.currentHandlingVal < this.baseHandlingVal) {
            trcTxt = (String)trcTxt + String.format(Locale.US, " (%.1f)", Float.valueOf((this.currentHandlingVal - this.baseHandlingVal) * 10.0f));
        }
        int trcW = (int)((float)this.font.width((String)trcTxt) * 0.5f);
        int tractionColor = this.currentHandlingVal > this.baseHandlingVal ? -13315175 : (this.currentHandlingVal < this.baseHandlingVal ? -1096636 : -1906448);
        this.drawScaledString(guiGraphics, (String)trcTxt, leftColX + leftColW - 8 - trcW, telY + 45, 0.5f, tractionColor);
        guiGraphics.fill(leftColX + gridColW + 8, telY + 53, leftColX + leftColW - 8, telY + 55, -15920093);
        int trBaseW = (int)((float)(gridColW - 16) * this.baseHandlingVal);
        int trCurW = (int)((float)(gridColW - 16) * this.currentHandlingVal);
        if (this.currentHandlingVal >= this.baseHandlingVal) {
            guiGraphics.fill(leftColX + gridColW + 8, telY + 53, leftColX + gridColW + 8 + trBaseW, telY + 55, -10193781);
            if (trCurW > trBaseW) {
                guiGraphics.fill(leftColX + gridColW + 8 + trBaseW, telY + 53, leftColX + gridColW + 8 + trCurW, telY + 55, -15681151);
            }
        } else {
            guiGraphics.fill(leftColX + gridColW + 8, telY + 53, leftColX + gridColW + 8 + trCurW, telY + 55, -10193781);
            guiGraphics.fill(leftColX + gridColW + 8 + trCurW, telY + 53, leftColX + gridColW + 8 + trBaseW, telY + 55, -1096636);
        }
        int rightColX = this.guiLeft + 408;
        int rightColY = this.guiTop + 72;
        int rightColW = 220;
        int catH = 136;
        guiGraphics.fill(rightColX, rightColY, rightColX + rightColW, rightColY + catH, 0x14FFFFFF);
        this.renderThinBorder(guiGraphics, rightColX, rightColY, rightColW, catH, 0xDFFFFFF);
        this.drawIcon(guiGraphics, ICON_LIST, rightColX + 8, rightColY + 6, 12);
        this.drawScaledString(guiGraphics, "CATALOG OPTIUNI", rightColX + 24, rightColY + 8, 0.58f, -429290);
        int activeListSize = this.getActiveListSize();
        if (this.activeCategory != 0 && this.activeCategory != 2) {
            this.drawScaledString(guiGraphics, activeListSize + " variante disponibile", rightColX + rightColW - 80, rightColY + 8, 0.44f, -10193781);
            int gridX = rightColX + 4;
            int gridY = rightColY + 20;
            int gridW = 212;
            int gridH = 112;
            guiGraphics.fill(gridX, gridY, gridX + gridW, gridY + gridH, 0x14000000);
            this.renderThinBorder(guiGraphics, gridX - 1, gridY - 1, gridW + 2, gridH + 2, 0x1AFFFFFF);
            guiGraphics.enableScissor((int)((float)gridX * scale), (int)((float)gridY * scale), (int)((float)(gridX + gridW) * scale), (int)((float)(gridY + gridH) * scale));
            int startY = gridY - (int)this.optionScrollAmount;
            boolean isCompatible = true;
            if (this.activeTab == 1 && !this.vehicle.getProperties().canChangeWheels()) {
                isCompatible = false;
            }
            if (this.activeTab == 3 && !this.vehicle.getProperties().canAttachSpoiler()) {
                isCompatible = false;
            }
            if (!isCompatible) {
                this.drawScaledString(guiGraphics, "Necompatibil cu acest vehicul", gridX + 8, gridY + 12, 0.58f, -1096636);
            } else {
                for (int j = 0; j < activeListSize; ++j) {
                    int priceColor;
                    String displayPriceText;
                    boolean isEquipped;
                    String priceText;
                    String nameText;
                    int bg;
                    int col = j % 2;
                    int row = j / 2;
                    int cardX = gridX + 2 + col * 104;
                    int cardY = startY + 2 + row * 36;
                    int cardW = 100;
                    int cardH = 34;
                    if (cardY + cardH <= gridY || cardY >= gridY + gridH) continue;
                    boolean isCardHovered = adjMouseX >= cardX && adjMouseX < cardX + cardW && adjMouseY >= cardY && adjMouseY < cardY + cardH;
                    boolean isCardSelected = this.isItemSelected(j);
                    int n = isCardSelected ? 586773270 : (bg = isCardHovered ? 0x14FFFFFF : 0x8FFFFFF);
                    int border = isCardSelected ? -429290 : (isCardHovered ? 0x4DFFFFFF : 0x1AFFFFFF);
                    guiGraphics.fill(cardX, cardY, cardX + cardW, cardY + cardH, bg);
                    this.renderThinBorder(guiGraphics, cardX, cardY, cardW, cardH, border);
                    ItemStack stack = this.getActiveListStack(j);
                    if (isCardHovered && !stack.isEmpty()) {
                        this.hoveredItemStack = stack;
                    }
                    ItemStack originalStack = this.getOriginalItemForActiveTab();
                    ItemStack displayIcon = stack.isEmpty() ? (!originalStack.isEmpty() ? originalStack : this.getTabIcon(this.activeTab)) : stack;
                    int itemX = cardX + 4;
                    int itemY = cardY + 9;
                    guiGraphics.renderFakeItem(displayIcon, itemX, itemY);
                    if (stack.isEmpty()) {
                        nameText = !originalStack.isEmpty() ? this.shortNamesCache.computeIfAbsent(originalStack.getItem(), item -> this.font.plainSubstrByWidth(originalStack.getHoverName().getString(), 52)) : "ORIGINAL";
                        priceText = "GRATUIT";
                        ItemStack currentEquipped = this.getEquippedItemForActiveTab();
                        isEquipped = currentEquipped.getItem() == originalStack.getItem();
                    } else {
                        nameText = this.shortNamesCache.computeIfAbsent(stack.getItem(), item -> this.font.plainSubstrByWidth(stack.getHoverName().getString(), 52));
                        isEquipped = this.isEquippedOnVehicle(stack);
                        priceText = this.formattedPricesCache.computeIfAbsent(stack.getItem(), item -> this.getItemPrice(stack) == 0.0 ? "GRATUIT" : String.format(Locale.US, "%,.0f Lei", this.getItemPrice(stack)).replace(",", "."));
                    }
                    float nameScale = 0.65f;
                    int nameColor = isCardHovered ? -1 : -3025445;
                    int nameW = (int)((float)this.font.width(nameText) * nameScale);
                    int txName = cardX + 22 + (74 - nameW) / 2;
                    this.drawScaledString(guiGraphics, nameText, txName, cardY + 5, nameScale, nameColor);
                    float priceScale = 0.62f;
                    if (isEquipped) {
                        displayPriceText = "\u00a7lECHIPAT";
                        priceColor = -15681151;
                    } else {
                        displayPriceText = priceText;
                        priceColor = -429290;
                    }
                    int priceTextW = (int)((float)this.font.width(displayPriceText) * priceScale);
                    int txPrice = cardX + 22 + (74 - priceTextW) / 2;
                    this.drawScaledString(guiGraphics, displayPriceText, txPrice, cardY + 20, priceScale, priceColor);
                }
            }
            guiGraphics.disableScissor();
            int maxScroll = this.getMaxOptionScroll();
            if (maxScroll > 0 && isCompatible) {
                int scrollBarX = gridX + gridW - 4;
                double ratio = (double)gridH / (double)((activeListSize + 1) / 2 * 36);
                int thumbH = (int)Math.max(12.0, (double)gridH * ratio);
                int thumbY = gridY + (int)(this.optionScrollAmount / (double)maxScroll * (double)(gridH - thumbH));
                guiGraphics.fill(scrollBarX, gridY, scrollBarX + 2, gridY + gridH, 0x14FFFFFF);
                boolean isHoverThumb = adjMouseX >= scrollBarX - 2 && adjMouseX < scrollBarX + 4 && adjMouseY >= thumbY && adjMouseY < thumbY + thumbH;
                int thumbColor = isHoverThumb || this.isDraggingOptionScrollbar ? -1711276033 : 0x4DFFFFFF;
                guiGraphics.fill(scrollBarX, thumbY, scrollBarX + 2, thumbY + thumbH, thumbColor);
            }
        } else {
            boolean isCompatible = this.colorTarget == 0 ? this.vehicle.canBeColored() && this.isColorChangeEnabled() : this.canColorWheels();
            int gridX = rightColX + 6;
            int gridY = rightColY + 22;
            if (!isCompatible) {
                this.drawScaledString(guiGraphics, "Necompatibil sau dezactivat", gridX + 8, gridY + 12, 0.58f, -1096636);
            } else {
                int[] nArray;
                int[] nArray2;
                int activeCol = this.colorTarget == 0 ? this.selectedColor : (this.selectedWheelColor != -1 ? this.selectedWheelColor : 0xFFFFFF);
                boolean twoRowPresets = this.hasCbrColantRow();
                if (twoRowPresets) {
                    int[] nArray3 = new int[3];
                    nArray3[0] = 0;
                    nArray3[1] = 13;
                    nArray2 = nArray3;
                    nArray3[2] = 26;
                } else {
                    int[] nArray4 = new int[3];
                    nArray4[0] = 4;
                    nArray4[1] = 24;
                    nArray2 = nArray4;
                    nArray4[2] = 44;
                }
                int[] sliderLabelY = nArray2;
                if (twoRowPresets) {
                    int[] nArray5 = new int[3];
                    nArray5[0] = 6;
                    nArray5[1] = 19;
                    nArray = nArray5;
                    nArray5[2] = 32;
                } else {
                    int[] nArray6 = new int[3];
                    nArray6[0] = 12;
                    nArray6[1] = 32;
                    nArray = nArray6;
                    nArray6[2] = 52;
                }
                int[] sliderBarY = nArray;
                int sliderH = twoRowPresets ? 4 : 6;
                int hexRowY = gridY + (twoRowPresets ? 40 : 65);
                String[] sliderLabels = new String[]{"Nuanta:", "Saturatie:", "Luminozitate:"};
                float[] sliderVals = new float[]{this.currentHue, this.currentSaturation, this.currentBrightness};
                for (int s = 0; s < 3; ++s) {
                    this.drawScaledString(guiGraphics, sliderLabels[s], gridX + 6, gridY + sliderLabelY[s], 0.5f, -7035976);
                    int segs = 25;
                    float segW = 200.0f / (float)segs;
                    int barY = gridY + sliderBarY[s];
                    for (int k = 0; k < segs; ++k) {
                        float val = ((float)k + 0.5f) / (float)segs;
                        int col = switch (s) {
                            case 0 -> TuningScreen.hsbToRgb(val, 1.0f, 1.0f);
                            case 1 -> TuningScreen.hsbToRgb(this.currentHue, val, this.currentBrightness);
                            default -> TuningScreen.hsbToRgb(this.currentHue, this.currentSaturation, val);
                        };
                        int xStart = gridX + 6 + (int)((float)k * segW);
                        int xEnd = k == segs - 1 ? gridX + 206 : gridX + 6 + (int)((float)(k + 1) * segW);
                        guiGraphics.fill(xStart, barY, xEnd, barY + sliderH, col);
                    }
                    this.renderThinBorder(guiGraphics, gridX + 5, barY - 1, 202, sliderH + 2, 0x4DFFFFFF);
                    int knobX = gridX + 6 + (int)(sliderVals[s] * 200.0f);
                    this.drawSliderIndicator(guiGraphics, knobX, barY, sliderH);
                }
                this.drawScaledString(guiGraphics, "#", gridX + 16, hexRowY + 3, 0.54f, -1);
                this.hexEditBox.setX(gridX + 24);
                this.hexEditBox.setY(hexRowY);
                this.hexEditBox.visible = !this.showConfirmationModal;
                this.hexEditBox.active = !this.showConfirmationModal;
                this.hexEditBox.render(guiGraphics, adjMouseX, adjMouseY, partialTick);
                int prevColX = gridX + 76;
                guiGraphics.fill(prevColX, hexRowY, prevColX + 14, hexRowY + 12, activeCol | 0xFF000000);
                this.renderThinBorder(guiGraphics, prevColX, hexRowY, 14, 12, 0x4DFFFFFF);
                int rstX = gridX + 94;
                int rstW = 30;
                int rstH = 12;
                boolean hoverRst = adjMouseX >= rstX && adjMouseX < rstX + rstW && adjMouseY >= hexRowY && adjMouseY < hexRowY + rstH;
                guiGraphics.fill(rstX, hexRowY, rstX + rstW, hexRowY + rstH, hoverRst ? 0x2BFFFFFF : 0x14FFFFFF);
                this.renderThinBorder(guiGraphics, rstX, hexRowY, rstW, rstH, hoverRst ? -16723201 : 0x20FFFFFF);
                this.drawCenteredScaledString(guiGraphics, "Reset", rstX + rstW / 2, hexRowY + 2, 0.52f, hoverRst ? -1 : -3025445);
                this.drawScaledString(guiGraphics, "Preseturi:", gridX + 6, gridY + (twoRowPresets ? 55 : 84), 0.5f, -7035976);
                if (twoRowPresets) {
                    this.drawScaledString(guiGraphics, "Colante:", gridX + 6, gridY + 75, 0.5f, -429290);
                }
                for (int c = 0; c < this.paintPresetCount(); ++c) {
                    int textCenterX;
                    int defaultBorder;
                    int pColor = this.paintPresetColor(c);
                    int pX = this.paintPresetX(gridX, c);
                    int pY = this.paintPresetY(gridY, c);
                    int width = this.paintPresetWidth(c);
                    int height = this.paintPresetHeight(c);
                    guiGraphics.fill(pX, pY, pX + width, pY + height, pColor | 0xFF000000);
                    ColantCard card = this.colantCardAtPresetIndex(c);
                    if (card != null && card.accent1() != 0) {
                        guiGraphics.fill(pX + 1, pY + 1, pX + 3, pY + height - 1, card.accent1());
                        guiGraphics.fill(pX + 3, pY + 1, pX + 5, pY + height - 1, card.accent2());
                    }
                    boolean isCurrentCol = activeCol == pColor;
                    boolean hoverP = adjMouseX >= pX && adjMouseX < pX + width && adjMouseY >= pY && adjMouseY < pY + height;
                    int n = defaultBorder = card != null ? card.border() : 0x22FFFFFF;
                    int border = isCurrentCol ? -16723201 : (hoverP ? -1 : defaultBorder);
                    this.renderThinBorder(guiGraphics, pX, pY, width, height, border);
                    if (card == null) continue;
                    int n3 = textCenterX = card.accent1() != 0 ? pX + (width + 4) / 2 : pX + width / 2;
                    float labelScale = width <= 42 ? 0.45f : (width <= 55 ? 0.5f : 0.54f);
                    this.drawCenteredScaledString(guiGraphics, card.label(), textCenterX, pY + 2, labelScale, card.textColor());
                }
            }
        }
        int cartY = this.guiTop + 218;
        int cartH = 130;
        guiGraphics.fill(rightColX, cartY, rightColX + rightColW, cartY + cartH, -301000918);
        this.renderThinBorder(guiGraphics, rightColX, cartY, rightColW, cartH, 871985942);
        this.drawIcon(guiGraphics, ICON_LIST, rightColX + 8, cartY + 6, 12);
        this.drawScaledString(guiGraphics, "MODIFICARI INSTALATE / PROGRAMATE", rightColX + 24, cartY + 8, 0.54f, -3025445);
        this.recalculateCartIfDirty();
        String badgeTxt = this.upgradesCount + " MODIFICARI";
        int badgeW = (int)((float)this.font.width(badgeTxt) * 0.44f);
        guiGraphics.fill(rightColX + rightColW - 12 - badgeW, cartY + 6, rightColX + rightColW - 6, cartY + 14, 452555542);
        this.renderThinBorder(guiGraphics, rightColX + rightColW - 12 - badgeW, cartY + 6, badgeW + 6, 8, 871985942);
        this.drawScaledString(guiGraphics, badgeTxt, rightColX + rightColW - 9 - badgeW, cartY + 8, 0.44f, -429290);
        int boxY = cartY + 18;
        int boxH = 76;
        guiGraphics.fill(rightColX + 6, boxY, rightColX + rightColW - 6, boxY + boxH, 0xAFFFFFF);
        this.renderThinBorder(guiGraphics, rightColX + 6, boxY, rightColW - 12, boxH, 0xDFFFFFF);
        if (this.premiumUpgradesList.isEmpty()) {
            this.drawCenteredScaledString(guiGraphics, "Nu ai selectat nicio modificare premium", rightColX + rightColW / 2, boxY + 34, 0.5f, -10193781);
        } else {
            guiGraphics.enableScissor((int)((float)(rightColX + 8) * scale), (int)((float)(boxY + 2) * scale), (int)((float)(rightColX + rightColW - 8) * scale), (int)((float)(boxY + boxH - 2) * scale));
            for (int k = 0; k < this.premiumUpgradesList.size(); ++k) {
                CartEntry e = this.premiumUpgradesList.get(k);
                int itemY = boxY + 4 + k * 22 - (int)this.cartScrollAmount;
                guiGraphics.fill(rightColX + 8, itemY, rightColX + rightColW - 8, itemY + 20, 0x14FFFFFF);
                this.renderThinBorder(guiGraphics, rightColX + 8, itemY, rightColW - 16, 20, 0xDFFFFFF);
                int cartIconX = rightColX + 12;
                int cartIconY = itemY + 2;
                if (e.color != -1) {
                    int colSq = 12;
                    int sqX = rightColX + 14;
                    int sqY = itemY + 4;
                    guiGraphics.fill(sqX, sqY, sqX + colSq, sqY + colSq, e.color | 0xFF000000);
                    this.renderThinBorder(guiGraphics, sqX, sqY, colSq, colSq, 0x4DFFFFFF);
                } else if (e.itemStack != null && !e.itemStack.isEmpty()) {
                    guiGraphics.renderFakeItem(e.itemStack, cartIconX, cartIconY);
                }
                this.drawScaledString(guiGraphics, e.name, rightColX + 32, itemY + 3, 0.5f, -1906448);
                this.drawScaledString(guiGraphics, e.category, rightColX + 32, itemY + 11, 0.4f, -10193781);
                String pStr = e.formattedPrice;
                int pW = (int)((float)this.font.width(pStr) * 0.5f);
                this.drawScaledString(guiGraphics, pStr, rightColX + rightColW - 24 - pW, itemY + 6, 0.5f, -429290);
                boolean hoverTrash = adjMouseX >= rightColX + rightColW - 20 && adjMouseX <= rightColX + rightColW - 10 && adjMouseY >= itemY + 5 && adjMouseY <= itemY + 15;
                this.drawIcon(guiGraphics, ICON_TRASH_CAN, rightColX + rightColW - 20, itemY + 5, 10);
                if (!hoverTrash) continue;
                this.renderThinBorder(guiGraphics, rightColX + rightColW - 21, itemY + 4, 12, 12, -1096636);
            }
            guiGraphics.disableScissor();
            int maxCartScroll = this.getMaxCartScroll();
            if (maxCartScroll > 0) {
                int scrollbarX = rightColX + rightColW - 10;
                int scrollbarY = boxY + 4;
                int scrollbarW = 2;
                int scrollbarH = 68;
                guiGraphics.fill(scrollbarX, scrollbarY, scrollbarX + scrollbarW, scrollbarY + scrollbarH, 0x1AFFFFFF);
                double ratio = 68.0 / (double)(this.premiumUpgradesList.size() * 22);
                int thumbH = (int)Math.max(12.0, 68.0 * ratio);
                int thumbY = scrollbarY + (int)(this.cartScrollAmount / (double)maxCartScroll * (double)(68 - thumbH));
                guiGraphics.fill(scrollbarX, thumbY, scrollbarX + scrollbarW, thumbY + thumbH, 0x4DFFFFFF);
            }
        }
        if (this.totalCost != this.lastTotalCost) {
            this.lastTotalCost = this.totalCost;
            this.cachedTotalCostText = String.format(Locale.US, "%,.0f Lei", this.lastTotalCost).replace(",", ".");
        }
        float costScale = 0.65f;
        String costLabel = "Cost: ";
        int costLabelW = (int)((float)this.font.width(costLabel) * costScale);
        int costValW = (int)((float)this.font.width(this.cachedTotalCostText) * costScale);
        int totalCostW = costLabelW + costValW;
        int tx = rightColX + rightColW - 6 - totalCostW;
        int ty = this.guiTop + 326 + (18 - (int)(9.0f * costScale)) / 2;
        this.drawScaledString(guiGraphics, costLabel, tx, ty, costScale, -7035976);
        this.drawScaledString(guiGraphics, this.cachedTotalCostText, tx + costLabelW, ty, costScale, this.totalCost > 0.0 ? -13315175 : -10193781);
        this.btnReset.setX(rightColX + 6);
        this.btnReset.setY(this.guiTop + 326);
        this.btnCheckout.setX(rightColX + 70);
        this.btnCheckout.setY(this.guiTop + 326);
        if (this.totalCost > walletBalance) {
            this.btnCheckout.active = false;
            this.btnCheckout.setMessage((Component)Component.literal((String)"FARA FONDURI"));
        } else {
            this.btnCheckout.active = this.totalCost > 0.0;
            this.btnCheckout.setMessage((Component)Component.literal((String)"CUMPARA"));
        }
        if (!this.showConfirmationModal) {
            this.btnReset.visible = true;
            this.btnCheckout.visible = true;
            this.btnCloseScreen.visible = true;
            super.render(guiGraphics, adjMouseX, adjMouseY, partialTick);
        } else {
            this.btnReset.visible = false;
            this.btnCheckout.visible = false;
            this.btnCloseScreen.visible = false;
        }
        if (this.showConfirmationModal) {
            guiGraphics.pose().pushPose();
            guiGraphics.pose().translate(0.0f, 0.0f, 400.0f);
            guiGraphics.fill(this.guiLeft, this.guiTop, this.guiLeft + 640, this.guiTop + 360, -670627309);
            int popW = 240;
            int popH = 180;
            int popX = this.guiLeft + (640 - popW) / 2;
            int popY = this.guiTop + (360 - popH) / 2;
            this.fillGradientVertical(guiGraphics, popX, popY, popX + popW, popY + popH, -233892054, -234748393);
            this.renderThinBorder(guiGraphics, popX, popY, popW, popH, -15681151);
            int checkX = popX + popW / 2 - 12;
            int checkY = popY + 12;
            guiGraphics.fill(checkX, checkY, checkX + 24, checkY + 24, 452555542);
            this.renderThinBorder(guiGraphics, checkX, checkY, 24, 24, -429290);
            this.drawIcon(guiGraphics, ICON_LIST, checkX + 4, checkY + 4, 16);
            this.drawCenteredScaledString(guiGraphics, "CONFIRMA CUMPARAREA", popX + popW / 2, popY + 42, 0.7f, -429290);
            this.drawCenteredScaledString(guiGraphics, "Esti sigur de aceste modificari?", popX + popW / 2, popY + 54, 0.44f, -6511697);
            int recY = popY + 68;
            int recH = 72;
            guiGraphics.fill(popX + 12, recY, popX + popW - 12, recY + recH, 572401979);
            this.renderThinBorder(guiGraphics, popX + 12, recY, popW - 24, recH, 0xDFFFFFF);
            guiGraphics.enableScissor((int)((float)(popX + 14) * scale), (int)((float)(recY + 2) * scale), (int)((float)(popX + popW - 14) * scale), (int)((float)(recY + recH - 2) * scale));
            for (int s = 0; s < this.receiptItemsList.size(); ++s) {
                ReceiptItem ri = this.receiptItemsList.get(s);
                int rowY = recY + 4 + s * 16;
                this.drawScaledString(guiGraphics, ri.name + " (" + ri.category + ")", popX + 16, rowY, 0.58f, -3025445);
                String riPrice = String.format(Locale.US, "%,.0f Lei", ri.price).replace(",", ".");
                int riW = (int)((float)this.font.width(riPrice) * 0.58f);
                this.drawScaledString(guiGraphics, riPrice, popX + popW - 16 - riW, rowY, 0.58f, -429290);
            }
            guiGraphics.disableScissor();
            String rTotStr = String.format(Locale.US, "%,.0f Lei", this.receiptTotalCost).replace(",", ".");
            this.drawScaledString(guiGraphics, "TOTAL DE PLATA:", popX + 14, recY + recH + 6, 0.56f, -7035976);
            int rTotW = (int)((float)this.font.width(rTotStr) * 0.6f);
            this.drawScaledString(guiGraphics, rTotStr, popX + popW - 14 - rTotW, recY + recH + 5, 0.6f, -13315175);
            this.btnConfirmPurchase.setX(popX + 12);
            this.btnConfirmPurchase.setY(popY + popH - 24);
            this.btnConfirmPurchase.render(guiGraphics, adjMouseX, adjMouseY, partialTick);
            this.btnCancelPurchase.setX(popX + 128);
            this.btnCancelPurchase.setY(popY + popH - 24);
            this.btnCancelPurchase.render(guiGraphics, adjMouseX, adjMouseY, partialTick);
            guiGraphics.pose().popPose();
        } else if (!this.hoveredItemStack.isEmpty()) {
            guiGraphics.renderTooltip(this.font, this.hoveredItemStack, adjMouseX, adjMouseY);
        }
        guiGraphics.pose().popPose();
    }

    private static void renderVehiclePreview(GuiGraphics guiGraphics, int x, int y, int scale, Quaternionf pose, Entity entity) {
        PoseStack posestack = guiGraphics.pose();
        posestack.pushPose();
        posestack.translate((double)x, (double)y, 300.0);
        posestack.mulPoseMatrix(new Matrix4f().scaling((float)scale, (float)scale, (float)(-scale)));
        posestack.mulPose(pose);
        RenderSystem.enableDepthTest();
        RenderSystem.setShaderLights((Vector3f)new Vector3f(-0.2f, 1.0f, -0.7f), (Vector3f)new Vector3f(0.2f, 1.0f, 0.7f));
        Lighting.setupForEntityInInventory();
        EntityRenderDispatcher renderDispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
        renderDispatcher.setRenderShadow(false);
        MultiBufferSource.BufferSource buffersource = Minecraft.getInstance().renderBuffers().bufferSource();
        float yawRot = entity.getYRot();
        float pitchRot = entity.getXRot();
        entity.setYRot(0.0f);
        entity.setXRot(0.0f);
        renderDispatcher.render(entity, 0.0, 0.0, 0.0, 0.0f, 1.0f, posestack, (MultiBufferSource)buffersource, 0xF000F0);
        buffersource.endBatch();
        entity.setYRot(yawRot);
        entity.setXRot(pitchRot);
        renderDispatcher.setRenderShadow(true);
        posestack.popPose();
        Lighting.setupFor3DItems();
    }

    private ItemStack getTabIcon(int tabIndex) {
        switch (tabIndex) {
            case 0: {
                return new ItemStack((ItemLike)ModItems.IRON_SMALL_ENGINE.get());
            }
            case 1: {
                return new ItemStack((ItemLike)ModItems.STANDARD_WHEEL.get());
            }
            case 2: {
                return new ItemStack((ItemLike)ModItems.VOLAN_R_LINE.get());
            }
            case 3: {
                return new ItemStack((ItemLike)ModItems.SPOILER_STANDARD.get());
            }
            case 4: {
                return new ItemStack((ItemLike)ModItems.HORN1.get());
            }
            case 5: {
                return new ItemStack((ItemLike)ModItems.SPRAY_CAN.get());
            }
        }
        return ItemStack.EMPTY;
    }

    private ItemStack getActiveListStack(int index) {
        switch (this.activeTab) {
            case 0: {
                return this.availableEngines.get(index);
            }
            case 1: {
                return this.availableWheels.get(index);
            }
            case 2: {
                return this.availableSteeringWheels.get(index);
            }
            case 3: {
                return this.availableSpoilers.get(index);
            }
            case 4: {
                return this.availableHorns.get(index);
            }
        }
        return ItemStack.EMPTY;
    }

    private boolean isItemSelected(int index) {
        switch (this.activeTab) {
            case 0: {
                ItemStack opt = this.availableEngines.get(index);
                if (opt.isEmpty()) {
                    return this.selectedEngine.isEmpty() || this.selectedEngine.getItem() == this.originalEngine.getItem();
                }
                return !this.selectedEngine.isEmpty() && this.selectedEngine.getItem() == opt.getItem();
            }
            case 1: {
                ItemStack opt = this.availableWheels.get(index);
                if (opt.isEmpty()) {
                    return this.selectedWheel.isEmpty() || this.selectedWheel.getItem() == this.originalWheel.getItem();
                }
                return !this.selectedWheel.isEmpty() && this.selectedWheel.getItem() == opt.getItem();
            }
            case 2: {
                ItemStack opt = this.availableSteeringWheels.get(index);
                if (opt.isEmpty()) {
                    return this.selectedSteeringWheel.isEmpty() || this.selectedSteeringWheel.getItem() == this.originalSteering.getItem();
                }
                return !this.selectedSteeringWheel.isEmpty() && this.selectedSteeringWheel.getItem() == opt.getItem();
            }
            case 3: {
                ItemStack opt = this.availableSpoilers.get(index);
                if (opt.isEmpty()) {
                    return this.selectedSpoiler.isEmpty() || this.selectedSpoiler.getItem() == this.originalSpoiler.getItem();
                }
                return !this.selectedSpoiler.isEmpty() && this.selectedSpoiler.getItem() == opt.getItem();
            }
            case 4: {
                ItemStack opt = this.availableHorns.get(index);
                if (opt.isEmpty()) {
                    return this.selectedHorn.isEmpty() || this.selectedHorn.getItem() == this.originalHorn.getItem();
                }
                return !this.selectedHorn.isEmpty() && this.selectedHorn.getItem() == opt.getItem();
            }
        }
        return false;
    }

    private boolean isEquippedOnVehicle(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        switch (this.activeTab) {
            case 0: {
                return stack.getItem() == this.vehicle.getEngineStack().getItem();
            }
            case 1: {
                return stack.getItem() == this.vehicle.getWheelStack().getItem();
            }
            case 2: {
                return stack.getItem() == this.vehicle.getSteeringWheelStack().getItem();
            }
            case 3: {
                return stack.getItem() == this.vehicle.getSpoilerStack().getItem();
            }
            case 4: {
                return stack.getItem() == this.vehicle.getHornStack().getItem();
            }
        }
        return false;
    }

    private void selectItem(int index) {
        switch (this.activeTab) {
            case 0: {
                ItemStack opt = this.availableEngines.get(index);
                this.selectedEngine = opt.isEmpty() ? this.originalEngine.copy() : opt.copy();
                this.playEngineRevs();
                break;
            }
            case 1: {
                ItemStack opt = this.availableWheels.get(index);
                this.selectedWheel = opt.isEmpty() ? this.originalWheel.copy() : opt.copy();
                break;
            }
            case 2: {
                ItemStack opt = this.availableSteeringWheels.get(index);
                this.selectedSteeringWheel = opt.isEmpty() ? this.originalSteering.copy() : opt.copy();
                break;
            }
            case 3: {
                ItemStack opt = this.availableSpoilers.get(index);
                this.selectedSpoiler = opt.isEmpty() ? this.originalSpoiler.copy() : opt.copy();
                break;
            }
            case 4: {
                ItemStack opt = this.availableHorns.get(index);
                this.selectedHorn = opt.isEmpty() ? this.originalHorn.copy() : opt.copy();
                this.playHornSound();
            }
        }
        this.updatePerformanceStats();
    }

    private void selectCategory(int catId) {
        this.activeCategory = catId;
        this.optionScrollAmount = 0.0;
        switch (catId) {
            case 0: {
                this.activeTab = 5;
                this.colorTarget = 0;
                break;
            }
            case 1: {
                this.activeTab = 1;
                break;
            }
            case 2: {
                this.activeTab = 5;
                this.colorTarget = 1;
                break;
            }
            case 3: {
                this.activeTab = 3;
                break;
            }
            case 4: {
                this.activeTab = 0;
                break;
            }
            case 5: {
                this.activeTab = 2;
                break;
            }
            case 6: {
                this.activeTab = 4;
            }
        }
        if (catId == 0 || catId == 2) {
            int activeCol = this.colorTarget == 0 ? this.selectedColor : (this.selectedWheelColor != -1 ? this.selectedWheelColor : 0xFFFFFF);
            float[] hsb = TuningScreen.rgbToHsb(activeCol >> 16 & 0xFF, activeCol >> 8 & 0xFF, activeCol & 0xFF);
            this.currentHue = hsb[0];
            this.currentSaturation = hsb[1];
            this.currentBrightness = hsb[2];
            if (this.hexEditBox != null) {
                this.hexEditBox.setValue(String.format("%06X", activeCol));
            }
        }
        this.rotationYaw = 202.5f;
        this.rotationPitch = -15.0f;
        this.updateButtonStates();
    }

    private void playEngineRevs() {
        Minecraft.getInstance().getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((SoundEvent)SoundEvents.MINECART_RIDING, (float)1.2f));
    }

    private void playHornSound() {
        Minecraft.getInstance().getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((SoundEvent)((SoundEvent)SoundEvents.NOTE_BLOCK_CHIME.get()), (float)1.0f));
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (this.showConfirmationModal) {
            return true;
        }
        float scale = this.getScale();
        double adjMouseX = mouseX / (double)scale;
        double adjMouseY = mouseY / (double)scale;
        int gridX = this.guiLeft + 408 + 4;
        int gridY = this.guiTop + 72 + 20;
        if (this.activeCategory != 0 && this.activeCategory != 2 && adjMouseX >= (double)gridX && adjMouseX < (double)(gridX + 212) && adjMouseY >= (double)gridY && adjMouseY < (double)(gridY + 112)) {
            this.targetOptionScroll -= delta * 36.0;
            this.clampOptionScroll();
            return true;
        }
        int cartBoxX = this.guiLeft + 414;
        int cartBoxY = this.guiTop + 236;
        if (adjMouseX >= (double)cartBoxX && adjMouseX < (double)(this.guiLeft + 622) && adjMouseY >= (double)cartBoxY && adjMouseY < (double)(cartBoxY + 76)) {
            this.targetCartScroll -= delta * 22.0;
            this.clampCartScroll();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        float scale = this.getScale();
        double adjMouseX = mouseX / (double)scale;
        double adjMouseY = mouseY / (double)scale;
        if (this.showConfirmationModal) {
            if (this.btnConfirmPurchase.mouseClicked(adjMouseX, adjMouseY, button)) {
                return true;
            }
            if (this.btnCancelPurchase.mouseClicked(adjMouseX, adjMouseY, button)) {
                return true;
            }
            return true;
        }
        int navX = this.guiLeft + 12;
        int navY = this.guiTop + 44;
        if (adjMouseY >= (double)navY && adjMouseY < (double)(navY + 22)) {
            for (int i = 0; i < 7; ++i) {
                int btnX = navX + i * 88;
                if (!(adjMouseX >= (double)btnX) || !(adjMouseX < (double)(btnX + 85))) continue;
                this.selectCategory(i);
                this.playClickSound();
                return true;
            }
        }
        int rightColX = this.guiLeft + 408;
        int rightColY = this.guiTop + 72;
        int gridX = rightColX + 4;
        int gridY = rightColY + 20;
        int gridW = 212;
        int gridH = 112;
        if (this.activeCategory != 0 && this.activeCategory != 2) {
            isCompatible = true;
            if (this.activeTab == 1 && !this.vehicle.getProperties().canChangeWheels()) {
                isCompatible = false;
            }
            if (this.activeTab == 3 && !this.vehicle.getProperties().canAttachSpoiler()) {
                isCompatible = false;
            }
            if (isCompatible && adjMouseX >= (double)gridX && adjMouseX < (double)(gridX + gridW - 5) && adjMouseY >= (double)gridY && adjMouseY < (double)(gridY + gridH)) {
                int clickedIndex;
                int clickedRow = (int)((adjMouseY - (double)gridY - 2.0 + this.optionScrollAmount) / 36.0);
                int clickedCol = adjMouseX - (double)gridX - 2.0 >= 104.0 ? 1 : 0;
                int cardX = gridX + 2 + clickedCol * 104;
                int cardY = gridY + 2 - (int)this.optionScrollAmount + clickedRow * 36;
                if (adjMouseX >= (double)cardX && adjMouseX < (double)(cardX + 100) && adjMouseY >= (double)cardY && adjMouseY < (double)(cardY + 34) && (clickedIndex = clickedRow * 2 + clickedCol) >= 0 && clickedIndex < this.getActiveListSize()) {
                    this.selectItem(clickedIndex);
                    this.playClickSound();
                    return true;
                }
            }
            int maxScroll = this.getMaxOptionScroll();
            int scrollBarX = gridX + gridW - 4;
            if (isCompatible && maxScroll > 0 && adjMouseX >= (double)(scrollBarX - 2) && adjMouseX < (double)(scrollBarX + 4) && adjMouseY >= (double)gridY && adjMouseY < (double)(gridY + gridH)) {
                this.isDraggingOptionScrollbar = true;
                return true;
            }
        } else {
            boolean bl = this.colorTarget == 0 ? this.vehicle.canBeColored() && this.isColorChangeEnabled() : (isCompatible = this.canColorWheels());
            if (isCompatible) {
                int[] nArray;
                int[] nArray2;
                int cGridX = rightColX + 6;
                int cGridY = rightColY + 22;
                boolean twoRowPresets = this.hasCbrColantRow();
                if (twoRowPresets) {
                    int[] nArray3 = new int[3];
                    nArray3[0] = 4;
                    nArray3[1] = 17;
                    nArray2 = nArray3;
                    nArray3[2] = 30;
                } else {
                    int[] nArray4 = new int[3];
                    nArray4[0] = 8;
                    nArray4[1] = 28;
                    nArray2 = nArray4;
                    nArray4[2] = 48;
                }
                int[] sliderTops = nArray2;
                if (twoRowPresets) {
                    int[] nArray5 = new int[3];
                    nArray5[0] = 12;
                    nArray5[1] = 25;
                    nArray = nArray5;
                    nArray5[2] = 38;
                } else {
                    int[] nArray6 = new int[3];
                    nArray6[0] = 22;
                    nArray6[1] = 42;
                    nArray = nArray6;
                    nArray6[2] = 62;
                }
                int[] sliderBots = nArray;
                if (adjMouseX >= (double)(cGridX + 6) && adjMouseX < (double)(cGridX + 206)) {
                    float pct = (float)(adjMouseX - (double)(cGridX + 6)) / 200.0f;
                    pct = Math.max(0.0f, Math.min(1.0f, pct));
                    for (int s = 0; s < 3; ++s) {
                        if (!(adjMouseY >= (double)(cGridY + sliderTops[s])) || !(adjMouseY < (double)(cGridY + sliderBots[s]))) continue;
                        this.activeColorSlider = s;
                        if (s == 0) {
                            this.currentHue = pct;
                        } else if (s == 1) {
                            this.currentSaturation = pct;
                        } else {
                            this.currentBrightness = pct;
                        }
                        this.updateColorFromSliders();
                        this.playClickSound();
                        return true;
                    }
                }
                int rstX = cGridX + 94;
                int rstY = cGridY + (twoRowPresets ? 40 : 65);
                int rstW = 30;
                int rstH = 12;
                if (adjMouseX >= (double)rstX && adjMouseX < (double)(rstX + rstW) && adjMouseY >= (double)rstY && adjMouseY < (double)(rstY + rstH)) {
                    if (this.colorTarget == 0) {
                        this.selectedColor = this.vehicle.getColor();
                    } else {
                        int origWCol = -1;
                        if (!this.vehicle.getWheelStack().isEmpty() && this.vehicle.getWheelStack().getItem() instanceof IDyeable) {
                            origWCol = IDyeable.getColorFromStack(this.vehicle.getWheelStack());
                        }
                        this.selectedWheelColor = origWCol;
                    }
                    int activeCol = this.colorTarget == 0 ? this.selectedColor : (this.selectedWheelColor != -1 ? this.selectedWheelColor : 0xFFFFFF);
                    this.hexEditBox.setValue(String.format("%06X", activeCol));
                    float[] hsb = TuningScreen.rgbToHsb(activeCol >> 16 & 0xFF, activeCol >> 8 & 0xFF, activeCol & 0xFF);
                    this.currentHue = hsb[0];
                    this.currentSaturation = hsb[1];
                    this.currentBrightness = hsb[2];
                    this.playClickSound();
                    return true;
                }
                for (int c = 0; c < this.paintPresetCount(); ++c) {
                    int pX = this.paintPresetX(cGridX, c);
                    int pY = this.paintPresetY(cGridY, c);
                    int pH = this.paintPresetHeight(c);
                    if (!(adjMouseX >= (double)(pX - 1)) || !(adjMouseX < (double)(pX + this.paintPresetWidth(c) + 1)) || !(adjMouseY >= (double)(pY - 2)) || !(adjMouseY < (double)(pY + pH + 2))) continue;
                    int activeCol = this.paintPresetColor(c);
                    if (this.colorTarget == 0) {
                        this.selectedColor = activeCol;
                    } else {
                        this.selectedWheelColor = activeCol;
                    }
                    this.hexEditBox.setValue(String.format("%06X", activeCol));
                    float[] hsb = TuningScreen.rgbToHsb(activeCol >> 16 & 0xFF, activeCol >> 8 & 0xFF, activeCol & 0xFF);
                    this.currentHue = hsb[0];
                    this.currentSaturation = hsb[1];
                    this.currentBrightness = hsb[2];
                    this.playClickSound();
                    return true;
                }
            }
        }
        int cartY = this.guiTop + 218;
        int boxY = cartY + 18;
        int itemIdx = 0;
        if (this.selectedEngine.getItem() != this.vehicle.getEngineStack().getItem() && !this.selectedEngine.isEmpty() && this.checkAndRemoveCartItem(adjMouseX, adjMouseY, rightColX, boxY, itemIdx++, 0)) {
            return true;
        }
        ItemStack curWheel = this.vehicle.getWheelStack();
        if (this.selectedWheel.getItem() != curWheel.getItem() && !this.selectedWheel.isEmpty()) {
            if (this.checkAndRemoveCartItem(adjMouseX, adjMouseY, rightColX, boxY, itemIdx++, 1)) {
                return true;
            }
        } else {
            int currentWheelColor;
            int n = currentWheelColor = curWheel.isEmpty() ? -1 : IDyeable.getColorFromStack(curWheel);
            if (this.selectedWheelColor != currentWheelColor && !curWheel.isEmpty() && this.checkAndRemoveCartItem(adjMouseX, adjMouseY, rightColX, boxY, itemIdx++, 2)) {
                return true;
            }
        }
        if (this.selectedSteeringWheel.getItem() != this.vehicle.getSteeringWheelStack().getItem() && !this.selectedSteeringWheel.isEmpty() && this.checkAndRemoveCartItem(adjMouseX, adjMouseY, rightColX, boxY, itemIdx++, 3)) {
            return true;
        }
        if (this.selectedSpoiler.getItem() != this.vehicle.getSpoilerStack().getItem() && !this.selectedSpoiler.isEmpty() && this.checkAndRemoveCartItem(adjMouseX, adjMouseY, rightColX, boxY, itemIdx++, 4)) {
            return true;
        }
        if (this.selectedHorn.getItem() != this.vehicle.getHornStack().getItem() && !this.selectedHorn.isEmpty() && this.checkAndRemoveCartItem(adjMouseX, adjMouseY, rightColX, boxY, itemIdx++, 5)) {
            return true;
        }
        if (this.vehicle.getColor() != this.selectedColor && this.checkAndRemoveCartItem(adjMouseX, adjMouseY, rightColX, boxY, itemIdx++, 6)) {
            return true;
        }
        int viewX = this.guiLeft + 12;
        int viewY = this.guiTop + 72;
        if (adjMouseX >= (double)viewX && adjMouseX < (double)(viewX + 384) && adjMouseY >= (double)viewY && adjMouseY < (double)(viewY + 200)) {
            this.isDraggingVehicle = true;
            this.lastDragX = adjMouseX;
            this.lastDragY = adjMouseY;
            return true;
        }
        return super.mouseClicked(adjMouseX, adjMouseY, button);
    }

    private boolean checkAndRemoveCartItem(double mouseX, double mouseY, int rightColX, int boxY, int index, int cartPartType) {
        int itemY = boxY + 4 + index * 22 - (int)this.cartScrollAmount;
        if (mouseY < (double)(boxY + 2) || mouseY > (double)(boxY + 74)) {
            return false;
        }
        int rightColW = 220;
        if (mouseX >= (double)(rightColX + rightColW - 20) && mouseX <= (double)(rightColX + rightColW - 10) && mouseY >= (double)(itemY + 5) && mouseY <= (double)(itemY + 15)) {
            this.playCloseSound();
            switch (cartPartType) {
                case 0: {
                    this.selectedEngine = this.originalEngine.copy();
                    break;
                }
                case 1: {
                    this.selectedWheel = this.originalWheel.copy();
                    break;
                }
                case 2: {
                    int origWCol = -1;
                    if (!this.vehicle.getWheelStack().isEmpty() && this.vehicle.getWheelStack().getItem() instanceof IDyeable) {
                        origWCol = IDyeable.getColorFromStack(this.vehicle.getWheelStack());
                    }
                    this.selectedWheelColor = origWCol;
                    break;
                }
                case 3: {
                    this.selectedSteeringWheel = this.originalSteering.copy();
                    break;
                }
                case 4: {
                    this.selectedSpoiler = this.originalSpoiler.copy();
                    break;
                }
                case 5: {
                    this.selectedHorn = this.originalHorn.copy();
                    break;
                }
                case 6: {
                    this.selectedColor = this.originalColor;
                    float[] hsb = TuningScreen.rgbToHsb(this.selectedColor >> 16 & 0xFF, this.selectedColor >> 8 & 0xFF, this.selectedColor & 0xFF);
                    this.currentHue = hsb[0];
                    this.currentSaturation = hsb[1];
                    this.currentBrightness = hsb[2];
                    this.hexEditBox.setValue(String.format("%06X", this.selectedColor));
                }
            }
            this.updatePerformanceStats();
            return true;
        }
        return false;
    }

    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        float scale = this.getScale();
        double adjMouseX = mouseX / (double)scale;
        double adjMouseY = mouseY / (double)scale;
        if (this.showConfirmationModal) {
            if (this.btnConfirmPurchase.mouseReleased(adjMouseX, adjMouseY, button)) {
                return true;
            }
            if (this.btnCancelPurchase.mouseReleased(adjMouseX, adjMouseY, button)) {
                return true;
            }
            return true;
        }
        if (button == 0) {
            this.isDraggingOptionScrollbar = false;
            this.isDraggingVehicle = false;
            this.activeColorSlider = -1;
        }
        return super.mouseReleased(adjMouseX, adjMouseY, button);
    }

    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        int maxScroll;
        if (this.showConfirmationModal) {
            return true;
        }
        float scale = this.getScale();
        double adjMouseX = mouseX / (double)scale;
        double adjMouseY = mouseY / (double)scale;
        double adjDragX = dragX / (double)scale;
        double adjDragY = dragY / (double)scale;
        int rightColX = this.guiLeft + 408;
        int rightColY = this.guiTop + 72;
        int gridX = rightColX + 6;
        int gridY = rightColY + 22;
        if ((this.activeCategory == 0 || this.activeCategory == 2) && this.activeColorSlider != -1 && button == 0) {
            float pct = (float)(adjMouseX - (double)(gridX + 6)) / 200.0f;
            pct = Math.max(0.0f, Math.min(1.0f, pct));
            if (this.activeColorSlider == 0) {
                this.currentHue = pct;
            } else if (this.activeColorSlider == 1) {
                this.currentSaturation = pct;
            } else if (this.activeColorSlider == 2) {
                this.currentBrightness = pct;
            }
            this.updateColorFromSliders();
            return true;
        }
        if (this.activeCategory != 0 && this.activeCategory != 2 && this.isDraggingOptionScrollbar && button == 0 && (maxScroll = this.getMaxOptionScroll()) > 0) {
            double ratio = 112.0 / (double)((this.getActiveListSize() + 1) / 2 * 36);
            int thumbH = (int)Math.max(12.0, 112.0 * ratio);
            double deltaScroll = adjDragY / (double)(112 - thumbH) * (double)maxScroll;
            this.targetOptionScroll += deltaScroll;
            this.clampOptionScroll();
            return true;
        }
        if (this.isDraggingVehicle && button == 0) {
            this.rotationYaw = (float)(((double)this.rotationYaw - (adjMouseX - this.lastDragX) * 1.5) % 360.0);
            this.rotationPitch = (float)Math.max(-45.0, Math.min(20.0, (double)this.rotationPitch + (adjMouseY - this.lastDragY) * 1.5));
            this.lastDragX = adjMouseX;
            this.lastDragY = adjMouseY;
            return true;
        }
        return super.mouseDragged(adjMouseX, adjMouseY, button, adjDragX, adjDragY);
    }

    public boolean isPauseScreen() {
        return false;
    }

    private boolean canColorWheels() {
        return !this.selectedWheel.isEmpty() && this.selectedWheel.getItem() instanceof IDyeable && this.isWheelColorChangeEnabled();
    }

    private void updateColorFromSliders() {
        int color = TuningScreen.hsbToRgb(this.currentHue, this.currentSaturation, this.currentBrightness);
        int finalCol = this.sanitizeManualPaintColor(color & 0xFFFFFF);
        if (this.colorTarget == 0) {
            this.selectedColor = finalCol;
        } else {
            this.selectedWheelColor = finalCol;
        }
        if (this.hexEditBox != null) {
            this.hexEditBox.setValue(String.format("%06X", finalCol));
        }
    }

    private void drawSliderIndicator(GuiGraphics guiGraphics, int posX, int posY, int height) {
        guiGraphics.fill(posX - 1, posY - 1, posX + 2, posY + height + 1, -1);
        guiGraphics.fill(posX, posY, posX + 1, posY + height, -16777216);
    }

    private static float[] rgbToHsb(int r, int g, int b) {
        float hue;
        int cmin;
        int cmax;
        float[] hsbvals = new float[3];
        int n = cmax = r > g ? r : g;
        if (b > cmax) {
            cmax = b;
        }
        int n2 = cmin = r < g ? r : g;
        if (b < cmin) {
            cmin = b;
        }
        float brightness = (float)cmax / 255.0f;
        float saturation = cmax != 0 ? (float)(cmax - cmin) / (float)cmax : 0.0f;
        if (saturation == 0.0f) {
            hue = 0.0f;
        } else {
            float redc = (float)(cmax - r) / (float)(cmax - cmin);
            float greenc = (float)(cmax - g) / (float)(cmax - cmin);
            float bluec = (float)(cmax - b) / (float)(cmax - cmin);
            hue = r == cmax ? bluec - greenc : (g == cmax ? 2.0f + redc - bluec : 4.0f + greenc - redc);
            if ((hue /= 6.0f) < 0.0f) {
                hue += 1.0f;
            }
        }
        hsbvals[0] = hue;
        hsbvals[1] = saturation;
        hsbvals[2] = brightness;
        return hsbvals;
    }

    private static int hsbToRgb(float hue, float saturation, float brightness) {
        int r = 0;
        int g = 0;
        int b = 0;
        if (saturation == 0.0f) {
            g = b = (int)(brightness * 255.0f + 0.5f);
            r = b;
        } else {
            float h = (hue - (float)Math.floor(hue)) * 6.0f;
            float f = h - (float)Math.floor(h);
            float p = brightness * (1.0f - saturation);
            float q = brightness * (1.0f - saturation * f);
            float t = brightness * (1.0f - saturation * (1.0f - f));
            switch ((int)h) {
                case 0: {
                    r = (int)(brightness * 255.0f + 0.5f);
                    g = (int)(t * 255.0f + 0.5f);
                    b = (int)(p * 255.0f + 0.5f);
                    break;
                }
                case 1: {
                    r = (int)(q * 255.0f + 0.5f);
                    g = (int)(brightness * 255.0f + 0.5f);
                    b = (int)(p * 255.0f + 0.5f);
                    break;
                }
                case 2: {
                    r = (int)(p * 255.0f + 0.5f);
                    g = (int)(brightness * 255.0f + 0.5f);
                    b = (int)(t * 255.0f + 0.5f);
                    break;
                }
                case 3: {
                    r = (int)(p * 255.0f + 0.5f);
                    g = (int)(q * 255.0f + 0.5f);
                    b = (int)(brightness * 255.0f + 0.5f);
                    break;
                }
                case 4: {
                    r = (int)(t * 255.0f + 0.5f);
                    g = (int)(p * 255.0f + 0.5f);
                    b = (int)(brightness * 255.0f + 0.5f);
                    break;
                }
                case 5: {
                    r = (int)(brightness * 255.0f + 0.5f);
                    g = (int)(p * 255.0f + 0.5f);
                    b = (int)(q * 255.0f + 0.5f);
                }
            }
        }
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    public void tick() {
        super.tick();
        if (++this.tickCounter >= 20) {
            double maxDist;
            double distFromPlayerSq;
            this.tickCounter = 0;
            if (this.vehicle == null || this.vehicle.isRemoved()) {
                this.onClose();
                return;
            }
            double distFromStartSq = this.vehicle.distanceToSqr(this.startX, this.startY, this.startZ);
            if (distFromStartSq > 2.25) {
                this.onClose();
                return;
            }
            if (this.minecraft != null && this.minecraft.player != null && (distFromPlayerSq = this.minecraft.player.distanceToSqr((Entity)this.vehicle)) > (maxDist = ClientAccess.CACHED_PRICES.getOrDefault("max_edit_distance", 30.0).doubleValue()) * maxDist) {
                this.onClose();
                return;
            }
        }
    }

    private ItemStack getEquippedItemForActiveTab() {
        if (this.vehicle == null) {
            return ItemStack.EMPTY;
        }
        switch (this.activeTab) {
            case 0: {
                return this.vehicle.getEngineStack();
            }
            case 1: {
                return this.vehicle.getWheelStack();
            }
            case 2: {
                return this.vehicle.getSteeringWheelStack();
            }
            case 3: {
                return this.vehicle.getSpoilerStack();
            }
            case 4: {
                return this.vehicle.getHornStack();
            }
        }
        return ItemStack.EMPTY;
    }

    private ItemStack getOriginalItemForActiveTab() {
        if (this.vehicle == null) {
            return ItemStack.EMPTY;
        }
        switch (this.activeTab) {
            case 0: {
                return this.originalEngine;
            }
            case 1: {
                return this.originalWheel;
            }
            case 2: {
                return this.originalSteering;
            }
            case 3: {
                return this.originalSpoiler;
            }
            case 4: {
                return this.originalHorn;
            }
        }
        return ItemStack.EMPTY;
    }

    private void updateButtonStates() {
        boolean popupOpen = this.showConfirmationModal;
        if (this.btnConfirmPurchase != null) {
            this.btnConfirmPurchase.visible = popupOpen;
            this.btnConfirmPurchase.active = popupOpen;
        }
        if (this.btnCancelPurchase != null) {
            this.btnCancelPurchase.visible = popupOpen;
            this.btnCancelPurchase.active = popupOpen;
        }
        if (this.btnReset != null) {
            this.btnReset.visible = !popupOpen;
            boolean bl = this.btnReset.active = !popupOpen;
        }
        if (this.btnCheckout != null) {
            boolean bl = this.btnCheckout.visible = !popupOpen;
        }
        if (this.btnCloseScreen != null) {
            this.btnCloseScreen.visible = !popupOpen;
            boolean bl = this.btnCloseScreen.active = !popupOpen;
        }
        if (this.hexEditBox != null) {
            this.hexEditBox.visible = !popupOpen && this.activeTab == 5;
            this.hexEditBox.active = !popupOpen && this.activeTab == 5;
        }
    }

    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.showConfirmationModal) {
            if (keyCode == 256) {
                this.showConfirmationModal = false;
                this.updateButtonStates();
                return true;
            }
            return true;
        }
        if (keyCode == 256) {
            this.playCloseSound();
            this.onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    public boolean charTyped(char codePoint, int modifiers) {
        if (this.showConfirmationModal) {
            return true;
        }
        return super.charTyped(codePoint, modifiers);
    }

    private void resetAllModifications() {
        this.selectedEngine = this.originalEngine.copy();
        this.selectedWheel = this.originalWheel.copy();
        int initialWheelCol = -1;
        if (!this.originalWheel.isEmpty() && this.originalWheel.getItem() instanceof IDyeable) {
            initialWheelCol = IDyeable.getColorFromStack(this.originalWheel);
        }
        this.selectedWheelColor = initialWheelCol;
        this.selectedSteeringWheel = this.originalSteering.copy();
        this.selectedSpoiler = this.originalSpoiler.copy();
        this.selectedHorn = this.originalHorn.copy();
        this.selectedColor = this.originalColor;
        float[] hsb = TuningScreen.rgbToHsb(this.selectedColor >> 16 & 0xFF, this.selectedColor >> 8 & 0xFF, this.selectedColor & 0xFF);
        this.currentHue = hsb[0];
        this.currentSaturation = hsb[1];
        this.currentBrightness = hsb[2];
        if (this.hexEditBox != null) {
            this.hexEditBox.setValue(String.format("%06X", this.selectedColor));
        }
        this.updatePerformanceStats();
    }

    private void prepareCheckoutConfirmation() {
        double price;
        this.receiptItemsList.clear();
        this.receiptTotalCost = 0.0;
        if (this.selectedEngine.getItem() != this.vehicle.getEngineStack().getItem() && !this.selectedEngine.isEmpty()) {
            double price2 = this.getItemPrice(this.selectedEngine);
            this.receiptItemsList.add(new ReceiptItem("Motor Nou", price2, "Motor"));
            this.receiptTotalCost += price2;
        }
        ItemStack currentWheel = this.vehicle.getWheelStack();
        if (this.selectedWheel.getItem() != currentWheel.getItem() && !this.selectedWheel.isEmpty()) {
            price = this.getItemPrice(this.selectedWheel);
            this.receiptItemsList.add(new ReceiptItem("Jante Noi", price, "Jante"));
            this.receiptTotalCost += price;
        } else {
            int currentWheelColor;
            int n = currentWheelColor = currentWheel.isEmpty() ? -1 : IDyeable.getColorFromStack(currentWheel);
            if (this.selectedWheelColor != currentWheelColor && !currentWheel.isEmpty()) {
                double price3 = ClientAccess.CACHED_PRICES.getOrDefault("wheel_color_change", 300.0);
                this.receiptItemsList.add(new ReceiptItem("Vopsire Jante", price3, "Culoare Jante"));
                this.receiptTotalCost += price3;
            }
        }
        if (this.selectedSteeringWheel.getItem() != this.vehicle.getSteeringWheelStack().getItem() && !this.selectedSteeringWheel.isEmpty()) {
            price = this.getItemPrice(this.selectedSteeringWheel);
            this.receiptItemsList.add(new ReceiptItem("Volan Custom", price, "Volan"));
            this.receiptTotalCost += price;
        }
        if (this.selectedSpoiler.getItem() != this.vehicle.getSpoilerStack().getItem() && !this.selectedSpoiler.isEmpty()) {
            price = this.getItemPrice(this.selectedSpoiler);
            this.receiptItemsList.add(new ReceiptItem("Eleron Nou", price, "Spoiler"));
            this.receiptTotalCost += price;
        }
        if (this.selectedHorn.getItem() != this.vehicle.getHornStack().getItem() && !this.selectedHorn.isEmpty()) {
            price = this.getItemPrice(this.selectedHorn);
            this.receiptItemsList.add(new ReceiptItem("Claxon Nou", price, "Claxon"));
            this.receiptTotalCost += price;
        }
        if (this.vehicle.getColor() != this.selectedColor) {
            price = ClientAccess.CACHED_PRICES.getOrDefault("color_change", 500.0);
            String[] paintMeta = TuningScreen.resolvePaintCartMeta(this.vehicle, this.selectedColor);
            this.receiptItemsList.add(new ReceiptItem(paintMeta[0], price, paintMeta[1]));
            this.receiptTotalCost += price;
        }
        if (this.receiptTotalCost == 0.0) {
            return;
        }
        this.showConfirmationModal = true;
        this.updateButtonStates();
        this.playClickSound();
    }

    private void executePurchaseTransaction() {
        ItemStack finalWheel;
        if (this.receiptTotalCost == 0.0) {
            return;
        }
        ItemStack itemStack = finalWheel = this.selectedWheel.isEmpty() ? this.originalWheel.copy() : this.selectedWheel.copy();
        if (!finalWheel.isEmpty() && finalWheel.getItem() instanceof IDyeable && this.selectedWheelColor != -1) {
            ((IDyeable)finalWheel.getItem()).setColor(finalWheel, this.selectedWheelColor);
        }
        ItemStack finalEngine = this.selectedEngine.isEmpty() || this.selectedEngine.getItem() == this.originalEngine.getItem() ? this.originalEngine.copy() : this.selectedEngine.copy();
        ItemStack finalSteering = this.selectedSteeringWheel.isEmpty() || this.selectedSteeringWheel.getItem() == this.originalSteering.getItem() ? this.originalSteering.copy() : this.selectedSteeringWheel.copy();
        ItemStack finalSpoiler = this.selectedSpoiler.isEmpty() || this.selectedSpoiler.getItem() == this.originalSpoiler.getItem() ? this.originalSpoiler.copy() : this.selectedSpoiler.copy();
        ItemStack finalHorn = this.selectedHorn.isEmpty() || this.selectedHorn.getItem() == this.originalHorn.getItem() ? this.originalHorn.copy() : this.selectedHorn.copy();
        ModNetwork.sendToServer(new C2S_ApplyTuningPacket(this.vehicleEntityId, finalEngine, finalWheel, finalSteering, finalSpoiler, finalHorn, this.selectedColor));
        org.egk.core.client.ClientAccess.atmBalance = Math.max(0.0, org.egk.core.client.ClientAccess.atmBalance - this.receiptTotalCost);
        Minecraft.getInstance().getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((SoundEvent)SoundEvents.PLAYER_LEVELUP, (float)2.0f));
    }

    private float getWheelMultiplier(String wheelId) {
        if (wheelId.contains("racing")) {
            return 1.1f;
        }
        if (wheelId.contains("off_road") || wheelId.contains("snow")) {
            return 0.75f;
        }
        if (wheelId.contains("all_terrain")) {
            return 0.85f;
        }
        if (wheelId.contains("plastic")) {
            return 0.5f;
        }
        if (wheelId.contains("stage_1") || wheelId.equals("vehicle:wheel_dolar") || wheelId.equals("vehicle:wheel_egk")) {
            return 0.85f;
        }
        if (wheelId.contains("stage_3")) {
            return 1.2f;
        }
        if (wheelId.contains("standard")) {
            return 0.9f;
        }
        return 1.0f;
    }

    private float[] computeTelemetryStats(CompoundTag dataTag) {
        int ticks;
        ItemStack engineStack;
        Optional<IEngineTier> engineTierOpt;
        boolean isHondaCbrNetherite;
        float baseSpeed = dataTag.getFloat("MaxSpeed");
        if (baseSpeed == 0.0f) {
            baseSpeed = 10.0f;
        }
        String engineId = "";
        float additionalSpeed = 0.0f;
        if (dataTag.contains("EngineStack", 10)) {
            CompoundTag engine = dataTag.getCompound("EngineStack");
            engineId = engine.getString("id");
            if (engineId.contains("gold")) {
                additionalSpeed = 7.2f;
            } else if (engineId.contains("diamond") || engineId.contains("netherite")) {
                additionalSpeed = 18.0f;
            }
        }
        float actualMaxSpeed = baseSpeed + additionalSpeed;
        float wheelMultiplier = 1.0f;
        if (dataTag.contains("WheelStack", 10)) {
            String wheelId = dataTag.getCompound("WheelStack").getString("id");
            wheelMultiplier = this.getWheelMultiplier(wheelId);
        }
        actualMaxSpeed *= wheelMultiplier;
        boolean bl = isHondaCbrNetherite = this.vehicle instanceof HondaCbrRrEntity && HondaCbrRrEntity.isNetheriteSmallEngineId(engineId);
        if (isHondaCbrNetherite) {
            actualMaxSpeed = 210.0f;
        }
        float engineAccelMultiplier = 1.0f;
        float baseAccelerationSpeed = 1.8f;
        if (dataTag.contains("AccelerationSpeed") && (baseAccelerationSpeed = dataTag.getFloat("AccelerationSpeed")) == 0.0f) {
            baseAccelerationSpeed = 1.8f;
        }
        if (dataTag.contains("EngineStack", 10) && (engineTierOpt = IEngineTier.fromStack(engineStack = ItemStack.of((CompoundTag)dataTag.getCompound("EngineStack")))).isPresent()) {
            engineAccelMultiplier = engineTierOpt.get().getAccelerationMultiplier();
        }
        float simSpeed = 0.0f;
        int maxTicks = 1200;
        for (ticks = 0; simSpeed < 60.0f && ticks < maxTicks; ++ticks) {
            float tierMultiplier;
            simSpeed *= 0.995f;
            if (!((simSpeed += baseAccelerationSpeed * engineAccelMultiplier * (tierMultiplier = HondaCbrRrEntity.getAccelerationTierMultiplierForSpeed(simSpeed, isHondaCbrNetherite))) > actualMaxSpeed)) continue;
            simSpeed = actualMaxSpeed;
            if (!(Math.abs(simSpeed - actualMaxSpeed) < 0.001f) || !(simSpeed < 60.0f)) continue;
            break;
        }
        return new float[]{actualMaxSpeed, (float)ticks / 20.0f, Math.min(1.0f, 0.6f + actualMaxSpeed / 500.0f), Math.min(1.0f, 0.5f + actualMaxSpeed / 400.0f)};
    }

    private void calculateBaseStats() {
        if (this.vehicle == null) {
            return;
        }
        CompoundTag dataTag = new CompoundTag();
        this.vehicle.saveWithoutId(dataTag);
        float[] stats = this.computeTelemetryStats(dataTag);
        this.baseMaxSpeed = stats[0];
        this.baseAccelTime = stats[1];
        this.baseBrakingVal = stats[2];
        this.baseHandlingVal = stats[3];
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private void updatePerformanceStats() {
        WheeledVehicleEntity road;
        if (this.vehicle == null) {
            return;
        }
        ItemStack origEngine = this.vehicle.getEngineStack();
        ItemStack origWheel = this.vehicle.getWheelStack();
        PoweredVehicleEntity poweredVehicleEntity = this.vehicle;
        WheeledVehicleEntity roadVehicle = poweredVehicleEntity instanceof WheeledVehicleEntity ? (road = (WheeledVehicleEntity)poweredVehicleEntity) : null;
        CompoundTag wheelState = roadVehicle == null ? null : roadVehicle.copyWheelState();
        ItemStack origSteering = this.vehicle.getSteeringWheelStack();
        ItemStack origSpoiler = this.vehicle.getSpoilerStack();
        try {
            this.vehicle.setEngineStack(this.selectedEngine.isEmpty() ? origEngine : this.selectedEngine);
            ItemStack baseWheel = this.selectedWheel.isEmpty() ? origWheel : this.selectedWheel;
            boolean previewWheelDiffers = this.hasWheelPreviewOverride(origWheel);
            if (roadVehicle == null || previewWheelDiffers) {
                if (!baseWheel.isEmpty()) {
                    ItemStack tempWheel = baseWheel.copy();
                    if (tempWheel.getItem() instanceof IDyeable && this.selectedWheelColor != -1) {
                        ((IDyeable)tempWheel.getItem()).setColor(tempWheel, this.selectedWheelColor);
                    }
                    this.vehicle.setWheelStack(tempWheel);
                } else {
                    this.vehicle.setWheelStack(ItemStack.EMPTY);
                }
            }
            this.vehicle.setSteeringWheelStack(this.selectedSteeringWheel.isEmpty() ? origSteering : this.selectedSteeringWheel);
            this.vehicle.setSpoilerStack(this.selectedSpoiler.isEmpty() ? origSpoiler : this.selectedSpoiler);
            CompoundTag dataTag = new CompoundTag();
            this.vehicle.saveWithoutId(dataTag);
            float[] stats = this.computeTelemetryStats(dataTag);
            this.currentMaxSpeed = stats[0];
            this.currentAccelTime = stats[1];
            this.currentBrakingVal = stats[2];
            this.currentHandlingVal = stats[3];
        }
        finally {
            this.vehicle.setEngineStack(origEngine);
            this.vehicle.setWheelStack(origWheel);
            if (roadVehicle != null) {
                roadVehicle.restoreWheelState(wheelState);
            }
            this.vehicle.setSteeringWheelStack(origSteering);
            this.vehicle.setSpoilerStack(origSpoiler);
        }
    }

    private boolean hasWheelPreviewOverride(ItemStack origWheel) {
        if (this.selectedWheel.getItem() != origWheel.getItem()) {
            return true;
        }
        int origWheelColor = !origWheel.isEmpty() && origWheel.getItem() instanceof IDyeable ? IDyeable.getColorFromStack(origWheel) : -1;
        return !this.selectedWheel.isEmpty() && this.selectedWheel.getItem() instanceof IDyeable && this.selectedWheelColor != origWheelColor;
    }

    private boolean isWheelColorChangeEnabled() {
        double price = ClientAccess.CACHED_PRICES.getOrDefault("wheel_color_change", 300.0);
        return price >= 0.0;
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

    private void drawIcon(GuiGraphics gui, ResourceLocation loc, int x, int y, int size) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        gui.blit(loc, x, y, 0.0f, 0.0f, size, size, size, size);
        RenderSystem.disableBlend();
    }

    private void playClickSound() {
        Minecraft.getInstance().getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((Holder)SoundEvents.UI_BUTTON_CLICK, (float)1.0f));
    }

    private void playCloseSound() {
        Minecraft.getInstance().getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((Holder)SoundEvents.NOTE_BLOCK_BASS, (float)0.5f));
    }

    private static class CartEntry {
        public final String name;
        public final double price;
        public final String formattedPrice;
        public final String category;
        public final ItemStack itemStack;
        public final int color;

        public CartEntry(String name, double price, String category, ItemStack itemStack, int color) {
            this.name = name;
            this.price = price;
            this.category = category;
            this.itemStack = itemStack;
            this.color = color;
            this.formattedPrice = String.format(Locale.US, "%,.0f Lei", price).replace(",", ".");
        }
    }

    private record ColantCard(String label, String cartName, int color, int accent1, int accent2, int border, int textColor, boolean ownerOnly) {
    }

    private static class ReceiptItem {
        public final String name;
        public final double price;
        public final String category;

        public ReceiptItem(String name, double price, String category) {
            this.name = name;
            this.price = price;
            this.category = category;
        }
    }
}
