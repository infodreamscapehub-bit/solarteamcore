package ro.solarstudios.flowcity.fvehicle.mixin.client;

import ro.solarstudios.flowcity.fvehicle.client.EntityRayTracer;
import ro.solarstudios.flowcity.fvehicle.client.animation.MotorcycleMountClientAnimator;
import ro.solarstudios.flowcity.fvehicle.client.animation.MotorcycleStandClientAnimator;
import ro.solarstudios.flowcity.fvehicle.client.animation.TireRepairClientAnimator;
import ro.solarstudios.flowcity.fvehicle.client.animation.VehiclePanelClientAnimator;
import ro.solarstudios.flowcity.fvehicle.entity.VehicleProperties;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.VehicleEntity;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;
import ro.solarstudios.flowcity.fvehicle.compat.DogFoodPourClientAnimator;
import ro.solarstudios.flowcity.fvehicle.compat.ClientHarnessDogTransitionManager;
import ro.solarstudios.flowcity.fvehicle.compat.HeadSackOverlay;
import ro.solarstudios.flowcity.fvehicle.compat.MedkitDefibClientAnimator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value={Camera.class})
public abstract class CameraMixin {
    @Shadow(aliases={"move", "move"})
    protected abstract void move(double var1, double var3, double var5);

    @Shadow(aliases={"getMaxZoom", "getMaxZoom"})
    protected abstract double getMaxZoom(double var1);

    @Shadow(aliases={"getEntity", "getEntity"})
    public abstract Entity getEntity();

    @Shadow(aliases={"setPosition", "setPosition"})
    protected abstract void setPosition(double var1, double var3, double var5);

    @Shadow(aliases={"getPosition", "getPosition"})
    public abstract Vec3 getPosition();

    @ModifyVariable(method={"setup"}, at=@At(value="HEAD"), argsOnly=true, ordinal=0)
    private boolean useEyesUnderSack(boolean detached) {
        return detached && !HeadSackOverlay.visionRestricted();
    }

    @Redirect(method={"setup"}, at=@At(value="INVOKE", target="Lnet/minecraft/client/Camera;move(DDD)V"))
    private void redirectMove(Camera instance, double d, double v, double h) {
        Player player;
        Entity entity = this.getEntity();
        if (entity instanceof Player && (player = (Player)entity).getVehicle() instanceof VehicleEntity) {
            VehicleEntity vehicle = (VehicleEntity)player.getVehicle();
            VehicleProperties properties = vehicle.getProperties();
            if (properties.getCameraDistance() != 0.0f) {
                d = -this.getMaxZoom(properties.getCameraDistance());
            }
            if (properties.getCameraYOffset() != 0.0f) {
                v = properties.getCameraYOffset();
            }
        }
        this.move(d, v, h);
    }

    @Inject(method={"setup"}, at={@At(value="TAIL")})
    private void adjustFirstPersonCamera(BlockGetter level, Entity entity, boolean detached, boolean thirdPersonReverse, float partialTick, CallbackInfo ci) {
        if (!detached && entity instanceof Player) {
            double motoMountDip;
            double vehiclePanelDip;
            double dogFoodPourDip;
            double medkitDip;
            double standDip;
            double tireKitDip;
            double dogKneelDip;
            Player player = (Player)entity;
            double eyeOffset = EntityRayTracer.getFirstPersonRiderEyeOffset((Entity)player);
            if (eyeOffset != 0.0) {
                Vec3 pos = this.getPosition();
                this.setPosition(pos.x, pos.y - eyeOffset, pos.z);
            }
            if ((dogKneelDip = ClientHarnessDogTransitionManager.getFirstPersonCameraDipBlocks((Player)player, (float)partialTick)) > 1.0E-4) {
                Vec3 pos = this.getPosition();
                this.setPosition(pos.x, pos.y - dogKneelDip, pos.z);
            }
            if ((tireKitDip = TireRepairClientAnimator.getFirstPersonCameraDipBlocks(player, partialTick)) > 1.0E-4) {
                Vec3 pos = this.getPosition();
                this.setPosition(pos.x, pos.y - tireKitDip, pos.z);
            }
            if ((standDip = MotorcycleStandClientAnimator.getFirstPersonCameraDipBlocks(player, partialTick)) > 1.0E-4) {
                Vec3 pos = this.getPosition();
                this.setPosition(pos.x, pos.y - standDip, pos.z);
            }
            if ((medkitDip = MedkitDefibClientAnimator.getFirstPersonCameraDipBlocks((Player)player, (float)partialTick)) > 1.0E-4) {
                Vec3 pos = this.getPosition();
                this.setPosition(pos.x, pos.y - medkitDip, pos.z);
            }
            if ((dogFoodPourDip = DogFoodPourClientAnimator.getFirstPersonCameraDipBlocks((Player)player, (float)partialTick)) > 1.0E-4) {
                Vec3 pos = this.getPosition();
                this.setPosition(pos.x, pos.y - dogFoodPourDip, pos.z);
            }
            if ((vehiclePanelDip = VehiclePanelClientAnimator.getFirstPersonCameraDipBlocks(player, partialTick)) > 1.0E-4) {
                Vec3 pos = this.getPosition();
                this.setPosition(pos.x, pos.y - vehiclePanelDip, pos.z);
            }
            if ((motoMountDip = MotorcycleMountClientAnimator.getFirstPersonCameraDipBlocks(player, partialTick)) > 1.0E-4) {
                Vec3 pos = this.getPosition();
                this.setPosition(pos.x, pos.y - motoMountDip, pos.z);
            }
        }
    }
}
