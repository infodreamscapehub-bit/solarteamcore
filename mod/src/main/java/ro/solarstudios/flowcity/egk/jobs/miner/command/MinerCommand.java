package ro.solarstudios.flowcity.egk.jobs.miner.command;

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
import ro.solarstudios.flowcity.egk.jobs.miner.logic.MinerRouteManager;
import ro.solarstudios.flowcity.egk.jobs.miner.logic.MinerZone;
import ro.solarstudios.flowcity.egk.jobs.miner.logic.MinerZoneManager;
import ro.solarstudios.flowcity.egk.jobs.miner.network.packet.PacketOpenMinerAdminGui;
import ro.solarstudios.flowcity.egk.jobs.miner.network.packet.PacketOpenMinerDeliveryGui;
import ro.solarstudios.flowcity.egk.jobs.miner.network.packet.PacketOpenMinerGui;
import ro.solarstudios.flowcity.egk.jobs.miner.network.packet.PacketOpenMinerPayoutGui;

@Mod.EventBusSubscriber(modid="flowcitycore")
public class MinerCommand {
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
        dispatcher.register((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal((String)"miner").then(((LiteralArgumentBuilder)Commands.literal((String)"admin").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).executes(context -> {
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            ArrayList<JobDatabase.MinerZoneData> zoneData = new ArrayList<JobDatabase.MinerZoneData>();
            for (MinerZone minerZone : MinerZoneManager.getZones()) {
                zoneData.add(new JobDatabase.MinerZoneData(minerZone.getName(), minerZone.getWorld(), minerZone.getX1(), minerZone.getY1(), minerZone.getZ1(), minerZone.getX2(), minerZone.getY2(), minerZone.getZ2()));
            }
            ArrayList<JobDatabase.StationData> stationData = new ArrayList<JobDatabase.StationData>();
            for (MinerZoneManager.Station s : MinerZoneManager.getStations().values()) {
                stationData.add(new JobDatabase.StationData(s.name, s.type, s.world, s.x, s.y, s.z, s.yaw));
            }
            ArrayList<String> arrayList = new ArrayList<String>(MinerZoneManager.getAllowedOreTypes());
            ModNetwork.sendToPlayer(new PacketOpenMinerAdminGui(zoneData, stationData, arrayList, EconomyConfig.getMinerMoneyPerOre(), EconomyConfig.getMinerXpPerOre(), EconomyConfig.getMinerLevelConfigs()), player);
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
            JobDatabase.getMinerProgress(uuid).thenAccept(progress -> ((CommandSourceStack)context.getSource()).getServer().execute(() -> {
                boolean onDuty = MinerRouteManager.isOnDuty(uuid);
                int maxXP = EconomyConfig.getMinerLevelConfig((int)progress.level).xpRequired;
                double moneyPerOre = EconomyConfig.getMinerMoneyPerOre();
                int xpPerOre = EconomyConfig.getMinerXpPerOre();
                ModNetwork.sendToPlayer(new PacketOpenMinerGui(progress.level, progress.xp, maxXP, progress.unpaidOres, progress.unpaidMoney, progress.unpaidXp, onDuty, progress.totalMoney, moneyPerOre, xpPerOre), player);
            }));
            return 1;
        }))).executes(context -> {
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            UUID uuid = player.getUUID();
            JobDatabase.getMinerProgress(uuid).thenAccept(progress -> ((CommandSourceStack)context.getSource()).getServer().execute(() -> {
                boolean onDuty = MinerRouteManager.isOnDuty(uuid);
                int maxXP = EconomyConfig.getMinerLevelConfig((int)progress.level).xpRequired;
                double moneyPerOre = EconomyConfig.getMinerMoneyPerOre();
                int xpPerOre = EconomyConfig.getMinerXpPerOre();
                ModNetwork.sendToPlayer(new PacketOpenMinerGui(progress.level, progress.xp, maxXP, progress.unpaidOres, progress.unpaidMoney, progress.unpaidXp, onDuty, progress.totalMoney, moneyPerOre, xpPerOre), player);
            }));
            return 1;
        }))).then(((LiteralArgumentBuilder)Commands.literal((String)"opendelivery").then(((RequiredArgumentBuilder)Commands.argument((String)"player", (ArgumentType)EntityArgument.player()).requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).executes(context -> {
            ServerPlayer player = EntityArgument.getPlayer((CommandContext)context, (String)"player");
            JobDatabase.getMinerProgress(player.getUUID()).thenAccept(progress -> ((CommandSourceStack)context.getSource()).getServer().execute(() -> ModNetwork.sendToPlayer(new PacketOpenMinerDeliveryGui(progress.unpaidOres, progress.unpaidMoney, progress.unpaidXp, EconomyConfig.getMinerMoneyPerOre(), EconomyConfig.getMinerXpPerOre()), player)));
            return 1;
        }))).executes(context -> {
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            JobDatabase.getMinerProgress(player.getUUID()).thenAccept(progress -> ((CommandSourceStack)context.getSource()).getServer().execute(() -> ModNetwork.sendToPlayer(new PacketOpenMinerDeliveryGui(progress.unpaidOres, progress.unpaidMoney, progress.unpaidXp, EconomyConfig.getMinerMoneyPerOre(), EconomyConfig.getMinerXpPerOre()), player)));
            return 1;
        }))).then(((LiteralArgumentBuilder)Commands.literal((String)"payout").then(((RequiredArgumentBuilder)Commands.argument((String)"player", (ArgumentType)EntityArgument.player()).requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).executes(context -> {
            ServerPlayer player = EntityArgument.getPlayer((CommandContext)context, (String)"player");
            JobDatabase.getMinerProgress(player.getUUID()).thenAccept(progress -> ((CommandSourceStack)context.getSource()).getServer().execute(() -> {
                int boost = JobBoostHelper.getBoostPercent(player, "miner");
                ModNetwork.sendToPlayer(new PacketOpenMinerPayoutGui(progress.unpaidXp, progress.unpaidMoney, progress.unpaidOres, boost), player);
            }));
            return 1;
        }))).executes(context -> {
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            JobDatabase.getMinerProgress(player.getUUID()).thenAccept(progress -> ((CommandSourceStack)context.getSource()).getServer().execute(() -> {
                int boost = JobBoostHelper.getBoostPercent(player, "miner");
                ModNetwork.sendToPlayer(new PacketOpenMinerPayoutGui(progress.unpaidXp, progress.unpaidMoney, progress.unpaidOres, boost), player);
            }));
            return 1;
        }))).then(((LiteralArgumentBuilder)Commands.literal((String)"setmoneyperore").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).then(Commands.argument((String)"amount", (ArgumentType)DoubleArgumentType.doubleArg((double)0.0)).executes(context -> {
            double val = DoubleArgumentType.getDouble((CommandContext)context, (String)"amount");
            EconomyConfig.setMinerMoneyPerOre(val);
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("Plata Miner a fost setata la " + val + " Lei per minereu.")), true);
            return 1;
        })))).then(((LiteralArgumentBuilder)Commands.literal((String)"setmoneyperlog").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).then(Commands.argument((String)"amount", (ArgumentType)DoubleArgumentType.doubleArg((double)0.0)).executes(context -> {
            double val = DoubleArgumentType.getDouble((CommandContext)context, (String)"amount");
            EconomyConfig.setMinerMoneyPerOre(val);
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("Plata Miner a fost setata la " + val + " Lei per minereu.")), true);
            return 1;
        })))).then(((LiteralArgumentBuilder)Commands.literal((String)"setxpperore").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).then(Commands.argument((String)"amount", (ArgumentType)IntegerArgumentType.integer((int)0)).executes(context -> {
            int val = IntegerArgumentType.getInteger((CommandContext)context, (String)"amount");
            EconomyConfig.setMinerXpPerOre(val);
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("XP-ul Miner a fost setat la " + val + " XP per minereu.")), true);
            return 1;
        })))).then(((LiteralArgumentBuilder)Commands.literal((String)"setxpperlog").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).then(Commands.argument((String)"amount", (ArgumentType)IntegerArgumentType.integer((int)0)).executes(context -> {
            int val = IntegerArgumentType.getInteger((CommandContext)context, (String)"amount");
            EconomyConfig.setMinerXpPerOre(val);
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("XP-ul Miner a fost setat la " + val + " XP per minereu.")), true);
            return 1;
        })))).then(((LiteralArgumentBuilder)Commands.literal((String)"addzone").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).then(((RequiredArgumentBuilder)Commands.argument((String)"name", (ArgumentType)StringArgumentType.word()).executes(context -> {
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            UUID uuid = player.getUUID();
            String name = StringArgumentType.getString((CommandContext)context, (String)"name");
            BlockPos pos1 = pos1Map.get(uuid);
            BlockPos pos2 = pos2Map.get(uuid);
            if (pos1 == null || pos2 == null) {
                ((CommandSourceStack)context.getSource()).sendFailure((Component)Component.literal((String)"Trebuie sa setezi mai intai /miner pos1 si /miner pos2!"));
                return 0;
            }
            int x1 = Math.min(pos1.getX(), pos2.getX());
            int y1 = Math.min(pos1.getY(), pos2.getY());
            int z1 = Math.min(pos1.getZ(), pos2.getZ());
            int x2 = Math.max(pos1.getX(), pos2.getX());
            int y2 = Math.max(pos1.getY(), pos2.getY());
            int z2 = Math.max(pos1.getZ(), pos2.getZ());
            String world = player.level().dimension().location().toString();
            MinerZoneManager.addZone(name, world, x1, y1, z1, x2, y2, z2);
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("Zona miniera '" + name + "' a fost creata intre pos1 si pos2.")), true);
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
            MinerZoneManager.addZone(name, world, x1, y1, z1, x2, y2, z2);
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("Zona miniera '" + name + "' a fost creata.")), true);
            return 1;
        })))))))))).then(((LiteralArgumentBuilder)Commands.literal((String)"delzone").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).then(Commands.argument((String)"name", (ArgumentType)StringArgumentType.word()).suggests((context, builder) -> {
            for (MinerZone z : MinerZoneManager.getZones()) {
                builder.suggest(z.getName());
            }
            return builder.buildFuture();
        }).executes(context -> {
            String name = StringArgumentType.getString((CommandContext)context, (String)"name");
            MinerZoneManager.removeZone(name);
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("Zona miniera '" + name + "' a fost stearsa.")), true);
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
                ((CommandSourceStack)context.getSource()).sendFailure((Component)Component.literal((String)"Tipul de statie Miner trebuie sa fie: npc sau payout!"));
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
            MinerZoneManager.addStation(name, type.toUpperCase(), world, px, py, pz, yaw);
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("Statia Miner '" + name + "' de tip " + type.toUpperCase() + " a fost creata.")), true);
            return 1;
        }))))).then(((LiteralArgumentBuilder)Commands.literal((String)"delstation").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).then(Commands.argument((String)"name", (ArgumentType)StringArgumentType.word()).suggests((context, builder) -> {
            for (MinerZoneManager.Station s : MinerZoneManager.getStations().values()) {
                builder.suggest(s.name);
            }
            return builder.buildFuture();
        }).executes(context -> {
            String name = StringArgumentType.getString((CommandContext)context, (String)"name");
            MinerZoneManager.removeStation(name);
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("Statia Miner '" + name + "' a fost stearsa.")), true);
            return 1;
        })))).then(((LiteralArgumentBuilder)Commands.literal((String)"setlevel").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).then(Commands.argument((String)"player", (ArgumentType)EntityArgument.player()).then(Commands.argument((String)"level", (ArgumentType)IntegerArgumentType.integer((int)1, (int)100)).executes(context -> {
            ServerPlayer player = EntityArgument.getPlayer((CommandContext)context, (String)"player");
            int newLevel = IntegerArgumentType.getInteger((CommandContext)context, (String)"level");
            JobDatabase.getMinerProgress(player.getUUID()).thenAccept(progress -> JobDatabase.saveMinerProgress(player.getUUID(), newLevel, progress.xp, progress.unpaidOres, progress.unpaidMoney, progress.unpaidXp, progress.totalMoney).thenRun(() -> ((CommandSourceStack)context.getSource()).getServer().execute(() -> {
                ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("Nivelul minerului " + player.getName().getString() + " a fost setat la " + newLevel + ".")), true);
                MinerRouteManager.syncMinerData(player);
            })));
            return 1;
        })))));
    }
}
