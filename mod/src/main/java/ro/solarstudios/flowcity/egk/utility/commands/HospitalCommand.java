package ro.solarstudios.flowcity.egk.utility.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import ro.solarstudios.flowcity.egk.utility.logic.HospitalManager;

public class HospitalCommand {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal((String)"spital").requires(source -> source.hasPermission(2))).then(Commands.literal((String)"add").executes(HospitalCommand::executeAdd))).then(Commands.literal((String)"remove").then(Commands.argument((String)"index", (ArgumentType)IntegerArgumentType.integer((int)0)).executes(HospitalCommand::executeRemove)))).then(Commands.literal((String)"list").executes(HospitalCommand::executeList))).then(Commands.literal((String)"clear").executes(HospitalCommand::executeClear)));
    }

    private static int executeAdd(CommandContext<CommandSourceStack> context) {
        try {
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            double x = player.getX();
            double y = player.getY();
            double z = player.getZ();
            float yaw = player.getYRot();
            String dim = player.level().dimension().location().toString();
            HospitalManager.addHospital(x, y, z, yaw, dim);
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)"Spital adaugat cu succes la pozitia curenta!").withStyle(ChatFormatting.GREEN), true);
            return 1;
        }
        catch (Exception e) {
            ((CommandSourceStack)context.getSource()).sendFailure((Component)Component.literal((String)"Aceasta comanda poate fi rulata doar de jucatori."));
            return 0;
        }
    }

    private static int executeRemove(CommandContext<CommandSourceStack> context) {
        int index = IntegerArgumentType.getInteger(context, (String)"index");
        if (HospitalManager.removeHospital(index)) {
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("Spitalul cu indexul " + index + " a fost sters.")).withStyle(ChatFormatting.GREEN), true);
            return 1;
        }
        ((CommandSourceStack)context.getSource()).sendFailure((Component)Component.literal((String)"Index invalid! Foloseste /spital list pentru a vedea indecsii."));
        return 0;
    }

    private static int executeList(CommandContext<CommandSourceStack> context) {
        List<HospitalManager.HospitalSpawn> list = HospitalManager.getHospitals();
        if (list.isEmpty()) {
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)"Nu sunt spitale inregistrate. Se va folosi spawn-ul lumii.").withStyle(ChatFormatting.GRAY), false);
            return 0;
        }
        ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)"=== SPITALE INREGISTRATE ===").withStyle(ChatFormatting.RED), false);
        for (int i = 0; i < list.size(); ++i) {
            HospitalManager.HospitalSpawn h = list.get(i);
            String info = String.format("[%d] X: %.1f, Y: %.1f, Z: %.1f | Yaw: %.1f | Dim: %s", i, h.x, h.y, h.z, Float.valueOf(h.yaw), h.dimension);
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)info).withStyle(ChatFormatting.YELLOW), false);
        }
        return list.size();
    }

    private static int executeClear(CommandContext<CommandSourceStack> context) {
        HospitalManager.clearHospitals();
        ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)"Toate spitalele inregistrate au fost sterse.").withStyle(ChatFormatting.GREEN), true);
        return 1;
    }
}
