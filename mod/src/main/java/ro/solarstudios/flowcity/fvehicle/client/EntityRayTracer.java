package ro.solarstudios.flowcity.fvehicle.client;

import ro.solarstudios.flowcity.fvehicle.Config;
import ro.solarstudios.flowcity.fvehicle.client.ClientHandler;
import ro.solarstudios.flowcity.fvehicle.client.RayTraceFunction;
import ro.solarstudios.flowcity.fvehicle.client.model.ISpecialModel;
import ro.solarstudios.flowcity.fvehicle.client.model.SpecialModels;
import ro.solarstudios.flowcity.fvehicle.client.render.AbstractVehicleRenderer;
import ro.solarstudios.flowcity.fvehicle.client.render.EntityVehicleRenderer;
import ro.solarstudios.flowcity.fvehicle.client.util.VehicleAssetHelper;
import ro.solarstudios.flowcity.fvehicle.common.entity.PartPosition;
import ro.solarstudios.flowcity.fvehicle.eVehicle;
import ro.solarstudios.flowcity.fvehicle.entity.EntityJack;
import ro.solarstudios.flowcity.fvehicle.entity.TireRepairKitEntity;
import ro.solarstudios.flowcity.fvehicle.entity.VehicleProperties;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.MotorcycleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.PoweredVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.VehicleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.WheeledVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.init.ModItems;
import ro.solarstudios.flowcity.fvehicle.item.MotorcycleStandSetItem;
import ro.solarstudios.flowcity.fvehicle.item.WheelItem;
import ro.solarstudios.flowcity.fvehicle.network.PacketHandler;
import ro.solarstudios.flowcity.fvehicle.network.message.MessageInteractKey;
import ro.solarstudios.flowcity.fvehicle.network.message.MessageOpenTrunk;
import ro.solarstudios.flowcity.fvehicle.network.message.MessagePickupVehicle;
import ro.solarstudios.flowcity.fvehicle.network.message.MessageTireRepairPlug;
import ro.solarstudios.flowcity.fvehicle.network.message.MessageTireRepairStart;
import ro.solarstudios.flowcity.fvehicle.network.message.MessageWheelService;
import ro.solarstudios.flowcity.fvehicle.util.GeoParserUtils;
import ro.solarstudios.flowcity.fvehicle.util.Vector3fAxis;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiFunction;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;
import org.apache.commons.lang3.tuple.ImmutablePair;
import org.apache.commons.lang3.tuple.Pair;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;

public class EntityRayTracer {
    public static final Map<EntityType<?>, IEntityRayTraceable> RAY_TRACE_HANDLERS = new HashMap();
    private static final IEntityRayTraceable DEFAULT_HANDLER = new IEntityRayTraceable(){};
    private static EntityRayTracer instance;
    private final Map<EntityType<?>, IRayTraceTransforms> entityRayTraceTransforms = new HashMap();
    private final Map<EntityType<?>, Map<RayTracePart, TriangleRayTraceList>> entityRayTraceTrianglesStatic = new HashMap();
    private final Map<EntityType<?>, Map<RayTracePart, TriangleRayTraceList>> entityRayTraceTriangles = new HashMap();
    private final Map<EntityType<?>, Pair<Float, Float>> entityCrateScalesAndOffsets = new HashMap();
    private final Pair<Float, Float> SCALE_AND_OFFSET_DEFAULT = new ImmutablePair(Float.valueOf(0.25f), Float.valueOf(0.0f));
    private RayTraceResultRotated continuousInteraction;
    private InteractionHand continuousInteractionInteractionHand;
    private int continuousInteractionTickCounter;
    private static final float[] TEMP_DYNAMIC_TRIANGLE;
    private static final Vector3f TEMP_DYNAMIC_VEC;

    public static void registerRayTraceHandler(EntityType<?> type, IEntityRayTraceable handler) {
        RAY_TRACE_HANDLERS.put(type, handler);
    }

    public static IEntityRayTraceable getRayTraceHandler(EntityType<?> type) {
        return RAY_TRACE_HANDLERS.getOrDefault(type, DEFAULT_HANDLER);
    }

    private EntityRayTracer() {
    }

    public static EntityRayTracer instance() {
        if (instance == null) {
            instance = new EntityRayTracer();
        }
        return instance;
    }

    public void clearDataForReregistration() {
        this.entityRayTraceTrianglesStatic.clear();
        this.entityRayTraceTriangles.clear();
        this.entityCrateScalesAndOffsets.clear();
    }

    @Nullable
    public RayTraceResultRotated getContinuousInteraction() {
        return this.continuousInteraction;
    }

    @Nullable
    public InteractionHand getContinuousInteractionInteractionHand() {
        return this.continuousInteractionInteractionHand;
    }

    public int getContinuousInteractionTickCounter() {
        return this.continuousInteractionTickCounter;
    }

    public synchronized <T extends VehicleEntity> void registerTransforms(EntityType<T> type, IRayTraceTransforms transforms) {
        this.entityRayTraceTransforms.putIfAbsent(type, transforms);
    }

    private static void createBodyTransforms(List<MatrixTransformation> transforms, EntityType<? extends VehicleEntity> entityType) {
        VehicleProperties properties = VehicleProperties.get(entityType);
        PartPosition bodyPosition = properties.getBodyPosition();
        transforms.add(MatrixTransformation.createRotation(Vector3fAxis.POSITIVE_X, (float)bodyPosition.getRotX()));
        transforms.add(MatrixTransformation.createRotation(Vector3fAxis.POSITIVE_Y, (float)bodyPosition.getRotY()));
        transforms.add(MatrixTransformation.createRotation(Vector3fAxis.POSITIVE_Z, (float)bodyPosition.getRotZ()));
        transforms.add(MatrixTransformation.createTranslation((float)bodyPosition.getX(), (float)bodyPosition.getY(), (float)bodyPosition.getZ()));
        transforms.add(MatrixTransformation.createScale((float)bodyPosition.getScale()));
        transforms.add(MatrixTransformation.createTranslation(0.0f, 0.5f, 0.0f));
        transforms.add(MatrixTransformation.createTranslation(0.0f, properties.getAxleOffset() * 0.0625f, 0.0f));
        transforms.add(MatrixTransformation.createTranslation(0.0f, properties.getWheelOffset() * 0.0625f, 0.0f));
    }

    public static void createPartTransforms(ISpecialModel model, PartPosition partPosition, HashMap<RayTracePart, List<MatrixTransformation>> parts, List<MatrixTransformation> transformsGlobal) {
        java.util.List transforms = Lists.newArrayList();
        transforms.addAll(transformsGlobal);
        transforms.add(MatrixTransformation.createTranslation((float)partPosition.getX() * 0.0625f, (float)partPosition.getY() * 0.0625f, (float)partPosition.getZ() * 0.0625f));
        transforms.add(MatrixTransformation.createTranslation(0.0f, -0.5f, 0.0f));
        transforms.add(MatrixTransformation.createScale((float)partPosition.getScale()));
        transforms.add(MatrixTransformation.createTranslation(0.0f, 0.5f, 0.0f));
        transforms.add(MatrixTransformation.createRotation(Vector3fAxis.POSITIVE_X, (float)partPosition.getRotX()));
        transforms.add(MatrixTransformation.createRotation(Vector3fAxis.POSITIVE_Y, (float)partPosition.getRotY()));
        transforms.add(MatrixTransformation.createRotation(Vector3fAxis.POSITIVE_Z, (float)partPosition.getRotZ()));
        EntityRayTracer.createTransformListForPart(model, parts, (List<MatrixTransformation>)transforms, new MatrixTransformation[0]);
    }

