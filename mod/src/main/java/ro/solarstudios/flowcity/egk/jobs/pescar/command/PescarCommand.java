package ro.solarstudios.flowcity.egk.jobs.pescar.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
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
import ro.solarstudios.flowcity.egk.jobs.pescar.logic.PescarRouteManager;
import ro.solarstudios.flowcity.egk.jobs.pescar.logic.PescarZone;
import ro.solarstudios.flowcity.egk.jobs.pescar.logic.PescarZoneManager;
import ro.solarstudios.flowcity.egk.jobs.pescar.network.packet.PacketOpenPescarGui;
import ro.solarstudios.flowcity.egk.jobs.pescar.network.packet.PacketOpenPescarPayoutGui;
import ro.solarstudios.flowcity.egk.jobs.pescar.network.packet.PacketRequestPescarAdminAction;

@Mod.EventBusSubscriber(modid="flowcitycore")
public class PescarCommand {
    private static final Map<UUID, BlockPos> pos1Map = new HashMap<UUID, BlockPos>();
    private static final Map<UUID, BlockPos> pos2Map = new HashMap<UUID, BlockPos>();

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher dispatcher = event.getDispatcher();
        dispatcher.register((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal((String)"pescar").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).then(((LiteralArgumentBuilder)Commands.literal((String)"pos1").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).executes(context -> {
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
        }))).then(((LiteralArgumentBuilder)Commands.literal((String)"addzone").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).then(Commands.argument((String)"name", (ArgumentType)StringArgumentType.word()).executes(context -> {
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            UUID uuid = player.getUUID();
            String name = StringArgumentType.getString((CommandContext)context, (String)"name");
            BlockPos pos1 = pos1Map.get(uuid);
            BlockPos pos2 = pos2Map.get(uuid);
            if (pos1 == null || pos2 == null) {
                ((CommandSourceStack)context.getSource()).sendFailure((Component)Component.literal((String)"Trebuie sa setezi mai intai /pescar pos1 si /pescar pos2!"));
                return 0;
            }
            int x1 = Math.min(pos1.getX(), pos2.getX());
            int y1 = Math.min(pos1.getY(), pos2.getY());
            int z1 = Math.min(pos1.getZ(), pos2.getZ());
            int x2 = Math.max(pos1.getX(), pos2.getX());
            int y2 = Math.max(pos1.getY(), pos2.getY());
            int z2 = Math.max(pos1.getZ(), pos2.getZ());
            String world = player.level().dimension().location().toString();
            PescarZoneManager.addZone(name, world, x1, y1, z1, x2, y2, z2);
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("Zona de pescuit '" + name + "' a fost creata intre pos1 si pos2.")), true);
            pos1Map.remove(uuid);
            pos2Map.remove(uuid);
            return 1;
        })))).then(((LiteralArgumentBuilder)Commands.literal((String)"delzone").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).then(Commands.argument((String)"name", (ArgumentType)StringArgumentType.word()).suggests((context, builder) -> {
            for (PescarZone z : PescarZoneManager.getZones()) {
                builder.suggest(z.getName());
            }
            return builder.buildFuture();
        }).executes(context -> {
            String name = StringArgumentType.getString((CommandContext)context, (String)"name");
            PescarZoneManager.removeZone(name);
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("Zona de pescuit '" + name + "' a fost stearsa.")), true);
            return 1;
        })))).then(((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal((String)"zone").then(Commands.literal((String)"list").executes(context -> {
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)"=== ZONE DE PESCUIT ==="), false);
            for (PescarZone z : PescarZoneManager.getZones()) {
                ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("- " + z.getName() + " in " + z.getWorld() + " (" + z.getX1() + "," + z.getY1() + "," + z.getZ1() + ") la (" + z.getX2() + "," + z.getY2() + "," + z.getZ2() + ")")), false);
            }
            return 1;
        }))).then(((LiteralArgumentBuilder)Commands.literal((String)"info").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).then(Commands.argument((String)"name", (ArgumentType)StringArgumentType.word()).suggests((context, builder) -> {
            for (PescarZone z : PescarZoneManager.getZones()) {
                builder.suggest(z.getName());
            }
            return builder.buildFuture();
        }).executes(context -> {
            String name = StringArgumentType.getString((CommandContext)context, (String)"name");
            List<JobDatabase.PescarDropData> drops = PescarZoneManager.getZoneDrops(name);
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("=== Detalii Zona: " + name + " ===")), false);
            if (drops.isEmpty()) {
                ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)"Nu sunt drop-uri configurate."), false);
            } else {
                for (JobDatabase.PescarDropData d : drops) {
                    ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("- Item: " + d.itemId + " | Pondere: " + d.weight + " | Cantitate: " + d.minQty + "-" + d.maxQty)), false);
                }
            }
            return 1;
        })))).then(((LiteralArgumentBuilder)Commands.literal((String)"adddrop").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).then(Commands.argument((String)"zone", (ArgumentType)StringArgumentType.word()).suggests((context, builder) -> {
            for (PescarZone z : PescarZoneManager.getZones()) {
                builder.suggest(z.getName());
            }
            return builder.buildFuture();
        }).then(Commands.argument((String)"itemId", (ArgumentType)StringArgumentType.string()).then(Commands.argument((String)"weight", (ArgumentType)IntegerArgumentType.integer((int)1)).then(Commands.argument((String)"minQty", (ArgumentType)IntegerArgumentType.integer((int)1)).then(Commands.argument((String)"maxQty", (ArgumentType)IntegerArgumentType.integer((int)1)).executes(context -> {
            String zone = StringArgumentType.getString((CommandContext)context, (String)"zone");
            String itemId = StringArgumentType.getString((CommandContext)context, (String)"itemId");
            int weight = IntegerArgumentType.getInteger((CommandContext)context, (String)"weight");
            int minQty = IntegerArgumentType.getInteger((CommandContext)context, (String)"minQty");
            int maxQty = IntegerArgumentType.getInteger((CommandContext)context, (String)"maxQty");
            PescarZoneManager.addZoneDrop(zone, itemId, weight, minQty, maxQty);
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("Adaugat drop " + itemId + " in zona " + zone + " (Pondere: " + weight + ", Cantitate: " + minQty + "-" + maxQty + ")")), true);
            return 1;
        })))))))).then(((LiteralArgumentBuilder)Commands.literal((String)"removedrop").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).then(Commands.argument((String)"zone", (ArgumentType)StringArgumentType.word()).suggests((context, builder) -> {
            for (PescarZone z : PescarZoneManager.getZones()) {
                builder.suggest(z.getName());
            }
            return builder.buildFuture();
        }).then(Commands.argument((String)"itemId", (ArgumentType)StringArgumentType.string()).executes(context -> {
            String zone = StringArgumentType.getString((CommandContext)context, (String)"zone");
            String itemId = StringArgumentType.getString((CommandContext)context, (String)"itemId");
            PescarZoneManager.removeZoneDrop(zone, itemId);
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("Sters drop " + itemId + " din zona " + zone)), true);
            return 1;
        })))))).then(((LiteralArgumentBuilder)Commands.literal((String)"admin").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).executes(context -> {
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            PacketRequestPescarAdminAction.syncAndOpenAdmin(player);
            return 1;
        }))).then(((LiteralArgumentBuilder)Commands.literal((String)"open").then(((RequiredArgumentBuilder)Commands.argument((String)"player", (ArgumentType)EntityArgument.player()).requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).executes(context -> {
            ServerPlayer player = EntityArgument.getPlayer((CommandContext)context, (String)"player");
            PescarCommand.openMainMenuFor(player);
            return 1;
        }))).executes(context -> {
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            PescarCommand.openMainMenuFor(player);
            return 1;
        }))).then(((LiteralArgumentBuilder)Commands.literal((String)"payout").then(((RequiredArgumentBuilder)Commands.argument((String)"player", (ArgumentType)EntityArgument.player()).requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).executes(context -> {
            ServerPlayer player = EntityArgument.getPlayer((CommandContext)context, (String)"player");
            PescarCommand.openPayoutFor(player);
            return 1;
        }))).executes(context -> {
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            PescarCommand.openPayoutFor(player);
            return 1;
        }))).then(((LiteralArgumentBuilder)Commands.literal((String)"setmoneyperfish").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).then(Commands.argument((String)"amount", (ArgumentType)DoubleArgumentType.doubleArg((double)0.0)).executes(context -> {
            double val = DoubleArgumentType.getDouble((CommandContext)context, (String)"amount");
            EconomyConfig.setPescarMoneyPerFish(val);
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("Plata Pescar a fost setata la " + val + " Lei per peste.")), true);
            return 1;
        })))).then(((LiteralArgumentBuilder)Commands.literal((String)"setxpperfish").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).then(Commands.argument((String)"amount", (ArgumentType)IntegerArgumentType.integer((int)0)).executes(context -> {
            int val = IntegerArgumentType.getInteger((CommandContext)context, (String)"amount");
            EconomyConfig.setPescarXpPerFish(val);
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("XP-ul Pescar a fost setat la " + val + " XP per peste.")), true);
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
                ((CommandSourceStack)context.getSource()).sendFailure((Component)Component.literal((String)"Tipul de statie Pescar trebuie sa fie: npc sau payout!"));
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
            PescarZoneManager.addStation(name, type.toUpperCase(), world, px, py, pz, yaw);
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("Statia Pescar '" + name + "' de tip " + type.toUpperCase() + " a fost creata la pozitia curenta.")), true);
            return 1;
        }))))).then(((LiteralArgumentBuilder)Commands.literal((String)"delstation").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).then(Commands.argument((String)"name", (ArgumentType)StringArgumentType.word()).suggests((context, builder) -> {
            for (PescarZoneManager.Station s : PescarZoneManager.getStations().values()) {
                builder.suggest(s.name);
            }
            return builder.buildFuture();
        }).executes(context -> {
            String name = StringArgumentType.getString((CommandContext)context, (String)"name");
            PescarZoneManager.removeStation(name);
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("Statia Pescar '" + name + "' a fost stearsa.")), true);
            return 1;
        }))));
    }

    private static void openMainMenuFor(ServerPlayer player) {
        UUID uuid = player.getUUID();
        JobDatabase.getPescarProgress(uuid).thenAccept(progress -> player.server.execute(() -> {
            boolean onDuty = PescarRouteManager.isOnDuty(uuid);
            int maxXP = EconomyConfig.getPescarXpRequiredForLevel(progress.level);
            double moneyPerFish = EconomyConfig.getPescarMoneyPerFish();
            int xpPerFish = EconomyConfig.getPescarXpPerFish();
            double moneyBonus = EconomyConfig.getPescarMoneyBonusForLevel(progress.level);
            ModNetwork.sendToPlayer(new PacketOpenPescarGui(progress.level, progress.xp, progress.unpaidFish, progress.unpaidMoney, progress.unpaidXp, onDuty, progress.totalMoney, maxXP, moneyPerFish, xpPerFish, moneyBonus), player);
        }));
    }

    private static void openPayoutFor(ServerPlayer player) {
        UUID uuid = player.getUUID();
        JobDatabase.getPescarProgress(uuid).thenAccept(progress -> player.server.execute(() -> {
            double moneyPerFish = EconomyConfig.getPescarMoneyPerFish();
            int xpPerFish = EconomyConfig.getPescarXpPerFish();
            double moneyBonus = EconomyConfig.getPescarMoneyBonusForLevel(progress.level);
            int boost = JobBoostHelper.getBoostPercent(player, "pescar");
            ModNetwork.sendToPlayer(new PacketOpenPescarPayoutGui(progress.unpaidXp, progress.unpaidMoney, progress.unpaidFish, moneyPerFish, xpPerFish, moneyBonus, progress.level, boost), player);
        }));
    }
}
