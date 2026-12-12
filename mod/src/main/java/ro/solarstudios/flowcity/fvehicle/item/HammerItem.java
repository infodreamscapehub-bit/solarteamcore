package ro.solarstudios.flowcity.fvehicle.item;

import ro.solarstudios.flowcity.fvehicle.client.util.ClientTooltipHelper;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

public class HammerItem
extends SwordItem {
    public HammerItem(Item.Properties properties) {
        super((Tier)Tiers.WOOD, 3, -3.0f, properties);
    }

    public void appendHoverText(ItemStack stack, @Nullable Level world, List<Component> list, TooltipFlag flag) {
        if (world != null && world.isClientSide()) {
            DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> ClientTooltipHelper.addTooltip(list, this.getDescriptionId() + ".info"));
        }
    }
}
