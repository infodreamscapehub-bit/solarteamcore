package ro.solarstudios.flowcity.egk.ecapes.network.packet;

import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.egk.core.util.EconomyManager;
import ro.solarstudios.flowcity.egk.ecapes.database.ModDatabase;
import ro.solarstudios.flowcity.egk.ecapes.network.ModNetwork;
import ro.solarstudios.flowcity.egk.ecapes.network.packet.S2C_SyncCapesPacket;

public class C2S_EquipCapePacket {
    private final String capeId;

    public C2S_EquipCapePacket(String capeId) {
        this.capeId = capeId != null ? capeId : "none";
    }

    public C2S_EquipCapePacket(FriendlyByteBuf buf) {
        this.capeId = buf.readUtf(64);
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeUtf(this.capeId, 64);
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player != null) {
                String rawSafe = this.capeId.replaceAll("[^a-zA-Z0-9_]", "");
                if (rawSafe.length() > 32) {
                    return;
                }
                String safeCapeId = rawSafe.isEmpty() ? "none" : rawSafe;
                UUID uuid = player.getUUID();
                MinecraftServer server = player.server;
                if (safeCapeId.equals("none")) {
                    ModDatabase.updateActiveCape(uuid, "none").thenAccept(success -> {
                        if (success.booleanValue()) {
                            server.execute(() -> ModNetwork.sendToAll(new S2C_SyncCapesPacket(Map.of(uuid, "none"), false)));
                        }
                    });
                    return;
                }
                boolean isPremium = C2S_EquipCapePacket.isCapePremium(safeCapeId);
                if (!isPremium) {
                    ModDatabase.updateActiveCape(uuid, safeCapeId).thenAccept(success -> {
                        if (success.booleanValue()) {
                            server.execute(() -> ModNetwork.sendToAll(new S2C_SyncCapesPacket(Map.of(uuid, safeCapeId), false)));
                        }
                    });
                } else {
                    ModDatabase.isCapeUnlocked(uuid, safeCapeId).thenAccept(unlocked -> {
                        if (unlocked.booleanValue()) {
                            ModDatabase.updateActiveCape(uuid, safeCapeId).thenAccept(success -> {
                                if (success.booleanValue()) {
                                    server.execute(() -> ModNetwork.sendToAll(new S2C_SyncCapesPacket(Map.of(uuid, safeCapeId), false)));
                                }
                            });
                        } else {
                            long price = C2S_EquipCapePacket.getCapePrice(safeCapeId);
                            EconomyManager.withdrawBank(uuid, price).thenAccept(withdrawn -> {
                                if (withdrawn.booleanValue()) {
                                    ModDatabase.unlockCape(uuid, safeCapeId).thenAccept(unlockedSuccess -> ModDatabase.updateActiveCape(uuid, safeCapeId).thenAccept(success -> server.execute(() -> {
                                        player.sendSystemMessage((Component)Component.literal((String)("\u00a7aAi achizitionat si echipat capa \"" + C2S_EquipCapePacket.getCapeName(safeCapeId) + "\" pentru " + price + " Coins!")));
                                        ModNetwork.sendToAll(new S2C_SyncCapesPacket(Map.of(uuid, safeCapeId), false));
                                    })));
                                } else {
                                    server.execute(() -> {
                                        player.sendSystemMessage((Component)Component.literal((String)("\u00a7cNu ai destui bani in banca pentru a achizitiona aceasta capa! (Pret: " + price + " Coins)")));
                                        ModDatabase.getAllActiveCapes().thenAccept(capes -> server.execute(() -> {
                                            String actualCape = capes.getOrDefault(uuid, "none");
                                            ModNetwork.sendToPlayer(new S2C_SyncCapesPacket(Map.of(uuid, actualCape), false), player);
                                        }));
                                    });
                                }
                            });
                        }
                    });
                }
            }
        });
        ctx.setPacketHandled(true);
        return true;
    }

    private static boolean isCapePremium(String capeId) {
        return "cyberpunk".equals(capeId) || "galactica".equals(capeId) || "aurie".equals(capeId) || "plasma".equals(capeId) || "void".equals(capeId);
    }

    private static long getCapePrice(String capeId) {
        switch (capeId) {
            case "cyberpunk": {
                return 350L;
            }
            case "galactica": {
                return 500L;
            }
            case "aurie": {
                return 600L;
            }
            case "plasma": {
                return 450L;
            }
            case "void": {
                return 550L;
            }
        }
        return 0L;
    }

    private static String getCapeName(String capeId) {
        switch (capeId) {
            case "cyberpunk": {
                return "Cyberpunk";
            }
            case "galactica": {
                return "Galactica";
            }
            case "aurie": {
                return "Aurie";
            }
            case "plasma": {
                return "Plasma";
            }
            case "void": {
                return "Void";
            }
        }
        return capeId;
    }
}
