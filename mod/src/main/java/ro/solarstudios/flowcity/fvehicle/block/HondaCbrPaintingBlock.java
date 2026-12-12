package ro.solarstudios.flowcity.fvehicle.block;

import ro.solarstudios.flowcity.fvehicle.block.AbstractWallPaintingBlock;
import ro.solarstudios.flowcity.fvehicle.block.HondaCbrPaintingDummyBlock;
import ro.solarstudios.flowcity.fvehicle.block.WallPaintingPart;
import ro.solarstudios.flowcity.fvehicle.init.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.EnumProperty;

public class HondaCbrPaintingBlock
extends AbstractWallPaintingBlock<HondaCbrPaintingBlock.Part> {
    public static BlockPos getPartPos(BlockPos anchorPos, Direction facing, Part part) {
        return HondaCbrPaintingBlock.resolvePartPos(anchorPos, facing, part);
    }

    protected Part[] getDummyParts() {
        return Part.values();
    }

    @Override
    protected Block getDummyBlock() {
        return (Block)ModBlocks.HONDA_CBR_PAINTING_DUMMY.get();
    }

    @Override
    protected EnumProperty<Part> getDummyPartProperty() {
        return HondaCbrPaintingDummyBlock.PART;
    }

    @Override
    protected String getSizeTooltipKey() {
        return "tooltip.vehicle.honda_cbr_painting.size";
    }

    public static enum Part implements WallPaintingPart
    {
        BOTTOM_RIGHT("bottom_right", 1, 0),
        TOP_LEFT("top_left", 0, 1),
        TOP_RIGHT("top_right", 1, 1);

        private final String serializedName;
        private final int rightOffset;
        private final int upOffset;

        private Part(String serializedName, int rightOffset, int upOffset) {
            this.serializedName = serializedName;
            this.rightOffset = rightOffset;
            this.upOffset = upOffset;
        }

        public String getSerializedName() {
            return this.serializedName;
        }

        @Override
        public int rightOffset() {
            return this.rightOffset;
        }

        @Override
        public int upOffset() {
            return this.upOffset;
        }
    }
}