    public static void createPartTransforms(ISpecialModel model, PartPosition partPosition, HashMap<RayTracePart, List<MatrixTransformation>> parts, List<MatrixTransformation> transformsGlobal, RayTraceFunction function) {
        java.util.List transforms = Lists.newArrayList();
        transforms.addAll(transformsGlobal);
        transforms.add(MatrixTransformation.createTranslation((float)partPosition.getX() * 0.0625f, (float)partPosition.getY() * 0.0625f, (float)partPosition.getZ() * 0.0625f));
        transforms.add(MatrixTransformation.createTranslation(0.0f, -0.5f, 0.0f));
        transforms.add(MatrixTransformation.createScale((float)partPosition.getScale()));
        transforms.add(MatrixTransformation.createTranslation(0.0f, 0.5f, 0.0f));
        transforms.add(MatrixTransformation.createRotation(Vector3fAxis.POSITIVE_X, (float)partPosition.getRotX()));
        transforms.add(MatrixTransformation.createRotation(Vector3fAxis.POSITIVE_Y, (float)partPosition.getRotY()));
        transforms.add(MatrixTransformation.createRotation(Vector3fAxis.POSITIVE_Z, (float)partPosition.getRotZ()));
        EntityRayTracer.createTransformListForPart(model, parts, (List<MatrixTransformation>)transforms, function, new MatrixTransformation[0]);
    }

    public static void createPartTransforms(Item part, PartPosition partPosition, HashMap<RayTracePart, List<MatrixTransformation>> parts, List<MatrixTransformation> transformsGlobal, RayTraceFunction function) {
        java.util.List transforms = Lists.newArrayList();
        transforms.addAll(transformsGlobal);
        transforms.add(MatrixTransformation.createTranslation((float)partPosition.getX() * 0.0625f, (float)partPosition.getY() * 0.0625f, (float)partPosition.getZ() * 0.0625f));
        transforms.add(MatrixTransformation.createTranslation(0.0f, -0.5f, 0.0f));
        transforms.add(MatrixTransformation.createScale((float)partPosition.getScale()));
        transforms.add(MatrixTransformation.createTranslation(0.0f, 0.5f, 0.0f));
        transforms.add(MatrixTransformation.createRotation(Vector3fAxis.POSITIVE_X, (float)partPosition.getRotX()));
        transforms.add(MatrixTransformation.createRotation(Vector3fAxis.POSITIVE_Y, (float)partPosition.getRotY()));
        transforms.add(MatrixTransformation.createRotation(Vector3fAxis.POSITIVE_Z, (float)partPosition.getRotZ()));
        EntityRayTracer.createTransformListForPart(new ItemStack((ItemLike)part), parts, (List<MatrixTransformation>)transforms, function, new MatrixTransformation[0]);
    }

    public static void createPartTransforms(double x, double y, double z, Vector3f rotation, double scale, List<MatrixTransformation> transforms) {
        transforms.add(MatrixTransformation.createTranslation((float)x * 0.0625f, (float)y * 0.0625f, (float)z * 0.0625f));
        transforms.add(MatrixTransformation.createTranslation(0.0f, -0.5f, 0.0f));
        transforms.add(MatrixTransformation.createScale((float)scale));
        transforms.add(MatrixTransformation.createTranslation(0.0f, 0.5f, 0.0f));
        if (rotation.x() != 0.0f) {
            transforms.add(MatrixTransformation.createRotation(Vector3fAxis.POSITIVE_X, rotation.x()));
        }
        if (rotation.y() != 0.0f) {
            transforms.add(MatrixTransformation.createRotation(Vector3fAxis.POSITIVE_Y, rotation.y()));
        }
        if (rotation.z() != 0.0f) {
            transforms.add(MatrixTransformation.createRotation(Vector3fAxis.POSITIVE_Z, rotation.y()));
        }
    }

    public static void createFuelPartTransforms(EntityType<? extends VehicleEntity> entityType, ISpecialModel model, HashMap<RayTracePart, List<MatrixTransformation>> parts, List<MatrixTransformation> transformsGlobal) {
        PartPosition fuelPortPosition = VehicleProperties.get(entityType).getFuelPortPosition();
        EntityRayTracer.createPartTransforms(model, fuelPortPosition, parts, transformsGlobal, RayTraceFunction.FUNCTION_FUELING);
    }

    public static void createFuelPartTransforms(Item part, double xMeters, double yMeters, double zMeters, double xPixel, double yPixel, double zPixel, double rotation, double scale, HashMap<RayTracePart, List<MatrixTransformation>> parts, List<MatrixTransformation> transformsGlobal) {
        java.util.List partTransforms = Lists.newArrayList();
        partTransforms.add(MatrixTransformation.createTranslation((float)xMeters, (float)yMeters, (float)zMeters));
        EntityRayTracer.createPartTransforms(xPixel, yPixel, zPixel, new Vector3f(0.0f, (float)rotation, 0.0f), scale, partTransforms);
        transformsGlobal.addAll(partTransforms);
        EntityRayTracer.createTransformListForPart(new ItemStack((ItemLike)part), parts, transformsGlobal, RayTraceFunction.FUNCTION_FUELING, new MatrixTransformation[0]);
    }

    public static void createKeyPortTransforms(EntityType<? extends VehicleEntity> entityType, HashMap<RayTracePart, List<MatrixTransformation>> parts, List<MatrixTransformation> transformsGlobal) {
        PartPosition keyPortPosition = VehicleProperties.get(entityType).getKeyPortPosition();
        EntityRayTracer.createPartTransforms(SpecialModels.KEY_HOLE, keyPortPosition, parts, transformsGlobal);
    }

    public static void createTrunkTransforms(EntityType<? extends VehicleEntity> entityType, HashMap<RayTracePart, List<MatrixTransformation>> parts, List<MatrixTransformation> transformsGlobal) {
        VehicleProperties properties = VehicleProperties.get(entityType);
        if (properties != null && properties.getTrunkPosition() != null) {
            EntityRayTracer.createPartTransforms(SpecialModels.TRUNK_HANDLE, properties.getTrunkPosition(), parts, transformsGlobal);
        }
    }

    public static void createSteeringWheelTransforms(EntityType<? extends VehicleEntity> entityType, ISpecialModel model, HashMap<RayTracePart, List<MatrixTransformation>> parts, List<MatrixTransformation> transformsGlobal) {
        VehicleProperties properties = VehicleProperties.get(entityType);
        PartPosition position = properties.getSteeringWheelPosition();
        if (position == null) {
            return;
        }
        java.util.List transforms = Lists.newArrayList();
        transforms.addAll(transformsGlobal);
        transforms.add(MatrixTransformation.createTranslation((float)position.getX() * 0.0625f, (float)position.getY() * 0.0625f, (float)position.getZ() * 0.0625f));
        transforms.add(MatrixTransformation.createRotation(Vector3fAxis.POSITIVE_X, (float)position.getRotX()));
        transforms.add(MatrixTransformation.createRotation(Vector3fAxis.POSITIVE_Y, (float)position.getRotY()));
        transforms.add(MatrixTransformation.createRotation(Vector3fAxis.POSITIVE_Z, (float)position.getRotZ()));
        transforms.add(MatrixTransformation.createScale((float)position.getScale()));
        EntityRayTracer.createTransformListForPart(model, parts, (List<MatrixTransformation>)transforms, new MatrixTransformation[0]);
    }

    public static void createTransformListForPart(ItemStack part, HashMap<RayTracePart, List<MatrixTransformation>> parts, List<MatrixTransformation> transformsGlobal, @Nullable RayTraceFunction continuousInteraction, MatrixTransformation ... transforms) {
        java.util.List transformsAll = Lists.newArrayList();
        transformsAll.addAll(transformsGlobal);
        transformsAll.addAll(Arrays.asList(transforms));
        parts.put(new RayTracePart(part, continuousInteraction), transformsAll);
    }

    public static void createTransformListForPart(ItemStack part, HashMap<RayTracePart, List<MatrixTransformation>> parts, List<MatrixTransformation> transformsGlobal, MatrixTransformation ... transforms) {
        EntityRayTracer.createTransformListForPart(part, parts, transformsGlobal, null, transforms);
    }

    public static void createTransformListForPart(Item part, HashMap<RayTracePart, List<MatrixTransformation>> parts, List<MatrixTransformation> transformsGlobal, MatrixTransformation ... transforms) {
        EntityRayTracer.createTransformListForPart(new ItemStack((ItemLike)part), parts, transformsGlobal, transforms);
    }

