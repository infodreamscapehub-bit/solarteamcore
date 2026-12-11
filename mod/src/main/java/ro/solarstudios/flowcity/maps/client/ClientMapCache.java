package ro.solarstudios.flowcity.maps.client;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.Locale;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockColors;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.registries.ForgeRegistries;
import ro.solarstudios.flowcity.maps.EMaps;
import ro.solarstudios.flowcity.maps.block.GPSBaseBlock;
import ro.solarstudios.flowcity.maps.block.GPSDirectionalBlock;
import ro.solarstudios.flowcity.maps.client.ClientAccess;
import ro.solarstudios.flowcity.maps.logic.MapSyncBounds;
import ro.solarstudios.flowcity.maps.network.ModNetwork;
import ro.solarstudios.flowcity.maps.network.packet.C2S_RequestMapSyncPacket;
import ro.solarstudios.flowcity.maps.network.packet.C2S_UploadMapPartPacket;

public class ClientMapCache {
    private static final Map<ChunkPos, int[]> chunkColors = new ConcurrentHashMap<ChunkPos, int[]>();
    private static String currentMapHash = null;
    private static boolean isDirty = false;
    private static final Map<ChunkPos, ChunkFadeTransition> activeFades = new ConcurrentHashMap<ChunkPos, ChunkFadeTransition>();
    private static final Queue<C2S_UploadMapPartPacket> uploadQueue = new LinkedList<C2S_UploadMapPartPacket>();
    private static int uploadCooldown = 0;

    public static String getClientServerId() {
        ServerData serverData;
        Minecraft mc = Minecraft.getInstance();
        if (mc.getSingleplayerServer() != null) {
            return "singleplayer";
        }
        ClientPacketListener connection = mc.getConnection();
        if (connection != null && (serverData = connection.getServerData()) != null && serverData.ip != null) {
            return serverData.ip.replaceAll("[^a-zA-Z0-9.-]", "_");
        }
        return "unknown";
    }

    public static void saveMapLocal() {
        if (currentMapHash == null || chunkColors.isEmpty() || !isDirty) {
            return;
        }
        File gameDir = Minecraft.getInstance().gameDirectory;
        File saveDir = new File(gameDir, "emaps/saves/" + ClientMapCache.getClientServerId());
        if (!saveDir.exists()) {
            saveDir.mkdirs();
        }
        File file = new File(saveDir, currentMapHash + ".dat");
        try (DataOutputStream dos = new DataOutputStream(new BufferedOutputStream(new FileOutputStream(file)));){
            dos.writeInt(1);
            dos.writeInt(chunkColors.size());
            for (Map.Entry<ChunkPos, int[]> entry : chunkColors.entrySet()) {
                ChunkPos pos = entry.getKey();
                int[] colors = entry.getValue();
                dos.writeInt(pos.x);
                dos.writeInt(pos.z);
                for (int color : colors) {
                    dos.writeInt(color);
                }
            }
            isDirty = false;
            EMaps.LOGGER.info("Harta salvata local pentru hash-ul: " + currentMapHash);
        }
        catch (Exception e) {
            EMaps.LOGGER.error("Eroare la salvarea hartii local: ", (Throwable)e);
        }
    }

    public static void loadMapLocal(String mapHash) {
        if (isDirty) {
            ClientMapCache.saveMapLocal();
        }
        currentMapHash = mapHash;
        chunkColors.clear();
        ClientAccess.resetMapTexture();
        File gameDir = Minecraft.getInstance().gameDirectory;
        File saveDir = new File(gameDir, "emaps/saves/" + ClientMapCache.getClientServerId());
        File file = new File(saveDir, mapHash + ".dat");
        if (file.exists()) {
            try (DataInputStream dis = new DataInputStream(new BufferedInputStream(new FileInputStream(file)));){
                int version = dis.readInt();
                if (version == 1) {
                    int count = dis.readInt();
                    for (int i = 0; i < count; ++i) {
                        int cx = dis.readInt();
                        int cz = dis.readInt();
                        ChunkPos pos = new ChunkPos(cx, cz);
                        int[] colors = new int[256];
                        for (int j = 0; j < 256; ++j) {
                            colors[j] = dis.readInt();
                        }
                        chunkColors.put(pos, colors);
                        ClientAccess.updateChunkInTexture(pos, colors, false);
                    }
                    if (ClientAccess.cityMapTexture != null) {
                        ClientAccess.cityMapTexture.upload();
                        ClientAccess.cityMapTexture.setFilter(false, false);
                    }
                    EMaps.LOGGER.info("Harta a fost incarcata local (" + count + " chunk-uri) pentru hash-ul: " + mapHash);
                }
            }
            catch (Exception e) {
                EMaps.LOGGER.error("Eroare la incarcarea hartii local: ", (Throwable)e);
            }
        } else {
            EMaps.LOGGER.info("Nu exista o harta salvata local pentru hash-ul: " + mapHash + ". Se incepe o harta noua.");
        }
        isDirty = false;
        byte[] bitset = ClientMapCache.getCacheBitset();
        ModNetwork.sendToServer(new C2S_RequestMapSyncPacket(mapHash, bitset));
    }

