package ro.solarstudios.flowcity.fvehicle.debug;

import ro.solarstudios.flowcity.fvehicle.common.Seat;
import ro.solarstudios.flowcity.fvehicle.common.entity.PartPosition;
import ro.solarstudios.flowcity.fvehicle.entity.VehicleProperties;
import ro.solarstudios.flowcity.fvehicle.entity.Wheel;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;

public class LiveVehicleDebug {
    public static boolean ENABLED = true;
    public static EntityType<?> selectedType = null;
    private static final Map<EntityType<?>, VehicleProperties> OVERRIDES = new HashMap();

    public static void initForVehicle(EntityType<?> type) {
        if (!OVERRIDES.containsKey(type)) {
            LiveVehicleDebug.reloadFromDisk(type);
        }
        selectedType = type;
    }

    public static void reloadFromDisk(EntityType<?> type) {
        OVERRIDES.remove(type);
        VehicleProperties.loadProperties();
        VehicleProperties baseProps = VehicleProperties.get(type);
        OVERRIDES.put(type, LiveVehicleDebug.copyProperties(baseProps));
    }

    public static VehicleProperties getOverride(EntityType<?> type) {
        return OVERRIDES.get(type);
    }

    public static void setBody(EntityType<?> type, double x, double y, double z, double rx, double ry, double rz, double scale) {
        VehicleProperties props = LiveVehicleDebug.getProps(type);
        if (props != null && props.getBodyPosition() != null) {
            props.getBodyPosition().update(x, y, z, rx, ry, rz, scale);
        }
    }

    public static void setFuel(EntityType<?> type, double x, double y, double z, double rx, double ry, double rz, double scale) {
        VehicleProperties props = LiveVehicleDebug.getProps(type);
        if (props != null && props.getFuelPortPosition() != null) {
            props.getFuelPortPosition().update(x, y, z, rx, ry, rz, scale);
        }
    }

    public static void setKey(EntityType<?> type, double x, double y, double z, double rx, double ry, double rz, double scale) {
        VehicleProperties props = LiveVehicleDebug.getProps(type);
        if (props != null && props.getKeyPortPosition() != null) {
            props.getKeyPortPosition().update(x, y, z, rx, ry, rz, scale);
        }
    }

    public static void setKeyItem(EntityType<?> type, double x, double y, double z, double rx, double ry, double rz, double scale) {
        VehicleProperties props = LiveVehicleDebug.getProps(type);
        if (props != null) {
            if (props.getKeyPosition() != null) {
                props.getKeyPosition().update(x, y, z, rx, ry, rz, scale);
            } else {
                VehicleProperties.Builder builder = LiveVehicleDebug.copyToBuilder(props);
                builder.setKeyPosition(new PartPosition(x, y, z, rx, ry, rz, scale));
                OVERRIDES.put(type, builder.build(true));
            }
        }
    }

    public static void setDisplay(EntityType<?> type, double x, double y, double z, double rx, double ry, double rz, double scale) {
        VehicleProperties props = LiveVehicleDebug.getProps(type);
        if (props != null && props.getDisplayPosition() != null) {
            props.getDisplayPosition().update(x, y, z, rx, ry, rz, scale);
        }
    }

    public static void setSteeringWheel(EntityType<?> type, double x, double y, double z, double rx, double ry, double rz, double scale) {
        VehicleProperties props = LiveVehicleDebug.getProps(type);
        if (props != null) {
            if (props.getSteeringWheelPosition() != null) {
                props.getSteeringWheelPosition().update(x, y, z, rx, ry, rz, scale);
            } else {
                VehicleProperties.Builder builder = LiveVehicleDebug.copyToBuilder(props);
                builder.setSteeringWheelPosition(new PartPosition(x, y, z, rx, ry, rz, scale));
                OVERRIDES.put(type, builder.build(true));
            }
        }
    }

