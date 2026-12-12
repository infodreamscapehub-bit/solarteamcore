package ro.solarstudios.flowcity.fvehicle.block;

import ro.solarstudios.flowcity.fvehicle.block.RotatedObjectBlock;
import ro.solarstudios.flowcity.fvehicle.tileentity.WorkstationTileEntity;
import ro.solarstudios.flowcity.fvehicle.util.VoxelShapeHelper;
import java.util.ArrayList;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.network.NetworkHooks;

public class WorkstationBlock
extends RotatedObjectBlock {
    private static final VoxelShape SHAPE = (VoxelShape)Util.make(() -> {
        ArrayList<VoxelShape> shapes = new ArrayList<VoxelShape>();
        shapes.add(Block.box((double)0.0, (double)1.0, (double)0.0, (double)16.0, (double)16.0, (double)16.0));
        shapes.add(Block.box((double)1.0, (double)0.0, (double)1.0, (double)3.0, (double)1.0, (double)3.0));
        shapes.add(Block.box((double)1.0, (double)0.0, (double)13.0, (double)3.0, (double)1.0, (double)15.0));
        shapes.add(Block.box((double)13.0, (double)0.0, (double)1.0, (double)15.0, (double)1.0, (double)3.0));
        shapes.add(Block.box((double)13.0, (double)0.0, (double)13.0, (double)15.0, (double)1.0, (double)15.0));
        return VoxelShapeHelper.combineAll(shapes);
    });

    public WorkstationBlock() {
        super(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(1.0f));
    }

    public VoxelShape getShape(BlockState state, BlockGetter reader, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    public InteractionResult use(BlockState state, Level world, BlockPos pos, Player playerEntity, InteractionHand hand, BlockHitResult result) {
        BlockEntity tileEntity;
        if (!world.isClientSide && (tileEntity = world.getBlockEntity(pos)) instanceof MenuProvider) {
            NetworkHooks.openScreen((ServerPlayer)((ServerPlayer)playerEntity), (MenuProvider)((MenuProvider)tileEntity), (BlockPos)pos);
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.SUCCESS;
    }

    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WorkstationTileEntity(pos, state);
    }
}
