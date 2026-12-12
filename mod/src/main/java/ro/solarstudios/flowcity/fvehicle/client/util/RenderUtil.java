package ro.solarstudios.flowcity.fvehicle.client.util;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.SheetedDecalTextureGenerator;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.WeakHashMap;
import java.util.stream.Collectors;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.ForgeHooksClient;

@OnlyIn(value=Dist.CLIENT)
public class RenderUtil {
    private static final Map<BakedModel, DamagedWheelQuads> DAMAGED_WHEEL_CACHE = Collections.synchronizedMap(new WeakHashMap());

    public static void drawTexturedModalRect(double x, double y, int textureX, int textureY, double width, double height) {
        Tesselator tessellator = Tesselator.getInstance();
        BufferBuilder bufferbuilder = tessellator.getBuilder();
        bufferbuilder.vertex(x, y + height, 0.0).uv((float)textureX * 0.00390625f, (float)((double)textureY + height) * 0.00390625f).endVertex();
        bufferbuilder.vertex(x + width, y + height, 0.0).uv((float)((double)textureX + width) * 0.00390625f, (float)((double)textureY + height) * 0.00390625f).endVertex();
        bufferbuilder.vertex(x + width, y, 0.0).uv((float)((double)textureX + width) * 0.00390625f, (float)textureY * 0.00390625f).endVertex();
        bufferbuilder.vertex(x + 0.0, y, 0.0).uv((float)textureX * 0.00390625f, (float)textureY * 0.00390625f).endVertex();
        tessellator.end();
    }

    public static void drawGradientRectHorizontal(int left, int top, int right, int bottom, int leftColor, int rightColor) {
        float redStart = (float)(leftColor >> 24 & 0xFF) / 255.0f;
        float greenStart = (float)(leftColor >> 16 & 0xFF) / 255.0f;
        float blueStart = (float)(leftColor >> 8 & 0xFF) / 255.0f;
        float alphaStart = (float)(leftColor & 0xFF) / 255.0f;
        float redEnd = (float)(rightColor >> 24 & 0xFF) / 255.0f;
        float greenEnd = (float)(rightColor >> 16 & 0xFF) / 255.0f;
        float blueEnd = (float)(rightColor >> 8 & 0xFF) / 255.0f;
        float alphaEnd = (float)(rightColor & 0xFF) / 255.0f;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        Tesselator tessellator = Tesselator.getInstance();
        BufferBuilder bufferbuilder = tessellator.getBuilder();
        bufferbuilder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        bufferbuilder.vertex((double)right, (double)top, 0.0).color(greenEnd, blueEnd, alphaEnd, redEnd).endVertex();
        bufferbuilder.vertex((double)left, (double)top, 0.0).color(greenStart, blueStart, alphaStart, redStart).endVertex();
        bufferbuilder.vertex((double)left, (double)bottom, 0.0).color(greenStart, blueStart, alphaStart, redStart).endVertex();
        bufferbuilder.vertex((double)right, (double)bottom, 0.0).color(greenEnd, blueEnd, alphaEnd, redEnd).endVertex();
        tessellator.end();
        RenderSystem.disableBlend();
    }

    public static BakedModel getModel(ItemStack stack) {
        return Minecraft.getInstance().getItemRenderer().getItemModelShaper().getItemModel(stack);
    }

    public static void renderColoredModel(BakedModel model, ItemDisplayContext transformType, boolean leftInteractionHanded, PoseStack matrixStack, MultiBufferSource renderTypeBuffer, int color, int lightTexture, int overlayTexture) {
        matrixStack.pushPose();
        ForgeHooksClient.handleCameraTransforms((PoseStack)matrixStack, (BakedModel)model, (ItemDisplayContext)transformType, (boolean)leftInteractionHanded);
        matrixStack.translate(-0.5, -0.5, -0.5);
        if (!model.isCustomRenderer()) {
            VertexConsumer vertexBuilder = renderTypeBuffer.getBuffer(Sheets.cutoutBlockSheet());
            RenderUtil.renderModel(model, ItemStack.EMPTY, color, lightTexture, overlayTexture, matrixStack, vertexBuilder);
        }
        matrixStack.popPose();
    }

    public static void renderDamagedVehicleModel(BakedModel model, ItemDisplayContext transformType, boolean leftInteractionHanded, PoseStack matrixStack, int stage, int color, int lightTexture, int overlayTexture) {
        matrixStack.pushPose();
        ForgeHooksClient.handleCameraTransforms((PoseStack)matrixStack, (BakedModel)model, (ItemDisplayContext)transformType, (boolean)leftInteractionHanded);
        matrixStack.translate(-0.5, -0.5, -0.5);
        if (!model.isCustomRenderer()) {
            Minecraft mc = Minecraft.getInstance();
            PoseStack.Pose entry = matrixStack.last();
            SheetedDecalTextureGenerator vertexBuilder = new SheetedDecalTextureGenerator(mc.renderBuffers().crumblingBufferSource().getBuffer((RenderType)ModelBakery.DESTROY_TYPES.get(stage)), entry.pose(), entry.normal(), 1.0f);
            RenderUtil.renderModel(model, ItemStack.EMPTY, color, lightTexture, overlayTexture, matrixStack, (VertexConsumer)vertexBuilder);
        }
        matrixStack.popPose();
    }

