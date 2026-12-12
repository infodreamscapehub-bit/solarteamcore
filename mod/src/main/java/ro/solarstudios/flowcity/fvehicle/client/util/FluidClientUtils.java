package ro.solarstudios.flowcity.fvehicle.client.util;

import ro.solarstudios.flowcity.fvehicle.util.FluidUtils;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.ForgeHooksClient;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.templates.FluidTank;
import net.minecraftforge.registries.ForgeRegistries;
import org.joml.Matrix4f;

@OnlyIn(value=Dist.CLIENT)
public class FluidClientUtils {
    private static final Map<ResourceLocation, Integer> CACHE_FLUID_COLOR = new HashMap<ResourceLocation, Integer>();

    public static void clearCacheFluidColor() {
        CACHE_FLUID_COLOR.clear();
    }

    public static int getAverageFluidColor(Fluid fluid) {
        ResourceLocation key = ForgeRegistries.FLUIDS.getKey(fluid);
        Integer cachedColor = CACHE_FLUID_COLOR.get(key);
        if (cachedColor != null) {
            return cachedColor;
        }
        int fluidColor = -1;
        TextureAtlasSprite sprite = (TextureAtlasSprite)Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(IClientFluidTypeExtensions.of((Fluid)fluid).getStillTexture());
        if (sprite != null) {
            long totalRed = 0L;
            long totalGreen = 0L;
            long totalBlue = 0L;
            int pixelCount = sprite.contents().width() * sprite.contents().height();
            for (int i = 0; i < sprite.contents().height(); ++i) {
                for (int j = 0; j < sprite.contents().width(); ++j) {
                    int color = sprite.getPixelRGBA(0, j, i);
                    int red = color & 0xFF;
                    int green = color >> 8 & 0xFF;
                    int blue = color >> 16 & 0xFF;
                    totalRed += (long)(red * red);
                    totalGreen += (long)(green * green);
                    totalBlue += (long)(blue * blue);
                }
            }
            fluidColor = ((int)Math.sqrt(totalRed / (long)pixelCount) & 0xFF) << 16 | ((int)Math.sqrt(totalGreen / (long)pixelCount) & 0xFF) << 8 | (int)Math.sqrt(totalBlue / (long)pixelCount) & 0xFF;
        }
        CACHE_FLUID_COLOR.put(key, fluidColor);
        return fluidColor;
    }

    public static void drawFluidTankInGUI(FluidStack fluid, double x, double y, double percent, int height) {
        if (fluid == null || fluid.isEmpty()) {
            return;
        }
        TextureAtlasSprite sprite = (TextureAtlasSprite)Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(IClientFluidTypeExtensions.of((Fluid)fluid.getFluid()).getStillTexture());
        if (sprite != null) {
            float minU = sprite.getU0();
            float maxU = sprite.getU1();
            float minV = sprite.getV0();
            float maxV = sprite.getV1();
            float deltaV = maxV - minV;
            double tankLevel = percent * (double)height;
            RenderSystem.setShaderTexture((int)0, (ResourceLocation)InventoryMenu.BLOCK_ATLAS);
            RenderSystem.enableBlend();
            int count = 1 + (int)Math.ceil(tankLevel) / 16;
            for (int i = 0; i < count; ++i) {
                double subHeight = Math.min(16.0, tankLevel - 16.0 * (double)i);
                double offsetY = (double)height - 16.0 * (double)i - subHeight;
                FluidClientUtils.drawQuad(x, y + offsetY, 16.0, subHeight, minU, (float)((double)maxV - (double)deltaV * (subHeight / 16.0)), maxU, maxV);
            }
            RenderSystem.disableBlend();
        }
    }

    private static void drawQuad(double x, double y, double width, double height, float minU, float minV, float maxU, float maxV) {
        Tesselator tessellator = Tesselator.getInstance();
        BufferBuilder buffer = tessellator.getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        buffer.vertex(x, y + height, 0.0).uv(minU, maxV).endVertex();
        buffer.vertex(x + width, y + height, 0.0).uv(maxU, maxV).endVertex();
        buffer.vertex(x + width, y, 0.0).uv(maxU, minV).endVertex();
        buffer.vertex(x, y, 0.0).uv(minU, minV).endVertex();
        tessellator.end();
    }