    public static void setSpoiler(EntityType<?> type, double x, double y, double z, double rx, double ry, double rz, double scale) {
        VehicleProperties props = LiveVehicleDebug.getProps(type);
        if (props != null) {
            if (props.getSpoilerPosition() != null) {
                props.getSpoilerPosition().update(x, y, z, rx, ry, rz, scale);
            } else {
                VehicleProperties.Builder builder = LiveVehicleDebug.copyToBuilder(props);
                builder.setSpoilerPosition(new PartPosition(x, y, z, rx, ry, rz, scale));
                OVERRIDES.put(type, builder.build(true));
            }
        }
    }

    public static void setTrunk(EntityType<?> type, double x, double y, double z, double rx, double ry, double rz, double scale) {
        VehicleProperties props = LiveVehicleDebug.getProps(type);
        if (props != null) {
            if (props.getTrunkPosition() != null) {
                props.getTrunkPosition().update(x, y, z, rx, ry, rz, scale);
            } else {
                VehicleProperties.Builder builder = LiveVehicleDebug.copyToBuilder(props);
                builder.setTrunkPosition(new PartPosition(x, y, z, rx, ry, rz, scale));
                OVERRIDES.put(type, builder.build(true));
            }
        }
    }

    public static void setHeld(EntityType<?> type, double x, double y, double z) {
        VehicleProperties props = LiveVehicleDebug.getProps(type);
        if (props != null) {
            VehicleProperties.Builder builder = LiveVehicleDebug.copyToBuilder(props);
            builder.setHeldOffset(x, y, z);
            OVERRIDES.put(type, builder.build(true));
        }
    }

    public static void setTowBar(EntityType<?> type, double x, double y, double z) {
        VehicleProperties props = LiveVehicleDebug.getProps(type);
        if (props != null) {
            VehicleProperties.Builder builder = LiveVehicleDebug.copyToBuilder(props);
            builder.setTowBarPosition(x, y, z);
            OVERRIDES.put(type, builder.build(true));
        }
    }

    public static void setAxle(EntityType<?> type, float offset) {
        VehicleProperties props = LiveVehicleDebug.getProps(type);
        if (props != null) {
            VehicleProperties.Builder builder = LiveVehicleDebug.copyToBuilder(props);
            builder.setAxleOffset(offset);
            OVERRIDES.put(type, builder.build(true));
        }
    }

    public static void setFrontAxle(EntityType<?> type, double z) {
        VehicleProperties props = LiveVehicleDebug.getProps(type);
        if (props != null) {
            VehicleProperties.Builder builder = LiveVehicleDebug.copyToBuilder(props);
            builder.setFrontAxleOffset(z);
            OVERRIDES.put(type, builder.build(true));
        }
    }

    public static void setRearAxle(EntityType<?> type, double z) {
        VehicleProperties props = LiveVehicleDebug.getProps(type);
        if (props != null) {
            VehicleProperties.Builder builder = LiveVehicleDebug.copyToBuilder(props);
            builder.setRearAxleOffset(z);
            OVERRIDES.put(type, builder.build(true));
        }
    }

    public static void setSeat(EntityType<?> type, int index, double x, double y, double z, float yaw) {
        VehicleProperties props = LiveVehicleDebug.getProps(type);
        if (props != null) {
            List<Seat> seats = props.getSeats();
            if (index >= 0 && index < seats.size()) {
                seats.set(index, new Seat(new Vec3(x, y, z), seats.get(index).isDriverSeat(), yaw));
            }
        }
    }

    public static void setWheel(EntityType<?> type, int index, double x, double y, double z, double scale) {
        LiveVehicleDebug.setWheel(type, index, x, y, z, scale, scale, scale);
    }

    public static void setWheel(EntityType<?> type, int index, double x, double y, double z, double scaleX, double scaleY, double scaleZ) {
        VehicleProperties props = LiveVehicleDebug.getProps(type);
        if (props != null) {
            List<Wheel> wheels = props.getWheels();
            if (index >= 0 && index < wheels.size()) {
                Wheel w = wheels.get(index);
                wheels.set(index, Wheel.builder().setOffset(x, y, z).setScale(scaleX, scaleY, scaleZ).setSide(w.getSide()).setPosition(w.getPosition()).setAutoScale(w.isAutoScale()).setParticles(w.shouldSpawnParticles()).setRender(w.shouldRender()).build());
            }
        }
    }

