package ro.solarstudios.flowcity.egk.utility.items.armor.ghiozdan;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import ro.solarstudios.flowcity.egk.utility.items.armor.ghiozdan.GhiozdanItem;
import ro.solarstudios.flowcity.egk.utility.network.packet.S2C_SyncBackpackVisual;

public final class BackpackVisualState {
    private static final Map<Integer, ItemStack> BACKPACKS_BY_ENTITY_ID = new HashMap<Integer, ItemStack>();

    private BackpackVisualState() {
    }

    public static void apply(S2C_SyncBackpackVisual message) {
        int playerId = message.playerId();
        if (!message.hasBackpack()) {
            BACKPACKS_BY_ENTITY_ID.remove(playerId);
            return;
        }
        Item item = (Item)BuiltInRegistries.ITEM.byId(message.backpackItemId());
        if (!(item instanceof GhiozdanItem)) {
            BACKPACKS_BY_ENTITY_ID.remove(playerId);
            return;
        }
        ItemStack renderStack = new ItemStack((ItemLike)item);
        CompoundTag display = renderStack.getOrCreateTagElement("display");
        display.putInt("color", message.color());
        BACKPACKS_BY_ENTITY_ID.put(playerId, renderStack);
    }

    public static ItemStack get(int playerId) {
        return BACKPACKS_BY_ENTITY_ID.getOrDefault(playerId, ItemStack.EMPTY);
    }

    public static void forget(int playerId) {
        BACKPACKS_BY_ENTITY_ID.remove(playerId);
    }

    public static void clear() {
        BACKPACKS_BY_ENTITY_ID.clear();
    }
}
