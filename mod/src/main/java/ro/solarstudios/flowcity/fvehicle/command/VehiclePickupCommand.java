package ro.solarstudios.flowcity.fvehicle.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

public class VehiclePickupCommand {
    private static final Set<UUID> ALLOWED_PLAYERS = new HashSet<UUID>();

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        LiteralArgumentBuilder builder = (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal((String)"evehicle").requires(source -> source.hasPermission(2))).then(((LiteralArgumentBuilder)Commands.literal((String)"pickup").then(Commands.literal((String)"on").executes(context -> {
            CommandSourceStack source = (CommandSourceStack)context.getSource();
            Entity patt1049$temp = source.getEntity();
            if (patt1049$temp instanceof ServerPlayer) {
                ServerPlayer player = (ServerPlayer)patt1049$temp;
                ALLOWED_PLAYERS.add(player.getUUID());
                source.sendSuccess(() -> Component.literal((String)"Vehicle pickup enabled for you."), false);
                return 1;
            }
            source.sendFailure((Component)Component.literal((String)"Only players can run this command."));
            return 0;
        }))).then(Commands.literal((String)"off").executes(context -> {
            CommandSourceStack source = (CommandSourceStack)context.getSource();
            Entity patt1750$temp = source.getEntity();
            if (patt1750$temp instanceof ServerPlayer) {
                ServerPlayer player = (ServerPlayer)patt1750$temp;
                ALLOWED_PLAYERS.remove(player.getUUID());
                source.sendSuccess(() -> Component.literal((String)"Vehicle pickup disabled for you."), false);
                return 1;
            }
            source.sendFailure((Component)Component.literal((String)"Only players can run this command."));
            return 0;
        })));
        dispatcher.register(builder);
    }

    public static boolean isPickupAllowed(UUID playerUuid) {
        return ALLOWED_PLAYERS.contains(playerUuid);
    }

    public static void removePlayer(UUID playerUuid) {
        ALLOWED_PLAYERS.remove(playerUuid);
    }
}
