package ro.solarstudios.flowcity.egk.jobs.electrician.logic;

import ro.solarstudios.flowcity.fvehicle.entity.vehicle.ecars.masini_vechi.Amazon_Entity;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityMountEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.network.packet.PacketShowNotification;
import ro.solarstudios.flowcity.egk.jobs.core.registries.ElectricityRegistry;
import ro.solarstudios.flowcity.egk.jobs.electrician.logic.ElectricianRouteManager;
import ro.solarstudios.flowcity.egk.jobs.electrician.logic.ElectricianVehicleManager;
import ro.solarstudios.flowcity.egk.jobs.electrician.network.packet.PacketOpenElectricianTrunk;
import ro.solarstudios.flowcity.egk.jobs.electrician.network.packet.PacketOpenMinigame;

@Mod.EventBusSubscriber(modid="flowcitycore")
public class ElectricianDeliveryListener {
    private static final Map<UUID, Integer> outOfVehicleTicks = new ConcurrentHashMap<UUID, Integer>();

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide) {
            return;
        }
        ServerPlayer player = (ServerPlayer)event.player;
        UUID uuid = player.getUUID();
        if (ElectricianRouteManager.isOnDuty(uuid)) {
            ElectricianRouteManager.ElectricianRoute route = ElectricianRouteManager.getActiveRoute(uuid);
            if (route == null) {
                return;
            }
            Entity van = ElectricianVehicleManager.getSpawnedVehicle(player);
            if (van != null) {
                double distSq = player.distanceToSqr(van);
                double warnDistSq = 900.0;
                double cancelDistSq = 2500.0;
                if (distSq > cancelDistSq) {
                    ElectricianVehicleManager.despawnVehicleEntity(uuid, player.serverLevel());
                    ElectricianRouteManager.endRoute(uuid);
                    ElectricianDeliveryListener.clearJobItems((Player)player);
                    outOfVehicleTicks.remove(uuid);
                    ModNetwork.sendToPlayer(new PacketShowNotification("Tura de electrician a fost anulata deoarece te-ai indepartat prea mult de masina!", true), player);
                    ElectricianRouteManager.syncElectricianData(player);
                } else if (player.getVehicle() != van && distSq > warnDistSq) {
                    int ticks = outOfVehicleTicks.getOrDefault(uuid, 0) + 1;
                    outOfVehicleTicks.put(uuid, ticks);
                    if (ticks % 20 == 0) {
                        int remaining = 30 - ticks / 20;
                        if (remaining <= 0) {
                            ElectricianVehicleManager.despawnVehicleEntity(uuid, player.serverLevel());
                            ElectricianRouteManager.endRoute(uuid);
                            ElectricianDeliveryListener.clearJobItems((Player)player);
                            outOfVehicleTicks.remove(uuid);
                            ModNetwork.sendToPlayer(new PacketShowNotification("Tura de electrician a fost anulata deoarece nu te-ai intors la masina de serviciu la timp!", true), player);
                            ElectricianRouteManager.syncElectricianData(player);
                        } else {
                            player.displayClientMessage((Component)Component.literal((String)("Intoarce-te in masina! Tura se anuleaza in: " + remaining + "s")), true);
                        }
                    }
                } else {
                    outOfVehicleTicks.remove(uuid);
                }
            } else {
                outOfVehicleTicks.remove(uuid);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        Player player = event.getEntity();
        if (player instanceof ServerPlayer) {
            ServerPlayer player2 = (ServerPlayer)player;
            UUID uuid = player2.getUUID();
            ElectricianVehicleManager.despawnVehicleEntity(uuid, player2.serverLevel());
            ElectricianRouteManager.endRoute(uuid);
            ElectricianDeliveryListener.clearJobItems((Player)player2);
            outOfVehicleTicks.remove(uuid);
        }
    }

    @SubscribeEvent
    public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (event.getEntity().getPersistentData().getBoolean("IsElectricianVan") && !ElectricianVehicleManager.isVehicleTracked(event.getEntity().getUUID())) {
            event.setCanceled(true);
            event.getEntity().discard();
        }
    }

    @SubscribeEvent
    public static void onEntityMount(EntityMountEvent event) {
        Entity entity = event.getEntityBeingMounted();
        if (entity instanceof Amazon_Entity) {
            Amazon_Entity vehicle = (Amazon_Entity)entity;
            entity = event.getEntityMounting();
            if (entity instanceof Player) {
                String ownerUuid;
                Player player = (Player)entity;
                if (vehicle.getPersistentData().getBoolean("IsElectricianVan") && !(ownerUuid = vehicle.getPersistentData().getString("egk_owner_uuid")).isEmpty() && !ownerUuid.equals(player.getUUID().toString()) && !player.hasPermissions(2)) {
                    event.setCanceled(true);
                    if (player instanceof ServerPlayer) {
                        ServerPlayer serverPlayer = (ServerPlayer)player;
                        ModNetwork.sendToPlayer(new PacketShowNotification("Nu poti conduce masina de job a altui electrician!", true), serverPlayer);
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public static void onAttackEntity(AttackEntityEvent event) {
        Entity target = event.getTarget();
        if (target.level().isClientSide) {
            return;
        }
        if (target.getPersistentData().getBoolean("IsElectricianVan")) {
            String ownerStr;
            Player player = event.getEntity();
            UUID playerUuid = player.getUUID();
            if (target.getPersistentData().contains("egk_owner_uuid") && !(ownerStr = target.getPersistentData().getString("egk_owner_uuid")).equals(playerUuid.toString()) && !player.hasPermissions(2)) {
                event.setCanceled(true);
                if (player instanceof ServerPlayer) {
                    ServerPlayer serverPlayer = (ServerPlayer)player;
                    ModNetwork.sendToPlayer(new PacketShowNotification("Acest vehicul nu iti apartine!", true), serverPlayer);
                }
                return;
            }
            event.setCanceled(true);
            ElectricianDeliveryListener.openTrunkInventory((ServerPlayer)player, target);
        }
    }

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        Entity target = event.getTarget();
        if (target.level().isClientSide) {
            return;
        }
        if (target.getPersistentData().getBoolean("IsElectricianVan")) {
            String ownerStr;
            Player player = event.getEntity();
            if (!player.isCrouching()) {
                return;
            }
            UUID playerUuid = player.getUUID();
            if (target.getPersistentData().contains("egk_owner_uuid") && !(ownerStr = target.getPersistentData().getString("egk_owner_uuid")).equals(playerUuid.toString()) && !player.hasPermissions(2)) {
                event.setCanceled(true);
                if (player instanceof ServerPlayer) {
                    ServerPlayer serverPlayer = (ServerPlayer)player;
                    ModNetwork.sendToPlayer(new PacketShowNotification("Acest vehicul nu iti apartine!", true), serverPlayer);
                }
                return;
            }
            event.setCanceled(true);
            ElectricianDeliveryListener.openTrunkInventory((ServerPlayer)player, target);
        }
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getHand() != InteractionHand.MAIN_HAND) {
            return;
        }
        Player player = event.getEntity();
        if (player.level().isClientSide) {
            return;
        }
        BlockPos pos = event.getPos();
        BlockState state = player.level().getBlockState(pos);
        Block block = state.getBlock();
        if (block == ElectricityRegistry.ELECTRIC_CABIN.get() || block == ElectricityRegistry.POWER_BOX.get() || block == ElectricityRegistry.ELECTRIC_LAMP.get()) {
            double dz;
            double dy;
            event.setCanceled(true);
            UUID uuid = player.getUUID();
            if (!ElectricianRouteManager.isOnDuty(uuid)) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Trebuie sa fii de serviciu ca electrician pentru a face reparatii!", true), (ServerPlayer)player);
                return;
            }
            ItemStack held = player.getMainHandItem();
            if (!(held.is((Item)ElectricityRegistry.POWER_WRENCH.get()) && held.hasTag() && held.getTag().getBoolean("IsJobItem"))) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Foloseste cheia electrica (Power Wrench) pentru a repara!", true), (ServerPlayer)player);
                return;
            }
            ElectricianRouteManager.ElectricianRoute route = ElectricianRouteManager.getActiveRoute(uuid);
            if (route == null || route.getActiveTask() == null) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Nu ai nicio sarcina activa selectata pe Tableta de Lucru!", true), (ServerPlayer)player);
                return;
            }
            ElectricianRouteManager.ElectricianTask activeTask = route.getActiveTask();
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
                ModNetwork.sendToPlayer(new PacketShowNotification("Iti lipsesc componentele necesare pentru reparatie! Ia-le din portbagaj.", true), (ServerPlayer)player);
                return;
            }
            double dx = (double)pos.getX() - activeTask.x;
            double distSq = dx * dx + (dy = (double)pos.getY() - activeTask.y) * dy + (dz = (double)pos.getZ() - activeTask.z) * dz;
            if (distSq > 25.0) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Acest aparat nu este cel repartizat pe fisa ta de lucru!", true), (ServerPlayer)player);
                return;
            }
            ModNetwork.sendToPlayer(new PacketOpenMinigame(activeTask.minigameType), (ServerPlayer)player);
        }
    }

    @SubscribeEvent
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (event.getPlayer() == null || event.getLevel() == null || event.getLevel().isClientSide()) {
            return;
        }
        BlockPos pos = event.getPos();
        String worldName = event.getPlayer().level().dimension().location().toString();
        for (JobDatabase.ElectricianDestinationData dest : ElectricianRouteManager.getDestinations()) {
            ServerPlayer serverPlayer;
            if (!dest.world.equals(worldName) || !(Math.abs(dest.x - (double)pos.getX()) <= 0.5) || !(Math.abs(dest.y - (double)pos.getY()) <= 0.5) || !(Math.abs(dest.z - (double)pos.getZ()) <= 0.5)) continue;
            event.setCanceled(true);
            Player player = event.getPlayer();
            if (player instanceof ServerPlayer && (serverPlayer = (ServerPlayer)player).hasPermissions(2)) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Acest bloc apartine job-ului de Electrician! Sterge locatia din meniul admin pentru a-l sparge.", true), serverPlayer);
            }
            return;
        }
    }

    private static void openTrunkInventory(ServerPlayer player, Entity van) {
        ModNetwork.sendToPlayer(new PacketOpenElectricianTrunk(), player);
    }

    public static void clearJobItems(Player player) {
        for (int i = 0; i < player.getInventory().getContainerSize(); ++i) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.isEmpty() || !stack.hasTag() || !stack.getTag().getBoolean("IsJobItem")) continue;
            player.getInventory().setItem(i, ItemStack.EMPTY);
        }
    }

    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (event.getHand() != InteractionHand.MAIN_HAND) {
            return;
        }
        Player player = event.getEntity();
        ItemStack held = player.getMainHandItem();
        if (held.is((Item)ElectricityRegistry.WEATHER_TABLET.get()) && player instanceof ServerPlayer) {
            ServerPlayer serverPlayer = (ServerPlayer)player;
            UUID uuid = player.getUUID();
            if (!ElectricianRouteManager.isOnDuty(uuid)) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Trebuie sa fii de serviciu pentru a folosi tableta!", true), serverPlayer);
            }
        }
    }

    public static List<Item> getRequiredItemsForMinigame(String minigameType) {
        ArrayList<Item> items = new ArrayList<Item>();
        switch (minigameType) {
            case "wires": {
                items.add((Item)ElectricityRegistry.WIRE.get());
                break;
            }
            case "cpu": {
                items.add((Item)ElectricityRegistry.CPU.get());
                break;
            }
            case "screen": {
                items.add((Item)ElectricityRegistry.SCREEN.get());
                break;
            }
            case "potentiometer": {
                items.add((Item)ElectricityRegistry.CIRCUIT_BOARD.get());
                break;
            }
            case "insulator": {
                items.add((Item)ElectricityRegistry.INSULATOR.get());
                break;
            }
            case "winding": {
                items.add((Item)ElectricityRegistry.WIRE.get());
                items.add((Item)ElectricityRegistry.MOTOR_CORE.get());
                break;
            }
            case "balancer": {
                items.add((Item)ElectricityRegistry.CIRCUIT_BOARD.get());
                items.add((Item)ElectricityRegistry.METAL_CASING.get());
                break;
            }
            case "rotor": {
                items.add((Item)ElectricityRegistry.MOTOR_CORE.get());
                items.add((Item)ElectricityRegistry.METAL_CASING.get());
                break;
            }
            case "gates": {
                items.add((Item)ElectricityRegistry.CIRCUIT_BOARD.get());
                break;
            }
            case "grid": {
                items.add((Item)ElectricityRegistry.WIRE.get());
            }
        }
        return items;
    }
}
