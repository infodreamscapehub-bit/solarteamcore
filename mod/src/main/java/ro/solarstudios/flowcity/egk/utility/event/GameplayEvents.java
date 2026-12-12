package ro.solarstudios.flowcity.egk.utility.event;

import ro.solarstudios.flowcity.fvehicle.common.Seat;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.VehicleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehicle.ecars.AmbulanceEntity;
import com.google.gson.Gson;
import com.mojang.brigadier.CommandDispatcher;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.CommandEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityMountEvent;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.DistExecutor;
import ro.solarstudios.flowcity.maps.util.PermissionHelper;
import ro.solarstudios.flowcity.egk.utility.bankrobbery.BankRobberyLifecycle;
import ro.solarstudios.flowcity.egk.utility.client.ClientDownedState;
import ro.solarstudios.flowcity.egk.utility.commands.HospitalCommand;
import ro.solarstudios.flowcity.egk.utility.commands.MedicalAdminCommand;
import ro.solarstudios.flowcity.egk.utility.commands.ReviveCommand;
import ro.solarstudios.flowcity.egk.utility.items.ModItems;
import ro.solarstudios.flowcity.egk.utility.logic.DownedManager;
import ro.solarstudios.flowcity.egk.utility.logic.HandcuffManager;
import ro.solarstudios.flowcity.egk.utility.logic.HospitalManager;
import ro.solarstudios.flowcity.egk.utility.logic.MedicalConfigManager;
import ro.solarstudios.flowcity.egk.utility.logic.SelfHealManager;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalCare;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalClaimBridge;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalHospital;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalService;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalTransport;
import ro.solarstudios.flowcity.egk.utility.medical.MedkitDefibEntity;
import ro.solarstudios.flowcity.egk.utility.medical.StretcherEntity;
import ro.solarstudios.flowcity.egk.utility.network.ModNetwork;
import ro.solarstudios.flowcity.egk.utility.network.packet.S2C_OpenMedicalMinigame;
import ro.solarstudios.flowcity.egk.utility.network.packet.S2C_SyncCarryRelation;
import ro.solarstudios.flowcity.egk.utility.network.packet.S2C_SyncDownedState;
import ro.solarstudios.flowcity.egk.utility.network.packet.S2C_SyncInteractionState;
import ro.solarstudios.flowcity.egk.utility.network.packet.S2C_SyncMedicalConfig;

@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid="flowcitycore")
public class GameplayEvents {
    /** Clickerul sta in spatele tintei (privesc in aceeasi directie). */
    public static boolean isBehind(net.minecraft.world.entity.player.Player clicker, net.minecraft.world.entity.player.Player target) {
        net.minecraft.world.phys.Vec3 a = clicker.getLookAngle().multiply(1, 0, 1).normalize();
        net.minecraft.world.phys.Vec3 b = target.getLookAngle().multiply(1, 0, 1).normalize();
        return a.dot(b) > 0.3;
    }

    private static final Map<UUID, Boolean> LAST_SYNCED_FLYING = new ConcurrentHashMap<UUID, Boolean>();

    public static boolean isBandageItem(ItemStack stack) {
        return stack.getItem() == ModItems.M_BANDAGE1.get() || stack.getItem() == ModItems.M_BANDAGE2.get() || stack.getItem() == ModItems.M_BANDAGE3.get() || stack.getItem() == ModItems.M_BANDAGE4.get() || stack.getItem() == ModItems.M_BANDAGE5.get();
    }

    public static boolean isMedkitItem(ItemStack stack) {
        return stack.getItem() == ModItems.M_MEDKIT1.get() || stack.getItem() == ModItems.M_MEDKIT2.get() || stack.getItem() == ModItems.M_MEDKIT3.get() || stack.getItem() == ModItems.M_MEDKIT4.get();
    }

    private static int resolveMedicalTier(ItemStack stack, boolean isBandage) {
        if (isBandage) {
            if (stack.getItem() == ModItems.M_BANDAGE5.get()) {
                return 5;
            }
            if (stack.getItem() == ModItems.M_BANDAGE4.get()) {
                return 4;
            }
            if (stack.getItem() == ModItems.M_BANDAGE3.get()) {
                return 3;
            }
            if (stack.getItem() == ModItems.M_BANDAGE2.get()) {
                return 2;
            }
            return 1;
        }
        if (stack.getItem() == ModItems.M_MEDKIT4.get()) {
            return 4;
        }
        if (stack.getItem() == ModItems.M_MEDKIT3.get()) {
            return 3;
        }
        if (stack.getItem() == ModItems.M_MEDKIT2.get()) {
            return 2;
        }
        return 1;
    }

