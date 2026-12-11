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

public class PacketOpenCratesGui {
    private final List<Crate> crates;
    private final String preselectedCrateId;
    private final boolean isAdmin;

    public PacketOpenCratesGui(List<Crate> crates) {
        this(crates, "", false);
    }

    public PacketOpenCratesGui(List<Crate> crates, String preselectedCrateId) {
        this(crates, preselectedCrateId, false);
    }

    public PacketOpenCratesGui(List<Crate> crates, String preselectedCrateId, boolean isAdmin) {
        this.crates = crates;
        this.preselectedCrateId = preselectedCrateId == null ? "" : preselectedCrateId;
        this.isAdmin = isAdmin;
    }

    public PacketOpenCratesGui(FriendlyByteBuf buf) {
        this.crates = new ArrayList<Crate>();
        this.isAdmin = buf.readBoolean();
        int crateCount = buf.readInt();
        int i = 0;
        while (true) {
            if (i >= crateCount) {
                this.preselectedCrateId = buf.readUtf();
                return;
            }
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
            ++i;
        }
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeBoolean(this.isAdmin);
        buf.writeInt(this.crates.size());
        Iterator<Crate> iterator = this.crates.iterator();
        block0: while (true) {
            if (!iterator.hasNext()) {
                buf.writeUtf(this.preselectedCrateId);
                return;
            }
            Crate crate = iterator.next();
            buf.writeUtf(crate.getId());
            buf.writeUtf(crate.getDisplayName());
            buf.writeUtf(crate.getKeyItem());
            buf.writeUtf(crate.getParticles());
            buf.writeBoolean(crate.isEnabled());
            buf.writeUtf(crate.getAnimationType());
            buf.writeInt(crate.getRewards().size());
            Iterator<CrateReward> iterator2 = crate.getRewards().iterator();
            while (true) {
                if (!iterator2.hasNext()) continue block0;
                CrateReward reward = iterator2.next();
                buf.writeInt(reward.getId());
                buf.writeDouble(reward.getWeight());
                buf.writeUtf(reward.getRarity());
                buf.writeDouble(reward.getHeightOffset());
                buf.writeDouble(reward.getScale());
                buf.writeUtf(this.isAdmin ? reward.getWinCommand() : "");
                buf.writeInt(reward.getStock());
                buf.writeItem(reward.getItemStack());
            }
            break;
        }
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> ClientAccess.openCratesGui(this.crates, this.preselectedCrateId)));
        ctx.get().setPacketHandled(true);
    }
}
