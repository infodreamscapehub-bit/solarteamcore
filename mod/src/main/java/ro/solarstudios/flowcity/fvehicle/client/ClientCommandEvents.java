package ro.solarstudios.flowcity.fvehicle.client;

import ro.solarstudios.flowcity.fvehicle.client.culling.VehicleCullingCommand;
import ro.solarstudios.flowcity.fvehicle.debug.GeoDebugCommand;
import ro.solarstudios.flowcity.fvehicle.debug.HudDebugCommand;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="flowcitycore", value={Dist.CLIENT})
public class ClientCommandEvents {
    @SubscribeEvent
    public static void onRegisterClientCommands(RegisterClientCommandsEvent event) {
        GeoDebugCommand.register((CommandDispatcher<CommandSourceStack>)event.getDispatcher());
        HudDebugCommand.register((CommandDispatcher<CommandSourceStack>)event.getDispatcher());
        VehicleCullingCommand.register((CommandDispatcher<CommandSourceStack>)event.getDispatcher());
    }
}