    @SubscribeEvent(priority=EventPriority.HIGHEST, receiveCanceled=true)
    public static void onEntityInteractSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
        boolean preCanceled = event.isCanceled();
        Player clicker = event.getEntity();
        if (DownedManager.isDowned(clicker) || HandcuffManager.isHandcuffed(clicker)) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
            return;
        }
        Entity target = event.getTarget();
        if (target instanceof Player) {
            boolean isHeadArea;
            Entity entity;
            Player tPlayer = (Player)target;
            ItemStack held = clicker.getItemInHand(event.getHand());
            if (held.isEmpty() && event.getHand() == InteractionHand.MAIN_HAND && (entity = tPlayer.getVehicle()) instanceof StretcherEntity) {
                StretcherEntity cart = (StretcherEntity)entity;
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.SUCCESS);
                if (clicker instanceof ServerPlayer) {
                    ServerPlayer medic = (ServerPlayer)clicker;
                    if (tPlayer instanceof ServerPlayer) {
                        ServerPlayer patient = (ServerPlayer)tPlayer;
                        MedicalHospital.clickPatient(medic, patient, cart);
                    }
                }
                return;
            }
            if (clicker instanceof ServerPlayer) {
                ServerPlayer medic = (ServerPlayer)clicker;
                if (tPlayer instanceof ServerPlayer) {
                    ServerPlayer patient = (ServerPlayer)tPlayer;
                    if (event.getHand() == InteractionHand.MAIN_HAND && held.isEmpty() && clicker.getOffhandItem().isEmpty() && !patient.isPassenger() && DownedManager.isDowned((Player)patient) && MedicalTransport.canTransport(medic)) {
                        MedicalTransport.interactDownedPatient(medic, patient);
                        event.setCanceled(true);
                        event.setCancellationResult(InteractionResult.SUCCESS);
                        return;
                    }
                }
            }
            if (preCanceled) {
                return;
            }
            double localY = event.getLocalPos().y;
            double eyeY = tPlayer.getEyeHeight();
            boolean isMouthArea = localY >= eyeY - 0.35 && localY <= eyeY + 0.15 && !GameplayEvents.isBehind(clicker, tPlayer);
            isHeadArea = localY >= eyeY - 0.35 && localY <= eyeY + 0.35;
            if (held.isEmpty() && event.getHand() == InteractionHand.MAIN_HAND) {
            }
        }
    }

    @SubscribeEvent(priority=EventPriority.HIGHEST, receiveCanceled=true)
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        boolean preCanceled = event.isCanceled();
        Player clicker = event.getEntity();
        if (DownedManager.isDowned(clicker)) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
            return;
        }
        Entity target = event.getTarget();
        if (preCanceled && clicker instanceof ServerPlayer) {
            ServerPlayer sClicker = (ServerPlayer)clicker;
            if (target instanceof MedkitDefibEntity || target instanceof StretcherEntity) {
                if (MedicalClaimBridge.shouldAllowMedicalEntityInteract(sClicker, target, event.getHand())) {
                    event.setCanceled(false);
                }
                return;
            }
        }
        if (!(target instanceof Player)) {
            return;
        }
        Player tPlayer = (Player)target;
        ItemStack held = clicker.getItemInHand(event.getHand());
        if (clicker.level().isClientSide) {
            boolean clientDowned = Boolean.TRUE.equals(DistExecutor.unsafeCallWhenOn((Dist)Dist.CLIENT, () -> () -> ClientDownedState.isDowned(tPlayer.getUUID())));
            if (clientDowned && (GameplayEvents.isBandageItem(held) || GameplayEvents.isMedkitItem(held))) {
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.SUCCESS);
            }
            return;
        }
        if (!(target instanceof ServerPlayer)) {
            return;
        }
        ServerPlayer targetPlayer = (ServerPlayer)target;
        ServerPlayer sClicker = (ServerPlayer)clicker;
        if (DownedManager.isDowned(clicker)) {
            event.setCanceled(true);
            return;
        }
        if (DownedManager.isDowned((Player)targetPlayer)) {
            event.setCanceled(true);
            ItemStack heldItem = clicker.getItemInHand(event.getHand());
            boolean isBandage = GameplayEvents.isBandageItem(heldItem);
            boolean isMedkit = GameplayEvents.isMedkitItem(heldItem);
            if (isBandage || isMedkit) {
                event.setCancellationResult(InteractionResult.SUCCESS);
                if (!MedicalCare.withinReach(sClicker, targetPlayer)) {
                    String msg = targetPlayer.getVehicle() instanceof AmbulanceEntity ? "Trebuie sa stai pe scaunul insotitorului din ambulanta!" : "Trebuie sa fii mai aproape de pacient!";
                    DownedManager.sendTitle(sClicker, "PREA DEPARTE", msg, ChatFormatting.RED, ChatFormatting.GRAY);
                    return;
                }
                if (DownedManager.isBeingHelped(targetPlayer.getId())) {
                    DownedManager.sendTitle(sClicker, "EROARE", "Cineva acorda deja primul ajutor!", ChatFormatting.RED, ChatFormatting.GRAY);
                    return;
                }
                int tier = GameplayEvents.resolveMedicalTier(heldItem, isBandage);
                long token = MedicalCare.begin(sClicker, targetPlayer, event.getHand());
                if (token == 0L) {
                    sClicker.displayClientMessage((Component)Component.literal((String)MedicalCare.rejectionMessage(sClicker, targetPlayer, heldItem, isMedkit)), true);
                    return;
                }
                if (!MedicalCare.hasActiveDefib(targetPlayer.getId())) {
                    ModNetwork.sendToPlayer(new S2C_OpenMedicalMinigame(targetPlayer.getId(), isMedkit, tier, token), sClicker);
                }
                ModNetwork.sendToPlayer(new S2C_SyncInteractionState(true), targetPlayer);
            }
            return;
        }
        if (preCanceled) {
            return;
        }
        if (HandcuffManager.isHandcuffed(clicker)) {
            event.setCanceled(true);
            return;
        }
        if (HandcuffManager.isHandcuffed((Player)targetPlayer)) {
            event.setCanceled(true);
            if (targetPlayer.isPassenger() && targetPlayer.getVehicle() instanceof Player) {
                return;
            }
        }
    }

    private static boolean tryHandleSelfHeal(Player player, ItemStack held) {
        if (!player.isShiftKeyDown()) {
            return false;
        }
        boolean isBandage = GameplayEvents.isBandageItem(held);
        boolean isMedkit = GameplayEvents.isMedkitItem(held);
        if (!isBandage && !isMedkit) {
            return false;
        }
        if (!player.level().isClientSide && player instanceof ServerPlayer) {
            ServerPlayer sPlayer = (ServerPlayer)player;
            MedicalConfigManager.MedicalItemConfig itemConfig = MedicalConfigManager.getConfig(held);
            if (itemConfig != null && !MedicalCare.hasItemPermission(sPlayer, itemConfig)) {
                if ("eutility.medkit".equals(itemConfig.permissionNode) && MedicalService.hasTreatmentRank(sPlayer)) {
                    DownedManager.sendTitle(sPlayer, "ESTI IN AFARA TUREI", "Intra in tura din tableta pentru a folosi trusa medicala!", ChatFormatting.RED, ChatFormatting.GRAY);
                } else {
                    DownedManager.sendTitle(sPlayer, "FARA PERMISIUNE", "Nu ai permisiunea de a folosi acest item!", ChatFormatting.RED, ChatFormatting.GRAY);
                }
                return true;
            }
            if (sPlayer.getCooldowns().isOnCooldown(held.getItem()) || SelfHealManager.isHealing((Player)sPlayer)) {
                return true;
            }
            int tier = GameplayEvents.resolveMedicalTier(held, isBandage);
            SelfHealManager.startSelfHeal(sPlayer, held, isMedkit, tier);
        }
        return true;
    }

    @SubscribeEvent(priority=EventPriority.HIGHEST, receiveCanceled=true)
    public static void onBlockInteract(PlayerInteractEvent.RightClickBlock event) {
        boolean preCanceled = event.isCanceled();
        Player player = event.getEntity();
        if (!preCanceled && player.isShiftKeyDown() && event.getItemStack().isEmpty() && !HandcuffManager.isHandcuffed(player)) {
        }
        if (HandcuffManager.isHandcuffed(player) || DownedManager.isDowned(player)) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
            event.setUseBlock(Event.Result.DENY);
            event.setUseItem(Event.Result.DENY);
            return;
        }
        ItemStack held = event.getItemStack();
        if (GameplayEvents.tryHandleSelfHeal(player, held)) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setUseBlock(Event.Result.DENY);
            event.setUseItem(Event.Result.DENY);
            return;
        }
        if (preCanceled && held.is((Item)ModItems.MEDICAL_TABLET.get())) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setUseBlock(Event.Result.DENY);
            event.setUseItem(Event.Result.DENY);
            if (player instanceof ServerPlayer) {
                ServerPlayer sPlayer = (ServerPlayer)player;
                MedicalService.open(sPlayer);
            }
        }
    }

    @SubscribeEvent(priority=EventPriority.HIGHEST, receiveCanceled=true)
    public static void onItemInteract(PlayerInteractEvent.RightClickItem event) {
        boolean preCanceled = event.isCanceled();
        Player player = event.getEntity();
        if (!preCanceled && player.isShiftKeyDown() && event.getItemStack().isEmpty() && !HandcuffManager.isHandcuffed(player)) {
        }
        if (HandcuffManager.isHandcuffed(player) || DownedManager.isDowned(player)) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
            return;
        }
        ItemStack held = event.getItemStack();
        if (GameplayEvents.tryHandleSelfHeal(player, held)) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
            return;
        }
        if (preCanceled && held.is((Item)ModItems.MEDICAL_TABLET.get())) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
            if (player instanceof ServerPlayer) {
                ServerPlayer sPlayer = (ServerPlayer)player;
                MedicalService.open(sPlayer);
            }
        }
    }

    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (HandcuffManager.isHandcuffed(event.getEntity()) || DownedManager.isDowned(event.getEntity())) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
            event.setUseBlock(Event.Result.DENY);
            event.setUseItem(Event.Result.DENY);
        }
    }

    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (event.getPlayer() != null && (HandcuffManager.isHandcuffed(event.getPlayer()) || DownedManager.isDowned(event.getPlayer()))) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void onBlockPlace(BlockEvent.EntityPlaceEvent event) {
        Player player;
        Entity entity = event.getEntity();
        if (entity instanceof Player && (HandcuffManager.isHandcuffed(player = (Player)entity) || DownedManager.isDowned(player))) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void onItemUseStart(LivingEntityUseItemEvent.Start event) {
        Player player;
        LivingEntity livingEntity = event.getEntity();
        if (livingEntity instanceof Player && (HandcuffManager.isHandcuffed(player = (Player)livingEntity) || DownedManager.isDowned(player))) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void onOpenContainer(PlayerContainerEvent.Open event) {
        if (HandcuffManager.isHandcuffed(event.getEntity()) || DownedManager.isDowned(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onCommand(CommandEvent event) {
        Entity entity;
        if (event != null && event.getParseResults() != null && event.getParseResults().getContext() != null && event.getParseResults().getContext().getSource() != null && (entity = ((CommandSourceStack)event.getParseResults().getContext().getSource()).getEntity()) instanceof ServerPlayer) {
            ServerPlayer player = (ServerPlayer)entity;
            if (player.hasPermissions(2) || PermissionHelper.hasRawPermission(player, "eutility.catuse.admin")) {
                return;
            }
            if (DownedManager.isDowned((Player)player)) {
                ModNetwork.sendGuiNotification(player, "Nu poti folosi comenzi cand esti doborat la pamant!", -52429);
                event.setCanceled(true);
            } else if (HandcuffManager.isHandcuffed((Player)player)) {
                ModNetwork.sendGuiNotification(player, "Nu poti folosi comenzi cand esti incatusat!", -52429);
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        ServerPlayer sPassenger;
        if (event.phase != TickEvent.Phase.START) {
            return;
        }
        Player player = event.player;
        if (player.level().isClientSide) {
            return;
        }
        ServerPlayer sPlayer = (ServerPlayer)player;
        MedicalTransport.tickCarrier(sPlayer);
        if (sPlayer.tickCount % 20 == 0) {
        }
        boolean flyingNow = sPlayer.getAbilities().flying;
        Boolean prevFlying = LAST_SYNCED_FLYING.put(sPlayer.getUUID(), flyingNow);
        if (prevFlying == null || prevFlying != flyingNow) {
        }
        if (sPlayer.getPersistentData().contains("eutility.allowed_regen_ticks")) {
            int allowedRegen = sPlayer.getPersistentData().getInt("eutility.allowed_regen_ticks");
            if (allowedRegen > 0) {
                sPlayer.getPersistentData().putInt("eutility.allowed_regen_ticks", allowedRegen - 1);
            } else {
                sPlayer.getPersistentData().remove("eutility.allowed_regen_ticks");
            }
        }
        if (DownedManager.isDowned(player)) {
            MedicalTransport.restore(sPlayer);
            player.setSprinting(false);
            MedicalCare.holdCritical(sPlayer);
            if (player.getPose() != Pose.SWIMMING) {
                player.setForcedPose(Pose.SWIMMING);
            }
            if (player.tickCount % 20 == 0) {
                DownedManager.tickDowned(sPlayer);
            }
            return;
        }
        SelfHealManager.tickPlayerHeal(sPlayer);
        if (player.isShiftKeyDown() && !player.getPassengers().isEmpty() && !player.isPassenger()) {
            for (Entity passenger : player.getPassengers()) {
                if (!(passenger instanceof ServerPlayer)) continue;
                sPassenger = (ServerPlayer)passenger;
                sPassenger.getPersistentData().putBoolean("eutility.bypass_cuff_dismount", true);
                sPassenger.getPersistentData().remove("eutility.carrier_uuid");
                sPassenger.getPersistentData().putBoolean("eutility.is_carried", false);
                sPassenger.stopRiding();
                sPassenger.getPersistentData().remove("eutility.bypass_cuff_dismount");
                HandcuffManager.removeSpeedModifier(sPlayer);
                ModNetwork.sendToAllTracking(new S2C_SyncCarryRelation(sPlayer.getId(), sPassenger.getId(), false), (Entity)sPlayer);
                sPassenger.teleportTo(sPlayer.getX(), sPlayer.getY(), sPlayer.getZ());
                ModNetwork.sendGuiNotification(sPlayer, "L-ai lasat jos.", -171);
            }
        }
        if (!player.getPassengers().isEmpty() && player.isPassenger()) {
            for (Entity passenger : player.getPassengers()) {
                if (!(passenger instanceof ServerPlayer)) continue;
                sPassenger = (ServerPlayer)passenger;
                sPassenger.getPersistentData().putBoolean("eutility.bypass_cuff_dismount", true);
                sPassenger.getPersistentData().remove("eutility.carrier_uuid");
                sPassenger.getPersistentData().putBoolean("eutility.is_carried", false);
                sPassenger.stopRiding();
                sPassenger.getPersistentData().remove("eutility.bypass_cuff_dismount");
                HandcuffManager.removeSpeedModifier(sPlayer);
                ModNetwork.sendToAllTracking(new S2C_SyncCarryRelation(sPlayer.getId(), sPassenger.getId(), false), (Entity)sPlayer);
                sPassenger.teleportTo(sPlayer.getX(), sPlayer.getY(), sPlayer.getZ());
            }
        }
        if (player.getPassengers().isEmpty()) {
            HandcuffManager.removeSpeedModifier(sPlayer);
        }
        if (HandcuffManager.isHandcuffed(player)) {
            ServerPlayer carrier;
            if (player.getPersistentData().hasUUID("eutility.carrier_uuid")) {
                UUID carrierUuid = player.getPersistentData().getUUID("eutility.carrier_uuid");
                carrier = player.getServer().getPlayerList().getPlayer(carrierUuid);
                if (carrier != null) {
                    if (carrier.isPassenger()) {
                        player.getPersistentData().putBoolean("eutility.bypass_cuff_dismount", true);
                        player.getPersistentData().remove("eutility.carrier_uuid");
                        player.getPersistentData().putBoolean("eutility.is_carried", false);
                        player.stopRiding();
                        player.getPersistentData().remove("eutility.bypass_cuff_dismount");
                        HandcuffManager.removeSpeedModifier(carrier);
                        ModNetwork.sendToAllTracking(new S2C_SyncCarryRelation(carrier.getId(), player.getId(), false), (Entity)carrier);
                        player.teleportTo(carrier.getX(), carrier.getY(), carrier.getZ());
                    } else if (player.getVehicle() != carrier && !player.isPassenger()) {
                        player.moveTo(carrier.getX(), carrier.getY(), carrier.getZ(), carrier.getYRot(), carrier.getXRot());
                        player.startRiding((Entity)carrier, true);
                    }
                } else {
                    player.getPersistentData().remove("eutility.carrier_uuid");
                    player.getPersistentData().putBoolean("eutility.is_carried", false);
                }
            }
            if (player.isPassenger()) {
                player.setDeltaMovement(Vec3.ZERO);
                player.fallDistance = 0.0f;
                Entity vehicle = player.getVehicle();
                if (vehicle instanceof ServerPlayer) {
                    carrier = (ServerPlayer)vehicle;
                    player.yBodyRot = carrier.yBodyRot;
                    player.yBodyRotO = carrier.yBodyRotO;
                }
            } else if (HandcuffManager.isInteracting(player.getId()) || HandcuffManager.isLegCuffed(player)) {
                player.setDeltaMovement(Vec3.ZERO);
            }
            if (player.tickCount % 20 == 0) {
                boolean isCarried;
                if (player.getPersistentData().getBoolean("eutility.leg_cuffed")) {
                    int legRemaining = player.getPersistentData().getInt("eutility.leg_cuff_time_remaining");
                    if (legRemaining <= 0) {
                        legRemaining = 600;
                    }
                    player.getPersistentData().putInt("eutility.leg_cuff_time_remaining", --legRemaining);
                    if (legRemaining <= 0) {
                        player.getPersistentData().putBoolean("eutility.leg_cuffed", false);
                        player.getPersistentData().remove("eutility.leg_cuff_time_remaining");
                        ModNetwork.sendGuiNotification(sPlayer, "Legaturile de la picioare s-au rupt/expirat!", -171);
                    }
                }
                isCarried = player.isPassenger() && player.getVehicle() instanceof Player;
                if (isCarried) {
                    player.getPersistentData().putBoolean("eutility.is_carried", true);
                    player.getPersistentData().putInt("eutility.cuff_time_remaining", 1800);
                    player.getPersistentData().putInt("eutility.time_since_dropped", 0);
                } else {
                    boolean wasCarried = player.getPersistentData().getBoolean("eutility.is_carried");
                    if (wasCarried) {
                        player.getPersistentData().putBoolean("eutility.is_carried", false);
                        player.getPersistentData().putInt("eutility.time_since_dropped", 0);
                    }
                    int dropped = player.getPersistentData().getInt("eutility.time_since_dropped");
                    player.getPersistentData().putInt("eutility.time_since_dropped", ++dropped);
                    if (dropped >= 300) {
                        int remaining = player.getPersistentData().getInt("eutility.cuff_time_remaining");
                        if (remaining <= 0) {
                            remaining = 1800;
                        }
                        player.getPersistentData().putInt("eutility.cuff_time_remaining", --remaining);
                        if (remaining <= 0) {
                            HandcuffManager.uncuff(sPlayer);
                        }
                    } else {
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        Entity entity = event.getTarget();
        if (entity instanceof ServerPlayer) {
            ServerPlayer trackedPlayer = (ServerPlayer)entity;
            ServerPlayer receiver = (ServerPlayer)event.getEntity();
            boolean cuffed = HandcuffManager.isHandcuffed((Player)trackedPlayer);
            boolean legCuffed = HandcuffManager.isLegCuffed((Player)trackedPlayer);
            for (Entity passenger : trackedPlayer.getPassengers()) {
                if (!(passenger instanceof ServerPlayer)) continue;
                ServerPlayer sPassenger = (ServerPlayer)passenger;
                if (MedicalTransport.carryingPatient((Player)trackedPlayer)) continue;
                ModNetwork.sendToPlayer(new S2C_SyncCarryRelation(trackedPlayer.getId(), sPassenger.getId(), true), receiver);
            }
            ModNetwork.sendToPlayer(new S2C_SyncDownedState(trackedPlayer), receiver);
            MedicalTransport.syncTransitionToTracker(trackedPlayer, receiver);
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        Player player = event.getEntity();
        if (player instanceof ServerPlayer) {
            ServerPlayer serverPlayer = (ServerPlayer)player;
            String medicalJson = new Gson().toJson(MedicalConfigManager.getFullConfig());
            ModNetwork.sendToPlayer(new S2C_SyncMedicalConfig(medicalJson), serverPlayer);
            boolean cuffed = HandcuffManager.isHandcuffed((Player)serverPlayer);
            boolean legCuffed = HandcuffManager.isLegCuffed((Player)serverPlayer);
            ModNetwork.sendToPlayer(new S2C_SyncInteractionState(false), serverPlayer);
            if (DownedManager.isDowned((Player)serverPlayer)) {
                ModNetwork.sendToPlayer(new S2C_SyncDownedState(serverPlayer), serverPlayer);
                DownedManager.applySpeedModifier(serverPlayer);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        Player player = event.getEntity();
        if (player instanceof ServerPlayer) {
            ServerPlayer player2 = (ServerPlayer)player;
            LAST_SYNCED_FLYING.remove(player2.getUUID());
            DownedManager.cleanHelpInteractionsOnDisconnect(player2.getUUID(), player2.getId(), player2.server);
            SelfHealManager.clearSelfHealOnDisconnect(player2);
            if (!player2.getPassengers().isEmpty()) {
                for (Entity passenger : player2.getPassengers()) {
                    if (!(passenger instanceof ServerPlayer)) continue;
                    ServerPlayer sPassenger = (ServerPlayer)passenger;
                    sPassenger.getPersistentData().putBoolean("eutility.bypass_cuff_dismount", true);
                    sPassenger.getPersistentData().remove("eutility.carrier_uuid");
                    sPassenger.getPersistentData().putBoolean("eutility.is_carried", false);
                    sPassenger.stopRiding();
                    sPassenger.getPersistentData().remove("eutility.bypass_cuff_dismount");
                    HandcuffManager.removeSpeedModifier(player2);
                    ModNetwork.sendToAllTracking(new S2C_SyncCarryRelation(player2.getId(), sPassenger.getId(), false), (Entity)player2);
                }
            }
            if (player2.isPassenger()) {
                Entity vehicle = player2.getVehicle();
                player2.getPersistentData().putBoolean("eutility.bypass_cuff_dismount", true);
                player2.stopRiding();
                player2.getPersistentData().remove("eutility.bypass_cuff_dismount");
                player2.getPersistentData().remove("eutility.carrier_uuid");
                player2.getPersistentData().putBoolean("eutility.is_carried", false);
                if (vehicle instanceof ServerPlayer) {
                    ServerPlayer carrier = (ServerPlayer)vehicle;
                    HandcuffManager.removeSpeedModifier(carrier);
                    ModNetwork.sendToAllTracking(new S2C_SyncCarryRelation(carrier.getId(), player2.getId(), false), (Entity)carrier);
                }
            }
            if (player2.server != null) {
            }
            BankRobberyLifecycle.checkParticipantLogout(player2);
        }
    }

    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void onEntityMount(EntityMountEvent event) {
        if (event.isMounting()) {
            Player mounted;
            Player passenger;
            ServerPlayer player;
            Entity entity = event.getEntityMounting();
            if (entity instanceof ServerPlayer && !(player = (ServerPlayer)entity).getPassengers().isEmpty()) {
                event.setCanceled(true);
                HandcuffManager.sendTitle(player, "EROARE", "Nu te poti urca in vehicul in timp ce cari pe cineva!", ChatFormatting.RED, ChatFormatting.GRAY);
                return;
            }
            if (MedicalTransport.authorized(event.getEntityMounting(), event.getEntityBeingMounted())) {
                return;
            }
            entity = event.getEntityMounting();
            if (entity instanceof Player && DownedManager.isDowned(passenger = (Player)entity)) {
                event.setCanceled(true);
                return;
            }
            entity = event.getEntityBeingMounted();
            if (entity instanceof Player && DownedManager.isDowned(mounted = (Player)entity)) {
                event.setCanceled(true);
                return;
            }
            entity = event.getEntityMounting();
            if (entity instanceof ServerPlayer && HandcuffManager.isHandcuffed(passenger = (ServerPlayer)entity)) {
                Entity vehicle = event.getEntityBeingMounted();
                if (vehicle instanceof ServerPlayer) {
                    UUID carrierUuid;
                    ServerPlayer carrier = (ServerPlayer)vehicle;
                    UUID uUID = carrierUuid = passenger.getPersistentData().hasUUID("eutility.carrier_uuid") ? passenger.getPersistentData().getUUID("eutility.carrier_uuid") : null;
                    if (carrierUuid == null || !carrierUuid.equals(carrier.getUUID())) {
                        event.setCanceled(true);
                    }
                } else if (vehicle instanceof VehicleEntity) {
                    if (!passenger.getPersistentData().getBoolean("eutility.bypass_cuff_mount")) {
                        event.setCanceled(true);
                    }
                } else {
                    event.setCanceled(true);
                }
            }
        } else if (event.isDismounting()) {
            ServerPlayer passenger;
            if (MedicalTransport.transferring(event.getEntityMounting())) {
                return;
            }
            Entity entity = event.getEntityMounting();
            if (entity instanceof ServerPlayer && HandcuffManager.isHandcuffed((Player)(passenger = (ServerPlayer)entity)) && !passenger.getPersistentData().getBoolean("eutility.bypass_cuff_dismount")) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.START) {
            DownedManager.checkHelpInteractionsTick(event.getServer());
            MedicalTransport.tickCarryTransitions(event.getServer());
        }
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        HospitalCommand.register((CommandDispatcher<CommandSourceStack>)event.getDispatcher());
        ReviveCommand.register((CommandDispatcher<CommandSourceStack>)event.getDispatcher());
        MedicalAdminCommand.register((CommandDispatcher<CommandSourceStack>)event.getDispatcher());
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        LivingEntity livingEntity = event.getEntity();
        if (livingEntity instanceof ServerPlayer) {
            ServerPlayer player = (ServerPlayer)livingEntity;
            if (DownedManager.isDowned((Player)player)) {
                player.getPersistentData().putBoolean("eutility.died_while_downed", true);
                DownedManager.clearDownedState(player);
                if (HandcuffManager.isHandcuffed((Player)player)) {
                    HandcuffManager.uncuff(player);
                }
                return;
            }
            event.setCanceled(true);
            DownedManager.down(player);
        }
    }

    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void onLivingDrops(LivingDropsEvent event) {
        ServerPlayer player;
        LivingEntity livingEntity = event.getEntity();
        if (livingEntity instanceof ServerPlayer && ((player = (ServerPlayer)livingEntity).getPersistentData().getBoolean("eutility.died_while_downed") || DownedManager.isDowned((Player)player))) {
            event.setCanceled(true);
            event.getDrops().clear();
        }
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        Player player = event.getEntity();
        if (player instanceof ServerPlayer) {
            ServerPlayer player2 = (ServerPlayer)player;
            BankRobberyLifecycle.checkParticipantDeath(player2);
            if (HandcuffManager.isHandcuffed((Player)player2)) {
                HandcuffManager.uncuff(player2);
            } else {
            }
            HandcuffManager.removeSpeedModifier(player2);
            DownedManager.cleanHelpInteractionsOnDisconnect(player2.getUUID(), player2.getId(), player2.server);
            if (playerId != null) {
            }
            if (player2.getPersistentData().getBoolean("eutility.died_while_downed")) {
                player2.getPersistentData().remove("eutility.died_while_downed");
                player2.setHealth(6.0f);
                HospitalManager.HospitalSpawn spawn = HospitalManager.getNearestHospital(player2);
                if (spawn != null) {
                    ResourceLocation dimLoc = new ResourceLocation(spawn.dimension);
                    ResourceKey dimKey = ResourceKey.create((ResourceKey)Registries.DIMENSION, (ResourceLocation)dimLoc);
                    ServerLevel destLevel = player2.server.getLevel(dimKey);
                    if (destLevel != null) {
                        player2.teleportTo(destLevel, spawn.x, spawn.y, spawn.z, spawn.yaw, 0.0f);
                    } else {
                        player2.teleportTo(spawn.x, spawn.y, spawn.z);
                        player2.setYRot(spawn.yaw);
                    }
                } else {
                    BlockPos spawnPos = player2.serverLevel().getSharedSpawnPos();
                    player2.teleportTo((double)spawnPos.getX() + 0.5, (double)spawnPos.getY(), (double)spawnPos.getZ() + 0.5);
                }
            }
            player2.containerMenu.broadcastChanges();
        }
    }

    @SubscribeEvent
    public static void onLivingJump(LivingEvent.LivingJumpEvent event) {
        Player player;
        LivingEntity livingEntity = event.getEntity();
        if (livingEntity instanceof Player && (DownedManager.isDowned(player = (Player)livingEntity) || SelfHealManager.isHealing(player))) {
            player.setDeltaMovement(player.getDeltaMovement().multiply(1.0, 0.0, 1.0));
        }
    }

    @SubscribeEvent
    public static void onItemToss(ItemTossEvent event) {
        if (DownedManager.isDowned(event.getPlayer())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLivingAttack(LivingAttackEvent event) {
        ServerPlayer player;
        LivingEntity livingEntity = event.getEntity();
        if (livingEntity instanceof ServerPlayer && DownedManager.isDowned((Player)(player = (ServerPlayer)livingEntity))) {
            if (event.getSource().is(DamageTypes.FELL_OUT_OF_WORLD) || event.getSource().is(DamageTypes.GENERIC)) {
                return;
            }
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        ServerPlayer player;
        LivingEntity livingEntity = event.getEntity();
        if (livingEntity instanceof ServerPlayer && SelfHealManager.isHealing((Player)(player = (ServerPlayer)livingEntity))) {
            SelfHealManager.cancelSelfHeal(player, "Ai fost atacat!");
        }
    }

    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void onItemPickup(EntityItemPickupEvent event) {
        if (HandcuffManager.isHandcuffed(event.getEntity()) || DownedManager.isDowned(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void onAttackEntity(AttackEntityEvent event) {
        Player clicker = event.getEntity();
        if (DownedManager.isDowned(clicker) || HandcuffManager.isHandcuffed(clicker)) {
            event.setCanceled(true);
            return;
        }
        Entity target = event.getTarget();
        if (target instanceof VehicleEntity) {
            List seats;
            VehicleEntity vehicle = (VehicleEntity)target;
            ServerPlayer carriedPlayer = null;
            for (Entity p : clicker.getPassengers()) {
                ServerPlayer sp;
                if (!(p instanceof ServerPlayer) || !HandcuffManager.isHandcuffed((Player)(sp = (ServerPlayer)p))) continue;
                carriedPlayer = sp;
                break;
            }
            if (carriedPlayer != null) {
                event.setCanceled(true);
                if (clicker.level().isClientSide) {
                    return;
                }
                ServerPlayer sClicker = (ServerPlayer)clicker;
                seats = vehicle.getProperties().getSeats();
                ArrayList availableSeats = new ArrayList();
                for (int i = 0; i < seats.size(); ++i) {
                    Seat seat = (Seat)seats.get(i);
                    if (seat.isDriverSeat() || !vehicle.getSeatTracker().isSeatAvailable(i)) continue;
                }
                if (availableSeats.isEmpty()) {
                    HandcuffManager.sendTitle(sClicker, "VEHICUL PLIN", "Toate locurile pentru pasageri sunt ocupate!", ChatFormatting.RED, ChatFormatting.GRAY);
                    return;
                }
                String vehicleName = vehicle.hasCustomName() ? vehicle.getCustomName().getString() : vehicle.getType().getDescription().getString();
                return;
            }
            seats = vehicle.getProperties().getSeats();
            for (Entity p : vehicle.getPassengers()) {
                ServerPlayer cuffedP;
                if (!(p instanceof ServerPlayer) || !HandcuffManager.isHandcuffed((Player)(cuffedP = (ServerPlayer)p))) continue;
                int seatIndex = vehicle.getSeatTracker().getSeatIndex(cuffedP.getUUID());
            }
            if (!cuffedPassengers.isEmpty()) {
                event.setCanceled(true);
                if (clicker.level().isClientSide) {
                    return;
                }
                ServerPlayer sClicker = (ServerPlayer)clicker;
                String vehicleName = vehicle.hasCustomName() ? vehicle.getCustomName().getString() : vehicle.getType().getDescription().getString();
                return;
            }
            return;
        }
        if (!(target instanceof Player)) {
            return;
        }
        Player targetPlayer = (Player)target;
        ItemStack held = clicker.getItemInHand(InteractionHand.MAIN_HAND);
        if (clicker.isShiftKeyDown() && held.isEmpty() && HandcuffManager.isHandcuffed(targetPlayer)) {
            if (!clicker.getPassengers().isEmpty() || clicker.isPassenger() || !targetPlayer.getPassengers().isEmpty() || targetPlayer.isPassenger()) {
                return;
            }
            event.setCanceled(true);
            if (clicker.level().isClientSide) {
                return;
            }
            ServerPlayer sClicker = (ServerPlayer)clicker;
            ServerPlayer sTarget = (ServerPlayer)targetPlayer;
            if ((double)sClicker.distanceTo((Entity)sTarget) > 1.0 || !GameplayEvents.isBehind((Player)sClicker, (Player)sTarget)) {
                HandcuffManager.sendTitle(sClicker, "EROARE", "Trebuie sa fii la spatele jucatorului si la maxim 1 bloc!", ChatFormatting.RED, ChatFormatting.GRAY);
                return;
            }
            if (!PermissionHelper.hasRawPermission(sClicker, "eutility.catuse")) {
                HandcuffManager.sendTitle(sClicker, "FARA PERMISIUNE", "Nu ai permisiunea de a folosi catusele!", ChatFormatting.RED, ChatFormatting.GRAY);
                return;
            }
            if (HandcuffManager.isInteracting(sTarget.getId())) {
                HandcuffManager.sendTitle(sClicker, "EROARE", "Cineva interactioneaza deja cu acest jucator!", ChatFormatting.RED, ChatFormatting.GRAY);
                return;
            }
            ModNetwork.sendToPlayer(new S2C_SyncInteractionState(true), sTarget);
        }
    }
}
