package ro.solarstudios.flowcity.fvehicle.network.message;

import ro.solarstudios.flowcity.fvehicle.network.message.IMessage;
import ro.solarstudios.flowcity.fvehicle.tileentity.GasPumpTileEntity;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.core.util.EconomyManager;
import ro.solarstudios.flowcity.fvehicle.compat.MoneyHelper;
import ro.solarstudios.flowcity.maps.util.PermissionHelper;

public class MessageGasPumpAction
implements IMessage<MessageGasPumpAction> {
    private BlockPos pos;
    private int actionType;
    private int value;

    public MessageGasPumpAction() {
    }

    public MessageGasPumpAction(BlockPos pos, int actionType, int value) {
        this.pos = pos;
        this.actionType = actionType;
        this.value = value;
    }

    @Override
    public void encode(MessageGasPumpAction message, FriendlyByteBuf buffer) {
        buffer.writeBlockPos(message.pos);
        buffer.writeInt(message.actionType);
        buffer.writeInt(message.value);
    }

    @Override
    public MessageGasPumpAction decode(FriendlyByteBuf buffer) {
        return new MessageGasPumpAction(buffer.readBlockPos(), buffer.readInt(), buffer.readInt());
    }

    @Override
    public void handle(MessageGasPumpAction message, Supplier<NetworkEvent.Context> supplier) {
        supplier.get().enqueueWork(() -> {
            ServerPlayer player = ((NetworkEvent.Context)supplier.get()).getSender();
            if (player != null && player.level().getBlockEntity(message.pos) instanceof GasPumpTileEntity) {
                if (player.distanceToSqr((double)message.pos.getX() + 0.5, (double)message.pos.getY() + 0.5, (double)message.pos.getZ() + 0.5) >= 64.0) {
                    return;
                }
                GasPumpTileEntity gasPump = (GasPumpTileEntity)player.level().getBlockEntity(message.pos);
                if (gasPump.getFuelingEntity() != null) {
                    player.sendSystemMessage((Component)Component.literal((String)"\u00a7cTranzactie blocata: Pompa este in uz!"));
                    return;
                }
                if (message.actionType == 0) {
                    boolean removed;
                    double limit = gasPump.getMaxDeposit();
                    if (gasPump.getDepositedMoney() + (double)message.value > limit) {
                        player.sendSystemMessage((Component)Component.literal((String)("\u00a7cLimita maxima de depunere este de " + String.format("%.0f", limit) + " Lei!")));
                        return;
                    }
                    Item billItem = (Item)MoneyHelper.LEI_VALUES.get(message.value);
                    if (billItem != null && (removed = MoneyHelper.takeSingleBill((Player)player, (Item)billItem))) {
                        gasPump.setDepositedMoney(gasPump.getDepositedMoney() + (double)message.value);
                        gasPump.syncToClient();
                        player.containerMenu.broadcastChanges();
                        player.level().playSound(null, message.pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 1.0f, 1.0f);
                    }
                } else if (message.actionType == 1) {
                    int toWithdraw = (int)gasPump.getDepositedMoney();
                    if (toWithdraw > 0) {
                        var breakdown = MoneyHelper.breakdownAmount((double)toWithdraw);
                        if (MoneyHelper.canPlayerFitMoney((Player)player, (Map)breakdown)) {
                            for (Map.Entry entry : (Iterable<Map.Entry>)(Iterable)breakdown.entrySet()) {
                                Item item = (Item)entry.getKey();
                                int count = (Integer)entry.getValue();
                                if (count <= 0) continue;
                                ItemStack stack = new ItemStack((ItemLike)item, count);
                                player.getInventory().add(stack);
                            }
                            gasPump.setDepositedMoney(Math.max(0.0, gasPump.getDepositedMoney() - (double)toWithdraw));
                            gasPump.syncToClient();
                            player.containerMenu.broadcastChanges();
                            player.level().playSound(null, message.pos, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.BLOCKS, 1.0f, 1.0f);
                        } else {
                            player.sendSystemMessage((Component)Component.literal((String)"\u00a7cNu ai destul spatiu in inventar!"));
                        }
                    } else if (gasPump.getDepositedMoney() > 0.001) {
                        player.sendSystemMessage((Component)Component.literal((String)"\u00a7eRestul sub 1 leu ramane disponibil in pompa pentru alimentare."));
                    }
                } else if (message.actionType == 2) {
                    boolean isOwner;
                    boolean isAdmin = PermissionHelper.checkPermission((ServerPlayer)player, (String)"evehicle.gaspump.admin") || player.hasPermissions(2);
                    boolean bl = isOwner = gasPump.getOwnerUuid() != null && gasPump.getOwnerUuid().equals(player.getUUID());
                    if (isAdmin || isOwner) {
                        double amount = gasPump.getAccumulatedEarnings();
                        if (amount > 0.0) {
                            gasPump.setAccumulatedEarnings(0.0);
                            gasPump.syncToClient();
                            UUID playerUuid = player.getUUID();
                            MinecraftServer server = player.level().getServer();
                            ((CompletableFuture)EconomyManager.depositBank((UUID)playerUuid, (double)amount).thenAccept(success -> server.execute(() -> {
                                ServerPlayer targetPlayer = server.getPlayerList().getPlayer(playerUuid);
                                if (targetPlayer != null) {
                                    if (success.booleanValue()) {
                                        targetPlayer.sendSystemMessage((Component)Component.literal((String)("\u00a7aAi retras \u00a72" + String.format("%.2f", amount) + " Lei\u00a7a in contul tau bancar.")));
                                    } else {
                                        gasPump.setAccumulatedEarnings(gasPump.getAccumulatedEarnings() + amount);
                                        gasPump.syncToClient();
                                        targetPlayer.sendSystemMessage((Component)Component.literal((String)"\u00a7cEroare la transferul bancar! Banii au fost returnati in pompa."));
                                    }
                                }
                            }))).exceptionally(ex -> {
                                server.execute(() -> {
                                    gasPump.setAccumulatedEarnings(gasPump.getAccumulatedEarnings() + amount);
                                    gasPump.syncToClient();
                                    ServerPlayer targetPlayer = server.getPlayerList().getPlayer(playerUuid);
                                    if (targetPlayer != null) {
                                        targetPlayer.sendSystemMessage((Component)Component.literal((String)"\u00a7cEroare critica la transferul bancar! Banii au fost returnati in pompa."));
                                    }
                                });
                                return null;
                            });
                            player.level().playSound(null, message.pos, (SoundEvent)SoundEvents.NOTE_BLOCK_CHIME.get(), SoundSource.BLOCKS, 1.0f, 1.5f);
                        }
                    } else {
                        player.sendSystemMessage((Component)Component.literal((String)"\u00a7cNu ai permisiunea de a retrage castigurile acestei pompe!"));
                    }
                }
            }
        });
        supplier.get().setPacketHandled(true);
    }
}
