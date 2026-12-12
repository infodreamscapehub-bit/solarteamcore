package ro.solarstudios.flowcity.egk.jobs.cavou.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import java.util.List;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import ro.solarstudios.flowcity.egk.jobs.cavou.config.ModCommonConfigs;
import ro.solarstudios.flowcity.egk.jobs.cavou.network.ClientboundOpenConfigPacket;
import ro.solarstudios.flowcity.egk.jobs.cavou.network.ClientboundOpenGraveJobScreenPacket;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;

public class CavouCommand {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal((String)"jafcavou").then(((LiteralArgumentBuilder)Commands.literal((String)"open").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).then(Commands.argument((String)"player", (ArgumentType)EntityArgument.player()).executes(context -> {
            ServerPlayer target = EntityArgument.getPlayer((CommandContext)context, (String)"player");
            UUID uuid = target.getUUID();
            MinecraftServer server = target.getServer();
            if (server != null) {
                JobDatabase.getActiveJob(uuid).thenAccept(activeJob -> server.execute(() -> {
                    ServerPlayer activeTarget = server.getPlayerList().getPlayer(uuid);
                    if (activeTarget == null) {
                        return;
                    }
                    boolean hasLicense = "spart_cavouri".equals(activeJob);
                    CompoundTag forgeData = activeTarget.getPersistentData();
                    CompoundTag persisted = forgeData.getCompound("PlayerPersisted");
                    boolean isHired = persisted.getBoolean("IsGraveRobber");
                    ModNetwork.sendToPlayer(new ClientboundOpenGraveJobScreenPacket(hasLicense, isHired, (Integer)ModCommonConfigs.ROB_START_HOUR.get(), (Integer)ModCommonConfigs.ROB_END_HOUR.get()), activeTarget);
                }));
            }
            return 1;
        })))).then(((LiteralArgumentBuilder)Commands.literal((String)"config").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).executes(context -> {
            ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayerOrException();
            UUID uuid = player.getUUID();
            MinecraftServer server = player.getServer();
            if (server != null) {
                JobDatabase.loadGraveLocations().thenAccept(locations -> server.execute(() -> {
                    ServerPlayer activePlayer = server.getPlayerList().getPlayer(uuid);
                    if (activePlayer != null) {
                        ModNetwork.sendToPlayer(new ClientboundOpenConfigPacket((List<JobDatabase.GraveLocationData>)locations), activePlayer);
                    }
                }));
            }
            return 1;
        }))).then(((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal((String)"loot").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).then(Commands.literal((String)"status").executes(context -> {
            double bronzeChance = (Double)ModCommonConfigs.BRONZE_COIN_CHANCE.get();
            int bronzeMin = (Integer)ModCommonConfigs.BRONZE_COIN_MIN.get();
            int bronzeMax = (Integer)ModCommonConfigs.BRONZE_COIN_MAX.get();
            double silverChance = (Double)ModCommonConfigs.SILVER_COIN_CHANCE.get();
            int silverMin = (Integer)ModCommonConfigs.SILVER_COIN_MIN.get();
            int silverMax = (Integer)ModCommonConfigs.SILVER_COIN_MAX.get();
            double goldChance = (Double)ModCommonConfigs.GOLD_COIN_CHANCE.get();
            int goldMin = (Integer)ModCommonConfigs.GOLD_COIN_MIN.get();
            int goldMax = (Integer)ModCommonConfigs.GOLD_COIN_MAX.get();
            double daggerChance = (Double)ModCommonConfigs.GOLDEN_DAGGER_CHANCE.get();
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.translatable((String)"command.cavou.loot_status.header"), false);
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.translatable((String)"command.cavou.loot_status.bronze", (Object[])new Object[]{bronzeChance, bronzeMin, bronzeMax}), false);
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.translatable((String)"command.cavou.loot_status.silver", (Object[])new Object[]{silverChance, silverMin, silverMax}), false);
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.translatable((String)"command.cavou.loot_status.gold", (Object[])new Object[]{goldChance, goldMin, goldMax}), false);
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.translatable((String)"command.cavou.loot_status.dagger", (Object[])new Object[]{daggerChance}), false);
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.translatable((String)"command.cavou.loot_status.gold_chain", (Object[])new Object[]{ModCommonConfigs.GOLD_CHAIN_CHANCE.get(), ModCommonConfigs.GOLD_CHAIN_MIN.get(), ModCommonConfigs.GOLD_CHAIN_MAX.get()}), false);
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.translatable((String)"command.cavou.loot_status.gold_ring", (Object[])new Object[]{ModCommonConfigs.GOLD_RING_CHANCE.get(), ModCommonConfigs.GOLD_RING_MIN.get(), ModCommonConfigs.GOLD_RING_MAX.get()}), false);
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.translatable((String)"command.cavou.loot_status.royal_crown", (Object[])new Object[]{ModCommonConfigs.ROYAL_CROWN_CHANCE.get(), ModCommonConfigs.ROYAL_CROWN_MIN.get(), ModCommonConfigs.ROYAL_CROWN_MAX.get()}), false);
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.translatable((String)"command.cavou.loot_status.silver_chain", (Object[])new Object[]{ModCommonConfigs.SILVER_CHAIN_CHANCE.get(), ModCommonConfigs.SILVER_CHAIN_MIN.get(), ModCommonConfigs.SILVER_CHAIN_MAX.get()}), false);
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.translatable((String)"command.cavou.loot_status.silver_ring", (Object[])new Object[]{ModCommonConfigs.SILVER_RING_CHANCE.get(), ModCommonConfigs.SILVER_RING_MIN.get(), ModCommonConfigs.SILVER_RING_MAX.get()}), false);
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.translatable((String)"command.cavou.loot_status.cooldown", (Object[])new Object[]{ModCommonConfigs.COOLDOWN_MINUTES.get()}), false);
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("NPC Despawn (Seconds): " + String.valueOf(ModCommonConfigs.MERCHANT_DESPAWN_SECONDS.get()))), false);
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("NPC Walk Radius (Blocks): " + String.valueOf(ModCommonConfigs.MERCHANT_WALK_RADIUS.get()))), false);
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("Ore Jaf Active: " + ModCommonConfigs.getRobberyHoursFormatted())), false);
            return 1;
        }))).then(((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal((String)"bronze").then(Commands.literal((String)"chance").then(Commands.argument((String)"valoare", (ArgumentType)DoubleArgumentType.doubleArg((double)0.0, (double)1.0)).executes(context -> {
            double val = DoubleArgumentType.getDouble((CommandContext)context, (String)"valoare");
            ModCommonConfigs.BRONZE_COIN_CHANCE.set(val);
            ModCommonConfigs.SPEC.save();
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.translatable((String)"command.cavou.loot_rate.chance_bronze", (Object[])new Object[]{val}), true);
            return 1;
        })))).then(Commands.literal((String)"min").then(Commands.argument((String)"valoare", (ArgumentType)IntegerArgumentType.integer((int)1, (int)64)).executes(context -> {
            int val = IntegerArgumentType.getInteger((CommandContext)context, (String)"valoare");
            ModCommonConfigs.BRONZE_COIN_MIN.set(val);
            ModCommonConfigs.SPEC.save();
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.translatable((String)"command.cavou.loot_rate.min_bronze", (Object[])new Object[]{val}), true);
            return 1;
        })))).then(Commands.literal((String)"max").then(Commands.argument((String)"valoare", (ArgumentType)IntegerArgumentType.integer((int)1, (int)64)).executes(context -> {
            int val = IntegerArgumentType.getInteger((CommandContext)context, (String)"valoare");
            ModCommonConfigs.BRONZE_COIN_MAX.set(val);
            ModCommonConfigs.SPEC.save();
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.translatable((String)"command.cavou.loot_rate.max_bronze", (Object[])new Object[]{val}), true);
            return 1;
        }))))).then(((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal((String)"silver").then(Commands.literal((String)"chance").then(Commands.argument((String)"valoare", (ArgumentType)DoubleArgumentType.doubleArg((double)0.0, (double)1.0)).executes(context -> {
            double val = DoubleArgumentType.getDouble((CommandContext)context, (String)"valoare");
            ModCommonConfigs.SILVER_COIN_CHANCE.set(val);
            ModCommonConfigs.SPEC.save();
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.translatable((String)"command.cavou.loot_rate.chance_silver", (Object[])new Object[]{val}), true);
            return 1;
        })))).then(Commands.literal((String)"min").then(Commands.argument((String)"valoare", (ArgumentType)IntegerArgumentType.integer((int)1, (int)64)).executes(context -> {
            int val = IntegerArgumentType.getInteger((CommandContext)context, (String)"valoare");
            ModCommonConfigs.SILVER_COIN_MIN.set(val);
            ModCommonConfigs.SPEC.save();
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.translatable((String)"command.cavou.loot_rate.min_silver", (Object[])new Object[]{val}), true);
            return 1;
        })))).then(Commands.literal((String)"max").then(Commands.argument((String)"valoare", (ArgumentType)IntegerArgumentType.integer((int)1, (int)64)).executes(context -> {
            int val = IntegerArgumentType.getInteger((CommandContext)context, (String)"valoare");
            ModCommonConfigs.SILVER_COIN_MAX.set(val);
            ModCommonConfigs.SPEC.save();
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.translatable((String)"command.cavou.loot_rate.max_silver", (Object[])new Object[]{val}), true);
            return 1;
        }))))).then(((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal((String)"gold").then(Commands.literal((String)"chance").then(Commands.argument((String)"valoare", (ArgumentType)DoubleArgumentType.doubleArg((double)0.0, (double)1.0)).executes(context -> {
            double val = DoubleArgumentType.getDouble((CommandContext)context, (String)"valoare");
            ModCommonConfigs.GOLD_COIN_CHANCE.set(val);
            ModCommonConfigs.SPEC.save();
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.translatable((String)"command.cavou.loot_rate.chance_gold", (Object[])new Object[]{val}), true);
            return 1;
        })))).then(Commands.literal((String)"min").then(Commands.argument((String)"valoare", (ArgumentType)IntegerArgumentType.integer((int)1, (int)64)).executes(context -> {
            int val = IntegerArgumentType.getInteger((CommandContext)context, (String)"valoare");
            ModCommonConfigs.GOLD_COIN_MIN.set(val);
            ModCommonConfigs.SPEC.save();
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.translatable((String)"command.cavou.loot_rate.min_gold", (Object[])new Object[]{val}), true);
            return 1;
        })))).then(Commands.literal((String)"max").then(Commands.argument((String)"valoare", (ArgumentType)IntegerArgumentType.integer((int)1, (int)64)).executes(context -> {
            int val = IntegerArgumentType.getInteger((CommandContext)context, (String)"valoare");
            ModCommonConfigs.GOLD_COIN_MAX.set(val);
            ModCommonConfigs.SPEC.save();
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.translatable((String)"command.cavou.loot_rate.max_gold", (Object[])new Object[]{val}), true);
            return 1;
        }))))).then(Commands.literal((String)"dagger").then(Commands.literal((String)"chance").then(Commands.argument((String)"valoare", (ArgumentType)DoubleArgumentType.doubleArg((double)0.0, (double)1.0)).executes(context -> {
            double val = DoubleArgumentType.getDouble((CommandContext)context, (String)"valoare");
            ModCommonConfigs.GOLDEN_DAGGER_CHANCE.set(val);
            ModCommonConfigs.SPEC.save();
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.translatable((String)"command.cavou.loot_rate.chance_dagger", (Object[])new Object[]{val}), true);
            return 1;
        }))))));
    }
}
