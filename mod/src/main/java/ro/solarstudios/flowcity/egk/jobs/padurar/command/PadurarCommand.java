package ro.solarstudios.flowcity.egk.jobs.padurar.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import java.util.ArrayList;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.util.JobBoostHelper;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.EconomyConfig;
import ro.solarstudios.flowcity.egk.jobs.padurar.logic.PadurarRouteManager;
import ro.solarstudios.flowcity.egk.jobs.padurar.logic.PadurarZone;
import ro.solarstudios.flowcity.egk.jobs.padurar.logic.PadurarZoneManager;
import ro.solarstudios.flowcity.egk.jobs.padurar.network.packet.PacketOpenPadurarAdminGui;
import ro.solarstudios.flowcity.egk.jobs.padurar.network.packet.PacketOpenPadurarDeliveryGui;
import ro.solarstudios.flowcity.egk.jobs.padurar.network.packet.PacketOpenPadurarGui;
import ro.solarstudios.flowcity.egk.jobs.padurar.network.packet.PacketOpenPadurarPayoutGui;

@Mod.EventBusSubscriber(modid="flowcitycore")
public class PadurarCommand {
    private static final Map<UUID, BlockPos> pos1Map = new ConcurrentHashMap<UUID, BlockPos>();
    private static final Map<UUID, BlockPos> pos2Map = new ConcurrentHashMap<UUID, BlockPos>();

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() != null) {
            UUID uuid = event.getEntity().getUUID();
            pos1Map.remove(uuid);
            pos2Map.remove(uuid);
        }
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher dispatcher = event.getDispatcher();
        dispatcher.register((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal((String)"padurar").then(((LiteralArgumentBuilder)Commands.literal((String)"admin").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).executes(context -> {
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            ArrayList<JobDatabase.PadurarZoneData> zoneData = new ArrayList<JobDatabase.PadurarZoneData>();
            for (PadurarZone padurarZone : PadurarZoneManager.getZones()) {
                zoneData.add(new JobDatabase.PadurarZoneData(padurarZone.getName(), padurarZone.getWorld(), padurarZone.getX1(), padurarZone.getY1(), padurarZone.getZ1(), padurarZone.getX2(), padurarZone.getY2(), padurarZone.getZ2()));
            }
            ArrayList<JobDatabase.StationData> stationData = new ArrayList<JobDatabase.StationData>();
            for (PadurarZoneManager.Station s : PadurarZoneManager.getStations().values()) {
                stationData.add(new JobDatabase.StationData(s.name, s.type, s.world, s.x, s.y, s.z, s.yaw));
            }
            ArrayList<String> arrayList = new ArrayList<String>(PadurarZoneManager.getAllowedWoodTypes());
            ModNetwork.sendToPlayer(new PacketOpenPadurarAdminGui(zoneData, stationData, arrayList, EconomyConfig.getPadurarMoneyPerLog(), EconomyConfig.getPadurarXpPerLog(), EconomyConfig.getPadurarLevelConfigs()), player);
            return 1;
        }))).then(((LiteralArgumentBuilder)Commands.literal((String)"pos1").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).executes(context -> {
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            BlockPos pos = player.blockPosition();
            pos1Map.put(player.getUUID(), pos);
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("Pozitia 1 setata la X: " + pos.getX() + ", Y: " + pos.getY() + ", Z: " + pos.getZ())), true);
            return 1;
        }))).then(((LiteralArgumentBuilder)Commands.literal((String)"pos2").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).executes(context -> {
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            BlockPos pos = player.blockPosition();
            pos2Map.put(player.getUUID(), pos);
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("Pozitia 2 setata la X: " + pos.getX() + ", Y: " + pos.getY() + ", Z: " + pos.getZ())), true);
            return 1;
        }))).then(((LiteralArgumentBuilder)Commands.literal((String)"open").then(((RequiredArgumentBuilder)Commands.argument((String)"player", (ArgumentType)EntityArgument.player()).requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).executes(context -> {
            ServerPlayer player = EntityArgument.getPlayer((CommandContext)context, (String)"player");
            UUID uuid = player.getUUID();
            JobDatabase.getPadurarProgress(uuid).thenAccept(progress -> ((CommandSourceStack)context.getSource()).getServer().execute(() -> {
                boolean onDuty = PadurarRouteManager.isOnDuty(uuid);
                int maxXP = EconomyConfig.getPadurarLevelConfig((int)progress.level).xpRequired;
                double moneyPerLog = EconomyConfig.getPadurarMoneyPerLog();
                int xpPerLog = EconomyConfig.getPadurarXpPerLog();
                double levelBonus = EconomyConfig.getPadurarMoneyBonusForLevel(progress.level);
                ModNetwork.sendToPlayer(new PacketOpenPadurarGui(progress.level, progress.xp, maxXP, progress.unpaidLogs, progress.unpaidMoney, progress.unpaidXp, onDuty, progress.totalMoney, moneyPerLog, xpPerLog, levelBonus), player);
            }));
            return 1;
        }))).executes(context -> {
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            UUID uuid = player.getUUID();
            JobDatabase.getPadurarProgress(uuid).thenAccept(progress -> ((CommandSourceStack)context.getSource()).getServer().execute(() -> {
                boolean onDuty = PadurarRouteManager.isOnDuty(uuid);
                int maxXP = EconomyConfig.getPadurarLevelConfig((int)progress.level).xpRequired;
                double moneyPerLog = EconomyConfig.getPadurarMoneyPerLog();
                int xpPerLog = EconomyConfig.getPadurarXpPerLog();
                double levelBonus = EconomyConfig.getPadurarMoneyBonusForLevel(progress.level);
                ModNetwork.sendToPlayer(new PacketOpenPadurarGui(progress.level, progress.xp, maxXP, progress.unpaidLogs, progress.unpaidMoney, progress.unpaidXp, onDuty, progress.totalMoney, moneyPerLog, xpPerLog, levelBonus), player);
            }));
            return 1;
        }))).then(((LiteralArgumentBuilder)Commands.literal((String)"opendelivery").then(((RequiredArgumentBuilder)Commands.argument((String)"player", (ArgumentType)EntityArgument.player()).requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).executes(context -> {
            ServerPlayer player = EntityArgument.getPlayer((CommandContext)context, (String)"player");
            JobDatabase.getPadurarProgress(player.getUUID()).thenAccept(progress -> ((CommandSourceStack)context.getSource()).getServer().execute(() -> {
                double moneyPerLog = EconomyConfig.getPadurarMoneyPerLog();
                int xpPerLog = EconomyConfig.getPadurarXpPerLog();
                double levelBonus = EconomyConfig.getPadurarMoneyBonusForLevel(progress.level);
                ModNetwork.sendToPlayer(new PacketOpenPadurarDeliveryGui(progress.unpaidLogs, progress.unpaidMoney, progress.unpaidXp, moneyPerLog, xpPerLog, levelBonus, progress.level), player);
            }));
            return 1;
        }))).executes(context -> {
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            JobDatabase.getPadurarProgress(player.getUUID()).thenAccept(progress -> ((CommandSourceStack)context.getSource()).getServer().execute(() -> {
                double moneyPerLog = EconomyConfig.getPadurarMoneyPerLog();
                int xpPerLog = EconomyConfig.getPadurarXpPerLog();
                double levelBonus = EconomyConfig.getPadurarMoneyBonusForLevel(progress.level);
                ModNetwork.sendToPlayer(new PacketOpenPadurarDeliveryGui(progress.unpaidLogs, progress.unpaidMoney, progress.unpaidXp, moneyPerLog, xpPerLog, levelBonus, progress.level), player);
            }));
            return 1;
        }))).then(((LiteralArgumentBuilder)Commands.literal((String)"payout").then(((RequiredArgumentBuilder)Commands.argument((String)"player", (ArgumentType)EntityArgument.player()).requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).executes(context -> {
            ServerPlayer player = EntityArgument.getPlayer((CommandContext)context, (String)"player");
            JobDatabase.getPadurarProgress(player.getUUID()).thenAccept(progress -> ((CommandSourceStack)context.getSource()).getServer().execute(() -> {
                double moneyPerLog = EconomyConfig.getPadurarMoneyPerLog();
                int xpPerLog = EconomyConfig.getPadurarXpPerLog();
                double levelBonus = EconomyConfig.getPadurarMoneyBonusForLevel(progress.level);
                int boost = JobBoostHelper.getBoostPercent(player, "padurar");
                ModNetwork.sendToPlayer(new PacketOpenPadurarPayoutGui(progress.unpaidXp, progress.unpaidMoney, progress.unpaidLogs, moneyPerLog, xpPerLog, levelBonus, progress.level, boost), player);
            }));
            return 1;
        }))).executes(context -> {
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            JobDatabase.getPadurarProgress(player.getUUID()).thenAccept(progress -> ((CommandSourceStack)context.getSource()).getServer().execute(() -> {
                double moneyPerLog = EconomyConfig.getPadurarMoneyPerLog();
                int xpPerLog = EconomyConfig.getPadurarXpPerLog();
                double levelBonus = EconomyConfig.getPadurarMoneyBonusForLevel(progress.level);
                int boost = JobBoostHelper.getBoostPercent(player, "padurar");
                ModNetwork.sendToPlayer(new PacketOpenPadurarPayoutGui(progress.unpaidXp, progress.unpaidMoney, progress.unpaidLogs, moneyPerLog, xpPerLog, levelBonus, progress.level, boost), player);
            }));
            return 1;
        }))).then(((LiteralArgumentBuilder)Commands.literal((String)"setmoneyperlog").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).then(Commands.argument((String)"amount", (ArgumentType)DoubleArgumentType.doubleArg((double)0.0)).executes(context -> {
            double val = DoubleArgumentType.getDouble((CommandContext)context, (String)"amount");
            EconomyConfig.setPadurarMoneyPerLog(val);
            for (ServerPlayer sp : ((CommandSourceStack)context.getSource()).getServer().getPlayerList().getPlayers()) {
                PadurarRouteManager.syncPadurarData(sp);
            }
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("Plata Padurar a fost setata la " + val + " Lei per bustean.")), true);
            return 1;
        })))).then(((LiteralArgumentBuilder)Commands.literal((String)"setxpperlog").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).then(Commands.argument((String)"amount", (ArgumentType)IntegerArgumentType.integer((int)0)).executes(context -> {
            int val = IntegerArgumentType.getInteger((CommandContext)context, (String)"amount");
            EconomyConfig.setPadurarXpPerLog(val);
            for (ServerPlayer sp : ((CommandSourceStack)context.getSource()).getServer().getPlayerList().getPlayers()) {
                PadurarRouteManager.syncPadurarData(sp);
            }
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("XP-ul Padurar a fost setat la " + val + " XP per bustean.")), true);
            return 1;
        })))).then(((LiteralArgumentBuilder)Commands.literal((String)"addzone").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).then(((RequiredArgumentBuilder)Commands.argument((String)"name", (ArgumentType)StringArgumentType.word()).executes(context -> {
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            UUID uuid = player.getUUID();
            String name = StringArgumentType.getString((CommandContext)context, (String)"name");
            BlockPos pos1 = pos1Map.get(uuid);
            BlockPos pos2 = pos2Map.get(uuid);
            if (pos1 == null || pos2 == null) {
                ((CommandSourceStack)context.getSource()).sendFailure((Component)Component.literal((String)"Trebuie sa setezi mai intai /padurar pos1 si /padurar pos2!"));
                return 0;
            }
            int x1 = Math.min(pos1.getX(), pos2.getX());
            int y1 = Math.min(pos1.getY(), pos2.getY());
            int z1 = Math.min(pos1.getZ(), pos2.getZ());
            int x2 = Math.max(pos1.getX(), pos2.getX());
            int y2 = Math.max(pos1.getY(), pos2.getY());
            int z2 = Math.max(pos1.getZ(), pos2.getZ());
            String world = player.level().dimension().location().toString();
            PadurarZoneManager.addZone(name, world, x1, y1, z1, x2, y2, z2);
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("Zona de padure '" + name + "' a fost creata intre pos1 si pos2.")), true);
            pos1Map.remove(uuid);
            pos2Map.remove(uuid);
            return 1;
        })).then(Commands.argument((String)"x1", (ArgumentType)IntegerArgumentType.integer()).then(Commands.argument((String)"y1", (ArgumentType)IntegerArgumentType.integer()).then(Commands.argument((String)"z1", (ArgumentType)IntegerArgumentType.integer()).then(Commands.argument((String)"x2", (ArgumentType)IntegerArgumentType.integer()).then(Commands.argument((String)"y2", (ArgumentType)IntegerArgumentType.integer()).then(Commands.argument((String)"z2", (ArgumentType)IntegerArgumentType.integer()).executes(context -> {
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            String name = StringArgumentType.getString((CommandContext)context, (String)"name");
            int x1 = IntegerArgumentType.getInteger((CommandContext)context, (String)"x1");
            int y1 = IntegerArgumentType.getInteger((CommandContext)context, (String)"y1");
            int z1 = IntegerArgumentType.getInteger((CommandContext)context, (String)"z1");
            int x2 = IntegerArgumentType.getInteger((CommandContext)context, (String)"x2");
            int y2 = IntegerArgumentType.getInteger((CommandContext)context, (String)"y2");
            int z2 = IntegerArgumentType.getInteger((CommandContext)context, (String)"z2");
            String world = player.level().dimension().location().toString();
            PadurarZoneManager.addZone(name, world, x1, y1, z1, x2, y2, z2);
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("Zona de padure '" + name + "' a fost creata.")), true);
            return 1;
        })))))))))).then(((LiteralArgumentBuilder)Commands.literal((String)"delzone").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).then(Commands.argument((String)"name", (ArgumentType)StringArgumentType.word()).suggests((context, builder) -> {
            for (PadurarZone z : PadurarZoneManager.getZones()) {
                builder.suggest(z.getName());
            }
            return builder.buildFuture();
        }).executes(context -> {
            String name = StringArgumentType.getString((CommandContext)context, (String)"name");
            PadurarZoneManager.removeZone(name);
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("Zona de padure '" + name + "' a fost stearsa.")), true);
            return 1;
        })))).then(((LiteralArgumentBuilder)Commands.literal((String)"addstation").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).then(Commands.argument((String)"type", (ArgumentType)StringArgumentType.word()).suggests((context, builder) -> {
            builder.suggest("npc");
            builder.suggest("payout");
            return builder.buildFuture();
        }).then(Commands.argument((String)"name", (ArgumentType)StringArgumentType.word()).executes(context -> {
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            String type = StringArgumentType.getString((CommandContext)context, (String)"type");
            String name = StringArgumentType.getString((CommandContext)context, (String)"name");
            if (!type.equalsIgnoreCase("npc") && !type.equalsIgnoreCase("payout")) {
                ((CommandSourceStack)context.getSource()).sendFailure((Component)Component.literal((String)"Tipul de statie Padurar trebuie sa fie: npc sau payout!"));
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
            PadurarZoneManager.addStation(name, type.toUpperCase(), world, px, py, pz, yaw);
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("Statia Padurar '" + name + "' de tip " + type.toUpperCase() + " a fost creata.")), true);
            return 1;
        }))))).then(((LiteralArgumentBuilder)Commands.literal((String)"delstation").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).then(Commands.argument((String)"name", (ArgumentType)StringArgumentType.word()).suggests((context, builder) -> {
            for (PadurarZoneManager.Station s : PadurarZoneManager.getStations().values()) {
                builder.suggest(s.name);
            }
            return builder.buildFuture();
        }).executes(context -> {
            String name = StringArgumentType.getString((CommandContext)context, (String)"name");
            PadurarZoneManager.removeStation(name);
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("Statia Padurar '" + name + "' a fost stearsa.")), true);
            return 1;
        })))).then(((LiteralArgumentBuilder)Commands.literal((String)"setlevel").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).then(Commands.argument((String)"player", (ArgumentType)EntityArgument.player()).then(Commands.argument((String)"level", (ArgumentType)IntegerArgumentType.integer((int)1, (int)100)).executes(context -> {
            ServerPlayer player = EntityArgument.getPlayer((CommandContext)context, (String)"player");
            int newLevel = IntegerArgumentType.getInteger((CommandContext)context, (String)"level");
            JobDatabase.getPadurarProgress(player.getUUID()).thenAccept(progress -> JobDatabase.savePadurarProgress(player.getUUID(), newLevel, progress.xp, progress.unpaidLogs, progress.unpaidMoney, progress.unpaidXp, progress.totalMoney).thenRun(() -> ((CommandSourceStack)context.getSource()).getServer().execute(() -> {
                ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("Nivelul padurarului " + player.getName().getString() + " a fost setat la " + newLevel + ".")), true);
                PadurarRouteManager.syncPadurarData(player);
            })));
            return 1;
        })))));
    }
}
