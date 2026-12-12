package ro.solarstudios.flowcity.egk.utility.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import ro.solarstudios.flowcity.egk.utility.logic.DownedManager;

public class ReviveCommand {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal((String)"revive").requires(source -> source.hasPermission(2))).executes(ReviveCommand::executeSelfRevive)).then(Commands.argument((String)"player", (ArgumentType)EntityArgument.player()).executes(ReviveCommand::executeTargetRevive)));
    }

    private static int executeSelfRevive(CommandContext<CommandSourceStack> context) {
        try {
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            if (!DownedManager.isDowned((Player)player)) {
                ((CommandSourceStack)context.getSource()).sendFailure((Component)Component.literal((String)"Nu esti cazut pe jos (downed)."));
                return 0;
            }
            DownedManager.revive(player, player.getMaxHealth(), false);
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)"Te-ai ridicat de pe jos cu succes!").withStyle(ChatFormatting.GREEN), true);
            return 1;
        }
        catch (Exception e) {
            ((CommandSourceStack)context.getSource()).sendFailure((Component)Component.literal((String)"Aceasta comanda poate fi rulata doar de catre jucatori atunci cand nu specifici o tinta."));
            return 0;
        }
    }

    private static int executeTargetRevive(CommandContext<CommandSourceStack> context) {
        try {
            ServerPlayer target = EntityArgument.getPlayer(context, (String)"player");
            if (!DownedManager.isDowned((Player)target)) {
                ((CommandSourceStack)context.getSource()).sendFailure((Component)Component.literal((String)("Jucatorul " + target.getGameProfile().getName() + " nu este cazut pe jos (downed).")));
                return 0;
            }
            DownedManager.revive(target, target.getMaxHealth(), false);
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("I-ai dat revive lui " + target.getGameProfile().getName() + "!")).withStyle(ChatFormatting.GREEN), true);
            return 1;
        }
        catch (Exception e) {
            ((CommandSourceStack)context.getSource()).sendFailure((Component)Component.literal((String)("Eroare la executarea comenzii: " + e.getMessage())));
            return 0;
        }
    }
}
