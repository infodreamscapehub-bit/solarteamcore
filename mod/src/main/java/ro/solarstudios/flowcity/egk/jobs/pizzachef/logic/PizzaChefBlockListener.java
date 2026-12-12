package ro.solarstudios.flowcity.egk.jobs.pizzachef.logic;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.network.packet.PacketShowNotification;
import ro.solarstudios.flowcity.egk.jobs.core.registries.ModItems;
import ro.solarstudios.flowcity.egk.jobs.pizzachef.logic.PizzaChefRouteManager;
import ro.solarstudios.flowcity.egk.jobs.pizzachef.logic.PizzaChefVehicleManager;
import ro.solarstudios.flowcity.egk.jobs.pizzachef.network.packet.PacketOpenPizzaChefCooking;
import ro.solarstudios.flowcity.egk.jobs.pizzachef.network.packet.PacketOpenPizzaChefFridge;
import ro.solarstudios.flowcity.egk.jobs.pizzachef.network.packet.PacketOpenPizzaChefGui;
import ro.solarstudios.flowcity.egk.jobs.pizzachef.network.packet.PacketOpenPizzaChefMinigame;

@Mod.EventBusSubscriber(modid="flowcitycore")
public class PizzaChefBlockListener {
    @SubscribeEvent
    public static void onBlockInteract(PlayerInteractEvent.RightClickBlock event) {
        Level level = event.getLevel();
        if (level.isClientSide) {
            return;
        }
        if (event.getHand() != InteractionHand.MAIN_HAND) {
            return;
        }
        BlockPos pos = event.getPos();
        String worldName = level.dimension().location().toString();
        JobDatabase.PizzaChefStationData matchedStation = null;
        for (JobDatabase.PizzaChefStationData s : PizzaChefRouteManager.getStations()) {
            if (!s.world.equals(worldName) || (int)s.x != pos.getX() || (int)s.y != pos.getY() || (int)s.z != pos.getZ()) continue;
            matchedStation = s;
            break;
        }
        if (matchedStation != null) {
            ItemStack held;
            Player player = event.getEntity();
            UUID uuid = player.getUUID();
            ServerPlayer serverPlayer = (ServerPlayer)player;
            String type = matchedStation.type;
            if (!PizzaChefRouteManager.isOnDuty(uuid)) {
                event.setCanceled(true);
                if (type.equalsIgnoreCase("spawn") || type.equalsIgnoreCase("despawn")) {
                    JobDatabase.getPizzaChefProgress(uuid).thenAccept(progress -> serverPlayer.server.execute(() -> ModNetwork.sendToPlayer(new PacketOpenPizzaChefGui(progress.level, progress.xp, progress.unpaidMoney, progress.unpaidXp, progress.deliveredPizzas, false, false, progress.totalMoney, progress.unpaidDelivered, progress.stockDough, progress.stockSauce, progress.stockCheese, progress.stockToppings, progress.upgradeEngine, progress.upgradeThermal, progress.upgradeNeon), serverPlayer)));
                } else {
                    ModNetwork.sendToPlayer(new PacketShowNotification("Nu esti de serviciu ca si Pizza Chef!", true), serverPlayer);
                }
                return;
            }
            PizzaChefRouteManager.PizzaChefRoute route = PizzaChefRouteManager.getActiveRoute(uuid);
            if (route == null) {
                return;
            }
            event.setCanceled(true);
            if (type.equalsIgnoreCase("fridge")) {
                JobDatabase.getPizzaChefProgress(uuid).thenAccept(progress -> serverPlayer.server.execute(() -> ModNetwork.sendToPlayer(new PacketOpenPizzaChefFridge(progress.stockDough, progress.stockSauce, progress.stockCheese, progress.stockToppings), serverPlayer)));
                return;
            }
            if (type.equalsIgnoreCase("oven") && ((held = serverPlayer.getItemInHand(InteractionHand.MAIN_HAND)).is(ItemTags.LOGS) || held.is(Items.COAL) || held.is(Items.CHARCOAL))) {
                route.ovenFuel = 100;
                ModNetwork.sendToPlayer(new PacketShowNotification("Cuptorul are combustibil infinit!", false), serverPlayer);
                PizzaChefRouteManager.syncPizzaChefData(serverPlayer);
                return;
            }
            if (serverPlayer.isShiftKeyDown() && route.makingStage > 0 && route.makingStage < 5) {
                JobDatabase.getPizzaChefProgress(uuid).thenAccept(progress -> serverPlayer.server.execute(() -> ModNetwork.sendToPlayer(new PacketOpenPizzaChefCooking(progress.level, progress.stockDough), serverPlayer)));
                return;
            }
            if (route.makingStage == 0) {
                if (type.equalsIgnoreCase("dough")) {
                    JobDatabase.getPizzaChefProgress(uuid).thenAccept(progress -> serverPlayer.server.execute(() -> ModNetwork.sendToPlayer(new PacketOpenPizzaChefCooking(progress.level, progress.stockDough), serverPlayer)));
                } else if (type.equalsIgnoreCase("spawn") || type.equalsIgnoreCase("despawn")) {
                    JobDatabase.getPizzaChefProgress(uuid).thenAccept(progress -> serverPlayer.server.execute(() -> {
                        boolean hasVehicle = PizzaChefVehicleManager.hasSpawnedMoped(uuid);
                        ModNetwork.sendToPlayer(new PacketOpenPizzaChefGui(progress.level, progress.xp, progress.unpaidMoney, progress.unpaidXp, progress.deliveredPizzas, true, hasVehicle, progress.totalMoney, progress.unpaidDelivered, progress.stockDough, progress.stockSauce, progress.stockCheese, progress.stockToppings, progress.upgradeEngine, progress.upgradeThermal, progress.upgradeNeon), serverPlayer);
                    }));
                } else {
                    ModNetwork.sendToPlayer(new PacketShowNotification("Mergi la Masa Aluat (dough) pentru a alege o reteta si a incepe gatitul!", true), serverPlayer);
                }
                return;
            }
            if (route.makingStage == 5) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Pizza este deja gata! Spawneaza mopedul si mergi la GPS pentru livrare.", true), serverPlayer);
                return;
            }
            boolean isCorrectBench = false;
            int currentStage = route.makingStage;
            if (currentStage == 1 && type.equalsIgnoreCase("dough")) {
                isCorrectBench = true;
            } else if (currentStage == 2 && type.equalsIgnoreCase("ingredient")) {
                isCorrectBench = true;
            } else if (currentStage == 3 && type.equalsIgnoreCase("oven")) {
                isCorrectBench = true;
            } else if (currentStage == 4 && type.equalsIgnoreCase("packaging")) {
                isCorrectBench = true;
            }
            if (!isCorrectBench && type.equalsIgnoreCase("dough")) {
                JobDatabase.getPizzaChefProgress(uuid).thenAccept(progress -> serverPlayer.server.execute(() -> ModNetwork.sendToPlayer(new PacketOpenPizzaChefCooking(progress.level, progress.stockDough), serverPlayer)));
                return;
            }
            if (isCorrectBench) {
                ItemStack held2 = serverPlayer.getItemInHand(InteractionHand.MAIN_HAND);
                if (currentStage == 2) {
                    if (!held2.is((Item)ModItems.PIZZA.get()) || held2.getTag() == null || held2.getTag().getInt("stage") != 1) {
                        ModNetwork.sendToPlayer(new PacketShowNotification("Trebuie sa ai blatul de pizza intins in mana! Daca l-ai pierdut, mergi la Masa Aluat pentru a anula.", true), serverPlayer);
                        return;
                    }
                } else if (currentStage == 3) {
                    if (!(route.ovenCooking || route.ovenCookingDone || held2.is((Item)ModItems.PIZZA.get()) && held2.getTag() != null && held2.getTag().getInt("stage") == 2)) {
                        ModNetwork.sendToPlayer(new PacketShowNotification("Trebuie sa ai pizza cu ingrediente in mana! Daca ai pierdut-o, mergi la Masa Aluat pentru a anula.", true), serverPlayer);
                        return;
                    }
                } else if (!(currentStage != 4 || held2.is((Item)ModItems.PIZZA.get()) && held2.getTag() != null && held2.getTag().getInt("stage") == 3)) {
                    ModNetwork.sendToPlayer(new PacketShowNotification("Trebuie sa ai pizza coapta in mana pentru a o impacheta! Daca ai pierdut-o, mergi la Masa Aluat pentru a anula.", true), serverPlayer);
                    return;
                }
                if (currentStage == 3) {
                    if (!route.ovenCooking) {
                        route.stageStartTime = System.currentTimeMillis();
                    }
                } else {
                    route.stageStartTime = System.currentTimeMillis();
                }
                ModNetwork.sendToPlayer(new PacketOpenPizzaChefMinigame(currentStage), serverPlayer);
            } else {
                String requiredBench = "";
                switch (currentStage) {
                    case 1: {
                        requiredBench = "Masa Aluat (dough)";
                        break;
                    }
                    case 2: {
                        requiredBench = "Masa Ingrediente (ingredient)";
                        break;
                    }
                    case 3: {
                        requiredBench = "Cuptor (oven)";
                        break;
                    }
                    case 4: {
                        requiredBench = "Impachetare (packaging)";
                    }
                }
                ModNetwork.sendToPlayer(new PacketShowNotification("Etapa curenta de gatit necesita: " + requiredBench + "! Daca vrei sa anulezi, mergi la Masa Aluat.", true), serverPlayer);
            }
        }
    }
}
