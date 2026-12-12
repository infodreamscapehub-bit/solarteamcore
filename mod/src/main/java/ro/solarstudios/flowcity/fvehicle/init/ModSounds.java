package ro.solarstudios.flowcity.fvehicle.init;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.RegistryObject;

public class ModSounds {
    public static final DeferredRegister<SoundEvent> REGISTER = DeferredRegister.create((IForgeRegistry)ForgeRegistries.SOUND_EVENTS, (String)"fvehicle");
    public static final RegistryObject<SoundEvent> BLOCK_BOOST_PAD_BOOST = ModSounds.register("block.boost_pad.boost");
    public static final RegistryObject<SoundEvent> BLOCK_GAS_PUMP_NOZZLE_PICK_UP = ModSounds.register("block.gas_pump.nozzle.pick_up");
    public static final RegistryObject<SoundEvent> BLOCK_GAS_PUMP_NOZZLE_PUT_DOWN = ModSounds.register("block.gas_pump.nozzle.put_down");
    public static final RegistryObject<SoundEvent> BLOCK_JACK_HEAD_DOWN = ModSounds.register("block.jack.head_down");
    public static final RegistryObject<SoundEvent> BLOCK_JACK_HEAD_UP = ModSounds.register("block.jack.head_up");
    public static final RegistryObject<SoundEvent> BLOCK_JACK_AIR_WRENCH_GUN = ModSounds.register("block.jack.air_wrench_gun");
    public static final RegistryObject<SoundEvent> BLOCK_VEHICLE_CRATE_PANEL_LAND = ModSounds.register("block.vehicle_crate.panel_land");
    public static final RegistryObject<SoundEvent> ENGINE_I4 = ModSounds.register("engine.i4");
    public static final RegistryObject<SoundEvent> ENGINE_I6 = ModSounds.register("engine.i6");
    public static final RegistryObject<SoundEvent> ENGINE_V6 = ModSounds.register("engine.v6");
    public static final RegistryObject<SoundEvent> ENGINE_V8 = ModSounds.register("engine.v8");
    public static final RegistryObject<SoundEvent> ENGINE_V10 = ModSounds.register("engine.v10");
    public static final RegistryObject<SoundEvent> ENGINE_V12 = ModSounds.register("engine.v12");
    public static final RegistryObject<SoundEvent> ENGINE_FLAT6 = ModSounds.register("engine.flat6");
    public static final RegistryObject<SoundEvent> ENGINE_DIESEL = ModSounds.register("engine.diesel");
    public static final RegistryObject<SoundEvent> ENGINE_MOTO = ModSounds.register("engine.moto");
    public static final RegistryObject<SoundEvent> SPORT_MOTOR = ModSounds.register("entity.engine");
    public static final RegistryObject<SoundEvent> ENTITY_HONDA_CBR_START = ModSounds.register("entity.honda_cbr.start");
    public static final RegistryObject<SoundEvent> ENTITY_HONDA_CBR_IDLE = ModSounds.register("entity.honda_cbr.idle");
    public static final RegistryObject<SoundEvent> ENTITY_HONDA_CBR_LOW_MID = ModSounds.register("entity.honda_cbr.low_mid");
    public static final RegistryObject<SoundEvent> ENTITY_HONDA_CBR_HIGH_MID = ModSounds.register("entity.honda_cbr.high_mid");
    public static final RegistryObject<SoundEvent> ENTITY_HONDA_CBR_HIGH = ModSounds.register("entity.honda_cbr.high");
    public static final RegistryObject<SoundEvent> ENTITY_HONDA_CBR_SHIFT = ModSounds.register("entity.honda_cbr.shift");
    public static final RegistryObject<SoundEvent> ENTITY_HONDA_CBR_DECEL_POP = ModSounds.register("entity.honda_cbr.decel_pop");
    public static final RegistryObject<SoundEvent> ENTITY_ATV_ENGINE = ModSounds.register("entity.atv.engine");
    public static final RegistryObject<SoundEvent> ENTITY_BUMPER_CAR_ENGINE = ModSounds.register("entity.bumper_car.engine");
    public static final RegistryObject<SoundEvent> ENTITY_BUMPER_CAR_BONK = ModSounds.register("entity.bumper_car.bonk");
    public static final RegistryObject<SoundEvent> ENTITY_DIRT_BIKE_ENGINE = ModSounds.register("entity.dirt_bike.engine");
    public static final RegistryObject<SoundEvent> ENTITY_GO_KART_ENGINE = ModSounds.register("entity.go_kart.engine");
    public static final RegistryObject<SoundEvent> ENTITY_MINI_BUS_ENGINE = ModSounds.register("entity.mini_bus.engine");
    public static final RegistryObject<SoundEvent> ENTITY_MOPED_ENGINE = ModSounds.register("entity.moped.engine");
    public static final RegistryObject<SoundEvent> ENTITY_SPEED_BOAT_ENGINE = ModSounds.register("entity.speed_boat.engine");
    public static final RegistryObject<SoundEvent> ENTITY_SPORTS_PLANE_ENGINE = ModSounds.register("entity.sports_plane.engine");
    public static final RegistryObject<SoundEvent> ENTITY_TRACTOR_ENGINE = ModSounds.register("entity.tractor.engine");
    public static final RegistryObject<SoundEvent> ENTITY_VEHICLE_DESTROYED = ModSounds.register("entity.fvehicle.destroyed");
    public static final RegistryObject<SoundEvent> ENTITY_VEHICLE_HORN = ModSounds.register("entity.fvehicle.horn");
    public static final RegistryObject<SoundEvent> ENTITY_SIRENA_MONO = ModSounds.register("entity.fvehicle.sirena_mono");
    public static final RegistryObject<SoundEvent> ENTITY_SIRENA_AMBULANTA = ModSounds.register("entity.fvehicle.sirena_ambulanta");
    public static final RegistryObject<SoundEvent> ENTITY_VEHICLE_HORN1 = ModSounds.register("entity.fvehicle.horn1");
    public static final RegistryObject<SoundEvent> ENTITY_VEHICLE_HORN2 = ModSounds.register("entity.fvehicle.horn2");
    public static final RegistryObject<SoundEvent> ENTITY_VEHICLE_HORN3 = ModSounds.register("entity.fvehicle.horn3");
    public static final RegistryObject<SoundEvent> ENTITY_VEHICLE_HORN4 = ModSounds.register("entity.fvehicle.horn4");
    public static final RegistryObject<SoundEvent> ENTITY_VEHICLE_HORN5 = ModSounds.register("entity.fvehicle.horn5");
    public static final RegistryObject<SoundEvent> ENTITY_VEHICLE_HORN6 = ModSounds.register("entity.fvehicle.horn6");
    public static final RegistryObject<SoundEvent> ENTITY_VEHICLE_IMPACT = ModSounds.register("entity.fvehicle.impact");
    public static final RegistryObject<SoundEvent> ENTITY_VEHICLE_PICK_UP = ModSounds.register("entity.fvehicle.pick_up");
    public static final RegistryObject<SoundEvent> ENTITY_VEHICLE_THUD = ModSounds.register("entity.fvehicle.thud");
    public static final RegistryObject<SoundEvent> ENTITY_VEHICLE_FUEL_PORT_LARGE_OPEN = ModSounds.register("entity.fvehicle.fuel_port.large.open");
    public static final RegistryObject<SoundEvent> ENTITY_VEHICLE_FUEL_PORT_LARGE_CLOSE = ModSounds.register("entity.fvehicle.fuel_port.large.close");
    public static final RegistryObject<SoundEvent> ENTITY_VEHICLE_FUEL_PORT_SMALL_OPEN = ModSounds.register("entity.fvehicle.fuel_port.small.open");
    public static final RegistryObject<SoundEvent> ENTITY_VEHICLE_FUEL_PORT_SMALL_CLOSE = ModSounds.register("entity.fvehicle.fuel_port.small.close");
    public static final RegistryObject<SoundEvent> ITEM_JERRY_CAN_LIQUID_GLUG = ModSounds.register("item.jerry_can.liquid_glug");
    public static final RegistryObject<SoundEvent> ITEM_SPRAY_CAN_SHAKE = ModSounds.register("item.spray_can.shake");
    public static final RegistryObject<SoundEvent> ITEM_SPRAY_CAN_SPRAY = ModSounds.register("item.spray_can.spray");
    public static final RegistryObject<SoundEvent> ITEM_TIRE_REPAIR_KIT_OPEN = ModSounds.register("item.tire_repair_kit.open");
    public static final RegistryObject<SoundEvent> ITEM_TIRE_REPAIR_KIT_PLUG = ModSounds.register("item.tire_repair_kit.plug");
    public static final RegistryObject<SoundEvent> ITEM_TIRE_REPAIR_KIT_PUMP = ModSounds.register("item.tire_repair_kit.pump");
    public static final RegistryObject<SoundEvent> ITEM_TIRE_REPAIR_KIT_COMPLETE = ModSounds.register("item.tire_repair_kit.complete");

    private static RegistryObject<SoundEvent> register(String id) {
        return REGISTER.register(id, () -> SoundEvent.createVariableRangeEvent((ResourceLocation)new ResourceLocation("fvehicle", id)));
    }
}
