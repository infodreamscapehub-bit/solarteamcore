package ro.solarstudios.flowcity.fvehicle.client.handler;

import ro.solarstudios.flowcity.fvehicle.Config;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.MotorcycleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.VehicleEntity;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.client.event.ComputeFovModifierEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityMountEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public class CameraHandler {
    private static final int DISMOUNT_RESTORE_DELAY_TICKS = 4;
    private CameraType originalCameraType = null;
    private int pendingRestoreTicks = 0;

    @SubscribeEvent
    public void onEntityMount(EntityMountEvent event) {
        if (!((Boolean)Config.CLIENT.autoPerspective.get()).booleanValue()) {
            return;
        }
        if (!event.getLevel().isClientSide()) {
            return;
        }
        if (!event.getEntityMounting().equals(Minecraft.getInstance().player)) {
            return;
        }
        if (event.isMounting()) {
            Entity entity = event.getEntityBeingMounted();
            if (!(entity instanceof VehicleEntity)) {
                return;
            }
            this.pendingRestoreTicks = 0;
            this.originalCameraType = Minecraft.getInstance().options.getCameraType();
            Minecraft.getInstance().options.setCameraType(CameraType.THIRD_PERSON_BACK);
        } else if (this.originalCameraType != null) {
            MotorcycleEntity bike;
            Entity entity = event.getEntityBeingMounted();
            if (entity instanceof MotorcycleEntity && (bike = (MotorcycleEntity)entity).supportsMountDismountAnimation()) {
                this.pendingRestoreTicks = 4;
                return;
            }
            Minecraft.getInstance().options.setCameraType(this.originalCameraType);
            this.originalCameraType = null;
        }
    }

    @SubscribeEvent
    public void onKeyInput(InputEvent.Key event) {
        if (!((Boolean)Config.CLIENT.autoPerspective.get()).booleanValue()) {
            return;
        }
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        if (!Minecraft.getInstance().options.keyTogglePerspective.isDown()) {
            return;
        }
        if (player.getVehicle() instanceof VehicleEntity || this.pendingRestoreTicks > 0) {
            this.pendingRestoreTicks = 0;
            this.originalCameraType = null;
        }
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (event.phase != TickEvent.Phase.END || player == null) {
            return;
        }
        if (player.getVehicle() != null) {
            this.pendingRestoreTicks = 0;
            return;
        }
        if (this.pendingRestoreTicks <= 0) {
            this.originalCameraType = null;
            return;
        }
        --this.pendingRestoreTicks;
        if (this.pendingRestoreTicks == 0 && this.originalCameraType != null) {
            Minecraft.getInstance().options.setCameraType(this.originalCameraType);
            this.originalCameraType = null;
        }
    }

    @SubscribeEvent
    public void onFovUpdate(ComputeFovModifierEvent event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        Entity ridingEntity = player.getVehicle();
        if (ridingEntity instanceof VehicleEntity) {
            event.setNewFovModifier(1.0f);
        }
    }
}
