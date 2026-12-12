package ro.solarstudios.flowcity.fvehicle.block;

import ro.solarstudios.flowcity.fvehicle.block.AbstractWallPaintingDummyBlock;
import ro.solarstudios.flowcity.fvehicle.block.ThreeByTwoWallPaintingPart;
import java.util.function.Supplier;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.EnumProperty;

public class ThreeByTwoWallPaintingDummyBlock
extends AbstractWallPaintingDummyBlock<ThreeByTwoWallPaintingPart> {
    public static final EnumProperty<ThreeByTwoWallPaintingPart> PART = EnumProperty.create((String)"part", ThreeByTwoWallPaintingPart.class);
    private final Supplier<? extends Block> coreBlockSupplier;
    private final Supplier<? extends Item> itemSupplier;

    public ThreeByTwoWallPaintingDummyBlock(Supplier<? extends Block> coreBlockSupplier, Supplier<? extends Item> itemSupplier) {
        this.coreBlockSupplier = coreBlockSupplier;
        this.itemSupplier = itemSupplier;
    }

    @Override
    protected EnumProperty<ThreeByTwoWallPaintingPart> getPartProperty() {
        return PART;
    }

    @Override
    protected ThreeByTwoWallPaintingPart getDefaultPart() {
        return ThreeByTwoWallPaintingPart.BOTTOM_CENTER;
    }

    @Override
    protected Block getCoreBlock() {
        return this.coreBlockSupplier.get();
    }

    @Override
    protected Item getPaintingItem() {
        return this.itemSupplier.get();
    }
}
