package ro.solarstudios.flowcity.fvehicle.client;

import ro.solarstudios.flowcity.fvehicle.client.ClientHandler;
import ro.solarstudios.flowcity.fvehicle.client.EntityRayTracer;
import ro.solarstudios.flowcity.fvehicle.client.animation.VehiclePanelClientAnimator;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.VehicleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehicle.ecars.AmbulanceControl;
import ro.solarstudios.flowcity.fvehicle.entity.vehicle.ecars.AmbulanceEntity;
import ro.solarstudios.flowcity.fvehicle.init.ModItems;
import ro.solarstudios.flowcity.fvehicle.network.PacketHandler;
import ro.solarstudios.flowcity.fvehicle.network.message.MessageAmbulanceControl;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class AmbulanceRayTraceHandler
implements EntityRayTracer.IEntityRayTraceable {
    private final Map<EntityRayTracer.RayTracePart, AmbulanceControl> actions = new HashMap<EntityRayTracer.RayTracePart, AmbulanceControl>();
    private final Map<EntityRayTracer.RayTracePart, EntityRayTracer.TriangleRayTraceList> boxes = new HashMap<EntityRayTracer.RayTracePart, EntityRayTracer.TriangleRayTraceList>();
    private EntityRayTracer.RayTracePart stretcherDockPart;

    @Override
    public Map<EntityRayTracer.RayTracePart, EntityRayTracer.TriangleRayTraceList> getStaticInteractionBoxMap(VehicleEntity entity) {
        if (this.boxes.isEmpty()) {
            AmbulanceEntity van = (AmbulanceEntity)entity;
            for (AmbulanceControl control : AmbulanceControl.values()) {
                EntityRayTracer.RayTracePart part = new EntityRayTracer.RayTracePart(control.entityBox(van));
                this.boxes.put(part, EntityRayTracer.boxToTriangles(part.getBox(), control.isPanel() || control.isDrawer() ? (key, target) -> control.entityMotion((AmbulanceEntity)target, Minecraft.getInstance().getFrameTime()) : null));
                this.actions.put(part, control);
            }
            this.stretcherDockPart = new EntityRayTracer.RayTracePart(AmbulanceControl.STRETCHER.dockEntityBox(van));
            this.boxes.put(this.stretcherDockPart, EntityRayTracer.boxToTriangles(this.stretcherDockPart.getBox(), null));
            this.actions.put(this.stretcherDockPart, AmbulanceControl.STRETCHER);
        }
        return this.boxes;
    }

    @Override
    public List<EntityRayTracer.RayTracePart> getApplicableInteractionBoxes(VehicleEntity entity) {
        this.getStaticInteractionBoxMap(entity);
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return List.of();
        }
        ItemStack tool = player.getMainHandItem();
        if (tool.is((Item)ModItems.KEY1.get()) || tool.is((Item)ModItems.WRENCH.get()) || tool.is((Item)ModItems.HAMMER.get())) {
            return List.of();
        }
        AmbulanceEntity van = (AmbulanceEntity)entity;
        if (!player.isCrouching()) {
            return this.actions.entrySet().stream().filter(e -> e.getKey() != this.stretcherDockPart && van.canSelect((Player)player, (AmbulanceControl)((e.getValue())))).map(Map.Entry::getKey).toList();
        }
        ArrayList<EntityRayTracer.RayTracePart> crouchParts = new ArrayList<EntityRayTracer.RayTracePart>();
        if (player.getVehicle() != entity) {
            if (van.canSelectStretcherExtract((Player)player)) {
                this.actions.entrySet().stream().filter(e -> e.getKey() != this.stretcherDockPart && e.getValue() == AmbulanceControl.STRETCHER).map(Map.Entry::getKey).forEach(crouchParts::add);
            } else if (van.canSelectStretcherDock((Player)player) && this.stretcherDockPart != null) {
                crouchParts.add(this.stretcherDockPart);
            }
        }
        if (van.isIvStandInstalled() && van.canSelect((Player)player, AmbulanceControl.IV_STAND)) {
            this.actions.entrySet().stream().filter(e -> e.getValue() == AmbulanceControl.IV_STAND).map(Map.Entry::getKey).forEach(crouchParts::add);
        }
        return crouchParts;
    }

    @Override
    public boolean processHit(VehicleEntity vehicle, EntityRayTracer.RayTraceResultRotated hit, boolean rightClick) {
        AmbulanceControl part = this.actions.get(hit.getPartHit());
        if (rightClick && part != null) {
            AmbulanceEntity van = (AmbulanceEntity)vehicle;
            LocalPlayer player = Minecraft.getInstance().player;
            if (player != null && player.isCrouching() && part == AmbulanceControl.STRETCHER && player.getVehicle() != van) {
                Vec3 localHit;
                float yaw = van.getYRot() * ((float)Math.PI / 180);
                Vec3 localStart = player.getEyePosition().subtract(van.position()).yRot(yaw);
                if (!part.accessible(van, localStart, localHit = hit.getLocation().subtract(van.position()).yRot(yaw))) {
                    return EntityRayTracer.IEntityRayTraceable.super.processHit(vehicle, hit, rightClick);
                }
                PacketHandler.instance.sendToServer(new MessageAmbulanceControl(van.getUUID(), AmbulanceControl.STRETCHER, van.stretcherOut()));
                ClientHandler.swingLocalPlayerHand();
                return true;
            }
            if (part == AmbulanceControl.IV_STAND) {
                if (player != null) {
                    Vec3 localHit;
                    Vec3 localStart;
                    float yaw = van.getYRot() * ((float)Math.PI / 180);
                    Vec3 eye = player.getEyePosition();
                    if (player.getVehicle() == van) {
                        eye = eye.subtract(0.0, (double)(1.0f - van.getProperties().getRiderScale()) * 0.75, 0.0);
                    }
                    if (!part.accessible(van, localStart = eye.subtract(van.position()).yRot(yaw), localHit = hit.getLocation().subtract(van.position()).yRot(yaw))) {
                        return EntityRayTracer.IEntityRayTraceable.super.processHit(vehicle, hit, rightClick);
                    }
                }
                boolean enableAction = player == null || !player.isCrouching();
                PacketHandler.instance.sendToServer(new MessageAmbulanceControl(van.getUUID(), AmbulanceControl.IV_STAND, enableAction));
                ClientHandler.swingLocalPlayerHand();
                return true;
            }
            if (part.isDrawer()) {
                if (player != null) {
                    Vec3 localHit;
                    Vec3 localStart;
                    float yaw = van.getYRot() * ((float)Math.PI / 180);
                    Vec3 eye = player.getEyePosition();
                    if (player.getVehicle() == van) {
                        eye = eye.subtract(0.0, (double)(1.0f - van.getProperties().getRiderScale()) * 0.75, 0.0);
                    }
                    if (!part.accessible(van, localStart = eye.subtract(van.position()).yRot(yaw), localHit = hit.getLocation().subtract(van.position()).yRot(yaw))) {
                        return EntityRayTracer.IEntityRayTraceable.super.processHit(vehicle, hit, rightClick);
                    }
                }
                PacketHandler.instance.sendToServer(new MessageAmbulanceControl(van.getUUID(), part, true));
                ClientHandler.swingLocalPlayerHand();
                return true;
            }
            boolean nextEnabled = part.isSeat() || !van.active(part);
            PacketHandler.instance.sendToServer(new MessageAmbulanceControl(van.getUUID(), part, nextEnabled));
            if (player == null || !part.isPanel() || !VehiclePanelClientAnimator.tryStartAmbulanceGesture((Player)player, van, part, nextEnabled)) {
                ClientHandler.swingLocalPlayerHand();
            }
            return true;
        }
        return EntityRayTracer.IEntityRayTraceable.super.processHit(vehicle, hit, rightClick);
    }
}
