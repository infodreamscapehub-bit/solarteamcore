package ro.solarstudios.flowcity.fvehicle.client;

import ro.solarstudios.flowcity.fvehicle.client.ClientHandler;
import ro.solarstudios.flowcity.fvehicle.client.EntityRayTracer;
import ro.solarstudios.flowcity.fvehicle.client.animation.VehiclePanelClientAnimator;
import ro.solarstudios.flowcity.fvehicle.entity.EntityJack;
import ro.solarstudios.flowcity.fvehicle.entity.TireRepairKitEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.ArticulatedVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.ArticulatedVehicleSpec;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.VehicleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.WheeledVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.init.ModItems;
import ro.solarstudios.flowcity.fvehicle.item.EngineItem;
import ro.solarstudios.flowcity.fvehicle.item.HornItem;
import ro.solarstudios.flowcity.fvehicle.item.SprayCanItem;
import ro.solarstudios.flowcity.fvehicle.item.SteeringWheelItem;
import ro.solarstudios.flowcity.fvehicle.item.WheelItem;
import ro.solarstudios.flowcity.fvehicle.network.PacketHandler;
import ro.solarstudios.flowcity.fvehicle.network.message.MessageDacia1310V2Action;
import ro.solarstudios.flowcity.fvehicle.network.message.MessageVehiclePanelAction;
import ro.solarstudios.flowcity.fvehicle.util.GeoParserUtils;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import org.joml.Matrix4f;

