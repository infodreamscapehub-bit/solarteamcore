package ro.solarstudios.flowcity.egk.mecanic.logic;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import ro.solarstudios.flowcity.egk.mecanic.EMecanic;
import ro.solarstudios.flowcity.egk.mecanic.database.MecanicDatabase;

public class PriceManager {
    private static volatile Map<String, Double> PRICES_CACHE = new ConcurrentHashMap<String, Double>();

    public static void loadPrices() {
        MecanicDatabase.getAllPrices().thenAccept(prices -> {
            ConcurrentHashMap<String, Double> newPrices = new ConcurrentHashMap<String, Double>((Map<String, Double>)prices);
            PRICES_CACHE = newPrices;
            EMecanic.LOGGER.info("[eMecanic] S-au incarcat {} preturi din baza de date.", (Object)PRICES_CACHE.size());
        });
    }

    public static void clearCache() {
        PRICES_CACHE = new ConcurrentHashMap<String, Double>();
    }

    public static double getPrice(String itemId) {
        if (!PRICES_CACHE.containsKey(itemId)) {
            if (itemId.equals("max_edit_distance")) {
                return 30.0;
            }
            if (itemId.equals("color_change")) {
                return 500.0;
            }
            if (itemId.equals("wheel_color_change")) {
                return 300.0;
            }
            if (itemId.contains("large_engine")) {
                return 8000.0;
            }
            if (itemId.contains("electric_engine")) {
                return 6000.0;
            }
            if (itemId.contains("engine")) {
                return 5000.0;
            }
            if (itemId.contains("wheel")) {
                return 1000.0;
            }
            if (itemId.contains("spoiler")) {
                return 2000.0;
            }
            if (itemId.contains("volan")) {
                return 800.0;
            }
            if (itemId.contains("horn")) {
                return 500.0;
            }
            return 100.0;
        }
        return PRICES_CACHE.get(itemId);
    }

    public static double getMaxEditDistance() {
        double dist = PriceManager.getPrice("max_edit_distance");
        return dist > 0.0 ? dist : 30.0;
    }

    public static double getMaxEditDistanceSq() {
        double dist = PriceManager.getMaxEditDistance();
        return dist * dist;
    }

    public static void updatePrice(String itemId, double price) {
        PRICES_CACHE.put(itemId, price);
        MecanicDatabase.savePrice(itemId, price);
    }

    public static Map<String, Double> getAllPrices() {
        return new HashMap<String, Double>(PRICES_CACHE);
    }
}
