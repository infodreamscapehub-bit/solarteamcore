package ro.solarstudios.flowcity.fvehicle.entity;

import ro.solarstudios.flowcity.fvehicle.common.Seat;
import ro.solarstudios.flowcity.fvehicle.common.VehicleRegistry;
import ro.solarstudios.flowcity.fvehicle.common.entity.PartPosition;
import ro.solarstudios.flowcity.fvehicle.datagen.VehiclePropertiesProvider;
import ro.solarstudios.flowcity.fvehicle.debug.LiveVehicleDebug;
import ro.solarstudios.flowcity.fvehicle.eVehicle;
import ro.solarstudios.flowcity.fvehicle.entity.EngineType;
import ro.solarstudios.flowcity.fvehicle.entity.IEngineType;
import ro.solarstudios.flowcity.fvehicle.entity.Wheel;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.VehicleEntity;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonSerializationContext;
import com.google.gson.JsonSerializer;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.forgespi.locating.IModFile;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class VehicleProperties {
    private static final double WHEEL_RADIUS = 8.0;
    private static final DecimalFormat FORMAT;
    private static final Gson GSON;
    private static final Map<ResourceLocation, VehicleProperties> ID_TO_PROPERTIES;
    private final float axleOffset;
    private final float wheelOffset;
    private final Vec3 heldOffset;
    private final Vec3 towBarPosition;
    private final Vec3 trailerOffset;
    private final boolean canChangeWheels;
    private final boolean canAttachSpoiler;
    private final List<Wheel> wheels;
    private final PartPosition bodyPosition;
    private final PartPosition enginePosition;
    private final PartPosition fuelPortPosition;
    private final PartPosition keyPortPosition;
    private final PartPosition keyPosition;
    private final PartPosition displayPosition;
    private final PartPosition steeringWheelPosition;
    private final PartPosition spoilerPosition;
    private final PartPosition trunkPosition;
    private final Vec3 frontAxelVec;
    private final Vec3 rearAxelVec;
    private final List<Seat> seats;
    private final IEngineType engineType;
    private final boolean colored;
    private final int factoryColor;
    private final String geoPath;
    private final float cameraDistance;
    private final float cameraYOffset;
    private final float riderScale;

    private VehicleProperties(float axleOffset, float wheelOffset, Vec3 heldOffset, Vec3 towBarPosition, Vec3 trailerOffset, boolean canChangeWheels, boolean canAttachSpoiler, List<Wheel> wheels, PartPosition bodyPosition, PartPosition enginePosition, PartPosition fuelPortPosition, PartPosition keyPortPosition, PartPosition keyPosition, PartPosition displayPosition, PartPosition steeringWheelPosition, PartPosition spoilerPosition, PartPosition trunkPosition, Vec3 frontAxelVec, Vec3 rearAxelVec, List<Seat> seats, IEngineType engineType, boolean colored, int factoryColor, String geoPath, float cameraDistance, float cameraYOffset, float riderScale) {
        this.axleOffset = axleOffset;
        this.wheelOffset = wheelOffset;
        this.heldOffset = heldOffset;
        this.towBarPosition = towBarPosition;
        this.trailerOffset = trailerOffset;
        this.canChangeWheels = canChangeWheels;
        this.canAttachSpoiler = canAttachSpoiler;
        this.wheels = wheels;
        this.bodyPosition = bodyPosition;
        this.enginePosition = enginePosition;
        this.fuelPortPosition = fuelPortPosition;
        this.keyPortPosition = keyPortPosition;
        this.keyPosition = keyPosition;
        this.displayPosition = displayPosition;
        this.steeringWheelPosition = steeringWheelPosition;
        this.spoilerPosition = spoilerPosition;
        this.trunkPosition = trunkPosition;
        this.frontAxelVec = frontAxelVec;
        this.rearAxelVec = rearAxelVec;
        this.seats = seats;
        this.engineType = engineType;
        this.colored = colored;
        this.factoryColor = factoryColor;
        this.geoPath = geoPath;
        this.cameraDistance = cameraDistance;
        this.cameraYOffset = cameraYOffset;
        this.riderScale = riderScale > 0.0f ? riderScale : 1.0f;
    }

    public float getAxleOffset() {
        return this.axleOffset;
    }

    public float getWheelOffset() {
        return this.wheelOffset;
    }

    public Vec3 getHeldOffset() {
        return this.heldOffset;
    }

    public Vec3 getTowBarPosition() {
        return this.towBarPosition;
    }

    public Vec3 getTrailerOffset() {
        return this.trailerOffset;
    }

    public List<Wheel> getWheels() {
        return this.wheels;
    }

    @Nullable
    public Wheel getFirstFrontWheel() {
        return this.wheels.stream().filter(wheel -> wheel.getPosition() == Wheel.Position.FRONT).findFirst().orElse(null);
    }

    @Nullable
    public Wheel getFirstRearWheel() {
        return this.wheels.stream().filter(wheel -> wheel.getPosition() == Wheel.Position.REAR).findFirst().orElse(null);
    }

    public PartPosition getBodyPosition() {
        return this.bodyPosition;
    }

    public PartPosition getEnginePosition() {
        return this.enginePosition;
    }

    public PartPosition getFuelPortPosition() {
        return this.fuelPortPosition;
    }

    public PartPosition getKeyPortPosition() {
        return this.keyPortPosition;
    }

    public PartPosition getKeyPosition() {
        return this.keyPosition;
    }

    public PartPosition getDisplayPosition() {
        return this.displayPosition;
    }

    public PartPosition getSteeringWheelPosition() {
        return this.steeringWheelPosition;
    }

    @Nullable
    public PartPosition getSpoilerPosition() {
        return this.spoilerPosition;
    }

    @Nullable
    public PartPosition getTrunkPosition() {
        return this.trunkPosition;
    }

    @Nullable
    public Vec3 getFrontAxelVec() {
        return this.frontAxelVec;
    }

    @Nullable
    public Vec3 getRearAxelVec() {
        return this.rearAxelVec;
    }

    public List<Seat> getSeats() {
        return this.seats;
    }

    public IEngineType getEngineType() {
        return this.engineType;
    }

    public boolean canChangeWheels() {
        return this.canChangeWheels;
    }

    public boolean canAttachSpoiler() {
        return this.canAttachSpoiler;
    }

    public int getFactoryColor() {
        return this.factoryColor;
    }

    public boolean isColored() {
        return this.colored;
    }

    public String getGeoPath() {
        return this.geoPath;
    }

    public float getCameraDistance() {
        return this.cameraDistance;
    }

    public float getCameraYOffset() {
        return this.cameraYOffset;
    }

    public float getRiderScale() {
        return this.riderScale > 0.0f ? this.riderScale : 1.0f;
    }

    public static void loadProperties() {
        Iterator<RegistryObject<EntityType<? extends VehicleEntity>>> iterator = VehicleRegistry.getRegisteredVehicleTypes().iterator();
        while (iterator.hasNext()) {
            RegistryObject<EntityType<? extends VehicleEntity>> entityType = iterator.next();
            ID_TO_PROPERTIES.computeIfAbsent(ForgeRegistries.ENTITY_TYPES.getKey(((EntityType)entityType.get())), VehicleProperties::loadProperties);
        }
        return;
    }

    private static VehicleProperties loadProperties(ResourceLocation id) {
        if (id == null) {
            return null;
        }
        VehicleProperties inCodeDefault = VehiclePropertiesProvider.getInCodeDefault(id);
        if (inCodeDefault != null) {
            return inCodeDefault;
        }
        IModFile modFile = ModList.get().getModFileById("flowcitycore").getFile();
        Path path = modFile.findResource(new String[]{"assets", id.getNamespace(), "vehicles", id.getPath() + ".json"});
        if (Files.exists(path, new LinkOption[0])) {
            try (InputStream is = Files.newInputStream(path, new OpenOption[0]);){
                VehicleProperties vehicleProperties = (VehicleProperties)GSON.fromJson((Reader)new InputStreamReader(is, StandardCharsets.UTF_8), VehicleProperties.class);
                return vehicleProperties;
            }
            catch (JsonParseException | IOException e) {
                eVehicle.LOGGER.error("Couldn't load vehicles properties from JSON for: " + String.valueOf(id), e);
            }
        }
        eVehicle.LOGGER.error("Missing vehicle properties (neither in-code nor JSON found) for: " + String.valueOf(id));
        return null;
    }

    public static VehicleProperties get(EntityType<?> entityType) {
        VehicleProperties override;
        if (LiveVehicleDebug.ENABLED && (override = LiveVehicleDebug.getOverride(entityType)) != null) {
            return override;
        }
        return VehicleProperties.get(ForgeRegistries.ENTITY_TYPES.getKey(entityType));
    }

    public static VehicleProperties get(ResourceLocation id) {
        VehicleProperties properties = ID_TO_PROPERTIES.get(id);
        if (properties == null) {
            throw new IllegalArgumentException("No vehicle properties registered for " + String.valueOf(id));
        }
        return properties;
    }

    public static boolean has(ResourceLocation id) {
        EntityType type;
        if (id == null) {
            return false;
        }
        if (LiveVehicleDebug.ENABLED && (type = (EntityType)ForgeRegistries.ENTITY_TYPES.getValue(id)) != null && LiveVehicleDebug.getOverride(type) != null) {
            return true;
        }
        return ID_TO_PROPERTIES.containsKey(id);
    }

    public static boolean has(EntityType<?> entityType) {
        if (entityType == null) {
            return false;
        }
        return VehicleProperties.has(ForgeRegistries.ENTITY_TYPES.getKey(entityType));
    }

    public static VehicleProperties getOrNull(ResourceLocation id) {
        VehicleProperties override;
        EntityType type;
        if (id == null) {
            return null;
        }
        if (LiveVehicleDebug.ENABLED && (type = (EntityType)ForgeRegistries.ENTITY_TYPES.getValue(id)) != null && (override = LiveVehicleDebug.getOverride(type)) != null) {
            return override;
        }
        return ID_TO_PROPERTIES.get(id);
    }

    public static VehicleProperties getOrNull(EntityType<?> entityType) {
        if (entityType == null) {
            return null;
        }
        return VehicleProperties.getOrNull(ForgeRegistries.ENTITY_TYPES.getKey(entityType));
    }

    public String getAsJavaCode() {
        StringBuilder sb = new StringBuilder();
        sb.append(".builder()\n");
        sb.append(String.format("    .setAxleOffset(%.3fF)\n", Float.valueOf(this.axleOffset)));
        if (this.bodyPosition != null) {
            sb.append(String.format("    .setBodyPosition(PartPosition.create(%.3f, %.3f, %.3f, %.3f, %.3f, %.3f, %.3f))\n", this.bodyPosition.getX(), this.bodyPosition.getY(), this.bodyPosition.getZ(), this.bodyPosition.getRotX(), this.bodyPosition.getRotY(), this.bodyPosition.getRotZ(), this.bodyPosition.getScale()));
        }
        if (this.enginePosition != null) {
            sb.append(String.format("    .setEnginePosition(PartPosition.create(%.3f, %.3f, %.3f, %.3f, %.3f, %.3f, %.3f))\n", this.enginePosition.getX(), this.enginePosition.getY(), this.enginePosition.getZ(), this.enginePosition.getRotX(), this.enginePosition.getRotY(), this.enginePosition.getRotZ(), this.enginePosition.getScale()));
        }
        if (this.fuelPortPosition != null) {
            sb.append(String.format("    .setFuelPortPosition(PartPosition.create(%.3f, %.3f, %.3f, %.3f, %.3f, %.3f, %.3f))\n", this.fuelPortPosition.getX(), this.fuelPortPosition.getY(), this.fuelPortPosition.getZ(), this.fuelPortPosition.getRotX(), this.fuelPortPosition.getRotY(), this.fuelPortPosition.getRotZ(), this.fuelPortPosition.getScale()));
        }
        if (this.keyPortPosition != null) {
            sb.append(String.format("    .setKeyPortPosition(PartPosition.create(%.3f, %.3f, %.3f, %.3f, %.3f, %.3f, %.3f))\n", this.keyPortPosition.getX(), this.keyPortPosition.getY(), this.keyPortPosition.getZ(), this.keyPortPosition.getRotX(), this.keyPortPosition.getRotY(), this.keyPortPosition.getRotZ(), this.keyPortPosition.getScale()));
        }
        if (this.keyPosition != null) {
            sb.append(String.format("    .setKeyPosition(PartPosition.create(%.3f, %.3f, %.3f, %.3f, %.3f, %.3f, %.3f))\n", this.keyPosition.getX(), this.keyPosition.getY(), this.keyPosition.getZ(), this.keyPosition.getRotX(), this.keyPosition.getRotY(), this.keyPosition.getRotZ(), this.keyPosition.getScale()));
        }
        if (this.steeringWheelPosition != null) {
            sb.append(String.format("    .setSteeringWheelPosition(PartPosition.create(%.3f, %.3f, %.3f, %.3f, %.3f, %.3f, %.3f))\n", this.steeringWheelPosition.getX(), this.steeringWheelPosition.getY(), this.steeringWheelPosition.getZ(), this.steeringWheelPosition.getRotX(), this.steeringWheelPosition.getRotY(), this.steeringWheelPosition.getRotZ(), this.steeringWheelPosition.getScale()));
        }
        if (this.spoilerPosition != null) {
            sb.append(String.format("    .setSpoilerPosition(PartPosition.create(%.3f, %.3f, %.3f, %.3f, %.3f, %.3f, %.3f))\n", this.spoilerPosition.getX(), this.spoilerPosition.getY(), this.spoilerPosition.getZ(), this.spoilerPosition.getRotX(), this.spoilerPosition.getRotY(), this.spoilerPosition.getRotZ(), this.spoilerPosition.getScale()));
        }
        if (this.trunkPosition != null) {
            sb.append(String.format("    .setTrunkPosition(PartPosition.create(%.3f, %.3f, %.3f, %.3f, %.3f, %.3f, %.3f))\n", this.trunkPosition.getX(), this.trunkPosition.getY(), this.trunkPosition.getZ(), this.trunkPosition.getRotX(), this.trunkPosition.getRotY(), this.trunkPosition.getRotZ(), this.trunkPosition.getScale()));
        }
        for (Wheel w : this.wheels) {
            sb.append("    .addWheel(Wheel.builder()\n");
            sb.append(String.format("        .setSide(Wheel.Side.%s)\n", w.getSide().name()));
            sb.append(String.format("        .setPosition(Wheel.Position.%s)\n", w.getPosition().name()));
            sb.append(String.format("        .setOffset(%.3f, %.3f, %.3f)\n", Float.valueOf(w.getOffsetX()), Float.valueOf(w.getOffsetY()), Float.valueOf(w.getOffsetZ())));
            sb.append(String.format("        .setScale(%.3f, %.3f, %.3f)\n", Float.valueOf(w.getScaleX()), Float.valueOf(w.getScaleY()), Float.valueOf(w.getScaleZ())));
            if (w.isAutoScale()) {
                sb.append("        .setAutoScale(true)\n");
            }
            if (w.shouldSpawnParticles()) {
                sb.append("        .setParticles(true)\n");
            }
            if (!w.shouldRender()) {
                sb.append("        .setRender(false)\n");
            }
            sb.append("    )\n");
        }
        for (Seat s : this.seats) {
            sb.append(String.format("    .addSeat(Seat.of(%.3f, %.3f, %.3f, %b, %.3fF))\n", s.getPosition().x, s.getPosition().y, s.getPosition().z, s.isDriverSeat(), Float.valueOf(s.getYawOffset())));
        }
        sb.append(String.format("    .setEngineType(EngineType.%s)\n", this.engineType.getId().getPath().toUpperCase()));
        if (this.factoryColor != VehicleEntity.DYE_TO_COLOR[0]) {
            sb.append("    .setFactoryColor(").append(this.factoryColor).append(")\n");
        }
        if (this.colored) {
            sb.append("    .setColored(true)\n");
        }
        if (this.canAttachSpoiler) {
            sb.append("    .setCanAttachSpoiler(true)\n");
        }
        if (!this.geoPath.isEmpty()) {
            sb.append(String.format("    .setGeoPath(\"%s\")\n", this.geoPath));
        }
        if (this.towBarPosition != null && !this.towBarPosition.equals(Vec3.ZERO)) {
            sb.append(String.format(Locale.ROOT, "    .setTowBarPosition(%.3f, %.3f, %.3f)\n", this.towBarPosition.x, this.towBarPosition.y, this.towBarPosition.z));
        }
        if (this.cameraDistance != 0.0f) {
            sb.append(String.format("    .setCameraDistance(%.3fF)\n", Float.valueOf(this.cameraDistance)));
        }
        if (this.cameraYOffset != 0.0f) {
            sb.append(String.format("    .setCameraYOffset(%.3fF)\n", Float.valueOf(this.cameraYOffset)));
        }
        if (this.riderScale > 0.0f && this.riderScale != 1.0f) {
            sb.append(String.format("    .setRiderScale(%.3fF)\n", Float.valueOf(this.riderScale)));
        }
        return sb.toString();
    }

    public static void reloadAllProperties() {
        Iterator<RegistryObject<EntityType<? extends VehicleEntity>>> iterator = VehicleRegistry.getRegisteredVehicleTypes().iterator();
        while (iterator.hasNext()) {
            RegistryObject<EntityType<? extends VehicleEntity>> entityType = iterator.next();
            ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey(((EntityType)entityType.get()));
            ID_TO_PROPERTIES.put(id, VehicleProperties.loadProperties(id));
        }
        return;
    }

    public static Builder builder() {
        return new Builder();
    }

    static {
        GSON = new GsonBuilder().registerTypeAdapter(VehicleProperties.class, new Serializer()).create();
        ID_TO_PROPERTIES = new HashMap<ResourceLocation, VehicleProperties>();
        DecimalFormatSymbols s = new DecimalFormatSymbols();
        s.setDecimalSeparator('.');
        FORMAT = new DecimalFormat("#.###", s);
    }

    public static class Builder {
        private float axleOffset;
        private float wheelOffset;
        private Vec3 heldOffset = Vec3.ZERO;
        private Vec3 towBarPosition = Vec3.ZERO;
        private Vec3 trailerOffset = Vec3.ZERO;
        private boolean canChangeWheels = false;
        private boolean canAttachSpoiler = false;
        private List<Wheel> wheels = new ArrayList<Wheel>();
        private PartPosition bodyPosition = PartPosition.DEFAULT;
        private PartPosition enginePosition;
        private PartPosition fuelPortPosition;
        private PartPosition keyPortPosition;
        private PartPosition keyPosition;
        private PartPosition displayPosition = PartPosition.DEFAULT;
        private PartPosition steeringWheelPosition;
        private PartPosition spoilerPosition;
        private PartPosition trunkPosition;
        private Vec3 frontAxelVec;
        private Vec3 rearAxelVec;
        private List<Seat> seats = new ArrayList<Seat>();
        private IEngineType engineType = EngineType.NONE;
        private boolean colored;
        private int factoryColor = VehicleEntity.DYE_TO_COLOR[0];
        private String geoPath = "";
        private float cameraDistance;
        private float cameraYOffset;
        private float riderScale = 1.0f;

        public Builder setRiderScale(float riderScale) {
            this.riderScale = riderScale;
            return this;
        }

        public Builder setAxleOffset(float axleOffset) {
            this.axleOffset = axleOffset;
            return this;
        }

        public Builder setHeldOffset(double x, double y, double z) {
            this.heldOffset = new Vec3(x, y, z);
            return this;
        }

        public Builder setHeldOffset(Vec3 vec) {
            this.heldOffset = vec;
            return this;
        }

        public Builder setTowBarPosition(double x, double y, double z) {
            this.towBarPosition = new Vec3(x, y, z);
            return this;
        }

        public Builder setTowBarPosition(Vec3 vec) {
            this.towBarPosition = vec;
            return this;
        }

        public Builder setTrailerOffset(double x, double y, double z) {
            this.trailerOffset = new Vec3(x, y, z);
            return this;
        }

        public Builder setTrailerOffset(Vec3 vec) {
            this.trailerOffset = vec;
            return this;
        }

        public Builder setCanChangeWheels(boolean canChangeWheels) {
            this.canChangeWheels = canChangeWheels;
            return this;
        }

        public Builder setCanAttachSpoiler(boolean canAttachSpoiler) {
            this.canAttachSpoiler = canAttachSpoiler;
            return this;
        }

        public Builder addWheel(Wheel.Builder builder) {
            this.wheels.add(builder.build());
            return this;
        }

        public Builder setBodyPosition(PartPosition bodyPosition) {
            this.bodyPosition = bodyPosition;
            return this;
        }

        public Builder setEnginePosition(PartPosition enginePosition) {
            this.enginePosition = enginePosition;
            return this;
        }

        public Builder setFuelPortPosition(PartPosition fuelPortPosition) {
            this.fuelPortPosition = fuelPortPosition;
            return this;
        }

        public Builder setKeyPortPosition(PartPosition keyPortPosition) {
            this.keyPortPosition = keyPortPosition;
            return this;
        }

        public Builder setKeyPosition(PartPosition keyPosition) {
            this.keyPosition = keyPosition;
            return this;
        }

        public Builder setDisplayPosition(PartPosition displayPosition) {
            this.displayPosition = displayPosition;
            return this;
        }

        public Builder setSteeringWheelPosition(PartPosition steeringWheelPosition) {
            this.steeringWheelPosition = steeringWheelPosition;
            return this;
        }

        public Builder setSpoilerPosition(PartPosition spoilerPosition) {
            this.spoilerPosition = spoilerPosition;
            return this;
        }

        public Builder setTrunkPosition(PartPosition trunkPosition) {
            this.trunkPosition = trunkPosition;
            return this;
        }

        public Builder setFrontAxleOffset(double offset) {
            this.frontAxelVec = new Vec3(0.0, 0.0, offset);
            return this;
        }

        public Builder setRearAxleOffset(double offset) {
            this.rearAxelVec = new Vec3(0.0, 0.0, offset);
            return this;
        }

        public Builder addSeat(Seat seat) {
            this.seats.add(seat);
            return this;
        }

        public Builder setEngineType(IEngineType engineType) {
            this.engineType = engineType;
            return this;
        }

        public Builder setFactoryColor(int rgb) {
            this.factoryColor = rgb & 0xFFFFFF;
            return this;
        }

        public Builder setColored(boolean colored) {
            this.colored = colored;
            return this;
        }

        public Builder setGeoPath(String geoPath) {
            this.geoPath = geoPath;
            return this;
        }

        public Builder setCameraDistance(float cameraDistance) {
            this.cameraDistance = cameraDistance;
            return this;
        }

        public Builder setCameraYOffset(float cameraYOffset) {
            this.cameraYOffset = cameraYOffset;
            return this;
        }

        public VehicleProperties build(boolean scaleWheels) {
            this.validate();
            this.calculateWheelOffset();
            List<Wheel> wheels = scaleWheels ? this.generateScaledWheels() : this.wheels;
            return new VehicleProperties(this.axleOffset, this.wheelOffset, this.heldOffset, this.towBarPosition, this.trailerOffset, this.canChangeWheels, this.canAttachSpoiler, wheels, this.bodyPosition, this.enginePosition, this.fuelPortPosition, this.keyPortPosition, this.keyPosition, this.displayPosition, this.steeringWheelPosition, this.spoilerPosition, this.trunkPosition, this.frontAxelVec, this.rearAxelVec, this.seats, this.engineType, this.colored, this.factoryColor, this.geoPath, this.cameraDistance, this.cameraYOffset, this.riderScale);
        }

        private void validate() {
            if (this.seats.stream().filter(Seat::isDriverSeat).count() > 1L) {
                throw new RuntimeException("Unable to build vehicles properties. The maximum amount of drivers seats is one but tried to add more.");
            }
        }

        private List<Wheel> generateScaledWheels() {
            List<Wheel> copy = this.wheels.stream().map(Wheel::copy).collect(Collectors.toList());
            copy.stream().filter(Wheel::isAutoScale).forEach(wheel -> {
                double scale = (double)((this.wheelOffset + wheel.getOffsetY()) * 2.0f) / 8.0;
                wheel.updateScale(scale);
            });
            return copy;
        }

        private void calculateWheelOffset() {
            this.wheels.stream().filter(wheel -> !wheel.isAutoScale()).max((w1, w2) -> (int)(this.getLowestSittingPosition((Wheel)w1) - this.getLowestSittingPosition((Wheel)w2))).ifPresent(wheel -> {
                this.wheelOffset = this.getLowestSittingPosition((Wheel)wheel);
            });
        }

        private float getLowestSittingPosition(Wheel wheel) {
            double radius = 8.0 * (double)wheel.getScaleY();
            double lowestPosition = radius / 2.0;
            return (float)(lowestPosition -= (double)wheel.getOffsetY());
        }
    }

    public static class Serializer
    implements JsonDeserializer<VehicleProperties>,
    JsonSerializer<VehicleProperties> {
        public JsonElement serialize(VehicleProperties src, Type typeOfSrc, JsonSerializationContext context) {
            JsonObject object = new JsonObject();
            JsonObject general = new JsonObject();
            if (src.engineType != EngineType.NONE) {
                general.addProperty("engineType", src.engineType.getId().toString());
            }
            if (src.factoryColor != VehicleEntity.DYE_TO_COLOR[0]) {
                general.addProperty("factoryColor", (Number)src.factoryColor);
            }
            if (src.colored) {
                general.addProperty("canBeColored", Boolean.valueOf(true));
            }
            if (src.canChangeWheels) {
                general.addProperty("canChangeWheels", Boolean.valueOf(true));
            }
            if (src.canAttachSpoiler) {
                general.addProperty("canAttachSpoiler", Boolean.valueOf(true));
            }
            if (!src.geoPath.isEmpty()) {
                general.addProperty("geoPath", src.geoPath);
            }
            if (src.cameraDistance != 0.0f) {
                general.addProperty("cameraDistance", (Number)Float.valueOf(src.cameraDistance));
            }
            if (src.cameraYOffset != 0.0f) {
                general.addProperty("cameraYOffset", (Number)Float.valueOf(src.cameraYOffset));
            }
            if (src.riderScale > 0.0f && src.riderScale != 1.0f) {
                general.addProperty("riderScale", (Number)Float.valueOf(src.riderScale));
            }
            if (general.size() > 0) {
                object.add("general", (JsonElement)general);
            }
            JsonObject axles = new JsonObject();
            if (src.axleOffset != 0.0f) {
                axles.addProperty("offsetToGround", (Number)Float.valueOf(src.axleOffset));
            }
            if (src.frontAxelVec != null) {
                axles.addProperty("lengthToFront", (Number)src.frontAxelVec.z);
            }
            if (src.rearAxelVec != null) {
                axles.addProperty("lengthToRear", (Number)src.rearAxelVec.z);
            }
            if (axles.size() > 0) {
                object.add("axles", (JsonElement)axles);
            }
            JsonObject display = new JsonObject();
            this.addVec3Property(display, "held", src.heldOffset);
            this.addVec3Property(display, "trailer", src.trailerOffset);
            this.addPartPositionProperty(display, "gui", src.displayPosition);
            if (display.size() > 0) {
                object.add("display", (JsonElement)display);
            }
            JsonObject position = new JsonObject();
            this.addPartPositionProperty(position, "body", src.bodyPosition);
            this.addPartPositionProperty(position, "engine", src.enginePosition);
            this.addPartPositionProperty(position, "fuelPort", src.fuelPortPosition);
            this.addPartPositionProperty(position, "keyPort", src.keyPortPosition);
            this.addPartPositionProperty(position, "key", src.keyPosition);
            this.addPartPositionProperty(position, "steeringWheel", src.steeringWheelPosition);
            this.addPartPositionProperty(position, "spoiler", src.spoilerPosition);
            this.addPartPositionProperty(position, "trunk", src.trunkPosition);
            this.addVec3Property(position, "towBar", src.towBarPosition);
            if (position.size() > 0) {
                object.add("position", (JsonElement)position);
            }
            this.writeWheels(src, object);
            this.writeSeats(src, object);
            return object;
        }

        public VehicleProperties deserialize(JsonElement element, Type type, JsonDeserializationContext context) throws JsonParseException {
            JsonObject object = GsonHelper.convertToJsonObject((JsonElement)element, (String)"vehicle property");
            Builder builder = VehicleProperties.builder();
            JsonObject general = GsonHelper.getAsJsonObject((JsonObject)object, (String)"general", (JsonObject)new JsonObject());
            builder.setEngineType(this.getAsEngineType(general, "engineType", EngineType.NONE));
            builder.setFactoryColor(GsonHelper.getAsInt((JsonObject)general, (String)"factoryColor", (int)VehicleEntity.DYE_TO_COLOR[0]));
            builder.setColored(GsonHelper.getAsBoolean((JsonObject)general, (String)"canBeColored", (boolean)false));
            builder.setCanChangeWheels(GsonHelper.getAsBoolean((JsonObject)general, (String)"canChangeWheels", (boolean)false));
            builder.setCanAttachSpoiler(GsonHelper.getAsBoolean((JsonObject)general, (String)"canAttachSpoiler", (boolean)false));
            builder.setGeoPath(GsonHelper.getAsString((JsonObject)general, (String)"geoPath", (String)""));
            builder.setCameraDistance(GsonHelper.getAsFloat((JsonObject)general, (String)"cameraDistance", (float)0.0f));
            builder.setCameraYOffset(GsonHelper.getAsFloat((JsonObject)general, (String)"cameraYOffset", (float)0.0f));
            builder.setRiderScale(GsonHelper.getAsFloat((JsonObject)general, (String)"riderScale", (float)1.0f));
            JsonObject axles = GsonHelper.getAsJsonObject((JsonObject)object, (String)"axles", (JsonObject)new JsonObject());
            builder.setAxleOffset(GsonHelper.getAsFloat((JsonObject)axles, (String)"offsetToGround", (float)0.0f));
            if (axles.has("lengthToFront")) {
                builder.setFrontAxleOffset(GsonHelper.getAsFloat((JsonObject)axles, (String)"lengthToFront", (float)0.0f));
            }
            if (axles.has("lengthToRear")) {
                builder.setRearAxleOffset(GsonHelper.getAsFloat((JsonObject)axles, (String)"lengthToRear", (float)0.0f));
            }
            JsonObject display = GsonHelper.getAsJsonObject((JsonObject)object, (String)"display", (JsonObject)new JsonObject());
            builder.setHeldOffset(this.getAsVec3(display, "held", Vec3.ZERO));
            builder.setTrailerOffset(this.getAsVec3(display, "trailer", Vec3.ZERO));
            this.callIfNonNull(builder::setDisplayPosition, this.getAsPartPosition(display, "gui"));
            JsonObject positions = GsonHelper.getAsJsonObject((JsonObject)object, (String)"position", (JsonObject)new JsonObject());
            this.callIfNonNull(builder::setBodyPosition, this.getAsPartPosition(positions, "body"));
            this.callIfNonNull(builder::setEnginePosition, this.getAsPartPosition(positions, "engine"));
            this.callIfNonNull(builder::setFuelPortPosition, this.getAsPartPosition(positions, "fuelPort"));
            this.callIfNonNull(builder::setKeyPortPosition, this.getAsPartPosition(positions, "keyPort"));
            this.callIfNonNull(builder::setKeyPosition, this.getAsPartPosition(positions, "key"));
            this.callIfNonNull(builder::setSteeringWheelPosition, this.getAsPartPosition(positions, "steeringWheel"));
            this.callIfNonNull(builder::setSpoilerPosition, this.getAsPartPosition(positions, "spoiler"));
            this.callIfNonNull(builder::setTrunkPosition, this.getAsPartPosition(positions, "trunk"));
            builder.setTowBarPosition(this.getAsVec3(positions, "towBar", Vec3.ZERO));
            this.readWheels(builder, object);
            this.readSeats(builder, object);
            return builder.build(true);
        }

        private IEngineType getAsEngineType(JsonObject object, String memberName, IEngineType defaultValue) {
            String rawId = GsonHelper.getAsString((JsonObject)object, (String)memberName, (String)"");
            if (rawId.isEmpty()) {
                return defaultValue;
            }
            ResourceLocation id = new ResourceLocation(rawId);
            IEngineType type = VehicleRegistry.getEngineTypeFromId(id);
            return type != null ? type : defaultValue;
        }

        private Vec3 getAsVec3(JsonObject object, String memberName, Vec3 defaultValue) {
            if (!object.has(memberName)) {
                return defaultValue;
            }
            JsonArray jsonArray = GsonHelper.getAsJsonArray((JsonObject)object, (String)memberName);
            if (jsonArray.size() != 3) {
                throw new JsonParseException("Expected 3 " + memberName + " values, found: " + jsonArray.size());
            }
            double x = GsonHelper.convertToFloat((JsonElement)jsonArray.get(0), (String)(memberName + "[0]"));
            double y = GsonHelper.convertToFloat((JsonElement)jsonArray.get(1), (String)(memberName + "[1]"));
            double z = GsonHelper.convertToFloat((JsonElement)jsonArray.get(2), (String)(memberName + "[2]"));
            return new Vec3(x, y, z);
        }

        private void readWheels(Builder builder, JsonObject object) {
            if (object.has("wheels")) {
                JsonArray jsonArray = GsonHelper.getAsJsonArray((JsonObject)object, (String)"wheels");
                for (JsonElement element : jsonArray) {
                    JsonObject wheelObject = element.getAsJsonObject();
                    Vec3 offset = this.getAsVec3(wheelObject, "offset", Vec3.ZERO);
                    Vec3 scale = this.getAsVec3(wheelObject, "scale", Vec3.ZERO);
                    Wheel.Side side = this.getAsEnum(wheelObject, "side", Wheel.Side.class, Wheel.Side.NONE);
                    Wheel.Position position = this.getAsEnum(wheelObject, "position", Wheel.Position.class, Wheel.Position.NONE);
                    boolean autoScale = GsonHelper.getAsBoolean((JsonObject)wheelObject, (String)"autoScale", (boolean)false);
                    boolean particles = GsonHelper.getAsBoolean((JsonObject)wheelObject, (String)"particles", (boolean)false);
                    boolean render = GsonHelper.getAsBoolean((JsonObject)wheelObject, (String)"render", (boolean)true);
                    builder.addWheel(Wheel.builder().setSide(side).setPosition(position).setOffset(offset.x, offset.y, offset.z).setScale(scale.x, scale.y, scale.z).setAutoScale(autoScale).setParticles(particles).setRender(render));
                }
            }
        }

        private void writeWheels(VehicleProperties properties, JsonObject object) {
            if (properties.getWheels().size() > 0) {
                JsonArray wheels = new JsonArray();
                for (Wheel wheel : properties.getWheels()) {
                    JsonObject wheelObject = new JsonObject();
                    wheelObject.addProperty("side", wheel.getSide().name().toLowerCase(Locale.ENGLISH));
                    wheelObject.addProperty("position", wheel.getPosition().name().toLowerCase(Locale.ENGLISH));
                    this.addVec3Property(wheelObject, "offset", wheel.getOffset());
                    this.addVec3Property(wheelObject, "scale", wheel.getScale());
                    if (wheel.isAutoScale()) {
                        wheelObject.addProperty("autoScale", Boolean.valueOf(wheel.isAutoScale()));
                    }
                    if (wheel.shouldSpawnParticles()) {
                        wheelObject.addProperty("particles", Boolean.valueOf(wheel.shouldSpawnParticles()));
                    }
                    if (!wheel.shouldRender()) {
                        wheelObject.addProperty("render", Boolean.valueOf(wheel.shouldRender()));
                    }
                    wheels.add((JsonElement)wheelObject);
                }
                object.add("wheels", (JsonElement)wheels);
            }
        }

        private void readSeats(Builder builder, JsonObject object) {
            if (object.has("seats")) {
                JsonArray jsonArray = GsonHelper.getAsJsonArray((JsonObject)object, (String)"seats");
                for (JsonElement element : jsonArray) {
                    JsonObject seatObject = element.getAsJsonObject();
                    Vec3 position = this.getAsVec3(seatObject, "position", Vec3.ZERO);
                    boolean driver = GsonHelper.getAsBoolean((JsonObject)seatObject, (String)"driver", (boolean)false);
                    float yawOffset = GsonHelper.getAsFloat((JsonObject)seatObject, (String)"yawOffset", (float)0.0f);
                    builder.addSeat(new Seat(position, driver, yawOffset));
                }
            }
        }

        private void writeSeats(VehicleProperties properties, JsonObject object) {
            if (properties.getSeats().size() > 0) {
                JsonArray seats = new JsonArray();
                for (Seat seat : properties.getSeats()) {
                    JsonObject seatObject = new JsonObject();
                    this.addVec3Property(seatObject, "position", seat.getPosition());
                    if (seat.isDriverSeat()) {
                        seatObject.addProperty("driver", Boolean.valueOf(seat.isDriverSeat()));
                    }
                    if (seat.getYawOffset() != 0.0f) {
                        seatObject.addProperty("yawOffset", (Number)Float.valueOf(seat.getYawOffset()));
                    }
                    seats.add((JsonElement)seatObject);
                }
                object.add("seats", (JsonElement)seats);
            }
        }

        private <T extends Enum> T getAsEnum(JsonObject object, String memberName, Class<T> enumClass, T defaultValue) {
            if (object.has(memberName)) {
                String enumString = GsonHelper.getAsString((JsonObject)object, (String)memberName);
                return (T)Stream.of((Enum[])enumClass.getEnumConstants()).filter(side -> side.name().equalsIgnoreCase(enumString)).findFirst().orElse(defaultValue);
            }
            return defaultValue;
        }

        @Nullable
        private PartPosition getAsPartPosition(JsonObject object, String memberName) {
            if (object.has(memberName)) {
                JsonObject partPositionObject = object.getAsJsonObject(memberName);
                Vec3 translate = this.getAsVec3(partPositionObject, "translate", Vec3.ZERO);
                Vec3 rotation = this.getAsVec3(partPositionObject, "rotation", Vec3.ZERO);
                double scale = GsonHelper.getAsFloat((JsonObject)partPositionObject, (String)"scale", (float)1.0f);
                return new PartPosition(translate.x, translate.y, translate.z, rotation.x, rotation.y, rotation.z, scale);
            }
            return null;
        }

        private <T> void callIfNonNull(Consumer<T> consumer, @Nullable T value) {
            if (value != null) {
                consumer.accept(value);
            }
        }

        private void addVec3Property(JsonObject parent, String memberName, Vec3 vec) {
            if (vec != null && !vec.equals(Vec3.ZERO)) {
                JsonArray array = new JsonArray();
                array.add((Number)Double.parseDouble(FORMAT.format(vec.x)));
                array.add((Number)Double.parseDouble(FORMAT.format(vec.y)));
                array.add((Number)Double.parseDouble(FORMAT.format(vec.z)));
                parent.add(memberName, (JsonElement)array);
            }
        }

        private void addPartPositionProperty(JsonObject parent, String memberName, PartPosition position) {
            if (position != null && position != PartPosition.DEFAULT) {
                JsonObject partPositionObject = new JsonObject();
                this.addVec3Property(partPositionObject, "translate", position.getTranslate());
                this.addVec3Property(partPositionObject, "rotation", position.getRotation());
                if (position.getScale() != 1.0) {
                    partPositionObject.addProperty("scale", (Number)Double.parseDouble(FORMAT.format(position.getScale())));
                }
                if (partPositionObject.size() > 0) {
                    parent.add(memberName, (JsonElement)partPositionObject);
                }
            }
        }
    }
}
