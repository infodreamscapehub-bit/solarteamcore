package ro.solarstudios.flowcity.gear;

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

/** Modelul 3D al vestelor tactice (client): cuburi suplimentare pe corp si umeri, peste scheletul HumanoidModel. */
@Mod.EventBusSubscriber(modid = FlowCity.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class TacModels {
    private TacModels() {}

    private static final ModelLayerLocation[] LAYERS = {
        new ModelLayerLocation(new ResourceLocation(FlowCity.MODID, "tacvest_light"), "main"),
        new ModelLayerLocation(new ResourceLocation(FlowCity.MODID, "tacvest_medium"), "main"),
        new ModelLayerLocation(new ResourceLocation(FlowCity.MODID, "tacvest_heavy"), "main"),
    };
    private static final HumanoidModel<LivingEntity>[] CACHE = newCache();

    @SuppressWarnings("unchecked")
    private static HumanoidModel<LivingEntity>[] newCache() {
        return new HumanoidModel[3];
    }

    @SubscribeEvent
    public static void layers(EntityRenderersEvent.RegisterLayerDefinitions e) {
        for (int t = 0; t < LAYERS.length; t++) {
            final int tier = t;
            e.registerLayerDefinition(LAYERS[t], () -> definition(tier));
        }
    }

    private static LayerDefinition definition(int tier) {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0f);
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("right_leg", CubeListBuilder.create(), PartPose.offset(-1.9f, 12f, 0f));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create(), PartPose.offset(1.9f, 12f, 0f));
        root.addOrReplaceChild("body", cubes(tier, "body"), PartPose.ZERO);
        root.addOrReplaceChild("right_arm", cubes(tier, "right_arm"), PartPose.offset(-5f, 2f, 0f));
        root.addOrReplaceChild("left_arm", cubes(tier, "left_arm"), PartPose.offset(5f, 2f, 0f));
        return LayerDefinition.create(mesh, TacLayouts.TEX, TacLayouts.TEX);
    }

    private static CubeListBuilder cubes(int tier, String part) {
        CubeListBuilder b = CubeListBuilder.create();
        for (TacLayouts.Cube c : TacLayouts.TIERS[tier]) {
            if (!c.part().equals(part)) continue;
            b.texOffs(c.u(), c.v()).addBox(c.x(), c.y(), c.z(), c.w(), c.h(), c.d(), new CubeDeformation(c.infl()));
        }
        return b;
    }

    /** Modelul copt al unei trepte (0 usoara, 1 medie, 2 grea), cache-uit. */
    public static HumanoidModel<?> model(int tier) {
        HumanoidModel<LivingEntity> m = CACHE[tier];
        if (m == null) {
            m = new HumanoidModel<>(Minecraft.getInstance().getEntityModels().bakeLayer(LAYERS[tier]));
            CACHE[tier] = m;
        }
        return m;
    }
}
