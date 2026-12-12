package ro.solarstudios.flowcity.egk.jobs.hoteon.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.registries.ForgeRegistries;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.network.packet.PacketShowNotification;
import ro.solarstudios.flowcity.egk.jobs.hoteon.command.EonLocationManager;
import ro.solarstudios.flowcity.egk.jobs.hoteon.network.ModMessages;
import ro.solarstudios.flowcity.egk.jobs.hoteon.network.packet.OpenLocationScreenPacket;
import ro.solarstudios.flowcity.egk.jobs.hoteon.network.packet.OpenLootScreenPacket;
import ro.solarstudios.flowcity.egk.jobs.hoteon.network.packet.OpenThiefScreenPacket;
import ro.solarstudios.flowcity.egk.jobs.hoteon.network.packet.ThiefActionPacket;

public class ModCommands {
    public static final ItemStack[] customLoots = new ItemStack[5];

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal((String)"hoteon").requires(source -> ((net.minecraft.commands.CommandSourceStack)source).hasPermission(2))).then(Commands.literal((String)"test").then(Commands.argument((String)"minigame", (ArgumentType)StringArgumentType.word()).suggests((context, builder) -> SharedSuggestionProvider.suggest((String[])new String[]{"fire", "procesor", "hdd", "bobina", "baterie", "gui1", "gui2", "gui3", "gui4", "gui5"}, (SuggestionsBuilder)builder)).executes(context -> ModCommands.openTestGui((CommandSourceStack)context.getSource(), StringArgumentType.getString((CommandContext)context, (String)"minigame")))))).then(Commands.literal((String)"loot").executes(context -> ModCommands.openLootGui((CommandSourceStack)context.getSource())))).then(((LiteralArgumentBuilder)Commands.literal((String)"location").executes(context -> ModCommands.openLocationGui((CommandSourceStack)context.getSource()))).then(Commands.literal((String)"add").then(((RequiredArgumentBuilder)Commands.argument((String)"guiType", (ArgumentType)StringArgumentType.word()).suggests((context, builder) -> SharedSuggestionProvider.suggest((String[])new String[]{"gui1", "gui2", "gui3", "gui4", "gui5", "random"}, (SuggestionsBuilder)builder)).then(Commands.argument((String)"name", (ArgumentType)StringArgumentType.word()).executes(context -> ModCommands.addEonLocation((CommandSourceStack)context.getSource(), StringArgumentType.getString((CommandContext)context, (String)"guiType"), 600, StringArgumentType.getString((CommandContext)context, (String)"name"))))).then(Commands.argument((String)"cooldownSeconds", (ArgumentType)IntegerArgumentType.integer((int)1)).then(Commands.argument((String)"name", (ArgumentType)StringArgumentType.word()).executes(context -> ModCommands.addEonLocation((CommandSourceStack)context.getSource(), StringArgumentType.getString((CommandContext)context, (String)"guiType"), IntegerArgumentType.getInteger((CommandContext)context, (String)"cooldownSeconds"), StringArgumentType.getString((CommandContext)context, (String)"name")))))))));
    }

    private static int openLocationGui(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure((Component)Component.literal((String)"Doar jucatorii pot executa aceasta comanda!"));
            return 0;
        }
        ModMessages.sendToPlayer(new OpenLocationScreenPacket(EonLocationManager.getLocations()), player);
        ModNetwork.sendToPlayer(new PacketShowNotification("Deschidem lista de locatii hacking...", false), player);
        return 1;
    }

    private static int addEonLocation(CommandSourceStack source, String guiType, int cooldownSeconds, String name) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure((Component)Component.literal((String)"Doar jucatorii pot executa aceasta comanda!"));
            return 0;
        }
        int typeIdx = 0;
        String normType = guiType.toLowerCase();
        if (normType.equals("gui2")) {
            typeIdx = 1;
        } else if (normType.equals("gui3")) {
            typeIdx = 2;
        } else if (normType.equals("gui4")) {
            typeIdx = 3;
        } else if (normType.equals("gui5")) {
            typeIdx = 4;
        } else if (normType.equals("random")) {
            typeIdx = 5;
        }
        HitResult hit = player.pick(5.0, 1.0f, false);
        if (hit.getType() != HitResult.Type.BLOCK) {
            source.sendFailure((Component)Component.literal((String)"Trebuie sa te uiti la un bloc pentru a-l adauga!"));
            return 0;
        }
        BlockHitResult blockHit = (BlockHitResult)hit;
        BlockPos pos = blockHit.getBlockPos();
        String blockId = ForgeRegistries.BLOCKS.getKey(player.level().getBlockState(pos).getBlock()).toString();
        String dimension = player.level().dimension().location().toString();
        EonLocationManager.EonLocation newLoc = new EonLocationManager.EonLocation(name, typeIdx, pos.getX(), pos.getY(), pos.getZ(), blockId, cooldownSeconds, dimension);
        EonLocationManager.addLocation(newLoc);
        String msg = String.format("Locatie adaugata: %s (%s) la [%d, %d, %d] in %s cu CD %ds.", name, guiType, pos.getX(), pos.getY(), pos.getZ(), dimension, cooldownSeconds);
        ModNetwork.sendToPlayer(new PacketShowNotification(msg, false), player);
        return 1;
    }

    private static int openLootGui(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure((Component)Component.literal((String)"Doar jucatorii pot executa aceasta comanda!"));
            return 0;
        }
        ModMessages.sendToPlayer(new OpenLootScreenPacket(), player);
        ModNetwork.sendToPlayer(new PacketShowNotification("Deschidem configuratorul de loot...", false), player);
        return 1;
    }

    private static int openTestGui(CommandSourceStack source, String minigameType) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure((Component)Component.literal((String)"Doar jucatorii pot executa aceasta comanda!"));
            return 0;
        }
        int typeOrdinal = 0;
        String normalized = minigameType.toLowerCase();
        if (normalized.equals("procesor") || normalized.equals("gui2")) {
            typeOrdinal = 1;
        } else if (normalized.equals("hdd") || normalized.equals("gui3")) {
            typeOrdinal = 2;
        } else if (normalized.equals("bobina") || normalized.equals("gui4")) {
            typeOrdinal = 3;
        } else if (normalized.equals("baterie") || normalized.equals("gui5")) {
            typeOrdinal = 4;
        }
        ThiefActionPacket.startSession(player, player.blockPosition());
        ModMessages.sendToPlayer(new OpenThiefScreenPacket(player.blockPosition(), typeOrdinal), player);
        ModNetwork.sendToPlayer(new PacketShowNotification("Deschidem GUI de test pentru tipul: " + normalized, false), player);
        return 1;
    }

    static {
        for (int i = 0; i < 5; ++i) {
            ModCommands.customLoots[i] = ItemStack.EMPTY;
        }
    }
}
