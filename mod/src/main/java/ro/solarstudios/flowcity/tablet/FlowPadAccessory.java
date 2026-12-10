package ro.solarstudios.flowcity.tablet;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.network.chat.Style;
import net.minecraft.ChatFormatting;
import ro.solarstudios.flowcity.content.ModContent;

/** Accesoriu FlowPad (husa, stand, tastatura, stylus). Deocamdata doar husa are efect: coloreaza rama tabletei cat o ai in inventar. */
public class FlowPadAccessory extends Item {
    private final String description;

    public FlowPadAccessory(String description) {
        super(ModContent.props().stacksTo(1));
        this.description = description;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.literal(description).withStyle(Style.EMPTY.withColor(ChatFormatting.GRAY)));
    }

    /** True daca jucatorul client are husa FlowPad in inventar (schimba culoarea ramei tabletei). */
    public static boolean caseOn() {
        try {
            if (Minecraft.getInstance().player == null || !ModContent.FLOWPAD_CASE.isPresent()) return false;
            Inventory inv = Minecraft.getInstance().player.getInventory();
            return inv.contains(new ItemStack(ModContent.FLOWPAD_CASE.get()));
        } catch (RuntimeException e) {
            return false;
        }
    }
}
