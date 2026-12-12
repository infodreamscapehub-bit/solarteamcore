package ro.solarstudios.flowcity.fvehicle.block;

import ro.solarstudios.flowcity.fvehicle.client.util.ClientTooltipHelper;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

public abstract class ObjectEntityBlock
extends BaseEntityBlock {
    public ObjectEntityBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    public void appendHoverText(ItemStack stack, @Nullable BlockGetter reader, List<Component> list, TooltipFlag flag) {
        ObjectEntityBlock.appendHoverText((Block)this, stack, reader, list, flag);
    }

    public static void appendHoverText(Block block, ItemStack stack, @Nullable BlockGetter reader, List<Component> list, TooltipFlag flag) {
        DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> ClientTooltipHelper.addTooltip(list, block.getDescriptionId() + ".info"));
    }
}
