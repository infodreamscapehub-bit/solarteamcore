package ro.solarstudios.flowcity.fvehicle.entity.vehentity;

import ro.solarstudios.flowcity.fvehicle.entity.vehentity.ArticulatedVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.ArticulatedVehicleSpec;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.VehiclePanelGestureType;
import ro.solarstudios.flowcity.fvehicle.entity.vehicle.ecars.Dacia_1310_v2_Entity;
import ro.solarstudios.flowcity.fvehicle.init.ModItems;
import ro.solarstudios.flowcity.fvehicle.init.ModSounds;
import ro.solarstudios.flowcity.fvehicle.inventory.container.StorageContainer;
import ro.solarstudios.flowcity.fvehicle.item.EngineItem;
import ro.solarstudios.flowcity.fvehicle.item.HornItem;
import ro.solarstudios.flowcity.fvehicle.item.SteeringWheelItem;
import ro.solarstudios.flowcity.fvehicle.network.message.MessageDacia1310V2Action;
import ro.solarstudios.flowcity.fvehicle.network.message.S2C_VehiclePanelGesturePacket;
import ro.solarstudios.flowcity.fvehicle.util.CommonUtils;
import ro.solarstudios.flowcity.fvehicle.compat.GarageManager;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAnimatePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.network.NetworkHooks;
import ro.solarstudios.flowcity.fvehicle.compat.CementCarryManager;

public final class ArticulatedVehicleActions {
    private static final String COOLDOWN_TAG = "vehicle.lastPanelActionTick";

    private ArticulatedVehicleActions() {
    }

    public static void handleServerAction(ServerPlayer player, ArticulatedVehicleEntity vehicle, @Nullable MessageDacia1310V2Action.Action action, long gameTime) {
        boolean isRidingThis;
        if (action == null || !player.isAlive() || player.isSpectator()) {
            return;
        }
        if (player.getPersistentData().getBoolean("eutility.is_downed") || player.getPersistentData().getBoolean("eutility.is_handcuffed") || player.getPersistentData().getBoolean("eutility.handcuffed")) {
            return;
        }
        long last = player.getPersistentData().getLong(COOLDOWN_TAG);
        if (gameTime >= last && gameTime - last < 2L) {
            return;
        }
        player.getPersistentData().putLong(COOLDOWN_TAG, gameTime);
        if (!vehicle.isAlive() || vehicle.isRemoved() || vehicle.isAdminLocked() || vehicle.level() != player.level()) {
            return;
        }
        if (GarageManager.isVehiclePendingDespawn((Entity)vehicle)) {
            player.displayClientMessage((Component)Component.literal((String)"[eGarages] Vehiculul este in curs de depozitare in garaj!").withStyle(ChatFormatting.RED), true);
            return;
        }
        boolean bl = isRidingThis = player.getVehicle() == vehicle;
        if (!isRidingThis) {
            AttributeInstance reachAttr = player.getAttribute((Attribute)ForgeMod.ENTITY_REACH.get());
            double baseReach = reachAttr != null ? reachAttr.getValue() : 3.0;
            double maxDist = baseReach + 2.5;
            if ((double)player.distanceTo((Entity)vehicle) > maxDist) {
                return;
            }
        }
        ArticulatedVehicleActions.executeAuthorizedAction(player, vehicle, action, isRidingThis, gameTime);
    }

