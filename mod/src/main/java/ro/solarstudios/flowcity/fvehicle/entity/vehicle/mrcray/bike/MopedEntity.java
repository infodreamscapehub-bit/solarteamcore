package ro.solarstudios.flowcity.fvehicle.entity.vehicle.mrcray.bike;

import ro.solarstudios.flowcity.fvehicle.client.EntityRayTracer;
import ro.solarstudios.flowcity.fvehicle.common.inventory.IAttachableChest;
import ro.solarstudios.flowcity.fvehicle.common.inventory.IStorage;
import ro.solarstudios.flowcity.fvehicle.common.inventory.StorageInventory;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.MotorcycleEntity;
import ro.solarstudios.flowcity.fvehicle.init.ModSounds;
import ro.solarstudios.flowcity.fvehicle.inventory.container.StorageContainer;
import ro.solarstudios.flowcity.fvehicle.util.InventoryUtil;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializer;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.fml.DistExecutor;

public class MopedEntity
extends MotorcycleEntity
implements IAttachableChest {
    private static final EntityDataAccessor<Boolean> CHEST = SynchedEntityData.defineId(MopedEntity.class, (EntityDataSerializer)EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> CHEST_OPEN = SynchedEntityData.defineId(MopedEntity.class, (EntityDataSerializer)EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> PIZZA_BAG = SynchedEntityData.defineId(MopedEntity.class, (EntityDataSerializer)EntityDataSerializers.BOOLEAN);
    private static final EntityRayTracer.RayTracePart CHEST_BOX = new EntityRayTracer.RayTracePart(MopedEntity.createBoxScaled(-3.5, 10.5, -7.0, 3.5, 17.5, -14.0, 1.2));
    private static final EntityRayTracer.RayTracePart TRAY_BOX = new EntityRayTracer.RayTracePart(MopedEntity.createBoxScaled(-4.0, 9.5, -6.5, 4.0, 10.5, -14.5, 1.2));
    private static final Map<EntityRayTracer.RayTracePart, EntityRayTracer.TriangleRayTraceList> interactionBoxMapStatic = (Map)DistExecutor.callWhenOn((Dist)Dist.CLIENT, () -> () -> {
        HashMap<EntityRayTracer.RayTracePart, EntityRayTracer.TriangleRayTraceList> map = new HashMap<EntityRayTracer.RayTracePart, EntityRayTracer.TriangleRayTraceList>();
        map.put(CHEST_BOX, EntityRayTracer.boxToTriangles(CHEST_BOX.getBox(), null));
        map.put(TRAY_BOX, EntityRayTracer.boxToTriangles(TRAY_BOX.getBox(), null));
        return map;
    });
    private StorageInventory inventory;
    @OnlyIn(value=Dist.CLIENT)
    private float openProgress;
    @OnlyIn(value=Dist.CLIENT)
    private float prevOpenProgress;

    public MopedEntity(EntityType<? extends MopedEntity> type, Level worldIn) {
        super(type, worldIn);
        this.setMaxSpeed(35.0f);
        this.setTurnSensitivity(5);
        this.setMaxTurnAngle(45);
        this.setFuelCapacity(12000.0f);
        this.setFuelConsumption(0.225f);
    }

    @Override
    public void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(CHEST, false);
        this.entityData.define(CHEST_OPEN, false);
        this.entityData.define(PIZZA_BAG, false);
    }

    @Override
    public SoundEvent getEngineSound() {
        return (SoundEvent)ModSounds.ENTITY_MOPED_ENGINE.get();
    }

    @Override
    public float getMinEnginePitch() {
        return 0.5f;
    }

    @Override
    public float getMaxEnginePitch() {
        return 1.2f;
    }

    @Override
    public boolean canBeColored() {
        return true;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag compound) {
        super.readAdditionalSaveData(compound);
        if (compound.contains("PizzaBag")) {
            this.setPizzaBag(compound.getBoolean("PizzaBag"));
        }
        if (compound.contains("Chest", 1)) {
            this.setChest(compound.getBoolean("Chest"));
            if (compound.contains("Inventory", 9)) {
                this.initInventory();
                InventoryUtil.readInventoryToNBT(compound, "Inventory", this.inventory);
            }
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag compound) {
        super.addAdditionalSaveData(compound);
        compound.putBoolean("PizzaBag", this.hasPizzaBag());
        compound.putBoolean("Chest", this.hasChest());
        if (this.hasChest() && this.inventory != null) {
            InventoryUtil.writeInventoryToNBT(compound, "Inventory", (Container)this.inventory);
        }
    }

    @Override
    public boolean hasChest() {
        return (Boolean)this.entityData.get(CHEST);
    }

    public void setChest(boolean chest) {
        this.entityData.set(CHEST, chest);
    }

    public boolean hasPizzaBag() {
        return (Boolean)this.entityData.get(PIZZA_BAG);
    }

    public void setPizzaBag(boolean pizzaBag) {
        this.entityData.set(PIZZA_BAG, pizzaBag);
    }

    private void initInventory() {
        StorageInventory original = this.inventory;
        this.inventory = new StorageInventory(this, 27);
        if (original != null) {
            for (int i = 0; i < original.getContainerSize(); ++i) {
                ItemStack stack = original.getItem(i);
                if (stack.isEmpty()) continue;
                this.inventory.setItem(i, stack.copy());
            }
        }
    }

    @Override
    protected void onVehicleDestroyed(LivingEntity entity) {
        super.onVehicleDestroyed(entity);
        if (this.hasChest() && this.inventory != null) {
            Containers.dropContents((Level)this.level(), (Entity)this, (Container)this.inventory);
        }
    }

    @Override
    @Nullable
    public StorageInventory getInventory() {
        if (this.hasChest() && this.inventory == null) {
            this.initInventory();
        }
        return this.inventory;
    }

    @Override
    public void attachChest(ItemStack stack) {
        if (!stack.isEmpty() && stack.getItem() == Item.byBlock((Block)Blocks.CHEST)) {
            CompoundTag blockEntityTag;
            this.setChest(true);
            this.initInventory();
            CompoundTag itemTag = stack.getTag();
            if (itemTag != null && !(blockEntityTag = itemTag.getCompound("BlockEntityTag")).isEmpty() && blockEntityTag.contains("Items", 9)) {
                NonNullList chestInventory = NonNullList.withSize((int)27, ItemStack.EMPTY);
                ContainerHelper.loadAllItems((CompoundTag)blockEntityTag, (NonNullList)chestInventory);
                for (int i = 0; i < chestInventory.size(); ++i) {
                    this.inventory.setItem(i, (ItemStack)chestInventory.get(i));
                }
            }
        }
    }

    @Override
    public void removeChest() {
        if (this.inventory != null) {
            Vec3 target = this.getChestPosition();
            InventoryUtil.dropInventoryItems(this.level(), target.x, target.y, target.z, (Container)this.inventory);
            this.inventory = null;
            this.setChest(false);
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ITEM_BREAK, SoundSource.BLOCKS, 1.0f, 1.0f);
            this.level().addFreshEntity((Entity)new ItemEntity(this.level(), target.x, target.y, target.z, new ItemStack((ItemLike)Blocks.CHEST)));
        }
    }

    @Override
    public boolean isLockable() {
        return false;
    }

    @Override
    public Component getStorageName() {
        return this.getDisplayName();
    }

    @Override
    public void startOpen(Player player) {
        Vec3 target = this.getChestPosition();
        this.level().playSound(null, target.x, target.y, target.z, SoundEvents.CHEST_OPEN, this.getSoundSource(), 0.5f, 0.9f);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.hasChest()) {
            if (!this.level().isClientSide()) {
                this.entityData.set(CHEST_OPEN, (this.getPlayerCountInChest() > 0 ? 1 : 0));
            } else {
                this.prevOpenProgress = this.openProgress;
                if (((Boolean)this.entityData.get(CHEST_OPEN)).booleanValue()) {
                    this.openProgress = Math.min(1.0f, this.openProgress + 0.1f);
                } else {
                    float lastOpenProgress = this.openProgress;
                    this.openProgress = Math.max(0.0f, this.openProgress - 0.1f);
                    if (this.openProgress < 0.5f && lastOpenProgress >= 0.5f) {
                        Vec3 target = this.getChestPosition();
                        this.level().playLocalSound(target.x, target.y, target.z, SoundEvents.CHEST_CLOSE, this.getSoundSource(), 0.5f, this.level().random.nextFloat() * 0.1f + 0.9f, false);
                    }
                }
            }
        }
    }

    protected Vec3 getChestPosition() {
        return new Vec3(0.0, 1.0, -0.75).yRot(-(this.getYRot() - this.additionalYaw) * ((float)Math.PI / 180)).add(this.position());
    }

    protected int getPlayerCountInChest() {
        if (!this.hasChest()) {
            return 0;
        }
        int count = 0;
        Iterator iterator = this.level().getEntitiesOfClass(Player.class, this.getBoundingBox().inflate(5.0)).iterator();
        while (iterator.hasNext()) {
            IStorage container;
            Player player = (Player)iterator.next();
            if (!(player.containerMenu instanceof StorageContainer) || (container = ((StorageContainer)player.containerMenu).getStorageInventory()) != this) continue;
            ++count;
        }
        return count;
    }

    @OnlyIn(value=Dist.CLIENT)
    public float getOpenProgress() {
        return this.openProgress;
    }

    @OnlyIn(value=Dist.CLIENT)
    public float getPrevOpenProgress() {
        return this.prevOpenProgress;
    }
}
