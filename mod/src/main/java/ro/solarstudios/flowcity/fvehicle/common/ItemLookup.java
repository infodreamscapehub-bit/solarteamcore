package ro.solarstudios.flowcity.fvehicle.common;

import ro.solarstudios.flowcity.fvehicle.entity.EngineTier;
import ro.solarstudios.flowcity.fvehicle.entity.EngineType;
import ro.solarstudios.flowcity.fvehicle.entity.IWheelType;
import ro.solarstudios.flowcity.fvehicle.entity.WheelType;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.PoweredVehicleEntity;
import ro.solarstudios.flowcity.fvehicle.init.ModItems;
import ro.solarstudios.flowcity.fvehicle.item.WheelItem;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import org.apache.commons.lang3.tuple.Pair;

public class ItemLookup {
    private static final Map<IWheelType, Item> WHEEL_LOOKUP = new HashMap<IWheelType, Item>();
    private static final Map<Pair<EngineType, EngineTier>, Item> ENGINE_LOOKUP = new HashMap<Pair<EngineType, EngineTier>, Item>();
    private static boolean init;

    public static void init() {
        if (init) {
            return;
        }
        WHEEL_LOOKUP.put(WheelType.STANDARD, (Item)ModItems.STANDARD_WHEEL.get());
        WHEEL_LOOKUP.put(WheelType.SPORTS, (Item)ModItems.SPORTS_WHEEL.get());
        WHEEL_LOOKUP.put(WheelType.RACING, (Item)ModItems.RACING_WHEEL.get());
        WHEEL_LOOKUP.put(WheelType.OFF_ROAD, (Item)ModItems.OFF_ROAD_WHEEL.get());
        WHEEL_LOOKUP.put(WheelType.SNOW, (Item)ModItems.SNOW_WHEEL.get());
        WHEEL_LOOKUP.put(WheelType.ALL_TERRAIN, (Item)ModItems.ALL_TERRAIN_WHEEL.get());
        WHEEL_LOOKUP.put(WheelType.PLASTIC, (Item)ModItems.PLASTIC_WHEEL.get());
        WHEEL_LOOKUP.put(WheelType.EGK_STAGE_1, (Item)ModItems.WHEEL_EGK.get());
        WHEEL_LOOKUP.put(WheelType.EGK_STAGE_2, (Item)ModItems.WHEEL_EGK_STAGE_2.get());
        WHEEL_LOOKUP.put(WheelType.EGK_STAGE_3, (Item)ModItems.WHEEL_EGK_STAGE_3.get());
        ENGINE_LOOKUP.put((Pair<EngineType, EngineTier>)Pair.of(EngineType.SMALL_MOTOR, EngineTier.IRON), (Item)ModItems.IRON_SMALL_ENGINE.get());
        ENGINE_LOOKUP.put((Pair<EngineType, EngineTier>)Pair.of(EngineType.SMALL_MOTOR, EngineTier.COOPER), (Item)ModItems.COOPER_SMALL_ENGINE.get());
        ENGINE_LOOKUP.put((Pair<EngineType, EngineTier>)Pair.of(EngineType.SMALL_MOTOR, EngineTier.GOLD), (Item)ModItems.GOLD_SMALL_ENGINE.get());
        ENGINE_LOOKUP.put((Pair<EngineType, EngineTier>)Pair.of(EngineType.SMALL_MOTOR, EngineTier.DIAMOND), (Item)ModItems.DIAMOND_SMALL_ENGINE.get());
        ENGINE_LOOKUP.put((Pair<EngineType, EngineTier>)Pair.of(EngineType.SMALL_MOTOR, EngineTier.EMERALD), (Item)ModItems.EMERALD_SMALL_ENGINE.get());
        ENGINE_LOOKUP.put((Pair<EngineType, EngineTier>)Pair.of(EngineType.SMALL_MOTOR, EngineTier.AMETHYST), (Item)ModItems.AMETHYST_SMALL_ENGINE.get());
        ENGINE_LOOKUP.put((Pair<EngineType, EngineTier>)Pair.of(EngineType.SMALL_MOTOR, EngineTier.NETHERITE), (Item)ModItems.NETHERITE_SMALL_ENGINE.get());
        ENGINE_LOOKUP.put((Pair<EngineType, EngineTier>)Pair.of(EngineType.LARGE_MOTOR, EngineTier.IRON), (Item)ModItems.IRON_LARGE_ENGINE.get());
        ENGINE_LOOKUP.put((Pair<EngineType, EngineTier>)Pair.of(EngineType.LARGE_MOTOR, EngineTier.COOPER), (Item)ModItems.COOPER_LARGE_ENGINE.get());
        ENGINE_LOOKUP.put((Pair<EngineType, EngineTier>)Pair.of(EngineType.LARGE_MOTOR, EngineTier.GOLD), (Item)ModItems.GOLD_LARGE_ENGINE.get());
        ENGINE_LOOKUP.put((Pair<EngineType, EngineTier>)Pair.of(EngineType.LARGE_MOTOR, EngineTier.DIAMOND), (Item)ModItems.DIAMOND_LARGE_ENGINE.get());
        ENGINE_LOOKUP.put((Pair<EngineType, EngineTier>)Pair.of(EngineType.LARGE_MOTOR, EngineTier.EMERALD), (Item)ModItems.EMERALD_LARGE_ENGINE.get());
        ENGINE_LOOKUP.put((Pair<EngineType, EngineTier>)Pair.of(EngineType.LARGE_MOTOR, EngineTier.AMETHYST), (Item)ModItems.AMETHYST_LARGE_ENGINE.get());
        ENGINE_LOOKUP.put((Pair<EngineType, EngineTier>)Pair.of(EngineType.LARGE_MOTOR, EngineTier.NETHERITE), (Item)ModItems.NETHERITE_LARGE_ENGINE.get());
        ENGINE_LOOKUP.put((Pair<EngineType, EngineTier>)Pair.of(EngineType.ELECTRIC_MOTOR, EngineTier.IRON), (Item)ModItems.IRON_ELECTRIC_ENGINE.get());
        ENGINE_LOOKUP.put((Pair<EngineType, EngineTier>)Pair.of(EngineType.ELECTRIC_MOTOR, EngineTier.COOPER), (Item)ModItems.COOPER_ELECTRIC_ENGINE.get());
        ENGINE_LOOKUP.put((Pair<EngineType, EngineTier>)Pair.of(EngineType.ELECTRIC_MOTOR, EngineTier.GOLD), (Item)ModItems.GOLD_ELECTRIC_ENGINE.get());
        ENGINE_LOOKUP.put((Pair<EngineType, EngineTier>)Pair.of(EngineType.ELECTRIC_MOTOR, EngineTier.DIAMOND), (Item)ModItems.DIAMOND_ELECTRIC_ENGINE.get());
        ENGINE_LOOKUP.put((Pair<EngineType, EngineTier>)Pair.of(EngineType.ELECTRIC_MOTOR, EngineTier.EMERALD), (Item)ModItems.EMERALD_ELECTRIC_ENGINE.get());
        ENGINE_LOOKUP.put((Pair<EngineType, EngineTier>)Pair.of(EngineType.ELECTRIC_MOTOR, EngineTier.AMETHYST), (Item)ModItems.AMETHYST_ELECTRIC_ENGINE.get());
        ENGINE_LOOKUP.put((Pair<EngineType, EngineTier>)Pair.of(EngineType.ELECTRIC_MOTOR, EngineTier.NETHERITE), (Item)ModItems.NETHERITE_ELECTRIC_ENGINE.get());
        init = true;
    }

