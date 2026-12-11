package ro.solarstudios.flowcity.maps.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.server.ServerLifecycleHooks;
import ro.solarstudios.flowcity.maps.util.PermissionHelper;
import ro.solarstudios.flowcity.maps.logic.WaypointManager;
import ro.solarstudios.flowcity.maps.network.ModNetwork;
import ro.solarstudios.flowcity.maps.network.packet.S2C_RequestUploadMapPacket;
import ro.solarstudios.flowcity.maps.network.packet.S2C_ToggleStreetDebugPacket;

@Mod.EventBusSubscriber(modid="flowcitycore")
public class MapCommand {
    public static final Map<UUID, Integer> debugPlayers = new ConcurrentHashMap<UUID, Integer>();

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher dispatcher = event.getDispatcher();
        dispatcher.register((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal((String)"emaps").requires(source -> {
            Entity patt1267$temp = source.getEntity();
            if (patt1267$temp instanceof ServerPlayer) {
                ServerPlayer player = (ServerPlayer)patt1267$temp;
                return player.hasPermissions(2) || PermissionHelper.checkPermission((ServerPlayer)player, (String)"emaps.admin");
            }
            return true;
        })).then(Commands.literal((String)"add").then(((RequiredArgumentBuilder)Commands.argument((String)"name", (ArgumentType)StringArgumentType.string()).executes(ctx -> MapCommand.addAdminWaypointHere((CommandContext<CommandSourceStack>)ctx, StringArgumentType.getString((CommandContext)ctx, (String)"name")))).then(Commands.argument((String)"pos", (ArgumentType)Vec3Argument.vec3()).executes(ctx -> MapCommand.addAdminWaypointAtPos((CommandContext<CommandSourceStack>)ctx, StringArgumentType.getString((CommandContext)ctx, (String)"name"), Vec3Argument.getVec3((CommandContext)ctx, (String)"pos"))))))).then(Commands.literal((String)"delete").then(Commands.argument((String)"id", (ArgumentType)IntegerArgumentType.integer((int)1)).executes(ctx -> MapCommand.deleteWaypoint((CommandContext<CommandSourceStack>)ctx, IntegerArgumentType.getInteger((CommandContext)ctx, (String)"id")))))).then(Commands.literal((String)"upload").executes(MapCommand::triggerUpload))).then(((LiteralArgumentBuilder)Commands.literal((String)"debug-streets").executes(ctx -> MapCommand.toggleStreetDebug((CommandContext<CommandSourceStack>)ctx, 64))).then(Commands.argument((String)"range", (ArgumentType)IntegerArgumentType.integer((int)10, (int)256)).executes(ctx -> MapCommand.toggleStreetDebug((CommandContext<CommandSourceStack>)ctx, IntegerArgumentType.getInteger((CommandContext)ctx, (String)"range")))))).then(Commands.literal((String)"tp").then(Commands.argument((String)"x", (ArgumentType)IntegerArgumentType.integer()).then(Commands.argument((String)"z", (ArgumentType)IntegerArgumentType.integer()).executes(ctx -> MapCommand.tpToTop((CommandContext<CommandSourceStack>)ctx, IntegerArgumentType.getInteger((CommandContext)ctx, (String)"x"), IntegerArgumentType.getInteger((CommandContext)ctx, (String)"z")))))));
    }

    private static int addAdminWaypointHere(CommandContext<CommandSourceStack> ctx, String name) throws CommandSyntaxException {
        ServerPlayer player = ((CommandSourceStack)ctx.getSource()).getPlayerOrException();
        Vec3 pos = player.position();
        String dimension = player.level().dimension().location().toString();
        WaypointManager.addWaypoint(name, pos.x, pos.y, pos.z, "SYSTEM", 2, dimension);
        ((CommandSourceStack)ctx.getSource()).sendSuccess(() -> Component.literal((String)("S-a adaugat punctul de control admin: " + name)), true);
        return 1;
    }

    private static int addAdminWaypointAtPos(CommandContext<CommandSourceStack> ctx, String name, Vec3 pos) {
        String dimension = ((CommandSourceStack)ctx.getSource()).getLevel().dimension().location().toString();
        WaypointManager.addWaypoint(name, pos.x, pos.y, pos.z, "SYSTEM", 2, dimension);
        ((CommandSourceStack)ctx.getSource()).sendSuccess(() -> Component.literal((String)("S-a adaugat punctul de control admin la coordonatele specificate: " + name)), true);
        return 1;
    }

    private static int deleteWaypoint(CommandContext<CommandSourceStack> ctx, int id) throws CommandSyntaxException {
        ServerPlayer player = ((CommandSourceStack)ctx.getSource()).getPlayerOrException();
        WaypointManager.deleteWaypoint(id, player);
        ((CommandSourceStack)ctx.getSource()).sendSuccess(() -> Component.literal((String)("S-a trimis solicitarea de stergere pentru punctul cu ID: " + id)), true);
        return 1;
    }

    private static int triggerUpload(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ((CommandSourceStack)ctx.getSource()).getPlayerOrException();
        ModNetwork.sendToPlayer(new S2C_RequestUploadMapPacket(), player);
        ((CommandSourceStack)ctx.getSource()).sendSuccess(() -> Component.literal((String)"S-a trimis solicitarea de incarcare a hartii..."), true);
        return 1;
    }

    private static int toggleStreetDebug(CommandContext<CommandSourceStack> ctx, int range) throws CommandSyntaxException {
        ServerPlayer player = ((CommandSourceStack)ctx.getSource()).getPlayerOrException();
        UUID uuid = player.getUUID();
        if (debugPlayers.containsKey(uuid)) {
            debugPlayers.remove(uuid);
            ModNetwork.sendToPlayer(new S2C_ToggleStreetDebugPacket(false), player);
            ((CommandSourceStack)ctx.getSource()).sendSuccess(() -> Component.literal((String)"\u00a7cVisualizare retea GPS dezactivata."), true);
        } else {
            debugPlayers.put(uuid, range);
            ModNetwork.sendToPlayer(new S2C_ToggleStreetDebugPacket(true), player);
            ((CommandSourceStack)ctx.getSource()).sendSuccess(() -> Component.literal((String)("\u00a7aVisualizare retea GPS activata pe o raza de " + range + " blocuri.")), true);
        }
        return 1;
    }

    public static void tickStreetDebug() {
        if (debugPlayers.isEmpty()) {
            return;
        }
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) {
            return;
        }
        debugPlayers.entrySet().removeIf(entry -> server.getPlayerList().getPlayer((UUID)entry.getKey()) == null);
    }

    private static int tpToTop(CommandContext<CommandSourceStack> ctx, int x, int z) throws CommandSyntaxException {
        ServerPlayer player = ((CommandSourceStack)ctx.getSource()).getPlayerOrException();
        ServerLevel level = player.serverLevel();
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
        if (y <= level.getMinBuildHeight()) {
            y = 100;
        }
        player.teleportTo((double)x + 0.5, (double)y + 1.0, (double)z + 0.5);
        return 1;
    }
}
