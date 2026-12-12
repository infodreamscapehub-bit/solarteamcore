package ro.solarstudios.flowcity.fvehicle.client;

import ro.solarstudios.flowcity.fvehicle.client.EntityRayTracer;
import ro.solarstudios.flowcity.fvehicle.client.RayTraceFunction;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.MotorcycleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.PoweredVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.VehicleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehicle.ecars.HondaCbrRrEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehicle.ecars.Kawasaki_z900_Entity;
import ro.solarstudios.flowcity.fvehicle.item.MotorcycleStandSetItem;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(value=Dist.CLIENT)
public final class MotorcyclePaddockStandRayTraceHandler
implements EntityRayTracer.IEntityRayTraceable {
    public static final EntityRayTracer.RayTracePart REAR_STAND_BOX = new EntityRayTracer.RayTracePart(new AABB(-0.38, 0.0, -1.55, 0.38, 0.62, -0.68), null);
    public static final EntityRayTracer.RayTracePart FRONT_STAND_BOX = new EntityRayTracer.RayTracePart(new AABB(-0.36, 0.0, 0.72, 0.36, 0.62, 1.52), null);
    public static final EntityRayTracer.RayTracePart REAR_WHEEL_BOX = new EntityRayTracer.RayTracePart(new AABB(-0.26, 0.0, -1.18, 0.26, 0.92, -0.38), null);
    public static final EntityRayTracer.RayTracePart FRONT_WHEEL_BOX = new EntityRayTracer.RayTracePart(new AABB(-0.26, 0.0, 0.4, 0.26, 1.05, 1.25), null);
    public static final EntityRayTracer.RayTracePart HONDA_CBR_FUEL_PORT_BOX = new EntityRayTracer.RayTracePart(new AABB(-0.18, 1.27, -0.04, 0.18, 1.48, 0.3), RayTraceFunction.FUNCTION_FUELING);
    public static final EntityRayTracer.RayTracePart KAWASAKI_Z900_FUEL_PORT_BOX = new EntityRayTracer.RayTracePart(new AABB(-0.18, 1.18, 0.03, 0.18, 1.38, 0.37), RayTraceFunction.FUNCTION_FUELING);
    private final Map<EntityRayTracer.RayTracePart, EntityRayTracer.TriangleRayTraceList> staticBoxMap = new LinkedHashMap<EntityRayTracer.RayTracePart, EntityRayTracer.TriangleRayTraceList>();

    public MotorcyclePaddockStandRayTraceHandler() {
        this.staticBoxMap.put(REAR_STAND_BOX, EntityRayTracer.boxToTriangles(REAR_STAND_BOX.getBox(), null));
        this.staticBoxMap.put(FRONT_STAND_BOX, EntityRayTracer.boxToTriangles(FRONT_STAND_BOX.getBox(), null));
        this.staticBoxMap.put(REAR_WHEEL_BOX, EntityRayTracer.boxToTriangles(REAR_WHEEL_BOX.getBox(), null));
        this.staticBoxMap.put(FRONT_WHEEL_BOX, EntityRayTracer.boxToTriangles(FRONT_WHEEL_BOX.getBox(), null));
        this.staticBoxMap.put(HONDA_CBR_FUEL_PORT_BOX, EntityRayTracer.boxToTriangles(HONDA_CBR_FUEL_PORT_BOX.getBox(), null));
        this.staticBoxMap.put(KAWASAKI_Z900_FUEL_PORT_BOX, EntityRayTracer.boxToTriangles(KAWASAKI_Z900_FUEL_PORT_BOX.getBox(), null));
    }

    @Nullable
    public static EntityRayTracer.RayTracePart fuelPortBoxFor(VehicleEntity entity) {
        if (entity instanceof HondaCbrRrEntity) {
            return HONDA_CBR_FUEL_PORT_BOX;
        }
        if (entity instanceof Kawasaki_z900_Entity) {
            return KAWASAKI_Z900_FUEL_PORT_BOX;
        }
        return null;
    }

    @Override
    public Map<EntityRayTracer.RayTracePart, EntityRayTracer.TriangleRayTraceList> getStaticInteractionBoxMap(VehicleEntity entity) {
        return this.staticBoxMap;
    }

    @Override
    public List<EntityRayTracer.RayTracePart> getApplicableInteractionBoxes(VehicleEntity entity) {
        if (!(entity instanceof MotorcycleEntity)) {
            return List.of();
        }
        MotorcycleEntity moto = (MotorcycleEntity)entity;
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return List.of();
        }
        EntityRayTracer.RayTracePart fuelBox = moto.requiresFuel() && PoweredVehicleEntity.hasAnyFuelSource((Player)player) ? MotorcyclePaddockStandRayTraceHandler.fuelPortBoxFor(entity) : null;
        return MotorcyclePaddockStandRayTraceHandler.collectApplicableInteractionBoxes(moto.supportsPaddockStands(), moto.isOnPaddockStands(), moto.isPaddockStandAnimating(), player.getVehicle() == entity, player.isCrouching(), player.isSpectator(), player.getMainHandItem().isEmpty(), player.getMainHandItem().getItem() instanceof MotorcycleStandSetItem, fuelBox);
    }

    public static List<EntityRayTracer.RayTracePart> collectApplicableInteractionBoxes(boolean supportsStands, boolean onStands, boolean animating, boolean ridingThis, boolean crouching, boolean spectator, boolean mainHandEmpty, boolean holdingStandSet) {
        return MotorcyclePaddockStandRayTraceHandler.collectApplicableInteractionBoxes(supportsStands, onStands, animating, ridingThis, crouching, spectator, mainHandEmpty, holdingStandSet, null);
    }

    public static List<EntityRayTracer.RayTracePart> collectApplicableInteractionBoxes(boolean supportsStands, boolean onStands, boolean animating, boolean ridingThis, boolean crouching, boolean spectator, boolean mainHandEmpty, boolean holdingStandSet, @Nullable EntityRayTracer.RayTracePart fuelPortBox) {
        if (!supportsStands || ridingThis) {
            return List.of();
        }
        if (onStands || animating) {
            if (crouching && !spectator && mainHandEmpty) {
                return List.of(REAR_STAND_BOX, FRONT_STAND_BOX, REAR_WHEEL_BOX, FRONT_WHEEL_BOX);
            }
            if (!(fuelPortBox == null || crouching || spectator || holdingStandSet)) {
                return List.of(REAR_STAND_BOX, FRONT_STAND_BOX, fuelPortBox);
            }
            return List.of(REAR_STAND_BOX, FRONT_STAND_BOX);
        }
        if (!crouching && !spectator && holdingStandSet) {
            return List.of(REAR_WHEEL_BOX, FRONT_WHEEL_BOX);
        }
        if (!(fuelPortBox == null || crouching || spectator || holdingStandSet)) {
            return List.of(fuelPortBox);
        }
        return List.of();
    }
}
