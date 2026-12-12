package ro.solarstudios.flowcity.fvehicle.entity.vehicle.mrcray.teste;

import ro.solarstudios.flowcity.fvehicle.entity.vehentity.LandVehicleEntity;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public class ShoppingCartEntity
extends LandVehicleEntity {
    private Player pusher;

    public ShoppingCartEntity(EntityType<? extends ShoppingCartEntity> type, Level worldIn) {
        super(type, worldIn);
        this.setMaxTurnAngle(45);
        this.setTurnSensitivity(15);
        this.setFuelCapacity(0.0f);
        this.setFuelConsumption(0.0f);
        this.setMaxSpeed(30.0f);
    }

    @Override
    public void tick() {
        if (this.pusher != null) {
            this.yRotO = this.getYRot();
            this.xo = this.getX();
            this.yo = this.getY();
            this.zo = this.getZ();
            float x = Mth.sin((float)(-this.pusher.getYRot() * ((float)Math.PI / 180))) * 1.3f;
            float z = Mth.cos((float)(-this.pusher.getYRot() * ((float)Math.PI / 180))) * 1.3f;
            this.setPos(this.pusher.getX() + (double)x, this.pusher.getY(), this.pusher.getZ() + (double)z);
            this.xOld = this.getX();
            this.yOld = this.getY();
            this.zOld = this.getZ();
            this.setYRot(this.pusher.getYRot());
        } else {
            super.tick();
        }
    }

    @Override
    public SoundEvent getEngineSound() {
        return null;
    }

    @Override
    public boolean isLockable() {
        return false;
    }

    @Override
    public boolean canBeColored() {
        return true;
    }
}
