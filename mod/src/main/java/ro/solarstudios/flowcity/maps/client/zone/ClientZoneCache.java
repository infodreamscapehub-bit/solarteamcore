package ro.solarstudios.flowcity.maps.client.zone;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import ro.solarstudios.flowcity.maps.EMaps;
import ro.solarstudios.flowcity.maps.client.gui.ZoneEditorScreen;
import ro.solarstudios.flowcity.maps.zone.ZoneCodec;
import ro.solarstudios.flowcity.maps.zone.ZoneSnapshot;

public final class ClientZoneCache {
    private static ZoneSnapshot snapshot = ZoneSnapshot.emptyWithDefaults();
    private static ZoneSnapshot draftPreview;
    private static String dimension;
    private static boolean canEdit;
    private static boolean zonesVisible;
    private static byte[][] incomingParts;
    private static long incomingRevision;
    private static String incomingDimension;
    private static boolean hasSnapshot;
    private static DynamicTexture overlayTexture;
    private static ResourceLocation overlayLocation;
    private static DynamicTexture highlightTexture;
    private static ResourceLocation highlightLocation;
    private static int hoveredAreaId;
    private static boolean overlayDirty;
    private static boolean highlightDirty;
    private static int selectedAreaId;
    private static final Map<Integer, Set<Integer>> areaToTiles;

    private static void rebuildAreaTileIndex() {
        areaToTiles.clear();
        ZoneSnapshot active = ClientZoneCache.activeSnapshot();
        for (Map.Entry<Integer, short[]> entry : active.tiles().entrySet()) {
            short[] cells;
            int tileKey = entry.getKey();
            for (short cell : cells = entry.getValue()) {
                int areaId = Short.toUnsignedInt(cell);
                if (areaId == 0) continue;
                areaToTiles.computeIfAbsent(areaId, k -> new HashSet()).add(tileKey);
            }
        }
    }

    public static void setSelectedAreaId(int areaId) {
        if (selectedAreaId != areaId) {
            selectedAreaId = areaId;
            ClientZoneCache.rebuildHighlight();
        }
    }

    public static void forceRebuildHighlight() {
        ClientZoneCache.rebuildHighlight();
    }

    private ClientZoneCache() {
    }

    public static ZoneSnapshot snapshotCopy() {
        return snapshot.copy();
    }

    public static List<ZoneSnapshot.ZoneType> visibleTypes() {
        return List.copyOf(ClientZoneCache.activeSnapshot().types().values());
    }

    public static boolean canEdit() {
        return canEdit;
    }

    public static void setCanEdit(boolean value) {
        canEdit = value;
    }

    public static boolean zonesVisible() {
        return zonesVisible;
    }

    public static void setZonesVisible(boolean value) {
        zonesVisible = value;
    }

    public static int hoveredAreaId() {
        return hoveredAreaId;
    }

    public static ZoneSnapshot.ZoneArea hoveredArea() {
        return ClientZoneCache.activeSnapshot().areas().get(hoveredAreaId);
    }

    public static ZoneSnapshot.ZoneType hoveredType() {
        ZoneSnapshot.ZoneArea area = ClientZoneCache.hoveredArea();
        return area == null ? null : ClientZoneCache.activeSnapshot().types().get(area.typeId());
    }

