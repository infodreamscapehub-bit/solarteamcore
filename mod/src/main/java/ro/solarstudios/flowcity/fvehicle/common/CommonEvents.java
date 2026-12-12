package ro.solarstudios.flowcity.fvehicle.common;

import ro.solarstudios.flowcity.fvehicle.Config;
import ro.solarstudios.flowcity.fvehicle.command.VehicleLockCommand;
import ro.solarstudios.flowcity.fvehicle.command.VehiclePickupCommand;
import ro.solarstudios.flowcity.fvehicle.common.entity.HeldVehicleDataHandler;
import ro.solarstudios.flowcity.fvehicle.debug.GeoDebugCommand;
import ro.solarstudios.flowcity.fvehicle.debug.VehicleDebugCommand;
import ro.solarstudios.flowcity.fvehicle.entity.EntityJack;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.MotorcycleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.TrailerEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.VehicleEntity;
import ro.solarstudios.flowcity.fvehicle.init.ModBlocks;
import ro.solarstudios.flowcity.fvehicle.init.ModDataKeys;
import ro.solarstudios.flowcity.fvehicle.init.ModSounds;
import ro.solarstudios.flowcity.fvehicle.item.FluidPipeItem;
import ro.solarstudios.flowcity.fvehicle.network.PacketHandler;
import ro.solarstudios.flowcity.fvehicle.network.message.MessageThrowVehicle;
import ro.solarstudios.flowcity.fvehicle.tileentity.GasPumpTileEntity;
import ro.solarstudios.flowcity.fvehicle.tileentity.JackTileEntity;
import com.google.common.collect.ImmutableList;
import com.mojang.brigadier.CommandDispatcher;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityMountEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.MissingMappingsEvent;
import net.minecraftforge.server.permission.events.PermissionGatherEvent;
import net.minecraftforge.server.permission.nodes.PermissionDynamicContextKey;
import net.minecraftforge.server.permission.nodes.PermissionNode;
import net.minecraftforge.server.permission.nodes.PermissionTypes;

public class CommonEvents {
    private static final List<String> IGNORE_ITEMS;
    private static final List<String> IGNORE_SOUNDS;
    private static final List<String> IGNORE_ENTITIES;

    @SubscribeEvent
    public void onRegisterCommands(RegisterCommandsEvent event) {
        GeoDebugCommand.register((CommandDispatcher<CommandSourceStack>)event.getDispatcher());
        VehicleDebugCommand.register((CommandDispatcher<CommandSourceStack>)event.getDispatcher());
        VehiclePickupCommand.register((CommandDispatcher<CommandSourceStack>)event.getDispatcher());
        VehicleLockCommand.register((CommandDispatcher<CommandSourceStack>)event.getDispatcher());
    }

    @SubscribeEvent
    public void onPermissionGather(PermissionGatherEvent.Nodes event) {
        event.addNodes(new PermissionNode[]{new PermissionNode("evehicle", "pickup", PermissionTypes.BOOLEAN, (player, playerUUID, context) -> false, new PermissionDynamicContextKey[0])});
    }

    @SubscribeEvent
    public void onMissingItem(MissingMappingsEvent event) {
        List mappings = event.getMappings(ForgeRegistries.ITEMS.getRegistryKey(), "fvehicle");
        Iterator iterator = mappings.iterator();
        while (iterator.hasNext()) {
            MissingMappingsEvent.Mapping missing = (MissingMappingsEvent.Mapping)iterator.next();
            if (!missing.getKey().getNamespace().equals("fvehicle") || !IGNORE_ITEMS.contains(missing.getKey().getPath())) continue;
            missing.ignore();
        }
        return;
    }

    @SubscribeEvent
    public void onMissingSound(MissingMappingsEvent event) {
        List mappings = event.getMappings(ForgeRegistries.SOUND_EVENTS.getRegistryKey(), "fvehicle");
        Iterator iterator = mappings.iterator();
        while (iterator.hasNext()) {
            MissingMappingsEvent.Mapping missing = (MissingMappingsEvent.Mapping)iterator.next();
            if (!missing.getKey().getNamespace().equals("fvehicle") || !IGNORE_SOUNDS.contains(missing.getKey().getPath())) continue;
            missing.ignore();
        }
        return;
    }

    @SubscribeEvent
    public void onMissingEntity(MissingMappingsEvent event) {
        List mappings = event.getMappings(ForgeRegistries.ENTITY_TYPES.getRegistryKey(), "fvehicle");
        Iterator iterator = mappings.iterator();
        while (iterator.hasNext()) {
            MissingMappingsEvent.Mapping missing = (MissingMappingsEvent.Mapping)iterator.next();
            if (!missing.getKey().getNamespace().equals("fvehicle") || !IGNORE_ENTITIES.contains(missing.getKey().getPath())) continue;
            missing.ignore();
        }
        return;
    }

