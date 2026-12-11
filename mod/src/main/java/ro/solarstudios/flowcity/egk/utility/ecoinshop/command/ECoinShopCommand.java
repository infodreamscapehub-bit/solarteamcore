package ro.solarstudios.flowcity.egk.utility.ecoinshop.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.ECoinShopPermissions;
import ro.solarstudios.flowcity.egk.utility.ecoinshop.network.ECoinShopNetwork;

public final class ECoinShopCommand {
    private ECoinShopCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal((String)"ecoinshop").executes(c -> {
            ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
            ECoinShopNetwork.sendSnapshot(p, 0, false);
            return 1;
        })).then(((LiteralArgumentBuilder)Commands.literal((String)"admin").requires(s -> {
            ServerPlayer p;
            Entity patt788$temp;
            return s.getEntity() == null || (patt788$temp = s.getEntity()) instanceof ServerPlayer && ECoinShopPermissions.admin(p = (ServerPlayer)patt788$temp);
        })).executes(c -> {
            ServerPlayer p = ((CommandSourceStack)c.getSource()).getPlayerOrException();
            ECoinShopNetwork.sendSnapshot(p, 0, true);
            return 1;
        })));
    }
}
