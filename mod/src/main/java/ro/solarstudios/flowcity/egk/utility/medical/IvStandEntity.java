package ro.solarstudios.flowcity.egk.utility.medical;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializer;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.RegistryObject;
import ro.solarstudios.flowcity.egk.utility.items.ModItems;
import ro.solarstudios.flowcity.egk.utility.medical.BloodBagItem;
import ro.solarstudios.flowcity.egk.utility.medical.IvStandItem;

public class IvStandEntity
extends Entity {
    public static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create((IForgeRegistry)ForgeRegistries.ENTITY_TYPES, (String)"eutility");
    public static final RegistryObject<EntityType<IvStandEntity>> TYPE = TYPES.register("iv_stand", () -> EntityType.Builder.of(IvStandEntity::new, (MobCategory)MobCategory.MISC).sized(0.55f, 1.5f).clientTrackingRange(10).updateInterval(2).build("eutility:iv_stand"));
    private static final EntityDataAccessor<Boolean> HAS_BAG = SynchedEntityData.defineId(IvStandEntity.class, (EntityDataSerializer)EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> BLOOD_TICKS = SynchedEntityData.defineId(IvStandEntity.class, (EntityDataSerializer)EntityDataSerializers.INT);

    public IvStandEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.blocksBuilding = true;
    }

    protected void defineSynchedData() {
        this.entityData.define(HAS_BAG, false);
        this.entityData.define(BLOOD_TICKS, 0);
    }

    public boolean hasBloodBag() {
        return (Boolean)this.entityData.get(HAS_BAG) != false && this.getBloodTicks() > 0;
    }

    public int getBloodTicks() {
        return (Integer)this.entityData.get(BLOOD_TICKS);
    }

    public void setBagState(boolean hasBag, int bloodTicks) {
        int clamped = hasBag ? Mth.clamp((int)bloodTicks, (int)0, (int)3600) : 0;
        boolean valid = hasBag && clamped > 0;
        this.entityData.set(HAS_BAG, valid);
        this.entityData.set(BLOOD_TICKS, clamped);
    }

    public boolean isPickable() {
        return true;
    }

    public boolean isPushable() {
        return false;
    }

    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    public void tick() {
        super.tick();
        if (!this.isNoGravity()) {
            Vec3 motion = this.getDeltaMovement();
            double vy = this.onGround() ? 0.0 : Math.max(-0.8, motion.y - 0.04);
            this.move(MoverType.SELF, new Vec3(0.0, vy, 0.0));
            if (this.onGround()) {
                this.setDeltaMovement(Vec3.ZERO);
            } else {
                this.setDeltaMovement(0.0, vy, 0.0);
            }
        }
    }

    public InteractionResult interact(Player player, InteractionHand hand) {
        if (player == null || hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (this.level().isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        ItemStack held = player.getItemInHand(hand);
        if (player.isCrouching()) {
            ItemStack picked = IvStandItem.createStack(this.hasBloodBag(), this.getBloodTicks());
            IvStandEntity.giveOrDrop(player, picked);
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.65f, 1.05f);
            this.discard();
            return InteractionResult.CONSUME;
        }
        if (held.is((Item)ModItems.PUNGA_SANGE.get())) {
            if (this.hasBloodBag()) {
                player.displayClientMessage((Component)Component.literal((String)"Trepiedul are deja o punga de sange montata.").withStyle(ChatFormatting.YELLOW), true);
                return InteractionResult.CONSUME;
            }
            int ticks = BloodBagItem.getBloodTicks(held);
            if (ticks <= 0) {
                player.displayClientMessage((Component)Component.literal((String)"Aceasta punga de sange este goala.").withStyle(ChatFormatting.RED), true);
                return InteractionResult.CONSUME;
            }
            this.setBagState(true, ticks);
            if (!player.getAbilities().instabuild) {
                held.shrink(1);
            }
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ARMOR_EQUIP_GENERIC, SoundSource.PLAYERS, 0.7f, 1.2f);
            player.displayClientMessage((Component)Component.literal((String)("Ai atasat punga de sange pe trepied (" + BloodBagItem.getBloodPercent(ticks) + "%).")).withStyle(ChatFormatting.GREEN), true);
            return InteractionResult.CONSUME;
        }
        if (held.isEmpty() && this.hasBloodBag()) {
            int ticks = this.getBloodTicks();
            IvStandEntity.giveOrDrop(player, BloodBagItem.createWithTicks(ticks));
            this.setBagState(false, 0);
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.6f, 1.1f);
            player.displayClientMessage((Component)Component.literal((String)("Ai scos punga de sange (" + BloodBagItem.getBloodPercent(ticks) + "%).")).withStyle(ChatFormatting.AQUA), true);
            return InteractionResult.CONSUME;
        }
        if (this.hasBloodBag()) {
            player.displayClientMessage((Component)Component.literal((String)("Punga de sange: " + BloodBagItem.getBloodPercent(this.getBloodTicks()) + "% | Mana goala: scoate punga | Shift+Click: ridica trepied")).withStyle(ChatFormatting.GRAY), true);
        } else {
            player.displayClientMessage((Component)Component.literal((String)"Trepied gol | Click cu Punga de Sange: ataseaza | Shift+Click: ridica").withStyle(ChatFormatting.GRAY), true);
        }
        return InteractionResult.CONSUME;
    }

    private static void giveOrDrop(Player player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    protected void readAdditionalSaveData(CompoundTag tag) {
        boolean hasBag = tag.getBoolean("HasBloodBag");
        int ticks = tag.contains("BloodTicksRemaining") ? tag.getInt("BloodTicksRemaining") : (hasBag ? 3600 : 0);
        this.setBagState(hasBag, ticks);
    }

    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putBoolean("HasBloodBag", this.hasBloodBag());
        tag.putInt("BloodTicksRemaining", this.getBloodTicks());
    }

    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket((Entity)this);
    }
}
