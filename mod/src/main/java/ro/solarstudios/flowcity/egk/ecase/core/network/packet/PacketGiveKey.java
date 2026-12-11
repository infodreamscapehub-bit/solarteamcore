package ro.solarstudios.flowcity.egk.ecase.core.network.packet;

import java.util.function.Supplier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.registries.ForgeRegistries;
import ro.solarstudios.flowcity.egk.core.util.AdminLogger;
import ro.solarstudios.flowcity.egk.ecase.core.Crate;
import ro.solarstudios.flowcity.egk.ecase.core.CrateManager;

public class PacketGiveKey {
    private final String crateId;
    private final int amount;
    private final String targetPlayer;

    public PacketGiveKey(String crateId, int amount) {
        this(crateId, amount, "");
    }

    public PacketGiveKey(String crateId, int amount, String targetPlayer) {
        this.crateId = crateId;
        this.amount = amount;
        this.targetPlayer = targetPlayer == null ? "" : targetPlayer;
    }

    public PacketGiveKey(FriendlyByteBuf buf) {
        this.crateId = buf.readUtf(64);
        this.amount = buf.readInt();
        this.targetPlayer = buf.readUtf(64);
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeUtf(this.crateId);
        buf.writeInt(this.amount);
        buf.writeUtf(this.targetPlayer);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ((NetworkEvent.Context)ctx.get()).getSender();
            if (player == null) {
                return;
            }
            if (!player.hasPermissions(2)) {
                player.sendSystemMessage((Component)Component.literal((String)"\u00a7cNu ai permisiuni de admin!"));
                return;
            }
            Crate crate = CrateManager.getCrate(this.crateId);
            if (crate == null) {
                return;
            }
            String keyReg = crate.getKeyItem();
            if (keyReg == null || keyReg.isEmpty() || keyReg.equalsIgnoreCase("NONE")) {
                player.sendSystemMessage((Component)Component.literal((String)"\u00a7cAceasta cutie nu necesita cheie!"));
                return;
            }
            try {
                ResourceLocation loc = new ResourceLocation(keyReg);
                Item keyItem = (Item)ForgeRegistries.ITEMS.getValue(loc);
                if (keyItem == null || keyItem == Items.AIR) {
                    player.sendSystemMessage((Component)Component.literal((String)("\u00a7cItem-ul cheie '" + keyReg + "' este invalid!")));
                    return;
                }
                ItemStack keyStack = new ItemStack((ItemLike)keyItem, this.amount);
                keyStack.getOrCreateTag().putString("eCaseKey", crate.getId());
                keyStack.setHoverName((Component)Component.literal((String)("\u00a7bCheie " + crate.getDisplayName())));
                CompoundTag display = keyStack.getOrCreateTagElement("display");
                ListTag lore = new ListTag();
                lore.add(StringTag.valueOf((String)Component.Serializer.toJson((Component)Component.literal((String)("\u00a77Folosita pentru deschiderea cutiei: \u00a76" + crate.getDisplayName())))));
                lore.add(StringTag.valueOf((String)Component.Serializer.toJson((Component)Component.literal((String)("\u00a78ID: " + crate.getId())))));
                display.put("Lore", (Tag)lore);
                if (this.targetPlayer.isEmpty()) {
                    this.giveKeyTo(player, keyStack, this.amount, crate.getDisplayName());
                } else if (this.targetPlayer.equalsIgnoreCase("ALL")) {
                    for (ServerPlayer onlinePlayer : player.server.getPlayerList().getPlayers()) {
                        this.giveKeyTo(onlinePlayer, keyStack.copy(), this.amount, crate.getDisplayName());
                    }
                    player.sendSystemMessage((Component)Component.literal((String)("\u00a7aAi oferit " + this.amount + "x chei tuturor jucatorilor online!")));
                } else {
                    ServerPlayer target = player.server.getPlayerList().getPlayerByName(this.targetPlayer);
                    if (target == null) {
                        player.sendSystemMessage((Component)Component.literal((String)("\u00a7cPlayer-ul '" + this.targetPlayer + "' nu este online!")));
                        return;
                    }
                    this.giveKeyTo(target, keyStack, this.amount, crate.getDisplayName());
                    player.sendSystemMessage((Component)Component.literal((String)("\u00a7aAi oferit " + this.amount + "x chei jucatorului " + target.getGameProfile().getName() + "!")));
                }
            }
            catch (Exception e) {
                player.sendSystemMessage((Component)Component.literal((String)"\u00a7cEroare la generarea cheii."));
            }
        });
        ctx.get().setPacketHandled(true);
    }

    private void giveKeyTo(ServerPlayer target, ItemStack keyStack, int amount, String crateName) {
        if (!target.getInventory().add(keyStack)) {
            target.drop(keyStack, false);
        }
        target.containerMenu.broadcastChanges();
        target.sendSystemMessage((Component)Component.literal((String)("\u00a7aAi primit " + amount + "x chei pentru cutia " + crateName + "!")));
        try {
            AdminLogger.logCrateRoll(target.getUUID().toString(), "KEY_GIVE", this.crateId, ForgeRegistries.ITEMS.getKey(keyStack.getItem()).toString(), "EPIC", "Chei primite: " + amount + "x (De la admin)");
        }
        catch (Exception exception) {
            // empty catch block
        }
    }
}
