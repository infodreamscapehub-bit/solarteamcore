package ro.solarstudios.flowcity.egk.jobs.gunoier.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.util.JobBoostHelper;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.EconomyConfig;
import ro.solarstudios.flowcity.egk.jobs.gunoier.logic.GunoierAdminMenuService;
import ro.solarstudios.flowcity.egk.jobs.gunoier.logic.GunoierRouteManager;
import ro.solarstudios.flowcity.egk.jobs.gunoier.logic.GunoierVehicleManager;
import ro.solarstudios.flowcity.egk.jobs.gunoier.network.packet.PacketOpenGunoierGui;
import ro.solarstudios.flowcity.egk.jobs.gunoier.network.packet.PacketOpenGunoierPayoutGui;

@Mod.EventBusSubscriber(modid="flowcitycore")
public class GunoierCommand {
    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher dispatcher = event.getDispatcher();
        dispatcher.register((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal((String)"gunoier").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).then(((LiteralArgumentBuilder)Commands.literal((String)"admin").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).executes(context -> {
            GunoierAdminMenuService.openFor(((CommandSourceStack)context.getSource()).getPlayerOrException());
            return 1;
        }))).then(((LiteralArgumentBuilder)Commands.literal((String)"open").then(((RequiredArgumentBuilder)Commands.argument((String)"player", (ArgumentType)EntityArgument.player()).requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).executes(context -> {
            ServerPlayer player = EntityArgument.getPlayer((CommandContext)context, (String)"player");
            JobDatabase.getGunoierProgress(player.getUUID()).thenAccept(progress -> ((CommandSourceStack)context.getSource()).getServer().execute(() -> {
                boolean onDuty = GunoierRouteManager.isOnDuty(player.getUUID());
                boolean hasVehicle = GunoierVehicleManager.hasSpawnedVehicle(player.getUUID());
                int maxXP = EconomyConfig.getGunoierXpRequiredForLevel(progress.level);
                ModNetwork.sendToPlayer(new PacketOpenGunoierGui(progress.level, progress.xp, maxXP, progress.unpaidMoney, progress.unpaidXp, progress.deliveredBags, onDuty, hasVehicle, progress.totalMoney, progress.unpaidDelivered, progress.unpaidNightDelivered), player);
            }));
            return 1;
        }))).executes(context -> {
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            JobDatabase.getGunoierProgress(player.getUUID()).thenAccept(progress -> ((CommandSourceStack)context.getSource()).getServer().execute(() -> {
                boolean onDuty = GunoierRouteManager.isOnDuty(player.getUUID());
                boolean hasVehicle = GunoierVehicleManager.hasSpawnedVehicle(player.getUUID());
                int maxXP = EconomyConfig.getGunoierXpRequiredForLevel(progress.level);
                ModNetwork.sendToPlayer(new PacketOpenGunoierGui(progress.level, progress.xp, maxXP, progress.unpaidMoney, progress.unpaidXp, progress.deliveredBags, onDuty, hasVehicle, progress.totalMoney, progress.unpaidDelivered, progress.unpaidNightDelivered), player);
            }));
            return 1;
        }))).then(((LiteralArgumentBuilder)Commands.literal((String)"payout").then(((RequiredArgumentBuilder)Commands.argument((String)"player", (ArgumentType)EntityArgument.player()).requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).executes(context -> {
            ServerPlayer player = EntityArgument.getPlayer((CommandContext)context, (String)"player");
            JobDatabase.getGunoierProgress(player.getUUID()).thenAccept(progress -> ((CommandSourceStack)context.getSource()).getServer().execute(() -> {
                int boost = JobBoostHelper.getBoostPercent(player, "gunoier");
                ModNetwork.sendToPlayer(new PacketOpenGunoierPayoutGui(progress.unpaidXp, progress.unpaidMoney, progress.unpaidDelivered, progress.unpaidNightDelivered, boost), player);
            }));
            return 1;
        }))).executes(context -> {
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            JobDatabase.getGunoierProgress(player.getUUID()).thenAccept(progress -> ((CommandSourceStack)context.getSource()).getServer().execute(() -> {
                int boost = JobBoostHelper.getBoostPercent(player, "gunoier");
                ModNetwork.sendToPlayer(new PacketOpenGunoierPayoutGui(progress.unpaidXp, progress.unpaidMoney, progress.unpaidDelivered, progress.unpaidNightDelivered, boost), player);
            }));
            return 1;
        }))).then(((LiteralArgumentBuilder)Commands.literal((String)"setmoneyperdelivery").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).then(Commands.argument((String)"amount", (ArgumentType)DoubleArgumentType.doubleArg((double)0.0)).executes(context -> {
            double val = DoubleArgumentType.getDouble((CommandContext)context, (String)"amount");
            EconomyConfig.setGunoierMoneyPerDelivery(val);
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("Plata Gunoier a fost setata la " + val + " Lei per sac.")), true);
            return 1;
        })))).then(((LiteralArgumentBuilder)Commands.literal((String)"setxpperdelivery").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).then(Commands.argument((String)"amount", (ArgumentType)IntegerArgumentType.integer((int)0)).executes(context -> {
            int val = IntegerArgumentType.getInteger((CommandContext)context, (String)"amount");
            EconomyConfig.setGunoierXpPerDelivery(val);
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("XP-ul Gunoier a fost setat la " + val + " XP per sac.")), true);
            return 1;
        })))).then(((LiteralArgumentBuilder)Commands.literal((String)"adddestination").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).then(Commands.argument((String)"name", (ArgumentType)StringArgumentType.word()).then(Commands.argument((String)"radius", (ArgumentType)DoubleArgumentType.doubleArg((double)1.0, (double)50.0)).executes(context -> {
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            String name = StringArgumentType.getString((CommandContext)context, (String)"name");
            double radius = DoubleArgumentType.getDouble((CommandContext)context, (String)"radius");
            HitResult hit = player.pick(5.0, 0.0f, false);
            if (hit.getType() == HitResult.Type.BLOCK) {
                BlockPos pos = ((BlockHitResult)hit).getBlockPos();
                String world = player.level().dimension().location().toString();
                JobDatabase.GunoierDestinationData dest = new JobDatabase.GunoierDestinationData(name, world, pos.getX(), pos.getY(), pos.getZ(), radius);
                JobDatabase.saveGunoierDestination(dest).thenRun(() -> ((CommandSourceStack)context.getSource()).getServer().execute(() -> {
                    ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("Destinatia Gunoier '" + name + "' a fost creata la coordonatele blocului vizat cu raza " + radius + ".")), true);
                    GunoierRouteManager.reloadFromDatabase();
                }));
            } else {
                ((CommandSourceStack)context.getSource()).sendFailure((Component)Component.literal((String)"Trebuie sa te uiti la un bloc (ghena) pentru a-l inregistra!"));
            }
            return 1;
        }))))).then(((LiteralArgumentBuilder)Commands.literal((String)"deletedestination").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).then(Commands.argument((String)"name", (ArgumentType)StringArgumentType.word()).suggests((context, builder) -> {
            for (JobDatabase.GunoierDestinationData d : GunoierRouteManager.getDestinations()) {
                builder.suggest(d.name);
            }
            return builder.buildFuture();
        }).executes(context -> {
            String name = StringArgumentType.getString((CommandContext)context, (String)"name");
            JobDatabase.deleteGunoierDestination(name).thenRun(() -> ((CommandSourceStack)context.getSource()).getServer().execute(() -> {
                ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("Destinatia Gunoier '" + name + "' a fost stearsa.")), true);
                GunoierRouteManager.reloadFromDatabase();
            }));
            return 1;
        })))).then(((LiteralArgumentBuilder)Commands.literal((String)"addstation").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).then(Commands.argument((String)"type", (ArgumentType)StringArgumentType.word()).suggests((context, builder) -> {
            builder.suggest("spawn");
            builder.suggest("despawn");
            builder.suggest("dumpsite");
            return builder.buildFuture();
        }).then(Commands.argument((String)"name", (ArgumentType)StringArgumentType.word()).executes(context -> {
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            String type = StringArgumentType.getString((CommandContext)context, (String)"type");
            String name = StringArgumentType.getString((CommandContext)context, (String)"name");
            if (!(type.equalsIgnoreCase("spawn") || type.equalsIgnoreCase("despawn") || type.equalsIgnoreCase("dumpsite"))) {
                ((CommandSourceStack)context.getSource()).sendFailure((Component)Component.literal((String)"Tipul de statie Gunoier trebuie sa fie: spawn, despawn sau dumpsite!"));
                return 0;
            }
            BlockPos blockPos = player.blockPosition();
            double px = (double)blockPos.getX() + 0.5;
            double py = player.getY();
            double pz = (double)blockPos.getZ() + 0.5;
            String world = player.level().dimension().location().toString();
            float rawYaw = player.getYRot();
            float normalizedYaw = (rawYaw % 360.0f + 360.0f) % 360.0f;
            float yaw = (float)Math.round(normalizedYaw / 90.0f) * 90.0f;
            JobDatabase.GunoierStationData station = new JobDatabase.GunoierStationData(name, type.toUpperCase(), world, px, py, pz, yaw %= 360.0f);
            JobDatabase.saveGunoierStation(station).thenRun(() -> ((CommandSourceStack)context.getSource()).getServer().execute(() -> {
                ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("Statia Gunoier '" + name + "' de tip " + type.toUpperCase() + " a fost creata la coordonatele tale.")), true);
                GunoierRouteManager.reloadFromDatabase();
            }));
            return 1;
        }))))).then(((LiteralArgumentBuilder)Commands.literal((String)"deletestation").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).then(Commands.argument((String)"type", (ArgumentType)StringArgumentType.word()).suggests((context, builder) -> {
            builder.suggest("spawn");
            builder.suggest("despawn");
            builder.suggest("dumpsite");
            return builder.buildFuture();
        }).then(Commands.argument((String)"name", (ArgumentType)StringArgumentType.word()).suggests((context, builder) -> {
            try {
                String type = StringArgumentType.getString((CommandContext)context, (String)"type");
                for (JobDatabase.GunoierStationData s : GunoierRouteManager.getStations()) {
                    if (!s.type.equalsIgnoreCase(type)) continue;
                    builder.suggest(s.name);
                }
            }
            catch (IllegalArgumentException ignored) {
                for (JobDatabase.GunoierStationData s : GunoierRouteManager.getStations()) {
                    builder.suggest(s.name);
                }
            }
            return builder.buildFuture();
        }).executes(context -> {
            String name = StringArgumentType.getString((CommandContext)context, (String)"name");
            JobDatabase.deleteGunoierStation(name).thenRun(() -> ((CommandSourceStack)context.getSource()).getServer().execute(() -> {
                ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("Statia Gunoier '" + name + "' a fost stearsa.")), true);
                GunoierRouteManager.reloadFromDatabase();
            }));
            return 1;
        }))))).then(((LiteralArgumentBuilder)Commands.literal((String)"setlevel").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).then(Commands.argument((String)"player", (ArgumentType)EntityArgument.player()).then(Commands.argument((String)"level", (ArgumentType)IntegerArgumentType.integer((int)1, (int)100)).executes(context -> {
            ServerPlayer target = EntityArgument.getPlayer((CommandContext)context, (String)"player");
            int lvl = IntegerArgumentType.getInteger((CommandContext)context, (String)"level");
            JobDatabase.getGunoierProgress(target.getUUID()).thenAccept(progress -> ((CommandSourceStack)context.getSource()).getServer().execute(() -> JobDatabase.updateGunoierLevelAndXp(target.getUUID(), lvl, progress.xp).thenRun(() -> ((CommandSourceStack)context.getSource()).getServer().execute(() -> ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("Nivelul de Gunoier pentru " + target.getName().getString() + " a fost setat la " + lvl + ".")), true)))));
            return 1;
        })))));
    }
}