    public static int[] getOrScanChunk(ClientLevel level, ChunkPos pos) {
        int[] cached = chunkColors.get(pos);
        if (cached != null) {
            return cached;
        }
        ChunkFadeTransition fade = activeFades.get(pos);
        if (fade != null) {
            return fade.targetColors;
        }
        int[] colors = ClientMapCache.scanChunk(level, pos, false);
        ClientMapCache.startFade(pos, colors);
        return colors;
    }

    public static void forceRescanAround(ClientLevel level, BlockPos playerPos, int radiusChunks) {
        int centerChunkX = playerPos.getX() >> 4;
        int centerChunkZ = playerPos.getZ() >> 4;
        boolean anyUpdated = false;
        for (int x = -radiusChunks; x <= radiusChunks; ++x) {
            for (int z = -radiusChunks; z <= radiusChunks; ++z) {
                ChunkPos pos = new ChunkPos(centerChunkX + x, centerChunkZ + z);
                if (!level.getChunkSource().hasChunk(pos.x, pos.z)) continue;
                int[] colors = ClientMapCache.scanChunk(level, pos, false);
                chunkColors.put(pos, colors);
                ClientAccess.updateChunkInTexture(pos, colors, false);
                anyUpdated = true;
            }
        }
        if (anyUpdated) {
            isDirty = true;
            if (ClientAccess.cityMapTexture != null) {
                ClientAccess.cityMapTexture.upload();
                ClientAccess.cityMapTexture.setFilter(false, false);
            }
        }
    }

    private static int getFallbackBlockColor(BlockState state) {
        ResourceLocation key = ForgeRegistries.BLOCKS.getKey((Object)state.getBlock());
        if (key == null) {
            return -1;
        }
        String path = key.getPath().toLowerCase(Locale.ROOT);
        if (path.contains("wood") || path.contains("plank") || path.contains("log") || path.contains("oak") || path.contains("spruce") || path.contains("birch") || path.contains("jungle") || path.contains("acacia") || path.contains("dark_oak") || path.contains("mangrove") || path.contains("cherry") || path.contains("bamboo") || path.contains("fence") || path.contains("gate")) {
            return 9859142;
        }
        if (path.contains("stone") || path.contains("cobble") || path.contains("brick") || path.contains("andesite") || path.contains("diorite") || path.contains("granite") || path.contains("basalt") || path.contains("slate") || path.contains("tuff") || path.contains("deepslate") || path.contains("rock") || path.contains("slab") || path.contains("stair")) {
            return 0x707070;
        }
        if (path.contains("asphalt") || path.contains("road") || path.contains("concrete") || path.contains("terracotta") || path.contains("clay") || path.contains("pavement")) {
            return 0x505050;
        }
        if (path.contains("grass") || path.contains("leaves") || path.contains("lawn") || path.contains("moss") || path.contains("vine") || path.contains("hedge") || path.contains("plant") || path.contains("flower")) {
            return 6065714;
        }
        if (path.contains("sand") || path.contains("dirt") || path.contains("gravel") || path.contains("path") || path.contains("soil") || path.contains("ground")) {
            return 13742976;
        }
        if (path.contains("water") || path.contains("ice") || path.contains("lake") || path.contains("sea")) {
            return 4159204;
        }
        if (path.contains("iron") || path.contains("metal") || path.contains("steel") || path.contains("copper")) {
            return 0xA0A0A0;
        }
        return -1;
    }

