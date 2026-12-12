package ro.solarstudios.flowcity.egk.jobs.cavou.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import ro.solarstudios.flowcity.egk.jobs.cavou.ModItems;
import ro.solarstudios.flowcity.egk.jobs.cavou.config.ModCommonConfigs;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.network.packet.PacketShowNotification;

public class GraveRobberMerchant
extends PathfinderMob {
    private BlockPos spawnPos = null;

    public GraveRobberMerchant(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    protected void registerGoals() {
        this.goalSelector.addGoal(0, (Goal)new FloatGoal((Mob)this));
        this.goalSelector.addGoal(1, (Goal)new WaterAvoidingRandomStrollGoal((PathfinderMob)this, 1.0));
        this.goalSelector.addGoal(2, (Goal)new LookAtPlayerGoal((Mob)this, Player.class, 6.0f));
        this.goalSelector.addGoal(3, (Goal)new RandomLookAroundGoal((Mob)this));
    }

    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (this.spawnPos != null) {
            tag.putLong("SpawnPos", this.spawnPos.asLong());
        }
    }

    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("SpawnPos")) {
            this.spawnPos = BlockPos.of((long)tag.getLong("SpawnPos"));
        }
    }

    public void tick() {
        super.tick();
        if (!this.level().isClientSide()) {
            int despawnSec;
            if (this.spawnPos == null) {
                this.spawnPos = this.blockPosition();
            }
            int radius = (Integer)ModCommonConfigs.MERCHANT_WALK_RADIUS.get();
            if (!this.hasRestriction() || !this.getRestrictCenter().equals((Object)this.spawnPos) || this.getRestrictRadius() != (float)radius) {
                this.restrictTo(this.spawnPos, radius);
            }
            if ((despawnSec = ((Integer)ModCommonConfigs.MERCHANT_DESPAWN_SECONDS.get()).intValue()) > 0 && this.tickCount >= despawnSec * 20) {
                Level level = this.level();
                if (level instanceof ServerLevel) {
                    ServerLevel serverLevel = (ServerLevel)level;
                    serverLevel.sendParticles((ParticleOptions)ParticleTypes.POOF, this.getX(), this.getY() + 1.0, this.getZ(), 20, 0.3, 0.5, 0.3, 0.02);
                }
                this.discard();
            }
        }
    }

    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack heldItem = player.getItemInHand(hand);
        Level level = this.level();
        int rewardEmeralds = 0;
        if (heldItem.is((Item)ModItems.ANCIENT_BRONZE_COIN.get())) {
            rewardEmeralds = 1;
        } else if (heldItem.is((Item)ModItems.ANCIENT_SILVER_COIN.get())) {
            rewardEmeralds = 2;
        } else if (heldItem.is((Item)ModItems.ANCIENT_GOLD_COIN.get())) {
            rewardEmeralds = 8;
        } else if (heldItem.is((Item)ModItems.GOLDEN_DAGGER.get())) {
            rewardEmeralds = 15;
        } else if (heldItem.is((Item)ModItems.GOLD_CHAIN.get())) {
            rewardEmeralds = 5;
        } else if (heldItem.is((Item)ModItems.GOLD_RING.get())) {
            rewardEmeralds = 4;
        } else if (heldItem.is((Item)ModItems.ROYAL_CROWN.get())) {
            rewardEmeralds = 20;
        } else if (heldItem.is((Item)ModItems.SILVER_CHAIN.get())) {
            rewardEmeralds = 3;
        } else if (heldItem.is((Item)ModItems.SILVER_RING.get())) {
            rewardEmeralds = 2;
        } else if (heldItem.is((Item)ModItems.ALUMINUM_TEETH.get())) {
            rewardEmeralds = 1;
        } else if (heldItem.is((Item)ModItems.ALUMINUM_DOG_TAG.get())) {
            rewardEmeralds = 1;
        }
        if (rewardEmeralds > 0) {
            if (level.isClientSide()) {
                return InteractionResult.SUCCESS;
            }
            MutableComponent itemDisplayName = Component.translatable((String)heldItem.getItem().getDescriptionId());
            heldItem.shrink(1);
            ItemStack emeralds = new ItemStack((ItemLike)Items.EMERALD, rewardEmeralds);
            if (!player.getInventory().add(emeralds)) {
                player.drop(emeralds, false);
            }
            level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.VILLAGER_YES, SoundSource.NEUTRAL, 1.0f, 1.0f);
            level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.NEUTRAL, 1.0f, 1.0f);
            if (player instanceof ServerPlayer) {
                ServerPlayer serverPlayer = (ServerPlayer)player;
                ModNetwork.sendToPlayer(new PacketShowNotification("\u00a7a[Negustor] Multumesc! Poftim " + rewardEmeralds + " smaralde pentru " + String.valueOf(itemDisplayName) + ".", false), serverPlayer);
            }
            return InteractionResult.sidedSuccess((boolean)level.isClientSide());
        }
        if (hand == InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            level.playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.VILLAGER_NO, SoundSource.NEUTRAL, 1.0f, 1.0f);
            if (player instanceof ServerPlayer) {
                ServerPlayer serverPlayer = (ServerPlayer)player;
                ModNetwork.sendToPlayer(new PacketShowNotification("\u00a7e[Negustor] Salut! Ai gasit ceva valoros in cavouri? Cumpar monede vechi, inele, potire, coroane si pumnale!", false), serverPlayer);
            }
        }
        return InteractionResult.sidedSuccess((boolean)level.isClientSide());
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20.0).add(Attributes.MOVEMENT_SPEED, 0.25);
    }
}