    public static void acceptPart(String packetDimension, long revision, int index, int total, byte[] data) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || !minecraft.level.dimension().location().toString().equals(packetDimension)) {
            return;
        }
        if (hasSnapshot && dimension.equals(packetDimension) && revision <= snapshot.revision()) {
            return;
        }
        if (incomingParts != null && incomingDimension.equals(packetDimension) && revision < incomingRevision) {
            return;
        }
        if (incomingParts == null || incomingRevision != revision || !incomingDimension.equals(packetDimension) || incomingParts.length != total) {
            incomingParts = new byte[total][];
            incomingRevision = revision;
            incomingDimension = packetDimension;
        }
        if (index < 0 || index >= incomingParts.length || data == null || data.length == 0) {
            return;
        }
        ClientZoneCache.incomingParts[index] = (byte[])data.clone();
        int totalBytes = 0;
        for (byte[] part : incomingParts) {
            if (part == null) {
                return;
            }
            if ((totalBytes += part.length) <= 0xC00000) continue;
            ClientZoneCache.resetAssembly();
            return;
        }
        byte[] assembled = new byte[totalBytes];
        int offset = 0;
        for (byte[] part : incomingParts) {
            System.arraycopy(part, 0, assembled, offset, part.length);
            offset += part.length;
        }
        ClientZoneCache.resetAssembly();
        try {
            ZoneSnapshot decoded = ZoneCodec.decodeSnapshot(assembled);
            if (decoded.revision() != revision) {
                throw new IllegalArgumentException("Zone revision mismatch");
            }
            snapshot = decoded;
            dimension = packetDimension;
            hasSnapshot = true;
            hoveredAreaId = 0;
            Screen screen = minecraft.screen;
            if (screen instanceof ZoneEditorScreen) {
                ZoneEditorScreen editorScreen = (ZoneEditorScreen)screen;
                editorScreen.mergeExternalUpdate(decoded);
            } else {
                ClientZoneCache.rebuildAreaTileIndex();
                ClientZoneCache.rebuildOverlay();
                ClientZoneCache.rebuildHighlight();
            }
        }
        catch (Exception e) {
            EMaps.LOGGER.error("[eMaps] Snapshot de zone invalid primit de client.", (Throwable)e);
        }
    }

    public static void handleCommitResult(boolean success, String message, long revision) {
        Minecraft minecraft = Minecraft.getInstance();
        Screen screen = minecraft.screen;
        if (screen instanceof ZoneEditorScreen) {
            ZoneEditorScreen editor = (ZoneEditorScreen)screen;
            editor.onCommitResult(success, message, revision);
        } else if (minecraft.player != null) {
            minecraft.player.displayClientMessage((Component)Component.literal((String)message), false);
        }
    }

    public static void updateHover(int worldX, int worldZ) {
        int next;
        int n = next = zonesVisible ? ClientZoneCache.activeSnapshot().getAreaId(worldX, worldZ) : 0;
        if (next != hoveredAreaId) {
            hoveredAreaId = next;
            ClientZoneCache.rebuildHighlight();
        }
    }

    public static void render(GuiGraphics graphics, int x, int y, int width, int height, float hoverAlpha) {
        int targetArea;
        if (!zonesVisible) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || !minecraft.level.dimension().location().toString().equals(dimension)) {
            return;
        }
        if (overlayDirty && overlayTexture != null) {
            overlayTexture.upload();
            overlayTexture.setFilter(false, false);
            overlayDirty = false;
        }
        if (highlightDirty && highlightTexture != null) {
            highlightTexture.upload();
            highlightTexture.setFilter(false, false);
            highlightDirty = false;
        }
        if (overlayLocation == null) {
            return;
        }
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor((float)1.0f, (float)1.0f, (float)1.0f, (float)1.0f);
        graphics.blit(overlayLocation, x, y, width, height, 0.0f, 0.0f, 2048, 2048, 2048, 2048);
        int n = targetArea = hoveredAreaId != 0 ? hoveredAreaId : selectedAreaId;
        if (targetArea != 0 && highlightLocation != null && hoverAlpha > 0.001f) {
            RenderSystem.setShaderColor((float)1.0f, (float)1.0f, (float)1.0f, (float)Math.min(0.55f, hoverAlpha));
            graphics.blit(highlightLocation, x, y, width, height, 0.0f, 0.0f, 2048, 2048, 2048, 2048);
        }
        RenderSystem.setShaderColor((float)1.0f, (float)1.0f, (float)1.0f, (float)1.0f);
        RenderSystem.disableBlend();
    }

    public static void installDraftPreview(ZoneSnapshot draft) {
        draftPreview = draft.copy();
        hoveredAreaId = 0;
        ClientZoneCache.rebuildAreaTileIndex();
        ClientZoneCache.rebuildOverlay();
        ClientZoneCache.rebuildHighlight();
    }

    public static void clearDraftPreview() {
        draftPreview = null;
        hoveredAreaId = 0;
        selectedAreaId = 0;
        ClientZoneCache.rebuildAreaTileIndex();
        ClientZoneCache.rebuildOverlay();
        ClientZoneCache.rebuildHighlight();
    }

    public static void clear() {
        snapshot = ZoneSnapshot.emptyWithDefaults();
        draftPreview = null;
        dimension = "";
        canEdit = false;
        hasSnapshot = false;
        hoveredAreaId = 0;
        selectedAreaId = 0;
        areaToTiles.clear();
        ClientZoneCache.resetAssembly();
        ClientZoneCache.closeTextures();
    }

    private static void rebuildOverlay() {
        ClientZoneCache.ensureTextures();
        NativeImage image = overlayTexture.getPixels();
        if (image == null) {
            return;
        }
        image.fillRect(0, 0, 2048, 2048, 0);
        ZoneSnapshot rendered = ClientZoneCache.activeSnapshot();
        for (Map.Entry<Integer, short[]> entry : rendered.tiles().entrySet()) {
            int baseX = ZoneSnapshot.tileX(entry.getKey()) * 16;
            int baseZ = ZoneSnapshot.tileZ(entry.getKey()) * 16;
            short[] cells = entry.getValue();
            for (int index = 0; index < cells.length; ++index) {
                ZoneSnapshot.ZoneType type;
                int areaId = Short.toUnsignedInt(cells[index]);
                ZoneSnapshot.ZoneArea area = rendered.areas().get(areaId);
                ZoneSnapshot.ZoneType zoneType = type = area == null ? null : rendered.types().get(area.typeId());
                if (type == null) continue;
                image.setPixelRGBA(baseX + (index & 0xF), baseZ + (index >>> 4), ClientZoneCache.toAbgr(type.rgb(), type.opacity()));
            }
        }
        overlayDirty = true;
    }

    public static void rebuildOverlayTiles(Collection<Integer> tileKeys) {
        ClientZoneCache.ensureTextures();
        NativeImage image = overlayTexture.getPixels();
        if (image == null) {
            return;
        }
        ZoneSnapshot rendered = ClientZoneCache.activeSnapshot();
        for (int key : tileKeys) {
            int baseX = ZoneSnapshot.tileX(key) * 16;
            int baseZ = ZoneSnapshot.tileZ(key) * 16;
            for (int dz = 0; dz < 16; ++dz) {
                for (int dx = 0; dx < 16; ++dx) {
                    image.setPixelRGBA(baseX + dx, baseZ + dz, 0);
                }
            }
            short[] cells = rendered.tiles().get(key);
            if (cells == null) continue;
            for (int index = 0; index < cells.length; ++index) {
                ZoneSnapshot.ZoneType type;
                int areaId = Short.toUnsignedInt(cells[index]);
                ZoneSnapshot.ZoneArea area = rendered.areas().get(areaId);
                ZoneSnapshot.ZoneType zoneType = type = area == null ? null : rendered.types().get(area.typeId());
                if (type == null) continue;
                image.setPixelRGBA(baseX + (index & 0xF), baseZ + (index >>> 4), ClientZoneCache.toAbgr(type.rgb(), type.opacity()));
            }
        }
        overlayDirty = true;
    }

    public static void updateDraftPreview(ZoneSnapshot draft, Collection<Integer> tileKeys) {
        draftPreview = draft;
        hoveredAreaId = 0;
        for (int tileKey : tileKeys) {
            Iterator<Set<Integer>> it = areaToTiles.values().iterator();
            while (it.hasNext()) {
                Set<Integer> tiles = it.next();
                tiles.remove(tileKey);
                if (!tiles.isEmpty()) continue;
                it.remove();
            }
            short[] cells = draft.tiles().get(tileKey);
            if (cells == null) continue;
            for (short cell : cells) {
                int areaId = Short.toUnsignedInt(cell);
                if (areaId == 0) continue;
                areaToTiles.computeIfAbsent(areaId, k -> new HashSet()).add(tileKey);
            }
        }
        ClientZoneCache.rebuildOverlayTiles(tileKeys);
    }

    private static void rebuildHighlight() {
        int targetArea;
        ClientZoneCache.ensureTextures();
        NativeImage image = highlightTexture.getPixels();
        if (image == null) {
            return;
        }
        image.fillRect(0, 0, 2048, 2048, 0);
        int n = targetArea = hoveredAreaId != 0 ? hoveredAreaId : selectedAreaId;
        if (targetArea != 0) {
            Set<Integer> tiles;
            ZoneSnapshot.ZoneType type;
            ZoneSnapshot rendered = ClientZoneCache.activeSnapshot();
            ZoneSnapshot.ZoneArea area = rendered.areas().get(targetArea);
            ZoneSnapshot.ZoneType zoneType = type = area == null ? null : rendered.types().get(area.typeId());
            if (type != null && (tiles = areaToTiles.get(targetArea)) != null) {
                for (int tileKey : tiles) {
                    short[] cells = rendered.tiles().get(tileKey);
                    if (cells == null) continue;
                    int baseX = ZoneSnapshot.tileX(tileKey) * 16;
                    int baseZ = ZoneSnapshot.tileZ(tileKey) * 16;
                    for (int index = 0; index < cells.length; ++index) {
                        if (Short.toUnsignedInt(cells[index]) != targetArea) continue;
                        image.setPixelRGBA(baseX + (index & 0xF), baseZ + (index >>> 4), ClientZoneCache.toAbgr(type.rgb(), 100));
                    }
                }
            }
        }
        highlightDirty = true;
    }

    private static int toAbgr(int rgb, int opacityPercent) {
        int alpha = Math.round(255.0f * (float)opacityPercent / 100.0f);
        int red = rgb >>> 16 & 0xFF;
        int green = rgb >>> 8 & 0xFF;
        int blue = rgb & 0xFF;
        return alpha << 24 | blue << 16 | green << 8 | red;
    }

    private static ZoneSnapshot activeSnapshot() {
        return draftPreview == null ? snapshot : draftPreview;
    }

    private static void ensureTextures() {
        if (overlayTexture == null) {
            overlayTexture = new DynamicTexture(2048, 2048, false);
            overlayLocation = Minecraft.getInstance().getTextureManager().register("emaps_zone_overlay", overlayTexture);
        }
        if (highlightTexture == null) {
            highlightTexture = new DynamicTexture(2048, 2048, false);
            highlightLocation = Minecraft.getInstance().getTextureManager().register("emaps_zone_highlight", highlightTexture);
        }
    }

    private static void closeTextures() {
        if (overlayLocation != null) {
            Minecraft.getInstance().getTextureManager().release(overlayLocation);
        }
        if (highlightLocation != null) {
            Minecraft.getInstance().getTextureManager().release(highlightLocation);
        }
        if (overlayTexture != null) {
            overlayTexture.close();
        }
        if (highlightTexture != null) {
            highlightTexture.close();
        }
        overlayTexture = null;
        highlightTexture = null;
        overlayLocation = null;
        highlightLocation = null;
    }

    private static void resetAssembly() {
        incomingParts = null;
        incomingRevision = -1L;
        incomingDimension = "";
    }

    static {
        dimension = "";
        zonesVisible = false;
        incomingRevision = -1L;
        incomingDimension = "";
        overlayDirty = false;
        highlightDirty = false;
        selectedAreaId = 0;
        areaToTiles = new HashMap<Integer, Set<Integer>>();
    }
}
