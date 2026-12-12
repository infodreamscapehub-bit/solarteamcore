package ro.solarstudios.flowcity.fvehicle.item;

import net.minecraft.world.item.Item;

public class PartItem
extends Item {
    private boolean colored;

    public PartItem(Item.Properties properties) {
        super(properties);
    }

    public PartItem setColored() {
        this.colored = true;
        return this;
    }

    public boolean isColored() {
        return this.colored;
    }
}
