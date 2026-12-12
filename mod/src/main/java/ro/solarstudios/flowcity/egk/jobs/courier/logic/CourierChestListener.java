package ro.solarstudios.flowcity.egk.jobs.courier.logic;

import java.util.Random;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.network.packet.PacketShowNotification;
import ro.solarstudios.flowcity.egk.jobs.core.registries.ModItems;
import ro.solarstudios.flowcity.egk.jobs.courier.logic.CourierRouteManager;
import ro.solarstudios.flowcity.egk.jobs.courier.network.packet.PacketMarkChestCollected;

@Mod.EventBusSubscriber(modid="flowcitycore")
public class CourierChestListener {
    @SubscribeEvent
    public static void onChestInteract(PlayerInteractEvent.RightClickBlock event) {
        String worldName;
        Level level = event.getLevel();
        if (level.isClientSide) {
            return;
        }
        BlockPos pos = event.getPos();
        if (CourierRouteManager.isDepotChest(pos, worldName = level.dimension().location().toString())) {
            ServerPlayer serverPlayer;
            Player player = event.getEntity();
            UUID uuid = player.getUUID();
            if (!CourierRouteManager.isOnDuty(uuid)) {
                event.setCanceled(true);
                if (player instanceof ServerPlayer) {
                    ServerPlayer serverPlayer2 = (ServerPlayer)player;
                    ModNetwork.sendToPlayer(new PacketShowNotification("Nu esti de serviciu ca si curier!", true), serverPlayer2);
                }
                return;
            }
            CourierRouteManager.CourierRoute route = CourierRouteManager.getActiveRoute(uuid);
            if (route == null) {
                return;
            }
            if (route.loadedPackages == 0 && route.validChestPackageIds.isEmpty() && route.validVanPackageIds.isEmpty() && route.validDeliveryPackageIds.isEmpty()) {
                route.collectedChests.clear();
                if (player instanceof ServerPlayer) {
                    serverPlayer = (ServerPlayer)player;
                    CourierRouteManager.syncCourierData(serverPlayer);
                }
            }
            if (route.collectedChests.contains(pos)) {
                event.setCanceled(true);
                if (player instanceof ServerPlayer) {
                    serverPlayer = (ServerPlayer)player;
                    ModNetwork.sendToPlayer(new PacketShowNotification("Ai colectat deja coletele din acest cufar!", true), serverPlayer);
                }
                return;
            }
            int invPackages = CourierChestListener.countPackagesInInventory(player);
            int totalPackages = invPackages + route.loadedPackages;
            if (totalPackages >= route.maxPackages) {
                event.setCanceled(true);
                if (player instanceof ServerPlayer) {
                    ServerPlayer serverPlayer3 = (ServerPlayer)player;
                    ModNetwork.sendToPlayer(new PacketShowNotification("Ai atins limita maxima de colete pentru nivelul tau (" + route.maxPackages + ")!", true), serverPlayer3);
                }
                return;
            }
            BlockEntity blockEntity = level.getBlockEntity(pos);
            if (blockEntity instanceof ChestBlockEntity) {
                ChestBlockEntity chest = (ChestBlockEntity)blockEntity;
                chest.clearContent();
                Random rand = new Random();
                int toSpawn = 1 + rand.nextInt(2);
                int allowedToSpawn = route.maxPackages - totalPackages;
                if (toSpawn > allowedToSpawn) {
                    toSpawn = allowedToSpawn;
                }
                for (int i = 0; i < toSpawn; ++i) {
                    ItemStack packageStack = new ItemStack((ItemLike)ModItems.COURIER_PACKAGE.get());
                    CompoundTag tag = packageStack.getOrCreateTag();
                    String packageId = UUID.randomUUID().toString();
                    tag.putString("courier_owner_uuid", uuid.toString());
                    tag.putString("courier_package_id", packageId);
                    tag.putBoolean("IsJobItem", true);
                    chest.setItem(i, packageStack);
                    route.validChestPackageIds.add(packageId);
                }
                route.collectedChests.add(pos);
                if (player instanceof ServerPlayer) {
                    ServerPlayer serverPlayer4 = (ServerPlayer)player;
                    ModNetwork.sendToPlayer(new PacketMarkChestCollected(pos), serverPlayer4);
                }
            }
        }
    }

    public static int countPackagesInInventory(Player player) {
        int count = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); ++i) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.isEmpty() || stack.getItem() != ModItems.COURIER_PACKAGE.get() || !stack.hasTag() || !stack.getTag().getBoolean("IsJobItem")) continue;
            count += stack.getCount();
        }
        return count;
    }
}
