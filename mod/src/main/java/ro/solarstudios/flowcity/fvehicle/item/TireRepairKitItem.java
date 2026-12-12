package ro.solarstudios.flowcity.fvehicle.item;

import ro.solarstudios.flowcity.fvehicle.client.render.TireRepairKitClientExtensions;
import ro.solarstudios.flowcity.fvehicle.entity.TireRepairKitEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.WheeledVehicleEntity;
import java.util.List;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.fml.DistExecutor;

public class TireRepairKitItem
extends Item {
    private static final double NEARBY_WHEEL_SNAP_DIST_SQ = 5.76;

    public TireRepairKitItem(Item.Properties properties) {
        super(properties);
    }

    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        DistExecutor.unsafeRunWhenOn((Dist)Dist.CLIENT, () -> () -> consumer.accept(new TireRepairKitClientExtensions()));
    }

    /*
     * Unable to fully structure code
     */
    public InteractionResult useOn(UseOnContext context) {
        level = context.getLevel();
        player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (!(player instanceof ServerPlayer)) {
            return InteractionResult.PASS;
        }
        serverPlayer = (ServerPlayer)player;
        hit = context.getClickLocation();
        targetVehicle = null;
        targetWheel = -1;
        bestDistSq = 1.7976931348623157E308;
        eye = player.getEyePosition();
        rayEnd = WheeledVehicleEntity.serviceRayEnd(player);
        for (WheeledVehicleEntity vehicle : level.getEntitiesOfClass(WheeledVehicleEntity.class, new AABB(hit, hit).inflate(6.0))) {
            if (!vehicle.isAlive() || vehicle.isRemoved() || !vehicle.hasServiceableWheels() || (rayHit = vehicle.traceWheel(eye, rayEnd, true)) == null || !(rayHit.distanceSquared() < bestDistSq)) continue;
            bestDistSq = rayHit.distanceSquared();
            targetVehicle = vehicle;
            targetWheel = rayHit.slot();
        }
        if (targetVehicle != null && targetWheel >= 0) ** GOTO lbl-1000
        bestDistSq = 5.76;
        var12_11 = level.getEntitiesOfClass(WheeledVehicleEntity.class, new AABB(hit, hit).inflate(5.5)).iterator();
        while (true) {
            if (var12_11.hasNext()) {
                vehicle = (WheeledVehicleEntity)var12_11.next();
                if (!vehicle.isAlive() || vehicle.isRemoved() || !vehicle.hasServiceableWheels()) continue;
            } else lbl-1000:
            // 2 sources

            {
                if (targetVehicle == null || targetWheel < 0) {
                    serverPlayer.displayClientMessage((Component)Component.literal((String)"[Kit Roti] Da click dreapta pe o roata sparta (sau langa ea) pentru a incepe reparatia.").withStyle(ChatFormatting.YELLOW), true);
                    return InteractionResult.FAIL;
                }
                started = TireRepairKitEntity.startRepairSequence(serverPlayer, context.getItemInHand(), targetVehicle, targetWheel, hit);
                return started != false ? InteractionResult.CONSUME : InteractionResult.FAIL;
            }
            i = 0;
            while (true) {
                if (i >= vehicle.wheelCount()) ** break;
                if (vehicle.hasWheel(i) && vehicle.isWheelDamaged(i) && (d2 = vehicle.getWheelWorldPos(i).distanceToSqr(hit)) < bestDistSq) {
                    bestDistSq = d2;
                    targetVehicle = vehicle;
                    targetWheel = i;
                }
                ++i;
            }
            break;
        }
    }

    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        int remaining = Math.max(0, stack.getMaxDamage() - stack.getDamageValue());
        tooltip.add((Component)Component.literal((String)("Utilizari ramase: " + remaining + "/" + stack.getMaxDamage())).withStyle(ChatFormatting.GOLD));
        tooltip.add((Component)Component.literal((String)"1. Click dreapta pe o roata sparta pentru reparatie.").withStyle(ChatFormatting.GRAY));
        tooltip.add((Component)Component.literal((String)"2. Click dreapta pe kitul de pe jos pentru ridicare.").withStyle(ChatFormatting.DARK_GRAY));
        super.appendHoverText(stack, level, tooltip, flag);
    }
}
