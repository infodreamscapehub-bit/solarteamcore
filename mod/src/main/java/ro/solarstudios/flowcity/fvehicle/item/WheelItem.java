package ro.solarstudios.flowcity.fvehicle.item;

import ro.solarstudios.flowcity.fvehicle.entity.IWheelType;
import ro.solarstudios.flowcity.fvehicle.item.IDyeable;
import ro.solarstudios.flowcity.fvehicle.item.PartItem;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

public class WheelItem
extends PartItem
implements IDyeable {
    private IWheelType wheelType;

    public WheelItem(IWheelType wheelType, Item.Properties properties) {
        super(properties);
        this.wheelType = wheelType;
    }

    public IWheelType getWheelType() {
        return this.wheelType;
    }

    @OnlyIn(value=Dist.CLIENT)
    public void appendHoverText(ItemStack stack, @Nullable Level worldIn, List<Component> tooltip, TooltipFlag flagIn) {
        tooltip.add((Component)Component.translatable((String)"vehicle.wheel_info.road_multiplier").append(": ").withStyle(ChatFormatting.YELLOW).append((Component)Component.literal((String)(this.wheelType.getRoadMultiplier() + "x")).withStyle(ChatFormatting.GRAY)));
        tooltip.add((Component)Component.translatable((String)"vehicle.wheel_info.dirt_multiplier").append(": ").withStyle(ChatFormatting.YELLOW).append((Component)Component.literal((String)(this.wheelType.getDirtMultiplier() + "x")).withStyle(ChatFormatting.GRAY)));
        tooltip.add((Component)Component.translatable((String)"vehicle.wheel_info.snow_multiplier").append(": ").withStyle(ChatFormatting.YELLOW).append((Component)Component.literal((String)(this.wheelType.getSnowMultiplier() + "x")).withStyle(ChatFormatting.GRAY)));
    }
}