    public static void createTransformListForPart(ISpecialModel model, HashMap<RayTracePart, List<MatrixTransformation>> parts, MatrixTransformation ... transforms) {
        EntityRayTracer.createTransformListForPart(model, parts, new ArrayList<MatrixTransformation>(), transforms);
    }

    public static void createTransformListForPart(ISpecialModel model, HashMap<RayTracePart, List<MatrixTransformation>> parts, List<MatrixTransformation> transformsGlobal, @Nullable RayTraceFunction continuousInteraction, MatrixTransformation ... transforms) {
        java.util.List transformsAll = Lists.newArrayList();
        transformsAll.addAll(transformsGlobal);
        transformsAll.addAll(Arrays.asList(transforms));
        parts.put(new RayTracePart(model, continuousInteraction), transformsAll);
    }

    public static void createTransformListForPart(ISpecialModel model, HashMap<RayTracePart, List<MatrixTransformation>> parts, List<MatrixTransformation> transformsGlobal, MatrixTransformation ... transforms) {
        EntityRayTracer.createTransformListForPart(model, parts, transformsGlobal, null, transforms);
    }

    private <T extends VehicleEntity> void generateEntityTriangles(EntityType<T> entityType, Map<RayTracePart, List<MatrixTransformation>> transforms) {
        HashMap<RayTracePart, TriangleRayTraceList> partTriangles = new HashMap<RayTracePart, TriangleRayTraceList>();
        for (Map.Entry<RayTracePart, List<MatrixTransformation>> entryPart : transforms.entrySet()) {
            Matrix4f matrix = new Matrix4f();
            matrix.identity();
            for (MatrixTransformation transform : entryPart.getValue()) {
                transform.transform(matrix);
            }
            EntityRayTracer.finalizePartStackMatrix(matrix);
            RayTracePart part = entryPart.getKey();
            partTriangles.put(part, new TriangleRayTraceList(EntityRayTracer.generateTriangles(EntityRayTracer.getModel(part), matrix)));
        }
        this.entityRayTraceTrianglesStatic.put(entityType, partTriangles);
        HashMap<RayTracePart, TriangleRayTraceList> partTrianglesCopy = new HashMap<RayTracePart, TriangleRayTraceList>(partTriangles);
        Map<RayTracePart, TriangleRayTraceList> partTrianglesAll = this.entityRayTraceTriangles.get(entityType);
        if (partTrianglesAll != null) {
            partTrianglesCopy.putAll(partTrianglesAll);
        }
        this.entityRayTraceTriangles.put(entityType, partTrianglesCopy);
    }

    public Pair<Float, Float> getCrateScaleAndOffset(EntityType<? extends VehicleEntity> entityType) {
        Pair<Float, Float> scaleAndOffset = this.entityCrateScalesAndOffsets.get(entityType);
        return scaleAndOffset == null ? this.SCALE_AND_OFFSET_DEFAULT : scaleAndOffset;
    }

    private static BakedModel getModel(RayTracePart part) {
        if (part.model != null) {
            return part.model.getModel();
        }
        return Minecraft.getInstance().getItemRenderer().getModel(part.partStack, null, (LivingEntity)Minecraft.getInstance().player, 0);
    }

    private static List<TriangleRayTrace> generateTriangles(BakedModel model, @Nullable Matrix4f matrix) {
        java.util.List triangles = Lists.newArrayList();
        try {
            RandomSource random = RandomSource.create();
            random.setSeed(42L);
            EntityRayTracer.generateTriangles(model.getQuads(null, null, random), matrix, triangles);
            for (Direction facing : Direction.values()) {
                random.setSeed(42L);
                EntityRayTracer.generateTriangles(model.getQuads(null, facing, random), matrix, triangles);
            }
        }
        catch (Exception exception) {
            // empty catch block
        }
        return triangles;
    }

    private static void generateTriangles(List<BakedQuad> list, @Nullable Matrix4f matrix, List<TriangleRayTrace> triangles) {
        Iterator<BakedQuad> iterator = list.iterator();
        while (iterator.hasNext()) {
            BakedQuad quad = iterator.next();
            int size = DefaultVertexFormat.BLOCK.getIntegerSize();
            int[] data = quad.getVertices();
            float[] triangle1 = new float[9];
            float[] triangle2 = new float[9];
            triangle1[0] = Float.intBitsToFloat(data[0]);
            triangle1[1] = Float.intBitsToFloat(data[1]);
            triangle1[2] = Float.intBitsToFloat(data[2]);
            triangle1[3] = triangle2[6] = Float.intBitsToFloat(data[size]);
            triangle1[4] = triangle2[7] = Float.intBitsToFloat(data[size + 1]);
            triangle1[5] = triangle2[8] = Float.intBitsToFloat(data[size + 2]);
            triangle2[0] = Float.intBitsToFloat(data[size *= 2]);
            triangle2[1] = Float.intBitsToFloat(data[size + 1]);
            triangle2[2] = Float.intBitsToFloat(data[size + 2]);
            size = (int)((double)size * 1.5);
            triangle1[6] = triangle2[3] = Float.intBitsToFloat(data[size]);
            triangle1[7] = triangle2[4] = Float.intBitsToFloat(data[size + 1]);
            triangle1[8] = triangle2[5] = Float.intBitsToFloat(data[size + 2]);
            EntityRayTracer.transformTriangleAndAdd(triangle1, matrix, triangles);
            EntityRayTracer.transformTriangleAndAdd(triangle2, matrix, triangles);
        }
        return;
    }

    private static void transformTriangleAndAdd(float[] triangle, @Nullable Matrix4f matrix, List<TriangleRayTrace> triangles) {
        triangles.add(new TriangleRayTrace(matrix != null ? EntityRayTracer.getTransformedTriangle(triangle, matrix) : triangle));
    }

    private static float[] getTransformedTriangle(float[] triangle, Matrix4f matrix) {
        return EntityRayTracer.getTransformedTriangle(triangle, matrix, new float[9], new Vector3f());
    }

    private static float[] getTransformedTriangle(float[] triangle, Matrix4f matrix, float[] outTriangle, Vector3f tempVec) {
        int i = 0;
        while (i < 9) {
            matrix.transformPosition(triangle[i], triangle[i + 1], triangle[i + 2], tempVec);
            outTriangle[i] = tempVec.x;
            outTriangle[i + 1] = tempVec.y;
            outTriangle[i + 2] = tempVec.z;
            i += 3;
        }
        return outTriangle;
    }

    public static void finalizePartStackMatrix(Matrix4f matrix) {
        MatrixTransformation.createTranslation(-0.5f, -0.5f, -0.5f).transform(matrix);
    }

    public static boolean shouldForwardPaddockStandInteraction(VehicleEntity entity, @Nullable Player player, boolean rightClick) {
        MotorcycleEntity moto;
        if (!rightClick || player == null || player.getVehicle() == entity || player.isSpectator()) {
            return false;
        }
        if (!(entity instanceof MotorcycleEntity) || !(moto = (MotorcycleEntity)entity).supportsPaddockStands() || moto.isAdminLocked() || moto.getVehicle() instanceof EntityJack) {
            return false;
        }
        if (player.isCrouching()) {
            return player.getMainHandItem().isEmpty() && (moto.isOnPaddockStands() || moto.isPaddockStandAnimating());
        }
        return player.getMainHandItem().getItem() instanceof MotorcycleStandSetItem && !moto.isOnPaddockStands() && !moto.isPaddockStandAnimating();
    }

    public static void interactWithEntity(VehicleEntity entity, EntityHitResult result) {
        Minecraft.getInstance().gameMode.interact((Player)Minecraft.getInstance().player, (Entity)entity, InteractionHand.MAIN_HAND);
        Minecraft.getInstance().gameMode.interactAt((Player)Minecraft.getInstance().player, (Entity)entity, result, InteractionHand.MAIN_HAND);
    }

