package ro.solarstudios.flowcity.fvehicle.client;

import ro.solarstudios.flowcity.fvehicle.client.AmbulanceRayTraceHandler;
import ro.solarstudios.flowcity.fvehicle.client.ClientHandler;
import ro.solarstudios.flowcity.fvehicle.client.Dacia1310V2RayTraceHandler;
import ro.solarstudios.flowcity.fvehicle.client.EntityRayTracer;
import ro.solarstudios.flowcity.fvehicle.client.MotorcyclePaddockStandRayTraceHandler;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.VehicleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehicle.mrcray.bike.MopedEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehicle.trailer.FertilizerTrailerEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehicle.trailer.FluidTrailerEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehicle.trailer.SeederTrailerEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehicle.trailer.StorageTrailerEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehicle.trailer.VehicleEntityTrailer;
import ro.solarstudios.flowcity.fvehicle.init.ModEntities;
import ro.solarstudios.flowcity.fvehicle.network.PacketHandler;
import ro.solarstudios.flowcity.fvehicle.network.message.MessageAttachTrailer;
import ro.solarstudios.flowcity.fvehicle.network.message.MessageOpenStorage;
import com.google.common.collect.ImmutableList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(value=Dist.CLIENT)
public class ClientRayTraceRegistry {
    public static void init() {
        EntityRayTracer.registerRayTraceHandler((EntityType)ModEntities.STORAGE_TRAILER.get(), new EntityRayTracer.IEntityRayTraceable(){
            private final EntityRayTracer.RayTracePart CONNECTION_BOX = new EntityRayTracer.RayTracePart(StorageTrailerEntity.createScaledBoundingBox(-0.375, 0.2625, 0.5625, 0.375, 0.51875, 1.0625, 1.1));
            private final EntityRayTracer.RayTracePart CHEST_BOX = new EntityRayTracer.RayTracePart(StorageTrailerEntity.createScaledBoundingBox(-0.75, 0.375, -0.125, 0.75, 1.26875, 1.375, 1.1));
            private final Map<EntityRayTracer.RayTracePart, EntityRayTracer.TriangleRayTraceList> boxMap = new HashMap<EntityRayTracer.RayTracePart, EntityRayTracer.TriangleRayTraceList>();
            {
                this.boxMap.put(this.CONNECTION_BOX, EntityRayTracer.boxToTriangles(this.CONNECTION_BOX.getBox(), null));
                this.boxMap.put(this.CHEST_BOX, EntityRayTracer.boxToTriangles(this.CHEST_BOX.getBox(), null));
            }

            @Override
            public boolean processHit(VehicleEntity entity, EntityRayTracer.RayTraceResultRotated result, boolean rightClick) {
                if (rightClick) {
                    if (result.getPartHit() == this.CONNECTION_BOX) {
                        PacketHandler.instance.sendToServer(new MessageAttachTrailer(entity.getId(), ClientHandler.getLocalPlayerId()));
                        return true;
                    }
                    if (result.getPartHit() == this.CHEST_BOX) {
                        PacketHandler.instance.sendToServer(new MessageOpenStorage(entity.getId()));
                        ClientHandler.swingLocalPlayerHand();
                        return true;
                    }
                }
                return false;
            }

            @Override
            public Map<EntityRayTracer.RayTracePart, EntityRayTracer.TriangleRayTraceList> getStaticInteractionBoxMap(VehicleEntity entity) {
                return this.boxMap;
            }

            @Override
            public List<EntityRayTracer.RayTracePart> getApplicableInteractionBoxes(VehicleEntity entity) {
                return ImmutableList.of(this.CONNECTION_BOX);
            }
        });
        EntityRayTracer.registerRayTraceHandler((EntityType)ModEntities.MOPED.get(), new EntityRayTracer.IEntityRayTraceable(){
            private final EntityRayTracer.RayTracePart CHEST_BOX = new EntityRayTracer.RayTracePart(new AABB(-0.35, 0.1, -0.85, 0.35, 0.7, -0.4));
            private final Map<EntityRayTracer.RayTracePart, EntityRayTracer.TriangleRayTraceList> boxMap = new HashMap<EntityRayTracer.RayTracePart, EntityRayTracer.TriangleRayTraceList>();
            {
                this.boxMap.put(this.CHEST_BOX, EntityRayTracer.boxToTriangles(this.CHEST_BOX.getBox(), null));
            }

            @Override
            public boolean processHit(VehicleEntity entity, EntityRayTracer.RayTraceResultRotated result, boolean rightClick) {
                if (rightClick && result.getPartHit() == this.CHEST_BOX) {
                    PacketHandler.instance.sendToServer(new MessageOpenStorage(entity.getId()));
                    ClientHandler.swingLocalPlayerHand();
                    return true;
                }
                return EntityRayTracer.IEntityRayTraceable.super.processHit(entity, result, rightClick);
            }

            @Override
            public Map<EntityRayTracer.RayTracePart, EntityRayTracer.TriangleRayTraceList> getStaticInteractionBoxMap(VehicleEntity entity) {
                if (((MopedEntity)entity).hasChest()) {
                    return this.boxMap;
                }
                return null;
            }

            @Override
            public List<EntityRayTracer.RayTracePart> getApplicableInteractionBoxes(VehicleEntity entity) {
                if (((MopedEntity)entity).hasChest()) {
                    return ImmutableList.of(this.CHEST_BOX);
                }
                return Collections.emptyList();
            }
        });
        EntityRayTracer.registerRayTraceHandler((EntityType)ModEntities.FLUID_TRAILER.get(), new EntityRayTracer.IEntityRayTraceable(){
            private final EntityRayTracer.RayTracePart CONNECTION_BOX = new EntityRayTracer.RayTracePart(FluidTrailerEntity.createScaledBoundingBox(-0.375, 0.2625, 0.6875, 0.375, 0.51875, 1.1875, 1.1));
            private final Map<EntityRayTracer.RayTracePart, EntityRayTracer.TriangleRayTraceList> boxMap = new HashMap<EntityRayTracer.RayTracePart, EntityRayTracer.TriangleRayTraceList>();
            {
                this.boxMap.put(this.CONNECTION_BOX, EntityRayTracer.boxToTriangles(this.CONNECTION_BOX.getBox(), null));
            }

            @Override
            public boolean processHit(VehicleEntity entity, EntityRayTracer.RayTraceResultRotated result, boolean rightClick) {
                if (rightClick && result.getPartHit() == this.CONNECTION_BOX) {
                    PacketHandler.instance.sendToServer(new MessageAttachTrailer(entity.getId(), ClientHandler.getLocalPlayerId()));
                    return true;
                }
                return false;
            }

            @Override
            public Map<EntityRayTracer.RayTracePart, EntityRayTracer.TriangleRayTraceList> getStaticInteractionBoxMap(VehicleEntity entity) {
                return this.boxMap;
            }

            @Override
            public List<EntityRayTracer.RayTracePart> getApplicableInteractionBoxes(VehicleEntity entity) {
                return ImmutableList.of(this.CONNECTION_BOX);
            }
        });
        EntityRayTracer.registerRayTraceHandler((EntityType)ModEntities.FERTILIZER.get(), new EntityRayTracer.IEntityRayTraceable(){
            private final EntityRayTracer.RayTracePart CONNECTION_BOX = new EntityRayTracer.RayTracePart(FertilizerTrailerEntity.createScaledBoundingBox(-0.375, 0.2625, 0.5625, 0.375, 0.51875, 1.0625, 1.1));
            private final Map<EntityRayTracer.RayTracePart, EntityRayTracer.TriangleRayTraceList> boxMap = new HashMap<EntityRayTracer.RayTracePart, EntityRayTracer.TriangleRayTraceList>();
            {
                this.boxMap.put(this.CONNECTION_BOX, EntityRayTracer.boxToTriangles(this.CONNECTION_BOX.getBox(), null));
            }

            @Override
            public boolean processHit(VehicleEntity entity, EntityRayTracer.RayTraceResultRotated result, boolean rightClick) {
                if (rightClick && result.getPartHit() == this.CONNECTION_BOX) {
                    PacketHandler.instance.sendToServer(new MessageAttachTrailer(entity.getId(), ClientHandler.getLocalPlayerId()));
                    return true;
                }
                return false;
            }

            @Override
            public Map<EntityRayTracer.RayTracePart, EntityRayTracer.TriangleRayTraceList> getStaticInteractionBoxMap(VehicleEntity entity) {
                return this.boxMap;
            }

            @Override
            public List<EntityRayTracer.RayTracePart> getApplicableInteractionBoxes(VehicleEntity entity) {
                return ImmutableList.of(this.CONNECTION_BOX);
            }
        });
        EntityRayTracer.registerRayTraceHandler((EntityType)ModEntities.SEEDER.get(), new EntityRayTracer.IEntityRayTraceable(){
            private final EntityRayTracer.RayTracePart CONNECTION_BOX = new EntityRayTracer.RayTracePart(SeederTrailerEntity.createScaledBoundingBox(-0.375, 0.2625, 0.5625, 0.375, 0.51875, 1.0625, 1.1));
            private final Map<EntityRayTracer.RayTracePart, EntityRayTracer.TriangleRayTraceList> boxMap = new HashMap<EntityRayTracer.RayTracePart, EntityRayTracer.TriangleRayTraceList>();
            {
                this.boxMap.put(this.CONNECTION_BOX, EntityRayTracer.boxToTriangles(this.CONNECTION_BOX.getBox(), null));
            }

            @Override
            public boolean processHit(VehicleEntity entity, EntityRayTracer.RayTraceResultRotated result, boolean rightClick) {
                if (rightClick && result.getPartHit() == this.CONNECTION_BOX) {
                    PacketHandler.instance.sendToServer(new MessageAttachTrailer(entity.getId(), ClientHandler.getLocalPlayerId()));
                    return true;
                }
                return false;
            }

            @Override
            public Map<EntityRayTracer.RayTracePart, EntityRayTracer.TriangleRayTraceList> getStaticInteractionBoxMap(VehicleEntity entity) {
                return this.boxMap;
            }

            @Override
            public List<EntityRayTracer.RayTracePart> getApplicableInteractionBoxes(VehicleEntity entity) {
                return ImmutableList.of(this.CONNECTION_BOX);
            }
        });
        EntityRayTracer.registerRayTraceHandler((EntityType)ModEntities.VEHICLE_TRAILER.get(), new EntityRayTracer.IEntityRayTraceable(){
            private final EntityRayTracer.RayTracePart CONNECTION_BOX = new EntityRayTracer.RayTracePart(VehicleEntityTrailer.createScaledBoundingBox(-0.375, 0.2625, 0.5625, 0.375, 0.51875, 1.0625, 1.1));
            private final Map<EntityRayTracer.RayTracePart, EntityRayTracer.TriangleRayTraceList> boxMap = new HashMap<EntityRayTracer.RayTracePart, EntityRayTracer.TriangleRayTraceList>();
            {
                this.boxMap.put(this.CONNECTION_BOX, EntityRayTracer.boxToTriangles(this.CONNECTION_BOX.getBox(), null));
            }

            @Override
            public boolean processHit(VehicleEntity entity, EntityRayTracer.RayTraceResultRotated result, boolean rightClick) {
                if (rightClick && result.getPartHit() == this.CONNECTION_BOX) {
                    PacketHandler.instance.sendToServer(new MessageAttachTrailer(entity.getId(), ClientHandler.getLocalPlayerId()));
                    return true;
                }
                return false;
            }

            @Override
            public Map<EntityRayTracer.RayTracePart, EntityRayTracer.TriangleRayTraceList> getStaticInteractionBoxMap(VehicleEntity entity) {
                return this.boxMap;
            }

            @Override
            public List<EntityRayTracer.RayTracePart> getApplicableInteractionBoxes(VehicleEntity entity) {
                return ImmutableList.of(this.CONNECTION_BOX);
            }
        });
        EntityRayTracer.registerRayTraceHandler((EntityType)ModEntities.AMBULANTA.get(), new AmbulanceRayTraceHandler());
        EntityRayTracer.registerRayTraceHandler((EntityType)ModEntities.DACIA_1310_V2.get(), new Dacia1310V2RayTraceHandler());
        MotorcyclePaddockStandRayTraceHandler standRayTraceHandler = new MotorcyclePaddockStandRayTraceHandler();
        EntityRayTracer.registerRayTraceHandler((EntityType)ModEntities.HONDA_CBR_RR.get(), standRayTraceHandler);
        EntityRayTracer.registerRayTraceHandler((EntityType)ModEntities.KAWASAKI_Z900.get(), standRayTraceHandler);
    }
}
