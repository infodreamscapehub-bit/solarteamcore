package ro.solarstudios.flowcity.egk.jobs.miner.network.packet;

import java.util.ArrayList;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.registries.ForgeRegistries;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.network.packet.PacketShowNotification;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.EconomyConfig;
import ro.solarstudios.flowcity.egk.jobs.miner.logic.MinerZone;
import ro.solarstudios.flowcity.egk.jobs.miner.logic.MinerZoneManager;
import ro.solarstudios.flowcity.egk.jobs.miner.network.packet.PacketOpenMinerAdminGui;

public class PacketMinerAdminAction {
    public static final int ACTION_TELEPORT = 1;
    public static final int ACTION_DELETE_ZONE = 2;
    public static final int ACTION_ADD_ZONE = 3;
    public static final int ACTION_DELETE_STATION = 4;
    public static final int ACTION_ADD_STATION = 5;
    public static final int ACTION_DELETE_WOOD_TYPE = 6;
    public static final int ACTION_ADD_WOOD_TYPE = 7;
    public static final int ACTION_ADD_HELD_WOOD_TYPE = 8;
    public static final int ACTION_GIVE_WOOD_ITEM = 9;
    public static final int ACTION_GIVE_ORE_ITEM = 9;
    private final int actionType;
    private final String name;
    private final String extraType;
    private final double x;
    private final double y;
    private final double z;

