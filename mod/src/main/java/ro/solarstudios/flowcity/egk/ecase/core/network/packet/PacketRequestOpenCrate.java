package ro.solarstudios.flowcity.egk.ecase.core.network.packet;

import java.util.ArrayList;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.ecase.core.Crate;
import ro.solarstudios.flowcity.egk.ecase.core.CrateManager;
import ro.solarstudios.flowcity.egk.ecase.core.CrateReward;
import ro.solarstudios.flowcity.egk.ecase.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.ecase.core.network.packet.PacketCrateRollResult;
import ro.solarstudios.flowcity.egk.ecase.core.network.packet.PacketOpenCratesGui;

public class PacketRequestOpenCrate {
    private final String crateId;

    public PacketRequestOpenCrate(String crateId) {
        this.crateId = crateId;
    }

    public PacketRequestOpenCrate(FriendlyByteBuf buf) {
        this.crateId = buf.readUtf(64);
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeUtf(this.crateId);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ((NetworkEvent.Context)ctx.get()).getSender();
            if (player == null) {
                return;
            }
            Crate crate = CrateManager.getCrate(this.crateId);
            if (crate == null) {
                player.sendSystemMessage((Component)Component.literal((String)"\u00a7cCutia selectata nu exista!"));
                return;
            }
            if (crate.getRewards().isEmpty()) {
                player.sendSystemMessage((Component)Component.literal((String)"\u00a7cAceasta cutie nu are nicio recompensa configurata!"));
                return;
            }
            if (!crate.isEnabled() && !player.hasPermissions(2)) {
                player.sendSystemMessage((Component)Component.literal((String)"\u00a7cAceasta cutie este dezactivata temporar!"));
                return;
            }
            if (!CrateManager.canOpenCrate(player.getUUID())) {
                player.sendSystemMessage((Component)Component.literal((String)"\u00a7cAsteapta finalizarea animatiei anterioare!"));
                return;
            }
            if (CrateManager.checkAndConsumeKey((Player)player, crate)) {
                CrateReward reward = CrateManager.rollReward(crate);
                if (reward != null) {
                    int idx;
                    if (reward.getStock() > 0 && (idx = crate.getRewards().indexOf(reward)) != -1) {
                        int newStock = reward.getStock() - 1;
                        CrateReward updated = new CrateReward(reward.getId(), reward.getItemStack().copy(), reward.getWeight(), reward.getRarity(), reward.getHeightOffset(), reward.getScale(), reward.getWinCommand(), newStock);
                        crate.getRewards().set(idx, updated);
                        CrateManager.updateRewardStock(reward.getId(), newStock);
                        for (ServerPlayer serverPlayer : player.server.getPlayerList().getPlayers()) {
                            PacketOpenCratesGui syncPacket = new PacketOpenCratesGui(new ArrayList<Crate>(CrateManager.getCrates()), "", serverPlayer.hasPermissions(2));
                            ModNetwork.sendToPlayer(syncPacket, serverPlayer);
                        }
                    }
                    ModNetwork.sendToPlayer(new PacketCrateRollResult(this.crateId, reward.getId()), player);
                    CrateManager.startPendingRoll(player, this.crateId, reward);
                }
            } else {
                player.sendSystemMessage((Component)Component.literal((String)"\u00a7cNu ai cheia necesara pentru a deschide aceasta cutie!"));
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
