package ro.solarstudios.flowcity.fvehicle.block;

import ro.solarstudios.flowcity.fvehicle.block.AbstractWallPaintingDummyBlock;
import ro.solarstudios.flowcity.fvehicle.block.HondaCbrPaintingBlock;
import ro.solarstudios.flowcity.fvehicle.block.WallPaintingPart;
import ro.solarstudios.flowcity.fvehicle.init.ModBlocks;
import ro.solarstudios.flowcity.fvehicle.init.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;

public class HondaCbrPaintingDummyBlock
extends AbstractWallPaintingDummyBlock<HondaCbrPaintingBlock.Part> {
    public static final EnumProperty<HondaCbrPaintingBlock.Part> PART = EnumProperty.create((String)"part", HondaCbrPaintingBlock.Part.class);

    public static BlockPos getCorePos(BlockPos pos, BlockState state) {
        return HondaCbrPaintingDummyBlock.resolveCorePos(pos, (Direction)state.getValue((Property)FACING), (WallPaintingPart)(state.getValue(PART)));
    }

    @Override
    protected EnumProperty<HondaCbrPaintingBlock.Part> getPartProperty() {
        return PART;
    }

    @Override
    protected HondaCbrPaintingBlock.Part getDefaultPart() {
        return HondaCbrPaintingBlock.Part.BOTTOM_RIGHT;
    }

    @Override
    protected Block getCoreBlock() {
        return (Block)ModBlocks.HONDA_CBR_PAINTING.get();
    }

    @Override
    protected Item getPaintingItem() {
        return (Item)ModItems.HONDA_CBR_PAINTING.get();
    }
}
