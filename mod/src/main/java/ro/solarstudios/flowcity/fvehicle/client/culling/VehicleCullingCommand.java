package ro.solarstudios.flowcity.fvehicle.client.culling;

import ro.solarstudios.flowcity.fvehicle.Config;
import ro.solarstudios.flowcity.fvehicle.client.culling.VehicleCullingManager;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(value=Dist.CLIENT)
public class VehicleCullingCommand {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal((String)"vculling").executes(context -> {
            VehicleCullingCommand.sendHelp((CommandSourceStack)context.getSource());
            return 1;
        })).then(Commands.literal((String)"status").executes(context -> {
            VehicleCullingCommand.sendStatus((CommandSourceStack)context.getSource());
            return 1;
        }))).then(Commands.literal((String)"toggle").executes(context -> {
            VehicleCullingManager.runtimeDisabled = !VehicleCullingManager.runtimeDisabled;
            VehicleCullingManager.resetCache();
            boolean active = !VehicleCullingManager.runtimeDisabled && (Boolean)Config.CLIENT.enableCulling.get() != false;
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)"[Vehicle Culling] Sistemul este acum: ").append((Component)Component.literal((String)(active ? "ACTIVAT (Optimizare pornita)" : "DEZACTIVAT (Se randeaza tot)")).withStyle(active ? ChatFormatting.GREEN : ChatFormatting.RED)), false);
            return 1;
        }))).then(Commands.literal((String)"distance").then(Commands.argument((String)"blocks", (ArgumentType)IntegerArgumentType.integer((int)16, (int)256)).executes(context -> {
            int dist = IntegerArgumentType.getInteger((CommandContext)context, (String)"blocks");
            Config.CLIENT.cullingMaxDistance.set(dist);
            VehicleCullingManager.resetCache();
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)("[Vehicle Culling] Distanta maxima a fost setata la: " + dist + " blocuri.")).withStyle(ChatFormatting.YELLOW), false);
            return 1;
        })))).then(Commands.literal((String)"reset").executes(context -> {
            VehicleCullingManager.resetCache();
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal((String)"[Vehicle Culling] Cache-ul de vizibilitate a fost resetat.").withStyle(ChatFormatting.AQUA), false);
            return 1;
        })));
    }

    private static void sendHelp(CommandSourceStack source) {
        source.sendSuccess(() -> Component.literal((String)"=== Comenzi Vehicle Culling ===").withStyle(ChatFormatting.GOLD), false);
        source.sendSuccess(() -> Component.literal((String)"/vculling status - Afiseaza statisticile curente (FPS, masini randate vs ascunse)").withStyle(ChatFormatting.YELLOW), false);
        source.sendSuccess(() -> Component.literal((String)"/vculling toggle - Activeaza / dezactiveaza culling-ul instant").withStyle(ChatFormatting.YELLOW), false);
        source.sendSuccess(() -> Component.literal((String)"/vculling distance <16-256> - Schimba distanta maxima de randare").withStyle(ChatFormatting.YELLOW), false);
        source.sendSuccess(() -> Component.literal((String)"/vculling reset - Reseteaza cache-ul de ocluzie").withStyle(ChatFormatting.YELLOW), false);
    }

    private static void sendStatus(CommandSourceStack source) {
        boolean systemActive = !VehicleCullingManager.runtimeDisabled && (Boolean)Config.CLIENT.enableCulling.get() != false;
        boolean occlusionActive = systemActive && (Boolean)Config.CLIENT.enableOcclusionCulling.get() != false;
        boolean distanceActive = systemActive && (Boolean)Config.CLIENT.enableDistanceCulling.get() != false;
        int maxDist = (Integer)Config.CLIENT.cullingMaxDistance.get();
        source.sendSuccess(() -> Component.literal((String)"=== Statistici Vehicle Culling ===").withStyle(ChatFormatting.GOLD), false);
        source.sendSuccess(() -> Component.literal((String)"Stare sistem: ").append((Component)Component.literal((String)(systemActive ? "ACTIVAT" : "DEZACTIVAT")).withStyle(systemActive ? ChatFormatting.GREEN : ChatFormatting.RED)), false);
        source.sendSuccess(() -> Component.literal((String)"Ocluzie (blocuri/cladiri): ").append((Component)Component.literal((String)(occlusionActive ? "ON" : "OFF")).withStyle(occlusionActive ? ChatFormatting.GREEN : ChatFormatting.DARK_GRAY)), false);
        source.sendSuccess(() -> Component.literal((String)"Distanta maxima: ").append((Component)Component.literal((String)(distanceActive ? maxDist + " blocuri (ON)" : "OFF")).withStyle(distanceActive ? ChatFormatting.GREEN : ChatFormatting.DARK_GRAY)), false);
        source.sendSuccess(() -> Component.literal((String)"---------------------------------").withStyle(ChatFormatting.GRAY), false);
        source.sendSuccess(() -> Component.literal((String)("Total vehicule in camp vizual: " + VehicleCullingManager.statTotal)).withStyle(ChatFormatting.WHITE), false);
        source.sendSuccess(() -> Component.literal((String)("Vehicule randate pe ecran: " + VehicleCullingManager.statRendered)).withStyle(ChatFormatting.GREEN), false);
        source.sendSuccess(() -> Component.literal((String)("Vehicule ascunse dupa cladiri/ziduri: " + VehicleCullingManager.statOccluded)).withStyle(ChatFormatting.RED), false);
        source.sendSuccess(() -> Component.literal((String)("Vehicule oprite de distanta: " + VehicleCullingManager.statDistanceCulled)).withStyle(ChatFormatting.YELLOW), false);
    }
}
