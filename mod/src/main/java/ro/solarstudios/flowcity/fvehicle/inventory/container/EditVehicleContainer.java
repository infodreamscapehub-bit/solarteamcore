package ro.solarstudios.flowcity.fvehicle.inventory.container;

import ro.solarstudios.flowcity.fvehicle.entity.EngineType;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.PoweredVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.init.ModContainers;
import ro.solarstudios.flowcity.fvehicle.item.EngineItem;
import ro.solarstudios.flowcity.fvehicle.item.HornItem;
import ro.solarstudios.flowcity.fvehicle.item.SpoilerItem;
import ro.solarstudios.flowcity.fvehicle.item.SteeringWheelItem;
import ro.solarstudios.flowcity.fvehicle.item.WheelItem;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class EditVehicleContainer
extends AbstractContainerMenu {
    private final Container vehicleInventory;
    private final PoweredVehicleEntity vehicle;

    public EditVehicleContainer(int windowId, Container vehicleInventory, final PoweredVehicleEntity vehicle, Player player, Inventory playerInventory) {
        super((MenuType)ModContainers.EDIT_VEHICLE.get(), windowId);
        int i;
        this.vehicleInventory = vehicleInventory;
        this.vehicle = vehicle;
        this.vehicleInventory.startOpen(player);
        this.addSlot(new Slot(this.vehicleInventory, 0, 8, 17){

            public boolean mayPlace(ItemStack stack) {
                return vehicle.getProperties().getEngineType() != EngineType.NONE && stack.getItem() instanceof EngineItem && ((EngineItem)stack.getItem()).getEngineType() == vehicle.getProperties().getEngineType();
            }

            public int getMaxStackSize() {
                return 1;
            }
        });
        this.addSlot(new Slot(this.vehicleInventory, 1, 8, 35){

            public boolean mayPlace(ItemStack stack) {
                return vehicle.canChangeWheels() && stack.getItem() instanceof WheelItem;
            }

            public int getMaxStackSize() {
                return 1;
            }
        });
        this.addSlot(new Slot(this.vehicleInventory, 2, 8, 53){

            public boolean mayPlace(ItemStack stack) {
                return stack.getItem() instanceof SteeringWheelItem;
            }

            public int getMaxStackSize() {
                return 1;
            }
        });
        this.addSlot(new Slot(this.vehicleInventory, 3, 8, 71){

            public boolean mayPlace(ItemStack stack) {
                return vehicle.getProperties().canAttachSpoiler() && stack.getItem() instanceof SpoilerItem;
            }

            public int getMaxStackSize() {
                return 1;
            }
        });
        this.addSlot(new Slot(this.vehicleInventory, 4, 152, 17){

            public boolean mayPlace(ItemStack stack) {
                return stack.getItem() instanceof HornItem;
            }

            public int getMaxStackSize() {
                return 1;
            }
        });
        for (i = 0; i < 3; ++i) {
            for (int j = 0; j < 9; ++j) {
                this.addSlot(new Slot((Container)playerInventory, j + i * 9 + 9, 8 + j * 18, 102 + i * 18));
            }
        }
        i = 0;
        while (i < 9) {
            this.addSlot(new Slot((Container)playerInventory, i, 8 + i * 18, 160));
            ++i;
        }
        return;
    }

    public Container getVehicleInventory() {
        return this.vehicleInventory;
    }

    public PoweredVehicleEntity getVehicle() {
        return this.vehicle;
    }

    public boolean stillValid(Player player) {
        return this.vehicleInventory.stillValid(player) && this.vehicle.isAlive() && this.vehicle.distanceTo((Entity)player) < 8.0f;
    }

    public ItemStack quickMoveStack(Player playerIn, int index) {
        ItemStack stack = ItemStack.EMPTY;
        Slot slot = (Slot)this.slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack slotStack = slot.getItem();
            stack = slotStack.copy();
            if (index < this.vehicleInventory.getContainerSize() ? !this.moveItemStackTo(slotStack, this.vehicleInventory.getContainerSize(), this.slots.size(), true) : (this.getSlot(0).mayPlace(slotStack) ? !this.moveItemStackTo(slotStack, 0, 1, false) : (this.getSlot(1).mayPlace(slotStack) ? !this.moveItemStackTo(slotStack, 1, 2, false) : (this.getSlot(2).mayPlace(slotStack) ? !this.moveItemStackTo(slotStack, 2, 3, false) : (this.getSlot(3).mayPlace(slotStack) ? !this.moveItemStackTo(slotStack, 3, 4, false) : (this.getSlot(4).mayPlace(slotStack) ? !this.moveItemStackTo(slotStack, 4, 5, false) : this.vehicleInventory.getContainerSize() <= 1 || !this.moveItemStackTo(slotStack, 1, this.vehicleInventory.getContainerSize(), false))))))) {
                return ItemStack.EMPTY;
            }
            if (slotStack.isEmpty()) {
                slot.set(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
        }
        return stack;
    }

    public void removed(Player player) {
        super.removed(player);
        this.vehicleInventory.stopOpen(player);
    }
}
