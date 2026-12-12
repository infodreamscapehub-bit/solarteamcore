package ro.solarstudios.flowcity.egk.jobs.miner.network.packet;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.network.packet.PacketShowNotification;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.EconomyConfig;

public class PacketSaveMinerAdminSettings {
    private final double moneyPerOre;
    private final int xpPerOre;
    private final List<EconomyConfig.MinerLevelConfig> levels;

    public PacketSaveMinerAdminSettings(double moneyPerOre, int xpPerOre, List<EconomyConfig.MinerLevelConfig> levels) {
        this.moneyPerOre = moneyPerOre;
        this.xpPerOre = xpPerOre;
        this.levels = levels;
    }

    public PacketSaveMinerAdminSettings(FriendlyByteBuf buf) {
        this.moneyPerOre = buf.readDouble();
        this.xpPerOre = buf.readVarInt();
        int count = buf.readVarInt();
        this.levels = new ArrayList<EconomyConfig.MinerLevelConfig>();
        for (int i = 0; i < count; ++i) {
            this.levels.add(new EconomyConfig.MinerLevelConfig(buf.readVarInt(), buf.readDouble()));
        }
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeDouble(this.moneyPerOre);
        buf.writeVarInt(this.xpPerOre);
        buf.writeVarInt(this.levels.size());
        for (EconomyConfig.MinerLevelConfig cfg : this.levels) {
            buf.writeVarInt(cfg.xpRequired);
            buf.writeDouble(cfg.oreMoneyBonus);
        }
    }

    public void handle(Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        if (!ctx.getDirection().getReceptionSide().isServer()) {
            ctx.setPacketHandled(true);
            return;
        }
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player == null) {
                return;
            }
            if (!player.hasPermissions(2)) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Nu ai permisiuni de administrator!", true), player);
                return;
            }
            EconomyConfig.setMinerMoneyPerOre(this.moneyPerOre);
            EconomyConfig.setMinerXpPerOre(this.xpPerOre);
            for (int i = 0; i < this.levels.size(); ++i) {
                EconomyConfig.MinerLevelConfig cfg = this.levels.get(i);
                EconomyConfig.setMinerLevelConfig(i + 1, cfg.xpRequired, cfg.oreMoneyBonus);
            }
            ModNetwork.sendToPlayer(new PacketShowNotification("Setarile Miner au fost salvate cu succes!", false), player);
        });
        ctx.setPacketHandled(true);
    }
}
