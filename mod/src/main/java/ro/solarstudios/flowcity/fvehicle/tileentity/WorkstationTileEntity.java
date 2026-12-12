package ro.solarstudios.flowcity.fvehicle.tileentity;

import ro.solarstudios.flowcity.fvehicle.init.ModTileEntities;
import ro.solarstudios.flowcity.fvehicle.inventory.IStorageBlock;
import ro.solarstudios.flowcity.fvehicle.inventory.container.WorkstationContainer;
import ro.solarstudios.flowcity.fvehicle.tileentity.TileEntitySynced;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class WorkstationTileEntity
extends TileEntitySynced
implements IStorageBlock {
    private NonNullList<ItemStack> inventory = NonNullList.withSize((int)3, ItemStack.EMPTY);

    public WorkstationTileEntity(BlockPos pos, BlockState state) {
        super((BlockEntityType)ModTileEntities.WORKSTATION.get(), pos, state);
    }

    @Override
    public NonNullList<ItemStack> getInventory() {
        return this.inventory;
    }

    public void load(CompoundTag compound) {
        super.load(compound);
        ContainerHelper.loadAllItems((CompoundTag)compound, this.inventory);
    }

    public void saveAdditional(CompoundTag compound) {
        super.saveAdditional(compound);
        ContainerHelper.saveAllItems((CompoundTag)compound, this.inventory);
    }

    public boolean canPlaceItem(int index, ItemStack stack) {
        return index != 0 || stack.getItem() instanceof DyeItem && ((ItemStack)this.inventory.get(index)).getCount() < 1;
    }

    public Component getDisplayName() {
        return Component.translatable((String)"container.fvehicle.workstation");
    }

    @Nullable
    public AbstractContainerMenu createMenu(int windowId, Inventory playerInventory, Player playerEntity) {
        return new WorkstationContainer(windowId, (Container)playerInventory, this);
    }
}
