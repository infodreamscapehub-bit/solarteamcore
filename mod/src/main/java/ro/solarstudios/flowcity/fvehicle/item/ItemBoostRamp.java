package ro.solarstudios.flowcity.fvehicle.item;

import ro.solarstudios.flowcity.fvehicle.block.BoostRampBlock;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

public class ItemBoostRamp
extends BlockItem {
    public ItemBoostRamp(Block block) {
        super(block, new Item.Properties());
    }

    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        BlockState state;
        Block block;
        if (context.getClickedFace() == Direction.UP && (block = (state = context.getLevel().getBlockState(context.getClickedPos())).getBlock()) instanceof BoostRampBlock) {
            if (!((Boolean)state.getValue(BoostRampBlock.STACKED)).booleanValue()) {
                context.getLevel().setBlockAndUpdate(context.getClickedPos(), (BlockState)((BlockState)block.defaultBlockState().setValue(BoostRampBlock.DIRECTION, ((Direction)state.getValue(BoostRampBlock.DIRECTION)))).setValue(BoostRampBlock.STACKED, Boolean.valueOf(true)));
            }
            return InteractionResult.SUCCESS;
        }
        return super.onItemUseFirst(stack, context);
    }
}