    public static void renderModel(ItemStack stack, ItemDisplayContext transformType, boolean leftInteractionHanded, PoseStack matrixStack, MultiBufferSource renderTypeBuffer, int lightTexture, int overlayTexture, BakedModel model) {
        if (!stack.isEmpty()) {
            boolean tridentFlag;
            matrixStack.pushPose();
            boolean isGui = transformType == ItemDisplayContext.GUI;
            boolean bl = tridentFlag = isGui || transformType == ItemDisplayContext.GROUND || transformType == ItemDisplayContext.FIXED;
            if (stack.getItem() == Items.TRIDENT && tridentFlag) {
                model = Minecraft.getInstance().getModelManager().getModel(new ModelResourceLocation(new ResourceLocation("minecraft:trident"), "inventory"));
            }
            model = ForgeHooksClient.handleCameraTransforms((PoseStack)matrixStack, (BakedModel)model, (ItemDisplayContext)transformType, (boolean)leftInteractionHanded);
            matrixStack.translate(-0.5, -0.5, -0.5);
            if (!model.isCustomRenderer() && (stack.getItem() != Items.TRIDENT || tridentFlag)) {
                RenderType renderType = ItemBlockRenderTypes.getRenderType((ItemStack)stack, (boolean)false);
                if (isGui && Objects.equals(renderType, Sheets.translucentCullBlockSheet())) {
                    renderType = Sheets.translucentCullBlockSheet();
                }
                VertexConsumer vertexBuilder = ItemRenderer.getFoilBuffer((MultiBufferSource)renderTypeBuffer, (RenderType)renderType, (boolean)true, (boolean)stack.hasFoil());
                RenderUtil.renderModel(model, stack, -1, lightTexture, overlayTexture, matrixStack, vertexBuilder);
            } else {
                Minecraft.getInstance().getItemRenderer().getBlockEntityRenderer().renderByItem(stack, transformType, matrixStack, renderTypeBuffer, lightTexture, overlayTexture);
            }
            matrixStack.popPose();
        }
    }

    private static void renderModel(BakedModel model, ItemStack stack, int color, int lightTexture, int overlayTexture, PoseStack matrixStack, VertexConsumer vertexBuilder) {
        RandomSource random = RandomSource.create();
        Direction[] directionArray = Direction.values();
        int n = directionArray.length;
        int n2 = 0;
        while (true) {
            if (n2 >= n) {
                random.setSeed(42L);
                RenderUtil.renderQuads(matrixStack, vertexBuilder, model.getQuads(null, null, random), stack, color, lightTexture, overlayTexture);
                return;
            }
            Direction direction = directionArray[n2];
            random.setSeed(42L);
            RenderUtil.renderQuads(matrixStack, vertexBuilder, model.getQuads(null, direction, random), stack, color, lightTexture, overlayTexture);
            ++n2;
        }
    }

    private static void renderQuads(PoseStack matrixStack, VertexConsumer vertexBuilder, List<BakedQuad> quads, ItemStack stack, int color, int lightTexture, int overlayTexture) {
        boolean useItemColor = !stack.isEmpty() && color == -1;
        PoseStack.Pose entry = matrixStack.last();
        Iterator<BakedQuad> iterator = quads.iterator();
        while (iterator.hasNext()) {
            BakedQuad quad = iterator.next();
            int tintColor = 0xFFFFFF;
            if (quad.isTinted()) {
                tintColor = useItemColor ? Minecraft.getInstance().getItemColors().getColor(stack, quad.getTintIndex()) : color;
            }
            float red = (float)(tintColor >> 16 & 0xFF) / 255.0f;
            float green = (float)(tintColor >> 8 & 0xFF) / 255.0f;
            float blue = (float)(tintColor & 0xFF) / 255.0f;
            vertexBuilder.putBulkData(entry, quad, new float[]{1.0f, 1.0f, 1.0f, 1.0f}, red, green, blue, new int[]{lightTexture, lightTexture, lightTexture, lightTexture}, overlayTexture, true);
        }
        return;
    }

    public static List<Component> lines(FormattedText text, int maxWidth) {
        List lines = Minecraft.getInstance().font.getSplitter().splitLines(text, maxWidth, Style.EMPTY);
        return lines.stream().map(t -> Component.literal((String)t.getString()).withStyle(ChatFormatting.GRAY)).collect(Collectors.toList());
    }

