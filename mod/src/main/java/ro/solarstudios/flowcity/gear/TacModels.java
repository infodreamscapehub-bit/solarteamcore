package ro.solarstudios.flowcity.gear;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import ro.solarstudios.flowcity.FlowCity;

/** Modelele 3D ale vestelor (client): cuburile din TacCatalog pe corp si brate, peste scheletul HumanoidModel. */
@Mod.EventBusSubscriber(modid = FlowCity.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class TacModels {
    private static final Map<String, ModelLayerLocation> LAYERS = new HashMap<>();
    private static final Map<String, HumanoidModel<LivingEntity>> CACHE = new HashMap<>();

    /** Contor de randari (pentru /vestdebug pe client). */
    public static int rendered;

    private TacModels() {}

    public static void clear() {
        CACHE.clear();
    }

    private static ModelLayerLocation layer(String id) {
        return LAYERS.computeIfAbsent(id, k -> new ModelLayerLocation(new ResourceLocation(FlowCity.MODID, k), "main"));
    }

    @SubscribeEvent
    public static void layers(EntityRenderersEvent.RegisterLayerDefinitions e) {
        for (TacCatalog.Vest v : TacCatalog.VESTS) e.registerLayerDefinition(layer(v.id()), () -> definition(v));
    }

    private static LayerDefinition definition(TacCatalog.Vest v) {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0f);
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("right_leg", CubeListBuilder.create(), PartPose.offset(-1.9f, 12f, 0f));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create(), PartPose.offset(1.9f, 12f, 0f));
        root.addOrReplaceChild("body", cubes(v, "body"), PartPose.ZERO);
        root.addOrReplaceChild("right_arm", cubes(v, "right_arm"), PartPose.offset(-5f, 2f, 0f));
        root.addOrReplaceChild("left_arm", cubes(v, "left_arm"), PartPose.offset(5f, 2f, 0f));
        return LayerDefinition.create(mesh, TacCatalog.TEX, TacCatalog.TEX);
    }

    private static CubeListBuilder cubes(TacCatalog.Vest v, String part) {
        CubeListBuilder b = CubeListBuilder.create();
        for (TacCatalog.Cube c : v.cubes()) {
            if (!c.part().equals(part)) continue;
            b.texOffs(c.u(), c.v()).addBox(c.x(), c.y(), c.z(), c.w(), c.h(), c.d(), new CubeDeformation(c.infl()));
        }
        return b;
    }

    public static HumanoidModel<?> model(String id) {
        HumanoidModel<LivingEntity> m = CACHE.get(id);
        if (m == null) {
            m = new HumanoidModel<>(Minecraft.getInstance().getEntityModels().bakeLayer(layer(id)));
            CACHE.put(id, m);
        }
        return m;
    }
}
