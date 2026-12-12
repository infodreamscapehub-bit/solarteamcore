package ro.solarstudios.flowcity.egk.jobs.padurar.network.packet;

import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.registries.ForgeRegistries;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.network.packet.PacketShowNotification;
import ro.solarstudios.flowcity.egk.jobs.core.util.JobBoostHelper;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.EconomyConfig;
import ro.solarstudios.flowcity.egk.jobs.padurar.logic.PadurarRouteManager;
import ro.solarstudios.flowcity.egk.jobs.padurar.logic.PadurarZoneManager;

public class PacketRequestPadurarAction {
    private final String action;

    public PacketRequestPadurarAction(String action) {
        this.action = action;
    }

    public PacketRequestPadurarAction(FriendlyByteBuf buf) {
        this.action = buf.readUtf(64);
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeUtf(this.action, 64);
    }

    public void handle(Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        if (ctx.getDirection().getReceptionSide().isClient()) {
            ctx.setPacketHandled(true);
            return;
        }
        ServerPlayer player = ctx.getSender();
        if (player == null) {
            ctx.setPacketHandled(true);
            return;
        }
        ctx.enqueueWork(() -> {
            UUID uuid = player.getUUID();
            if ("START_DUTY".equals(this.action)) {
                JobDatabase.getActiveJob(uuid).thenAccept(activeJob -> player.getServer().execute(() -> {
                    if (!"padurar".equals(activeJob)) {
                        ModNetwork.sendToPlayer(new PacketShowNotification("Nu ai o licenta activa de Padurar!", true), player);
                        return;
                    }
                    if (PadurarRouteManager.startDuty(player)) {
                        ModNetwork.sendToPlayer(new PacketShowNotification("Ai intrat de serviciu ca Padurar!", false), player);
                    } else {
                        ModNetwork.sendToPlayer(new PacketShowNotification("Esti deja de serviciu!", true), player);
                    }
                }));
            } else if ("END_DUTY".equals(this.action)) {
                if (PadurarRouteManager.isOnDuty(uuid)) {
                    PadurarRouteManager.endDuty(uuid);
                    PadurarRouteManager.syncPadurarData(player);
                    ModNetwork.sendToPlayer(new PacketShowNotification("Ai predat tura de Padurar!", false), player);
                } else {
                    ModNetwork.sendToPlayer(new PacketShowNotification("Nu esti de serviciu!", true), player);
                }
            } else if ("DELIVER_LOGS".equals(this.action)) {
                double distSq;
                if (!PadurarRouteManager.isOnDuty(uuid)) {
                    ModNetwork.sendToPlayer(new PacketShowNotification("Nu esti de serviciu ca Padurar!", true), player);
                    return;
                }
                JobDatabase.StationData npcStation = PadurarRouteManager.getClosestStation("NPC", player.level().dimension().location().toString(), player.getX(), player.getY(), player.getZ());
                if (npcStation != null && (distSq = player.distanceToSqr(npcStation.x, npcStation.y, npcStation.z)) > 64.0) {
                    ModNetwork.sendToPlayer(new PacketShowNotification("Esti prea departe de NPC-ul de predare!", true), player);
                    return;
                }
                int count = 0;
                for (int i = 0; i < player.getInventory().getContainerSize(); ++i) {
                    ItemStack stack = player.getInventory().getItem(i);
                    if (stack.isEmpty()) continue;
                    ResourceLocation loc = ForgeRegistries.ITEMS.getKey((Object)stack.getItem());
                    boolean isAllowed = false;
                    List<String> allowed = PadurarZoneManager.getAllowedWoodTypes();
                    if (allowed.isEmpty()) {
                        isAllowed = stack.is(ItemTags.LOGS);
                    } else {
                        boolean bl = isAllowed = loc != null && allowed.contains(loc.toString().toLowerCase(Locale.ROOT));
                    }
                    if (!isAllowed || !stack.hasTag() || !stack.getTag().getBoolean("IsPadurarWood")) continue;
                    count += stack.getCount();
                    player.getInventory().setItem(i, ItemStack.EMPTY);
                }
                if (count == 0) {
                    ModNetwork.sendToPlayer(new PacketShowNotification("Nu ai busteni de padurar in inventar!", true), player);
                    return;
                }
                int finalCount = count;
                JobDatabase.getPadurarProgress(uuid).thenAccept(progress -> player.getServer().execute(() -> {
                    double moneyPerLog = EconomyConfig.getPadurarMoneyPerLog();
                    int xpPerLog = EconomyConfig.getPadurarXpPerLog();
                    double levelBonus = EconomyConfig.getPadurarMoneyBonusForLevel(progress != null ? progress.level : 1);
                    double totalRate = moneyPerLog + levelBonus;
                    double baseMoneyEarned = (double)finalCount * totalRate;
                    double moneyEarned = JobBoostHelper.applyBoost(player, "padurar", baseMoneyEarned);
                    int xpEarned = finalCount * xpPerLog;
                    JobDatabase.incrementPadurarStats(uuid, finalCount, moneyEarned, xpEarned).thenRun(() -> player.getServer().execute(() -> {
                        ModNetwork.sendToPlayer(new PacketShowNotification("Ai predat " + finalCount + " busteni pentru " + EconomyConfig.formatMoney(moneyEarned) + " Lei si " + xpEarned + " XP!", false), player);
                        PadurarRouteManager.syncPadurarData(player);
                    }));
                }));
            }
        });
        ctx.setPacketHandled(true);
    }
}
