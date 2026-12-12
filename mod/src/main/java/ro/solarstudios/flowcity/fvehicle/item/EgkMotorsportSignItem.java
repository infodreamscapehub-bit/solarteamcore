package ro.solarstudios.flowcity.fvehicle.item;

import ro.solarstudios.flowcity.fvehicle.block.EgkMotorsportSignBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import ro.solarstudios.flowcity.fvehicle.compat.HotbarToast;

public class EgkMotorsportSignItem
extends BlockItem {
    public EgkMotorsportSignItem(Block block, Item.Properties properties) {
        super(block, properties);
    }

    public InteractionResult place(BlockPlaceContext context) {
        BlockPos anchorPos = context.getClickedPos();
        Direction facing = EgkMotorsportSignBlock.resolvePlacementFacing(context);
        Level level = context.getLevel();
        if (EgkMotorsportSignBlock.canPlaceSignAt((LevelReader)level, anchorPos, facing, context)) {
            return super.place(context);
        }
        if (!level.isClientSide() && context.getPlayer() != null) {
            HotbarToast.warning((Player)context.getPlayer(), (Component)Component.translatable((String)"message.vehicle.egk_motorsport_sign.no_space"));
        }
        return InteractionResult.FAIL;
    }
}