    /*
     * Enabled force condition propagation
     * Lifted jumps to return sites
     */
    public static void executeAuthorizedAction(ServerPlayer player, ArticulatedVehicleEntity vehicle, MessageDacia1310V2Action.Action action, boolean isRidingThis, long gameTime) {
        ArticulatedVehicleSpec spec = vehicle.getArticulatedSpec();
        String prefix = spec.chatPrefix();
        switch (action) {
            case TOGGLE_DOOR_FL: 
            case TOGGLE_DOOR_FR: 
            case TOGGLE_DOOR_RL: 
            case TOGGLE_DOOR_RR: {
                int doorIdx = action.ordinal() - MessageDacia1310V2Action.Action.TOGGLE_DOOR_FL.ordinal();
                ArticulatedVehicleSpec.DoorSpec doorSpec = spec.door(doorIdx);
                if (doorSpec == null) {
                    return;
                }
                if (!isRidingThis && !vehicle.hasVehicleLockAccess(player)) {
                    player.displayClientMessage((Component)Component.literal((String)"[eGarages] Acest vehicul este incuiat!").withStyle(ChatFormatting.RED), true);
                    return;
                }
                boolean nextOpen = !vehicle.isDoorOpen(doorIdx);
                vehicle.setDoorOpen(doorIdx, nextOpen);
                vehicle.level().playSound(null, vehicle.getX(), vehicle.getY(), vehicle.getZ(), nextOpen ? SoundEvents.IRON_DOOR_OPEN : SoundEvents.IRON_DOOR_CLOSE, SoundSource.PLAYERS, 0.7f, nextOpen ? 1.18f : 1.1f);
                S2C_VehiclePanelGesturePacket.broadcast(player, vehicle, VehiclePanelGestureType.DOOR_SWING, nextOpen, false, isRidingThis, VehiclePanelGestureType.resolveArticulatedDoorTarget(spec, doorSpec, nextOpen, isRidingThis));
                return;
            }
            case ENTER_SEAT_0: 
            case ENTER_SEAT_1: 
            case ENTER_SEAT_2: 
            case ENTER_SEAT_3: {
                if (isRidingThis) {
                    return;
                }
                int seatIdx = action.ordinal() - MessageDacia1310V2Action.Action.ENTER_SEAT_0.ordinal();
                ArticulatedVehicleSpec.DoorSpec door = spec.doorForSeat(seatIdx);
                if (door == null) {
                    return;
                }
                if (!vehicle.hasVehicleLockAccess(player)) {
                    player.displayClientMessage((Component)Component.literal((String)"[eGarages] Acest vehicul este incuiat!").withStyle(ChatFormatting.RED), true);
                    return;
                }
                if (!vehicle.isDoorOpen(door.doorIndex())) {
                    player.displayClientMessage((Component)Component.literal((String)(prefix + " Deschide mai intai portiera acestui loc!")).withStyle(ChatFormatting.YELLOW), true);
                    return;
                }
                if (CementCarryManager.hasCementBag((Player)player)) {
                    player.displayClientMessage((Component)Component.literal((String)"[Santier] Nu poti urca in masina cat timp cari sacul de ciment!").withStyle(ChatFormatting.RED), true);
                    return;
                }
                if (!player.getPassengers().isEmpty()) {
                    player.displayClientMessage((Component)Component.literal((String)"Nu te poti urca in vehicul in timp ce cari pe cineva!").withStyle(ChatFormatting.RED), true);
                    return;
                }
                if (!vehicle.getSeatTracker().isSeatAvailable(seatIdx)) {
                    player.displayClientMessage((Component)Component.literal((String)(prefix + " Acest loc este deja ocupat!")).withStyle(ChatFormatting.RED), true);
                    return;
                }
                if (!player.startRiding((Entity)vehicle)) return;
                vehicle.getSeatTracker().setSeatIndex(seatIdx, player.getUUID());
                return;
            }
            case TOGGLE_HOOD: {
                if (!spec.hasHood()) return;
                if (spec.hood() == null) {
                    return;
                }
                if (!isRidingThis && !vehicle.hasVehicleLockAccess(player)) {
                    player.displayClientMessage((Component)Component.literal((String)"[eGarages] Acest vehicul este incuiat!").withStyle(ChatFormatting.RED), true);
                    return;
                }
                boolean nextHood = !vehicle.isHoodOpen();
                vehicle.setHoodOpen(nextHood);
                vehicle.level().playSound(null, vehicle.getX(), vehicle.getY(), vehicle.getZ(), nextHood ? SoundEvents.IRON_TRAPDOOR_OPEN : SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.PLAYERS, 0.78f, nextHood ? 0.92f : 0.85f);
                Vec3 hoodTarget = isRidingThis && spec.interiorHoodReleaseBox() != null ? spec.interiorHoodReleaseBox().getCenter() : VehiclePanelGestureType.resolveArticulatedPanelTarget(spec, spec.hood(), nextHood);
                S2C_VehiclePanelGesturePacket.broadcast(player, vehicle, VehiclePanelGestureType.HOOD, nextHood, false, isRidingThis, hoodTarget);
                return;
            }
            case REPAIR_ENGINE: {
                if (isRidingThis) return;
                if (!spec.hasHood()) return;
                if (!vehicle.isHoodOpen()) {
                    return;
                }
                if (!vehicle.hasVehicleLockAccess(player)) {
                    player.displayClientMessage((Component)Component.literal((String)"[eGarages] Acest vehicul este incuiat!").withStyle(ChatFormatting.RED), true);
                    return;
                }
                ArticulatedVehicleActions.handleEngineInteraction(player, vehicle, gameTime);
                return;
            }
            case TOGGLE_TRUNK_LID: {
                if (isRidingThis) return;
                if (!spec.hasTrunkPanel()) return;
                if (spec.trunk() == null) return;
                if (!vehicle.hasTrunk()) {
                    return;
                }
                if (ArticulatedVehicleActions.isRestrictedVehicle(vehicle)) {
                    return;
                }
                if (CementCarryManager.hasCementBag((Player)player)) {
                    player.displayClientMessage((Component)Component.literal((String)"[Santier] Nu poti accesa portbagajul cat timp cari sacul de ciment!"), true);
                    return;
                }
                if (!vehicle.isTrunkOpen() && !vehicle.hasTrunkLockAccess(player)) {
                    CommonUtils.sendInfoMessage((Player)player, "vehicle.status.trunk_locked");
                    return;
                }
                boolean nextTrunk = !vehicle.isTrunkOpen();
                vehicle.setTrunkOpen(nextTrunk);
                vehicle.level().playSound(null, vehicle.getX(), vehicle.getY(), vehicle.getZ(), nextTrunk ? SoundEvents.IRON_TRAPDOOR_OPEN : SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.PLAYERS, 0.75f, nextTrunk ? 1.08f : 0.96f);
                S2C_VehiclePanelGesturePacket.broadcast(player, vehicle, VehiclePanelGestureType.TRUNK, nextTrunk, false, false, VehiclePanelGestureType.resolveArticulatedPanelTarget(spec, spec.trunk(), nextTrunk));
                return;
            }
            case OPEN_TRUNK_STORAGE: {
                if (isRidingThis) return;
                if (!spec.hasTrunkPanel()) return;
                if (!vehicle.isTrunkOpen()) return;
                if (!vehicle.hasTrunk()) {
                    return;
                }
                if (ArticulatedVehicleActions.isRestrictedVehicle(vehicle)) {
                    return;
                }
                if (CementCarryManager.hasCementBag((Player)player)) {
                    player.displayClientMessage((Component)Component.literal((String)"[Santier] Nu poti accesa portbagajul cat timp cari sacul de ciment!"), true);
                    return;
                }
                if (!vehicle.hasTrunkLockAccess(player)) {
                    CommonUtils.sendInfoMessage((Player)player, "vehicle.status.trunk_locked");
                    return;
                }
                if (vehicle.getInventory() != null) {
                    StorageContainer.wipeConstructorItems((Container)vehicle.getInventory());
                }
                if (vehicle.getStorageContainerProvider() == null) return;
                NetworkHooks.openScreen((ServerPlayer)player, (MenuProvider)vehicle.getStorageContainerProvider(), buf -> buf.writeVarInt(vehicle.getId()));
                return;
            }
            case TOGGLE_WINDOW_FL: 
            case TOGGLE_WINDOW_FR: 
            case TOGGLE_WINDOW_RL: 
            case TOGGLE_WINDOW_RR: {
                int winIdx = action.ordinal() - MessageDacia1310V2Action.Action.TOGGLE_WINDOW_FL.ordinal();
                if (!spec.hasWindows()) return;
                if (!spec.hasDoor(winIdx)) {
                    return;
                }
                if (!isRidingThis && !vehicle.hasVehicleLockAccess(player)) {
                    return;
                }
                boolean nextDown = !vehicle.isWindowRolledDown(winIdx);
                vehicle.setWindowRolledDown(winIdx, nextDown);
                vehicle.level().playSound(null, vehicle.getX(), vehicle.getY(), vehicle.getZ(), (SoundEvent)SoundEvents.UI_BUTTON_CLICK.get(), SoundSource.PLAYERS, 0.5f, nextDown ? 0.85f : 1.15f);
                String windowName = switch (winIdx) {
                    case 0 -> "stanga-fata";
                    case 1 -> "dreapta-fata";
                    case 2 -> "stanga-spate";
                    default -> "dreapta-spate";
                };
                player.displayClientMessage((Component)Component.literal((String)(prefix + " Geam " + windowName + ": " + (nextDown ? "COBORAT" : "RIDICAT"))).withStyle(nextDown ? ChatFormatting.AQUA : ChatFormatting.GRAY), true);
                return;
            }
            case TOGGLE_HAZARDS: {
                if (!isRidingThis) return;
                if (!spec.hasInteriorLights()) {
                    return;
                }
                boolean nextHaz = !vehicle.isHazardsActive();
                vehicle.setHazardsActive(nextHaz);
                if (nextHaz) {
                    vehicle.setTurnLeftActive(false);
                    vehicle.setTurnRightActive(false);
                }
                vehicle.level().playSound(null, vehicle.getX(), vehicle.getY(), vehicle.getZ(), (SoundEvent)SoundEvents.UI_BUTTON_CLICK.get(), SoundSource.PLAYERS, 0.55f, nextHaz ? 1.25f : 0.95f);
                player.displayClientMessage((Component)Component.literal((String)(prefix + " Avarii: " + (nextHaz ? "PORNITE" : "OPRITE"))).withStyle(nextHaz ? ChatFormatting.GOLD : ChatFormatting.GRAY), true);
                return;
            }
            case TOGGLE_HEADLIGHTS: {
                if (!isRidingThis) return;
                if (!spec.hasInteriorLights()) {
                    return;
                }
                boolean nextLow = !vehicle.isLowBeamActive();
                vehicle.setLowBeamActive(nextLow);
                vehicle.level().playSound(null, vehicle.getX(), vehicle.getY(), vehicle.getZ(), SoundEvents.LEVER_CLICK, SoundSource.PLAYERS, 0.55f, nextLow ? 1.12f : 0.85f);
                player.displayClientMessage((Component)Component.literal((String)(prefix + " Faruri (faza scurta): " + (nextLow ? "PORNITE" : "OPRITE"))).withStyle(nextLow ? ChatFormatting.GREEN : ChatFormatting.GRAY), true);
                return;
            }
            case TOGGLE_HIGH_BEAM: {
                if (!isRidingThis) return;
                if (!spec.hasInteriorLights()) {
                    return;
                }
                boolean nextHigh = !vehicle.isHighBeamActive();
                vehicle.setHighBeamActive(nextHigh);
                vehicle.level().playSound(null, vehicle.getX(), vehicle.getY(), vehicle.getZ(), SoundEvents.LEVER_CLICK, SoundSource.PLAYERS, 0.55f, nextHigh ? 1.2f : 0.9f);
                player.displayClientMessage((Component)Component.literal((String)(prefix + " Faza lunga: " + (nextHigh ? "PORNITA" : "OPRITA"))).withStyle(nextHigh ? ChatFormatting.AQUA : ChatFormatting.GRAY), true);
                return;
            }
            case TOGGLE_TURN_LEFT: {
                if (!isRidingThis) return;
                if (!spec.hasInteriorLights()) {
                    return;
                }
                boolean nextLeft = !vehicle.isTurnLeftActive();
                vehicle.setTurnLeftActive(nextLeft);
                if (nextLeft) {
                    vehicle.setTurnRightActive(false);
                    vehicle.setHazardsActive(false);
                }
                vehicle.level().playSound(null, vehicle.getX(), vehicle.getY(), vehicle.getZ(), SoundEvents.LEVER_CLICK, SoundSource.PLAYERS, 0.55f, nextLeft ? 1.18f : 0.92f);
                player.displayClientMessage((Component)Component.literal((String)(prefix + " Semnalizare STANGA: " + (nextLeft ? "PORNITA" : "OPRITA"))).withStyle(nextLeft ? ChatFormatting.YELLOW : ChatFormatting.GRAY), true);
                return;
            }
            case TOGGLE_TURN_RIGHT: {
                if (!isRidingThis) return;
                if (!spec.hasInteriorLights()) {
                    return;
                }
                boolean nextRight = !vehicle.isTurnRightActive();
                vehicle.setTurnRightActive(nextRight);
                if (nextRight) {
                    vehicle.setTurnLeftActive(false);
                    vehicle.setHazardsActive(false);
                }
                vehicle.level().playSound(null, vehicle.getX(), vehicle.getY(), vehicle.getZ(), SoundEvents.LEVER_CLICK, SoundSource.PLAYERS, 0.55f, nextRight ? 1.18f : 0.92f);
                player.displayClientMessage((Component)Component.literal((String)(prefix + " Semnalizare DREAPTA: " + (nextRight ? "PORNITA" : "OPRITA"))).withStyle(nextRight ? ChatFormatting.YELLOW : ChatFormatting.GRAY), true);
                return;
            }
            case TOGGLE_ROOF_RACK: {
                if (isRidingThis) return;
                if (!(vehicle instanceof Dacia_1310_v2_Entity)) return;
                Dacia_1310_v2_Entity dacia = (Dacia_1310_v2_Entity)vehicle;
                if (!spec.hasRoofRack()) {
                    return;
                }
                if (!ArticulatedVehicleActions.isHoldingWrench(player)) {
                    return;
                }
                if (!dacia.isOwnerOrTrusted(player)) {
                    player.displayClientMessage((Component)Component.literal((String)(prefix + " Doar proprietarul poate monta sau demonta portbagajul de plafon!")).withStyle(ChatFormatting.RED), true);
                    return;
                }
                if (dacia.hasRoofRack()) {
                    if (dacia.hasItemsInRoofRackRow()) {
                        player.displayClientMessage((Component)Component.literal((String)(prefix + " Goleste mai intai ultimul rand din portbagaj inainte sa demontezi portbagajul de plafon!")).withStyle(ChatFormatting.RED), true);
                        return;
                    }
                    dacia.setHasRoofRack(false);
                    dacia.syncTrunkToGarage();
                    player.displayClientMessage((Component)Component.literal((String)(prefix + " Portbagajul metalic de plafon a fost demontat (3 randuri).")).withStyle(ChatFormatting.YELLOW), true);
                } else {
                    dacia.setHasRoofRack(true);
                    dacia.syncTrunkToGarage();
                    player.displayClientMessage((Component)Component.literal((String)(prefix + " Portbagajul metalic de plafon a fost montat (+1 rand spatiu)!")).withStyle(ChatFormatting.GREEN), true);
                }
                dacia.level().playSound(null, dacia.getX(), dacia.getY(), dacia.getZ(), SoundEvents.ANVIL_PLACE, SoundSource.PLAYERS, 0.55f, 1.35f);
                return;
            }
            case REPLACE_WHEEL_FL: 
            case REPLACE_WHEEL_FR: 
            case REPLACE_WHEEL_RL: 
            case REPLACE_WHEEL_RR: {
                return;
            }
            case INTERACT_STEERING_WHEEL: {
                boolean frontDoorOpen;
                if (spec.steeringWheelBox() == null) {
                    return;
                }
                boolean bl = frontDoorOpen = vehicle.isDoorOpen(0) || vehicle.isDoorOpen(1);
                if (!isRidingThis && !frontDoorOpen) {
                    return;
                }
                if (!isRidingThis && !vehicle.hasVehicleLockAccess(player)) {
                    player.displayClientMessage((Component)Component.literal((String)(prefix + " Vehiculul este incuiat!")).withStyle(ChatFormatting.RED), true);
                    return;
                }
                ArticulatedVehicleActions.handleSteeringWheelInteraction(player, vehicle);
                return;
            }
            case INTERACT_HORN: {
                if (isRidingThis) return;
                if (spec.hornBox() == null) return;
                if (!vehicle.isHoodOpen()) {
                    return;
                }
                if (!vehicle.hasVehicleLockAccess(player)) {
                    player.displayClientMessage((Component)Component.literal((String)(prefix + " Vehiculul este incuiat!")).withStyle(ChatFormatting.RED), true);
                    return;
                }
                ArticulatedVehicleActions.handleHornInteraction(player, vehicle);
                return;
            }
        }
    }