    @SubscribeEvent
    public void onPlayerInteract(PlayerInteractEvent.EntityInteractSpecific event) {
        MotorcycleEntity moto;
        Player player = event.getEntity();
        if (player != null && (player.getPersistentData().getBoolean("eutility.is_downed") || player.getPersistentData().getBoolean("eutility.is_handcuffed"))) {
            event.setCanceled(true);
            return;
        }
        Entity entity = event.getTarget();
        if (entity instanceof MotorcycleEntity && ((moto = (MotorcycleEntity)entity).isOnPaddockStands() || moto.isPaddockStandAnimating())) {
            return;
        }
        if (event.getHand() == InteractionHand.MAIN_HAND && player.isCrouching() && !player.isSpectator() && event.getTarget() instanceof VehicleEntity && !HeldVehicleDataHandler.isHoldingVehicle(player)) {
            if ((event.getTarget().getPersistentData().getBoolean("IsCourierVan") || event.getTarget().getPersistentData().getBoolean("DriveSchoolVehicle")) && !player.hasPermissions(2)) {
                event.setCanceled(true);
                return;
            }
            if (!VehiclePickupCommand.isPickupAllowed(player.getUUID())) {
                event.setCanceled(true);
                return;
            }
        }
        if (CommonEvents.pickUpVehicle(event.getLevel(), player, event.getHand(), event.getTarget())) {
            event.setCanceled(true);
        }
    }

