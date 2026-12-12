package ro.solarstudios.flowcity.fvehicle.debug;

import ro.solarstudios.flowcity.fvehicle.debug.GeoDebugValues;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.VehicleEntity;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;

public class GeoDebugCommand {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal((String)"vgeodebug").requires(source -> source.hasPermission(2))).then(Commands.literal((String)"x").then(Commands.argument((String)"value", (ArgumentType)FloatArgumentType.floatArg()).executes(context -> {
            GeoDebugValues.x = FloatArgumentType.getFloat((CommandContext)context, (String)"value");
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("X set to: " + GeoDebugValues.x)), false);
            return 1;
        })))).then(Commands.literal((String)"y").then(Commands.argument((String)"value", (ArgumentType)FloatArgumentType.floatArg()).executes(context -> {
            GeoDebugValues.y = FloatArgumentType.getFloat((CommandContext)context, (String)"value");
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("Y set to: " + GeoDebugValues.y)), false);
            return 1;
        })))).then(Commands.literal((String)"z").then(Commands.argument((String)"value", (ArgumentType)FloatArgumentType.floatArg()).executes(context -> {
            GeoDebugValues.z = FloatArgumentType.getFloat((CommandContext)context, (String)"value");
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("Z set to: " + GeoDebugValues.z)), false);
            return 1;
        })))).then(Commands.literal((String)"scale").then(Commands.argument((String)"value", (ArgumentType)FloatArgumentType.floatArg()).executes(context -> {
            GeoDebugValues.scale = FloatArgumentType.getFloat((CommandContext)context, (String)"value");
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("Scale set to: " + GeoDebugValues.scale)), false);
            return 1;
        })))).then(Commands.literal((String)"copy").executes(context -> {
            String code = GeoDebugValues.getAsCode();
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("Values as code (check console):\n" + code)), false);
            System.out.println("=== GECKOLIB DEBUG VALUES ===\n" + code + "\n==========================");
            return 1;
        }))).then(Commands.literal((String)"toggle").executes(context -> {
            GeoDebugValues.DEBUG_MODE = !GeoDebugValues.DEBUG_MODE;
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("Debug mode: " + GeoDebugValues.DEBUG_MODE)), false);
            return 1;
        }))).then(Commands.literal((String)"reset").executes(context -> {
            GeoDebugValues.reset();
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)"Debug target reset."), false);
            return 1;
        }))).then(Commands.literal((String)"select").executes(context -> {
            Entity patt3694$temp;
            Entity entity = ((CommandSourceStack)context.getSource()).getEntity();
            if (entity != null && (patt3694$temp = entity.getVehicle()) instanceof VehicleEntity) {
                VehicleEntity vehicle = (VehicleEntity)patt3694$temp;
                GeoDebugValues.targetUUIDToCapture = vehicle.getUUID();
                ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("Vehicle marked for selection: " + vehicle.getType().getDescriptionId())), false);
                return 1;
            }
            ((CommandSourceStack)context.getSource()).sendFailure((Component)Component.literal((String)"You must be riding a vehicle to select it!"));
            return 0;
        })));
    }
}
