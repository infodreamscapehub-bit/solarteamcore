package ro.solarstudios.flowcity.fvehicle.debug;

import ro.solarstudios.flowcity.fvehicle.debug.LiveVehicleDebug;
import ro.solarstudios.flowcity.fvehicle.entity.VehicleProperties;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.VehicleEntity;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import java.util.Locale;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public class VehicleDebugCommand {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal((String)"vdebug").requires(source -> source.hasPermission(2))).then(Commands.literal((String)"select").executes(context -> {
            Entity patt1156$temp;
            Entity entity = ((CommandSourceStack)context.getSource()).getEntity();
            if (entity != null && (patt1156$temp = entity.getVehicle()) instanceof VehicleEntity) {
                VehicleEntity vehicle = (VehicleEntity)patt1156$temp;
                LiveVehicleDebug.initForVehicle(vehicle.getType());
                ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("Editing selected: " + vehicle.getType().getDescriptionId())), false);
                return 1;
            }
            ((CommandSourceStack)context.getSource()).sendFailure((Component)Component.literal((String)"You must be riding a vehicle to select it!"));
            return 0;
        }))).then(Commands.literal((String)"body").then(Commands.argument((String)"x", (ArgumentType)DoubleArgumentType.doubleArg()).then(Commands.argument((String)"y", (ArgumentType)DoubleArgumentType.doubleArg()).then(Commands.argument((String)"z", (ArgumentType)DoubleArgumentType.doubleArg()).then(Commands.argument((String)"rx", (ArgumentType)DoubleArgumentType.doubleArg()).then(Commands.argument((String)"ry", (ArgumentType)DoubleArgumentType.doubleArg()).then(Commands.argument((String)"rz", (ArgumentType)DoubleArgumentType.doubleArg()).then(Commands.argument((String)"scale", (ArgumentType)DoubleArgumentType.doubleArg()).executes(context -> {
            if (LiveVehicleDebug.selectedType == null) {
                return VehicleDebugCommand.error((CommandContext<CommandSourceStack>)context);
            }
            LiveVehicleDebug.setBody(LiveVehicleDebug.selectedType, DoubleArgumentType.getDouble((CommandContext)context, (String)"x"), DoubleArgumentType.getDouble((CommandContext)context, (String)"y"), DoubleArgumentType.getDouble((CommandContext)context, (String)"z"), DoubleArgumentType.getDouble((CommandContext)context, (String)"rx"), DoubleArgumentType.getDouble((CommandContext)context, (String)"ry"), DoubleArgumentType.getDouble((CommandContext)context, (String)"rz"), DoubleArgumentType.getDouble((CommandContext)context, (String)"scale"));
            return VehicleDebugCommand.success((CommandContext<CommandSourceStack>)context, "Body updated.");
        })))))))))).then(Commands.literal((String)"fuel").then(Commands.argument((String)"x", (ArgumentType)DoubleArgumentType.doubleArg()).then(Commands.argument((String)"y", (ArgumentType)DoubleArgumentType.doubleArg()).then(Commands.argument((String)"z", (ArgumentType)DoubleArgumentType.doubleArg()).then(Commands.argument((String)"rx", (ArgumentType)DoubleArgumentType.doubleArg()).then(Commands.argument((String)"ry", (ArgumentType)DoubleArgumentType.doubleArg()).then(Commands.argument((String)"rz", (ArgumentType)DoubleArgumentType.doubleArg()).then(Commands.argument((String)"scale", (ArgumentType)DoubleArgumentType.doubleArg()).executes(context -> {
            if (LiveVehicleDebug.selectedType == null) {
                return VehicleDebugCommand.error((CommandContext<CommandSourceStack>)context);
            }
            LiveVehicleDebug.setFuel(LiveVehicleDebug.selectedType, DoubleArgumentType.getDouble((CommandContext)context, (String)"x"), DoubleArgumentType.getDouble((CommandContext)context, (String)"y"), DoubleArgumentType.getDouble((CommandContext)context, (String)"z"), DoubleArgumentType.getDouble((CommandContext)context, (String)"rx"), DoubleArgumentType.getDouble((CommandContext)context, (String)"ry"), DoubleArgumentType.getDouble((CommandContext)context, (String)"rz"), DoubleArgumentType.getDouble((CommandContext)context, (String)"scale"));
            return VehicleDebugCommand.success((CommandContext<CommandSourceStack>)context, "Fuel port updated.");
        })))))))))).then(Commands.literal((String)"key").then(Commands.argument((String)"x", (ArgumentType)DoubleArgumentType.doubleArg()).then(Commands.argument((String)"y", (ArgumentType)DoubleArgumentType.doubleArg()).then(Commands.argument((String)"z", (ArgumentType)DoubleArgumentType.doubleArg()).then(Commands.argument((String)"rx", (ArgumentType)DoubleArgumentType.doubleArg()).then(Commands.argument((String)"ry", (ArgumentType)DoubleArgumentType.doubleArg()).then(Commands.argument((String)"rz", (ArgumentType)DoubleArgumentType.doubleArg()).then(Commands.argument((String)"scale", (ArgumentType)DoubleArgumentType.doubleArg()).executes(context -> {
            if (LiveVehicleDebug.selectedType == null) {
                return VehicleDebugCommand.error((CommandContext<CommandSourceStack>)context);
            }
            LiveVehicleDebug.setKey(LiveVehicleDebug.selectedType, DoubleArgumentType.getDouble((CommandContext)context, (String)"x"), DoubleArgumentType.getDouble((CommandContext)context, (String)"y"), DoubleArgumentType.getDouble((CommandContext)context, (String)"z"), DoubleArgumentType.getDouble((CommandContext)context, (String)"rx"), DoubleArgumentType.getDouble((CommandContext)context, (String)"ry"), DoubleArgumentType.getDouble((CommandContext)context, (String)"rz"), DoubleArgumentType.getDouble((CommandContext)context, (String)"scale"));
            return VehicleDebugCommand.success((CommandContext<CommandSourceStack>)context, "Key port updated.");
        })))))))))).then(Commands.literal((String)"key_item").then(Commands.argument((String)"x", (ArgumentType)DoubleArgumentType.doubleArg()).then(Commands.argument((String)"y", (ArgumentType)DoubleArgumentType.doubleArg()).then(Commands.argument((String)"z", (ArgumentType)DoubleArgumentType.doubleArg()).then(Commands.argument((String)"rx", (ArgumentType)DoubleArgumentType.doubleArg()).then(Commands.argument((String)"ry", (ArgumentType)DoubleArgumentType.doubleArg()).then(Commands.argument((String)"rz", (ArgumentType)DoubleArgumentType.doubleArg()).then(Commands.argument((String)"scale", (ArgumentType)DoubleArgumentType.doubleArg()).executes(context -> {
            if (LiveVehicleDebug.selectedType == null) {
                return VehicleDebugCommand.error((CommandContext<CommandSourceStack>)context);
            }
            LiveVehicleDebug.setKeyItem(LiveVehicleDebug.selectedType, DoubleArgumentType.getDouble((CommandContext)context, (String)"x"), DoubleArgumentType.getDouble((CommandContext)context, (String)"y"), DoubleArgumentType.getDouble((CommandContext)context, (String)"z"), DoubleArgumentType.getDouble((CommandContext)context, (String)"rx"), DoubleArgumentType.getDouble((CommandContext)context, (String)"ry"), DoubleArgumentType.getDouble((CommandContext)context, (String)"rz"), DoubleArgumentType.getDouble((CommandContext)context, (String)"scale"));
            return VehicleDebugCommand.success((CommandContext<CommandSourceStack>)context, "Key item updated.");
        })))))))))).then(Commands.literal((String)"steering_wheel").then(Commands.argument((String)"x", (ArgumentType)DoubleArgumentType.doubleArg()).then(Commands.argument((String)"y", (ArgumentType)DoubleArgumentType.doubleArg()).then(Commands.argument((String)"z", (ArgumentType)DoubleArgumentType.doubleArg()).then(Commands.argument((String)"rx", (ArgumentType)DoubleArgumentType.doubleArg()).then(Commands.argument((String)"ry", (ArgumentType)DoubleArgumentType.doubleArg()).then(Commands.argument((String)"rz", (ArgumentType)DoubleArgumentType.doubleArg()).then(Commands.argument((String)"scale", (ArgumentType)DoubleArgumentType.doubleArg()).executes(context -> {
            if (LiveVehicleDebug.selectedType == null) {
                return VehicleDebugCommand.error((CommandContext<CommandSourceStack>)context);
            }
            LiveVehicleDebug.setSteeringWheel(LiveVehicleDebug.selectedType, DoubleArgumentType.getDouble((CommandContext)context, (String)"x"), DoubleArgumentType.getDouble((CommandContext)context, (String)"y"), DoubleArgumentType.getDouble((CommandContext)context, (String)"z"), DoubleArgumentType.getDouble((CommandContext)context, (String)"rx"), DoubleArgumentType.getDouble((CommandContext)context, (String)"ry"), DoubleArgumentType.getDouble((CommandContext)context, (String)"rz"), DoubleArgumentType.getDouble((CommandContext)context, (String)"scale"));
            return VehicleDebugCommand.success((CommandContext<CommandSourceStack>)context, "Steering wheel updated.");
        })))))))))).then(Commands.literal((String)"spoiler").then(Commands.argument((String)"x", (ArgumentType)DoubleArgumentType.doubleArg()).then(Commands.argument((String)"y", (ArgumentType)DoubleArgumentType.doubleArg()).then(Commands.argument((String)"z", (ArgumentType)DoubleArgumentType.doubleArg()).then(Commands.argument((String)"rx", (ArgumentType)DoubleArgumentType.doubleArg()).then(Commands.argument((String)"ry", (ArgumentType)DoubleArgumentType.doubleArg()).then(Commands.argument((String)"rz", (ArgumentType)DoubleArgumentType.doubleArg()).then(Commands.argument((String)"scale", (ArgumentType)DoubleArgumentType.doubleArg()).executes(context -> {
            if (LiveVehicleDebug.selectedType == null) {
                return VehicleDebugCommand.error((CommandContext<CommandSourceStack>)context);
            }
            LiveVehicleDebug.setSpoiler(LiveVehicleDebug.selectedType, DoubleArgumentType.getDouble((CommandContext)context, (String)"x"), DoubleArgumentType.getDouble((CommandContext)context, (String)"y"), DoubleArgumentType.getDouble((CommandContext)context, (String)"z"), DoubleArgumentType.getDouble((CommandContext)context, (String)"rx"), DoubleArgumentType.getDouble((CommandContext)context, (String)"ry"), DoubleArgumentType.getDouble((CommandContext)context, (String)"rz"), DoubleArgumentType.getDouble((CommandContext)context, (String)"scale"));
            return VehicleDebugCommand.success((CommandContext<CommandSourceStack>)context, "Spoiler updated.");
        })))))))))).then(Commands.literal((String)"trunk").then(Commands.argument((String)"x", (ArgumentType)DoubleArgumentType.doubleArg()).then(Commands.argument((String)"y", (ArgumentType)DoubleArgumentType.doubleArg()).then(Commands.argument((String)"z", (ArgumentType)DoubleArgumentType.doubleArg()).then(Commands.argument((String)"rx", (ArgumentType)DoubleArgumentType.doubleArg()).then(Commands.argument((String)"ry", (ArgumentType)DoubleArgumentType.doubleArg()).then(Commands.argument((String)"rz", (ArgumentType)DoubleArgumentType.doubleArg()).then(Commands.argument((String)"scale", (ArgumentType)DoubleArgumentType.doubleArg()).executes(context -> {
            if (LiveVehicleDebug.selectedType == null) {
                return VehicleDebugCommand.error((CommandContext<CommandSourceStack>)context);
            }
            LiveVehicleDebug.setTrunk(LiveVehicleDebug.selectedType, DoubleArgumentType.getDouble((CommandContext)context, (String)"x"), DoubleArgumentType.getDouble((CommandContext)context, (String)"y"), DoubleArgumentType.getDouble((CommandContext)context, (String)"z"), DoubleArgumentType.getDouble((CommandContext)context, (String)"rx"), DoubleArgumentType.getDouble((CommandContext)context, (String)"ry"), DoubleArgumentType.getDouble((CommandContext)context, (String)"rz"), DoubleArgumentType.getDouble((CommandContext)context, (String)"scale"));
            return VehicleDebugCommand.success((CommandContext<CommandSourceStack>)context, "Trunk handle updated.");
        })))))))))).then(Commands.literal((String)"gui").then(Commands.argument((String)"x", (ArgumentType)DoubleArgumentType.doubleArg()).then(Commands.argument((String)"y", (ArgumentType)DoubleArgumentType.doubleArg()).then(Commands.argument((String)"z", (ArgumentType)DoubleArgumentType.doubleArg()).then(Commands.argument((String)"rx", (ArgumentType)DoubleArgumentType.doubleArg()).then(Commands.argument((String)"ry", (ArgumentType)DoubleArgumentType.doubleArg()).then(Commands.argument((String)"rz", (ArgumentType)DoubleArgumentType.doubleArg()).then(Commands.argument((String)"scale", (ArgumentType)DoubleArgumentType.doubleArg()).executes(context -> {
            if (LiveVehicleDebug.selectedType == null) {
                return VehicleDebugCommand.error((CommandContext<CommandSourceStack>)context);
            }
            LiveVehicleDebug.setDisplay(LiveVehicleDebug.selectedType, DoubleArgumentType.getDouble((CommandContext)context, (String)"x"), DoubleArgumentType.getDouble((CommandContext)context, (String)"y"), DoubleArgumentType.getDouble((CommandContext)context, (String)"z"), DoubleArgumentType.getDouble((CommandContext)context, (String)"rx"), DoubleArgumentType.getDouble((CommandContext)context, (String)"ry"), DoubleArgumentType.getDouble((CommandContext)context, (String)"rz"), DoubleArgumentType.getDouble((CommandContext)context, (String)"scale"));
            return VehicleDebugCommand.success((CommandContext<CommandSourceStack>)context, "Display (GUI) updated.");
        })))))))))).then(Commands.literal((String)"held").then(Commands.argument((String)"x", (ArgumentType)DoubleArgumentType.doubleArg()).then(Commands.argument((String)"y", (ArgumentType)DoubleArgumentType.doubleArg()).then(Commands.argument((String)"z", (ArgumentType)DoubleArgumentType.doubleArg()).executes(context -> {
            if (LiveVehicleDebug.selectedType == null) {
                return VehicleDebugCommand.error((CommandContext<CommandSourceStack>)context);
            }
            LiveVehicleDebug.setHeld(LiveVehicleDebug.selectedType, DoubleArgumentType.getDouble((CommandContext)context, (String)"x"), DoubleArgumentType.getDouble((CommandContext)context, (String)"y"), DoubleArgumentType.getDouble((CommandContext)context, (String)"z"));
            return VehicleDebugCommand.success((CommandContext<CommandSourceStack>)context, "Held offset updated.");
        })))))).then(((LiteralArgumentBuilder)Commands.literal((String)"towbar").executes(context -> {
            Vec3 pos;
            if (LiveVehicleDebug.selectedType == null) {
                return VehicleDebugCommand.error((CommandContext<CommandSourceStack>)context);
            }
            VehicleProperties props = LiveVehicleDebug.getOverride(LiveVehicleDebug.selectedType);
            Vec3 vec3 = pos = props != null ? props.getTowBarPosition() : null;
            if (pos == null) {
                pos = Vec3.ZERO;
            }
            return VehicleDebugCommand.success((CommandContext<CommandSourceStack>)context, String.format(Locale.ROOT, "Tow bar position: X: %.3f, Y: %.3f, Z: %.3f", pos.x, pos.y, pos.z));
        })).then(Commands.argument((String)"x", (ArgumentType)DoubleArgumentType.doubleArg()).then(Commands.argument((String)"y", (ArgumentType)DoubleArgumentType.doubleArg()).then(Commands.argument((String)"z", (ArgumentType)DoubleArgumentType.doubleArg()).executes(context -> {
            if (LiveVehicleDebug.selectedType == null) {
                return VehicleDebugCommand.error((CommandContext<CommandSourceStack>)context);
            }
            double x = DoubleArgumentType.getDouble((CommandContext)context, (String)"x");
            double y = DoubleArgumentType.getDouble((CommandContext)context, (String)"y");
            double z = DoubleArgumentType.getDouble((CommandContext)context, (String)"z");
            LiveVehicleDebug.setTowBar(LiveVehicleDebug.selectedType, x, y, z);
            return VehicleDebugCommand.success((CommandContext<CommandSourceStack>)context, String.format(Locale.ROOT, "Tow bar updated: X: %.3f, Y: %.3f, Z: %.3f", x, y, z));
        })))))).then(((LiteralArgumentBuilder)Commands.literal((String)"tow_bar").executes(context -> {
            Vec3 pos;
            if (LiveVehicleDebug.selectedType == null) {
                return VehicleDebugCommand.error((CommandContext<CommandSourceStack>)context);
            }
            VehicleProperties props = LiveVehicleDebug.getOverride(LiveVehicleDebug.selectedType);
            Vec3 vec3 = pos = props != null ? props.getTowBarPosition() : null;
            if (pos == null) {
                pos = Vec3.ZERO;
            }
            return VehicleDebugCommand.success((CommandContext<CommandSourceStack>)context, String.format(Locale.ROOT, "Tow bar position: X: %.3f, Y: %.3f, Z: %.3f", pos.x, pos.y, pos.z));
        })).then(Commands.argument((String)"x", (ArgumentType)DoubleArgumentType.doubleArg()).then(Commands.argument((String)"y", (ArgumentType)DoubleArgumentType.doubleArg()).then(Commands.argument((String)"z", (ArgumentType)DoubleArgumentType.doubleArg()).executes(context -> {
            if (LiveVehicleDebug.selectedType == null) {
                return VehicleDebugCommand.error((CommandContext<CommandSourceStack>)context);
            }
            double x = DoubleArgumentType.getDouble((CommandContext)context, (String)"x");
            double y = DoubleArgumentType.getDouble((CommandContext)context, (String)"y");
            double z = DoubleArgumentType.getDouble((CommandContext)context, (String)"z");
            LiveVehicleDebug.setTowBar(LiveVehicleDebug.selectedType, x, y, z);
            return VehicleDebugCommand.success((CommandContext<CommandSourceStack>)context, String.format(Locale.ROOT, "Tow bar updated: X: %.3f, Y: %.3f, Z: %.3f", x, y, z));
        })))))).then(Commands.literal((String)"axle").then(Commands.argument((String)"offset", (ArgumentType)FloatArgumentType.floatArg()).executes(context -> {
            if (LiveVehicleDebug.selectedType == null) {
                return VehicleDebugCommand.error((CommandContext<CommandSourceStack>)context);
            }
            LiveVehicleDebug.setAxle(LiveVehicleDebug.selectedType, FloatArgumentType.getFloat((CommandContext)context, (String)"offset"));
            return VehicleDebugCommand.success((CommandContext<CommandSourceStack>)context, "Axle offset updated.");
        })))).then(Commands.literal((String)"axle_front").then(Commands.argument((String)"z", (ArgumentType)DoubleArgumentType.doubleArg()).executes(context -> {
            if (LiveVehicleDebug.selectedType == null) {
                return VehicleDebugCommand.error((CommandContext<CommandSourceStack>)context);
            }
            LiveVehicleDebug.setFrontAxle(LiveVehicleDebug.selectedType, DoubleArgumentType.getDouble((CommandContext)context, (String)"z"));
            return VehicleDebugCommand.success((CommandContext<CommandSourceStack>)context, "Front axle Z updated.");
        })))).then(Commands.literal((String)"axle_rear").then(Commands.argument((String)"z", (ArgumentType)DoubleArgumentType.doubleArg()).executes(context -> {
            if (LiveVehicleDebug.selectedType == null) {
                return VehicleDebugCommand.error((CommandContext<CommandSourceStack>)context);
            }
            LiveVehicleDebug.setRearAxle(LiveVehicleDebug.selectedType, DoubleArgumentType.getDouble((CommandContext)context, (String)"z"));
            return VehicleDebugCommand.success((CommandContext<CommandSourceStack>)context, "Rear axle Z updated.");
        })))).then(Commands.literal((String)"seat").then(Commands.argument((String)"index", (ArgumentType)IntegerArgumentType.integer((int)0)).then(Commands.argument((String)"x", (ArgumentType)DoubleArgumentType.doubleArg()).then(Commands.argument((String)"y", (ArgumentType)DoubleArgumentType.doubleArg()).then(Commands.argument((String)"z", (ArgumentType)DoubleArgumentType.doubleArg()).then(Commands.argument((String)"yaw", (ArgumentType)DoubleArgumentType.doubleArg()).executes(context -> {
            if (LiveVehicleDebug.selectedType == null) {
                return VehicleDebugCommand.error((CommandContext<CommandSourceStack>)context);
            }
            LiveVehicleDebug.setSeat(LiveVehicleDebug.selectedType, IntegerArgumentType.getInteger((CommandContext)context, (String)"index"), DoubleArgumentType.getDouble((CommandContext)context, (String)"x"), DoubleArgumentType.getDouble((CommandContext)context, (String)"y"), DoubleArgumentType.getDouble((CommandContext)context, (String)"z"), (float)DoubleArgumentType.getDouble((CommandContext)context, (String)"yaw"));
            return VehicleDebugCommand.success((CommandContext<CommandSourceStack>)context, "Seat updated.");
        })))))))).then(Commands.literal((String)"wheel").then(Commands.argument((String)"index", (ArgumentType)IntegerArgumentType.integer((int)0)).then(Commands.argument((String)"x", (ArgumentType)DoubleArgumentType.doubleArg()).then(Commands.argument((String)"y", (ArgumentType)DoubleArgumentType.doubleArg()).then(Commands.argument((String)"z", (ArgumentType)DoubleArgumentType.doubleArg()).then(((RequiredArgumentBuilder)Commands.argument((String)"scale", (ArgumentType)DoubleArgumentType.doubleArg()).executes(context -> {
            if (LiveVehicleDebug.selectedType == null) {
                return VehicleDebugCommand.error((CommandContext<CommandSourceStack>)context);
            }
            LiveVehicleDebug.setWheel(LiveVehicleDebug.selectedType, IntegerArgumentType.getInteger((CommandContext)context, (String)"index"), DoubleArgumentType.getDouble((CommandContext)context, (String)"x"), DoubleArgumentType.getDouble((CommandContext)context, (String)"y"), DoubleArgumentType.getDouble((CommandContext)context, (String)"z"), DoubleArgumentType.getDouble((CommandContext)context, (String)"scale"));
            return VehicleDebugCommand.success((CommandContext<CommandSourceStack>)context, "Wheel updated.");
        })).then(Commands.argument((String)"scaleY", (ArgumentType)DoubleArgumentType.doubleArg()).then(Commands.argument((String)"scaleZ", (ArgumentType)DoubleArgumentType.doubleArg()).executes(context -> {
            if (LiveVehicleDebug.selectedType == null) {
                return VehicleDebugCommand.error((CommandContext<CommandSourceStack>)context);
            }
            LiveVehicleDebug.setWheel(LiveVehicleDebug.selectedType, IntegerArgumentType.getInteger((CommandContext)context, (String)"index"), DoubleArgumentType.getDouble((CommandContext)context, (String)"x"), DoubleArgumentType.getDouble((CommandContext)context, (String)"y"), DoubleArgumentType.getDouble((CommandContext)context, (String)"z"), DoubleArgumentType.getDouble((CommandContext)context, (String)"scale"), DoubleArgumentType.getDouble((CommandContext)context, (String)"scaleY"), DoubleArgumentType.getDouble((CommandContext)context, (String)"scaleZ"));
            return VehicleDebugCommand.success((CommandContext<CommandSourceStack>)context, "Wheel updated (XYZ scale).");
        })))))))))).then(Commands.literal((String)"camera").then(Commands.argument((String)"distance", (ArgumentType)FloatArgumentType.floatArg()).then(Commands.argument((String)"yOffset", (ArgumentType)FloatArgumentType.floatArg()).executes(context -> {
            if (LiveVehicleDebug.selectedType == null) {
                return VehicleDebugCommand.error((CommandContext<CommandSourceStack>)context);
            }
            LiveVehicleDebug.setCamera(LiveVehicleDebug.selectedType, FloatArgumentType.getFloat((CommandContext)context, (String)"distance"), FloatArgumentType.getFloat((CommandContext)context, (String)"yOffset"));
            return VehicleDebugCommand.success((CommandContext<CommandSourceStack>)context, "Camera properties updated.");
        }))))).then(Commands.literal((String)"rider").then(Commands.argument((String)"scale", (ArgumentType)FloatArgumentType.floatArg((float)0.1f, (float)3.0f)).executes(context -> {
            if (LiveVehicleDebug.selectedType == null) {
                return VehicleDebugCommand.error((CommandContext<CommandSourceStack>)context);
            }
            float scale = FloatArgumentType.getFloat((CommandContext)context, (String)"scale");
            LiveVehicleDebug.setRiderScale(LiveVehicleDebug.selectedType, scale);
            return VehicleDebugCommand.success((CommandContext<CommandSourceStack>)context, "Rider scale updated to " + scale);
        })))).then(Commands.literal((String)"copy").executes(context -> {
            if (LiveVehicleDebug.selectedType == null) {
                return VehicleDebugCommand.error((CommandContext<CommandSourceStack>)context);
            }
            VehicleProperties props = LiveVehicleDebug.getOverride(LiveVehicleDebug.selectedType);
            String code = props.getAsJavaCode();
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)"Java code printed to console!"), false);
            System.out.println("=== VEHICLE PROPERTIES DATA ===\n" + code + "\n==========================");
            return 1;
        }))).then(Commands.literal((String)"reload").executes(context -> {
            if (LiveVehicleDebug.selectedType == null) {
                return VehicleDebugCommand.error((CommandContext<CommandSourceStack>)context);
            }
            LiveVehicleDebug.reloadFromDisk(LiveVehicleDebug.selectedType);
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)"Properties reloaded from JSON files!"), false);
            return 1;
        })));
    }

    private static int error(CommandContext<CommandSourceStack> context) {
        ((CommandSourceStack)context.getSource()).sendFailure((Component)Component.literal((String)"No vehicle selected! Use /vdebug select while riding one."));
        return 0;
    }

    private static int success(CommandContext<CommandSourceStack> context, String message) {
        ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)message), false);
        return 1;
    }
}
