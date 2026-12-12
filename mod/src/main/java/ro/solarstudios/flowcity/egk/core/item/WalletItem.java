package ro.solarstudios.flowcity.egk.core.item;

import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** FlowCity nu are portofelul EGK: asigurarile se cauta doar in inventar. */
public final class WalletItem {
    private WalletItem() {}
    public static boolean isWallet(ItemStack s) { return false; }
    public static int purgeMatchingItemsFromWallet(Player p, ItemStack wallet, int from, int to, Predicate<ItemStack> match) { return 0; }
    public static void forEachItemInWallet(Player p, ItemStack wallet, int from, int to, Consumer<ItemStack> action) {}
}
