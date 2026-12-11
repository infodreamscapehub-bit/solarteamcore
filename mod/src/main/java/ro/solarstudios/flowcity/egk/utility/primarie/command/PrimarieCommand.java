package ro.solarstudios.flowcity.egk.utility.primarie.command;

import com.google.gson.Gson;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import java.util.ArrayList;
import java.util.Iterator;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import ro.solarstudios.flowcity.maps.util.PermissionHelper;
import ro.solarstudios.flowcity.egk.net.EgkNet;
import ro.solarstudios.flowcity.egk.utility.primarie.PrimarieDatabase;
import ro.solarstudios.flowcity.egk.utility.primarie.network.S2C_OpenPrimarieScreen;

public class PrimarieCommand {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal((String)"primarie").requires(source -> {
            PrimarieDatabase.Firma f;
            String permNode;
            Entity patt886$temp = source.getEntity();
            if (!(patt886$temp instanceof ServerPlayer)) {
                return source.hasPermission(2);
            }
            ServerPlayer player = (ServerPlayer)patt886$temp;
            if (player.hasPermissions(2) || PermissionHelper.hasRawPermission(player, "flowcity.primarie.use") || PermissionHelper.hasRawPermission(player, "egk.primarie.use")) {
                return true;
            }
            Iterator<PrimarieDatabase.Firma> iterator = PrimarieDatabase.getFirme().values().iterator();
            do {
                if (!iterator.hasNext()) {
                    return false;
                }
                f = iterator.next();
            } while (!PermissionHelper.hasRawPermission(player, permNode = "firma." + f.nume.toLowerCase().replaceAll("[^a-zA-Z0-9]", "")));
            return true;
        })).executes(PrimarieCommand::openSelf)).then(((LiteralArgumentBuilder)Commands.literal((String)"open").requires(source -> source.hasPermission(2))).then(Commands.argument((String)"target", (ArgumentType)EntityArgument.player()).executes(PrimarieCommand::openTarget))));
    }

    private static int openSelf(CommandContext<CommandSourceStack> context) {
        try {
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            PrimarieCommand.openGui(player, player, false);
            return 1;
        }
        catch (Exception e) {
            ((CommandSourceStack)context.getSource()).sendFailure((Component)Component.literal((String)"Doar jucatorii pot rula aceasta comanda pentru ei insisi."));
            return 0;
        }
    }

    private static int openTarget(CommandContext<CommandSourceStack> context) {
        try {
            ServerPlayer target = EntityArgument.getPlayer(context, (String)"target");
            ServerPlayer sender = null;
            try {
                sender = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            }
            catch (Exception exception) {
                // empty catch block
            }
            PrimarieCommand.openGui(target, target, false);
            if (sender != null) {
                sender.sendSystemMessage((Component)Component.literal((String)("\u00a7a[Primarie] Ai deschis Dashboard-ul de Primarie pentru " + target.getScoreboardName())));
            }
            return 1;
        }
        catch (Exception e) {
            ((CommandSourceStack)context.getSource()).sendFailure((Component)Component.literal((String)("Eroare la deschiderea dashboard-ului: " + e.getMessage())));
            return 0;
        }
    }

    public static void openGui(ServerPlayer playerToOpenOn, ServerPlayer databaseTarget, boolean isAdminOverride) {
        PrimarieDatabase.updateTotalBudgetCache().thenAccept(nil -> playerToOpenOn.getServer().execute(() -> {
            Gson gson = new Gson();
            String configJson = gson.toJson(PrimarieDatabase.getConfig());
            String firmsJson = gson.toJson(PrimarieDatabase.getFirme().values());
            boolean isAdmin = isAdminOverride || playerToOpenOn.hasPermissions(2);
            ArrayList<Integer> allowedFirms = new ArrayList<Integer>();
            Iterator<PrimarieDatabase.Firma> iterator = PrimarieDatabase.getFirme().values().iterator();
            while (true) {
                if (!iterator.hasNext()) {
                    EgkNet.sendToPlayer(new S2C_OpenPrimarieScreen(configJson, firmsJson, isAdmin, allowedFirms), playerToOpenOn);
                    return;
                }
                PrimarieDatabase.Firma f = iterator.next();
                String permNode = "firma." + f.nume.toLowerCase().replaceAll("[^a-zA-Z0-9]", "");
                if (!isAdmin && !PermissionHelper.hasRawPermission(playerToOpenOn, permNode)) continue;
                allowedFirms.add(f.id);
            }
        }));
    }
}
