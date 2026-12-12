package ro.solarstudios.flowcity.fvehicle.block;

import ro.solarstudios.flowcity.fvehicle.block.WallPaintingPart;

public enum ThreeByTwoWallPaintingPart implements WallPaintingPart
{
    BOTTOM_CENTER("bottom_center", 1, 0),
    BOTTOM_RIGHT("bottom_right", 2, 0),
    TOP_LEFT("top_left", 0, 1),
    TOP_CENTER("top_center", 1, 1),
    TOP_RIGHT("top_right", 2, 1);

    private final String serializedName;
    private final int rightOffset;
    private final int upOffset;

    private ThreeByTwoWallPaintingPart(String serializedName, int rightOffset, int upOffset) {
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
