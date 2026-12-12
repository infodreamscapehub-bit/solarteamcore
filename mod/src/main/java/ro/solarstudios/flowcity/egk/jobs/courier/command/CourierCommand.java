package ro.solarstudios.flowcity.egk.jobs.courier.command;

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
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.util.JobBoostHelper;
import ro.solarstudios.flowcity.egk.jobs.courier.logic.CourierRouteManager;
import ro.solarstudios.flowcity.egk.jobs.courier.logic.CourierVehicleManager;
import ro.solarstudios.flowcity.egk.jobs.courier.network.packet.PacketOpenCourierAdminGui;
import ro.solarstudios.flowcity.egk.jobs.courier.network.packet.PacketOpenCourierGui;
import ro.solarstudios.flowcity.egk.jobs.courier.network.packet.PacketOpenCourierPayoutGui;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.EconomyConfig;

@Mod.EventBusSubscriber(modid="flowcitycore")
public class CourierCommand {
    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher dispatcher = event.getDispatcher();
        dispatcher.register((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal((String)"courier").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).then(((LiteralArgumentBuilder)Commands.literal((String)"admin").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).executes(context -> {
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            JobDatabase.loadCourierStations().thenAccept(stations -> JobDatabase.loadCourierChests().thenAccept(chests -> JobDatabase.loadCourierDestinations().thenAccept(destinations -> {
                ArrayList<EconomyConfig.CourierLevelConfig> levelConfigs = new ArrayList<EconomyConfig.CourierLevelConfig>();
                for (int l = 1; l <= 10; ++l) {
                    levelConfigs.add(EconomyConfig.getCourierLevelConfig(l));
                }
                ModNetwork.sendToPlayer(new PacketOpenCourierAdminGui((List<JobDatabase.CourierStationData>)stations, (List<JobDatabase.CourierChestData>)chests, (List<JobDatabase.CourierDestinationData>)destinations, EconomyConfig.getCourierMoneyPerDelivery(), EconomyConfig.getCourierXpPerDelivery(), (List<EconomyConfig.CourierLevelConfig>)levelConfigs), player);
            })));
            return 1;
        }))).then(((LiteralArgumentBuilder)Commands.literal((String)"open").then(((RequiredArgumentBuilder)Commands.argument((String)"player", (ArgumentType)EntityArgument.player()).requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).executes(context -> {
            ServerPlayer player = EntityArgument.getPlayer((CommandContext)context, (String)"player");
            JobDatabase.getCourierProgress(player.getUUID()).thenAccept(progress -> ((CommandSourceStack)context.getSource()).getServer().execute(() -> {
                boolean onDuty = CourierRouteManager.isOnDuty(player.getUUID());
                boolean hasVan = CourierVehicleManager.hasSpawnedVan(player.getUUID());
                int maxXP = EconomyConfig.getCourierXpRequiredForLevel(progress.level);
                ModNetwork.sendToPlayer(new PacketOpenCourierGui(progress.level, progress.xp, maxXP, progress.unpaidMoney, progress.unpaidXp, progress.deliveredPackages, onDuty, hasVan, progress.totalMoney, progress.unpaidDelivered), player);
            }));
            return 1;
        }))).executes(context -> {
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            JobDatabase.getCourierProgress(player.getUUID()).thenAccept(progress -> ((CommandSourceStack)context.getSource()).getServer().execute(() -> {
                boolean onDuty = CourierRouteManager.isOnDuty(player.getUUID());
                boolean hasVan = CourierVehicleManager.hasSpawnedVan(player.getUUID());
                int maxXP = EconomyConfig.getCourierXpRequiredForLevel(progress.level);
                ModNetwork.sendToPlayer(new PacketOpenCourierGui(progress.level, progress.xp, maxXP, progress.unpaidMoney, progress.unpaidXp, progress.deliveredPackages, onDuty, hasVan, progress.totalMoney, progress.unpaidDelivered), player);
            }));
            return 1;
        }))).then(((LiteralArgumentBuilder)Commands.literal((String)"payout").then(((RequiredArgumentBuilder)Commands.argument((String)"player", (ArgumentType)EntityArgument.player()).requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).executes(context -> {
            ServerPlayer player = EntityArgument.getPlayer((CommandContext)context, (String)"player");
            JobDatabase.getCourierProgress(player.getUUID()).thenAccept(progress -> ((CommandSourceStack)context.getSource()).getServer().execute(() -> {
                int boost = JobBoostHelper.getBoostPercent(player, "courier");
                ModNetwork.sendToPlayer(new PacketOpenCourierPayoutGui(progress.unpaidXp, progress.unpaidMoney, progress.unpaidDelivered, boost), player);
            }));
            return 1;
        }))).executes(context -> {
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            JobDatabase.getCourierProgress(player.getUUID()).thenAccept(progress -> ((CommandSourceStack)context.getSource()).getServer().execute(() -> {
                int boost = JobBoostHelper.getBoostPercent(player, "courier");
                ModNetwork.sendToPlayer(new PacketOpenCourierPayoutGui(progress.unpaidXp, progress.unpaidMoney, progress.unpaidDelivered, boost), player);
            }));
            return 1;
        }))).then(((LiteralArgumentBuilder)Commands.literal((String)"setmoneyperdelivery").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).then(Commands.argument((String)"amount", (ArgumentType)DoubleArgumentType.doubleArg((double)0.0)).executes(context -> {
            double val = DoubleArgumentType.getDouble((CommandContext)context, (String)"amount");
            EconomyConfig.setCourierMoneyPerDelivery(val);
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("Plata per colet livrat a fost setata la " + val + " Lei.")), true);
            return 1;
        })))).then(((LiteralArgumentBuilder)Commands.literal((String)"setxpperdelivery").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).then(Commands.argument((String)"amount", (ArgumentType)IntegerArgumentType.integer((int)0)).executes(context -> {
            int val = IntegerArgumentType.getInteger((CommandContext)context, (String)"amount");
            EconomyConfig.setCourierXpPerDelivery(val);
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("XP per colet livrat a fost setat la " + val + " XP.")), true);
            return 1;
        })))).then(((LiteralArgumentBuilder)Commands.literal((String)"adddestination").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).then(Commands.argument((String)"name", (ArgumentType)StringArgumentType.word()).executes(context -> {
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            String name = StringArgumentType.getString((CommandContext)context, (String)"name");
            double radius = 8.0;
            BlockPos pos = player.blockPosition();
            String world = player.level().dimension().location().toString();
            JobDatabase.CourierDestinationData dest = new JobDatabase.CourierDestinationData(name, world, pos.getX(), pos.getY(), pos.getZ(), radius);
            JobDatabase.saveCourierDestination(dest).thenRun(() -> ((CommandSourceStack)context.getSource()).getServer().execute(() -> {
                ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("Destinatia de livrare '" + name + "' a fost creata la coordonatele tale.")), true);
                CourierRouteManager.reloadFromDatabase();
            }));
            return 1;
        })))).then(((LiteralArgumentBuilder)Commands.literal((String)"deletedestination").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).then(Commands.argument((String)"name", (ArgumentType)StringArgumentType.word()).suggests((context, builder) -> {
            for (JobDatabase.CourierDestinationData d : CourierRouteManager.getDestinations()) {
                builder.suggest(d.name);
            }
            return builder.buildFuture();
        }).executes(context -> {
            String name = StringArgumentType.getString((CommandContext)context, (String)"name");
            JobDatabase.deleteCourierDestination(name).thenRun(() -> ((CommandSourceStack)context.getSource()).getServer().execute(() -> {
                ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("Destinatia '" + name + "' a fost stearsa.")), true);
                CourierRouteManager.reloadFromDatabase();
            }));
            return 1;
        })))).then(((LiteralArgumentBuilder)Commands.literal((String)"addchest").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).then(Commands.argument((String)"name", (ArgumentType)StringArgumentType.word()).executes(context -> {
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            String name = StringArgumentType.getString((CommandContext)context, (String)"name");
            HitResult hit = player.pick(5.0, 0.0f, false);
            if (hit.getType() == HitResult.Type.BLOCK) {
                BlockPos pos = ((BlockHitResult)hit).getBlockPos();
                String world = player.level().dimension().location().toString();
                JobDatabase.CourierChestData chest = new JobDatabase.CourierChestData(name, world, pos.getX(), pos.getY(), pos.getZ());
                JobDatabase.saveCourierChest(chest).thenRun(() -> ((CommandSourceStack)context.getSource()).getServer().execute(() -> {
                    ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("Cufarul din Depozit '" + name + "' a fost inregistrat la " + pos.getX() + ", " + pos.getY() + ", " + pos.getZ() + ".")), true);
                    CourierRouteManager.reloadFromDatabase();
                }));
            } else {
                ((CommandSourceStack)context.getSource()).sendFailure((Component)Component.literal((String)"Trebuie sa te uiti la un bloc (cufar) pentru a-l inregistra!"));
            }
            return 1;
        })))).then(((LiteralArgumentBuilder)Commands.literal((String)"deletechest").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).then(Commands.argument((String)"name", (ArgumentType)StringArgumentType.word()).suggests((context, builder) -> {
            for (JobDatabase.CourierChestData c : CourierRouteManager.getDepotChests()) {
                builder.suggest(c.name);
            }
            return builder.buildFuture();
        }).executes(context -> {
            String name = StringArgumentType.getString((CommandContext)context, (String)"name");
            JobDatabase.deleteCourierChest(name).thenRun(() -> ((CommandSourceStack)context.getSource()).getServer().execute(() -> {
                ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("Cufarul '" + name + "' a fost sters din inregistrari.")), true);
                CourierRouteManager.reloadFromDatabase();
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
                ((CommandSourceStack)context.getSource()).sendFailure((Component)Component.literal((String)"Tipul de statie trebuie sa fie: spawn, despawn, load, sau warehouse!"));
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
            JobDatabase.CourierStationData station = new JobDatabase.CourierStationData(name, type.toUpperCase(), world, px, py, pz, yaw %= 360.0f);
            JobDatabase.saveCourierStation(station).thenRun(() -> ((CommandSourceStack)context.getSource()).getServer().execute(() -> {
                ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("Statia '" + name + "' de tip " + type.toUpperCase() + " a fost creata la coordonatele tale.")), true);
                CourierRouteManager.reloadFromDatabase();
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
                for (JobDatabase.CourierStationData s : CourierRouteManager.getStations()) {
                    if (!s.type.equalsIgnoreCase(type)) continue;
                    builder.suggest(s.name);
                }
            }
            catch (IllegalArgumentException ignored) {
                for (JobDatabase.CourierStationData s : CourierRouteManager.getStations()) {
                    builder.suggest(s.name);
                }
            }
            return builder.buildFuture();
        }).executes(context -> {
            String name = StringArgumentType.getString((CommandContext)context, (String)"name");
            JobDatabase.deleteCourierStation(name).thenRun(() -> ((CommandSourceStack)context.getSource()).getServer().execute(() -> {
                ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("Statia '" + name + "' a fost stearsa.")), true);
                CourierRouteManager.reloadFromDatabase();
            }));
            return 1;
        }))))).then(((LiteralArgumentBuilder)Commands.literal((String)"setlevel").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).then(Commands.argument((String)"player", (ArgumentType)EntityArgument.player()).then(Commands.argument((String)"level", (ArgumentType)IntegerArgumentType.integer((int)1, (int)10)).executes(context -> {
            ServerPlayer target = EntityArgument.getPlayer((CommandContext)context, (String)"player");
            int lvl = IntegerArgumentType.getInteger((CommandContext)context, (String)"level");
            JobDatabase.getCourierProgress(target.getUUID()).thenAccept(progress -> ((CommandSourceStack)context.getSource()).getServer().execute(() -> JobDatabase.updateCourierLevelAndXp(target.getUUID(), lvl, progress.xp).thenRun(() -> ((CommandSourceStack)context.getSource()).getServer().execute(() -> ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("Nivelul de curier pentru " + target.getName().getString() + " a fost setat la " + lvl + ".")), true)))));
            return 1;
        })))));
    }
}
