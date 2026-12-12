package ro.solarstudios.flowcity.fvehicle.item;

import ro.solarstudios.flowcity.fvehicle.client.render.MotorcyclePaddockStandClientExtensions;
import java.util.List;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.fml.DistExecutor;

public class MotorcycleStandSetItem
extends Item {
    public MotorcycleStandSetItem(Item.Properties properties) {
        super(properties);
    }

    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> consumer.accept(new MotorcyclePaddockStandClientExtensions()));
    }

    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add((Component)Component.translatable((String)"item.fvehicle.motorcycle_stand_set.desc1").withStyle(ChatFormatting.GRAY));
        tooltip.add((Component)Component.translatable((String)"item.fvehicle.motorcycle_stand_set.desc2").withStyle(ChatFormatting.YELLOW));
    }
}
