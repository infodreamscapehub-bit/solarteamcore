package ro.solarstudios.flowcity.egk.jobs.miner.network.packet;

import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.common.Tags;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.registries.ForgeRegistries;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.network.packet.PacketShowNotification;
import ro.solarstudios.flowcity.egk.jobs.core.util.JobBoostHelper;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.EconomyConfig;
import ro.solarstudios.flowcity.egk.jobs.miner.logic.MinerRouteManager;
import ro.solarstudios.flowcity.egk.jobs.miner.logic.MinerZoneManager;

public class PacketRequestMinerAction {
    private final String action;

    public PacketRequestMinerAction(String action) {
        this.action = action;
    }

    public PacketRequestMinerAction(FriendlyByteBuf buf) {
        this.action = buf.readUtf(64);
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeUtf(this.action, 64);
    }

    private static boolean isMinerOreItem(ItemStack stack) {
        BlockItem blockItem;
        Item item = stack.getItem();
        if (item instanceof BlockItem && (blockItem = (BlockItem)item).getBlock().defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE)) {
            return true;
        }
        if (Block.byItem((Item)stack.getItem()).defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE)) {
            return true;
        }
        if (stack.is(Items.RAW_IRON) || stack.is(Items.RAW_COPPER) || stack.is(Items.RAW_GOLD) || stack.is(Items.COAL) || stack.is(Items.DIAMOND) || stack.is(Items.EMERALD) || stack.is(Items.LAPIS_LAZULI) || stack.is(Items.REDSTONE) || stack.is(Items.QUARTZ) || stack.is(Items.ANCIENT_DEBRIS)) {
            return true;
        }
        if (stack.is(Tags.Items.RAW_MATERIALS) || stack.is(Tags.Items.ORES) || stack.is(Tags.Items.GEMS)) {
            return true;
        }
        return stack.is(TagKey.create((ResourceKey)Registries.ITEM, (ResourceLocation)new ResourceLocation("forge", "raw_materials"))) || stack.is(TagKey.create((ResourceKey)Registries.ITEM, (ResourceLocation)new ResourceLocation("forge", "ores"))) || stack.is(TagKey.create((ResourceKey)Registries.ITEM, (ResourceLocation)new ResourceLocation("forge", "gems"))) || stack.is(TagKey.create((ResourceKey)Registries.ITEM, (ResourceLocation)new ResourceLocation("forge", "dusts/redstone")));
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
                    if (!"miner".equals(activeJob)) {
                        ModNetwork.sendToPlayer(new PacketShowNotification("Nu ai o licenta activa de Miner!", true), player);
                        return;
                    }
                    if (MinerRouteManager.startDuty(player)) {
                        ModNetwork.sendToPlayer(new PacketShowNotification("Ai intrat de serviciu ca Miner!", false), player);
                    } else {
                        ModNetwork.sendToPlayer(new PacketShowNotification("Esti deja de serviciu!", true), player);
                    }
                }));
            } else if ("END_DUTY".equals(this.action)) {
                if (MinerRouteManager.isOnDuty(uuid)) {
                    MinerRouteManager.endDuty(uuid);
                    MinerRouteManager.syncMinerData(player);
                    ModNetwork.sendToPlayer(new PacketShowNotification("Ai predat tura de Miner!", false), player);
                } else {
                    ModNetwork.sendToPlayer(new PacketShowNotification("Nu esti de serviciu!", true), player);
                }
            } else if ("DELIVER_LOGS".equals(this.action) || "DELIVER_ORES".equals(this.action)) {
                double distSq;
                if (!MinerRouteManager.isOnDuty(uuid)) {
                    ModNetwork.sendToPlayer(new PacketShowNotification("Nu esti de serviciu ca Miner!", true), player);
                    return;
                }
                JobDatabase.StationData npcStation = MinerRouteManager.getClosestStation("NPC", player.level().dimension().location().toString(), player.getX(), player.getY(), player.getZ());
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
                    List<String> allowed = MinerZoneManager.getAllowedOreTypes();
                    if (allowed.isEmpty()) {
                        isAllowed = PacketRequestMinerAction.isMinerOreItem(stack);
                    } else {
                        boolean bl = isAllowed = loc != null && allowed.contains(loc.toString().toLowerCase(Locale.ROOT));
                    }
                    if (!isAllowed || !stack.hasTag() || !stack.getTag().getBoolean("IsMinerOre") && !stack.getTag().getBoolean("IsMinerWood")) continue;
                    count += stack.getCount();
                    player.getInventory().setItem(i, ItemStack.EMPTY);
                }
                if (count == 0) {
                    ModNetwork.sendToPlayer(new PacketShowNotification("Nu ai minereuri de miner in inventar!", true), player);
                    return;
                }
                double moneyPerOre = EconomyConfig.getMinerMoneyPerOre();
                int xpPerOre = EconomyConfig.getMinerXpPerOre();
                double baseMoneyEarned = (double)count * moneyPerOre;
                double moneyEarned = JobBoostHelper.applyBoost(player, "miner", baseMoneyEarned);
                int xpEarned = count * xpPerOre;
                int finalCount = count;
                JobDatabase.incrementMinerStats(uuid, finalCount, moneyEarned, xpEarned).thenRun(() -> player.getServer().execute(() -> {
                    ModNetwork.sendToPlayer(new PacketShowNotification("Ai predat " + finalCount + " minereuri pentru " + moneyEarned + " Lei si " + xpEarned + " XP!", false), player);
                    MinerRouteManager.syncMinerData(player);
                }));
            }
        });
        ctx.setPacketHandled(true);
    }
}
