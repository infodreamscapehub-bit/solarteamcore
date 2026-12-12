package ro.solarstudios.flowcity.egk.jobs.electrician.command;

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
import ro.solarstudios.flowcity.egk.jobs.electrician.logic.ElectricianAdminMenuService;
import ro.solarstudios.flowcity.egk.jobs.electrician.logic.ElectricianRouteManager;
import ro.solarstudios.flowcity.egk.jobs.electrician.logic.ElectricianVehicleManager;
import ro.solarstudios.flowcity.egk.jobs.electrician.network.packet.PacketOpenElectricianGui;
import ro.solarstudios.flowcity.egk.jobs.electrician.network.packet.PacketOpenElectricianPayoutGui;
import ro.solarstudios.flowcity.egk.jobs.electrician.network.packet.PacketOpenMinigame;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.EconomyConfig;

@Mod.EventBusSubscriber(modid="flowcitycore")
public class ElectricianCommand {
    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher dispatcher = event.getDispatcher();
        dispatcher.register((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal((String)"electrician").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).then(Commands.literal((String)"admin").executes(context -> {
            ElectricianAdminMenuService.openFor(((CommandSourceStack)context.getSource()).getPlayerOrException());
            return 1;
        }))).then(((LiteralArgumentBuilder)Commands.literal((String)"open").then(((RequiredArgumentBuilder)Commands.argument((String)"player", (ArgumentType)EntityArgument.player()).requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).executes(context -> {
            ServerPlayer player = EntityArgument.getPlayer((CommandContext)context, (String)"player");
            JobDatabase.getElectricianProgress(player.getUUID()).thenAccept(progress -> ((CommandSourceStack)context.getSource()).getServer().execute(() -> {
                boolean onDuty = ElectricianRouteManager.isOnDuty(player.getUUID());
                boolean hasVehicle = ElectricianVehicleManager.hasSpawnedVehicle(player.getUUID());
                int maxXP = EconomyConfig.getElectricianLevelConfig((int)progress.level).xpRequired;
                ModNetwork.sendToPlayer(new PacketOpenElectricianGui(progress.level, progress.xp, maxXP, progress.unpaidMoney, progress.unpaidXp, progress.deliveredJobs, onDuty, hasVehicle, progress.totalMoney, progress.unpaidDelivered), player);
            }));
            return 1;
        }))).executes(context -> {
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            JobDatabase.getElectricianProgress(player.getUUID()).thenAccept(progress -> ((CommandSourceStack)context.getSource()).getServer().execute(() -> {
                boolean onDuty = ElectricianRouteManager.isOnDuty(player.getUUID());
                boolean hasVehicle = ElectricianVehicleManager.hasSpawnedVehicle(player.getUUID());
                int maxXP = EconomyConfig.getElectricianLevelConfig((int)progress.level).xpRequired;
                ModNetwork.sendToPlayer(new PacketOpenElectricianGui(progress.level, progress.xp, maxXP, progress.unpaidMoney, progress.unpaidXp, progress.deliveredJobs, onDuty, hasVehicle, progress.totalMoney, progress.unpaidDelivered), player);
            }));
            return 1;
        }))).then(((LiteralArgumentBuilder)Commands.literal((String)"payout").then(((RequiredArgumentBuilder)Commands.argument((String)"player", (ArgumentType)EntityArgument.player()).requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).executes(context -> {
            ServerPlayer player = EntityArgument.getPlayer((CommandContext)context, (String)"player");
            JobDatabase.getElectricianProgress(player.getUUID()).thenAccept(progress -> ((CommandSourceStack)context.getSource()).getServer().execute(() -> {
                int boost = JobBoostHelper.getBoostPercent(player, "electrician");
                ModNetwork.sendToPlayer(new PacketOpenElectricianPayoutGui(progress.unpaidXp, progress.unpaidMoney, progress.unpaidDelivered, boost), player);
            }));
            return 1;
        }))).executes(context -> {
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            JobDatabase.getElectricianProgress(player.getUUID()).thenAccept(progress -> ((CommandSourceStack)context.getSource()).getServer().execute(() -> {
                int boost = JobBoostHelper.getBoostPercent(player, "electrician");
                ModNetwork.sendToPlayer(new PacketOpenElectricianPayoutGui(progress.unpaidXp, progress.unpaidMoney, progress.unpaidDelivered, boost), player);
            }));
            return 1;
        }))).then(((LiteralArgumentBuilder)Commands.literal((String)"setmoneyperdelivery").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).then(Commands.argument((String)"amount", (ArgumentType)DoubleArgumentType.doubleArg((double)0.0)).executes(context -> {
            double val = DoubleArgumentType.getDouble((CommandContext)context, (String)"amount");
            EconomyConfig.setElectricianMoneyPerDelivery(val);
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("Plata Electrician a fost setata la " + val + " Lei per minigame.")), true);
            return 1;
        })))).then(((LiteralArgumentBuilder)Commands.literal((String)"setxpperdelivery").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).then(Commands.argument((String)"amount", (ArgumentType)IntegerArgumentType.integer((int)0)).executes(context -> {
            int val = IntegerArgumentType.getInteger((CommandContext)context, (String)"amount");
            EconomyConfig.setElectricianXpPerDelivery(val);
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("XP-ul Electrician a fost setat la " + val + " XP per minigame.")), true);
            return 1;
        })))).then(((LiteralArgumentBuilder)Commands.literal((String)"adddestination").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).then(Commands.argument((String)"name", (ArgumentType)StringArgumentType.word()).then(Commands.argument((String)"radius", (ArgumentType)DoubleArgumentType.doubleArg((double)1.0, (double)50.0)).executes(context -> {
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            String name = StringArgumentType.getString((CommandContext)context, (String)"name");
            double radius = DoubleArgumentType.getDouble((CommandContext)context, (String)"radius");
            HitResult hit = player.pick(20.0, 1.0f, false);
            BlockPos pos = hit.getType() == HitResult.Type.BLOCK ? ((BlockHitResult)hit).getBlockPos() : player.blockPosition();
            String world = player.level().dimension().location().toString();
            JobDatabase.ElectricianDestinationData dest = new JobDatabase.ElectricianDestinationData(name, world, pos.getX(), pos.getY(), pos.getZ(), radius);
            JobDatabase.saveElectricianDestination(dest).thenRun(() -> ((CommandSourceStack)context.getSource()).getServer().execute(() -> {
                ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("Locatia de lucru Electrician '" + name + "' a fost creata cu raza " + radius + ".")), true);
                ElectricianRouteManager.reloadFromDatabase();
            }));
            return 1;
        }))))).then(((LiteralArgumentBuilder)Commands.literal((String)"deletedestination").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).then(Commands.argument((String)"name", (ArgumentType)StringArgumentType.word()).suggests((context, builder) -> {
            for (JobDatabase.ElectricianDestinationData d : ElectricianRouteManager.getDestinations()) {
                builder.suggest(d.name);
            }
            return builder.buildFuture();
        }).executes(context -> {
            String name = StringArgumentType.getString((CommandContext)context, (String)"name");
            JobDatabase.deleteElectricianDestination(name).thenRun(() -> ((CommandSourceStack)context.getSource()).getServer().execute(() -> {
                ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("Locatia Electrician '" + name + "' a fost stearsa.")), true);
                ElectricianRouteManager.reloadFromDatabase();
            }));
            return 1;
        })))).then(((LiteralArgumentBuilder)Commands.literal((String)"addstation").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).then(Commands.argument((String)"type", (ArgumentType)StringArgumentType.word()).suggests((context, builder) -> {
            builder.suggest("spawn");
            builder.suggest("despawn");
            builder.suggest("hq");
            return builder.buildFuture();
        }).then(Commands.argument((String)"name", (ArgumentType)StringArgumentType.word()).executes(context -> {
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            String type = StringArgumentType.getString((CommandContext)context, (String)"type");
            String name = StringArgumentType.getString((CommandContext)context, (String)"name");
            if (!(type.equalsIgnoreCase("spawn") || type.equalsIgnoreCase("despawn") || type.equalsIgnoreCase("hq"))) {
                ((CommandSourceStack)context.getSource()).sendFailure((Component)Component.literal((String)"Tipul de statie Electrician trebuie sa fie: spawn, despawn, sau hq!"));
                return 0;
            }
            BlockPos blockPos = player.blockPosition();
            double px = (double)blockPos.getX() + 0.5;
            double py = player.getY();
            double pz = (double)blockPos.getZ() + 0.5;
            String world = player.level().dimension().location().toString();
            float rawYaw = player.getYRot();
            float normalizedYaw = (rawYaw % 360.0f + 360.0f) % 360.0f;
            float yaw = (float)Math.round(normalizedYaw / 90.0f) * 90.0f % 360.0f;
            JobDatabase.ElectricianStationData station = new JobDatabase.ElectricianStationData(name, type.toUpperCase(), world, px, py, pz, yaw);
            JobDatabase.saveElectricianStation(station).thenRun(() -> ((CommandSourceStack)context.getSource()).getServer().execute(() -> {
                ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("Statia Electrician '" + name + "' de tip " + type.toUpperCase() + " a fost creata.")), true);
                ElectricianRouteManager.reloadFromDatabase();
            }));
            return 1;
        }))))).then(((LiteralArgumentBuilder)Commands.literal((String)"deletestation").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).then(Commands.argument((String)"type", (ArgumentType)StringArgumentType.word()).suggests((context, builder) -> {
            builder.suggest("spawn");
            builder.suggest("despawn");
            builder.suggest("hq");
            return builder.buildFuture();
        }).then(Commands.argument((String)"name", (ArgumentType)StringArgumentType.word()).suggests((context, builder) -> {
            try {
                String type = StringArgumentType.getString((CommandContext)context, (String)"type");
                for (JobDatabase.ElectricianStationData s : ElectricianRouteManager.getStations()) {
                    if (!s.type.equalsIgnoreCase(type)) continue;
                    builder.suggest(s.name);
                }
            }
            catch (IllegalArgumentException ignored) {
                for (JobDatabase.ElectricianStationData s : ElectricianRouteManager.getStations()) {
                    builder.suggest(s.name);
                }
            }
            return builder.buildFuture();
        }).executes(context -> {
            String name = StringArgumentType.getString((CommandContext)context, (String)"name");
            JobDatabase.deleteElectricianStation(name).thenRun(() -> ((CommandSourceStack)context.getSource()).getServer().execute(() -> {
                ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("Statia Electrician '" + name + "' a fost stearsa.")), true);
                ElectricianRouteManager.reloadFromDatabase();
            }));
            return 1;
        }))))).then(((LiteralArgumentBuilder)Commands.literal((String)"setlevel").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).then(Commands.argument((String)"player", (ArgumentType)EntityArgument.player()).then(Commands.argument((String)"level", (ArgumentType)IntegerArgumentType.integer((int)1, (int)100)).executes(context -> {
            ServerPlayer player = EntityArgument.getPlayer((CommandContext)context, (String)"player");
            int newLevel = IntegerArgumentType.getInteger((CommandContext)context, (String)"level");
            JobDatabase.getElectricianProgress(player.getUUID()).thenAccept(progress -> JobDatabase.saveElectricianProgress(player.getUUID(), newLevel, progress.xp, progress.deliveredJobs, progress.unpaidMoney, progress.unpaidXp, progress.totalMoney, progress.unpaidDelivered).thenRun(() -> ((CommandSourceStack)context.getSource()).getServer().execute(() -> {
                ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("Nivelul electricianului " + player.getName().getString() + " a fost setat la " + newLevel + ".")), true);
                ElectricianRouteManager.syncElectricianData(player);
            })));
            return 1;
        }))))).then(((LiteralArgumentBuilder)Commands.literal((String)"testgui").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).then(Commands.argument((String)"gui", (ArgumentType)StringArgumentType.word()).suggests((context, builder) -> {
            builder.suggest("wires");
            builder.suggest("cpu");
            builder.suggest("screen");
            builder.suggest("potentiometer");
            builder.suggest("insulator");
            builder.suggest("winding");
            builder.suggest("balancer");
            builder.suggest("rotor");
            builder.suggest("gates");
            builder.suggest("grid");
            builder.suggest("trunk");
            builder.suggest("payout");
            builder.suggest("tablet");
            builder.suggest("main");
            return builder.buildFuture();
        }).executes(context -> {
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            String gui = StringArgumentType.getString((CommandContext)context, (String)"gui");
            ModNetwork.sendToPlayer(new PacketOpenMinigame(gui.toLowerCase()), player);
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("Se deschide GUI-ul: " + gui)), true);
            return 1;
        }))));
    }
}
