package ro.solarstudios.flowcity.egk.utility.commands;

import com.google.gson.Gson;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import ro.solarstudios.flowcity.maps.util.PermissionHelper;
import ro.solarstudios.flowcity.egk.utility.logic.MedicalConfigManager;
import ro.solarstudios.flowcity.egk.utility.network.ModNetwork;
import ro.solarstudios.flowcity.egk.utility.network.packet.S2C_OpenMedicalAdminGui;

public class MedicalAdminCommand {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal((String)"medadmin").requires(source -> {
            ServerPlayer player;
            Entity patt671$temp = source.getEntity();
            return patt671$temp instanceof ServerPlayer && (PermissionHelper.checkPermission(player = (ServerPlayer)patt671$temp, "eutility.medical.admin") || player.hasPermissions(2));
        })).executes(MedicalAdminCommand::execute));
    }

    public static void openEditor(ServerPlayer player) {
        if (!player.hasPermissions(2) && !PermissionHelper.hasRawPermission(player, "eutility.medical.admin")) {
            return;
        }
        String jsonConfig = new Gson().toJson(MedicalConfigManager.getFullConfig());
        ModNetwork.sendToPlayer(new S2C_OpenMedicalAdminGui(jsonConfig), player);
    }

    private static int execute(CommandContext<CommandSourceStack> context) {
        try {
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            MedicalAdminCommand.openEditor(player);
            return 1;
        }
        catch (Exception e) {
            ((CommandSourceStack)context.getSource()).sendFailure((Component)Component.literal((String)"Aceasta comanda poate fi rulata doar de catre jucatori."));
            return 0;
        }
    }
}
