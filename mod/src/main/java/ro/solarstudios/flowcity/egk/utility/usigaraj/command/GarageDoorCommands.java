package ro.solarstudios.flowcity.egk.utility.usigaraj.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import ro.solarstudios.flowcity.maps.util.PermissionHelper;
import ro.solarstudios.flowcity.egk.net.EgkNet;
import ro.solarstudios.flowcity.egk.net.PacketShowNotification;
import ro.solarstudios.flowcity.egk.utility.usigaraj.data.GarageDoorManager;
import ro.solarstudios.flowcity.egk.utility.usigaraj.data.GarageDoorSaveData;

public class GarageDoorCommands {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal((String)"usigaraj").requires(source -> {
            try {
                return source.hasPermission(2) || PermissionHelper.hasRawPermission(source.getPlayerOrException(), "eutility.usigaraj.admin");
            }
            catch (Exception e) {
                return source.hasPermission(2);
            }
        })).then(Commands.literal((String)"pos1").executes(ctx -> {
            ServerPlayer player = ((CommandSourceStack)ctx.getSource()).getPlayerOrException();
            BlockPos pos = GarageDoorCommands.getTargetBlock(player);
            if (pos != null) {
                GarageDoorManager.setPos1(player.getUUID(), pos, player);
            } else {
                EgkNet.sendToPlayer(new PacketShowNotification("\u00a7cTrebuie sa te uiti la un bloc!", true), player);
            }
            return 1;
        }))).then(Commands.literal((String)"pos2").executes(ctx -> {
            ServerPlayer player = ((CommandSourceStack)ctx.getSource()).getPlayerOrException();
            BlockPos pos = GarageDoorCommands.getTargetBlock(player);
            if (pos != null) {
                GarageDoorManager.setPos2(player.getUUID(), pos, player);
            } else {
                EgkNet.sendToPlayer(new PacketShowNotification("\u00a7cTrebuie sa te uiti la un bloc!", true), player);
            }
            return 1;
        }))).then(Commands.literal((String)"create").then(Commands.argument((String)"id", (ArgumentType)StringArgumentType.string()).executes(ctx -> {
            ServerPlayer player = ((CommandSourceStack)ctx.getSource()).getPlayerOrException();
            String id = StringArgumentType.getString((CommandContext)ctx, (String)"id");
            GarageDoorManager.createDoor(id, player);
            return 1;
        })))).then(Commands.literal((String)"remove").then(Commands.argument((String)"id", (ArgumentType)StringArgumentType.string()).executes(ctx -> {
            ServerPlayer player = ((CommandSourceStack)ctx.getSource()).getPlayerOrException();
            String id = StringArgumentType.getString((CommandContext)ctx, (String)"id");
            GarageDoorManager.removeDoor(id, player);
            return 1;
        })))).then(((LiteralArgumentBuilder)Commands.literal((String)"cooldown").requires(s -> s.hasPermission(2))).then(Commands.argument((String)"secunde", (ArgumentType)IntegerArgumentType.integer((int)0, (int)3600)).executes(ctx -> {
            ServerPlayer player = ((CommandSourceStack)ctx.getSource()).getPlayerOrException();
            int sec = IntegerArgumentType.getInteger((CommandContext)ctx, (String)"secunde");
            GarageDoorSaveData data = GarageDoorSaveData.get(player.serverLevel());
            data.setCooldownSeconds(sec);
            EgkNet.sendToPlayer(new PacketShowNotification("\u00a7aCooldown global: " + sec + "s", false), player);
            return 1;
        }))));
    }

    private static BlockPos getTargetBlock(ServerPlayer player) {
        HitResult hit = player.pick(20.0, 0.0f, false);
        if (hit.getType() == HitResult.Type.BLOCK) {
            return ((BlockHitResult)hit).getBlockPos();
        }
        return null;
    }
}
