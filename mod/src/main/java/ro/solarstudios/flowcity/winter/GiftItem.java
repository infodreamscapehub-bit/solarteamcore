package ro.solarstudios.flowcity.winter;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

/** Cadou de iarna: click dreapta il deschide si primesti obiecte din tabelul data/flowcitycore/loot_tables/gifts/winter.json (editabil). */
public class GiftItem extends Item {
    private static final ResourceLocation TABLE = new ResourceLocation("flowcitycore", "gifts/winter");

    public GiftItem() {
        super(ro.solarstudios.flowcity.content.ModContent.props().stacksTo(16));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && level instanceof ServerLevel) {
            ServerLevel sl = (ServerLevel) level;
            LootTable table = sl.getServer().getLootData().getLootTable(TABLE);
            LootParams params = new LootParams.Builder(sl)
                .withParameter(LootContextParams.ORIGIN, player.position())
                .withParameter(LootContextParams.THIS_ENTITY, player)
                .create(LootContextParamSets.GIFT);
            for (ItemStack r : table.getRandomItems(params)) {
                if (!player.getInventory().add(r)) player.drop(r, false);
            }
            sl.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.2F);
            if (!player.getAbilities().instabuild) stack.shrink(1);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
