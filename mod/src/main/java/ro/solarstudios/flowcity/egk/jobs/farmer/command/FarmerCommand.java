package ro.solarstudios.flowcity.egk.jobs.farmer.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import ro.solarstudios.flowcity.egk.jobs.EJobs;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.util.JobBoostHelper;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.EconomyConfig;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.FarmerEconomySync;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.FarmerLand;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.FarmerLandManager;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.FarmerSafetyZone;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.FarmerSafetyZoneManager;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.FarmerStatSyncManager;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.FarmerVehicleManager;
import ro.solarstudios.flowcity.egk.jobs.farmer.network.packet.PacketOpenFarmerAdminGui;
import ro.solarstudios.flowcity.egk.jobs.farmer.network.packet.PacketOpenFarmerGui;
import ro.solarstudios.flowcity.egk.jobs.farmer.network.packet.PacketOpenFertilizerGui;
import ro.solarstudios.flowcity.egk.jobs.farmer.network.packet.PacketOpenNPCDialog;
import ro.solarstudios.flowcity.egk.jobs.farmer.network.packet.PacketOpenRefillGui;
import ro.solarstudios.flowcity.egk.jobs.farmer.network.packet.PacketOpenUnloadGui;
import ro.solarstudios.flowcity.egk.jobs.farmer.network.packet.PacketSyncFarmerStats;

