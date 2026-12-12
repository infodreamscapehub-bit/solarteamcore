package ro.solarstudios.flowcity.fvehicle.common.inventory;

import ro.solarstudios.flowcity.fvehicle.common.inventory.IStorage;
import net.minecraft.world.item.ItemStack;

public interface IAttachableChest
extends IStorage {
    public boolean hasChest();

    public void attachChest(ItemStack var1);

    public void removeChest();
}
