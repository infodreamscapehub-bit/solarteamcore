package ro.solarstudios.flowcity.fvehicle.client.render.tileentity;

import ro.solarstudios.flowcity.fvehicle.block.EgkMotorsportSignBlock;
import ro.solarstudios.flowcity.fvehicle.client.render.tileentity.EgkMotorsportSignBlockModel;
import ro.solarstudios.flowcity.fvehicle.tileentity.EgkMotorsportSignBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.state.properties.Property;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoBlockRenderer;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

public class EgkMotorsportSignBlockRenderer
extends GeoBlockRenderer<EgkMotorsportSignBlockEntity> {
    public EgkMotorsportSignBlockRenderer(BlockEntityRendererProvider.Context context) {
        super((GeoModel)new EgkMotorsportSignBlockModel());
        this.addRenderLayer((GeoRenderLayer)new AutoGlowingGeoLayer<EgkMotorsportSignBlockEntity>((GeoRenderer)this){

            public void render(PoseStack poseStack, EgkMotorsportSignBlockEntity animatable, BakedGeoModel bakedModel, RenderType renderType, MultiBufferSource bufferSource, VertexConsumer buffer, float partialTick, int packedLight, int packedOverlay) {
                if (animatable.getLevel() != null && animatable.getBlockState().hasProperty((Property)EgkMotorsportSignBlock.LIT) && !((Boolean)animatable.getBlockState().getValue((Property)EgkMotorsportSignBlock.LIT)).booleanValue()) {
                    return;
                }
                super.render(poseStack, (GeoAnimatable)animatable, bakedModel, renderType, bufferSource, buffer, partialTick, packedLight, packedOverlay);
            }
        });
    }
}
