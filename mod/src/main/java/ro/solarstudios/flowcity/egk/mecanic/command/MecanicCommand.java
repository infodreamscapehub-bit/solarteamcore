package ro.solarstudios.flowcity.egk.mecanic.command;

import ro.solarstudios.flowcity.fvehicle.entity.vehentity.PoweredVehicleEntity;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import ro.solarstudios.flowcity.maps.util.PermissionHelper;
import ro.solarstudios.flowcity.egk.mecanic.database.MecanicDatabase;
import ro.solarstudios.flowcity.egk.mecanic.logic.MechanicManager;
import ro.solarstudios.flowcity.egk.mecanic.logic.PermissionUtil;
import ro.solarstudios.flowcity.egk.mecanic.logic.PriceManager;
import ro.solarstudios.flowcity.egk.mecanic.network.ModNetwork;
import ro.solarstudios.flowcity.egk.mecanic.network.packet.S2C_OpenAdminGuiPacket;
import ro.solarstudios.flowcity.egk.mecanic.network.packet.S2C_OpenTuningGuiPacket;
import ro.solarstudios.flowcity.egk.mecanic.network.packet.S2C_ShowNotificationPacket;

@Mod.EventBusSubscriber(modid="flowcitycore")
public class MecanicCommand {
    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher dispatcher = event.getDispatcher();
        dispatcher.register((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal((String)"tuning").executes(MecanicCommand::executeSelf)).then(((LiteralArgumentBuilder)Commands.literal((String)"edit").requires(source -> MecanicCommand.hasPermission(source, "emecanic.command.edit"))).then(Commands.argument((String)"player", (ArgumentType)EntityArgument.player()).executes(MecanicCommand::executeEditPlayer)))).then(((LiteralArgumentBuilder)Commands.literal((String)"admin").requires(source -> MecanicCommand.hasPermission(source, "emecanic.command.admin"))).executes(MecanicCommand::executeAdmin))).then(((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal((String)"zone").requires(source -> MecanicCommand.hasPermission(source, "emecanic.command.admin"))).then(Commands.literal((String)"add").then(Commands.argument((String)"name", (ArgumentType)StringArgumentType.word()).then(Commands.argument((String)"radius", (ArgumentType)DoubleArgumentType.doubleArg((double)1.0)).executes(MecanicCommand::executeAddZone))))).then(Commands.literal((String)"remove").then(Commands.argument((String)"name", (ArgumentType)StringArgumentType.word()).executes(MecanicCommand::executeRemoveZone)))).then(Commands.literal((String)"list").executes(MecanicCommand::executeListZones))));
    }

    private static boolean hasPermission(CommandSourceStack source, String node) {
        Entity entity = source.getEntity();
        if (entity instanceof ServerPlayer) {
            ServerPlayer player = (ServerPlayer)entity;
            return PermissionHelper.checkPermission(player, node);
        }
        return source.hasPermission(2);
    }

    private static int executeSelf(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        return MecanicCommand.openFor(((CommandSourceStack)ctx.getSource()).getPlayerOrException());
    }

    private static int executeEditPlayer(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        return MecanicCommand.openFor(EntityArgument.getPlayer(ctx, (String)"player"));
    }

    /** Deschide meniul de tuning pentru masina jucatorului parcata pe un loc de mecanic (comanda, NPC sau garaj). */
    public static int openFor(ServerPlayer targetPlayer) {
        boolean isPoliceVehicle;
        long cooldownMillis;
        long elapsed;
        boolean mechanicOnline = false;
        for (ServerPlayer onlinePlayer : targetPlayer.server.getPlayerList().getPlayers()) {
            if (!PermissionUtil.hasExplicitPermission(onlinePlayer, "emecanic.roleplay.mechanic")) continue;
            mechanicOnline = true;
            break;
        }
        if (mechanicOnline) {
            ModNetwork.sendToPlayer(new S2C_ShowNotificationPacket("Mecanicii sunt in oras! Mergi la ei pentru roleplay.", true), targetPlayer);
            return 0;
        }
        long lastLogout = MechanicManager.getLastMechanicLogoutTime();
        if (lastLogout > 0L && (elapsed = System.currentTimeMillis() - lastLogout) < (cooldownMillis = 3600000L)) {
            long remainingSecs = (cooldownMillis - elapsed) / 1000L;
            long mins = remainingSecs / 60L;
            long secs = remainingSecs % 60L;
            String timeText = String.format("Mecanicii au plecat. Meniu disponibil in %02d:%02d.", mins, secs);
            ModNetwork.sendToPlayer(new S2C_ShowNotificationPacket(timeText, true), targetPlayer);
            return 0;
        }
        PoweredVehicleEntity vehicle = MechanicManager.getVehicleInMechanicZone((Player)targetPlayer);
        if (vehicle == null) {
            ModNetwork.sendToPlayer(new S2C_ShowNotificationPacket("Nu s-a gasit niciun vehicul pe un slot de mecanic!", true), targetPlayer);
            return 0;
        }
        if (vehicle.getPersistentData().getBoolean("IsJobVehicle") || vehicle.getPersistentData().getBoolean("IsTestDrive")) {
            ModNetwork.sendToPlayer(new S2C_ShowNotificationPacket("Nu poti modifica un vehicul de test drive!", true), targetPlayer);
            return 0;
        }
        if (targetPlayer.distanceToSqr((Entity)vehicle) > PriceManager.getMaxEditDistanceSq()) {
            ModNetwork.sendToPlayer(new S2C_ShowNotificationPacket("Esti prea departe de vehiculul din slot!", true), targetPlayer);
            return 0;
        }
        if (!MechanicManager.isVehicleOwner((Player)targetPlayer, vehicle)) {
            ModNetwork.sendToPlayer(new S2C_ShowNotificationPacket("Acest vehicul nu iti apartine!", true), targetPlayer);
            return 0;
        }
        ResourceLocation registryName = ForgeRegistries.ENTITY_TYPES.getKey((Object)vehicle.getType());
        boolean bl = isPoliceVehicle = registryName != null && registryName.getPath().contains("police") || "police".equalsIgnoreCase(vehicle.getPersistentData().getString("FactionOwner"));
        if (isPoliceVehicle && !targetPlayer.hasPermissions(2)) {
            ModNetwork.sendToPlayer(new S2C_ShowNotificationPacket("Vehiculele de politie pot fi tunate doar de catre administratori!", true), targetPlayer);
            return 0;
        }
        boolean ownerAccess = PermissionUtil.isOwnerRank(targetPlayer);
        ModNetwork.sendToPlayer(new S2C_OpenTuningGuiPacket(vehicle.getId(), PriceManager.getAllPrices(), ownerAccess), targetPlayer);
        return 1;
    }

    private static int executeAdmin(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CommandSourceStack source = (CommandSourceStack)ctx.getSource();
        ServerPlayer player = source.getPlayerOrException();
        ModNetwork.sendToPlayer(new S2C_OpenAdminGuiPacket(PriceManager.getAllPrices()), player);
        source.sendSuccess(() -> Component.literal((String)"Se deschide meniul admin...").withStyle(ChatFormatting.GREEN), false);
        return 1;
    }

    private static int executeAddZone(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CommandSourceStack source = (CommandSourceStack)ctx.getSource();
        ServerPlayer player = source.getPlayerOrException();
        String name = StringArgumentType.getString(ctx, (String)"name");
        double radius = DoubleArgumentType.getDouble(ctx, (String)"radius");
        String world = player.level().dimension().location().toString();
        double x = player.getX();
        double y = player.getY();
        double z = player.getZ();
        MechanicManager.createZone(name, world, x, y, z, radius);
        source.sendSuccess(() -> Component.literal((String)("Zona '" + name + "' a fost creata la pozitia ta cu raza de " + radius + " block-uri.")).withStyle(ChatFormatting.GREEN), true);
        return 1;
    }

    private static int executeRemoveZone(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = (CommandSourceStack)ctx.getSource();
        String name = StringArgumentType.getString(ctx, (String)"name");
        MechanicManager.deleteZone(name);
        source.sendSuccess(() -> Component.literal((String)("Zona '" + name + "' a fost stearsa.")).withStyle(ChatFormatting.GREEN), true);
        return 1;
    }

    private static int executeListZones(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = (CommandSourceStack)ctx.getSource();
        List<MecanicDatabase.MechanicZone> zones = MechanicManager.getZones();
        if (zones.isEmpty()) {
            source.sendSuccess(() -> Component.literal((String)"Nu exista nicio zona de mecanic definita!").withStyle(ChatFormatting.YELLOW), false);
            return 1;
        }
        source.sendSuccess(() -> Component.literal((String)"=== Zone de Mecanic Active ===").withStyle(ChatFormatting.GOLD), false);
        for (MecanicDatabase.MechanicZone zone : zones) {
            source.sendSuccess(() -> Component.literal((String)String.format("- %s in %s (Coords: %.1f, %.1f, %.1f, Raza: %.1f)", zone.name(), zone.world(), zone.x(), zone.y(), zone.z(), zone.radius())).withStyle(ChatFormatting.YELLOW), false);
        }
        return 1;
    }
}
