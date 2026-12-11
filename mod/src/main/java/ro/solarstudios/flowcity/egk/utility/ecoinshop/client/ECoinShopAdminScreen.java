package ro.solarstudios.flowcity.egk.utility.ecoinshop.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.ECoinShopModels;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.client.RenderUtils;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.network.C2S_ECoinAdminAction;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.network.C2S_RequestAdminPurchases;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.network.C2S_SaveECoinProduct;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.network.C2S_SaveECoinTopUp;
import ro.solarstudios.flowcity.egk.net.EgkNet;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;

public final class ECoinShopAdminScreen
extends Screen {
    private static final float VW = 640.0f;
    private static final float VH = 360.0f;
    private static final int BG = -100203003;
    private static final int FRAME = -267580662;
    private static final int BORDER = -12899552;
    private static final int AMBER = -883432;
    private static final int CYBER = -25029;
    private static final int SAND = -406669;
    private static final int CARD = -300543215;
    private static final int CARD_BORDER = -13884643;
    private static final int WHITE = -1;
    private static final int RED = -495247;
    private static final int GREEN = -13315175;
    private static final String[] TABS = new String[]{"Dashboard", "Produse", "Categorii", "Pachete", "Jucatori/Ledger", "Achizitii", "Erori"};
    private ECoinShopModels.Snapshot snapshot;
    private ECoinShopModels.Dashboard dashboard = new ECoinShopModels.Dashboard(0L, 0L, 0L, 0L, 0L);
    private int tab;
    private long selectedProduct = -1L;
    private long selectedCategory = -1L;
    private long selectedPurchase = -1L;
    private boolean captureVehicle;
    private ECoinShopModels.BentoSize selectedBento = ECoinShopModels.BentoSize.STANDARD;
    private final ArrayList<Integer> rewardSlots = new ArrayList();
    private final ArrayList<Integer> rewardQuantities = new ArrayList();
    private final ArrayList<String> addedCommands = new ArrayList();
    private boolean showInventorySelector = false;
    private int selectedRewardItemIdx = -1;
    private int commandScroll = 0;
    private Entity cachedVehicleEntity;
    private String cachedVehicleType;
    private int vehicleAction = 0;
    private long productCategoryId = -1L;
    private EditBox purchaseSearchBox;
    private int adminPurchasesPage = 0;
    private int adminPurchasesTotalPages = 1;
    private final ArrayList<ECoinShopModels.PurchaseSummary> adminPurchasesList = new ArrayList();
    private long selectedTopUp = -1L;
    private EditBox name;
    private EditBox description;
    private EditBox price;
    private EditBox icon;
    private EditBox command;
    private EditBox reason;
    private EditBox color;
    private Pending pending;
    private String toast = "";
    private int toastColor = -1;
    private long toastUntil;
    private int uiMx = -9999;
    private int uiMy = -9999;

    public ECoinShopAdminScreen(ECoinShopModels.Snapshot snapshot) {
        super((Component)Component.literal((String)"E-Coin Shop Admin"));
        this.snapshot = snapshot;
    }

    public void update(ECoinShopModels.Snapshot value) {
        this.snapshot = value;
    }

    public void updateDashboard(ECoinShopModels.Dashboard value) {
        this.dashboard = value;
    }

    protected void init() {
        String sName = this.name != null ? this.name.getValue() : "";
        String sDesc = this.description != null ? this.description.getValue() : "";
        String sPrice = this.price != null ? this.price.getValue() : "";
        String sIcon = this.icon != null ? this.icon.getValue() : "";
        String sCmd = this.command != null ? this.command.getValue() : "";
        String sColor = this.color != null ? this.color.getValue() : "";
        String sSearch = this.purchaseSearchBox != null ? this.purchaseSearchBox.getValue() : "";
        this.rebuildInputs();
        if (this.name != null) {
            this.name.setValue(sName);
        }
        if (this.description != null) {
            this.description.setValue(sDesc);
        }
        if (this.price != null) {
            this.price.setValue(sPrice);
        }
        if (this.icon != null) {
            this.icon.setValue(sIcon);
        }
        if (this.command != null) {
            this.command.setValue(sCmd);
        }
        if (this.color != null) {
            this.color.setValue(sColor);
        }
        if (this.purchaseSearchBox != null) {
            this.purchaseSearchBox.setValue(sSearch);
        }
    }

    private void rebuildInputs() {
        this.clearWidgets();
        this.color = null;
        this.purchaseSearchBox = null;
        this.reason = null;
        this.command = null;
        this.icon = null;
        this.price = null;
        this.description = null;
        this.name = null;
        if (this.tab != 3) {
            this.selectedTopUp = -1L;
        }
        if (this.tab != 2) {
            this.selectedCategory = -1L;
        }
        if (this.pending != null) {
            if (this.pending != Pending.ARCHIVE && this.pending != Pending.DELETE_CATEGORY) {
                this.reason = this.box(190, 235, 260, 16, "Motiv obligatoriu", 256);
            }
            return;
        }
        if (this.tab == 1) {
            if (this.productCategoryId <= 0L && !this.snapshot.categories().isEmpty()) {
                this.productCategoryId = this.snapshot.categories().get(0).id();
            }
            this.name = this.box(175, 72, 190, 14, "Nume produs", 80);
            this.description = this.box(175, 90, 190, 30, "Descriere", 512);
            this.price = this.box(175, 124, 70, 14, "Pret EC", 18);
            this.command = this.box(175, 142, 166, 14, "Scrie comanda", 512);
        } else if (this.tab == 2) {
            this.name = this.box(175, 75, 220, 14, "Nume categorie", 80);
        } else if (this.tab == 3) {
            this.name = this.box(175, 73, 180, 14, "Nume pachet", 80);
            this.price = this.box(365, 73, 85, 14, "EC", 18);
            this.description = this.box(460, 73, 70, 14, "Bonus", 18);
            this.icon = this.box(175, 94, 100, 14, "Pret fiat", 32);
            this.command = this.box(285, 94, 300, 14, "https://...", 512);
            this.color = this.box(175, 118, 100, 14, "#HexColor", 16);
        } else if (this.tab == 5) {
            this.purchaseSearchBox = this.box(175, 65, 160, 14, "Nume player", 64);
            EgkNet.sendToServer(new C2S_RequestAdminPurchases(this.adminPurchasesPage, this.purchaseSearchBox.getValue()));
        }
    }

    private EditBox box(int x, int y, int w, int h, String hint, int max) {
        float s = this.scale();
        float ox = this.ox(s);
        float oy = this.oy(s);
        EditBox b = new EditBox(this.font, (int)(ox + (float)(x + 4) * s), (int)(oy + (float)(y + 3) * s), Math.max(21, (int)((float)(w - 8) * s)), Math.max(8, (int)((float)(h - 5) * s)), (Component)Component.literal((String)hint));
        b.setHint((Component)Component.literal((String)hint));
        b.setMaxLength(max);
        b.setBordered(false);
        b.setTextColor(-406669);
        this.addRenderableWidget(b);
        return b;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        g.fill(0, 0, this.width, this.height, -100203003);
        float s = this.scale();
        float ox = this.ox(s);
        float oy = this.oy(s);
        this.uiMx = (int)(((float)mouseX - ox) / s);
        this.uiMy = (int)(((float)mouseY - oy) / s);
        g.pose().pushPose();
        try {
            g.pose().translate(ox, oy, 0.0f);
            g.pose().scale(s, s, 1.0f);
            this.draw(g, this.pending == null && !this.showInventorySelector ? this.uiMx : -9999, this.pending == null && !this.showInventorySelector ? this.uiMy : -9999);
        }
        finally {
            g.pose().popPose();
        }
        super.render(g, mouseX, mouseY, partial);
    }

    private void draw(GuiGraphics g, int mx, int my) {
        RenderUtils.drawGlassPanel(g, 2, 2, 636, 356, -267580662, -12899552);
        this.header(g, mx, my);
        RenderUtils.drawGlassPanel(g, 8, 42, 142, 312, -585755887, -12899552);
        RenderUtils.drawScaledString(g, this.font, "ADMINISTRARE", 18, 49, -883432, 0.7f, false);
        int y = 64;
        for (int i = 0; i < TABS.length; ++i) {
            boolean active = i == this.tab;
            boolean hover = ECoinShopAdminScreen.hit(mx, my, 14, y - 4, 130, 20);
            RenderUtils.drawGlassPanel(g, 14, y - 4 - (hover ? 1 : 0), 130, 20, active ? 1626506520 : (hover ? 821200152 : 537725706), active ? -883432 : (hover ? -2131589864 : 0x20FFFFFF));
            g.drawString(this.font, RenderUtils.trimToWidth(this.font, TABS[i], 116), 20, y + 2 - (hover ? 1 : 0), active ? -406669 : -2698287, false);
            y += 27;
        }
        RenderUtils.drawGlassPanel(g, 158, 42, 474, 312, -586150645, -12899552);
        switch (this.tab) {
            case 0: {
                this.dashboard(g);
                break;
            }
            case 1: {
                this.products(g);
                break;
            }
            case 2: {
                this.categories(g);
                break;
            }
            case 3: {
                this.topups(g);
                break;
            }
            case 4: {
                this.players(g);
                break;
            }
            case 5: {
                this.purchases(g);
                break;
            }
            case 6: {
                this.errors(g);
            }
        }
        if (this.tab == 1 && !this.showInventorySelector && this.pending == null) {
            int cy = 160;
            int limit = Math.min(this.addedCommands.size(), this.commandScroll + 4);
            for (int i = this.commandScroll; i < limit; ++i) {
                String cmd = this.addedCommands.get(i);
                if (ECoinShopAdminScreen.hit(this.uiMx, this.uiMy, 384, cy, 204, 11)) {
                    int tw = this.font.width(cmd) + 12;
                    int tx = Math.min(this.uiMx + 8, 630 - tw);
                    int ty = this.uiMy + 12;
                    g.pose().pushPose();
                    g.pose().translate(0.0f, 0.0f, 450.0f);
                    RenderUtils.drawGlassPanel(g, tx, ty, tw, 14, -267580662, -12899552);
                    g.drawString(this.font, cmd, tx + 6, ty + 3, -1, false);
                    g.pose().popPose();
                    break;
                }
                cy += 13;
            }
        }
        if (this.pending != null) {
            this.confirm(g);
        }
        if (this.showInventorySelector) {
            this.renderInventorySelector(g, mx, my);
        }
        if (System.currentTimeMillis() < this.toastUntil) {
            g.pose().pushPose();
            g.pose().translate(0.0f, 0.0f, 450.0f);
            RenderUtils.drawGlassPanel(g, 420, 306, 200, 44, -267580662, this.toastColor);
            g.drawString(this.font, this.toastColor == -495247 ? "Eroare admin" : "Admin E-Coin", 430, 312, this.toastColor, true);
            RenderUtils.drawScaledString(g, this.font, RenderUtils.trimToWidth(this.font, this.toast, 285), 430, 326, -1, 0.65f, false);
            g.pose().popPose();
        }
    }

    private void header(GuiGraphics g, int mx, int my) {
        RenderUtils.drawGlassPanel(g, 6, 6, 628, 32, -585755887, -12899552);
        RenderUtils.drawGlassPanel(g, 10, 10, 20, 20, -883432, -406669);
        RenderUtils.drawCenteredScaledString(g, this.font, "AD", 20, 15, -1, 0.85f);
        g.drawString(this.font, "E-COINS SHOP", 36, 12, -1, true);
        RenderUtils.drawScaledString(g, this.font, "CONTROL CENTER", 36, 23, -883432, 0.6f, false);
        String wallet = String.format("%,d EC", this.snapshot.balance());
        int ww = Math.max(48, Math.round((float)this.font.width(wallet) * 0.75f) + 14);
        int wx = 602 - ww;
        RenderUtils.drawGlassPanel(g, wx, 10, ww, 18, -586347766, -12899552);
        RenderUtils.drawCenteredScaledString(g, this.font, wallet, wx + ww / 2, 15, -13315175, 0.75f);
        String player = this.minecraft != null && this.minecraft.player != null ? this.minecraft.player.getScoreboardName() : "Administrator";
        int nw = Math.max(48, Math.round((float)this.font.width(player) * 0.75f) + 14);
        int nx = wx - 4 - nw;
        RenderUtils.drawGlassPanel(g, nx, 10, nw, 18, -586347766, -12899552);
        RenderUtils.drawCenteredScaledString(g, this.font, player, nx + nw / 2, 15, -1, 0.75f);
        boolean close = ECoinShopAdminScreen.hit(mx, my, 606, 10, 22, 18);
        RenderUtils.drawGlassPanel(g, 606, 10 - (close ? 1 : 0), 22, 18, close ? -2349530 : -585755887, close ? -1096636 : -12899552);
        RenderUtils.drawCloseCross(g, 617, 19 - (close ? 1 : 0), 6, close ? -1 : -406669);
    }

    private void dashboard(GuiGraphics g) {
        this.title(g, "DASHBOARD");
        this.card(g, 175, 75, "Solduri totale", this.dashboard.totalBalances() + " EC", -13315175);
        this.card(g, 330, 75, "Vanzari", this.dashboard.sales() + " EC", -883432);
        this.card(g, 485, 75, "Epuizate", Long.toString(this.dashboard.soldOut()), this.dashboard.soldOut() > 0L ? -495247 : -13315175);
        this.card(g, 175, 145, "Claims pending", Long.toString(this.dashboard.pendingClaims()), -406669);
        this.card(g, 330, 145, "NEEDS_REVIEW", Long.toString(this.dashboard.needsReview()), this.dashboard.needsReview() > 0L ? -495247 : -13315175);
        this.card(g, 485, 145, "Produse pagina", Integer.toString(this.snapshot.products().size()), -1);
        g.drawWordWrap(this.font, (FormattedText)Component.literal((String)"Clasamentele si ledger-ul complet sunt disponibile prin /ecoins history si comenzile administrative."), 175, 225, 420, -4477025);
    }

    private void products(GuiGraphics g) {
        ECoinShopModels.Product p2;
        this.title(g, "EDITOR PRODUS");
        RenderUtils.drawScaledString(g, this.font, "Stack-urile sunt recitite pe server si nu sunt consumate.", 175, 61, -406669, 0.65f, false);
        this.input(g, 175, 72, 190, 14);
        this.input(g, 175, 90, 190, 30);
        this.input(g, 175, 124, 70, 14);
        this.button(g, 250, 124, 20, 14, "+", false);
        this.input(g, 175, 142, 166, 14);
        this.button(g, 345, 142, 20, 14, "+", false);
        g.drawString(this.font, "Chenar:", 175, 162, -406669, false);
        this.bentoButton(g, 220, 159, 35, 14, ECoinShopModels.BentoSize.STANDARD, "1x1");
        this.bentoButton(g, 258, 159, 35, 14, ECoinShopModels.BentoSize.MEDIUM, "2x1");
        this.bentoButton(g, 296, 159, 35, 14, ECoinShopModels.BentoSize.TALL, "1x2");
        this.bentoButton(g, 334, 159, 35, 14, ECoinShopModels.BentoSize.HERO, "2x2");
        this.button(g, 175, 178, 90, 14, "Vehicul: " + (this.captureVehicle ? "DA" : "NU"), false);
        this.button(g, 275, 178, 90, 14, "Salveaza", false);
        String catName = "N/A";
        if (this.productCategoryId > 0L) {
            ECoinShopModels.Category cat = this.snapshot.categories().stream().filter(c -> c.id() == this.productCategoryId).findFirst().orElse(null);
            if (cat != null) {
                catName = cat.name();
            }
        } else if (!this.snapshot.categories().isEmpty()) {
            catName = this.snapshot.categories().get(0).name();
        }
        this.button(g, 175, 196, 190, 14, "Categorie: " + catName, false);
        String currentVehicleType = null;
        CompoundTag currentVehicleNbt = null;
        if (this.selectedProduct > 0L && (p2 = (ECoinShopModels.Product)this.snapshot.products().stream().filter(prod -> prod.id() == this.selectedProduct).findFirst().orElse(null)) != null && this.vehicleAction != 2) {
            currentVehicleType = p2.vehicleType();
            currentVehicleNbt = p2.vehicleNbt();
        }
        if (this.captureVehicle && this.vehicleAction == 1) {
            if (Minecraft.getInstance().player != null && Minecraft.getInstance().player.getVehicle() != null) {
                Entity v = Minecraft.getInstance().player.getVehicle();
                currentVehicleType = ForgeRegistries.ENTITY_TYPES.getKey(v.getType()).toString();
                CompoundTag tag = new CompoundTag();
                v.saveWithoutId(tag);
                tag.remove("UUID");
                tag.remove("UUIDMost");
                tag.remove("UUIDLeast");
                tag.remove("Pos");
                tag.remove("Motion");
                tag.remove("Rotation");
                tag.remove("Passengers");
                tag.remove("Leash");
                tag.remove("PortalCooldown");
                tag.remove("GarageOwner");
                tag.remove("LicensePlate");
                tag.remove("Owner");
                tag.remove("OwnerUUID");
                currentVehicleNbt = tag;
            } else {
                currentVehicleType = "vehicle:moped";
                currentVehicleNbt = null;
            }
        }
        if (currentVehicleType == null) {
            this.cachedVehicleEntity = null;
            this.cachedVehicleType = null;
        } else if (!currentVehicleType.equals(this.cachedVehicleType)) {
            this.cachedVehicleType = currentVehicleType;
            try {
                EntityType type = (EntityType)ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation(currentVehicleType));
                Entity entity = this.cachedVehicleEntity = type != null ? type.create((Level)Minecraft.getInstance().level) : null;
                if (this.cachedVehicleEntity != null && currentVehicleNbt != null) {
                    this.cachedVehicleEntity.load(currentVehicleNbt);
                }
            }
            catch (Exception e) {
                this.cachedVehicleEntity = null;
            }
        }
        g.drawString(this.font, "Iteme adaugate:", 380, 60, -406669, false);
        RenderUtils.drawGlassPanel(g, 380, 70, 240, 70, -300543215, -13884643);
        int startX = 384;
        int startY = 74;
        for (int r = 0; r < 3; ++r) {
            for (int c2 = 0; c2 < 6; ++c2) {
                boolean hover;
                int idx = r * 6 + c2;
                int slotX = startX + c2 * 20;
                int slotY = startY + r * 20;
                boolean isSel = this.selectedRewardItemIdx == idx;
                boolean bl = hover = isSel || idx < this.rewardSlots.size() && ECoinShopAdminScreen.hit(this.uiMx, this.uiMy, slotX, slotY, 18, 18);
                RenderUtils.drawGlassPanel(g, slotX, slotY, 18, 18, isSel ? 0x60FFFF00 : (hover ? 0x30FFFFFF : 537725706), isSel ? -25029 : (hover ? -883432 : -13884643));
                if (idx >= this.rewardSlots.size()) continue;
                int slot = this.rewardSlots.get(idx);
                ItemStack stack = Minecraft.getInstance().player.getInventory().getItem(slot);
                if (stack.isEmpty()) continue;
                g.renderItem(stack, slotX + 1, slotY + 1);
                g.renderItemDecorations(this.font, stack, slotX + 1, slotY + 1);
            }
        }
        if (this.cachedVehicleEntity != null) {
            String nameText = this.cachedVehicleEntity.getName().getString();
            RenderUtils.drawCenteredScaledString(g, this.font, RenderUtils.trimToWidth(this.font, nameText, 80), 560, 76, -406669, 0.65f);
            Quaternionf q1 = new Quaternionf();
            Quaternionf q2 = new Quaternionf();
            q1.identity().rotateZ((float)Math.PI);
            float rot = System.currentTimeMillis() / 20L % 360L;
            q2.identity().rotateX(-0.2617994f).rotateY(rot * ((float)Math.PI / 180));
            q1.mul((Quaternionfc)q2);
            int scale = 18;
            if (this.cachedVehicleEntity.getBbWidth() > 1.5f) {
                scale = 12;
            }
            float entityHeight = this.cachedVehicleEntity.getBbHeight() * (float)scale;
            int y = 105 + (int)(entityHeight * 0.45f);
            RenderUtils.renderEntity(g, 560, y, scale, q1, this.cachedVehicleEntity);
            boolean hoverX = ECoinShopAdminScreen.hit(this.uiMx, this.uiMy, 602, 74, 10, 10);
            RenderUtils.drawGlassPanel(g, 602, 74, 10, 10, hoverX ? -2349530 : -585361129, hoverX ? -1 : -495247);
            RenderUtils.drawCenteredScaledString(g, this.font, "x", 607, 75, hoverX ? -1 : -495247, 0.6f);
        }
        g.drawString(this.font, "Comenzi adaugate:", 380, 146, -406669, false);
        RenderUtils.drawGlassPanel(g, 380, 156, 240, 62, -300543215, -13884643);
        int cy = 160;
        int limit = Math.min(this.addedCommands.size(), this.commandScroll + 4);
        for (int i = this.commandScroll; i < limit; ++i) {
            String cmd = this.addedCommands.get(i);
            boolean hoverX = ECoinShopAdminScreen.hit(this.uiMx, this.uiMy, 590, cy, 12, 11);
            RenderUtils.drawGlassPanel(g, 384, cy, 204, 11, -300543215, -13884643);
            RenderUtils.drawScaledString(g, this.font, RenderUtils.trimToWidth(this.font, cmd, 196), 388, cy + 2, -1, 0.55f, false);
            RenderUtils.drawGlassPanel(g, 590, cy, 12, 11, hoverX ? -2349530 : -585361129, hoverX ? -1 : -495247);
            RenderUtils.drawCenteredScaledString(g, this.font, "x", 596, cy + 2, hoverX ? -1 : -495247, 0.55f);
            cy += 13;
        }
        if (this.addedCommands.size() > 4) {
            int total = this.addedCommands.size();
            int trackH = 50;
            int thumbH = Math.max(8, trackH * 4 / total);
            int thumbY = 160 + this.commandScroll * (trackH - thumbH) / (total - 4);
            g.fill(614, 160, 616, 160 + trackH, 0x40FFFFFF);
            g.fill(614, thumbY, 616, thumbY + thumbH, -883432);
        }
        List<ECoinShopModels.Product> categoryProducts = this.snapshot.products().stream().filter(p -> this.productCategoryId <= 0L || p.categoryId() == this.productCategoryId).toList();
        RenderUtils.drawScaledString(g, this.font, "PRODUSE DIN CATEGORIE", 175, 226, -883432, 0.7f, false);
        int y = 240;
        for (int i = 0; i < Math.min(6, categoryProducts.size()); ++i) {
            ECoinShopModels.Product p3 = categoryProducts.get(i);
            boolean sel = p3.id() == this.selectedProduct;
            boolean hover = ECoinShopAdminScreen.hit(this.uiMx, this.uiMy, 175, y - 3, 310, 16);
            RenderUtils.drawGlassPanel(g, 175, y - 3 - (hover ? 1 : 0), 310, 16, sel ? 1626506520 : (hover ? 807737875 : 538317585), sel ? -883432 : (hover ? -2131589864 : -13884643));
            g.drawString(this.font, RenderUtils.trimToWidth(this.font, "#" + p3.id() + " " + p3.name(), 180), 182, y - (hover ? 1 : 0), sel ? -883432 : -1, false);
            RenderUtils.drawCenteredScaledString(g, this.font, ECoinShopAdminScreen.bentoLabel(p3.bentoSize()), 375, y + 1 - (hover ? 1 : 0), -406669, 0.7f);
            RenderUtils.drawScaledString(g, this.font, String.valueOf(p3.stockMode()) + " / " + p3.stock(), 408, y + 1 - (hover ? 1 : 0), p3.inStock() ? -13315175 : -495247, 0.65f, false);
            boolean upHover = ECoinShopAdminScreen.hit(this.uiMx, this.uiMy, 490, y - 3, 18, 16);
            RenderUtils.drawGlassPanel(g, 490, y - 3 - (upHover ? 1 : 0), 18, 16, upHover ? -883432 : 537725706, upHover ? -406669 : -12899552);
            RenderUtils.drawCenteredScaledString(g, this.font, "^", 499, y + 2 - (upHover ? 1 : 0), -1, 0.75f);
            boolean downHover = ECoinShopAdminScreen.hit(this.uiMx, this.uiMy, 512, y - 3, 18, 16);
            RenderUtils.drawGlassPanel(g, 512, y - 3 - (downHover ? 1 : 0), 18, 16, downHover ? -883432 : 537725706, downHover ? -406669 : -12899552);
            RenderUtils.drawCenteredScaledString(g, this.font, "v", 521, y + 2 - (downHover ? 1 : 0), -1, 0.75f);
            y += 18;
        }
        this.button(g, 545, 240, 70, 16, "Sterge", this.selectedProduct <= 0L);
        this.button(g, 545, 260, 70, 16, "Restock", this.selectedProduct <= 0L);
        this.button(g, 545, 280, 70, 16, "Nou", false);
    }

    private void bentoButton(GuiGraphics g, int x, int y, int w, int h, ECoinShopModels.BentoSize size, String label) {
        boolean selected = this.selectedBento == size;
        boolean hover = ECoinShopAdminScreen.hit(this.uiMx, this.uiMy, x, y, w, h);
        RenderUtils.drawGlassPanel(g, x, y - (hover ? 1 : 0), w, h, selected ? -883432 : (hover ? -11914460 : -585361129), selected ? -406669 : (hover ? -883432 : -12899552));
        RenderUtils.drawCenteredScaledString(g, this.font, label, x + w / 2, y + h / 2 - 4 - (hover ? 1 : 0), selected ? -1 : -406669, 0.75f);
    }

    private void categories(GuiGraphics g) {
        this.title(g, "CATEGORII");
        this.input(g, 175, 75, 220, 14);
        this.button(g, 405, 73, 120, 20, "Adauga", false);
        int y = 112;
        for (ECoinShopModels.Category c : this.snapshot.categories()) {
            boolean sel = c.id() == this.selectedCategory;
            boolean hover = ECoinShopAdminScreen.hit(this.uiMx, this.uiMy, 175, y - 3, 350, 18);
            RenderUtils.drawGlassPanel(g, 175, y - 3 - (hover ? 1 : 0), 350, 18, sel ? 1626506520 : (hover ? 807737875 : 538317585), sel ? -883432 : (hover ? -2131589864 : -13884643));
            g.drawString(this.font, "#" + c.id() + "  " + RenderUtils.trimToWidth(this.font, c.name(), 280), 182, y - (hover ? 1 : 0), sel ? -883432 : -1, false);
            y += 21;
        }
        this.button(g, 540, 112, 75, 20, "Sterge", this.selectedCategory <= 0L);
        RenderUtils.drawWrappedScaledString(g, this.font, "Stergerea unei categorii va sterge (arhiva) automat toate produsele din acea categorie.", 175, 285, 420, 3, -406669, 0.7f, false);
    }

    private void topups(GuiGraphics g) {
        this.title(g, "PACHETE REINCARCARE");
        this.input(g, 175, 73, 180, 14);
        this.input(g, 365, 73, 85, 14);
        this.input(g, 460, 73, 70, 14);
        this.input(g, 175, 94, 100, 14);
        this.input(g, 285, 94, 300, 14);
        this.input(g, 175, 118, 100, 14);
        int previewCol = -883432;
        if (this.color != null && !this.color.getValue().isBlank()) {
            previewCol = RenderUtils.parseHexColor(this.color.getValue(), -883432);
        }
        g.fill(280, 118, 294, 132, previewCol);
        g.renderOutline(280, 118, 14, 14, -12899552);
        this.button(g, 425, 118, 90, 20, "Salveaza", false);
        this.button(g, 525, 118, 60, 20, "Nou", false);
        int y = 155;
        for (ECoinShopModels.TopUpPackage p : this.snapshot.topUps()) {
            boolean sel = p.id() == this.selectedTopUp;
            boolean hover = ECoinShopAdminScreen.hit(this.uiMx, this.uiMy, 175, y - 4, 410, 20);
            RenderUtils.drawGlassPanel(g, 175, y - 4 - (hover ? 1 : 0), 410, 20, sel ? 1626506520 : (hover ? 807737875 : -300543215), sel ? -883432 : (hover ? -2131589864 : -13884643));
            g.drawString(this.font, RenderUtils.trimToWidth(this.font, p.name() + "  " + (p.coins() + p.bonus()) + " EC  " + p.fiatPrice(), 340), 182, y - (hover ? 1 : 0), sel ? -883432 : -1, false);
            RenderUtils.drawRightAlignedBadge(g, this.font, p.enabled() ? "ACTIV" : "OPRIT", 578, y - 1 - (hover ? 1 : 0), p.enabled() ? 1345639321 : 1358459249, p.enabled() ? -13315175 : -495247, p.enabled() ? -13315175 : -495247, 0.6f);
            y += 23;
        }
        if (this.snapshot.topUps().isEmpty()) {
            RenderUtils.drawCenteredString(g, this.font, "Nu exista pachete configurate.", 395, 190, -406669);
        }
        RenderUtils.drawWrappedScaledString(g, this.font, "URL-ul trebuie sa fie HTTPS. Click-ul jucatorului cere confirmare si nu acorda monede local.", 175, 285, 420, 3, -406669, 0.7f, false);
    }

    private void players(GuiGraphics g) {
        this.title(g, "JUCATORI / LEDGER");
        RenderUtils.drawGlassPanel(g, 175, 78, 420, 66, -300543215, -13884643);
        RenderUtils.drawWrappedScaledString(g, this.font, "Modificarile de sold sunt auditate prin /ecoins give, take si set. /ecoins history <player> afiseaza ultimele intrari.", 187, 92, 396, 4, -1, 0.75f, false);
        RenderUtils.drawGlassPanel(g, 175, 160, 420, 80, -586347766, -12899552);
        RenderUtils.drawCenteredScaledString(g, this.font, "OPERATIUNI AUDITATE SERVER-SIDE", 385, 176, -883432, 0.75f);
        RenderUtils.drawCenteredScaledString(g, this.font, "Permisiune: eutility.ecoinshop.ecoins.manage", 385, 198, -406669, 0.7f);
    }

    private void purchases(GuiGraphics g) {
        this.title(g, "ACHIZITII");
        boolean hoverSearch = ECoinShopAdminScreen.hit(this.uiMx, this.uiMy, 340, 65, 40, 14);
        RenderUtils.drawGlassPanel(g, 340, 65 - (hoverSearch ? 1 : 0), 40, 14, hoverSearch ? -883432 : -585361129, hoverSearch ? -406669 : -12899552);
        RenderUtils.drawCenteredScaledString(g, this.font, "Cauta", 360, 68 - (hoverSearch ? 1 : 0), hoverSearch ? -1 : -406669, 0.75f);
        boolean hoverClear = ECoinShopAdminScreen.hit(this.uiMx, this.uiMy, 385, 65, 20, 14);
        RenderUtils.drawGlassPanel(g, 385, 65 - (hoverClear ? 1 : 0), 20, 14, hoverClear ? -2349530 : -585361129, hoverClear ? -1 : -12899552);
        RenderUtils.drawCenteredScaledString(g, this.font, "x", 395, 68 - (hoverClear ? 1 : 0), hoverClear ? -1 : -495247, 0.75f);
        boolean hasPrev = this.adminPurchasesPage > 0;
        boolean hasNext = this.adminPurchasesPage < this.adminPurchasesTotalPages - 1;
        boolean hoverPrev = hasPrev && ECoinShopAdminScreen.hit(this.uiMx, this.uiMy, 460, 65, 15, 14);
        boolean hoverNext = hasNext && ECoinShopAdminScreen.hit(this.uiMx, this.uiMy, 510, 65, 15, 14);
        RenderUtils.drawGlassPanel(g, 460, 65 - (hoverPrev ? 1 : 0), 15, 14, hoverPrev ? -883432 : (hasPrev ? -585361129 : 1344018711), hoverPrev ? -406669 : (hasPrev ? -12899552 : 1346054944));
        RenderUtils.drawCenteredScaledString(g, this.font, "<", 467, 68 - (hoverPrev ? 1 : 0), hasPrev ? -406669 : 1358547827, 0.75f);
        String pageStr = this.adminPurchasesPage + 1 + "/" + this.adminPurchasesTotalPages;
        RenderUtils.drawCenteredScaledString(g, this.font, pageStr, 487, 68, -406669, 0.75f);
        RenderUtils.drawGlassPanel(g, 510, 65 - (hoverNext ? 1 : 0), 15, 14, hoverNext ? -883432 : (hasNext ? -585361129 : 1344018711), hoverNext ? -406669 : (hasNext ? -12899552 : 1346054944));
        RenderUtils.drawCenteredScaledString(g, this.font, ">", 517, 68 - (hoverNext ? 1 : 0), hasNext ? -406669 : 1358547827, 0.75f);
        int y = 85;
        for (ECoinShopModels.PurchaseSummary p : this.adminPurchasesList) {
            boolean sel = p.id() == this.selectedPurchase;
            boolean hover = ECoinShopAdminScreen.hit(this.uiMx, this.uiMy, 175, y - 3, 360, 16);
            RenderUtils.drawGlassPanel(g, 175, y - 3 - (hover ? 1 : 0), 360, 16, sel ? 1626506520 : (hover ? 807737875 : 538317585), sel ? -883432 : (hover ? -2131589864 : -13884643));
            String label = "#" + p.id() + " [" + p.playerUsername() + "] " + p.productName();
            g.drawString(this.font, RenderUtils.trimToWidth(this.font, label, 190), 182, y - (hover ? 1 : 0), sel ? -883432 : -1, false);
            RenderUtils.drawRightAlignedBadge(g, this.font, p.state().name(), 528, y - 1 - (hover ? 1 : 0), 1343623953, p.state() == ECoinShopModels.PurchaseState.DONE ? -13315175 : -406669, p.state() == ECoinShopModels.PurchaseState.DONE ? -13315175 : -406669, 0.58f);
            y += 22;
        }
        this.button(g, 545, 85, 70, 20, "Refund", this.selectedPurchase <= 0L);
    }

    private void errors(GuiGraphics g) {
        this.title(g, "ERORI / NEEDS_REVIEW");
        int y = 75;
        boolean any = false;
        for (ECoinShopModels.PurchaseSummary p : this.snapshot.inventory()) {
            for (ECoinShopModels.ItemReward itemReward : p.items()) {
                if (itemReward.state() != ECoinShopModels.RewardState.FAILED && itemReward.state() != ECoinShopModels.RewardState.NEEDS_REVIEW) continue;
                RenderUtils.drawGlassPanel(g, 175, y - 4, 420, 18, 1090023793, -495247);
                g.drawString(this.font, "#" + p.id() + " ITEM: " + RenderUtils.trimToWidth(this.font, itemReward.error(), 310), 182, y, -495247, false);
                y += 20;
                any = true;
            }
            for (ECoinShopModels.CommandReward commandReward : p.commands()) {
                if (commandReward.state() != ECoinShopModels.RewardState.FAILED && commandReward.state() != ECoinShopModels.RewardState.NEEDS_REVIEW) continue;
                RenderUtils.drawGlassPanel(g, 175, y - 4, 420, 18, 1090023793, -495247);
                g.drawString(this.font, "#" + p.id() + " CMD: " + RenderUtils.trimToWidth(this.font, commandReward.error(), 310), 182, y, -495247, false);
                y += 20;
                any = true;
            }
        }
        if (!any) {
            RenderUtils.drawGlassPanel(g, 210, 135, 350, 58, 1077203865, -13315175);
            RenderUtils.drawCenteredString(g, this.font, "Nu exista erori pe pagina incarcata.", 385, 158, -13315175);
        }
    }

    private void confirm(GuiGraphics g) {
        g.pose().pushPose();
        g.pose().translate(0.0f, 0.0f, 400.0f);
        g.fill(0, 0, 640, 360, -1476395008);
        RenderUtils.drawGlassPanel(g, 180, 190, 280, 95, -15922422, -495247);
        RenderUtils.drawGlassPanel(g, 194, 200, 18, 18, -495247, -24416);
        RenderUtils.drawCenteredScaledString(g, this.font, "!", 203, 205, -1, 0.8f);
        g.drawString(this.font, "CONFIRMA ACTIUNEA", 220, 205, -495247, true);
        if (this.pending != Pending.ARCHIVE && this.pending != Pending.DELETE_CATEGORY) {
            RenderUtils.drawScaledString(g, this.font, "Introdu motivul pentru audit.", 190, 222, -406669, 0.65f, false);
            this.input(g, 190, 235, 260, 16);
        } else {
            String msg = this.pending == Pending.ARCHIVE ? "Esti sigur ca doresti sa stergi produsul?" : "Esti sigur ca doresti sa stergi categoria?";
            RenderUtils.drawScaledString(g, this.font, msg, 190, 222, -406669, 0.65f, false);
        }
        this.button(g, 195, 258, 110, 20, "Anuleaza", false);
        this.button(g, 335, 258, 110, 20, "Confirma", this.pending != Pending.ARCHIVE && this.pending != Pending.DELETE_CATEGORY && (this.reason == null || this.reason.getValue().isBlank()));
        g.pose().popPose();
    }

    private void title(GuiGraphics g, String text) {
        g.drawString(this.font, text, 175, 44, -1, true);
        g.fill(175, 56, 615, 57, 1626506520);
    }

    private void input(GuiGraphics g, int x, int y, int w, int h) {
        RenderUtils.drawGlassPanel(g, x, y, w, h, -586347766, -12899552);
    }

    private void card(GuiGraphics g, int x, int y, String label, String value, int color) {
        boolean hover = ECoinShopAdminScreen.hit(this.uiMx, this.uiMy, x, y, 140, 55);
        RenderUtils.drawGlassPanel(g, x, y - (hover ? 1 : 0), 140, 55, -300543215, hover ? -883432 : -13884643);
        RenderUtils.drawScaledString(g, this.font, label.toUpperCase(), x + 9, y + 9 - (hover ? 1 : 0), -406669, 0.65f, false);
        g.drawString(this.font, RenderUtils.trimToWidth(this.font, value, 122), x + 9, y + 29 - (hover ? 1 : 0), color, true);
    }

    private void button(GuiGraphics g, int x, int y, int w, int h, String text, boolean disabled) {
        boolean hover = !disabled && ECoinShopAdminScreen.hit(this.uiMx, this.uiMy, x, y, w, h);
        RenderUtils.drawGlassPanel(g, x, y - (hover ? 1 : 0), w, h, disabled ? -13620699 : (hover ? -25029 : -883432), disabled ? -11450046 : -406669);
        RenderUtils.drawCenteredScaledString(g, this.font, text, x + w / 2, y + h / 2 - 4 - (hover ? 1 : 0), disabled ? -9015963 : -1, 0.8f);
    }

    private void renderInventorySelector(GuiGraphics g, int mx, int my) {
        g.pose().pushPose();
        g.pose().translate(0.0f, 0.0f, 400.0f);
        g.fill(0, 0, 640, 360, -1476395008);
        RenderUtils.drawGlassPanel(g, 200, 90, 240, 180, -267580662, -12899552);
        RenderUtils.drawCenteredScaledString(g, this.font, "ALEGE ITEME DIN INVENTAR", 320, 100, -883432, 0.75f);
        int startX = 231;
        int startY = 120;
        for (int r = 0; r < 4; ++r) {
            for (int c = 0; c < 9; ++c) {
                int slot = r == 3 ? c : 9 + r * 9 + c;
                ItemStack stack = Minecraft.getInstance().player.getInventory().getItem(slot);
                int slotX = startX + c * 20;
                int slotY = startY + r * 20;
                boolean isSelected = this.rewardSlots.contains(slot);
                boolean hover = ECoinShopAdminScreen.hit(mx, my, slotX, slotY, 18, 18);
                RenderUtils.drawGlassPanel(g, slotX, slotY, 18, 18, isSelected ? 1614074777 : (hover ? 0x30FFFFFF : -300543215), isSelected ? -13315175 : (hover ? -883432 : -13884643));
                if (stack.isEmpty()) continue;
                g.renderItem(stack, slotX + 1, slotY + 1);
                g.renderItemDecorations(this.font, stack, slotX + 1, slotY + 1);
            }
        }
        this.button(g, 280, 215, 80, 18, "Gata", false);
        g.pose().popPose();
    }

    public boolean mouseClicked(double x, double y, int button) {
        int mx = this.vx(x);
        int my = this.vy(y);
        if (this.showInventorySelector) {
            if (ECoinShopAdminScreen.hit(mx, my, 280, 215, 80, 18)) {
                this.showInventorySelector = false;
                return true;
            }
            int startX = 231;
            int startY = 120;
            for (int r = 0; r < 4; ++r) {
                for (int c = 0; c < 9; ++c) {
                    int slot = r == 3 ? c : 9 + r * 9 + c;
                    int slotX = startX + c * 20;
                    int slotY = startY + r * 20;
                    if (!ECoinShopAdminScreen.hit(mx, my, slotX, slotY, 18, 18)) continue;
                    ItemStack stack = Minecraft.getInstance().player.getInventory().getItem(slot);
                    if (!stack.isEmpty()) {
                        int existing = this.rewardSlots.indexOf(slot);
                        if (existing >= 0) {
                            this.rewardSlots.remove(existing);
                            this.rewardQuantities.remove(existing);
                        } else if (this.rewardSlots.size() < 32) {
                            this.rewardSlots.add(slot);
                            this.rewardQuantities.add(stack.getCount());
                        }
                    }
                    return true;
                }
            }
            return true;
        }
        if (this.pending != null) {
            if (ECoinShopAdminScreen.hit(mx, my, 195, 258, 110, 20)) {
                this.pending = null;
                this.rebuildInputs();
                return true;
            }
            if (ECoinShopAdminScreen.hit(mx, my, 335, 258, 110, 20) && (this.pending == Pending.ARCHIVE || this.pending == Pending.DELETE_CATEGORY || this.reason != null && !this.reason.getValue().isBlank())) {
                this.executePending();
                return true;
            }
            return true;
        }
        if (ECoinShopAdminScreen.hit(mx, my, 606, 10, 22, 18)) {
            this.onClose();
            return true;
        }
        int ty = 60;
        for (int i = 0; i < TABS.length; ++i) {
            if (ECoinShopAdminScreen.hit(mx, my, 14, ty, 130, 20)) {
                this.tab = i;
                this.pending = null;
                this.rebuildInputs();
                return true;
            }
            ty += 27;
        }
        if (this.tab == 1) {
            if (ECoinShopAdminScreen.hit(mx, my, 220, 159, 35, 14)) {
                this.selectedBento = ECoinShopModels.BentoSize.STANDARD;
                return true;
            }
            if (ECoinShopAdminScreen.hit(mx, my, 258, 159, 35, 14)) {
                this.selectedBento = ECoinShopModels.BentoSize.MEDIUM;
                return true;
            }
            if (ECoinShopAdminScreen.hit(mx, my, 296, 159, 35, 14)) {
                this.selectedBento = ECoinShopModels.BentoSize.TALL;
                return true;
            }
            if (ECoinShopAdminScreen.hit(mx, my, 334, 159, 35, 14)) {
                this.selectedBento = ECoinShopModels.BentoSize.HERO;
                return true;
            }
            if (ECoinShopAdminScreen.hit(mx, my, 250, 124, 20, 14)) {
                this.showInventorySelector = true;
                return true;
            }
            if (ECoinShopAdminScreen.hit(mx, my, 345, 142, 20, 14)) {
                if (this.command != null && !this.command.getValue().isBlank()) {
                    this.addedCommands.add(this.command.getValue());
                    this.command.setValue("");
                }
                return true;
            }
            if (ECoinShopAdminScreen.hit(mx, my, 175, 178, 90, 14)) {
                boolean bl = this.captureVehicle = !this.captureVehicle;
                if (this.selectedProduct > 0L) {
                    boolean originallyHadVehicle;
                    ECoinShopModels.Product p2 = this.snapshot.products().stream().filter(prod -> prod.id() == this.selectedProduct).findFirst().orElse(null);
                    boolean bl2 = originallyHadVehicle = p2 != null && p2.vehicleType() != null;
                    this.vehicleAction = originallyHadVehicle ? (this.captureVehicle ? 1 : 2) : (this.captureVehicle ? 1 : 0);
                } else {
                    this.vehicleAction = this.captureVehicle ? 1 : 0;
                }
                this.cachedVehicleEntity = null;
                this.cachedVehicleType = null;
                return true;
            }
            if (ECoinShopAdminScreen.hit(mx, my, 275, 178, 90, 14)) {
                this.saveProduct();
                return true;
            }
            if (ECoinShopAdminScreen.hit(mx, my, 175, 196, 190, 14) && !this.snapshot.categories().isEmpty()) {
                int idx = -1;
                for (int i = 0; i < this.snapshot.categories().size(); ++i) {
                    if (this.snapshot.categories().get(i).id() != this.productCategoryId) continue;
                    idx = i;
                    break;
                }
                int nextIdx = (idx + 1) % this.snapshot.categories().size();
                this.productCategoryId = this.snapshot.categories().get(nextIdx).id();
                return true;
            }
            if (this.cachedVehicleEntity != null && ECoinShopAdminScreen.hit(mx, my, 602, 74, 10, 10)) {
                this.vehicleAction = 2;
                this.captureVehicle = false;
                this.cachedVehicleEntity = null;
                this.cachedVehicleType = null;
                return true;
            }
            int gridX = mx - 384;
            int gridY = my - 74;
            if (gridX >= 0 && gridY >= 0) {
                int idx;
                int col = gridX / 20;
                int row = gridY / 20;
                if (col < 6 && row < 3 && (idx = row * 6 + col) < this.rewardSlots.size()) {
                    if (this.selectedRewardItemIdx == idx) {
                        this.rewardSlots.remove(idx);
                        this.rewardQuantities.remove(idx);
                        this.selectedRewardItemIdx = -1;
                    } else {
                        this.selectedRewardItemIdx = idx;
                    }
                    return true;
                }
            }
            int ccy = 160;
            int climit = Math.min(this.addedCommands.size(), this.commandScroll + 4);
            for (int i = this.commandScroll; i < climit; ++i) {
                if (ECoinShopAdminScreen.hit(mx, my, 590, ccy, 12, 11)) {
                    this.addedCommands.remove(i);
                    if (this.commandScroll > 0 && this.commandScroll + 4 > this.addedCommands.size()) {
                        this.commandScroll = Math.max(0, this.addedCommands.size() - 4);
                    }
                    return true;
                }
                ccy += 13;
            }
            List<ECoinShopModels.Product> categoryProducts = this.snapshot.products().stream().filter(p -> this.productCategoryId <= 0L || p.categoryId() == this.productCategoryId).toList();
            int py = 240;
            for (int i = 0; i < Math.min(6, categoryProducts.size()); ++i) {
                ECoinShopModels.Product p3 = categoryProducts.get(i);
                if (ECoinShopAdminScreen.hit(mx, my, 175, py - 3, 310, 16)) {
                    this.selectedProduct = p3.id();
                    this.selectedBento = p3.bentoSize();
                    this.selectedRewardItemIdx = -1;
                    this.vehicleAction = 0;
                    this.captureVehicle = p3.vehicleType() != null;
                    this.cachedVehicleEntity = null;
                    this.cachedVehicleType = null;
                    this.productCategoryId = p3.categoryId();
                    if (this.name != null) {
                        this.name.setValue(p3.name());
                    }
                    if (this.description != null) {
                        this.description.setValue(p3.description());
                    }
                    if (this.price != null) {
                        this.price.setValue(String.valueOf(p3.price()));
                    }
                    this.addedCommands.clear();
                    for (ECoinShopModels.CommandReward cmd : p3.commandRewards()) {
                        this.addedCommands.add(cmd.command());
                    }
                    this.rewardSlots.clear();
                    this.rewardQuantities.clear();
                    for (ECoinShopModels.ItemReward reward : p3.itemRewards()) {
                        int foundSlot = -1;
                        for (int slot = 0; slot < 36; ++slot) {
                            ItemStack invStack = Minecraft.getInstance().player.getInventory().getItem(slot);
                            if (invStack.isEmpty() || invStack.getItem() != reward.stack().getItem() || this.rewardSlots.contains(slot)) continue;
                            foundSlot = slot;
                            break;
                        }
                        if (foundSlot == -1) continue;
                        this.rewardSlots.add(foundSlot);
                        this.rewardQuantities.add(reward.quantity());
                    }
                    return true;
                }
                if (ECoinShopAdminScreen.hit(mx, my, 490, py - 3, 18, 16)) {
                    EgkNet.sendToServer(new C2S_ECoinAdminAction(C2S_ECoinAdminAction.Action.MOVE_PRODUCT, p3.id(), -1L, false, ""));
                    return true;
                }
                if (ECoinShopAdminScreen.hit(mx, my, 512, py - 3, 18, 16)) {
                    EgkNet.sendToServer(new C2S_ECoinAdminAction(C2S_ECoinAdminAction.Action.MOVE_PRODUCT, p3.id(), 1L, false, ""));
                    return true;
                }
                py += 18;
            }
            if (ECoinShopAdminScreen.hit(mx, my, 545, 240, 70, 16) && this.selectedProduct > 0L) {
                this.pending = Pending.ARCHIVE;
                this.rebuildInputs();
                return true;
            }
            if (ECoinShopAdminScreen.hit(mx, my, 545, 260, 70, 16) && this.selectedProduct > 0L) {
                this.pending = Pending.RESTOCK;
                this.rebuildInputs();
                return true;
            }
            if (ECoinShopAdminScreen.hit(mx, my, 545, 280, 70, 16)) {
                this.selectedProduct = -1L;
                this.selectedRewardItemIdx = -1;
                this.vehicleAction = 0;
                this.captureVehicle = false;
                this.cachedVehicleEntity = null;
                this.cachedVehicleType = null;
                long l = this.productCategoryId = this.snapshot.categories().isEmpty() ? -1L : this.snapshot.categories().get(0).id();
                if (this.name != null) {
                    this.name.setValue("");
                }
                if (this.description != null) {
                    this.description.setValue("");
                }
                if (this.price != null) {
                    this.price.setValue("");
                }
                this.addedCommands.clear();
                this.rewardSlots.clear();
                this.rewardQuantities.clear();
                return true;
            }
        } else if (this.tab == 2) {
            if (ECoinShopAdminScreen.hit(mx, my, 405, 73, 120, 20)) {
                if (this.name != null && !this.name.getValue().isBlank()) {
                    EgkNet.sendToServer(new C2S_ECoinAdminAction(C2S_ECoinAdminAction.Action.CREATE_CATEGORY, 0L, 0L, false, this.name.getValue()));
                    this.name.setValue("");
                }
                return true;
            }
            if (ECoinShopAdminScreen.hit(mx, my, 540, 112, 75, 20) && this.selectedCategory > 0L) {
                this.pending = Pending.DELETE_CATEGORY;
                this.rebuildInputs();
                return true;
            }
            cy = 112;
            for (ECoinShopModels.Category c : this.snapshot.categories()) {
                if (ECoinShopAdminScreen.hit(mx, my, 175, cy - 3, 350, 18)) {
                    this.selectedCategory = c.id();
                    return true;
                }
                cy += 21;
            }
        } else if (this.tab == 3) {
            if (ECoinShopAdminScreen.hit(mx, my, 425, 118, 90, 20)) {
                this.saveTopUp();
                return true;
            }
            if (ECoinShopAdminScreen.hit(mx, my, 525, 118, 60, 20)) {
                this.selectedTopUp = -1L;
                if (this.name != null) {
                    this.name.setValue("");
                }
                if (this.price != null) {
                    this.price.setValue("");
                }
                if (this.description != null) {
                    this.description.setValue("");
                }
                if (this.icon != null) {
                    this.icon.setValue("");
                }
                if (this.command != null) {
                    this.command.setValue("");
                }
                if (this.color != null) {
                    this.color.setValue("");
                }
                return true;
            }
            cy = 155;
            for (ECoinShopModels.TopUpPackage p4 : this.snapshot.topUps()) {
                if (ECoinShopAdminScreen.hit(mx, my, 175, cy - 4, 410, 20)) {
                    this.selectedTopUp = p4.id();
                    if (this.name != null) {
                        this.name.setValue(p4.name());
                    }
                    if (this.price != null) {
                        this.price.setValue(String.valueOf(p4.coins()));
                    }
                    if (this.description != null) {
                        this.description.setValue(String.valueOf(p4.bonus()));
                    }
                    if (this.icon != null) {
                        this.icon.setValue(p4.fiatPrice());
                    }
                    if (this.command != null) {
                        this.command.setValue(p4.httpsUrl());
                    }
                    if (this.color != null) {
                        this.color.setValue(p4.color());
                    }
                    return true;
                }
                cy += 23;
            }
        } else if (this.tab == 5) {
            if (ECoinShopAdminScreen.hit(mx, my, 340, 65, 40, 14)) {
                this.adminPurchasesPage = 0;
                EgkNet.sendToServer(new C2S_RequestAdminPurchases(0, this.purchaseSearchBox != null ? this.purchaseSearchBox.getValue() : ""));
                return true;
            }
            if (ECoinShopAdminScreen.hit(mx, my, 385, 65, 20, 14)) {
                if (this.purchaseSearchBox != null) {
                    this.purchaseSearchBox.setValue("");
                }
                this.adminPurchasesPage = 0;
                EgkNet.sendToServer(new C2S_RequestAdminPurchases(0, ""));
                return true;
            }
            if (this.adminPurchasesPage > 0 && ECoinShopAdminScreen.hit(mx, my, 460, 65, 15, 14)) {
                --this.adminPurchasesPage;
                EgkNet.sendToServer(new C2S_RequestAdminPurchases(this.adminPurchasesPage, this.purchaseSearchBox != null ? this.purchaseSearchBox.getValue() : ""));
                return true;
            }
            if (this.adminPurchasesPage < this.adminPurchasesTotalPages - 1 && ECoinShopAdminScreen.hit(mx, my, 510, 65, 15, 14)) {
                ++this.adminPurchasesPage;
                EgkNet.sendToServer(new C2S_RequestAdminPurchases(this.adminPurchasesPage, this.purchaseSearchBox != null ? this.purchaseSearchBox.getValue() : ""));
                return true;
            }
            int py = 85;
            for (ECoinShopModels.PurchaseSummary p5 : this.adminPurchasesList) {
                if (ECoinShopAdminScreen.hit(mx, my, 175, py - 3, 360, 16)) {
                    this.selectedPurchase = p5.id();
                    return true;
                }
                py += 22;
            }
            if (ECoinShopAdminScreen.hit(mx, my, 545, 85, 70, 20) && this.selectedPurchase > 0L) {
                this.pending = Pending.REFUND;
                this.rebuildInputs();
                return true;
            }
        }
        return super.mouseClicked(x, y, button);
    }

    private void saveProduct() {
        if (this.snapshot.categories().isEmpty()) {
            this.message("Creeaza mai intai o categorie.", false);
            return;
        }
        try {
            long value = Long.parseLong(this.price.getValue());
            long category = this.productCategoryId > 0L ? this.productCategoryId : (this.snapshot.categories().isEmpty() ? 0L : this.snapshot.categories().get(0).id());
            String iconStr = "minecraft:emerald";
            if (!this.rewardSlots.isEmpty()) {
                int slot = this.rewardSlots.get(0);
                ItemStack stack = Minecraft.getInstance().player.getInventory().getItem(slot);
                if (!stack.isEmpty()) {
                    iconStr = ForgeRegistries.ITEMS.getKey(stack.getItem()).toString();
                }
            } else if (!this.addedCommands.isEmpty()) {
                iconStr = "minecraft:command_block";
            }
            ECoinShopModels.ProductDraft d = new ECoinShopModels.ProductDraft(this.selectedProduct > 0L ? this.selectedProduct : 0L, category, this.name.getValue(), this.description.getValue(), value, iconStr, ECoinShopModels.Rarity.COMMON, this.selectedBento, 0, false, true, 0L, 0L, 0, ECoinShopModels.StockMode.INFINITE, 0L, 0L, 0L, List.copyOf(this.rewardSlots), List.copyOf(this.rewardQuantities), List.copyOf(this.addedCommands), this.vehicleAction);
            EgkNet.sendToServer(new C2S_SaveECoinProduct(d));
        }
        catch (Exception e) {
            this.message("Date produs invalide.", false);
        }
    }

    private void saveTopUp() {
        try {
            long coins = Long.parseLong(this.price.getValue());
            long bonus = Long.parseLong(this.description.getValue().isBlank() ? "0" : this.description.getValue());
            String col = this.color == null || this.color.getValue().isBlank() ? "#F28518" : this.color.getValue();
            EgkNet.sendToServer(new C2S_SaveECoinTopUp(this.selectedTopUp > 0L ? this.selectedTopUp : 0L, this.name.getValue(), coins, bonus, this.icon.getValue(), this.command.getValue(), false, 0, true, col));
        }
        catch (Exception e) {
            this.message("Date pachet invalide.", false);
        }
    }

    private void executePending() {
        String why = this.reason != null ? this.reason.getValue() : "Sters din meniul de admin";
        C2S_ECoinAdminAction packet = switch (this.pending) {
            default -> throw new IncompatibleClassChangeError();
            case ARCHIVE -> new C2S_ECoinAdminAction(C2S_ECoinAdminAction.Action.ARCHIVE_PRODUCT, this.selectedProduct, 0L, true, why);
            case RESTOCK -> new C2S_ECoinAdminAction(C2S_ECoinAdminAction.Action.FORCE_RESTOCK, this.selectedProduct, 0L, false, why);
            case DELETE_CATEGORY -> new C2S_ECoinAdminAction(C2S_ECoinAdminAction.Action.DELETE_CATEGORY, this.selectedCategory, 0L, false, why);
            case REFUND -> new C2S_ECoinAdminAction(C2S_ECoinAdminAction.Action.REFUND, this.selectedPurchase, 0L, false, why);
        };
        EgkNet.sendToServer(packet);
        this.pending = null;
        this.rebuildInputs();
    }

    public boolean keyPressed(int key, int scan, int mods) {
        if (this.showInventorySelector) {
            if (key == 256) {
                this.showInventorySelector = false;
                return true;
            }
            return true;
        }
        if (this.pending != null) {
            if (key == 256) {
                this.pending = null;
                this.rebuildInputs();
                return true;
            }
            if (key == 257 && (this.pending == Pending.ARCHIVE || this.pending == Pending.DELETE_CATEGORY || this.reason != null && !this.reason.getValue().isBlank())) {
                this.executePending();
                return true;
            }
            if (this.reason != null && this.reason.isFocused()) {
                return super.keyPressed(key, scan, mods);
            }
            return true;
        }
        if (key == 256) {
            this.onClose();
            return true;
        }
        if (key == 257 && this.tab == 5 && this.purchaseSearchBox != null && this.purchaseSearchBox.isFocused()) {
            this.adminPurchasesPage = 0;
            EgkNet.sendToServer(new C2S_RequestAdminPurchases(0, this.purchaseSearchBox.getValue()));
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    public void removed() {
        super.removed();
        this.cachedVehicleEntity = null;
    }

    public void message(String value, boolean success) {
        this.toast = value;
        this.toastColor = success ? -13315175 : -495247;
        this.toastUntil = System.currentTimeMillis() + 6000L;
    }

    private static String bentoLabel(ECoinShopModels.BentoSize size) {
        return switch (size) {
            default -> throw new IncompatibleClassChangeError();
            case ECoinShopModels.BentoSize.STANDARD -> "1x1";
            case ECoinShopModels.BentoSize.MEDIUM -> "2x1";
            case ECoinShopModels.BentoSize.TALL -> "1x2";
            case ECoinShopModels.BentoSize.HERO -> "2x2";
        };
    }

    public boolean mouseScrolled(double x, double y, double delta) {
        if (this.tab == 1 && !this.showInventorySelector && this.pending == null && this.uiMx >= 380 && this.uiMx <= 620 && this.uiMy >= 156 && this.uiMy <= 218) {
            int max = Math.max(0, this.addedCommands.size() - 4);
            this.commandScroll = Math.max(0, Math.min(max, this.commandScroll + (delta < 0.0 ? 1 : -1)));
            return true;
        }
        return super.mouseScrolled(x, y, delta);
    }

    public void tick() {
        super.tick();
    }

    private float scale() {
        return Math.max(0.25f, Math.min((float)this.width / 640.0f, (float)this.height / 360.0f));
    }

    private float ox(float s) {
        return ((float)this.width - 640.0f * s) / 2.0f;
    }

    private float oy(float s) {
        return ((float)this.height - 360.0f * s) / 2.0f;
    }

    private int vx(double x) {
        float s = this.scale();
        return (int)((x - (double)this.ox(s)) / (double)s);
    }

    private int vy(double y) {
        float s = this.scale();
        return (int)((y - (double)this.oy(s)) / (double)s);
    }

    private static boolean hit(int x, int y, int bx, int by, int w, int h) {
        return x >= bx && x < bx + w && y >= by && y < by + h;
    }

    public void updatePurchases(List<ECoinShopModels.PurchaseSummary> purchases, int page, int totalPages) {
        this.adminPurchasesList.clear();
        this.adminPurchasesList.addAll(purchases);
        this.adminPurchasesPage = page;
        this.adminPurchasesTotalPages = totalPages;
    }

    private static enum Pending {
        ARCHIVE,
        RESTOCK,
        DELETE_CATEGORY,
        REFUND;

    }
}
