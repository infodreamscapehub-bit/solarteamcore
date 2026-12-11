package ro.solarstudios.flowcity.maps.client.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import it.unimi.dsi.fastutil.ints.Int2FloatMap;
import it.unimi.dsi.fastutil.ints.Int2FloatOpenHashMap;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.phys.Vec3;
import ro.solarstudios.flowcity.maps.client.ClientAccess;
import ro.solarstudios.flowcity.maps.client.ClientMapCache;
import ro.solarstudios.flowcity.maps.client.gui.MinimapOverlay;
import ro.solarstudios.flowcity.maps.client.gui.ZoneEditorScreen;
import ro.solarstudios.flowcity.maps.client.zone.ClientZoneCache;
import ro.solarstudios.flowcity.maps.network.ModNetwork;
import ro.solarstudios.flowcity.maps.network.packet.C2S_AddWaypointPacket;
import ro.solarstudios.flowcity.maps.network.packet.C2S_DeleteWaypointPacket;
import ro.solarstudios.flowcity.maps.network.packet.S2C_SyncWaypointsPacket;
import ro.solarstudios.flowcity.maps.zone.ZoneSnapshot;
import ro.solarstudios.flowcity.maps.ui.ShopRenderUtils;
import org.joml.Matrix4f;

public class FullMapScreen
extends Screen {
    private static final ResourceLocation MAP_ICONS = new ResourceLocation("textures/map/map_icons.png");
    private static final ResourceLocation WAYPOINT_ICONS = new ResourceLocation("flowcitycore", "textures/maps/waypoint_icons.png");
    private static final ResourceLocation ICON_TRASH = new ResourceLocation("flowcitycore", "textures/maps/icons/trash_can.png");
    private static final ResourceLocation ICON_EDIT = new ResourceLocation("flowcitycore", "textures/maps/icons/edit_pen.png");
    private static final ResourceLocation ICON_GPS_PIN = new ResourceLocation("flowcitycore", "textures/maps/icons/gps_pin.png");
    private static final ResourceLocation ICON_GPS_CANCEL = new ResourceLocation("flowcitycore", "textures/maps/icons/gps_cancel.png");
    private static final ResourceLocation ICON_PLUS = new ResourceLocation("flowcitycore", "textures/maps/icons/add_plus.png");
    private static final ResourceLocation ICON_TELEPORT = new ResourceLocation("flowcitycore", "textures/maps/icons/teleport.png");
    private static final ResourceLocation ICON_USER = new ResourceLocation("flowcitycore", "textures/maps/icons/user.png");
    private static final ResourceLocation ICON_SHIELD = new ResourceLocation("flowcitycore", "textures/maps/icons/shield.png");
    private static final ResourceLocation ICON_SERVER = new ResourceLocation("flowcitycore", "textures/maps/icons/server_globe.png");
    private double mapCenterX;
    private double mapCenterZ;
    private double targetMapCenterX;
    private double targetMapCenterZ;
    private double zoomScale = 0.5;
    private boolean firstInit = true;
    private boolean isDragging = false;
    private double lastDragMouseX;
    private double lastDragMouseY;
    private boolean showPopup = false;
    private double popupMouseX;
    private double popupMouseY;
    private double clickedWorldX;
    private double clickedWorldZ;
    private S2C_SyncWaypointsPacket.WaypointEntry rightClickedWaypoint = null;
    private boolean showEditDialog = false;
    private S2C_SyncWaypointsPacket.WaypointEntry editingWaypoint = null;
    private char selectedColorCode = (char)98;
    private int editType = 0;
    private int selectedIconIndex = -1;
    private boolean showItemPicker = false;
    private String selectedCustomItem = "";
    private final List<ItemStack> playerInventoryItems = new ArrayList<ItemStack>();
    private float plusIconHoverProgress = 0.0f;
    private final float[] iconHoverProgress = new float[30];
    private final int[] boxScrollOffset = new int[3];
    private EditBox nameInput;
    private EditBox searchInput;
    private final List<S2C_SyncWaypointsPacket.WaypointEntry> cachedSidebarWaypoints0 = new ArrayList<S2C_SyncWaypointsPacket.WaypointEntry>();
    private final List<S2C_SyncWaypointsPacket.WaypointEntry> cachedSidebarWaypoints1 = new ArrayList<S2C_SyncWaypointsPacket.WaypointEntry>();
    private boolean sidebarCacheDirty = true;
    private String lastSearchQuery = "";
    private int lastWaypointsVersion = -1;
    private long popupOpenTime = 0L;
    private final float[] popupHoverProgress = new float[4];
    private long dialogOpenTime = 0L;
    private int errorShakeTicks = 0;
    private float saveHoverProgress = 0.0f;
    private float cancelHoverProgress = 0.0f;
    private float hideWpsHoverProgress = 0.0f;
    private float hideFullMapHoverProgress = 0.0f;
    private float hideMinimapHoverProgress = 0.0f;
    private float zoneHoverProgress = 0.0f;
    private final long screenOpenTime = System.currentTimeMillis();
    private final float[] colorHoverProgress = new float[20];
    private final Int2FloatMap waypointHoverProgress = new Int2FloatOpenHashMap();
    private final Int2FloatMap sidebarItemHoverProgress = new Int2FloatOpenHashMap();
    private S2C_SyncWaypointsPacket.WaypointEntry lastTooltipWaypoint = null;
    private float tooltipProgress = 0.0f;
    private double lastTooltipMouseX = 0.0;
    private double lastTooltipMouseY = 0.0;
    private long lastWaypointClickTime = 0L;
    private int lastClickedWaypointId = -1;
    private static final int[] PALETTE_COLORS = new int[]{-13382401, -52429, -13369515, -4557, -3394561, -30669, -16777046, -16733696, -16733526, -8388608, -5635926, -5592406, -11184811, -11184641, -1, -16711809, -38476, -11861886, -16640, -2354116};
    private static final char[] PALETTE_CODES = new char[]{'b', 'c', 'a', 'e', 'd', '6', '1', '2', '3', '4', '5', '7', '8', '9', 'f', 'g', 'h', 'i', 'j', 'p'};
    private static final String NORMAL_CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz";
    private static final String SMALL_CAPS = "\u1d00\u0299\u1d04\u1d05\u1d07\u0493\u0262\u029c\u026a\u1d0a\u1d0b\u029f\u1d0d\u0274\u1d0f\u1d18\u01eb\u0280\ua731\u1d1b\u1d1c\u1d20\u1d21x\u028f\u1d22\u1d00\u0299\u1d04\u1d05\u1d07\u0493\u0262\u029c\u026a\u1d0a\u1d0b\u029f\u1d0d\u0274\u1d0f\u1d18\u01eb\u0280\ua731\u1d1b\u1d1c\u1d20\u1d21x\u028f\u1d22";

    private void refreshPlayerInventoryItems() {
        this.playerInventoryItems.clear();
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        HashSet<Item> addedItems = new HashSet<Item>();
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); ++i) {
            Item item;
            ItemStack stack = inv.getItem(i);
            if (stack.isEmpty() || !addedItems.add(item = stack.getItem())) continue;
            this.playerInventoryItems.add(new ItemStack((ItemLike)item));
        }
    }

    public FullMapScreen() {
        super((Component)Component.literal((String)"Harta Oras"));
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            this.mapCenterX = player.getX();
            this.mapCenterZ = player.getZ();
        } else {
            this.mapCenterX = 0.0;
            this.mapCenterZ = 0.0;
        }
        this.targetMapCenterX = this.mapCenterX;
        this.targetMapCenterZ = this.mapCenterZ;
    }

    protected void init() {
        Minecraft mc;
        double initGuiScale;
        super.init();
        ClientAccess.initMapTexture();
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && Minecraft.getInstance().level != null) {
            ClientMapCache.forceRescanAround(Minecraft.getInstance().level, player.blockPosition(), 5);
        }
        if ((initGuiScale = (mc = Minecraft.getInstance()).getWindow().getGuiScale()) <= 0.0) {
            initGuiScale = 1.0;
        }
        double initMapGuiScale = Math.min(3.0, initGuiScale);
        int virtualW = (int)((double)mc.getWindow().getWidth() / initMapGuiScale);
        int virtualH = (int)((double)mc.getWindow().getHeight() / initMapGuiScale);
        if (this.firstInit) {
            this.firstInit = false;
            double minZoom = (double)virtualH / 2048.0;
            double zoomFactor = Math.pow(15.0 / minZoom, 0.05);
            this.zoomScale = 15.0 / Math.pow(zoomFactor, 10.0);
        }
        String oldText = this.nameInput != null ? this.nameInput.getValue() : "";
        this.nameInput = new ModernEditBox(this.font, virtualW / 2 - 80, virtualH / 2 - 25, 160, 16, "Nume punct...", 410.0f);
        this.nameInput.setMaxLength(32);
        this.nameInput.setValue(oldText);
        this.nameInput.setVisible(this.showEditDialog);
        this.addRenderableWidget(this.nameInput);
        String oldSearch = this.searchInput != null ? this.searchInput.getValue() : "";
        this.searchInput = new ModernEditBox(this.font, 8, 34, 79, 12, " Cauta...", 110.0f);
        this.searchInput.setMaxLength(16);
        this.searchInput.setValue(oldSearch);
        this.searchInput.setVisible(!this.showEditDialog);
        this.addRenderableWidget(this.searchInput);
    }

    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        int btnMiniText;
        int btnMiniBorder;
        int btnMiniBg;
        boolean isMiniVisible;
        int btnHartaText;
        int btnHartaBorder;
        int btnHartaBg;
        boolean isHartaVisible;
        int btnLimitText;
        int btnLimitBorder;
        int btnLimitBg;
        boolean hoverPlus;
        String currentQuery;
        float fadeProgress = (float)(System.currentTimeMillis() - this.screenOpenTime) / 250.0f;
        if (fadeProgress > 1.0f) {
            fadeProgress = 1.0f;
        } else if (fadeProgress < 0.0f) {
            fadeProgress = 0.0f;
        }
        RenderSystem.setShaderColor((float)1.0f, (float)1.0f, (float)1.0f, (float)fadeProgress);
        this.renderBackground(guiGraphics);
        Minecraft mc = Minecraft.getInstance();
        double guiScale = mc.getWindow().getGuiScale();
        if (guiScale <= 0.0) {
            guiScale = 1.0;
        }
        double mapGuiScale = Math.min(3.0, guiScale);
        float finalScale = (float)(mapGuiScale / guiScale);
        int w = (int)((double)mc.getWindow().getWidth() / mapGuiScale);
        int h = (int)((double)mc.getWindow().getHeight() / mapGuiScale);
        mouseX = (int)((float)mouseX / finalScale);
        mouseY = (int)((float)mouseY / finalScale);
        guiGraphics.pose().pushPose();
        guiGraphics.pose().scale(finalScale, finalScale, 1.0f);
        if (fadeProgress < 1.0f) {
            float scaleMod = 1.0f - (1.0f - fadeProgress) * 0.08f;
            guiGraphics.pose().translate((float)w / 2.0f, (float)h / 2.0f, 0.0f);
            guiGraphics.pose().scale(scaleMod, scaleMod, 1.0f);
            guiGraphics.pose().translate((float)(-w) / 2.0f, (float)(-h) / 2.0f, 0.0f);
        }
        guiGraphics.fill(0, 0, w, h, -15658735);
        double lerpSpeed = 0.15;
        this.mapCenterX = Math.abs(this.targetMapCenterX - this.mapCenterX) > 0.05 ? (this.mapCenterX += (this.targetMapCenterX - this.mapCenterX) * lerpSpeed) : this.targetMapCenterX;
        this.mapCenterZ = Math.abs(this.targetMapCenterZ - this.mapCenterZ) > 0.05 ? (this.mapCenterZ += (this.targetMapCenterZ - this.mapCenterZ) * lerpSpeed) : this.targetMapCenterZ;
        double mapX = (-1024.0 - this.mapCenterX) * this.zoomScale + (double)w / 2.0;
        double mapZ = (-1024.0 - this.mapCenterZ) * this.zoomScale + (double)h / 2.0;
        double mapWidth = 2048.0 * this.zoomScale;
        double mapHeight = 2048.0 * this.zoomScale;
        int intMapX = (int)Math.round(mapX);
        int intMapZ = (int)Math.round(mapZ);
        int intMapW = (int)Math.round(mapWidth);
        int intMapH = (int)Math.round(mapHeight);
        double minZoom = (double)h / 2048.0;
        double zoomFactor = Math.pow(15.0 / minZoom, 0.05);
        double thresholdZoom = 15.0 / Math.pow(zoomFactor, 15.0);
        if (ClientAccess.cityMapTextureLocation != null) {
            if (ClientAccess.cityMapTexture != null) {
                ClientAccess.cityMapTexture.setFilter(this.zoomScale < thresholdZoom, false);
            }
            guiGraphics.blit(ClientAccess.cityMapTextureLocation, intMapX, intMapZ, intMapW, intMapH, 0.0f, 0.0f, 2048, 2048, 2048, 2048);
            int zoneWorldX = (int)Math.floor(this.mapCenterX + ((double)mouseX - (double)w / 2.0) / this.zoomScale);
            int zoneWorldZ = (int)Math.floor(this.mapCenterZ + ((double)mouseY - (double)h / 2.0) / this.zoomScale);
            ClientZoneCache.updateHover(zoneWorldX, zoneWorldZ);
            float zoneHoverTarget = ClientZoneCache.hoveredAreaId() == 0 ? 0.0f : 1.0f;
            this.zoneHoverProgress += (zoneHoverTarget - this.zoneHoverProgress) * 0.2f;
            ClientZoneCache.render(guiGraphics, intMapX, intMapZ, intMapW, intMapH, this.zoneHoverProgress);
            if (ClientAccess.activeGPSWaypoint != null && Minecraft.getInstance().player != null) {
                LocalPlayer player = Minecraft.getInstance().player;
                List<Vec3> route = ClientAccess.activeRoute;
                int neonColor = -2080513;
                int outlineColor = -16777216;
                if (route.isEmpty()) {
                    double pX = this.getWaypointScreenX(player.getX());
                    double pZ = this.getWaypointScreenZ(player.getZ());
                    double tX = this.getWaypointScreenX(ClientAccess.activeGPSWaypoint.x());
                    double tZ = this.getWaypointScreenZ(ClientAccess.activeGPSWaypoint.z());
                    double dx = tX - pX;
                    double dz = tZ - pZ;
                    double distance = Math.sqrt(dx * dx + dz * dz);
                    int screenW = guiGraphics.guiWidth();
                    int screenH = guiGraphics.guiHeight();
                    for (double d = 0.0; d < distance; d += 8.0) {
                        double ratio = d / distance;
                        double dotX = pX + dx * ratio;
                        double dotZ = pZ + dz * ratio;
                        if (dotX < -10.0 || dotX > (double)(screenW + 10) || dotZ < -10.0 || dotZ > (double)(screenH + 10)) continue;
                        guiGraphics.fill((int)dotX - 2, (int)dotZ - 2, (int)dotX + 2, (int)dotZ + 2, outlineColor);
                        guiGraphics.fill((int)dotX - 1, (int)dotZ - 1, (int)dotX + 1, (int)dotZ + 1, neonColor);
                    }
                } else {
                    Vec3 pPos;
                    Vec3 realStart = pPos = new Vec3(player.getX(), player.getY(), player.getZ());
                    if (route.size() >= 3) {
                        Vec3 n0 = route.get(0);
                        Vec3 n1 = route.get(1);
                        double vx = n1.x - n0.x;
                        double vz = n1.z - n0.z;
                        double lenSq = vx * vx + vz * vz;
                        if (lenSq > 0.0) {
                            double wx = pPos.x - n0.x;
                            double wz = pPos.z - n0.z;
                            double t = Math.max(0.0, Math.min(1.0, (wx * vx + wz * vz) / lenSq));
                            Vec3 proj = new Vec3(n0.x + t * vx, pPos.y, n0.z + t * vz);
                            double pdx = proj.x - pPos.x;
                            double pdz = proj.z - pPos.z;
                            if (pdx * pdx + pdz * pdz <= 36.0) {
                                realStart = proj;
                            }
                        }
                    }
                    this.drawRouteThick(guiGraphics, route, realStart, 4.5, outlineColor);
                    this.drawRouteThick(guiGraphics, route, realStart, 2.2, neonColor);
                    if (route.size() >= 2) {
                        int lastIdx = route.size() - 2;
                        Vec3 p1 = lastIdx == 0 ? realStart : route.get(lastIdx);
                        Vec3 p2 = route.get(lastIdx + 1);
                        double s1X = this.getWaypointScreenX(p1.x);
                        double s1Z = this.getWaypointScreenZ(p1.z);
                        double s2X = this.getWaypointScreenX(p2.x);
                        double s2Z = this.getWaypointScreenZ(p2.z);
                        double dx = s2X - s1X;
                        double dz = s2Z - s1Z;
                        double distance = Math.sqrt(dx * dx + dz * dz);
                        int screenW = guiGraphics.guiWidth();
                        int screenH = guiGraphics.guiHeight();
                        for (double d = 0.0; d < distance; d += 8.0) {
                            double ratio = d / distance;
                            double dotX = s1X + dx * ratio;
                            double dotZ = s1Z + dz * ratio;
                            if (dotX < -10.0 || dotX > (double)(screenW + 10) || dotZ < -10.0 || dotZ > (double)(screenH + 10)) continue;
                            guiGraphics.fill((int)dotX - 2, (int)dotZ - 2, (int)dotX + 2, (int)dotZ + 2, outlineColor);
                            guiGraphics.fill((int)dotX - 1, (int)dotZ - 1, (int)dotX + 1, (int)dotZ + 1, neonColor);
                        }
                    }
                }
            }
        }
        guiGraphics.flush();
        S2C_SyncWaypointsPacket.WaypointEntry hoveredWaypoint = null;
        float pinScale = this.getPinScale();
        for (S2C_SyncWaypointsPacket.WaypointEntry entry : ClientAccess.waypoints) {
            if (ClientAccess.hideFullMapWaypoints && (ClientAccess.activeGPSWaypoint == null || ClientAccess.activeGPSWaypoint.id() != entry.id())) continue;
            double wx = this.getWaypointScreenX(entry.x());
            double wz = this.getWaypointScreenZ(entry.z());
            if (!(wx >= 0.0) || !(wx < (double)w) || !(wz >= 0.0) || !(wz < (double)h)) continue;
            int color = FullMapScreen.getWaypointColor(entry);
            boolean isHovered = this.isHoveringWaypoint(mouseX, mouseY, wx, wz, pinScale);
            float progress = this.waypointHoverProgress.computeIfAbsent(entry.id(), id -> 0.0f);
            float target = isHovered ? 1.0f : 0.0f;
            progress += (target - progress) * 0.2f;
            this.waypointHoverProgress.put(entry.id(), progress);
            float currentPinScale = pinScale * (1.0f + progress * 0.25f);
            if (progress > 0.01f) {
                float pulse = (float)(Math.sin((double)System.currentTimeMillis() / 200.0) * 0.5 + 0.5);
                float glowRadius = (4.8f + pulse * 3.0f) * currentPinScale;
                int alpha = (int)((80.0f + pulse * 48.0f) * progress);
                int glowColor = alpha << 24 | 0xD2FF;
                this.drawRadialGlow(guiGraphics, (float)wx, (float)wz - 7.5f * currentPinScale, glowRadius, glowColor);
            }
            FullMapScreen.drawWaypointIconOrPin(guiGraphics, entry, wx, wz, color, currentPinScale);
            String displayName = isHovered ? entry.displayName() : entry.shortName();
            guiGraphics.pose().pushPose();
            guiGraphics.pose().translate(wx, wz, 0.0);
            guiGraphics.pose().scale(currentPinScale, currentPinScale, 1.0f);
            int textWidth = this.font.width(displayName);
            float textX = (float)(-textWidth) / 2.0f;
            float textY = -22.5f;
            guiGraphics.drawString(this.font, displayName, (int)textX, (int)textY, 0xFFFFFF, true);
            guiGraphics.pose().popPose();
            if (!isHovered) continue;
            hoveredWaypoint = entry;
        }
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            double px = this.getWaypointScreenX(Mth.lerp((double)partialTick, (double)player.xo, (double)player.getX()));
            double pz = this.getWaypointScreenZ(Mth.lerp((double)partialTick, (double)player.zo, (double)player.getZ()));
            if (px >= 0.0 && px < (double)w && pz >= 0.0 && pz < (double)h) {
                guiGraphics.pose().pushPose();
                guiGraphics.pose().translate(px, pz, 0.0);
                float playerScale = pinScale / 1.5f;
                if (this.zoomScale < thresholdZoom) {
                    playerScale *= (float)(thresholdZoom / this.zoomScale);
                }
                guiGraphics.pose().scale(playerScale, playerScale, 1.0f);
                float yRot = Mth.rotLerp((float)partialTick, (float)player.yRotO, (float)player.getYRot());
                guiGraphics.pose().mulPose(Axis.ZP.rotationDegrees(yRot + 180.0f));
                Matrix4f matrix = guiGraphics.pose().last().pose();
                RenderSystem.enableBlend();
                RenderSystem.defaultBlendFunc();
                RenderSystem.setShader(GameRenderer::getPositionColorShader);
                Tesselator tesselator = Tesselator.getInstance();
                BufferBuilder bufferbuilder = tesselator.getBuilder();
                bufferbuilder.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
                bufferbuilder.vertex(matrix, 0.0f, -5.5f, 0.0f).color(0.0f, 0.0f, 0.0f, 1.0f).endVertex();
                bufferbuilder.vertex(matrix, -5.0f, 4.5f, 0.0f).color(0.0f, 0.0f, 0.0f, 1.0f).endVertex();
                bufferbuilder.vertex(matrix, 0.0f, 2.0f, 0.0f).color(0.0f, 0.0f, 0.0f, 1.0f).endVertex();
                bufferbuilder.vertex(matrix, 0.0f, -5.5f, 0.0f).color(0.0f, 0.0f, 0.0f, 1.0f).endVertex();
                bufferbuilder.vertex(matrix, 0.0f, 2.0f, 0.0f).color(0.0f, 0.0f, 0.0f, 1.0f).endVertex();
                bufferbuilder.vertex(matrix, 5.0f, 4.5f, 0.0f).color(0.0f, 0.0f, 0.0f, 1.0f).endVertex();
                tesselator.end();
                bufferbuilder.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
                bufferbuilder.vertex(matrix, 0.0f, -4.5f, 0.0f).color(0.0f, 0.94f, 1.0f, 1.0f).endVertex();
                bufferbuilder.vertex(matrix, -4.0f, 3.5f, 0.0f).color(0.0f, 0.94f, 1.0f, 1.0f).endVertex();
                bufferbuilder.vertex(matrix, 0.0f, 1.2f, 0.0f).color(0.0f, 0.94f, 1.0f, 1.0f).endVertex();
                bufferbuilder.vertex(matrix, 0.0f, -4.5f, 0.0f).color(0.0f, 0.94f, 1.0f, 1.0f).endVertex();
                bufferbuilder.vertex(matrix, 0.0f, 1.2f, 0.0f).color(0.0f, 0.94f, 1.0f, 1.0f).endVertex();
                bufferbuilder.vertex(matrix, 4.0f, 3.5f, 0.0f).color(0.0f, 0.94f, 1.0f, 1.0f).endVertex();
                tesselator.end();
                RenderSystem.disableBlend();
                guiGraphics.pose().popPose();
            }
        }
        guiGraphics.flush();
        RenderSystem.disableDepthTest();
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        if (hoveredWaypoint != null && !this.showPopup && !this.showEditDialog) {
            this.lastTooltipWaypoint = hoveredWaypoint;
            this.lastTooltipMouseX = mouseX;
            this.lastTooltipMouseY = mouseY;
            this.tooltipProgress += (1.0f - this.tooltipProgress) * 0.18f;
        } else {
            this.lastTooltipMouseX = mouseX;
            this.lastTooltipMouseY = mouseY;
            this.tooltipProgress += (0.0f - this.tooltipProgress) * 0.18f;
            if (this.tooltipProgress < 0.01f) {
                this.lastTooltipWaypoint = null;
            }
        }
        if (this.lastTooltipWaypoint != null && this.tooltipProgress > 0.01f) {
            String displayName = this.lastTooltipWaypoint.displayName();
            int nameColor = FullMapScreen.getWaypointColor(this.lastTooltipWaypoint);
            int cardX = (int)this.lastTooltipMouseX + 12;
            int cardY = (int)this.lastTooltipMouseY - 15;
            int cardW = 135;
            int cardH = 54;
            if (cardX + cardW > w) {
                cardX = (int)this.lastTooltipMouseX - cardW - 12;
            }
            if (cardY + cardH > h) {
                cardY = h - cardH - 5;
            }
            float scale = 0.8f + 0.2f * this.tooltipProgress;
            float alphaProgress = this.tooltipProgress;
            guiGraphics.pose().pushPose();
            guiGraphics.pose().translate(0.0f, 0.0f, 550.0f);
            guiGraphics.pose().translate(this.lastTooltipMouseX, this.lastTooltipMouseY, 0.0);
            guiGraphics.pose().scale(scale, scale, 1.0f);
            guiGraphics.pose().translate(-this.lastTooltipMouseX, -this.lastTooltipMouseY, 0.0);
            this.drawRadialGlow(guiGraphics, (float)cardX + (float)cardW / 2.0f, (float)cardY + (float)cardH / 2.0f, (float)cardW * 0.6f, FullMapScreen.applyAlpha(352375551, alphaProgress));
            int bgTop = FullMapScreen.applyAlpha(-435351273, alphaProgress);
            int borderColor = FullMapScreen.applyAlpha(0x25FFFFFF, alphaProgress);
            ShopRenderUtils.drawGlassPanel((GuiGraphics)guiGraphics, (int)cardX, (int)cardY, (int)cardW, (int)cardH, (int)bgTop, (int)borderColor);
            guiGraphics.fill(cardX + 8, cardY + 15, cardX + cardW - 8, cardY + 16, FullMapScreen.applyAlpha(nameColor, alphaProgress * 0.5f));
            guiGraphics.drawString(this.font, displayName, cardX + 8, cardY + 6, FullMapScreen.applyAlpha(nameColor, alphaProgress), false);
            String coordsText = "Coords: " + (int)this.lastTooltipWaypoint.x() + ", " + (int)this.lastTooltipWaypoint.z();
            guiGraphics.pose().pushPose();
            guiGraphics.pose().translate((float)(cardX + 8), (float)(cardY + 18), 0.0f);
            guiGraphics.pose().scale(0.7f, 0.7f, 1.0f);
            guiGraphics.drawString(this.font, coordsText, 0, 0, FullMapScreen.applyAlpha(-7829368, alphaProgress), false);
            guiGraphics.pose().translate(0.0f, 11.0f, 0.0f);
            RenderSystem.enableBlend();
            RenderSystem.setShaderColor((float)1.0f, (float)1.0f, (float)1.0f, (float)alphaProgress);
            guiGraphics.blit(ICON_GPS_PIN, 0, 0, 0.0f, 0.0f, 8, 8, 8, 8);
            RenderSystem.setShaderColor((float)1.0f, (float)1.0f, (float)1.0f, (float)1.0f);
            guiGraphics.drawString(this.font, "Dublu Click: Seteaza GPS", 12, 0, FullMapScreen.applyAlpha(-16723201, alphaProgress), false);
            guiGraphics.pose().translate(0.0f, 11.0f, 0.0f);
            RenderSystem.enableBlend();
            RenderSystem.setShaderColor((float)1.0f, (float)1.0f, (float)1.0f, (float)alphaProgress);
            guiGraphics.blit(ICON_TRASH, 0, 0, 0.0f, 0.0f, 8, 8, 8, 8);
            RenderSystem.setShaderColor((float)1.0f, (float)1.0f, (float)1.0f, (float)1.0f);
            guiGraphics.drawString(this.font, "Tasta DEL: Sterge punct", 12, 0, FullMapScreen.applyAlpha(-52429, alphaProgress), false);
            guiGraphics.pose().popPose();
            guiGraphics.pose().popPose();
            guiGraphics.flush();
        }
        if (this.showPopup && !this.showEditDialog) {
            int x1 = (int)this.popupMouseX + 4;
            int y1 = (int)this.popupMouseY;
            int menuW = 120;
            List<String> options = this.getPopupOptions();
            int numOptions = options.size();
            int menuH = 8 + numOptions * 20;
            long elapsed = System.currentTimeMillis() - this.popupOpenTime;
            float progress = Math.min(1.0f, (float)elapsed / 120.0f);
            float scaleVal = 0.96f + 0.04f * progress;
            guiGraphics.pose().pushPose();
            guiGraphics.pose().translate((float)x1, (float)y1, 500.0f);
            guiGraphics.pose().scale(scaleVal, scaleVal, 1.0f);
            this.drawRadialGlow(guiGraphics, (float)menuW / 2.0f, (float)menuH / 2.0f, (float)menuW * 0.7f, (int)(21.0f * progress) << 24 | 0xD2FF);
            int bgTop = (int)(230.0f * progress) << 24 | 0xD1117;
            int borderColor = (int)(37.0f * progress) << 24 | 0xFFFFFF;
            ShopRenderUtils.drawGlassPanel((GuiGraphics)guiGraphics, (int)0, (int)0, (int)menuW, (int)menuH, (int)bgTop, (int)borderColor);
            int mxLocal = (int)((float)(mouseX - x1) / scaleVal);
            int myLocal = (int)((float)(mouseY - y1) / scaleVal);
            for (int i = 0; i < numOptions; ++i) {
                int optY1 = 4 + i * 20;
                int optY2 = optY1 + 18;
                int optX1 = 4;
                int optX2 = menuW - 4;
                boolean hover = mxLocal >= optX1 && mxLocal <= optX2 && myLocal >= optY1 && myLocal <= optY2;
                float targetHover = hover ? 1.0f : 0.0f;
                int n = i;
                this.popupHoverProgress[n] = this.popupHoverProgress[n] + (targetHover - this.popupHoverProgress[i]) * 0.22f;
                int optBg = this.blendColors(0, 855692031, this.popupHoverProgress[i]);
                int optBorder = this.blendColors(0, 1711330047, this.popupHoverProgress[i]);
                int optText = this.blendColors(0xDDDDDD, -1, this.popupHoverProgress[i]);
                ShopRenderUtils.drawGlassPanel((GuiGraphics)guiGraphics, (int)optX1, (int)optY1, (int)(optX2 - optX1), (int)18, (int)optBg, (int)optBorder);
                String label = options.get(i);
                ResourceLocation icon = this.getOptionIcon(label);
                if (icon != null) {
                    RenderSystem.enableBlend();
                    RenderSystem.setShaderColor((float)1.0f, (float)1.0f, (float)1.0f, (float)progress);
                    guiGraphics.blit(icon, optX1 + 6, optY1 + 4, 0.0f, 0.0f, 10, 10, 10, 10);
                    RenderSystem.setShaderColor((float)1.0f, (float)1.0f, (float)1.0f, (float)1.0f);
                }
                int textAlpha = (int)(progress * 255.0f);
                int optTextWithAlpha = textAlpha << 24 | optText & 0xFFFFFF;
                guiGraphics.drawString(this.font, label, optX1 + 20, optY1 + 5, optTextWithAlpha, false);
            }
            guiGraphics.pose().popPose();
            guiGraphics.flush();
        }
        if (this.showEditDialog) {
            long elapsed = System.currentTimeMillis() - this.dialogOpenTime;
            float progress = Math.min(1.0f, (float)elapsed / 150.0f);
            progress *= 2.0f - progress;
            guiGraphics.pose().pushPose();
            guiGraphics.pose().translate(0.0f, 0.0f, 350.0f);
            int dimColor = (int)(128.0f * progress) << 24;
            guiGraphics.fill(0, 0, w, h, dimColor);
            guiGraphics.pose().popPose();
            guiGraphics.flush();
            int dialogW = 200;
            int dialogH = this.editType == 2 ? 250 : 150;
            int dialogX = (w - dialogW) / 2;
            int dialogY = (h - dialogH) / 2;
            float scaleVal = 0.95f + 0.05f * progress;
            float translateY = (float)h * 0.04f * (1.0f - progress);
            float shakeOffset = 0.0f;
            if (this.errorShakeTicks > 0) {
                shakeOffset = (float)Math.sin((double)this.errorShakeTicks * 2.0) * (float)this.errorShakeTicks * 0.8f;
            }
            guiGraphics.pose().pushPose();
            guiGraphics.pose().translate((float)w / 2.0f + shakeOffset, (float)h / 2.0f, 400.0f);
            guiGraphics.pose().scale(scaleVal, scaleVal, 1.0f);
            guiGraphics.pose().translate((float)(-dialogW) / 2.0f, (float)(-dialogH) / 2.0f + translateY, 0.0f);
            int bgTop = -234024681;
            int activeColor = -16723201;
            for (int i = 0; i < PALETTE_CODES.length; ++i) {
                if (PALETTE_CODES[i] != this.selectedColorCode) continue;
                activeColor = PALETTE_COLORS[i];
                break;
            }
            float dialogPulse = (float)Math.sin((double)(System.currentTimeMillis() - this.dialogOpenTime) / 1000.0 * Math.PI) * 0.5f + 0.5f;
            this.drawRadialGlow(guiGraphics, (float)dialogW / 2.0f, (float)dialogH / 2.0f, (float)dialogW * 0.6f, FullMapScreen.applyAlpha(activeColor, 0.08f + dialogPulse * 0.06f));
            int borderColor = FullMapScreen.applyAlpha(activeColor, 0.2f + dialogPulse * 0.15f);
            ShopRenderUtils.drawGlassPanel((GuiGraphics)guiGraphics, (int)0, (int)0, (int)dialogW, (int)dialogH, (int)bgTop, (int)borderColor);
            String title = this.editingWaypoint != null ? "Editeaza Waypoint" : "Creeaza Waypoint";
            guiGraphics.drawString(this.font, title, 15, 12, 54015, false);
            guiGraphics.fill(15, 23, 15 + this.font.width(title), 24, activeColor);
            guiGraphics.drawString(this.font, "Nume:", 15, 27, 0x888888, false);
            this.nameInput.setX(dialogX + 15 + (int)shakeOffset);
            this.nameInput.setY(dialogY + 38 + (int)translateY);
            guiGraphics.drawString(this.font, "Culoare:", 15, 63, 0x888888, false);
            int mxLocal = (int)(((float)mouseX - ((float)w / 2.0f + shakeOffset)) / scaleVal + (float)dialogW / 2.0f);
            int myLocal = (int)(((float)mouseY - ((float)h / 2.0f + translateY)) / scaleVal + (float)dialogH / 2.0f);
            int startColorX = 17;
            int startColorY = 74;
            int size = 13;
            int gap = 4;
            for (int i = 0; i < PALETTE_COLORS.length; ++i) {
                int row = i / 10;
                int col = i % 10;
                int bx = startColorX + col * (size + gap);
                int by = startColorY + row * (size + 4);
                int color = PALETTE_COLORS[i];
                char code = PALETTE_CODES[i];
                boolean isSelected = this.selectedColorCode == code;
                boolean isHovered = mxLocal >= bx && mxLocal <= bx + size && myLocal >= by && myLocal <= by + size;
                float targetHover = isHovered ? 1.0f : 0.0f;
                int n = i;
                this.colorHoverProgress[n] = this.colorHoverProgress[n] + (targetHover - this.colorHoverProgress[i]) * 0.65f;
                float scaleOffset = this.colorHoverProgress[i] * 1.0f;
                float drawX = (float)bx - scaleOffset;
                float drawY = (float)by - scaleOffset;
                float drawSize = (float)size + 2.0f * scaleOffset;
                guiGraphics.fill((int)drawX + 1, (int)drawY + 1, (int)(drawX + drawSize) + 1, (int)(drawY + drawSize) + 1, 0x40000000);
                guiGraphics.fill((int)drawX, (int)drawY, (int)(drawX + drawSize), (int)(drawY + drawSize), color);
                int borderCol = isSelected ? -1 : this.blendColors(0x33FFFFFF, -1711276033, this.colorHoverProgress[i]);
                this.renderThinBorder(guiGraphics, (int)drawX - 1, (int)drawY - 1, (int)drawSize + 2, (int)drawSize + 2, borderCol);
                if (!isSelected) continue;
                this.renderThinBorder(guiGraphics, (int)drawX, (int)drawY, (int)drawSize, (int)drawSize, -16777216);
            }
            if (this.editType == 2) {
                guiGraphics.drawString(this.font, "Iconita:", 15, 114, 0x888888, false);
                int startIconX = 23;
                int startIconY = 125;
                int iconBoxSize = 14;
                int iconGap = 6;
                for (int i = 0; i < 30; ++i) {
                    int row = i / 8;
                    int col = i % 8;
                    int bx = startIconX + col * (iconBoxSize + iconGap);
                    int by = startIconY + row * (iconBoxSize + 4);
                    boolean isSelected = this.selectedIconIndex == i;
                    boolean isHovered = mxLocal >= bx && mxLocal <= bx + iconBoxSize && myLocal >= by && myLocal <= by + iconBoxSize;
                    float targetHover = isHovered ? 1.0f : 0.0f;
                    int n = i;
                    this.iconHoverProgress[n] = this.iconHoverProgress[n] + (targetHover - this.iconHoverProgress[i]) * 0.65f;
                    float scaleOffset = this.iconHoverProgress[i] * 1.0f;
                    float drawX = (float)bx - scaleOffset;
                    float drawY = (float)by - scaleOffset;
                    float drawSize = (float)iconBoxSize + 2.0f * scaleOffset;
                    guiGraphics.fill((int)drawX, (int)drawY, (int)(drawX + drawSize), (int)(drawY + drawSize), -15461356);
                    int colSheet = i % 8;
                    int rowSheet = i / 8;
                    int u = colSheet * 64;
                    int v = rowSheet * 64;
                    RenderSystem.enableBlend();
                    RenderSystem.defaultBlendFunc();
                    float r = (float)(activeColor >> 16 & 0xFF) / 255.0f;
                    float g = (float)(activeColor >> 8 & 0xFF) / 255.0f;
                    float b = (float)(activeColor & 0xFF) / 255.0f;
                    RenderSystem.setShaderColor((float)r, (float)g, (float)b, (float)1.0f);
                    guiGraphics.blit(WAYPOINT_ICONS, (int)drawX + 1, (int)drawY + 1, (int)drawSize - 2, (int)drawSize - 2, (float)u, (float)v, 64, 64, 512, 512);
                    RenderSystem.setShaderColor((float)1.0f, (float)1.0f, (float)1.0f, (float)1.0f);
                    RenderSystem.disableBlend();
                    int borderCol = isSelected ? -1 : this.blendColors(0x33FFFFFF, -1711276033, this.iconHoverProgress[i]);
                    this.renderThinBorder(guiGraphics, (int)drawX - 1, (int)drawY - 1, (int)drawSize + 2, (int)drawSize + 2, borderCol);
                    if (!isSelected) continue;
                    this.renderThinBorder(guiGraphics, (int)drawX, (int)drawY, (int)drawSize, (int)drawSize, -16777216);
                }
                int rowDefault = 3;
                int colDefault = 7;
                int bxDefault = startIconX + colDefault * (iconBoxSize + iconGap);
                int byDefault = startIconY + rowDefault * (iconBoxSize + 4);
                boolean isSelectedDefault = this.selectedIconIndex == -1;
                boolean isHoveredDefault = mxLocal >= bxDefault && mxLocal <= bxDefault + iconBoxSize && myLocal >= byDefault && myLocal <= byDefault + iconBoxSize;
                float targetHoverDefault = isHoveredDefault ? 1.0f : 0.0f;
                float scaleOffsetDefault = targetHoverDefault * 1.0f;
                float drawXDefault = (float)bxDefault - scaleOffsetDefault;
                float drawYDefault = (float)byDefault - scaleOffsetDefault;
                float drawSizeDefault = (float)iconBoxSize + 2.0f * scaleOffsetDefault;
                guiGraphics.fill((int)drawXDefault, (int)drawYDefault, (int)(drawXDefault + drawSizeDefault), (int)(drawYDefault + drawSizeDefault), -15461356);
                guiGraphics.pose().pushPose();
                guiGraphics.pose().translate((double)drawXDefault + (double)drawSizeDefault / 2.0, (double)drawYDefault + (double)drawSizeDefault / 2.0 + 3.0, 0.0);
                float defaultPinScale = drawSizeDefault / 14.0f * 0.9f;
                guiGraphics.pose().scale(defaultPinScale, defaultPinScale, 1.0f);
                Matrix4f defaultMatrix = guiGraphics.pose().last().pose();
                RenderSystem.enableBlend();
                RenderSystem.defaultBlendFunc();
                RenderSystem.setShader(GameRenderer::getPositionColorShader);
                Tesselator tesselator = Tesselator.getInstance();
                BufferBuilder bufferbuilder = tesselator.getBuilder();
                bufferbuilder.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
                float pr = (float)(activeColor >> 16 & 0xFF) / 255.0f;
                float pg = (float)(activeColor >> 8 & 0xFF) / 255.0f;
                float pb = (float)(activeColor & 0xFF) / 255.0f;
                FullMapScreen.drawVectorPin(defaultMatrix, bufferbuilder, 3.8f, -7.5f, pr, pg, pb, 1.0f);
                tesselator.end();
                guiGraphics.pose().popPose();
                int borderColDefault = isSelectedDefault ? -1 : this.blendColors(0x33FFFFFF, -1711276033, targetHoverDefault);
                this.renderThinBorder(guiGraphics, (int)drawXDefault - 1, (int)drawYDefault - 1, (int)drawSizeDefault + 2, (int)drawSizeDefault + 2, borderColDefault);
                if (isSelectedDefault) {
                    this.renderThinBorder(guiGraphics, (int)drawXDefault, (int)drawYDefault, (int)drawSizeDefault, (int)drawSizeDefault, -16777216);
                }
                int rowPlus = 3;
                int colPlus = 6;
                int bxPlus = startIconX + colPlus * (iconBoxSize + iconGap);
                int byPlus = startIconY + rowPlus * (iconBoxSize + 4);
                boolean isSelectedPlus = this.selectedIconIndex == -2;
                boolean isHoveredPlus = mxLocal >= bxPlus && mxLocal <= bxPlus + iconBoxSize && myLocal >= byPlus && myLocal <= byPlus + iconBoxSize;
                float targetHoverPlus = isHoveredPlus ? 1.0f : 0.0f;
                this.plusIconHoverProgress += (targetHoverPlus - this.plusIconHoverProgress) * 0.65f;
                float scaleOffsetPlus = this.plusIconHoverProgress * 1.0f;
                float drawXPlus = (float)bxPlus - scaleOffsetPlus;
                float drawYPlus = (float)byPlus - scaleOffsetPlus;
                float drawSizePlus = (float)iconBoxSize + 2.0f * scaleOffsetPlus;
                guiGraphics.fill((int)drawXPlus, (int)drawYPlus, (int)(drawXPlus + drawSizePlus), (int)(drawYPlus + drawSizePlus), -15461356);
                if (isSelectedPlus && !this.selectedCustomItem.isEmpty()) {
                    ItemStack customStack = ClientAccess.getItemIcon("[item=" + this.selectedCustomItem + "]");
                    if (customStack != null && !customStack.isEmpty()) {
                        guiGraphics.pose().pushPose();
                        guiGraphics.pose().translate((double)(drawXPlus + 1.0f), (double)(drawYPlus + 1.0f), 0.0);
                        float itemScale = (drawSizePlus - 2.0f) / 16.0f;
                        guiGraphics.pose().scale(itemScale, itemScale, 1.0f);
                        guiGraphics.renderItem(customStack, 0, 0);
                        guiGraphics.flush();
                        RenderSystem.disableDepthTest();
                        guiGraphics.pose().popPose();
                    }
                } else {
                    RenderSystem.enableBlend();
                    RenderSystem.defaultBlendFunc();
                    RenderSystem.setShaderColor((float)1.0f, (float)1.0f, (float)1.0f, (float)1.0f);
                    guiGraphics.blit(ICON_PLUS, (int)drawXPlus + 2, (int)drawYPlus + 2, (int)drawSizePlus - 4, (int)drawSizePlus - 4, 0.0f, 0.0f, 16, 16, 16, 16);
                    RenderSystem.disableBlend();
                }
                int borderColPlus = isSelectedPlus ? -16711732 : this.blendColors(0x33FFFFFF, -1711276033, this.plusIconHoverProgress);
                this.renderThinBorder(guiGraphics, (int)drawXPlus - 1, (int)drawYPlus - 1, (int)drawSizePlus + 2, (int)drawSizePlus + 2, borderColPlus);
                if (isSelectedPlus) {
                    this.renderThinBorder(guiGraphics, (int)drawXPlus, (int)drawYPlus, (int)drawSizePlus, (int)drawSizePlus, -16777216);
                }
                if (this.showItemPicker) {
                    int pickerX = dialogW + 6;
                    int pickerY = 0;
                    int pickerW = 114;
                    int pickerH = dialogH;
                    guiGraphics.fill(pickerX, pickerY, pickerX + pickerW, pickerY + pickerH, -234024681);
                    this.renderThinBorder(guiGraphics, pickerX - 1, pickerY - 1, pickerW + 2, pickerH + 2, this.blendColors(0x40FFFFFF, activeColor, 0.5f));
                    guiGraphics.drawString(this.font, "Iteme Inventar", pickerX + 8, pickerY + 10, -16711732, false);
                    guiGraphics.fill(pickerX + 8, pickerY + 22, pickerX + pickerW - 8, pickerY + 23, 0x33FFFFFF);
                    int startSlotX = pickerX + 8;
                    int startSlotY = pickerY + 28;
                    int slotSize = 22;
                    int slotGap = 3;
                    int cols = 4;
                    ItemStack hoveredItem = null;
                    int hoveredX = 0;
                    int hoveredY = 0;
                    for (int k = 0; k < this.playerInventoryItems.size(); ++k) {
                        boolean isSelectedThis;
                        int r = k / cols;
                        int c = k % cols;
                        int sx = startSlotX + c * (slotSize + slotGap);
                        int sy = startSlotY + r * (slotSize + slotGap);
                        if (sy + slotSize > pickerY + pickerH - 10) break;
                        boolean isHovered = mxLocal >= sx && mxLocal <= sx + slotSize && myLocal >= sy && myLocal <= sy + slotSize;
                        ItemStack stack = this.playerInventoryItems.get(k);
                        boolean bl = isSelectedThis = this.selectedIconIndex == -2 && !this.selectedCustomItem.isEmpty() && BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().equals(this.selectedCustomItem);
                        int slotBg = isSelectedThis ? -14527164 : (isHovered ? -14013910 : -15461356);
                        guiGraphics.fill(sx, sy, sx + slotSize, sy + slotSize, slotBg);
                        int slotBorder = isSelectedThis ? -16711732 : (isHovered ? -1 : 0x33FFFFFF);
                        this.renderThinBorder(guiGraphics, sx, sy, slotSize, slotSize, slotBorder);
                        guiGraphics.renderItem(stack, sx + 3, sy + 3);
                        if (!isHovered) continue;
                        hoveredItem = stack;
                        hoveredX = mxLocal;
                        hoveredY = myLocal;
                    }
                    guiGraphics.flush();
                    RenderSystem.disableDepthTest();
                    if (hoveredItem != null) {
                        guiGraphics.pose().pushPose();
                        guiGraphics.pose().translate(0.0f, 0.0f, 100.0f);
                        guiGraphics.renderTooltip(this.font, hoveredItem, hoveredX, hoveredY);
                        guiGraphics.pose().popPose();
                    }
                }
            }
            int btnSaveX = 15;
            int btnSaveY = dialogH - 25;
            int btnW = 80;
            int btnH = 16;
            boolean hoverSave = mxLocal >= btnSaveX && mxLocal <= btnSaveX + btnW && myLocal >= btnSaveY && myLocal <= btnSaveY + btnH;
            this.saveHoverProgress += ((hoverSave ? 1.0f : 0.0f) - this.saveHoverProgress) * 0.65f;
            int saveBg = this.blendColors(536924927, 1610666751, this.saveHoverProgress);
            int saveBorder = this.blendColors(0x40FFFFFF, -16723201, this.saveHoverProgress);
            int saveText = this.blendColors(0xCCCCCC, -1, this.saveHoverProgress);
            ShopRenderUtils.drawGlassPanel((GuiGraphics)guiGraphics, (int)btnSaveX, (int)btnSaveY, (int)btnW, (int)btnH, (int)saveBg, (int)saveBorder);
            guiGraphics.drawString(this.font, "Salveaza", btnSaveX + (btnW - this.font.width("Salveaza")) / 2, btnSaveY + 4, saveText, false);
            int btnCancelX = dialogW - 95;
            int btnCancelY = dialogH - 25;
            boolean hoverCancel = mxLocal >= btnCancelX && mxLocal <= btnCancelX + btnW && myLocal >= btnCancelY && myLocal <= btnCancelY + btnH;
            this.cancelHoverProgress += ((hoverCancel ? 1.0f : 0.0f) - this.cancelHoverProgress) * 0.65f;
            int cancelBg = this.blendColors(553595699, 1627337523, this.cancelHoverProgress);
            int cancelBorder = this.blendColors(0x40FFFFFF, -52429, this.cancelHoverProgress);
            int cancelText = this.blendColors(0xCCCCCC, -1, this.cancelHoverProgress);
            ShopRenderUtils.drawGlassPanel((GuiGraphics)guiGraphics, (int)btnCancelX, (int)btnCancelY, (int)btnW, (int)btnH, (int)cancelBg, (int)cancelBorder);
            guiGraphics.drawString(this.font, "Renunta", btnCancelX + (btnW - this.font.width("Renunta")) / 2, btnCancelY + 4, cancelText, false);
            guiGraphics.pose().popPose();
            guiGraphics.flush();
        }
        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate(0.0f, 0.0f, 100.0f);
        int sidebarW = 95;
        int sidebarMaxY = (int)Math.ceil((float)this.height / finalScale);
        this.fillGradientVertical(guiGraphics, 0, 0, sidebarW, sidebarMaxY, -99806953, -100596727);
        guiGraphics.fill(sidebarW - 1, 0, sidebarW, sidebarMaxY, 0x25FFFFFF);
        guiGraphics.fill(0, 0, sidebarW, 2, -16723201);
        int titleX = 8;
        int titleY = 12;
        int titleW = 79;
        int titleH = 18;
        ShopRenderUtils.drawGlassPanel((GuiGraphics)guiGraphics, (int)titleX, (int)titleY, (int)titleW, (int)titleH, (int)352375551, (int)1073795839);
        guiGraphics.drawCenteredString(this.font, "eMaps", titleX + titleW / 2, titleY + 5, 0xFFFFFF);
        if (this.searchInput != null) {
            this.searchInput.setX(8);
            this.searchInput.setY(34);
            this.searchInput.setWidth(79);
            this.searchInput.setHeight(12);
            this.searchInput.setVisible(!this.showEditDialog && !this.showPopup);
        }
        int settingsY = sidebarMaxY - 72;
        String string = currentQuery = this.searchInput != null ? this.searchInput.getValue() : "";
        if (this.sidebarCacheDirty || !currentQuery.equals(this.lastSearchQuery) || this.lastWaypointsVersion != ClientAccess.waypointsVersion) {
            this.sidebarCacheDirty = false;
            this.lastSearchQuery = currentQuery;
            this.lastWaypointsVersion = ClientAccess.waypointsVersion;
            this.cachedSidebarWaypoints0.clear();
            this.cachedSidebarWaypoints1.clear();
            String queryLower = FullMapScreen.normalizeForSearch(currentQuery).trim();
            for (S2C_SyncWaypointsPacket.WaypointEntry entry : ClientAccess.waypoints) {
                String cleanName = entry.cleanName();
                String cleanNameNorm = FullMapScreen.normalizeForSearch(cleanName);
                if (!queryLower.isEmpty() && !cleanNameNorm.contains(queryLower)) continue;
                if (entry.type() == 2) {
                    this.cachedSidebarWaypoints0.add(entry);
                    continue;
                }
                if (entry.type() != 0) continue;
                this.cachedSidebarWaypoints1.add(entry);
            }
        }
        int startY = 49;
        int availableH = settingsY - 20 - startY;
        int boxH = availableH / 2;
        for (int cat = 0; cat < 2; ++cat) {
            int idx;
            int boxY = startY + cat * boxH;
            int boxW = sidebarW - 16;
            int boxOuterH = boxH - 6;
            String headerText = cat == 0 ? "SERVER" : "PERSONAL";
            int headerColor = cat == 0 ? -16711800 : -13382401;
            guiGraphics.pose().pushPose();
            guiGraphics.pose().translate(8.0f, (float)boxY, 0.0f);
            guiGraphics.pose().scale(0.7f, 0.7f, 1.0f);
            guiGraphics.drawString(this.font, headerText, 0, 0, headerColor, false);
            guiGraphics.pose().popPose();
            float pulse = (float)Math.sin((double)(System.currentTimeMillis() % 2000L) / 2000.0 * Math.PI * 2.0) * 0.5f + 0.5f;
            float dotCx = 8.0f + (float)(this.font.width(headerText) + 6) * 0.7f;
            float dotCy = (float)boxY + 3.0f;
            this.drawRadialGlow(guiGraphics, dotCx, dotCy, 2.0f + pulse * 3.0f, FullMapScreen.applyAlpha(headerColor, 0.15f + pulse * 0.35f));
            guiGraphics.fill((int)(dotCx - 1.0f), (int)(dotCy - 1.0f), (int)(dotCx + 1.0f), (int)(dotCy + 1.0f), headerColor);
            guiGraphics.fill(0, boxY + 7, sidebarW, boxY + 8, 0x20FFFFFF);
            int frameY1 = boxY + 8;
            int frameH1 = boxOuterH - 8;
            List<S2C_SyncWaypointsPacket.WaypointEntry> catWaypoints = cat == 0 ? this.cachedSidebarWaypoints0 : this.cachedSidebarWaypoints1;
            int lineH = 16;
            int maxLines = (frameH1 - 2) / lineH;
            int maxScroll = Math.max(0, catWaypoints.size() - maxLines);
            if (this.boxScrollOffset[cat] > maxScroll) {
                this.boxScrollOffset[cat] = maxScroll;
            }
            if (this.boxScrollOffset[cat] < 0) {
                this.boxScrollOffset[cat] = 0;
            }
            boolean scrollbarVisible = catWaypoints.size() > maxLines;
            for (int i = 0; i < maxLines && (idx = this.boxScrollOffset[cat] + i) < catWaypoints.size(); ++i) {
                S2C_SyncWaypointsPacket.WaypointEntry entry = catWaypoints.get(idx);
                int cardY = frameY1 + 1 + i * lineH;
                float progress = this.sidebarItemHoverProgress.computeIfAbsent(entry.id(), id -> 0.0f);
                boolean hovered = mouseX >= 8 && mouseX <= 8 + boxW - (scrollbarVisible ? 4 : 0) && mouseY >= cardY && mouseY <= cardY + 14 && !this.showEditDialog && !this.showPopup;
                float target = hovered ? 1.0f : 0.0f;
                progress += (target - progress) * 0.25f;
                this.sidebarItemHoverProgress.put(entry.id(), progress);
                int bgColor = this.blendColors(0x10FFFFFF, 570479359, progress);
                int borderColor = this.blendColors(0x15FFFFFF, 1610666751, progress);
                int textColor = this.blendColors(-3355444, -1, progress);
                guiGraphics.pose().pushPose();
                guiGraphics.pose().translate(0.0f, -progress, 0.0f);
                int actualW = boxW - (scrollbarVisible ? 4 : 0);
                ShopRenderUtils.drawGlassPanel((GuiGraphics)guiGraphics, (int)8, (int)cardY, (int)actualW, (int)14, (int)bgColor, (int)borderColor);
                int wpColor = FullMapScreen.getWaypointColor(entry);
                guiGraphics.fill(10, cardY + 2, 12, cardY + 12, wpColor);
                Object name = entry.cleanName();
                if (((String)name).startsWith("\u00a7") && ((String)name).length() >= 2) {
                    name = ((String)name).substring(2);
                }
                if (((String)name).length() > 8) {
                    name = ((String)name).substring(0, 8) + "...";
                }
                int maxTextW = actualW - 12;
                String display = this.font.plainSubstrByWidth((String)name, maxTextW);
                guiGraphics.drawString(this.font, display, 15, cardY + 3, textColor, false);
                guiGraphics.pose().popPose();
            }
            if (!scrollbarVisible) continue;
            int barX = 8 + boxW - 3;
            int barY = frameY1 + 1;
            int barH = maxLines * lineH - 2;
            int thumbH = Math.max(4, maxLines * barH / catWaypoints.size());
            int thumbY = barY + this.boxScrollOffset[cat] * (barH - thumbH) / maxScroll;
            guiGraphics.fill(barX, barY, barX + 1, barY + barH, 0x10FFFFFF);
            guiGraphics.fill(barX, thumbY, barX + 1, thumbY + thumbH, 0x60FFFFFF);
        }
        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate((float)sidebarW / 2.0f, (float)(settingsY - 9), 0.0f);
        guiGraphics.pose().scale(0.7f, 0.7f, 1.0f);
        guiGraphics.drawCenteredString(this.font, "SETARI MAPA", 0, 0, -1996488705);
        guiGraphics.pose().popPose();
        int frameX = 8;
        int frameY = settingsY;
        int frameW = 79;
        int frameH = 14;
        ShopRenderUtils.drawGlassPanel((GuiGraphics)guiGraphics, (int)frameX, (int)frameY, (int)frameW, (int)frameH, (int)0x15FFFFFF, (int)0x33FFFFFF);
        guiGraphics.fill(frameX + 22, frameY, frameX + 23, frameY + frameH, 0x33FFFFFF);
        guiGraphics.fill(frameX + frameW - 22, frameY, frameX + frameW - 21, frameY + frameH, 0x33FFFFFF);
        boolean hoverMinus = mouseX >= frameX && mouseX <= frameX + 22 && mouseY >= frameY && mouseY <= frameY + frameH && !this.showEditDialog && !this.showPopup;
        boolean bl = hoverPlus = mouseX >= frameX + frameW - 22 && mouseX <= frameX + frameW && mouseY >= frameY && mouseY <= frameY + frameH && !this.showEditDialog && !this.showPopup;
        if (hoverMinus) {
            guiGraphics.fill(frameX + 1, frameY + 1, frameX + 22, frameY + frameH - 1, 855692031);
        }
        if (hoverPlus) {
            guiGraphics.fill(frameX + frameW - 21, frameY + 1, frameX + frameW - 1, frameY + frameH - 1, 855692031);
        }
        guiGraphics.drawCenteredString(this.font, "-", frameX + 11, frameY + 3, hoverMinus ? -16723201 : 0xCCCCCC);
        guiGraphics.drawCenteredString(this.font, "+", frameX + frameW - 11, frameY + 3, hoverPlus ? -16723201 : 0xCCCCCC);
        String valStr = String.format(Locale.US, "%.2f", Float.valueOf(MinimapOverlay.minimapScale));
        guiGraphics.drawCenteredString(this.font, valStr, frameX + 39, frameY + 3, 0xFFFFFF);
        int btnLimitX = 8;
        int btnLimitY = settingsY + 18;
        int btnW = 79;
        int btnH = 12;
        boolean hoverLimitBtn = mouseX >= btnLimitX && mouseX <= btnLimitX + btnW && mouseY >= btnLimitY && mouseY <= btnLimitY + btnH && !this.showEditDialog && !this.showPopup;
        this.hideWpsHoverProgress += ((hoverLimitBtn ? 1.0f : 0.0f) - this.hideWpsHoverProgress) * 0.25f;
        if (MinimapOverlay.hideOutsideWaypoints) {
            btnLimitBg = this.blendColors(352386952, 889257864, this.hideWpsHoverProgress);
            btnLimitBorder = this.blendColors(620822408, -16711800, this.hideWpsHoverProgress);
            btnLimitText = this.blendColors(-872349816, -16711800, this.hideWpsHoverProgress);
        } else {
            btnLimitBg = this.blendColors(0x10FFFFFF, 0x22FFFFFF, this.hideWpsHoverProgress);
            btnLimitBorder = this.blendColors(0x15FFFFFF, 0x40FFFFFF, this.hideWpsHoverProgress);
            btnLimitText = this.blendColors(-1996488705, -570425345, this.hideWpsHoverProgress);
        }
        ShopRenderUtils.drawGlassPanel((GuiGraphics)guiGraphics, (int)btnLimitX, (int)btnLimitY, (int)btnW, (int)btnH, (int)btnLimitBg, (int)btnLimitBorder);
        String limitLabel = MinimapOverlay.hideOutsideWaypoints ? "Limita: ON" : "Limita: OFF";
        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate((float)btnLimitX + (float)btnW / 2.0f, (float)btnLimitY + 2.5f, 0.0f);
        guiGraphics.pose().scale(0.8f, 0.8f, 1.0f);
        guiGraphics.drawCenteredString(this.font, limitLabel, 0, 0, btnLimitText);
        guiGraphics.pose().popPose();
        int btnHartaX = 8;
        int btnHartaY = settingsY + 34;
        boolean hoverHartaBtn = mouseX >= btnHartaX && mouseX <= btnHartaX + btnW && mouseY >= btnHartaY && mouseY <= btnHartaY + btnH && !this.showEditDialog && !this.showPopup;
        this.hideFullMapHoverProgress += ((hoverHartaBtn ? 1.0f : 0.0f) - this.hideFullMapHoverProgress) * 0.25f;
        boolean bl2 = isHartaVisible = !ClientAccess.hideFullMapWaypoints;
        if (isHartaVisible) {
            btnHartaBg = this.blendColors(352375551, 889246463, this.hideFullMapHoverProgress);
            btnHartaBorder = this.blendColors(620811007, -16723201, this.hideFullMapHoverProgress);
            btnHartaText = this.blendColors(-872361217, -16723201, this.hideFullMapHoverProgress);
        } else {
            btnHartaBg = this.blendColors(0x10FFFFFF, 0x22FFFFFF, this.hideFullMapHoverProgress);
            btnHartaBorder = this.blendColors(0x15FFFFFF, 0x40FFFFFF, this.hideFullMapHoverProgress);
            btnHartaText = this.blendColors(-1996488705, -570425345, this.hideFullMapHoverProgress);
        }
        ShopRenderUtils.drawGlassPanel((GuiGraphics)guiGraphics, (int)btnHartaX, (int)btnHartaY, (int)btnW, (int)btnH, (int)btnHartaBg, (int)btnHartaBorder);
        String hartaLabel = isHartaVisible ? "Harta: ON" : "Harta: OFF";
        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate((float)btnHartaX + (float)btnW / 2.0f, (float)btnHartaY + 2.5f, 0.0f);
        guiGraphics.pose().scale(0.8f, 0.8f, 1.0f);
        guiGraphics.drawCenteredString(this.font, hartaLabel, 0, 0, btnHartaText);
        guiGraphics.pose().popPose();
        int btnMiniX = 8;
        int btnMiniY = settingsY + 50;
        boolean hoverMiniBtn = mouseX >= btnMiniX && mouseX <= btnMiniX + btnW && mouseY >= btnMiniY && mouseY <= btnMiniY + btnH && !this.showEditDialog && !this.showPopup;
        this.hideMinimapHoverProgress += ((hoverMiniBtn ? 1.0f : 0.0f) - this.hideMinimapHoverProgress) * 0.25f;
        boolean bl3 = isMiniVisible = !ClientAccess.hideMinimapWaypoints;
        if (isMiniVisible) {
            btnMiniBg = this.blendColors(352375551, 889246463, this.hideMinimapHoverProgress);
            btnMiniBorder = this.blendColors(620811007, -16723201, this.hideMinimapHoverProgress);
            btnMiniText = this.blendColors(-872361217, -16723201, this.hideMinimapHoverProgress);
        } else {
            btnMiniBg = this.blendColors(0x10FFFFFF, 0x22FFFFFF, this.hideMinimapHoverProgress);
            btnMiniBorder = this.blendColors(0x15FFFFFF, 0x40FFFFFF, this.hideMinimapHoverProgress);
            btnMiniText = this.blendColors(-1996488705, -570425345, this.hideMinimapHoverProgress);
        }
        ShopRenderUtils.drawGlassPanel((GuiGraphics)guiGraphics, (int)btnMiniX, (int)btnMiniY, (int)btnW, (int)btnH, (int)btnMiniBg, (int)btnMiniBorder);
        String miniLabel = isMiniVisible ? "Mini: ON" : "Mini: OFF";
        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate((float)btnMiniX + (float)btnW / 2.0f, (float)btnMiniY + 2.5f, 0.0f);
        guiGraphics.pose().scale(0.8f, 0.8f, 1.0f);
        guiGraphics.drawCenteredString(this.font, miniLabel, 0, 0, btnMiniText);
        guiGraphics.pose().popPose();
        guiGraphics.pose().popPose();
        if (!this.showEditDialog) {
            double worldMouseX = this.mapCenterX + ((double)mouseX - (double)w / 2.0) / this.zoomScale;
            double worldMouseZ = this.mapCenterZ + ((double)mouseY - (double)h / 2.0) / this.zoomScale;
            guiGraphics.drawString(this.font, "Cursor: " + (int)worldMouseX + ", " + (int)worldMouseZ, 105, sidebarMaxY - 20, 0xAAAAAA, true);
        }
        if (!this.showEditDialog && !this.showPopup) {
            this.renderZoneControls(guiGraphics, w, h, mouseX, mouseY, hoveredWaypoint != null);
        }
        guiGraphics.pose().popPose();
        RenderSystem.enableDepthTest();
        RenderSystem.setShaderColor((float)1.0f, (float)1.0f, (float)1.0f, (float)1.0f);
    }

    private void renderZoneControls(GuiGraphics graphics, int w, int h, int mouseX, int mouseY, boolean hasHoveredWaypoint) {
        boolean toggleHover;
        int buttonW = 86;
        int buttonH = 15;
        int x = w - buttonW - 8;
        int toggleY = h - buttonH - 8;
        boolean visible = ClientZoneCache.zonesVisible();
        boolean bl = toggleHover = mouseX >= x && mouseX <= x + buttonW && mouseY >= toggleY && mouseY <= toggleY + buttonH;
        int toggleBorder = toggleHover ? -11149313 : (visible ? -1439445522 : 1434093460);
        ShopRenderUtils.drawGlassPanel((GuiGraphics)graphics, (int)x, (int)toggleY, (int)buttonW, (int)buttonH, (int)(visible ? -1340856784 : -1341123558), (int)toggleBorder);
        graphics.drawCenteredString(this.font, visible ? "ZONE: ON" : "ZONE: OFF", x + buttonW / 2, toggleY + 4, visible ? -9050369 : -6641736);
        int top = toggleY;
        if (ClientZoneCache.canEdit()) {
            int editY = toggleY - buttonH - 4;
            boolean editHover = mouseX >= x && mouseX <= x + buttonW && mouseY >= editY && mouseY <= editY + buttonH;
            ShopRenderUtils.drawGlassPanel((GuiGraphics)graphics, (int)x, (int)editY, (int)buttonW, (int)buttonH, (int)-1340599259, (int)(editHover ? -18611 : -1432654885));
            graphics.drawCenteredString(this.font, "ADMIN EDIT", x + buttonW / 2, editY + 4, editHover ? -11638 : -1914369);
            top = editY;
        }
        if (visible) {
            List<ZoneSnapshot.ZoneType> types = ClientZoneCache.visibleTypes().stream().limit(6L).toList();
            int legendH = 8 + types.size() * 11;
            int legendY = top - legendH - 5;
            ShopRenderUtils.drawGlassPanel((GuiGraphics)graphics, (int)x, (int)legendY, (int)buttonW, (int)legendH, (int)-1341649900, (int)1429458414);
            int lineY = legendY + 5;
            for (ZoneSnapshot.ZoneType type : types) {
                graphics.fill(x + 5, lineY, x + 11, lineY + 6, 0xFF000000 | type.rgb());
                String label = this.font.plainSubstrByWidth(type.name(), buttonW - 19);
                graphics.drawString(this.font, label, x + 15, lineY - 1, -1905936, false);
                lineY += 11;
            }
        }
        ZoneSnapshot.ZoneArea hoveredArea = ClientZoneCache.hoveredArea();
        ZoneSnapshot.ZoneType hoveredType = ClientZoneCache.hoveredType();
        if (visible && hoveredArea != null && hoveredType != null && mouseX > 95 && mouseY < top - 4 && !hasHoveredWaypoint) {
            int maxTextWidth = 188;
            List<FormattedCharSequence> areaLines = this.font.split((FormattedText)Component.literal((String)hoveredArea.name()), maxTextWidth);
            List<FormattedCharSequence> typeLines = this.font.split((FormattedText)Component.literal((String)hoveredType.name()), maxTextWidth);
            List<FormattedCharSequence> ruleLines = this.font.split((FormattedText)Component.literal((String)hoveredType.rule()), maxTextWidth);
            List<FormattedCharSequence> descLines = this.font.split((FormattedText)Component.literal((String)hoveredType.description()), maxTextWidth);
            int totalLines = areaLines.size() + typeLines.size() + ruleLines.size() + descLines.size();
            int tooltipW = 200;
            int tooltipH = 8 + totalLines * 10;
            int tooltipX = Math.min(w - tooltipW - 4, mouseX + 10);
            int tooltipY = Math.min(h - tooltipH - 4, mouseY + 10);
            ShopRenderUtils.drawGlassPanel((GuiGraphics)graphics, (int)tooltipX, (int)tooltipY, (int)tooltipW, (int)tooltipH, (int)-301462508, (int)-1426063361);
            int currentY = tooltipY + 4;
            for (FormattedCharSequence line : areaLines) {
                graphics.drawString(this.font, line, tooltipX + 6, currentY, -1, false);
                currentY += 10;
            }
            for (FormattedCharSequence line : typeLines) {
                graphics.drawString(this.font, line, tooltipX + 6, currentY, -9050369, false);
                currentY += 10;
            }
            for (FormattedCharSequence line : ruleLines) {
                graphics.drawString(this.font, line, tooltipX + 6, currentY, -11654, false);
                currentY += 10;
            }
            for (FormattedCharSequence line : descLines) {
                graphics.drawString(this.font, line, tooltipX + 6, currentY, -4537140, false);
                currentY += 10;
            }
        }
    }

    private static int getWaypointColor(S2C_SyncWaypointsPacket.WaypointEntry entry) {
        String name = entry.name();
        if (name.startsWith("\u00a7") && name.length() >= 2) {
            char code = name.charAt(1);
            switch (code) {
                case '1': {
                    return -16777046;
                }
                case '2': {
                    return -16733696;
                }
                case '3': {
                    return -16733526;
                }
                case '4': {
                    return -8388608;
                }
                case '5': {
                    return -5635926;
                }
                case '6': {
                    return -30669;
                }
                case '7': {
                    return -5592406;
                }
                case '8': {
                    return -11184811;
                }
                case '9': {
                    return -11184641;
                }
                case 'a': {
                    return -13369515;
                }
                case 'b': {
                    return -13382401;
                }
                case 'c': {
                    return -52429;
                }
                case 'd': {
                    return -3394561;
                }
                case 'e': {
                    return -4557;
                }
                case 'f': {
                    return -1;
                }
                case 'g': {
                    return -16711809;
                }
                case 'h': {
                    return -38476;
                }
                case 'i': {
                    return -11861886;
                }
                case 'j': {
                    return -16640;
                }
                case 'p': {
                    return -2354116;
                }
            }
        }
        switch (entry.type()) {
            case 1: {
                return -52429;
            }
            case 2: {
                return -16711800;
            }
        }
        return -13382401;
    }

    private static int applyAlpha(int color, float progress) {
        int alpha = (int)((float)(color >> 24 & 0xFF) * progress);
        if (alpha < 0) {
            alpha = 0;
        }
        if (alpha > 255) {
            alpha = 255;
        }
        return color & 0xFFFFFF | alpha << 24;
    }

    private static String cleanEmoji(String s) {
        return s.replace("\ufe0f", "");
    }

    private static String toSmallCaps(String input) {
        if (input == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (char c : input.toCharArray()) {
            int idx = NORMAL_CHARS.indexOf(c);
            if (idx != -1) {
                sb.append(SMALL_CAPS.charAt(idx));
                continue;
            }
            sb.append(c);
        }
        return sb.toString();
    }

    private static String normalizeForSearch(String input) {
        if (input == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (char c : input.toCharArray()) {
            int idx = SMALL_CAPS.indexOf(c);
            if (idx != -1) {
                int normIdx = idx % 26 + 26;
                sb.append(NORMAL_CHARS.charAt(normIdx));
                continue;
            }
            sb.append(Character.toLowerCase(c));
        }
        return sb.toString();
    }

    private ResourceLocation getOptionIcon(String option) {
        if (option.contains("Creeaza Waypoint")) {
            return ICON_PLUS;
        }
        if (option.contains("Punct Personal")) {
            return ICON_USER;
        }
        if (option.contains("Punct Admin")) {
            return ICON_SHIELD;
        }
        if (option.contains("Punct Server")) {
            return ICON_SERVER;
        }
        if (option.contains("Teleportare")) {
            return ICON_TELEPORT;
        }
        if (option.contains("Editeaza")) {
            return ICON_EDIT;
        }
        if (option.contains("Sterge GPS")) {
            return ICON_GPS_CANCEL;
        }
        if (option.contains("Sterge")) {
            return ICON_TRASH;
        }
        if (option.contains("Seteaza GPS")) {
            return ICON_GPS_PIN;
        }
        return null;
    }

    private List<String> getPopupOptions() {
        boolean hasPerms;
        ArrayList<String> options = new ArrayList<String>();
        LocalPlayer player = Minecraft.getInstance().player;
        boolean bl = hasPerms = player != null && player.hasPermissions(2);
        if (this.rightClickedWaypoint != null) {
            String gpsOption;
            boolean isGPSActive = ClientAccess.activeGPSWaypoint != null && ClientAccess.activeGPSWaypoint.id() == this.rightClickedWaypoint.id();
            String string = gpsOption = isGPSActive ? "Sterge GPS" : "Seteaza GPS";
            if (!(hasPerms || this.rightClickedWaypoint.type() != 1 && this.rightClickedWaypoint.type() != 2)) {
                options.add(gpsOption);
            } else {
                options.add("Editeaza");
                options.add("Sterge");
                options.add(gpsOption);
                if (hasPerms) {
                    options.add("Teleportare");
                }
            }
        } else if (hasPerms) {
            options.add("Punct Personal");
            options.add("Punct Admin");
            options.add("Punct Server");
            options.add("Teleportare");
        } else {
            options.add("Creeaza Waypoint");
        }
        return options;
    }

    private void handlePopupOption(String option) {
        if (option.contains("Creeaza Waypoint") || option.contains("Punct Personal")) {
            this.openEditDialog(null, 0);
        } else if (option.contains("Punct Admin")) {
            this.openEditDialog(null, 1);
        } else if (option.contains("Punct Server")) {
            this.openEditDialog(null, 2);
        } else if (option.contains("Teleportare")) {
            this.teleportToLocation();
        } else if (option.contains("Editeaza")) {
            if (this.rightClickedWaypoint != null) {
                this.openEditDialog(this.rightClickedWaypoint, this.rightClickedWaypoint.type());
            }
        } else if (option.contains("Sterge Waypoint") || option.contains("Sterge")) {
            if (option.contains("Sterge GPS")) {
                ClientAccess.setGPSWaypoint(null);
            } else if (this.rightClickedWaypoint != null) {
                ModNetwork.sendToServer(new C2S_DeleteWaypointPacket(this.rightClickedWaypoint.id()));
            }
        } else if (option.contains("Seteaza GPS") && this.rightClickedWaypoint != null) {
            ClientAccess.setGPSWaypoint(this.rightClickedWaypoint);
        }
    }

    private void openEditDialog(S2C_SyncWaypointsPacket.WaypointEntry entry, int type) {
        int i;
        this.showPopup = false;
        this.editingWaypoint = entry;
        this.editType = type;
        this.showEditDialog = true;
        this.dialogOpenTime = System.currentTimeMillis();
        this.saveHoverProgress = 0.0f;
        this.cancelHoverProgress = 0.0f;
        for (i = 0; i < this.colorHoverProgress.length; ++i) {
            this.colorHoverProgress[i] = 0.0f;
        }
        for (i = 0; i < this.iconHoverProgress.length; ++i) {
            this.iconHoverProgress[i] = 0.0f;
        }
        this.showItemPicker = false;
        if (entry != null) {
            String cleaned;
            this.selectedIconIndex = entry.iconIndex();
            this.selectedCustomItem = ClientAccess.getCustomItemIconString(entry.name());
            if (!this.selectedCustomItem.isEmpty()) {
                this.selectedIconIndex = -2;
            }
            if ((cleaned = entry.cleanName()).startsWith("\u00a7") && cleaned.length() >= 2) {
                this.selectedColorCode = cleaned.charAt(1);
                this.nameInput.setValue(FullMapScreen.normalizeForSearch(cleaned.substring(2)));
            } else {
                this.selectedColorCode = (char)102;
                this.nameInput.setValue(FullMapScreen.normalizeForSearch(cleaned));
            }
        } else {
            this.selectedIconIndex = -1;
            this.selectedCustomItem = "";
            this.selectedColorCode = (char)102;
            this.nameInput.setValue("");
        }
        this.nameInput.setVisible(true);
        this.nameInput.setFocused(true);
    }

    private void closeEditDialog(boolean save) {
        if (save) {
            LocalPlayer player;
            double y;
            String nameText = this.nameInput.getValue().trim();
            if (nameText.isEmpty()) {
                this.errorShakeTicks = 8;
                Minecraft.getInstance().getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((Holder)SoundEvents.NOTE_BLOCK_BASS, (float)0.6f));
                return;
            }
            String smallCapsName = FullMapScreen.toSmallCaps(nameText);
            String finalName = "\u00a7" + this.selectedColorCode + smallCapsName;
            if (this.editType == 2) {
                if (this.selectedIconIndex == -2 && !this.selectedCustomItem.isEmpty()) {
                    finalName = finalName + " [item=" + this.selectedCustomItem + "]";
                } else if (this.selectedIconIndex != -1) {
                    finalName = finalName + " [icon=" + this.selectedIconIndex + "]";
                }
            }
            double d = y = (player = Minecraft.getInstance().player) != null ? player.getY() : 64.0;
            if (this.editingWaypoint != null) {
                ModNetwork.sendToServer(new C2S_AddWaypointPacket(this.editingWaypoint.id(), finalName, this.editingWaypoint.x(), this.editingWaypoint.y(), this.editingWaypoint.z(), this.editingWaypoint.type()));
            } else {
                ModNetwork.sendToServer(new C2S_AddWaypointPacket(finalName, this.clickedWorldX, y, this.clickedWorldZ, this.editType));
            }
            Minecraft.getInstance().getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((Holder)SoundEvents.NOTE_BLOCK_CHIME, (float)1.2f));
        }
        this.showEditDialog = false;
        this.nameInput.setVisible(false);
        this.nameInput.setFocused(false);
        this.editingWaypoint = null;
    }

    private void teleportToLocation() {
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        if (connection != null) {
            double targetX = this.clickedWorldX;
            double targetZ = this.clickedWorldZ;
            if (this.rightClickedWaypoint != null) {
                targetX = this.rightClickedWaypoint.x();
                targetZ = this.rightClickedWaypoint.z();
            }
            connection.sendCommand("emaps tp " + (int)targetX + " " + (int)targetZ);
        }
    }

    private float getPinScale() {
        Minecraft mc = Minecraft.getInstance();
        double guiScale = mc.getWindow().getGuiScale();
        if (guiScale <= 0.0) {
            guiScale = 1.0;
        }
        double mapGuiScale = Math.min(3.0, guiScale);
        double minZoom = (double)mc.getWindow().getHeight() / mapGuiScale / 2048.0;
        double zoomFactor = Math.pow(1.0 / minZoom, 0.14285714285714285);
        double thresholdZoom = 15.0 / Math.pow(zoomFactor, 9.0);
        float pinScale = 1.5f;
        if (this.zoomScale < thresholdZoom && (pinScale = 1.5f * (float)(this.zoomScale / thresholdZoom)) < 0.3f) {
            pinScale = 0.3f;
        }
        return pinScale;
    }

    private double getWaypointScreenX(double worldX) {
        Minecraft mc = Minecraft.getInstance();
        double guiScale = mc.getWindow().getGuiScale();
        if (guiScale <= 0.0) {
            guiScale = 1.0;
        }
        double mapGuiScale = Math.min(3.0, guiScale);
        double virtualW = (double)mc.getWindow().getWidth() / mapGuiScale;
        double mapX = (-1024.0 - this.mapCenterX) * this.zoomScale + virtualW / 2.0;
        int intMapX = (int)Math.round(mapX);
        return (double)intMapX + (worldX - -1024.0) * this.zoomScale;
    }

    private double getWaypointScreenZ(double worldZ) {
        Minecraft mc = Minecraft.getInstance();
        double guiScale = mc.getWindow().getGuiScale();
        if (guiScale <= 0.0) {
            guiScale = 1.0;
        }
        double mapGuiScale = Math.min(3.0, guiScale);
        double virtualH = (double)mc.getWindow().getHeight() / mapGuiScale;
        double mapZ = (-1024.0 - this.mapCenterZ) * this.zoomScale + virtualH / 2.0;
        int intMapZ = (int)Math.round(mapZ);
        return (double)intMapZ + (worldZ - -1024.0) * this.zoomScale;
    }

    private boolean isHoveringWaypoint(double mouseX, double mouseY, double wx, double wz, float pinScale) {
        double halfW = Math.max(8.0, 7.0 * (double)pinScale);
        double pinH = 11.0 * (double)pinScale;
        return mouseX >= wx - halfW && mouseX <= wx + halfW && mouseY >= wz - pinH - 6.0 && mouseY <= wz + 2.0;
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int h;
        int w;
        Minecraft mc = Minecraft.getInstance();
        double guiScale = mc.getWindow().getGuiScale();
        if (guiScale <= 0.0) {
            guiScale = 1.0;
        }
        double mapGuiScale = Math.min(3.0, guiScale);
        float finalScale = (float)(mapGuiScale / guiScale);
        int virtualW = (int)((double)mc.getWindow().getWidth() / mapGuiScale);
        int virtualH = (int)((double)mc.getWindow().getHeight() / mapGuiScale);
        mouseX /= (double)finalScale;
        mouseY /= (double)finalScale;
        if (!this.showEditDialog && !this.showPopup && button == 0) {
            int zoneButtonW = 86;
            int zoneButtonH = 15;
            int zoneButtonX = virtualW - zoneButtonW - 8;
            int zoneToggleY = virtualH - zoneButtonH - 8;
            if (mouseX >= (double)zoneButtonX && mouseX <= (double)(zoneButtonX + zoneButtonW) && mouseY >= (double)zoneToggleY && mouseY <= (double)(zoneToggleY + zoneButtonH)) {
                ClientZoneCache.setZonesVisible(!ClientZoneCache.zonesVisible());
                MinimapOverlay.saveConfig();
                this.playClickSound();
                return true;
            }
            int zoneEditY = zoneToggleY - zoneButtonH - 4;
            if (ClientZoneCache.canEdit() && mouseX >= (double)zoneButtonX && mouseX <= (double)(zoneButtonX + zoneButtonW) && mouseY >= (double)zoneEditY && mouseY <= (double)(zoneEditY + zoneButtonH)) {
                Minecraft.getInstance().setScreen((Screen)new ZoneEditorScreen(this, this.mapCenterX, this.mapCenterZ, this.zoomScale));
                this.playClickSound();
                return true;
            }
        }
        if (this.showEditDialog) {
            int dialogW = 200;
            int dialogH = this.editType == 2 ? 250 : 150;
            int dialogX = (virtualW - dialogW) / 2;
            int dialogY = (virtualH - dialogH) / 2;
            int startColorX = dialogX + 17;
            int startColorY = dialogY + 80;
            int size = 13;
            int gap = 4;
            for (int i = 0; i < PALETTE_COLORS.length; ++i) {
                int row = i / 10;
                int col = i % 10;
                int bx = startColorX + col * (size + gap);
                int by = startColorY + row * (size + 4);
                if (!(mouseX >= (double)bx) || !(mouseX <= (double)(bx + size)) || !(mouseY >= (double)by) || !(mouseY <= (double)(by + size))) continue;
                this.selectedColorCode = PALETTE_CODES[i];
                this.playClickSound();
                return true;
            }
            if (this.editType == 2) {
                int startIconX = dialogX + 23;
                int startIconY = dialogY + 125;
                int iconBoxSize = 14;
                int iconGap = 6;
                for (int i = 0; i < 30; ++i) {
                    int row = i / 8;
                    int col = i % 8;
                    int bx = startIconX + col * (iconBoxSize + iconGap);
                    int by = startIconY + row * (iconBoxSize + 4);
                    if (!(mouseX >= (double)bx) || !(mouseX <= (double)(bx + iconBoxSize)) || !(mouseY >= (double)by) || !(mouseY <= (double)(by + iconBoxSize))) continue;
                    this.selectedIconIndex = i;
                    this.selectedCustomItem = "";
                    this.playClickSound();
                    return true;
                }
                int rowDefault = 3;
                int colDefault = 7;
                int bxDefault = startIconX + colDefault * (iconBoxSize + iconGap);
                int byDefault = startIconY + rowDefault * (iconBoxSize + 4);
                if (mouseX >= (double)bxDefault && mouseX <= (double)(bxDefault + iconBoxSize) && mouseY >= (double)byDefault && mouseY <= (double)(byDefault + iconBoxSize)) {
                    this.selectedIconIndex = -1;
                    this.selectedCustomItem = "";
                    this.playClickSound();
                    return true;
                }
                int rowPlus = 3;
                int colPlus = 6;
                int bxPlus = startIconX + colPlus * (iconBoxSize + iconGap);
                int byPlus = startIconY + rowPlus * (iconBoxSize + 4);
                if (mouseX >= (double)bxPlus && mouseX <= (double)(bxPlus + iconBoxSize) && mouseY >= (double)byPlus && mouseY <= (double)(byPlus + iconBoxSize)) {
                    boolean bl = this.showItemPicker = !this.showItemPicker;
                    if (this.showItemPicker) {
                        this.refreshPlayerInventoryItems();
                    }
                    this.playClickSound();
                    return true;
                }
                if (this.showItemPicker) {
                    int pickerX = dialogX + dialogW + 6;
                    int pickerY = dialogY;
                    int pickerW = 114;
                    int pickerH = dialogH;
                    int startSlotX = pickerX + 8;
                    int startSlotY = pickerY + 28;
                    int slotSize = 22;
                    int slotGap = 3;
                    int cols = 4;
                    for (int k = 0; k < this.playerInventoryItems.size(); ++k) {
                        int r = k / cols;
                        int c = k % cols;
                        int sx = startSlotX + c * (slotSize + slotGap);
                        int sy = startSlotY + r * (slotSize + slotGap);
                        if (sy + slotSize > pickerY + pickerH - 10) break;
                        if (!(mouseX >= (double)sx) || !(mouseX <= (double)(sx + slotSize)) || !(mouseY >= (double)sy) || !(mouseY <= (double)(sy + slotSize))) continue;
                        ItemStack stack = this.playerInventoryItems.get(k);
                        this.selectedCustomItem = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
                        this.selectedIconIndex = -2;
                        this.playClickSound();
                        return true;
                    }
                }
            }
            int btnSaveX = dialogX + 15;
            int btnSaveY = dialogY + dialogH - 25;
            int btnW = 80;
            int btnH = 16;
            if (mouseX >= (double)btnSaveX && mouseX <= (double)(btnSaveX + btnW) && mouseY >= (double)btnSaveY && mouseY <= (double)(btnSaveY + btnH)) {
                this.closeEditDialog(true);
                return true;
            }
            int btnCancelX = dialogX + dialogW - 95;
            int btnCancelY = dialogY + dialogH - 25;
            if (mouseX >= (double)btnCancelX && mouseX <= (double)(btnCancelX + btnW) && mouseY >= (double)btnCancelY && mouseY <= (double)(btnCancelY + btnH)) {
                this.closeEditDialog(false);
                this.playClickSound();
                return true;
            }
            if (this.nameInput.isMouseOver(mouseX, mouseY)) {
                this.nameInput.setFocused(true);
            } else {
                this.nameInput.setFocused(false);
            }
            return true;
        }
        if (this.showPopup) {
            int clickedIndex;
            int x1 = (int)this.popupMouseX + 4;
            int y1 = (int)this.popupMouseY;
            int menuW = 120;
            int x2 = x1 + menuW;
            List<String> options = this.getPopupOptions();
            int numOptions = options.size();
            int y2 = y1 + 8 + numOptions * 20;
            this.showPopup = false;
            if (mouseX >= (double)x1 && mouseX <= (double)x2 && mouseY >= (double)y1 && mouseY <= (double)y2 && (clickedIndex = (int)(mouseY - (double)(y1 + 4)) / 20) >= 0 && clickedIndex < numOptions) {
                String option = options.get(clickedIndex);
                this.handlePopupOption(option);
                this.playClickSound();
            }
            return true;
        }
        if (!this.showEditDialog && !this.showPopup && mouseX < 95.0) {
            if (this.searchInput != null) {
                if (mouseX >= 8.0 && mouseX <= 87.0 && mouseY >= 34.0 && mouseY <= 46.0) {
                    this.searchInput.setFocused(true);
                    return true;
                }
                this.searchInput.setFocused(false);
            }
            int sidebarW = 95;
            int sidebarMaxY = (int)Math.ceil((float)this.height / finalScale);
            int settingsY = sidebarMaxY - 72;
            int startY = 46;
            int availableH = settingsY - 20 - startY;
            int boxH = availableH / 2;
            for (int cat = 0; cat < 2; ++cat) {
                int clickIdx;
                int boxY = startY + cat * boxH;
                int frameY1 = boxY + 8;
                int frameH1 = boxH - 14;
                int boxW = sidebarW - 16;
                if (!(mouseY >= (double)frameY1) || !(mouseY <= (double)(frameY1 + frameH1))) continue;
                List<S2C_SyncWaypointsPacket.WaypointEntry> catWaypoints = cat == 0 ? this.cachedSidebarWaypoints0 : this.cachedSidebarWaypoints1;
                int lineH = 16;
                int maxLines = (frameH1 - 2) / lineH;
                boolean scrollbarVisible = catWaypoints.size() > maxLines;
                int actualW = boxW - (scrollbarVisible ? 4 : 0);
                if (!(mouseX >= 8.0) || !(mouseX <= (double)(8 + actualW)) || (clickIdx = this.boxScrollOffset[cat] + (int)((mouseY - (double)(frameY1 + 1)) / (double)lineH)) < 0 || clickIdx >= catWaypoints.size() || !((mouseY - (double)(frameY1 + 1)) % (double)lineH < 14.0)) continue;
                S2C_SyncWaypointsPacket.WaypointEntry clicked = catWaypoints.get(clickIdx);
                if (button == 0) {
                    this.targetMapCenterX = clicked.x();
                    this.targetMapCenterZ = clicked.z();
                    this.playClickSound();
                    return true;
                }
                if (button != 1) continue;
                this.rightClickedWaypoint = clicked;
                this.showPopup = true;
                List<String> popupOptions = this.getPopupOptions();
                int popupH = 8 + popupOptions.size() * 20;
                int popupW = 120;
                double adjX = mouseX;
                double adjY = mouseY;
                if (adjX + (double)popupW + 4.0 > (double)virtualW) {
                    adjX = virtualW - popupW - 4;
                }
                if (adjY + (double)popupH > (double)virtualH) {
                    adjY = virtualH - popupH;
                }
                if (adjX < 0.0) {
                    adjX = 0.0;
                }
                if (adjY < 0.0) {
                    adjY = 0.0;
                }
                this.popupMouseX = adjX;
                this.popupMouseY = adjY;
                this.popupOpenTime = System.currentTimeMillis();
                for (int k = 0; k < this.popupHoverProgress.length; ++k) {
                    this.popupHoverProgress[k] = 0.0f;
                }
                this.playClickSound();
                return true;
            }
            int frameX = 8;
            int frameY = settingsY;
            int frameW = 79;
            int frameH = 14;
            if (mouseX >= (double)frameX && mouseX <= (double)(frameX + 22) && mouseY >= (double)frameY && mouseY <= (double)(frameY + frameH)) {
                float newScale = (float)Math.round((MinimapOverlay.minimapScale - 0.05f) * 100.0f) / 100.0f;
                if (newScale >= 1.2f) {
                    MinimapOverlay.minimapScale = newScale;
                    MinimapOverlay.saveConfig();
                    this.playClickSound();
                }
                return true;
            }
            if (mouseX >= (double)(frameX + frameW - 22) && mouseX <= (double)(frameX + frameW) && mouseY >= (double)frameY && mouseY <= (double)(frameY + frameH)) {
                float newScale = (float)Math.round((MinimapOverlay.minimapScale + 0.05f) * 100.0f) / 100.0f;
                if (newScale <= 1.7f) {
                    MinimapOverlay.minimapScale = newScale;
                    MinimapOverlay.saveConfig();
                    this.playClickSound();
                }
                return true;
            }
            int btnW = 79;
            int btnH = 12;
            int btnLimitY = settingsY + 18;
            if (mouseX >= 8.0 && mouseX <= (double)(8 + btnW) && mouseY >= (double)btnLimitY && mouseY <= (double)(btnLimitY + btnH)) {
                MinimapOverlay.hideOutsideWaypoints = !MinimapOverlay.hideOutsideWaypoints;
                MinimapOverlay.saveConfig();
                this.playClickSound();
                return true;
            }
            int btnHartaY = settingsY + 34;
            if (mouseX >= 8.0 && mouseX <= (double)(8 + btnW) && mouseY >= (double)btnHartaY && mouseY <= (double)(btnHartaY + btnH)) {
                ClientAccess.hideFullMapWaypoints = !ClientAccess.hideFullMapWaypoints;
                MinimapOverlay.saveConfig();
                this.playClickSound();
                return true;
            }
            int btnMiniY = settingsY + 50;
            if (mouseX >= 8.0 && mouseX <= (double)(8 + btnW) && mouseY >= (double)btnMiniY && mouseY <= (double)(btnMiniY + btnH)) {
                ClientAccess.hideMinimapWaypoints = !ClientAccess.hideMinimapWaypoints;
                MinimapOverlay.saveConfig();
                this.playClickSound();
                return true;
            }
            return true;
        }
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        if (button == 0) {
            w = virtualW;
            h = virtualH;
            float pScale = this.getPinScale();
            for (S2C_SyncWaypointsPacket.WaypointEntry entry : ClientAccess.waypoints) {
                double wz;
                double wx;
                if (ClientAccess.hideFullMapWaypoints && (ClientAccess.activeGPSWaypoint == null || ClientAccess.activeGPSWaypoint.id() != entry.id()) || !this.isHoveringWaypoint(mouseX, mouseY, wx = this.getWaypointScreenX(entry.x()), wz = this.getWaypointScreenZ(entry.z()), pScale)) continue;
                long currentTime = System.currentTimeMillis();
                if (this.lastClickedWaypointId == entry.id() && currentTime - this.lastWaypointClickTime < 350L) {
                    if (ClientAccess.activeGPSWaypoint != null && ClientAccess.activeGPSWaypoint.id() == entry.id()) {
                        ClientAccess.setGPSWaypoint(null);
                    } else {
                        ClientAccess.setGPSWaypoint(entry);
                    }
                    this.lastClickedWaypointId = -1;
                } else {
                    this.lastWaypointClickTime = currentTime;
                    this.lastClickedWaypointId = entry.id();
                }
                return true;
            }
            this.isDragging = true;
            this.lastDragMouseX = mouseX;
            this.lastDragMouseY = mouseY;
            return true;
        }
        if (button == 1) {
            w = virtualW;
            h = virtualH;
            this.rightClickedWaypoint = null;
            float pScale = this.getPinScale();
            for (S2C_SyncWaypointsPacket.WaypointEntry entry : ClientAccess.waypoints) {
                double wz;
                double wx;
                if (ClientAccess.hideFullMapWaypoints && (ClientAccess.activeGPSWaypoint == null || ClientAccess.activeGPSWaypoint.id() != entry.id()) || !this.isHoveringWaypoint(mouseX, mouseY, wx = this.getWaypointScreenX(entry.x()), wz = this.getWaypointScreenZ(entry.z()), pScale)) continue;
                this.rightClickedWaypoint = entry;
                break;
            }
            this.clickedWorldX = this.mapCenterX + (mouseX - (double)w / 2.0) / this.zoomScale;
            this.clickedWorldZ = this.mapCenterZ + (mouseY - (double)h / 2.0) / this.zoomScale;
            this.showPopup = true;
            List<String> popupOptions = this.getPopupOptions();
            int popupH = 8 + popupOptions.size() * 20;
            int popupW = 120;
            double adjX = mouseX;
            double adjY = mouseY;
            if (adjX + (double)popupW + 4.0 > (double)w) {
                adjX = w - popupW - 4;
            }
            if (adjY + (double)popupH > (double)h) {
                adjY = h - popupH;
            }
            if (adjX < 0.0) {
                adjX = 0.0;
            }
            if (adjY < 0.0) {
                adjY = 0.0;
            }
            this.popupMouseX = adjX;
            this.popupMouseY = adjY;
            this.popupOpenTime = System.currentTimeMillis();
            for (int i = 0; i < this.popupHoverProgress.length; ++i) {
                this.popupHoverProgress[i] = 0.0f;
            }
            return true;
        }
        return false;
    }

    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        Minecraft mc = Minecraft.getInstance();
        double guiScale = mc.getWindow().getGuiScale();
        if (guiScale <= 0.0) {
            guiScale = 1.0;
        }
        double mapGuiScale = Math.min(3.0, guiScale);
        float finalScale = (float)(mapGuiScale / guiScale);
        mouseX /= (double)finalScale;
        mouseY /= (double)finalScale;
        if (this.showEditDialog) {
            return true;
        }
        if (button == 0) {
            this.isDragging = false;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        Minecraft mc = Minecraft.getInstance();
        double guiScale = mc.getWindow().getGuiScale();
        if (guiScale <= 0.0) {
            guiScale = 1.0;
        }
        double mapGuiScale = Math.min(3.0, guiScale);
        float finalScale = (float)(mapGuiScale / guiScale);
        mouseX /= (double)finalScale;
        mouseY /= (double)finalScale;
        dragX /= (double)finalScale;
        dragY /= (double)finalScale;
        if (this.showEditDialog) {
            return true;
        }
        if (this.isDragging && !this.showPopup) {
            this.mapCenterX -= dragX / this.zoomScale;
            this.mapCenterZ -= dragY / this.zoomScale;
            this.targetMapCenterX = this.mapCenterX;
            this.targetMapCenterZ = this.mapCenterZ;
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        Minecraft mc = Minecraft.getInstance();
        double guiScale = mc.getWindow().getGuiScale();
        if (guiScale <= 0.0) {
            guiScale = 1.0;
        }
        double mapGuiScale = Math.min(3.0, guiScale);
        float finalScale = (float)(mapGuiScale / guiScale);
        mouseX /= (double)finalScale;
        mouseY /= (double)finalScale;
        if (this.showEditDialog) {
            return true;
        }
        if (!this.showPopup) {
            if (mouseX < 95.0) {
                int sidebarMaxY = (int)Math.ceil((float)this.height / finalScale);
                int settingsY = sidebarMaxY - 72;
                int startY = 46;
                int availableH = settingsY - 20 - startY;
                int boxH = availableH / 2;
                for (int cat = 0; cat < 2; ++cat) {
                    int boxY = startY + cat * boxH;
                    int frameY1 = boxY + 8;
                    int frameH1 = boxH - 14;
                    if (!(mouseY >= (double)frameY1) || !(mouseY <= (double)(frameY1 + frameH1))) continue;
                    List<S2C_SyncWaypointsPacket.WaypointEntry> catWaypoints = cat == 0 ? this.cachedSidebarWaypoints0 : this.cachedSidebarWaypoints1;
                    int count = catWaypoints.size();
                    int lineH = 16;
                    int maxLines = (frameH1 - 2) / lineH;
                    int maxScroll = Math.max(0, count - maxLines);
                    this.boxScrollOffset[cat] = Math.max(0, Math.min(maxScroll, this.boxScrollOffset[cat] - (int)delta));
                    return true;
                }
                return true;
            }
            double minZoom = (double)mc.getWindow().getHeight() / mapGuiScale / 2048.0;
            double zoomFactor = Math.pow(15.0 / minZoom, 0.05);
            double steps = mc.player != null && mc.player.hasPermissions(2) ? 25.0 : 14.0;
            double maxZoomOut = 15.0 / Math.pow(zoomFactor, steps);
            if (delta > 0.0) {
                this.zoomScale *= zoomFactor;
            } else if (delta < 0.0) {
                this.zoomScale /= zoomFactor;
            }
            if (this.zoomScale < maxZoomOut) {
                this.zoomScale = maxZoomOut;
            }
            if (this.zoomScale > 15.0) {
                this.zoomScale = 15.0;
            }
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (this.showEditDialog) {
            if (keyCode == 256) {
                this.closeEditDialog(false);
                return true;
            }
            if (keyCode == 257 || keyCode == 335) {
                this.closeEditDialog(true);
                return true;
            }
            if (this.nameInput.keyPressed(keyCode, scanCode, modifiers)) {
                return true;
            }
            return true;
        }
        if (this.searchInput != null && this.searchInput.isFocused()) {
            if (keyCode == 256) {
                this.searchInput.setFocused(false);
                return true;
            }
            if (this.searchInput.keyPressed(keyCode, scanCode, modifiers)) {
                return true;
            }
        }
        if (this.showPopup) {
            if (keyCode == 256) {
                this.showPopup = false;
                return true;
            }
            return super.keyPressed(keyCode, scanCode, modifiers);
        }
        if (keyCode == 261) {
            Minecraft mc = Minecraft.getInstance();
            double guiScale = mc.getWindow().getGuiScale();
            if (guiScale <= 0.0) {
                guiScale = 1.0;
            }
            double mapGuiScale = Math.min(3.0, guiScale);
            double mouseX = mc.mouseHandler.xpos() / mapGuiScale;
            double mouseY = mc.mouseHandler.ypos() / mapGuiScale;
            float pScale = this.getPinScale();
            for (S2C_SyncWaypointsPacket.WaypointEntry entry : ClientAccess.waypoints) {
                double wz;
                double wx = this.getWaypointScreenX(entry.x());
                if (!this.isHoveringWaypoint(mouseX, mouseY, wx, wz = this.getWaypointScreenZ(entry.z()), pScale)) continue;
                ModNetwork.sendToServer(new C2S_DeleteWaypointPacket(entry.id()));
                return true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    public boolean charTyped(char codePoint, int modifiers) {
        if (this.showEditDialog) {
            if (this.nameInput.charTyped(codePoint, modifiers)) {
                return true;
            }
            return true;
        }
        if (this.searchInput != null && this.searchInput.isFocused() && this.searchInput.charTyped(codePoint, modifiers)) {
            return true;
        }
        return super.charTyped(codePoint, modifiers);
    }

    public void tick() {
        super.tick();
        if (this.nameInput != null) {
            this.nameInput.moveCursorToEnd();
        }
        if (this.searchInput != null) {
            this.searchInput.moveCursorToEnd();
        }
        if (this.errorShakeTicks > 0) {
            --this.errorShakeTicks;
        }
    }

    public boolean isPauseScreen() {
        return false;
    }

    private static void renderThinBorderStatic(GuiGraphics guiGraphics, int x, int y, int w, int h, int color) {
        guiGraphics.fill(x, y, x + w, y + 1, color);
        guiGraphics.fill(x, y + h - 1, x + w, y + h, color);
        guiGraphics.fill(x, y + 1, x + 1, y + h - 1, color);
        guiGraphics.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
    }

    private static void drawVectorPin(Matrix4f matrix, BufferBuilder bufferbuilder, float radius, float centerY, float r, float g, float b, float a) {
        int segments = 24;
        for (int i = 0; i < segments; ++i) {
            float angle1 = (float)((double)i * 2.0 * Math.PI / (double)segments);
            float angle2 = (float)((double)(i + 1) * 2.0 * Math.PI / (double)segments);
            float x1 = (float)Math.cos(angle1) * radius;
            float y1 = (float)Math.sin(angle1) * radius + centerY;
            float x2 = (float)Math.cos(angle2) * radius;
            float y2 = (float)Math.sin(angle2) * radius + centerY;
            bufferbuilder.vertex(matrix, 0.0f, centerY, 0.0f).color(r, g, b, a).endVertex();
            bufferbuilder.vertex(matrix, x1, y1, 0.0f).color(r, g, b, a).endVertex();
            bufferbuilder.vertex(matrix, x2, y2, 0.0f).color(r, g, b, a).endVertex();
        }
        float xLeft = -0.8f * radius;
        float yLeft = centerY + 0.6f * radius;
        float xRight = 0.8f * radius;
        float yRight = centerY + 0.6f * radius;
        bufferbuilder.vertex(matrix, 0.0f, 0.0f, 0.0f).color(r, g, b, a).endVertex();
        bufferbuilder.vertex(matrix, xLeft, yLeft, 0.0f).color(r, g, b, a).endVertex();
        bufferbuilder.vertex(matrix, xRight, yRight, 0.0f).color(r, g, b, a).endVertex();
    }

    private static void drawWaypointIconOrPin(GuiGraphics guiGraphics, S2C_SyncWaypointsPacket.WaypointEntry entry, double x, double y, int color, float pinScale) {
        ItemStack itemStack = ClientAccess.getItemIcon(entry.name());
        if (itemStack != null && !itemStack.isEmpty()) {
            guiGraphics.pose().pushPose();
            guiGraphics.pose().translate(x, y, 0.0);
            guiGraphics.pose().scale(pinScale * 0.75f, pinScale * 0.75f, 1.0f);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            Tesselator tesselator = Tesselator.getInstance();
            BufferBuilder buffer = tesselator.getBuilder();
            buffer.begin(VertexFormat.Mode.TRIANGLE_FAN, DefaultVertexFormat.POSITION_COLOR);
            Matrix4f matrix = guiGraphics.pose().last().pose();
            buffer.vertex(matrix, 1.0f, -7.0f, 0.0f).color(0.0f, 0.0f, 0.0f, 0.65f).endVertex();
            int steps = 16;
            for (int i = 0; i <= steps; ++i) {
                float angle = (float)((double)(i * 2) * Math.PI / (double)steps);
                float sx = 1.0f + (float)Math.cos(angle) * 9.5f;
                float sy = -7.0f + (float)Math.sin(angle) * 9.5f;
                buffer.vertex(matrix, sx, sy, 0.0f).color(0.0f, 0.0f, 0.0f, 0.0f).endVertex();
            }
            tesselator.end();
            RenderSystem.disableBlend();
            guiGraphics.renderItem(itemStack, -8, -16);
            RenderSystem.disableDepthTest();
            guiGraphics.pose().popPose();
            return;
        }
        int idx = entry.iconIndex();
        if (idx == -1) {
            FullMapScreen.drawWaypointPin(guiGraphics, x, y, color, pinScale);
            return;
        }
        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate(x, y, 0.0);
        guiGraphics.pose().scale(pinScale, pinScale, 1.0f);
        float r = (float)(color >> 16 & 0xFF) / 255.0f;
        float g = (float)(color >> 8 & 0xFF) / 255.0f;
        float b = (float)(color & 0xFF) / 255.0f;
        int col = idx % 8;
        int row = idx / 8;
        int u = col * 64;
        int v = row * 64;
        int size = 12;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor((float)0.0f, (float)0.0f, (float)0.0f, (float)0.75f);
        guiGraphics.blit(WAYPOINT_ICONS, -5, -11, size, size, (float)u, (float)v, 64, 64, 512, 512);
        RenderSystem.setShaderColor((float)r, (float)g, (float)b, (float)1.0f);
        guiGraphics.blit(WAYPOINT_ICONS, -6, -12, size, size, (float)u, (float)v, 64, 64, 512, 512);
        RenderSystem.setShaderColor((float)1.0f, (float)1.0f, (float)1.0f, (float)1.0f);
        RenderSystem.disableBlend();
        guiGraphics.pose().popPose();
    }

    private static void drawWaypointPin(GuiGraphics guiGraphics, double x, double y, int color, float pinScale) {
        float y2;
        float x2;
        float y1;
        float x1;
        float angle2;
        float angle1;
        int i;
        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate(x, y, 0.0);
        guiGraphics.pose().scale(pinScale, pinScale, 1.0f);
        Matrix4f matrix = guiGraphics.pose().last().pose();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder bufferbuilder = tesselator.getBuilder();
        bufferbuilder.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate(1.0, 1.0, 0.0);
        Matrix4f shadowMatrix = guiGraphics.pose().last().pose();
        FullMapScreen.drawVectorPin(shadowMatrix, bufferbuilder, 4.8f, -7.5f, 0.0f, 0.0f, 0.0f, 0.35f);
        tesselator.end();
        guiGraphics.pose().popPose();
        bufferbuilder.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        FullMapScreen.drawVectorPin(matrix, bufferbuilder, 4.8f, -7.5f, 0.0f, 0.0f, 0.0f, 1.0f);
        tesselator.end();
        float r = (float)(color >> 16 & 0xFF) / 255.0f;
        float g = (float)(color >> 8 & 0xFF) / 255.0f;
        float b = (float)(color & 0xFF) / 255.0f;
        bufferbuilder.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        FullMapScreen.drawVectorPin(matrix, bufferbuilder, 3.8f, -7.5f, r, g, b, 1.0f);
        tesselator.end();
        bufferbuilder.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        int segments = 16;
        for (i = 0; i < segments; ++i) {
            angle1 = (float)((double)i * 2.0 * Math.PI / (double)segments);
            angle2 = (float)((double)(i + 1) * 2.0 * Math.PI / (double)segments);
            x1 = (float)Math.cos(angle1) * 1.5f;
            y1 = (float)Math.sin(angle1) * 1.5f - 7.5f;
            x2 = (float)Math.cos(angle2) * 1.5f;
            y2 = (float)Math.sin(angle2) * 1.5f - 7.5f;
            bufferbuilder.vertex(matrix, 0.0f, -7.5f, 0.0f).color(0.0f, 0.0f, 0.0f, 1.0f).endVertex();
            bufferbuilder.vertex(matrix, x1, y1, 0.0f).color(0.0f, 0.0f, 0.0f, 1.0f).endVertex();
            bufferbuilder.vertex(matrix, x2, y2, 0.0f).color(0.0f, 0.0f, 0.0f, 1.0f).endVertex();
        }
        tesselator.end();
        bufferbuilder.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        for (i = 0; i < segments; ++i) {
            angle1 = (float)((double)i * 2.0 * Math.PI / (double)segments);
            angle2 = (float)((double)(i + 1) * 2.0 * Math.PI / (double)segments);
            x1 = (float)Math.cos(angle1) * 0.7f;
            y1 = (float)Math.sin(angle1) * 0.7f - 7.5f;
            x2 = (float)Math.cos(angle2) * 0.7f;
            y2 = (float)Math.sin(angle2) * 0.7f - 7.5f;
            bufferbuilder.vertex(matrix, 0.0f, -7.5f, 0.0f).color(1.0f, 1.0f, 1.0f, 1.0f).endVertex();
            bufferbuilder.vertex(matrix, x1, y1, 0.0f).color(1.0f, 1.0f, 1.0f, 1.0f).endVertex();
            bufferbuilder.vertex(matrix, x2, y2, 0.0f).color(1.0f, 1.0f, 1.0f, 1.0f).endVertex();
        }
        tesselator.end();
        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
        guiGraphics.pose().popPose();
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
        int steps = 16;
        for (int i = 0; i <= steps; ++i) {
            float angle = (float)((double)(i * 2) * Math.PI / (double)steps);
            float x = cx + (float)Math.cos(angle) * radius;
            float y = cy + (float)Math.sin(angle) * radius;
            buffer.vertex(matrix, x, y, 0.0f).color(red, green, blue, 0.0f).endVertex();
        }
        tesselator.end();
        RenderSystem.disableBlend();
    }

    private void drawRouteThick(GuiGraphics gui, List<Vec3> route, Vec3 realStart, double thickness, int color) {
        if (route.size() < 2) {
            return;
        }
        float alpha = (float)(color >> 24 & 0xFF) / 255.0f;
        float red = (float)(color >> 16 & 0xFF) / 255.0f;
        float green = (float)(color >> 8 & 0xFF) / 255.0f;
        float blue = (float)(color & 0xFF) / 255.0f;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.disableCull();
        RenderSystem.disableDepthTest();
        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder buffer = tesselator.getBuilder();
        Matrix4f matrix = gui.pose().last().pose();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        Minecraft mc = Minecraft.getInstance();
        double minScreenX = -100.0;
        double maxScreenX = mc.getWindow().getGuiScaledWidth() + 100;
        double minScreenZ = -100.0;
        double maxScreenZ = mc.getWindow().getGuiScaledHeight() + 100;
        for (int i = 0; i < route.size() - 2; ++i) {
            double dY;
            double dX;
            double len;
            Vec3 p1 = i == 0 ? realStart : route.get(i);
            Vec3 p2 = route.get(i + 1);
            double s1X = this.getWaypointScreenX(p1.x);
            double s1Z = this.getWaypointScreenZ(p1.z);
            double s2X = this.getWaypointScreenX(p2.x);
            double s2Z = this.getWaypointScreenZ(p2.z);
            if (s1X < minScreenX && s2X < minScreenX || s1X > maxScreenX && s2X > maxScreenX || s1Z < minScreenZ && s2Z < minScreenZ || s1Z > maxScreenZ && s2Z > maxScreenZ || (len = Math.sqrt((dX = s2X - s1X) * dX + (dY = s2Z - s1Z) * dY)) == 0.0) continue;
            double nx = -dY / len * (thickness / 2.0);
            double ny = dX / len * (thickness / 2.0);
            buffer.vertex(matrix, (float)(s1X - nx), (float)(s1Z - ny), 0.0f).color(red, green, blue, alpha).endVertex();
            buffer.vertex(matrix, (float)(s1X + nx), (float)(s1Z + ny), 0.0f).color(red, green, blue, alpha).endVertex();
            buffer.vertex(matrix, (float)(s2X + nx), (float)(s2Z + ny), 0.0f).color(red, green, blue, alpha).endVertex();
            buffer.vertex(matrix, (float)(s2X - nx), (float)(s2Z - ny), 0.0f).color(red, green, blue, alpha).endVertex();
        }
        tesselator.end();
        buffer.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        double radius = thickness / 2.0;
        int steps = 5;
        for (int i = 0; i < route.size() - 1; ++i) {
            Vec3 p = i == route.size() - 2 ? route.get(i) : (i == 0 ? realStart : route.get(i));
            double sX = this.getWaypointScreenX(p.x);
            double sZ = this.getWaypointScreenZ(p.z);
            if (sX < minScreenX || sX > maxScreenX || sZ < minScreenZ || sZ > maxScreenZ) continue;
            for (int j = 0; j < steps; ++j) {
                float angle1 = (float)((double)(j * 2) * Math.PI / (double)steps);
                float angle2 = (float)((double)((j + 1) * 2) * Math.PI / (double)steps);
                buffer.vertex(matrix, (float)sX, (float)sZ, 0.0f).color(red, green, blue, alpha).endVertex();
                float cx1 = (float)(sX + Math.cos(angle1) * radius);
                float cy1 = (float)(sZ + Math.sin(angle1) * radius);
                buffer.vertex(matrix, cx1, cy1, 0.0f).color(red, green, blue, alpha).endVertex();
                float cx2 = (float)(sX + Math.cos(angle2) * radius);
                float cy2 = (float)(sZ + Math.sin(angle2) * radius);
                buffer.vertex(matrix, cx2, cy2, 0.0f).color(red, green, blue, alpha).endVertex();
            }
        }
        tesselator.end();
        RenderSystem.disableBlend();
        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();
    }

    private void fillGradientVertical(GuiGraphics gui, int x1, int y1, int x2, int y2, int colorTop, int colorBottom) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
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
        buffer.vertex(matrix, (float)x1, (float)y2, 0.0f).color(rB, gB, bB, aB).endVertex();
        buffer.vertex(matrix, (float)x2, (float)y2, 0.0f).color(rB, gB, bB, aB).endVertex();
        buffer.vertex(matrix, (float)x2, (float)y1, 0.0f).color(rT, gT, bT, aT).endVertex();
        buffer.vertex(matrix, (float)x1, (float)y1, 0.0f).color(rT, gT, bT, aT).endVertex();
        tesselator.end();
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    private int blendColors(int c1, int c2, float t) {
        int a1 = c1 >> 24 & 0xFF;
        int r1 = c1 >> 16 & 0xFF;
        int g1 = c1 >> 8 & 0xFF;
        int b1 = c1 & 0xFF;
        int a2 = c2 >> 24 & 0xFF;
        int r2 = c2 >> 16 & 0xFF;
        int g2 = c2 >> 8 & 0xFF;
        int b2 = c2 & 0xFF;
        int a = (int)((float)a1 + (float)(a2 - a1) * t);
        int r = (int)((float)r1 + (float)(r2 - r1) * t);
        int g = (int)((float)g1 + (float)(g2 - g1) * t);
        int b = (int)((float)b1 + (float)(b2 - b1) * t);
        return a << 24 | r << 16 | g << 8 | b;
    }

    private void playClickSound() {
        Minecraft.getInstance().getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((Holder)SoundEvents.UI_BUTTON_CLICK, (float)1.0f));
    }

    private static class ModernEditBox
    extends EditBox {
        private final Font font;
        private float focusProgress = 0.0f;
        private final String placeholder;
        private final float zOffset;

        public ModernEditBox(Font font, int x, int y, int width, int height, String placeholder, float zOffset) {
            super(font, x, y, width, height, (Component)Component.literal((String)""));
            this.font = font;
            this.placeholder = placeholder;
            this.setBordered(false);
            this.zOffset = zOffset;
        }

        public void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
            if (!this.isVisible()) {
                return;
            }
            guiGraphics.pose().pushPose();
            guiGraphics.pose().translate(0.0f, 0.0f, this.zOffset);
            float targetFocus = this.isFocused() ? 1.0f : 0.0f;
            this.focusProgress += (targetFocus - this.focusProgress) * 0.2f;
            int x = this.getX();
            int y = this.getY();
            int w = this.getWidth();
            int h = this.getHeight();
            int bgColor = -16184042;
            if (this.isFocused()) {
                bgColor = -15920609;
            }
            int cNormal = 0x20FFFFFF;
            int cFocus = -16723201;
            int a1 = cNormal >> 24 & 0xFF;
            int r1 = cNormal >> 16 & 0xFF;
            int g1 = cNormal >> 8 & 0xFF;
            int b1 = cNormal & 0xFF;
            int a2 = cFocus >> 24 & 0xFF;
            int r2 = cFocus >> 16 & 0xFF;
            int g2 = cFocus >> 8 & 0xFF;
            int b2 = cFocus & 0xFF;
            int a = (int)((float)a1 + (float)(a2 - a1) * this.focusProgress);
            int r = (int)((float)r1 + (float)(r2 - r1) * this.focusProgress);
            int g = (int)((float)g1 + (float)(g2 - g1) * this.focusProgress);
            int b = (int)((float)b1 + (float)(b2 - b1) * this.focusProgress);
            int borderColor = a << 24 | r << 16 | g << 8 | b;
            ShopRenderUtils.drawGlassPanel((GuiGraphics)guiGraphics, (int)x, (int)y, (int)w, (int)h, (int)bgColor, (int)borderColor);
            String text = this.getValue();
            if (text.isEmpty() && !this.isFocused()) {
                guiGraphics.drawString(this.font, this.placeholder, x + 4, y + (h - 8) / 2, 0x66FFFFFF, false);
            } else {
                float textYOffset = (float)(h - 8) / 2.0f;
                guiGraphics.pose().pushPose();
                guiGraphics.pose().translate(4.0f, textYOffset, 0.0f);
                super.renderWidget(guiGraphics, mouseX - 4, (int)((float)mouseY - textYOffset), partialTick);
                guiGraphics.pose().popPose();
            }
            guiGraphics.pose().popPose();
            guiGraphics.flush();
        }
    }
}
