package ro.solarstudios.flowcity.fvehicle.command;

import ro.solarstudios.flowcity.fvehicle.entity.vehentity.VehicleEntity;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.Optional;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class VehicleLockCommand {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        LiteralArgumentBuilder builder = (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal((String)"vehiclelock").requires(source -> source.hasPermission(2))).executes(context -> {
            CommandSourceStack source = (CommandSourceStack)context.getSource();
            Entity patt966$temp = source.getEntity();
            if (!(patt966$temp instanceof ServerPlayer)) {
                source.sendFailure((Component)Component.literal((String)"Only players can run this command."));
                return 0;
            }
            ServerPlayer player = (ServerPlayer)patt966$temp;
            double reach = 5.0;
            Vec3 eyePos = player.getEyePosition(1.0f);
            Vec3 lookVec = player.getViewVector(1.0f);
            Vec3 endPos = eyePos.add(lookVec.x * reach, lookVec.y * reach, lookVec.z * reach);
            AABB searchBox = player.getBoundingBox().expandTowards(lookVec.scale(reach)).inflate(1.0, 1.0, 1.0);
            double minDistance = reach;
            VehicleEntity targetVehicle = null;
            for (Entity entity : player.level().getEntities((Entity)player, searchBox, e -> e instanceof VehicleEntity && !e.isSpectator())) {
                double dist;
                AABB entityAABB = entity.getBoundingBox().inflate((double)entity.getPickRadius());
                Optional hitResult = entityAABB.clip(eyePos, endPos);
                if (!hitResult.isPresent() || !((dist = eyePos.distanceTo((Vec3)hitResult.get())) < minDistance)) continue;
                minDistance = dist;
                targetVehicle = (VehicleEntity)entity;
            }
            if (targetVehicle == null) {
                source.sendFailure((Component)Component.literal((String)"\u00a7c[E-VEHICLE] \u00a7fNu te uiti la nici o masina!"));
                return 0;
            }
            boolean currentState = targetVehicle.isAdminLocked();
            targetVehicle.setAdminLocked(!currentState);
            if (!currentState) {
                source.sendSuccess(() -> Component.literal((String)"\u00a7a[E-VEHICLE] \u00a7fMasina a fost blocata si a devenit indestructibila!"), false);
            } else {
                source.sendSuccess(() -> Component.literal((String)"\u00a7a[E-VEHICLE] \u00a7fMasina a fost deblocata!"), false);
            }
            return 1;
        });
        dispatcher.register(builder);
    }
}