    @SubscribeEvent
    public void rayTraceEntitiesContinuously(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.START) {
            return;
        }
        if (Minecraft.getInstance().player == null) {
            this.continuousInteraction = null;
            this.continuousInteractionTickCounter = 0;
            return;
        }
        if (this.continuousInteraction == null) {
            return;
        }
        RayTraceResultRotated result = this.rayTraceEntities(this.continuousInteraction.isRightClick());
        if (result == null || result.getEntity() != this.continuousInteraction.getEntity() || result.getPartHit() != this.continuousInteraction.getPartHit()) {
            this.continuousInteraction = null;
            this.continuousInteractionTickCounter = 0;
            return;
        }
        this.continuousInteractionInteractionHand = result.performContinuousInteraction();
        if (this.continuousInteractionInteractionHand == null) {
            this.continuousInteraction = null;
            this.continuousInteractionTickCounter = 0;
        } else {
            ++this.continuousInteractionTickCounter;
        }
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        if (((Boolean)Config.CLIENT.reloadRayTracerEachTick.get()).booleanValue()) {
            this.entityRayTraceTransforms.keySet().forEach(type -> this.initializeTransforms((EntityType)type, true));
        }
    }

    @SubscribeEvent
    public void onMouseEvent(InputEvent.MouseButton.Pre event) {
        boolean leftClick;
        Minecraft mc = Minecraft.getInstance();
        if (mc.getOverlay() != null || mc.screen != null) {
            return;
        }
        boolean rightClick = event.getButton() == 1;
        boolean bl = leftClick = event.getButton() == 0;
        if (event.getAction() == 0) {
            this.continuousInteraction = null;
            this.continuousInteractionTickCounter = 0;
            return;
        }
        if (!(rightClick || ((Boolean)Config.CLIENT.enabledLeftClick.get()).booleanValue() && leftClick)) {
            return;
        }
        if (rightClick && this.tryServiceWheel() || this.performRayTrace(rightClick)) {
            event.setCanceled(true);
        }
    }

    private boolean tryServiceWheel() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || player.isPassenger() || player.isSpectator()) {
            return false;
        }
        boolean carryingTirePlug = TireRepairKitEntity.findCarriedBy((Player)player) != null;
        boolean holdingTireKit = player.isHolding((Item)ModItems.TIRE_REPAIR_KIT.get());
        boolean holdingWrench = player.isHolding((Item)ModItems.WRENCH.get());
        if (!(carryingTirePlug || holdingTireKit || holdingWrench)) {
            return false;
        }
        Vec3 eye = player.getEyePosition();
        Vec3 end = WheeledVehicleEntity.serviceRayEnd((Player)player);
        double closest = Double.POSITIVE_INFINITY;
        WheeledVehicleEntity selected = null;
        int slot = -1;
        for (Entity entity : mc.level.entitiesForRendering()) {
            WheeledVehicleEntity.WheelHit hit;
            WheeledVehicleEntity vehicle;
            if (!(entity instanceof WheeledVehicleEntity) || !(vehicle = (WheeledVehicleEntity)entity).isAlive() || !vehicle.hasServiceableWheels() || (hit = vehicle.traceWheel(eye, end, carryingTirePlug || holdingTireKit)) == null || !(hit.distanceSquared() < closest)) continue;
            closest = hit.distanceSquared();
            selected = vehicle;
            slot = hit.slot();
        }
        if (selected == null) {
            return false;
        }
        if (carryingTirePlug) {
            PacketHandler.instance.sendToServer(new MessageTireRepairPlug(selected.getUUID(), slot));
            ClientHandler.swingLocalPlayerHand();
            return true;
        }
        if (holdingTireKit) {
            PacketHandler.instance.sendToServer(new MessageTireRepairStart(selected.getUUID(), slot));
            ClientHandler.swingLocalPlayerHand();
            return true;
        }
        boolean install = player.isHolding(stack -> stack.getItem() instanceof WheelItem);
        PacketHandler.instance.sendToServer(new MessageWheelService(selected.getUUID(), slot, install));
        return true;
    }

    private boolean performRayTrace(boolean rightClick) {
        RayTraceResultRotated result = this.rayTraceEntities(rightClick);
        if (result == null) {
            return false;
        }
        this.continuousInteractionInteractionHand = result.performContinuousInteraction();
        if (this.continuousInteractionInteractionHand != null) {
            this.continuousInteraction = result;
            this.continuousInteractionTickCounter = 1;
        }
        return true;
    }

    public static double getFirstPersonRiderEyeOffset(@Nullable Entity entity) {
        VehicleEntity vehicle;
        float riderScale;
        Player player;
        Entity entity2;
        if (entity instanceof Player && (entity2 = (player = (Player)entity).getVehicle()) instanceof VehicleEntity && (riderScale = (vehicle = (VehicleEntity)entity2).getProperties().getRiderScale()) > 0.0f && riderScale != 1.0f) {
            return (1.0 - (double)riderScale) * 0.75;
        }
        return 0.0;
    }

    public static Vec3 getInteractionEyePosition(Player player, boolean firstPerson) {
        double eyeOffset;
        Vec3 eyeVec = player.getEyePosition(1.0f);
        if (firstPerson && (eyeOffset = EntityRayTracer.getFirstPersonRiderEyeOffset((Entity)player)) != 0.0) {
            eyeVec = eyeVec.subtract(0.0, eyeOffset, 0.0);
        }
        return eyeVec;
    }

    @Nullable
    private <T extends VehicleEntity> RayTraceResultRotated rayTraceEntities(boolean rightClick) {
        double eyeDistance;
        Minecraft mc = Minecraft.getInstance();
        float reach = mc.gameMode.getPickRange();
        Vec3 eyeVec = EntityRayTracer.getInteractionEyePosition((Player)mc.player, mc.options.getCameraType().isFirstPerson());
        Vec3 forwardVec = eyeVec.add(mc.player.getViewVector(1.0f).scale((double)reach));
        AABB box = new AABB(eyeVec, eyeVec).inflate((double)reach);
        RayTraceResultRotated closestRayTraceResult = null;
        double closestDistance = Double.MAX_VALUE;
        for (VehicleEntity entity : Minecraft.getInstance().level.getEntitiesOfClass(VehicleEntity.class, box)) {
            boolean hasGeo;
            EntityType type = entity.getType();
            VehicleProperties properties = VehicleProperties.get(type);
            boolean bl = hasGeo = properties != null && properties.getGeoPath() != null && !properties.getGeoPath().isEmpty() || this.hasGeoRendererOrAsset(type);
            if (this.entityRayTraceTransforms.containsKey(type) || hasGeo) {
                double distance;
                this.initializeTransforms(type, false);
                RayTraceResultRotated rayTraceResult = this.rayTraceEntityRotated(entity, eyeVec, forwardVec, reach, rightClick);
                if (rayTraceResult == null || !((distance = rayTraceResult.getDistanceToEyes()) < closestDistance)) continue;
                closestRayTraceResult = rayTraceResult;
                closestDistance = distance;
                continue;
            }
            eVehicle.LOGGER.warn("The vehicle '" + String.valueOf(ForgeRegistries.ENTITY_TYPES.getKey(type)) + "' does not have any registered ray trace transforms.");
        }
        if (closestRayTraceResult != null && (eyeDistance = closestRayTraceResult.getDistanceToEyes()) <= (double)reach) {
            boolean bypass = this.entityRayTraceTrianglesStatic.keySet().contains(closestRayTraceResult.getEntity().getType());
            HitResult result = Minecraft.getInstance().hitResult;
            if (bypass && result != null && result.getType() != HitResult.Type.MISS) {
                AABB boxMC = null;
                if (result.getType() == HitResult.Type.ENTITY) {
                    boxMC = closestRayTraceResult.getEntity().getBoundingBox();
                } else if (result.getType() == HitResult.Type.BLOCK) {
                    BlockPos pos = ((BlockHitResult)result).getBlockPos();
                    boxMC = closestRayTraceResult.getEntity().level().getBlockState(pos).getShape((BlockGetter)closestRayTraceResult.getEntity().level(), pos).bounds();
                }
                bypass = boxMC != null && boxMC.contains(eyeVec);
            }
            Vec3 hit = forwardVec;
            if (!bypass && result != null && result.getType() != HitResult.Type.MISS) {
                if (result.getType() == HitResult.Type.ENTITY && ((EntityHitResult)result).getEntity() == closestRayTraceResult.getEntity()) {
                    bypass = true;
                } else {
                    hit = result.getLocation();
                }
            }
            if ((bypass || eyeDistance < hit.distanceTo(eyeVec)) && EntityRayTracer.getRayTraceHandler(closestRayTraceResult.getEntity().getType()).processHit((VehicleEntity)closestRayTraceResult.getEntity(), closestRayTraceResult, rightClick)) {
                return closestRayTraceResult;
            }
        }
        return null;
    }

    private <T extends VehicleEntity> boolean hasGeoRendererOrAsset(EntityType<T> type) {
        EntityVehicleRenderer evr;
        EntityRenderer renderer = (EntityRenderer)Minecraft.getInstance().getEntityRenderDispatcher().renderers.get(type);
        if (renderer instanceof EntityVehicleRenderer && (evr = (EntityVehicleRenderer)renderer).getWrapper() != null && evr.getWrapper().getGeoModelLocation() != null) {
            return true;
        }
        ResourceLocation entityId = ForgeRegistries.ENTITY_TYPES.getKey(type);
        if (entityId != null) {
            String prefix = VehicleAssetHelper.getPathPrefix(entityId.getPath());
            ResourceLocation autoGeoLoc = new ResourceLocation(entityId.getNamespace(), "geo/" + prefix + entityId.getPath() + "_body.geo.json");
            return Minecraft.getInstance().getResourceManager().getResource(autoGeoLoc).isPresent();
        }
        return false;
    }

    private <T extends VehicleEntity> void initializeTransforms(EntityType<T> type, boolean reload) {
        boolean isUnloaded;
        Map<RayTracePart, TriangleRayTraceList> existing = this.entityRayTraceTrianglesStatic.get(type);
        boolean bl = isUnloaded = existing == null || existing.isEmpty() || existing.containsKey(GeoParserUtils.getBodyPart()) && existing.get(GeoParserUtils.getBodyPart()).getTriangles().isEmpty();
        if (isUnloaded || reload) {
            IRayTraceTransforms rayTraceTransforms;
            VehicleProperties properties = VehicleProperties.get(type);
            String geoPath = properties != null ? properties.getGeoPath() : null;
            ResourceLocation geoLoc = null;
            if (geoPath != null && !geoPath.isEmpty()) {
                geoLoc = geoPath.contains(":") ? new ResourceLocation(geoPath) : new ResourceLocation("fvehicle", geoPath);
            } else {
                ResourceLocation entityId;
                EntityVehicleRenderer evr;
                AbstractVehicleRenderer wrapper;
                EntityRenderer renderer = (EntityRenderer)Minecraft.getInstance().getEntityRenderDispatcher().renderers.get(type);
                if (renderer instanceof EntityVehicleRenderer && (wrapper = (evr = (EntityVehicleRenderer)renderer).getWrapper()) != null) {
                    geoLoc = wrapper.getGeoModelLocation();
                }
                if (geoLoc == null && (entityId = ForgeRegistries.ENTITY_TYPES.getKey(type)) != null) {
                    String prefix = VehicleAssetHelper.getPathPrefix(entityId.getPath());
                    ResourceLocation autoGeoLoc = new ResourceLocation(entityId.getNamespace(), "geo/" + prefix + entityId.getPath() + "_body.geo.json");
                    var resource = Minecraft.getInstance().getResourceManager().getResource(autoGeoLoc);
                    if (resource.isPresent()) {
                        geoLoc = autoGeoLoc;
                    }
                }
            }
            HashMap<RayTracePart, TriangleRayTraceList> allStaticTriangles = new HashMap<RayTracePart, TriangleRayTraceList>();
            if (geoLoc != null) {
                EntityVehicleRenderer evr;
                Object wrapper;
                ArrayList<MatrixTransformation> transforms = new ArrayList<MatrixTransformation>();
                EntityRayTracer.createBodyTransforms(transforms, type);
                EntityRenderer renderer = (EntityRenderer)Minecraft.getInstance().getEntityRenderDispatcher().renderers.get(type);
                if (renderer instanceof EntityVehicleRenderer && (wrapper = (evr = (EntityVehicleRenderer)renderer).getWrapper()) != null) {
                    double tx = ((AbstractVehicleRenderer)wrapper).getGeoTranslateX();
                    double ty = ((AbstractVehicleRenderer)wrapper).getGeoTranslateY();
                    double tz = ((AbstractVehicleRenderer)wrapper).getGeoTranslateZ();
                    float scale = ((AbstractVehicleRenderer)wrapper).getGeoScale();
                    if (tx != 0.0 || ty != 0.0 || tz != 0.0) {
                        transforms.add(MatrixTransformation.createTranslation((float)tx, (float)ty, (float)tz));
                    }
                    if (scale != 1.0f) {
                        transforms.add(MatrixTransformation.createScale(scale));
                    }
                }
                Matrix4f baseMatrix = new Matrix4f();
                baseMatrix.identity();
                for (MatrixTransformation transform : transforms) {
                    transform.transform(baseMatrix);
                }
                Map<RayTracePart, TriangleRayTraceList> geoMap = GeoParserUtils.parseGeoModel(geoLoc, baseMatrix);
                allStaticTriangles.putAll(geoMap);
            }
            if ((rayTraceTransforms = this.entityRayTraceTransforms.get(type)) != null) {
                ArrayList<MatrixTransformation> transforms = new ArrayList<MatrixTransformation>();
                EntityRayTracer.createBodyTransforms(transforms, type);
                HashMap<RayTracePart, List<MatrixTransformation>> parts = new HashMap<RayTracePart, List<MatrixTransformation>>();
                rayTraceTransforms.load(this, transforms, parts);
                for (Map.Entry entryPart : (Iterable<Map.Entry>)(Iterable)parts.entrySet()) {
                    Matrix4f matrix = new Matrix4f();
                    matrix.identity();
                    for (MatrixTransformation transform : (Iterable<MatrixTransformation>)(Iterable)(List)entryPart.getValue()) {
                        transform.transform(matrix);
                    }
                    EntityRayTracer.finalizePartStackMatrix(matrix);
                    RayTracePart part = (RayTracePart)entryPart.getKey();
                    allStaticTriangles.put(part, new TriangleRayTraceList(EntityRayTracer.generateTriangles(EntityRayTracer.getModel(part), matrix)));
                }
            }
            this.entityRayTraceTrianglesStatic.put(type, allStaticTriangles);
            Map<RayTracePart, TriangleRayTraceList> partTrianglesAll = this.entityRayTraceTriangles.get(type);
            HashMap<RayTracePart, TriangleRayTraceList> partTrianglesCopy = new HashMap<RayTracePart, TriangleRayTraceList>();
            if (partTrianglesAll != null) {
                partTrianglesCopy.putAll(partTrianglesAll);
            }
            partTrianglesCopy.putAll(allStaticTriangles);
            this.entityRayTraceTriangles.put(type, partTrianglesCopy);
            float min = 0.0f;
            float max = 0.0f;
            Map<RayTracePart, TriangleRayTraceList> allTriangles = this.entityRayTraceTriangles.get(type);
            if (allTriangles != null) {
                for (Map.Entry<RayTracePart, TriangleRayTraceList> entry : allTriangles.entrySet()) {
                    for (TriangleRayTrace triangle : entry.getValue().getTriangles()) {
                        float[] data = triangle.getData();
                        for (int i = 0; i < data.length; i += 3) {
                            float x = data[i];
                            float y = data[i + 1];
                            float z = data[i + 2];
                            if (x < min) {
                                min = x;
                            }
                            if (y < min) {
                                min = y;
                            }
                            if (z < min) {
                                min = z;
                            }
                            if (x > max) {
                                max = x;
                            }
                            if (y > max) {
                                max = y;
                            }
                            if (!(z > max)) continue;
                            max = z;
                        }
                    }
                }
            }
            float range = max - min;
            this.entityCrateScalesAndOffsets.put(type, (Pair<Float, Float>)new ImmutablePair(Float.valueOf(1.0f / (range * 1.25f)), Float.valueOf(-(min + range * 0.5f))));
        }
    }

    @Nullable
    public RayTraceResultRotated rayTraceEntityRotated(VehicleEntity entity, Vec3 eyeVec, Vec3 forwardVec, double reach, boolean rightClick) {
        Vec3 pos = entity.position();
        double angle = Math.toRadians(-entity.getYRot());
        Vec3 eyeVecRotated = EntityRayTracer.rotateVecXZ(eyeVec, angle, pos);
        Vec3 forwardVecRotated = EntityRayTracer.rotateVecXZ(forwardVec, angle, pos);
        float[] eyes = new float[]{(float)eyeVecRotated.x, (float)eyeVecRotated.y, (float)eyeVecRotated.z};
        Vec3 look = forwardVecRotated.subtract(eyeVecRotated).normalize().scale(reach);
        float[] direction = new float[]{(float)look.x, (float)look.y, (float)look.z};
        double distanceShortest = Double.MAX_VALUE;
        RayTraceResultTriangle lookBox = EntityRayTracer.rayTracePartTriangles(entity, pos, eyeVecRotated, null, distanceShortest, eyes, direction, EntityRayTracer.getRayTraceHandler(entity.getType()).getApplicableInteractionBoxes(entity), false, EntityRayTracer.getRayTraceHandler(entity.getType()).getStaticInteractionBoxMap(entity));
        RayTraceResultTriangle lookPart = EntityRayTracer.rayTracePartTriangles(entity, pos, eyeVecRotated, null, distanceShortest = EntityRayTracer.updateShortestDistance(lookBox, distanceShortest), eyes, direction, EntityRayTracer.getRayTraceHandler(entity.getType()).getNonApplicableParts(entity), true, this.entityRayTraceTrianglesStatic.get(entity.getType()));
        if (lookPart != null) {
            return new RayTraceResultRotated(entity, EntityRayTracer.rotateVecXZ(lookPart.getHit(), -angle, pos), lookPart.getDistance(), lookPart.getPart(), rightClick);
        }
        return lookBox == null ? null : new RayTraceResultRotated(entity, EntityRayTracer.rotateVecXZ(lookBox.getHit(), -angle, pos), lookBox.getDistance(), lookBox.getPart(), rightClick);
    }

    private static double updateShortestDistance(RayTraceResultTriangle lookObject, double distanceShortest) {
        if (lookObject != null) {
            distanceShortest = lookObject.getDistance();
        }
        return distanceShortest;
    }

    private static RayTraceResultTriangle rayTracePartTriangles(Entity entity, Vec3 pos, Vec3 eyeVecRotated, RayTraceResultTriangle lookPart, double distanceShortest, float[] eyes, float[] direction, @Nullable List<RayTracePart> partsApplicable, boolean invalidateParts, Map<RayTracePart, TriangleRayTraceList> parts) {
        if (parts != null) {
            for (Map.Entry<RayTracePart, TriangleRayTraceList> entry : parts.entrySet()) {
                if (partsApplicable != null && invalidateParts == partsApplicable.contains(entry.getKey())) continue;
                RayTracePart part = entry.getKey();
                Matrix4f dynamicMatrix = entry.getValue().getDynamicMatrix(part, entity);
                for (TriangleRayTrace triangle : entry.getValue().getTriangles()) {
                    double distance;
                    RayTraceResultTriangle lookObjectPutative;
                    float[] data = triangle.getData();
                    if (dynamicMatrix != null) {
                        data = EntityRayTracer.getTransformedTriangle(data, dynamicMatrix, TEMP_DYNAMIC_TRIANGLE, TEMP_DYNAMIC_VEC);
                    }
                    if ((lookObjectPutative = RayTraceResultTriangle.calculateIntercept(eyes, direction, pos, data, part)) == null || !((distance = lookObjectPutative.calculateAndSaveDistance(eyeVecRotated)) < distanceShortest)) continue;
                    lookPart = lookObjectPutative;
                    distanceShortest = distance;
                }
            }
        }
        return lookPart;
    }

    private static Vec3 rotateVecXZ(Vec3 vec, double angle, Vec3 rotationPoint) {
        double x = rotationPoint.x + Math.cos(angle) * (vec.x - rotationPoint.x) - Math.sin(angle) * (vec.z - rotationPoint.z);
        double z = rotationPoint.z + Math.sin(angle) * (vec.x - rotationPoint.x) + Math.cos(angle) * (vec.z - rotationPoint.z);
        return new Vec3(x, vec.y, z);
    }

    public <T extends VehicleEntity> void renderRayTraceElements(T entity, PoseStack matrixStack, MultiBufferSource renderTypeBuffer, float yaw) {
        if (((Boolean)Config.CLIENT.renderOutlines.get()).booleanValue()) {
            matrixStack.pushPose();
            if (yaw != 0.0f) {
                matrixStack.mulPose(Axis.YP.rotationDegrees(-yaw));
            }
            VertexConsumer builder = renderTypeBuffer.getBuffer(RenderType.lines());
            this.renderRayTraceTriangles(entity, matrixStack, builder);
            EntityRayTracer.getRayTraceHandler(entity.getType()).getApplicableInteractionBoxes(entity).stream().filter(rayTracePart -> rayTracePart.partBox != null).forEach(rayTracePart -> EntityRayTracer.renderShape(matrixStack, builder, Shapes.create((AABB)rayTracePart.partBox), 0.0f, 1.0f, 0.0f, 1.0f));
            matrixStack.popPose();
        }
    }

    private <T extends VehicleEntity> void renderRayTraceTriangles(T entity, PoseStack matrixStack, VertexConsumer builder) {
        EntityType type = entity.getType();
        this.initializeTransforms(type, false);
        Map<RayTracePart, TriangleRayTraceList> map = this.entityRayTraceTriangles.get(type);
        if (map != null) {
            List<RayTracePart> partsNonApplicable = EntityRayTracer.getRayTraceHandler(entity.getType()).getNonApplicableParts(entity);
            for (Map.Entry<RayTracePart, TriangleRayTraceList> entry : map.entrySet()) {
                if (partsNonApplicable != null && partsNonApplicable.contains(entry.getKey())) continue;
                for (TriangleRayTrace triangle : entry.getValue().getTrianglesAllocated(entry.getKey(), entity)) {
                    triangle.draw(matrixStack, builder, 1.0f, 0.0f, 0.0f, 0.4f);
                }
            }
        }
    }

    public static void renderShape(PoseStack matrixStack, VertexConsumer builder, VoxelShape shape, float red, float green, float blue, float alpha) {
        Matrix4f pose = matrixStack.last().pose();
        shape.forAllEdges((minX, minY, minZ, maxX, maxY, maxZ) -> {
            builder.vertex(pose, (float)minX, (float)minY, (float)minZ).color(red, green, blue, alpha).normal(0.0f, 1.0f, 0.0f).endVertex();
            builder.vertex(pose, (float)maxX, (float)maxY, (float)maxZ).color(red, green, blue, alpha).normal(0.0f, 1.0f, 0.0f).endVertex();
        });
    }

    public static TriangleRayTraceList boxToTriangles(AABB box, @Nullable BiFunction<RayTracePart, Entity, Matrix4f> matrixFactory) {
        java.util.List triangles = Lists.newArrayList();
        EntityRayTracer.getTrianglesFromQuadAndAdd(triangles, box.minX, box.maxY, box.minZ, box.maxX, box.maxY, box.minZ, box.maxX, box.minY, box.minZ, box.minX, box.minY, box.minZ);
        EntityRayTracer.getTrianglesFromQuadAndAdd(triangles, box.maxX, box.maxY, box.minZ, box.maxX, box.maxY, box.maxZ, box.maxX, box.minY, box.maxZ, box.maxX, box.minY, box.minZ);
        EntityRayTracer.getTrianglesFromQuadAndAdd(triangles, box.maxX, box.maxY, box.maxZ, box.minX, box.maxY, box.maxZ, box.minX, box.minY, box.maxZ, box.maxX, box.minY, box.maxZ);
        EntityRayTracer.getTrianglesFromQuadAndAdd(triangles, box.minX, box.maxY, box.maxZ, box.minX, box.maxY, box.minZ, box.minX, box.minY, box.minZ, box.minX, box.minY, box.maxZ);
        EntityRayTracer.getTrianglesFromQuadAndAdd(triangles, box.minX, box.maxY, box.maxZ, box.maxX, box.maxY, box.maxZ, box.maxX, box.maxY, box.minZ, box.minX, box.maxY, box.minZ);
        EntityRayTracer.getTrianglesFromQuadAndAdd(triangles, box.maxX, box.minY, box.maxZ, box.minX, box.minY, box.maxZ, box.minX, box.minY, box.minZ, box.maxX, box.minY, box.minZ);
        return new TriangleRayTraceList(triangles, matrixFactory);
    }

    public static TriangleRayTraceList boxToTriangles(AABB box) {
        return EntityRayTracer.boxToTriangles(box, null);
    }

    private static void getTrianglesFromQuadAndAdd(List<TriangleRayTrace> triangles, double ... data) {
        int size = 3;
        float[] triangle1 = new float[9];
        float[] triangle2 = new float[9];
        triangle1[0] = (float)data[0];
        triangle1[1] = (float)data[1];
        triangle1[2] = (float)data[2];
        triangle1[3] = triangle2[6] = (float)data[size];
        triangle1[4] = triangle2[7] = (float)data[size + 1];
        triangle1[5] = triangle2[8] = (float)data[size + 2];
        triangle2[0] = (float)data[size *= 2];
        triangle2[1] = (float)data[size + 1];
        triangle2[2] = (float)data[size + 2];
        size = (int)((double)size * 1.5);
        triangle1[6] = triangle2[3] = (float)data[size];
        triangle1[7] = triangle2[4] = (float)data[size + 1];
        triangle1[8] = triangle2[5] = (float)data[size + 2];
        EntityRayTracer.transformTriangleAndAdd(triangle1, null, triangles);
        EntityRayTracer.transformTriangleAndAdd(triangle2, null, triangles);
    }

    static {
        TEMP_DYNAMIC_TRIANGLE = new float[9];
        TEMP_DYNAMIC_VEC = new Vector3f();
    }

    public static interface IEntityRayTraceable {
        @OnlyIn(value=Dist.CLIENT)
        default public boolean processHit(VehicleEntity entity, RayTraceResultRotated result, boolean rightClick) {
            boolean notRiding;
            Minecraft mc = Minecraft.getInstance();
            LocalPlayer player = mc.player;
            if (player != null && EntityRayTracer.shouldForwardPaddockStandInteraction(entity, (Player)player, rightClick)) {
                EntityRayTracer.interactWithEntity(entity, result);
                return true;
            }
            if (result.getPartHit().getModel() == SpecialModels.KEY_HOLE) {
                PacketHandler.instance.sendToServer(new MessageInteractKey(entity));
                return true;
            }
            if (result.getPartHit().getModel() == SpecialModels.TRUNK_HANDLE) {
                if (rightClick) {
                    PacketHandler.instance.sendToServer(new MessageOpenTrunk(entity.getId()));
                } else {
                    Minecraft.getInstance().gameMode.attack((Player)Minecraft.getInstance().player, (Entity)entity);
                }
                return true;
            }
            if (player == null) {
                return false;
            }
            boolean isContinuous = result.partHit.getContinuousInteraction() != null;
            boolean bl = notRiding = player.getVehicle() != entity;
            if (!rightClick && notRiding) {
                mc.gameMode.attack((Player)player, (Entity)entity);
                return true;
            }
            if (!notRiding) {
                return false;
            }
            if (player.isCrouching() && !player.isSpectator()) {
                PacketHandler.instance.sendToServer(new MessagePickupVehicle(entity));
                return true;
            }
            if (!isContinuous) {
                if (entity instanceof WheeledVehicleEntity) {
                    WheeledVehicleEntity wheeled = (WheeledVehicleEntity)entity;
                    if (!(entity.getVehicle() instanceof EntityJack) && wheeled.hasServiceableWheels() && wheeled.isHoldingWheelServiceTool((Player)player)) {
                        return true;
                    }
                }
                if (entity instanceof PoweredVehicleEntity) {
                    PoweredVehicleEntity powered = (PoweredVehicleEntity)entity;
                    if (!(entity.getVehicle() instanceof EntityJack) && powered.shouldPreventMountWhileFueling((Player)player)) {
                        return true;
                    }
                }
                EntityRayTracer.interactWithEntity(entity, result);
            }
            return true;
        }

        @OnlyIn(value=Dist.CLIENT)
        default public Map<RayTracePart, TriangleRayTraceList> getStaticInteractionBoxMap(VehicleEntity entity) {
            return Collections.emptyMap();
        }

        @OnlyIn(value=Dist.CLIENT)
        default public Map<RayTracePart, TriangleRayTraceList> getDynamicInteractionBoxMap(VehicleEntity entity) {
            return Collections.emptyMap();
        }

        @OnlyIn(value=Dist.CLIENT)
        default public List<RayTracePart> getApplicableInteractionBoxes(VehicleEntity entity) {
            return Collections.emptyList();
        }

        @Nullable
        @OnlyIn(value=Dist.CLIENT)
        default public List<RayTracePart> getNonApplicableParts(VehicleEntity entity) {
            return null;
        }
    }

    public static class RayTraceResultRotated
    extends EntityHitResult {
        private final RayTracePart partHit;
        private final double distanceToEyes;
        private final boolean rightClick;

        private RayTraceResultRotated(Entity entityHit, Vec3 hitVec, double distanceToEyes, RayTracePart partHit, boolean rightClick) {
            super(entityHit, hitVec);
            this.distanceToEyes = distanceToEyes;
            this.partHit = partHit;
            this.rightClick = rightClick;
        }

        public RayTracePart getPartHit() {
            return this.partHit;
        }

        public double getDistanceToEyes() {
            return this.distanceToEyes;
        }

        public boolean isRightClick() {
            return this.rightClick;
        }

        public InteractionHand performContinuousInteraction() {
            return this.partHit.getContinuousInteraction() == null ? null : this.partHit.getContinuousInteraction().apply(EntityRayTracer.instance(), this, (Player)Minecraft.getInstance().player);
        }

        public <R> boolean equalsContinuousInteraction(RayTraceFunction function) {
            return function.equals(this.partHit.getContinuousInteraction());
        }
    }

    public static class MatrixTransformation {
        private final MatrixTransformationType type;
        private float x;
        private float y;
        private float z;
        private float angle;

        public MatrixTransformation(MatrixTransformationType type, float x, float y, float z) {
            this.type = type;
            this.x = x;
            this.y = y;
            this.z = z;
        }

        public MatrixTransformation(MatrixTransformationType type, float x, float y, float z, float angle) {
            this(type, x, y, z);
            this.angle = angle;
        }

        public static MatrixTransformation createTranslation(float x, float y, float z) {
            return new MatrixTransformation(MatrixTransformationType.TRANSLATION, x, y, z);
        }

        public static MatrixTransformation createRotation(Vector3f axis, float angle) {
            return new MatrixTransformation(MatrixTransformationType.ROTATION, axis.x(), axis.y(), axis.z(), angle);
        }

        public static MatrixTransformation createScale(float x, float y, float z) {
            return new MatrixTransformation(MatrixTransformationType.SCALE, x, y, z);
        }

        public static MatrixTransformation createScale(float xyz) {
            return new MatrixTransformation(MatrixTransformationType.SCALE, xyz, xyz, xyz);
        }

        public void transform(Matrix4f matrix) {
            PoseStack matrixStack = new PoseStack();
            switch (this.type) {
                case ROTATION: {
                    matrixStack.mulPose(Axis.of((Vector3f)new Vector3f(this.x, this.y, this.z)).rotationDegrees(this.angle));
                    break;
                }
                case TRANSLATION: {
                    matrixStack.translate(this.x, this.y, this.z);
                    break;
                }
                case SCALE: {
                    matrixStack.scale(this.x, this.y, this.z);
                    break;
                }
            }
            matrix.mul((Matrix4fc)matrixStack.last().pose());
        }

        private static enum MatrixTransformationType {
            TRANSLATION,
            ROTATION,
            SCALE;

        }
    }

    public static class RayTracePart {
        private final ItemStack partStack;
        private final AABB partBox;
        private final ISpecialModel model;
        private final RayTraceFunction continuousInteraction;

        public RayTracePart(ItemStack partStack, @Nullable RayTraceFunction continuousInteraction) {
            this(partStack, null, null, continuousInteraction);
        }

        public RayTracePart(AABB partBox, @Nullable RayTraceFunction continuousInteraction) {
            this(ItemStack.EMPTY, partBox, null, continuousInteraction);
        }

        public RayTracePart(ISpecialModel model, @Nullable RayTraceFunction continuousInteraction) {
            this(ItemStack.EMPTY, null, model, continuousInteraction);
        }

        public RayTracePart(AABB partBox) {
            this(ItemStack.EMPTY, partBox, null, null);
        }

        private RayTracePart(ItemStack partStack, @Nullable AABB partBox, @Nullable ISpecialModel model, @Nullable RayTraceFunction continuousInteraction) {
            this.partStack = partStack;
            this.partBox = partBox;
            this.model = model;
            this.continuousInteraction = continuousInteraction;
        }

        public ItemStack getStack() {
            return this.partStack;
        }

        @Nullable
        public AABB getBox() {
            return this.partBox;
        }

        @Nullable
        public ISpecialModel getModel() {
            return this.model;
        }

        public RayTraceFunction getContinuousInteraction() {
            return this.continuousInteraction;
        }
    }

    public static class TriangleRayTraceList {
        private final List<TriangleRayTrace> triangles;
        private final BiFunction<RayTracePart, Entity, Matrix4f> matrixFactory;

        public TriangleRayTraceList(List<TriangleRayTrace> triangles) {
            this(triangles, null);
        }

        public TriangleRayTraceList(List<TriangleRayTrace> triangles, @Nullable BiFunction<RayTracePart, Entity, Matrix4f> matrixFactory) {
            this.triangles = triangles;
            this.matrixFactory = matrixFactory;
        }

        @Nullable
        public Matrix4f getDynamicMatrix(RayTracePart part, Entity entity) {
            return this.matrixFactory != null ? this.matrixFactory.apply(part, entity) : null;
        }

        public List<TriangleRayTrace> getTrianglesAllocated(RayTracePart part, Entity entity) {
            if (this.matrixFactory == null) {
                return this.triangles;
            }
            java.util.List triangles = Lists.newArrayList();
            Matrix4f matrix = this.matrixFactory.apply(part, entity);
            Iterator<TriangleRayTrace> iterator = this.triangles.iterator();
            while (iterator.hasNext()) {
                TriangleRayTrace triangle = iterator.next();
                triangles.add(new TriangleRayTrace(EntityRayTracer.getTransformedTriangle(triangle.getData(), matrix)));
            }
            return triangles;
        }

        public List<TriangleRayTrace> getTriangles() {
            return this.triangles;
        }
    }

    public static class TriangleRayTrace {
        private final float[] data;

        public TriangleRayTrace(float[] data) {
            this.data = data;
        }

        public float[] getData() {
            return this.data;
        }

        public void draw(PoseStack matrixStack, VertexConsumer builder, float red, float green, float blue, float alpha) {
            Matrix4f pose = matrixStack.last().pose();
            builder.vertex(pose, this.data[6], this.data[7], this.data[8]).color(red, green, blue, alpha).normal(0.0f, 1.0f, 0.0f).endVertex();
            builder.vertex(pose, this.data[0], this.data[1], this.data[2]).color(red, green, blue, alpha).normal(0.0f, 1.0f, 0.0f).endVertex();
            builder.vertex(pose, this.data[0], this.data[1], this.data[2]).color(red, green, blue, alpha).normal(0.0f, 1.0f, 0.0f).endVertex();
            builder.vertex(pose, this.data[3], this.data[4], this.data[5]).color(red, green, blue, alpha).normal(0.0f, 1.0f, 0.0f).endVertex();
            builder.vertex(pose, this.data[3], this.data[4], this.data[5]).color(red, green, blue, alpha).normal(0.0f, 1.0f, 0.0f).endVertex();
            builder.vertex(pose, this.data[6], this.data[7], this.data[8]).color(red, green, blue, alpha).normal(0.0f, 1.0f, 0.0f).endVertex();
        }
    }

    public static interface IRayTraceTransforms {
        public void load(EntityRayTracer var1, List<MatrixTransformation> var2, HashMap<RayTracePart, List<MatrixTransformation>> var3);
    }

    private static class RayTraceResultTriangle {
        private static final float EPSILON = 1.0E-6f;
        private final float x;
        private final float y;
        private final float z;
        private final RayTracePart part;
        private double distance;

        public RayTraceResultTriangle(RayTracePart part, float x, float y, float z) {
            this.part = part;
            this.x = x;
            this.y = y;
            this.z = z;
        }

        public Vec3 getHit() {
            return new Vec3((double)this.x, (double)this.y, (double)this.z);
        }

        public RayTracePart getPart() {
            return this.part;
        }

        public double calculateAndSaveDistance(Vec3 eyeVec) {
            this.distance = eyeVec.distanceTo(this.getHit());
            return this.distance;
        }

        public double getDistance() {
            return this.distance;
        }

        public static RayTraceResultTriangle calculateIntercept(float[] eyes, float[] direction, Vec3 posEntity, float[] data, RayTracePart part) {
            float qvecZ;
            float qvecY;
            float qvecX;
            float v;
            float inv_det;
            float tvecZ;
            float tvecY;
            float tvecX;
            float u;
            float vec1x = data[3] + (float)posEntity.x;
            float vec0x = data[0] + (float)posEntity.x;
            float edge1x = vec1x - vec0x;
            float vec2z = data[8] + (float)posEntity.z;
            float vec0z = data[2] + (float)posEntity.z;
            float edge2z = vec2z - vec0z;
            float vec2y = data[7] + (float)posEntity.y;
            float vec0y = data[1] + (float)posEntity.y;
            float edge2y = vec2y - vec0y;
            float pvecX = direction[1] * edge2z - direction[2] * edge2y;
            float vec1y = data[4] + (float)posEntity.y;
            float edge1y = vec1y - vec0y;
            float vec2x = data[6] + (float)posEntity.x;
            float edge2x = vec2x - vec0x;
            float pvecY = direction[2] * edge2x - direction[0] * edge2z;
            float vec1z = data[5] + (float)posEntity.z;
            float edge1z = vec1z - vec0z;
            float pvecZ = direction[0] * edge2y - direction[1] * edge2x;
            float det = edge1x * pvecX + edge1y * pvecY + edge1z * pvecZ;
            if ((det <= -1.0E-6f || det >= 1.0E-6f) && (u = ((tvecX = eyes[0] - vec0x) * pvecX + (tvecY = eyes[1] - vec0y) * pvecY + (tvecZ = eyes[2] - vec0z) * pvecZ) * (inv_det = 1.0f / det)) >= 0.0f && u <= 1.0f && (v = (direction[0] * (qvecX = tvecY * edge1z - tvecZ * edge1y) + direction[1] * (qvecY = tvecZ * edge1x - tvecX * edge1z) + direction[2] * (qvecZ = tvecX * edge1y - tvecY * edge1x)) * inv_det) >= 0.0f && u + v <= 1.0f && inv_det * (edge2x * qvecX + edge2y * qvecY + edge2z * qvecZ) > 1.0E-6f) {
                return new RayTraceResultTriangle(part, edge1x * u + edge2x * v + vec0x, edge1y * u + edge2y * v + vec0y, edge1z * u + edge2z * v + vec0z);
            }
            return null;
        }
    }
}
