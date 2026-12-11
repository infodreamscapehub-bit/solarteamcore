package ro.solarstudios.flowcity.egk.ecase.core;

import net.minecraft.world.item.ItemStack;

public class SavedItem {
    private final int id;
    private final ItemStack itemStack;

    public SavedItem(int id, ItemStack itemStack) {
        this.id = id;
        this.itemStack = itemStack;
    }

    public int getId() {
        return this.id;
    }

    public ItemStack getItemStack() {
        return this.itemStack;
    }
}
