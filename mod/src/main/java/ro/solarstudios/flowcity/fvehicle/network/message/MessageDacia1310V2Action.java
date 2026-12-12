package ro.solarstudios.flowcity.fvehicle.network.message;

import ro.solarstudios.flowcity.fvehicle.entity.vehentity.ArticulatedVehicleActions;
import ro.solarstudios.flowcity.fvehicle.entity.vehicle.ecars.Dacia_1310_v2_Entity;
import ro.solarstudios.flowcity.fvehicle.network.message.IMessage;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.NetworkEvent;

public class MessageDacia1310V2Action
implements IMessage<MessageDacia1310V2Action> {
    private int entityId;
    @Nullable
    private Action action;

    public MessageDacia1310V2Action() {
    }

    public MessageDacia1310V2Action(int entityId, @Nullable Action action) {
        this.entityId = entityId;
        this.action = action;
    }

    public int getEntityId() {
        return this.entityId;
    }

    @Nullable
    public Action getAction() {
        return this.action;
    }

    @Override
    public void encode(MessageDacia1310V2Action message, FriendlyByteBuf buffer) {
        buffer.writeInt(message.entityId);
        buffer.writeByte(message.action != null ? message.action.ordinal() : -1);
    }

    @Override
    public MessageDacia1310V2Action decode(FriendlyByteBuf buffer) {
        int id = buffer.readInt();
        byte rawOrd = buffer.readByte();
        return new MessageDacia1310V2Action(id, Action.byId(rawOrd));
    }

    @Override
    public void handle(MessageDacia1310V2Action message, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context ctx = supplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player == null || message.action == null) {
                return;
            }
            Entity rawEntity = player.level().getEntity(message.entityId);
            if (rawEntity instanceof Dacia_1310_v2_Entity) {
                Dacia_1310_v2_Entity dacia = (Dacia_1310_v2_Entity)rawEntity;
                ArticulatedVehicleActions.handleServerAction(player, dacia, message.action, player.level().getGameTime());
                return;
            }
        });
        ctx.setPacketHandled(true);
    }

    public static void executeAuthorizedAction(ServerPlayer player, Dacia_1310_v2_Entity dacia, Action action, boolean isRidingThis, long gameTime) {
        ArticulatedVehicleActions.executeAuthorizedAction(player, dacia, action, isRidingThis, gameTime);
    }

    public static enum Action {
        TOGGLE_DOOR_FL,
        TOGGLE_DOOR_FR,
        TOGGLE_DOOR_RL,
        TOGGLE_DOOR_RR,
        ENTER_SEAT_0,
        ENTER_SEAT_1,
        ENTER_SEAT_2,
        ENTER_SEAT_3,
        TOGGLE_HOOD,
        REPAIR_ENGINE,
        TOGGLE_TRUNK_LID,
        OPEN_TRUNK_STORAGE,
        TOGGLE_WINDOW_FL,
        TOGGLE_WINDOW_FR,
        TOGGLE_WINDOW_RL,
        TOGGLE_WINDOW_RR,
        TOGGLE_HAZARDS,
        TOGGLE_HIGH_BEAM,
        TOGGLE_ROOF_RACK,
        REPLACE_WHEEL_FL,
        REPLACE_WHEEL_FR,
        REPLACE_WHEEL_RL,
        REPLACE_WHEEL_RR,
        TOGGLE_HEADLIGHTS,
        TOGGLE_TURN_LEFT,
        TOGGLE_TURN_RIGHT,
        INTERACT_STEERING_WHEEL,
        INTERACT_HORN;

        private static final Action[] VALUES;

        @Nullable
        public static Action byId(int id) {
            return id >= 0 && id < VALUES.length ? VALUES[id] : null;
        }

        static {
            VALUES = Action.values();
        }
    }
}
