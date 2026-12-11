package ro.solarstudios.flowcity.maps.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import ro.solarstudios.flowcity.maps.network.ModNetwork;
import ro.solarstudios.flowcity.maps.network.packet.S2C_SetGPSRoutePacket;

/**
 * /gps set &lt;jucator&gt; &lt;x&gt; &lt;z&gt; [nume] si /gps clear &lt;jucator&gt;: porneste / opreste navigarea pe harta unui jucator.
 * Folosita de pluginul FlowCityBridge (joburi, apeluri), din consola. Nivel 2 (OP / consola).
 */
@Mod.EventBusSubscriber(modid = "flowcitycore")
public final class GpsSetCommand {
    private GpsSetCommand() {}

    @SubscribeEvent
    public static void onRegister(RegisterCommandsEvent e) {
        register(e.getDispatcher());
    }

    static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("gps").requires(s -> s.hasPermission(2))
            .then(Commands.literal("set").then(Commands.argument("player", EntityArgument.player())
                .then(Commands.argument("x", IntegerArgumentType.integer()).then(Commands.argument("z", IntegerArgumentType.integer())
                    .executes(c -> set(c.getSource(), EntityArgument.getPlayer(c, "player"), IntegerArgumentType.getInteger(c, "x"), IntegerArgumentType.getInteger(c, "z"), "Destinatie"))
                    .then(Commands.argument("name", StringArgumentType.greedyString())
                        .executes(c -> set(c.getSource(), EntityArgument.getPlayer(c, "player"), IntegerArgumentType.getInteger(c, "x"), IntegerArgumentType.getInteger(c, "z"), StringArgumentType.getString(c, "name"))))))))
            .then(Commands.literal("clear").then(Commands.argument("player", EntityArgument.player())
                .executes(c -> {
                    ServerPlayer p = EntityArgument.getPlayer(c, "player");
                    ModNetwork.sendToPlayer(new S2C_SetGPSRoutePacket("", 0, 0, 0, false), p);
                    return 1;
                }))));
    }

    private static int set(CommandSourceStack src, ServerPlayer p, int x, int z, String name) {
        String n = name.length() > 60 ? name.substring(0, 60) : name;
        ModNetwork.sendToPlayer(new S2C_SetGPSRoutePacket(n, x + 0.5, p.getY(), z + 0.5, true), p);
        src.sendSuccess(() -> Component.literal("GPS setat pentru " + p.getGameProfile().getName() + ": " + n), false);
        return 1;
    }
}
