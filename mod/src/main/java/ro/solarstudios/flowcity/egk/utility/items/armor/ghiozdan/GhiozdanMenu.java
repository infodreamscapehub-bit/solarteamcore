package ro.solarstudios.flowcity.egk.utility.items.armor.ghiozdan;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import ro.solarstudios.flowcity.egk.core.init.ModMenuTypes;
import ro.solarstudios.flowcity.egk.core.init.ModSounds;
import ro.solarstudios.flowcity.egk.utility.items.armor.ghiozdan.GhiozdanItem;
import ro.solarstudios.flowcity.egk.utility.items.armor.ghiozdan.GhiozdanTier;

public class GhiozdanMenu
extends AbstractContainerMenu {
    private final Container container;
    private final ItemStack backpackStack;
    private final GhiozdanTier tier;
    private final List<SideSlot> leftPocketSlots = new ArrayList<SideSlot>();
    private final List<SideSlot> rightPocketSlots = new ArrayList<SideSlot>();

    public GhiozdanMenu(int windowId, Inventory playerInv, FriendlyByteBuf extraData) {
        this(windowId, playerInv, GhiozdanMenu.readExtraData(extraData, playerInv));
    }

    private static ExtraDataResult readExtraData(FriendlyByteBuf extraData, Inventory playerInv) {
        GhiozdanTier tier = GhiozdanTier.LARGE;
        ItemStack stack = playerInv.getSelected();
        if (extraData != null && extraData.isReadable()) {
            try {
                ItemStack found;
                int slot;
                int ordinal = extraData.readVarInt();
                if (ordinal >= 0 && ordinal < GhiozdanTier.values().length) {
                    tier = GhiozdanTier.values()[ordinal];
                }
                if (extraData.isReadable() && (slot = extraData.readVarInt()) >= 0 && slot < playerInv.items.size() && !(found = (ItemStack)playerInv.items.get(slot)).isEmpty() && found.getItem() instanceof GhiozdanItem) {
                    stack = found;
                }
            }
            catch (Exception exception) {
                // empty catch block
            }
        }
        return new ExtraDataResult(tier, stack);
    }

    private GhiozdanMenu(int windowId, Inventory playerInv, ExtraDataResult extra) {
        this(windowId, playerInv, (Container)new SimpleContainer(extra.tier.totalContainerSlots), extra.stack, extra.tier);
    }

    public GhiozdanMenu(int windowId, Inventory playerInv, Container container, ItemStack backpackStack, GhiozdanTier tier) {
        super((MenuType)ModMenuTypes.GHIOZDAN_MENU.get(), windowId);
        int slotY;
        int slotX;
        int c2;
        this.tier = tier != null ? tier : GhiozdanTier.LARGE;
        GhiozdanMenu.checkContainerSize((Container)container, (int)this.tier.totalContainerSlots);
        this.container = container;
        this.backpackStack = backpackStack;
        container.startOpen(playerInv.player);
        if (container instanceof SimpleContainer) {
            SimpleContainer simpleContainer = (SimpleContainer)container;
            simpleContainer.addListener(c -> {
                if (!this.backpackStack.isEmpty()) {
                    GhiozdanItem.saveContainerToNBT(this.backpackStack, c);
                }
            });
        }
        int startMainX = this.tier.getMainPanelX() + (this.tier.guiWidth - 162) / 2;
        int slotIdx = 0;
        int mainY = 14;
        int mainH = this.tier.mainRows * 18 + 8;
        for (int r = 0; r < this.tier.mainRows; ++r) {
            for (int c3 = 0; c3 < 9; ++c3) {
                if (slotIdx >= this.container.getContainerSize()) continue;
                int slotX2 = startMainX + c3 * 18 + 1;
                int slotY2 = mainY + 4 + r * 18 + 1;
                this.addSlot(new Slot(container, slotIdx++, slotX2, slotY2){

                    public boolean mayPlace(ItemStack stack) {
                        return !GhiozdanItem.isBackpack(stack) && super.mayPlace(stack);
                    }
                });
            }
        }
        if (this.tier.frontRows > 0) {
            int frontY = mainY + mainH + 12;
            for (int r = 0; r < this.tier.frontRows; ++r) {
                for (c2 = 0; c2 < 9; ++c2) {
                    if (slotIdx >= this.container.getContainerSize()) continue;
                    slotX = startMainX + c2 * 18 + 1;
                    slotY = frontY + 4 + r * 18 + 1;
                    this.addSlot(new Slot(container, slotIdx++, slotX, slotY){

                        public boolean mayPlace(ItemStack stack) {
                            return !GhiozdanItem.isBackpack(stack) && super.mayPlace(stack);
                        }
                    });
                }
            }
        }
        boolean initiallyActive = !playerInv.player.level().isClientSide;
        slotIdx = this.addSideSlots(container, slotIdx, this.tier.leftSideSlots, true, initiallyActive, this.leftPocketSlots);
        slotIdx = this.addSideSlots(container, slotIdx, this.tier.rightSideSlots, false, initiallyActive, this.rightPocketSlots);
        int invY = this.tier.getInvY();
        for (int r = 0; r < 3; ++r) {
            for (int c4 = 0; c4 < 9; ++c4) {
                int slotX3 = startMainX + c4 * 18 + 1;
                int slotY3 = invY + 15 + r * 18 + 1;
                this.addSlot(new Slot((Container)playerInv, c4 + r * 9 + 9, slotX3, slotY3){

                    public boolean mayPickup(Player player) {
                        if (GhiozdanMenu.this.isLockedBackpackSlot(this.getItem())) {
                            return false;
                        }
                        return super.mayPickup(player);
                    }

                    public boolean mayPlace(ItemStack stack) {
                        if (GhiozdanMenu.this.isLockedBackpackSlot(this.getItem())) {
                            return false;
                        }
                        return super.mayPlace(stack);
                    }
                });
            }
        }
        c2 = 0;
        while (c2 < 9) {
            slotX = startMainX + c2 * 18 + 1;
            slotY = invY + 73 + 1;
            this.addSlot(new Slot((Container)playerInv, c2, slotX, slotY){

                public boolean mayPickup(Player player) {
                    if (GhiozdanMenu.this.isLockedBackpackSlot(this.getItem())) {
                        return false;
                    }
                    return super.mayPickup(player);
                }

                public boolean mayPlace(ItemStack stack) {
                    if (GhiozdanMenu.this.isLockedBackpackSlot(this.getItem())) {
                        return false;
                    }
                    return super.mayPlace(stack);
                }
            });
            ++c2;
        }
        return;
    }

    public GhiozdanTier getTier() {
        return this.tier;
    }

    void setLeftSideSlotsActive(boolean active) {
        this.leftPocketSlots.forEach(slot -> slot.setActive(active));
    }

    void setRightSideSlotsActive(boolean active) {
        this.rightPocketSlots.forEach(slot -> slot.setActive(active));
    }

    List<? extends Slot> getLeftPocketSlots() {
        return this.leftPocketSlots;
    }

    List<? extends Slot> getRightPocketSlots() {
        return this.rightPocketSlots;
    }

    private int addSideSlots(Container container, int firstContainerIndex, int slotCount, boolean left, boolean initiallyActive, List<SideSlot> destination) {
        int columns = this.tier.getSideColumns(slotCount);
        int offset = 0;
        while (offset < slotCount) {
            int row = offset / columns;
            int column = offset % columns;
            int x = left ? this.tier.getLeftSideSlotX(column) : this.tier.getRightSideSlotX(column);
            int y = this.tier.getSideSlotY(row);
            SideSlot slot = new SideSlot(container, firstContainerIndex + offset, x, y, initiallyActive);
            destination.add(slot);
            this.addSlot(slot);
            ++offset;
        }
        return firstContainerIndex + slotCount;
    }

    private boolean isLockedBackpackSlot(ItemStack itemInSlot) {
        if (itemInSlot.isEmpty()) {
            return false;
        }
        if (itemInSlot == this.backpackStack || ItemStack.matches((ItemStack)itemInSlot, (ItemStack)this.backpackStack)) {
            return true;
        }
        return itemInSlot.getItem() instanceof GhiozdanItem && itemInSlot.hasTag() && itemInSlot.getTag().getBoolean("isOpen");
    }

    public boolean stillValid(Player player) {
        if (player == null || !player.isAlive() || player.isRemoved()) {
            return false;
        }
        ItemStack mainHand = player.getMainHandItem();
        boolean holds = !mainHand.isEmpty() && (mainHand == this.backpackStack || ItemStack.matches((ItemStack)mainHand, (ItemStack)this.backpackStack));
        return holds && mainHand.getItem() instanceof GhiozdanItem;
    }

    public void clicked(int slotId, int button, ClickType clickType, Player player) {
        if (clickType == ClickType.SWAP) {
            Slot slot;
            ItemStack stackInSlot;
            ItemStack hotbarStack;
            if (button >= 0 && button < 9 && (GhiozdanItem.isBackpack(hotbarStack = player.getInventory().getItem(button)) || hotbarStack == this.backpackStack || ItemStack.matches((ItemStack)hotbarStack, (ItemStack)this.backpackStack))) {
                return;
            }
            if (button == 40) {
                ItemStack offhandStack = player.getOffhandItem();
                if (GhiozdanItem.isBackpack(offhandStack) || GhiozdanItem.isBackpack(player.getMainHandItem()) || player.getMainHandItem() == this.backpackStack || ItemStack.matches((ItemStack)player.getMainHandItem(), (ItemStack)this.backpackStack)) {
                    return;
                }
                if (slotId >= 0 && slotId < this.slots.size() && (GhiozdanItem.isBackpack(stackInSlot = ((Slot)this.slots.get(slotId)).getItem()) || stackInSlot == this.backpackStack || ItemStack.matches((ItemStack)stackInSlot, (ItemStack)this.backpackStack))) {
                    return;
                }
            }
            if (slotId >= 0 && slotId < this.slots.size() && (this.isLockedBackpackSlot(stackInSlot = (slot = (Slot)this.slots.get(slotId)).getItem()) || GhiozdanItem.isBackpack(stackInSlot))) {
                return;
            }
        }
        super.clicked(slotId, button, clickType, player);
    }

    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack itemstack = ItemStack.EMPTY;
        if (index < 0 || index >= this.slots.size()) {
            return itemstack;
        }
        Slot slot = (Slot)this.slots.get(index);
        int containerSize = this.tier.totalContainerSlots;
        if (slot != null && slot.hasItem()) {
            ItemStack stackInSlot = slot.getItem();
            itemstack = stackInSlot.copy();
            if (GhiozdanItem.isBackpack(stackInSlot)) {
                return ItemStack.EMPTY;
            }
            if (index < containerSize ? !this.moveItemStackTo(stackInSlot, containerSize, containerSize + 36, true) : !this.moveItemStackTo(stackInSlot, 0, containerSize, false)) {
                return ItemStack.EMPTY;
            }
            if (stackInSlot.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
            if (stackInSlot.getCount() == itemstack.getCount()) {
                return ItemStack.EMPTY;
            }
            slot.onTake(player, stackInSlot);
        }
        return itemstack;
    }

    public void slotsChanged(Container container) {
        super.slotsChanged(container);
        if (container == this.container && !this.backpackStack.isEmpty()) {
            GhiozdanItem.saveContainerToNBT(this.backpackStack, this.container);
        }
    }

    public void removed(Player player) {
        super.removed(player);
        this.container.stopOpen(player);
        if (!player.level().isClientSide) {
            GhiozdanItem.saveContainerToNBT(this.backpackStack, this.container);
            CompoundTag tag = this.backpackStack.getTag();
            if (tag != null) {
                tag.remove("isOpen");
                if (tag.isEmpty()) {
                    this.backpackStack.setTag(null);
                }
            }
            if (player instanceof ServerPlayer) {
                ServerPlayer serverPlayer = (ServerPlayer)player;
                GhiozdanItem.playPlayerSound(serverPlayer, (SoundEvent)ModSounds.GHIOZDAN_CLOSE.get());
            }
        }
    }

    public Container getContainer() {
        return this.container;
    }

    private record ExtraDataResult(GhiozdanTier tier, ItemStack stack) {
    }

    private static final class SideSlot
    extends Slot {
        private boolean active;

        private SideSlot(Container container, int containerIndex, int x, int y, boolean active) {
            super(container, containerIndex, x, y);
            this.active = active;
        }

        public boolean mayPlace(ItemStack stack) {
            return !GhiozdanItem.isBackpack(stack) && super.mayPlace(stack);
        }

        public boolean isActive() {
            return this.active;
        }

        private void setActive(boolean active) {
            this.active = active;
        }
    }
}