    public static boolean pickUpVehicle(Level world, Player player, InteractionHand hand, Entity targetEntity) {
        MotorcycleEntity moto;
        if (player != null && (player.getPersistentData().getBoolean("eutility.is_downed") || player.getPersistentData().getBoolean("eutility.is_handcuffed"))) {
            return false;
        }
        if (targetEntity instanceof MotorcycleEntity && ((moto = (MotorcycleEntity)targetEntity).isOnPaddockStands() || moto.isPaddockStandAnimating())) {
            return false;
        }
        if (hand == InteractionHand.MAIN_HAND && !world.isClientSide && player.isCrouching() && !player.isSpectator() && ((Boolean)Config.SERVER.pickUpVehicles.get()).booleanValue()) {
            EntityType entityType;
            Entity vehicle;
            Optional optional;
            CompoundTag tagCompound;
            if ((targetEntity.getPersistentData().getBoolean("IsCourierVan") || targetEntity.getPersistentData().getBoolean("DriveSchoolVehicle")) && !player.hasPermissions(2)) {
                return false;
            }
            if (!VehiclePickupCommand.isPickupAllowed(player.getUUID())) {
                return false;
            }
            if (!HeldVehicleDataHandler.isHoldingVehicle(player)) {
                if (targetEntity instanceof VehicleEntity && !targetEntity.isVehicle() && targetEntity.isAlive()) {
                    tagCompound = new CompoundTag();
                    String id = CommonEvents.getEntityString(targetEntity);
                    if (id != null) {
                        ((VehicleEntity)targetEntity).setTrailerAndPulling(null);
                        tagCompound.putString("id", id);
                        targetEntity.saveWithoutId(tagCompound);
                        HeldVehicleDataHandler.setHeldVehicle(player, tagCompound);
                        targetEntity.remove(Entity.RemovalReason.DISCARDED);
                        world.playSound(null, player.getX(), player.getY(), player.getZ(), (SoundEvent)ModSounds.ENTITY_VEHICLE_PICK_UP.get(), SoundSource.PLAYERS, 1.0f, 1.0f);
                        return true;
                    }
                }
            } else if (targetEntity instanceof TrailerEntity && !targetEntity.isVehicle() && targetEntity.isAlive() && (optional = EntityType.byString((String)(tagCompound = HeldVehicleDataHandler.getHeldVehicle(player)).getString("id"))).isPresent() && (vehicle = (entityType = (EntityType)optional.get()).create(world)) instanceof VehicleEntity && ((VehicleEntity)vehicle).canMountTrailer()) {
                vehicle.load(tagCompound);
                vehicle.absMoveTo(targetEntity.getX(), targetEntity.getY(), targetEntity.getZ(), targetEntity.getYRot(), targetEntity.getXRot());
                HeldVehicleDataHandler.setHeldVehicle(player, new CompoundTag());
                world.addFreshEntity(vehicle);
                world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.PLAYERS, 1.0f, 1.0f);
                vehicle.startRiding(targetEntity);
                return true;
            }
        }
        return false;
    }

    @SubscribeEvent
    public void onPlayerInteract(PlayerInteractEvent.RightClickBlock event) {
        if (event.getHand() == InteractionHand.OFF_HAND) {
            return;
        }
        Player player = event.getEntity();
        if (player != null && (player.getPersistentData().getBoolean("eutility.is_downed") || player.getPersistentData().getBoolean("eutility.is_handcuffed"))) {
            event.setCanceled(true);
            return;
        }
        Level world = event.getLevel();
        if (!world.isClientSide()) {
            if (HeldVehicleDataHandler.isHoldingVehicle(player)) {
                if (event.getFace() == Direction.UP) {
                    BlockPos pos = event.getPos();
                    BlockEntity tileEntity = event.getLevel().getBlockEntity(pos);
                    if (tileEntity instanceof JackTileEntity) {
                        JackTileEntity jack = (JackTileEntity)tileEntity;
                        if (jack.getJack() == null) {
                            CompoundTag tagCompound = HeldVehicleDataHandler.getHeldVehicle(player);
                            EntityType.byString((String)tagCompound.getString("id")).ifPresent(entityType -> {
                                Entity entity = entityType.create(world);
                                if (entity instanceof VehicleEntity) {
                                    entity.load(tagCompound);
                                    HeldVehicleDataHandler.setHeldVehicle(player, new CompoundTag());
                                    entity.fallDistance = 0.0f;
                                    entity.setYRot((player.getYHeadRot() + 90.0f) % 360.0f);
                                    jack.setVehicle((VehicleEntity)entity);
                                    if (jack.getJack() != null) {
                                        EntityJack entityJack = jack.getJack();
                                        entityJack.rideTick();
                                        entity.moveTo(entity.getX(), entity.getY(), entity.getZ(), entity.getYRot(), entity.getXRot());
                                    }
                                    world.addFreshEntity(entity);
                                    world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.PLAYERS, 1.0f, 1.0f);
                                }
                            });
                        }
                        event.setCanceled(true);
                        event.setCancellationResult(InteractionResult.SUCCESS);
                        return;
                    }
                }
                if (player.isCrouching()) {
                    HitResult result = player.pick(10.0, 0.0f, false);
                    Vec3 clickedVec = result.getLocation();
                    if (clickedVec == null || event.getFace() != Direction.UP) {
                        event.setCanceled(true);
                        return;
                    }
                    CompoundTag tagCompound = HeldVehicleDataHandler.getHeldVehicle(player);
                    EntityType.byString((String)tagCompound.getString("id")).ifPresent(entityType -> {
                        Entity entity = entityType.create(player.level());
                        if (entity instanceof VehicleEntity) {
                            entity.load(tagCompound);
                            float rotation = (player.getYHeadRot() + 90.0f) % 360.0f;
                            Vec3 heldOffset = ((VehicleEntity)entity).getProperties().getHeldOffset().yRot((float)Math.toRadians(-player.getYHeadRot()));
                            entity.absMoveTo(clickedVec.x + heldOffset.x * 0.0625, clickedVec.y, clickedVec.z + heldOffset.z * 0.0625, rotation, 0.0f);
                            entity.fallDistance = 0.0f;
                            if (!world.noCollision(entity, entity.getBoundingBox().inflate(0.0, -0.1, 0.0))) {
                                return;
                            }
                            HeldVehicleDataHandler.setHeldVehicle(player, new CompoundTag());
                            world.addFreshEntity(entity);
                            world.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.PLAYERS, 1.0f, 1.0f);
                            event.setCanceled(true);
                            event.setCancellationResult(InteractionResult.SUCCESS);
                        }
                    });
                }
            }
        } else if (HeldVehicleDataHandler.isHoldingVehicle(player)) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
        }
    }

    @SubscribeEvent
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (event.getHand() == InteractionHand.OFF_HAND) {
            return;
        }
        Level world = event.getLevel();
        if (world.isClientSide && (event instanceof PlayerInteractEvent.RightClickEmpty || event instanceof PlayerInteractEvent.RightClickItem)) {
            Player player = event.getEntity();
            float reach = (float)player.getAttribute((Attribute)ForgeMod.BLOCK_REACH.get()).getValue();
            reach = player.isCreative() ? reach : reach - 0.5f;
            HitResult result = player.pick((double)reach, 0.0f, false);
            if (result.getType() == HitResult.Type.BLOCK) {
                return;
            }
            if (HeldVehicleDataHandler.isHoldingVehicle(player)) {
                if (player.isCrouching()) {
                    PacketHandler.instance.sendToServer(new MessageThrowVehicle());
                }
                if (event.isCancelable()) {
                    event.setCanceled(true);
                    event.setCancellationResult(InteractionResult.SUCCESS);
                }
            }
        }
    }

    private static String getEntityString(Entity entity) {
        return ForgeRegistries.ENTITY_TYPES.getKey(entity.getType()).toString();
    }

    @SubscribeEvent
    public void onPlayerDeath(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity instanceof Player) {
            Player player = (Player)entity;
            this.dropVehicle(player);
        }
    }

    private void dropVehicle(Player player) {
        CompoundTag tagCompound = HeldVehicleDataHandler.getHeldVehicle(player);
        if (!tagCompound.isEmpty()) {
            HeldVehicleDataHandler.setHeldVehicle(player, new CompoundTag());
            EntityType.byString((String)tagCompound.getString("id")).ifPresent(entityType -> {
                Entity vehicle = entityType.create(player.level());
                if (vehicle instanceof VehicleEntity) {
                    vehicle.load(tagCompound);
                    float rotation = (player.getYHeadRot() + 90.0f) % 360.0f;
                    Vec3 heldOffset = ((VehicleEntity)vehicle).getProperties().getHeldOffset().yRot((float)Math.toRadians(-player.getYHeadRot()));
                    vehicle.absMoveTo(player.getX() + heldOffset.x * 0.0625, player.getY() + (double)player.getEyeHeight() + heldOffset.y * 0.0625, player.getZ() + heldOffset.z * 0.0625, rotation, 0.0f);
                    player.level().addFreshEntity(vehicle);
                }
            });
        }
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            BlockEntity tileEntity;
            Optional pos;
            int trailerId;
            Player player = event.player;
            Level world = player.level();
            if (!world.isClientSide() && player.isCrouching() && (trailerId = ((Integer)ModDataKeys.TRAILER.getValue((Entity)player)).intValue()) != -1) {
                Entity entity = world.getEntity(trailerId);
                if (entity instanceof TrailerEntity) {
                    ((TrailerEntity)entity).resetPullingOrMaybeTrailer();
                }
                ModDataKeys.TRAILER.setValue((Entity)player, -1);
            }
            if (!world.isClientSide && player.isSpectator()) {
                this.dropVehicle(player);
            }
            if ((pos = (Optional)ModDataKeys.GAS_PUMP.getValue((Entity)player)).isPresent() && !((tileEntity = world.getBlockEntity((BlockPos)pos.get())) instanceof GasPumpTileEntity)) {
                ModDataKeys.GAS_PUMP.setValue((Entity)player, Optional.empty());
            }
        }
    }

    @SubscribeEvent
    public void onRightClick(PlayerInteractEvent.RightClickItem event) {
        if (((Optional)ModDataKeys.GAS_PUMP.getValue((Entity)event.getEntity())).isPresent()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onRightClick(PlayerInteractEvent.RightClickBlock event) {
        BlockEntity relativeTileEntity;
        BlockState state = event.getLevel().getBlockState(event.getPos());
        if (state.getBlock() != ModBlocks.GAS_PUMP.get() && ((Optional)ModDataKeys.GAS_PUMP.getValue((Entity)event.getEntity())).isPresent()) {
            event.setCanceled(true);
        } else if (event.getItemStack().getItem() instanceof FluidPipeItem && (relativeTileEntity = event.getLevel().getBlockEntity(event.getPos())) != null && relativeTileEntity.getCapability(ForgeCapabilities.FLUID_HANDLER, event.getFace()).isPresent()) {
            event.setUseBlock(Event.Result.DENY);
            event.setUseItem(Event.Result.ALLOW);
        }
    }

    @SubscribeEvent
    public void onEntityMount(EntityMountEvent event) {
        ServerPlayer player;
        MotorcycleEntity bike;
        if (event.getLevel().isClientSide() || event.isMounting()) {
            return;
        }
        Entity entity = event.getEntityBeingMounted();
        if (entity instanceof MotorcycleEntity && (bike = (MotorcycleEntity)entity).supportsMountDismountAnimation() && (entity = event.getEntityMounting()) instanceof ServerPlayer && !bike.handleServerDismountAttempt(player = (ServerPlayer)entity)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        Player player = event.getEntity();
        Entity entity = player.getVehicle();
        if (entity instanceof MotorcycleEntity) {
            MotorcycleEntity bike = (MotorcycleEntity)entity;
            if (player instanceof ServerPlayer) {
                ServerPlayer sp = (ServerPlayer)player;
                bike.abortMountDismountForLogout(sp);
            }
        }
        if (player.getVehicle() instanceof VehicleEntity) {
            player.stopRiding();
        }
        VehiclePickupCommand.removePlayer(player.getUUID());
    }

    static {
        ImmutableList.Builder builder = ImmutableList.builder();
        builder.add("body");
        builder.add("atv");
        builder.add("go_kart");
        IGNORE_ITEMS = builder.build();
        builder = ImmutableList.builder();
        builder.add("idle");
        builder.add("driving");
        IGNORE_SOUNDS = builder.build();
        builder = ImmutableList.builder();
        builder.add("vehicle_atv");
        builder.add("couch");
        builder.add("bath");
        IGNORE_ENTITIES = builder.build();
    }
}
