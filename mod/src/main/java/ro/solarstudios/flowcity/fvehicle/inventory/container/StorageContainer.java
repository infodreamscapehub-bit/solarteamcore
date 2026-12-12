package ro.solarstudios.flowcity.fvehicle.inventory.container;

import ro.solarstudios.flowcity.fvehicle.common.inventory.IStorage;
import ro.solarstudios.flowcity.fvehicle.common.inventory.StorageInventory;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.PoweredVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehicle.ecars.AmbulanceEntity;
import ro.solarstudios.flowcity.fvehicle.init.ModContainers;
import ro.solarstudios.flowcity.fvehicle.inventory.container.slot.SlotStorage;
import ro.solarstudios.flowcity.fvehicle.compat.GarageManager;
import java.util.UUID;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import ro.solarstudios.flowcity.fvehicle.compat.ConstructorSafetyManager;
import ro.solarstudios.flowcity.fvehicle.compat.DeliveryBoxItem;

public class StorageContainer
extends AbstractContainerMenu {
    private final IStorage storageInventory;
    private final int numRows;
    private boolean clientTrunkLocked = true;
    private final DataSlot trunkLockedDataSlot = new DataSlot(){

        public int get() {
            IStorage iStorage = StorageContainer.this.storageInventory;
            if (!(iStorage instanceof Entity)) {
                return 1;
            }
            Entity entity = (Entity)iStorage;
            return !entity.getPersistentData().contains("IsTrunkLocked") || entity.getPersistentData().getBoolean("IsTrunkLocked") ? 1 : 0;
        }

        public void set(int value) {
            StorageContainer.this.clientTrunkLocked = value != 0;
        }
    };

    public static boolean isDeliveryBox(ItemStack stack) {
        return !stack.isEmpty() && (stack.getItem() instanceof org.egk.utility.weaponrack.item.DeliveryBoxItem || stack.getItem() instanceof DeliveryBoxItem);
    }

    public static boolean hasDeliveryBoxInInventory(Player player) {
        if (player == null) {
            return false;
        }
        if (StorageContainer.isDeliveryBox(player.getMainHandItem()) || StorageContainer.isDeliveryBox(player.getOffhandItem())) {
            return true;
        }
        int i = 0;
        while (i < player.getInventory().getContainerSize()) {
            if (StorageContainer.isDeliveryBox(player.getInventory().getItem(i))) {
                return true;
            }
            ++i;
        }
        return false;
    }

    public static void notifyBoxLimit(Player player) {
        if (player != null && !player.level().isClientSide) {
            player.displayClientMessage((Component)Component.literal((String)"\u00a7cNu poti avea mai mult de o cutie cu produse in inventar!"), true);
            player.level().playSound(null, player.blockPosition(), SoundEvents.DISPENSER_FAIL, SoundSource.PLAYERS, 0.7f, 1.2f);
        }
    }

    public static int wipeConstructorItems(Container trunk) {
        if (trunk == null) {
            return 0;
        }
        int wiped = 0;
        for (int i = 0; i < trunk.getContainerSize(); ++i) {
            ItemStack s = trunk.getItem(i);
            if (!ConstructorSafetyManager.isConstructorItem((ItemStack)s)) continue;
            trunk.setItem(i, ItemStack.EMPTY);
            ++wiped;
        }
        if (wiped > 0) {
            trunk.setChanged();
        }
        return wiped;
    }

    public StorageContainer(int windowId, Container playerInventory, IStorage storageInventory, Player player) {
        super((MenuType)ModContainers.STORAGE.get(), windowId);
        int j;
        this.storageInventory = storageInventory;
        this.numRows = storageInventory.getContainerSize() / 9;
        this.addDataSlot(this.trunkLockedDataSlot);
        if (storageInventory != null && storageInventory.getInventory() != null) {
            StorageContainer.wipeConstructorItems((Container)storageInventory.getInventory());
        }
        storageInventory.startOpen(player);
        int slotStartX = 17;
        int trunkStartY = 35;
        for (int i = 0; i < this.numRows; ++i) {
            for (int j2 = 0; j2 < 9; ++j2) {
                this.addSlot(new SlotStorage(storageInventory.getInventory(), j2 + i * 9, slotStartX + j2 * 18, trunkStartY + i * 18));
            }
        }
        int playerStartY = trunkStartY + this.numRows * 18 + 27;
        for (int i = 0; i < 3; ++i) {
            for (j = 0; j < 9; ++j) {
                this.addSlot(new Slot(playerInventory, j + i * 9 + 9, slotStartX + j * 18, playerStartY + i * 18));
            }
        }
        int hotbarY = playerStartY + 54 + 4;
        j = 0;
        while (j < 9) {
            this.addSlot(new Slot(playerInventory, j, slotStartX + j * 18, hotbarY));
            ++j;
        }
        return;
    }

    public int getNumRows() {
        return this.numRows;
    }

    public IStorage getStorageInventory() {
        return this.storageInventory;
    }

    public boolean isTrunkLocked() {
        IStorage iStorage = this.storageInventory;
        if (iStorage instanceof Entity) {
            Entity entity = (Entity)iStorage;
            if (!entity.level().isClientSide) {
                return !entity.getPersistentData().contains("IsTrunkLocked") || entity.getPersistentData().getBoolean("IsTrunkLocked");
            }
        }
        return this.clientTrunkLocked;
    }

    public boolean clickMenuButton(Player player, int id) {
        block9: {
            boolean hasAccess;
            ServerPlayer serverPlayer;
            Entity entity;
            block10: {
                ListTag list;
                block11: {
                    block7: {
                        UUID uUID;
                        block8: {
                            if (id != 0) break block7;
                            if (this.storageInventory instanceof AmbulanceEntity) {
                                return false;
                            }
                            IStorage iStorage = this.storageInventory;
                            if (!(iStorage instanceof Entity)) break block7;
                            entity = (Entity)iStorage;
                            if (!(player instanceof ServerPlayer)) break block7;
                            serverPlayer = (ServerPlayer)player;
                            if (!entity.getPersistentData().hasUUID("GarageId")) break block8;
                            UUID garageId = entity.getPersistentData().getUUID("GarageId");
                            UUID garageOwner = entity.getPersistentData().hasUUID("GarageOwner") ? entity.getPersistentData().getUUID("GarageOwner") : serverPlayer.getUUID();
                            String faction = entity.getPersistentData().contains("FactionOwner") ? entity.getPersistentData().getString("FactionOwner") : null;
                            GarageManager.toggleTrunkLock((UUID)garageOwner, (UUID)garageId, (String)faction, (ServerPlayer)serverPlayer);
                            break block9;
                        }
                        if (entity.getPersistentData().hasUUID("GarageOwner")) {
                            uUID = entity.getPersistentData().getUUID("GarageOwner");
                        } else if (entity instanceof PoweredVehicleEntity) {
                            PoweredVehicleEntity pve = (PoweredVehicleEntity)entity;
                            uUID = pve.getOwner();
                        } else {
                            uUID = null;
                        }
                        UUID owner = uUID;
                        boolean bl = hasAccess = serverPlayer.hasPermissions(2) || owner != null && owner.equals(serverPlayer.getUUID());
                        if (hasAccess || !entity.getPersistentData().contains("TrustedTrunkPlayers", 9)) break block10;
                        list = entity.getPersistentData().getList("TrustedTrunkPlayers", 8);
                        break block11;
                    }
                    return super.clickMenuButton(player, id);
                }
                for (int i = 0; i < list.size(); ++i) {
                    if (!list.getString(i).equalsIgnoreCase(serverPlayer.getUUID().toString())) continue;
                    hasAccess = true;
                    break;
                }
            }
            if (!hasAccess) {
                serverPlayer.displayClientMessage((Component)Component.literal((String)"\u00a7c[eGarages] Nu ai acces la incuierea portbagajului!"), true);
                return true;
            }
            boolean currentLock = entity.getPersistentData().contains("IsTrunkLocked") ? entity.getPersistentData().getBoolean("IsTrunkLocked") : true;
            boolean newLock = !currentLock;
            entity.getPersistentData().putBoolean("IsTrunkLocked", newLock);
            SoundEvent sound = newLock ? SoundEvents.CHEST_LOCKED : SoundEvents.CHEST_OPEN;
            serverPlayer.level().playSound(null, serverPlayer.blockPosition(), sound, SoundSource.BLOCKS, 1.0f, 1.2f);
            String msg = newLock ? "\u00a7c[eGarages] Portbagaj incuiat!" : "\u00a7a[eGarages] Portbagaj descuiat!";
            serverPlayer.displayClientMessage((Component)Component.literal((String)msg), true);
        }
        return true;
    }

    public boolean stillValid(Player playerIn) {
        IStorage iStorage = this.storageInventory;
        if (iStorage instanceof AmbulanceEntity) {
            AmbulanceEntity ambulance = (AmbulanceEntity)iStorage;
            return ambulance.canAccessDrawerStorage(playerIn) && this.storageInventory.stillValid(playerIn);
        }
        iStorage = this.storageInventory;
        if (iStorage instanceof Entity) {
            Entity entity = (Entity)iStorage;
            if (!entity.isAlive() || GarageManager.isVehiclePendingDespawn((Entity)entity)) {
                return false;
            }
            if (!entity.level().isClientSide && entity.getPersistentData().contains("IsTrunkLocked") && entity.getPersistentData().getBoolean("IsTrunkLocked") && !playerIn.hasPermissions(2)) {
                UUID uUID;
                if (entity.getPersistentData().hasUUID("GarageOwner")) {
                    uUID = entity.getPersistentData().getUUID("GarageOwner");
                } else if (entity instanceof PoweredVehicleEntity) {
                    PoweredVehicleEntity pve = (PoweredVehicleEntity)entity;
                    uUID = pve.getOwner();
                } else {
                    uUID = null;
                }
                UUID owner = uUID;
                boolean hasAccess = playerIn.getUUID().equals(owner);
                if (!hasAccess && entity.getPersistentData().contains("TrustedTrunkPlayers", 9)) {
                    ListTag list = entity.getPersistentData().getList("TrustedTrunkPlayers", 8);
                    for (int i = 0; i < list.size(); ++i) {
                        if (!list.getString(i).equalsIgnoreCase(playerIn.getUUID().toString())) continue;
                        hasAccess = true;
                        break;
                    }
                }
                if (!hasAccess && entity.getPersistentData().contains("FactionOwner")) {
                    ServerPlayer sp;
                    String faction = entity.getPersistentData().getString("FactionOwner");
                    if (playerIn instanceof ServerPlayer && GarageManager.hasFactionAccess((ServerPlayer)(sp = (ServerPlayer)playerIn), (String)faction)) {
                        hasAccess = true;
                    }
                }
                if (!hasAccess) {
                    return false;
                }
            }
        }
        return this.storageInventory.stillValid(playerIn);
    }

    public void clicked(int slotId, int button, ClickType clickType, Player player) {
        int trunkSlotCount = this.numRows * 9;
        if (clickType == ClickType.PICKUP_ALL && (ConstructorSafetyManager.isConstructorItem((ItemStack)this.getCarried()) || slotId >= 0 && slotId < this.slots.size() && ConstructorSafetyManager.isConstructorItem((ItemStack)((Slot)this.slots.get(slotId)).getItem()))) {
            return;
        }
        if (slotId >= 0 && slotId < trunkSlotCount) {
            if (clickType == ClickType.SWAP) {
                ItemStack targetStack;
                ItemStack itemStack = button == 40 ? player.getOffhandItem() : (targetStack = button >= 0 && button < 9 ? player.getInventory().getItem(button) : ItemStack.EMPTY);
                if (ConstructorSafetyManager.isConstructorItem((ItemStack)targetStack) || ConstructorSafetyManager.isConstructorItem((ItemStack)this.getCarried())) {
                    player.displayClientMessage((Component)Component.literal((String)"[Portbagaj] Nu poti depozita obiecte de constructor in portbagaj!"), true);
                    this.broadcastChanges();
                    return;
                }
            } else if ((clickType == ClickType.PICKUP || clickType == ClickType.QUICK_CRAFT || clickType == ClickType.CLONE) && ConstructorSafetyManager.isConstructorItem((ItemStack)this.getCarried())) {
                player.displayClientMessage((Component)Component.literal((String)"[Portbagaj] Nu poti depozita obiecte de constructor in portbagaj!"), true);
                this.broadcastChanges();
                return;
            }
        }
        if (clickType == ClickType.PICKUP_ALL && (StorageContainer.isDeliveryBox(this.getCarried()) || slotId >= 0 && slotId < this.slots.size() && StorageContainer.isDeliveryBox(((Slot)this.slots.get(slotId)).getItem()))) {
            return;
        }
        if (slotId >= 0 && slotId < trunkSlotCount) {
            slot = (Slot)this.slots.get(slotId);
            ItemStack slotStack = slot.getItem();
            if (StorageContainer.isDeliveryBox(slotStack)) {
                if (clickType == ClickType.QUICK_MOVE || clickType == ClickType.PICKUP || clickType == ClickType.CLONE || clickType == ClickType.QUICK_CRAFT) {
                    if (StorageContainer.hasDeliveryBoxInInventory(player) || StorageContainer.isDeliveryBox(this.getCarried())) {
                        StorageContainer.notifyBoxLimit(player);
                        this.broadcastChanges();
                        return;
                    }
                } else if (clickType == ClickType.SWAP) {
                    ItemStack targetStack;
                    ItemStack itemStack = button == 40 ? player.getOffhandItem() : (targetStack = button >= 0 && button < 9 ? player.getInventory().getItem(button) : ItemStack.EMPTY);
                    if (StorageContainer.isDeliveryBox(this.getCarried()) || StorageContainer.hasDeliveryBoxInInventory(player) && !StorageContainer.isDeliveryBox(targetStack)) {
                        StorageContainer.notifyBoxLimit(player);
                        this.broadcastChanges();
                        return;
                    }
                }
            }
        } else if (slotId >= trunkSlotCount && slotId < this.slots.size()) {
            slot = (Slot)this.slots.get(slotId);
            ItemStack slotStack = slot.getItem();
            if (clickType == ClickType.CLONE && StorageContainer.isDeliveryBox(slotStack)) {
                StorageContainer.notifyBoxLimit(player);
                return;
            }
            if (StorageContainer.isDeliveryBox(this.getCarried()) && StorageContainer.hasDeliveryBoxInInventory(player)) {
                StorageContainer.notifyBoxLimit(player);
                this.broadcastChanges();
                return;
            }
        }
        super.clicked(slotId, button, clickType, player);
    }

    public ItemStack quickMoveStack(Player playerIn, int index) {
        ItemStack itemstack = ItemStack.EMPTY;
        Slot slot = (Slot)this.slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack itemstack1 = slot.getItem();
            itemstack = itemstack1.copy();
            if (index < this.numRows * 9) {
                if (StorageContainer.isDeliveryBox(itemstack1) && (StorageContainer.hasDeliveryBoxInInventory(playerIn) || StorageContainer.isDeliveryBox(this.getCarried()))) {
                    StorageContainer.notifyBoxLimit(playerIn);
                    return ItemStack.EMPTY;
                }
                if (!this.moveItemStackTo(itemstack1, this.numRows * 9, this.slots.size(), true)) {
                    return ItemStack.EMPTY;
                }
            } else {
                if (ConstructorSafetyManager.isConstructorItem((ItemStack)itemstack1)) {
                    playerIn.displayClientMessage((Component)Component.literal((String)"[Portbagaj] Nu poti depozita obiecte de constructor in portbagaj!"), true);
                    return ItemStack.EMPTY;
                }
                if (!this.moveItemStackTo(itemstack1, 0, this.numRows * 9, false)) {
                    return ItemStack.EMPTY;
                }
            }
            if (itemstack1.isEmpty()) {
                slot.set(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
        }
        return itemstack;
    }

    public void removed(Player playerIn) {
        ItemStack carried = this.getCarried();
        if (StorageContainer.isDeliveryBox(carried) && StorageContainer.hasDeliveryBoxInInventory(playerIn)) {
            StorageInventory trunk = this.storageInventory.getInventory();
            boolean storedBack = false;
            if (trunk != null) {
                for (int i = 0; i < trunk.getContainerSize(); ++i) {
                    if (!trunk.getItem(i).isEmpty()) continue;
                    trunk.setItem(i, carried.copy());
                    storedBack = true;
                    break;
                }
            }
            if (!storedBack && !playerIn.level().isClientSide) {
                playerIn.drop(carried.copy(), false);
            }
            this.setCarried(ItemStack.EMPTY);
        }
        if (this.storageInventory != null && this.storageInventory.getInventory() != null) {
            StorageContainer.wipeConstructorItems((Container)this.storageInventory.getInventory());
        }
        super.removed(playerIn);
        this.storageInventory.stopOpen(playerIn);
    }
}
