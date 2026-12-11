package ro.solarstudios.flowcity.maps.client;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import ro.solarstudios.flowcity.maps.EMaps;
import ro.solarstudios.flowcity.maps.client.ClientMapCache;
import ro.solarstudios.flowcity.maps.client.GPSPathfinder;
import ro.solarstudios.flowcity.maps.logic.StreetGraphManager;
import ro.solarstudios.flowcity.maps.network.packet.S2C_SyncWaypointsPacket;

@Mod.EventBusSubscriber(modid="flowcitycore", value={Dist.CLIENT})
public class ClientAccess {
    public static final List<S2C_SyncWaypointsPacket.WaypointEntry> waypoints = new ArrayList<S2C_SyncWaypointsPacket.WaypointEntry>();
    public static int waypointsVersion = 0;
    public static S2C_SyncWaypointsPacket.WaypointEntry activeGPSWaypoint = null;
    public static Map<String, StreetGraphManager.StreetNode> streetNodes = new HashMap<String, StreetGraphManager.StreetNode>();
    public static final List<Vec3> activeRoute = new CopyOnWriteArrayList<Vec3>();
    public static boolean showStreetDebugLayout = false;
    public static boolean hideFullMapWaypoints = false;
    public static boolean hideMinimapWaypoints = false;
    public static int recalculateSoundCooldown = 0;
    public static int recalculateBassTimer = 0;
    private static final Map<String, Integer> iconIndexCache = new ConcurrentHashMap<String, Integer>();
    private static final Map<String, ItemStack> itemIconCache = new ConcurrentHashMap<String, ItemStack>();
    private static volatile boolean isCalculatingRoute = false;
    public static final double MAP_MIN_X = -1024.0;
    public static final double MAP_MAX_X = 1024.0;
    public static final double MAP_MIN_Z = -1024.0;
    public static final double MAP_MAX_Z = 1024.0;
    public static final int MAP_TEXTURE_SIZE = 2048;
    public static DynamicTexture cityMapTexture = null;
    public static ResourceLocation cityMapTextureLocation = null;

    public static void initMapTexture() {
        if (cityMapTexture == null) {
            cityMapTexture = new DynamicTexture(2048, 2048, false);
            cityMapTexture.setFilter(false, false);
            cityMapTextureLocation = Minecraft.getInstance().getTextureManager().register("emaps_city_map", cityMapTexture);
            ClientAccess.loadBaseMapImage();
        }
    }

    public static void loadBaseMapImage() {
        if (cityMapTexture == null) {
            return;
        }
        NativeImage img = cityMapTexture.getPixels();
        if (img != null) {
            boolean loadedBase;
            block15: {
                loadedBase = false;
                try {
                    ResourceLocation baseLoc = new ResourceLocation("flowcitycore", "textures/maps/city_base.png");
                    Optional resource = Minecraft.getInstance().getResourceManager().getResource(baseLoc);
                    if (!resource.isPresent()) break block15;
                    try (InputStream stream = ((Resource)resource.get()).open();){
                        NativeImage baseImg = NativeImage.read((InputStream)stream);
                        int w = Math.min(2048, baseImg.getWidth());
                        int h = Math.min(2048, baseImg.getHeight());
                        for (int x = 0; x < w; ++x) {
                            for (int y = 0; y < h; ++y) {
                                img.setPixelRGBA(x, y, baseImg.getPixelRGBA(x, y));
                            }
                        }
                        baseImg.close();
                        loadedBase = true;
                        EMaps.LOGGER.info("Harta de baza pre-generata a fost incarcata din resursele modului.");
                    }
                }
                catch (Exception e) {
                    EMaps.LOGGER.warn("Nu s-a putut incarca harta de baza din resurse, se foloseste fundalul implicit: " + e.getMessage());
                }
            }
            if (!loadedBase) {
                for (int x = 0; x < 2048; ++x) {
                    for (int y = 0; y < 2048; ++y) {
                        boolean isGridLine = x % 32 == 0 || y % 32 == 0;
                        img.setPixelRGBA(x, y, isGridLine ? -14803426 : -15461356);
                    }
                }
            }
            cityMapTexture.upload();
        }
    }

    public static void resetMapTexture() {
        ClientAccess.initMapTexture();
        ClientAccess.loadBaseMapImage();
    }