    public static void drawFluidInLevel(FluidTank tank, Level world, BlockPos pos, PoseStack matrixStack, MultiBufferSource renderTypeBuffer, float x, float y, float z, float width, float height, float depth, int light, FluidUtils.FluidSides sides) {
        if (tank.isEmpty()) {
            return;
        }
        TextureAtlasSprite sprite = ForgeHooksClient.getFluidSprites((BlockAndTintGetter)world, (BlockPos)pos, (FluidState)tank.getFluid().getFluid().defaultFluidState())[0];
        int waterColor = IClientFluidTypeExtensions.of((Fluid)tank.getFluid().getFluid()).getTintColor(world.getFluidState(pos), (BlockAndTintGetter)world, pos);
        float red = (float)(waterColor >> 16 & 0xFF) / 255.0f;
        float green = (float)(waterColor >> 8 & 0xFF) / 255.0f;
        float blue = (float)(waterColor & 0xFF) / 255.0f;
        float side = 0.9f;
        float minU = sprite.getU0();
        float maxU = Math.min(minU + (sprite.getU1() - minU) * depth, sprite.getU1());
        float minV = sprite.getV0();
        float maxV = Math.min(minV + (sprite.getV1() - minV) * height, sprite.getV1());
        VertexConsumer buffer = renderTypeBuffer.getBuffer(RenderType.translucent());
        Matrix4f matrix = matrixStack.last().pose();
        if (sides.test(Direction.WEST)) {
            buffer.vertex(matrix, x + width, y, z).color(red - 0.25f, green - 0.25f, blue - 0.25f, 1.0f).uv(maxU, minV).uv2(light).normal(0.0f, 1.0f, 0.0f).endVertex();
            buffer.vertex(matrix, x, y, z).color(red - 0.25f, green - 0.25f, blue - 0.25f, 1.0f).uv(minU, minV).uv2(light).normal(0.0f, 1.0f, 0.0f).endVertex();
            buffer.vertex(matrix, x, y + height, z).color(red - 0.25f, green - 0.25f, blue - 0.25f, 1.0f).uv(minU, maxV).uv2(light).normal(0.0f, 1.0f, 0.0f).endVertex();
            buffer.vertex(matrix, x + width, y + height, z).color(red - 0.25f, green - 0.25f, blue - 0.25f, 1.0f).uv(maxU, maxV).uv2(light).normal(0.0f, 1.0f, 0.0f).endVertex();
        }
        if (sides.test(Direction.EAST)) {
            buffer.vertex(matrix, x, y, z + depth).color(red - 0.25f, green - 0.25f, blue - 0.25f, 1.0f).uv(maxU, minV).uv2(light).normal(0.0f, 1.0f, 0.0f).endVertex();
            buffer.vertex(matrix, x + width, y, z + depth).color(red - 0.25f, green - 0.25f, blue - 0.25f, 1.0f).uv(minU, minV).uv2(light).normal(0.0f, 1.0f, 0.0f).endVertex();
            buffer.vertex(matrix, x + width, y + height, z + depth).color(red - 0.25f, green - 0.25f, blue - 0.25f, 1.0f).uv(minU, maxV).uv2(light).normal(0.0f, 1.0f, 0.0f).endVertex();
            buffer.vertex(matrix, x, y + height, z + depth).color(red - 0.25f, green - 0.25f, blue - 0.25f, 1.0f).uv(maxU, maxV).uv2(light).normal(0.0f, 1.0f, 0.0f).endVertex();
        }
        maxU = Math.min(minU + (sprite.getU1() - minU) * depth, sprite.getU1());
        if (sides.test(Direction.SOUTH)) {
            buffer.vertex(matrix, x + width, y, z + depth).color(red * side, green * side, blue * side, 1.0f).uv(maxU, minV).uv2(light).normal(0.0f, 1.0f, 0.0f).endVertex();
            buffer.vertex(matrix, x + width, y, z).color(red * side, green * side, blue * side, 1.0f).uv(minU, minV).uv2(light).normal(0.0f, 1.0f, 0.0f).endVertex();
            buffer.vertex(matrix, x + width, y + height, z).color(red * side, green * side, blue * side, 1.0f).uv(minU, maxV).uv2(light).normal(0.0f, 1.0f, 0.0f).endVertex();
            buffer.vertex(matrix, x + width, y + height, z + depth).color(red * side, green * side, blue * side, 1.0f).uv(maxU, maxV).uv2(light).normal(0.0f, 1.0f, 0.0f).endVertex();
        }
        if (sides.test(Direction.NORTH)) {
            buffer.vertex(matrix, x, y, z).color(red * side, green * side, blue * side, 1.0f).uv(minU, minV).uv2(light).normal(0.0f, 1.0f, 0.0f).endVertex();
            buffer.vertex(matrix, x, y, z + depth).color(red * side, green * side, blue * side, 1.0f).uv(maxU, minV).uv2(light).normal(0.0f, 1.0f, 0.0f).endVertex();
            buffer.vertex(matrix, x, y + height, z + depth).color(red * side, green * side, blue * side, 1.0f).uv(maxU, maxV).uv2(light).normal(0.0f, 1.0f, 0.0f).endVertex();
            buffer.vertex(matrix, x, y + height, z).color(red * side, green * side, blue * side, 1.0f).uv(minU, maxV).uv2(light).normal(0.0f, 1.0f, 0.0f).endVertex();
        }
        maxV = Math.min(minV + (sprite.getV1() - minV) * width, sprite.getV1());
        if (sides.test(Direction.UP)) {
            buffer.vertex(matrix, x, y + height, z).color(red, green, blue, 1.0f).uv(maxU, minV).uv2(light).normal(0.0f, 1.0f, 0.0f).endVertex();
            buffer.vertex(matrix, x, y + height, z + depth).color(red, green, blue, 1.0f).uv(minU, minV).uv2(light).normal(0.0f, 1.0f, 0.0f).endVertex();
            buffer.vertex(matrix, x + width, y + height, z + depth).color(red, green, blue, 1.0f).uv(minU, maxV).uv2(light).normal(0.0f, 1.0f, 0.0f).endVertex();
            buffer.vertex(matrix, x + width, y + height, z).color(red, green, blue, 1.0f).uv(maxU, maxV).uv2(light).normal(0.0f, 1.0f, 0.0f).endVertex();
        }
    }
}
