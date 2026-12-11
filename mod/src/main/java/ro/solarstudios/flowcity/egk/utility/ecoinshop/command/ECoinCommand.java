package ro.solarstudios.flowcity.egk.utility.ecoinshop.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.ECoinShopModels;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.ECoinShopPermissions;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.ECoinShopRepository;

public final class ECoinCommand {
    private ECoinCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal((String)"ecoins").then(((LiteralArgumentBuilder)Commands.literal((String)"balance").executes(c -> {
            ServerPlayer self = ((CommandSourceStack)c.getSource()).getPlayerOrException();
            ECoinCommand.showBalance((CommandSourceStack)c.getSource(), self);
            return 1;
        })).then(((RequiredArgumentBuilder)Commands.argument((String)"player", (ArgumentType)EntityArgument.player()).requires(ECoinCommand::canManage)).executes(c -> {
            ECoinCommand.showBalance((CommandSourceStack)c.getSource(), EntityArgument.getPlayer((CommandContext)c, (String)"player"));
            return 1;
        })))).then(ECoinCommand.mutation("give", ECoinShopRepository::give))).then(ECoinCommand.mutation("take", ECoinShopRepository::take))).then(ECoinCommand.mutation("set", ECoinShopRepository::set))).then(((LiteralArgumentBuilder)Commands.literal((String)"history").requires(ECoinCommand::canManage)).then(Commands.argument((String)"player", (ArgumentType)EntityArgument.player()).executes(c -> {
            ServerPlayer target = EntityArgument.getPlayer((CommandContext)c, (String)"player");
            ECoinShopRepository.history(target.getUUID(), 10).whenComplete((entries, error) -> ((CommandSourceStack)c.getSource()).getServer().execute(() -> {
                if (error != null) {
                    ((CommandSourceStack)c.getSource()).sendFailure((Component)Component.literal((String)"Istoricul nu a putut fi incarcat."));
                } else {
                    ((CommandSourceStack)c.getSource()).sendSuccess(() -> Component.literal((String)("Ultimele operatii E-Coin pentru " + target.getGameProfile().getName() + ":")), false);
                    for (ECoinShopModels.LedgerEntry e : entries) {
                        ((CommandSourceStack)c.getSource()).sendSuccess(() -> Component.literal((String)("#" + e.id() + " " + (e.delta() >= 0L ? "+" : "") + e.delta() + " => " + e.resultingBalance() + " [" + e.source() + "] " + e.reason())), false);
                    }
                }
            }));
            return 1;
        }))));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> mutation(String name, Mutation op) {
        RequiredArgumentBuilder amount = Commands.argument((String)"amount", (ArgumentType)LongArgumentType.longArg((long)0L));
        RequiredArgumentBuilder player = (RequiredArgumentBuilder)Commands.argument((String)"player", (ArgumentType)EntityArgument.player()).then(((RequiredArgumentBuilder)amount.executes(c -> ECoinCommand.runMutation((CommandSourceStack)c.getSource(), EntityArgument.getPlayer((CommandContext)c, (String)"player"), LongArgumentType.getLong((CommandContext)c, (String)"amount"), "", op))).then(Commands.argument((String)"reason", (ArgumentType)StringArgumentType.greedyString()).executes(c -> ECoinCommand.runMutation((CommandSourceStack)c.getSource(), EntityArgument.getPlayer((CommandContext)c, (String)"player"), LongArgumentType.getLong((CommandContext)c, (String)"amount"), StringArgumentType.getString((CommandContext)c, (String)"reason"), op))));
        return (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal((String)name).requires(ECoinCommand::canManage)).then((ArgumentBuilder)player);
    }

    private static int runMutation(CommandSourceStack source, ServerPlayer target, long amount, String reason, Mutation op) {
        String actor = source.getEntity() == null ? "CONSOLE" : source.getTextName();
        String why = reason.isBlank() ? "No reason supplied" : reason;
        op.apply(target.getUUID(), amount, actor, why).whenComplete((balance, error) -> source.getServer().execute(() -> {
            if (error != null) {
                source.sendFailure((Component)Component.literal((String)("Operatia a esuat: " + ECoinCommand.root(error).getMessage())));
            } else {
                source.sendSuccess(() -> Component.literal((String)(target.getGameProfile().getName() + " are acum " + balance + " EC.")), true);
            }
        }));
        return 1;
    }

    private static void showBalance(CommandSourceStack source, ServerPlayer target) {
        ECoinShopRepository.balance(target.getUUID()).whenComplete((balance, error) -> source.getServer().execute(() -> {
            if (error != null) {
                source.sendFailure((Component)Component.literal((String)"Sold indisponibil."));
            } else {
                source.sendSuccess(() -> Component.literal((String)(target.getGameProfile().getName() + ": " + balance + " EC")), false);
            }
        }));
    }

    private static boolean canManage(CommandSourceStack source) {
        ServerPlayer p;
        Entity entity;
        return source.getEntity() == null || (entity = source.getEntity()) instanceof ServerPlayer && ECoinShopPermissions.manageCoins(p = (ServerPlayer)entity);
    }

    private static Throwable root(Throwable t) {
        while (t.getCause() != null) {
            t = t.getCause();
        }
        return t;
    }

    @FunctionalInterface
    private static interface Mutation {
        public CompletableFuture<Long> apply(UUID var1, long var2, String var4, String var5);
    }
}
