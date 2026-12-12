package ro.solarstudios.flowcity.egk.jobs.pizzachef.network.packet;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.network.packet.PacketShowNotification;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.EconomyConfig;
import ro.solarstudios.flowcity.egk.jobs.pizzachef.logic.PizzaChefRouteManager;
import ro.solarstudios.flowcity.egk.jobs.pizzachef.network.packet.PacketOpenPizzaChefAdminGui;

public class PacketPizzaChefAdminAction {
    public static final int ACTION_TELEPORT = 1;
    public static final int ACTION_DELETE_STATION = 2;
    public static final int ACTION_DELETE_DEST = 3;
    private final int actionType;
    private final String idName;
    private final double x;
    private final double y;
    private final double z;

    public PacketPizzaChefAdminAction(int actionType, String idName, double x, double y, double z) {
        this.actionType = actionType;
        this.idName = idName;
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public PacketPizzaChefAdminAction(FriendlyByteBuf buf) {
        this.actionType = buf.readVarInt();
        this.idName = buf.readUtf(256);
        this.x = buf.readDouble();
        this.y = buf.readDouble();
        this.z = buf.readDouble();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeVarInt(this.actionType);
        buf.writeUtf(this.idName);
        buf.writeDouble(this.x);
        buf.writeDouble(this.y);
        buf.writeDouble(this.z);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ((NetworkEvent.Context)ctx.get()).getSender();
            if (player == null || !player.hasPermissions(2)) {
                return;
            }
            if (this.actionType == 1) {
                if (!(Double.isFinite(this.x) && Double.isFinite(this.y) && Double.isFinite(this.z))) {
                    return;
                }
                if (Math.abs(this.x) > 3.0E7 || Math.abs(this.z) > 3.0E7 || this.y < -64.0 || this.y > 320.0) {
                    return;
                }
                player.teleportTo(this.x, this.y, this.z);
                ModNetwork.sendToPlayer(new PacketShowNotification("Teleportat cu succes!", false), player);
            } else if (this.actionType == 2) {
                JobDatabase.deletePizzaChefStation(this.idName).thenRun(() -> player.server.execute(() -> {
                    PizzaChefRouteManager.reloadFromDatabase();
                    ModNetwork.sendToPlayer(new PacketShowNotification("Statia a fost stearsa!", false), player);
                    this.resyncAdminGui(player);
                }));
            } else if (this.actionType == 3) {
                JobDatabase.deletePizzaChefDestination(this.idName).thenRun(() -> player.server.execute(() -> {
                    PizzaChefRouteManager.reloadFromDatabase();
                    ModNetwork.sendToPlayer(new PacketShowNotification("Destinatia a fost stearsa!", false), player);
                    this.resyncAdminGui(player);
                }));
            }
        });
        ctx.get().setPacketHandled(true);
    }

    private void resyncAdminGui(ServerPlayer player) {
        JobDatabase.loadPizzaChefStations().thenAccept(stations -> JobDatabase.loadPizzaChefDestinations().thenAccept(dests -> {
            double money = EconomyConfig.getPizzaChefMoneyPerDelivery();
            double moneyPer10Blocks = EconomyConfig.getPizzaChefMoneyPer10Blocks();
            int xp = EconomyConfig.getPizzaChefXpPerDelivery();
            ArrayList<EconomyConfig.PizzaChefLevelConfig> levels = new ArrayList<EconomyConfig.PizzaChefLevelConfig>();
            for (int i = 1; i <= 10; ++i) {
                levels.add(EconomyConfig.getPizzaChefLevelConfig(i));
            }
            player.server.execute(() -> ModNetwork.sendToPlayer(new PacketOpenPizzaChefAdminGui((List<JobDatabase.PizzaChefStationData>)stations, (List<JobDatabase.PizzaChefDestinationData>)dests, money, moneyPer10Blocks, xp, (List<EconomyConfig.PizzaChefLevelConfig>)levels, EconomyConfig.getPizzaChefPizzaPrices(), EconomyConfig.getPizzaChefPizzaLevels(), EconomyConfig.getPizzaChefIngredientPrices(), EconomyConfig.getPizzaChefStarMultipliers()), player));
        }));
    }
}
