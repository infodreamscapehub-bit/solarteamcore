package ro.solarstudios.flowcity.fvehicle.item;

import ro.solarstudios.flowcity.fvehicle.Config;
import ro.solarstudios.flowcity.fvehicle.client.util.ClientTooltipHelper;
import ro.solarstudios.flowcity.fvehicle.item.IDyeable;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

public class SprayCanItem
extends Item
implements IDyeable {
    public SprayCanItem(Item.Properties properties) {
        super(properties);
    }

    public void appendHoverText(ItemStack stack, @Nullable Level world, List<Component> tooltip, TooltipFlag flag) {
        if (world != null && world.isClientSide()) {
            boolean hasColor = this.hasColor(stack);
            int color = this.getColor(stack);
            String descId = this.getDescriptionId();
            DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> ClientTooltipHelper.addSprayCanTooltip(stack, tooltip, hasColor, color, descId));
        }
    }

    public static CompoundTag getStackTag(ItemStack stack) {
        if (stack.getTag() == null) {
            stack.setTag(new CompoundTag());
        }
        if (stack.getItem() instanceof SprayCanItem) {
            SprayCanItem sprayCan = (SprayCanItem)stack.getItem();
            CompoundTag compound = stack.getTag();
            if (compound != null && !compound.contains("RemainingSprays", 3)) {
                compound.putInt("RemainingSprays", sprayCan.getCapacity(stack));
            }
        }
        return stack.getTag();
    }

    public boolean isBarVisible(ItemStack stack) {
        CompoundTag compound = stack.getTag();
        if (compound != null && compound.contains("RemainingSprays", 3)) {
            int remainingSprays = compound.getInt("RemainingSprays");
            return remainingSprays < this.getCapacity(stack);
        }
        return false;
    }

    public int getBarWidth(ItemStack stack) {
        CompoundTag compound = stack.getTag();
        if (compound != null && compound.contains("RemainingSprays", 3)) {
            return Math.round((float)compound.getInt("RemainingSprays") * 13.0f / (float)this.getCapacity(stack));
        }
        return 0;
    }

    public int getBarColor(ItemStack stack) {
        if (this.hasColor(stack)) {
            return this.getColor(stack);
        }
        return super.getBarColor(stack);
    }

    public float getRemainingSprays(ItemStack stack) {
        CompoundTag compound = stack.getTag();
        if (compound != null && compound.contains("RemainingSprays", 3)) {
            return (float)compound.getInt("RemainingSprays") / (float)this.getCapacity(stack);
        }
        return 0.0f;
    }

    public int getCapacity(ItemStack stack) {
        CompoundTag compound = stack.getTag();
        if (compound != null && compound.contains("Capacity", 3)) {
            return compound.getInt("Capacity");
        }
        return (Integer)Config.SERVER.sprayCanCapacity.get();
    }

    public void refill(ItemStack stack) {
        CompoundTag compound = SprayCanItem.getStackTag(stack);
        compound.putInt("RemainingSprays", this.getCapacity(stack));
    }
}
