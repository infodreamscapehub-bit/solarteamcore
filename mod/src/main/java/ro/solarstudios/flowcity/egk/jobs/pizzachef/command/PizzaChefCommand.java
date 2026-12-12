package ro.solarstudios.flowcity.egk.jobs.pizzachef.command;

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
import java.util.UUID;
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
import ro.solarstudios.flowcity.egk.jobs.pizzachef.logic.PizzaChefRouteManager;
import ro.solarstudios.flowcity.egk.jobs.pizzachef.logic.PizzaChefVehicleManager;
import ro.solarstudios.flowcity.egk.jobs.pizzachef.network.packet.PacketOpenPizzaChefAdminGui;
import ro.solarstudios.flowcity.egk.jobs.pizzachef.network.packet.PacketOpenPizzaChefGui;
import ro.solarstudios.flowcity.egk.jobs.pizzachef.network.packet.PacketOpenPizzaChefPayoutGui;

@Mod.EventBusSubscriber(modid="flowcitycore")
public class PizzaChefCommand {
    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher dispatcher = event.getDispatcher();
        dispatcher.register((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal((String)"pizzachef").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).then(((LiteralArgumentBuilder)Commands.literal((String)"admin").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).executes(context -> {
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            JobDatabase.loadPizzaChefStations().thenAccept(stations -> JobDatabase.loadPizzaChefDestinations().thenAccept(dests -> {
                double money = EconomyConfig.getPizzaChefMoneyPerDelivery();
                double moneyPer10Blocks = EconomyConfig.getPizzaChefMoneyPer10Blocks();
                int xp = EconomyConfig.getPizzaChefXpPerDelivery();
                ArrayList<EconomyConfig.PizzaChefLevelConfig> levels = new ArrayList<EconomyConfig.PizzaChefLevelConfig>();
                for (int i = 1; i <= 10; ++i) {
                    levels.add(EconomyConfig.getPizzaChefLevelConfig(i));
                }
                player.server.execute(() -> ModNetwork.sendToPlayer(new PacketOpenPizzaChefAdminGui((List<JobDatabase.PizzaChefStationData>)stations, (List<JobDatabase.PizzaChefDestinationData>)dests, money, moneyPer10Blocks, xp, (List<EconomyConfig.PizzaChefLevelConfig>)levels, EconomyConfig.getPizzaChefPizzaPrices(), EconomyConfig.getPizzaChefPizzaLevels(), EconomyConfig.getPizzaChefIngredientPrices(), EconomyConfig.getPizzaChefStarMultipliers()), player));
            }));
            return 1;
        }))).then(((LiteralArgumentBuilder)Commands.literal((String)"open").then(((RequiredArgumentBuilder)Commands.argument((String)"player", (ArgumentType)EntityArgument.player()).requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).executes(context -> {
            ServerPlayer player = EntityArgument.getPlayer((CommandContext)context, (String)"player");
            PizzaChefCommand.openJobGui(player, (CommandSourceStack)context.getSource());
            return 1;
        }))).executes(context -> {
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            PizzaChefCommand.openJobGui(player, (CommandSourceStack)context.getSource());
            return 1;
        }))).then(((LiteralArgumentBuilder)Commands.literal((String)"payout").then(((RequiredArgumentBuilder)Commands.argument((String)"player", (ArgumentType)EntityArgument.player()).requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).executes(context -> {
            ServerPlayer player = EntityArgument.getPlayer((CommandContext)context, (String)"player");
            PizzaChefCommand.openPayoutGui(player, (CommandSourceStack)context.getSource());
            return 1;
        }))).executes(context -> {
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            PizzaChefCommand.openPayoutGui(player, (CommandSourceStack)context.getSource());
            return 1;
        }))).then(((LiteralArgumentBuilder)Commands.literal((String)"setmoneyperdelivery").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).then(Commands.argument((String)"amount", (ArgumentType)DoubleArgumentType.doubleArg((double)0.0)).executes(context -> {
            double val = DoubleArgumentType.getDouble((CommandContext)context, (String)"amount");
            EconomyConfig.setPizzaChefMoneyPerDelivery(val);
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("Plata per livrare pizza setata la " + val + " Lei.")), true);
            return 1;
        })))).then(((LiteralArgumentBuilder)Commands.literal((String)"setxpperdelivery").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).then(Commands.argument((String)"amount", (ArgumentType)IntegerArgumentType.integer((int)0)).executes(context -> {
            int val = IntegerArgumentType.getInteger((CommandContext)context, (String)"amount");
            EconomyConfig.setPizzaChefXpPerDelivery(val);
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("XP per livrare pizza setat la " + val + " XP.")), true);
            return 1;
        })))).then(((LiteralArgumentBuilder)Commands.literal((String)"adddestination").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).then(Commands.argument((String)"name", (ArgumentType)StringArgumentType.word()).then(Commands.argument((String)"radius", (ArgumentType)DoubleArgumentType.doubleArg((double)1.0, (double)50.0)).executes(context -> {
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            String name = StringArgumentType.getString((CommandContext)context, (String)"name");
            if (name.length() > 64) {
                ((CommandSourceStack)context.getSource()).sendFailure((Component)Component.literal((String)"Numele destinatiei nu poate depasi 64 de caractere!"));
                return 0;
            }
            double radius = DoubleArgumentType.getDouble((CommandContext)context, (String)"radius");
            BlockPos pos = player.blockPosition();
            String world = player.level().dimension().location().toString();
            JobDatabase.PizzaChefDestinationData dest = new JobDatabase.PizzaChefDestinationData(name, world, pos.getX(), pos.getY(), pos.getZ(), radius);
            JobDatabase.savePizzaChefDestination(dest).thenRun(() -> ((CommandSourceStack)context.getSource()).getServer().execute(() -> {
                ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("Destinatia de livrare '" + name + "' creata la " + pos.getX() + ", " + pos.getY() + ", " + pos.getZ() + " cu raza " + radius + ".")), true);
                PizzaChefRouteManager.reloadFromDatabase();
            }));
            return 1;
        }))))).then(((LiteralArgumentBuilder)Commands.literal((String)"deletedestination").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).then(Commands.argument((String)"name", (ArgumentType)StringArgumentType.word()).suggests((context, builder) -> {
            for (JobDatabase.PizzaChefDestinationData d : PizzaChefRouteManager.getDestinations()) {
                builder.suggest(d.name);
            }
            return builder.buildFuture();
        }).executes(context -> {
            String name = StringArgumentType.getString((CommandContext)context, (String)"name");
            JobDatabase.deletePizzaChefDestination(name).thenRun(() -> ((CommandSourceStack)context.getSource()).getServer().execute(() -> {
                ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("Destinatia '" + name + "' a fost stearsa.")), true);
                PizzaChefRouteManager.reloadFromDatabase();
            }));
            return 1;
        })))).then(((LiteralArgumentBuilder)Commands.literal((String)"addstation").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).then(Commands.argument((String)"type", (ArgumentType)StringArgumentType.word()).suggests((context, builder) -> {
            builder.suggest("spawn");
            builder.suggest("despawn");
            builder.suggest("dough");
            builder.suggest("ingredient");
            builder.suggest("oven");
            builder.suggest("packaging");
            builder.suggest("fridge");
            return builder.buildFuture();
        }).then(Commands.argument((String)"name", (ArgumentType)StringArgumentType.word()).executes(context -> {
            double pz;
            double py;
            double px;
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            String type = StringArgumentType.getString((CommandContext)context, (String)"type");
            String name = StringArgumentType.getString((CommandContext)context, (String)"name");
            if (name.length() > 64) {
                ((CommandSourceStack)context.getSource()).sendFailure((Component)Component.literal((String)"Numele statiei nu poate depasi 64 de caractere!"));
                return 0;
            }
            if (!(type.equalsIgnoreCase("spawn") || type.equalsIgnoreCase("despawn") || type.equalsIgnoreCase("dough") || type.equalsIgnoreCase("ingredient") || type.equalsIgnoreCase("oven") || type.equalsIgnoreCase("packaging") || type.equalsIgnoreCase("fridge"))) {
                ((CommandSourceStack)context.getSource()).sendFailure((Component)Component.literal((String)"Tipul de statie trebuie sa fie: spawn, despawn, dough, ingredient, oven, packaging sau fridge!"));
                return 0;
            }
            float yaw = 0.0f;
            String world = player.level().dimension().location().toString();
            if (type.equalsIgnoreCase("spawn") || type.equalsIgnoreCase("despawn")) {
                BlockPos bp = player.blockPosition();
                px = (double)bp.getX() + 0.5;
                py = player.getY();
                pz = (double)bp.getZ() + 0.5;
                float rawYaw = player.getYRot();
                float normalizedYaw = (rawYaw % 360.0f + 360.0f) % 360.0f;
                yaw = (float)Math.round(normalizedYaw / 90.0f) * 90.0f % 360.0f;
            } else {
                HitResult hit = player.pick(5.0, 0.0f, false);
                if (hit.getType() == HitResult.Type.BLOCK) {
                    BlockPos pos = ((BlockHitResult)hit).getBlockPos();
                    px = pos.getX();
                    py = pos.getY();
                    pz = pos.getZ();
                } else {
                    ((CommandSourceStack)context.getSource()).sendFailure((Component)Component.literal((String)"Trebuie sa te uiti la un bloc (banc de lucru) pentru a-l inregistra!"));
                    return 0;
                }
            }
            double finalPx = px;
            double finalPy = py;
            double finalPz = pz;
            float finalYaw = yaw;
            JobDatabase.PizzaChefStationData station = new JobDatabase.PizzaChefStationData(name, type.toLowerCase(), world, finalPx, finalPy, finalPz, finalYaw);
            JobDatabase.savePizzaChefStation(station).thenRun(() -> ((CommandSourceStack)context.getSource()).getServer().execute(() -> {
                ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("Statia/Bancul '" + name + "' (" + type + ") creata la " + finalPx + ", " + finalPy + ", " + finalPz + ".")), true);
                PizzaChefRouteManager.reloadFromDatabase();
            }));
            return 1;
        }))))).then(((LiteralArgumentBuilder)Commands.literal((String)"deletestation").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).then(Commands.argument((String)"name", (ArgumentType)StringArgumentType.word()).suggests((context, builder) -> {
            for (JobDatabase.PizzaChefStationData s : PizzaChefRouteManager.getStations()) {
                builder.suggest(s.name);
            }
            return builder.buildFuture();
        }).executes(context -> {
            String name = StringArgumentType.getString((CommandContext)context, (String)"name");
            JobDatabase.deletePizzaChefStation(name).thenRun(() -> ((CommandSourceStack)context.getSource()).getServer().execute(() -> {
                ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("Statia/Bancul '" + name + "' stearsa.")), true);
                PizzaChefRouteManager.reloadFromDatabase();
            }));
            return 1;
        })))).then(((LiteralArgumentBuilder)Commands.literal((String)"setlevel").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).then(Commands.argument((String)"player", (ArgumentType)EntityArgument.player()).then(Commands.argument((String)"level", (ArgumentType)IntegerArgumentType.integer((int)1, (int)100)).executes(context -> {
            ServerPlayer player = EntityArgument.getPlayer((CommandContext)context, (String)"player");
            int lvl = IntegerArgumentType.getInteger((CommandContext)context, (String)"level");
            JobDatabase.getPizzaChefProgress(player.getUUID()).thenAccept(progress -> JobDatabase.updatePizzaChefLevelAndXp(player.getUUID(), lvl, progress.xp).thenRun(() -> ((CommandSourceStack)context.getSource()).getServer().execute(() -> {
                ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("Nivelul lui " + player.getName().getString() + " a fost setat la " + lvl + ".")), true);
                PizzaChefRouteManager.syncPizzaChefData(player);
            })));
            return 1;
        }))))).then(((LiteralArgumentBuilder)Commands.literal((String)"inspect").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).then(Commands.argument((String)"player", (ArgumentType)EntityArgument.player()).executes(context -> {
            ServerPlayer player = EntityArgument.getPlayer((CommandContext)context, (String)"player");
            PizzaChefCommand.inspectPlayer(player, (CommandSourceStack)context.getSource());
            return 1;
        })))).then(((LiteralArgumentBuilder)Commands.literal((String)"clearvehicles").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).then(Commands.argument((String)"player", (ArgumentType)EntityArgument.player()).executes(context -> {
            ServerPlayer player = EntityArgument.getPlayer((CommandContext)context, (String)"player");
            PizzaChefVehicleManager.despawnMopedEntity(player.getUUID(), player.serverLevel());
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("Vehiculul lui " + player.getName().getString() + " a fost sters din lume si din cache.")), true);
            return 1;
        }))));
    }

    private static void openJobGui(ServerPlayer player, CommandSourceStack source) {
        JobDatabase.getPizzaChefProgress(player.getUUID()).thenAccept(progress -> source.getServer().execute(() -> {
            boolean onDuty = PizzaChefRouteManager.isOnDuty(player.getUUID());
            boolean hasVehicle = PizzaChefVehicleManager.hasSpawnedMoped(player.getUUID());
            ModNetwork.sendToPlayer(new PacketOpenPizzaChefGui(progress.level, progress.xp, progress.unpaidMoney, progress.unpaidXp, progress.deliveredPizzas, onDuty, hasVehicle, progress.totalMoney, progress.unpaidDelivered, progress.stockDough, progress.stockSauce, progress.stockCheese, progress.stockToppings, progress.upgradeEngine, progress.upgradeThermal, progress.upgradeNeon), player);
        }));
    }

    private static void openPayoutGui(ServerPlayer player, CommandSourceStack source) {
        JobDatabase.getPizzaChefProgress(player.getUUID()).thenAccept(progress -> source.getServer().execute(() -> {
            int boost = JobBoostHelper.getBoostPercent(player, "pizzachef");
            ModNetwork.sendToPlayer(new PacketOpenPizzaChefPayoutGui(progress.unpaidXp, progress.unpaidMoney, progress.unpaidDelivered, boost), player);
        }));
    }

    private static void inspectPlayer(ServerPlayer player, CommandSourceStack source) {
        UUID uuid = player.getUUID();
        boolean onDuty = PizzaChefRouteManager.isOnDuty(uuid);
        PizzaChefRouteManager.PizzaChefRoute route = PizzaChefRouteManager.getActiveRoute(uuid);
        boolean hasVehicle = PizzaChefVehicleManager.hasSpawnedMoped(uuid);
        JobDatabase.getPizzaChefProgress(uuid).thenAccept(p -> source.getServer().execute(() -> {
            source.sendSuccess(() -> Component.literal((String)("=== Diagnostic PizzaChef - " + player.getName().getString() + " ===")), false);
            source.sendSuccess(() -> Component.literal((String)("Nivel: " + p.level + " | XP: " + p.xp)), false);
            source.sendSuccess(() -> Component.literal((String)("Tura activa (On Duty): " + (onDuty ? "Da" : "Nu"))), false);
            source.sendSuccess(() -> Component.literal((String)("Vehicul spawnat: " + (hasVehicle ? "Da" : "Nu"))), false);
            source.sendSuccess(() -> Component.literal((String)("Bani neplatiti (Unpaid): " + p.unpaidMoney + " Lei")), false);
            source.sendSuccess(() -> Component.literal((String)("Livrari neplatite: " + p.unpaidDelivered)), false);
            if (onDuty && route != null) {
                source.sendSuccess(() -> Component.literal((String)("Masa preparare (Stage): " + route.makingStage)), false);
                source.sendSuccess(() -> Component.literal((String)("Pizza activa: " + (route.activePizzaName.isEmpty() ? "Niciuna" : route.activePizzaName))), false);
                source.sendSuccess(() -> Component.literal((String)("Calitate pizza curenta: " + route.pizzaQuality + " stele")), false);
                source.sendSuccess(() -> Component.literal((String)("Temperatura: " + route.pizzaTemp + "%")), false);
                source.sendSuccess(() -> Component.literal((String)("Destinatie curenta: " + (route.currentDestinationName.isEmpty() ? "Niciuna" : route.currentDestinationName))), false);
            }
        }));
    }
}