    public PacketMinerAdminAction(int actionType, String name, String extraType, double x, double y, double z) {
        this.actionType = actionType;
        this.name = name;
        this.extraType = extraType;
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public PacketMinerAdminAction(FriendlyByteBuf buf) {
        this.actionType = buf.readVarInt();
        this.name = buf.readUtf();
        this.extraType = buf.readUtf();
        this.x = buf.readDouble();
        this.y = buf.readDouble();
        this.z = buf.readDouble();
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeVarInt(this.actionType);
        buf.writeUtf(this.name != null ? this.name : "");
        buf.writeUtf(this.extraType != null ? this.extraType : "");
        buf.writeDouble(this.x);
        buf.writeDouble(this.y);
        buf.writeDouble(this.z);
    }

    public void handle(Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        if (!ctx.getDirection().getReceptionSide().isServer()) {
            ctx.setPacketHandled(true);
            return;
        }
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player == null) {
                return;
            }
            if (!player.hasPermissions(2)) {
                ModNetwork.sendToPlayer(new PacketShowNotification("Nu ai permisiuni de administrator!", true), player);
                return;
            }
            switch (this.actionType) {
                case 1: {
                    player.teleportTo(this.x, this.y, this.z);
                    ModNetwork.sendToPlayer(new PacketShowNotification("Te-ai teleportat cu succes!", false), player);
                    break;
                }
                case 2: {
                    MinerZoneManager.removeZone(this.name);
                    ModNetwork.sendToPlayer(new PacketShowNotification("Zona '" + this.name + "' a fost stearsa!", false), player);
                    PacketMinerAdminAction.refreshAdminGui(player);
                    break;
                }
                case 3: {
                    BlockPos pPos = player.blockPosition();
                    String world = player.level().dimension().location().toString();
                    int x1 = pPos.getX() - 10;
                    int y1 = pPos.getY() - 2;
                    int z1 = pPos.getZ() - 10;
                    int x2 = pPos.getX() + 10;
                    int y2 = pPos.getY() + 15;
                    int z2 = pPos.getZ() + 10;
                    MinerZoneManager.addZone(this.name, world, x1, y1, z1, x2, y2, z2);
                    ModNetwork.sendToPlayer(new PacketShowNotification("Zona '" + this.name + "' a fost creata la pozitia ta!", false), player);
                    PacketMinerAdminAction.refreshAdminGui(player);
                    break;
                }
                case 4: {
                    MinerZoneManager.removeStation(this.name);
                    ModNetwork.sendToPlayer(new PacketShowNotification("Statia '" + this.name + "' a fost stearsa!", false), player);
                    PacketMinerAdminAction.refreshAdminGui(player);
                    break;
                }
                case 5: {
                    BlockPos bPos = player.blockPosition();
                    String world = player.level().dimension().location().toString();
                    double px = (double)bPos.getX() + 0.5;
                    double py = player.getY();
                    double pz = (double)bPos.getZ() + 0.5;
                    float yaw = player.getYRot();
                    String type = this.extraType.toUpperCase();
                    if (!type.equals("NPC") && !type.equals("PAYOUT")) {
                        type = "NPC";
                    }
                    MinerZoneManager.addStation(this.name, type, world, px, py, pz, yaw);
                    ModNetwork.sendToPlayer(new PacketShowNotification("Statia '" + this.name + "' (" + type + ") a fost creata!", false), player);
                    PacketMinerAdminAction.refreshAdminGui(player);
                    break;
                }
                case 6: {
                    MinerZoneManager.removeAllowedOreType(this.name);
                    ModNetwork.sendToPlayer(new PacketShowNotification("Tipul de minereu '" + this.name + "' a fost sters!", false), player);
                    PacketMinerAdminAction.refreshAdminGui(player);
                    break;
                }
                case 7: {
                    MinerZoneManager.addAllowedOreType(this.name);
                    ModNetwork.sendToPlayer(new PacketShowNotification("Tipul de minereu '" + this.name + "' a fost adaugat cu succes!", false), player);
                    PacketMinerAdminAction.refreshAdminGui(player);
                    break;
                }
                case 8: {
                    Item patt6307$temp;
                    ItemStack held = player.getMainHandItem();
                    if (held.isEmpty() || !((patt6307$temp = held.getItem()) instanceof BlockItem)) {
                        ModNetwork.sendToPlayer(new PacketShowNotification("Trebuie sa tii in mana un bloc/minereu!", true), player);
                        return;
                    }
                    BlockItem blockItem = (BlockItem)patt6307$temp;
                    String blockId = ForgeRegistries.BLOCKS.getKey((Object)blockItem.getBlock()).toString();
                    MinerZoneManager.addAllowedOreType(blockId);
                    ModNetwork.sendToPlayer(new PacketShowNotification("Blocul din mana '" + blockId + "' a fost adaugat ca minereu permise!", false), player);
                    PacketMinerAdminAction.refreshAdminGui(player);
                    break;
                }
                case 9: {
                    ResourceLocation loc = new ResourceLocation(this.name);
                    Item item = (Item)ForgeRegistries.ITEMS.getValue(loc);
                    if (item != null && item != Items.AIR) {
                        ItemStack stack = new ItemStack((ItemLike)item);
                        CompoundTag tag = stack.getOrCreateTag();
                        tag.putBoolean("IsMinerOre", true);
                        tag.putBoolean("IsMinerWood", true);
                        if (!player.getInventory().add(stack)) {
                            player.drop(stack, false);
                        }
                        ModNetwork.sendToPlayer(new PacketShowNotification("Ai primit itemul configurat (IsMinerOre)!", false), player);
                        break;
                    }
                    ModNetwork.sendToPlayer(new PacketShowNotification("Acest block/item nu mai exista in joc!", true), player);
                }
            }
        });
        ctx.setPacketHandled(true);
    }

    private static void refreshAdminGui(ServerPlayer player) {
        ArrayList<JobDatabase.MinerZoneData> zoneData = new ArrayList<JobDatabase.MinerZoneData>();
        for (MinerZone minerZone : MinerZoneManager.getZones()) {
            zoneData.add(new JobDatabase.MinerZoneData(minerZone.getName(), minerZone.getWorld(), minerZone.getX1(), minerZone.getY1(), minerZone.getZ1(), minerZone.getX2(), minerZone.getY2(), minerZone.getZ2()));
        }
        ArrayList<JobDatabase.StationData> stationData = new ArrayList<JobDatabase.StationData>();
        for (MinerZoneManager.Station s : MinerZoneManager.getStations().values()) {
            stationData.add(new JobDatabase.StationData(s.name, s.type, s.world, s.x, s.y, s.z, s.yaw));
        }
        ArrayList<String> arrayList = new ArrayList<String>(MinerZoneManager.getAllowedOreTypes());
        ModNetwork.sendToPlayer(new PacketOpenMinerAdminGui(zoneData, stationData, arrayList, EconomyConfig.getMinerMoneyPerOre(), EconomyConfig.getMinerXpPerOre(), EconomyConfig.getMinerLevelConfigs()), player);
    }
}