    public static boolean canRenderDamagedWheelModel(@Nullable BakedModel model) {
        if (model == null || model.isCustomRenderer()) {
            return false;
        }
        DamagedWheelQuads split = DAMAGED_WHEEL_CACHE.computeIfAbsent(model, RenderUtil::splitDamagedWheelQuads);
        return !split.flatTireQuads().isEmpty() && !split.rimQuads().isEmpty();
    }

    public static boolean renderDamagedWheelModel(@Nullable BakedModel model, PoseStack matrixStack, MultiBufferSource renderTypeBuffer, int color, int lightTexture, int overlayTexture, float spinDegrees, boolean flipY180) {
        if (model == null || model.isCustomRenderer()) {
            return false;
        }
        DamagedWheelQuads split = DAMAGED_WHEEL_CACHE.computeIfAbsent(model, RenderUtil::splitDamagedWheelQuads);
        if (split.flatTireQuads().isEmpty() || split.rimQuads().isEmpty()) {
            return false;
        }
        VertexConsumer vertexBuilder = renderTypeBuffer.getBuffer(Sheets.cutoutBlockSheet());
        matrixStack.pushPose();
        matrixStack.translate(0.0, -0.059375, 0.0);
        if (flipY180) {
            matrixStack.mulPose(Axis.YP.rotationDegrees(180.0f));
        }
        matrixStack.translate(-0.5, -0.5, -0.5);
        RenderUtil.renderQuads(matrixStack, vertexBuilder, split.flatTireQuads(), ItemStack.EMPTY, -1, lightTexture, overlayTexture);
        matrixStack.popPose();
        matrixStack.pushPose();
        matrixStack.translate(0.0, -0.059375, 0.0);
        if (Math.abs(spinDegrees) > 1.0E-4f) {
            matrixStack.mulPose(Axis.XP.rotationDegrees(spinDegrees));
        }
        if (flipY180) {
            matrixStack.mulPose(Axis.YP.rotationDegrees(180.0f));
        }
        matrixStack.translate(-0.5, -0.5, -0.5);
        RenderUtil.renderQuads(matrixStack, vertexBuilder, split.rimQuads(), ItemStack.EMPTY, color, lightTexture, overlayTexture);
        matrixStack.popPose();
        return true;
    }

    private static DamagedWheelQuads splitDamagedWheelQuads(BakedModel model) {
        ArrayList allQuads = new ArrayList();
        RandomSource random = RandomSource.create();
        for (Direction direction : Direction.values()) {
            random.setSeed(42L);
            allQuads.addAll(model.getQuads(null, direction, random));
        }
        random.setSeed(42L);
        allQuads.addAll(model.getQuads(null, null, random));
        if (allQuads.isEmpty()) {
            return new DamagedWheelQuads(Collections.emptyList(), Collections.emptyList());
        }
        ArrayList<BakedQuad> flatTireQuads = new ArrayList<BakedQuad>();
        ArrayList<BakedQuad> rimQuads = new ArrayList<BakedQuad>();
        float tireRadiusThreshold = 0.23875f;
        float rimBottom = 0.328125f;
        Iterator iterator = allQuads.iterator();
        while (iterator.hasNext()) {
            BakedQuad quad = (BakedQuad)iterator.next();
            int[] verts = quad.getVertices();
            if (verts == null || verts.length < 32) {
                rimQuads.add(quad);
                continue;
            }
            float maxRadius = 0.0f;
            for (int v = 0; v < 4; ++v) {
                float z;
                int base = v * 8;
                float y = Float.intBitsToFloat(verts[base + 1]) - 0.5f;
                float r = (float)Math.hypot(y, z = Float.intBitsToFloat(verts[base + 2]) - 0.5f);
                if (!(r > maxRadius)) continue;
                maxRadius = r;
            }
            if (!quad.isTinted() && maxRadius > tireRadiusThreshold) {
                int[] flatVerts = (int[])verts.clone();
                for (int v = 0; v < 4; ++v) {
                    int base = v * 8;
                    float x = Float.intBitsToFloat(flatVerts[base]);
                    float y = Float.intBitsToFloat(flatVerts[base + 1]);
                    float load = Math.max(0.0f, rimBottom - y);
                    if (!(load > 0.0f)) continue;
                    x = 0.5f + (x - 0.5f) * (1.0f + 2.2f * load);
                    flatVerts[base] = Float.floatToRawIntBits(x);
                    flatVerts[base + 1] = Float.floatToRawIntBits(y += 0.76f * load);
                }
                flatTireQuads.add(new BakedQuad(flatVerts, quad.getTintIndex(), quad.getDirection(), quad.getSprite(), quad.isShade()));
                continue;
            }
            rimQuads.add(quad);
        }
        return new DamagedWheelQuads(flatTireQuads, rimQuads);
    }

    private record DamagedWheelQuads(List<BakedQuad> flatTireQuads, List<BakedQuad> rimQuads) {
    }
}
