package ro.solarstudios.flowcity.fvehicle.entity.vehicle.trailer;

import ro.solarstudios.flowcity.fvehicle.entity.vehentity.TrailerEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.VehicleEntity;
import javax.annotation.Nullable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class VehicleEntityTrailer
extends TrailerEntity {
    public VehicleEntityTrailer(EntityType<? extends VehicleEntityTrailer> type, Level worldIn) {
        super(type, worldIn);
    }

    @Override
    public double getPassengersRidingOffset() {
        return 0.5;
    }

    @Override
    public boolean canBeColored() {
        return true;
    }

    @Override
    protected boolean canRide(Entity entityIn) {
        return true;
    }

    @Override
    public void positionRider(Entity passenger, Entity.MoveFunction moveFunction) {
        if (passenger instanceof VehicleEntity) {
            Vec3 offset = ((VehicleEntity)passenger).getProperties().getTrailerOffset().yRot((float)Math.toRadians(-this.getYRot()));
            moveFunction.accept(passenger, this.getX() + offset.x, this.getY() + this.getPassengersRidingOffset() + offset.y, this.getZ() + offset.z);
            passenger.yRotO = this.yRotO;
            passenger.setYRot(this.getYRot());
        }
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return passenger instanceof VehicleEntity && this.getPassengers().size() == 0;
    }

    @Override
    @Nullable
    public double getHitchOffset() {
        return -25.0;
    }
}