    public static ItemStack getWheel(IWheelType type, int color) {
        ItemStack wheel = new ItemStack((ItemLike)WHEEL_LOOKUP.getOrDefault(type, Items.AIR));
        if (!(wheel.getItem() instanceof WheelItem)) {
            return ItemStack.EMPTY;
        }
        WheelItem wheelItem = (WheelItem)wheel.getItem();
        if (color != -1) {
            wheelItem.setColor(wheel, color);
        }
        return wheel;
    }

    public static ItemStack getWheel(PoweredVehicleEntity entity) {
        ItemStack wheel = entity.getWheelStack();
        if (!wheel.isEmpty()) {
            return wheel;
        }
        return ItemLookup.getWheel(entity.getWheelType().orElse(WheelType.STANDARD), entity.getColor());
    }

    public static ItemStack getEngine(EngineType type, EngineTier tier) {
        return new ItemStack((ItemLike)ENGINE_LOOKUP.getOrDefault(Pair.of(type, tier), Items.AIR));
    }

    public static ItemStack getEngine(PoweredVehicleEntity entity) {
        if (entity.hasEngine()) {
            return new ItemStack((ItemLike)ENGINE_LOOKUP.getOrDefault(Pair.of(entity.getProperties().getEngineType(), entity.getEngineTier()), Items.AIR));
        }
        return ItemStack.EMPTY;
    }
}
