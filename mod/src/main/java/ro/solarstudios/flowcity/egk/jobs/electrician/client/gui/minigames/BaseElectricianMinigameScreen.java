package ro.solarstudios.flowcity.egk.jobs.electrician.client.gui.minigames;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.registries.ElectricityRegistry;
import ro.solarstudios.flowcity.egk.jobs.electrician.logic.ElectricianDeliveryListener;
import ro.solarstudios.flowcity.egk.jobs.electrician.network.packet.PacketRequestElectricianAction;

public abstract class BaseElectricianMinigameScreen
extends Screen {
    protected final String minigameType;
    protected static final int GUI_WIDTH = 440;
    protected static final int GUI_HEIGHT = 260;
    protected static final float TARGET_PROPORTION = 0.54f;
    protected int x;
    protected int y;
    protected int guiLeft;
    protected int guiTop;
    protected boolean isCompleted = false;
    protected int completionTimer = 0;
    protected int soundTicks = 0;
    protected int shakeTicks = 0;
    protected long openTime = 0L;
    protected boolean animationActive = true;
    protected final List<ItemStack> sidebarItems = new ArrayList<ItemStack>();
    protected ItemStack hoveredStack = null;
    protected boolean mainPowerOn = true;
    protected boolean glovesEquipped = false;
    protected boolean multimeterSelected = false;
    protected String multimeterMode = "V";
    protected double measuredValue = -1.0;
    protected int electrocutionStunTicks = 0;

    public BaseElectricianMinigameScreen(String minigameType) {
        super((Component)Component.literal((String)"Minigame Electrician"));
        this.minigameType = minigameType;
    }

    protected float getScale() {
        long windowWidth = Minecraft.getInstance().getWindow().getWidth();
        double guiScale = Minecraft.getInstance().getWindow().getGuiScale();
        float physicalTarget = (float)windowWidth * 0.54f;
        return physicalTarget / (440.0f * (float)guiScale);
    }

    protected void init() {
        super.init();
        float scale = this.getScale();
        int scaledW = (int)((float)this.width / scale);
        int scaledH = (int)((float)this.height / scale);
        this.guiLeft = (scaledW - 440) / 2;
        this.guiTop = (scaledH - 260) / 2;
        this.x = this.guiLeft;
        this.y = this.guiTop;
        this.openTime = System.currentTimeMillis();
        this.animationActive = true;
        this.mainPowerOn = true;
        this.glovesEquipped = false;
        this.multimeterSelected = false;
        this.multimeterMode = "V";
        this.measuredValue = -1.0;
        this.electrocutionStunTicks = 0;
        this.initSidebarItems();
        this.initGame();
    }

    protected void initSidebarItems() {
        this.sidebarItems.clear();
        this.sidebarItems.add(new ItemStack((ItemLike)ElectricityRegistry.POWER_WRENCH.get()));
        List<Item> req = ElectricianDeliveryListener.getRequiredItemsForMinigame(this.minigameType);
        for (Item item : req) {
            this.sidebarItems.add(new ItemStack((ItemLike)item));
        }
    }

    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        this.renderBackground(graphics);
        float scale = this.getScale();
        int mx = (int)((float)mouseX / scale);
        int my = (int)((float)mouseY / scale);
        this.hoveredStack = null;
        graphics.pose().pushPose();
        if (this.animationActive) {
            long elapsed = System.currentTimeMillis() - this.openTime;
            float progress = Math.min(1.0f, (float)elapsed / 150.0f);
            float s = 0.96f + 0.04f * progress;
            float translateY = (float)this.height * 0.03f * (1.0f - progress);
            graphics.pose().translate((float)this.width * (1.0f - s) / 2.0f, translateY, 0.0f);
            graphics.pose().scale(s, s, 1.0f);
            if (progress >= 1.0f) {
                this.animationActive = false;
            }
        }
        graphics.pose().scale(scale, scale, 1.0f);
        if (this.shakeTicks > 0) {
            float offset = (float)Math.sin((double)this.shakeTicks * 2.0) * (float)this.shakeTicks * 0.8f;
            graphics.pose().translate(offset, 0.0f, 0.0f);
        }
        this.drawRoundedGradientPanel(graphics, this.x, this.y, 440, 260, -435351273, -436141047, 1073795839);
        Font font = this.font;
        String gameTitle = this.getMinigameTitle();
        graphics.drawCenteredString(font, gameTitle, this.x + 167, this.y + 10, -16723201);
        this.drawRoundedPanel(graphics, this.x + 5, this.y + 25, 325, 220, 0x1AFFFFFF, 0x30FFFFFF);
        this.drawRoundedPanel(graphics, this.x + 335, this.y + 25, 100, 220, 0x15FFFFFF, 0x20FFFFFF);
        graphics.drawCenteredString(font, "PIESE", this.x + 385, this.y + 32, -7629666);
        for (int i = 0; i < this.sidebarItems.size(); ++i) {
            ItemStack stack = this.sidebarItems.get(i);
            int slotX = this.x + 373;
            int slotY = this.y + 48 + i * 44;
            boolean isHoverSlot = mx >= slotX && mx < slotX + 24 && my >= slotY && my < slotY + 24;
            this.drawRoundedPanel(graphics, slotX, slotY, 24, 24, isHoverSlot ? 0x2EFFFFFF : 0x1AFFFFFF, isHoverSlot ? -16723201 : 0x30FFFFFF);
            if (!stack.isEmpty()) {
                graphics.renderFakeItem(stack, slotX + 4, slotY + 4);
                if (isHoverSlot) {
                    this.hoveredStack = stack;
                }
            }
            String desc = this.getSidebarSlotDesc(i);
            graphics.drawCenteredString(font, desc, slotX + 12, slotY + 28, -7629666);
        }
        if (this.isCompleted) {
            this.drawRoundedPanel(graphics, this.x + 5, this.y + 25, 325, 220, -536014569, -16711936);
            graphics.drawCenteredString(font, "SARCINA REZOLVATA!", this.x + 167, this.y + 110, -16711936);
            graphics.drawCenteredString(font, "+ incasare progres in tura", this.x + 167, this.y + 126, -1);
        } else {
            this.renderGame(graphics, mx, my);
            if (this.electrocutionStunTicks > 0) {
                int flashColor = this.electrocutionStunTicks % 4 < 2 ? -1727999233 : -1712372668;
                graphics.fill(this.x + 5, this.y + 25, this.x + 330, this.y + 245, flashColor);
                graphics.drawCenteredString(font, "ELECTROCUTARE!", this.x + 167, this.y + 105, -1);
                graphics.drawCenteredString(font, "Opreste siguranta sau pune manusi!", this.x + 167, this.y + 125, -171);
            }
        }
        int btnH = 18;
        int btnY = this.y + 249;
        this.drawButton(graphics, this.x + 5, btnY, 65, btnH, "Abandon", -7667712, mx, my, true);
        String multiText = !this.multimeterSelected ? "Multi: OFF" : "Multi: " + this.multimeterMode;
        int multiColor = this.multimeterSelected ? -2525434 : -13156015;
        this.drawButton(graphics, this.x + 75, btnY, 75, btnH, multiText, multiColor, mx, my, true);
        String glovesText = this.glovesEquipped ? "Manusi: ON" : "Manusi: OFF";
        int glovesColor = this.glovesEquipped ? -278748 : -13156015;
        this.drawButton(graphics, this.x + 155, btnY, 95, btnH, glovesText, glovesColor, mx, my, true);
        String powerText = this.mainPowerOn ? "Retea: ON" : "Retea: OFF";
        int powerColor = this.mainPowerOn ? -15681151 : -7667712;
        this.drawButton(graphics, this.x + 255, btnY, 75, btnH, powerText, powerColor, mx, my, true);
        if (this.multimeterSelected) {
            int mmX = this.x + 340;
            int mmY = this.y + 200;
            this.drawRoundedPanel(graphics, mmX, mmY, 90, 40, -2525434, -4959479);
            this.drawRoundedPanel(graphics, mmX + 5, mmY + 5, 80, 17, -16363973, -16484265);
            Object displayStr = this.measuredValue >= 0.0 ? (this.multimeterMode.equals("V") ? String.format("%.1f V", this.measuredValue) : (this.multimeterMode.equals("A") ? String.format("%.2f A", this.measuredValue) : String.format("%.1f Ohm", this.measuredValue))) : "--- " + this.multimeterMode;
            graphics.drawString(font, (String)displayStr, mmX + 10, mmY + 10, -13315175, false);
            graphics.drawCenteredString(font, "MULTIMETRU", mmX + 45, mmY + 28, -1);
        }
        super.render(graphics, mx, my, partialTicks);
        graphics.pose().popPose();
        if (this.hoveredStack != null && !this.hoveredStack.isEmpty()) {
            graphics.renderTooltip(font, this.hoveredStack, mouseX, mouseY);
        }
    }

    public void tick() {
        super.tick();
        ++this.soundTicks;
        if (this.shakeTicks > 0) {
            --this.shakeTicks;
        }
        if (this.electrocutionStunTicks > 0) {
            --this.electrocutionStunTicks;
            return;
        }
        if (this.isCompleted) {
            ++this.completionTimer;
            if (this.completionTimer >= 40) {
                ModNetwork.sendToServer(new PacketRequestElectricianAction("COMPLETE_MINIGAME"));
                this.onClose();
            }
            return;
        }
        this.tickGame();
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int my;
        int btnY = this.y + 249;
        int btnH = 18;
        double scale = this.getScale();
        int mx = (int)(mouseX / scale);
        if (this.checkHover(this.x + 5, btnY, 65, btnH, mx, my = (int)(mouseY / scale))) {
            this.playSound((Holder<SoundEvent>)SoundEvents.UI_BUTTON_CLICK, 1.0f);
            this.onClose();
            return true;
        }
        if (this.isCompleted || this.electrocutionStunTicks > 0) {
            return false;
        }
        if (this.checkHover(this.x + 75, btnY, 75, btnH, mx, my)) {
            this.playSound((Holder<SoundEvent>)SoundEvents.UI_BUTTON_CLICK, 1.0f);
            if (!this.multimeterSelected) {
                this.multimeterSelected = true;
                this.multimeterMode = "V";
            } else if (this.multimeterMode.equals("V")) {
                this.multimeterMode = "A";
            } else if (this.multimeterMode.equals("A")) {
                this.multimeterMode = "R";
            } else {
                this.multimeterSelected = false;
            }
            this.measuredValue = -1.0;
            return true;
        }
        if (this.checkHover(this.x + 155, btnY, 95, btnH, mx, my)) {
            this.playSound(SoundEvents.ARMOR_EQUIP_LEATHER, 1.0f);
            this.glovesEquipped = !this.glovesEquipped;
            return true;
        }
        if (this.checkHover(this.x + 255, btnY, 75, btnH, mx, my)) {
            this.playSound(SoundEvents.LEVER_CLICK, 1.0f);
            this.mainPowerOn = !this.mainPowerOn;
            this.measuredValue = -1.0;
            return true;
        }
        if (this.multimeterSelected && mx >= this.x + 5 && mx <= this.x + 330 && my >= this.y + 25 && my <= this.y + 245) {
            this.measuredValue = this.getMeasurement(mx, my, this.multimeterMode);
            if (this.measuredValue >= 0.0) {
                this.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.8f);
            } else {
                this.playSound((Holder<SoundEvent>)SoundEvents.NOTE_BLOCK_BASS, 0.5f);
            }
            return true;
        }
        return this.gameMouseClicked(mx, my, button) || super.mouseClicked(mouseX, mouseY, button);
    }

    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        int my;
        if (this.electrocutionStunTicks > 0 || this.multimeterSelected) {
            return false;
        }
        double scale = this.getScale();
        int mx = (int)(mouseX / scale);
        return this.gameMouseReleased(mx, my = (int)(mouseY / scale), button) || super.mouseReleased((double)mx, (double)my, button);
    }

    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        double dy;
        double dx;
        int my;
        if (this.electrocutionStunTicks > 0 || this.multimeterSelected) {
            return false;
        }
        double scale = this.getScale();
        int mx = (int)(mouseX / scale);
        return this.gameMouseDragged(mx, my = (int)(mouseY / scale), button, dx = dragX / scale, dy = dragY / scale) || super.mouseDragged((double)mx, (double)my, button, dragX, dragY);
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        int my;
        if (this.electrocutionStunTicks > 0 || this.multimeterSelected) {
            return false;
        }
        double scale = this.getScale();
        int mx = (int)(mouseX / scale);
        return this.gameMouseScrolled(mx, my = (int)(mouseY / scale), delta) || super.mouseScrolled((double)mx, (double)my, delta);
    }

    protected abstract void initGame();

    protected abstract void renderGame(GuiGraphics var1, int var2, int var3);

    protected abstract void tickGame();

    protected boolean gameMouseClicked(int mouseX, int mouseY, int button) {
        return false;
    }

    protected boolean gameMouseReleased(int mouseX, int mouseY, int button) {
        return false;
    }

    protected boolean gameMouseDragged(int mouseX, int mouseY, int button, double dragX, double dragY) {
        return false;
    }

    protected boolean gameMouseScrolled(int mouseX, int mouseY, double delta) {
        return false;
    }

    protected abstract String getMinigameTitle();

    protected String getSidebarSlotDesc(int slotIndex) {
        return slotIndex == 0 ? "Cheie" : "Piesa";
    }

    protected double getMeasurement(int mouseX, int mouseY, String mode) {
        return -1.0;
    }

    protected boolean checkElectrocution() {
        if (this.mainPowerOn && !this.glovesEquipped) {
            this.triggerElectrocution();
            return true;
        }
        return false;
    }

    protected void triggerElectrocution() {
        this.electrocutionStunTicks = 40;
        this.measuredValue = -1.0;
        this.playSound(SoundEvents.LIGHTNING_BOLT_THUNDER, 1.5f);
        this.playSound(SoundEvents.BEE_STING, 0.5f);
        this.triggerErrorShake();
        ModNetwork.sendToServer(new PacketRequestElectricianAction("ELECTROCUTE_PLAYER"));
    }

    protected void completeMinigame() {
        this.isCompleted = true;
        this.completionTimer = 0;
    }

    protected void triggerErrorShake() {
        this.shakeTicks = 8;
    }

    protected boolean checkHover(int bx, int by, int bw, int bh, double mx, double my) {
        return mx >= (double)bx && mx <= (double)(bx + bw) && my >= (double)by && my <= (double)(by + bh);
    }

    protected void drawButton(GuiGraphics graphics, int bx, int by, int bw, int bh, String text, int color, int mx, int my, boolean enabled) {
        boolean hover = enabled && this.checkHover(bx, by, bw, bh, mx, my);
        int finalColor = hover ? color : color & Integer.MAX_VALUE | Integer.MIN_VALUE;
        int borderColor = hover ? -1 : -2130706433;
        this.drawRoundedPanel(graphics, bx, by, bw, bh, finalColor, borderColor);
        graphics.drawCenteredString(this.font, text, bx + bw / 2, by + (bh - 8) / 2, -1);
    }

    protected void renderOutline(GuiGraphics graphics, int ox, int oy, int ow, int oh, int color) {
        graphics.fill(ox, oy, ox + ow, oy + 1, color);
        graphics.fill(ox, oy + oh - 1, ox + ow, oy + oh, color);
        graphics.fill(ox, oy + 1, ox + 1, oy + oh - 1, color);
        graphics.fill(ox + ow - 1, oy + 1, ox + ow, oy + oh - 1, color);
    }

    protected void drawRoundedPanel(GuiGraphics graphics, int ox, int oy, int ow, int oh, int fillColor, int borderColor) {
        graphics.fill(ox + 2, oy, ox + ow - 2, oy + oh, fillColor);
        graphics.fill(ox, oy + 2, ox + ow, oy + oh - 2, fillColor);
        graphics.fill(ox + 1, oy + 1, ox + ow - 1, oy + oh - 1, fillColor);
        if ((borderColor & 0xFF000000) != 0) {
            graphics.fill(ox + 2, oy, ox + ow - 2, oy + 1, borderColor);
            graphics.fill(ox + 2, oy + oh - 1, ox + ow - 2, oy + oh, borderColor);
            graphics.fill(ox, oy + 2, ox + 1, oy + oh - 2, borderColor);
            graphics.fill(ox + ow - 1, oy + 2, ox + ow, oy + oh - 2, borderColor);
            graphics.fill(ox + 1, oy + 1, ox + 2, oy + 2, borderColor);
            graphics.fill(ox + ow - 2, oy + 1, ox + ow - 1, oy + 2, borderColor);
            graphics.fill(ox + 1, oy + oh - 2, ox + 2, oy + oh - 1, borderColor);
            graphics.fill(ox + ow - 2, oy + oh - 2, ox + ow - 1, oy + oh - 1, borderColor);
        }
    }

    protected void drawRoundedGradientPanel(GuiGraphics graphics, int ox, int oy, int ow, int oh, int colorFrom, int colorTo, int borderColor) {
        graphics.fillGradient(ox + 2, oy, ox + ow - 2, oy + 1, colorFrom, colorFrom);
        graphics.fillGradient(ox + 1, oy + 1, ox + ow - 1, oy + 2, colorFrom, colorFrom);
        graphics.fillGradient(ox, oy + 2, ox + ow, oy + oh - 2, colorFrom, colorTo);
        graphics.fillGradient(ox + 1, oy + oh - 2, ox + ow - 1, oy + oh - 1, colorTo, colorTo);
        graphics.fillGradient(ox + 2, oy + oh - 1, ox + ow - 2, oy + oh, colorTo, colorTo);
        if ((borderColor & 0xFF000000) != 0) {
            graphics.fill(ox + 2, oy, ox + ow - 2, oy + 1, borderColor);
            graphics.fill(ox + 2, oy + oh - 1, ox + ow - 2, oy + oh, borderColor);
            graphics.fill(ox, oy + 2, ox + 1, oy + oh - 2, borderColor);
            graphics.fill(ox + ow - 1, oy + 2, ox + ow, oy + oh - 2, borderColor);
            graphics.fill(ox + 1, oy + 1, ox + 2, oy + 2, borderColor);
            graphics.fill(ox + ow - 2, oy + 1, ox + ow - 1, oy + 2, borderColor);
            graphics.fill(ox + 1, oy + oh - 2, ox + 2, oy + oh - 1, borderColor);
            graphics.fill(ox + ow - 2, oy + oh - 2, ox + ow - 1, oy + oh - 1, borderColor);
        }
    }

    protected void playSound(Holder<SoundEvent> sound, float pitch) {
        Minecraft.getInstance().getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI(sound, (float)pitch));
    }

    protected void playSound(SoundEvent sound, float pitch) {
        Minecraft.getInstance().getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((SoundEvent)sound, (float)pitch));
    }

    public boolean isPauseScreen() {
        return false;
    }
}
