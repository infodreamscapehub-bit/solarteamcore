package ro.solarstudios.flowcity.fvehicle.common.entity;

import ro.solarstudios.flowcity.fvehicle.network.PacketHandler;
import ro.solarstudios.flowcity.fvehicle.network.message.MessageSyncHeldVehicle;
import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.AutoRegisterCapability;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.util.INBTSerializable;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.network.PacketDistributor;

public class HeldVehicleDataHandler {
    public static void register() {
        MinecraftForge.EVENT_BUS.register(new HeldVehicleDataHandler());
    }

    public static boolean isHoldingVehicle(Player player) {
        HeldVehicle handler = HeldVehicleDataHandler.getInteractionHandler(player);
        if (handler == null) {
            return false;
        }
        return !handler.getVehicleTag().isEmpty();
    }

    public static CompoundTag getHeldVehicle(Player player) {
        HeldVehicle handler = HeldVehicleDataHandler.getInteractionHandler(player);
        if (handler != null) {
            return handler.getVehicleTag();
        }
        return new CompoundTag();
    }

    public static void setHeldVehicle(Player player, CompoundTag vehicleTag) {
        HeldVehicle handler = HeldVehicleDataHandler.getInteractionHandler(player);
        if (handler != null) {
            handler.setVehicleTag(vehicleTag);
        }
        if (!player.level().isClientSide) {
            PacketHandler.instance.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), new MessageSyncHeldVehicle(player.getId(), vehicleTag));
        }
    }

    @Nullable
    public static HeldVehicle getInteractionHandler(Player player) {
        return (HeldVehicle)player.getCapability(Cap.TYPE, Direction.DOWN).orElse(null);
    }

    @SubscribeEvent
    public void attachCapabilities(AttachCapabilitiesEvent<Entity> event) {
        if (event.getObject() instanceof Player) {
            event.addCapability(new ResourceLocation("fvehicle", "held_vehicle"), (ICapabilityProvider)new Cap(new HeldVehicle()));
        }
    }

    @SubscribeEvent
    public void onPlayerClone(PlayerEvent.Clone event) {
        if (event.isWasDeath()) {
            return;
        }
        CompoundTag vehicleTag = HeldVehicleDataHandler.getHeldVehicle(event.getOriginal());
        if (!vehicleTag.isEmpty()) {
            HeldVehicleDataHandler.setHeldVehicle(event.getEntity(), vehicleTag);
        }
    }

    @SubscribeEvent
    public void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof Player) {
            Player player = (Player)event.getTarget();
            CompoundTag vehicleTag = HeldVehicleDataHandler.getHeldVehicle(player);
            PacketHandler.instance.send(PacketDistributor.PLAYER.with(() -> (ServerPlayer)event.getEntity()), new MessageSyncHeldVehicle(player.getId(), vehicleTag));
        }
    }

    @SubscribeEvent
    public void onPlayerJoinLevel(EntityJoinLevelEvent event) {
        Entity entity = event.getEntity();
        if (entity instanceof Player && !event.getLevel().isClientSide) {
            Player player = (Player)entity;
            CompoundTag vehicleTag = HeldVehicleDataHandler.getHeldVehicle(player);
            PacketHandler.instance.send(PacketDistributor.PLAYER.with(() -> (ServerPlayer)player), new MessageSyncHeldVehicle(player.getId(), vehicleTag));
        }
    }

    @AutoRegisterCapability
    public static class HeldVehicle
    implements INBTSerializable<CompoundTag> {
        private CompoundTag compound = new CompoundTag();

        public void setVehicleTag(CompoundTag tagCompound) {
            this.compound = tagCompound;
        }

        public CompoundTag getVehicleTag() {
            return this.compound;
        }

        public CompoundTag serializeNBT() {
            return this.compound;
        }

        public void deserializeNBT(CompoundTag nbt) {
            this.compound = nbt;
        }
    }

    public static class Cap
    implements ICapabilitySerializable<CompoundTag> {
        public static final ResourceLocation ID = new ResourceLocation("fvehicle", "held_vehicle");
        public static final Capability<HeldVehicle> TYPE = CapabilityManager.get((CapabilityToken)new CapabilityToken<HeldVehicle>(){});
        private final HeldVehicle heldVehicle;
        private final LazyOptional<HeldVehicle> cachedOptionalValue;

        public Cap(HeldVehicle heldVehicle) {
            this.heldVehicle = heldVehicle;
            this.cachedOptionalValue = LazyOptional.of(() -> this.heldVehicle);
        }

        public CompoundTag serializeNBT() {
            return this.heldVehicle.serializeNBT();
        }

        public void deserializeNBT(CompoundTag nbt) {
            this.heldVehicle.deserializeNBT(nbt);
        }

        @Nonnull
        public <T> LazyOptional<T> getCapability(@Nonnull Capability<T> cap, @Nullable Direction side) {
            return TYPE.orEmpty(cap, this.cachedOptionalValue);
        }
    }
}
