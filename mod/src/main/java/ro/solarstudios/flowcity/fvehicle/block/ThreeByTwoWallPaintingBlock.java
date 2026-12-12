package ro.solarstudios.flowcity.fvehicle.block;

import ro.solarstudios.flowcity.fvehicle.block.AbstractWallPaintingBlock;
import ro.solarstudios.flowcity.fvehicle.block.ThreeByTwoWallPaintingDummyBlock;
import ro.solarstudios.flowcity.fvehicle.block.ThreeByTwoWallPaintingPart;
import java.util.function.Supplier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.EnumProperty;

public class ThreeByTwoWallPaintingBlock
extends AbstractWallPaintingBlock<ThreeByTwoWallPaintingPart> {
    private final Supplier<? extends Block> dummyBlockSupplier;
    private final String sizeTooltipKey;

    public ThreeByTwoWallPaintingBlock(Supplier<? extends Block> dummyBlockSupplier, String sizeTooltipKey) {
        this.dummyBlockSupplier = dummyBlockSupplier;
        this.sizeTooltipKey = sizeTooltipKey;
    }

    protected ThreeByTwoWallPaintingPart[] getDummyParts() {
        return ThreeByTwoWallPaintingPart.values();
    }

    @Override
    protected Block getDummyBlock() {
        return this.dummyBlockSupplier.get();
    }

    @Override
    protected EnumProperty<ThreeByTwoWallPaintingPart> getDummyPartProperty() {
        return ThreeByTwoWallPaintingDummyBlock.PART;
    }

    @Override
    protected String getSizeTooltipKey() {
        return this.sizeTooltipKey;
    }
}
