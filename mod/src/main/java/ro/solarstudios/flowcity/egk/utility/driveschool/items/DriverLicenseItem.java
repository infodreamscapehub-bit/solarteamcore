package ro.solarstudios.flowcity.egk.utility.driveschool.items;

import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public class DriverLicenseItem
extends Item {
    public DriverLicenseItem(Item.Properties properties) {
        super(properties);
    }

    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        CompoundTag tag = stack.getTag();
        if (tag != null && tag.contains("OwnerName")) {
            String owner = tag.getString("OwnerName");
            String category = tag.contains("Category") ? tag.getString("Category") : "B";
            String cnp = tag.contains("CNP") ? tag.getString("CNP") : "N/A";
            tooltip.add((Component)Component.literal((String)("\u00a77Titular: \u00a7f" + owner)));
            tooltip.add((Component)Component.literal((String)("\u00a77Categorie: \u00a7aCat. " + category)));
            tooltip.add((Component)Component.literal((String)("\u00a77CNP: \u00a78" + cnp)));
            if (tag.contains("IssueDate")) {
                tooltip.add((Component)Component.literal((String)("\u00a77Emis la: \u00a7f" + tag.getString("IssueDate"))));
            }
            if (tag.contains("ExpiryDate")) {
                tooltip.add((Component)Component.literal((String)("\u00a7cExpira la: \u00a7f" + tag.getString("ExpiryDate"))));
            }
            if (!tag.contains("IssueDate") && !tag.contains("ExpiryDate")) {
                tooltip.add((Component)Component.literal((String)"\u00a7aStatus: VALID (Academia Auto FlowCity)"));
            }
        } else {
            tooltip.add((Component)Component.literal((String)"\u00a77Permis de Conducere Neconfigurat"));
            tooltip.add((Component)Component.literal((String)"\u00a7eEmis de Academia Auto FlowCity"));
        }
    }
}
