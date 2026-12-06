package ro.solarstudios.flowcity.winter;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/** Ceai cald: te incalzeste 3 minute (efect Fire Resistance, pe care pluginul Winter il citeste ca "incalzit") si opreste inghetul. */
public class TeaItem extends Item {
    public TeaItem() {
        super(ro.solarstudios.flowcity.content.ModContent.props().stacksTo(16));
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.DRINK;
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 32;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return ItemUtils.startUsingInstantly(level, player, hand);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!level.isClientSide) {
            entity.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 3600, 0, false, false, true));
            entity.setTicksFrozen(0);
        }
        if (entity instanceof Player && !((Player) entity).getAbilities().instabuild) stack.shrink(1);
        return stack;
    }
}