    public static void updateChunkInTexture(ChunkPos pos, int[] colors, boolean upload) {
        ClientAccess.initMapTexture();
        NativeImage img = cityMapTexture.getPixels();
        if (img == null) {
            return;
        }
        int startX = pos.getMinBlockX();
        int startZ = pos.getMinBlockZ();
        boolean updated = false;
        for (int z = 0; z < 16; ++z) {
            for (int x = 0; x < 16; ++x) {
                int worldX = startX + x;
                int worldZ = startZ + z;
                if (!((double)worldX >= -1024.0) || !((double)worldX <= 1024.0) || !((double)worldZ >= -1024.0) || !((double)worldZ <= 1024.0)) continue;
                int texX = (int)((double)worldX - -1024.0);
                int texY = (int)((double)worldZ - -1024.0);
                if (texX < 0 || texX >= 2048 || texY < 0 || texY >= 2048) continue;
                img.setPixelRGBA(texX, texY, colors[z * 16 + x]);
                updated = true;
            }
        }
        if (updated && upload) {
            cityMapTexture.upload();
            cityMapTexture.setFilter(false, false);
        }
    }

    /** Puncte puse doar pe client (ex. backup / panica din FlowMDT); raman si dupa sincronizarea de la server. */
    public static final java.util.Map<Integer, S2C_SyncWaypointsPacket.WaypointEntry> extraWaypoints = new java.util.LinkedHashMap<>();

    public static void setExtraWaypoint(int id, S2C_SyncWaypointsPacket.WaypointEntry entry) {
        waypoints.removeIf(w -> w.id() == id);
        if (entry == null) {
            extraWaypoints.remove(id);
            if (activeGPSWaypoint != null && activeGPSWaypoint.id() == id) setGPSWaypoint(null);
        } else {
            extraWaypoints.put(id, entry);
            waypoints.add(entry);
        }
        ++waypointsVersion;
    }

    public static void updateWaypoints(List<S2C_SyncWaypointsPacket.WaypointEntry> newEntries) {
        waypoints.clear();
        waypoints.addAll(newEntries);
        waypoints.addAll(extraWaypoints.values());
        ++waypointsVersion;
        if (activeGPSWaypoint != null) {
            boolean stillExists = false;
            for (S2C_SyncWaypointsPacket.WaypointEntry entry : waypoints) {
                if (entry.id() != activeGPSWaypoint.id()) continue;
                stillExists = true;
                activeGPSWaypoint = entry;
                break;
            }
            if (!stillExists && activeGPSWaypoint.id() >= 0) {
                activeGPSWaypoint = null;
            }
        }
    }

