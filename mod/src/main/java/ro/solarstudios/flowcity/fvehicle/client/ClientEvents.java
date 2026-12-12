package ro.solarstudios.flowcity.fvehicle.client;

import ro.solarstudios.flowcity.fvehicle.block.FluidPumpBlock;
import ro.solarstudios.flowcity.fvehicle.client.EntityRayTracer;
import ro.solarstudios.flowcity.fvehicle.client.network.ClientPlayHandler;
import ro.solarstudios.flowcity.fvehicle.client.render.VehicleGeoModel;
import ro.solarstudios.flowcity.fvehicle.client.util.VehicleAssetHelper;
import ro.solarstudios.flowcity.fvehicle.init.ModBlocks;
import ro.solarstudios.flowcity.fvehicle.init.ModItems;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderHighlightEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public class ClientEvents {
    @SubscribeEvent
    public void onClientDisconnect(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientPlayHandler.clearPendingGeoChunks();
        VehicleAssetHelper.reset();
        VehicleGeoModel.clearAllCaches();
    }

    @SubscribeEvent
    public void renderCustomBlockHighlights(RenderHighlightEvent.Block event) {
        FluidPumpBlock fluidPumpBlock;
        BlockPos pos;
        BlockHitResult target = event.getTarget();
        Entity entity = event.getCamera().getEntity();
        if (!(entity instanceof Player)) {
            return;
        }
        Player player = (Player)entity;
        Level world = player.level();
        BlockState state = world.getBlockState(pos = target.getBlockPos());
        if (state.getBlock() == ModBlocks.FLUID_PUMP.get() && player.getMainHandItem().getItem() == ModItems.WRENCH.get() && (fluidPumpBlock = (FluidPumpBlock)state.getBlock()).isLookingAtHousing(state, target.getLocation().add((double)(-pos.getX()), (double)(-pos.getY()), (double)(-pos.getZ())))) {
            event.setCanceled(true);
            VoxelShape baseShape = FluidPumpBlock.PUMP_BOX[((Direction)state.getValue((Property)FluidPumpBlock.DIRECTION)).getOpposite().get3DDataValue()];
            VertexConsumer builder = event.getMultiBufferSource().getBuffer(RenderType.lines());
            PoseStack matrixStack = event.getPoseStack();
            matrixStack.pushPose();
            Vec3 position = event.getCamera().getPosition();
            matrixStack.translate(-position.x, -position.y, -position.z);
            matrixStack.translate((float)pos.getX(), (float)pos.getY(), (float)pos.getZ());
            EntityRayTracer.renderShape(matrixStack, builder, baseShape, 0.0f, 1.0f, 0.0f, 1.0f);
            EntityRayTracer.renderShape(matrixStack, builder, fluidPumpBlock.getPipeShape(state, (BlockGetter)world, pos), 0.0f, 0.0f, 0.0f, 0.4f);
            matrixStack.popPose();
        }
    }

    private void boxRenderGlStart() {
    }

    private void boxRenderGlEnd() {
    }
}
