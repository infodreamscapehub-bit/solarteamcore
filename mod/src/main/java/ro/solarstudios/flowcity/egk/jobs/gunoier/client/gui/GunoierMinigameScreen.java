package ro.solarstudios.flowcity.egk.jobs.gunoier.client.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.registries.ForgeRegistries;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.gunoier.network.packet.PacketRequestGunoierAction;
import ro.solarstudios.flowcity.egk.utility.shop.client.RenderUtils;

public class GunoierMinigameScreen
extends Screen {
    public static final float VIRTUAL_WIDTH = 640.0f;
    public static final float VIRTUAL_HEIGHT = 360.0f;
    private int x;
    private int y;
    private final int guiWidth = 380;
    private final int guiHeight = 220;
    private long lastClickTime = 0L;
    private float animTime = 0.0f;
    private int collectedCount = 0;
    private ItemStack activeItemToSort = ItemStack.EMPTY;
    private boolean isDragging = false;
    private int shakeTicks = 0;
    private boolean isTying = false;
    private float tieProgress = 0.0f;
    private float smoothProgress = 0.0f;
    private String toastMessage = null;
    private long toastExpireTime = 0L;
    private String toastType = "success";
    private final List<TextParticle> textParticles = new ArrayList<TextParticle>();
    private final List<PixelParticle> pixelParticles = new ArrayList<PixelParticle>();
    private static final String[] GARBAGE_CANDIDATES = new String[]{"egk:saorma", "egk:felie_pizza", "egk:gogosele", "egk:food_chickenwing", "egk:food_h_red_cooked_fish", "egk:food_b_steamed_stuffed_bun", "egk:food_p_apple", "egk:food_s_sandwich", "egk:food_n_pumpkin_pie", "egk:food_b_popcorn", "egk:food_s_salad", "egk:food_n_steak", "egk:food_k_roast_corn", "egk:food_p_grape", "minecraft:glass_bottle", "minecraft:bucket", "minecraft:bowl", "minecraft:flower_pot", "minecraft:brick", "minecraft:paper", "minecraft:oak_planks", "minecraft:stick", "minecraft:rotten_flesh", "minecraft:bone", "minecraft:poisonous_potato", "minecraft:apple", "minecraft:bread", "minecraft:cookie", "minecraft:carrot", "minecraft:potato", "minecraft:sweet_berries", "minecraft:melon_slice", "minecraft:pumpkin_pie"};

    private static WasteCategory getCategoryFor(Item item) {
        String name = ForgeRegistries.ITEMS.getKey(item).toString();
        if (name.contains("bottle") || name.contains("bucket") || name.contains("pot") || name.contains("brick") || name.contains("iron") || name.contains("copper") || name.contains("gold") || name.contains("coal") || name.contains("charcoal")) {
            return WasteCategory.PLASTIC_METAL;
        }
        if (name.contains("paper") || name.contains("book") || name.contains("planks") || name.contains("stick") || name.contains("sign") || name.contains("chest") || name.contains("sapling") || name.contains("feather") || name.contains("string")) {
            return WasteCategory.HARTIE_CARTON;
        }
        return WasteCategory.MENAJER_BIO;
    }

    private static ItemStack getRegistryItemStack(String key) {
        try {
            ResourceLocation loc = new ResourceLocation(key);
            Item item = (Item)ForgeRegistries.ITEMS.getValue(loc);
            if (item != null && item != Items.AIR) {
                return new ItemStack((ItemLike)item);
            }
        }
        catch (Exception exception) {
            // empty catch block
        }
        return ItemStack.EMPTY;
    }

    public GunoierMinigameScreen() {
        super((Component)Component.literal((String)"Minigame Colectare"));
    }

    protected void init() {
        super.init();
        Objects.requireNonNull(this);
        this.x = (int)((640.0f - 380.0f) / 2.0f);
        Objects.requireNonNull(this);
        this.y = (int)((360.0f - 220.0f) / 2.0f);
        this.collectedCount = 0;
        this.isDragging = false;
        this.shakeTicks = 0;
        this.smoothProgress = 0.0f;
        this.textParticles.clear();
        this.pixelParticles.clear();
        this.generateNewItemToSort();
    }

    private void generateNewItemToSort() {
        ArrayList<ItemStack> pool = new ArrayList<ItemStack>();
        for (String candidate : GARBAGE_CANDIDATES) {
            ItemStack stack = GunoierMinigameScreen.getRegistryItemStack(candidate);
            if (stack.isEmpty()) continue;
            pool.add(stack);
        }
        if (pool.isEmpty()) {
            pool.add(new ItemStack((ItemLike)Items.GLASS_BOTTLE));
            pool.add(new ItemStack((ItemLike)Items.PAPER));
            pool.add(new ItemStack((ItemLike)Items.ROTTEN_FLESH));
        }
        Random rand = new Random();
        this.activeItemToSort = (ItemStack)pool.get(rand.nextInt(pool.size()));
    }

    public void tick() {
        float targetProgress;
        super.tick();
        this.textParticles.removeIf(tp -> {
            tp.tick();
            return tp.age >= tp.maxAge;
        });
        this.pixelParticles.removeIf(pp -> {
            pp.tick();
            return pp.age >= pp.maxAge;
        });
        if (this.shakeTicks > 0) {
            --this.shakeTicks;
        }
        if (this.smoothProgress < (targetProgress = (float)this.collectedCount / 5.0f)) {
            this.smoothProgress = Math.min(targetProgress, this.smoothProgress + 0.015f);
        }
        if (this.isTying) {
            this.tieProgress += 0.016666668f;
            if (this.tieProgress >= 1.0f) {
                this.isTying = false;
                this.tieProgress = 0.0f;
                ModNetwork.sendToServer(new PacketRequestGunoierAction("TIE_BAG"));
                this.onClose();
            }
        }
    }

    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.animTime = (float)(System.currentTimeMillis() % 100000L) / 1000.0f;
        this.renderBackground(g);
        float scale = (float)this.width / 640.0f;
        int mx = (int)((float)mouseX / scale);
        int my = (int)((float)mouseY / scale);
        g.pose().pushPose();
        g.pose().scale(scale, scale, 1.0f);
        this.drawVirtualLayout(g, mx, my, partialTick);
        super.render(g, mx, my, partialTick);
        g.pose().popPose();
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        float scale = (float)this.width / 640.0f;
        double vMouseX = mouseX / (double)scale;
        double vMouseY = mouseY / (double)scale;
        if (this.isTying) {
            return false;
        }
        int closeBtnX = this.x + 380 - 18;
        int closeBtnY = this.y + 8;
        if (vMouseX >= (double)closeBtnX && vMouseX <= (double)(closeBtnX + 12) && vMouseY >= (double)closeBtnY && vMouseY <= (double)(closeBtnY + 12)) {
            this.playLocalSound((Holder<SoundEvent>)SoundEvents.UI_BUTTON_CLICK, 1.0f);
            this.onClose();
            return true;
        }
        int stageX = this.x + 190 - 24;
        int stageY = this.y + 39;
        if (this.collectedCount < 5 && vMouseX >= (double)stageX && vMouseX <= (double)(stageX + 48) && vMouseY >= (double)stageY && vMouseY <= (double)(stageY + 48)) {
            this.isDragging = true;
            this.playLocalSound(SoundEvents.ITEM_PICKUP, 1.0f);
            return true;
        }
        if (this.collectedCount < 5) {
            if (this.checkHover(this.x + 25, this.y + 119, 100, 50, vMouseX, vMouseY)) {
                this.performSort(WasteCategory.PLASTIC_METAL);
                return true;
            }
            if (this.checkHover(this.x + 140, this.y + 119, 100, 50, vMouseX, vMouseY)) {
                this.performSort(WasteCategory.HARTIE_CARTON);
                return true;
            }
            if (this.checkHover(this.x + 255, this.y + 119, 100, 50, vMouseX, vMouseY)) {
                this.performSort(WasteCategory.MENAJER_BIO);
                return true;
            }
        }
        int btnW = 330;
        int btnH = 26;
        int btnX = this.x + 25;
        int btnY = this.y + 180;
        if (vMouseX >= (double)btnX && vMouseX <= (double)(btnX + btnW) && vMouseY >= (double)btnY && vMouseY <= (double)(btnY + btnH)) {
            this.triggerTieBag();
            return true;
        }
        return super.mouseClicked(vMouseX, vMouseY, button);
    }

    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        float scale = (float)this.width / 640.0f;
        double vMouseX = mouseX / (double)scale;
        double vMouseY = mouseY / (double)scale;
        if (this.isTying) {
            return false;
        }
        if (this.isDragging) {
            this.isDragging = false;
            if (this.checkHover(this.x + 25, this.y + 119, 100, 50, vMouseX, vMouseY)) {
                this.performSort(WasteCategory.PLASTIC_METAL);
            } else if (this.checkHover(this.x + 140, this.y + 119, 100, 50, vMouseX, vMouseY)) {
                this.performSort(WasteCategory.HARTIE_CARTON);
            } else if (this.checkHover(this.x + 255, this.y + 119, 100, 50, vMouseX, vMouseY)) {
                this.performSort(WasteCategory.MENAJER_BIO);
            } else {
                this.showToast("Trage deseurile intr-un sac!", "info");
            }
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void triggerRatBite() {
        this.playLocalSound(SoundEvents.FOX_BITE, 0.8f);
        this.playLocalSound(SoundEvents.PLAYER_HURT, 1.0f);
        this.shakeTicks = 30;
        float startX = this.x + 190;
        float startY = this.y + 68;
        for (int i = 0; i < 20; ++i) {
            float angle = (float)(Math.random() * Math.PI * 2.0);
            float speed = 1.0f + (float)Math.random() * 2.5f;
            float vx = (float)Math.cos(angle) * speed;
            float vy = (float)Math.sin(angle) * speed - 0.5f;
            this.pixelParticles.add(new PixelParticle(startX, startY, vx, vy, -7667712, 20));
        }
        this.textParticles.add(new TextParticle("SOBOLAN!", startX, startY - 10.0f, 0.0f, -0.4f, -1096636, 35, true));
        ModNetwork.sendToServer(new PacketRequestGunoierAction("RAT_BITE"));
        this.showToast("SOBOLAN! Ai fost muscat de un sobolan in timp ce sortai!", "warning");
    }

    private void performSort(WasteCategory clickedCategory) {
        if (this.activeItemToSort.isEmpty() || this.collectedCount >= 5) {
            return;
        }
        if (Math.random() < 0.04) {
            this.triggerRatBite();
            return;
        }
        WasteCategory correctCategory = GunoierMinigameScreen.getCategoryFor(this.activeItemToSort.getItem());
        if (clickedCategory == correctCategory) {
            if (correctCategory == WasteCategory.PLASTIC_METAL) {
                this.playLocalSound(SoundEvents.ANVIL_PLACE, 1.3f);
            } else if (correctCategory == WasteCategory.HARTIE_CARTON) {
                this.playLocalSound(SoundEvents.BOOK_PAGE_TURN, 1.4f);
            } else {
                this.playLocalSound(SoundEvents.SLIME_BLOCK_STEP, 1.2f);
            }
            ++this.collectedCount;
            int targetX = this.x + 75;
            if (clickedCategory == WasteCategory.HARTIE_CARTON) {
                targetX = this.x + 190;
            } else if (clickedCategory == WasteCategory.MENAJER_BIO) {
                targetX = this.x + 305;
            }
            this.spawnSuccessParticles(targetX, this.y + 140, clickedCategory.color);
            if (this.collectedCount >= 5) {
                this.activeItemToSort = ItemStack.EMPTY;
                this.playLocalSound(SoundEvents.PLAYER_LEVELUP, 1.0f);
                this.showToast("Sac plin! Apasa [SPACE] pentru a-l lega.", "success");
            } else {
                this.showToast("Sortat corect! (" + this.collectedCount + "/5)", "success");
                this.generateNewItemToSort();
            }
        } else {
            this.playLocalSound((Holder<SoundEvent>)SoundEvents.NOTE_BLOCK_BASS, 1.0f);
            this.spawnFailureParticles();
            this.showToast("Categorie incorecta! Incearca din nou.", "warning");
        }
    }

    private void spawnSuccessParticles(int tx, int ty, int color) {
        float startX = this.x + 190;
        float startY = this.y + 68;
        this.textParticles.add(new TextParticle("+1", startX, startY - 10.0f, 0.0f, -0.6f, -15681151, 30, false));
        for (int i = 0; i < 15; ++i) {
            float angle = (float)(Math.random() * Math.PI * 2.0);
            float speed = 0.5f + (float)Math.random() * 1.5f;
            float vx = (float)Math.cos(angle) * speed;
            float vy = (float)Math.sin(angle) * speed;
            float dx = (float)tx - startX;
            float dy = (float)ty - startY;
            float dist = (float)Math.sqrt(dx * dx + dy * dy);
            if (dist > 0.0f) {
                vx += dx / dist * 1.8f;
                vy += dy / dist * 1.8f;
            }
            this.pixelParticles.add(new PixelParticle(startX, startY, vx, vy, color, 18 + (int)(Math.random() * 8.0)));
        }
    }

    private void spawnFailureParticles() {
        float startX = this.x + 190;
        float startY = this.y + 68;
        this.shakeTicks = 10;
        this.textParticles.add(new TextParticle("GRESIT", startX, startY - 10.0f, 0.0f, -0.4f, -1096636, 25, true));
        for (int i = 0; i < 12; ++i) {
            float angle = (float)(Math.random() * Math.PI * 2.0);
            float speed = 1.0f + (float)Math.random() * 2.0f;
            float vx = (float)Math.cos(angle) * speed;
            float vy = (float)Math.sin(angle) * speed;
            this.pixelParticles.add(new PixelParticle(startX, startY, vx, vy, -1096636, 15));
        }
    }

    private void drawVirtualLayout(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        Object btnText;
        int btnBorder;
        int btnBg;
        RenderUtils.drawGlassPanel(graphics, this.x, this.y, 380, 220, -586412265, -14800581);
        graphics.fill(this.x, this.y + 2, this.x + 3, this.y + 220 - 2, -15681151);
        int closeBtnX = this.x + 380 - 18;
        int closeBtnY = this.y + 8;
        boolean hoverClose = mouseX >= closeBtnX && mouseX <= closeBtnX + 12 && mouseY >= closeBtnY && mouseY <= closeBtnY + 12;
        graphics.drawString(this.font, "x", closeBtnX, closeBtnY, hoverClose ? -1096636 : -7035976, false);
        graphics.drawString(this.font, "SORTARE SI RECICLARE DESEURI", this.x + 16, this.y + 12, -1, true);
        RenderUtils.drawProgressBar(graphics, this.x + 25, this.y + 23, 330, 6, this.smoothProgress, -15656921, -15681151, -16337196);
        graphics.fill(this.x + 10, this.y + 34, this.x + 380 - 10, this.y + 35, 540557650);
        int stageX = this.x + 190 - 24;
        int stageY = this.y + 39;
        if (this.shakeTicks > 0) {
            stageX += (int)(Math.sin(this.animTime * 25.0f) * 2.5);
        }
        if (this.collectedCount < 5) {
            String qText = "CE TIP DE DESEU ESTE ACESTA?";
            graphics.drawCenteredString(this.font, qText, this.x + 190, this.y + 91, -1906448);
            String tipText = "Trage deseurile intr-un sac";
            graphics.pose().pushPose();
            float tipScale = 0.85f;
            graphics.pose().scale(tipScale, tipScale, 1.0f);
            int tx = Math.round(((float)this.x + 190.0f) / tipScale);
            int ty = Math.round((float)(this.y + 102) / tipScale);
            graphics.drawCenteredString(this.font, tipText, tx, ty, -10193781);
            graphics.pose().popPose();
            boolean hoverStage = mouseX >= stageX && mouseX <= stageX + 48 && mouseY >= stageY && mouseY <= stageY + 48;
            RenderUtils.drawGlassPanel(graphics, stageX, stageY, 48, 48, hoverStage ? 0x20FFFFFF : 1074334996, -14800581);
            if (!this.activeItemToSort.isEmpty() && !this.isDragging) {
                float bobbing = (float)Math.sin(this.animTime * 2.4f) * 2.0f;
                graphics.pose().pushPose();
                graphics.pose().translate((float)(stageX + 24), (float)(stageY + 24) + bobbing, 0.0f);
                float sf = hoverStage ? 2.3f : 2.0f;
                graphics.pose().scale(sf, sf, 1.0f);
                graphics.renderFakeItem(this.activeItemToSort, -8, -8);
                graphics.pose().popPose();
            }
        } else {
            String fullText = "TOATE DESEURILE AU FOST SORTATE CU SUCCES!";
            graphics.drawString(this.font, fullText, this.x + (380 - this.font.width(fullText)) / 2, this.y + 74, -15681151, true);
            String fullSub = "Apasa butonul de mai jos pentru a lega sacul.";
            graphics.drawString(this.font, fullSub, this.x + (380 - this.font.width(fullSub)) / 2, this.y + 88, -16337196, false);
        }
        int binY = this.y + 119;
        this.drawBinCard(graphics, this.x + 25, binY, 100, 50, WasteCategory.PLASTIC_METAL, mouseX, mouseY);
        this.drawBinCard(graphics, this.x + 140, binY, 100, 50, WasteCategory.HARTIE_CARTON, mouseX, mouseY);
        this.drawBinCard(graphics, this.x + 255, binY, 100, 50, WasteCategory.MENAJER_BIO, mouseX, mouseY);
        this.renderParticles(graphics);
        int btnW = 330;
        int btnH = 26;
        int btnX = this.x + 25;
        int btnY = this.y + 180;
        boolean canTie = this.collectedCount >= 5;
        int btnTextColor = -10193781;
        if (this.isTying) {
            btnBg = -1877952127;
            btnBorder = -2146387583;
            int pct = Math.round(this.tieProgress * 100.0f);
            btnText = "SE LEAGA SACUL... " + pct + "%";
            btnTextColor = -1;
        } else {
            boolean hoverBtn;
            hoverBtn = canTie && mouseX >= btnX && mouseX <= btnX + btnW && mouseY >= btnY && mouseY <= btnY + btnH;
            btnBg = hoverBtn ? -586106495 : (canTie ? -1877952127 : 809981289);
            btnBorder = canTie ? (hoverBtn ? -1 : -2146387583) : 541545833;
            btnText = "LEAGA SACUL DE GUNOI";
            if (canTie) {
                btnTextColor = -1;
            }
        }
        RenderUtils.drawGlassPanel(graphics, btnX, btnY, btnW, btnH, btnBg, btnBorder);
        if (this.isTying) {
            int fillW = (int)((float)(btnW - 4) * this.tieProgress);
            graphics.fill(btnX + 2, btnY + 2, btnX + 2 + fillW, btnY + btnH - 2, 0x40FFFFFF);
        }
        graphics.fill(btnX + 2, btnY + btnH - 2, btnX + btnW - 2, btnY + btnH, canTie || this.isTying ? -1 : 541545833);
        graphics.drawCenteredString(this.font, (String)btnText, btnX + btnW / 2, btnY + 9, btnTextColor);
        if (this.isDragging && !this.activeItemToSort.isEmpty()) {
            graphics.renderFakeItem(this.activeItemToSort, mouseX - 8, mouseY - 8);
        }
        if (this.collectedCount < 5 && !this.isDragging && !this.activeItemToSort.isEmpty() && mouseX >= stageX && mouseX <= stageX + 48 && mouseY >= stageY && mouseY <= stageY + 48) {
            graphics.renderTooltip(this.font, this.activeItemToSort, mouseX, mouseY);
        }
        graphics.fill(this.x + 10, this.y + 212, this.x + 380 - 10, this.y + 213, 540557650);
        if (this.toastMessage != null && System.currentTimeMillis() < this.toastExpireTime) {
            this.drawToastNotification(graphics);
        } else {
            this.toastMessage = null;
        }
    }

    private void renderParticles(GuiGraphics graphics) {
        int color;
        int alphaInt;
        float alpha;
        for (PixelParticle pp : this.pixelParticles) {
            alpha = 1.0f - (float)pp.age / (float)pp.maxAge;
            alphaInt = (int)(alpha * 255.0f) & 0xFF;
            color = alphaInt << 24 | pp.color & 0xFFFFFF;
            graphics.fill((int)pp.x - 1, (int)pp.y - 1, (int)pp.x + 2, (int)pp.y + 2, color);
        }
        for (TextParticle tp : this.textParticles) {
            alpha = 1.0f - (float)tp.age / (float)tp.maxAge;
            alphaInt = (int)(alpha * 255.0f) & 0xFF;
            color = alphaInt << 24 | tp.color & 0xFFFFFF;
            float drawX = tp.x;
            float drawY = tp.y;
            if (tp.shake) {
                drawX += (float)(Math.sin(this.animTime * 30.0f) * (double)1.8f);
            }
            graphics.drawCenteredString(this.font, tp.text, (int)drawX, (int)drawY, color);
        }
    }

    private void drawBinCard(GuiGraphics graphics, int bx, int by, int bw, int bh, WasteCategory category, int mx, int my) {
        boolean hover = this.collectedCount < 5 && !this.isTying && mx >= bx && mx <= bx + bw && my >= by && my <= by + bh;
        int alpha = hover ? 221 : 144;
        int bgColor = alpha << 24 | category.color & 0xFFFFFF;
        int borderColor = hover ? -1 : 0x40000000 | category.color & 0xFFFFFF;
        RenderUtils.drawGlassPanel(graphics, bx, by, bw, bh, bgColor, borderColor);
        graphics.fill(bx + 2, by + bh - 3, bx + bw - 2, by + bh - 1, hover ? -1 : 0x40000000 | category.color & 0xFFFFFF);
        if (hover) {
            graphics.renderOutline(bx + 1, by + 1, bw - 2, bh - 2, category.color);
        }
        graphics.drawCenteredString(this.font, "SAC DE GUNOI", bx + bw / 2, by + 12, -1);
        graphics.pose().pushPose();
        float subScale = 0.8f;
        graphics.pose().scale(subScale, subScale, 1.0f);
        int tx = Math.round(((float)bx + (float)bw / 2.0f) / subScale);
        int ty = Math.round((float)(by + 28) / subScale);
        graphics.drawCenteredString(this.font, category.name, tx, ty, category.color);
        graphics.pose().popPose();
    }

    private void drawToastNotification(GuiGraphics graphics) {
        int toastW = 190;
        int toastH = 34;
        int toastX = 640 - toastW - 10;
        int toastY = 360 - toastH - 10;
        int themeColor = -15681151;
        if ("warning".equals(this.toastType)) {
            themeColor = -680437;
        } else if ("info".equals(this.toastType)) {
            themeColor = -16337196;
        }
        long remaining = this.toastExpireTime - System.currentTimeMillis();
        if (remaining < 300L) {
            toastY += (int)((float)(300L - remaining) * 0.2f);
        } else if (remaining > 2700L) {
            toastY += (int)((float)(remaining - 2700L) * 0.2f);
        }
        RenderUtils.drawGlassPanel(graphics, toastX, toastY, toastW, toastH, -301000918, themeColor);
        graphics.fill(toastX, toastY + 1, toastX + 3, toastY + toastH - 1, themeColor);
        graphics.fill(toastX + 10, toastY + 13, toastX + 16, toastY + 19, themeColor);
        Object msg = this.toastMessage;
        if (this.font.width((String)msg) > toastW - 35) {
            msg = this.font.plainSubstrByWidth((String)msg, toastW - 40) + "...";
        }
        graphics.drawString(this.font, (String)msg, toastX + 24, toastY + 13, -1906448, false);
    }

    private void triggerTieBag() {
        if (this.collectedCount < 5) {
            this.playLocalSound((Holder<SoundEvent>)SoundEvents.NOTE_BLOCK_BASS, 1.0f);
            this.showToast("Colecteaza toate cele 5 piese mai intai!", "warning");
            return;
        }
        if (this.isTying) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now - this.lastClickTime < 1500L) {
            return;
        }
        this.lastClickTime = now;
        this.playLocalSound((Holder<SoundEvent>)SoundEvents.UI_BUTTON_CLICK, 1.0f);
        this.isTying = true;
        this.tieProgress = 0.0f;
        this.playLocalSound(SoundEvents.ANVIL_USE, 0.7f);
    }

    private boolean checkHover(int bx, int by, int bw, int bh, double mx, double my) {
        return mx >= (double)bx && mx <= (double)(bx + bw) && my >= (double)by && my <= (double)(by + bh);
    }

    private void showToast(String message, String type) {
        this.toastMessage = message;
        this.toastType = type;
        this.toastExpireTime = System.currentTimeMillis() + 3000L;
    }

    private void playLocalSound(SoundEvent sound, float pitch) {
        Minecraft.getInstance().getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((SoundEvent)sound, (float)pitch));
    }

    private void playLocalSound(Holder<SoundEvent> sound, float pitch) {
        this.playLocalSound((SoundEvent)sound.value(), pitch);
    }

    public boolean isPauseScreen() {
        return false;
    }

    private static enum WasteCategory {
        PLASTIC_METAL("PLASTIC / METAL", -278748),
        HARTIE_CARTON("HARTIE / CARTON", -16337196),
        MENAJER_BIO("MENAJER / BIO", -15681151);

        public final String name;
        public final int color;

        private WasteCategory(String name, int color) {
            this.name = name;
            this.color = color;
        }
    }

    private static class PixelParticle {
        public float x;
        public float y;
        public float vx;
        public float vy;
        public final int color;
        public int age;
        public final int maxAge;

        public PixelParticle(float x, float y, float vx, float vy, int color, int maxAge) {
            this.x = x;
            this.y = y;
            this.vx = vx;
            this.vy = vy;
            this.color = color;
            this.maxAge = maxAge;
            this.age = 0;
        }

        public void tick() {
            this.x += this.vx;
            this.y += this.vy;
            this.vy += 0.04f;
            ++this.age;
        }
    }

    private static class TextParticle {
        public final String text;
        public float x;
        public float y;
        public float vx;
        public float vy;
        public final int color;
        public int age;
        public final int maxAge;
        public final boolean shake;

        public TextParticle(String text, float x, float y, float vx, float vy, int color, int maxAge, boolean shake) {
            this.text = text;
            this.x = x;
            this.y = y;
            this.vx = vx;
            this.vy = vy;
            this.color = color;
            this.maxAge = maxAge;
            this.age = 0;
            this.shake = shake;
        }

        public void tick() {
            this.x += this.vx;
            this.y += this.vy;
            ++this.age;
        }
    }
}
