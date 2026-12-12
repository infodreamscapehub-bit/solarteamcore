package ro.solarstudios.flowcity.egk.jobs.pescar.network.packet;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.network.packet.PacketShowNotification;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.EconomyConfig;
import ro.solarstudios.flowcity.egk.jobs.pescar.network.packet.PacketRequestPescarAdminAction;

public class PacketSavePescarAdminSettings {
    private final double moneyPerFish;
    private final int xpPerFish;
    private final List<EconomyConfig.PescarLevelConfig> levelConfigs;

    public PacketSavePescarAdminSettings(double moneyPerFish, int xpPerFish, List<EconomyConfig.PescarLevelConfig> levelConfigs) {
        this.moneyPerFish = moneyPerFish;
        this.xpPerFish = xpPerFish;
        this.levelConfigs = levelConfigs;
    }

    public PacketSavePescarAdminSettings(FriendlyByteBuf buf) {
        this.moneyPerFish = buf.readDouble();
        this.xpPerFish = buf.readVarInt();
        int size = buf.readVarInt();
        this.levelConfigs = new ArrayList<EconomyConfig.PescarLevelConfig>(size);
        for (int i = 0; i < size; ++i) {
            this.levelConfigs.add(new EconomyConfig.PescarLevelConfig(buf.readVarInt(), buf.readDouble()));
        }
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeDouble(this.moneyPerFish);
        buf.writeVarInt(this.xpPerFish);
        buf.writeVarInt(this.levelConfigs.size());
        for (EconomyConfig.PescarLevelConfig c : this.levelConfigs) {
            buf.writeVarInt(c.xpRequired);
            buf.writeDouble(c.deliveryMoneyBonus);
        }
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ((NetworkEvent.Context)ctx.get()).getSender();
            if (player == null) {
                return;
            }
            if (!player.hasPermissions(2)) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Nu ai permisiunea de admin!", true), player);
                return;
            }
            EconomyConfig.setPescarMoneyPerFish(this.moneyPerFish);
            EconomyConfig.setPescarXpPerFish(this.xpPerFish);
            for (int i = 0; i < this.levelConfigs.size(); ++i) {
                int level = i + 1;
                EconomyConfig.PescarLevelConfig cfg = this.levelConfigs.get(i);
                EconomyConfig.setPescarLevelConfig(level, cfg.xpRequired, cfg.deliveryMoneyBonus);
            }
            EconomyConfig.save();
            PacketRequestPescarAdminAction.syncAndOpenAdmin(player);
            ModNetwork.sendToPlayer(new PacketShowNotification("Setarile pescarului au fost salvate cu succes!", false), player);
        });
        ctx.get().setPacketHandled(true);
    }
}
