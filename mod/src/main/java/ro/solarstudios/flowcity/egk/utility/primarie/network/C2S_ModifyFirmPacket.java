package ro.solarstudios.flowcity.egk.utility.primarie.network;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import ro.solarstudios.flowcity.maps.util.PermissionHelper;
import ro.solarstudios.flowcity.egk.net.EgkNet;
import ro.solarstudios.flowcity.egk.utility.primarie.PrimarieDatabase;
import ro.solarstudios.flowcity.egk.utility.primarie.network.S2C_OpenPrimarieScreen;

public class C2S_ModifyFirmPacket {
    private static final Gson GSON = new Gson();
    private final int id;
    private final String action;
    private final String stringArg;

    public C2S_ModifyFirmPacket(int id, String action, String stringArg) {
        this.id = id;
        this.action = action;
        this.stringArg = stringArg;
    }

    public C2S_ModifyFirmPacket(FriendlyByteBuf buf) {
        this.id = buf.readInt();
        this.action = buf.readUtf(32);
        this.stringArg = buf.readUtf(128);
    }

    public void toBytes(FriendlyByteBuf buf) {
        buf.writeInt(this.id);
        buf.writeUtf(this.action, 32);
        buf.writeUtf(this.stringArg, 128);
    }

    public boolean handle(Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            ServerPlayer sender;
            block28: {
                ArrayList<String> currentMembri;
                String newRole;
                String targetUuid;
                block32: {
                    boolean exists;
                    ArrayList<String> currentMembri2;
                    String targetUuid2;
                    String role;
                    String pName;
                    PrimarieDatabase.Firma f;
                    block29: {
                        block26: {
                            String cmdVal;
                            block31: {
                                block30: {
                                    block27: {
                                        boolean canManage;
                                        sender = context.getSender();
                                        if (sender == null) {
                                            return;
                                        }
                                        if ("VOTE_POLL".equals(this.action)) {
                                            String playerUuid;
                                            String vote = this.stringArg.trim();
                                            String votersJson = PrimarieDatabase.getConfigValue("poll_voters", "[]");
                                            ArrayList<String> voters = (ArrayList<String>)GSON.fromJson(votersJson, new TypeToken<List<String>>(){}.getType());
                                            if (voters == null) {
                                                voters = new ArrayList<String>();
                                            }
                                            if (voters.contains(playerUuid = sender.getUUID().toString())) {
                                                sender.sendSystemMessage((Component)Component.literal((String)"\u00a7c[Primarie] Ai votat deja la acest referendum!"));
                                            } else {
                                                voters.add(playerUuid);
                                                PrimarieDatabase.setConfigValue("poll_voters", GSON.toJson(voters));
                                                if ("YES".equalsIgnoreCase(vote)) {
                                                    int currentYes = Integer.parseInt(PrimarieDatabase.getConfigValue("poll_votes_yes", "0"));
                                                    PrimarieDatabase.setConfigValue("poll_votes_yes", String.valueOf(currentYes + 1));
                                                } else {
                                                    int currentNo = Integer.parseInt(PrimarieDatabase.getConfigValue("poll_votes_no", "0"));
                                                    PrimarieDatabase.setConfigValue("poll_votes_no", String.valueOf(currentNo + 1));
                                                }
                                                sender.sendSystemMessage((Component)Component.literal((String)"\u00a7a[Primarie] Votul tau a fost inregistrat!"));
                                            }
                                            this.syncToAll(sender.getServer());
                                            context.setPacketHandled(true);
                                            return;
                                        }
                                        boolean isManagerAction = "ADD_MEMBER".equals(this.action) || "REMOVE_MEMBER".equals(this.action) || "SET_MEMBER_ROLE".equals(this.action) || "SET_OWNER".equals(this.action) || "UPDATE_COMMAND".equals(this.action);
                                        f = PrimarieDatabase.getFirme().get(this.id);
                                        if (!isManagerAction || f == null) break block26;
                                        String permNode = "firma." + f.nume.toLowerCase().replaceAll("[^a-zA-Z0-9]", "");
                                        boolean bl = canManage = sender.hasPermissions(2) || PermissionHelper.hasRawPermission(sender, permNode);
                                        if (!canManage) {
                                            sender.sendSystemMessage((Component)Component.literal((String)("\u00a7c[Primarie] Nu ai permisiunea '" + permNode + "' sau admin de primarie!")));
                                            return;
                                        }
                                        if (!"ADD_MEMBER".equals(this.action)) break block27;
                                        String[] args = this.stringArg.split(";");
                                        pName = args[0].trim();
                                        String string = role = args.length > 1 ? args[1] : "Membru";
                                        if (pName.isEmpty()) break block28;
                                        ServerPlayer targetPlayer = sender.getServer().getPlayerList().getPlayerByName(pName);
                                        targetUuid2 = targetPlayer != null ? targetPlayer.getUUID().toString() : UUID.randomUUID().toString();
                                        currentMembri2 = new ArrayList<String>(f.membri);
                                        exists = false;
                                        break block29;
                                    }
                                    if (!"REMOVE_MEMBER".equals(this.action)) break block30;
                                    String targetUuid3 = this.stringArg.trim();
                                    ArrayList<String> currentMembri3 = new ArrayList<String>(f.membri);
                                    currentMembri3.removeIf(m -> m.startsWith(targetUuid3 + ";") || m.equals(targetUuid3));
                                    PrimarieDatabase.updateFirmaMembri(this.id, currentMembri3);
                                    sender.sendSystemMessage((Component)Component.literal((String)("\u00a7a[Primarie] Membrul a fost eliminat din firma '" + f.nume + "'.")));
                                    break block28;
                                }
                                if (!"SET_MEMBER_ROLE".equals(this.action)) break block31;
                                String[] args = this.stringArg.split(";");
                                if (args.length < 2) break block28;
                                targetUuid = args[0].trim();
                                newRole = args[1].trim();
                                currentMembri = new ArrayList<String>(f.membri);
                                break block32;
                            }
                            if ("SET_OWNER".equals(this.action)) {
                                String[] args = this.stringArg.split(";");
                                if (args.length >= 2) {
                                    String targetUuid4 = args[0].trim();
                                    String newOwnerName = args[1].trim();
                                    PrimarieDatabase.updateFirmaOwner(this.id, targetUuid4, newOwnerName);
                                    sender.sendSystemMessage((Component)Component.literal((String)("\u00a7a[Primarie] Liderul firmei '" + f.nume + "' a fost schimbat in '" + newOwnerName + "'!")));
                                }
                            } else if ("UPDATE_COMMAND".equals(this.action) && !(cmdVal = this.stringArg.trim()).isEmpty()) {
                                PrimarieDatabase.updateFirmaCommand(this.id, cmdVal);
                                sender.sendSystemMessage((Component)Component.literal((String)("\u00a7a[Primarie] Comanda de inregistrare a membrilor pentru '" + f.nume + "' a fost actualizata.")));
                            }
                            break block28;
                        }
                        if (!sender.hasPermissions(2)) {
                            sender.sendSystemMessage((Component)Component.literal((String)"\u00a7c[Primarie] Nu ai permisiune de Primar!"));
                            return;
                        }
                        if ("TOGGLE_STATUS".equals(this.action)) {
                            PrimarieDatabase.toggleFirmaStatus(this.id);
                            sender.sendSystemMessage((Component)Component.literal((String)"\u00a7a[Primarie] Starea firmei a fost actualizata."));
                        } else if ("DELETE".equals(this.action)) {
                            PrimarieDatabase.deleteFirma(this.id);
                            sender.sendSystemMessage((Component)Component.literal((String)"\u00a7a[Primarie] Firma a fost desfiintata."));
                        } else if ("EDIT_DETAILS".equals(this.action)) {
                            String[] parts = this.stringArg.split(";");
                            if (parts.length >= 3) {
                                PrimarieDatabase.updateFirmaDetails(this.id, parts[0], parts[1], parts[2]);
                                sender.sendSystemMessage((Component)Component.literal((String)"\u00a7a[Primarie] Detaliile firmei au fost modificate."));
                            }
                        } else if ("CREATE_POLL".equals(this.action)) {
                            String question = this.stringArg.trim();
                            PrimarieDatabase.setConfigValue("poll_question", question);
                            PrimarieDatabase.setConfigValue("poll_votes_yes", "0");
                            PrimarieDatabase.setConfigValue("poll_votes_no", "0");
                            PrimarieDatabase.setConfigValue("poll_voters", "[]");
                            sender.sendSystemMessage((Component)Component.literal((String)("\u00a7a[Primarie] Referendumul nou a fost creat: " + question)));
                        } else if ("DELETE_POLL".equals(this.action)) {
                            PrimarieDatabase.setConfigValue("poll_question", "");
                            PrimarieDatabase.setConfigValue("poll_votes_yes", "0");
                            PrimarieDatabase.setConfigValue("poll_votes_no", "0");
                            PrimarieDatabase.setConfigValue("poll_voters", "[]");
                            sender.sendSystemMessage((Component)Component.literal((String)"\u00a7a[Primarie] Referendumul curent a fost sters."));
                        }
                        break block28;
                    }
                    for (int i = 0; i < currentMembri2.size(); ++i) {
                        String[] parts = ((String)currentMembri2.get(i)).split(";");
                        if (!parts[0].equals(targetUuid2)) continue;
                        currentMembri2.set(i, targetUuid2 + ";" + pName + ";" + role);
                        exists = true;
                        break;
                    }
                    if (!exists) {
                        currentMembri2.add(targetUuid2 + ";" + pName + ";" + role);
                    }
                    PrimarieDatabase.updateFirmaMembri(this.id, currentMembri2);
                    String cmdTemplate = "co lider afacere".equals(role) ? PrimarieDatabase.getConfigValue("member_admin_command", "/orga addleader %player% %firm%") : (f.comandaMembri != null ? f.comandaMembri : "/orga addmember %player% %firm%");
                    String finalCmd = cmdTemplate.replace("%player%", pName).replace("%firm%", f.nume);
                    sender.getServer().getCommands().performPrefixedCommand(sender.getServer().createCommandSourceStack().withSuppressedOutput(), finalCmd);
                    sender.sendSystemMessage((Component)Component.literal((String)("\u00a7a[Primarie] Membrul '" + pName + "' (" + role + ") a fost adaugat in firma '" + f.nume + "'!")));
                    break block28;
                }
                for (int i = 0; i < currentMembri.size(); ++i) {
                    String m2 = (String)currentMembri.get(i);
                    String[] parts = m2.split(";");
                    if (!parts[0].equals(targetUuid)) continue;
                    String name = parts.length > 1 ? parts[1] : "Necunoscut";
                    currentMembri.set(i, targetUuid + ";" + name + ";" + newRole);
                    break;
                }
                PrimarieDatabase.updateFirmaMembri(this.id, currentMembri);
                sender.sendSystemMessage((Component)Component.literal((String)("\u00a7a[Primarie] Gradul membrului a fost modificat vizual in '" + newRole + "'.")));
            }
            this.syncToAll(sender.getServer());
        });
        context.setPacketHandled(true);
        return true;
    }

    private void syncToAll(MinecraftServer server) {
        Gson gson = new Gson();
        String configJson = gson.toJson(PrimarieDatabase.getConfig());
        String firmsJson = gson.toJson(PrimarieDatabase.getFirme().values());
        Iterator iterator = server.getPlayerList().getPlayers().iterator();
        while (iterator.hasNext()) {
            ServerPlayer player = (ServerPlayer)iterator.next();
            boolean isAdmin = player.hasPermissions(2);
            ArrayList<Integer> allowedFirms = new ArrayList<Integer>();
            for (PrimarieDatabase.Firma f : PrimarieDatabase.getFirme().values()) {
                String permNode = "firma." + f.nume.toLowerCase().replaceAll("[^a-zA-Z0-9]", "");
                if (!isAdmin && !PermissionHelper.hasRawPermission(player, permNode)) continue;
                allowedFirms.add(f.id);
            }
            EgkNet.sendToPlayer(new S2C_OpenPrimarieScreen(configJson, firmsJson, isAdmin, allowedFirms), player);
        }
        return;
    }
}
