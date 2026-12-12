package ro.solarstudios.flowcity.fvehicle.inventory.container;

import ro.solarstudios.flowcity.fvehicle.init.ModContainers;
import ro.solarstudios.flowcity.fvehicle.tileentity.GasPumpTileEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import ro.solarstudios.flowcity.maps.util.PermissionHelper;

public class GasPumpMenu
extends AbstractContainerMenu {
    private final GasPumpTileEntity gasPump;
    private int adminFlags;

    public GasPumpMenu(int windowId, final Inventory playerInventory, final GasPumpTileEntity gasPump) {
        super((MenuType)ModContainers.GAS_PUMP.get(), windowId);
        int x;
        Player player;
        this.gasPump = gasPump;
        if (playerInventory != null && (player = playerInventory.player) instanceof ServerPlayer) {
            ServerPlayer serverPlayer = (ServerPlayer)player;
            this.adminFlags = GasPumpMenu.computeServerAdminFlags(serverPlayer, gasPump);
        }
        this.addDataSlot(new DataSlot(){

            public int get() {
                Player player;
                if (playerInventory != null && (player = playerInventory.player) instanceof ServerPlayer) {
                    ServerPlayer serverPlayer = (ServerPlayer)player;
                    GasPumpMenu.this.adminFlags = GasPumpMenu.computeServerAdminFlags(serverPlayer, gasPump);
                }
                return GasPumpMenu.this.adminFlags;
            }

            public void set(int value) {
                GasPumpMenu.this.adminFlags = value;
            }
        });
        for (x = 0; x < 3; ++x) {
            for (int y = 0; y < 9; ++y) {
                this.addSlot(new Slot((Container)playerInventory, y + x * 9 + 9, -9999, -9999));
            }
        }
        x = 0;
        while (x < 9) {
            this.addSlot(new Slot((Container)playerInventory, x, -9999, -9999));
            ++x;
        }
        return;
    }

    private static int computeServerAdminFlags(ServerPlayer player, GasPumpTileEntity pump) {
        boolean serverAdmin = PermissionHelper.checkPermission((ServerPlayer)player, (String)"evehicle.gaspump.admin") || player.hasPermissions(2);
        boolean owner = pump != null && pump.getOwnerUuid() != null && pump.getOwnerUuid().equals(player.getUUID());
        int flags = 0;
        if (serverAdmin || owner) {
            flags |= 1;
        }
        if (serverAdmin) {
            flags |= 2;
        }
        return flags;
    }

    public GasPumpTileEntity getGasPump() {
        return this.gasPump;
    }

    public boolean canAccessAdmin(Player clientPlayer) {
        if ((this.adminFlags & 1) != 0) {
            return true;
        }
        if (clientPlayer == null || this.gasPump == null) {
            return false;
        }
        boolean isOwner = this.gasPump.getOwnerUuid() != null && this.gasPump.getOwnerUuid().equals(clientPlayer.getUUID());
        return isOwner || clientPlayer.hasPermissions(2);
    }

    public boolean canEditSettings(Player clientPlayer) {
        if ((this.adminFlags & 2) != 0) {
            return true;
        }
        return clientPlayer != null && clientPlayer.hasPermissions(2);
    }

    public boolean stillValid(Player player) {
        return this.gasPump != null && !this.gasPump.isRemoved() && player.distanceToSqr((double)this.gasPump.getBlockPos().getX() + 0.5, (double)this.gasPump.getBlockPos().getY() + 0.5, (double)this.gasPump.getBlockPos().getZ() + 0.5) <= 64.0;
    }

    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }
}