    private static boolean isRestrictedVehicle(ArticulatedVehicleEntity vehicle) {
        return vehicle.getPersistentData().getBoolean("IsJobVehicle") || vehicle.getPersistentData().getBoolean("IsFarmerMachinery") || vehicle.getPersistentData().getBoolean("IsTestDrive");
    }

    private static void handleEngineInteraction(ServerPlayer player, ArticulatedVehicleEntity vehicle, long gameTime) {
        String prefix = vehicle.getArticulatedSpec().chatPrefix();
        InteractionHand wrenchHand = ArticulatedVehicleActions.findHandOfItem(player, (Item)ModItems.WRENCH.get());
        InteractionHand hammerHand = ArticulatedVehicleActions.findHandOfItem(player, (Item)ModItems.HAMMER.get());
        InteractionHand engineHand = ArticulatedVehicleActions.findHandOfType(player, EngineItem.class);
        InteractionHand hornHand = ArticulatedVehicleActions.findHandOfType(player, HornItem.class);
        Vec3 enginePos = ArticulatedVehicleActions.getHoodAreaWorldPos(vehicle);
        if (wrenchHand != null && engineHand != null) {
            ItemStack heldEngine = player.getItemInHand(engineHand);
            EngineItem engineItem = (EngineItem)heldEngine.getItem();
            if (engineItem.getEngineType() != vehicle.getProperties().getEngineType()) {
                player.displayClientMessage((Component)Component.literal((String)(prefix + " Motor incompatibil pentru acest vehicul!")).withStyle(ChatFormatting.RED), true);
                return;
            }
            ItemStack existing = vehicle.getEngineStack();
            ItemStack toInstall = heldEngine.copyWithCount(1);
            if (!existing.isEmpty() && ItemStack.isSameItemSameTags((ItemStack)existing, (ItemStack)toInstall)) {
                player.displayClientMessage((Component)Component.literal((String)(prefix + " Acest motor este deja montat!")).withStyle(ChatFormatting.YELLOW), true);
                return;
            }
            if (heldEngine.isEmpty()) {
                return;
            }
            ItemStack oldEngine = existing.isEmpty() ? ItemStack.EMPTY : existing.copy();
            int oldCount = heldEngine.getCount();
            if (!player.isCreative()) {
                heldEngine.shrink(1);
            }
            try {
                vehicle.setEngineStack(toInstall);
                vehicle.syncCustomStateToGarage(player);
            }
            catch (RuntimeException ex) {
                vehicle.setEngineStack(oldEngine);
                if (!player.isCreative()) {
                    heldEngine.setCount(oldCount);
                }
                throw ex;
            }
            if (!oldEngine.isEmpty() && !player.isCreative()) {
                ArticulatedVehicleActions.giveOrDropPart(player, vehicle, enginePos, oldEngine);
            }
            vehicle.level().playSound(null, enginePos.x, enginePos.y, enginePos.z, (SoundEvent)ModSounds.BLOCK_JACK_AIR_WRENCH_GUN.get(), SoundSource.PLAYERS, 0.9f, 1.1f);
            ArticulatedVehicleActions.swingToolHand(player, wrenchHand);
            Level level = vehicle.level();
            if (level instanceof ServerLevel) {
                ServerLevel serverLevel = (ServerLevel)level;
                serverLevel.sendParticles((ParticleOptions)ParticleTypes.HAPPY_VILLAGER, enginePos.x, enginePos.y, enginePos.z, 10, 0.25, 0.18, 0.25, 0.03);
            }
            player.displayClientMessage((Component)Component.literal((String)(oldEngine.isEmpty() ? prefix + " Ai montat motorul sub capota!" : prefix + " Ai schimbat motorul si ai recuperat motorul vechi!")).withStyle(ChatFormatting.GREEN), true);
            return;
        }
        if (wrenchHand != null && hornHand != null && vehicle.getArticulatedSpec().hornBox() != null) {
            ArticulatedVehicleActions.handleHornInteraction(player, vehicle);
            return;
        }
        if (wrenchHand != null) {
            ItemStack existing = vehicle.getEngineStack();
            if (existing.isEmpty()) {
                player.displayClientMessage((Component)Component.literal((String)(prefix + " Nu este niciun motor montat. Tine motorul potrivit + cheia in maini pentru a-l monta!")).withStyle(ChatFormatting.YELLOW), true);
                return;
            }
            ItemStack oldEngine = existing.copy();
            vehicle.setEngineStack(ItemStack.EMPTY);
            vehicle.syncCustomStateToGarage(player);
            if (!player.isCreative()) {
                ArticulatedVehicleActions.giveOrDropPart(player, vehicle, enginePos, oldEngine);
            }
            vehicle.level().playSound(null, enginePos.x, enginePos.y, enginePos.z, (SoundEvent)ModSounds.BLOCK_JACK_AIR_WRENCH_GUN.get(), SoundSource.PLAYERS, 0.9f, 0.8f);
            ArticulatedVehicleActions.swingToolHand(player, wrenchHand);
            Level level = vehicle.level();
            if (level instanceof ServerLevel) {
                ServerLevel serverLevel = (ServerLevel)level;
                serverLevel.sendParticles((ParticleOptions)ParticleTypes.CLOUD, enginePos.x, enginePos.y, enginePos.z, 8, 0.22, 0.15, 0.22, 0.02);
            }
            player.displayClientMessage((Component)Component.literal((String)(prefix + " Ai demontat motorul de sub capota!")).withStyle(ChatFormatting.YELLOW), true);
            return;
        }
        if (hammerHand != null) {
            if (vehicle.getHealth() >= vehicle.getMaxHealth()) {
                player.displayClientMessage((Component)Component.literal((String)(prefix + " Motorul este deja in stare perfecta!")).withStyle(ChatFormatting.GREEN), true);
                return;
            }
            if (!vehicle.canApplyEngineRepairNow(gameTime)) {
                return;
            }
            ItemStack toolStack = player.getItemInHand(hammerHand);
            if (toolStack.isDamageableItem()) {
                toolStack.hurtAndBreak(1, (LivingEntity)player, p -> p.broadcastBreakEvent(hammerHand));
            }
            float nextHp = Math.min(vehicle.getMaxHealth(), vehicle.getHealth() + 6.0f);
            vehicle.setHealth(nextHp);
            vehicle.level().playSound(null, vehicle.getX(), vehicle.getY(), vehicle.getZ(), (SoundEvent)ModSounds.ENTITY_VEHICLE_THUD.get(), SoundSource.PLAYERS, 0.95f, 1.05f);
            ArticulatedVehicleActions.swingToolHand(player, hammerHand);
            Level level = vehicle.level();
            if (level instanceof ServerLevel) {
                ServerLevel serverLevel = (ServerLevel)level;
                serverLevel.sendParticles((ParticleOptions)ParticleTypes.CRIT, enginePos.x, enginePos.y, enginePos.z, 6, 0.25, 0.15, 0.25, 0.04);
                if (nextHp >= vehicle.getMaxHealth()) {
                    serverLevel.sendParticles((ParticleOptions)ParticleTypes.HAPPY_VILLAGER, enginePos.x, enginePos.y + 0.1, enginePos.z, 10, 0.45, 0.25, 0.45, 0.02);
                    vehicle.level().playSound(null, vehicle.getX(), vehicle.getY(), vehicle.getZ(), SoundEvents.ANVIL_USE, SoundSource.PLAYERS, 0.55f, 1.35f);
                }
            }
            return;
        }
        if (engineHand != null) {
            player.displayClientMessage((Component)Component.literal((String)(prefix + " Ai nevoie si de cheia (Wrench) in cealalta mana pentru a monta motorul!")).withStyle(ChatFormatting.YELLOW), true);
            return;
        }
        player.displayClientMessage((Component)Component.literal((String)(prefix + " Foloseste cheia (Wrench) pentru a demonta/schimba motorul, sau ciocanul (Hammer) pentru reparatie.")).withStyle(ChatFormatting.YELLOW), true);
    }

