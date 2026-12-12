package ro.solarstudios.flowcity.egk.jobs.courier.logic;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import ro.solarstudios.flowcity.egk.jobs.EJobs;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.network.packet.PacketShowNotification;
import ro.solarstudios.flowcity.egk.jobs.core.registries.CourierDropboxBlock;
import ro.solarstudios.flowcity.egk.jobs.core.registries.CourierLockerBlock;
import ro.solarstudios.flowcity.egk.jobs.core.registries.ModItems;
import ro.solarstudios.flowcity.egk.jobs.core.registries.PostBoxBlock;
import ro.solarstudios.flowcity.egk.jobs.core.util.JobBoostHelper;
import ro.solarstudios.flowcity.egk.jobs.courier.logic.CourierRouteManager;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.EconomyConfig;
import ro.solarstudios.flowcity.maps.network.packet.S2C_SetGPSRoutePacket;
import ro.solarstudios.flowcity.egk.core.util.BattlepassManager;

@Mod.EventBusSubscriber(modid="flowcitycore")
public class CourierDeliveryListener {
    public static boolean tryDeliverPackage(ServerPlayer player, ItemStack stack, double x, double y, double z) {
        if (stack.getItem() != ModItems.COURIER_PACKAGE.get()) {
            return false;
        }
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains("courier_owner_uuid") || !tag.contains("courier_package_id")) {
            return false;
        }
        UUID ownerUuid = UUID.fromString(tag.getString("courier_owner_uuid"));
        if (!ownerUuid.equals(player.getUUID())) {
            return false;
        }
        String packageId = tag.getString("courier_package_id");
        CourierRouteManager.CourierRoute route = CourierRouteManager.getActiveRoute(ownerUuid);
        if (route == null) {
            return false;
        }
        if (!route.validDeliveryPackageIds.contains(packageId)) {
            return false;
        }
        if (!(route.currentDestinationName.isEmpty() || route.currentDestinationName.equals("Depozit (Finalizare Tura)") || route.currentDestinationName.equals("Hala Depozit (Incarcare)"))) {
            double dz;
            double dy;
            double dx;
            double distSq;
            String destName;
            String string = destName = tag.contains("courier_destination") ? tag.getString("courier_destination") : "";
            if (route.currentDestinationName.equals(destName) && (distSq = (dx = x - route.destX) * dx + (dy = y - route.destY) * dy + (dz = z - route.destZ) * dz) <= 64.0) {
                ServerLevel level = player.serverLevel();
                level.playSound(null, x, y, z, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 1.0f, 1.0f);
                level.sendParticles((ParticleOptions)ParticleTypes.HAPPY_VILLAGER, x, y + 0.5, z, 15, 0.25, 0.25, 0.25, 0.05);
                --route.packagesRemainingAtCurrentDest;
                ++route.deliveredPackages;
                route.validDeliveryPackageIds.remove(packageId);
                BattlepassManager.onJobAction(player, "courier", "DELIVER", "ejobs:courier_package", 0, 1);
                BattlepassManager.onJobAction(player, "courier", "DELIVER", "package", 0, 1);
                BattlepassManager.onJobAction(player, "custom", "DELIVER", "ejobs:courier_package", 0, 1);
                double baseMoney = EconomyConfig.getCourierMoneyPerDelivery() + EconomyConfig.getCourierMoneyBonusForLevel(route.level);
                double moneyPerDelivery = JobBoostHelper.applyBoost(player, "courier", baseMoney);
                int xpPerDelivery = EconomyConfig.getCourierXpPerDelivery();
                MinecraftServer server = player.server;
                ((CompletableFuture)JobDatabase.incrementCourierStats(ownerUuid, 1, moneyPerDelivery, xpPerDelivery).thenRun(() -> server.execute(() -> {
                    ServerPlayer targetPlayer = server.getPlayerList().getPlayer(ownerUuid);
                    if (targetPlayer == null) {
                        return;
                    }
                    if (route.packagesRemainingAtCurrentDest > 0) {
                        ModNetwork.sendToPlayer(new PacketShowNotification("Colet livrat! Mai ai inca un colet de livrat la aceasta locatie.", false), targetPlayer);
                    } else if (route.loadedPackages == 0 && route.validDeliveryPackageIds.isEmpty()) {
                        route.currentDestinationName = "Depozit (Finalizare Tura)";
                        JobDatabase.CourierStationData warehouseStation = CourierRouteManager.getClosestStation("WAREHOUSE", level.dimension().location().toString(), x, y, z);
                        if (warehouseStation != null) {
                            route.destX = warehouseStation.x;
                            route.destY = warehouseStation.y;
                            route.destZ = warehouseStation.z;
                            route.radius = 8.0;
                            ro.solarstudios.flowcity.maps.network.ModNetwork.sendToPlayer(new S2C_SetGPSRoutePacket("Depozit", warehouseStation.x, warehouseStation.y, warehouseStation.z, true), targetPlayer);
                        } else {
                            ro.solarstudios.flowcity.maps.network.ModNetwork.sendToPlayer(new S2C_SetGPSRoutePacket("", 0.0, 0.0, 0.0, false), targetPlayer);
                        }
                        ModNetwork.sendToPlayer(new PacketShowNotification("Toate coletele au fost livrate! Intoarce-te la depozit pentru plata.", false), targetPlayer);
                    } else {
                        CourierRouteManager.selectNextDestination(route);
                        ModNetwork.sendToPlayer(new PacketShowNotification("Colet livrat! GPS setat catre noua destinatie: " + route.currentDestinationName, false), targetPlayer);
                        ro.solarstudios.flowcity.maps.network.ModNetwork.sendToPlayer(new S2C_SetGPSRoutePacket("Livrare", route.destX, route.destY, route.destZ, true), targetPlayer);
                    }
                    CourierRouteManager.syncCourierData(targetPlayer);
                }))).exceptionally(throwable -> {
                    EJobs.LOGGER.error("Failed to increment stats for courier: " + String.valueOf(ownerUuid), throwable);
                    return null;
                });
                return true;
            }
        }
        return false;
    }

    @SubscribeEvent
    public static void onItemDrop(EntityJoinLevelEvent event) {
        ItemEntity itemEntity;
        ItemStack stack;
        if (event.getLevel().isClientSide) {
            return;
        }
        Entity entity = event.getEntity();
        if (entity instanceof ItemEntity && (stack = (itemEntity = (ItemEntity)entity).getItem()).getItem() == ModItems.COURIER_PACKAGE.get()) {
            CompoundTag tag = stack.getTag();
            if (tag == null || !tag.contains("courier_owner_uuid") || !tag.contains("courier_package_id")) {
                return;
            }
            UUID ownerUuid = UUID.fromString(tag.getString("courier_owner_uuid"));
            String packageId = tag.getString("courier_package_id");
            ServerLevel level = (ServerLevel)event.getLevel();
            ServerPlayer player = (ServerPlayer)level.getPlayerByUUID(ownerUuid);
            if (player == null) {
                return;
            }
            CourierRouteManager.CourierRoute route = CourierRouteManager.getActiveRoute(ownerUuid);
            if (route == null) {
                event.setCanceled(true);
                itemEntity.discard();
                ModNetwork.sendToPlayer(new PacketShowNotification("Coletul pierdut/anulat a fost distrus!", true), player);
                return;
            }
            if (!(route.validChestPackageIds.contains(packageId) || route.validVanPackageIds.contains(packageId) || route.validDeliveryPackageIds.contains(packageId))) {
                event.setCanceled(true);
                itemEntity.discard();
                ModNetwork.sendToPlayer(new PacketShowNotification("Coletul pierdut/anulat a fost distrus!", true), player);
                return;
            }
        }
    }

    @SubscribeEvent
    public static void onItemToss(ItemTossEvent event) {
        if (event.getEntity().level().isClientSide) {
            return;
        }
        Player player = event.getPlayer();
        ItemEntity itemEntity = event.getEntity();
        ItemStack stack = itemEntity.getItem();
        if (stack.getItem() == ModItems.COURIER_PACKAGE.get() && CourierDeliveryListener.isPlayerInDepotArea(player)) {
            event.setCanceled(true);
            player.getInventory().add(stack);
            if (player instanceof ServerPlayer) {
                ServerPlayer serverPlayer = (ServerPlayer)player;
                serverPlayer.containerMenu.broadcastChanges();
                ModNetwork.sendToPlayer(new PacketShowNotification("Nu poti arunca coletele in zona depozitului! Incarca-le in duba.", true), serverPlayer);
            }
        }
    }

    private static boolean isPlayerInDepotArea(Player player) {
        String world = player.level().dimension().location().toString();
        if (CourierRouteManager.isAtStation("LOAD", world, player.getX(), player.getY(), player.getZ(), 1024.0)) {
            return true;
        }
        return CourierRouteManager.isAtStation("WAREHOUSE", world, player.getX(), player.getY(), player.getZ(), 1024.0);
    }

    @SubscribeEvent
    public static void onCourierLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        boolean isCourierBlock;
        if (event.getLevel().isClientSide() || event.getEntity() == null) {
            return;
        }
        BlockPos pos = event.getPos();
        Block block = event.getLevel().getBlockState(pos).getBlock();
        isCourierBlock = block instanceof PostBoxBlock || block instanceof CourierDropboxBlock || block instanceof CourierLockerBlock || block instanceof ChestBlock || block instanceof BarrelBlock;
        if (isCourierBlock) {
            double dz;
            double dy;
            double dx;
            String world = event.getEntity().level().dimension().location().toString();
            for (JobDatabase.CourierDestinationData dest : CourierRouteManager.getDestinations()) {
                ServerPlayer sp;
                if (!world.equals(dest.world) || !((dx = (double)pos.getX() - dest.x) * dx + (dy = (double)pos.getY() - dest.y) * dy + (dz = (double)pos.getZ() - dest.z) * dz <= 4.0)) continue;
                event.setCanceled(true);
                Player player = event.getEntity();
                if (player instanceof ServerPlayer && (sp = (ServerPlayer)player).hasPermissions(2)) {
                    ModNetwork.sendToPlayer(new PacketShowNotification("Nu poti sparge acest bloc! Este setat ca locatie de livrare pentru curier. Sterge locatia mai intai.", true), sp);
                }
                return;
            }
            for (JobDatabase.CourierChestData chest : CourierRouteManager.getDepotChests()) {
                ServerPlayer sp;
                if (!world.equals(chest.world) || !((dx = (double)(pos.getX() - chest.x)) * dx + (dy = (double)(pos.getY() - chest.y)) * dy + (dz = (double)(pos.getZ() - chest.z)) * dz <= 4.0)) continue;
                event.setCanceled(true);
                Player player = event.getEntity();
                if (player instanceof ServerPlayer && (sp = (ServerPlayer)player).hasPermissions(2)) {
                    ModNetwork.sendToPlayer(new PacketShowNotification("Nu poti sparge acest bloc! Este setat ca depozit (chest) de curier. Sterge locatia mai intai.", true), sp);
                }
                return;
            }
        }
    }

    @SubscribeEvent
    public static void onCourierBlockBreak(BlockEvent.BreakEvent event) {
        boolean isCourierBlock;
        if (event.getLevel() == null || event.getLevel().isClientSide() || event.getPlayer() == null) {
            return;
        }
        BlockPos pos = event.getPos();
        Block block = event.getLevel().getBlockState(pos).getBlock();
        isCourierBlock = block instanceof PostBoxBlock || block instanceof CourierDropboxBlock || block instanceof CourierLockerBlock || block instanceof ChestBlock || block instanceof BarrelBlock;
        if (isCourierBlock) {
            double dz;
            double dy;
            double dx;
            String world = event.getPlayer().level().dimension().location().toString();
            for (JobDatabase.CourierDestinationData dest : CourierRouteManager.getDestinations()) {
                ServerPlayer sp;
                if (!world.equals(dest.world) || !((dx = (double)pos.getX() - dest.x) * dx + (dy = (double)pos.getY() - dest.y) * dy + (dz = (double)pos.getZ() - dest.z) * dz <= 4.0)) continue;
                event.setCanceled(true);
                Player player = event.getPlayer();
                if (player instanceof ServerPlayer && (sp = (ServerPlayer)player).hasPermissions(2)) {
                    ModNetwork.sendToPlayer(new PacketShowNotification("Nu poti sparge acest bloc! Este setat ca locatie de livrare pentru curier. Sterge locatia mai intai.", true), sp);
                }
                return;
            }
            for (JobDatabase.CourierChestData chest : CourierRouteManager.getDepotChests()) {
                ServerPlayer sp;
                if (!world.equals(chest.world) || !((dx = (double)(pos.getX() - chest.x)) * dx + (dy = (double)(pos.getY() - chest.y)) * dy + (dz = (double)(pos.getZ() - chest.z)) * dz <= 4.0)) continue;
                event.setCanceled(true);
                Player player = event.getPlayer();
                if (player instanceof ServerPlayer && (sp = (ServerPlayer)player).hasPermissions(2)) {
                    ModNetwork.sendToPlayer(new PacketShowNotification("Nu poti sparge acest bloc! Este setat ca depozit (chest) de curier. Sterge locatia mai intai.", true), sp);
                }
                return;
            }
        }
    }
}
