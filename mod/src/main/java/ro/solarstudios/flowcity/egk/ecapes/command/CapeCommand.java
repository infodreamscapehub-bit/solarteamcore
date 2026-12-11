package ro.solarstudios.flowcity.egk.ecapes.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import ro.solarstudios.flowcity.egk.ecapes.network.ModNetwork;
import ro.solarstudios.flowcity.egk.ecapes.network.packet.S2C_OpenCapesGuiPacket;

@Mod.EventBusSubscriber(modid="flowcitycore")
public class CapeCommand {
    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher dispatcher = event.getDispatcher();
        dispatcher.register((LiteralArgumentBuilder)Commands.literal((String)"capes").executes(ctx -> {
            Entity patt884$temp = ((CommandSourceStack)ctx.getSource()).getEntity();
            if (patt884$temp instanceof ServerPlayer) {
                ServerPlayer player = (ServerPlayer)patt884$temp;
                ModNetwork.sendToPlayer(new S2C_OpenCapesGuiPacket(), player);
            }
            return 1;
        }));
    }
}
