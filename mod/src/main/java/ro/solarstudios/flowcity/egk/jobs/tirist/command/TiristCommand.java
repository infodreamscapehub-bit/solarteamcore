package ro.solarstudios.flowcity.egk.jobs.tirist.command;

import ro.solarstudios.flowcity.fvehicle.entity.vehicle.ecars.camioane.CamionTransport_1_Entity;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.util.JobBoostHelper;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.EconomyConfig;
import ro.solarstudios.flowcity.egk.jobs.tirist.logic.TiristRouteManager;
import ro.solarstudios.flowcity.egk.jobs.tirist.logic.TiristVehicleManager;
import ro.solarstudios.flowcity.egk.jobs.tirist.network.packet.PacketOpenTiristAdminGui;
import ro.solarstudios.flowcity.egk.jobs.tirist.network.packet.PacketOpenTiristGui;
import ro.solarstudios.flowcity.egk.jobs.tirist.network.packet.PacketOpenTiristLoadGui;
import ro.solarstudios.flowcity.egk.jobs.tirist.network.packet.PacketOpenTiristPayoutGui;

@Mod.EventBusSubscriber(modid="flowcitycore")
public class TiristCommand {
    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher dispatcher = event.getDispatcher();
        dispatcher.register((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal((String)"tirist").then(((LiteralArgumentBuilder)Commands.literal((String)"admin").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).executes(context -> {
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            JobDatabase.loadTiristStations().thenAccept(stations -> JobDatabase.loadTiristDestinations().thenAccept(destinations -> {
                ArrayList<EconomyConfig.TiristLevelConfig> levelConfigs = new ArrayList<EconomyConfig.TiristLevelConfig>();
                for (int l = 1; l <= 10; ++l) {
                    levelConfigs.add(EconomyConfig.getTiristLevelConfig(l));
                }
                ModNetwork.sendToPlayer(new PacketOpenTiristAdminGui((List<JobDatabase.TiristStationData>)stations, (List<JobDatabase.TiristDestinationData>)destinations, EconomyConfig.getTiristMoneyPerDelivery(), EconomyConfig.getTiristXpPerDelivery(), (List<EconomyConfig.TiristLevelConfig>)levelConfigs), player);
            }));
            return 1;
        }))).then(((LiteralArgumentBuilder)Commands.literal((String)"open").then(((RequiredArgumentBuilder)Commands.argument((String)"player", (ArgumentType)EntityArgument.player()).requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).executes(context -> {
            ServerPlayer player = EntityArgument.getPlayer((CommandContext)context, (String)"player");
            JobDatabase.getTiristProgress(player.getUUID()).thenAccept(progress -> ((CommandSourceStack)context.getSource()).getServer().execute(() -> {
                boolean onDuty = TiristRouteManager.isOnDuty(player.getUUID());
                boolean hasTruck = TiristVehicleManager.hasSpawnedTruck(player.getUUID());
                int maxXP = EconomyConfig.getTiristXpRequiredForLevel(progress.level);
                ModNetwork.sendToPlayer(new PacketOpenTiristGui(progress.level, progress.xp, maxXP, progress.unpaidMoney, progress.unpaidXp, progress.deliveredContainers, onDuty, hasTruck, progress.totalMoney, progress.unpaidDelivered), player);
            }));
            return 1;
        }))).executes(context -> {
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            JobDatabase.getTiristProgress(player.getUUID()).thenAccept(progress -> ((CommandSourceStack)context.getSource()).getServer().execute(() -> {
                boolean onDuty = TiristRouteManager.isOnDuty(player.getUUID());
                boolean hasTruck = TiristVehicleManager.hasSpawnedTruck(player.getUUID());
                int maxXP = EconomyConfig.getTiristXpRequiredForLevel(progress.level);
                ModNetwork.sendToPlayer(new PacketOpenTiristGui(progress.level, progress.xp, maxXP, progress.unpaidMoney, progress.unpaidXp, progress.deliveredContainers, onDuty, hasTruck, progress.totalMoney, progress.unpaidDelivered), player);
            }));
            return 1;
        }))).then(((LiteralArgumentBuilder)Commands.literal((String)"payout").then(((RequiredArgumentBuilder)Commands.argument((String)"player", (ArgumentType)EntityArgument.player()).requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).executes(context -> {
            ServerPlayer player = EntityArgument.getPlayer((CommandContext)context, (String)"player");
            JobDatabase.getTiristProgress(player.getUUID()).thenAccept(progress -> ((CommandSourceStack)context.getSource()).getServer().execute(() -> {
                int boost = JobBoostHelper.getBoostPercent(player, "tirist");
                ModNetwork.sendToPlayer(new PacketOpenTiristPayoutGui(progress.unpaidXp, progress.unpaidMoney, progress.unpaidDelivered, boost), player);
            }));
            return 1;
        }))).executes(context -> {
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            JobDatabase.getTiristProgress(player.getUUID()).thenAccept(progress -> ((CommandSourceStack)context.getSource()).getServer().execute(() -> {
                int boost = JobBoostHelper.getBoostPercent(player, "tirist");
                ModNetwork.sendToPlayer(new PacketOpenTiristPayoutGui(progress.unpaidXp, progress.unpaidMoney, progress.unpaidDelivered, boost), player);
            }));
            return 1;
        }))).then(((LiteralArgumentBuilder)Commands.literal((String)"gui_incarcare").then(Commands.argument((String)"player", (ArgumentType)EntityArgument.player()).executes(context -> {
            ServerPlayer player = EntityArgument.getPlayer((CommandContext)context, (String)"player");
            TiristCommand.openGuiIncarcareForPlayer((CommandSourceStack)context.getSource(), player);
            return 1;
        }))).executes(context -> {
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            TiristCommand.openGuiIncarcareForPlayer((CommandSourceStack)context.getSource(), player);
            return 1;
        }))).then(((LiteralArgumentBuilder)Commands.literal((String)"setmoneyperdelivery").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).then(Commands.argument((String)"amount", (ArgumentType)DoubleArgumentType.doubleArg((double)0.0)).executes(context -> {
            double val = DoubleArgumentType.getDouble((CommandContext)context, (String)"amount");
            EconomyConfig.setTiristMoneyPerDelivery(val);
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("Plata Tirist a fost setata la " + val + " Lei per 100 de metri parcursi.")), true);
            return 1;
        })))).then(((LiteralArgumentBuilder)Commands.literal((String)"setxpperdelivery").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).then(Commands.argument((String)"amount", (ArgumentType)IntegerArgumentType.integer((int)0)).executes(context -> {
            int val = IntegerArgumentType.getInteger((CommandContext)context, (String)"amount");
            EconomyConfig.setTiristXpPerDelivery(val);
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("XP-ul Tirist a fost setat la " + val + " XP per 100 de metri parcursi.")), true);
            return 1;
        })))).then(((LiteralArgumentBuilder)Commands.literal((String)"adddestination").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).then(Commands.argument((String)"name", (ArgumentType)StringArgumentType.word()).then(Commands.argument((String)"radius", (ArgumentType)DoubleArgumentType.doubleArg((double)1.0, (double)50.0)).executes(context -> {
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            String name = StringArgumentType.getString((CommandContext)context, (String)"name");
            double radius = DoubleArgumentType.getDouble((CommandContext)context, (String)"radius");
            BlockPos pos = player.blockPosition();
            String world = player.level().dimension().location().toString();
            JobDatabase.TiristDestinationData dest = new JobDatabase.TiristDestinationData(name, world, pos.getX(), pos.getY(), pos.getZ(), radius);
            JobDatabase.saveTiristDestination(dest).thenRun(() -> ((CommandSourceStack)context.getSource()).getServer().execute(() -> {
                ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("Destinatia de descarcare Tirist '" + name + "' a fost creata la coordonatele tale cu raza " + radius + ".")), true);
                TiristRouteManager.reloadFromDatabase();
            }));
            return 1;
        }))))).then(((LiteralArgumentBuilder)Commands.literal((String)"deletedestination").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).then(Commands.argument((String)"name", (ArgumentType)StringArgumentType.word()).suggests((context, builder) -> {
            for (JobDatabase.TiristDestinationData d : TiristRouteManager.getDestinations()) {
                builder.suggest(d.name);
            }
            return builder.buildFuture();
        }).executes(context -> {
            String name = StringArgumentType.getString((CommandContext)context, (String)"name");
            JobDatabase.deleteTiristDestination(name).thenRun(() -> ((CommandSourceStack)context.getSource()).getServer().execute(() -> {
                ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("Destinatia Tirist '" + name + "' a fost stearsa.")), true);
                TiristRouteManager.reloadFromDatabase();
            }));
            return 1;
        })))).then(((LiteralArgumentBuilder)Commands.literal((String)"addstation").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).then(Commands.argument((String)"type", (ArgumentType)StringArgumentType.word()).suggests((context, builder) -> {
            builder.suggest("spawn");
            builder.suggest("despawn");
            builder.suggest("load");
            builder.suggest("warehouse");
            return builder.buildFuture();
        }).then(Commands.argument((String)"name", (ArgumentType)StringArgumentType.word()).executes(context -> {
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            String type = StringArgumentType.getString((CommandContext)context, (String)"type");
            String name = StringArgumentType.getString((CommandContext)context, (String)"name");
            if (!(type.equalsIgnoreCase("spawn") || type.equalsIgnoreCase("despawn") || type.equalsIgnoreCase("load") || type.equalsIgnoreCase("warehouse"))) {
                ((CommandSourceStack)context.getSource()).sendFailure((Component)Component.literal((String)"Tipul de statie Tirist trebuie sa fie: spawn, despawn, load, sau warehouse!"));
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
            JobDatabase.TiristStationData station = new JobDatabase.TiristStationData(name, type.toUpperCase(), world, px, py, pz, yaw %= 360.0f);
            JobDatabase.saveTiristStation(station).thenRun(() -> ((CommandSourceStack)context.getSource()).getServer().execute(() -> {
                ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("Statia Tirist '" + name + "' de tip " + type.toUpperCase() + " a fost creata la coordonatele tale.")), true);
                TiristRouteManager.reloadFromDatabase();
            }));
            return 1;
        }))))).then(((LiteralArgumentBuilder)Commands.literal((String)"deletestation").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).then(Commands.argument((String)"type", (ArgumentType)StringArgumentType.word()).suggests((context, builder) -> {
            builder.suggest("spawn");
            builder.suggest("despawn");
            builder.suggest("load");
            builder.suggest("warehouse");
            return builder.buildFuture();
        }).then(Commands.argument((String)"name", (ArgumentType)StringArgumentType.word()).suggests((context, builder) -> {
            try {
                String type = StringArgumentType.getString((CommandContext)context, (String)"type");
                for (JobDatabase.TiristStationData s : TiristRouteManager.getStations()) {
                    if (!s.type.equalsIgnoreCase(type)) continue;
                    builder.suggest(s.name);
                }
            }
            catch (IllegalArgumentException ignored) {
                for (JobDatabase.TiristStationData s : TiristRouteManager.getStations()) {
                    builder.suggest(s.name);
                }
            }
            return builder.buildFuture();
        }).executes(context -> {
            String name = StringArgumentType.getString((CommandContext)context, (String)"name");
            JobDatabase.deleteTiristStation(name).thenRun(() -> ((CommandSourceStack)context.getSource()).getServer().execute(() -> {
                ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("Statia Tirist '" + name + "' a fost stearsa.")), true);
                TiristRouteManager.reloadFromDatabase();
            }));
            return 1;
        }))))).then(((LiteralArgumentBuilder)Commands.literal((String)"setlevel").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).then(Commands.argument((String)"player", (ArgumentType)EntityArgument.player()).then(Commands.argument((String)"level", (ArgumentType)IntegerArgumentType.integer((int)1, (int)10)).executes(context -> {
            ServerPlayer target = EntityArgument.getPlayer((CommandContext)context, (String)"player");
            int lvl = IntegerArgumentType.getInteger((CommandContext)context, (String)"level");
            JobDatabase.getTiristProgress(target.getUUID()).thenAccept(progress -> ((CommandSourceStack)context.getSource()).getServer().execute(() -> JobDatabase.updateTiristLevelAndXp(target.getUUID(), lvl, progress.xp).thenRun(() -> ((CommandSourceStack)context.getSource()).getServer().execute(() -> ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("Nivelul de Tirist pentru " + target.getName().getString() + " a fost setat la " + lvl + ".")), true)))));
            return 1;
        })))));
    }

    private static void openGuiIncarcareForPlayer(CommandSourceStack source, ServerPlayer player) {
        JobDatabase.TiristStationData detectedStation = null;
        CamionTransport_1_Entity playerTruck = (CamionTransport_1_Entity)TiristVehicleManager.getSpawnedTruck(player);
        if (playerTruck != null) {
            for (JobDatabase.TiristStationData s : TiristRouteManager.getStations()) {
                if (!s.type.equalsIgnoreCase("LOAD") || !s.world.equals(playerTruck.level().dimension().location().toString())) continue;
                double dx = playerTruck.getX() - s.x;
                double dy = playerTruck.getY() - s.y;
                double dz = playerTruck.getZ() - s.z;
                if (!(dx * dx + dz * dz <= 100.0) || !(Math.abs(dy) <= 4.0)) continue;
                detectedStation = s;
                break;
            }
        }
        boolean hasTruck = detectedStation != null && playerTruck != null;
        int truckEntityId = hasTruck ? playerTruck.getId() : -1;
        String stationName = "";
        if (detectedStation != null) {
            stationName = detectedStation.name;
        } else {
            double minDistSq = Double.MAX_VALUE;
            JobDatabase.TiristStationData nearestStation = null;
            String playerWorld = player.level().dimension().location().toString();
            for (JobDatabase.TiristStationData s : TiristRouteManager.getStations()) {
                double dz;
                double dy;
                double dx;
                double dSq;
                if (!s.type.equalsIgnoreCase("LOAD") || !s.world.equals(playerWorld) || !((dSq = (dx = player.getX() - s.x) * dx + (dy = player.getY() - s.y) * dy + (dz = player.getZ() - s.z) * dz) < minDistSq)) continue;
                minDistSq = dSq;
                nearestStation = s;
            }
            stationName = nearestStation != null ? nearestStation.name : "Nesituata";
        }
        ModNetwork.sendToPlayer(new PacketOpenTiristLoadGui(stationName, hasTruck, truckEntityId), player);
    }
}