@OnlyIn(value=Dist.CLIENT)
public class ArticulatedVehicleRayTraceHandler
implements EntityRayTracer.IEntityRayTraceable {
    private final ArticulatedVehicleSpec spec;
    private final boolean useLegacyDaciaPacket;
    private final Map<EntityRayTracer.RayTracePart, EntityRayTracer.TriangleRayTraceList> staticBoxMap = new LinkedHashMap<EntityRayTracer.RayTracePart, EntityRayTracer.TriangleRayTraceList>();
    private final Map<EntityRayTracer.RayTracePart, MessageDacia1310V2Action.Action> partActionMap = new LinkedHashMap<EntityRayTracer.RayTracePart, MessageDacia1310V2Action.Action>();
    private final EntityRayTracer.RayTracePart[] doorParts = new EntityRayTracer.RayTracePart[4];
    private final EntityRayTracer.RayTracePart[] doorInnerHandleParts = new EntityRayTracer.RayTracePart[4];
    private final EntityRayTracer.RayTracePart[] doorWindowParts = new EntityRayTracer.RayTracePart[4];
    private final List<List<EntityRayTracer.RayTracePart>> seatParts = new ArrayList<List<EntityRayTracer.RayTracePart>>(4);
    private final List<EntityRayTracer.RayTracePart> wheelParts = new ArrayList<EntityRayTracer.RayTracePart>(4);
    @Nullable
    private final EntityRayTracer.RayTracePart hoodPart;
    @Nullable
    private final EntityRayTracer.RayTracePart engineRepairPart;
    @Nullable
    private final EntityRayTracer.RayTracePart hornPart;
    @Nullable
    private final EntityRayTracer.RayTracePart interiorHoodReleasePart;
    @Nullable
    private final EntityRayTracer.RayTracePart trunkPart;
    @Nullable
    private final EntityRayTracer.RayTracePart trunkCavityPart;
    @Nullable
    private final EntityRayTracer.RayTracePart roofRackPart;
    @Nullable
    private final EntityRayTracer.RayTracePart steeringWheelPart;
    @Nullable
    private final EntityRayTracer.RayTracePart turnLeftPart;
    @Nullable
    private final EntityRayTracer.RayTracePart hazardPart;
    @Nullable
    private final EntityRayTracer.RayTracePart turnRightPart;
    @Nullable
    private final EntityRayTracer.RayTracePart headlightsPart;
    @Nullable
    private final EntityRayTracer.RayTracePart highBeamPart;

    public ArticulatedVehicleRayTraceHandler(ArticulatedVehicleSpec spec) {
        this(spec, false);
    }

    protected ArticulatedVehicleRayTraceHandler(ArticulatedVehicleSpec spec, boolean useLegacyDaciaPacket) {
        this.spec = spec;
        this.useLegacyDaciaPacket = useLegacyDaciaPacket;
        for (int i = 0; i < 4; ++i) {
            this.seatParts.add(new ArrayList());
        }
        for (ArticulatedVehicleSpec.DoorSpec door : spec.doors()) {
            EntityRayTracer.RayTracePart innerHandle;
            EntityRayTracer.RayTracePart doorPart;
            int idx = door.doorIndex();
            BiFunction<EntityRayTracer.RayTracePart, Entity, Matrix4f> doorMatrix = ArticulatedVehicleRayTraceHandler.doorMatrixFactory(spec, door);
            this.doorParts[idx] = doorPart = new EntityRayTracer.RayTracePart(door.doorBox());
            this.registerPart(doorPart, MessageDacia1310V2Action.Action.values()[MessageDacia1310V2Action.Action.TOGGLE_DOOR_FL.ordinal() + idx], EntityRayTracer.boxToTriangles(door.doorBox(), doorMatrix));
            this.doorInnerHandleParts[idx] = innerHandle = new EntityRayTracer.RayTracePart(door.innerHandleBox());
            this.registerPart(innerHandle, MessageDacia1310V2Action.Action.values()[MessageDacia1310V2Action.Action.TOGGLE_DOOR_FL.ordinal() + idx], EntityRayTracer.boxToTriangles(door.innerHandleBox(), doorMatrix));
            if (spec.hasWindows() && door.windowControlBox() != null) {
                EntityRayTracer.RayTracePart windowCtrl;
                this.doorWindowParts[idx] = windowCtrl = new EntityRayTracer.RayTracePart(door.windowControlBox());
                this.registerPart(windowCtrl, MessageDacia1310V2Action.Action.values()[MessageDacia1310V2Action.Action.TOGGLE_WINDOW_FL.ordinal() + idx], EntityRayTracer.boxToTriangles(door.windowControlBox(), doorMatrix));
            }
            MessageDacia1310V2Action.Action seatAction = MessageDacia1310V2Action.Action.values()[MessageDacia1310V2Action.Action.ENTER_SEAT_0.ordinal() + door.seatIndex()];
            for (AABB seatBox : door.seatBoxes()) {
                EntityRayTracer.RayTracePart seatPart = new EntityRayTracer.RayTracePart(seatBox);
                this.seatParts.get(idx).add(seatPart);
                this.registerPart(seatPart, seatAction, EntityRayTracer.boxToTriangles(seatBox));
            }
        }
        List<AABB> wheelBoxes = spec.wheelBoxes();
        for (int i = 0; i < Math.min(4, wheelBoxes.size()); ++i) {
            EntityRayTracer.RayTracePart wheelPart = new EntityRayTracer.RayTracePart(wheelBoxes.get(i));
            this.wheelParts.add(wheelPart);
            this.registerPart(wheelPart, MessageDacia1310V2Action.Action.values()[MessageDacia1310V2Action.Action.REPLACE_WHEEL_FL.ordinal() + i], EntityRayTracer.boxToTriangles(wheelBoxes.get(i)));
        }
        ArticulatedVehicleSpec.HingedPanelSpec hoodSpec = spec.hood();
        if (hoodSpec != null) {
            BiFunction<EntityRayTracer.RayTracePart, Entity, Matrix4f> hoodMatrix = ArticulatedVehicleRayTraceHandler.hingedPanelMatrixFactory(spec, hoodSpec, true);
            this.hoodPart = new EntityRayTracer.RayTracePart(hoodSpec.panelBox());
            this.registerPart(this.hoodPart, MessageDacia1310V2Action.Action.TOGGLE_HOOD, EntityRayTracer.boxToTriangles(hoodSpec.panelBox(), hoodMatrix));
            if (spec.engineRepairBox() != null) {
                this.engineRepairPart = new EntityRayTracer.RayTracePart(spec.engineRepairBox());
                this.registerPart(this.engineRepairPart, MessageDacia1310V2Action.Action.REPAIR_ENGINE, EntityRayTracer.boxToTriangles(spec.engineRepairBox()));
            } else {
                this.engineRepairPart = null;
            }
            if (spec.hornBox() != null) {
                this.hornPart = new EntityRayTracer.RayTracePart(spec.hornBox());
                this.registerPart(this.hornPart, MessageDacia1310V2Action.Action.INTERACT_HORN, EntityRayTracer.boxToTriangles(spec.hornBox()));
            } else {
                this.hornPart = null;
            }
            if (spec.interiorHoodReleaseBox() != null) {
                this.interiorHoodReleasePart = new EntityRayTracer.RayTracePart(spec.interiorHoodReleaseBox());
                this.registerPart(this.interiorHoodReleasePart, MessageDacia1310V2Action.Action.TOGGLE_HOOD, EntityRayTracer.boxToTriangles(spec.interiorHoodReleaseBox()));
            } else {
                this.interiorHoodReleasePart = null;
            }
        } else {
            this.hoodPart = null;
            this.engineRepairPart = null;
            this.hornPart = null;
            this.interiorHoodReleasePart = null;
        }
        ArticulatedVehicleSpec.HingedPanelSpec trunkSpec = spec.trunk();
        if (trunkSpec != null) {
            BiFunction<EntityRayTracer.RayTracePart, Entity, Matrix4f> trunkMatrix = ArticulatedVehicleRayTraceHandler.hingedPanelMatrixFactory(spec, trunkSpec, false);
            this.trunkPart = new EntityRayTracer.RayTracePart(trunkSpec.panelBox());
            this.registerPart(this.trunkPart, MessageDacia1310V2Action.Action.TOGGLE_TRUNK_LID, EntityRayTracer.boxToTriangles(trunkSpec.panelBox(), trunkMatrix));
            if (spec.trunkCavityBox() != null) {
                this.trunkCavityPart = new EntityRayTracer.RayTracePart(spec.trunkCavityBox());
                this.registerPart(this.trunkCavityPart, MessageDacia1310V2Action.Action.OPEN_TRUNK_STORAGE, EntityRayTracer.boxToTriangles(spec.trunkCavityBox()));
            } else {
                this.trunkCavityPart = null;
            }
        } else {
            this.trunkPart = null;
            this.trunkCavityPart = null;
        }
        if (spec.hasRoofRack() && spec.roofRackBox() != null) {
            this.roofRackPart = new EntityRayTracer.RayTracePart(spec.roofRackBox());
            this.registerPart(this.roofRackPart, MessageDacia1310V2Action.Action.TOGGLE_ROOF_RACK, EntityRayTracer.boxToTriangles(spec.roofRackBox()));
        } else {
            this.roofRackPart = null;
        }
        if (spec.steeringWheelBox() != null) {
            this.steeringWheelPart = new EntityRayTracer.RayTracePart(spec.steeringWheelBox());
            this.registerPart(this.steeringWheelPart, MessageDacia1310V2Action.Action.INTERACT_STEERING_WHEEL, EntityRayTracer.boxToTriangles(spec.steeringWheelBox()));
        } else {
            this.steeringWheelPart = null;
        }
        ArticulatedVehicleSpec.InteriorLightsSpec lights = spec.interiorLights();
        if (lights != null) {
            this.turnLeftPart = new EntityRayTracer.RayTracePart(lights.turnLeftBox());
            this.registerPart(this.turnLeftPart, MessageDacia1310V2Action.Action.TOGGLE_TURN_LEFT, EntityRayTracer.boxToTriangles(lights.turnLeftBox()));
            this.hazardPart = new EntityRayTracer.RayTracePart(lights.hazardBox());
            this.registerPart(this.hazardPart, MessageDacia1310V2Action.Action.TOGGLE_HAZARDS, EntityRayTracer.boxToTriangles(lights.hazardBox()));
            this.turnRightPart = new EntityRayTracer.RayTracePart(lights.turnRightBox());
            this.registerPart(this.turnRightPart, MessageDacia1310V2Action.Action.TOGGLE_TURN_RIGHT, EntityRayTracer.boxToTriangles(lights.turnRightBox()));
            this.headlightsPart = new EntityRayTracer.RayTracePart(lights.headlightsBox());
            this.registerPart(this.headlightsPart, MessageDacia1310V2Action.Action.TOGGLE_HEADLIGHTS, EntityRayTracer.boxToTriangles(lights.headlightsBox()));
            this.highBeamPart = new EntityRayTracer.RayTracePart(lights.highBeamBox());
            this.registerPart(this.highBeamPart, MessageDacia1310V2Action.Action.TOGGLE_HIGH_BEAM, EntityRayTracer.boxToTriangles(lights.highBeamBox()));
        } else {
            this.turnLeftPart = null;
            this.hazardPart = null;
            this.turnRightPart = null;
            this.headlightsPart = null;
            this.highBeamPart = null;
        }
    }

    private void registerPart(EntityRayTracer.RayTracePart part, MessageDacia1310V2Action.Action action, EntityRayTracer.TriangleRayTraceList triangles) {
        this.staticBoxMap.put(part, triangles);
        this.partActionMap.put(part, action);
    }

    public ArticulatedVehicleSpec getSpec() {
        return this.spec;
    }

    @Nullable
    public MessageDacia1310V2Action.Action getActionForPart(@Nullable EntityRayTracer.RayTracePart part) {
        return part == null ? null : this.partActionMap.get(part);
    }

    public static BiFunction<EntityRayTracer.RayTracePart, Entity, Matrix4f> doorMatrixFactory(ArticulatedVehicleSpec spec, ArticulatedVehicleSpec.DoorSpec door) {
        float px = (float)(spec.bodyScale() * ((double)(-door.hingeXGeo()) * 0.0625));
        float pz = (float)(spec.bodyScale() * ((double)door.hingeZGeo() * 0.0625));
        return (part, entity) -> {
            if (!(entity instanceof ArticulatedVehicleEntity)) {
                return null;
            }
            ArticulatedVehicleEntity vehicle = (ArticulatedVehicleEntity)entity;
            float progress = vehicle.getDoorOpenProgress(door.doorIndex(), 1.0f);
            if (progress <= 0.001f) {
                return null;
            }
            float yawRad = (float)Math.toRadians((door.leftSide() ? -1.0f : 1.0f) * progress * door.maxOpenDeg());
            Matrix4f matrix = new Matrix4f().identity();
            matrix.translate(px, 0.0f, pz);
            matrix.rotateY(yawRad);
            matrix.translate(-px, 0.0f, -pz);
            return matrix;
        };
    }

    public static BiFunction<EntityRayTracer.RayTracePart, Entity, Matrix4f> hingedPanelMatrixFactory(ArticulatedVehicleSpec spec, ArticulatedVehicleSpec.HingedPanelSpec panel, boolean isHood) {
        float py = (float)(spec.bodyScale() * (((double)panel.hingeYGeo() + spec.wheelOffset()) * 0.0625));
        float pz = (float)(spec.bodyScale() * ((double)panel.hingeZGeo() * 0.0625));
        float dirSign = panel.positivePitchToOpen() ? 1.0f : -1.0f;
        return (part, entity) -> {
            float progress;
            if (!(entity instanceof ArticulatedVehicleEntity)) {
                return null;
            }
            ArticulatedVehicleEntity vehicle = (ArticulatedVehicleEntity)entity;
            float f = progress = isHood ? vehicle.getHoodOpenProgress(1.0f) : vehicle.getTrunkOpenProgress(1.0f);
            if (progress <= 0.001f) {
                return null;
            }
            float pitchRad = (float)Math.toRadians(dirSign * progress * panel.maxOpenDeg());
            Matrix4f matrix = new Matrix4f().identity();
            matrix.translate(0.0f, py, pz);
            matrix.rotateX(pitchRad);
            matrix.translate(0.0f, -py, -pz);
            return matrix;
        };
    }

    @Override
    public Map<EntityRayTracer.RayTracePart, EntityRayTracer.TriangleRayTraceList> getStaticInteractionBoxMap(VehicleEntity entity) {
        return Collections.unmodifiableMap(this.staticBoxMap);
    }

    @Override
    public List<EntityRayTracer.RayTracePart> getApplicableInteractionBoxes(VehicleEntity entity) {
        if (!(entity instanceof ArticulatedVehicleEntity)) {
            return Collections.emptyList();
        }
        ArticulatedVehicleEntity vehicle = (ArticulatedVehicleEntity)entity;
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return Collections.emptyList();
        }
        boolean[] doorOpen = new boolean[4];
        for (int i = 0; i < 4; ++i) {
            doorOpen[i] = vehicle.isDoorOpen(i);
        }
        return this.collectApplicableInteractionBoxes(player.getVehicle() == vehicle, doorOpen, vehicle.isHoodOpen(), vehicle.isTrunkOpen(), ArticulatedVehicleRayTraceHandler.isHoldingWrench((Player)player), ArticulatedVehicleRayTraceHandler.isHoldingWheelOrWrench((Player)player), ArticulatedVehicleRayTraceHandler.isHoldingWrenchOrSteering((Player)player), ArticulatedVehicleRayTraceHandler.isHoldingWrenchOrHorn((Player)player));
    }

    public List<EntityRayTracer.RayTracePart> collectApplicableInteractionBoxes(boolean ridingThis, boolean door0Open, boolean door1Open, boolean door2Open, boolean door3Open, boolean hoodOpen, boolean trunkOpen, boolean holdingWrench, boolean holdingWheelOrWrench, boolean holdingWrenchOrSteering, boolean holdingWrenchOrHorn) {
        return this.collectApplicableInteractionBoxes(ridingThis, new boolean[]{door0Open, door1Open, door2Open, door3Open}, hoodOpen, trunkOpen, holdingWrench, holdingWheelOrWrench, holdingWrenchOrSteering, holdingWrenchOrHorn);
    }

    public List<EntityRayTracer.RayTracePart> collectApplicableInteractionBoxes(boolean ridingThis, boolean[] doorOpen, boolean hoodOpen, boolean trunkOpen, boolean holdingWrench, boolean holdingWheelOrWrench, boolean holdingWrenchOrSteering, boolean holdingWrenchOrHorn) {
        ArrayList<EntityRayTracer.RayTracePart> active = new ArrayList<EntityRayTracer.RayTracePart>(32);
        if (ridingThis) {
            for (ArticulatedVehicleSpec.DoorSpec door : this.spec.doors()) {
                int idx = door.doorIndex();
                if (this.doorInnerHandleParts[idx] != null) {
                    active.add(this.doorInnerHandleParts[idx]);
                }
                if (this.spec.hasWindows() && this.doorWindowParts[idx] != null) {
                    active.add(this.doorWindowParts[idx]);
                }
                if (this.doorParts[idx] == null) continue;
                active.add(this.doorParts[idx]);
            }
            if (this.spec.hasInteriorLights()) {
                if (this.turnLeftPart != null) {
                    active.add(this.turnLeftPart);
                }
                if (this.hazardPart != null) {
                    active.add(this.hazardPart);
                }
                if (this.turnRightPart != null) {
                    active.add(this.turnRightPart);
                }
                if (this.headlightsPart != null) {
                    active.add(this.headlightsPart);
                }
                if (this.highBeamPart != null) {
                    active.add(this.highBeamPart);
                }
            }
            if (this.spec.hasHood() && this.interiorHoodReleasePart != null) {
                active.add(this.interiorHoodReleasePart);
            }
            if (this.steeringWheelPart != null && holdingWrenchOrSteering) {
                active.add(this.steeringWheelPart);
            }
            return active;
        }
        boolean frontDoorOpen = false;
        for (ArticulatedVehicleSpec.DoorSpec door : this.spec.doors()) {
            boolean isOpen;
            int idx = door.doorIndex();
            boolean bl = isOpen = idx >= 0 && idx < doorOpen.length && doorOpen[idx];
            if (this.doorParts[idx] != null) {
                active.add(this.doorParts[idx]);
            }
            if (!isOpen) continue;
            active.addAll((Collection<EntityRayTracer.RayTracePart>)this.seatParts.get(idx));
            if (idx != 0 && idx != 1) continue;
            frontDoorOpen = true;
        }
        if (this.steeringWheelPart != null && frontDoorOpen && holdingWrenchOrSteering) {
            active.add(this.steeringWheelPart);
        }
        if (this.spec.hasHood() && this.hoodPart != null) {
            active.add(this.hoodPart);
            if (hoodOpen) {
                if (this.engineRepairPart != null) {
                    active.add(this.engineRepairPart);
                }
                if (this.hornPart != null && holdingWrenchOrHorn) {
                    active.add(this.hornPart);
                }
            }
        }
        if (this.spec.hasTrunkPanel() && this.trunkPart != null) {
            active.add(this.trunkPart);
            if (trunkOpen && this.trunkCavityPart != null) {
                active.add(this.trunkCavityPart);
            }
        }
        if (this.spec.hasRoofRack() && this.roofRackPart != null && holdingWrench) {
            active.add(this.roofRackPart);
        }
        if (holdingWheelOrWrench) {
            active.addAll(this.wheelParts);
        }
        return active;
    }

    @Override
    @Nullable
    public List<EntityRayTracer.RayTracePart> getNonApplicableParts(VehicleEntity entity) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            Vec3 eyePos = EntityRayTracer.getInteractionEyePosition((Player)player, Minecraft.getInstance().options.getCameraType().isFirstPerson());
            if (ArticulatedVehicleRayTraceHandler.shouldExcludeExteriorBodyMesh(player.getVehicle() == entity, entity.getBoundingBox(), eyePos)) {
                return Collections.singletonList(GeoParserUtils.getBodyPart());
            }
        }
        return null;
    }

    public static boolean shouldExcludeExteriorBodyMesh(boolean ridingThis, AABB vehicleBoundingBox, Vec3 eyePos) {
        return ridingThis || vehicleBoundingBox.contains(eyePos);
    }

    @Override
    public boolean processHit(VehicleEntity entity, EntityRayTracer.RayTraceResultRotated result, boolean rightClick) {
        boolean partInteractionAction;
        if (!(entity instanceof ArticulatedVehicleEntity)) {
            return EntityRayTracer.IEntityRayTraceable.super.processHit(entity, result, rightClick);
        }
        ArticulatedVehicleEntity vehicle = (ArticulatedVehicleEntity)entity;
        if (!rightClick || result.getPartHit().getModel() != null || result.getPartHit().getContinuousInteraction() != null) {
            return EntityRayTracer.IEntityRayTraceable.super.processHit(entity, result, rightClick);
        }
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return false;
        }
        boolean ridingThis = player.getVehicle() == vehicle;
        MessageDacia1310V2Action.Action action = this.partActionMap.get(result.getPartHit());
        boolean bl = partInteractionAction = action == MessageDacia1310V2Action.Action.REPLACE_WHEEL_FL || action == MessageDacia1310V2Action.Action.REPLACE_WHEEL_FR || action == MessageDacia1310V2Action.Action.REPLACE_WHEEL_RL || action == MessageDacia1310V2Action.Action.REPLACE_WHEEL_RR || action == MessageDacia1310V2Action.Action.REPAIR_ENGINE || action == MessageDacia1310V2Action.Action.INTERACT_STEERING_WHEEL || action == MessageDacia1310V2Action.Action.INTERACT_HORN;
        if (!ridingThis) {
            boolean bypassCustomBoxes;
            ItemStack main = player.getMainHandItem();
            ItemStack off = player.getOffhandItem();
            boolean holdingCombo = ArticulatedVehicleRayTraceHandler.isWheelRepairCombo(main, off);
            boolean holdingHammer = main.getItem() == ModItems.HAMMER.get() || off.getItem() == ModItems.HAMMER.get();
            boolean bl2 = bypassCustomBoxes = main.getItem() instanceof SprayCanItem || off.getItem() instanceof SprayCanItem || main.getItem() == ModItems.KEY1.get() || off.getItem() == ModItems.KEY1.get() || vehicle.getVehicle() instanceof EntityJack && holdingHammer && action != MessageDacia1310V2Action.Action.REPAIR_ENGINE || (!partInteractionAction || !holdingCombo && !ArticulatedVehicleRayTraceHandler.isHoldingWrench((Player)player)) && player.isCrouching() && !player.isSpectator();
            if (bypassCustomBoxes) {
                return EntityRayTracer.IEntityRayTraceable.super.processHit(entity, result, rightClick);
            }
        }
        if (action == MessageDacia1310V2Action.Action.REPLACE_WHEEL_FL || action == MessageDacia1310V2Action.Action.REPLACE_WHEEL_FR || action == MessageDacia1310V2Action.Action.REPLACE_WHEEL_RL || action == MessageDacia1310V2Action.Action.REPLACE_WHEEL_RR) {
            return EntityRayTracer.IEntityRayTraceable.super.processHit(entity, result, rightClick);
        }
        if (action == null) {
            return EntityRayTracer.IEntityRayTraceable.super.processHit(entity, result, rightClick);
        }
        if (this.useLegacyDaciaPacket) {
            PacketHandler.instance.sendToServer(new MessageDacia1310V2Action(vehicle.getId(), action));
        } else {
            PacketHandler.instance.sendToServer(new MessageVehiclePanelAction(vehicle.getId(), action));
        }
        if (!VehiclePanelClientAnimator.tryStartArticulatedGesture((Player)player, vehicle, action, ridingThis)) {
            ClientHandler.swingLocalPlayerHand();
        }
        return true;
    }

    public static int findTargetedWheelIndex(WheeledVehicleEntity vehicle, @Nullable Player player) {
        if (player == null || player.getVehicle() == vehicle) {
            return -1;
        }
        WheeledVehicleEntity.WheelHit hit = vehicle.traceWheel(player.getEyePosition(), WheeledVehicleEntity.serviceRayEnd(player), false);
        return hit == null ? -1 : hit.slot();
    }

    public static int findTargetedDamagedWheelIndex(WheeledVehicleEntity vehicle, @Nullable Player player) {
        if (player == null || !vehicle.hasDamagedWheels()) {
            return -1;
        }
        int hit = ArticulatedVehicleRayTraceHandler.findTargetedWheelIndex(vehicle, player);
        return hit >= 0 && vehicle.hasWheel(hit) && vehicle.isWheelDamaged(hit) ? hit : -1;
    }

    public static boolean isWheelRepairCombo(ItemStack mainHand, ItemStack offHand) {
        return mainHand.getItem() == ModItems.WRENCH.get() && !offHand.isEmpty() && offHand.getItem() instanceof WheelItem || offHand.getItem() == ModItems.WRENCH.get() && !mainHand.isEmpty() && mainHand.getItem() instanceof WheelItem;
    }

    @Nullable
    public static ItemStack getHeldWheelComboStack(@Nullable Player player) {
        if (player == null) {
            return null;
        }
        ItemStack main = player.getMainHandItem();
        ItemStack off = player.getOffhandItem();
        if (main.getItem() == ModItems.WRENCH.get() && !off.isEmpty() && off.getItem() instanceof WheelItem) {
            return off;
        }
        if (off.getItem() == ModItems.WRENCH.get() && !main.isEmpty() && main.getItem() instanceof WheelItem) {
            return main;
        }
        return null;
    }

    public static boolean isEngineInstallCombo(ItemStack mainHand, ItemStack offHand) {
        return mainHand.getItem() == ModItems.WRENCH.get() && !offHand.isEmpty() && offHand.getItem() instanceof EngineItem || offHand.getItem() == ModItems.WRENCH.get() && !mainHand.isEmpty() && mainHand.getItem() instanceof EngineItem;
    }

    public static boolean isHoldingWheelOrWrench(Player player) {
        ItemStack main = player.getMainHandItem();
        ItemStack off = player.getOffhandItem();
        return main.getItem() == ModItems.WRENCH.get() || off.getItem() == ModItems.WRENCH.get() || main.getItem() instanceof WheelItem || off.getItem() instanceof WheelItem;
    }

    public static boolean isHoldingWrenchOrSteering(Player player) {
        ItemStack main = player.getMainHandItem();
        ItemStack off = player.getOffhandItem();
        return main.getItem() == ModItems.WRENCH.get() || off.getItem() == ModItems.WRENCH.get() || main.getItem() instanceof SteeringWheelItem || off.getItem() instanceof SteeringWheelItem || main.getItem() instanceof HornItem || off.getItem() instanceof HornItem;
    }

    public static boolean isHoldingWrenchOrHorn(Player player) {
        ItemStack main = player.getMainHandItem();
        ItemStack off = player.getOffhandItem();
        return main.getItem() == ModItems.WRENCH.get() || off.getItem() == ModItems.WRENCH.get() || main.getItem() instanceof HornItem || off.getItem() instanceof HornItem;
    }

    public static boolean isHoldingWrench(@Nullable Player player) {
        return player != null && (player.getMainHandItem().getItem() == ModItems.WRENCH.get() || player.getOffhandItem().getItem() == ModItems.WRENCH.get());
    }

    public static boolean isCarryingTireRepairPlug(@Nullable Player player) {
        return player != null && TireRepairKitEntity.findCarriedBy(player) != null;
    }
}