    private static void handleSteeringWheelInteraction(ServerPlayer player, ArticulatedVehicleEntity vehicle) {
        String prefix = vehicle.getArticulatedSpec().chatPrefix();
        InteractionHand wrenchHand = ArticulatedVehicleActions.findHandOfItem(player, (Item)ModItems.WRENCH.get());
        InteractionHand steeringHand = ArticulatedVehicleActions.findHandOfType(player, SteeringWheelItem.class);
        InteractionHand hornHand = ArticulatedVehicleActions.findHandOfType(player, HornItem.class);
        Vec3 dropPos = player.position().add(0.0, 0.7, 0.0);
        if (wrenchHand != null && steeringHand != null) {
            ItemStack heldSteering = player.getItemInHand(steeringHand);
            ItemStack existing = vehicle.getSteeringWheelStack();
            ItemStack toInstall = heldSteering.copyWithCount(1);
            if (!existing.isEmpty() && ItemStack.isSameItemSameTags((ItemStack)existing, (ItemStack)toInstall)) {
                player.displayClientMessage((Component)Component.literal((String)(prefix + " Acest volan este deja montat!")).withStyle(ChatFormatting.YELLOW), true);
                return;
            }
            if (heldSteering.isEmpty()) {
                return;
            }
            ItemStack oldSteering = existing.isEmpty() ? ItemStack.EMPTY : existing.copy();
            int oldCount = heldSteering.getCount();
            if (!player.isCreative()) {
                heldSteering.shrink(1);
            }
            try {
                vehicle.setSteeringWheelStack(toInstall);
                vehicle.syncCustomStateToGarage(player);
            }
            catch (RuntimeException ex) {
                vehicle.setSteeringWheelStack(oldSteering);
                if (!player.isCreative()) {
                    heldSteering.setCount(oldCount);
                }
                throw ex;
            }
            if (!oldSteering.isEmpty() && !player.isCreative()) {
                ArticulatedVehicleActions.giveOrDropPart(player, vehicle, dropPos, oldSteering);
            }
            vehicle.level().playSound(null, dropPos.x, dropPos.y, dropPos.z, (SoundEvent)ModSounds.BLOCK_JACK_AIR_WRENCH_GUN.get(), SoundSource.PLAYERS, 0.8f, 1.12f);
            ArticulatedVehicleActions.swingToolHand(player, wrenchHand);
            Level level = vehicle.level();
            if (level instanceof ServerLevel) {
                ServerLevel serverLevel = (ServerLevel)level;
                serverLevel.sendParticles((ParticleOptions)ParticleTypes.HAPPY_VILLAGER, dropPos.x, dropPos.y + 0.3, dropPos.z, 8, 0.18, 0.15, 0.18, 0.02);
            }
            player.displayClientMessage((Component)Component.literal((String)(oldSteering.isEmpty() ? prefix + " Ai montat volanul custom!" : prefix + " Ai schimbat volanul si ai recuperat volanul vechi!")).withStyle(ChatFormatting.GREEN), true);
            return;
        }
        if (wrenchHand != null && hornHand != null) {
            ArticulatedVehicleActions.handleHornInteraction(player, vehicle);
            return;
        }
        if (wrenchHand != null) {
            ItemStack existing = vehicle.getSteeringWheelStack();
            if (existing.isEmpty()) {
                player.displayClientMessage((Component)Component.literal((String)(prefix + " Este montat volanul de fabrica. Tine un volan custom + cheia in maini pentru a-l schimba!")).withStyle(ChatFormatting.YELLOW), true);
                return;
            }
            ItemStack oldSteering = existing.copy();
            vehicle.setSteeringWheelStack(ItemStack.EMPTY);
            vehicle.syncCustomStateToGarage(player);
            if (!player.isCreative()) {
                ArticulatedVehicleActions.giveOrDropPart(player, vehicle, dropPos, oldSteering);
            }
            vehicle.level().playSound(null, dropPos.x, dropPos.y, dropPos.z, (SoundEvent)ModSounds.BLOCK_JACK_AIR_WRENCH_GUN.get(), SoundSource.PLAYERS, 0.8f, 0.84f);
            ArticulatedVehicleActions.swingToolHand(player, wrenchHand);
            player.displayClientMessage((Component)Component.literal((String)(prefix + " Ai demontat volanul custom (revenit la volanul de fabrica).")).withStyle(ChatFormatting.YELLOW), true);
            return;
        }
        if (steeringHand != null) {
            player.displayClientMessage((Component)Component.literal((String)(prefix + " Ai nevoie si de cheia (Wrench) in cealalta mana pentru a schimba volanul!")).withStyle(ChatFormatting.YELLOW), true);
        }
    }

