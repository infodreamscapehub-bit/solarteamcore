package ro.solarstudios.flowcity.fvehicle.entity.vehentity;

import ro.solarstudios.flowcity.fvehicle.entity.vehentity.WheeledVehicleEntity;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public class VehicleWheelDamageHandler {
    private static final String HANDLED_TAG = "Dacia1310V2WheelHandled";
    private static final Map<ServerLevel, Set<WheeledVehicleEntity>> VEHICLES_BY_LEVEL = new WeakHashMap<ServerLevel, Set<WheeledVehicleEntity>>();
    private static final Map<ServerLevel, Set<Projectile>> PROJECTILES_BY_LEVEL = new WeakHashMap<ServerLevel, Set<Projectile>>();

    /*
     * Enabled force condition propagation
     * Lifted jumps to return sites
     */
    @SubscribeEvent
    public void onEntityJoinLevel(EntityJoinLevelEvent event) {
        WheeledVehicleEntity vehicle;
        if (event.getLevel().isClientSide()) return;
        Level level = event.getLevel();
        if (!(level instanceof ServerLevel)) return;
        ServerLevel serverLevel = (ServerLevel)level;
        Entity entity = event.getEntity();
        if (entity instanceof WheeledVehicleEntity && (vehicle = (WheeledVehicleEntity)entity).hasServiceableWheels()) {
            VEHICLES_BY_LEVEL.computeIfAbsent(serverLevel, k -> Collections.newSetFromMap(new IdentityHashMap())).add(vehicle);
            return;
        }
        if (!(entity instanceof Projectile)) return;
        Projectile projectile = (Projectile)entity;
        if (projectile.getPersistentData().getBoolean(HANDLED_TAG)) return;
        PROJECTILES_BY_LEVEL.computeIfAbsent(serverLevel, k -> Collections.newSetFromMap(new IdentityHashMap())).add(projectile);
    }

    @SubscribeEvent
    public void onEntityLeaveLevel(EntityLeaveLevelEvent event) {
        Level level = event.getLevel();
        if (!(level instanceof ServerLevel)) {
            return;
        }
        ServerLevel serverLevel = (ServerLevel)level;
        Entity entity = event.getEntity();
        if (entity instanceof WheeledVehicleEntity) {
            WheeledVehicleEntity vehicle = (WheeledVehicleEntity)entity;
            Set<WheeledVehicleEntity> set = VEHICLES_BY_LEVEL.get(serverLevel);
            if (set != null) {
                set.remove(vehicle);
            }
        } else if (entity instanceof Projectile) {
            Projectile projectile = (Projectile)entity;
            Set<Projectile> set = PROJECTILES_BY_LEVEL.get(serverLevel);
            if (set != null) {
                set.remove(projectile);
            }
        }
    }

    @SubscribeEvent
    public void onLevelUnload(LevelEvent.Unload event) {
        LevelAccessor levelAccessor = event.getLevel();
        if (levelAccessor instanceof ServerLevel) {
            ServerLevel serverLevel = (ServerLevel)levelAccessor;
            VEHICLES_BY_LEVEL.remove(serverLevel);
            PROJECTILES_BY_LEVEL.remove(serverLevel);
        }
    }

    @SubscribeEvent
    public void onServerLevelTick(TickEvent.LevelTickEvent event) {
        Set<Projectile> projectiles;
        Set<WheeledVehicleEntity> vehicles;
        ServerLevel serverLevel;
        block11: {
            block9: {
                block10: {
                    block8: {
                        Level level;
                        if (event.phase != TickEvent.Phase.START || event.level.isClientSide() || !((level = event.level) instanceof ServerLevel)) break block8;
                        serverLevel = (ServerLevel)level;
                        vehicles = VEHICLES_BY_LEVEL.get(serverLevel);
                        projectiles = PROJECTILES_BY_LEVEL.get(serverLevel);
                        if (vehicles == null) break block9;
                        break block10;
                    }
                    return;
                }
                if (!vehicles.isEmpty() && projectiles != null && !projectiles.isEmpty()) break block11;
            }
            return;
        }
        vehicles.removeIf(d -> !d.isAlive() || d.isRemoved());
        if (vehicles.isEmpty()) {
            projectiles.removeIf(p -> !p.isAlive() || p.isRemoved() || p.getPersistentData().getBoolean(HANDLED_TAG));
            return;
        }
        List<Candidate> activeVehicles = null;
        ArrayList<Projectile> activeProjectiles = new ArrayList<Projectile>(projectiles);
        Iterator iterator = activeProjectiles.iterator();
        while (iterator.hasNext()) {
            Vec3 end;
            Vec3 start;
            Projectile projectile = (Projectile)iterator.next();
            if (!projectile.isAlive() || projectile.isRemoved() || projectile.getPersistentData().getBoolean(HANDLED_TAG)) {
                projectiles.remove(projectile);
                continue;
            }
            Vec3 movement = projectile.getDeltaMovement();
            if (movement.lengthSqr() < 1.0E-12) continue;
            if (activeVehicles == null) {
                activeVehicles = vehicles.stream().map(Candidate::new).toList();
            }
            if (!VehicleWheelDamageHandler.tryHitAnyWheel(serverLevel, projectile, start = projectile.position(), end = start.add(movement), activeVehicles)) continue;
            projectiles.remove(projectile);
        }
        return;
    }

    @SubscribeEvent
    public void onProjectileImpact(ProjectileImpactEvent event) {
        Set<WheeledVehicleEntity> tracked;
        EntityHitResult entityHit;
        Entity entity;
        ServerLevel serverLevel;
        Projectile projectile;
        block12: {
            block10: {
                block11: {
                    block9: {
                        Level level;
                        projectile = event.getProjectile();
                        if (projectile.level().isClientSide() || !((level = projectile.level()) instanceof ServerLevel)) break block9;
                        serverLevel = (ServerLevel)level;
                        if (!projectile.isAlive()) break block10;
                        break block11;
                    }
                    return;
                }
                if (!projectile.isRemoved() && !projectile.getPersistentData().getBoolean(HANDLED_TAG)) break block12;
            }
            return;
        }
        HitResult ray = event.getRayTraceResult();
        Vec3 start = projectile.position();
        Vec3 impact = ray.getLocation();
        Vec3 dir = projectile.getDeltaMovement();
        Vec3 end = VehicleWheelDamageHandler.computeImpactRayEnd(start, impact, dir);
        ArrayList<Candidate> candidates = new ArrayList<Candidate>();
        if (ray instanceof EntityHitResult && (entity = (entityHit = (EntityHitResult)ray).getEntity()) instanceof WheeledVehicleEntity) {
            WheeledVehicleEntity direct = (WheeledVehicleEntity)entity;
            candidates.add(new Candidate(direct));
        }
        if ((tracked = VEHICLES_BY_LEVEL.get(serverLevel)) != null && !tracked.isEmpty()) {
            for (WheeledVehicleEntity v : tracked) {
                if (!candidates.isEmpty() && ((Candidate)candidates.get(0)).vehicle() == v) continue;
                candidates.add(new Candidate(v));
            }
        }
        if (candidates.isEmpty()) {
            return;
        }
        if (VehicleWheelDamageHandler.tryHitAnyWheel(serverLevel, projectile, start, end, candidates)) {
            event.setImpactResult(ProjectileImpactEvent.ImpactResult.STOP_AT_CURRENT_NO_DAMAGE);
            Set<Projectile> set = PROJECTILES_BY_LEVEL.get(serverLevel);
            if (set != null) {
                set.remove(projectile);
            }
        }
    }

    public static Vec3 computeImpactRayEnd(Vec3 start, Vec3 impact, Vec3 dir) {
        if (dir.lengthSqr() <= 1.0E-6) {
            return impact;
        }
        Vec3 stepEnd = start.add(dir);
        Vec3 throughEnd = start.add(dir.normalize().scale(Math.max(dir.length(), start.distanceTo(impact) + 4.5)));
        return start.distanceToSqr(stepEnd) >= start.distanceToSqr(throughEnd) ? stepEnd : throughEnd;
    }

    private static boolean tryHitAnyWheel(ServerLevel level, Projectile projectile, Vec3 start, Vec3 end, List<Candidate> vehicles) {
        AABB segBox = new AABB(Math.min(start.x, end.x) - 0.15, Math.min(start.y, end.y) - 0.15, Math.min(start.z, end.z) - 0.15, Math.max(start.x, end.x) + 0.15, Math.max(start.y, end.y) + 0.15, Math.max(start.z, end.z) + 0.15);
        Entity owner = projectile.getOwner();
        WheeledVehicleEntity bestVehicle = null;
        int bestWheel = -1;
        double bestDistSq = Double.MAX_VALUE;
        for (Candidate candidate : vehicles) {
            WheeledVehicleEntity.WheelHit hit;
            WheeledVehicleEntity vehicle = candidate.vehicle();
            if (!vehicle.isAlive() || vehicle.isRemoved() || !vehicle.hasWheelStack() || owner != null && owner.getVehicle() == vehicle || !segBox.intersects(candidate.bounds()) || !vehicle.hasServiceableWheels() || (hit = vehicle.traceWheel(start, end, true)) == null || !(hit.distanceSquared() < bestDistSq)) continue;
            bestDistSq = hit.distanceSquared();
            bestVehicle = vehicle;
            bestWheel = hit.slot();
        }
        if (bestVehicle == null || bestWheel < 0) {
            return false;
        }
        BlockHitResult obstruction = level.clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, (Entity)projectile));
        if (obstruction.getType() == HitResult.Type.BLOCK && start.distanceToSqr(obstruction.getLocation()) <= bestDistSq) {
            return false;
        }
        VehicleWheelDamageHandler.applyWheelHit(level, bestVehicle, bestWheel, projectile);
        return true;
    }

    public static boolean tryHitWheelAlongRay(ServerLevel level, @Nullable Entity shooter, Vec3 start, Vec3 end) {
        BlockHitResult obstruction;
        AABB segBox = new AABB(Math.min(start.x, end.x) - 0.25, Math.min(start.y, end.y) - 0.25, Math.min(start.z, end.z) - 0.25, Math.max(start.x, end.x) + 0.25, Math.max(start.y, end.y) + 0.25, Math.max(start.z, end.z) + 0.25);
        Set<WheeledVehicleEntity> tracked = VEHICLES_BY_LEVEL.get(level);
        ArrayList<WheeledVehicleEntity> pool = tracked != null && !tracked.isEmpty() ? new ArrayList<WheeledVehicleEntity>(tracked) : level.getEntitiesOfClass(WheeledVehicleEntity.class, segBox.inflate(2.5));
        if (pool.isEmpty()) {
            return false;
        }
        WheeledVehicleEntity bestVehicle = null;
        int bestWheel = -1;
        double bestDistSq = Double.MAX_VALUE;
        for (WheeledVehicleEntity vehicle : pool) {
            WheeledVehicleEntity.WheelHit hit;
            Candidate candidate;
            if (!vehicle.isAlive() || vehicle.isRemoved() || !vehicle.hasWheelStack() || !vehicle.hasServiceableWheels() || shooter != null && shooter.getVehicle() == vehicle || !segBox.intersects((candidate = new Candidate(vehicle)).bounds()) || (hit = vehicle.traceWheel(start, end, true)) == null || !(hit.distanceSquared() < bestDistSq)) continue;
            bestDistSq = hit.distanceSquared();
            bestVehicle = vehicle;
            bestWheel = hit.slot();
        }
        if (bestVehicle == null || bestWheel < 0) {
            return false;
        }
        if (shooter != null && (obstruction = level.clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, shooter))).getType() == HitResult.Type.BLOCK && start.distanceToSqr(obstruction.getLocation()) <= bestDistSq) {
            return false;
        }
        VehicleWheelDamageHandler.applyWheelHitEffects(level, bestVehicle, bestWheel);
        return true;
    }

    private static void applyWheelHit(ServerLevel level, WheeledVehicleEntity vehicle, int wheelIndex, Projectile projectile) {
        projectile.getPersistentData().putBoolean(HANDLED_TAG, true);
        VehicleWheelDamageHandler.applyWheelHitEffects(level, vehicle, wheelIndex);
        projectile.discard();
    }

    private static void applyWheelHitEffects(ServerLevel level, WheeledVehicleEntity vehicle, int wheelIndex) {
        Vec3 hitPos = vehicle.getWheelWorldPos(wheelIndex);
        int prevState = vehicle.getWheelDamageState(wheelIndex);
        vehicle.damageWheel(wheelIndex);
        if (prevState == 0) {
            level.playSound(null, hitPos.x, hitPos.y, hitPos.z, SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.9f, 1.65f);
            level.playSound(null, hitPos.x, hitPos.y, hitPos.z, SoundEvents.ITEM_BREAK, SoundSource.PLAYERS, 0.55f, 1.15f);
            level.sendParticles((ParticleOptions)ParticleTypes.CLOUD, hitPos.x, hitPos.y, hitPos.z, 10, 0.14, 0.1, 0.14, 0.05);
            level.sendParticles((ParticleOptions)ParticleTypes.SMOKE, hitPos.x, hitPos.y, hitPos.z, 6, 0.12, 0.08, 0.12, 0.03);
            VehicleWheelDamageHandler.notifyDriver(vehicle, (Component)Component.literal((String)"Ai pana la o roata! Viteza redusa cu 80%.").withStyle(ChatFormatting.YELLOW));
        } else {
            level.playSound(null, hitPos.x, hitPos.y, hitPos.z, SoundEvents.ANVIL_PLACE, SoundSource.PLAYERS, 0.55f, 1.85f);
            level.sendParticles((ParticleOptions)ParticleTypes.CRIT, hitPos.x, hitPos.y, hitPos.z, 6, 0.1, 0.1, 0.1, 0.14);
        }
    }

    private static void notifyDriver(WheeledVehicleEntity vehicle, Component message) {
        LivingEntity livingEntity = vehicle.getControllingPassenger();
        if (livingEntity instanceof ServerPlayer) {
            ServerPlayer driver = (ServerPlayer)livingEntity;
            driver.displayClientMessage(message, true);
        }
    }

    private record Candidate(WheeledVehicleEntity vehicle, AABB bounds) {
        Candidate(WheeledVehicleEntity vehicle) {
            this(vehicle, Candidate.footprint(vehicle));
        }

        private static AABB footprint(WheeledVehicleEntity vehicle) {
            AABB bounds = vehicle.getBoundingBox();
            int i = 0;
            while (i < vehicle.wheelCount()) {
                AABB local = vehicle.wheelBounds(i);
                double radius = Math.hypot(local.getXsize(), local.getZsize()) * 0.5;
                Vec3 center = vehicle.getWheelWorldPos(i);
                bounds = bounds.minmax(AABB.ofSize((Vec3)center, (double)(2.0 * radius), (double)local.getYsize(), (double)(2.0 * radius)));
                ++i;
            }
            return bounds;
        }
    }
}
