package ro.solarstudios.flowcity.fvehicle.client;

import ro.solarstudios.flowcity.fvehicle.client.ArticulatedVehicleRayTraceHandler;
import ro.solarstudios.flowcity.fvehicle.client.EntityRayTracer;
import ro.solarstudios.flowcity.fvehicle.entity.vehicle.ecars.Dacia_1310_v2_Entity;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(value=Dist.CLIENT)
public class Dacia1310V2RayTraceHandler
extends ArticulatedVehicleRayTraceHandler {
    public Dacia1310V2RayTraceHandler() {
        super(Dacia_1310_v2_Entity.SPEC, true);
    }

    public List<EntityRayTracer.RayTracePart> collectApplicableInteractionBoxes(boolean ridingThis, boolean door0Open, boolean door1Open, boolean door2Open, boolean door3Open, boolean hoodOpen, boolean trunkOpen, boolean holdingWrench) {
        return super.collectApplicableInteractionBoxes(ridingThis, door0Open, door1Open, door2Open, door3Open, hoodOpen, trunkOpen, holdingWrench, holdingWrench, holdingWrench, holdingWrench);
    }

    public List<EntityRayTracer.RayTracePart> collectApplicableInteractionBoxes(boolean ridingThis, boolean door0Open, boolean door1Open, boolean door2Open, boolean door3Open, boolean hoodOpen, boolean trunkOpen, boolean holdingWrench, boolean holdingWheelOrWrench, boolean hasWheelsInstalled, byte wheelDamageMask) {
        return super.collectApplicableInteractionBoxes(ridingThis, door0Open, door1Open, door2Open, door3Open, hoodOpen, trunkOpen, holdingWrench, holdingWheelOrWrench, holdingWrench, holdingWrench);
    }

    public static boolean shouldExcludeExteriorBodyMesh(boolean ridingThis, AABB vehicleBoundingBox, Vec3 eyePos) {
        return ArticulatedVehicleRayTraceHandler.shouldExcludeExteriorBodyMesh(ridingThis, vehicleBoundingBox, eyePos);
    }

    public static int findTargetedWheelIndex(Dacia_1310_v2_Entity dacia, @Nullable Player player) {
        return ArticulatedVehicleRayTraceHandler.findTargetedWheelIndex(dacia, player);
    }

    public static int findTargetedDamagedWheelIndex(Dacia_1310_v2_Entity dacia, @Nullable Player player) {
        return ArticulatedVehicleRayTraceHandler.findTargetedDamagedWheelIndex(dacia, player);
    }

    public static boolean isWheelRepairCombo(ItemStack mainHand, ItemStack offHand) {
        return ArticulatedVehicleRayTraceHandler.isWheelRepairCombo(mainHand, offHand);
    }

    @Nullable
    public static ItemStack getHeldWheelComboStack(Player player) {
        return ArticulatedVehicleRayTraceHandler.getHeldWheelComboStack(player);
    }

    public static boolean isEngineInstallCombo(ItemStack mainHand, ItemStack offHand) {
        return ArticulatedVehicleRayTraceHandler.isEngineInstallCombo(mainHand, offHand);
    }

    public static boolean isCarryingTireRepairPlug(@Nullable Player player) {
        return ArticulatedVehicleRayTraceHandler.isCarryingTireRepairPlug(player);
    }
}