    private static void handleHornInteraction(ServerPlayer player, ArticulatedVehicleEntity vehicle) {
        Vec3 dropPos;
        String prefix = vehicle.getArticulatedSpec().chatPrefix();
        InteractionHand wrenchHand = ArticulatedVehicleActions.findHandOfItem(player, (Item)ModItems.WRENCH.get());
        InteractionHand hornHand = ArticulatedVehicleActions.findHandOfType(player, HornItem.class);
        Vec3 vec3 = dropPos = player.getVehicle() == vehicle ? player.position().add(0.0, 0.7, 0.0) : ArticulatedVehicleActions.getHoodAreaWorldPos(vehicle);
        if (wrenchHand != null && hornHand != null) {
            ItemStack heldHorn = player.getItemInHand(hornHand);
            ItemStack existing = vehicle.getHornStack();
            ItemStack toInstall = heldHorn.copyWithCount(1);
            if (!existing.isEmpty() && ItemStack.isSameItemSameTags((ItemStack)existing, (ItemStack)toInstall)) {
                player.displayClientMessage((Component)Component.literal((String)(prefix + " Acest claxon este deja montat!")).withStyle(ChatFormatting.YELLOW), true);
                return;
            }
            if (heldHorn.isEmpty()) {
                return;
            }
            ItemStack oldHorn = existing.isEmpty() ? ItemStack.EMPTY : existing.copy();
            int oldCount = heldHorn.getCount();
            if (!player.isCreative()) {
                heldHorn.shrink(1);
            }
            try {
                vehicle.setHornStack(toInstall);
                vehicle.syncCustomStateToGarage(player);
            }
            catch (RuntimeException ex) {
                vehicle.setHornStack(oldHorn);
                if (!player.isCreative()) {
                    heldHorn.setCount(oldCount);
                }
                throw ex;
            }
            if (!oldHorn.isEmpty() && !player.isCreative()) {
                ArticulatedVehicleActions.giveOrDropPart(player, vehicle, dropPos, oldHorn);
            }
            vehicle.level().playSound(null, dropPos.x, dropPos.y, dropPos.z, (SoundEvent)ModSounds.BLOCK_JACK_AIR_WRENCH_GUN.get(), SoundSource.PLAYERS, 0.75f, 1.15f);
            ArticulatedVehicleActions.swingToolHand(player, wrenchHand);
            player.displayClientMessage((Component)Component.literal((String)(oldHorn.isEmpty() ? prefix + " Ai montat claxonul custom!" : prefix + " Ai schimbat claxonul si ai recuperat claxonul vechi!")).withStyle(ChatFormatting.GREEN), true);
            return;
        }
        if (wrenchHand != null) {
            ItemStack existing = vehicle.getHornStack();
            if (existing.isEmpty()) {
                player.displayClientMessage((Component)Component.literal((String)(prefix + " Este montat claxonul de fabrica. Tine un claxon + cheia in maini pentru a-l schimba!")).withStyle(ChatFormatting.YELLOW), true);
                return;
            }
            ItemStack oldHorn = existing.copy();
            vehicle.setHornStack(ItemStack.EMPTY);
            vehicle.syncCustomStateToGarage(player);
            if (!player.isCreative()) {
                ArticulatedVehicleActions.giveOrDropPart(player, vehicle, dropPos, oldHorn);
            }
            vehicle.level().playSound(null, dropPos.x, dropPos.y, dropPos.z, (SoundEvent)ModSounds.BLOCK_JACK_AIR_WRENCH_GUN.get(), SoundSource.PLAYERS, 0.75f, 0.85f);
            ArticulatedVehicleActions.swingToolHand(player, wrenchHand);
            player.displayClientMessage((Component)Component.literal((String)(prefix + " Ai demontat claxonul custom (revenit la claxonul de fabrica).")).withStyle(ChatFormatting.YELLOW), true);
            return;
        }
        if (hornHand != null) {
            player.displayClientMessage((Component)Component.literal((String)(prefix + " Ai nevoie si de cheia (Wrench) in cealalta mana pentru a schimba claxonul!")).withStyle(ChatFormatting.YELLOW), true);
        }
    }