    public static void setGPSWaypoint(S2C_SyncWaypointsPacket.WaypointEntry entry) {
        activeGPSWaypoint = entry;
        ClientAccess.updateGPSRoute();
        if (entry == null) {
            waypoints.removeIf(w -> w.id() == -999);
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            if (entry != null) {
                mc.getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((Holder)SoundEvents.NOTE_BLOCK_CHIME, (float)1.2f));
            } else {
                mc.getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((Holder)SoundEvents.NOTE_BLOCK_BASS, (float)0.6f));
            }
        }
    }

    public static void updateGPSRoute() {
        if (activeGPSWaypoint == null || Minecraft.getInstance().player == null || Minecraft.getInstance().level == null) {
            activeRoute.clear();
            return;
        }
        if (isCalculatingRoute) {
            return;
        }
        isCalculatingRoute = true;
        Vec3 playerPos = Minecraft.getInstance().player.position();
        Vec3 targetPos = new Vec3(activeGPSWaypoint.x(), playerPos.y, activeGPSWaypoint.z());
        String currentDim = Minecraft.getInstance().level.dimension().location().toString();
        HashMap<String, StreetGraphManager.StreetNode> streetNodesCopy = new HashMap<String, StreetGraphManager.StreetNode>(streetNodes);
        ((CompletableFuture)CompletableFuture.supplyAsync(() -> GPSPathfinder.calculateRoute(playerPos, targetPos, streetNodesCopy, currentDim)).thenAccept(calculated -> Minecraft.getInstance().execute(() -> {
            activeRoute.clear();
            activeRoute.addAll((Collection<Vec3>)calculated);
            isCalculatingRoute = false;
        }))).exceptionally(throwable -> {
            Minecraft.getInstance().execute(() -> {
                isCalculatingRoute = false;
            });
            EMaps.LOGGER.error("Error calculating GPS route asynchronously", throwable);
            return null;
        });
    }

    public static void pruneActiveRoute() {
        if (activeRoute.size() < 2 || Minecraft.getInstance().player == null) {
            return;
        }
        Vec3 playerPos = Minecraft.getInstance().player.position();
        while (activeRoute.size() > 1) {
            Vec3 p0 = activeRoute.get(0);
            Vec3 p1 = activeRoute.get(1);
            double vx = p1.x - p0.x;
            double vz = p1.z - p0.z;
            double lenSq = vx * vx + vz * vz;
            if (lenSq > 0.0) {
                double wx = playerPos.x - p0.x;
                double wz = playerPos.z - p0.z;
                double t = (wx * vx + wz * vz) / lenSq;
                if (!(t > 0.9)) break;
                activeRoute.remove(0);
                continue;
            }
            activeRoute.remove(0);
        }
    }

    public static double getDistanceToActiveGPS() {
        if (activeGPSWaypoint == null || Minecraft.getInstance().player == null) {
            return 0.0;
        }
        Vec3 pos = Minecraft.getInstance().player.position();
        double dx = activeGPSWaypoint.x() - pos.x;
        double dz = activeGPSWaypoint.z() - pos.z;
        return Math.sqrt(dx * dx + dz * dz);
    }

    @SubscribeEvent
    public static void onPlayerLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientMapCache.saveMapLocal();
        waypoints.clear();
        activeGPSWaypoint = null;
        activeRoute.clear();
        streetNodes.clear();
        ClientMapCache.clearCache();
        iconIndexCache.clear();
        itemIconCache.clear();
        if (cityMapTexture != null) {
            cityMapTexture.close();
            cityMapTexture = null;
            cityMapTextureLocation = null;
        }
    }

    public static int[] getChunkPixels(ChunkPos pos) {
        int[] colors = new int[256];
        ClientAccess.initMapTexture();
        NativeImage img = cityMapTexture.getPixels();
        if (img == null) {
            Arrays.fill(colors, -15592942);
            return colors;
        }
        int startX = pos.getMinBlockX();
        int startZ = pos.getMinBlockZ();
        for (int z = 0; z < 16; ++z) {
            for (int x = 0; x < 16; ++x) {
                int worldX = startX + x;
                int worldZ = startZ + z;
                int color = -15592942;
                if ((double)worldX >= -1024.0 && (double)worldX <= 1024.0 && (double)worldZ >= -1024.0 && (double)worldZ <= 1024.0) {
                    int texX = (int)((double)worldX - -1024.0);
                    int texY = (int)((double)worldZ - -1024.0);
                    if (texX >= 0 && texX < 2048 && texY >= 0 && texY < 2048) {
                        color = img.getPixelRGBA(texX, texY);
                    }
                }
                colors[z * 16 + x] = color;
            }
        }
        return colors;
    }

    public static void checkRouteDivergence() {
        int interval;
        if (activeGPSWaypoint == null || activeRoute.size() < 2 || Minecraft.getInstance().player == null) {
            return;
        }
        if (recalculateBassTimer > 0 && --recalculateBassTimer == 0) {
            Minecraft.getInstance().getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((Holder)SoundEvents.NOTE_BLOCK_BASS, (float)0.5f));
        }
        if (recalculateSoundCooldown > 0) {
            --recalculateSoundCooldown;
        }
        int n = interval = ClientAccess.isInVehicle() ? 2 : 10;
        if (Minecraft.getInstance().player.tickCount % interval != 0) {
            return;
        }
        Vec3 playerPos = Minecraft.getInstance().player.position();
        double minDistanceSq = Double.MAX_VALUE;
        for (int i = 0; i < activeRoute.size() - 1; ++i) {
            double pz;
            double dz;
            double wz;
            double wx;
            double t;
            double px;
            double dx;
            double distSq;
            Vec3 a = activeRoute.get(i);
            Vec3 b = activeRoute.get(i + 1);
            double vx = b.x - a.x;
            double vz = b.z - a.z;
            double lenSq = vx * vx + vz * vz;
            if (!(lenSq > 0.0) || !((distSq = (dx = (px = a.x + (t = Math.max(0.0, Math.min(1.0, ((wx = playerPos.x - a.x) * vx + (wz = playerPos.z - a.z) * vz) / lenSq))) * vx) - playerPos.x) * dx + (dz = (pz = a.z + t * vz) - playerPos.z) * dz) < minDistanceSq)) continue;
            minDistanceSq = distSq;
        }
        if (minDistanceSq > 225.0) {
            ClientAccess.updateGPSRoute();
            if (recalculateSoundCooldown == 0) {
                recalculateSoundCooldown = 100;
                recalculateBassTimer = 4;
                Minecraft.getInstance().getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((Holder)SoundEvents.NOTE_BLOCK_BASS, (float)0.7f));
            }
        }
    }

    public static int getIconIndex(String name) {
        if (name == null) {
            return -1;
        }
        return iconIndexCache.computeIfAbsent(name, key -> {
            String lower;
            int endTag;
            int startTag = key.indexOf("[icon=");
            if (startTag != -1 && (endTag = key.indexOf("]", startTag)) != -1) {
                try {
                    String numStr = key.substring(startTag + 6, endTag).trim();
                    return Integer.parseInt(numStr);
                }
                catch (Exception exception) {
                    // empty catch block
                }
            }
            if ((lower = key.toLowerCase(Locale.ROOT)).contains("banca") || lower.contains("atm") || lower.contains("bancomat") || lower.contains("card") || lower.contains("bancnote")) {
                return 0;
            }
            if (lower.contains("garaj") || lower.contains("parcare") || lower.contains("cheie") || lower.contains("parking")) {
                return 1;
            }
            if (lower.contains("casa") || lower.contains("vila") || lower.contains("proprietate") || lower.contains("locuinta")) {
                return 2;
            }
            if (lower.contains("benzinarie") || lower.contains("peco") || lower.contains("fuel") || lower.contains("gas") || lower.contains("motorina") || lower.contains("benzina")) {
                return 3;
            }
            if (lower.contains("mancare") || lower.contains("burger") || lower.contains("restaurant") || lower.contains("fastfood") || lower.contains("cafe") || lower.contains("bar") || lower.contains("pizza") || lower.contains("saorma") || lower.contains("shaorma")) {
                return 4;
            }
            if (lower.contains("apartament") || lower.contains("hotel") || lower.contains("chirie") || lower.contains("cazare") || lower.contains("bloc")) {
                return 5;
            }
            if (lower.contains("spital") || lower.contains("medic") || lower.contains("smurd") || lower.contains("farmacie") || lower.contains("clinica") || lower.contains("doctor")) {
                return 6;
            }
            if (lower.contains("politie") || lower.contains("sectie") || lower.contains("pd") || lower.contains("sheriff") || lower.contains("frp") || lower.contains("arrest")) {
                return 7;
            }
            if (lower.contains("ilegal") || lower.contains("black") || lower.contains("trafic") || lower.contains("mafia") || lower.contains("robber") || lower.contains("droguri") || lower.contains("sindicat")) {
                return 8;
            }
            if (lower.contains("scooter") || lower.contains("rent") || lower.contains("inchirieri") || lower.contains("inchiriere")) {
                return 9;
            }
            if (lower.contains("magazin") || lower.contains("supermarket") || lower.contains("market") || lower.contains("chiosc") || lower.contains("shop") || lower.contains("magazinel")) {
                return 10;
            }
            if (lower.contains("mall") || lower.contains("bazar") || lower.contains("complex") || lower.contains("hypermarket")) {
                return 11;
            }
            if (lower.contains("mecanic") || lower.contains("service") || lower.contains("tuning") || lower.contains("remorcare") || lower.contains("mecanici") || lower.contains("vopsitorie")) {
                return 12;
            }
            if (lower.contains("job") || lower.contains("munca") || lower.contains("cariera") || lower.contains("lucru") || lower.contains("angajare")) {
                return 13;
            }
            if (lower.contains("spawn") || lower.contains("inceput") || lower.contains("start") || lower.contains("lobby")) {
                return 14;
            }
            if (lower.contains("primarie") || lower.contains("guvern") || lower.contains("parlament") || lower.contains("judecatorie") || lower.contains("tribunal") || lower.contains("primar")) {
                return 15;
            }
            if (lower.contains("dealer") || lower.contains("dealership") || lower.contains("autoshop") || lower.contains("vanzari masini") || lower.contains("showroom")) {
                return 16;
            }
            if (lower.contains("spalatorie") || lower.contains("wash") || lower.contains("carwash") || lower.contains("bus") || lower.contains("autobuz") || lower.contains("statie") || lower.contains("transit")) {
                return 17;
            }
            if (lower.contains("gun") || lower.contains("armurie") || lower.contains("arme") || lower.contains("weapon") || lower.contains("munitie")) {
                return 18;
            }
            if (lower.contains("casino") || lower.contains("pacanele") || lower.contains("club") || lower.contains("gambling") || lower.contains("bet") || lower.contains("poker")) {
                return 19;
            }
            if (lower.contains("tirist") || lower.contains("trucker") || lower.contains("transport") || lower.contains("marfa") || lower.contains("tir")) {
                return 20;
            }
            if (lower.contains("aeroport") || lower.contains("heliport") || lower.contains("avion") || lower.contains("elicopter")) {
                return 21;
            }
            if (lower.contains("pescar") || lower.contains("pescuit") || lower.contains("port") || lower.contains("fish") || lower.contains("fisherman")) {
                return 22;
            }
            if (lower.contains("curier") || lower.contains("courier") || lower.contains("pachet") || lower.contains("livrare")) {
                return 23;
            }
            if (lower.contains("electrician") || lower.contains("curent") || lower.contains("electric")) {
                return 24;
            }
            if (lower.contains("fermier") || lower.contains("ferma") || lower.contains("farmer") || lower.contains("tractor")) {
                return 25;
            }
            if (lower.contains("gunoier") || lower.contains("gunoi") || lower.contains("garbage") || lower.contains("deseuri")) {
                return 26;
            }
            if (lower.contains("padurar") || lower.contains("lemn") || lower.contains("taietor") || lower.contains("lumberjack")) {
                return 27;
            }
            if (lower.contains("pizzar") || lower.contains("chef") || lower.contains("pizzachef") || lower.contains("pizza")) {
                return 28;
            }
            if (lower.contains("sudor") || lower.contains("sudura") || lower.contains("welder") || lower.contains("welding")) {
                return 29;
            }
            return -1;
        });
    }

    public static ItemStack getItemIcon(String name) {
        if (name == null) {
            return ItemStack.EMPTY;
        }
        return itemIconCache.computeIfAbsent(name, key -> {
            Item item;
            String itemId;
            ResourceLocation loc;
            int endTag;
            int startTag = key.indexOf("[item=");
            if (startTag != -1 && (endTag = key.indexOf("]", startTag)) != -1 && (loc = ResourceLocation.tryParse((String)(itemId = key.substring(startTag + 6, endTag).trim()))) != null && (item = (Item)BuiltInRegistries.ITEM.get(loc)) != null && item != Items.AIR) {
                return new ItemStack((ItemLike)item);
            }
            return ItemStack.EMPTY;
        });
    }

    public static String getCustomItemIconString(String name) {
        int endTag;
        if (name == null) {
            return "";
        }
        int startTag = name.indexOf("[item=");
        if (startTag != -1 && (endTag = name.indexOf("]", startTag)) != -1) {
            return name.substring(startTag + 6, endTag).trim();
        }
        return "";
    }

    public static String cleanWaypointName(String name) {
        if (name == null) {
            return "";
        }
        name = name.replace("\u00c2\u00a7", "\u00a7");
        if ((name = name.replace("\ufffd", "\u00a7")).contains(" [icon=")) {
            name = name.substring(0, name.indexOf(" [icon="));
        } else if (name.contains("[icon=")) {
            name = name.substring(0, name.indexOf("[icon="));
        }
        if (name.contains(" [item=")) {
            name = name.substring(0, name.indexOf(" [item="));
        } else if (name.contains("[item=")) {
            name = name.substring(0, name.indexOf("[item="));
        }
        return name;
    }

    public static boolean isInVehicle() {
        if (Minecraft.getInstance().player == null) {
            return false;
        }
        Entity vehicle = Minecraft.getInstance().player.getVehicle();
        if (vehicle == null) {
            return false;
        }
        for (Class<?> clazz = vehicle.getClass(); clazz != null && clazz != Object.class; clazz = clazz.getSuperclass()) {
            if (!clazz.getName().equals("com.evehicle.vehicle.entity.vehentity.VehicleEntity")) continue;
            return true;
        }
        return false;
    }
}
