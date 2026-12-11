package ro.solarstudios.flowcity.egk.ecase.core.network.packet;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.ecase.core.Crate;
import ro.solarstudios.flowcity.egk.ecase.core.CrateManager;
import ro.solarstudios.flowcity.egk.ecase.core.CrateReward;
import ro.solarstudios.flowcity.egk.ecase.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.ecase.core.network.packet.PacketOpenCratesGui;

public class PacketUpdateCrate {
    private final Crate crate;

    public PacketUpdateCrate(Crate crate) {
        this.crate = crate;
    }

    public PacketUpdateCrate(FriendlyByteBuf buf) {
        String id = buf.readUtf();
        String displayName = buf.readUtf();
        String keyItem = buf.readUtf();
        String particles = buf.readUtf();
        boolean enabled = buf.readBoolean();
        String animationType = buf.readUtf();
        this.crate = new Crate(id, displayName, keyItem, particles, enabled);
        this.crate.setAnimationType(animationType);
        int rewardCount = buf.readInt();
        int i = 0;
        while (i < rewardCount) {
            int rewardId = buf.readInt();
            double weight = buf.readDouble();
            String rarity = buf.readUtf();
            double heightOffset = buf.readDouble();
            double scale = buf.readDouble();
            String winCommand = buf.readUtf();
            int stock = buf.readInt();
            ItemStack itemStack = buf.readItem();
            this.crate.addReward(new CrateReward(rewardId, itemStack, weight, rarity, heightOffset, scale, winCommand, stock));
            ++i;
        }
        return;
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeUtf(this.crate.getId());
        buf.writeUtf(this.crate.getDisplayName());
        buf.writeUtf(this.crate.getKeyItem());
        buf.writeUtf(this.crate.getParticles());
        buf.writeBoolean(this.crate.isEnabled());
        buf.writeUtf(this.crate.getAnimationType());
        buf.writeInt(this.crate.getRewards().size());
        Iterator<CrateReward> iterator = this.crate.getRewards().iterator();
        while (iterator.hasNext()) {
            CrateReward reward = iterator.next();
            buf.writeInt(reward.getId());
            buf.writeDouble(reward.getWeight());
            buf.writeUtf(reward.getRarity());
            buf.writeDouble(reward.getHeightOffset());
            buf.writeDouble(reward.getScale());
            buf.writeUtf(reward.getWinCommand());
            buf.writeInt(reward.getStock());
            buf.writeItem(reward.getItemStack());
        }
        return;
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ((NetworkEvent.Context)ctx.get()).getSender();
            if (player == null) {
                return;
            }
            if (!player.hasPermissions(2)) {
                player.sendSystemMessage((Component)Component.literal((String)"\u00a7cNu ai permisiunea de a edita crate-uri!"));
                return;
            }
            boolean isLvl4 = player.hasPermissions(4);
            Crate existing = CrateManager.getCrate(this.crate.getId());
            if (existing != null) {
                for (CrateReward incomingReward : this.crate.getRewards()) {
                    String existingCmd;
                    String incomingCmd;
                    CrateReward existingReward = null;
                    for (CrateReward r : existing.getRewards()) {
                        if (r.getId() != incomingReward.getId()) continue;
                        existingReward = r;
                        break;
                    }
                    if ((incomingCmd = incomingReward.getWinCommand() != null ? incomingReward.getWinCommand().trim() : "").equals(existingCmd = existingReward != null && existingReward.getWinCommand() != null ? existingReward.getWinCommand().trim() : "") || isLvl4) continue;
                    player.sendSystemMessage((Component)Component.literal((String)"\u00a7cNu ai permisiunea sa modifici comanda de castig a reward-ului (necesita OP Lvl 4)!"));
                    return;
                }
            } else {
                for (CrateReward incomingReward : this.crate.getRewards()) {
                    String incomingCmd = incomingReward.getWinCommand() != null ? incomingReward.getWinCommand().trim() : "";
                    if (incomingCmd.isEmpty() || isLvl4) continue;
                    player.sendSystemMessage((Component)Component.literal((String)"\u00a7cNu ai permisiunea sa adaugi o comanda de castig la un reward nou (necesita OP Lvl 4)!"));
                    return;
                }
            }
            CrateManager.registerCrate(this.crate);
            Iterator<ServerPlayer> iterator = player.server.getPlayerList().getPlayers().iterator();
            while (iterator.hasNext()) {
                ServerPlayer serverPlayer = (ServerPlayer)iterator.next();
                PacketOpenCratesGui syncPacket = new PacketOpenCratesGui(new ArrayList<Crate>(CrateManager.getCrates()), "", serverPlayer.hasPermissions(2));
                ModNetwork.sendToPlayer(syncPacket, serverPlayer);
            }
            return;
        });
        ctx.get().setPacketHandled(true);
    }
}
