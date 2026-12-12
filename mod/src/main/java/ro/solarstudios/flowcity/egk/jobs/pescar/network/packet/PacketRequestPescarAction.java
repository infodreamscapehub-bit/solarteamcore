package ro.solarstudios.flowcity.egk.jobs.pescar.network.packet;

import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.registries.ForgeRegistries;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.network.packet.PacketShowNotification;
import ro.solarstudios.flowcity.egk.jobs.pescar.logic.PescarRouteManager;
import ro.solarstudios.flowcity.egk.core.util.BattlepassManager;

public class PacketRequestPescarAction {
    private final String action;

    public PacketRequestPescarAction(String action) {
        this.action = action;
    }

    public PacketRequestPescarAction(FriendlyByteBuf buf) {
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
                    if (!"pescar".equals(activeJob)) {
                        ModNetwork.sendToPlayer(new PacketShowNotification("Nu ai o licenta activa de Pescar!", true), player);
                        return;
                    }
                    if (PescarRouteManager.startDuty(player)) {
                        ModNetwork.sendToPlayer(new PacketShowNotification("Ai intrat de serviciu ca Pescar!", false), player);
                    } else {
                        ModNetwork.sendToPlayer(new PacketShowNotification("Esti deja de serviciu!", true), player);
                    }
                }));
            } else if ("END_DUTY".equals(this.action)) {
                if (PescarRouteManager.isOnDuty(uuid)) {
                    PescarRouteManager.endDuty(uuid);
                    PescarRouteManager.syncPescarData(player);
                    ModNetwork.sendToPlayer(new PacketShowNotification("Ai predat tura de Pescar!", false), player);
                } else {
                    ModNetwork.sendToPlayer(new PacketShowNotification("Nu esti de serviciu!", true), player);
                }
            } else if ("COMPLETE_MINIGAME".equals(this.action)) {
                if (!PescarRouteManager.isOnDuty(uuid)) {
                    return;
                }
                JobDatabase.PescarDropData drop = PescarRouteManager.getPendingCatch(uuid);
                if (drop == null) {
                    return;
                }
                PescarRouteManager.clearPendingCatch(uuid);
                Item item = (Item)ForgeRegistries.ITEMS.getValue(new ResourceLocation(drop.itemId));
                if (item != null) {
                    double d2;
                    double d1;
                    int count = drop.minQty;
                    if (drop.maxQty > drop.minQty) {
                        count += player.getRandom().nextInt(drop.maxQty - drop.minQty + 1);
                    }
                    ItemStack stack = new ItemStack((ItemLike)item, count);
                    CompoundTag tag = stack.getOrCreateTag();
                    tag.putBoolean("IsPescarFish", true);
                    CompoundTag display = new CompoundTag();
                    ListTag loreList = new ListTag();
                    loreList.add((Object)StringTag.valueOf((String)Component.Serializer.toJson((Component)Component.literal((String)"Captura Autorizata").withStyle(ChatFormatting.AQUA))));
                    display.put("Lore", (Tag)loreList);
                    tag.put("display", (Tag)display);
                    double hookX = player.getX();
                    double hookY = player.getY() + 0.5;
                    double hookZ = player.getZ();
                    if (player.fishing != null) {
                        hookX = player.fishing.getX();
                        hookY = player.fishing.getY();
                        hookZ = player.fishing.getZ();
                    }
                    ItemEntity itemEntity = new ItemEntity(player.level(), hookX, hookY, hookZ, stack);
                    double d0 = player.getX() - hookX;
                    double d3 = Math.sqrt(d0 * d0 + (d1 = player.getY() - hookY) * d1 + (d2 = player.getZ() - hookZ) * d2);
                    if (d3 > 0.1) {
                        itemEntity.setDeltaMovement(d0 * 0.1, d1 * 0.1 + Math.sqrt(d3) * 0.08, d2 * 0.1);
                    }
                    player.level().addFreshEntity((Entity)itemEntity);
                    if (player.fishing != null) {
                        player.fishing.retrieve(player.getMainHandItem());
                    }
                    PescarRouteManager.syncPescarData(player);
                    BattlepassManager.onJobAction(player, "pescar", "FISH", drop.itemId, 0, count);
                    ModNetwork.sendToPlayer(new PacketShowNotification("Ai prins " + count + "x " + stack.getDescriptionId() + "! egk:textures/item/icons/fish.png", false), player);
                }
            } else if ("FAIL_MINIGAME".equals(this.action)) {
                PescarRouteManager.clearPendingCatch(uuid);
                if (player.fishing != null) {
                    player.fishing.discard();
                    player.fishing = null;
                }
                ModNetwork.sendToPlayer(new PacketShowNotification("Pestele a scapat!", true), player);
            }
        });
        ctx.setPacketHandled(true);
    }
}
