package ro.solarstudios.flowcity.egk.jobs.cavou.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import ro.solarstudios.flowcity.egk.jobs.cavou.ModBlocks;
import ro.solarstudios.flowcity.egk.jobs.cavou.ModItems;
import ro.solarstudios.flowcity.egk.jobs.cavou.block.CavouBlock;
import ro.solarstudios.flowcity.egk.jobs.cavou.block.entity.CavouBlockEntity;
import ro.solarstudios.flowcity.egk.jobs.cavou.world.CavouSavedData;

public class GhostEntity
extends Zombie {
    private int freezeTicks = 0;
    private BlockPos cavouPos = null;
    private boolean graveUnlocked = false;

    public GhostEntity(EntityType<? extends Zombie> type, Level level) {
        super(type, level);
    }

    public void setFreezeTicks(int ticks) {
        this.freezeTicks = ticks;
    }

    public void setCavouPos(BlockPos pos) {
        this.cavouPos = pos;
    }

    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("FreezeTicks", this.freezeTicks);
        if (this.cavouPos != null) {
            tag.putLong("CavouPos", this.cavouPos.asLong());
        }
    }

    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.freezeTicks = tag.getInt("FreezeTicks");
        if (tag.contains("CavouPos")) {
            this.cavouPos = BlockPos.of((long)tag.getLong("CavouPos"));
        }
    }

    private void handleGraveUnlock(boolean defeated) {
        if (this.graveUnlocked || this.cavouPos == null || this.level().isClientSide()) {
            return;
        }
        this.graveUnlocked = true;
        Level level = this.level();
        if (level instanceof ServerLevel) {
            BlockEntity blockEntity;
            ServerLevel serverLevel = (ServerLevel)level;
            boolean updatedBE = false;
            if (serverLevel.hasChunkAt(this.cavouPos) && (blockEntity = serverLevel.getBlockEntity(this.cavouPos)) instanceof CavouBlockEntity) {
                CavouBlockEntity cavouBE = (CavouBlockEntity)blockEntity;
                if (this.getUUID().equals(cavouBE.getSpawnedGhostUUID()) || cavouBE.getSpawnedGhostUUID() != null) {
                    if (defeated) {
                        cavouBE.setGhostDefeated(true);
                        cavouBE.setLastLootedTime(serverLevel.getGameTime());
                        cavouBE.setChanged();
                        cavouBE.dropLootInWorld();
                        serverLevel.playSound(null, this.cavouPos, SoundEvents.STONE_BREAK, SoundSource.BLOCKS, 1.0f, 0.7f);
                        BlockState state = serverLevel.getBlockState(this.cavouPos);
                        if (state.hasProperty((Property)CavouBlock.CRACKED)) {
                            serverLevel.setBlock(this.cavouPos, (BlockState)state.setValue((Property)CavouBlock.CRACKED, (Comparable)Boolean.valueOf(true)), 3);
                            BlockPos neighborPos = this.cavouPos.relative((Direction)state.getValue((Property)CavouBlock.FACING));
                            BlockState neighborState = serverLevel.getBlockState(neighborPos);
                            if (neighborState.is((Block)ModBlocks.CAVOU_BLOCK.get()) && neighborState.hasProperty((Property)CavouBlock.CRACKED)) {
                                serverLevel.setBlock(neighborPos, (BlockState)neighborState.setValue((Property)CavouBlock.CRACKED, (Comparable)Boolean.valueOf(true)), 3);
                            }
                        }
                    }
                    cavouBE.setSpawnedGhostUUID(null);
                    cavouBE.setChanged();
                    updatedBE = true;
                }
            }
            if (!updatedBE) {
                CavouSavedData savedData = CavouSavedData.get(serverLevel);
                if (defeated) {
                    savedData.queueGraveDefeat(this.cavouPos);
                } else {
                    savedData.queueGraveUnlock(this.cavouPos);
                }
            }
        }
    }

    public void tick() {
        super.tick();
        if (!this.level().isClientSide() && this.tickCount >= 2400) {
            Level level = this.level();
            if (level instanceof ServerLevel) {
                ServerLevel serverLevel = (ServerLevel)level;
                serverLevel.sendParticles((ParticleOptions)ParticleTypes.POOF, this.getX(), this.getY() + 1.0, this.getZ(), 20, 0.3, 0.5, 0.3, 0.02);
            }
            this.handleGraveUnlock(false);
            this.discard();
            return;
        }
        if (!this.level().isClientSide() && this.freezeTicks > 0) {
            Level level;
            --this.freezeTicks;
            if (this.freezeTicks == 0) {
                this.setNoAi(false);
            } else if (this.freezeTicks % 5 == 0 && (level = this.level()) instanceof ServerLevel) {
                ServerLevel serverLevel = (ServerLevel)level;
                serverLevel.sendParticles((ParticleOptions)ParticleTypes.PORTAL, this.getX(), this.getY() + 1.0, this.getZ(), 4, 0.2, 0.2, 0.2, 0.05);
            }
        }
    }

    public void remove(Entity.RemovalReason reason) {
        if (!this.level().isClientSide() && reason.shouldDestroy() && this.cavouPos != null) {
            this.handleGraveUnlock(false);
        }
        super.remove(reason);
    }

    protected boolean isSunBurnTick() {
        return false;
    }

    protected boolean shouldDropLoot() {
        return false;
    }

    protected SoundEvent getAmbientSound() {
        return SoundEvents.PHANTOM_AMBIENT;
    }

    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return SoundEvents.PHANTOM_HURT;
    }

    protected SoundEvent getDeathSound() {
        return SoundEvents.PHANTOM_DEATH;
    }

    protected void playStepSound(BlockPos pos, BlockState blockState) {
    }

    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypes.FELL_OUT_OF_WORLD) || source.is(DamageTypes.GENERIC_KILL)) {
            return super.hurt(source, amount);
        }
        if (this.cavouPos == null) {
            return super.hurt(source, amount);
        }
        Entity entity = source.getEntity();
        if (entity instanceof Player) {
            boolean hasCross;
            Player player = (Player)entity;
            boolean bl = hasCross = player.getItemInHand(InteractionHand.MAIN_HAND).is((Item)ModItems.CROSS.get()) || player.getItemInHand(InteractionHand.OFF_HAND).is((Item)ModItems.CROSS.get());
            if (hasCross) {
                if (this.invulnerableTime > 10) {
                    if (!this.level().isClientSide()) {
                        this.playSound(SoundEvents.SHIELD_BLOCK, 0.8f, 1.2f);
                    }
                    return false;
                }
                InteractionHand crossHand = player.getItemInHand(InteractionHand.MAIN_HAND).is((Item)ModItems.CROSS.get()) ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
                ItemStack crossStack = player.getItemInHand(crossHand);
                crossStack.hurtAndBreak(1, (LivingEntity)player, p -> p.broadcastBreakEvent(crossHand));
                float damageAmount = this.getMaxHealth() / 5.0f;
                return super.hurt(source, damageAmount);
            }
        }
        if (!this.level().isClientSide()) {
            this.playSound(SoundEvents.VEX_HURT, 1.0f, 0.5f);
            entity = this.level();
            if (entity instanceof ServerLevel) {
                ServerLevel serverLevel = (ServerLevel)entity;
                serverLevel.sendParticles((ParticleOptions)ParticleTypes.POOF, this.getX(), this.getY() + 1.0, this.getZ(), 8, 0.2, 0.2, 0.2, 0.02);
            }
        }
        return false;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Zombie.createAttributes().add(Attributes.MAX_HEALTH, 20.0).add(Attributes.MOVEMENT_SPEED, 0.56).add(Attributes.ATTACK_DAMAGE, 12.0);
    }

    public boolean doHurtTarget(Entity target) {
        boolean flag = super.doHurtTarget(target);
        if (flag && target instanceof LivingEntity) {
            LivingEntity living = (LivingEntity)target;
            if (this.getRandom().nextFloat() < 0.4f) {
                living.setDeltaMovement(living.getDeltaMovement().add(0.0, 0.5, 0.0));
                living.hurtMarked = true;
                if (!this.level().isClientSide()) {
                    this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.PHANTOM_BITE, this.getSoundSource(), 1.0f, 0.6f);
                }
            }
        }
        return flag;
    }

    public void die(DamageSource cause) {
        this.handleGraveUnlock(true);
        super.die(cause);
    }
}