    public static void setCamera(EntityType<?> type, float distance, float yOffset) {
        VehicleProperties props = LiveVehicleDebug.getProps(type);
        if (props != null) {
            VehicleProperties.Builder builder = LiveVehicleDebug.copyToBuilder(props);
            builder.setCameraDistance(distance);
            builder.setCameraYOffset(yOffset);
            OVERRIDES.put(type, builder.build(true));
        }
    }

    public static void setRiderScale(EntityType<?> type, float riderScale) {
        VehicleProperties props = LiveVehicleDebug.getProps(type);
        if (props != null) {
            VehicleProperties.Builder builder = LiveVehicleDebug.copyToBuilder(props);
            builder.setRiderScale(riderScale);
            OVERRIDES.put(type, builder.build(true));
        }
    }

    private static VehicleProperties.Builder copyToBuilder(VehicleProperties base) {
        VehicleProperties.Builder builder = VehicleProperties.builder();
        builder.setAxleOffset(base.getAxleOffset());
        builder.setHeldOffset(base.getHeldOffset());
        builder.setTowBarPosition(base.getTowBarPosition());
        builder.setTrailerOffset(base.getTrailerOffset());
        builder.setCanChangeWheels(base.canChangeWheels());
        builder.setCanAttachSpoiler(base.canAttachSpoiler());
        builder.setColored(base.isColored());
        builder.setFactoryColor(base.getFactoryColor());
        builder.setEngineType(base.getEngineType());
        builder.setCameraDistance(base.getCameraDistance());
        builder.setCameraYOffset(base.getCameraYOffset());
        builder.setRiderScale(base.getRiderScale());
        if (base.getGeoPath() != null) {
            builder.setGeoPath(base.getGeoPath());
        }
        if (base.getBodyPosition() != null) {
            builder.setBodyPosition(LiveVehicleDebug.copyPos(base.getBodyPosition()));
        }
        if (base.getEnginePosition() != null) {
            builder.setEnginePosition(LiveVehicleDebug.copyPos(base.getEnginePosition()));
        }
        if (base.getFuelPortPosition() != null) {
            builder.setFuelPortPosition(LiveVehicleDebug.copyPos(base.getFuelPortPosition()));
        }
        if (base.getKeyPortPosition() != null) {
            builder.setKeyPortPosition(LiveVehicleDebug.copyPos(base.getKeyPortPosition()));
        }
        if (base.getKeyPosition() != null) {
            builder.setKeyPosition(LiveVehicleDebug.copyPos(base.getKeyPosition()));
        }
        if (base.getDisplayPosition() != null) {
            builder.setDisplayPosition(LiveVehicleDebug.copyPos(base.getDisplayPosition()));
        }
        if (base.getSteeringWheelPosition() != null) {
            builder.setSteeringWheelPosition(LiveVehicleDebug.copyPos(base.getSteeringWheelPosition()));
        }
        if (base.getSpoilerPosition() != null) {
            builder.setSpoilerPosition(LiveVehicleDebug.copyPos(base.getSpoilerPosition()));
        }
        if (base.getTrunkPosition() != null) {
            builder.setTrunkPosition(LiveVehicleDebug.copyPos(base.getTrunkPosition()));
        }
        if (base.getFrontAxelVec() != null) {
            builder.setFrontAxleOffset(base.getFrontAxelVec().z);
        }
        if (base.getRearAxelVec() != null) {
            builder.setRearAxleOffset(base.getRearAxelVec().z);
        }
        for (Wheel wheel : base.getWheels()) {
            builder.addWheel(LiveVehicleDebug.copyWheel(wheel));
        }
        Iterator<Object> iterator = base.getSeats().iterator();
        while (iterator.hasNext()) {
            Seat seat = (Seat)iterator.next();
            builder.addSeat(new Seat(seat.getPosition(), seat.isDriverSeat(), seat.getYawOffset()));
        }
        return builder;
    }

