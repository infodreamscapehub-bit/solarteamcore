package ro.solarstudios.flowcity.fvehicle.network.message;

import ro.solarstudios.flowcity.fvehicle.Config;
import ro.solarstudios.flowcity.fvehicle.block.VehicleCrateBlock;
import ro.solarstudios.flowcity.fvehicle.common.VehicleRegistry;
import ro.solarstudios.flowcity.fvehicle.crafting.WorkstationRecipe;
import ro.solarstudios.flowcity.fvehicle.crafting.WorkstationRecipes;
import ro.solarstudios.flowcity.fvehicle.entity.EngineType;
import ro.solarstudios.flowcity.fvehicle.entity.IEngineType;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.PoweredVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.VehicleEntity;
import ro.solarstudios.flowcity.fvehicle.inventory.container.WorkstationContainer;
import ro.solarstudios.flowcity.fvehicle.item.EngineItem;
import ro.solarstudios.flowcity.fvehicle.item.WheelItem;
import ro.solarstudios.flowcity.fvehicle.network.message.IMessage;
import ro.solarstudios.flowcity.fvehicle.tileentity.WorkstationTileEntity;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.registries.ForgeRegistries;

public class MessageCraftVehicle
implements IMessage<MessageCraftVehicle> {
    private String vehicleId;
    private BlockPos pos;

    public MessageCraftVehicle() {
    }

    public MessageCraftVehicle(String vehicleId, BlockPos pos) {
        this.vehicleId = vehicleId;
        this.pos = pos;
    }

    @Override
    public void encode(MessageCraftVehicle message, FriendlyByteBuf buffer) {
        buffer.writeUtf(message.vehicleId, 128);
        buffer.writeBlockPos(message.pos);
    }

    @Override
    public MessageCraftVehicle decode(FriendlyByteBuf buffer) {
        return new MessageCraftVehicle(buffer.readUtf(128), buffer.readBlockPos());
    }

    @Override
    public void handle(MessageCraftVehicle message, Supplier<NetworkEvent.Context> supplier) {
        supplier.get().enqueueWork(() -> {
            ItemStack workstationWheelStack;
            ItemStack workstationEngineStack;
            ItemStack workstationDyeStack;
            WorkstationTileEntity workstationTileEntity;
            ServerPlayer player = ((NetworkEvent.Context)supplier.get()).getSender();
            if (player == null) {
                return;
            }
            Level world = player.level();
            if (!(player.containerMenu instanceof WorkstationContainer)) {
                return;
            }
            WorkstationContainer workstation = (WorkstationContainer)player.containerMenu;
            if (!workstation.getPos().equals(message.pos)) {
                return;
            }
            ResourceLocation entityId = ResourceLocation.tryParse((String)message.vehicleId);
            if (entityId == null) {
                return;
            }
            if (((List)Config.SERVER.disabledVehicles.get()).contains(entityId.toString())) {
                return;
            }
            EntityType entityType = (EntityType)ForgeRegistries.ENTITY_TYPES.getValue(entityId);
            if (entityType == null) {
                return;
            }
            if (VehicleRegistry.getRegisteredVehicleTypes().stream().noneMatch(entry -> ((EntityType)entry.get()).equals(entityType))) {
                return;
            }
            WorkstationRecipe recipe = WorkstationRecipes.getRecipe(entityType, world);
            if (recipe == null || !recipe.hasMaterials((Player)player)) {
                return;
            }
            Entity entity = entityType.create(world);
            if (!(entity instanceof VehicleEntity)) {
                return;
            }
            IEngineType engineType = EngineType.NONE;
            VehicleEntity vehicle = (VehicleEntity)entity;
            if (vehicle instanceof PoweredVehicleEntity) {
                ItemStack wheel;
                PoweredVehicleEntity entityPoweredVehicle = (PoweredVehicleEntity)entity;
                engineType = entityPoweredVehicle.getProperties().getEngineType();
                workstationTileEntity = workstation.getTileEntity();
                ItemStack workstationEngine = workstationTileEntity.getItem(1);
                if (workstationEngine.isEmpty() || !(workstationEngine.getItem() instanceof EngineItem)) {
                    return;
                }
                IEngineType engineType2 = ((EngineItem)workstationEngine.getItem()).getEngineType();
                if (engineType != EngineType.NONE && engineType != engineType2) {
                    return;
                }
                if (entityPoweredVehicle.canChangeWheels() && !((wheel = (ItemStack)workstationTileEntity.getInventory().get(2)).getItem() instanceof WheelItem)) {
                    return;
                }
            }
            int color = vehicle.getProperties().getFactoryColor();
            recipe.consumeMaterials((Player)player);
            workstationTileEntity = workstation.getTileEntity();
            if (vehicle.canBeColored() && (workstationDyeStack = (ItemStack)workstationTileEntity.getInventory().get(0)).getItem() instanceof DyeItem) {
                DyeItem dyeItem = (DyeItem)workstationDyeStack.getItem();
                color = dyeItem.getDyeColor().getTextColor();
                workstationTileEntity.getInventory().set(0, ItemStack.EMPTY);
            }
            ItemStack engineStack = ItemStack.EMPTY;
            if (engineType != EngineType.NONE && (workstationEngineStack = (ItemStack)workstationTileEntity.getInventory().get(1)).getItem() instanceof EngineItem) {
                engineStack = workstationEngineStack.copy();
                workstationTileEntity.getInventory().set(1, ItemStack.EMPTY);
            }
            ItemStack wheelStack = ItemStack.EMPTY;
            if (vehicle instanceof PoweredVehicleEntity && ((PoweredVehicleEntity)vehicle).canChangeWheels() && (workstationWheelStack = (ItemStack)workstationTileEntity.getInventory().get(2)).getItem() instanceof WheelItem) {
                wheelStack = workstationWheelStack.copy();
                workstationTileEntity.getInventory().set(2, ItemStack.EMPTY);
            }
            ItemStack stack = VehicleCrateBlock.create(entityId, color, engineStack, wheelStack);
            world.addFreshEntity((Entity)new ItemEntity(world, (double)message.pos.getX() + 0.5, (double)message.pos.getY() + 1.125, (double)message.pos.getZ() + 0.5, stack));
        });
        supplier.get().setPacketHandled(true);
    }
}
