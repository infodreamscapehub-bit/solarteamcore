package ro.solarstudios.flowcity.egk.utility.medical;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.fml.DistExecutor;
import ro.solarstudios.flowcity.egk.utility.items.ModItems;
import ro.solarstudios.flowcity.egk.utility.medical.BloodBagItem;
import ro.solarstudios.flowcity.egk.utility.medical.IvStandEntity;
import ro.solarstudios.flowcity.egk.utility.medical.client.IvStandClientExtensions;
import org.jetbrains.annotations.Nullable;

public class IvStandItem
extends Item {
    public static final String TAG_HAS_BLOOD_BAG = "HasBloodBag";
    public static final String TAG_BLOOD_TICKS = "BloodTicksRemaining";

    public IvStandItem(Item.Properties properties) {
        super(properties);
    }

    public static boolean hasBloodBag(@Nullable ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        CompoundTag tag = stack.getTag();
        return tag != null && tag.getBoolean(TAG_HAS_BLOOD_BAG) && IvStandItem.getBloodTicks(stack) > 0;
    }

    public static int getBloodTicks(@Nullable ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return 0;
        }
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.getBoolean(TAG_HAS_BLOOD_BAG)) {
            return 0;
        }
        if (!tag.contains(TAG_BLOOD_TICKS)) {
            return 3600;
        }
        return Mth.clamp((int)tag.getInt(TAG_BLOOD_TICKS), (int)0, (int)3600);
    }

    public static ItemStack createStack(boolean hasBag, int bloodTicks) {
        return IvStandItem.createStack((Item)ModItems.TREPIED_TRANSFUZII.get(), hasBag, bloodTicks);
    }

    public static ItemStack createStack(Item standItem, boolean hasBag, int bloodTicks) {
        int clamped;
        ItemStack stack = new ItemStack((ItemLike)standItem);
        clamped = hasBag ? Mth.clamp((int)bloodTicks, (int)0, (int)3600) : 0;
        if (hasBag && clamped > 0) {
            CompoundTag tag = stack.getOrCreateTag();
            tag.putBoolean(TAG_HAS_BLOOD_BAG, true);
            tag.putInt(TAG_BLOOD_TICKS, clamped);
        }
        return stack;
    }

    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        BlockPos clicked = context.getClickedPos();
        Direction face = context.getClickedFace();
        BlockPos target = level.getBlockState(clicked).canBeReplaced() ? clicked : clicked.relative(face);
        Vec3 spawnPos = Vec3.atBottomCenterOf((Vec3i)target);
        IvStandEntity stand = new IvStandEntity((EntityType)IvStandEntity.TYPE.get(), level);
        float yaw = player != null ? Mth.wrapDegrees((float)(player.getYRot() + 180.0f)) : 0.0f;
        stand.moveTo(spawnPos.x, spawnPos.y, spawnPos.z, yaw, 0.0f);
        if (!level.noCollision((Entity)stand, stand.getBoundingBox())) {
            if (player != null) {
                player.displayClientMessage((Component)Component.literal((String)"Nu este suficient spatiu pentru trepied aici.").withStyle(ChatFormatting.RED), true);
            }
            return InteractionResult.FAIL;
        }
        ItemStack stack = context.getItemInHand();
        boolean hasBag = IvStandItem.hasBloodBag(stack);
        int ticks = hasBag ? IvStandItem.getBloodTicks(stack) : 0;
        stand.setBagState(hasBag, ticks);
        level.addFreshEntity((Entity)stand);
        level.playSound(null, stand.getX(), stand.getY(), stand.getZ(), SoundEvents.LANTERN_PLACE, SoundSource.PLAYERS, 0.7f, 1.05f);
        if (player == null || !player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        return InteractionResult.CONSUME;
    }

    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        if (IvStandItem.hasBloodBag(stack)) {
            int pct = BloodBagItem.getBloodPercent(IvStandItem.getBloodTicks(stack));
            tooltip.add((Component)Component.literal((String)("Punga de sange montata: " + pct + "%")).withStyle(ChatFormatting.RED));
        } else {
            tooltip.add((Component)Component.literal((String)"Fara punga de sange").withStyle(ChatFormatting.GRAY));
        }
        tooltip.add((Component)Component.literal((String)"Click dreapta in ambulanta sau pe sol pentru plasare").withStyle(ChatFormatting.DARK_GRAY));
    }

    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> consumer.accept(new IvStandClientExtensions()));
    }
}
