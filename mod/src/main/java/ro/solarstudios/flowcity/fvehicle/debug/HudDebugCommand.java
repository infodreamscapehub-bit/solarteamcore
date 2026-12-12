package ro.solarstudios.flowcity.fvehicle.debug;

import ro.solarstudios.flowcity.fvehicle.debug.HudDebugValues;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

public class HudDebugCommand {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal((String)"vhuddebug").requires(source -> source.hasPermission(2))).then(((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal((String)"speedo").then(Commands.literal((String)"x").then(Commands.argument((String)"val", (ArgumentType)IntegerArgumentType.integer()).executes(c -> {
            HudDebugValues.speedoX = IntegerArgumentType.getInteger((CommandContext)c, (String)"val");
            return 1;
        })))).then(Commands.literal((String)"y").then(Commands.argument((String)"val", (ArgumentType)IntegerArgumentType.integer()).executes(c -> {
            HudDebugValues.speedoY = IntegerArgumentType.getInteger((CommandContext)c, (String)"val");
            return 1;
        })))).then(Commands.literal((String)"bgx").then(Commands.argument((String)"val", (ArgumentType)IntegerArgumentType.integer()).executes(c -> {
            HudDebugValues.speedoBgOffX = IntegerArgumentType.getInteger((CommandContext)c, (String)"val");
            return 1;
        })))).then(Commands.literal((String)"bgy").then(Commands.argument((String)"val", (ArgumentType)IntegerArgumentType.integer()).executes(c -> {
            HudDebugValues.speedoBgOffY = IntegerArgumentType.getInteger((CommandContext)c, (String)"val");
            return 1;
        })))).then(Commands.literal((String)"scale").then(Commands.argument((String)"val", (ArgumentType)FloatArgumentType.floatArg()).executes(c -> {
            HudDebugValues.speedoScale = FloatArgumentType.getFloat((CommandContext)c, (String)"val");
            return 1;
        })))).then(Commands.literal((String)"bgw").then(Commands.argument((String)"val", (ArgumentType)FloatArgumentType.floatArg()).executes(c -> {
            HudDebugValues.speedoBgScaleW = FloatArgumentType.getFloat((CommandContext)c, (String)"val");
            return 1;
        })))).then(Commands.literal((String)"bgh").then(Commands.argument((String)"val", (ArgumentType)FloatArgumentType.floatArg()).executes(c -> {
            HudDebugValues.speedoBgScaleH = FloatArgumentType.getFloat((CommandContext)c, (String)"val");
            return 1;
        })))).then(Commands.literal((String)"opacity").then(Commands.argument((String)"val", (ArgumentType)FloatArgumentType.floatArg((float)0.0f, (float)1.0f)).executes(c -> {
            HudDebugValues.speedoBgOpacity = FloatArgumentType.getFloat((CommandContext)c, (String)"val");
            return 1;
        })))).then(Commands.literal((String)"bg").then(Commands.argument((String)"hex", (ArgumentType)StringArgumentType.greedyString()).executes(c -> {
            String input = StringArgumentType.getString((CommandContext)c, (String)"hex");
            HudDebugValues.speedoBgColor = HudDebugCommand.parseColor(input, HudDebugValues.speedoBgColor);
            ((CommandSourceStack)c.getSource()).sendSuccess(() -> Component.literal((String)("Speedo BG Color set to: " + Integer.toHexString(HudDebugValues.speedoBgColor))), false);
            return 1;
        })))).then(Commands.literal((String)"outline").then(Commands.argument((String)"hex", (ArgumentType)StringArgumentType.greedyString()).executes(c -> {
            String input = StringArgumentType.getString((CommandContext)c, (String)"hex");
            HudDebugValues.speedoOutlineColor = HudDebugCommand.parseColor(input, HudDebugValues.speedoOutlineColor);
            ((CommandSourceStack)c.getSource()).sendSuccess(() -> Component.literal((String)("Speedo Outline Color set to: " + Integer.toHexString(HudDebugValues.speedoOutlineColor))), false);
            return 1;
        }))))).then(((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal((String)"fuel").then(Commands.literal((String)"x").then(Commands.argument((String)"val", (ArgumentType)IntegerArgumentType.integer()).executes(c -> {
            HudDebugValues.fuelX = IntegerArgumentType.getInteger((CommandContext)c, (String)"val");
            return 1;
        })))).then(Commands.literal((String)"y").then(Commands.argument((String)"val", (ArgumentType)IntegerArgumentType.integer()).executes(c -> {
            HudDebugValues.fuelY = IntegerArgumentType.getInteger((CommandContext)c, (String)"val");
            return 1;
        })))).then(Commands.literal((String)"bgx").then(Commands.argument((String)"val", (ArgumentType)IntegerArgumentType.integer()).executes(c -> {
            HudDebugValues.fuelBgOffX = IntegerArgumentType.getInteger((CommandContext)c, (String)"val");
            return 1;
        })))).then(Commands.literal((String)"bgy").then(Commands.argument((String)"val", (ArgumentType)IntegerArgumentType.integer()).executes(c -> {
            HudDebugValues.fuelBgOffY = IntegerArgumentType.getInteger((CommandContext)c, (String)"val");
            return 1;
        })))).then(Commands.literal((String)"scale").then(Commands.argument((String)"val", (ArgumentType)FloatArgumentType.floatArg()).executes(c -> {
            HudDebugValues.fuelScale = FloatArgumentType.getFloat((CommandContext)c, (String)"val");
            return 1;
        })))).then(Commands.literal((String)"bgw").then(Commands.argument((String)"val", (ArgumentType)FloatArgumentType.floatArg()).executes(c -> {
            HudDebugValues.fuelBgScaleW = FloatArgumentType.getFloat((CommandContext)c, (String)"val");
            return 1;
        })))).then(Commands.literal((String)"bgh").then(Commands.argument((String)"val", (ArgumentType)FloatArgumentType.floatArg()).executes(c -> {
            HudDebugValues.fuelBgScaleH = FloatArgumentType.getFloat((CommandContext)c, (String)"val");
            return 1;
        })))).then(Commands.literal((String)"bg").then(Commands.argument((String)"hex", (ArgumentType)StringArgumentType.greedyString()).executes(c -> {
            String input = StringArgumentType.getString((CommandContext)c, (String)"hex");
            HudDebugValues.fuelBgColor = HudDebugCommand.parseColor(input, HudDebugValues.fuelBgColor);
            ((CommandSourceStack)c.getSource()).sendSuccess(() -> Component.literal((String)("Fuel BG Color set to: " + Integer.toHexString(HudDebugValues.fuelBgColor))), false);
            return 1;
        })))).then(Commands.literal((String)"outline").then(Commands.argument((String)"hex", (ArgumentType)StringArgumentType.greedyString()).executes(c -> {
            String input = StringArgumentType.getString((CommandContext)c, (String)"hex");
            HudDebugValues.fuelOutlineColor = HudDebugCommand.parseColor(input, HudDebugValues.fuelOutlineColor);
            ((CommandSourceStack)c.getSource()).sendSuccess(() -> Component.literal((String)("Fuel Outline Color set to: " + Integer.toHexString(HudDebugValues.fuelOutlineColor))), false);
            return 1;
        }))))).then(Commands.literal((String)"reset").executes(c -> {
            HudDebugValues.reset();
            ((CommandSourceStack)c.getSource()).sendSuccess(() -> Component.literal((String)"HUD Debug Reset."), false);
            return 1;
        }))).then(Commands.literal((String)"copy").executes(c -> {
            String code = HudDebugValues.getAsCode();
            ((CommandSourceStack)c.getSource()).sendSuccess(() -> Component.literal((String)"Values exported to console!"), false);
            System.out.println("=== HUD DEBUG EXPORT ===\n" + code + "\n======================");
            return 1;
        })));
    }

    private static int parseColor(String hex, int fallback) {
        try {
            if (((String)hex).startsWith("#")) {
                hex = ((String)hex).substring(1);
            }
            if (((String)hex).length() == 6) {
                hex = "FF" + (String)hex;
            }
            return (int)Long.parseLong((String)hex, 16);
        }
        catch (Exception e) {
            return fallback;
        }
    }
}