    private static int getHeightIgnoringGPS(ClientLevel level, int x, int z) {
        int y;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, y, z);
        for (y = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z); y > level.getMinBuildHeight(); --y) {
            pos.setY(y - 1);
            BlockState state = level.getBlockState((BlockPos)pos);
            if (!(state.getBlock() instanceof GPSBaseBlock) && !(state.getBlock() instanceof GPSDirectionalBlock)) break;
        }
        return y;
    }

    private static int[] scanChunk(ClientLevel level, ChunkPos pos, boolean uploadNow) {
        int[] colors = new int[256];
        BlockPos.MutableBlockPos mutablePos = new BlockPos.MutableBlockPos();
        int startX = pos.getMinBlockX();
        int startZ = pos.getMinBlockZ();
        BlockColors blockColors = Minecraft.getInstance().getBlockColors();
        for (int z = 0; z < 16; ++z) {
            for (int x = 0; x < 16; ++x) {
                int worldX = startX + x;
                int worldZ = startZ + z;
                int y = ClientMapCache.getHeightIgnoringGPS(level, worldX, worldZ);
                int chunkXNorth = worldX >> 4;
                int chunkZNorth = worldZ - 1 >> 4;
                int yNorth = level.getChunkSource().hasChunk(chunkXNorth, chunkZNorth) ? ClientMapCache.getHeightIgnoringGPS(level, worldX, worldZ - 1) : y;
                int chunkXWest = worldX - 1 >> 4;
                int chunkZWest = worldZ >> 4;
                int yWest = level.getChunkSource().hasChunk(chunkXWest, chunkZWest) ? ClientMapCache.getHeightIgnoringGPS(level, worldX - 1, worldZ) : y;
                double shadeMultiplier = 1.0;
                double slope = 0.0;
                if (y > yNorth) {
                    slope += (double)(y - yNorth) * 0.08;
                }
                if (y > yWest) {
                    slope += (double)(y - yWest) * 0.05;
                }
                shadeMultiplier += slope;
                double shadow = 1.0;
                if (yNorth > y) {
                    shadow = Math.min(shadow, Math.max(0.5, 1.0 - (double)(yNorth - y) * 0.15));
                }
                if (yWest > y) {
                    shadow = Math.min(shadow, Math.max(0.65, 1.0 - (double)(yWest - y) * 0.1));
                }
                shadeMultiplier *= shadow;
                shadeMultiplier = Math.min(1.4, Math.max(0.45, shadeMultiplier));
                int abgr = -15658735;
                for (int currentY = y + 2; currentY >= level.getMinBuildHeight(); --currentY) {
                    mutablePos.set(worldX, currentY, worldZ);
                    BlockState state = level.getBlockState((BlockPos)mutablePos);
                    if (state.isAir() || state.getBlock() instanceof GPSBaseBlock || state.getBlock() instanceof GPSDirectionalBlock) continue;
                    int color = blockColors.getColor(state, (BlockAndTintGetter)level, (BlockPos)mutablePos, 0);
                    if (color == -1) {
                        MapColor mapColor = state.getMapColor((BlockGetter)level, (BlockPos)mutablePos);
                        color = mapColor != null && mapColor != MapColor.NONE && mapColor.col != 0 ? mapColor.col : ClientMapCache.getFallbackBlockColor(state);
                    }
                    if (color == -1) continue;
                    abgr = ClientMapCache.convertMapColorToABGR(color, shadeMultiplier);
                    break;
                }
                colors[z * 16 + x] = abgr;
            }
        }
        ClientAccess.updateChunkInTexture(pos, colors, uploadNow);
        return colors;
    }

    public static int getColorAt(ClientLevel level, int worldX, int worldZ) {
        int chunkX = worldX >> 4;
        int chunkZ = worldZ >> 4;
        ChunkPos pos = new ChunkPos(chunkX, chunkZ);
        if (!level.getChunkSource().hasChunk(chunkX, chunkZ)) {
            return -16053493;
        }
        int[] colors = ClientMapCache.getOrScanChunk(level, pos);
        int localX = worldX & 0xF;
        int localZ = worldZ & 0xF;
        return colors[localZ * 16 + localX];
    }

    private static int convertMapColorToABGR(int rgb, double shadeMultiplier) {
        int r = rgb >> 16 & 0xFF;
        int g = rgb >> 8 & 0xFF;
        int b = rgb & 0xFF;
        r = (int)Math.min(255.0, Math.max(0.0, (double)r * shadeMultiplier));
        g = (int)Math.min(255.0, Math.max(0.0, (double)g * shadeMultiplier));
        b = (int)Math.min(255.0, Math.max(0.0, (double)b * shadeMultiplier));
        return 0xFF000000 | b << 16 | g << 8 | r;
    }

    public static void clearCache() {
        chunkColors.clear();
        activeFades.clear();
        uploadQueue.clear();
        currentMapHash = null;
        isDirty = false;
    }

    public static byte[] getCacheBitset() {
        byte[] bytes = new byte[8257];
        for (ChunkPos pos : chunkColors.keySet()) {
            int bitIdx = MapSyncBounds.getBitIndex(pos.x, pos.z);
            if (bitIdx < 0) continue;
            int byteIdx = bitIdx / 8;
            int bitOffset = bitIdx % 8;
            int n = byteIdx;
            bytes[n] = (byte)(bytes[n] | 1 << bitOffset);
        }
        return bytes;
    }

    public static void putChunkFromServer(ChunkPos pos, int[] colors) {
        if (!chunkColors.containsKey(pos) && !activeFades.containsKey(pos)) {
            ClientMapCache.startFade(pos, colors);
        } else {
            chunkColors.put(pos, colors);
            isDirty = true;
            ClientAccess.updateChunkInTexture(pos, colors, false);
        }
    }

    public static void startFade(ChunkPos pos, int[] targetColors) {
        int[] startColors = ClientAccess.getChunkPixels(pos);
        activeFades.put(pos, new ChunkFadeTransition(pos, targetColors, startColors));
    }

    private static int blendColors(int colorStart, int colorTarget, float progress) {
        int rS = colorStart & 0xFF;
        int gS = colorStart >> 8 & 0xFF;
        int bS = colorStart >> 16 & 0xFF;
        int aS = colorStart >> 24 & 0xFF;
        int rT = colorTarget & 0xFF;
        int gT = colorTarget >> 8 & 0xFF;
        int bT = colorTarget >> 16 & 0xFF;
        int aT = colorTarget >> 24 & 0xFF;
        int r = (int)((float)rS + (float)(rT - rS) * progress);
        int g = (int)((float)gS + (float)(gT - gS) * progress);
        int b = (int)((float)bS + (float)(bT - bS) * progress);
        int a = (int)((float)aS + (float)(aT - aS) * progress);
        return a << 24 | b << 16 | g << 8 | r;
    }

    public static void tickFades() {
        if (activeFades.isEmpty()) {
            return;
        }
        boolean anyUpdated = false;
        Iterator<Map.Entry<ChunkPos, ChunkFadeTransition>> it = activeFades.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<ChunkPos, ChunkFadeTransition> entry = it.next();
            ChunkFadeTransition fade = entry.getValue();
            fade.progress += 0.1f;
            if (fade.progress >= 1.0f) {
                chunkColors.put(fade.pos, fade.targetColors);
                isDirty = true;
                ClientAccess.updateChunkInTexture(fade.pos, fade.targetColors, false);
                it.remove();
            } else {
                int[] blended = new int[256];
                for (int i = 0; i < 256; ++i) {
                    blended[i] = ClientMapCache.blendColors(fade.startColors[i], fade.targetColors[i], fade.progress);
                }
                ClientAccess.updateChunkInTexture(fade.pos, blended, false);
            }
            anyUpdated = true;
        }
        if (anyUpdated && ClientAccess.cityMapTexture != null) {
            ClientAccess.cityMapTexture.upload();
            ClientAccess.cityMapTexture.setFilter(false, false);
        }
    }

    public static void tickUploads() {
        if (uploadQueue.isEmpty()) {
            return;
        }
        if (++uploadCooldown >= 2) {
            uploadCooldown = 0;
            C2S_UploadMapPartPacket packet = uploadQueue.poll();
            if (packet != null) {
                ModNetwork.sendToServer(packet);
            }
        }
    }

    public static void uploadCurrentMapToServer() {
        if (currentMapHash == null || chunkColors.isEmpty()) {
            Minecraft.getInstance().gui.getChat().addMessage((Component)Component.literal((String)"Nu exista date pe harta de trimis."));
            return;
        }
        Minecraft.getInstance().gui.getChat().addMessage((Component)Component.literal((String)"Se incepe trimiterea hartii catre server..."));
        uploadQueue.clear();
        ArrayList<Map.Entry<ChunkPos, int[]>> entries = new ArrayList<Map.Entry<ChunkPos, int[]>>(chunkColors.entrySet());
        int batchSize = 100;
        int total = entries.size();
        for (int i = 0; i < total; i += batchSize) {
            int end = Math.min(total, i + batchSize);
            ArrayList<C2S_UploadMapPartPacket.ChunkEntry> part = new ArrayList<C2S_UploadMapPartPacket.ChunkEntry>();
            for (int j = i; j < end; ++j) {
                Map.Entry entry = (Map.Entry)entries.get(j);
                part.add(new C2S_UploadMapPartPacket.ChunkEntry(((ChunkPos)entry.getKey()).x, ((ChunkPos)entry.getKey()).z, (int[])entry.getValue()));
            }
            boolean isFinished = end == total;
            uploadQueue.add(new C2S_UploadMapPartPacket(currentMapHash, part, isFinished));
        }
    }

    public static class ChunkFadeTransition {
        public final ChunkPos pos;
        public final int[] targetColors;
        public final int[] startColors;
        public float progress;

        public ChunkFadeTransition(ChunkPos pos, int[] targetColors, int[] startColors) {
            this.pos = pos;
            this.targetColors = targetColors;
            this.startColors = startColors;
            this.progress = 0.0f;
        }
    }
}
