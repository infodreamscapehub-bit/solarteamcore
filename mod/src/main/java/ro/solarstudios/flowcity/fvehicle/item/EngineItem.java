package ro.solarstudios.flowcity.fvehicle.item;

import ro.solarstudios.flowcity.fvehicle.common.VehicleRegistry;
import ro.solarstudios.flowcity.fvehicle.entity.IEngineTier;
import ro.solarstudios.flowcity.fvehicle.entity.IEngineType;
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

public class EngineItem
extends PartItem {
    private IEngineType type;
    private IEngineTier tier;

    public EngineItem(IEngineType type, IEngineTier tier, Item.Properties properties) {
        super(properties);
        VehicleRegistry.registerEngine(type, tier, this);
        this.type = type;
        this.tier = tier;
    }

    public IEngineType getEngineType() {
        return this.type;
    }

    public IEngineTier getEngineTier() {
        return this.tier;
    }

    @OnlyIn(value=Dist.CLIENT)
    public void appendHoverText(ItemStack stack, @Nullable Level worldIn, List<Component> tooltip, TooltipFlag flagIn) {
        tooltip.add((Component)Component.translatable((String)"vehicle.engine_info.acceleration").append(": ").withStyle(ChatFormatting.YELLOW).append((Component)Component.literal((String)(this.tier.getAccelerationMultiplier() + "x")).withStyle(ChatFormatting.GRAY)));
        tooltip.add((Component)Component.translatable((String)"vehicle.engine_info.additional_max_speed").append(": ").withStyle(ChatFormatting.YELLOW).append((Component)Component.literal((String)(this.tier.getAdditionalMaxSpeed() + "km/h")).withStyle(ChatFormatting.GRAY)));
    }
}