    private static VehicleProperties getProps(EntityType<?> type) {
        LiveVehicleDebug.initForVehicle(type);
        return OVERRIDES.get(type);
    }

    private static VehicleProperties copyProperties(VehicleProperties base) {
        VehicleProperties.Builder builder = VehicleProperties.builder();
        builder.setAxleOffset(base.getAxleOffset());
        builder.setHeldOffset(base.getHeldOffset());
        builder.setTowBarPosition(base.getTowBarPosition());
        builder.setTrailerOffset(base.getTrailerOffset());
        builder.setCanChangeWheels(base.canChangeWheels());
        builder.setCanAttachSpoiler(base.canAttachSpoiler());
        builder.setColored(base.isColored());
        builder.setFactoryColor(base.getFactoryColor());
        builder.setEngineType(base.getEngineType());
        builder.setCameraDistance(base.getCameraDistance());
        builder.setCameraYOffset(base.getCameraYOffset());
        builder.setRiderScale(base.getRiderScale());
        if (base.getGeoPath() != null) {
            builder.setGeoPath(base.getGeoPath());
        }
        if (base.getBodyPosition() != null) {
            builder.setBodyPosition(LiveVehicleDebug.copyPos(base.getBodyPosition()));
        }
        if (base.getEnginePosition() != null) {
            builder.setEnginePosition(LiveVehicleDebug.copyPos(base.getEnginePosition()));
        }
        if (base.getFuelPortPosition() != null) {
            builder.setFuelPortPosition(LiveVehicleDebug.copyPos(base.getFuelPortPosition()));
        }
        if (base.getKeyPortPosition() != null) {
            builder.setKeyPortPosition(LiveVehicleDebug.copyPos(base.getKeyPortPosition()));
        }
        if (base.getKeyPosition() != null) {
            builder.setKeyPosition(LiveVehicleDebug.copyPos(base.getKeyPosition()));
        }
        if (base.getDisplayPosition() != null) {
            builder.setDisplayPosition(LiveVehicleDebug.copyPos(base.getDisplayPosition()));
        }
        if (base.getSteeringWheelPosition() != null) {
            builder.setSteeringWheelPosition(LiveVehicleDebug.copyPos(base.getSteeringWheelPosition()));
        }
        if (base.getSpoilerPosition() != null) {
            builder.setSpoilerPosition(LiveVehicleDebug.copyPos(base.getSpoilerPosition()));
        }
        if (base.getTrunkPosition() != null) {
            builder.setTrunkPosition(LiveVehicleDebug.copyPos(base.getTrunkPosition()));
        }
        if (base.getFrontAxelVec() != null) {
            builder.setFrontAxleOffset(base.getFrontAxelVec().z);
        }
        if (base.getRearAxelVec() != null) {
            builder.setRearAxleOffset(base.getRearAxelVec().z);
        }
        for (Wheel wheel : base.getWheels()) {
            builder.addWheel(LiveVehicleDebug.copyWheel(wheel));
        }
        Iterator<Object> iterator = base.getSeats().iterator();
        while (iterator.hasNext()) {
            Seat seat = (Seat)iterator.next();
            builder.addSeat(new Seat(seat.getPosition(), seat.isDriverSeat(), seat.getYawOffset()));
        }
        return builder.build(true);
    }

    private static PartPosition copyPos(PartPosition p) {
        return new PartPosition(p.getX(), p.getY(), p.getZ(), p.getRotX(), p.getRotY(), p.getRotZ(), p.getScale());
    }

    private static Wheel.Builder copyWheel(Wheel w) {
        return Wheel.builder().setOffset(w.getOffsetX(), w.getOffsetY(), w.getOffsetZ()).setScale(w.getScaleX(), w.getScaleY(), w.getScaleZ()).setSide(w.getSide()).setPosition(w.getPosition()).setAutoScale(w.isAutoScale()).setParticles(w.shouldSpawnParticles()).setRender(w.shouldRender());
    }
}
