package ro.solarstudios.flowcity.egk.jobs.electrician.network.packet;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.EJobs;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.network.packet.PacketShowNotification;
import ro.solarstudios.flowcity.egk.jobs.core.registries.ElectricityRegistry;
import ro.solarstudios.flowcity.egk.jobs.core.util.JobBoostHelper;
import ro.solarstudios.flowcity.egk.jobs.electrician.logic.ElectricianDeliveryListener;
import ro.solarstudios.flowcity.egk.jobs.electrician.logic.ElectricianRouteManager;
import ro.solarstudios.flowcity.egk.jobs.electrician.logic.ElectricianVehicleManager;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.EconomyConfig;
import ro.solarstudios.flowcity.maps.network.packet.S2C_SetGPSRoutePacket;
import ro.solarstudios.flowcity.egk.core.util.BattlepassManager;

public class PacketRequestElectricianAction {
    private final String action;

    public PacketRequestElectricianAction(String action) {
        this.action = action;
    }

    public PacketRequestElectricianAction(FriendlyByteBuf buf) {
        this.action = buf.readUtf(64);
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeUtf(this.action, 64);
    }

    public void handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();
        if (!ctx.getDirection().getReceptionSide().isServer()) {
            ctx.setPacketHandled(true);
            return;
        }
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player == null) {
                return;
            }
            UUID uuid = player.getUUID();
            if (this.action.equalsIgnoreCase("START")) {
                JobDatabase.getActiveJob(uuid).thenAccept(activeJob -> {
                    if (!"electrician".equalsIgnoreCase((String)activeJob)) {
                        player.server.execute(() -> ModNetwork.sendToPlayer(new PacketShowNotification("Nu ai o licenta activa de Electrician!", true), player));
                        return;
                    }
                    JobDatabase.getElectricianProgress(uuid).thenAccept(progress -> player.server.execute(() -> {
                        boolean started = ElectricianRouteManager.startRoute(player, progress.level);
                        if (started) {
                            ItemStack tablet = new ItemStack((ItemLike)ElectricityRegistry.WEATHER_TABLET.get());
                            tablet.getOrCreateTag().putBoolean("IsJobItem", true);
                            if (!player.getInventory().add(tablet)) {
                                player.drop(tablet, false);
                            }
                            ModNetwork.sendToPlayer(new PacketShowNotification("Ai inceput tura ca electrician! Ia sculele si foloseste Tableta (Fisa de Lucru).", false), player);
                        } else {
                            ModNetwork.sendToPlayer(new PacketShowNotification("Nu s-a putut incepe tura! Asigura-te ca exista destinatii si nu esti deja la munca.", true), player);
                        }
                        ElectricianRouteManager.syncElectricianData(player);
                    }));
                });
            } else if (this.action.equalsIgnoreCase("STOP")) {
                ElectricianVehicleManager.despawnVehicleEntity(uuid, player.serverLevel());
                ElectricianRouteManager.endRoute(uuid);
                ElectricianDeliveryListener.clearJobItems((Player)player);
                ModNetwork.sendToPlayer(new PacketShowNotification("Ai terminat tura de electrician!", false), player);
                ro.solarstudios.flowcity.maps.network.ModNetwork.sendToPlayer(new S2C_SetGPSRoutePacket("", 0.0, 0.0, 0.0, false), player);
                ElectricianRouteManager.syncElectricianData(player);
            } else if (this.action.equalsIgnoreCase("RESET_TASKS")) {
                if (!ElectricianRouteManager.isOnDuty(uuid)) {
                    ModNetwork.sendToPlayer(new PacketShowNotification("Trebuie sa fii de serviciu pentru a reseta sarcinile!", true), player);
                    return;
                }
                JobDatabase.getElectricianProgress(uuid).thenAccept(progress -> player.server.execute(() -> {
                    boolean reset = ElectricianRouteManager.resetRoute(player, progress.level);
                    if (reset) {
                        ModNetwork.sendToPlayer(new PacketShowNotification("Sarcinile au fost resetate! Ai primit un nou set de locatii de lucru.", false), player);
                        ro.solarstudios.flowcity.maps.network.ModNetwork.sendToPlayer(new S2C_SetGPSRoutePacket("", 0.0, 0.0, 0.0, false), player);
                    } else {
                        ModNetwork.sendToPlayer(new PacketShowNotification("Nu s-au putut reseta sarcinile! Verifica daca exista destinatii in DB.", true), player);
                    }
                    ElectricianRouteManager.syncElectricianData(player);
                }));
            } else if (this.action.equalsIgnoreCase("SPAWN")) {
                if (!ElectricianRouteManager.isOnDuty(uuid)) {
                    ModNetwork.sendToPlayer(new PacketShowNotification("Trebuie sa incepi tura inainte sa spawnezi masina!", true), player);
                    return;
                }
                ElectricianVehicleManager.spawnVehicle(player);
            } else if (this.action.equalsIgnoreCase("DESPAWN")) {
                ElectricianVehicleManager.despawnVehicle(player);
            } else if (this.action.startsWith("SELECT_TASK:")) {
                if (!ElectricianRouteManager.isOnDuty(uuid)) {
                    return;
                }
                if (!ElectricianVehicleManager.hasSpawnedVehicle(uuid)) {
                    ModNetwork.sendToPlayer(new PacketShowNotification("Trebuie sa spawnezi masina de serviciu inainte de a selecta o sarcina!", true), player);
                    return;
                }
                try {
                    int taskIndex = Integer.parseInt(this.action.substring("SELECT_TASK:".length()));
                    ElectricianRouteManager.ElectricianRoute route = ElectricianRouteManager.getActiveRoute(uuid);
                    if (route != null && taskIndex >= 0 && taskIndex < route.tasks.size()) {
                        route.activeTaskIndex = taskIndex;
                        ElectricianRouteManager.syncElectricianData(player);
                        ModNetwork.sendToPlayer(new PacketShowNotification("GPS-ul a fost setat catre " + route.tasks.get((int)taskIndex).destinationName + ".", false), player);
                        ro.solarstudios.flowcity.maps.network.ModNetwork.sendToPlayer(new S2C_SetGPSRoutePacket(route.tasks.get((int)taskIndex).destinationName, route.tasks.get((int)taskIndex).x, route.tasks.get((int)taskIndex).y, route.tasks.get((int)taskIndex).z, true), player);
                    }
                }
                catch (Exception taskIndex) {}
            } else if (this.action.equalsIgnoreCase("ELECTROCUTE_PLAYER")) {
                player.hurt(player.damageSources().lightningBolt(), 4.0f);
                ModNetwork.sendToPlayer(new PacketShowNotification("Atentie! Te-ai electrocutat lucrand sub tensiune fara protectie!", true), player);
            } else if (this.action.equalsIgnoreCase("COMPLETE_MINIGAME")) {
                if (!ElectricianRouteManager.isOnDuty(uuid)) {
                    return;
                }
                ElectricianRouteManager.ElectricianRoute route = ElectricianRouteManager.getActiveRoute(uuid);
                if (route == null) {
                    return;
                }
                ElectricianRouteManager.ElectricianTask activeTask = route.getActiveTask();
                if (activeTask == null || activeTask.completed) {
                    return;
                }
                double maxDist = Math.max(activeTask.radius, 32.0);
                double distSq = player.distanceToSqr(activeTask.x, activeTask.y, activeTask.z);
                if (distSq > maxDist * maxDist) {
                    ModNetwork.sendToPlayer(new PacketShowNotification("Esti prea departe de locatie!", true), player);
                    return;
                }
                List<Item> reqItems = ElectricianDeliveryListener.getRequiredItemsForMinigame(activeTask.minigameType);
                for (Item reqItem : reqItems) {
                    boolean hasItem = false;
                    for (int i = 0; i < player.getInventory().getContainerSize(); ++i) {
                        ItemStack stack = player.getInventory().getItem(i);
                        if (stack.isEmpty() || !stack.is(reqItem) || !stack.hasTag() || !stack.getTag().getBoolean("IsJobItem")) continue;
                        hasItem = true;
                        break;
                    }
                    if (hasItem) continue;
                    ModNetwork.sendToPlayer(new PacketShowNotification("Iti lipsesc piesele necesare!", true), player);
                    return;
                }
                activeTask.completed = true;
                ++route.deliveredCount;
                MinecraftServer server = player.server;
                JobDatabase.getElectricianProgress(uuid).thenAccept(progress -> {
                    double dist = Math.sqrt(Math.pow(activeTask.x - route.lastX, 2.0) + Math.pow(activeTask.y - route.lastY, 2.0) + Math.pow(activeTask.z - route.lastZ, 2.0));
                    route.lastX = activeTask.x;
                    route.lastY = activeTask.y;
                    route.lastZ = activeTask.z;
                    double moneyPer10Blocks = EconomyConfig.getElectricianMoneyPer10Blocks();
                    double distancePay = dist / 10.0 * moneyPer10Blocks;
                    double basePay = EconomyConfig.getElectricianMoneyPerDelivery();
                    double levelBonus = EconomyConfig.getElectricianMoneyBonusForLevel(progress.level);
                    double unboostedPay = basePay + distancePay + levelBonus;
                    double pay = JobBoostHelper.applyBoost(player, "electrician", unboostedPay);
                    int xp = EconomyConfig.getElectricianXpPerDelivery();
                    ((CompletableFuture)JobDatabase.incrementElectricianStats(uuid, 1, pay, xp).thenRun(() -> server.execute(() -> {
                        ServerPlayer targetPlayer = server.getPlayerList().getPlayer(uuid);
                        if (targetPlayer == null || targetPlayer.isRemoved()) {
                            return;
                        }
                        block0: for (Item reqItem : reqItems) {
                            for (int i = 0; i < targetPlayer.getInventory().getContainerSize(); ++i) {
                                ItemStack stack = targetPlayer.getInventory().getItem(i);
                                if (stack.isEmpty() || !stack.is(reqItem) || !stack.hasTag() || !stack.getTag().getBoolean("IsJobItem")) continue;
                                stack.shrink(1);
                                continue block0;
                            }
                        }
                        route.activeTaskIndex = -1;
                        BattlepassManager.onJobAction(targetPlayer, "electrician", "REPAIR", "ejobs:power_box", 0, 1);
                        BattlepassManager.onJobAction(targetPlayer, "electrician", "REPAIR", "panel", 0, 1);
                        if (activeTask.minigameType != null && !activeTask.minigameType.isBlank()) {
                            BattlepassManager.onJobAction(targetPlayer, "electrician", "REPAIR", activeTask.minigameType, 0, 1);
                            BattlepassManager.onJobAction(targetPlayer, "electrician", "MINIGAME", activeTask.minigameType, 0, 1);
                        }
                        BattlepassManager.onJobAction(targetPlayer, "custom", "REPAIR", "ejobs:power_box", 0, 1);
                        if (route.isAllTasksCompleted()) {
                            ModNetwork.sendToPlayer(new PacketShowNotification("Sarcina finalizata! Toate treburile sunt gata, intoarce-te la sediu.", false), targetPlayer);
                            String worldName = targetPlayer.serverLevel().dimension().location().toString();
                            JobDatabase.ElectricianStationData station = ElectricianRouteManager.getStation("HQ", worldName);
                            if (station == null) {
                                station = ElectricianRouteManager.getStation("SPAWN", worldName);
                            }
                            if (station == null && !ElectricianRouteManager.getStations().isEmpty()) {
                                station = ElectricianRouteManager.getStations().get(0);
                            }
                            if (station != null) {
                                ro.solarstudios.flowcity.maps.network.ModNetwork.sendToPlayer(new S2C_SetGPSRoutePacket("Sediu Electrician (" + station.name + ")", station.x, station.y, station.z, true), targetPlayer);
                            } else {
                                ro.solarstudios.flowcity.maps.network.ModNetwork.sendToPlayer(new S2C_SetGPSRoutePacket("", 0.0, 0.0, 0.0, false), targetPlayer);
                            }
                        } else {
                            ModNetwork.sendToPlayer(new PacketShowNotification("Sarcina finalizata! Foloseste Tableta pentru a alege urmatoarea locatie.", false), targetPlayer);
                            ro.solarstudios.flowcity.maps.network.ModNetwork.sendToPlayer(new S2C_SetGPSRoutePacket("", 0.0, 0.0, 0.0, false), targetPlayer);
                        }
                        ElectricianRouteManager.syncElectricianData(targetPlayer);
                    }))).exceptionally(throwable -> {
                        EJobs.LOGGER.error("Failed to increment electrician stats", throwable);
                        return null;
                    });
                });
            } else if (this.action.startsWith("TAKE_ITEM:")) {
                if (!ElectricianRouteManager.isOnDuty(uuid)) {
                    ModNetwork.sendToPlayer(new PacketShowNotification("Nu esti de serviciu ca electrician!", true), player);
                    return;
                }
                ElectricianRouteManager.ElectricianRoute route = ElectricianRouteManager.getActiveRoute(uuid);
                if (route == null) {
                    return;
                }
                ElectricianRouteManager.ElectricianTask activeTask = route.getActiveTask();
                String requestedItemName = this.action.substring("TAKE_ITEM:".length());
                if (requestedItemName.equalsIgnoreCase("power_wrench")) {
                    Item item = (Item)ElectricityRegistry.POWER_WRENCH.get();
                    boolean hasItem = false;
                    for (int i = 0; i < player.getInventory().getContainerSize(); ++i) {
                        if (!player.getInventory().getItem(i).is(item) || !player.getInventory().getItem(i).hasTag() || !player.getInventory().getItem(i).getTag().getBoolean("IsJobItem")) continue;
                        hasItem = true;
                        break;
                    }
                    if (hasItem) {
                        ModNetwork.sendToPlayer(new PacketShowNotification("Ai deja o cheie electrica in inventar!", true), player);
                        return;
                    }
                    ItemStack stack = new ItemStack((ItemLike)item);
                    stack.getOrCreateTag().putBoolean("IsJobItem", true);
                    if (!player.getInventory().add(stack)) {
                        player.drop(stack, false);
                    }
                    ModNetwork.sendToPlayer(new PacketShowNotification("Ai luat Cheia Electrica din portbagaj.", false), player);
                    return;
                }
                if (activeTask == null) {
                    ModNetwork.sendToPlayer(new PacketShowNotification("Nu ai nicio sarcina activa selectata pe tableta!", true), player);
                    return;
                }
                double maxDist = Math.max(activeTask.radius, 32.0);
                double distSq = player.distanceToSqr(activeTask.x, activeTask.y, activeTask.z);
                if (distSq > maxDist * maxDist) {
                    ModNetwork.sendToPlayer(new PacketShowNotification("Trebuie sa fii la locatia sarcinii pentru a lua componente!", true), player);
                    return;
                }
                Item matchedItem = null;
                if (requestedItemName.equalsIgnoreCase("wire")) {
                    matchedItem = (Item)ElectricityRegistry.WIRE.get();
                } else if (requestedItemName.equalsIgnoreCase("cpu")) {
                    matchedItem = (Item)ElectricityRegistry.CPU.get();
                } else if (requestedItemName.equalsIgnoreCase("screen")) {
                    matchedItem = (Item)ElectricityRegistry.SCREEN.get();
                } else if (requestedItemName.equalsIgnoreCase("circuit_board")) {
                    matchedItem = (Item)ElectricityRegistry.CIRCUIT_BOARD.get();
                } else if (requestedItemName.equalsIgnoreCase("insulator")) {
                    matchedItem = (Item)ElectricityRegistry.INSULATOR.get();
                } else if (requestedItemName.equalsIgnoreCase("motor_core")) {
                    matchedItem = (Item)ElectricityRegistry.MOTOR_CORE.get();
                } else if (requestedItemName.equalsIgnoreCase("metal_casing")) {
                    matchedItem = (Item)ElectricityRegistry.METAL_CASING.get();
                }
                if (matchedItem == null) {
                    ModNetwork.sendToPlayer(new PacketShowNotification("Componenta invalida!", true), player);
                    return;
                }
                List<Item> reqItems = ElectricianDeliveryListener.getRequiredItemsForMinigame(activeTask.minigameType);
                if (!reqItems.contains(matchedItem)) {
                    ModNetwork.sendToPlayer(new PacketShowNotification("Aceasta componenta nu este necesara pentru sarcina curenta!", true), player);
                    return;
                }
                boolean hasItem = false;
                for (int i = 0; i < player.getInventory().getContainerSize(); ++i) {
                    if (!player.getInventory().getItem(i).is(matchedItem) || !player.getInventory().getItem(i).hasTag() || !player.getInventory().getItem(i).getTag().getBoolean("IsJobItem")) continue;
                    hasItem = true;
                    break;
                }
                if (hasItem) {
                    ModNetwork.sendToPlayer(new PacketShowNotification("Ai deja aceasta componenta in inventar!", true), player);
                    return;
                }
                ItemStack stack = new ItemStack((ItemLike)matchedItem);
                stack.getOrCreateTag().putBoolean("IsJobItem", true);
                if (!player.getInventory().add(stack)) {
                    player.drop(stack, false);
                }
                ModNetwork.sendToPlayer(new PacketShowNotification("Ai luat componenta din portbagaj.", false), player);
            }
        });
        ctx.setPacketHandled(true);
    }
}
