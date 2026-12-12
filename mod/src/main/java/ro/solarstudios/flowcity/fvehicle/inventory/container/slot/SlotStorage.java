package ro.solarstudios.flowcity.fvehicle.inventory.container.slot;

import ro.solarstudios.flowcity.fvehicle.common.inventory.StorageInventory;
import ro.solarstudios.flowcity.fvehicle.inventory.container.StorageContainer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import ro.solarstudios.flowcity.fvehicle.compat.ConstructorSafetyManager;

public class SlotStorage
extends Slot {
    private StorageInventory storageInventory;

    public SlotStorage(StorageInventory storageInventory, int index, int xPosition, int yPosition) {
        super((Container)storageInventory, index, xPosition, yPosition);
        this.storageInventory = storageInventory;
    }

    public boolean mayPlace(ItemStack stack) {
        if (ConstructorSafetyManager.isConstructorItem((ItemStack)stack)) {
            return false;
        }
        return this.storageInventory.isStorageItem(stack);
    }

    public boolean mayPickup(Player playerIn) {
        ItemStack stack = this.getItem();
        if (StorageContainer.isDeliveryBox(stack) && (StorageContainer.hasDeliveryBoxInInventory(playerIn) || playerIn.containerMenu != null && StorageContainer.isDeliveryBox(playerIn.containerMenu.getCarried()))) {
            StorageContainer.notifyBoxLimit(playerIn);
            return false;
        }
        return super.mayPickup(playerIn);
    }
}
