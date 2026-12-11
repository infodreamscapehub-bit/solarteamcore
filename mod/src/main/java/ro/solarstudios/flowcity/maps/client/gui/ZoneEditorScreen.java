package ro.solarstudios.flowcity.maps.client.gui;

import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import ro.solarstudios.flowcity.maps.client.ClientAccess;
import ro.solarstudios.flowcity.maps.client.zone.ClientZoneCache;
import ro.solarstudios.flowcity.maps.client.zone.ZoneDraft;
import ro.solarstudios.flowcity.maps.network.ModNetwork;
import ro.solarstudios.flowcity.maps.network.packet.C2S_CommitZoneDraftPacket;
import ro.solarstudios.flowcity.maps.zone.ZoneCodec;
import ro.solarstudios.flowcity.maps.zone.ZoneSnapshot;
import ro.solarstudios.flowcity.maps.ui.DsRenderUtils;
import ro.solarstudios.flowcity.maps.ui.ModernButton;
import ro.solarstudios.flowcity.maps.ui.ModernEditBox;

public final class ZoneEditorScreen
extends Screen {
    private static final int PANEL_WIDTH = 188;
    private static final int COLOR_BG_DARK = -99875068;
    private static final int COLOR_PANEL_BG = -300544761;
    private static final int COLOR_ORANGE = -39424;
    private static final int COLOR_AMBER = -21760;
    private static final int COLOR_GREEN = -14498466;
    private static final int COLOR_CYAN = -16337196;
    private static final int COLOR_RED = -1096636;
    private static final int COLOR_MUTED_BORDER = 0x33FFFFFF;
    private final Screen parent;
    private final ZoneDraft draft;
    private Tool tool = Tool.BRUSH;
    private int brushSize = 8;
    private int selectedTypeId;
    private int selectedAreaId;
    private double mapCenterX;
    private double mapCenterZ;
    private double zoom = 0.5;
    private boolean painting;
    private boolean panning;
    private int lastPaintX;
    private int lastPaintZ;
    private int rectStartX;
    private int rectStartZ;
    private boolean confirmDiscard;
    private boolean confirmClear;
    private int confirmDeleteTypeId;
    private int confirmDeleteAreaId;
    private boolean saving;
    private String status = "Draft local - Save publica modificarile";
    private int statusColor = -6641736;
    private boolean isSyncing = false;
    private ModernEditBox typeName;
    private ModernEditBox rule;
    private ModernEditBox description;
    private ModernEditBox hexColor;
    private OpacitySlider opacity;
    private ModernEditBox areaName;
    private ModernButton brushSizeDisplay;
    private final EnumMap<Tool, ModernButton> toolButtons = new EnumMap(Tool.class);
    private ModernButton protectButton;

    public ZoneEditorScreen(Screen parent, double centerX, double centerZ, double zoom) {
        super((Component)Component.literal((String)"Editor zone eMaps"));
        this.parent = parent;
        this.mapCenterX = centerX;
        this.mapCenterZ = centerZ;
        this.zoom = Math.max(0.08, Math.min(15.0, zoom));
        this.draft = new ZoneDraft(ClientZoneCache.snapshotCopy());
        this.selectedTypeId = this.firstTypeId();
        this.selectedAreaId = this.firstAreaId();
        ClientZoneCache.installDraftPreview(this.draft.snapshot());
        ClientZoneCache.setSelectedAreaId(this.selectedAreaId);
    }

    protected void init() {
        this.clearWidgets();
        this.toolButtons.clear();
        this.brushSizeDisplay = null;
        this.protectButton = null;
        if (this.height < 330) {
            this.initCompact();
            this.syncFields();
            return;
        }
        int x = 7;
        int y = 24;
        int gap = 3;
        int bh = 16;
        int toolWidth = 55;
        this.addToolButton(x, y, toolWidth, bh, "Pensula", Tool.BRUSH);
        this.addToolButton(x + toolWidth + gap, y, toolWidth, bh, "Radiera", Tool.ERASER);
        this.protectButton = this.addModernButton(x + 2 * (toolWidth + gap), y, 55, bh, "Doar necol.", this.draft.isOnlyUncolored() ? -16337196 : 0x33FFFFFF, this::toggleOnlyUncolored);
        this.addToolButton(x, y += bh + 2, 171, bh, "Dreptunghi", Tool.RECTANGLE);
        this.addModernButton(x, y += bh + 5, 24, bh, "-", -21760, () -> this.changeBrushSize(-1));
        this.brushSizeDisplay = this.addModernButton(x + 27, y, 117, bh, "Marime: " + this.brushSize, 0x33FFFFFF, () -> {});
        this.brushSizeDisplay.active = false;
        this.addModernButton(x + 147, y, 24, bh, "+", -21760, () -> this.changeBrushSize(1));
        this.addModernButton(x, y += bh + 7, 52, bh, "< Tip", -16337196, () -> this.cycleType(-1));
        this.addModernButton(x + 57, y, 57, bh, "Tip nou", -21760, this::newType);
        this.addModernButton(x + 119, y, 52, bh, "Tip >", -16337196, () -> this.cycleType(1));
        this.typeName = this.field(x, y += bh + 2, 171, "Nume tip", 32);
        this.typeName.setResponder(text -> this.updateActiveMetadataRealtime());
        this.rule = this.field(x, y += 17, 171, "Regula", 96);
        this.rule.setResponder(text -> this.updateActiveMetadataRealtime());
        this.description = this.field(x, y += 17, 171, "Descriere", 180);
        this.description.setResponder(text -> this.updateActiveMetadataRealtime());
        this.hexColor = this.field(x, y += 17, 75, "#RRGGBB", 7);
        this.hexColor.setResponder(text -> this.updateActiveMetadataRealtime());
        this.opacity = new OpacitySlider(x + 96, y, 75, 15, 35, this::updateActiveMetadataRealtime);
        this.addRenderableWidget((GuiEventListener)this.opacity);
        this.addModernButton(x, y += 21, 52, bh, "< Zona", -16337196, () -> this.cycleArea(-1));
        this.addModernButton(x + 57, y, 57, bh, "Zona noua", -21760, this::newArea);
        this.addModernButton(x + 119, y, 52, bh, "Zona >", -16337196, () -> this.cycleArea(1));
        this.areaName = this.field(x, y += bh + 2, 171, "Nume zona", 48);
        this.areaName.setResponder(text -> this.updateActiveMetadataRealtime());
        this.addModernButton(x, y += 19, 171, bh, "APLICA DETALII", -39424, this::applyMetadata);
        this.addModernButton(x, y += bh + 2, 84, bh, "Sterge tip", -1096636, this::deleteType);
        this.addModernButton(x + 87, y, 84, bh, "Sterge zona", -1096636, this::deleteArea);
        this.addModernButton(x, y += bh + 5, 55, bh, "Undo", -16337196, () -> {
            if (this.draft.undo()) {
                this.refreshPreview();
            }
        });
        this.addModernButton(x + 58, y, 55, bh, "Redo", -16337196, () -> {
            if (this.draft.redo()) {
                this.refreshPreview();
            }
        });
        this.addModernButton(x + 116, y, 55, bh, "Clear", -1096636, this::clearAll);
        this.addModernButton(x, y += bh + 2, 54, bh, "DISCARD", -1096636, this::discardAndClose);
        this.addToolButton(x + 59, y, 54, bh, "SELECT", Tool.SELECT);
        this.addModernButton(x + 118, y, 54, bh, "SAVE", -14498466, this::save);
        this.syncFields();
    }

    private void initCompact() {
        int panel = this.panelWidth();
        int gap = 3;
        int leftX = 5;
        int columnWidth = (panel - 15) / 2;
        int rightX = leftX + columnWidth + gap;
        int half = (columnWidth - gap) / 2;
        int y = 22;
        int bh = 14;
        int third = (columnWidth - 2 * gap) / 3;
        this.addToolButton(leftX, y, third, bh, "Pens.", Tool.BRUSH);
        this.addToolButton(leftX + third + gap, y, third, bh, "Rad.", Tool.ERASER);
        this.protectButton = this.addModernButton(leftX + 2 * (third + gap), y, third, bh, "Prot.", this.draft.isOnlyUncolored() ? -16337196 : 0x33FFFFFF, this::toggleOnlyUncolored);
        this.addToolButton(leftX, y += 15, columnWidth, bh, "Drept.", Tool.RECTANGLE);
        this.addModernButton(leftX, y += 17, 24, bh, "-", -21760, () -> this.changeBrushSize(-1));
        this.brushSizeDisplay = this.addModernButton(leftX + 27, y, columnWidth - 54, bh, "Marime " + this.brushSize, 0x33FFFFFF, () -> {});
        this.brushSizeDisplay.active = false;
        this.addModernButton(leftX + columnWidth - 24, y, 24, bh, "+", -21760, () -> this.changeBrushSize(1));
        third = (columnWidth - 2 * gap) / 3;
        this.addModernButton(leftX, y += 17, third, bh, "<T", -16337196, () -> this.cycleType(-1));
        this.addModernButton(leftX + third + gap, y, third, bh, "+Tip", -21760, this::newType);
        this.addModernButton(leftX + 2 * (third + gap), y, third, bh, "T>", -16337196, () -> this.cycleType(1));
        this.addModernButton(leftX, y += 15, third, bh, "<Z", -16337196, () -> this.cycleArea(-1));
        this.addModernButton(leftX + third + gap, y, third, bh, "+Zona", -21760, this::newArea);
        this.addModernButton(leftX + 2 * (third + gap), y, third, bh, "Z>", -16337196, () -> this.cycleArea(1));
        this.addModernButton(leftX, y += 17, third, bh, "Undo", -16337196, () -> {
            if (this.draft.undo()) {
                this.refreshPreview();
            }
        });
        this.addModernButton(leftX + third + gap, y, third, bh, "Redo", -16337196, () -> {
            if (this.draft.redo()) {
                this.refreshPreview();
            }
        });
        this.addModernButton(leftX + 2 * (third + gap), y, third, bh, "Clear", -1096636, this::clearAll);
        int thirdBtn = (columnWidth - 2 * gap) / 3;
        this.addModernButton(leftX, y += 17, thirdBtn, bh, "Discard", -1096636, this::discardAndClose);
        this.addToolButton(leftX + thirdBtn + gap, y, thirdBtn, bh, "Select", Tool.SELECT);
        this.addModernButton(leftX + 2 * (thirdBtn + gap), y, thirdBtn, bh, "Save", -14498466, this::save);
        int ry = 22;
        this.typeName = this.field(rightX, ry, columnWidth, "Nume tip", 32);
        this.typeName.setResponder(text -> this.updateActiveMetadataRealtime());
        this.rule = this.field(rightX, ry += 16, columnWidth, "Regula", 96);
        this.rule.setResponder(text -> this.updateActiveMetadataRealtime());
        this.description = this.field(rightX, ry += 16, columnWidth, "Descriere", 180);
        this.description.setResponder(text -> this.updateActiveMetadataRealtime());
        this.hexColor = this.field(rightX, ry += 16, half - 15, "#RRGGBB", 7);
        this.hexColor.setResponder(text -> this.updateActiveMetadataRealtime());
        this.opacity = new OpacitySlider(rightX + half + gap, ry, half, 15, 35, this::updateActiveMetadataRealtime);
        this.addRenderableWidget((GuiEventListener)this.opacity);
        this.areaName = this.field(rightX, ry += 17, columnWidth, "Nume zona", 48);
        this.areaName.setResponder(text -> this.updateActiveMetadataRealtime());
        this.addModernButton(rightX, ry += 17, columnWidth, bh, "Aplica detalii", -39424, this::applyMetadata);
        this.addModernButton(rightX, ry += 15, half, bh, "Sterge tip", -1096636, this::deleteType);
        this.addModernButton(rightX + half + gap, ry, half, bh, "Sterge zona", -1096636, this::deleteArea);
    }

    private ModernEditBox field(int x, int y, int width, String hint, int maxLength) {
        ModernEditBox box = new ModernEditBox(this.font, x, y, width, 15, (Component)Component.literal((String)hint)).withAccentColor(-39424).withBgColor(-871233018).withBorderNormalColor(0x33FFFFFF).withPlaceholder((Component)Component.literal((String)hint));
        box.setMaxLength(maxLength);
        this.addRenderableWidget((GuiEventListener)box);
        return box;
    }

    private void addToolButton(int x, int y, int width, int height, String label, Tool value) {
        ModernButton button = this.addModernButton(x, y, width, height, label, value == this.tool ? -39424 : 0x33FFFFFF, () -> this.selectTool(value, label));
        this.toolButtons.put(value, button);
    }

    private ModernButton addModernButton(int x, int y, int width, int height, String label, int accentColor, Runnable action) {
        ModernButton button = new ModernButton(x, y, width, height, (Component)Component.literal((String)label), ignored -> action.run()).withAccentColor(accentColor).withTextScale(height <= 14 ? 0.68f : 0.78f);
        this.addRenderableWidget((GuiEventListener)button);
        return button;
    }

    private void selectTool(Tool value, String label) {
        this.tool = value;
        this.status = this.tool == Tool.SELECT ? "Click: Selecteaza | Shift+Click: Recoloreaza insula" : "Unealta: " + label;
        this.statusColor = -16337196;
        this.toolButtons.forEach((candidate, button) -> button.withAccentColor(candidate == this.tool ? -39424 : 0x33FFFFFF));
    }

    private void changeBrushSize(int delta) {
        this.brushSize = Math.max(1, Math.min(64, this.brushSize + delta));
        if (this.brushSizeDisplay != null) {
            this.brushSizeDisplay.setMessage((Component)Component.literal((String)((this.height < 330 ? "Marime " : "Marime: ") + this.brushSize)));
        }
    }

    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        ClientAccess.initMapTexture();
        int mapLeft = this.panelWidth();
        int mapWidth = Math.max(1, this.width - mapLeft);
        double mapX = (-1024.0 - this.mapCenterX) * this.zoom + (double)mapLeft + (double)mapWidth / 2.0;
        double mapZ = (-1024.0 - this.mapCenterZ) * this.zoom + (double)this.height / 2.0;
        int drawSize = (int)Math.round(2048.0 * this.zoom);
        if (ClientAccess.cityMapTextureLocation != null) {
            graphics.blit(ClientAccess.cityMapTextureLocation, (int)Math.round(mapX), (int)Math.round(mapZ), drawSize, drawSize, 0.0f, 0.0f, 2048, 2048, 2048, 2048);
            boolean isColoring = this.tool == Tool.BRUSH || this.tool == Tool.ERASER || this.tool == Tool.RECTANGLE;
            float pulse = isColoring ? 0.48f : (float)(Math.sin((double)System.currentTimeMillis() / 200.0) * 0.22 + 0.48);
            ClientZoneCache.render(graphics, (int)Math.round(mapX), (int)Math.round(mapZ), drawSize, drawSize, pulse);
        }
        RenderUtils.drawGradientBox((GuiGraphics)graphics, (int)0, (int)0, (int)mapLeft, (int)this.height, (int)-99875068, (int)-99218169);
        RenderUtils.drawGlassPanel((GuiGraphics)graphics, (int)3, (int)3, (int)(mapLeft - 7), (int)(this.height - 6), (int)-300544761, (int)0x33FFFFFF);
        graphics.fill(mapLeft - 2, 4, mapLeft - 1, this.height - 4, -39424);
        RenderUtils.drawScaledString((GuiGraphics)graphics, (Font)this.font, (String)"EGK MAPS - EDITOR ZONE", (int)7, (int)8, (int)-39424, (float)0.82f, (boolean)false);
        if (this.height >= 330) {
            String activeToolStr = this.toolName().toUpperCase();
            float toolScale = 0.7f;
            int toolWidth = (int)((float)this.font.width(activeToolStr) * toolScale);
            RenderUtils.drawScaledString((GuiGraphics)graphics, (Font)this.font, (String)activeToolStr, (int)(mapLeft - 10 - toolWidth), (int)9, (int)-16337196, (float)toolScale, (boolean)false);
        }
        if (mouseX >= mapLeft) {
            int worldX = this.screenToWorldX(mouseX, mapLeft, mapWidth);
            int worldZ = this.screenToWorldZ(mouseY);
            graphics.drawString(this.font, "X " + worldX + "  Z " + worldZ, mapLeft + 8, this.height - 14, -1, true);
            this.renderCursor(graphics, worldX, worldZ, mapLeft, mapWidth);
        }
        if (this.hexColor != null) {
            int colorX = this.hexColor.getOuterX() + this.hexColor.getOuterW() + 3;
            int colorY = this.hexColor.getOuterY();
            int colorW = this.height < 330 ? 12 : 15;
            int colorH = this.hexColor.getOuterH();
            int color = this.parseHexColor();
            if (color != 0) {
                graphics.fill(colorX, colorY, colorX + colorW, colorY + colorH, color);
                graphics.renderOutline(colorX, colorY, colorW, colorH, 0x33FFFFFF);
            }
        }
        super.render(graphics, mouseX, mouseY, partialTick);
        int statusY = Math.max(4, this.height - 25);
        String clipped = this.font.plainSubstrByWidth(this.status, Math.max(20, mapLeft - 14));
        graphics.drawString(this.font, clipped, 7, statusY, this.statusColor, false);
        if (this.confirmDiscard) {
            graphics.drawCenteredString(this.font, "ESC din nou: pierde draftul", mapLeft + mapWidth / 2, 12, -18611);
        }
        if (this.confirmClear) {
            graphics.drawCenteredString(this.font, "Apasa Clear din nou pentru stergere totala.", mapLeft + mapWidth / 2, 24, -38037);
        }
    }

    private void renderCursor(GuiGraphics graphics, int worldX, int worldZ, int mapLeft, int mapWidth) {
        if (this.tool == Tool.RECTANGLE) {
            if (this.painting) {
                int minX = Math.min(this.rectStartX, worldX);
                int maxX = Math.max(this.rectStartX, worldX);
                int minZ = Math.min(this.rectStartZ, worldZ);
                int maxZ = Math.max(this.rectStartZ, worldZ);
                int x1 = this.worldToScreenX(minX, mapLeft, mapWidth);
                int x2 = this.worldToScreenX(maxX + 1, mapLeft, mapWidth);
                int z1 = this.worldToScreenZ(minZ);
                int z2 = this.worldToScreenZ(maxZ + 1);
                graphics.renderOutline(x1, z1, x2 - x1, z2 - z1, -10102273);
                graphics.fill(x1, z1, x2, z2, 862312959);
            }
            return;
        }
        if (this.tool == Tool.SELECT) {
            int x1 = this.worldToScreenX(worldX, mapLeft, mapWidth);
            int x2 = this.worldToScreenX(worldX + 1, mapLeft, mapWidth);
            int z1 = this.worldToScreenZ(worldZ);
            int z2 = this.worldToScreenZ(worldZ + 1);
            graphics.renderOutline(x1, z1, x2 - x1, z2 - z1, -10102273);
            return;
        }
        if (this.tool != Tool.BRUSH && this.tool != Tool.ERASER) {
            return;
        }
        int minX = worldX - (this.brushSize - 1) / 2;
        int maxX = minX + this.brushSize - 1;
        int minZ = worldZ - (this.brushSize - 1) / 2;
        int maxZ = minZ + this.brushSize - 1;
        int x1 = this.worldToScreenX(minX, mapLeft, mapWidth);
        int x2 = this.worldToScreenX(maxX + 1, mapLeft, mapWidth);
        int z1 = this.worldToScreenZ(minZ);
        int z2 = this.worldToScreenZ(maxZ + 1);
        int color = this.tool == Tool.ERASER ? -38037 : -10102273;
        graphics.renderOutline(x1, z1, x2 - x1, z2 - z1, color);
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int worldZ;
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        int mapLeft = this.panelWidth();
        if (mouseX < (double)mapLeft) {
            return true;
        }
        int mapWidth = Math.max(1, this.width - mapLeft);
        int worldX = this.screenToWorldX(mouseX, mapLeft, mapWidth);
        if (!ZoneSnapshot.inBounds(worldX, worldZ = this.screenToWorldZ(mouseY))) {
            return true;
        }
        if (button == 1) {
            this.panning = true;
            return true;
        }
        if (button != 0) {
            return true;
        }
        if (this.selectedAreaId == 0 && this.tool != Tool.ERASER && this.tool != Tool.SELECT) {
            this.status = "Creeaza sau selecteaza o zona mai intai.";
            this.statusColor = -38037;
            return true;
        }
        switch (this.tool) {
            case BRUSH: 
            case ERASER: {
                this.draft.beginAction();
                this.painting = true;
                this.lastPaintX = worldX;
                this.lastPaintZ = worldZ;
                this.draft.stampSquare(worldX, worldZ, this.brushSize, this.tool == Tool.ERASER ? 0 : this.selectedAreaId);
                this.refreshPreview();
                ClientZoneCache.forceRebuildHighlight();
                break;
            }
            case RECTANGLE: {
                this.draft.beginAction();
                this.painting = true;
                this.rectStartX = worldX;
                this.rectStartZ = worldZ;
                break;
            }
            case SELECT: {
                int target = this.draft.snapshot().getAreaId(worldX, worldZ);
                if (target == 0) break;
                if (Screen.hasShiftDown()) {
                    if (this.selectedAreaId == 0) {
                        this.status = "Creeaza sau selecteaza o zona mai intai pentru umplere.";
                        this.statusColor = -38037;
                        break;
                    }
                    if (target == this.selectedAreaId) break;
                    this.draft.beginAction();
                    this.draft.fillConnected(worldX, worldZ, this.selectedAreaId);
                    this.draft.finishAction();
                    this.refreshPreview();
                    ClientZoneCache.forceRebuildHighlight();
                    break;
                }
                this.selectedAreaId = target;
                this.selectedTypeId = this.draft.snapshot().areas().get(target).typeId();
                this.syncFields();
            }
        }
        return true;
    }

    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        int mapLeft = this.panelWidth();
        int mapWidth = Math.max(1, this.width - mapLeft);
        if (this.panning && button == 1) {
            this.mapCenterX -= dragX / this.zoom;
            this.mapCenterZ -= dragY / this.zoom;
            return true;
        }
        if (this.painting && button == 0 && (this.tool == Tool.BRUSH || this.tool == Tool.ERASER)) {
            int worldX = this.screenToWorldX(mouseX, mapLeft, mapWidth);
            int worldZ = this.screenToWorldZ(mouseY);
            this.draft.stroke(this.lastPaintX, this.lastPaintZ, worldX, worldZ, this.brushSize, this.tool == Tool.ERASER ? 0 : this.selectedAreaId);
            this.lastPaintX = worldX;
            this.lastPaintZ = worldZ;
            this.refreshPreview();
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        this.panning = false;
        if (this.painting && button == 0) {
            if (this.tool == Tool.RECTANGLE) {
                int mapLeft = this.panelWidth();
                int mapWidth = Math.max(1, this.width - mapLeft);
                this.draft.fillRectangle(this.rectStartX, this.rectStartZ, this.screenToWorldX(mouseX, mapLeft, mapWidth), this.screenToWorldZ(mouseY), this.selectedAreaId);
            }
            this.painting = false;
            this.draft.finishAction();
            this.refreshPreview();
            ClientZoneCache.forceRebuildHighlight();
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        int mapLeft = this.panelWidth();
        if (mouseX < (double)mapLeft) {
            return super.mouseScrolled(mouseX, mouseY, delta);
        }
        this.zoom *= delta > 0.0 ? 1.18 : 0.8474576271186441;
        this.zoom = Math.max(0.08, Math.min(15.0, this.zoom));
        return true;
    }

    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 256) {
            if (this.draft.isDirty() && !this.confirmDiscard) {
                this.confirmDiscard = true;
                return true;
            }
            this.discardAndClose();
            return true;
        }
        if (!this.isAnyFieldFocused()) {
            if (keyCode == 66) {
                this.selectTool(Tool.BRUSH, "Pensula");
            } else if (keyCode == 69) {
                this.selectTool(Tool.ERASER, "Radiera");
            } else if (keyCode == 82) {
                this.selectTool(Tool.RECTANGLE, "Dreptunghi");
            } else if (keyCode == 83) {
                this.selectTool(Tool.SELECT, "Selectie");
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    public void onClose() {
        if (this.draft.isDirty() && !this.confirmDiscard) {
            this.confirmDiscard = true;
            return;
        }
        this.discardAndClose();
    }

    public void onCommitResult(boolean success, String message, long revision) {
        this.status = message;
        int n = this.statusColor = success ? -10230133 : -38037;
        if (success) {
            ClientZoneCache.clearDraftPreview();
            Minecraft.getInstance().setScreen(this.parent);
        } else {
            this.saving = false;
        }
    }

    private void newType() {
        try {
            this.draft.beginAction();
            this.selectedTypeId = this.draft.addType("Tip nou", "Regula noua", "Descriere", 0x33CCFF, 35);
            this.draft.finishAction();
            this.syncFields();
            this.refreshPreview();
        }
        catch (Exception e) {
            this.draft.abortAction();
            this.showError(e.getMessage());
        }
    }

    private void newArea() {
        if (this.selectedTypeId == 0) {
            this.showError("Nu exista un tip selectat.");
            return;
        }
        try {
            this.draft.beginAction();
            this.selectedAreaId = this.draft.addArea("Zona noua", this.selectedTypeId);
            this.draft.finishAction();
            this.syncFields();
            this.refreshPreview();
        }
        catch (Exception e) {
            this.draft.abortAction();
            this.showError(e.getMessage());
        }
    }

    private void applyMetadata() {
        try {
            int rgb = Integer.parseInt(this.hexColor.getValue().replace("#", ""), 16);
            int alpha = this.opacity.opacity();
            this.draft.beginAction();
            this.draft.updateType(this.selectedTypeId, this.typeName.getValue(), this.rule.getValue(), this.description.getValue(), rgb, alpha);
            if (this.selectedAreaId != 0) {
                this.draft.updateArea(this.selectedAreaId, this.areaName.getValue(), this.selectedTypeId);
            }
            this.draft.finishAction();
            this.refreshPreview();
            this.status = "Detaliile au fost aplicate in draft.";
            this.statusColor = -10230133;
        }
        catch (Exception e) {
            this.draft.abortAction();
            this.showError("Culoare, opacitate sau text invalid.");
        }
    }

    private void cycleType(int direction) {
        List<Integer> ids = this.draft.snapshot().types().keySet().stream().sorted().toList();
        this.selectedTypeId = ZoneEditorScreen.cycle(ids, this.selectedTypeId, direction);
        this.syncFields();
    }

    private void cycleArea(int direction) {
        List<Integer> ids = this.draft.snapshot().areas().keySet().stream().sorted().toList();
        this.selectedAreaId = ZoneEditorScreen.cycle(ids, this.selectedAreaId, direction);
        if (this.selectedAreaId != 0) {
            this.selectedTypeId = this.draft.snapshot().areas().get(this.selectedAreaId).typeId();
        }
        this.syncFields();
    }

    private static int cycle(List<Integer> ids, int current, int direction) {
        if (ids.isEmpty()) {
            return 0;
        }
        int index = ids.indexOf(current);
        if (index < 0) {
            index = 0;
        }
        return ids.get(Math.floorMod(index + direction, ids.size()));
    }

    private void syncFields() {
        ZoneSnapshot.ZoneArea area;
        if (this.typeName == null) {
            return;
        }
        this.isSyncing = true;
        ZoneSnapshot.ZoneType type = this.draft.snapshot().types().get(this.selectedTypeId);
        if (type != null) {
            this.typeName.setValue(type.name());
            this.rule.setValue(type.rule());
            this.description.setValue(type.description());
            this.hexColor.setValue(String.format("#%06X", type.rgb()));
            this.opacity.setOpacity(type.opacity());
        }
        this.areaName.setValue((area = this.draft.snapshot().areas().get(this.selectedAreaId)) == null ? "" : area.name());
        this.isSyncing = false;
        ClientZoneCache.setSelectedAreaId(this.selectedAreaId);
    }

    private void clearAll() {
        if (!this.confirmClear) {
            this.confirmClear = true;
            this.status = "Apasa Clear din nou pentru confirmare.";
            this.statusColor = -18611;
            return;
        }
        this.confirmClear = false;
        this.draft.beginAction();
        this.draft.clearAll();
        this.draft.finishAction();
        this.refreshPreview();
    }

    private void save() {
        if (this.saving) {
            return;
        }
        if (!this.draft.isDirty()) {
            this.status = "Nu exista modificari de publicat.";
            return;
        }
        try {
            byte[] encoded = ZoneCodec.encodeEdit(this.draft.toEditPayload());
            ModNetwork.sendToServer(new C2S_CommitZoneDraftPacket(encoded));
            this.status = "Se valideaza si se salveaza pe server...";
            this.statusColor = -10102273;
            this.saving = true;
        }
        catch (Exception e) {
            this.showError("Draft-ul este prea mare sau invalid.");
        }
    }

    private void refreshPreview() {
        Set<Integer> dirty = this.draft.getAndClearDirtyTiles();
        if (dirty.isEmpty()) {
            ClientZoneCache.installDraftPreview(this.draft.snapshot());
        } else {
            ClientZoneCache.updateDraftPreview(this.draft.snapshot(), dirty);
        }
    }

    private void updateActiveMetadataRealtime() {
        if (this.isSyncing || this.selectedTypeId == 0) {
            return;
        }
        try {
            String text = this.hexColor.getValue().replace("#", "").trim();
            if (text.length() == 6) {
                int rgbVal = Integer.parseInt(text, 16);
                int alpha = this.opacity != null ? this.opacity.opacity() : 35;
                this.draft.updateType(this.selectedTypeId, this.typeName.getValue(), this.rule.getValue(), this.description.getValue(), rgbVal, alpha);
                if (this.selectedAreaId != 0) {
                    this.draft.updateArea(this.selectedAreaId, this.areaName.getValue(), this.selectedTypeId);
                }
                this.refreshPreview();
            }
        }
        catch (Exception exception) {
            // empty catch block
        }
    }

    private void discardAndClose() {
        this.draft.discard();
        ClientZoneCache.clearDraftPreview();
        Minecraft.getInstance().setScreen(this.parent);
    }

    private int firstTypeId() {
        return this.draft.snapshot().types().keySet().stream().min(Comparator.naturalOrder()).orElse(0);
    }

    private int firstAreaId() {
        return this.draft.snapshot().areas().keySet().stream().min(Comparator.naturalOrder()).orElse(0);
    }

    private int screenToWorldX(double screenX, int mapLeft, int mapWidth) {
        return (int)Math.floor(this.mapCenterX + (screenX - ((double)mapLeft + (double)mapWidth / 2.0)) / this.zoom);
    }

    private int screenToWorldZ(double screenY) {
        return (int)Math.floor(this.mapCenterZ + (screenY - (double)this.height / 2.0) / this.zoom);
    }

    private int worldToScreenX(int worldX, int mapLeft, int mapWidth) {
        return (int)Math.round(((double)worldX - this.mapCenterX) * this.zoom + (double)mapLeft + (double)mapWidth / 2.0);
    }

    private int worldToScreenZ(int worldZ) {
        return (int)Math.round(((double)worldZ - this.mapCenterZ) * this.zoom + (double)this.height / 2.0);
    }

    private String toolName() {
        return switch (this.tool) {
            default -> throw new IncompatibleClassChangeError();
            case Tool.BRUSH -> "Pensula";
            case Tool.ERASER -> "Radiera";
            case Tool.RECTANGLE -> "Dreptunghi";
            case Tool.SELECT -> "Selectie";
        };
    }

    private boolean isAnyFieldFocused() {
        return this.typeName.isFocused() || this.rule.isFocused() || this.description.isFocused() || this.hexColor.isFocused() || this.areaName.isFocused();
    }

    private int panelWidth() {
        return Math.min(this.height < 330 ? 300 : 188, Math.max(80, this.width - 80));
    }

    private void showError(String message) {
        this.status = message == null ? "Operatie invalida." : message;
        this.statusColor = -38037;
    }

    private void deleteArea() {
        if (this.selectedAreaId == 0) {
            this.showError("Nu exista o zona selectata.");
            return;
        }
        if (this.confirmDeleteAreaId != this.selectedAreaId) {
            this.confirmDeleteAreaId = this.selectedAreaId;
            this.status = "Apasa Sterge zona din nou. Suprafata ei va fi curatata.";
            this.statusColor = -18611;
            return;
        }
        this.draft.beginAction();
        this.draft.deleteArea(this.selectedAreaId);
        this.draft.finishAction();
        this.confirmDeleteAreaId = 0;
        this.selectedAreaId = this.firstAreaId();
        if (this.selectedAreaId != 0) {
            this.selectedTypeId = this.draft.snapshot().areas().get(this.selectedAreaId).typeId();
        }
        this.syncFields();
        this.refreshPreview();
    }

    private void deleteType() {
        if (this.selectedTypeId == 0) {
            this.showError("Nu exista un tip selectat.");
            return;
        }
        if (this.confirmDeleteTypeId != this.selectedTypeId) {
            this.confirmDeleteTypeId = this.selectedTypeId;
            this.status = "Apasa Sterge tip din nou. Tipul trebuie sa nu fie folosit.";
            this.statusColor = -18611;
            return;
        }
        try {
            this.draft.beginAction();
            this.draft.deleteType(this.selectedTypeId);
            this.draft.finishAction();
            this.confirmDeleteTypeId = 0;
            this.selectedTypeId = this.firstTypeId();
            this.syncFields();
            this.refreshPreview();
        }
        catch (Exception exception) {
            this.draft.abortAction();
            this.showError(exception.getMessage());
        }
    }

    private int parseHexColor() {
        try {
            String text = this.hexColor.getValue().replace("#", "").trim();
            if (text.length() == 6) {
                return Integer.parseInt(text, 16) | 0xFF000000;
            }
        }
        catch (NumberFormatException numberFormatException) {
            // empty catch block
        }
        return 0;
    }

    private void toggleOnlyUncolored() {
        boolean newVal = !this.draft.isOnlyUncolored();
        this.draft.setOnlyUncolored(newVal);
        if (this.protectButton != null) {
            this.protectButton.withAccentColor(newVal ? -16337196 : 0x33FFFFFF);
        }
    }

    public void mergeExternalUpdate(ZoneSnapshot newSnapshot) {
        this.draft.mergeExternalUpdate(newSnapshot);
        if (!this.draft.snapshot().types().containsKey(this.selectedTypeId)) {
            this.selectedTypeId = this.firstTypeId();
        }
        if (!this.draft.snapshot().areas().containsKey(this.selectedAreaId)) {
            this.selectedAreaId = this.firstAreaId();
        }
        this.syncFields();
        ClientZoneCache.installDraftPreview(this.draft.snapshot());
        this.status = "Zonele au fost actualizate in timp real de alt admin.";
        this.statusColor = -16337196;
    }

    private static enum Tool {
        BRUSH,
        ERASER,
        RECTANGLE,
        SELECT;

    }

    private static final class OpacitySlider
    extends AbstractSliderButton {
        private final Runnable onChange;

        private OpacitySlider(int x, int y, int width, int height, int opacity, Runnable onChange) {
            super(x, y, width, height, (Component)Component.empty(), (double)opacity / 100.0);
            this.onChange = onChange;
            this.updateMessage();
        }

        private int opacity() {
            return (int)Math.round(this.value * 100.0);
        }

        private void setOpacity(int opacity) {
            this.value = (double)Math.max(0, Math.min(100, opacity)) / 100.0;
            this.updateMessage();
        }

        protected void updateMessage() {
            this.setMessage((Component)Component.literal((String)(this.opacity() + "%")));
        }

        protected void applyValue() {
            if (this.onChange != null) {
                this.onChange.run();
            }
        }

        public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            int border = this.isHoveredOrFocused() ? -39424 : 0x33FFFFFF;
            RenderUtils.drawGlassPanel((GuiGraphics)graphics, (int)this.getX(), (int)this.getY(), (int)this.width, (int)this.height, (int)-871233018, (int)border);
            RenderUtils.drawProgressBar((GuiGraphics)graphics, (int)(this.getX() + 4), (int)(this.getY() + this.height - 5), (int)(this.width - 8), (int)2, (float)((float)this.value), (int)0x55000000, (int)-39424, (int)-21760);
            RenderUtils.drawCenteredScaledString((GuiGraphics)graphics, (Font)Minecraft.getInstance().font, (String)this.getMessage().getString(), (int)(this.getX() + this.width / 2), (int)(this.getY() + 2), (int)-1, (float)0.68f);
        }
    }
}
