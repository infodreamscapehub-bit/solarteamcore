package ro.solarstudios.flowcity.fvehicle.audio;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.registries.RegistryObject;
import ro.solarstudios.flowcity.fvehicle.init.ModSounds;

/**
 * Sunet de motor per masina. Profilurile sunt in assets/fvehicle/sounds/engine/<profil>.ogg
 * (generate cu tools/engine_sounds/gen.py; pot fi inlocuite cu inregistrari proprii, mono + loop).
 * Masinile care nu sunt in lista pastreaza sunetul vechi.
 */
public final class EngineSounds {
    private static final Map<String, RegistryObject<SoundEvent>> BY_ID = new HashMap<String, RegistryObject<SoundEvent>>();

    private static void put(RegistryObject<SoundEvent> s, String... ids) {
        for (String id : ids) BY_ID.put(id, s);
    }

    static {
        put(ModSounds.ENGINE_I4, "dacia1310", "dacia_1310", "dacia_1310_v2", "golf", "golf3", "golf_police", "vw_polo_9n",
            "loganpd", "loganpd_r", "dacia_logan", "dacia_logan_police", "duster", "duster_police", "duster_jandarmerie",
            "fiat", "minicoper", "beti", "smart_car", "taxi", "taxi_r", "city_sedan", "mrbean", "silvia", "police_classic",
            "salvora", "ravex", "jeep", "police_car");
        put(ModSounds.ENGINE_I6, "bmwe36", "bmwm2", "bmwm2pd", "bmwm3", "bmw_m3_competition", "bmw_m3_gtr", "supramk4", "gtrr34", "lexuspd");
        put(ModSounds.ENGINE_V6, "nissan_gtr", "mercedes_amg_one");
        put(ModSounds.ENGINE_V8, "challenger", "rs7", "sclass", "corvette_c7", "mercedes_amg_c63", "mercedes_gle_63",
            "mercedes_amg_g63", "mercedes_amg_gt", "mercedes_amg_6x6", "gclass", "gclass_offroader", "brabus", "bmw_m8",
            "shark_car", "sport", "police");
        put(ModSounds.ENGINE_V10, "audi_sport_e1", "formula1");
        put(ModSounds.ENGINE_V12, "lamburghini_aventador", "bugatti_chiron", "w140");
        put(ModSounds.ENGINE_FLAT6, "porche_911_turbo_s", "porche_930");
        put(ModSounds.ENGINE_DIESEL, "sasvan", "ambulance", "ambulanta", "van_transport", "van_marfa", "garbage", "portcontainer",
            "camion_transport", "camion_transport_1", "mecanic", "amazon", "duba_police", "duba_primarie", "fire_truck",
            "mysterymachine", "riot", "trawk", "sodayo", "utb", "mini_bus", "tractor", "off_roader");
        put(ModSounds.ENGINE_MOTO, "kawasaki_z900");
    }

    private EngineSounds() {
    }

    /** null daca masina nu are profil propriu. */
    public static SoundEvent forVehicle(Entity vehicle) {
        ResourceLocation key = EntityType.getKey(vehicle.getType());
        if (key == null) return null;
        RegistryObject<SoundEvent> s = BY_ID.get(key.getPath());
        return s != null && s.isPresent() ? s.get() : null;
    }
}
