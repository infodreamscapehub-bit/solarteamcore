package ro.solarstudios.flowcity.fvehicle.client.util;

import ro.solarstudios.flowcity.fvehicle.client.model.ISpecialModel;
import ro.solarstudios.flowcity.fvehicle.client.model.SpecialModels;
import ro.solarstudios.flowcity.fvehicle.entity.vehentity.PoweredVehicleEntity;
import java.util.EnumMap;
import java.util.Map;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(value=Dist.CLIENT)
public class ClientFuelPortModels {
    private static final Map<PoweredVehicleEntity.FuelPortType, ISpecialModel> CLOSED_MODELS = new EnumMap<PoweredVehicleEntity.FuelPortType, ISpecialModel>(PoweredVehicleEntity.FuelPortType.class);
    private static final Map<PoweredVehicleEntity.FuelPortType, ISpecialModel> OPEN_MODELS = new EnumMap<PoweredVehicleEntity.FuelPortType, ISpecialModel>(PoweredVehicleEntity.FuelPortType.class);

    public static ISpecialModel getClosedModel(PoweredVehicleEntity.FuelPortType type) {
        return CLOSED_MODELS.get(type);
    }

    public static ISpecialModel getOpenModel(PoweredVehicleEntity.FuelPortType type) {
        return OPEN_MODELS.get(type);
    }

    static {
        CLOSED_MODELS.put(PoweredVehicleEntity.FuelPortType.DEFAULT, SpecialModels.FUEL_DOOR_CLOSED);
        CLOSED_MODELS.put(PoweredVehicleEntity.FuelPortType.SMALL, SpecialModels.SMALL_FUEL_DOOR_CLOSED);
        OPEN_MODELS.put(PoweredVehicleEntity.FuelPortType.DEFAULT, SpecialModels.FUEL_DOOR_OPEN);
        OPEN_MODELS.put(PoweredVehicleEntity.FuelPortType.SMALL, SpecialModels.SMALL_FUEL_DOOR_OPEN);
    }
}
