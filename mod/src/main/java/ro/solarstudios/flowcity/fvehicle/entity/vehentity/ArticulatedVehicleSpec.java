package ro.solarstudios.flowcity.fvehicle.entity.vehentity;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class ArticulatedVehicleSpec {
    private final String chatPrefix;
    private final double bodyScale;
    private final double wheelOffset;
    private final float autoCloseSpeedThreshold;
    private final float windowDownMaxUnits;
    private final List<DoorSpec> doors;
    @Nullable
    private final HingedPanelSpec hood;
    @Nullable
    private final AABB engineRepairBox;
    @Nullable
    private final AABB hornBox;
    @Nullable
    private final AABB interiorHoodReleaseBox;
    private final Vec3 engineAreaLocalOffset;
    private final Vec3 engineSmokeLocalPos;
    @Nullable
    private final HingedPanelSpec trunk;
    @Nullable
    private final AABB trunkCavityBox;
    private final boolean hasWindows;
    private final boolean hasRoofRack;
    @Nullable
    private final AABB roofRackBox;
    @Nullable
    private final AABB steeringWheelBox;
    @Nullable
    private final InteriorLightsSpec interiorLights;
    @Nullable
    private final AABB interiorCabinBox;
    private final List<AABB> wheelBoxes;
    private final List<Vec3> wheelCenters;
    private final boolean softSuspension;
    private final boolean customStandardWheels;

    private ArticulatedVehicleSpec(Builder builder) {
        this.chatPrefix = builder.chatPrefix;
        this.bodyScale = builder.bodyScale;
        this.wheelOffset = builder.wheelOffset;
        this.autoCloseSpeedThreshold = builder.autoCloseSpeedThreshold;
        this.windowDownMaxUnits = builder.windowDownMaxUnits;
        this.doors = List.copyOf(builder.doors);
        this.hood = builder.hood;
        this.engineRepairBox = builder.engineRepairBox;
        this.hornBox = builder.hornBox;
        this.interiorHoodReleaseBox = builder.interiorHoodReleaseBox;
        this.engineAreaLocalOffset = builder.engineAreaLocalOffset;
        this.engineSmokeLocalPos = builder.engineSmokeLocalPos;
        this.trunk = builder.trunk;
        this.trunkCavityBox = builder.trunkCavityBox;
        this.hasWindows = builder.hasWindows;
        this.hasRoofRack = builder.hasRoofRack;
        this.roofRackBox = builder.roofRackBox;
        this.steeringWheelBox = builder.steeringWheelBox;
        this.interiorLights = builder.interiorLights;
        this.interiorCabinBox = builder.interiorCabinBox;
        this.wheelBoxes = List.copyOf(builder.wheelBoxes);
        this.wheelCenters = List.copyOf(builder.wheelCenters);
        this.softSuspension = builder.softSuspension;
        this.customStandardWheels = builder.customStandardWheels;
    }

    public static AABB geoBox(double bodyScale, double wheelOffset, double x0, double y0, double z0, double x1, double y1, double z1) {
        double ax = bodyScale * (-x0 * 0.0625);
        double bx = bodyScale * (-x1 * 0.0625);
        double ay = bodyScale * ((y0 + wheelOffset) * 0.0625);
        double by = bodyScale * ((y1 + wheelOffset) * 0.0625);
        double az = bodyScale * (z0 * 0.0625);
        double bz = bodyScale * (z1 * 0.0625);
        return new AABB(Math.min(ax, bx), Math.min(ay, by), Math.min(az, bz), Math.max(ax, bx), Math.max(ay, by), Math.max(az, bz));
    }

    public AABB geoBox(double x0, double y0, double z0, double x1, double y1, double z1) {
        return ArticulatedVehicleSpec.geoBox(this.bodyScale, this.wheelOffset, x0, y0, z0, x1, y1, z1);
    }

    public Vec3 geoPoint(double xGeo, double yGeo, double zGeo) {
        return new Vec3(this.bodyScale * (-xGeo * 0.0625), this.bodyScale * ((yGeo + this.wheelOffset) * 0.0625), this.bodyScale * (zGeo * 0.0625));
    }

    public String chatPrefix() {
        return this.chatPrefix;
    }

    public double bodyScale() {
        return this.bodyScale;
    }

    public double wheelOffset() {
        return this.wheelOffset;
    }

    public float autoCloseSpeedThreshold() {
        return this.autoCloseSpeedThreshold;
    }

    public float windowDownMaxUnits() {
        return this.windowDownMaxUnits;
    }

    public List<DoorSpec> doors() {
        return this.doors;
    }

    @Nullable
    public DoorSpec door(int doorIndex) {
        DoorSpec spec;
        Iterator<DoorSpec> iterator = this.doors.iterator();
        do {
            if (iterator.hasNext()) continue;
            return null;
        } while ((spec = iterator.next()).doorIndex() != doorIndex);
        return spec;
    }

    @Nullable
    public DoorSpec doorForSeat(int seatIndex) {
        DoorSpec spec;
        Iterator<DoorSpec> iterator = this.doors.iterator();
        do {
            if (iterator.hasNext()) continue;
            return null;
        } while ((spec = iterator.next()).seatIndex() != seatIndex);
        return spec;
    }

    public boolean hasDoor(int doorIndex) {
        return this.door(doorIndex) != null;
    }

    public boolean hasSeat(int seatIndex) {
        return this.doorForSeat(seatIndex) != null;
    }

    @Nullable
    public HingedPanelSpec hood() {
        return this.hood;
    }

    public boolean hasHood() {
        return this.hood != null;
    }

    @Nullable
    public AABB engineRepairBox() {
        return this.engineRepairBox;
    }

    @Nullable
    public AABB hornBox() {
        return this.hornBox;
    }

    @Nullable
    public AABB interiorHoodReleaseBox() {
        return this.interiorHoodReleaseBox;
    }

    public Vec3 engineAreaLocalOffset() {
        return this.engineAreaLocalOffset;
    }

    public Vec3 engineSmokeLocalPos() {
        return this.engineSmokeLocalPos;
    }

    @Nullable
    public HingedPanelSpec trunk() {
        return this.trunk;
    }

    public boolean hasTrunkPanel() {
        return this.trunk != null;
    }

    @Nullable
    public AABB trunkCavityBox() {
        return this.trunkCavityBox;
    }

    public boolean hasWindows() {
        return this.hasWindows;
    }

    public boolean hasRoofRack() {
        return this.hasRoofRack;
    }

    @Nullable
    public AABB roofRackBox() {
        return this.roofRackBox;
    }

    @Nullable
    public AABB steeringWheelBox() {
        return this.steeringWheelBox;
    }

    @Nullable
    public InteriorLightsSpec interiorLights() {
        return this.interiorLights;
    }

    public boolean hasInteriorLights() {
        return this.interiorLights != null;
    }

    @Nullable
    public AABB interiorCabinBox() {
        return this.interiorCabinBox;
    }

    public List<AABB> wheelBoxes() {
        return this.wheelBoxes;
    }

    public List<Vec3> wheelCenters() {
        return this.wheelCenters;
    }

    public boolean softSuspension() {
        return this.softSuspension;
    }

    public boolean customStandardWheels() {
        return this.customStandardWheels;
    }

    public static Builder builder(String chatPrefix, double bodyScale, double wheelOffset) {
        return new Builder(chatPrefix, bodyScale, wheelOffset);
    }

    public static final class Builder {
        private final String chatPrefix;
        private final double bodyScale;
        private final double wheelOffset;
        private float autoCloseSpeedThreshold = 15.0f;
        private float windowDownMaxUnits = 7.03f;
        private final ArrayList<DoorSpec> doors = new ArrayList(4);
        private HingedPanelSpec hood;
        private AABB engineRepairBox;
        private AABB hornBox;
        private AABB interiorHoodReleaseBox;
        private Vec3 engineAreaLocalOffset = new Vec3(0.0, 0.85, 1.35);
        private Vec3 engineSmokeLocalPos = new Vec3(0.5, 0.44, -2.0);
        private HingedPanelSpec trunk;
        private AABB trunkCavityBox;
        private boolean hasWindows = true;
        private boolean hasRoofRack = false;
        private AABB roofRackBox;
        private AABB steeringWheelBox;
        private InteriorLightsSpec interiorLights;
        private AABB interiorCabinBox;
        private final ArrayList<AABB> wheelBoxes = new ArrayList(4);
        private final ArrayList<Vec3> wheelCenters = new ArrayList(4);
        private boolean softSuspension = true;
        private boolean customStandardWheels = true;

        private Builder(String chatPrefix, double bodyScale, double wheelOffset) {
            this.chatPrefix = chatPrefix;
            this.bodyScale = bodyScale;
            this.wheelOffset = wheelOffset;
        }

        public AABB geoBox(double x0, double y0, double z0, double x1, double y1, double z1) {
            return ArticulatedVehicleSpec.geoBox(this.bodyScale, this.wheelOffset, x0, y0, z0, x1, y1, z1);
        }

        public Builder autoCloseSpeedThreshold(float threshold) {
            this.autoCloseSpeedThreshold = threshold;
            return this;
        }

        public Builder windowDownMaxUnits(float units) {
            this.windowDownMaxUnits = units;
            return this;
        }

        public Builder addDoor(DoorSpec door) {
            this.doors.add(door);
            return this;
        }

        public Builder hood(HingedPanelSpec hood, AABB engineRepairBox, @Nullable AABB hornBox, @Nullable AABB interiorHoodReleaseBox, Vec3 engineAreaLocalOffset, Vec3 engineSmokeLocalPos) {
            this.hood = hood;
            this.engineRepairBox = engineRepairBox;
            this.hornBox = hornBox;
            this.interiorHoodReleaseBox = interiorHoodReleaseBox;
            this.engineAreaLocalOffset = engineAreaLocalOffset;
            this.engineSmokeLocalPos = engineSmokeLocalPos;
            return this;
        }

        public Builder trunk(HingedPanelSpec trunk, AABB trunkCavityBox) {
            this.trunk = trunk;
            this.trunkCavityBox = trunkCavityBox;
            return this;
        }

        public Builder hasWindows(boolean hasWindows) {
            this.hasWindows = hasWindows;
            return this;
        }

        public Builder roofRack(@Nullable AABB roofRackBox) {
            this.hasRoofRack = roofRackBox != null;
            this.roofRackBox = roofRackBox;
            return this;
        }

        public Builder steeringWheelBox(@Nullable AABB steeringWheelBox) {
            this.steeringWheelBox = steeringWheelBox;
            return this;
        }

        public Builder interiorLights(@Nullable InteriorLightsSpec interiorLights) {
            this.interiorLights = interiorLights;
            return this;
        }

        public Builder interiorCabinBox(@Nullable AABB interiorCabinBox) {
            this.interiorCabinBox = interiorCabinBox;
            return this;
        }

        public Builder wheelZone(Vec3 center, AABB box) {
            this.wheelCenters.add(center);
            this.wheelBoxes.add(box);
            return this;
        }

        public Builder softSuspension(boolean softSuspension) {
            this.softSuspension = softSuspension;
            return this;
        }

        public Builder customStandardWheels(boolean customStandardWheels) {
            this.customStandardWheels = customStandardWheels;
            return this;
        }

        public ArticulatedVehicleSpec build() {
            return new ArticulatedVehicleSpec(this);
        }
    }

    public record HingedPanelSpec(float hingeYGeo, float hingeZGeo, float maxOpenDeg, boolean positivePitchToOpen, AABB panelBox) {
    }

    public record InteriorLightsSpec(AABB turnLeftBox, AABB hazardBox, AABB turnRightBox, AABB headlightsBox, AABB highBeamBox) {
    }

    public record DoorSpec(int doorIndex, int seatIndex, boolean leftSide, float hingeXGeo, float hingeZGeo, float maxOpenDeg, double sillXGeo, double sillYGeo, AABB doorBox, AABB innerHandleBox, @Nullable AABB windowControlBox, List<AABB> seatBoxes) {
        public DoorSpec {
            seatBoxes = List.copyOf(seatBoxes);
        }
    }
}
