package ro.solarstudios.flowcity.fvehicle.client.culling;

import ro.solarstudios.flowcity.fvehicle.Config;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.TrailerEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.VehicleEntity;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import ro.solarstudios.flowcity.fvehicle.compat.SupermarketSlidingDoorBlock;

@OnlyIn(value=Dist.CLIENT)
@Mod.EventBusSubscriber(modid="flowcitycore", value={Dist.CLIENT})
public final class VehicleCullingManager {
    private static final Map<Integer, CullState> CACHED_STATES = new ConcurrentHashMap<Integer, CullState>();
    private static final int HYSTERESIS_TICKS = 3;
    public static volatile boolean runtimeDisabled = false;
    public static volatile int statTotal = 0;
    public static volatile int statRendered = 0;
    public static volatile int statOccluded = 0;
    public static volatile int statDistanceCulled = 0;
    private static long currentTick = 0L;

    private VehicleCullingManager() {
    }

    public static boolean shouldRender(VehicleEntity vehicle, Frustum camera, double camX, double camY, double camZ) {
        int staggerOffset;
        boolean timeToCheck;
        double maxDist;
        double bypassDist;
        VehicleEntity pullingVehicle;
        TrailerEntity trailer;
        Entity pulling;
        Entity mounted;
        if (vehicle == null) {
            return false;
        }
        if (runtimeDisabled || !((Boolean)Config.CLIENT.enableCulling.get()).booleanValue()) {
            return true;
        }
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) {
            return true;
        }
        if (vehicle.getId() < 0 || mc.level.getEntity(vehicle.getId()) != vehicle) {
            return true;
        }
        int entityId = vehicle.getId();
        CullState state = CACHED_STATES.computeIfAbsent(entityId, k -> new CullState());
        state.lastSeenTick = currentTick;
        if (vehicle == mc.cameraEntity || vehicle.hasPassenger((Entity)player)) {
            state.visible = true;
            state.culledReason = 0;
            return true;
        }
        if (player.getVehicle() != null && ((mounted = player.getVehicle()) == vehicle || mounted.getVehicle() == vehicle)) {
            state.visible = true;
            state.culledReason = 0;
            return true;
        }
        if (vehicle instanceof TrailerEntity && (pulling = (trailer = (TrailerEntity)vehicle).getPullingEntity()) instanceof VehicleEntity && ((pullingVehicle = (VehicleEntity)pulling) == mc.cameraEntity || pullingVehicle.hasPassenger((Entity)player))) {
            state.visible = true;
            state.culledReason = 0;
            return true;
        }
        Vec3 cameraPos = new Vec3(camX, camY, camZ);
        AABB box = vehicle.getBoundingBox();
        Vec3 center = box.getCenter();
        double distSq = cameraPos.distanceToSqr(center);
        if (distSq <= (bypassDist = ((Double)Config.CLIENT.cullingBypassDistance.get()).doubleValue()) * bypassDist) {
            state.visible = true;
            state.culledReason = 0;
            return true;
        }
        if (((Boolean)Config.CLIENT.enableDistanceCulling.get()).booleanValue() && distSq > (maxDist = (double)((Integer)Config.CLIENT.cullingMaxDistance.get()).intValue()) * maxDist) {
            state.visible = false;
            state.culledReason = 1;
            return false;
        }
        if (!((Boolean)Config.CLIENT.enableOcclusionCulling.get()).booleanValue()) {
            state.visible = true;
            state.culledReason = 0;
            return true;
        }
        int interval = Math.max(1, (Integer)Config.CLIENT.cullingUpdateIntervalTicks.get());
        boolean bl = timeToCheck = currentTick % (long)interval == (long)(staggerOffset = Math.abs(entityId) % interval);
        if (state.lastCheckedTick == currentTick || !timeToCheck && state.lastCheckedTick >= 0L) {
            return state.visible;
        }
        boolean anyVisible = VehicleCullingManager.checkMultiPointVisibility(vehicle.level(), cameraPos, box, vehicle);
        state.lastCheckedTick = currentTick;
        if (anyVisible) {
            state.visible = true;
            state.occludedTicks = 0;
            state.culledReason = 0;
            return true;
        }
        ++state.occludedTicks;
        if (state.occludedTicks >= 3) {
            state.visible = false;
            state.culledReason = 2;
            return false;
        }
        state.visible = true;
        state.culledReason = 0;
        return true;
    }

    private static boolean checkMultiPointVisibility(Level level, Vec3 eyePos, AABB box, VehicleEntity vehicle) {
        Vec3[] testPoints;
        Vec3 center = box.getCenter();
        double minX = box.minX + 0.1;
        double maxX = box.maxX - 0.1;
        double minY = box.minY + 0.2;
        double maxY = box.maxY - 0.1;
        double minZ = box.minZ + 0.1;
        double maxZ = box.maxZ - 0.1;
        Vec3[] vec3Array = testPoints = new Vec3[]{center, new Vec3(center.x, maxY, center.z), new Vec3(center.x, minY, center.z), new Vec3(minX, maxY, minZ), new Vec3(maxX, maxY, minZ), new Vec3(minX, maxY, maxZ), new Vec3(maxX, maxY, maxZ), new Vec3(minX, minY, minZ), new Vec3(maxX, minY, maxZ)};
        int n = vec3Array.length;
        int n2 = 0;
        while (n2 < n) {
            Vec3 pt = vec3Array[n2];
            BlockHitResult hit = level.clip(new ClipContext(eyePos, pt, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, (Entity)vehicle));
            if (hit.getType() == HitResult.Type.MISS) {
                return true;
            }
            if (hit.getType() == HitResult.Type.BLOCK) {
                BlockState hitState = level.getBlockState(hit.getBlockPos());
                if (hitState.getBlock() instanceof SupermarketSlidingDoorBlock) {
                    return true;
                }
                if (hit.getLocation().distanceToSqr(pt) <= 0.25 || hit.getLocation().distanceToSqr(eyePos) >= eyePos.distanceToSqr(pt) - 0.25) {
                    return true;
                }
            }
            ++n2;
        }
        return false;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        ++currentTick;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || runtimeDisabled || !((Boolean)Config.CLIENT.enableCulling.get()).booleanValue()) {
            CACHED_STATES.clear();
            statTotal = 0;
            statRendered = 0;
            statOccluded = 0;
            statDistanceCulled = 0;
            return;
        }
        CACHED_STATES.entrySet().removeIf(entry -> {
            int entityId = (Integer)entry.getKey();
            CullState state = (CullState)entry.getValue();
            return currentTick - state.lastSeenTick > 40L || mc.level.getEntity(entityId) == null;
        });
        int total = 0;
        int rendered = 0;
        int occluded = 0;
        int distCulled = 0;
        Iterator<CullState> iterator = CACHED_STATES.values().iterator();
        while (true) {
            if (!iterator.hasNext()) {
                statTotal = total;
                statRendered = rendered;
                statOccluded = occluded;
                statDistanceCulled = distCulled;
                return;
            }
            CullState state = iterator.next();
            ++total;
            if (state.culledReason == 1) {
                ++distCulled;
                continue;
            }
            if (state.culledReason == 2) {
                ++occluded;
                continue;
            }
            ++rendered;
        }
    }

    public static void resetCache() {
        CACHED_STATES.clear();
        statTotal = 0;
        statRendered = 0;
        statOccluded = 0;
        statDistanceCulled = 0;
    }

    private static class CullState {
        long lastCheckedTick = -1L;
        long lastSeenTick = 0L;
        boolean visible = true;
        int occludedTicks = 0;
        int culledReason = 0;

        private CullState() {
        }
    }
}
