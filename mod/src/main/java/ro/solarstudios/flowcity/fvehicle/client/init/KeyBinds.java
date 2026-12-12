package ro.solarstudios.flowcity.fvehicle.client.init;

import ro.solarstudios.flowcity.fvehicle.entity.vehentity.VehicleEntity;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.IKeyConflictContext;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="flowcitycore", bus=Mod.EventBusSubscriber.Bus.MOD, value={Dist.CLIENT})
public class KeyBinds {
    public static final IKeyConflictContext RIDING_VEHICLE = new IKeyConflictContext(){

        public boolean isActive() {
            LocalPlayer player = Minecraft.getInstance().player;
            if (player != null && player.getVehicle() instanceof VehicleEntity) {
                return KeyConflictContext.IN_GAME.isActive();
            }
            return false;
        }

        public boolean conflicts(IKeyConflictContext other) {
            return other == this;
        }
    };
    public static final KeyMapping KEY_HORN = new KeyMapping("key.fvehicle.horn", 72, "key.categories.vehicle");
    public static final KeyMapping KEY_CYCLE_SEATS = new KeyMapping("key.fvehicle.cycle_seats", 67, "key.categories.vehicle");
    public static final KeyMapping KEY_HEADLIGHTS = new KeyMapping("key.fvehicle.headlights", 76, "key.categories.vehicle");

    @SubscribeEvent
    public static void registerKeyBinds(RegisterKeyMappingsEvent event) {
        event.register(KEY_HORN);
        event.register(KEY_CYCLE_SEATS);
        event.register(KEY_HEADLIGHTS);
    }

    static {
        KEY_HORN.setKeyConflictContext(RIDING_VEHICLE);
        KEY_CYCLE_SEATS.setKeyConflictContext(RIDING_VEHICLE);
        KEY_HEADLIGHTS.setKeyConflictContext(RIDING_VEHICLE);
    }
}