@Mod.EventBusSubscriber(modid="flowcitycore")
public class FarmerCommand {
    public static final Map<UUID, BlockPos> pos1 = new HashMap<UUID, BlockPos>();
    public static final Map<UUID, BlockPos> pos2 = new HashMap<UUID, BlockPos>();

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher dispatcher = event.getDispatcher();
        dispatcher.register((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal((String)"fermier").then(Commands.literal((String)"open").then(Commands.argument((String)"menu", (ArgumentType)StringArgumentType.word()).suggests((context, builder) -> {
            builder.suggest("Meniu_utilaje");
            builder.suggest("Refill_seeder");
            builder.suggest("Refill_fertilizer");
            builder.suggest("Unload_harvester");
            builder.suggest("NPC_dialog");
            return builder.buildFuture();
        }).then(Commands.argument((String)"player", (ArgumentType)EntityArgument.player()).executes(context -> {
            String menu = StringArgumentType.getString((CommandContext)context, (String)"menu");
            ServerPlayer target = EntityArgument.getPlayer((CommandContext)context, (String)"player");
            if (!(((CommandSourceStack)context.getSource()).hasPermission(2) || ((CommandSourceStack)context.getSource()).isPlayer() && ((CommandSourceStack)context.getSource()).getPlayerOrException() == target)) {
                ((CommandSourceStack)context.getSource()).sendFailure((Component)Component.literal((String)"Nu ai permisiunea de a deschide meniul pentru alti jucatori!"));
                return 0;
            }
            if (menu.equalsIgnoreCase("Meniu_utilaje")) {
                UUID uuid = target.getUUID();
                JobDatabase.getProgress(uuid).thenAccept(progress -> {
                    boolean hasTractor = FarmerVehicleManager.hasActiveTractor(uuid);
                    boolean hasSeederPlant = FarmerVehicleManager.hasActiveMachinery(uuid, target.serverLevel(), "SEEDER", "PLANT");
                    boolean hasSeederHarvest = FarmerVehicleManager.hasActiveMachinery(uuid, target.serverLevel(), "SEEDER", "HARVEST");
                    boolean hasFertilizer = FarmerVehicleManager.hasActiveMachinery(uuid, target.serverLevel(), "FERTILIZER", "");
                    ModNetwork.sendToPlayer(new PacketOpenFarmerGui(progress.level, progress.xp, hasTractor, hasSeederPlant, hasSeederHarvest, hasFertilizer), target);
                });
            } else if (menu.equalsIgnoreCase("Refill_seeder")) {
                ModNetwork.sendToPlayer(new PacketOpenRefillGui(), target);
            } else if (menu.equalsIgnoreCase("Refill_fertilizer")) {
                ModNetwork.sendToPlayer(new PacketOpenFertilizerGui(), target);
            } else if (menu.equalsIgnoreCase("Unload_harvester")) {
                ModNetwork.sendToPlayer(new PacketOpenUnloadGui(), target);
            } else if (menu.equalsIgnoreCase("NPC_dialog")) {
                UUID targetUuid = target.getUUID();
                MinecraftServer server = target.server;
                ((CompletableFuture)((CompletableFuture)FarmerStatSyncManager.syncPlayerToDatabase(targetUuid).thenCompose(v -> JobDatabase.getProgress(targetUuid))).thenAccept(progress -> server.execute(() -> {
                    ServerPlayer currentTarget = server.getPlayerList().getPlayer(targetUuid);
                    if (currentTarget == null || currentTarget.isRemoved()) {
                        return;
                    }
                    int boost = JobBoostHelper.getBoostPercent(currentTarget, "farmer");
                    ModNetwork.sendToPlayer(new PacketOpenNPCDialog(progress.level, progress.xp, progress.unpaidPlanted, progress.unpaidFertilized, progress.unpaidHarvested, progress.unpaidMoney, progress.unpaidXp, boost), currentTarget);
                }))).exceptionally(throwable -> {
                    EJobs.LOGGER.error("Failed to fetch progress for NPC dialog command of " + String.valueOf(targetUuid), throwable);
                    return null;
                });
            } else {
                ((CommandSourceStack)context.getSource()).sendFailure((Component)Component.literal((String)"\u00a7cMeniu necunoscut! Foloseste Meniu_utilaje, Refill_seeder, Refill_fertilizer, Unload_harvester sau NPC_dialog."));
                return 0;
            }
            return 1;
        }))))).then(Commands.literal((String)"refill_fertilizer").then(Commands.argument((String)"player", (ArgumentType)EntityArgument.player()).executes(context -> {
            ServerPlayer target = EntityArgument.getPlayer((CommandContext)context, (String)"player");
            if (!(((CommandSourceStack)context.getSource()).hasPermission(2) || ((CommandSourceStack)context.getSource()).isPlayer() && ((CommandSourceStack)context.getSource()).getPlayerOrException() == target)) {
                ((CommandSourceStack)context.getSource()).sendFailure((Component)Component.literal((String)"Nu ai permisiunea de a face asta pentru alti jucatori!"));
                return 0;
            }
            FarmerVehicleManager.refillFertilizerCommand(target);
            return 1;
        })))).then(Commands.literal((String)"unload_harvester").then(Commands.argument((String)"player", (ArgumentType)EntityArgument.player()).executes(context -> {
            ServerPlayer target = EntityArgument.getPlayer((CommandContext)context, (String)"player");
            if (!(((CommandSourceStack)context.getSource()).hasPermission(2) || ((CommandSourceStack)context.getSource()).isPlayer() && ((CommandSourceStack)context.getSource()).getPlayerOrException() == target)) {
                ((CommandSourceStack)context.getSource()).sendFailure((Component)Component.literal((String)"Nu ai permisiunea de a face asta pentru alti jucatori!"));
                return 0;
            }
            FarmerVehicleManager.unloadHarvesterCommand(target);
            return 1;
        }))));
        dispatcher.register((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal((String)"efarmer").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).then(Commands.literal((String)"admin").executes(context -> {
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            JobDatabase.loadStations().thenAccept(stations -> JobDatabase.loadLands().thenAccept(lands -> JobDatabase.loadSafetyZones().thenAccept(safetyZones -> {
                ArrayList<EconomyConfig.FarmerLevelConfig> levelConfigs = new ArrayList<EconomyConfig.FarmerLevelConfig>();
                for (int l = 1; l <= 10; ++l) {
                    levelConfigs.add(EconomyConfig.getFarmerLevelConfig(l));
                }
                ModNetwork.sendToPlayer(new PacketOpenFarmerAdminGui((List<JobDatabase.StationData>)stations, (List<JobDatabase.FarmerLandData>)lands, (List<JobDatabase.SafetyZoneData>)safetyZones, EconomyConfig.getPlantingPrice(), EconomyConfig.getFertilizingPrice(), EconomyConfig.getPlantingXp(), EconomyConfig.getFertilizingXp(), EconomyConfig.getPlantingXpUnit(), EconomyConfig.getFertilizingXpUnit(), EconomyConfig.getSafetyDistance(), (List<EconomyConfig.FarmerLevelConfig>)levelConfigs, EconomyConfig.getPrice("minecraft:wheat"), EconomyConfig.getPrice("minecraft:potato"), EconomyConfig.getPrice("minecraft:carrot"), EconomyConfig.getPrice("minecraft:wheat_seeds"), EconomyConfig.getCropUnit("minecraft:wheat"), EconomyConfig.getCropUnit("minecraft:potato"), EconomyConfig.getCropUnit("minecraft:carrot"), EconomyConfig.getCropUnit("minecraft:wheat_seeds"), EconomyConfig.getXp("minecraft:wheat"), EconomyConfig.getXp("minecraft:potato"), EconomyConfig.getXp("minecraft:carrot"), EconomyConfig.getXp("minecraft:wheat_seeds"), EconomyConfig.getXpUnit("minecraft:wheat"), EconomyConfig.getXpUnit("minecraft:potato"), EconomyConfig.getXpUnit("minecraft:carrot"), EconomyConfig.getXpUnit("minecraft:wheat_seeds")), player);
            })));
            return 1;
        }))).then(Commands.literal((String)"setlevel").then(Commands.argument((String)"player", (ArgumentType)EntityArgument.player()).then(Commands.argument((String)"level", (ArgumentType)IntegerArgumentType.integer((int)1, (int)10)).executes(context -> {
            ServerPlayer target = EntityArgument.getPlayer((CommandContext)context, (String)"player");
            int lvl = IntegerArgumentType.getInteger((CommandContext)context, (String)"level");
            JobDatabase.getProgress(target.getUUID()).thenAccept(progress -> ((CommandSourceStack)context.getSource()).getServer().execute(() -> JobDatabase.saveProgress(target.getUUID(), lvl, progress.xp, progress.unpaidPlanted, progress.unpaidFertilized, progress.unpaidHarvested, progress.unpaidMoney, progress.unpaidXp).thenRun(() -> ((CommandSourceStack)context.getSource()).getServer().execute(() -> {
                int boost = JobBoostHelper.getBoostPercent(target, "farmer");
                ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("Nivelul de fermier pentru " + target.getName().getString() + " a fost setat la " + lvl + ".")), true);
                ModNetwork.sendToPlayer(new PacketSyncFarmerStats(lvl, progress.xp, progress.unpaidPlanted, progress.unpaidFertilized, progress.unpaidHarvested, progress.unpaidMoney, progress.unpaidXp, boost), target);
            }))));
            return 1;
        }))))).then(((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal((String)"land").then(Commands.literal((String)"pos1").executes(context -> {
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            BlockPos p = player.blockPosition();
            pos1.put(player.getUUID(), p);
            player.sendSystemMessage((Component)Component.literal((String)("\u00a7a[Farmer] Punctul 1 setat la: " + p.toShortString())));
            return 1;
        }))).then(Commands.literal((String)"pos2").executes(context -> {
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            BlockPos p = player.blockPosition();
            pos2.put(player.getUUID(), p);
            player.sendSystemMessage((Component)Component.literal((String)("\u00a7a[Farmer] Punctul 2 setat la: " + p.toShortString())));
            return 1;
        }))).then(Commands.literal((String)"create").then(Commands.argument((String)"name", (ArgumentType)StringArgumentType.word()).executes(context -> {
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            UUID uuid = player.getUUID();
            if (!pos1.containsKey(uuid) || !pos2.containsKey(uuid)) {
                player.sendSystemMessage((Component)Component.literal((String)"\u00a7c[Farmer] Trebuie sa setezi ambele puncte (pos1 si pos2) mai intai!"));
                return 0;
            }
            String name = StringArgumentType.getString((CommandContext)context, (String)"name");
            BlockPos p1 = pos1.get(uuid);
            BlockPos p2 = pos2.get(uuid);
            String world = player.level().dimension().location().toString();
            FarmerLandManager.addLand(name, world, p1.getX(), p1.getY(), p1.getZ(), p2.getX(), p2.getY(), p2.getZ());
            player.sendSystemMessage((Component)Component.literal((String)("\u00a7a[Farmer] Terenul '" + name + "' a fost creat cu succes!")));
            return 1;
        })))).then(Commands.literal((String)"delete").then(Commands.argument((String)"name", (ArgumentType)StringArgumentType.word()).suggests((context, builder) -> {
            for (FarmerLand land : FarmerLandManager.getLands()) {
                builder.suggest(land.getName());
            }
            return builder.buildFuture();
        }).executes(context -> {
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            String name = StringArgumentType.getString((CommandContext)context, (String)"name");
            FarmerLandManager.removeLand(name);
            player.sendSystemMessage((Component)Component.literal((String)("\u00a7a[Farmer] Terenul '" + name + "' a fost sters.")));
            return 1;
        })))).then(Commands.literal((String)"list").executes(context -> {
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            player.sendSystemMessage((Component)Component.literal((String)"\u00a72--- Terenuri Farmer ---"));
            for (FarmerLand land : FarmerLandManager.getLands()) {
                player.sendSystemMessage((Component)Component.literal((String)String.format("\u00a7a- %s | Lume: %s | P1: (%d,%d,%d) | P2: (%d,%d,%d)", land.getName(), land.getWorld(), land.getX1(), land.getY1(), land.getZ1(), land.getX2(), land.getY2(), land.getZ2())));
            }
            return 1;
        })))).then(((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal((String)"station").then(Commands.literal((String)"create").then(Commands.argument((String)"name", (ArgumentType)StringArgumentType.word()).then(Commands.argument((String)"type", (ArgumentType)StringArgumentType.word()).suggests((context, builder) -> {
            builder.suggest("SILO");
            builder.suggest("FERTILIZER");
            builder.suggest("UNLOAD");
            return builder.buildFuture();
        }).executes(context -> {
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            String name = StringArgumentType.getString((CommandContext)context, (String)"name");
            String type = StringArgumentType.getString((CommandContext)context, (String)"type").toUpperCase();
            if (!(type.equals("SILO") || type.equals("FERTILIZER") || type.equals("UNLOAD"))) {
                player.sendSystemMessage((Component)Component.literal((String)"\u00a7c[Farmer] Tipul statiei trebuie sa fie SILO, FERTILIZER sau UNLOAD!"));
                return 0;
            }
            String world = player.level().dimension().location().toString();
            double x = player.getX();
            double y = player.getY();
            double z = player.getZ();
            float yaw = player.getYRot();
            FarmerLandManager.addStation(name, type, world, x, y, z, yaw);
            player.sendSystemMessage((Component)Component.literal((String)("\u00a7a[Farmer] Statia '" + name + "' (" + type + ") a fost creata la pozitia ta.")));
            return 1;
        }))))).then(Commands.literal((String)"delete").then(Commands.argument((String)"name", (ArgumentType)StringArgumentType.word()).suggests((context, builder) -> {
            for (String stationName : FarmerLandManager.getStations().keySet()) {
                builder.suggest(stationName);
            }
            return builder.buildFuture();
        }).executes(context -> {
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            String name = StringArgumentType.getString((CommandContext)context, (String)"name");
            FarmerLandManager.removeStation(name);
            player.sendSystemMessage((Component)Component.literal((String)("\u00a7a[Farmer] Statia '" + name + "' a fost stearsa.")));
            return 1;
        })))).then(Commands.literal((String)"list").executes(context -> {
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            player.sendSystemMessage((Component)Component.literal((String)"\u00a72--- Statii Farmer ---"));
            for (FarmerLandManager.Station s : FarmerLandManager.getStations().values()) {
                player.sendSystemMessage((Component)Component.literal((String)String.format("\u00a7a- %s | Tip: %s | Coord: (%.1f, %.1f, %.1f)", s.name, s.type, s.x, s.y, s.z)));
            }
            return 1;
        })))).then(((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal((String)"spawnpoint").then(Commands.literal((String)"create").then(Commands.argument((String)"name", (ArgumentType)StringArgumentType.word()).then(Commands.argument((String)"type", (ArgumentType)StringArgumentType.word()).suggests((context, builder) -> {
            builder.suggest("TRACTOR");
            builder.suggest("SEMANATOARE");
            builder.suggest("CULEGATOR");
            builder.suggest("FERTILIZATOR");
            return builder.buildFuture();
        }).executes(context -> {
            String type;
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            String name = StringArgumentType.getString((CommandContext)context, (String)"name");
            String rawType = StringArgumentType.getString((CommandContext)context, (String)"type").toUpperCase();
            if (rawType.equals("TRACTOR")) {
                type = "SPAWN_TRACTOR";
            } else if (rawType.equals("SEMANATOARE")) {
                type = "SPAWN_PLANT";
            } else if (rawType.equals("CULEGATOR")) {
                type = "SPAWN_HARVEST";
            } else if (rawType.equals("FERTILIZATOR")) {
                type = "SPAWN_FERT";
            } else {
                player.sendSystemMessage((Component)Component.literal((String)"\u00a7c[Farmer] Tipul spawnpoint-ului trebuie sa fie TRACTOR, SEMANATOARE, CULEGATOR sau FERTILIZATOR!"));
                return 0;
            }
            String world = player.level().dimension().location().toString();
            double x = player.getX();
            double y = player.getY();
            double z = player.getZ();
            float yaw = player.getYRot();
            FarmerLandManager.addStation(name, type, world, x, y, z, yaw);
            player.sendSystemMessage((Component)Component.literal((String)("\u00a7a[Farmer] Locatia de spawn '" + name + "' (" + rawType + ") a fost creata la pozitia ta.")));
            return 1;
        }))))).then(Commands.literal((String)"delete").then(Commands.argument((String)"name", (ArgumentType)StringArgumentType.word()).suggests((context, builder) -> {
            for (FarmerLandManager.Station s : FarmerLandManager.getStations().values()) {
                if (!s.type.startsWith("SPAWN_")) continue;
                builder.suggest(s.name);
            }
            return builder.buildFuture();
        }).executes(context -> {
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            String name = StringArgumentType.getString((CommandContext)context, (String)"name");
            FarmerLandManager.removeStation(name);
            player.sendSystemMessage((Component)Component.literal((String)("\u00a7a[Farmer] Locatia de spawn '" + name + "' a fost stearsa.")));
            return 1;
        })))).then(Commands.literal((String)"list").executes(context -> {
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            player.sendSystemMessage((Component)Component.literal((String)"\u00a72--- Locatii de Spawn Farmer ---"));
            for (FarmerLandManager.Station s : FarmerLandManager.getStations().values()) {
                if (!s.type.startsWith("SPAWN_")) continue;
                String displayType = s.type;
                if (s.type.equals("SPAWN_TRACTOR")) {
                    displayType = "TRACTOR";
                } else if (s.type.equals("SPAWN_PLANT")) {
                    displayType = "SEMANATOARE";
                } else if (s.type.equals("SPAWN_HARVEST")) {
                    displayType = "CULEGATOR";
                } else if (s.type.equals("SPAWN_FERT")) {
                    displayType = "FERTILIZATOR";
                }
                player.sendSystemMessage((Component)Component.literal((String)String.format("\u00a7a- %s | Tip: %s | Coord: (%.1f, %.1f, %.1f)", s.name, displayType, s.x, s.y, s.z)));
            }
            return 1;
        })))).then(((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal((String)"despawnpoint").then(Commands.literal((String)"create").then(Commands.argument((String)"name", (ArgumentType)StringArgumentType.word()).executes(context -> {
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            String name = StringArgumentType.getString((CommandContext)context, (String)"name");
            String world = player.level().dimension().location().toString();
            double x = player.getX();
            double y = player.getY();
            double z = player.getZ();
            float yaw = player.getYRot();
            FarmerLandManager.addStation(name, "DESPAWN", world, x, y, z, yaw);
            player.sendSystemMessage((Component)Component.literal((String)("\u00a7a[Farmer] Locatia de despawn comuna '" + name + "' a fost creata la pozitia ta.")));
            return 1;
        })))).then(Commands.literal((String)"delete").then(Commands.argument((String)"name", (ArgumentType)StringArgumentType.word()).suggests((context, builder) -> {
            for (FarmerLandManager.Station s : FarmerLandManager.getStations().values()) {
                if (!s.type.equals("DESPAWN")) continue;
                builder.suggest(s.name);
            }
            return builder.buildFuture();
        }).executes(context -> {
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            String name = StringArgumentType.getString((CommandContext)context, (String)"name");
            FarmerLandManager.removeStation(name);
            player.sendSystemMessage((Component)Component.literal((String)("\u00a7a[Farmer] Locatia de despawn '" + name + "' a fost stearsa.")));
            return 1;
        })))).then(Commands.literal((String)"list").executes(context -> {
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            player.sendSystemMessage((Component)Component.literal((String)"\u00a72--- Locatii de Despawn Comune Farmer ---"));
            for (FarmerLandManager.Station s : FarmerLandManager.getStations().values()) {
                if (!s.type.equals("DESPAWN")) continue;
                player.sendSystemMessage((Component)Component.literal((String)String.format("\u00a7a- %s | Coord: (%.1f, %.1f, %.1f)", s.name, s.x, s.y, s.z)));
            }
            return 1;
        })))).then(((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal((String)"price").then(Commands.literal((String)"set").then(Commands.argument((String)"plant", (ArgumentType)StringArgumentType.string()).then(Commands.argument((String)"value", (ArgumentType)DoubleArgumentType.doubleArg((double)0.0)).executes(context -> {
            String plant = StringArgumentType.getString((CommandContext)context, (String)"plant");
            Object finalPlant = plant.contains(":") ? plant : "minecraft:" + plant;
            double val = DoubleArgumentType.getDouble((CommandContext)context, (String)"value");
            EconomyConfig.setPrice((String)finalPlant, val);
            FarmerEconomySync.syncEconomyToAll();
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> FarmerCommand.lambda$onRegisterCommands$40((String)finalPlant, val), true);
            return 1;
        }))))).then(Commands.literal((String)"setaction").then(Commands.argument((String)"action", (ArgumentType)StringArgumentType.word()).suggests((context, builder) -> {
            builder.suggest("planting");
            builder.suggest("fertilizing");
            return builder.buildFuture();
        }).then(Commands.argument((String)"value", (ArgumentType)DoubleArgumentType.doubleArg((double)0.0)).executes(context -> {
            String action = StringArgumentType.getString((CommandContext)context, (String)"action").toLowerCase();
            double val = DoubleArgumentType.getDouble((CommandContext)context, (String)"value");
            if (action.equals("planting")) {
                EconomyConfig.setPlantingPrice(val);
                FarmerEconomySync.syncEconomyToAll();
                ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("\u00a7a[Farmer] Pretul pentru semanat a fost setat la: " + EconomyConfig.formatMoney(val) + " Lei")), true);
            } else if (action.equals("fertilizing")) {
                EconomyConfig.setFertilizingPrice(val);
                FarmerEconomySync.syncEconomyToAll();
                ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("\u00a7a[Farmer] Pretul pentru fertilizat a fost setat la: " + EconomyConfig.formatMoney(val) + " Lei")), true);
            } else {
                ((CommandSourceStack)context.getSource()).sendFailure((Component)Component.literal((String)"\u00a7c[Farmer] Actiune necunoscuta! Foloseste 'planting' sau 'fertilizing'."));
                return 0;
            }
            return 1;
        }))))).then(Commands.literal((String)"list").executes(context -> {
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)"\u00a72--- Economie Farmer ---"), false);
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)String.format("\u00a7aSemanat (planting): %s Lei", EconomyConfig.formatMoney(EconomyConfig.getPlantingPrice()))), false);
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)String.format("\u00a7aFertilizat (fertilizing): %s Lei", EconomyConfig.formatMoney(EconomyConfig.getFertilizingPrice()))), false);
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)"\u00a72--- Preturi Plante ---"), false);
            for (Map.Entry<String, Double> entry : EconomyConfig.getAllPrices().entrySet()) {
                ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)String.format("\u00a7a- %s: %s Lei", entry.getKey(), EconomyConfig.formatMoney((Double)entry.getValue()))), false);
            }
            return 1;
        })))).then(((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal((String)"xp").then(Commands.literal((String)"set").then(Commands.argument((String)"plant", (ArgumentType)StringArgumentType.string()).then(Commands.argument((String)"value", (ArgumentType)IntegerArgumentType.integer((int)0)).executes(context -> {
            String plant = StringArgumentType.getString((CommandContext)context, (String)"plant");
            Object finalPlant = plant.contains(":") ? plant : "minecraft:" + plant;
            int val = IntegerArgumentType.getInteger((CommandContext)context, (String)"value");
            EconomyConfig.setXp((String)finalPlant, val);
            FarmerEconomySync.syncEconomyToAll();
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> FarmerCommand.lambda$onRegisterCommands$52((String)finalPlant, val), true);
            return 1;
        }))))).then(Commands.literal((String)"setaction").then(Commands.argument((String)"action", (ArgumentType)StringArgumentType.word()).suggests((context, builder) -> {
            builder.suggest("planting");
            builder.suggest("fertilizing");
            return builder.buildFuture();
        }).then(Commands.argument((String)"value", (ArgumentType)IntegerArgumentType.integer((int)0)).executes(context -> {
            String action = StringArgumentType.getString((CommandContext)context, (String)"action").toLowerCase();
            int val = IntegerArgumentType.getInteger((CommandContext)context, (String)"value");
            if (action.equals("planting")) {
                EconomyConfig.setPlantingXp(val);
                FarmerEconomySync.syncEconomyToAll();
                ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("\u00a7a[Farmer] XP-ul pentru semanat a fost setat la: " + val + " XP")), true);
            } else if (action.equals("fertilizing")) {
                EconomyConfig.setFertilizingXp(val);
                FarmerEconomySync.syncEconomyToAll();
                ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("\u00a7a[Farmer] XP-ul pentru fertilizat a fost setat la: " + val + " XP")), true);
            } else {
                ((CommandSourceStack)context.getSource()).sendFailure((Component)Component.literal((String)"\u00a7c[Farmer] Actiune necunoscuta! Foloseste 'planting' sau 'fertilizing'."));
                return 0;
            }
            return 1;
        }))))).then(Commands.literal((String)"list").executes(context -> {
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)"\u00a72--- Configuratie XP Farmer ---"), false);
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)String.format("\u00a7aSemanat (planting): %d XP", EconomyConfig.getPlantingXp())), false);
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)String.format("\u00a7aFertilizat (fertilizing): %d XP", EconomyConfig.getFertilizingXp())), false);
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)"\u00a72--- XP Plante ---"), false);
            for (Map.Entry<String, Integer> entry : EconomyConfig.getAllXpValues().entrySet()) {
                ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)String.format("\u00a7a- %s: %d XP", entry.getKey(), entry.getValue())), false);
            }
            return 1;
        })))).then(Commands.literal((String)"safetydistance").then(Commands.argument((String)"blocks", (ArgumentType)DoubleArgumentType.doubleArg((double)0.0)).executes(context -> {
            double dist = DoubleArgumentType.getDouble((CommandContext)context, (String)"blocks");
            EconomyConfig.setSafetyDistance(dist);
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("\u00a7a[Farmer] Distanta maxima fata de ferma a fost setata la: " + dist + " blocuri")), true);
            return 1;
        })))).then(((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal((String)"safetyzone").then(Commands.literal((String)"create").then(Commands.argument((String)"name", (ArgumentType)StringArgumentType.word()).executes(context -> {
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            UUID uuid = player.getUUID();
            if (!pos1.containsKey(uuid) || !pos2.containsKey(uuid)) {
                player.sendSystemMessage((Component)Component.literal((String)"\u00a7c[Farmer] Trebuie sa setezi ambele puncte (pos1 si pos2) mai intai!"));
                return 0;
            }
            String name = StringArgumentType.getString((CommandContext)context, (String)"name");
            BlockPos p1 = pos1.get(uuid);
            BlockPos p2 = pos2.get(uuid);
            String world = player.level().dimension().location().toString();
            FarmerSafetyZoneManager.addSafetyZone(name, world, p1.getX(), p1.getY(), p1.getZ(), p2.getX(), p2.getY(), p2.getZ());
            player.sendSystemMessage((Component)Component.literal((String)("\u00a7a[Farmer] Zona de siguranta '" + name + "' a fost creata cu succes!")));
            return 1;
        })))).then(Commands.literal((String)"delete").then(Commands.argument((String)"name", (ArgumentType)StringArgumentType.word()).suggests((context, builder) -> {
            for (FarmerSafetyZone zone : FarmerSafetyZoneManager.getSafetyZones()) {
                builder.suggest(zone.getName());
            }
            return builder.buildFuture();
        }).executes(context -> {
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            String name = StringArgumentType.getString((CommandContext)context, (String)"name");
            FarmerSafetyZoneManager.removeSafetyZone(name);
            player.sendSystemMessage((Component)Component.literal((String)("\u00a7a[Farmer] Zona de siguranta '" + name + "' a fost stearsa.")));
            return 1;
        })))).then(Commands.literal((String)"list").executes(context -> {
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            player.sendSystemMessage((Component)Component.literal((String)"\u00a72--- Zone de Siguranta Farmer ---"));
            for (FarmerSafetyZone zone : FarmerSafetyZoneManager.getSafetyZones()) {
                player.sendSystemMessage((Component)Component.literal((String)String.format("\u00a7a- %s | Lume: %s | P1: (%d,%d,%d) | P2: (%d,%d,%d)", zone.getName(), zone.getWorld(), zone.getX1(), zone.getY1(), zone.getZ1(), zone.getX2(), zone.getY2(), zone.getZ2())));
            }
            return 1;
        })))).then(Commands.literal((String)"reset").then(Commands.argument((String)"player", (ArgumentType)EntityArgument.player()).executes(context -> {
            ServerPlayer target = EntityArgument.getPlayer((CommandContext)context, (String)"player");
            UUID uuid = target.getUUID();
            JobDatabase.resetProgress(uuid).thenAccept(v -> {
                ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("\u00a7a[Farmer] XP-ul si progresul lui " + target.getName().getString() + " au fost resetate!")), true);
                ModNetwork.sendToPlayer(new PacketSyncFarmerStats(1, 0, 0, 0, 0, 0.0, 0), target);
            });
            return 1;
        })))).then(Commands.literal((String)"resetall").executes(context -> {
            JobDatabase.resetAllProgress().thenAccept(v -> {
                ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)"\u00a7a[Farmer] Toate datele de progres/XP pentru toti jucatorii au fost resetate!"), true);
                for (ServerPlayer onlinePlayer : ((CommandSourceStack)context.getSource()).getServer().getPlayerList().getPlayers()) {
                    ModNetwork.sendToPlayer(new PacketSyncFarmerStats(1, 0, 0, 0, 0, 0.0, 0), onlinePlayer);
                }
            });
            return 1;
        })));
    }

    private static /* synthetic */ Component lambda$onRegisterCommands$52(String finalPlant, int val) {
        return Component.literal((String)("\u00a7a[Farmer] XP-ul pentru '" + finalPlant + "' a fost setat la: " + val + " XP"));
    }

    private static /* synthetic */ Component lambda$onRegisterCommands$40(String finalPlant, double val) {
        return Component.literal((String)("\u00a7a[Farmer] Pretul pentru '" + finalPlant + "' a fost setat la: " + EconomyConfig.formatMoney(val) + " Lei"));
    }
}
