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
            if (!((Boolean)state.getValue((Property)BoostRampBlock.STACKED)).booleanValue()) {
                context.getLevel().setBlockAndUpdate(context.getClickedPos(), (BlockState)((BlockState)block.defaultBlockState().setValue((Property)BoostRampBlock.DIRECTION, (Comparable)((Direction)state.getValue((Property)BoostRampBlock.DIRECTION)))).setValue((Property)BoostRampBlock.STACKED, (Comparable)Boolean.valueOf(true)));
            }
            return InteractionResult.SUCCESS;
        }
        return super.onItemUseFirst(stack, context);
    }
}
