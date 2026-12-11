package ro.solarstudios.flowcity.egk.ecase.core.network.packet;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.ecase.client.ClientAccess;
import ro.solarstudios.flowcity.egk.ecase.core.Crate;
import ro.solarstudios.flowcity.egk.ecase.core.CrateReward;
import ro.solarstudios.flowcity.egk.ecase.core.SavedItem;

public class PacketOpenCrateAdminGui {
    private final List<Crate> crates;
    private final List<SavedItem> savedItems;

    public PacketOpenCrateAdminGui(List<Crate> crates, List<SavedItem> savedItems) {
        this.crates = crates;
        this.savedItems = savedItems;
    }

    public PacketOpenCrateAdminGui(FriendlyByteBuf buf) {
        this.crates = new ArrayList<Crate>();
        int crateCount = buf.readInt();
        for (int i = 0; i < crateCount; ++i) {
            String id = buf.readUtf();
            String displayName = buf.readUtf();
            String keyItem = buf.readUtf();
            String particles = buf.readUtf();
            boolean enabled = buf.readBoolean();
            String animationType = buf.readUtf();
            Crate crate = new Crate(id, displayName, keyItem, particles, enabled);
            crate.setAnimationType(animationType);
            int rewardCount = buf.readInt();
            for (int j = 0; j < rewardCount; ++j) {
                int rewardId = buf.readInt();
                double weight = buf.readDouble();
                String rarity = buf.readUtf();
                double heightOffset = buf.readDouble();
                double scale = buf.readDouble();
                String winCommand = buf.readUtf();
                int stock = buf.readInt();
                ItemStack itemStack = buf.readItem();
                crate.addReward(new CrateReward(rewardId, itemStack, weight, rarity, heightOffset, scale, winCommand, stock));
            }
            this.crates.add(crate);
        }
        this.savedItems = new ArrayList<SavedItem>();
        int savedCount = buf.readInt();
        int i = 0;
        while (i < savedCount) {
            int savedId = buf.readInt();
            ItemStack itemStack = buf.readItem();
            this.savedItems.add(new SavedItem(savedId, itemStack));
            ++i;
        }
        return;
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeInt(this.crates.size());
        for (Crate crate : this.crates) {
            buf.writeUtf(crate.getId());
            buf.writeUtf(crate.getDisplayName());
            buf.writeUtf(crate.getKeyItem());
            buf.writeUtf(crate.getParticles());
            buf.writeBoolean(crate.isEnabled());
            buf.writeUtf(crate.getAnimationType());
            buf.writeInt(crate.getRewards().size());
            for (CrateReward reward : crate.getRewards()) {
                buf.writeInt(reward.getId());
                buf.writeDouble(reward.getWeight());
                buf.writeUtf(reward.getRarity());
                buf.writeDouble(reward.getHeightOffset());
                buf.writeDouble(reward.getScale());
                buf.writeUtf(reward.getWinCommand());
                buf.writeInt(reward.getStock());
                buf.writeItem(reward.getItemStack());
            }
        }
        buf.writeInt(this.savedItems.size());
        Iterator<SavedItem> iterator = this.savedItems.iterator();
        while (iterator.hasNext()) {
            SavedItem saved = (SavedItem)iterator.next();
            buf.writeInt(saved.getId());
            buf.writeItem(saved.getItemStack());
        }
        return;
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> ClientAccess.openCrateAdminGui(this.crates, this.savedItems)));
        ctx.get().setPacketHandled(true);
    }
}
