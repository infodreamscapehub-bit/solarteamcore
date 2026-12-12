package ro.solarstudios.flowcity.egk.jobs.electrician.client.gui.minigames;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import ro.solarstudios.flowcity.egk.jobs.core.registries.ElectricityRegistry;
import ro.solarstudios.flowcity.egk.jobs.electrician.client.gui.minigames.BaseElectricianMinigameScreen;

public class WiresMinigameScreen
extends BaseElectricianMinigameScreen {
    private final List<Wire> wires = new ArrayList<Wire>();
    private Wire draggingWire = null;
    private boolean wrenchEquipped = false;
    private boolean newWiresSpawned = false;
    private boolean isDraggingNewWireRoll = false;
    private int dragX = 0;
    private int dragY = 0;
    private String feedbackMsg = "";
    private int feedbackTicks = 0;

    public WiresMinigameScreen() {
        super("wires");
    }

    @Override
    protected void initGame() {
        this.wires.clear();
        this.wires.add(new Wire(0, -52429, this.x + 275, this.y + 55));
        this.wires.add(new Wire(1, -13421569, this.x + 275, this.y + 90));
        this.wires.add(new Wire(2, -205, this.x + 275, this.y + 125));
        this.wires.add(new Wire(3, -13369549, this.x + 275, this.y + 160));
        for (Wire w : this.wires) {
            w.dragX = this.x + 51;
            w.dragY = this.y + 55 + w.id * 35;
        }
        this.draggingWire = null;
        this.wrenchEquipped = false;
        this.newWiresSpawned = false;
        this.isDraggingNewWireRoll = false;
        this.feedbackMsg = "";
        this.feedbackTicks = 0;
    }

    @Override
    protected void renderGame(GuiGraphics graphics, int mouseX, int mouseY) {
        Font font = this.font;
        int cutCount = this.getCutCount();
        if (cutCount < 4) {
            graphics.drawCenteredString(font, "Taie firele arse (echipeaza clestele din dreapta):", this.x + 167, this.y + 30, -7629666);
        } else if (!this.newWiresSpawned) {
            graphics.drawCenteredString(font, "Trage noul colac de fir pe borne pentru inlocuire:", this.x + 167, this.y + 30, -7629666);
        } else {
            graphics.drawCenteredString(font, "Dezveleste -> Conecteaza -> Izoleaza:", this.x + 167, this.y + 30, -7629666);
        }
        if (this.feedbackTicks > 0) {
            graphics.drawCenteredString(font, this.feedbackMsg, this.x + 167, this.y + 232, -1096636);
        }
        if (this.isDraggingNewWireRoll) {
            graphics.fill(this.x + 35, this.y + 45, this.x + 70, this.y + 180, 571521409);
            this.renderOutline(graphics, this.x + 35, this.y + 45, 35, 135, -15681151);
        }
        for (Wire w : this.wires) {
            int leftY = this.y + 55 + w.id * 35;
            boolean leftHovered = w.cut && this.checkHover(this.x + 35, leftY - 10, 50, 20, mouseX, mouseY);
            int leftPinColor = leftHovered ? -16723201 : -13156015;
            graphics.fill(this.x + 45, leftY - 6, this.x + 57, leftY + 6, leftPinColor);
            this.renderOutline(graphics, this.x + 45, leftY - 6, 12, 12, w.color);
            graphics.fill(w.targetX - 6, w.targetY - 6, w.targetX + 6, w.targetY + 6, -13156015);
            this.renderOutline(graphics, w.targetX - 6, w.targetY - 6, 12, 12, w.color);
            if (w.cut) {
                if (!this.newWiresSpawned) {
                    graphics.fill(this.x + 51, leftY - 2, this.x + 60, leftY + 2, w.color);
                    continue;
                }
                if (w.connected) {
                    this.drawWireLine(graphics, this.x + 51, leftY, w.targetX, w.targetY, w.color);
                    if (w.insulated) {
                        graphics.fill(w.targetX - 10, w.targetY - 4, w.targetX + 2, w.targetY + 4, -15656921);
                        this.renderOutline(graphics, w.targetX - 10, w.targetY - 4, 12, 8, -11840157);
                        continue;
                    }
                    graphics.fill(w.targetX - 6, w.targetY - 2, w.targetX, w.targetY + 2, -2525434);
                    continue;
                }
                this.drawWireLine(graphics, this.x + 51, leftY, w.dragX, w.dragY, w.color);
                if (w.stripped) {
                    graphics.fill(w.dragX - 4, w.dragY - 2, w.dragX + 2, w.dragY + 2, -2525434);
                } else {
                    boolean tipHovered = this.checkHover(w.dragX - 6, w.dragY - 6, 12, 12, mouseX, mouseY);
                    graphics.fill(w.dragX - 4, w.dragY - 4, w.dragX + 4, w.dragY + 4, tipHovered ? -16723201 : -1096636);
                    graphics.drawString(font, "Dezveleste", w.dragX + 6, w.dragY - 4, -1096636, false);
                }
                if (this.draggingWire != w) continue;
                graphics.fill(w.dragX - 3, w.dragY - 3, w.dragX + 3, w.dragY + 3, -1);
                continue;
            }
            graphics.fill(this.x + 51, leftY - 2, this.x + 100, leftY + 2, -14540254);
            graphics.drawCenteredString(font, "Ars!", this.x + 75, leftY - 4, -1096636);
        }
        if (this.isDraggingNewWireRoll) {
            graphics.renderFakeItem(new ItemStack((ItemLike)ElectricityRegistry.WIRE.get()), this.dragX - 8, this.dragY - 8);
        }
        if (this.wrenchEquipped) {
            graphics.renderFakeItem(new ItemStack((ItemLike)ElectricityRegistry.POWER_WRENCH.get()), mouseX - 8, mouseY - 8);
        }
    }

    private int getCutCount() {
        int c = 0;
        for (Wire w : this.wires) {
            if (!w.cut) continue;
            ++c;
        }
        return c;
    }

    private void drawWireLine(GuiGraphics graphics, int x1, int y1, int x2, int y2, int color) {
        int midX = x1 + (x2 - x1) / 2;
        graphics.fill(x1, y1 - 1, midX, y1 + 1, color);
        if (y1 < y2) {
            graphics.fill(midX - 1, y1, midX + 1, y2, color);
        } else {
            graphics.fill(midX - 1, y2, midX + 1, y1, color);
        }
        graphics.fill(midX, y2 - 1, x2, y2 + 1, color);
    }

    @Override
    protected void tickGame() {
        if (this.feedbackTicks > 0) {
            --this.feedbackTicks;
        }
    }

    @Override
    protected boolean gameMouseClicked(int mouseX, int mouseY, int button) {
        if (this.checkElectrocution()) {
            return true;
        }
        if (this.checkHover(this.x + 373, this.y + 48, 24, 24, mouseX, mouseY) && this.getCutCount() < 4) {
            this.wrenchEquipped = !this.wrenchEquipped;
            this.playSound(SoundEvents.ITEM_PICKUP, 1.0f);
            if (this.wrenchEquipped) {
                if (this.sidebarItems.size() > 0) {
                    this.sidebarItems.set(0, ItemStack.EMPTY);
                }
            } else if (this.sidebarItems.size() > 0) {
                this.sidebarItems.set(0, new ItemStack((ItemLike)ElectricityRegistry.POWER_WRENCH.get()));
            }
            return true;
        }
        if (!this.newWiresSpawned && this.getCutCount() == 4 && this.checkHover(this.x + 373, this.y + 92, 24, 24, mouseX, mouseY)) {
            this.isDraggingNewWireRoll = true;
            this.dragX = mouseX;
            this.dragY = mouseY;
            this.playSound(SoundEvents.ITEM_PICKUP, 1.0f);
            if (this.sidebarItems.size() > 1) {
                this.sidebarItems.set(1, ItemStack.EMPTY);
            }
            return true;
        }
        for (Wire w : this.wires) {
            int leftY = this.y + 55 + w.id * 35;
            if (!w.cut && this.checkHover(this.x + 50, leftY - 8, 70, 16, mouseX, mouseY)) {
                if (this.wrenchEquipped) {
                    this.playSound(SoundEvents.TRIPWIRE_CLICK_ON, 1.3f);
                    w.cut = true;
                    if (this.getCutCount() == 4) {
                        this.wrenchEquipped = false;
                        if (this.sidebarItems.size() > 0) {
                            this.sidebarItems.set(0, new ItemStack((ItemLike)ElectricityRegistry.POWER_WRENCH.get()));
                        }
                    }
                } else {
                    this.playSound((Holder<SoundEvent>)SoundEvents.NOTE_BLOCK_BASS, 0.5f);
                    this.feedbackMsg = "Echipeaza clestele din dreapta mai intai!";
                    this.feedbackTicks = 35;
                }
                return true;
            }
            if (!this.newWiresSpawned) continue;
            if (w.cut && !w.stripped && !w.connected && this.checkHover(w.dragX - 6, w.dragY - 6, 12, 12, mouseX, mouseY)) {
                this.playSound(SoundEvents.TRIPWIRE_CLICK_ON, 1.4f);
                w.stripped = true;
                return true;
            }
            if (w.cut && w.stripped && !w.connected && this.checkHover(w.dragX - 6, w.dragY - 6, 12, 12, mouseX, mouseY)) {
                this.draggingWire = w;
                this.playSound(SoundEvents.ITEM_PICKUP, 1.0f);
                return true;
            }
            if (!w.connected || w.insulated || !this.checkHover(w.targetX - 12, w.targetY - 6, 18, 12, mouseX, mouseY)) continue;
            this.playSound(SoundEvents.FIRECHARGE_USE, 1.6f);
            w.insulated = true;
            this.checkWiresCompletion();
            return true;
        }
        return false;
    }

    @Override
    protected boolean gameMouseReleased(int mouseX, int mouseY, int button) {
        if (this.isDraggingNewWireRoll) {
            this.isDraggingNewWireRoll = false;
            if (this.checkHover(this.x + 35, this.y + 45, 35, 135, mouseX, mouseY)) {
                this.playSound(SoundEvents.WOOL_PLACE, 1.2f);
                this.newWiresSpawned = true;
            } else {
                this.playSound((Holder<SoundEvent>)SoundEvents.NOTE_BLOCK_BASS, 0.6f);
                this.triggerErrorShake();
                if (this.sidebarItems.size() > 1) {
                    this.sidebarItems.set(1, new ItemStack((ItemLike)ElectricityRegistry.WIRE.get()));
                }
            }
            return true;
        }
        if (this.draggingWire != null) {
            double dx = mouseX - this.draggingWire.targetX;
            double dy = mouseY - this.draggingWire.targetY;
            if (dx * dx + dy * dy < 225.0) {
                this.playSound((Holder<SoundEvent>)SoundEvents.UI_BUTTON_CLICK, 1.5f);
                this.draggingWire.connected = true;
                this.draggingWire.dragX = this.draggingWire.targetX;
                this.draggingWire.dragY = this.draggingWire.targetY;
            } else {
                this.playSound((Holder<SoundEvent>)SoundEvents.NOTE_BLOCK_BASS, 0.6f);
                this.draggingWire.dragX = this.x + 51;
                this.draggingWire.dragY = this.y + 55 + this.draggingWire.id * 35;
                this.triggerErrorShake();
            }
            this.draggingWire = null;
            return true;
        }
        return false;
    }

    @Override
    protected boolean gameMouseDragged(int mouseX, int mouseY, int button, double dragX, double dragY) {
        if (this.isDraggingNewWireRoll) {
            this.dragX = mouseX;
            this.dragY = mouseY;
            return true;
        }
        if (this.draggingWire != null) {
            this.draggingWire.dragX = mouseX;
            this.draggingWire.dragY = mouseY;
            return true;
        }
        return false;
    }

    private void checkWiresCompletion() {
        boolean allComplete = true;
        for (Wire w : this.wires) {
            if (w.connected && w.insulated) continue;
            allComplete = false;
            break;
        }
        if (allComplete) {
            this.playSound(SoundEvents.PLAYER_LEVELUP, 1.0f);
            this.completeMinigame();
        }
    }

    @Override
    protected double getMeasurement(int mouseX, int mouseY, String mode) {
        for (Wire w : this.wires) {
            int leftY = this.y + 55 + w.id * 35;
            boolean leftHover = this.checkHover(this.x + 35, leftY - 10, 40, 20, mouseX, mouseY);
            boolean rightHover = this.checkHover(w.targetX - 10, w.targetY - 10, 20, 20, mouseX, mouseY);
            if (!leftHover && !rightHover) continue;
            if (mode.equals("V")) {
                if (!this.mainPowerOn) {
                    return 0.0;
                }
                if (w.id == 0 || w.id == 2) {
                    return 220.0 + Math.sin((double)System.currentTimeMillis() / 100.0) * 2.0;
                }
                return 0.0;
            }
            if (mode.equals("A")) {
                if (!this.mainPowerOn) {
                    return 0.0;
                }
                if (!w.cut || w.connected && !w.insulated) {
                    return 4.2;
                }
                return 0.0;
            }
            if (!mode.equals("R")) continue;
            if (w.cut && !w.connected) {
                return 999.9;
            }
            return 0.1;
        }
        return -1.0;
    }

    @Override
    protected String getMinigameTitle() {
        return "Lipire & Conectare Fire";
    }

    private static class Wire {
        final int id;
        final int color;
        boolean cut = false;
        boolean stripped = false;
        boolean connected = false;
        boolean insulated = false;
        int dragX;
        int dragY;
        final int targetX;
        final int targetY;

        Wire(int id, int color, int targetX, int targetY) {
            this.id = id;
            this.color = color;
            this.targetX = targetX;
            this.targetY = targetY;
        }
    }
}