    private static Vec3 getHoodAreaWorldPos(ArticulatedVehicleEntity vehicle) {
        return vehicle.getArticulatedSpec().engineAreaLocalOffset().yRot(-vehicle.getModifiedRotationYaw() * ((float)Math.PI / 180)).add(vehicle.position());
    }

    private static void giveOrDropPart(ServerPlayer player, ArticulatedVehicleEntity vehicle, Vec3 dropPos, ItemStack part) {
        if (part.isEmpty()) {
            return;
        }
        if (!player.getInventory().add(part)) {
            ItemEntity drop = new ItemEntity(vehicle.level(), dropPos.x, dropPos.y, dropPos.z, part);
            vehicle.level().addFreshEntity((Entity)drop);
        }
    }

    private static void swingToolHand(ServerPlayer player, InteractionHand hand) {
        player.swing(hand);
        player.connection.send((Packet)new ClientboundAnimatePacket((Entity)player, hand == InteractionHand.MAIN_HAND ? 0 : 3));
    }

    private static boolean isHoldingWrench(ServerPlayer player) {
        return player.getMainHandItem().getItem() == ModItems.WRENCH.get() || player.getOffhandItem().getItem() == ModItems.WRENCH.get();
    }

    @Nullable
    private static InteractionHand findHandOfItem(ServerPlayer player, Item item) {
        if (player.getMainHandItem().getItem() == item) {
            return InteractionHand.MAIN_HAND;
        }
        if (player.getOffhandItem().getItem() == item) {
            return InteractionHand.OFF_HAND;
        }
        return null;
    }

    @Nullable
    private static InteractionHand findHandOfType(ServerPlayer player, Class<? extends Item> itemClass) {
        if (itemClass.isInstance(player.getMainHandItem().getItem())) {
            return InteractionHand.MAIN_HAND;
        }
        if (itemClass.isInstance(player.getOffhandItem().getItem())) {
            return InteractionHand.OFF_HAND;
        }
        return null;
    }
}
