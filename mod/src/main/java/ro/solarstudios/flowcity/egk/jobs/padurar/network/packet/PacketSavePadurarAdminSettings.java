package ro.solarstudios.flowcity.egk.jobs.padurar.network.packet;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.network.packet.PacketShowNotification;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.EconomyConfig;
import ro.solarstudios.flowcity.egk.jobs.padurar.logic.PadurarRouteManager;

public class PacketSavePadurarAdminSettings {
    private final double moneyPerLog;
    private final int xpPerLog;
    private final List<EconomyConfig.PadurarLevelConfig> levels;

    public PacketSavePadurarAdminSettings(double moneyPerLog, int xpPerLog, List<EconomyConfig.PadurarLevelConfig> levels) {
        this.moneyPerLog = moneyPerLog;
        this.xpPerLog = xpPerLog;
        this.levels = levels;
    }

    public PacketSavePadurarAdminSettings(FriendlyByteBuf buf) {
        this.moneyPerLog = buf.readDouble();
        this.xpPerLog = buf.readVarInt();
        int count = buf.readVarInt();
        this.levels = new ArrayList<EconomyConfig.PadurarLevelConfig>();
        for (int i = 0; i < count; ++i) {
            this.levels.add(new EconomyConfig.PadurarLevelConfig(buf.readVarInt(), buf.readDouble()));
        }
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeDouble(this.moneyPerLog);
        buf.writeVarInt(this.xpPerLog);
        buf.writeVarInt(this.levels.size());
        for (EconomyConfig.PadurarLevelConfig cfg : this.levels) {
            buf.writeVarInt(cfg.xpRequired);
            buf.writeDouble(cfg.logMoneyBonus);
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
            EconomyConfig.setPadurarMoneyPerLog(this.moneyPerLog);
            EconomyConfig.setPadurarXpPerLog(this.xpPerLog);
            for (int i = 0; i < this.levels.size(); ++i) {
                EconomyConfig.PadurarLevelConfig cfg = this.levels.get(i);
                EconomyConfig.setPadurarLevelConfig(i + 1, cfg.xpRequired, cfg.logMoneyBonus);
            }
            for (ServerPlayer sp : player.server.getPlayerList().getPlayers()) {
                PadurarRouteManager.syncPadurarData(sp);
            }
            ModNetwork.sendToPlayer(new PacketShowNotification("Setarile Padurar au fost salvate cu succes!", false), player);
        });
        ctx.setPacketHandled(true);
    }
}
