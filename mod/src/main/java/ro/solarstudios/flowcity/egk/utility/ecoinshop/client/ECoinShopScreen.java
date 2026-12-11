package ro.solarstudios.flowcity.egk.utility.ecoinshop.client;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.ECoinShopModels;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.client.RenderUtils;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.network.C2S_ClaimECoinPurchase;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.network.C2S_PurchaseECoinProduct;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.network.C2S_RequestECoinSnapshot;
import ro.solarstudios.flowcity.egk.net.EgkNet;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;

public final class ECoinShopScreen
extends Screen {
    private final Map<String, Entity> vehicleEntityCache = new HashMap<String, Entity>();
    public static final float VIRTUAL_WIDTH = 640.0f;
    public static final float VIRTUAL_HEIGHT = 360.0f;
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
    private ECoinShopModels.Snapshot snapshot;
    private boolean inventory;
    private long category = -1L;
    private ECoinShopModels.Product modalProduct;
    private boolean topupModal;
    private ECoinShopModels.TopUpPackage pendingLink;
    private EditBox search;
    private String toast = "";
    private int toastColor = -1;
    private long toastUntil;
    private int scroll;
    private String sort = "popular";
    private float slide;
    private long modalStarted;
    private int modalX = 220;
    private int modalY = 130;
    private int modalW = 142;
    private int modalH = 122;
    private List<List<BentoSlot>> bentoPagesCache;
    private String lastSearch = "";
    private long lastCategory = -999L;
    private String lastSort = "";
    private long lastSnapshotTime = 0L;

    private List<List<BentoSlot>> getBentoPages() {
        String currentSearch;
        String string = currentSearch = this.search == null ? "" : this.search.getValue();
        if (this.bentoPagesCache == null || !currentSearch.equals(this.lastSearch) || this.category != this.lastCategory || !this.sort.equals(this.lastSort) || this.snapshot.serverTime() != this.lastSnapshotTime) {
            this.lastSearch = currentSearch;
            this.lastCategory = this.category;
            this.lastSort = this.sort;
            this.lastSnapshotTime = this.snapshot.serverTime();
            this.bentoPagesCache = ECoinShopScreen.bentoPages(this.filtered());
        }
        return this.bentoPagesCache;
    }

    public ECoinShopScreen(ECoinShopModels.Snapshot snapshot) {
        super((Component)Component.literal((String)"E-Coin Shop"));
        this.snapshot = snapshot;
    }

    public void update(ECoinShopModels.Snapshot value) {
        this.snapshot = value;
        this.scroll = 0;
    }

    protected void init() {
        String sText = this.search != null ? this.search.getValue() : "";
        this.clearWidgets();
        float s = this.scale();
        float ox = this.originX(s);
        float oy = this.originY(s);
        if (!this.inventory) {
            this.search = new EditBox(this.font, (int)(ox + 262.0f * s), (int)(oy + 53.0f * s), Math.max(20, (int)(94.0f * s)), Math.max(8, (int)(10.0f * s)), (Component)Component.literal((String)"Search"));
            this.search.setMaxLength(25);
            this.search.setBordered(false);
            this.search.setTextColor(-406669);
            this.search.setResponder(value -> {
                this.scroll = 0;
            });
            this.search.setValue(sText);
            this.addRenderableWidget(this.search);
        }
    }

    private void rebuild() {
        String value = this.search == null ? "" : this.search.getValue();
        this.init();
        if (this.search != null) {
            this.search.setValue(value);
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        g.fill(0, 0, this.width, this.height, -100203003);
        float s = this.scale();
        float ox = this.originX(s);
        float oy = this.originY(s);
        int mx = (int)(((float)mouseX - ox) / s);
        int my = (int)(((float)mouseY - oy) / s);
        this.slide = Math.abs(this.slide) > 0.5f ? (this.slide *= 0.72f) : 0.0f;
        boolean overlay = this.modalProduct != null || this.topupModal || this.pendingLink != null;
        g.pose().pushPose();
        try {
            g.pose().translate(ox, oy, 0.0f);
            g.pose().scale(s, s, 1.0f);
            this.drawFrame(g, overlay ? -9999 : mx, overlay ? -9999 : my);
            if (overlay) {
                g.pose().pushPose();
                g.pose().translate(0.0f, 0.0f, 500.0f);
                RenderSystem.disableDepthTest();
                if (this.modalProduct != null) {
                    this.drawProductModal(g, mx, my);
                }
                if (this.topupModal) {
                    this.drawTopups(g, mx, my);
                }
                if (this.pendingLink != null) {
                    this.drawLinkConfirm(g);
                }
                RenderSystem.enableDepthTest();
                g.pose().popPose();
            }
        }
        finally {
            g.pose().popPose();
        }
        super.render(g, mouseX, mouseY, partial);
    }

    private void drawFrame(GuiGraphics g, int mx, int my) {
        RenderUtils.drawGlassPanel(g, 2, 2, 636, 356, -267580662, -12899552);
        this.drawHeader(g, mx, my);
        this.drawSidebar(g, mx, my);
        if (this.inventory) {
            this.drawInventory(g, mx, my);
        } else {
            this.drawCatalog(g, mx, my);
        }
        if (System.currentTimeMillis() < this.toastUntil) {
            RenderUtils.drawGlassPanel(g, 420, 306, 200, 44, -267580662, this.toastColor);
            g.drawString(this.font, this.toastColor == -495247 ? "Eroare" : "E-Coin Shop", 430, 312, this.toastColor, true);
            RenderUtils.drawScaledString(g, this.font, RenderUtils.trimToWidth(this.font, this.toast, 285), 430, 326, -1, 0.65f, false);
        }
    }

    private void drawHeader(GuiGraphics g, int mx, int my) {
        RenderUtils.drawGlassPanel(g, 6, 6, 628, 32, -585755887, -12899552);
        RenderUtils.drawGlassPanel(g, 10, 10, 20, 20, -883432, -406669);
        RenderUtils.drawCenteredScaledString(g, this.font, "\u00a7lEC", 20, 15, -1, 0.85f);
        g.drawString(this.font, "\u00a7lE-COINS SHOP", 36, 16, -1, true);
        String wallet = String.format(Locale.ROOT, "%,d EC", this.snapshot.balance());
        int walletW = Math.max(48, Math.round((float)this.font.width(wallet) * 0.75f) + 14);
        int walletX = 602 - walletW;
        RenderUtils.drawGlassPanel(g, walletX, 10, walletW, 18, -586347766, -12899552);
        RenderUtils.drawCenteredScaledString(g, this.font, wallet, walletX + walletW / 2, 15, -406669, 0.75f);
        int plusX = walletX - 20;
        boolean plus = ECoinShopScreen.hit(mx, my, plusX, 12, 16, 14);
        RenderUtils.drawGlassPanel(g, plusX, 12 - (plus ? 1 : 0), 16, 14, plus ? -25029 : -883432, -406669);
        RenderUtils.drawCenteredScaledString(g, this.font, "+", plusX + 8, 15 - (plus ? 1 : 0), -1, 0.9f);
        String name = this.minecraft != null && this.minecraft.player != null ? this.minecraft.player.getScoreboardName() : "Jucator";
        int nameW = Math.max(48, Math.round((float)this.font.width(name) * 0.75f) + 14);
        int nameX = plusX - 4 - nameW;
        RenderUtils.drawGlassPanel(g, nameX, 10, nameW, 18, -586347766, -12899552);
        RenderUtils.drawCenteredScaledString(g, this.font, name, nameX + nameW / 2, 15, -1, 0.75f);
        int badgeX = nameX - 22;
        RenderUtils.drawGlassPanel(g, badgeX, 10, 18, 18, -883432, -406669);
        RenderUtils.drawCenteredScaledString(g, this.font, (String)(this.snapshot.playerId() < 0 ? "#--" : "#" + this.snapshot.playerId()), badgeX + 9, 15, -1, 0.75f);
        boolean close = ECoinShopScreen.hit(mx, my, 606, 10, 22, 18);
        RenderUtils.drawGlassPanel(g, 606, 10 - (close ? 1 : 0), 22, 18, close ? -2349530 : -585755887, close ? -1096636 : -12899552);
        RenderUtils.drawCloseCross(g, 617, 19 - (close ? 1 : 0), 6, close ? -1 : -406669);
    }

    private void drawSidebar(GuiGraphics g, int mx, int my) {
        RenderUtils.drawGlassPanel(g, 464, 42, 170, 312, -585755887, -12899552);
        RenderUtils.drawScaledString(g, this.font, "CATEGORII MAGAZIN", 472, 48, -883432, 0.7f, false);
        int y = 60;
        this.drawNav(g, mx, my, "Recomandate", -1L, y, this.count(-1L));
        y += 18;
        for (ECoinShopModels.Category c : this.snapshot.categories()) {
            this.drawNav(g, mx, my, c.name(), c.id(), y, this.count(c.id()));
            y += 18;
        }
        RenderUtils.drawScaledString(g, this.font, "PIATA JUCATORILOR", 472, y += 4, -883432, 0.7f, false);
        boolean hover = ECoinShopScreen.hit(mx, my, 468, y += 12, 160, 16);
        RenderUtils.drawGlassPanel(g, 468, y - (hover ? 1 : 0), 160, 16, this.inventory ? 1626506520 : (hover ? 821200152 : 537725706), this.inventory ? -883432 : 0x20FFFFFF);
        g.drawString(this.font, "Inventar Personal", 474, y + 4 - (hover ? 1 : 0), this.inventory ? -406669 : -2698287, false);
        RenderUtils.drawRightAlignedBadge(g, this.font, Integer.toString(this.snapshot.inventory().size()), 624, y + 2, 1089635608, -406669, -406669, 0.6f);
        RenderUtils.drawGlassPanel(g, 468, 276, 162, 74, -584771824, -883432);
        RenderUtils.drawGlassPanel(g, 474, 280, 62, 10, -883432, -406669);
        RenderUtils.drawCenteredScaledString(g, this.font, "OFERTA SPECIALA", 505, 282, -1, 0.65f);
        g.drawString(this.font, "Pachete E-Coins", 474, 293, -1, false);
        RenderUtils.drawScaledString(g, this.font, "Cumpara securizat pe site", 474, 304, -406669, 0.65f, false);
        boolean top = ECoinShopScreen.hit(mx, my, 474, 320, 150, 22);
        RenderUtils.drawGlassPanel(g, 474, 320 - (top ? 1 : 0), 150, 22, top ? -25029 : -883432, -406669);
        RenderUtils.drawCenteredString(g, this.font, "Reincarcare Rapida", 549, 327 - (top ? 1 : 0), -1);
    }

    private void drawNav(GuiGraphics g, int mx, int my, String label, long id, int y, int count) {
        boolean selected = !this.inventory && this.category == id;
        boolean hover = ECoinShopScreen.hit(mx, my, 468, y, 160, 16);
        RenderUtils.drawGlassPanel(g, 468, y - (hover ? 1 : 0), 160, 16, selected ? 1626506520 : (hover ? 821200152 : 537725706), selected ? -883432 : (hover ? -2131589864 : 0x20FFFFFF));
        g.drawString(this.font, RenderUtils.trimToWidth(this.font, label, 128), 474, y + 4 - (hover ? 1 : 0), selected ? -406669 : -2698287, false);
        RenderUtils.drawScaledString(g, this.font, Integer.toString(count), 614, y + 5 - (hover ? 1 : 0), -5725538, 0.65f, false);
    }

    private void drawCatalog(GuiGraphics g, int mx, int my) {
        boolean sh;
        String title = this.category < 0L ? "Recomandate" : this.snapshot.categories().stream().filter(c -> c.id() == this.category).map(ECoinShopModels.Category::name).findFirst().orElse("Magazin");
        g.drawString(this.font, title, 12, 48, -1, true);
        RenderUtils.drawScaledString(g, this.font, "Exploreaza selectia oficiala de obiecte si servicii E-Shop.", 12, 58, -5725538, 0.65f, false);
        RenderUtils.drawGlassPanel(g, 258, 48, 102, 16, -586347766, -12899552);
        if (this.search != null && this.search.getValue().isEmpty() && !this.search.isFocused()) {
            RenderUtils.drawScaledString(g, this.font, "Cautare...", 262, 53, 1890099870, 0.7f, false);
        }
        RenderUtils.drawGlassPanel(g, 368, 48 - ((sh = ECoinShopScreen.hit(mx, my, 368, 48, 84, 16)) ? 1 : 0), 84, 16, sh ? 1626506520 : -586347766, sh ? -883432 : -12899552);
        String sl = this.sort.equals("popular") ? "Sort: Popular" : (this.sort.equals("price-asc") ? "Sort: Pret ^" : "Sort: Pret v");
        RenderUtils.drawCenteredScaledString(g, this.font, sl, 410, 53 - (sh ? 1 : 0), -406669, 0.75f);
        List<List<BentoSlot>> pages = this.getBentoPages();
        if (pages.isEmpty()) {
            RenderUtils.drawCenteredString(g, this.font, "Nu am gasit niciun produs in aceasta categorie.", 230, 180, -5725538);
            return;
        }
        this.scroll = Math.min(this.scroll, pages.size() - 1);
        this.renderBento(g, mx, my, pages.get(this.scroll), Math.round(this.slide));
        if (pages.size() > 1) {
            boolean prev = ECoinShopScreen.hit(mx, my, 160, 328, 24, 20);
            boolean next = ECoinShopScreen.hit(mx, my, 276, 328, 24, 20);
            RenderUtils.drawGlassPanel(g, 160, 330 - (prev ? 1 : 0), 24, 18, this.scroll > 0 ? (prev ? -25029 : -883432) : 1075583255, this.scroll > 0 ? -406669 : 0x40FFFFFF);
            RenderUtils.drawCenteredString(g, this.font, "<", 172, 335 - (prev ? 1 : 0), this.scroll > 0 ? -1 : -2136431970);
            RenderUtils.drawGlassPanel(g, 188, 330, 84, 18, -586347766, -12899552);
            RenderUtils.drawCenteredScaledString(g, this.font, "Pagina " + (this.scroll + 1) + " / " + pages.size(), 230, 335, -406669, 0.75f);
            RenderUtils.drawGlassPanel(g, 276, 330 - (next ? 1 : 0), 24, 18, this.scroll < pages.size() - 1 ? (next ? -25029 : -883432) : 1075583255, this.scroll < pages.size() - 1 ? -406669 : 0x40FFFFFF);
            RenderUtils.drawCenteredString(g, this.font, ">", 288, 335 - (next ? 1 : 0), this.scroll < pages.size() - 1 ? -1 : -2136431970);
        }
    }

    private void renderBento(GuiGraphics g, int mx, int my, List<BentoSlot> slots, int offset) {
        for (BentoSlot s : slots) {
            ECoinShopModels.Product p = s.product();
            int x = s.x() + offset;
            int y = s.y();
            int w = s.width();
            int h = s.height();
            boolean hover = ECoinShopScreen.hit(mx, my, s.x(), s.y(), w, h);
            boolean disabled = !p.available(this.snapshot.serverTime()) || !p.inStock() || p.vehicleType() != null && this.snapshot.garageFull();
            int ry = y - (hover ? 1 : 0);
            RenderUtils.drawGlassPanel(g, x, ry, w, h, -300543215, hover ? -883432 : -13884643);
            if (p.bentoSize() == ECoinShopModels.BentoSize.HERO) {
                RenderUtils.drawGlassPanel(g, x + 10, ry + 24, w - 20, 110, -586347766, 1089635608);
                if (p.vehicleType() != null) {
                    this.renderVehicle3D(g, p, x, ry);
                } else {
                    this.renderIcon(g, p, x + w / 2, ry + 79, 2.2f);
                }
                RenderUtils.drawGlassPanel(g, x + 12, ry + 8, 80, 12, -883432, -406669);
                RenderUtils.drawCenteredScaledString(g, this.font, "FEATURED HERO", x + 52, ry + 10, -1, 0.65f);
                this.badge(g, p, x + w - 12, ry + 8);
                g.drawString(this.font, RenderUtils.trimToWidth(this.font, p.name(), w - 24), x + 12, ry + 140, -1, true);
                RenderUtils.drawWrappedScaledString(g, this.font, p.description(), x + 12, ry + 154, w - 24, 4, -5725538, 0.7f, false);
                g.drawString(this.font, String.format(Locale.ROOT, "%,d EC", p.price()), x + 12, ry + 214, -406669, true);
            } else if (p.bentoSize() == ECoinShopModels.BentoSize.MEDIUM) {
                RenderUtils.drawGlassPanel(g, x + 6, ry + 6, 110, 110, -586347766, 1089635608);
                if (p.vehicleType() != null) {
                    this.renderVehicle3D(g, p, x, ry);
                } else {
                    this.renderIcon(g, p, x + 61, ry + 61, 1.8f);
                }
                this.badge(g, p, x + w - 8, ry + 8);
                g.drawString(this.font, RenderUtils.trimToWidth(this.font, p.name(), 150), x + 124, ry + 10, -1, false);
                RenderUtils.drawWrappedScaledString(g, this.font, p.description(), x + 124, ry + 24, 155, 3, -5725538, 0.65f, false);
                g.drawString(this.font, String.format(Locale.ROOT, "%,d EC", p.price()), x + 124, ry + 96, -406669, true);
            } else if (p.bentoSize() == ECoinShopModels.BentoSize.TALL) {
                RenderUtils.drawGlassPanel(g, x + 6, ry + 6, w - 12, 88, -586347766, 1089635608);
                if (p.vehicleType() != null) {
                    this.renderVehicle3D(g, p, x, ry);
                } else {
                    this.renderIcon(g, p, x + w / 2, ry + 50, 1.8f);
                }
                this.badge(g, p, x + w - 8, ry + 8);
                g.drawString(this.font, RenderUtils.trimToWidth(this.font, p.name(), w - 16), x + 8, ry + 102, -1, true);
                RenderUtils.drawWrappedScaledString(g, this.font, p.description(), x + 8, ry + 116, w - 16, 5, -5725538, 0.65f, false);
                g.drawString(this.font, String.format(Locale.ROOT, "%,d EC", p.price()), x + 8, ry + 218, -406669, true);
            } else {
                RenderUtils.drawGlassPanel(g, x + 6, ry + 6, w - 12, 44, -586347766, 1089635608);
                if (p.vehicleType() != null) {
                    this.renderVehicle3D(g, p, x, ry);
                } else {
                    this.renderIcon(g, p, x + w / 2, ry + 28, 1.3f);
                }
                this.badge(g, p, x + w - 10, ry + 8);
                g.drawString(this.font, RenderUtils.trimToWidth(this.font, p.name(), w - 12), x + 8, ry + 54, -1, false);
                RenderUtils.drawWrappedScaledString(g, this.font, p.description(), x + 8, ry + 65, w - 14, 3, -5725538, 0.65f, false);
                g.drawString(this.font, String.format(Locale.ROOT, "%,d EC", p.price()), x + 8, ry + 102, -406669, true);
            }
            int bx = x + s.buyX() - s.x();
            int by = ry + s.buyY() - s.y();
            boolean bh = ECoinShopScreen.hit(mx, my, s.buyX(), s.buyY(), s.buyWidth(), s.buyHeight());
            RenderUtils.drawGlassPanel(g, bx, by - (bh ? 1 : 0), s.buyWidth(), s.buyHeight(), disabled ? -13029848 : (bh ? -25029 : -883432), disabled ? -10069422 : -406669);
            RenderUtils.drawCenteredScaledString(g, this.font, disabled ? "Indisp." : "Cumpara", bx + s.buyWidth() / 2, by + (s.buyHeight() >= 22 ? 7 : 4) - (bh ? 1 : 0), disabled ? -7569032 : -1, s.buyHeight() >= 22 ? 0.8f : 0.75f);
        }
    }

    private Entity getVehicleEntity(ECoinShopModels.Product p) {
        if (p.vehicleType() == null) {
            return null;
        }
        return this.vehicleEntityCache.computeIfAbsent(String.valueOf(p.id()), idStr -> {
            try {
                EntityType type = (EntityType)ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation(p.vehicleType()));
                if (type == null) {
                    return null;
                }
                Entity entity = type.create((Level)Minecraft.getInstance().level);
                if (entity != null && p.vehicleNbt() != null) {
                    entity.load(p.vehicleNbt());
                }
                return entity;
            }
            catch (Exception e) {
                return null;
            }
        });
    }

    private void renderVehicle3D(GuiGraphics g, ECoinShopModels.Product p, int cardX, int cardY) {
        if (p.vehicleType() == null) {
            return;
        }
        Entity entity = this.getVehicleEntity(p);
        if (entity == null) {
            return;
        }
        int x = 0;
        int y = 0;
        int scale = 15;
        switch (p.bentoSize()) {
            case STANDARD: {
                scale = 13;
                break;
            }
            case MEDIUM: {
                scale = 29;
                break;
            }
            case TALL: {
                scale = 23;
                break;
            }
            case HERO: {
                scale = 36;
            }
        }
        if (entity.getBbWidth() > 1.5f) {
            scale = (int)((float)scale * 0.7f);
        }
        float entityHeight = entity.getBbHeight() * (float)scale;
        switch (p.bentoSize()) {
            case STANDARD: {
                x = cardX + 71;
                y = cardY + 28 + (int)(entityHeight * 0.45f);
                break;
            }
            case MEDIUM: {
                x = cardX + 61;
                y = cardY + 61 + (int)(entityHeight * 0.45f);
                break;
            }
            case TALL: {
                x = cardX + 71;
                y = cardY + 50 + (int)(entityHeight * 0.45f);
                break;
            }
            case HERO: {
                x = cardX + 145;
                y = cardY + 79 + (int)(entityHeight * 0.45f);
            }
        }
        g.pose().pushPose();
        Quaternionf q1 = new Quaternionf();
        Quaternionf q2 = new Quaternionf();
        q1.identity().rotateZ((float)Math.PI);
        float yaw = 2.5743606f;
        q2.identity().rotateX(-0.2617994f).rotateY(yaw);
        q1.mul((Quaternionfc)q2);
        RenderUtils.renderEntity(g, x, y, scale, q1, entity);
        g.pose().popPose();
    }

    private void renderIcon(GuiGraphics g, ECoinShopModels.Product p, int x, int y, float scale) {
        g.pose().pushPose();
        g.pose().translate((float)x, (float)y, 0.0f);
        g.pose().scale(scale, scale, scale);
        g.renderItem(new ItemStack((ItemLike)this.item(p.icon())), -8, -8);
        g.pose().popPose();
    }

    private void badge(GuiGraphics g, ECoinShopModels.Product p, int right, int y) {
        RenderUtils.drawRightAlignedBadge(g, this.font, this.stock(p), right, y, -586347766, -406669, 1626506520, 0.58f);
    }

    private void drawInventory(GuiGraphics g, int mx, int my) {
        g.drawString(this.font, "Inventar Personal", 12, 48, -1, true);
        RenderUtils.drawScaledString(g, this.font, "Obiectele achizitionate din magazin gata de activare.", 12, 58, -5725538, 0.65f, false);
        if (this.snapshot.inventory().isEmpty()) {
            RenderUtils.drawCenteredString(g, this.font, "Inventarul tau este momentan gol.", 230, 180, -5725538);
            return;
        }
        int y = 74 - this.scroll * 38;
        for (ECoinShopModels.PurchaseSummary p : this.snapshot.inventory()) {
            if (y > 45 && y < 326) {
                boolean pending;
                boolean hover = ECoinShopScreen.hit(mx, my, 10, y, 442, 32);
                RenderUtils.drawGlassPanel(g, 10, y - (hover ? 1 : 0), 442, 32, -300543215, hover ? -883432 : -13884643);
                g.drawString(this.font, RenderUtils.trimToWidth(this.font, p.productName(), 220), 18, y + 6 - (hover ? 1 : 0), -1, false);
                RenderUtils.drawScaledString(g, this.font, p.state().name(), 250, y + 8 - (hover ? 1 : 0), this.stateColor(p.state()), 0.65f, false);
                boolean bl = pending = p.items().stream().anyMatch(r -> r.state() == ECoinShopModels.RewardState.PENDING) || p.commands().stream().anyMatch(r -> r.state() == ECoinShopModels.RewardState.PENDING);
                if (pending) {
                    boolean ah = ECoinShopScreen.hit(mx, my, 365, y + 6, 79, 20);
                    RenderUtils.drawGlassPanel(g, 365, y + 6 - (ah ? 1 : 0), 79, 20, ah ? -25029 : -883432, -406669);
                    RenderUtils.drawCenteredScaledString(g, this.font, "Activeaza", 404, y + 12 - (ah ? 1 : 0), -1, 0.75f);
                }
            }
            y += 38;
        }
    }

    private void drawProductModal(GuiGraphics g, int mx, int my) {
        g.fill(0, 0, 640, 360, -1610612736);
        int x = 140;
        int y = 40;
        int w = 360;
        int h = 280;
        RenderUtils.drawGlassPanel(g, x, y, w, h, -267120626, -883432);
        RenderUtils.drawGlassPanel(g, 154, 46, 18, 18, -883432, -406669);
        RenderUtils.drawCenteredScaledString(g, this.font, "\u00a7l!", 163, 51, -1, 0.75f);
        g.drawString(this.font, "\u00a7lCONFIRMARE ACHIZITIE", 178, 51, -1, true);
        boolean close = ECoinShopScreen.hit(mx, my, 466, 42, 22, 22);
        RenderUtils.drawGlassPanel(g, 466, 46 - (close ? 1 : 0), 22, 18, close ? -2349530 : -585755887, close ? -1096636 : -12899552);
        RenderUtils.drawCloseCross(g, 477, 55 - (close ? 1 : 0), 6, close ? -1 : -5725538);
        RenderUtils.drawGlassPanel(g, 220, 86, 200, 115, -2145905904, -1863154408);
        if (this.modalProduct.vehicleType() != null) {
            Entity entity = this.getVehicleEntity(this.modalProduct);
            if (entity != null) {
                int scale = 32;
                if (entity.getBbWidth() > 1.5f) {
                    scale = (int)((float)scale * 0.7f);
                }
                float entityHeight = entity.getBbHeight() * (float)scale;
                int vehicleY = 143 + (int)(entityHeight * 0.45f);
                g.pose().pushPose();
                Quaternionf q1 = new Quaternionf();
                Quaternionf q2 = new Quaternionf();
                q1.identity().rotateZ((float)Math.PI);
                float yaw = 2.5743606f;
                q2.identity().rotateX(-0.2617994f).rotateY(yaw);
                q1.mul((Quaternionfc)q2);
                RenderUtils.renderEntity(g, 320, vehicleY, scale, q1, entity);
                g.pose().popPose();
            }
        } else {
            this.renderIcon(g, this.modalProduct, 320, 143, 3.5f);
        }
        g.fill(160, 207, 480, 208, 1626506520);
        RenderUtils.drawCenteredString(g, this.font, this.modalProduct.name(), 320, 212, -1);
        RenderUtils.drawCenteredScaledString(g, this.font, String.format(Locale.ROOT, "Pret: %,d EC", this.modalProduct.price()), 320, 224, -883432, 0.85f);
        g.fill(160, 236, 480, 237, 1626506520);
        RenderUtils.drawCenteredWrappedScaledString(g, this.font, this.modalProduct.description(), 320, 242, 310, 3, -5725538, 0.7f, false);
        boolean cancel = ECoinShopScreen.hit(mx, my, 170, 292, 135, 22);
        boolean confirm = ECoinShopScreen.hit(mx, my, 335, 292, 135, 22);
        RenderUtils.drawGlassPanel(g, 170, 294 - (cancel ? 1 : 0), 135, 18, cancel ? -12304324 : -585361129, -12899552);
        RenderUtils.drawCenteredScaledString(g, this.font, "Anulare", 237, 299 - (cancel ? 1 : 0), -1, 0.8f);
        RenderUtils.drawGlassPanel(g, 335, 294 - (confirm ? 1 : 0), 135, 18, confirm ? -25029 : -883432, -406669);
        RenderUtils.drawCenteredScaledString(g, this.font, "Confirma Achizitia", 402, 299 - (confirm ? 1 : 0), -1, 0.8f);
    }

    private void drawTopups(GuiGraphics g, int mx, int my) {
        g.fill(0, 0, 640, 360, -1442840576);
        RenderUtils.drawGlassPanel(g, 120, 45, 400, 265, -15922422, -883432);
        g.drawString(this.font, "Reincarcare Puncte E-Coins", 132, 57, -1, true);
        RenderUtils.drawScaledString(g, this.font, "Alege un pachet; plata se proceseaza pe site.", 132, 69, -5725538, 0.65f, false);
        if (this.snapshot.topUps().isEmpty()) {
            RenderUtils.drawCenteredString(g, this.font, "Nu exista pachete active.", 320, 180, -406669);
        }
        int total = Math.min(3, this.snapshot.topUps().size());
        for (int i = 0; i < total; ++i) {
            int y;
            int x;
            int h;
            int w;
            ECoinShopModels.TopUpPackage p = this.snapshot.topUps().get(i);
            if (total == 1) {
                w = 130;
                h = 140;
                x = 255;
                y = 125;
            } else if (total == 2) {
                w = 120;
                h = 135;
                x = i == 0 ? 190 : 330;
                y = 128;
            } else {
                w = i == 1 ? 130 : 110;
                int n = h = i == 1 ? 140 : 130;
                x = i == 0 ? 135 : (i == 1 ? 255 : 395);
                y = i == 1 ? 125 : 130;
            }
            boolean hover = ECoinShopScreen.hit(mx, my, x, y, w, h);
            double speed = hover ? 120.0 : 300.0;
            double amp = hover ? 5.0 : 3.0;
            double floatOffset = Math.sin((double)(System.currentTimeMillis() + (long)i * 500L) / speed) * amp;
            int drawY = (int)((double)y + floatOffset) - (hover ? 5 : 0);
            int cCol = RenderUtils.parseHexColor(p.color(), -883432);
            int r = cCol >> 16 & 0xFF;
            int gc = cCol >> 8 & 0xFF;
            int bc = cCol & 0xFF;
            int glowAlpha = (int)((0.15f + 0.15f * (float)Math.sin((double)(System.currentTimeMillis() + (long)i * 400L) / 200.0)) * 255.0f);
            int glowColor = glowAlpha << 24 | r << 16 | gc << 8 | bc;
            RenderUtils.drawGlassPanel(g, x - 6, drawY - 6, w + 12, h + 12, glowColor, glowColor);
            if (hover) {
                for (int rRing = 1; rRing <= 3; ++rRing) {
                    int ringAlpha = (int)(0.3f / (float)rRing * 255.0f);
                    int ringColor = ringAlpha << 24 | r << 16 | gc << 8 | bc;
                    g.renderOutline(x - rRing, drawY - rRing, w + rRing * 2, h + rRing * 2, ringColor);
                }
            }
            int borderCol = hover ? -25029 : 0xFF000000 | r << 16 | gc << 8 | bc;
            int bgCol = 0xDD000000 | (int)((float)r * (hover ? 0.35f : 0.15f)) << 16 | (int)((float)gc * (hover ? 0.35f : 0.15f)) << 8 | (int)((float)bc * (hover ? 0.35f : 0.15f));
            RenderUtils.drawGlassPanel(g, x, drawY, w, h, bgCol, borderCol);
            if (p.featured()) {
                RenderUtils.drawGlassPanel(g, x + (w - 90) / 2, drawY - 5, 90, 10, borderCol, cCol);
                RenderUtils.drawCenteredScaledString(g, this.font, "POPULAR", x + w / 2, drawY - 3, -1, 0.65f);
            }
            RenderUtils.drawCenteredScaledString(g, this.font, p.name(), x + w / 2, drawY + 14, -406669, 0.7f);
            RenderUtils.drawCenteredString(g, this.font, String.format(Locale.ROOT, "%,d EC", p.coins() + p.bonus()), x + w / 2, drawY + 33, -1);
            RenderUtils.drawCenteredScaledString(g, this.font, "+" + p.bonus() + " Bonus", x + w / 2, drawY + 51, -13315175, 0.7f);
            RenderUtils.drawCenteredString(g, this.font, p.fiatPrice(), x + w / 2, drawY + h - 29, -406669);
        }
        boolean close = ECoinShopScreen.hit(mx, my, 420, 280, 80, 20);
        RenderUtils.drawGlassPanel(g, 420, 280 - (close ? 1 : 0), 80, 20, close ? -12304324 : -585361129, -12899552);
        RenderUtils.drawCenteredString(g, this.font, "Inchidere", 460, 286 - (close ? 1 : 0), -1);
    }

    private void drawLinkConfirm(GuiGraphics g) {
        g.fill(0, 0, 640, 360, -1157627904);
        g.fill(145, 110, 495, 250, -15922422);
        g.renderOutline(145, 110, 350, 140, -883432);
        g.drawCenteredString(this.font, "DESCHIDE LINK EXTERN?", 320, 128, -883432);
        g.drawCenteredString(this.font, this.font.plainSubstrByWidth(this.pendingLink.httpsUrl(), 300), 320, 155, -406669);
        g.drawCenteredString(this.font, "Site-ul proceseaza plata; jocul nu acorda monede local.", 320, 178, -1);
        g.fill(175, 210, 295, 234, -13029848);
        g.drawCenteredString(this.font, "Anuleaza", 235, 218, -1);
        g.fill(345, 210, 465, 234, -9815787);
        g.drawCenteredString(this.font, "Deschide", 405, 218, -1);
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        block29: {
            int my;
            int mx;
            block28: {
                mx = this.vx(mouseX);
                my = this.vy(mouseY);
                if (this.pendingLink != null) {
                    if (ECoinShopScreen.hit(mx, my, 175, 210, 120, 24)) {
                        this.pendingLink = null;
                    } else if (ECoinShopScreen.hit(mx, my, 345, 210, 120, 24)) {
                        Util.getPlatform().openUri(this.pendingLink.httpsUrl());
                        this.pendingLink = null;
                        this.topupModal = false;
                    }
                    return true;
                }
                if (this.modalProduct != null) {
                    if (ECoinShopScreen.hit(mx, my, 466, 42, 22, 22) || ECoinShopScreen.hit(mx, my, 170, 292, 135, 22)) {
                        this.modalProduct = null;
                    } else if (ECoinShopScreen.hit(mx, my, 335, 292, 135, 22)) {
                        this.confirmPurchase();
                    }
                    return true;
                }
                if (this.topupModal) {
                    if (ECoinShopScreen.hit(mx, my, 420, 280, 80, 20)) {
                        this.topupModal = false;
                        return true;
                    }
                    int total = Math.min(3, this.snapshot.topUps().size());
                    for (int i = 0; i < total; ++i) {
                        int y;
                        int x;
                        int h;
                        int w;
                        if (total == 1) {
                            w = 130;
                            h = 140;
                            x = 255;
                            y = 125;
                        } else if (total == 2) {
                            w = 120;
                            h = 135;
                            x = i == 0 ? 190 : 330;
                            y = 128;
                        } else {
                            w = i == 1 ? 130 : 110;
                            int n = h = i == 1 ? 140 : 130;
                            x = i == 0 ? 135 : (i == 1 ? 255 : 395);
                            int n2 = y = i == 1 ? 125 : 130;
                        }
                        if (!ECoinShopScreen.hit(mx, my, x, y, w, h)) continue;
                        this.pendingLink = this.snapshot.topUps().get(i);
                        this.topupModal = false;
                        return true;
                    }
                    return true;
                }
                if (ECoinShopScreen.hit(mx, my, 606, 10, 22, 18)) {
                    this.onClose();
                    return true;
                }
                String wallet = String.format(Locale.ROOT, "%,d EC", this.snapshot.balance());
                int walletW = Math.max(48, Math.round((float)this.font.width(wallet) * 0.75f) + 14);
                if (ECoinShopScreen.hit(mx, my, 602 - walletW - 20, 12, 16, 14)) {
                    this.topupModal = true;
                    this.sound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.5f);
                    return true;
                }
                int y = 60;
                if (ECoinShopScreen.hit(mx, my, 468, y, 160, 16)) {
                    this.category = -1L;
                    this.inventory = false;
                    this.scroll = 0;
                    this.rebuild();
                    return true;
                }
                y += 18;
                for (ECoinShopModels.Category c : this.snapshot.categories()) {
                    if (ECoinShopScreen.hit(mx, my, 468, y, 160, 16)) {
                        this.category = c.id();
                        this.inventory = false;
                        this.scroll = 0;
                        this.slide = 180.0f;
                        this.rebuild();
                        return true;
                    }
                    y += 18;
                }
                if (ECoinShopScreen.hit(mx, my, 468, y += 16, 160, 16)) {
                    this.inventory = true;
                    this.scroll = 0;
                    this.rebuild();
                    return true;
                }
                if (ECoinShopScreen.hit(mx, my, 474, 320, 150, 22)) {
                    this.topupModal = true;
                    return true;
                }
                if (!this.inventory) break block28;
                int py = 74 - this.scroll * 38;
                for (ECoinShopModels.PurchaseSummary p : this.snapshot.inventory()) {
                    if (ECoinShopScreen.hit(mx, my, 365, py + 6, 79, 20)) {
                        EgkNet.sendToServer(new C2S_ClaimECoinPurchase(p.id()));
                        return true;
                    }
                    py += 38;
                }
                break block29;
            }
            if (ECoinShopScreen.hit(mx, my, 368, 48, 84, 16)) {
                this.sort = this.sort.equals("popular") ? "price-asc" : (this.sort.equals("price-asc") ? "price-desc" : "popular");
                this.scroll = 0;
                this.slide = 180.0f;
                this.bentoPagesCache = null;
                return true;
            }
            List<List<BentoSlot>> pages = this.getBentoPages();
            if (pages.isEmpty()) break block29;
            this.scroll = Math.min(this.scroll, pages.size() - 1);
            if (ECoinShopScreen.hit(mx, my, 160, 328, 24, 20) && this.scroll > 0) {
                --this.scroll;
                this.slide = -440.0f;
                return true;
            }
            if (ECoinShopScreen.hit(mx, my, 276, 328, 24, 20) && this.scroll < pages.size() - 1) {
                ++this.scroll;
                this.slide = 440.0f;
                return true;
            }
            for (BentoSlot slot : pages.get(this.scroll)) {
                ECoinShopModels.Product p = slot.product();
                if (!ECoinShopScreen.hit(mx, my, slot.buyX(), slot.buyY(), slot.buyWidth(), slot.buyHeight()) || !p.available(this.snapshot.serverTime()) || !p.inStock() || p.vehicleType() != null && this.snapshot.garageFull()) continue;
                this.modalProduct = p;
                this.modalX = slot.x();
                this.modalY = slot.y();
                this.modalW = slot.width();
                this.modalH = slot.height();
                this.modalStarted = System.currentTimeMillis();
                this.sound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.3f);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    public boolean mouseScrolled(double x, double y, double delta) {
        if (this.modalProduct != null || this.topupModal || this.pendingLink != null) {
            return true;
        }
        int max = this.inventory ? Math.max(0, this.snapshot.inventory().size() - 7) : Math.max(0, this.getBentoPages().size() - 1);
        this.scroll = Math.max(0, Math.min(max, this.scroll + (delta < 0.0 ? 1 : -1)));
        return true;
    }

    public boolean keyPressed(int key, int scan, int mods) {
        if (this.modalProduct != null || this.topupModal || this.pendingLink != null) {
            if (key == 256) {
                if (this.pendingLink != null) {
                    this.pendingLink = null;
                } else if (this.modalProduct != null) {
                    this.modalProduct = null;
                } else if (this.topupModal) {
                    this.topupModal = false;
                }
                return true;
            }
            if (key == 257 && this.modalProduct != null) {
                this.confirmPurchase();
                return true;
            }
            return true;
        }
        if (key == 256) {
            this.onClose();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    public void removed() {
        super.removed();
        this.vehicleEntityCache.clear();
    }

    private void confirmPurchase() {
        ECoinShopModels.Product p = this.modalProduct;
        if (p == null) {
            return;
        }
        this.modalProduct = null;
        this.toast = "Se proceseaza achizitia...";
        this.toastColor = -406669;
        this.toastUntil = System.currentTimeMillis() + 5000L;
        EgkNet.sendToServer(new C2S_PurchaseECoinProduct(UUID.randomUUID(), p.id(), p.revision()));
    }

    public void purchaseResult(ECoinShopModels.PurchaseResult r) {
        this.message(r.message(), r.success());
        EgkNet.sendToServer(new C2S_RequestECoinSnapshot(this.snapshot.page(), false));
    }

    public void message(String value, boolean success) {
        this.toast = value;
        this.toastColor = success ? -13315175 : -495247;
        this.toastUntil = System.currentTimeMillis() + 6000L;
    }

    private List<ECoinShopModels.Product> filtered() {
        String q = this.search == null ? "" : this.search.getValue().toLowerCase(Locale.ROOT);
        ArrayList<ECoinShopModels.Product> result = new ArrayList<ECoinShopModels.Product>(this.snapshot.products().stream().filter(p -> this.category < 0L ? p.featured() : p.categoryId() == this.category).filter(p -> q.isBlank() || p.name().toLowerCase(Locale.ROOT).contains(q) || p.description().toLowerCase(Locale.ROOT).contains(q)).toList());
        if (this.sort.equals("price-asc")) {
            result.sort(Comparator.comparingLong(ECoinShopModels.Product::price));
        } else if (this.sort.equals("price-desc")) {
            result.sort(Comparator.comparingLong(ECoinShopModels.Product::price).reversed());
        }
        return result;
    }

    static List<List<BentoSlot>> bentoPages(List<ECoinShopModels.Product> products) {
        ArrayList pages = new ArrayList();
        boolean[][] occupied = new boolean[2][3];
        ArrayList<BentoSlot> page = new ArrayList<BentoSlot>();
        for (ECoinShopModels.Product product : products) {
            int rows;
            int columns = ECoinShopScreen.columns(product.bentoSize());
            int[] position = ECoinShopScreen.findSpace(occupied, columns, rows = ECoinShopScreen.rows(product.bentoSize()));
            if (position == null) {
                if (!page.isEmpty()) {
                    pages.add(List.copyOf(page));
                }
                page = new ArrayList();
                occupied = new boolean[2][3];
                position = ECoinShopScreen.findSpace(occupied, columns, rows);
            }
            if (position == null) continue;
            ECoinShopScreen.mark(occupied, position[0], position[1], columns, rows);
            int x = 10 + position[0] * 148;
            int y = 72 + position[1] * 126;
            int w = columns * 142 + (columns - 1) * 6;
            int h = rows * 122 + (rows - 1) * 4;
            int bw = columns >= 2 ? (rows >= 2 ? 98 : 66) : 58;
            int bh = rows >= 2 ? 24 : 16;
            page.add(new BentoSlot(product, x, y, w, h, x + w - bw - 6, y + h - bh - 6, bw, bh));
        }
        if (!page.isEmpty()) {
            pages.add(List.copyOf(page));
        }
        return List.copyOf(pages);
    }

    private static int[] findSpace(boolean[][] occupied, int width, int height) {
        for (int row = 0; row <= 2 - height; ++row) {
            for (int column = 0; column <= 3 - width; ++column) {
                boolean free = true;
                block2: for (int y = row; y < row + height && free; ++y) {
                    for (int x = column; x < column + width; ++x) {
                        if (!occupied[y][x]) continue;
                        free = false;
                        continue block2;
                    }
                }
                if (!free) continue;
                return new int[]{column, row};
            }
        }
        return null;
    }

    private static void mark(boolean[][] occupied, int column, int row, int width, int height) {
        for (int y = row; y < row + height; ++y) {
            for (int x = column; x < column + width; ++x) {
                occupied[y][x] = true;
            }
        }
    }

    private static int columns(ECoinShopModels.BentoSize size) {
        return size == ECoinShopModels.BentoSize.MEDIUM || size == ECoinShopModels.BentoSize.HERO ? 2 : 1;
    }

    private static int rows(ECoinShopModels.BentoSize size) {
        return size == ECoinShopModels.BentoSize.TALL || size == ECoinShopModels.BentoSize.HERO ? 2 : 1;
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

    private int count(long categoryId) {
        return (int)this.snapshot.products().stream().filter(p -> categoryId < 0L ? p.featured() : p.categoryId() == categoryId).count();
    }

    private String stock(ECoinShopModels.Product p) {
        return p.stockMode() == ECoinShopModels.StockMode.INFINITE ? "Nelimitat" : (p.stock() <= 0L ? "Epuizat" : p.stock() + " buc");
    }

    private void sound(SoundEvent event, float pitch) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.getSoundManager() != null) {
            mc.getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((SoundEvent)event, (float)pitch));
        }
    }

    private Item item(String id) {
        try {
            Item value = (Item)ForgeRegistries.ITEMS.getValue(new ResourceLocation(id));
            return value == null ? Items.EMERALD : value;
        }
        catch (Exception e) {
            return Items.EMERALD;
        }
    }

    private int stateColor(ECoinShopModels.PurchaseState s) {
        return switch (s) {
            case ECoinShopModels.PurchaseState.DONE -> -13315175;
            case ECoinShopModels.PurchaseState.FAILED, ECoinShopModels.PurchaseState.FAILED_REFUNDED -> -495247;
            default -> -406669;
        };
    }

    private float scale() {
        return Math.max(0.25f, Math.min((float)this.width / 640.0f, (float)this.height / 360.0f));
    }

    private float originX(float s) {
        return ((float)this.width - 640.0f * s) / 2.0f;
    }

    private float originY(float s) {
        return ((float)this.height - 360.0f * s) / 2.0f;
    }

    private int vx(double x) {
        float s = this.scale();
        return (int)((x - (double)this.originX(s)) / (double)s);
    }

    private int vy(double y) {
        float s = this.scale();
        return (int)((y - (double)this.originY(s)) / (double)s);
    }

    private static boolean hit(int x, int y, int bx, int by, int w, int h) {
        return x >= bx && x < bx + w && y >= by && y < by + h;
    }

    record BentoSlot(ECoinShopModels.Product product, int x, int y, int width, int height, int buyX, int buyY, int buyWidth, int buyHeight) {
    }
}
