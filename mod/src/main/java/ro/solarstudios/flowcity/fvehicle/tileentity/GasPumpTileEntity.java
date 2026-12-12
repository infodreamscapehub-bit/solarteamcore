package ro.solarstudios.flowcity.fvehicle.tileentity;

import ro.solarstudios.flowcity.fvehicle.Config;
import ro.solarstudios.flowcity.fvehicle.client.util.HermiteInterpolator;
import ro.solarstudios.flowcity.fvehicle.init.ModDataKeys;
import ro.solarstudios.flowcity.fvehicle.init.ModTileEntities;
import ro.solarstudios.flowcity.fvehicle.inventory.container.GasPumpMenu;
import ro.solarstudios.flowcity.fvehicle.tileentity.GasPumpTankTileEntity;
import ro.solarstudios.flowcity.fvehicle.tileentity.TileEntitySynced;
import ro.solarstudios.flowcity.fvehicle.util.GasPumpGlobalSettings;
import ro.solarstudios.flowcity.fvehicle.util.TileEntityUtil;
import java.util.Optional;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.fluids.capability.templates.FluidTank;

public class GasPumpTileEntity
extends TileEntitySynced
implements MenuProvider {
    private int fuelingEntityId;
    private Player fuelingEntity;
    private HermiteInterpolator cachedSpline;
    private boolean recentlyUsed;
    private double depositedMoney = 0.0;
    private double accumulatedEarnings = 0.0;
    private boolean isInfinite = false;
    private double customFuelPrice = -1.0;
    private double customMaxDeposit = -1.0;
    private double customCapacity = -1.0;
    private UUID ownerUuid = null;

    public GasPumpTileEntity(BlockPos pos, BlockState state) {
        super((BlockEntityType)ModTileEntities.GAS_PUMP.get(), pos, state);
    }

    public double getDepositedMoney() {
        return this.depositedMoney;
    }

    public void setDepositedMoney(double depositedMoney) {
        this.depositedMoney = depositedMoney;
    }

    public double getAccumulatedEarnings() {
        return this.accumulatedEarnings;
    }

    public void setAccumulatedEarnings(double accumulatedEarnings) {
        this.accumulatedEarnings = accumulatedEarnings;
    }

    public boolean isInfinite() {
        return this.isInfinite;
    }

    public void setInfinite(boolean infinite) {
        this.isInfinite = infinite;
    }

    public double getCustomFuelPrice() {
        return this.customFuelPrice;
    }

    public void setCustomFuelPrice(double customFuelPrice) {
        this.customFuelPrice = customFuelPrice;
    }

    public double getCustomMaxDeposit() {
        return this.customMaxDeposit;
    }

    public void setCustomMaxDeposit(double customMaxDeposit) {
        this.customMaxDeposit = customMaxDeposit;
    }

    public double getCustomCapacity() {
        return this.customCapacity;
    }

    public void setCustomCapacity(double customCapacity) {
        this.customCapacity = customCapacity;
    }

    public UUID getOwnerUuid() {
        return this.ownerUuid;
    }

    public void setOwnerUuid(UUID ownerUuid) {
        this.ownerUuid = ownerUuid;
    }

    public double getFuelPrice() {
        return this.customFuelPrice >= 0.0 ? this.customFuelPrice : GasPumpGlobalSettings.globalFuelPrice;
    }

    public double getMaxDeposit() {
        return this.customMaxDeposit >= 0.0 ? this.customMaxDeposit : GasPumpGlobalSettings.globalMaxDeposit;
    }

    public int getActiveCapacityMB() {
        return this.customCapacity >= 0.0 ? (int)(this.customCapacity * 1000.0) : (Integer)Config.SERVER.gasPumpCapacity.get();
    }

    public Component getDisplayName() {
        return Component.literal((String)"Gas Pump");
    }

    @Nullable
    public AbstractContainerMenu createMenu(int windowId, Inventory playerInventory, Player playerEntity) {
        return new GasPumpMenu(windowId, playerInventory, this);
    }

    public HermiteInterpolator getCachedSpline() {
        return this.cachedSpline;
    }

    public void setCachedSpline(HermiteInterpolator cachedSpline) {
        this.cachedSpline = cachedSpline;
    }

    public boolean isRecentlyUsed() {
        return this.recentlyUsed;
    }

    public void setRecentlyUsed(boolean recentlyUsed) {
        this.recentlyUsed = recentlyUsed;
    }

    @Nullable
    public FluidTank getTank() {
        BlockEntity tileEntity = this.level.getBlockEntity(this.worldPosition.below());
        if (tileEntity instanceof GasPumpTankTileEntity) {
            return ((GasPumpTankTileEntity)tileEntity).getFluidTank();
        }
        return null;
    }

    public Player getFuelingEntity() {
        return this.fuelingEntity;
    }

    public void setFuelingEntity(@Nullable Player entity) {
        if (!this.level.isClientSide) {
            if (this.fuelingEntity != null) {
                ModDataKeys.GAS_PUMP.setValue((Entity)this.fuelingEntity, Optional.empty());
            }
            this.fuelingEntity = null;
            this.fuelingEntityId = -1;
            if (entity != null) {
                this.fuelingEntityId = entity.getId();
                ModDataKeys.GAS_PUMP.setValue((Entity)entity, Optional.of(this.getBlockPos()));
            }
            this.syncToClient();
        }
    }

    public void updateTankCapacity() {
        FluidTank tank;
        if (this.level == null) {
            return;
        }
        BlockEntity below = this.level.getBlockEntity(this.worldPosition.below());
        if (below instanceof GasPumpTankTileEntity && (tank = ((GasPumpTankTileEntity)below).getFluidTank()) != null) {
            int activeCapacity = this.getActiveCapacityMB();
            if (tank.getCapacity() != activeCapacity) {
                tank.setCapacity(activeCapacity);
                if (tank.getFluidAmount() > activeCapacity) {
                    tank.getFluid().setAmount(activeCapacity);
                }
                if (!this.level.isClientSide) {
                    ((GasPumpTankTileEntity)below).syncFluidToClient();
                }
            }
        }
    }

    public static void tick(Level level, BlockPos pos, BlockState state, GasPumpTileEntity blockEntity) {
        if (level.getGameTime() % 20L == 0L) {
            blockEntity.updateTankCapacity();
        }
        if (blockEntity.fuelingEntityId != -1) {
            if (blockEntity.fuelingEntity == null) {
                Entity entity = blockEntity.level.getEntity(blockEntity.fuelingEntityId);
                if (entity instanceof Player) {
                    blockEntity.fuelingEntity = (Player)entity;
                } else if (!blockEntity.level.isClientSide) {
                    blockEntity.fuelingEntityId = -1;
                    blockEntity.syncFuelingEntity();
                }
            }
        } else if (blockEntity.level.isClientSide && blockEntity.fuelingEntity != null) {
            blockEntity.fuelingEntity = null;
        }
        if (!(blockEntity.level.isClientSide || blockEntity.fuelingEntity == null || !(Math.sqrt(blockEntity.fuelingEntity.distanceToSqr((double)blockEntity.worldPosition.getX() + 0.5, (double)blockEntity.worldPosition.getY() + 0.5, (double)blockEntity.worldPosition.getZ() + 0.5)) > (Double)Config.SERVER.maxHoseDistance.get()) && blockEntity.fuelingEntity.isAlive())) {
            if (blockEntity.fuelingEntity.isAlive()) {
                blockEntity.level.playSound(null, blockEntity.fuelingEntity.blockPosition(), SoundEvents.ITEM_BREAK, SoundSource.PLAYERS, 1.0f, 1.0f);
            }
            ModDataKeys.GAS_PUMP.setValue((Entity)blockEntity.fuelingEntity, Optional.empty());
            blockEntity.fuelingEntityId = -1;
            blockEntity.fuelingEntity = null;
            blockEntity.syncFuelingEntity();
        }
    }

    public void load(CompoundTag compound) {
        super.load(compound);
        if (compound.contains("FuelingEntity", 3)) {
            this.fuelingEntityId = compound.getInt("FuelingEntity");
        }
        this.depositedMoney = compound.getDouble("DepositedMoney");
        this.accumulatedEarnings = compound.getDouble("AccumulatedEarnings");
        this.isInfinite = compound.getBoolean("IsInfinite");
        this.customFuelPrice = compound.contains("CustomFuelPrice") ? compound.getDouble("CustomFuelPrice") : -1.0;
        this.customMaxDeposit = compound.contains("CustomMaxDeposit") ? compound.getDouble("CustomMaxDeposit") : -1.0;
        double d = this.customCapacity = compound.contains("CustomCapacity") ? compound.getDouble("CustomCapacity") : -1.0;
        if (compound.hasUUID("OwnerUuid")) {
            this.ownerUuid = compound.getUUID("OwnerUuid");
        }
        if (this.level != null && this.level.isClientSide) {
            if (compound.contains("GlobalFuelPrice")) {
                GasPumpGlobalSettings.globalFuelPrice = compound.getDouble("GlobalFuelPrice");
            }
            if (compound.contains("GlobalMaxDeposit")) {
                GasPumpGlobalSettings.globalMaxDeposit = compound.getDouble("GlobalMaxDeposit");
            }
        }
    }

    public void saveAdditional(CompoundTag compound) {
        super.saveAdditional(compound);
        compound.putInt("FuelingEntity", this.fuelingEntityId);
        compound.putDouble("DepositedMoney", this.depositedMoney);
        compound.putDouble("AccumulatedEarnings", this.accumulatedEarnings);
        compound.putBoolean("IsInfinite", this.isInfinite);
        compound.putDouble("CustomFuelPrice", this.customFuelPrice);
        compound.putDouble("CustomMaxDeposit", this.customMaxDeposit);
        compound.putDouble("CustomCapacity", this.customCapacity);
        if (this.ownerUuid != null) {
            compound.putUUID("OwnerUuid", this.ownerUuid);
        }
        compound.putDouble("GlobalFuelPrice", GasPumpGlobalSettings.globalFuelPrice);
        compound.putDouble("GlobalMaxDeposit", GasPumpGlobalSettings.globalMaxDeposit);
    }

    private void syncFuelingEntity() {
        CompoundTag compound = new CompoundTag();
        this.saveAdditional(compound);
        TileEntityUtil.sendUpdatePacket((BlockEntity)this, compound);
    }

    public AABB getRenderBoundingBox() {
        return INFINITE_EXTENT_AABB;
    }
}
