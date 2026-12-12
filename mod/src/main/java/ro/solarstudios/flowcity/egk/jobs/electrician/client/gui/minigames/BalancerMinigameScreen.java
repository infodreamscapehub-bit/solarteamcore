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

public class BalancerMinigameScreen
extends BaseElectricianMinigameScreen {
    private final List<PhaseLoad> phaseLoads = new ArrayList<PhaseLoad>();
    private PhaseLoad draggingLoad = null;
    private boolean casingInstalled = false;
    private boolean boardInstalled = false;
    private boolean isDraggingCasing = false;
    private boolean isDraggingBoard = false;
    private int dragX = 0;
    private int dragY = 0;

    public BalancerMinigameScreen() {
        super("balancer");
    }

    @Override
    protected void initGame() {
        this.phaseLoads.clear();
        this.phaseLoads.add(new PhaseLoad("Bloc A", 40));
        this.phaseLoads.add(new PhaseLoad("Casa 1", 35));
        this.phaseLoads.add(new PhaseLoad("Spital", 45));
        this.phaseLoads.add(new PhaseLoad("Iluminat", 10));
        for (int i = 0; i < this.phaseLoads.size(); ++i) {
            this.phaseLoads.get((int)i).dragX = this.x + 15 + i * 75;
            this.phaseLoads.get((int)i).dragY = this.y + 50;
        }
        this.draggingLoad = null;
        this.casingInstalled = false;
        this.boardInstalled = false;
        this.isDraggingCasing = false;
        this.isDraggingBoard = false;
    }

    @Override
    protected void renderGame(GuiGraphics graphics, int mouseX, int mouseY) {
        Font font = this.font;
        int plateX = this.x + 52;
        int plateY = this.y + 98;
        int socketX = this.x + 142;
        int socketY = this.y + 115;
        if (!this.casingInstalled) {
            graphics.drawCenteredString(font, "Trage carcasa metalica pe panou pentru asamblare:", this.x + 167, this.y + 30, -7629666);
            this.drawRoundedPanel(graphics, plateX, plateY, 230, 74, 0x11FFFFFF, 0x30FFFFFF);
            graphics.drawCenteredString(font, "[ LOCAS CARCASA ]", this.x + 167, this.y + 130, 0x40FFFFFF);
            if (this.isDraggingCasing) {
                graphics.renderFakeItem(new ItemStack((ItemLike)ElectricityRegistry.METAL_CASING.get()), this.dragX - 8, this.dragY - 8);
            }
        } else if (!this.boardInstalled) {
            graphics.drawCenteredString(font, "Trage circuitul pe carcasa pentru alimentare:", this.x + 167, this.y + 30, -7629666);
            this.drawRoundedPanel(graphics, plateX, plateY, 230, 74, -13156015, -11840157);
            this.drawRoundedPanel(graphics, socketX, socketY, 50, 40, 437303681, -15681151);
            graphics.drawCenteredString(font, "[ PLACA ]", this.x + 167, this.y + 131, -15681151);
            if (this.isDraggingBoard) {
                graphics.renderFakeItem(new ItemStack((ItemLike)ElectricityRegistry.CIRCUIT_BOARD.get()), this.dragX - 8, this.dragY - 8);
            }
        } else {
            graphics.drawCenteredString(font, "Echilibreaza consumul pe cele 3 faze:", this.x + 167, this.y + 30, -7629666);
            this.drawRoundedPanel(graphics, plateX, plateY, 230, 74, -13156015, -11840157);
            this.drawRoundedPanel(graphics, this.x + 147, this.y + 110, 40, 10, -16359610, -13315175);
            this.drawPhaseScale(graphics, this.x + 55, this.y + 102, 1, "Faza A");
            this.drawPhaseScale(graphics, this.x + 142, this.y + 102, 2, "Faza B");
            this.drawPhaseScale(graphics, this.x + 229, this.y + 102, 3, "Faza C");
            int loadA = 0;
            int loadB = 0;
            int loadC = 0;
            int placedCount = 0;
            for (PhaseLoad l : this.phaseLoads) {
                if (l.currentPhase == 1) {
                    loadA += l.load;
                }
                if (l.currentPhase == 2) {
                    loadB += l.load;
                }
                if (l.currentPhase == 3) {
                    loadC += l.load;
                }
                if (l.currentPhase <= 0) continue;
                ++placedCount;
            }
            if (placedCount > 0) {
                double avg = (double)(loadA + loadB + loadC) / 3.0;
                double maxDiff = Math.max(Math.abs((double)loadA - avg), Math.max(Math.abs((double)loadB - avg), Math.abs((double)loadC - avg)));
                double imbalancePercent = avg > 0.0 ? maxDiff / avg * 100.0 : 0.0;
                String balStr = String.format("Dezechilibru: %.1f%% / Max: 15.0%%", imbalancePercent);
                int color = imbalancePercent <= 15.0 ? -15681151 : -1096636;
                graphics.drawCenteredString(font, balStr, this.x + 167, this.y + 185, color);
            }
            for (PhaseLoad l : this.phaseLoads) {
                if (l.currentPhase != 0) continue;
                this.drawRoundedPanel(graphics, l.dragX, l.dragY, 72, 16, -872361217, -1);
                graphics.drawCenteredString(font, l.name + " (" + l.load + ")", l.dragX + 36, l.dragY + 4, -1);
            }
        }
    }

    private void drawPhaseScale(GuiGraphics graphics, int sx, int sy, int phaseId, String label) {
        Font font = this.font;
        this.drawRoundedPanel(graphics, sx, sy, 50, 62, -14735049, -11840157);
        int totalLoad = 0;
        for (PhaseLoad l : this.phaseLoads) {
            if (l.currentPhase != phaseId) continue;
            totalLoad += l.load;
        }
        int barHeight = Math.min(52, (int)((double)totalLoad * 0.5));
        if (barHeight > 0) {
            int barColor = barHeight > 42 ? -1096636 : (barHeight > 30 ? -278748 : -15681151);
            graphics.fill(sx + 2, sy + 62 - barHeight, sx + 48, sy + 60, barColor);
        }
        graphics.drawCenteredString(font, label, sx + 25, sy + 4, -16723201);
        graphics.drawCenteredString(font, totalLoad + " kW", sx + 25, sy + 25, -920071);
    }

    @Override
    protected void tickGame() {
    }

    @Override
    protected boolean gameMouseClicked(int mouseX, int mouseY, int button) {
        if (!this.casingInstalled && this.checkHover(this.x + 373, this.y + 136, 24, 24, mouseX, mouseY)) {
            this.isDraggingCasing = true;
            this.dragX = mouseX;
            this.dragY = mouseY;
            this.playSound(SoundEvents.ITEM_PICKUP, 1.0f);
            if (this.sidebarItems.size() > 2) {
                this.sidebarItems.set(2, ItemStack.EMPTY);
            }
            return true;
        }
        if (this.casingInstalled && !this.boardInstalled && this.checkHover(this.x + 373, this.y + 92, 24, 24, mouseX, mouseY)) {
            this.isDraggingBoard = true;
            this.dragX = mouseX;
            this.dragY = mouseY;
            this.playSound(SoundEvents.ITEM_PICKUP, 1.0f);
            if (this.sidebarItems.size() > 1) {
                this.sidebarItems.set(1, ItemStack.EMPTY);
            }
            return true;
        }
        if (this.boardInstalled) {
            for (PhaseLoad l : this.phaseLoads) {
                if (l.currentPhase != 0 || !this.checkHover(l.dragX, l.dragY, 72, 16, mouseX, mouseY)) continue;
                this.draggingLoad = l;
                this.playSound(SoundEvents.ITEM_PICKUP, 1.1f);
                return true;
            }
        }
        return false;
    }

    @Override
    protected boolean gameMouseReleased(int mouseX, int mouseY, int button) {
        int plateX = this.x + 52;
        int plateY = this.y + 98;
        int socketX = this.x + 142;
        int socketY = this.y + 115;
        if (this.isDraggingCasing) {
            this.isDraggingCasing = false;
            if (this.checkHover(plateX, plateY, 230, 74, mouseX, mouseY)) {
                this.playSound(SoundEvents.ANVIL_PLACE, 1.0f);
                this.casingInstalled = true;
            } else {
                this.playSound((Holder<SoundEvent>)SoundEvents.NOTE_BLOCK_BASS, 0.6f);
                this.triggerErrorShake();
                if (this.sidebarItems.size() > 2) {
                    this.sidebarItems.set(2, new ItemStack((ItemLike)ElectricityRegistry.METAL_CASING.get()));
                }
            }
            return true;
        }
        if (this.isDraggingBoard) {
            this.isDraggingBoard = false;
            if (this.checkHover(socketX, socketY, 50, 40, mouseX, mouseY)) {
                this.playSound(SoundEvents.ARMOR_EQUIP_IRON, 1.2f);
                this.boardInstalled = true;
            } else {
                this.playSound((Holder<SoundEvent>)SoundEvents.NOTE_BLOCK_BASS, 0.6f);
                this.triggerErrorShake();
                if (this.sidebarItems.size() > 1) {
                    this.sidebarItems.set(1, new ItemStack((ItemLike)ElectricityRegistry.CIRCUIT_BOARD.get()));
                }
            }
            return true;
        }
        if (this.draggingLoad != null) {
            if (mouseY >= plateY && mouseY <= plateY + 74) {
                if (mouseX >= this.x + 55 && mouseX <= this.x + 105) {
                    this.placeLoad(this.draggingLoad, 1);
                } else if (mouseX >= this.x + 142 && mouseX <= this.x + 192) {
                    this.placeLoad(this.draggingLoad, 2);
                } else if (mouseX >= this.x + 229 && mouseX <= this.x + 279) {
                    this.placeLoad(this.draggingLoad, 3);
                } else {
                    this.resetLoad(this.draggingLoad);
                }
            } else {
                this.resetLoad(this.draggingLoad);
            }
            this.draggingLoad = null;
            return true;
        }
        return false;
    }

    @Override
    protected boolean gameMouseDragged(int mouseX, int mouseY, int button, double dragX, double dragY) {
        if (this.isDraggingCasing || this.isDraggingBoard) {
            this.dragX = mouseX;
            this.dragY = mouseY;
            return true;
        }
        if (this.draggingLoad != null) {
            this.draggingLoad.dragX = mouseX - 36;
            this.draggingLoad.dragY = mouseY - 8;
            return true;
        }
        return false;
    }

    private void resetLoad(PhaseLoad l) {
        this.playSound((Holder<SoundEvent>)SoundEvents.NOTE_BLOCK_BASS, 0.6f);
        l.currentPhase = 0;
        int i = this.phaseLoads.indexOf(l);
        l.dragX = this.x + 15 + i * 75;
        l.dragY = this.y + 50;
        this.triggerErrorShake();
    }

    private void placeLoad(PhaseLoad l, int phaseId) {
        this.playSound(SoundEvents.ITEM_FRAME_ADD_ITEM, 1.0f);
        l.currentPhase = phaseId;
        this.checkBalancerCompletion();
    }

    private void checkBalancerCompletion() {
        int loadA = 0;
        int loadB = 0;
        int loadC = 0;
        int placedCount = 0;
        for (PhaseLoad l : this.phaseLoads) {
            if (l.currentPhase == 1) {
                loadA += l.load;
            }
            if (l.currentPhase == 2) {
                loadB += l.load;
            }
            if (l.currentPhase == 3) {
                loadC += l.load;
            }
            if (l.currentPhase <= 0) continue;
            ++placedCount;
        }
        if (placedCount == this.phaseLoads.size()) {
            double avg = (double)(loadA + loadB + loadC) / 3.0;
            double maxDiff = avg * 0.15;
            if (Math.abs((double)loadA - avg) <= maxDiff && Math.abs((double)loadB - avg) <= maxDiff && Math.abs((double)loadC - avg) <= maxDiff) {
                this.playSound(SoundEvents.PLAYER_LEVELUP, 1.0f);
                this.completeMinigame();
            } else {
                this.playSound((Holder<SoundEvent>)SoundEvents.NOTE_BLOCK_BASS, 0.5f);
                this.triggerErrorShake();
                for (int i = 0; i < this.phaseLoads.size(); ++i) {
                    this.phaseLoads.get((int)i).currentPhase = 0;
                    this.phaseLoads.get((int)i).dragX = this.x + 15 + i * 75;
                    this.phaseLoads.get((int)i).dragY = this.y + 50;
                }
            }
        }
    }

    @Override
    protected String getMinigameTitle() {
        return "Echilibrare Faze Transformator";
    }

    private static class PhaseLoad {
        final String name;
        final int load;
        int currentPhase;
        int dragX;
        int dragY;

        PhaseLoad(String name, int load) {
            this.name = name;
            this.load = load;
            this.currentPhase = 0;
        }
    }
}
