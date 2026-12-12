package ro.solarstudios.flowcity.fvehicle.client.network;

import ro.solarstudios.flowcity.fvehicle.client.render.VehiclePolyMeshModelFactory;
import ro.solarstudios.flowcity.fvehicle.client.resource.EncryptedPackResources;
import ro.solarstudios.flowcity.fvehicle.common.entity.HeldVehicleDataHandler;
import ro.solarstudios.flowcity.fvehicle.common.inventory.IStorage;
import ro.solarstudios.flowcity.fvehicle.eVehicle;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.VehicleEntity;
import ro.solarstudios.flowcity.fvehicle.network.message.MessageEntityFluid;
import ro.solarstudios.flowcity.fvehicle.network.message.MessageSyncHeldVehicle;
import ro.solarstudios.flowcity.fvehicle.network.message.MessageSyncInventory;
import ro.solarstudios.flowcity.fvehicle.network.message.MessageSyncPlayerSeat;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.capability.templates.FluidTank;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.cache.object.BakedGeoModel;

public class ClientPlayHandler {
    private static Method geoBakeMethod = null;
    private static final Map<String, byte[][]> chunkMap = new HashMap<String, byte[][]>();

    private static Method getGeoBakeMethod() {
        if (geoBakeMethod != null) {
            return geoBakeMethod;
        }
        try {
            for (Method m : GeckoLibCache.class.getDeclaredMethods()) {
                Class<?>[] params;
                if (m.getReturnType() != BakedGeoModel.class || (params = m.getParameterTypes()).length != 2 || params[0] != ResourceManager.class || params[1] != ResourceLocation.class) continue;
                m.setAccessible(true);
                geoBakeMethod = m;
                return m;
            }
        }
        catch (Exception e) {
            eVehicle.LOGGER.error("[eVehicle] Failed to find GeckoLib model bake method via reflection", (Throwable)e);
        }
        return null;
    }

    public static void handleSyncInventory(MessageSyncInventory message) {
        ClientLevel world = Minecraft.getInstance().level;
        if (world == null) {
            return;
        }
        Entity entity = world.getEntity(message.getEntityId());
        if (!(entity instanceof IStorage)) {
            return;
        }
        ((IStorage)entity).getInventory().fromTag(message.getCompound().getList("Inventory", 10));
    }

    public static void handleEntityFluid(MessageEntityFluid message) {
        ClientLevel world = Minecraft.getInstance().level;
        if (world == null) {
            return;
        }
        Entity entity = world.getEntity(message.getEntityId());
        if (entity == null) {
            return;
        }
        LazyOptional optional = entity.getCapability(ForgeCapabilities.FLUID_HANDLER);
        optional.ifPresent(handler -> {
            if (handler instanceof FluidTank) {
                FluidTank tank = (FluidTank)handler;
                tank.setFluid(message.getStack());
            }
        });
    }

    public static void handleSyncPlayerSeat(MessageSyncPlayerSeat message) {
        Entity entity;
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && (entity = player.getCommandSenderWorld().getEntity(message.getEntityId())) instanceof VehicleEntity) {
            VehicleEntity vehicle = (VehicleEntity)entity;
            vehicle.getSeatTracker().setSeatIndex(message.getSeatIndex(), message.getUuid());
        }
    }

    public static void handleSyncHeldVehicle(MessageSyncHeldVehicle message) {
        Entity entity;
        ClientLevel world = Minecraft.getInstance().level;
        if (world != null && (entity = world.getEntity(message.getEntityId())) instanceof Player) {
            HeldVehicleDataHandler.setHeldVehicle((Player)entity, message.getVehicleTag());
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public static void clearPendingGeoChunks() {
        Map<String, byte[][]> map = chunkMap;
        synchronized (map) {
            chunkMap.clear();
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     * WARNING - void declaration
     */
    // modelele trimise criptat de pe server (EGK) nu sunt folosite in fVehicle

}
