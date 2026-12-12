package ro.solarstudios.flowcity.egk.jobs.farmer.logic;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.Reader;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraftforge.fml.loading.FMLPaths;
import ro.solarstudios.flowcity.egk.jobs.EJobs;

public class EconomyConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static File configFile;
    private static ConfigData data;
    private static final Object LOCK;

    public static double getMinerMoneyPerOre() {
        return EconomyConfig.data.minerMoneyPerOre;
    }

    public static void setMinerMoneyPerOre(double val) {
        EconomyConfig.data.minerMoneyPerOre = val;
        EconomyConfig.save();
    }

    public static int getMinerXpPerOre() {
        return EconomyConfig.data.minerXpPerOre;
    }

    public static void setMinerXpPerOre(int val) {
        EconomyConfig.data.minerXpPerOre = val;
        EconomyConfig.save();
    }

    public static List<MinerLevelConfig> getMinerLevelConfigs() {
        if (EconomyConfig.data.minerLevels == null) {
            EconomyConfig.data.minerLevels = new ArrayList<MinerLevelConfig>();
        }
        if (EconomyConfig.data.minerLevels.isEmpty()) {
            EconomyConfig.data.minerLevels.add(new MinerLevelConfig(100, 0.0));
            EconomyConfig.data.minerLevels.add(new MinerLevelConfig(200, 5.0));
            EconomyConfig.data.minerLevels.add(new MinerLevelConfig(300, 10.0));
            EconomyConfig.data.minerLevels.add(new MinerLevelConfig(400, 15.0));
            EconomyConfig.data.minerLevels.add(new MinerLevelConfig(500, 20.0));
            EconomyConfig.data.minerLevels.add(new MinerLevelConfig(600, 25.0));
            EconomyConfig.data.minerLevels.add(new MinerLevelConfig(700, 30.0));
            EconomyConfig.data.minerLevels.add(new MinerLevelConfig(800, 35.0));
            EconomyConfig.data.minerLevels.add(new MinerLevelConfig(900, 40.0));
            EconomyConfig.data.minerLevels.add(new MinerLevelConfig(0, 50.0));
        }
        return EconomyConfig.data.minerLevels;
    }

    public static MinerLevelConfig getMinerLevelConfig(int level) {
        if (level < 1 || level > 10) {
            return new MinerLevelConfig(100, 0.0);
        }
        if (EconomyConfig.data.minerLevels == null || EconomyConfig.data.minerLevels.isEmpty()) {
            EconomyConfig.getMinerLevelConfigs();
        }
        while (EconomyConfig.data.minerLevels.size() < level) {
            EconomyConfig.data.minerLevels.add(new MinerLevelConfig(100, 0.0));
        }
        return EconomyConfig.data.minerLevels.get(level - 1);
    }

    public static void setMinerLevelConfig(int level, int xpRequired, double bonus) {
        if (level < 1 || level > 10) {
            return;
        }
        if (EconomyConfig.data.minerLevels == null || EconomyConfig.data.minerLevels.isEmpty()) {
            EconomyConfig.getMinerLevelConfigs();
        }
        while (EconomyConfig.data.minerLevels.size() < level) {
            EconomyConfig.data.minerLevels.add(new MinerLevelConfig(100, 0.0));
        }
        EconomyConfig.data.minerLevels.set(level - 1, new MinerLevelConfig(xpRequired, bonus));
        EconomyConfig.save();
    }

    public static double getElectricianMoneyPerDelivery() {
        return EconomyConfig.data.electricianMoneyPerDelivery;
    }

    public static void setElectricianMoneyPerDelivery(double val) {
        EconomyConfig.data.electricianMoneyPerDelivery = val;
        EconomyConfig.save();
    }

    public static double getElectricianMoneyPer10Blocks() {
        return EconomyConfig.data.electricianMoneyPer10Blocks;
    }

    public static void setElectricianMoneyPer10Blocks(double val) {
        EconomyConfig.data.electricianMoneyPer10Blocks = val;
        EconomyConfig.save();
    }

    public static int getElectricianXpPerDelivery() {
        return EconomyConfig.data.electricianXpPerDelivery;
    }

    public static void setElectricianXpPerDelivery(int val) {
        EconomyConfig.data.electricianXpPerDelivery = val;
        EconomyConfig.save();
    }

    public static List<ElectricianLevelConfig> getElectricianLevelConfigs() {
        if (EconomyConfig.data.electricianLevels == null) {
            EconomyConfig.data.electricianLevels = new ArrayList<ElectricianLevelConfig>();
        }
        if (EconomyConfig.data.electricianLevels.isEmpty()) {
            EconomyConfig.data.electricianLevels.add(new ElectricianLevelConfig(100, 1, 1, 5.0, "vehicle:amazon", ""));
            EconomyConfig.data.electricianLevels.add(new ElectricianLevelConfig(200, 1, 1, 10.0, "vehicle:amazon", ""));
            EconomyConfig.data.electricianLevels.add(new ElectricianLevelConfig(300, 1, 1, 15.0, "vehicle:amazon", ""));
            EconomyConfig.data.electricianLevels.add(new ElectricianLevelConfig(400, 2, 2, 20.0, "vehicle:amazon", ""));
            EconomyConfig.data.electricianLevels.add(new ElectricianLevelConfig(500, 2, 2, 25.0, "vehicle:amazon", ""));
            EconomyConfig.data.electricianLevels.add(new ElectricianLevelConfig(600, 2, 2, 30.0, "vehicle:amazon", ""));
            EconomyConfig.data.electricianLevels.add(new ElectricianLevelConfig(700, 2, 2, 35.0, "vehicle:amazon", ""));
            EconomyConfig.data.electricianLevels.add(new ElectricianLevelConfig(800, 3, 3, 40.0, "vehicle:amazon", ""));
            EconomyConfig.data.electricianLevels.add(new ElectricianLevelConfig(900, 3, 3, 45.0, "vehicle:amazon", ""));
            EconomyConfig.data.electricianLevels.add(new ElectricianLevelConfig(0, 3, 3, 50.0, "vehicle:amazon", ""));
        }
        return EconomyConfig.data.electricianLevels;
    }

    public static ElectricianLevelConfig getElectricianLevelConfig(int level) {
        if (level < 1 || level > 10) {
            return new ElectricianLevelConfig(100, 1, 1, 0.0, "vehicle:amazon", "");
        }
        if (EconomyConfig.data.electricianLevels == null || EconomyConfig.data.electricianLevels.isEmpty()) {
            EconomyConfig.getElectricianLevelConfigs();
        }
        while (EconomyConfig.data.electricianLevels.size() < level) {
            EconomyConfig.data.electricianLevels.add(new ElectricianLevelConfig(100, 1, 1, 0.0, "vehicle:amazon", ""));
        }
        return EconomyConfig.data.electricianLevels.get(level - 1);
    }

    public static void setElectricianLevelConfig(int level, int xpRequired, int engineStage, int wheelStage, double bonus) {
        if (level < 1 || level > 10) {
            return;
        }
        ElectricianLevelConfig cfg = EconomyConfig.getElectricianLevelConfig(level);
        cfg.xpRequired = xpRequired;
        cfg.engineStage = engineStage;
        cfg.wheelStage = wheelStage;
        cfg.deliveryMoneyBonus = bonus;
        EconomyConfig.save();
    }

    public static void setElectricianLevelVehicle(int level, String vehicleType, String vehicleNbt) {
        if (level < 1 || level > 10) {
            return;
        }
        ElectricianLevelConfig cfg = EconomyConfig.getElectricianLevelConfig(level);
        cfg.vehicleType = vehicleType;
        cfg.vehicleNbt = vehicleNbt;
        EconomyConfig.save();
    }

    public static double getElectricianMoneyBonusForLevel(int level) {
        return EconomyConfig.getElectricianLevelConfig((int)level).deliveryMoneyBonus;
    }

    public static String getElectricianVehicleTypeForLevel(int level) {
        return EconomyConfig.getElectricianLevelConfig((int)level).vehicleType;
    }

    public static String getElectricianVehicleNbtForLevel(int level) {
        return EconomyConfig.getElectricianLevelConfig((int)level).vehicleNbt;
    }

    public static int getElectricianEngineStageForLevel(int level) {
        return EconomyConfig.getElectricianLevelConfig((int)level).engineStage;
    }

    public static int getElectricianWheelStageForLevel(int level) {
        return EconomyConfig.getElectricianLevelConfig((int)level).wheelStage;
    }

    public static void init() {
        configFile = FMLPaths.CONFIGDIR.get().resolve("ejobs_economy.json").toFile();
        EconomyConfig.load();
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public static void load() {
        Object object = LOCK;
        synchronized (object) {
            if (!configFile.exists()) {
                EconomyConfig.save();
                return;
            }
            try (FileReader reader = new FileReader(configFile);){
                data = (ConfigData)GSON.fromJson((Reader)reader, ConfigData.class);
                if (data == null) {
                    data = new ConfigData();
                } else {
                    data.ensureThreadSafe();
                }
            }
            catch (IOException e) {
                EJobs.LOGGER.error("Failed to load eJobs economy config", (Throwable)e);
            }
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public static void save() {
        Object object = LOCK;
        synchronized (object) {
            try (FileWriter writer = new FileWriter(configFile);){
                GSON.toJson((Object)data, (Appendable)writer);
            }
            catch (IOException e) {
                EJobs.LOGGER.error("Failed to save eJobs economy config", (Throwable)e);
            }
        }
    }

    public static double getPlantingPrice() {
        return EconomyConfig.data.plantingPrice;
    }

    public static void setPlantingPrice(double price) {
        EconomyConfig.data.plantingPrice = price;
        EconomyConfig.save();
    }

    public static double getFertilizingPrice() {
        return EconomyConfig.data.fertilizingPrice;
    }

    public static void setFertilizingPrice(double price) {
        EconomyConfig.data.fertilizingPrice = price;
        EconomyConfig.save();
    }

    public static double getPrice(String itemRegistryName) {
        return EconomyConfig.data.prices.getOrDefault(itemRegistryName, 8.0);
    }

    public static void setPrice(String itemRegistryName, double price) {
        EconomyConfig.data.prices.put(itemRegistryName, price);
        EconomyConfig.save();
    }

    public static Map<String, Double> getAllPrices() {
        return new HashMap<String, Double>(EconomyConfig.data.prices);
    }

    public static int getCropUnit(String itemRegistryName) {
        if (EconomyConfig.data.cropUnits == null) {
            EconomyConfig.data.cropUnits = new HashMap<String, Integer>();
        }
        return Math.max(1, EconomyConfig.data.cropUnits.getOrDefault(itemRegistryName, 1));
    }

    public static void setCropUnit(String itemRegistryName, int unit) {
        if (EconomyConfig.data.cropUnits == null) {
            EconomyConfig.data.cropUnits = new HashMap<String, Integer>();
        }
        EconomyConfig.data.cropUnits.put(itemRegistryName, Math.max(1, unit));
        EconomyConfig.save();
    }

    public static Map<String, Integer> getAllCropUnits() {
        if (EconomyConfig.data.cropUnits == null) {
            EconomyConfig.data.cropUnits = new HashMap<String, Integer>();
        }
        return new HashMap<String, Integer>(EconomyConfig.data.cropUnits);
    }

    public static void setCropUnits(Map<String, Integer> units) {
        if (units != null) {
            EconomyConfig.data.cropUnits = Collections.synchronizedMap(new HashMap<String, Integer>(units));
        }
    }

    public static double getUnitPrice(String itemRegistryName) {
        return EconomyConfig.getPrice(itemRegistryName) / (double)EconomyConfig.getCropUnit(itemRegistryName);
    }

    public static double getSafetyDistance() {
        return EconomyConfig.data.safetyDistance;
    }

    public static void setSafetyDistance(double dist) {
        EconomyConfig.data.safetyDistance = dist;
        EconomyConfig.save();
    }

    public static String formatMoney(double val) {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols();
        symbols.setDecimalSeparator(',');
        DecimalFormat df = new DecimalFormat("0.0#####", symbols);
        df.setGroupingUsed(false);
        return df.format(val);
    }

    public static int getPlantingXp() {
        return EconomyConfig.data.plantingXp;
    }

    public static void setPlantingXp(int xp) {
        EconomyConfig.data.plantingXp = xp;
        EconomyConfig.save();
    }

    public static int getFertilizingXp() {
        return EconomyConfig.data.fertilizingXp;
    }

    public static void setFertilizingXp(int xp) {
        EconomyConfig.data.fertilizingXp = xp;
        EconomyConfig.save();
    }

    public static int getXp(String itemRegistryName) {
        return EconomyConfig.data.xpValues.getOrDefault(itemRegistryName, 3);
    }

    public static void setXp(String itemRegistryName, int xp) {
        EconomyConfig.data.xpValues.put(itemRegistryName, xp);
        EconomyConfig.save();
    }

    public static Map<String, Integer> getAllXpValues() {
        return new HashMap<String, Integer>(EconomyConfig.data.xpValues);
    }

    public static int getPlantingXpUnit() {
        return Math.max(1, EconomyConfig.data.plantingXpUnit);
    }

    public static void setPlantingXpUnit(int unit) {
        EconomyConfig.data.plantingXpUnit = Math.max(1, unit);
        EconomyConfig.save();
    }

    public static double getPlantingUnitXp() {
        return (double)EconomyConfig.getPlantingXp() / (double)EconomyConfig.getPlantingXpUnit();
    }

    public static int getFertilizingXpUnit() {
        return Math.max(1, EconomyConfig.data.fertilizingXpUnit);
    }

    public static void setFertilizingXpUnit(int unit) {
        EconomyConfig.data.fertilizingXpUnit = Math.max(1, unit);
        EconomyConfig.save();
    }

    public static double getFertilizingUnitXp() {
        return (double)EconomyConfig.getFertilizingXp() / (double)EconomyConfig.getFertilizingXpUnit();
    }

    public static int getXpUnit(String itemRegistryName) {
        if (EconomyConfig.data.xpUnits == null) {
            EconomyConfig.data.xpUnits = new HashMap<String, Integer>();
        }
        return Math.max(1, EconomyConfig.data.xpUnits.getOrDefault(itemRegistryName, 1));
    }

    public static void setXpUnit(String itemRegistryName, int unit) {
        if (EconomyConfig.data.xpUnits == null) {
            EconomyConfig.data.xpUnits = new HashMap<String, Integer>();
        }
        EconomyConfig.data.xpUnits.put(itemRegistryName, Math.max(1, unit));
        EconomyConfig.save();
    }

    public static Map<String, Integer> getAllXpUnits() {
        if (EconomyConfig.data.xpUnits == null) {
            EconomyConfig.data.xpUnits = new HashMap<String, Integer>();
        }
        return new HashMap<String, Integer>(EconomyConfig.data.xpUnits);
    }

    public static void setXpUnits(Map<String, Integer> units) {
        if (units != null) {
            EconomyConfig.data.xpUnits = Collections.synchronizedMap(new HashMap<String, Integer>(units));
        }
    }

    public static double getUnitXp(String itemRegistryName) {
        return (double)EconomyConfig.getXp(itemRegistryName) / (double)EconomyConfig.getXpUnit(itemRegistryName);
    }

    public static double getCourierMoneyPerDelivery() {
        return EconomyConfig.data.courierMoneyPerDelivery;
    }

    public static void setCourierMoneyPerDelivery(double money) {
        EconomyConfig.data.courierMoneyPerDelivery = money;
        EconomyConfig.save();
    }

    public static int getCourierXpPerDelivery() {
        return EconomyConfig.data.courierXpPerDelivery;
    }

    public static void setCourierXpPerDelivery(int xp) {
        EconomyConfig.data.courierXpPerDelivery = xp;
        EconomyConfig.save();
    }

    public static double getTiristMoneyPerDelivery() {
        return EconomyConfig.data.tiristMoneyPerDelivery;
    }

    public static void setTiristMoneyPerDelivery(double money) {
        EconomyConfig.data.tiristMoneyPerDelivery = money;
        EconomyConfig.save();
    }

    public static int getTiristXpPerDelivery() {
        return EconomyConfig.data.tiristXpPerDelivery;
    }

    public static void setTiristXpPerDelivery(int xp) {
        EconomyConfig.data.tiristXpPerDelivery = xp;
        EconomyConfig.save();
    }

    public static double getPizzaChefMoneyPerDelivery() {
        return EconomyConfig.data.pizzaChefMoneyPerDelivery;
    }

    public static void setPizzaChefMoneyPerDelivery(double money) {
        EconomyConfig.data.pizzaChefMoneyPerDelivery = money;
        EconomyConfig.save();
    }

    public static double getPizzaChefMoneyPer10Blocks() {
        return EconomyConfig.data.pizzaChefMoneyPer10Blocks;
    }

    public static void setPizzaChefMoneyPer10Blocks(double value) {
        EconomyConfig.data.pizzaChefMoneyPer10Blocks = value;
        EconomyConfig.save();
    }

    public static int getPizzaChefXpPerDelivery() {
        return EconomyConfig.data.pizzaChefXpPerDelivery;
    }

    public static void setPizzaChefXpPerDelivery(int xp) {
        EconomyConfig.data.pizzaChefXpPerDelivery = xp;
        EconomyConfig.save();
    }

    public static int getPizzaChefXpRequiredForLevel(int level) {
        if (level < 1 || level > 10) {
            return 0;
        }
        return EconomyConfig.getPizzaChefLevelConfig((int)level).xpRequired;
    }

    public static double getPizzaChefMoneyBonusForLevel(int level) {
        if (level < 1) {
            return 0.0;
        }
        if (level > 10) {
            level = 10;
        }
        return EconomyConfig.getPizzaChefLevelConfig((int)level).deliveryMoneyBonus;
    }

    public static PizzaChefLevelConfig getPizzaChefLevelConfig(int level) {
        if (level < 1 || level > 10) {
            return new PizzaChefLevelConfig(100, 0.0);
        }
        if (EconomyConfig.data.pizzaChefLevels == null) {
            EconomyConfig.data.pizzaChefLevels = new ArrayList<PizzaChefLevelConfig>();
        }
        while (EconomyConfig.data.pizzaChefLevels.size() < level) {
            EconomyConfig.data.pizzaChefLevels.add(new PizzaChefLevelConfig(100, 0.0));
        }
        return EconomyConfig.data.pizzaChefLevels.get(level - 1);
    }

    public static void setPizzaChefLevelConfig(int level, int xpRequired, double bonus) {
        if (level < 1 || level > 10) {
            return;
        }
        if (EconomyConfig.data.pizzaChefLevels == null) {
            EconomyConfig.data.pizzaChefLevels = new ArrayList<PizzaChefLevelConfig>();
        }
        while (EconomyConfig.data.pizzaChefLevels.size() < level) {
            EconomyConfig.data.pizzaChefLevels.add(new PizzaChefLevelConfig(100, 0.0));
        }
        EconomyConfig.data.pizzaChefLevels.set(level - 1, new PizzaChefLevelConfig(xpRequired, bonus));
        EconomyConfig.save();
    }

    public static Map<String, Double> getPizzaChefPizzaPrices() {
        if (EconomyConfig.data.pizzaChefPizzaPrices == null) {
            EconomyConfig.data.pizzaChefPizzaPrices = new HashMap<String, Double>();
        }
        return EconomyConfig.data.pizzaChefPizzaPrices;
    }

    public static void setPizzaChefPizzaPrices(Map<String, Double> prices) {
        EconomyConfig.data.pizzaChefPizzaPrices = prices;
        EconomyConfig.save();
    }

    public static Map<String, Integer> getPizzaChefPizzaLevels() {
        if (EconomyConfig.data.pizzaChefPizzaLevels == null) {
            EconomyConfig.data.pizzaChefPizzaLevels = new HashMap<String, Integer>();
        }
        return EconomyConfig.data.pizzaChefPizzaLevels;
    }

    public static void setPizzaChefPizzaLevels(Map<String, Integer> levels) {
        EconomyConfig.data.pizzaChefPizzaLevels = levels;
        EconomyConfig.save();
    }

    public static Map<String, Double> getPizzaChefIngredientPrices() {
        if (EconomyConfig.data.pizzaChefIngredientPrices == null) {
            EconomyConfig.data.pizzaChefIngredientPrices = new HashMap<String, Double>();
        }
        return EconomyConfig.data.pizzaChefIngredientPrices;
    }

    public static void setPizzaChefIngredientPrices(Map<String, Double> prices) {
        EconomyConfig.data.pizzaChefIngredientPrices = prices;
        EconomyConfig.save();
    }

    public static Map<Integer, Double> getPizzaChefStarMultipliers() {
        if (EconomyConfig.data.pizzaChefStarMultipliers == null) {
            EconomyConfig.data.pizzaChefStarMultipliers = new HashMap<Integer, Double>();
        }
        return EconomyConfig.data.pizzaChefStarMultipliers;
    }

    public static void setPizzaChefStarMultipliers(Map<Integer, Double> multipliers) {
        EconomyConfig.data.pizzaChefStarMultipliers = multipliers;
        EconomyConfig.save();
    }

    public static double getGunoierMoneyPerDelivery() {
        return EconomyConfig.data.gunoierMoneyPerDelivery;
    }

    public static void setGunoierMoneyPerDelivery(double money) {
        EconomyConfig.data.gunoierMoneyPerDelivery = money;
        EconomyConfig.save();
    }

    public static int getGunoierXpPerDelivery() {
        return EconomyConfig.data.gunoierXpPerDelivery;
    }

    public static void setGunoierXpPerDelivery(int xp) {
        EconomyConfig.data.gunoierXpPerDelivery = xp;
        EconomyConfig.save();
    }

    public static double getGunoierMoneyPer10Blocks() {
        return EconomyConfig.data.gunoierMoneyPer10Blocks;
    }

    public static void setGunoierMoneyPer10Blocks(double value) {
        EconomyConfig.data.gunoierMoneyPer10Blocks = value;
        EconomyConfig.save();
    }

    public static double getGunoierDumpsiteRadius() {
        return EconomyConfig.data.gunoierDumpsiteRadius;
    }

    public static void setGunoierDumpsiteRadius(double value) {
        EconomyConfig.data.gunoierDumpsiteRadius = value;
        EconomyConfig.save();
    }

    public static double getSudorMoneyPerDelivery() {
        return EconomyConfig.data.sudorMoneyPerDelivery;
    }

    public static void setSudorMoneyPerDelivery(double money) {
        EconomyConfig.data.sudorMoneyPerDelivery = money;
        EconomyConfig.save();
    }

    public static int getSudorXpPerDelivery() {
        return EconomyConfig.data.sudorXpPerDelivery;
    }

    public static void setSudorXpPerDelivery(int xp) {
        EconomyConfig.data.sudorXpPerDelivery = xp;
        EconomyConfig.save();
    }

    public static double getPadurarMoneyPerLog() {
        return EconomyConfig.data.padurarMoneyPerLog;
    }

    public static void setPadurarMoneyPerLog(double money) {
        EconomyConfig.data.padurarMoneyPerLog = money;
        EconomyConfig.save();
    }

    public static int getPadurarXpPerLog() {
        return EconomyConfig.data.padurarXpPerLog;
    }

    public static void setPadurarXpPerLog(int xp) {
        EconomyConfig.data.padurarXpPerLog = xp;
        EconomyConfig.save();
    }

    public static double getPadurarMoneyBonusForLevel(int level) {
        if (level < 1) {
            return 0.0;
        }
        if (level > 10) {
            level = 10;
        }
        return EconomyConfig.getPadurarLevelConfig((int)level).logMoneyBonus;
    }

    public static List<PadurarLevelConfig> getPadurarLevelConfigs() {
        if (EconomyConfig.data.padurarLevels == null) {
            EconomyConfig.data.padurarLevels = new ArrayList<PadurarLevelConfig>();
        }
        if (EconomyConfig.data.padurarLevels.isEmpty()) {
            EconomyConfig.data.padurarLevels.add(new PadurarLevelConfig(100, 0.0));
            EconomyConfig.data.padurarLevels.add(new PadurarLevelConfig(200, 5.0));
            EconomyConfig.data.padurarLevels.add(new PadurarLevelConfig(300, 10.0));
            EconomyConfig.data.padurarLevels.add(new PadurarLevelConfig(400, 15.0));
            EconomyConfig.data.padurarLevels.add(new PadurarLevelConfig(500, 20.0));
            EconomyConfig.data.padurarLevels.add(new PadurarLevelConfig(600, 25.0));
            EconomyConfig.data.padurarLevels.add(new PadurarLevelConfig(700, 30.0));
            EconomyConfig.data.padurarLevels.add(new PadurarLevelConfig(800, 35.0));
            EconomyConfig.data.padurarLevels.add(new PadurarLevelConfig(900, 40.0));
            EconomyConfig.data.padurarLevels.add(new PadurarLevelConfig(0, 50.0));
        }
        return EconomyConfig.data.padurarLevels;
    }

    public static PadurarLevelConfig getPadurarLevelConfig(int level) {
        if (level < 1 || level > 10) {
            return new PadurarLevelConfig(100, 0.0);
        }
        if (EconomyConfig.data.padurarLevels == null) {
            EconomyConfig.data.padurarLevels = new ArrayList<PadurarLevelConfig>();
        }
        if (EconomyConfig.data.padurarLevels.isEmpty()) {
            EconomyConfig.getPadurarLevelConfigs();
        }
        while (EconomyConfig.data.padurarLevels.size() < level) {
            EconomyConfig.data.padurarLevels.add(new PadurarLevelConfig(100, 0.0));
        }
        return EconomyConfig.data.padurarLevels.get(level - 1);
    }

    public static void setPadurarLevelConfig(int level, int xpRequired, double bonus) {
        if (level < 1 || level > 10) {
            return;
        }
        if (EconomyConfig.data.padurarLevels == null) {
            EconomyConfig.data.padurarLevels = new ArrayList<PadurarLevelConfig>();
        }
        if (EconomyConfig.data.padurarLevels.isEmpty()) {
            EconomyConfig.getPadurarLevelConfigs();
        }
        while (EconomyConfig.data.padurarLevels.size() < level) {
            EconomyConfig.data.padurarLevels.add(new PadurarLevelConfig(100, 0.0));
        }
        EconomyConfig.data.padurarLevels.set(level - 1, new PadurarLevelConfig(xpRequired, bonus));
        EconomyConfig.save();
    }

    public static List<SudorLevelConfig> getSudorLevelConfigs() {
        if (EconomyConfig.data.sudorLevels == null) {
            EconomyConfig.data.sudorLevels = new ArrayList<SudorLevelConfig>();
        }
        if (EconomyConfig.data.sudorLevels.isEmpty()) {
            EconomyConfig.data.sudorLevels.add(new SudorLevelConfig(100, 0.0));
            EconomyConfig.data.sudorLevels.add(new SudorLevelConfig(200, 5.0));
            EconomyConfig.data.sudorLevels.add(new SudorLevelConfig(300, 10.0));
            EconomyConfig.data.sudorLevels.add(new SudorLevelConfig(400, 15.0));
            EconomyConfig.data.sudorLevels.add(new SudorLevelConfig(500, 20.0));
            EconomyConfig.data.sudorLevels.add(new SudorLevelConfig(600, 25.0));
            EconomyConfig.data.sudorLevels.add(new SudorLevelConfig(700, 30.0));
            EconomyConfig.data.sudorLevels.add(new SudorLevelConfig(800, 35.0));
            EconomyConfig.data.sudorLevels.add(new SudorLevelConfig(900, 40.0));
            EconomyConfig.data.sudorLevels.add(new SudorLevelConfig(0, 50.0));
        }
        return EconomyConfig.data.sudorLevels;
    }

    public static SudorLevelConfig getSudorLevelConfig(int level) {
        if (level < 1 || level > 10) {
            return new SudorLevelConfig(100, 0.0);
        }
        if (EconomyConfig.data.sudorLevels == null) {
            EconomyConfig.data.sudorLevels = new ArrayList<SudorLevelConfig>();
        }
        if (EconomyConfig.data.sudorLevels.isEmpty()) {
            EconomyConfig.getSudorLevelConfigs();
        }
        while (EconomyConfig.data.sudorLevels.size() < level) {
            EconomyConfig.data.sudorLevels.add(new SudorLevelConfig(100, 0.0));
        }
        return EconomyConfig.data.sudorLevels.get(level - 1);
    }

    public static void setSudorLevelConfig(int level, int xpRequired, double bonus) {
        if (level < 1 || level > 10) {
            return;
        }
        if (EconomyConfig.data.sudorLevels == null) {
            EconomyConfig.data.sudorLevels = new ArrayList<SudorLevelConfig>();
        }
        if (EconomyConfig.data.sudorLevels.isEmpty()) {
            EconomyConfig.getSudorLevelConfigs();
        }
        while (EconomyConfig.data.sudorLevels.size() < level) {
            EconomyConfig.data.sudorLevels.add(new SudorLevelConfig(100, 0.0));
        }
        EconomyConfig.data.sudorLevels.set(level - 1, new SudorLevelConfig(xpRequired, bonus));
        EconomyConfig.save();
    }

    public static double getPescarMoneyPerFish() {
        return EconomyConfig.data.pescarMoneyPerFish;
    }

    public static void setPescarMoneyPerFish(double money) {
        EconomyConfig.data.pescarMoneyPerFish = money;
        EconomyConfig.save();
    }

    public static int getPescarXpPerFish() {
        return EconomyConfig.data.pescarXpPerFish;
    }

    public static void setPescarXpPerFish(int xp) {
        EconomyConfig.data.pescarXpPerFish = xp;
        EconomyConfig.save();
    }

    public static int getPescarXpRequiredForLevel(int level) {
        if (level < 1 || level > 10) {
            return 100;
        }
        return EconomyConfig.getPescarLevelConfig((int)level).xpRequired;
    }

    public static double getPescarMoneyBonusForLevel(int level) {
        if (level < 1) {
            return 0.0;
        }
        if (level > 10) {
            level = 10;
        }
        return EconomyConfig.getPescarLevelConfig((int)level).deliveryMoneyBonus;
    }

    public static PescarLevelConfig getPescarLevelConfig(int level) {
        if (level < 1 || level > 10) {
            return new PescarLevelConfig(100, 0.0);
        }
        if (EconomyConfig.data.pescarLevels == null) {
            EconomyConfig.data.pescarLevels = new ArrayList<PescarLevelConfig>();
        }
        while (EconomyConfig.data.pescarLevels.size() < level) {
            EconomyConfig.data.pescarLevels.add(new PescarLevelConfig(100, 0.0));
        }
        return EconomyConfig.data.pescarLevels.get(level - 1);
    }

    public static void setPescarLevelConfig(int level, int xpRequired, double bonus) {
        if (level < 1 || level > 10) {
            return;
        }
        if (EconomyConfig.data.pescarLevels == null) {
            EconomyConfig.data.pescarLevels = new ArrayList<PescarLevelConfig>();
        }
        while (EconomyConfig.data.pescarLevels.size() < level) {
            EconomyConfig.data.pescarLevels.add(new PescarLevelConfig(100, 0.0));
        }
        EconomyConfig.data.pescarLevels.set(level - 1, new PescarLevelConfig(xpRequired, bonus));
        EconomyConfig.save();
    }

    public static int getCourierXpRequiredForLevel(int level) {
        if (level < 1 || level > 10) {
            return 0;
        }
        return EconomyConfig.getCourierLevelConfig((int)level).xpRequired;
    }

    public static int getCourierMaxPackagesForLevel(int level) {
        int max;
        if (level < 1) {
            return 3;
        }
        if (level > 10) {
            level = 10;
        }
        if ((max = EconomyConfig.getCourierLevelConfig((int)level).maxPackages) > 30) {
            max = 30;
        }
        if (max < 1) {
            max = 1;
        }
        return max;
    }

    public static int getCourierEngineStageForLevel(int level) {
        if (level < 1) {
            return 1;
        }
        if (level > 10) {
            level = 10;
        }
        return EconomyConfig.getCourierLevelConfig((int)level).engineStage;
    }

    public static int getCourierWheelStageForLevel(int level) {
        if (level < 1) {
            return 1;
        }
        if (level > 10) {
            level = 10;
        }
        return EconomyConfig.getCourierLevelConfig((int)level).wheelStage;
    }

    public static double getCourierMoneyBonusForLevel(int level) {
        if (level < 1) {
            return 0.0;
        }
        if (level > 10) {
            level = 10;
        }
        return EconomyConfig.getCourierLevelConfig((int)level).deliveryMoneyBonus;
    }

    public static CourierLevelConfig getCourierLevelConfig(int level) {
        if (level < 1 || level > 10) {
            return new CourierLevelConfig(100, 3, 1, 1, 0.0);
        }
        if (EconomyConfig.data.courierLevels == null) {
            EconomyConfig.data.courierLevels = new ArrayList<CourierLevelConfig>();
        }
        while (EconomyConfig.data.courierLevels.size() < level) {
            EconomyConfig.data.courierLevels.add(new CourierLevelConfig(100, 3, 1, 1, 0.0));
        }
        return EconomyConfig.data.courierLevels.get(level - 1);
    }

    public static void setCourierLevelConfig(int level, int xpRequired, int maxPackages, int engine, int wheels, double bonus) {
        if (level < 1 || level > 10) {
            return;
        }
        if (maxPackages > 30) {
            maxPackages = 30;
        }
        if (maxPackages < 1) {
            maxPackages = 1;
        }
        if (EconomyConfig.data.courierLevels == null) {
            EconomyConfig.data.courierLevels = new ArrayList<CourierLevelConfig>();
        }
        while (EconomyConfig.data.courierLevels.size() < level) {
            EconomyConfig.data.courierLevels.add(new CourierLevelConfig(100, 3, 1, 1, 0.0));
        }
        CourierLevelConfig oldCfg = EconomyConfig.data.courierLevels.get(level - 1);
        String oldType = oldCfg != null ? oldCfg.vehicleType : "vehicle:amazon";
        String oldNbt = oldCfg != null ? oldCfg.vehicleNbt : "";
        EconomyConfig.data.courierLevels.set(level - 1, new CourierLevelConfig(xpRequired, maxPackages, engine, wheels, bonus, oldType, oldNbt));
        EconomyConfig.save();
    }

    public static String getCourierVehicleTypeForLevel(int level) {
        String type;
        if (level < 1) {
            return "vehicle:amazon";
        }
        if (level > 10) {
            level = 10;
        }
        return (type = EconomyConfig.getCourierLevelConfig((int)level).vehicleType) == null || type.isEmpty() ? "vehicle:amazon" : type;
    }

    public static String getCourierVehicleNbtForLevel(int level) {
        String nbt;
        if (level < 1) {
            return "";
        }
        if (level > 10) {
            level = 10;
        }
        return (nbt = EconomyConfig.getCourierLevelConfig((int)level).vehicleNbt) == null ? "" : nbt;
    }

    public static void setCourierVehicleForLevel(int level, String type, String nbt) {
        if (level < 1 || level > 10) {
            return;
        }
        if (EconomyConfig.data.courierLevels == null) {
            EconomyConfig.data.courierLevels = new ArrayList<CourierLevelConfig>();
        }
        while (EconomyConfig.data.courierLevels.size() < level) {
            EconomyConfig.data.courierLevels.add(new CourierLevelConfig(100, 3, 1, 1, 0.0));
        }
        CourierLevelConfig cfg = EconomyConfig.data.courierLevels.get(level - 1);
        cfg.vehicleType = type;
        cfg.vehicleNbt = nbt;
        EconomyConfig.save();
    }

    public static int getGunoierXpRequiredForLevel(int level) {
        if (level < 1 || level > 10) {
            return 0;
        }
        return EconomyConfig.getGunoierLevelConfig((int)level).xpRequired;
    }

    public static int getGunoierEngineStageForLevel(int level) {
        if (level < 1) {
            return 1;
        }
        if (level > 10) {
            level = 10;
        }
        return EconomyConfig.getGunoierLevelConfig((int)level).engineStage;
    }

    public static int getGunoierWheelStageForLevel(int level) {
        if (level < 1) {
            return 1;
        }
        if (level > 10) {
            level = 10;
        }
        return EconomyConfig.getGunoierLevelConfig((int)level).wheelStage;
    }

    public static int getGunoierMaxBagsForLevel(int level) {
        int max;
        if (level < 1) {
            return 5;
        }
        if (level > 10) {
            level = 10;
        }
        return (max = EconomyConfig.getGunoierLevelConfig((int)level).maxBags) <= 0 ? 5 : max;
    }

    public static double getGunoierMoneyBonusForLevel(int level) {
        if (level < 1) {
            return 0.0;
        }
        if (level > 10) {
            level = 10;
        }
        return EconomyConfig.getGunoierLevelConfig((int)level).deliveryMoneyBonus;
    }

    public static GunoierLevelConfig getGunoierLevelConfig(int level) {
        if (level < 1 || level > 10) {
            return new GunoierLevelConfig(100, 5, 1, 1, 0.0);
        }
        if (EconomyConfig.data.gunoierLevels == null) {
            EconomyConfig.data.gunoierLevels = new ArrayList<GunoierLevelConfig>();
        }
        while (EconomyConfig.data.gunoierLevels.size() < level) {
            EconomyConfig.data.gunoierLevels.add(new GunoierLevelConfig(100, 5, 1, 1, 0.0));
        }
        return EconomyConfig.data.gunoierLevels.get(level - 1);
    }

    public static void setGunoierLevelConfig(int level, int xpRequired, int maxBags, int engine, int wheels, double bonus) {
        if (level < 1 || level > 10) {
            return;
        }
        if (maxBags > 30) {
            maxBags = 30;
        }
        if (maxBags < 1) {
            maxBags = 1;
        }
        if (EconomyConfig.data.gunoierLevels == null) {
            EconomyConfig.data.gunoierLevels = new ArrayList<GunoierLevelConfig>();
        }
        while (EconomyConfig.data.gunoierLevels.size() < level) {
            EconomyConfig.data.gunoierLevels.add(new GunoierLevelConfig(100, 5, 1, 1, 0.0));
        }
        GunoierLevelConfig oldCfg = EconomyConfig.data.gunoierLevels.get(level - 1);
        String oldType = oldCfg != null ? oldCfg.vehicleType : "vehicle:garbage";
        String oldNbt = oldCfg != null ? oldCfg.vehicleNbt : "";
        EconomyConfig.data.gunoierLevels.set(level - 1, new GunoierLevelConfig(xpRequired, maxBags, engine, wheels, bonus, oldType, oldNbt));
        EconomyConfig.save();
    }

    public static String getGunoierVehicleTypeForLevel(int level) {
        String type;
        if (level < 1) {
            return "vehicle:garbage";
        }
        if (level > 10) {
            level = 10;
        }
        return (type = EconomyConfig.getGunoierLevelConfig((int)level).vehicleType) == null || type.isEmpty() ? "vehicle:garbage" : type;
    }

    public static String getGunoierVehicleNbtForLevel(int level) {
        String nbt;
        if (level < 1) {
            return "";
        }
        if (level > 10) {
            level = 10;
        }
        return (nbt = EconomyConfig.getGunoierLevelConfig((int)level).vehicleNbt) == null ? "" : nbt;
    }

    public static void setGunoierVehicleForLevel(int level, String type, String nbt) {
        if (level < 1 || level > 10) {
            return;
        }
        if (EconomyConfig.data.gunoierLevels == null) {
            EconomyConfig.data.gunoierLevels = new ArrayList<GunoierLevelConfig>();
        }
        while (EconomyConfig.data.gunoierLevels.size() < level) {
            EconomyConfig.data.gunoierLevels.add(new GunoierLevelConfig(100, 5, 1, 1, 0.0));
        }
        GunoierLevelConfig cfg = EconomyConfig.data.gunoierLevels.get(level - 1);
        cfg.vehicleType = type;
        cfg.vehicleNbt = nbt;
        EconomyConfig.save();
    }

    public static int getFarmerXpRequiredForLevel(int level) {
        if (level < 1 || level > 10) {
            return 0;
        }
        return EconomyConfig.getFarmerLevelConfig((int)level).xpRequired;
    }

    public static int getFarmerEngineStageForLevel(int level) {
        if (level < 1) {
            return 1;
        }
        if (level > 10) {
            level = 10;
        }
        return EconomyConfig.getFarmerLevelConfig((int)level).engineStage;
    }

    public static int getFarmerWheelStageForLevel(int level) {
        if (level < 1) {
            return 1;
        }
        if (level > 10) {
            level = 10;
        }
        return EconomyConfig.getFarmerLevelConfig((int)level).wheelStage;
    }

    public static List<FarmerLevelConfig> getFarmerLevelConfigs() {
        if (EconomyConfig.data.farmerLevels == null) {
            EconomyConfig.data.farmerLevels = new ArrayList<FarmerLevelConfig>();
        }
        for (int l = 1; l <= 10; ++l) {
            EconomyConfig.getFarmerLevelConfig(l);
        }
        return EconomyConfig.data.farmerLevels;
    }

    public static void setFarmerLevelConfigs(List<FarmerLevelConfig> levels) {
        if (levels != null) {
            EconomyConfig.data.farmerLevels = new CopyOnWriteArrayList<FarmerLevelConfig>(levels);
        }
    }

    public static FarmerLevelConfig getFarmerLevelConfig(int level) {
        if (level < 1 || level > 10) {
            return new FarmerLevelConfig(100, 1, 1);
        }
        if (EconomyConfig.data.farmerLevels == null) {
            EconomyConfig.data.farmerLevels = new ArrayList<FarmerLevelConfig>();
        }
        while (EconomyConfig.data.farmerLevels.size() < level) {
            EconomyConfig.data.farmerLevels.add(new FarmerLevelConfig(100, 1, 1));
        }
        return EconomyConfig.data.farmerLevels.get(level - 1);
    }

    public static void setFarmerLevelConfig(int level, int xpRequired, int engine, int wheels) {
        if (level < 1 || level > 10) {
            return;
        }
        if (EconomyConfig.data.farmerLevels == null) {
            EconomyConfig.data.farmerLevels = new ArrayList<FarmerLevelConfig>();
        }
        while (EconomyConfig.data.farmerLevels.size() < level) {
            EconomyConfig.data.farmerLevels.add(new FarmerLevelConfig(100, 1, 1));
        }
        FarmerLevelConfig oldCfg = EconomyConfig.data.farmerLevels.get(level - 1);
        String oldType = oldCfg != null ? oldCfg.vehicleType : "vehicle:tractor";
        String oldNbt = oldCfg != null ? oldCfg.vehicleNbt : "";
        EconomyConfig.data.farmerLevels.set(level - 1, new FarmerLevelConfig(xpRequired, engine, wheels, oldType, oldNbt));
        EconomyConfig.save();
    }

    public static String getFarmerVehicleTypeForLevel(int level) {
        String type;
        if (level < 1) {
            return "vehicle:tractor";
        }
        if (level > 10) {
            level = 10;
        }
        return (type = EconomyConfig.getFarmerLevelConfig((int)level).vehicleType) == null || type.isEmpty() ? "vehicle:tractor" : type;
    }

    public static String getFarmerVehicleNbtForLevel(int level) {
        String nbt;
        if (level < 1) {
            return "";
        }
        if (level > 10) {
            level = 10;
        }
        return (nbt = EconomyConfig.getFarmerLevelConfig((int)level).vehicleNbt) == null ? "" : nbt;
    }

    public static void setFarmerVehicleForLevel(int level, String type, String nbt) {
        if (level < 1 || level > 10) {
            return;
        }
        if (EconomyConfig.data.farmerLevels == null) {
            EconomyConfig.data.farmerLevels = new ArrayList<FarmerLevelConfig>();
        }
        while (EconomyConfig.data.farmerLevels.size() < level) {
            EconomyConfig.data.farmerLevels.add(new FarmerLevelConfig(100, 1, 1));
        }
        FarmerLevelConfig cfg = EconomyConfig.data.farmerLevels.get(level - 1);
        cfg.vehicleType = type;
        cfg.vehicleNbt = nbt;
        EconomyConfig.save();
    }

    public static int getTiristXpRequiredForLevel(int level) {
        if (level < 1 || level > 10) {
            return 0;
        }
        return EconomyConfig.getTiristLevelConfig((int)level).xpRequired;
    }

    public static int getTiristEngineStageForLevel(int level) {
        if (level < 1) {
            return 1;
        }
        if (level > 10) {
            level = 10;
        }
        return EconomyConfig.getTiristLevelConfig((int)level).engineStage;
    }

    public static int getTiristWheelStageForLevel(int level) {
        if (level < 1) {
            return 1;
        }
        if (level > 10) {
            level = 10;
        }
        return EconomyConfig.getTiristLevelConfig((int)level).wheelStage;
    }

    public static double getTiristMoneyBonusForLevel(int level) {
        if (level < 1) {
            return 0.0;
        }
        if (level > 10) {
            level = 10;
        }
        return EconomyConfig.getTiristLevelConfig((int)level).deliveryMoneyBonus;
    }

    public static TiristLevelConfig getTiristLevelConfig(int level) {
        if (level < 1 || level > 10) {
            return new TiristLevelConfig(150, 1, 1, 0.0);
        }
        if (EconomyConfig.data.tiristLevels == null) {
            EconomyConfig.data.tiristLevels = new ArrayList<TiristLevelConfig>();
        }
        while (EconomyConfig.data.tiristLevels.size() < level) {
            EconomyConfig.data.tiristLevels.add(new TiristLevelConfig(150, 1, 1, 0.0));
        }
        return EconomyConfig.data.tiristLevels.get(level - 1);
    }

    public static void setTiristLevelConfig(int level, int xpRequired, int engine, int wheels, double bonus) {
        if (level < 1 || level > 10) {
            return;
        }
        if (EconomyConfig.data.tiristLevels == null) {
            EconomyConfig.data.tiristLevels = new ArrayList<TiristLevelConfig>();
        }
        while (EconomyConfig.data.tiristLevels.size() < level) {
            EconomyConfig.data.tiristLevels.add(new TiristLevelConfig(150, 1, 1, 0.0));
        }
        TiristLevelConfig oldCfg = EconomyConfig.data.tiristLevels.get(level - 1);
        String oldType = oldCfg != null ? oldCfg.vehicleType : "vehicle:camiontransport_1";
        String oldNbt = oldCfg != null ? oldCfg.vehicleNbt : "";
        EconomyConfig.data.tiristLevels.set(level - 1, new TiristLevelConfig(xpRequired, engine, wheels, bonus, oldType, oldNbt));
        EconomyConfig.save();
    }

    public static String getTiristVehicleTypeForLevel(int level) {
        String type;
        if (level < 1) {
            return "vehicle:camiontransport_1";
        }
        if (level > 10) {
            level = 10;
        }
        return (type = EconomyConfig.getTiristLevelConfig((int)level).vehicleType) == null || type.isEmpty() ? "vehicle:camiontransport_1" : type;
    }

    public static String getTiristVehicleNbtForLevel(int level) {
        String nbt;
        if (level < 1) {
            return "";
        }
        if (level > 10) {
            level = 10;
        }
        return (nbt = EconomyConfig.getTiristLevelConfig((int)level).vehicleNbt) == null ? "" : nbt;
    }

    public static void setTiristVehicleForLevel(int level, String type, String nbt) {
        if (level < 1 || level > 10) {
            return;
        }
        if (EconomyConfig.data.tiristLevels == null) {
            EconomyConfig.data.tiristLevels = new ArrayList<TiristLevelConfig>();
        }
        while (EconomyConfig.data.tiristLevels.size() < level) {
            EconomyConfig.data.tiristLevels.add(new TiristLevelConfig(150, 1, 1, 0.0));
        }
        TiristLevelConfig cfg = EconomyConfig.data.tiristLevels.get(level - 1);
        cfg.vehicleType = type;
        cfg.vehicleNbt = nbt;
        EconomyConfig.save();
    }

    public static double getConstructorMoneyPerConcrete() {
        return EconomyConfig.data.constructorMoneyPerConcrete;
    }

    public static int getConstructorXpPerConcrete() {
        return EconomyConfig.data.constructorXpPerConcrete;
    }

    public static double getConstructorMoneyPerFormwork() {
        return EconomyConfig.data.constructorMoneyPerFormwork;
    }

    public static int getConstructorXpPerFormwork() {
        return EconomyConfig.data.constructorXpPerFormwork;
    }

    public static double getConstructorMoneyPerDemolition() {
        return EconomyConfig.data.constructorMoneyPerDemolition;
    }

    public static int getConstructorXpPerDemolition() {
        return EconomyConfig.data.constructorXpPerDemolition;
    }

    public static double getConstructorMoneyPerHaul() {
        return EconomyConfig.data.constructorMoneyPerHaul;
    }

    public static int getConstructorXpPerHaul() {
        return EconomyConfig.data.constructorXpPerHaul;
    }

    public static List<ConstructorLevelConfig> getConstructorLevels() {
        if (EconomyConfig.data.constructorLevels == null) {
            EconomyConfig.data.constructorLevels = new ArrayList<ConstructorLevelConfig>();
        }
        return EconomyConfig.data.constructorLevels;
    }

    public static ConstructorLevelConfig getConstructorLevelConfig(int level) {
        if (EconomyConfig.data.constructorLevels == null) {
            EconomyConfig.data.constructorLevels = new ArrayList<ConstructorLevelConfig>();
        }
        if (level < 1) {
            return new ConstructorLevelConfig(100, 0.0);
        }
        if (level > 10) {
            level = 10;
        }
        while (EconomyConfig.data.constructorLevels.size() < level) {
            EconomyConfig.data.constructorLevels.add(new ConstructorLevelConfig(100, 0.0));
        }
        return EconomyConfig.data.constructorLevels.get(level - 1);
    }

    public static int getConstructorXpRequiredForLevel(int level) {
        return EconomyConfig.getConstructorLevelConfig((int)level).xpRequired;
    }

    public static void setConstructorEconomy(double concrete, int xpConcrete, double formwork, int xpFormwork, double demo, int xpDemo, double haul, int xpHaul) {
        EconomyConfig.data.constructorMoneyPerConcrete = concrete;
        EconomyConfig.data.constructorXpPerConcrete = xpConcrete;
        EconomyConfig.data.constructorMoneyPerFormwork = formwork;
        EconomyConfig.data.constructorXpPerFormwork = xpFormwork;
        EconomyConfig.data.constructorMoneyPerDemolition = demo;
        EconomyConfig.data.constructorXpPerDemolition = xpDemo;
        EconomyConfig.data.constructorMoneyPerHaul = haul;
        EconomyConfig.data.constructorXpPerHaul = xpHaul;
        EconomyConfig.save();
    }

    public static void setConstructorLevelConfig(int level, int xpRequired, double bonus) {
        if (level < 1 || level > 10) {
            return;
        }
        if (EconomyConfig.data.constructorLevels == null) {
            EconomyConfig.data.constructorLevels = new ArrayList<ConstructorLevelConfig>();
        }
        while (EconomyConfig.data.constructorLevels.size() < level) {
            EconomyConfig.data.constructorLevels.add(new ConstructorLevelConfig(100, 0.0));
        }
        EconomyConfig.data.constructorLevels.set(level - 1, new ConstructorLevelConfig(xpRequired, bonus));
        EconomyConfig.save();
    }

    static {
        data = new ConfigData();
        LOCK = new Object();
    }

    public static class ConfigData {
        public double plantingPrice = 5.0;
        public double fertilizingPrice = 3.0;
        public double safetyDistance = 30.0;
        public Map<String, Double> prices = new HashMap<String, Double>();
        public Map<String, Integer> cropUnits = new HashMap<String, Integer>();
        public int plantingXp = 2;
        public int fertilizingXp = 1;
        public int plantingXpUnit = 1;
        public int fertilizingXpUnit = 1;
        public Map<String, Integer> xpValues = new HashMap<String, Integer>();
        public Map<String, Integer> xpUnits = new HashMap<String, Integer>();
        public double courierMoneyPerDelivery = 45.0;
        public int courierXpPerDelivery = 15;
        public List<CourierLevelConfig> courierLevels = new ArrayList<CourierLevelConfig>();
        public List<FarmerLevelConfig> farmerLevels = new ArrayList<FarmerLevelConfig>();
        public List<TiristLevelConfig> tiristLevels = new ArrayList<TiristLevelConfig>();
        public List<PescarLevelConfig> pescarLevels = new ArrayList<PescarLevelConfig>();
        public List<GunoierLevelConfig> gunoierLevels = new ArrayList<GunoierLevelConfig>();
        public List<MinerLevelConfig> minerLevels = new ArrayList<MinerLevelConfig>();
        public double minerMoneyPerOre = 15.0;
        public int minerXpPerOre = 5;
        public double electricianMoneyPerDelivery = 50.0;
        public double electricianMoneyPer10Blocks = 1.0;
        public int electricianXpPerDelivery = 15;
        public List<ElectricianLevelConfig> electricianLevels = new ArrayList<ElectricianLevelConfig>();
        public List<PadurarLevelConfig> padurarLevels = new ArrayList<PadurarLevelConfig>();
        public double tiristMoneyPerDelivery = 75.0;
        public int tiristXpPerDelivery = 25;
        public double pizzaChefMoneyPerDelivery = 50.0;
        public double pizzaChefMoneyPer10Blocks = 1.0;
        public int pizzaChefXpPerDelivery = 15;
        public List<PizzaChefLevelConfig> pizzaChefLevels = new ArrayList<PizzaChefLevelConfig>();
        public Map<String, Double> pizzaChefPizzaPrices = new HashMap<String, Double>();
        public Map<String, Integer> pizzaChefPizzaLevels = new HashMap<String, Integer>();
        public Map<String, Double> pizzaChefIngredientPrices = new HashMap<String, Double>();
        public Map<Integer, Double> pizzaChefStarMultipliers = new HashMap<Integer, Double>();
        public double gunoierMoneyPerDelivery = 55.0;
        public int gunoierXpPerDelivery = 18;
        public double gunoierMoneyPer10Blocks = 1.0;
        public double gunoierDumpsiteRadius = 4.0;
        public double sudorMoneyPerDelivery = 65.0;
        public int sudorXpPerDelivery = 22;
        public List<SudorLevelConfig> sudorLevels = new ArrayList<SudorLevelConfig>();
        public double padurarMoneyPerLog = 15.0;
        public int padurarXpPerLog = 5;
        public double pescarMoneyPerFish = 25.0;
        public int pescarXpPerFish = 10;
        public double constructorMoneyPerConcrete = 45.0;
        public int constructorXpPerConcrete = 15;
        public double constructorMoneyPerFormwork = 35.0;
        public int constructorXpPerFormwork = 12;
        public double constructorMoneyPerDemolition = 20.0;
        public int constructorXpPerDemolition = 8;
        public double constructorMoneyPerHaul = 30.0;
        public int constructorXpPerHaul = 10;
        public List<ConstructorLevelConfig> constructorLevels = new ArrayList<ConstructorLevelConfig>();

        public ConfigData() {
            this.prices.put("minecraft:wheat", 8.0);
            this.prices.put("minecraft:potato", 8.0);
            this.prices.put("minecraft:carrot", 8.0);
            this.prices.put("minecraft:beetroot", 8.0);
            this.prices.put("minecraft:wheat_seeds", 2.0);
            this.prices.put("minecraft:beetroot_seeds", 2.0);
            this.prices.put("minecraft:poisonous_potato", 0.0);
            this.cropUnits.put("minecraft:wheat", 1);
            this.cropUnits.put("minecraft:potato", 1);
            this.cropUnits.put("minecraft:carrot", 1);
            this.cropUnits.put("minecraft:beetroot", 1);
            this.cropUnits.put("minecraft:wheat_seeds", 1);
            this.cropUnits.put("minecraft:beetroot_seeds", 1);
            this.cropUnits.put("minecraft:poisonous_potato", 1);
            this.xpValues.put("minecraft:wheat", 3);
            this.xpValues.put("minecraft:potato", 3);
            this.xpValues.put("minecraft:carrot", 3);
            this.xpValues.put("minecraft:beetroot", 3);
            this.xpValues.put("minecraft:wheat_seeds", 1);
            this.xpValues.put("minecraft:beetroot_seeds", 1);
            this.xpValues.put("minecraft:poisonous_potato", 0);
            this.xpUnits.put("minecraft:wheat", 1);
            this.xpUnits.put("minecraft:potato", 1);
            this.xpUnits.put("minecraft:carrot", 1);
            this.xpUnits.put("minecraft:beetroot", 1);
            this.xpUnits.put("minecraft:wheat_seeds", 1);
            this.xpUnits.put("minecraft:beetroot_seeds", 1);
            this.xpUnits.put("minecraft:poisonous_potato", 1);
            this.courierLevels.add(new CourierLevelConfig(100, 3, 1, 1, 0.0));
            this.courierLevels.add(new CourierLevelConfig(200, 4, 1, 2, 5.0));
            this.courierLevels.add(new CourierLevelConfig(350, 5, 1, 3, 10.0));
            this.courierLevels.add(new CourierLevelConfig(500, 6, 1, 3, 15.0));
            this.courierLevels.add(new CourierLevelConfig(700, 7, 2, 2, 20.0));
            this.courierLevels.add(new CourierLevelConfig(900, 8, 2, 2, 25.0));
            this.courierLevels.add(new CourierLevelConfig(1100, 9, 2, 3, 30.0));
            this.courierLevels.add(new CourierLevelConfig(1350, 10, 2, 3, 35.0));
            this.courierLevels.add(new CourierLevelConfig(1600, 10, 2, 3, 40.0));
            this.courierLevels.add(new CourierLevelConfig(0, 10, 2, 3, 50.0));
            this.farmerLevels.add(new FarmerLevelConfig(100, 1, 1));
            this.farmerLevels.add(new FarmerLevelConfig(250, 1, 2));
            this.farmerLevels.add(new FarmerLevelConfig(500, 1, 3));
            this.farmerLevels.add(new FarmerLevelConfig(1000, 2, 2));
            this.farmerLevels.add(new FarmerLevelConfig(2000, 2, 3));
            this.farmerLevels.add(new FarmerLevelConfig(4000, 2, 3));
            this.farmerLevels.add(new FarmerLevelConfig(7000, 2, 3));
            this.farmerLevels.add(new FarmerLevelConfig(10000, 2, 3));
            this.farmerLevels.add(new FarmerLevelConfig(15000, 2, 3));
            this.farmerLevels.add(new FarmerLevelConfig(0, 2, 3));
            this.pizzaChefLevels.add(new PizzaChefLevelConfig(100, 0.0));
            this.pizzaChefLevels.add(new PizzaChefLevelConfig(200, 5.0));
            this.pizzaChefLevels.add(new PizzaChefLevelConfig(350, 10.0));
            this.pizzaChefLevels.add(new PizzaChefLevelConfig(500, 15.0));
            this.pizzaChefLevels.add(new PizzaChefLevelConfig(700, 20.0));
            this.pizzaChefLevels.add(new PizzaChefLevelConfig(900, 25.0));
            this.pizzaChefLevels.add(new PizzaChefLevelConfig(1100, 30.0));
            this.pizzaChefLevels.add(new PizzaChefLevelConfig(1350, 35.0));
            this.pizzaChefLevels.add(new PizzaChefLevelConfig(1600, 40.0));
            this.pizzaChefLevels.add(new PizzaChefLevelConfig(0, 50.0));
            this.pizzaChefPizzaPrices.put("Margherita", 50.0);
            this.pizzaChefPizzaLevels.put("Margherita", 1);
            this.pizzaChefPizzaPrices.put("Diavola", 60.0);
            this.pizzaChefPizzaLevels.put("Diavola", 3);
            this.pizzaChefPizzaPrices.put("Quattro Formaggi", 70.0);
            this.pizzaChefPizzaLevels.put("Quattro Formaggi", 5);
            this.pizzaChefPizzaPrices.put("Pizza Rustica", 80.0);
            this.pizzaChefPizzaLevels.put("Pizza Rustica", 7);
            this.pizzaChefIngredientPrices.put("SAUCE", 1.0);
            this.pizzaChefIngredientPrices.put("CHEESE", 2.0);
            this.pizzaChefIngredientPrices.put("TOPPINGS", 3.0);
            this.pizzaChefStarMultipliers.put(5, 1.5);
            this.pizzaChefStarMultipliers.put(4, 1.2);
            this.pizzaChefStarMultipliers.put(3, 1.0);
            this.pizzaChefStarMultipliers.put(2, 0.7);
            this.pizzaChefStarMultipliers.put(1, 0.4);
            this.tiristLevels.add(new TiristLevelConfig(150, 1, 1, 0.0));
            this.tiristLevels.add(new TiristLevelConfig(300, 1, 2, 10.0));
            this.tiristLevels.add(new TiristLevelConfig(500, 1, 2, 20.0));
            this.tiristLevels.add(new TiristLevelConfig(800, 1, 3, 30.0));
            this.tiristLevels.add(new TiristLevelConfig(1200, 1, 3, 40.0));
            this.tiristLevels.add(new TiristLevelConfig(1700, 2, 2, 50.0));
            this.tiristLevels.add(new TiristLevelConfig(2300, 2, 2, 60.0));
            this.tiristLevels.add(new TiristLevelConfig(3000, 2, 3, 70.0));
            this.tiristLevels.add(new TiristLevelConfig(4000, 2, 3, 85.0));
            this.tiristLevels.add(new TiristLevelConfig(0, 2, 3, 100.0));
            this.pescarLevels.add(new PescarLevelConfig(100, 0.0));
            this.pescarLevels.add(new PescarLevelConfig(200, 2.0));
            this.pescarLevels.add(new PescarLevelConfig(350, 4.0));
            this.pescarLevels.add(new PescarLevelConfig(500, 6.0));
            this.pescarLevels.add(new PescarLevelConfig(700, 8.0));
            this.pescarLevels.add(new PescarLevelConfig(900, 10.0));
            this.pescarLevels.add(new PescarLevelConfig(1100, 12.0));
            this.pescarLevels.add(new PescarLevelConfig(1350, 14.0));
            this.pescarLevels.add(new PescarLevelConfig(1600, 16.0));
            this.pescarLevels.add(new PescarLevelConfig(0, 20.0));
            this.gunoierLevels.add(new GunoierLevelConfig(100, 5, 1, 1, 0.0, "vehicle:garbage", ""));
            this.gunoierLevels.add(new GunoierLevelConfig(200, 5, 1, 2, 5.0, "vehicle:garbage", ""));
            this.gunoierLevels.add(new GunoierLevelConfig(350, 6, 1, 3, 10.0, "vehicle:garbage", ""));
            this.gunoierLevels.add(new GunoierLevelConfig(500, 6, 1, 3, 15.0, "vehicle:garbage", ""));
            this.gunoierLevels.add(new GunoierLevelConfig(700, 7, 2, 2, 20.0, "vehicle:garbage", ""));
            this.gunoierLevels.add(new GunoierLevelConfig(900, 7, 2, 2, 25.0, "vehicle:garbage", ""));
            this.gunoierLevels.add(new GunoierLevelConfig(1100, 8, 2, 3, 30.0, "vehicle:garbage", ""));
            this.gunoierLevels.add(new GunoierLevelConfig(1350, 8, 2, 3, 35.0, "vehicle:garbage", ""));
            this.gunoierLevels.add(new GunoierLevelConfig(1600, 9, 2, 3, 40.0, "vehicle:garbage", ""));
            this.gunoierLevels.add(new GunoierLevelConfig(0, 10, 2, 3, 50.0, "vehicle:garbage", ""));
            this.minerLevels.add(new MinerLevelConfig(100, 0.0));
            this.minerLevels.add(new MinerLevelConfig(200, 5.0));
            this.minerLevels.add(new MinerLevelConfig(300, 10.0));
            this.minerLevels.add(new MinerLevelConfig(400, 15.0));
            this.minerLevels.add(new MinerLevelConfig(500, 20.0));
            this.minerLevels.add(new MinerLevelConfig(600, 25.0));
            this.minerLevels.add(new MinerLevelConfig(700, 30.0));
            this.minerLevels.add(new MinerLevelConfig(800, 35.0));
            this.minerLevels.add(new MinerLevelConfig(900, 40.0));
            this.minerLevels.add(new MinerLevelConfig(0, 50.0));
            this.electricianLevels.add(new ElectricianLevelConfig(100, 1, 1, 5.0, "vehicle:amazon", ""));
            this.electricianLevels.add(new ElectricianLevelConfig(200, 1, 1, 10.0, "vehicle:amazon", ""));
            this.electricianLevels.add(new ElectricianLevelConfig(300, 1, 1, 15.0, "vehicle:amazon", ""));
            this.electricianLevels.add(new ElectricianLevelConfig(400, 2, 2, 20.0, "vehicle:amazon", ""));
            this.electricianLevels.add(new ElectricianLevelConfig(500, 2, 2, 25.0, "vehicle:amazon", ""));
            this.electricianLevels.add(new ElectricianLevelConfig(600, 2, 2, 30.0, "vehicle:amazon", ""));
            this.electricianLevels.add(new ElectricianLevelConfig(700, 2, 2, 35.0, "vehicle:amazon", ""));
            this.electricianLevels.add(new ElectricianLevelConfig(800, 3, 3, 40.0, "vehicle:amazon", ""));
            this.electricianLevels.add(new ElectricianLevelConfig(900, 3, 3, 45.0, "vehicle:amazon", ""));
            this.electricianLevels.add(new ElectricianLevelConfig(0, 3, 3, 50.0, "vehicle:amazon", ""));
            this.padurarLevels.add(new PadurarLevelConfig(100, 0.0));
            this.padurarLevels.add(new PadurarLevelConfig(200, 5.0));
            this.padurarLevels.add(new PadurarLevelConfig(300, 10.0));
            this.padurarLevels.add(new PadurarLevelConfig(400, 15.0));
            this.padurarLevels.add(new PadurarLevelConfig(500, 20.0));
            this.padurarLevels.add(new PadurarLevelConfig(600, 25.0));
            this.padurarLevels.add(new PadurarLevelConfig(700, 30.0));
            this.padurarLevels.add(new PadurarLevelConfig(800, 35.0));
            this.padurarLevels.add(new PadurarLevelConfig(900, 40.0));
            this.padurarLevels.add(new PadurarLevelConfig(0, 50.0));
            this.sudorLevels.add(new SudorLevelConfig(100, 0.0));
            this.sudorLevels.add(new SudorLevelConfig(200, 5.0));
            this.sudorLevels.add(new SudorLevelConfig(300, 10.0));
            this.sudorLevels.add(new SudorLevelConfig(400, 15.0));
            this.sudorLevels.add(new SudorLevelConfig(500, 20.0));
            this.sudorLevels.add(new SudorLevelConfig(600, 25.0));
            this.sudorLevels.add(new SudorLevelConfig(700, 30.0));
            this.sudorLevels.add(new SudorLevelConfig(800, 35.0));
            this.sudorLevels.add(new SudorLevelConfig(900, 40.0));
            this.sudorLevels.add(new SudorLevelConfig(0, 50.0));
            this.constructorLevels.add(new ConstructorLevelConfig(100, 0.0));
            this.constructorLevels.add(new ConstructorLevelConfig(200, 5.0));
            this.constructorLevels.add(new ConstructorLevelConfig(350, 10.0));
            this.constructorLevels.add(new ConstructorLevelConfig(500, 15.0));
            this.constructorLevels.add(new ConstructorLevelConfig(700, 20.0));
            this.constructorLevels.add(new ConstructorLevelConfig(900, 25.0));
            this.constructorLevels.add(new ConstructorLevelConfig(1150, 30.0));
            this.constructorLevels.add(new ConstructorLevelConfig(1450, 35.0));
            this.constructorLevels.add(new ConstructorLevelConfig(1800, 40.0));
            this.constructorLevels.add(new ConstructorLevelConfig(0, 50.0));
            this.ensureThreadSafe();
        }

        public void ensureThreadSafe() {
            if (this.prices == null) {
                this.prices = new HashMap<String, Double>();
            }
            if (!(this.prices instanceof ConcurrentHashMap) && !this.prices.getClass().getName().contains("Synchronized")) {
                this.prices = Collections.synchronizedMap(new HashMap<String, Double>(this.prices));
            }
            if (this.cropUnits == null) {
                this.cropUnits = new HashMap<String, Integer>();
            }
            if (!(this.cropUnits instanceof ConcurrentHashMap) && !this.cropUnits.getClass().getName().contains("Synchronized")) {
                this.cropUnits = Collections.synchronizedMap(new HashMap<String, Integer>(this.cropUnits));
            }
            if (this.xpValues == null) {
                this.xpValues = new HashMap<String, Integer>();
            }
            if (!(this.xpValues instanceof ConcurrentHashMap) && !this.xpValues.getClass().getName().contains("Synchronized")) {
                this.xpValues = Collections.synchronizedMap(new HashMap<String, Integer>(this.xpValues));
            }
            if (this.xpUnits == null) {
                this.xpUnits = new HashMap<String, Integer>();
            }
            if (!(this.xpUnits instanceof ConcurrentHashMap) && !this.xpUnits.getClass().getName().contains("Synchronized")) {
                this.xpUnits = Collections.synchronizedMap(new HashMap<String, Integer>(this.xpUnits));
            }
            if (this.courierLevels == null) {
                this.courierLevels = new ArrayList<CourierLevelConfig>();
            }
            if (!(this.courierLevels instanceof CopyOnWriteArrayList)) {
                this.courierLevels = new CopyOnWriteArrayList<CourierLevelConfig>(this.courierLevels);
            }
            if (this.farmerLevels == null) {
                this.farmerLevels = new ArrayList<FarmerLevelConfig>();
            }
            if (!(this.farmerLevels instanceof CopyOnWriteArrayList)) {
                this.farmerLevels = new CopyOnWriteArrayList<FarmerLevelConfig>(this.farmerLevels);
            }
            if (this.tiristLevels == null) {
                this.tiristLevels = new ArrayList<TiristLevelConfig>();
            }
            if (!(this.tiristLevels instanceof CopyOnWriteArrayList)) {
                this.tiristLevels = new CopyOnWriteArrayList<TiristLevelConfig>(this.tiristLevels);
            }
            if (this.gunoierLevels == null) {
                this.gunoierLevels = new ArrayList<GunoierLevelConfig>();
            }
            if (!(this.gunoierLevels instanceof CopyOnWriteArrayList)) {
                this.gunoierLevels = new CopyOnWriteArrayList<GunoierLevelConfig>(this.gunoierLevels);
            }
            if (this.gunoierLevels.isEmpty()) {
                this.gunoierLevels.add(new GunoierLevelConfig(100, 5, 1, 1, 0.0, "vehicle:garbage", ""));
                this.gunoierLevels.add(new GunoierLevelConfig(200, 5, 1, 2, 5.0, "vehicle:garbage", ""));
                this.gunoierLevels.add(new GunoierLevelConfig(350, 6, 1, 3, 10.0, "vehicle:garbage", ""));
                this.gunoierLevels.add(new GunoierLevelConfig(500, 6, 1, 3, 15.0, "vehicle:garbage", ""));
                this.gunoierLevels.add(new GunoierLevelConfig(700, 7, 2, 2, 20.0, "vehicle:garbage", ""));
                this.gunoierLevels.add(new GunoierLevelConfig(900, 7, 2, 2, 25.0, "vehicle:garbage", ""));
                this.gunoierLevels.add(new GunoierLevelConfig(1100, 8, 2, 3, 30.0, "vehicle:garbage", ""));
                this.gunoierLevels.add(new GunoierLevelConfig(1350, 8, 2, 3, 35.0, "vehicle:garbage", ""));
                this.gunoierLevels.add(new GunoierLevelConfig(1600, 9, 2, 3, 40.0, "vehicle:garbage", ""));
                this.gunoierLevels.add(new GunoierLevelConfig(0, 10, 2, 3, 50.0, "vehicle:garbage", ""));
            }
            if (this.pizzaChefLevels == null) {
                this.pizzaChefLevels = new ArrayList<PizzaChefLevelConfig>();
            }
            if (!(this.pizzaChefLevels instanceof CopyOnWriteArrayList)) {
                this.pizzaChefLevels = new CopyOnWriteArrayList<PizzaChefLevelConfig>(this.pizzaChefLevels);
            }
            if (this.pescarLevels == null) {
                this.pescarLevels = new ArrayList<PescarLevelConfig>();
            }
            if (!(this.pescarLevels instanceof CopyOnWriteArrayList)) {
                this.pescarLevels = new CopyOnWriteArrayList<PescarLevelConfig>(this.pescarLevels);
            }
            if (this.padurarLevels == null) {
                this.padurarLevels = new ArrayList<PadurarLevelConfig>();
            }
            if (!(this.padurarLevels instanceof CopyOnWriteArrayList)) {
                this.padurarLevels = new CopyOnWriteArrayList<PadurarLevelConfig>(this.padurarLevels);
            }
            if (this.sudorLevels == null) {
                this.sudorLevels = new ArrayList<SudorLevelConfig>();
            }
            if (!(this.sudorLevels instanceof CopyOnWriteArrayList)) {
                this.sudorLevels = new CopyOnWriteArrayList<SudorLevelConfig>(this.sudorLevels);
            }
            if (this.electricianLevels == null) {
                this.electricianLevels = new ArrayList<ElectricianLevelConfig>();
            }
            if (!(this.electricianLevels instanceof CopyOnWriteArrayList)) {
                this.electricianLevels = new CopyOnWriteArrayList<ElectricianLevelConfig>(this.electricianLevels);
            }
            if (this.minerLevels == null) {
                this.minerLevels = new ArrayList<MinerLevelConfig>();
            }
            if (!(this.minerLevels instanceof CopyOnWriteArrayList)) {
                this.minerLevels = new CopyOnWriteArrayList<MinerLevelConfig>(this.minerLevels);
            }
            if (this.pizzaChefPizzaPrices == null) {
                this.pizzaChefPizzaPrices = new HashMap<String, Double>();
            }
            if (!(this.pizzaChefPizzaPrices instanceof ConcurrentHashMap) && !this.pizzaChefPizzaPrices.getClass().getName().contains("Synchronized")) {
                this.pizzaChefPizzaPrices = Collections.synchronizedMap(new HashMap<String, Double>(this.pizzaChefPizzaPrices));
            }
            if (this.pizzaChefPizzaLevels == null) {
                this.pizzaChefPizzaLevels = new HashMap<String, Integer>();
            }
            if (!(this.pizzaChefPizzaLevels instanceof ConcurrentHashMap) && !this.pizzaChefPizzaLevels.getClass().getName().contains("Synchronized")) {
                this.pizzaChefPizzaLevels = Collections.synchronizedMap(new HashMap<String, Integer>(this.pizzaChefPizzaLevels));
            }
            if (this.pizzaChefIngredientPrices == null) {
                this.pizzaChefIngredientPrices = new HashMap<String, Double>();
            }
            if (!(this.pizzaChefIngredientPrices instanceof ConcurrentHashMap) && !this.pizzaChefIngredientPrices.getClass().getName().contains("Synchronized")) {
                this.pizzaChefIngredientPrices = Collections.synchronizedMap(new HashMap<String, Double>(this.pizzaChefIngredientPrices));
            }
            if (this.pizzaChefStarMultipliers == null) {
                this.pizzaChefStarMultipliers = new HashMap<Integer, Double>();
            }
            if (!(this.pizzaChefStarMultipliers instanceof ConcurrentHashMap) && !this.pizzaChefStarMultipliers.getClass().getName().contains("Synchronized")) {
                this.pizzaChefStarMultipliers = Collections.synchronizedMap(new HashMap<Integer, Double>(this.pizzaChefStarMultipliers));
            }
            if (this.constructorLevels == null) {
                this.constructorLevels = new ArrayList<ConstructorLevelConfig>();
            }
            if (!(this.constructorLevels instanceof CopyOnWriteArrayList)) {
                this.constructorLevels = new CopyOnWriteArrayList<ConstructorLevelConfig>(this.constructorLevels);
            }
            if (this.constructorLevels.isEmpty()) {
                this.constructorLevels.add(new ConstructorLevelConfig(100, 0.0));
                this.constructorLevels.add(new ConstructorLevelConfig(200, 5.0));
                this.constructorLevels.add(new ConstructorLevelConfig(350, 10.0));
                this.constructorLevels.add(new ConstructorLevelConfig(500, 15.0));
                this.constructorLevels.add(new ConstructorLevelConfig(700, 20.0));
                this.constructorLevels.add(new ConstructorLevelConfig(900, 25.0));
                this.constructorLevels.add(new ConstructorLevelConfig(1150, 30.0));
                this.constructorLevels.add(new ConstructorLevelConfig(1450, 35.0));
                this.constructorLevels.add(new ConstructorLevelConfig(1800, 40.0));
                this.constructorLevels.add(new ConstructorLevelConfig(0, 50.0));
            }
        }
    }

    public static class MinerLevelConfig {
        public int xpRequired;
        public double oreMoneyBonus;

        public MinerLevelConfig() {
        }

        public MinerLevelConfig(int xpRequired, double oreMoneyBonus) {
            this.xpRequired = xpRequired;
            this.oreMoneyBonus = oreMoneyBonus;
        }
    }

    public static class ElectricianLevelConfig {
        public int xpRequired;
        public int engineStage;
        public int wheelStage;
        public double deliveryMoneyBonus;
        public String vehicleType;
        public String vehicleNbt;

        public ElectricianLevelConfig() {
        }

        public ElectricianLevelConfig(int xpRequired, int engineStage, int wheelStage, double deliveryMoneyBonus, String vehicleType, String vehicleNbt) {
            this.xpRequired = xpRequired;
            this.engineStage = engineStage;
            this.wheelStage = wheelStage;
            this.deliveryMoneyBonus = deliveryMoneyBonus;
            this.vehicleType = vehicleType;
            this.vehicleNbt = vehicleNbt;
        }
    }

    public static class PizzaChefLevelConfig {
        public int xpRequired;
        public double deliveryMoneyBonus;

        public PizzaChefLevelConfig() {
        }

        public PizzaChefLevelConfig(int xpRequired, double deliveryMoneyBonus) {
            this.xpRequired = xpRequired;
            this.deliveryMoneyBonus = deliveryMoneyBonus;
        }
    }

    public static class PadurarLevelConfig {
        public int xpRequired;
        public double logMoneyBonus;

        public PadurarLevelConfig() {
        }

        public PadurarLevelConfig(int xpRequired, double logMoneyBonus) {
            this.xpRequired = xpRequired;
            this.logMoneyBonus = logMoneyBonus;
        }
    }

    public static class SudorLevelConfig {
        public int xpRequired;
        public double deliveryMoneyBonus;

        public SudorLevelConfig() {
        }

        public SudorLevelConfig(int xpRequired, double deliveryMoneyBonus) {
            this.xpRequired = xpRequired;
            this.deliveryMoneyBonus = deliveryMoneyBonus;
        }
    }

    public static class PescarLevelConfig {
        public int xpRequired;
        public double deliveryMoneyBonus;

        public PescarLevelConfig() {
        }

        public PescarLevelConfig(int xpRequired, double deliveryMoneyBonus) {
            this.xpRequired = xpRequired;
            this.deliveryMoneyBonus = deliveryMoneyBonus;
        }
    }

    public static class CourierLevelConfig {
        public int xpRequired;
        public int maxPackages;
        public int engineStage;
        public int wheelStage;
        public double deliveryMoneyBonus;
        public String vehicleType = "vehicle:amazon";
        public String vehicleNbt = "";

        public CourierLevelConfig(int xpRequired, int maxPackages, int engineStage, int wheelStage, double deliveryMoneyBonus) {
            this.xpRequired = xpRequired;
            this.maxPackages = maxPackages;
            this.engineStage = engineStage;
            this.wheelStage = wheelStage;
            this.deliveryMoneyBonus = deliveryMoneyBonus;
            this.vehicleType = "vehicle:amazon";
            this.vehicleNbt = "";
        }

        public CourierLevelConfig(int xpRequired, int maxPackages, int engineStage, int wheelStage, double deliveryMoneyBonus, String vehicleType, String vehicleNbt) {
            this.xpRequired = xpRequired;
            this.maxPackages = maxPackages;
            this.engineStage = engineStage;
            this.wheelStage = wheelStage;
            this.deliveryMoneyBonus = deliveryMoneyBonus;
            this.vehicleType = vehicleType != null ? vehicleType : "vehicle:amazon";
            this.vehicleNbt = vehicleNbt != null ? vehicleNbt : "";
        }
    }

    public static class GunoierLevelConfig {
        public int xpRequired;
        public int maxBags;
        public int engineStage;
        public int wheelStage;
        public double deliveryMoneyBonus;
        public String vehicleType = "vehicle:garbage";
        public String vehicleNbt = "";

        public GunoierLevelConfig(int xpRequired, int maxBags, int engineStage, int wheelStage, double deliveryMoneyBonus) {
            this.xpRequired = xpRequired;
            this.maxBags = maxBags;
            this.engineStage = engineStage;
            this.wheelStage = wheelStage;
            this.deliveryMoneyBonus = deliveryMoneyBonus;
            this.vehicleType = "vehicle:garbage";
            this.vehicleNbt = "";
        }

        public GunoierLevelConfig(int xpRequired, int maxBags, int engineStage, int wheelStage, double deliveryMoneyBonus, String vehicleType, String vehicleNbt) {
            this.xpRequired = xpRequired;
            this.maxBags = maxBags;
            this.engineStage = engineStage;
            this.wheelStage = wheelStage;
            this.deliveryMoneyBonus = deliveryMoneyBonus;
            this.vehicleType = vehicleType != null ? vehicleType : "vehicle:garbage";
            this.vehicleNbt = vehicleNbt != null ? vehicleNbt : "";
        }
    }

    public static class FarmerLevelConfig {
        public int xpRequired;
        public int engineStage;
        public int wheelStage;
        public String vehicleType = "vehicle:tractor";
        public String vehicleNbt = "";

        public FarmerLevelConfig(int xpRequired, int engineStage, int wheelStage) {
            this.xpRequired = xpRequired;
            this.engineStage = engineStage;
            this.wheelStage = wheelStage;
            this.vehicleType = "vehicle:tractor";
            this.vehicleNbt = "";
        }

        public FarmerLevelConfig(int xpRequired, int engineStage, int wheelStage, String vehicleType, String vehicleNbt) {
            this.xpRequired = xpRequired;
            this.engineStage = engineStage;
            this.wheelStage = wheelStage;
            this.vehicleType = vehicleType != null ? vehicleType : "vehicle:tractor";
            this.vehicleNbt = vehicleNbt != null ? vehicleNbt : "";
        }
    }

    public static class TiristLevelConfig {
        public int xpRequired;
        public int engineStage;
        public int wheelStage;
        public double deliveryMoneyBonus;
        public String vehicleNbt = "";
        public String vehicleType = "";

        public TiristLevelConfig() {
        }

        public TiristLevelConfig(int xpRequired, int engineStage, int wheelStage, double deliveryMoneyBonus) {
            this.xpRequired = xpRequired;
            this.engineStage = engineStage;
            this.wheelStage = wheelStage;
            this.deliveryMoneyBonus = deliveryMoneyBonus;
        }

        public TiristLevelConfig(int xpRequired, int engineStage, int wheelStage, double deliveryMoneyBonus, String vehicleType, String vehicleNbt) {
            this.xpRequired = xpRequired;
            this.engineStage = engineStage;
            this.wheelStage = wheelStage;
            this.deliveryMoneyBonus = deliveryMoneyBonus;
            this.vehicleNbt = vehicleNbt;
            this.vehicleType = vehicleType;
        }
    }

    public static class ConstructorLevelConfig {
        public int xpRequired;
        public double salaryBonus;

        public ConstructorLevelConfig() {
        }

        public ConstructorLevelConfig(int xpRequired, double salaryBonus) {
            this.xpRequired = xpRequired;
            this.salaryBonus = salaryBonus;
        }
    }
}
