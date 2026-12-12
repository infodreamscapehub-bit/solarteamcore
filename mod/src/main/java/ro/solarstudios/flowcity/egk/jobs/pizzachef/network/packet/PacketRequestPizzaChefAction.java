package ro.solarstudios.flowcity.egk.jobs.pizzachef.network.packet;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.jobs.EJobs;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.network.packet.PacketShowNotification;
import ro.solarstudios.flowcity.egk.jobs.core.registries.ModItems;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.EconomyConfig;
import ro.solarstudios.flowcity.egk.jobs.pizzachef.logic.PizzaChefRouteManager;
import ro.solarstudios.flowcity.egk.jobs.pizzachef.logic.PizzaChefVehicleManager;
import ro.solarstudios.flowcity.egk.jobs.pizzachef.network.packet.PacketOpenPizzaChefMinigame;
import ro.solarstudios.flowcity.maps.network.packet.S2C_SetGPSRoutePacket;
import ro.solarstudios.flowcity.egk.core.util.BattlepassManager;

public class PacketRequestPizzaChefAction {
    private final String action;

    public PacketRequestPizzaChefAction(String action) {
        this.action = action;
    }

    public PacketRequestPizzaChefAction(FriendlyByteBuf buf) {
        this.action = buf.readUtf(64);
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeUtf(this.action, 64);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ((NetworkEvent.Context)ctx.get()).getSender();
            if (player == null) {
                return;
            }
            UUID uuid = player.getUUID();
            if (this.action.equalsIgnoreCase("START")) {
                JobDatabase.getActiveJob(uuid).thenAccept(activeJob -> {
                    if (!"pizzachef".equalsIgnoreCase((String)activeJob)) {
                        player.server.execute(() -> ModNetwork.sendToPlayer(new PacketShowNotification("Nu ai o licenta activa de Pizza Chef!", true), player));
                        return;
                    }
                    JobDatabase.getPizzaChefProgress(uuid).thenAccept(progress -> player.server.execute(() -> {
                        boolean success = PizzaChefRouteManager.startRoute(player, progress);
                        if (success) {
                            ModNetwork.sendToPlayer(new PacketShowNotification("Tura inceputa! Accepta o comanda de la counter pentru a gati.", false), player);
                        }
                        PizzaChefRouteManager.syncPizzaChefData(player);
                    }));
                });
            } else if (this.action.equalsIgnoreCase("STOP")) {
                if (!PizzaChefRouteManager.isOnDuty(uuid)) {
                    return;
                }
                PizzaChefRouteManager.endRoute(uuid);
                PizzaChefVehicleManager.despawnMopedEntity(uuid, player.serverLevel());
                ModNetwork.sendToPlayer(new PacketShowNotification("Tura incheiata! Iti poti ridica plata de la counter (payout).", false), player);
                PizzaChefRouteManager.syncPizzaChefData(player);
            } else if (this.action.equalsIgnoreCase("SPAWN")) {
                PizzaChefVehicleManager.spawnMoped(player);
            } else if (this.action.equalsIgnoreCase("DESPAWN")) {
                PizzaChefVehicleManager.despawnMoped(player);
            } else if (this.action.equalsIgnoreCase("CANCEL_PIZZA")) {
                PizzaChefRouteManager.PizzaChefRoute route = PizzaChefRouteManager.getActiveRoute(uuid);
                if (route != null && route.makingStage > 0 && route.makingStage < 5) {
                    route.makingStage = 0;
                    route.activePizzaName = "";
                    route.pizzaQuality = 5;
                    route.pizzaTemp = 100;
                    route.ovenCooking = false;
                    route.ovenCookingDone = false;
                    route.bakedState = "raw";
                    for (int i = 0; i < player.getInventory().getContainerSize(); ++i) {
                        ItemStack stack = player.getInventory().getItem(i);
                        if (stack.isEmpty() || !stack.is((Item)ModItems.PIZZA.get()) && !stack.is((Item)ModItems.PIZZA_BAG.get()) || !stack.hasTag() || !stack.getTag().getBoolean("IsJobItem")) continue;
                        player.getInventory().setItem(i, ItemStack.EMPTY);
                    }
                    ModNetwork.sendToPlayer(new PacketShowNotification("Ai renuntat la pizza in lucru!", false), player);
                    PizzaChefRouteManager.syncPizzaChefData(player);
                }
            } else if (this.action.startsWith("START_PREPARING:")) {
                String pizzaName = this.action.substring("START_PREPARING:".length());
                String worldName = player.level().dimension().location().toString();
                if (!PizzaChefRouteManager.isAtStation("dough", worldName, player.getX(), player.getY(), player.getZ(), 64.0)) {
                    ModNetwork.sendToPlayer(new PacketShowNotification("Trebuie sa fii la Masa de Aluat pentru a incepe prepararea!", true), player);
                    return;
                }
                PizzaChefRouteManager.PizzaChefRoute route = PizzaChefRouteManager.getActiveRoute(uuid);
                if (route != null) {
                    MinecraftServer server = player.server;
                    ((CompletableFuture)JobDatabase.getPizzaChefProgress(uuid).thenAccept(progress -> server.execute(() -> {
                        ServerPlayer targetPlayer = server.getPlayerList().getPlayer(uuid);
                        if (targetPlayer == null || targetPlayer.isRemoved()) {
                            return;
                        }
                        int reqLevel = 1;
                        if (EconomyConfig.getPizzaChefPizzaLevels().containsKey(pizzaName)) {
                            reqLevel = EconomyConfig.getPizzaChefPizzaLevels().get(pizzaName);
                        }
                        if (progress.level < reqLevel) {
                            ModNetwork.sendToPlayer(new PacketShowNotification("Nu ai nivelul necesar (Level " + reqLevel + ") pentru aceasta pizza!", true), targetPlayer);
                            return;
                        }
                        if (progress.stockDough < 1) {
                            ModNetwork.sendToPlayer(new PacketShowNotification("Nu ai destul aluat! Ia-l de la Frigider (Gratis).", true), targetPlayer);
                            return;
                        }
                        ((CompletableFuture)JobDatabase.updatePizzaChefStock(uuid, progress.stockDough - 1, progress.stockSauce, progress.stockCheese, progress.stockToppings).thenAccept(v -> server.execute(() -> {
                            ServerPlayer targetPlayer2 = server.getPlayerList().getPlayer(uuid);
                            if (targetPlayer2 == null || targetPlayer2.isRemoved()) {
                                return;
                            }
                            route.activePizzaName = pizzaName;
                            route.makingStage = 1;
                            route.pizzaQuality = 5;
                            route.isLoaded = false;
                            route.stageStartTime = System.currentTimeMillis();
                            ModNetwork.sendToPlayer(new PacketOpenPizzaChefMinigame(1), targetPlayer2);
                            PizzaChefRouteManager.syncPizzaChefData(targetPlayer2);
                        }))).exceptionally(ex -> {
                            EJobs.LOGGER.error("Failed to update stock for pizza prep: " + String.valueOf(uuid), ex);
                            return null;
                        });
                    }))).exceptionally(ex -> {
                        EJobs.LOGGER.error("Failed to load progress for pizza prep: " + String.valueOf(uuid), ex);
                        return null;
                    });
                }
            } else if (this.action.startsWith("START_OVEN_COOKING:")) {
                try {
                    String[] parts = this.action.split(":");
                    float setTemp = Float.parseFloat(parts[1]);
                    float setTime = Float.parseFloat(parts[2]);
                    if (setTime < 5.0f || setTime > 120.0f || setTemp < 50.0f || setTemp > 450.0f) {
                        return;
                    }
                    String worldName = player.level().dimension().location().toString();
                    if (!PizzaChefRouteManager.isAtStation("oven", worldName, player.getX(), player.getY(), player.getZ(), 64.0)) {
                        ModNetwork.sendToPlayer(new PacketShowNotification("Esti prea departe de cuptor!", true), player);
                        return;
                    }
                    PizzaChefRouteManager.PizzaChefRoute route = PizzaChefRouteManager.getActiveRoute(uuid);
                    if (route != null && route.makingStage == 3 && !route.ovenCooking) {
                        ItemStack held = player.getItemInHand(InteractionHand.MAIN_HAND);
                        if (!held.is((Item)ModItems.PIZZA.get()) || held.getTag() == null || held.getTag().getInt("stage") != 2) {
                            ModNetwork.sendToPlayer(new PacketShowNotification("Trebuie sa ai pizza cu ingrediente in mana pentru a o coace!", true), player);
                            return;
                        }
                        held.shrink(1);
                        route.ovenCooking = true;
                        route.ovenSetTemp = setTemp;
                        route.ovenSetTime = setTime;
                        route.ovenStartTime = System.currentTimeMillis();
                        route.ovenCookingDone = false;
                        PizzaChefRouteManager.syncPizzaChefData(player);
                    }
                }
                catch (Exception e) {
                    EJobs.LOGGER.error("Failed to parse start oven cooking: " + this.action, (Throwable)e);
                }
            } else if (this.action.equalsIgnoreCase("FINISH_STAGE_OVEN_TAKE_OUT")) {
                PizzaChefRouteManager.PizzaChefRoute route = PizzaChefRouteManager.getActiveRoute(uuid);
                if (route != null && route.makingStage == 3 && route.ovenCookingDone) {
                    String worldName = player.level().dimension().location().toString();
                    if (!PizzaChefRouteManager.isAtStation("oven", worldName, player.getX(), player.getY(), player.getZ(), 64.0)) {
                        ModNetwork.sendToPlayer(new PacketShowNotification("Esti prea departe de cuptor pentru a scoate pizza!", true), player);
                        return;
                    }
                    route.makingStage = 4;
                    route.ovenCooking = false;
                    route.ovenCookingDone = false;
                    route.stageStartTime = System.currentTimeMillis();
                    ItemStack pizzaStack = new ItemStack((ItemLike)ModItems.PIZZA.get());
                    CompoundTag tag = pizzaStack.getOrCreateTag();
                    tag.putString("pizza_name", route.activePizzaName);
                    tag.putInt("pizza_size", route.pizzaSize);
                    tag.putInt("pizza_quality", route.pizzaQuality);
                    tag.putInt("stage", 3);
                    tag.putString("baked_state", route.bakedState);
                    tag.putBoolean("IsJobItem", true);
                    if (!player.getInventory().add(pizzaStack)) {
                        player.spawnAtLocation(pizzaStack);
                    }
                    BattlepassManager.onJobAction(player, "pizzachef", "BAKE", route.activePizzaName, route.pizzaQuality, 1);
                    BattlepassManager.onJobAction(player, "pizzachef", "BAKE", "ejobs:pizza", route.pizzaQuality, 1);
                    BattlepassManager.onJobAction(player, "pizzachef", "BAKE", "pizza", route.pizzaQuality, 1);
                    BattlepassManager.onJobAction(player, "pizzachef", "BAKE", "all", route.pizzaQuality, 1);
                    BattlepassManager.onJobAction(player, "custom", "BAKE", "ejobs:pizza", route.pizzaQuality, 1);
                    ModNetwork.sendToPlayer(new PacketShowNotification("Ai scos pizza din cuptor! Mergi la: Packaging Station", false), player);
                    PizzaChefRouteManager.syncPizzaChefData(player);
                }
            } else if (this.action.startsWith("FINISH_STAGE_INGREDIENTS:")) {
                try {
                    String[] parts = this.action.split(":");
                    int sauceUsed = Integer.parseInt(parts[1]);
                    int cheeseUsed = Integer.parseInt(parts[2]);
                    int toppingsUsed = Integer.parseInt(parts[3]);
                    int stageRating = Integer.parseInt(parts[4]);
                    PizzaChefRouteManager.PizzaChefRoute route = PizzaChefRouteManager.getActiveRoute(uuid);
                    if (route != null && route.makingStage == 2) {
                        String worldName = player.level().dimension().location().toString();
                        if (!PizzaChefRouteManager.isAtStation("ingredient", worldName, player.getX(), player.getY(), player.getZ(), 64.0)) {
                            ModNetwork.sendToPlayer(new PacketShowNotification("Esti prea departe de statia de ingrediente!", true), player);
                            return;
                        }
                        ItemStack held = player.getItemInHand(InteractionHand.MAIN_HAND);
                        if (!held.is((Item)ModItems.PIZZA.get()) || held.getTag() == null || held.getTag().getInt("stage") != 1) {
                            ModNetwork.sendToPlayer(new PacketShowNotification("Trebuie sa ai blatul de pizza in mana pentru a pune ingrediente!", true), player);
                            return;
                        }
                        held.shrink(1);
                        long elapsed = System.currentTimeMillis() - route.stageStartTime;
                        int finalRating = stageRating;
                        if (route.stageStartTime <= 0L || elapsed < 500L) {
                            finalRating = 1;
                        }
                        int resolvedRating = finalRating;
                        ++route.makingStage;
                        route.stageStartTime = System.currentTimeMillis();
                        ItemStack pizzaStack = new ItemStack((ItemLike)ModItems.PIZZA.get());
                        CompoundTag tag = pizzaStack.getOrCreateTag();
                        tag.putString("pizza_name", route.activePizzaName);
                        tag.putInt("pizza_size", route.pizzaSize);
                        tag.putInt("stage", 2);
                        tag.putString("baked_state", "raw");
                        tag.putBoolean("has_ingredients", true);
                        tag.putBoolean("IsJobItem", true);
                        JobDatabase.getPizzaChefProgress(uuid).thenAccept(progress -> {
                            boolean insufficientStock = progress.stockSauce < sauceUsed || progress.stockCheese < cheeseUsed || progress.stockToppings < toppingsUsed;
                            int resolvedRatingWithStock = resolvedRating;
                            if (insufficientStock) {
                                resolvedRatingWithStock = 1;
                            }
                            route.pizzaQuality = Math.min(route.pizzaQuality, resolvedRatingWithStock);
                            tag.putInt("pizza_quality", route.pizzaQuality);
                            int newSauce = Math.max(0, progress.stockSauce - sauceUsed);
                            int newCheese = Math.max(0, progress.stockCheese - cheeseUsed);
                            int newToppings = Math.max(0, progress.stockToppings - toppingsUsed);
                            JobDatabase.updatePizzaChefStock(uuid, progress.stockDough, newSauce, newCheese, newToppings).thenRun(() -> player.server.execute(() -> {
                                if (!player.getInventory().add(pizzaStack)) {
                                    player.spawnAtLocation(pizzaStack);
                                }
                                if (insufficientStock) {
                                    ModNetwork.sendToPlayer(new PacketShowNotification("Stoc insuficient pentru ingrediente! Calitatea a scazut.", true), player);
                                } else {
                                    ModNetwork.sendToPlayer(new PacketShowNotification("Etapa finalizata! Mergi la: Cuptor (oven)", false), player);
                                }
                                PizzaChefRouteManager.syncPizzaChefData(player);
                            }));
                        });
                    }
                }
                catch (Exception e) {
                    EJobs.LOGGER.error("Failed to parse ingredients stage finish: " + this.action, (Throwable)e);
                }
            } else if (this.action.startsWith("FINISH_STAGE:")) {
                try {
                    String[] parts = this.action.split(":");
                    int stageRating = Integer.parseInt(parts[1]);
                    PizzaChefRouteManager.PizzaChefRoute route = PizzaChefRouteManager.getActiveRoute(uuid);
                    if (route != null && route.makingStage > 0 && route.makingStage < 5 && route.makingStage != 3) {
                        String worldName;
                        String stationType = "";
                        long minTime = 0L;
                        switch (route.makingStage) {
                            case 1: {
                                stationType = "dough";
                                minTime = 500L;
                                break;
                            }
                            case 2: {
                                stationType = "ingredient";
                                minTime = 500L;
                                break;
                            }
                            case 4: {
                                stationType = "packaging";
                                minTime = 400L;
                            }
                        }
                        if (!stationType.isEmpty() && !PizzaChefRouteManager.isAtStation(stationType, worldName = player.level().dimension().location().toString(), player.getX(), player.getY(), player.getZ(), 64.0)) {
                            ModNetwork.sendToPlayer(new PacketShowNotification("Esti prea departe de statia de lucru!", true), player);
                            return;
                        }
                        long elapsed = System.currentTimeMillis() - route.stageStartTime;
                        int finalRating = stageRating;
                        if (route.stageStartTime <= 0L || elapsed < minTime) {
                            finalRating = 1;
                        }
                        route.pizzaQuality = Math.min(route.pizzaQuality, finalRating);
                        if (route.makingStage == 1) {
                            int size = 90;
                            if (parts.length > 2) {
                                size = Integer.parseInt(parts[2]);
                            }
                            route.pizzaSize = size;
                            route.bakedState = "raw";
                            route.makingStage = 2;
                            route.stageStartTime = System.currentTimeMillis();
                            ItemStack pizzaStack = new ItemStack((ItemLike)ModItems.PIZZA.get());
                            CompoundTag tag = pizzaStack.getOrCreateTag();
                            tag.putString("pizza_name", route.activePizzaName);
                            tag.putInt("pizza_size", route.pizzaSize);
                            tag.putInt("pizza_quality", route.pizzaQuality);
                            tag.putInt("stage", 1);
                            tag.putString("baked_state", "raw");
                            tag.putBoolean("IsJobItem", true);
                            if (!player.getInventory().add(pizzaStack)) {
                                player.spawnAtLocation(pizzaStack);
                            }
                            ModNetwork.sendToPlayer(new PacketShowNotification("Etapa finalizata! Mergi la: Masa Ingrediente (ingredient)", false), player);
                        } else if (route.makingStage == 4) {
                            Entity moped;
                            UUID mopedUuid;
                            ItemStack held = player.getItemInHand(InteractionHand.MAIN_HAND);
                            if (!held.is((Item)ModItems.PIZZA.get()) || held.getTag() == null || held.getTag().getInt("stage") != 3) {
                                ModNetwork.sendToPlayer(new PacketShowNotification("Trebuie sa ai pizza coapta in mana pentru a o impacheta!", true), player);
                                return;
                            }
                            int heldQuality = held.getTag().getInt("pizza_quality");
                            if (heldQuality > 0) {
                                route.pizzaQuality = Math.min(route.pizzaQuality, heldQuality);
                            }
                            held.shrink(1);
                            route.makingStage = 5;
                            route.stageStartTime = 0L;
                            route.isLoaded = false;
                            route.pizzaTemp = 100;
                            ItemStack bagStack = new ItemStack((ItemLike)ModItems.PIZZA_BAG.get());
                            CompoundTag tag = bagStack.getOrCreateTag();
                            tag.putString("pizza_name", route.activePizzaName);
                            tag.putInt("pizza_quality", route.pizzaQuality);
                            tag.putBoolean("IsJobItem", true);
                            if (!player.getInventory().add(bagStack)) {
                                player.spawnAtLocation(bagStack);
                            }
                            if ((mopedUuid = PizzaChefVehicleManager.getMopedUuid(player.getUUID())) != null && (moped = player.serverLevel().getEntity(mopedUuid)) != null) {
                                ro.solarstudios.flowcity.maps.network.ModNetwork.sendToPlayer(new S2C_SetGPSRoutePacket("Moped", moped.getX(), moped.getY(), moped.getZ(), true), player);
                            }
                            ModNetwork.sendToPlayer(new PacketShowNotification("Pizza preparata! Pune-o pe moped pentru a incepe livrarea!", false), player);
                        } else {
                            ++route.makingStage;
                            route.stageStartTime = System.currentTimeMillis();
                            String nextStation = "";
                            switch (route.makingStage) {
                                case 2: {
                                    nextStation = "Ingredient Station";
                                    break;
                                }
                                case 3: {
                                    nextStation = "Oven Station";
                                    break;
                                }
                                case 4: {
                                    nextStation = "Packaging Station";
                                }
                            }
                            ModNetwork.sendToPlayer(new PacketShowNotification("Etapa finalizata! Mergi la: " + nextStation, false), player);
                        }
                        PizzaChefRouteManager.syncPizzaChefData(player);
                    }
                }
                catch (NumberFormatException e) {
                    EJobs.LOGGER.error("Failed to parse stage rating: " + this.action, (Throwable)e);
                }
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
