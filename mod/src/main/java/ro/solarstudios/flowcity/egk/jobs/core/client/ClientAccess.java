package ro.solarstudios.flowcity.egk.jobs.core.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import ro.solarstudios.flowcity.egk.jobs.EJobs;
import ro.solarstudios.flowcity.egk.jobs.constructor.client.ConstructorUniformVisualState;
import ro.solarstudios.flowcity.egk.jobs.constructor.client.event.CraneClientInputHandler;
import ro.solarstudios.flowcity.egk.jobs.constructor.client.gui.ConstructorAdminScreen;
import ro.solarstudios.flowcity.egk.jobs.constructor.client.gui.ConstructorScreen;
import ro.solarstudios.flowcity.egk.jobs.core.client.JobsScreen;
import ro.solarstudios.flowcity.egk.jobs.core.client.NotificationManager;
import ro.solarstudios.flowcity.egk.jobs.core.client.gui.JobsAdminScreen;
import ro.solarstudios.flowcity.egk.jobs.core.database.HunterDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.database.JobDatabase;
import ro.solarstudios.flowcity.egk.jobs.core.model.Job;
import ro.solarstudios.flowcity.egk.jobs.core.registries.ModItems;
import ro.solarstudios.flowcity.egk.jobs.courier.client.CourierHUD;
import ro.solarstudios.flowcity.egk.jobs.courier.client.gui.CourierAdminScreen;
import ro.solarstudios.flowcity.egk.jobs.courier.client.gui.CourierPayoutScreen;
import ro.solarstudios.flowcity.egk.jobs.courier.client.gui.CourierScreen;
import ro.solarstudios.flowcity.egk.jobs.courier.client.gui.CourierVanScreen;
import ro.solarstudios.flowcity.egk.jobs.electrician.client.ElectricianHUD;
import ro.solarstudios.flowcity.egk.jobs.electrician.client.gui.ElectricianAdminScreen;
import ro.solarstudios.flowcity.egk.jobs.electrician.client.gui.ElectricianPayoutScreen;
import ro.solarstudios.flowcity.egk.jobs.electrician.client.gui.ElectricianScreen;
import ro.solarstudios.flowcity.egk.jobs.electrician.client.gui.ElectricianTaskScreen;
import ro.solarstudios.flowcity.egk.jobs.electrician.client.gui.ElectricianTrunkScreen;
import ro.solarstudios.flowcity.egk.jobs.electrician.client.gui.minigames.BalancerMinigameScreen;
import ro.solarstudios.flowcity.egk.jobs.electrician.client.gui.minigames.CpuMinigameScreen;
import ro.solarstudios.flowcity.egk.jobs.electrician.client.gui.minigames.GatesMinigameScreen;
import ro.solarstudios.flowcity.egk.jobs.electrician.client.gui.minigames.GridMinigameScreen;
import ro.solarstudios.flowcity.egk.jobs.electrician.client.gui.minigames.InsulatorMinigameScreen;
import ro.solarstudios.flowcity.egk.jobs.electrician.client.gui.minigames.PotentiometerMinigameScreen;
import ro.solarstudios.flowcity.egk.jobs.electrician.client.gui.minigames.RotorMinigameScreen;
import ro.solarstudios.flowcity.egk.jobs.electrician.client.gui.minigames.ScreenMinigameScreen;
import ro.solarstudios.flowcity.egk.jobs.electrician.client.gui.minigames.WindingMinigameScreen;
import ro.solarstudios.flowcity.egk.jobs.electrician.client.gui.minigames.WiresMinigameScreen;
import ro.solarstudios.flowcity.egk.jobs.farmer.client.WaypointRenderer;
import ro.solarstudios.flowcity.egk.jobs.farmer.client.gui.FarmerAdminScreen;
import ro.solarstudios.flowcity.egk.jobs.farmer.client.gui.FarmerFertilizerScreen;
import ro.solarstudios.flowcity.egk.jobs.farmer.client.gui.FarmerNPCScreen;
import ro.solarstudios.flowcity.egk.jobs.farmer.client.gui.FarmerRefillScreen;
import ro.solarstudios.flowcity.egk.jobs.farmer.client.gui.FarmerScreen;
import ro.solarstudios.flowcity.egk.jobs.farmer.client.gui.FarmerUnloadScreen;
import ro.solarstudios.flowcity.egk.jobs.farmer.logic.EconomyConfig;
import ro.solarstudios.flowcity.egk.jobs.gunoier.client.GunoierHUD;
import ro.solarstudios.flowcity.egk.jobs.gunoier.client.gui.GunoierAdminScreen;
import ro.solarstudios.flowcity.egk.jobs.gunoier.client.gui.GunoierMinigameScreen;
import ro.solarstudios.flowcity.egk.jobs.gunoier.client.gui.GunoierPayoutScreen;
import ro.solarstudios.flowcity.egk.jobs.gunoier.client.gui.GunoierScreen;
import ro.solarstudios.flowcity.egk.jobs.gunoier.client.gui.GunoierTruckScreen;
import ro.solarstudios.flowcity.egk.jobs.miner.client.gui.MinerAdminScreen;
import ro.solarstudios.flowcity.egk.jobs.miner.client.gui.MinerDeliveryScreen;
import ro.solarstudios.flowcity.egk.jobs.miner.client.gui.MinerPayoutScreen;
import ro.solarstudios.flowcity.egk.jobs.miner.client.gui.MinerScreen;
import ro.solarstudios.flowcity.egk.jobs.padurar.client.gui.PadurarAdminScreen;
import ro.solarstudios.flowcity.egk.jobs.padurar.client.gui.PadurarDeliveryScreen;
import ro.solarstudios.flowcity.egk.jobs.padurar.client.gui.PadurarPayoutScreen;
import ro.solarstudios.flowcity.egk.jobs.padurar.client.gui.PadurarScreen;
import ro.solarstudios.flowcity.egk.jobs.pescar.client.gui.PescarDropsAdminScreen;
import ro.solarstudios.flowcity.egk.jobs.pescar.client.gui.PescarMinigameScreen;
import ro.solarstudios.flowcity.egk.jobs.pescar.client.gui.PescarPayoutScreen;
import ro.solarstudios.flowcity.egk.jobs.pescar.client.gui.PescarScreen;
import ro.solarstudios.flowcity.egk.jobs.pizzachef.client.PizzaChefHUD;
import ro.solarstudios.flowcity.egk.jobs.pizzachef.client.gui.PizzaChefAdminScreen;
import ro.solarstudios.flowcity.egk.jobs.pizzachef.client.gui.PizzaChefCookingScreen;
import ro.solarstudios.flowcity.egk.jobs.pizzachef.client.gui.PizzaChefFridgeScreen;
import ro.solarstudios.flowcity.egk.jobs.pizzachef.client.gui.PizzaChefMenuScreen;
import ro.solarstudios.flowcity.egk.jobs.pizzachef.client.gui.PizzaChefMinigameScreen;
import ro.solarstudios.flowcity.egk.jobs.pizzachef.client.gui.PizzaChefPayoutScreen;
import ro.solarstudios.flowcity.egk.jobs.sudor.client.SudorHUD;
import ro.solarstudios.flowcity.egk.jobs.sudor.client.gui.SudorAdminScreen;
import ro.solarstudios.flowcity.egk.jobs.sudor.client.gui.SudorPayoutScreen;
import ro.solarstudios.flowcity.egk.jobs.sudor.client.gui.SudorScreen;
import ro.solarstudios.flowcity.egk.jobs.sudor.client.gui.minigames.JointWeldingScreen;
import ro.solarstudios.flowcity.egk.jobs.sudor.client.gui.minigames.LineWeldingScreen;
import ro.solarstudios.flowcity.egk.jobs.sudor.client.gui.minigames.MultiJointWeldingScreen;
import ro.solarstudios.flowcity.egk.jobs.sudor.client.gui.minigames.PrecisionWeldingScreen;
import ro.solarstudios.flowcity.egk.jobs.sudor.client.gui.minigames.PressureControlWeldingScreen;
import ro.solarstudios.flowcity.egk.jobs.sudor.client.gui.minigames.SlagChippingWeldingScreen;
import ro.solarstudios.flowcity.egk.jobs.sudor.client.gui.minigames.ZigZagWeldingScreen;
import ro.solarstudios.flowcity.egk.jobs.tirist.client.TiristHUD;
import ro.solarstudios.flowcity.egk.jobs.tirist.client.gui.TiristAdminScreen;
import ro.solarstudios.flowcity.egk.jobs.tirist.client.gui.TiristLoadScreen;
import ro.solarstudios.flowcity.egk.jobs.tirist.client.gui.TiristPayoutScreen;
import ro.solarstudios.flowcity.egk.jobs.tirist.client.gui.TiristScreen;
import ro.solarstudios.flowcity.egk.jobs.vanator.client.gui.ButcheringScreen;
import ro.solarstudios.flowcity.egk.jobs.vanator.client.gui.HunterAdminScreen;
import ro.solarstudios.flowcity.egk.jobs.vanator.client.gui.HunterPayoutScreen;
import ro.solarstudios.flowcity.egk.jobs.vanator.client.gui.HunterScreen;
import ro.solarstudios.flowcity.egk.utility.bankrobbery.client.BankRobberyHUD;

@OnlyIn(value=Dist.CLIENT)
@Mod.EventBusSubscriber(modid="flowcitycore", bus=Mod.EventBusSubscriber.Bus.MOD, value={Dist.CLIENT})
public class ClientAccess {
    public static int farmerLevel = 1;
    public static int farmerXP = 0;
    public static int unpaidPlanted = 0;
    public static int unpaidFertilized = 0;
    public static int unpaidHarvested = 0;
    public static double unpaidMoney = 0.0;
    public static int unpaidXp = 0;
    public static boolean hasTractor = false;
    public static boolean hasSeederPlant = false;
    public static boolean hasSeederHarvest = false;
    public static boolean hasFertilizer = false;
    public static int farmerBoostPercent = 0;
    public static int courierLevel = 1;
    public static int courierXP = 0;
    public static int courierMaxXP = 100;
    public static int courierDelivered = 0;
    public static double courierUnpaidMoney = 0.0;
    public static int courierUnpaidXp = 0;
    public static double courierTotalMoney = 0.0;
    public static int courierUnpaidDelivered = 0;
    public static boolean courierOnDuty = false;
    public static boolean courierHasVan = false;
    public static int courierBoostPercent = 0;
    public static String courierDestName = "";
    public static double courierDestX = 0.0;
    public static double courierDestY = 0.0;
    public static double courierDestZ = 0.0;
    public static double courierDestRadius = 0.0;
    public static int courierLoadedPackages = 0;
    public static int courierMaxPackages = 3;
    public static int courierPackagesRemainingAtDest = 0;
    public static int courierRouteDelivered = 0;
    public static int courierVanGuiRemainingAtDest = 0;
    public static int courierActionTicksRemaining = -1;
    public static int courierActionTotalTicks = -1;
    public static String courierActionType = "";
    public static final List<BlockPos> courierChests = new ArrayList<BlockPos>();
    public static final Set<BlockPos> collectedChests = new HashSet<BlockPos>();
    public static final List<JobDatabase.CourierStationData> adminCourierStations = new ArrayList<JobDatabase.CourierStationData>();
    public static final List<JobDatabase.CourierChestData> adminCourierChests = new ArrayList<JobDatabase.CourierChestData>();
    public static final List<JobDatabase.CourierDestinationData> adminCourierDestinations = new ArrayList<JobDatabase.CourierDestinationData>();
    public static double adminCourierMoneyPerDelivery = 45.0;
    public static int adminCourierXpPerDelivery = 15;
    public static final List<EconomyConfig.CourierLevelConfig> adminCourierLevelConfigs = new ArrayList<EconomyConfig.CourierLevelConfig>();
    public static final List<JobDatabase.PizzaChefStationData> adminPizzaChefStations = new ArrayList<JobDatabase.PizzaChefStationData>();
    public static final List<JobDatabase.PizzaChefDestinationData> adminPizzaChefDestinations = new ArrayList<JobDatabase.PizzaChefDestinationData>();
    public static double adminPizzaChefMoneyPerDelivery = 50.0;
    public static double adminPizzaChefMoneyPer10Blocks = 1.0;
    public static int adminPizzaChefXpPerDelivery = 15;
    public static final List<EconomyConfig.PizzaChefLevelConfig> adminPizzaChefLevelConfigs = new ArrayList<EconomyConfig.PizzaChefLevelConfig>();
    public static final Map<String, Double> adminPizzaChefPizzaPrices = new HashMap<String, Double>();
    public static final Map<String, Integer> adminPizzaChefPizzaLevels = new HashMap<String, Integer>();
    public static final Map<String, Double> adminPizzaChefIngredientPrices = new HashMap<String, Double>();
    public static final Map<Integer, Double> adminPizzaChefStarMultipliers = new HashMap<Integer, Double>();
    public static final List<JobDatabase.GunoierStationData> adminGunoierStations = new ArrayList<JobDatabase.GunoierStationData>();
    public static final List<JobDatabase.GunoierDestinationData> adminGunoierDestinations = new ArrayList<JobDatabase.GunoierDestinationData>();
    public static double adminGunoierMoneyPerDelivery = 0.0;
    public static double adminGunoierMoneyPer10Blocks = 0.0;
    public static double adminGunoierDumpsiteRadius = 4.0;
    public static int adminGunoierXpPerDelivery = 0;
    public static final List<EconomyConfig.GunoierLevelConfig> adminGunoierLevelConfigs = new ArrayList<EconomyConfig.GunoierLevelConfig>();
    public static final List<JobDatabase.ElectricianStationData> adminElectricianStations = new ArrayList<JobDatabase.ElectricianStationData>();
    public static final List<JobDatabase.ElectricianDestinationData> adminElectricianDestinations = new ArrayList<JobDatabase.ElectricianDestinationData>();
    public static double adminElectricianMoneyPerDelivery = 0.0;
    public static double adminElectricianMoneyPer10Blocks = 0.0;
    public static int adminElectricianXpPerDelivery = 0;
    public static final List<EconomyConfig.ElectricianLevelConfig> adminElectricianLevelConfigs = new ArrayList<EconomyConfig.ElectricianLevelConfig>();
    public static final List<JobDatabase.SudorStationData> adminSudorStations = new ArrayList<JobDatabase.SudorStationData>();
    public static final List<JobDatabase.SudorDestinationData> adminSudorDestinations = new ArrayList<JobDatabase.SudorDestinationData>();
    public static double adminSudorMoneyPerDelivery = 0.0;
    public static int adminSudorXpPerDelivery = 0;
    public static final List<EconomyConfig.SudorLevelConfig> adminSudorLevelConfigs = new ArrayList<EconomyConfig.SudorLevelConfig>();
    public static final List<JobDatabase.GraveLocationData> adminGraveLocations = new ArrayList<JobDatabase.GraveLocationData>();
    public static final List<JobDatabase.StationData> adminFarmerStations = new ArrayList<JobDatabase.StationData>();
    public static final List<JobDatabase.FarmerLandData> adminFarmerLands = new ArrayList<JobDatabase.FarmerLandData>();
    public static final List<JobDatabase.SafetyZoneData> adminFarmerSafetyZones = new ArrayList<JobDatabase.SafetyZoneData>();
    public static double adminFarmerPlantingPrice = 5.0;
    public static double adminFarmerFertilizingPrice = 3.0;
    public static int adminFarmerPlantingXp = 2;
    public static int adminFarmerFertilizingXp = 1;
    public static int adminFarmerPlantingXpUnit = 1;
    public static int adminFarmerFertilizingXpUnit = 1;
    public static double adminFarmerSafetyDistance = 30.0;
    public static final List<EconomyConfig.FarmerLevelConfig> adminFarmerLevelConfigs = new ArrayList<EconomyConfig.FarmerLevelConfig>();
    public static double adminFarmerPriceWheat = 8.0;
    public static double adminFarmerPricePotato = 8.0;
    public static double adminFarmerPriceCarrot = 8.0;
    public static double adminFarmerPriceSeeds = 2.0;
    public static int adminFarmerUnitWheat = 1;
    public static int adminFarmerUnitPotato = 1;
    public static int adminFarmerUnitCarrot = 1;
    public static int adminFarmerUnitSeeds = 1;
    public static int adminFarmerXpWheat = 3;
    public static int adminFarmerXpPotato = 3;
    public static int adminFarmerXpCarrot = 3;
    public static int adminFarmerXpSeeds = 1;
    public static int adminFarmerXpUnitWheat = 1;
    public static int adminFarmerXpUnitPotato = 1;
    public static int adminFarmerXpUnitCarrot = 1;
    public static int adminFarmerXpUnitSeeds = 1;
    public static final List<JobDatabase.TiristStationData> adminTiristStations = new ArrayList<JobDatabase.TiristStationData>();
    public static final List<JobDatabase.TiristDestinationData> adminTiristDestinations = new ArrayList<JobDatabase.TiristDestinationData>();
    public static double adminTiristMoneyPerDelivery = 75.0;
    public static int adminTiristXpPerDelivery = 25;
    public static final List<EconomyConfig.TiristLevelConfig> adminTiristLevelConfigs = new ArrayList<EconomyConfig.TiristLevelConfig>();
    public static int tiristLevel = 1;
    public static int tiristXP = 0;
    public static int tiristMaxXP = 150;
    public static int tiristDelivered = 0;
    public static double tiristUnpaidMoney = 0.0;
    public static int tiristUnpaidXp = 0;
    public static double tiristTotalMoney = 0.0;
    public static int tiristUnpaidDelivered = 0;
    public static boolean tiristOnDuty = false;
    public static boolean tiristHasTruck = false;
    public static int tiristBoostPercent = 0;
    public static String tiristDestName = "";
    public static double tiristDestX = 0.0;
    public static double tiristDestY = 0.0;
    public static double tiristDestZ = 0.0;
    public static double tiristDestRadius = 0.0;
    public static boolean tiristIsLoaded = false;
    public static int tiristMaxCargo = 1;
    public static int tiristCargoCount = 0;
    public static int pizzaChefLevel = 1;
    public static int pizzaChefXP = 0;
    public static int pizzaChefDelivered = 0;
    public static double pizzaChefUnpaidMoney = 0.0;
    public static int pizzaChefUnpaidXp = 0;
    public static double pizzaChefTotalMoney = 0.0;
    public static int pizzaChefUnpaidDelivered = 0;
    public static boolean pizzaChefOnDuty = false;
    public static boolean pizzaChefHasVehicle = false;
    public static int pizzaChefBoostPercent = 0;
    public static String pizzaChefDestName = "";
    public static double pizzaChefDestX = 0.0;
    public static double pizzaChefDestY = 0.0;
    public static double pizzaChefDestZ = 0.0;
    public static double pizzaChefDestRadius = 0.0;
    public static boolean pizzaChefIsLoaded = false;
    public static int pizzaChefDeliveredCount = 0;
    public static int pizzaChefStockDough = 10;
    public static int pizzaChefStockSauce = 10;
    public static int pizzaChefStockCheese = 10;
    public static int pizzaChefStockToppings = 10;
    public static int pizzaChefUpgradeEngine = 0;
    public static int pizzaChefUpgradeThermal = 0;
    public static int pizzaChefUpgradeNeon = 0;
    public static String pizzaChefActivePizzaName = "";
    public static int pizzaChefMakingStage = 0;
    public static int pizzaChefQuality = 5;
    public static int pizzaChefTemp = 100;
    public static int pizzaChefOvenFuel = 100;
    public static int pizzaChefPizzaSize = 90;
    public static String pizzaChefBakedState = "raw";
    public static final List<JobDatabase.PizzaChefStationData> pizzaChefStations = new ArrayList<JobDatabase.PizzaChefStationData>();
    public static int electricianLevel = 1;
    public static int electricianXP = 0;
    public static int electricianMaxXP = 100;
    public static int electricianDelivered = 0;
    public static double electricianUnpaidMoney = 0.0;
    public static int electricianUnpaidXp = 0;
    public static double electricianTotalMoney = 0.0;
    public static int electricianUnpaidDelivered = 0;
    public static boolean electricianOnDuty = false;
    public static boolean electricianHasVehicle = false;
    public static int electricianBoostPercent = 0;
    public static String electricianDestName = "";
    public static double electricianDestX = 0.0;
    public static double electricianDestY = 0.0;
    public static double electricianDestZ = 0.0;
    public static double electricianDestRadius = 0.0;
    public static int electricianDeliveredCount = 0;
    public static int electricianTotalTasks = 0;
    public static String electricianActiveMinigame = "";
    public static boolean electricianActiveTaskCompleted = false;
    public static int electricianActiveTaskIndex = -1;
    public static int electricianCompletedBitmask = 0;
    public static int gunoierLevel = 1;
    public static int gunoierXP = 0;
    public static int gunoierMaxXP = 100;
    public static int gunoierDelivered = 0;
    public static double gunoierUnpaidMoney = 0.0;
    public static int gunoierUnpaidXp = 0;
    public static double gunoierTotalMoney = 0.0;
    public static int gunoierUnpaidDelivered = 0;
    public static int gunoierUnpaidNightDelivered = 0;
    public static boolean gunoierOnDuty = false;
    public static boolean gunoierHasVehicle = false;
    public static int gunoierBoostPercent = 0;
    public static String gunoierDestName = "";
    public static double gunoierDestX = 0.0;
    public static double gunoierDestY = 0.0;
    public static double gunoierDestZ = 0.0;
    public static double gunoierDestRadius = 0.0;
    public static boolean gunoierIsLoaded = false;
    public static int gunoierLoadedBags = 0;
    public static int gunoierMaxBags = 5;
    public static long gunoierActiveSeconds = 0L;
    public static long gunoierLastTimeTick = 0L;
    public static int sudorLevel = 1;
    public static int sudorXP = 0;
    public static int sudorMaxXP = 100;
    public static int sudorDelivered = 0;
    public static double sudorUnpaidMoney = 0.0;
    public static int sudorUnpaidXp = 0;
    public static double sudorTotalMoney = 0.0;
    public static int sudorUnpaidDelivered = 0;
    public static boolean sudorOnDuty = false;
    public static boolean sudorHasVehicle = false;
    public static int sudorBoostPercent = 0;
    public static String sudorDestName = "";
    public static double sudorDestX = 0.0;
    public static double sudorDestY = 0.0;
    public static double sudorDestZ = 0.0;
    public static double sudorDestRadius = 0.0;
    public static int sudorDeliveredCount = 0;
    public static int sudorTotalTasks = 0;
    public static int sudorActiveContractType = -1;
    public static boolean sudorActiveTaskCompleted = false;
    public static int sudorActiveTaskIndex = -1;
    public static int sudorCompletedBitmask = 0;
    public static int padurarLevel = 1;
    public static int padurarXP = 0;
    public static int padurarUnpaidLogs = 0;
    public static double padurarUnpaidMoney = 0.0;
    public static int padurarUnpaidXp = 0;
    public static double padurarTotalMoney = 0.0;
    public static boolean padurarOnDuty = false;
    public static int padurarBoostPercent = 0;
    public static double padurarMoneyPerLog = 15.0;
    public static int padurarXpPerLog = 5;
    public static double padurarLevelBonus = 0.0;
    public static int padurarMaxXP = 100;
    public static List<JobDatabase.PadurarZoneData> adminPadurarZones = new ArrayList<JobDatabase.PadurarZoneData>();
    public static List<JobDatabase.StationData> adminPadurarStations = new ArrayList<JobDatabase.StationData>();
    public static List<String> adminPadurarAllowedWood = new ArrayList<String>();
    public static double adminPadurarMoneyPerLog = 15.0;
    public static int adminPadurarXpPerLog = 5;
    public static final List<EconomyConfig.PadurarLevelConfig> adminPadurarLevelConfigs = new ArrayList<EconomyConfig.PadurarLevelConfig>();
    public static int minerLevel = 1;
    public static int minerXP = 0;
    public static int minerUnpaidOres = 0;
    public static int minerUnpaidLogs = 0;
    public static double minerUnpaidMoney = 0.0;
    public static int minerUnpaidXp = 0;
    public static double minerTotalMoney = 0.0;
    public static boolean minerOnDuty = false;
    public static int minerBoostPercent = 0;
    public static double minerMoneyPerOre = 15.0;
    public static double minerMoneyPerLog = 15.0;
    public static int minerXpPerOre = 5;
    public static int minerXpPerLog = 5;
    public static int minerMaxXP = 100;
    public static List<JobDatabase.MinerZoneData> adminMinerZones = new ArrayList<JobDatabase.MinerZoneData>();
    public static List<JobDatabase.StationData> adminMinerStations = new ArrayList<JobDatabase.StationData>();
    public static List<String> adminMinerAllowedOres = new ArrayList<String>();
    public static List<String> adminMinerAllowedWood = adminMinerAllowedOres;
    public static double adminMinerMoneyPerOre = 15.0;
    public static double adminMinerMoneyPerLog = 15.0;
    public static int adminMinerXpPerOre = 5;
    public static int adminMinerXpPerLog = 5;
    public static final List<EconomyConfig.MinerLevelConfig> adminMinerLevelConfigs = new ArrayList<EconomyConfig.MinerLevelConfig>();
    public static int pescarLevel = 1;
    public static int pescarXP = 0;
    public static int pescarUnpaidFish = 0;
    public static double pescarUnpaidMoney = 0.0;
    public static int pescarUnpaidXp = 0;
    public static double pescarTotalMoney = 0.0;
    public static boolean pescarOnDuty = false;
    public static int pescarBoostPercent = 0;
    public static double pescarMoneyPerFish = 25.0;
    public static int pescarXpPerFish = 10;
    public static double pescarLevelBonus = 0.0;
    public static int pescarMaxXP = 100;
    public static final List<JobDatabase.PescarZoneData> adminPescarZones = new ArrayList<JobDatabase.PescarZoneData>();
    public static final List<JobDatabase.PescarDropData> adminPescarDrops = new ArrayList<JobDatabase.PescarDropData>();
    public static final List<JobDatabase.StationData> adminPescarStations = new ArrayList<JobDatabase.StationData>();
    public static double adminPescarMoneyPerFish = 25.0;
    public static int adminPescarXpPerFish = 10;
    public static final List<EconomyConfig.PescarLevelConfig> adminPescarLevelConfigs = new ArrayList<EconomyConfig.PescarLevelConfig>();
    public static int constructorLevel = 1;
    public static int constructorXP = 0;
    public static int constructorMaxXP = 100;
    public static double constructorUnpaidMoney = 0.0;
    public static int constructorUnpaidXp = 0;
    public static double constructorTotalMoney = 0.0;
    public static int constructorTotalTasks = 0;
    public static boolean constructorOnDuty = false;
    public static final List<JobDatabase.ConstructorZoneData> adminConstructorZones = new ArrayList<JobDatabase.ConstructorZoneData>();
    public static double adminConstructorConcreteMoney = 45.0;
    public static int adminConstructorConcreteXp = 15;
    public static double adminConstructorFormworkMoney = 35.0;
    public static int adminConstructorFormworkXp = 12;
    public static double adminConstructorDemoMoney = 20.0;
    public static int adminConstructorDemoXp = 8;
    public static double adminConstructorHaulMoney = 30.0;
    public static int adminConstructorHaulXp = 10;
    public static final List<EconomyConfig.ConstructorLevelConfig> adminConstructorLevels = new ArrayList<EconomyConfig.ConstructorLevelConfig>();
    public static BlockPos adminConstructorPos1 = null;
    public static BlockPos adminConstructorPos2 = null;
    public static int hunterLevel = 1;
    public static int hunterXP = 0;
    public static int hunterMaxXP = 100;
    public static int hunterAnimalsHunted = 0;
    public static int hunterPerfectCuts = 0;
    public static double hunterUnpaidMoney = 0.0;
    public static int hunterUnpaidXp = 0;
    public static double hunterTotalMoney = 0.0;
    public static boolean hunterOnDuty = false;
    public static int hunterBoostPercent = 0;
    public static final List<HunterDatabase.HunterZoneData> adminHunterZones = new ArrayList<HunterDatabase.HunterZoneData>();
    public static final List<HunterDatabase.HunterDropData> adminHunterDrops = new ArrayList<HunterDatabase.HunterDropData>();
    public static final List<HunterDatabase.HunterLevelWeaponData> adminHunterWeapons = new ArrayList<HunterDatabase.HunterLevelWeaponData>();
    public static BlockPos adminHunterWandPos1 = null;
    public static BlockPos adminHunterWandPos2 = null;
    public static double plantingPrice = 5.0;
    public static double fertilizingPrice = 3.0;
    public static final Map<String, Double> prices = new HashMap<String, Double>();
    public static int plantingXp = 2;
    public static int fertilizingXp = 1;
    public static final Map<String, Integer> xpValues = new HashMap<String, Integer>();
    public static String claimedLandName = null;
    public static String claimedLandWorld = null;
    public static int claimedLandX1;
    public static int claimedLandY1;
    public static int claimedLandZ1;
    public static int claimedLandX2;
    public static int claimedLandY2;
    public static int claimedLandZ2;
    public static boolean insideLandState;
    public static boolean inTeam;
    public static UUID teamLeaderUuid;
    public static String teamLeaderName;
    public static final List<UUID> teamMemberUuids;
    public static final List<String> teamMemberNames;
    public static String teamClaimedLand;
    public static final List<UUID> inviteIds;
    public static final List<String> inviteNames;
    public static final List<UUID> inviteableUuids;
    public static final List<String> inviteableNames;
    public static final Map<String, String> availableLandsOccupants;
    public static boolean pizzaChefOvenCooking;
    public static float pizzaChefOvenSetTemp;
    public static float pizzaChefOvenSetTime;
    public static long pizzaChefOvenStartTime;
    public static boolean pizzaChefOvenCookingDone;

    public static void openFarmerGui(int level, int xp, boolean hasTractor, boolean hasSeederPlant, boolean hasSeederHarvest, boolean hasFertilizer) {
        farmerLevel = level;
        farmerXP = xp;
        ClientAccess.hasTractor = hasTractor;
        ClientAccess.hasSeederPlant = hasSeederPlant;
        ClientAccess.hasSeederHarvest = hasSeederHarvest;
        ClientAccess.hasFertilizer = hasFertilizer;
        Minecraft.getInstance().setScreen((Screen)new FarmerScreen());
    }

    public static void openJobsScreen(int playtimeHours, int ownId, String activeJobId, boolean adminMode, List<Job> jobs) {
        JobsScreen.currentHours = playtimeHours;
        JobsScreen.ownId = ownId;
        JobsScreen.activeJobId = activeJobId;
        JobsScreen.adminMode = adminMode;
        JobsScreen.JOBS = jobs;
        if (adminMode) {
            Minecraft.getInstance().setScreen((Screen)new JobsAdminScreen());
        } else {
            Minecraft.getInstance().setScreen((Screen)new JobsScreen());
        }
    }

    public static void openPescarDropsAdminScreen(List<JobDatabase.PescarZoneData> zones, List<JobDatabase.PescarDropData> drops, List<JobDatabase.StationData> stations, double moneyPerFish, int xpPerFish, List<EconomyConfig.PescarLevelConfig> levelConfigs) {
        adminPescarZones.clear();
        adminPescarZones.addAll(zones);
        adminPescarDrops.clear();
        adminPescarDrops.addAll(drops);
        adminPescarStations.clear();
        adminPescarStations.addAll(stations);
        adminPescarMoneyPerFish = moneyPerFish;
        adminPescarXpPerFish = xpPerFish;
        adminPescarLevelConfigs.clear();
        adminPescarLevelConfigs.addAll(levelConfigs);
        Minecraft.getInstance().setScreen((Screen)new PescarDropsAdminScreen());
    }

    public static void syncStats(int level, int xp, int planted, int fertilized, int harvested) {
        farmerLevel = level;
        farmerXP = xp;
        unpaidPlanted = planted;
        unpaidFertilized = fertilized;
        unpaidHarvested = harvested;
    }

    public static void syncVehicleStates(boolean hasTractor, boolean hasSeederPlant, boolean hasSeederHarvest, boolean hasFertilizer) {
        ClientAccess.hasTractor = hasTractor;
        ClientAccess.hasSeederPlant = hasSeederPlant;
        ClientAccess.hasSeederHarvest = hasSeederHarvest;
        ClientAccess.hasFertilizer = hasFertilizer;
    }

    public static void openRefillGui() {
        Minecraft.getInstance().setScreen((Screen)new FarmerRefillScreen());
    }

    public static void openFertilizerGui() {
        Minecraft.getInstance().setScreen((Screen)new FarmerFertilizerScreen());
    }

    public static void openUnloadGui() {
        Minecraft.getInstance().setScreen((Screen)new FarmerUnloadScreen());
    }

    public static void openNPCDialog(int level, int xp, int planted, int fertilized, int harvested) {
        ClientAccess.openNPCDialog(level, xp, planted, fertilized, harvested, farmerBoostPercent);
    }

    public static void openNPCDialog(int level, int xp, int planted, int fertilized, int harvested, int boostPercent) {
        farmerLevel = level;
        farmerXP = xp;
        unpaidPlanted = planted;
        unpaidFertilized = fertilized;
        unpaidHarvested = harvested;
        farmerBoostPercent = boostPercent;
        Minecraft.getInstance().setScreen((Screen)new FarmerNPCScreen());
    }

    public static void openCourierGui(int level, int xp, double unpaidMoney, int unpaidXp, int delivered, boolean onDuty, boolean hasVan, double totalMoney, int unpaidDelivered) {
        ClientAccess.openCourierGui(level, xp, 100, unpaidMoney, unpaidXp, delivered, onDuty, hasVan, totalMoney, unpaidDelivered);
    }

    public static void openCourierGui(int level, int xp, int maxXP, double unpaidMoney, int unpaidXp, int delivered, boolean onDuty, boolean hasVan, double totalMoney, int unpaidDelivered) {
        courierLevel = level;
        courierXP = xp;
        courierMaxXP = maxXP;
        courierUnpaidMoney = unpaidMoney;
        courierUnpaidXp = unpaidXp;
        courierDelivered = delivered;
        courierOnDuty = onDuty;
        courierHasVan = hasVan;
        courierTotalMoney = totalMoney;
        courierUnpaidDelivered = unpaidDelivered;
        Minecraft.getInstance().setScreen((Screen)new CourierScreen());
    }

    public static void openCourierAdminGui(List<JobDatabase.CourierStationData> stations, List<JobDatabase.CourierChestData> chests, List<JobDatabase.CourierDestinationData> destinations, double moneyPerDelivery, int xpPerDelivery, List<EconomyConfig.CourierLevelConfig> levelConfigs) {
        adminCourierStations.clear();
        adminCourierStations.addAll(stations);
        adminCourierChests.clear();
        adminCourierChests.addAll(chests);
        adminCourierDestinations.clear();
        adminCourierDestinations.addAll(destinations);
        adminCourierMoneyPerDelivery = moneyPerDelivery;
        adminCourierXpPerDelivery = xpPerDelivery;
        adminCourierLevelConfigs.clear();
        adminCourierLevelConfigs.addAll(levelConfigs);
        Minecraft.getInstance().setScreen((Screen)new CourierAdminScreen());
    }

    public static void openPizzaChefAdminGui(List<JobDatabase.PizzaChefStationData> stations, List<JobDatabase.PizzaChefDestinationData> destinations, double moneyPerDelivery, double moneyPer10Blocks, int xpPerDelivery, List<EconomyConfig.PizzaChefLevelConfig> levels, Map<String, Double> pizzaPrices, Map<String, Integer> pizzaLevels, Map<String, Double> ingredientPrices, Map<Integer, Double> starMultipliers) {
        adminPizzaChefStations.clear();
        adminPizzaChefStations.addAll(stations);
        adminPizzaChefDestinations.clear();
        adminPizzaChefDestinations.addAll(destinations);
        adminPizzaChefMoneyPerDelivery = moneyPerDelivery;
        adminPizzaChefMoneyPer10Blocks = moneyPer10Blocks;
        adminPizzaChefXpPerDelivery = xpPerDelivery;
        adminPizzaChefLevelConfigs.clear();
        if (levels != null) {
            adminPizzaChefLevelConfigs.addAll(levels);
        }
        adminPizzaChefPizzaPrices.clear();
        if (pizzaPrices != null) {
            adminPizzaChefPizzaPrices.putAll(pizzaPrices);
        }
        adminPizzaChefPizzaLevels.clear();
        if (pizzaLevels != null) {
            adminPizzaChefPizzaLevels.putAll(pizzaLevels);
        }
        adminPizzaChefIngredientPrices.clear();
        if (ingredientPrices != null) {
            adminPizzaChefIngredientPrices.putAll(ingredientPrices);
        }
        adminPizzaChefStarMultipliers.clear();
        if (starMultipliers != null) {
            adminPizzaChefStarMultipliers.putAll(starMultipliers);
        }
        Minecraft.getInstance().setScreen((Screen)new PizzaChefAdminScreen());
    }

    public static void openFarmerAdminGui(List<JobDatabase.StationData> stations, List<JobDatabase.FarmerLandData> lands, List<JobDatabase.SafetyZoneData> safetyZones, double plantingPrice, double fertilizingPrice, int plantingXp, int fertilizingXp, int plantingXpUnit, int fertilizingXpUnit, double safetyDistance, List<EconomyConfig.FarmerLevelConfig> levelConfigs, double priceWheat, double pricePotato, double priceCarrot, double priceSeeds, int unitWheat, int unitPotato, int unitCarrot, int unitSeeds, int xpWheat, int xpPotato, int xpCarrot, int xpSeeds, int xpUnitWheat, int xpUnitPotato, int xpUnitCarrot, int xpUnitSeeds) {
        adminFarmerStations.clear();
        adminFarmerStations.addAll(stations);
        adminFarmerLands.clear();
        adminFarmerLands.addAll(lands);
        adminFarmerSafetyZones.clear();
        adminFarmerSafetyZones.addAll(safetyZones);
        adminFarmerPlantingPrice = plantingPrice;
        adminFarmerFertilizingPrice = fertilizingPrice;
        adminFarmerPlantingXp = plantingXp;
        adminFarmerFertilizingXp = fertilizingXp;
        adminFarmerPlantingXpUnit = plantingXpUnit;
        adminFarmerFertilizingXpUnit = fertilizingXpUnit;
        adminFarmerSafetyDistance = safetyDistance;
        adminFarmerLevelConfigs.clear();
        adminFarmerLevelConfigs.addAll(levelConfigs);
        adminFarmerPriceWheat = priceWheat;
        adminFarmerPricePotato = pricePotato;
        adminFarmerPriceCarrot = priceCarrot;
        adminFarmerPriceSeeds = priceSeeds;
        adminFarmerUnitWheat = unitWheat;
        adminFarmerUnitPotato = unitPotato;
        adminFarmerUnitCarrot = unitCarrot;
        adminFarmerUnitSeeds = unitSeeds;
        adminFarmerXpWheat = xpWheat;
        adminFarmerXpPotato = xpPotato;
        adminFarmerXpCarrot = xpCarrot;
        adminFarmerXpSeeds = xpSeeds;
        adminFarmerXpUnitWheat = xpUnitWheat;
        adminFarmerXpUnitPotato = xpUnitPotato;
        adminFarmerXpUnitCarrot = xpUnitCarrot;
        adminFarmerXpUnitSeeds = xpUnitSeeds;
        Minecraft.getInstance().setScreen((Screen)new FarmerAdminScreen());
    }

    public static void openTiristAdminGui(List<JobDatabase.TiristStationData> stations, List<JobDatabase.TiristDestinationData> destinations, double moneyPerDelivery, int xpPerDelivery, List<EconomyConfig.TiristLevelConfig> levelConfigs) {
        adminTiristStations.clear();
        adminTiristStations.addAll(stations);
        adminTiristDestinations.clear();
        adminTiristDestinations.addAll(destinations);
        adminTiristMoneyPerDelivery = moneyPerDelivery;
        adminTiristXpPerDelivery = xpPerDelivery;
        adminTiristLevelConfigs.clear();
        adminTiristLevelConfigs.addAll(levelConfigs);
        Minecraft.getInstance().setScreen((Screen)new TiristAdminScreen());
    }

    public static int getJobBoost(String jobId) {
        String id;
        if (jobId == null) {
            return 0;
        }
        return switch (id = jobId.toLowerCase(Locale.ROOT)) {
            case "tirist", "camion" -> tiristBoostPercent;
            case "courier", "curier" -> courierBoostPercent;
            case "farmer", "fermier" -> farmerBoostPercent;
            case "pizzachef", "pizzar", "pizza" -> pizzaChefBoostPercent;
            case "electrician", "electric" -> electricianBoostPercent;
            case "gunoier", "salubritate" -> gunoierBoostPercent;
            case "miner", "mina" -> minerBoostPercent;
            case "padurar", "lemnar" -> padurarBoostPercent;
            case "pescar", "pescarie" -> pescarBoostPercent;
            case "sudor", "sudura" -> sudorBoostPercent;
            case "vanator", "hunter", "vanatoare" -> hunterBoostPercent;
            default -> 0;
        };
    }

    public static void openCourierPayoutGui(int unpaidXp, double unpaidMoney, int unpaidDelivered) {
        ClientAccess.openCourierPayoutGui(unpaidXp, unpaidMoney, unpaidDelivered, courierBoostPercent);
    }

    public static void openCourierPayoutGui(int unpaidXp, double unpaidMoney, int unpaidDelivered, int boostPercent) {
        courierUnpaidXp = unpaidXp;
        courierUnpaidMoney = unpaidMoney;
        courierUnpaidDelivered = unpaidDelivered;
        courierBoostPercent = boostPercent;
        Minecraft.getInstance().setScreen((Screen)new CourierPayoutScreen());
    }

    public static void openCourierVanGui(int loadedPackages, int maxPackages, boolean isAtLoadStation, int packagesRemainingAtDest) {
        courierLoadedPackages = loadedPackages;
        courierMaxPackages = maxPackages;
        courierVanGuiRemainingAtDest = packagesRemainingAtDest;
        Minecraft.getInstance().setScreen((Screen)new CourierVanScreen(isAtLoadStation));
    }

    public static void openTiristGui(int level, int xp, int maxXP, double unpaidMoney, int unpaidXp, int delivered, boolean onDuty, boolean hasTruck, double totalMoney, int unpaidDelivered) {
        tiristLevel = level;
        tiristXP = xp;
        tiristMaxXP = maxXP;
        tiristUnpaidMoney = unpaidMoney;
        tiristUnpaidXp = unpaidXp;
        tiristDelivered = delivered;
        tiristOnDuty = onDuty;
        tiristHasTruck = hasTruck;
        tiristTotalMoney = totalMoney;
        tiristUnpaidDelivered = unpaidDelivered;
        Minecraft.getInstance().setScreen((Screen)new TiristScreen());
    }

    public static void openTiristPayoutGui(int unpaidXp, double unpaidMoney, int unpaidDelivered) {
        ClientAccess.openTiristPayoutGui(unpaidXp, unpaidMoney, unpaidDelivered, tiristBoostPercent);
    }

    public static void openTiristPayoutGui(int unpaidXp, double unpaidMoney, int unpaidDelivered, int boostPercent) {
        tiristUnpaidXp = unpaidXp;
        tiristUnpaidMoney = unpaidMoney;
        tiristUnpaidDelivered = unpaidDelivered;
        tiristBoostPercent = boostPercent;
        Minecraft.getInstance().setScreen((Screen)new TiristPayoutScreen());
    }

    public static void openTiristLoadGui(String stationName, boolean hasTruck, int truckEntityId) {
        Minecraft.getInstance().setScreen((Screen)new TiristLoadScreen(stationName, hasTruck, truckEntityId));
    }

    public static void openPizzaChefGui(int level, int xp, double unpaidMoney, int unpaidXp, int delivered, boolean onDuty, boolean hasVehicle, double totalMoney, int unpaidDelivered, int stockDough, int stockSauce, int stockCheese, int stockToppings, int upgradeEngine, int upgradeThermal, int upgradeNeon) {
        pizzaChefLevel = level;
        pizzaChefXP = xp;
        pizzaChefUnpaidMoney = unpaidMoney;
        pizzaChefUnpaidXp = unpaidXp;
        pizzaChefDelivered = delivered;
        pizzaChefOnDuty = onDuty;
        pizzaChefHasVehicle = hasVehicle;
        pizzaChefTotalMoney = totalMoney;
        pizzaChefUnpaidDelivered = unpaidDelivered;
        pizzaChefStockDough = stockDough;
        pizzaChefStockSauce = stockSauce;
        pizzaChefStockCheese = stockCheese;
        pizzaChefStockToppings = stockToppings;
        pizzaChefUpgradeEngine = upgradeEngine;
        pizzaChefUpgradeThermal = upgradeThermal;
        pizzaChefUpgradeNeon = upgradeNeon;
        Minecraft.getInstance().setScreen((Screen)new PizzaChefMenuScreen());
    }

    public static void openPizzaChefCookingGui(int level, int stockDough) {
        pizzaChefLevel = level;
        pizzaChefStockDough = stockDough;
        Minecraft.getInstance().setScreen((Screen)new PizzaChefCookingScreen());
    }

    public static void openPizzaChefPayoutGui(int unpaidXp, double unpaidMoney, int unpaidDelivered) {
        ClientAccess.openPizzaChefPayoutGui(unpaidXp, unpaidMoney, unpaidDelivered, pizzaChefBoostPercent);
    }

    public static void openPizzaChefPayoutGui(int unpaidXp, double unpaidMoney, int unpaidDelivered, int boostPercent) {
        pizzaChefUnpaidXp = unpaidXp;
        pizzaChefUnpaidMoney = unpaidMoney;
        pizzaChefUnpaidDelivered = unpaidDelivered;
        pizzaChefBoostPercent = boostPercent;
        Minecraft.getInstance().setScreen((Screen)new PizzaChefPayoutScreen());
    }

    public static void openPizzaChefMinigame(int minigameType) {
        Minecraft.getInstance().setScreen((Screen)new PizzaChefMinigameScreen(minigameType));
    }

    public static void openPizzaChefFridgeGui(int stockDough, int stockSauce, int stockCheese, int stockToppings) {
        pizzaChefStockDough = stockDough;
        pizzaChefStockSauce = stockSauce;
        pizzaChefStockCheese = stockCheese;
        pizzaChefStockToppings = stockToppings;
        Minecraft.getInstance().setScreen((Screen)new PizzaChefFridgeScreen());
    }

    public static void openElectricianGui(int level, int xp, int maxXP, double unpaidMoney, int unpaidXp, int deliveredJobs, boolean onDuty, boolean hasVehicle, double totalMoney, int unpaidDelivered) {
        electricianLevel = level;
        electricianXP = xp;
        electricianMaxXP = maxXP;
        electricianUnpaidMoney = unpaidMoney;
        electricianUnpaidXp = unpaidXp;
        electricianDelivered = deliveredJobs;
        electricianOnDuty = onDuty;
        electricianHasVehicle = hasVehicle;
        electricianTotalMoney = totalMoney;
        electricianUnpaidDelivered = unpaidDelivered;
        Minecraft.getInstance().setScreen((Screen)new ElectricianScreen());
    }

    public static void openElectricianPayoutGui(int unpaidXp, double unpaidMoney, int unpaidDelivered) {
        ClientAccess.openElectricianPayoutGui(unpaidXp, unpaidMoney, unpaidDelivered, electricianBoostPercent);
    }

    public static void openElectricianPayoutGui(int unpaidXp, double unpaidMoney, int unpaidDelivered, int boostPercent) {
        electricianUnpaidXp = unpaidXp;
        electricianUnpaidMoney = unpaidMoney;
        electricianUnpaidDelivered = unpaidDelivered;
        electricianBoostPercent = boostPercent;
        Minecraft.getInstance().setScreen((Screen)new ElectricianPayoutScreen());
    }

    public static void openElectricianMinigame(String minigameType) {
        electricianActiveMinigame = minigameType;
        switch (minigameType) {
            case "wires": {
                Minecraft.getInstance().setScreen((Screen)new WiresMinigameScreen());
                break;
            }
            case "cpu": {
                Minecraft.getInstance().setScreen((Screen)new CpuMinigameScreen());
                break;
            }
            case "screen": {
                Minecraft.getInstance().setScreen((Screen)new ScreenMinigameScreen());
                break;
            }
            case "potentiometer": {
                Minecraft.getInstance().setScreen((Screen)new PotentiometerMinigameScreen());
                break;
            }
            case "insulator": {
                Minecraft.getInstance().setScreen((Screen)new InsulatorMinigameScreen());
                break;
            }
            case "winding": {
                Minecraft.getInstance().setScreen((Screen)new WindingMinigameScreen());
                break;
            }
            case "balancer": {
                Minecraft.getInstance().setScreen((Screen)new BalancerMinigameScreen());
                break;
            }
            case "rotor": {
                Minecraft.getInstance().setScreen((Screen)new RotorMinigameScreen());
                break;
            }
            case "gates": {
                Minecraft.getInstance().setScreen((Screen)new GatesMinigameScreen());
                break;
            }
            case "grid": {
                Minecraft.getInstance().setScreen((Screen)new GridMinigameScreen());
                break;
            }
            case "trunk": {
                Minecraft.getInstance().setScreen((Screen)new ElectricianTrunkScreen());
                break;
            }
            case "payout": {
                Minecraft.getInstance().setScreen((Screen)new ElectricianPayoutScreen());
                break;
            }
            case "tablet": 
            case "task": {
                Minecraft.getInstance().setScreen((Screen)new ElectricianTaskScreen());
                break;
            }
            case "main": {
                Minecraft.getInstance().setScreen((Screen)new ElectricianScreen());
                break;
            }
            default: {
                EJobs.LOGGER.error("Unknown electrician minigame type: {}", (Object)minigameType);
            }
        }
    }

    public static void openElectricianTrunk() {
        Minecraft.getInstance().setScreen((Screen)new ElectricianTrunkScreen());
    }

    public static void openGunoierGui(int level, int xp, int maxXP, double unpaidMoney, int unpaidXp, int delivered, boolean onDuty, boolean hasVehicle, double totalMoney, int unpaidDelivered, int unpaidNightDelivered) {
        gunoierLevel = level;
        gunoierXP = xp;
        gunoierMaxXP = maxXP;
        gunoierUnpaidMoney = unpaidMoney;
        gunoierUnpaidXp = unpaidXp;
        gunoierDelivered = delivered;
        gunoierOnDuty = onDuty;
        gunoierHasVehicle = hasVehicle;
        gunoierTotalMoney = totalMoney;
        gunoierUnpaidDelivered = unpaidDelivered;
        gunoierUnpaidNightDelivered = unpaidNightDelivered;
        Minecraft.getInstance().setScreen((Screen)new GunoierScreen());
    }

    public static void openGunoierAdminGui(List<JobDatabase.GunoierStationData> stations, List<JobDatabase.GunoierDestinationData> destinations, double moneyPerDelivery, double moneyPer10Blocks, double dumpsiteRadius, int xpPerDelivery, List<EconomyConfig.GunoierLevelConfig> levelConfigs) {
        adminGunoierStations.clear();
        adminGunoierStations.addAll(stations);
        adminGunoierDestinations.clear();
        adminGunoierDestinations.addAll(destinations);
        adminGunoierMoneyPerDelivery = moneyPerDelivery;
        adminGunoierMoneyPer10Blocks = moneyPer10Blocks;
        adminGunoierDumpsiteRadius = dumpsiteRadius;
        adminGunoierXpPerDelivery = xpPerDelivery;
        adminGunoierLevelConfigs.clear();
        adminGunoierLevelConfigs.addAll(levelConfigs);
        Minecraft.getInstance().setScreen((Screen)new GunoierAdminScreen());
    }

    public static void openElectricianAdminGui(List<JobDatabase.ElectricianStationData> stations, List<JobDatabase.ElectricianDestinationData> destinations, double moneyPerDelivery, double moneyPer10Blocks, int xpPerDelivery, List<EconomyConfig.ElectricianLevelConfig> levelConfigs) {
        adminElectricianStations.clear();
        adminElectricianStations.addAll(stations);
        adminElectricianDestinations.clear();
        adminElectricianDestinations.addAll(destinations);
        adminElectricianMoneyPerDelivery = moneyPerDelivery;
        adminElectricianMoneyPer10Blocks = moneyPer10Blocks;
        adminElectricianXpPerDelivery = xpPerDelivery;
        adminElectricianLevelConfigs.clear();
        adminElectricianLevelConfigs.addAll(levelConfigs);
        Minecraft.getInstance().setScreen((Screen)new ElectricianAdminScreen());
    }

    public static void openSudorAdminGui(List<JobDatabase.SudorStationData> stations, List<JobDatabase.SudorDestinationData> destinations, double moneyPerDelivery, int xpPerDelivery, List<EconomyConfig.SudorLevelConfig> levelConfigs) {
        adminSudorStations.clear();
        adminSudorStations.addAll(stations);
        adminSudorDestinations.clear();
        adminSudorDestinations.addAll(destinations);
        adminSudorMoneyPerDelivery = moneyPerDelivery;
        adminSudorXpPerDelivery = xpPerDelivery;
        adminSudorLevelConfigs.clear();
        adminSudorLevelConfigs.addAll(levelConfigs);
        Minecraft.getInstance().setScreen((Screen)new SudorAdminScreen());
    }

    public static void openGunoierPayoutGui(int unpaidXp, double unpaidMoney, int unpaidDelivered, int unpaidNightDelivered) {
        ClientAccess.openGunoierPayoutGui(unpaidXp, unpaidMoney, unpaidDelivered, unpaidNightDelivered, gunoierBoostPercent);
    }

    public static void openGunoierPayoutGui(int unpaidXp, double unpaidMoney, int unpaidDelivered, int unpaidNightDelivered, int boostPercent) {
        gunoierUnpaidXp = unpaidXp;
        gunoierUnpaidMoney = unpaidMoney;
        gunoierUnpaidDelivered = unpaidDelivered;
        gunoierUnpaidNightDelivered = unpaidNightDelivered;
        gunoierBoostPercent = boostPercent;
        Minecraft.getInstance().setScreen((Screen)new GunoierPayoutScreen());
    }

    public static void openGunoierMinigame() {
        Minecraft.getInstance().setScreen((Screen)new GunoierMinigameScreen());
    }

    public static void openGunoierTruckGui(int loadedBags, int maxBags) {
        gunoierLoadedBags = loadedBags;
        gunoierMaxBags = maxBags;
        Minecraft.getInstance().setScreen((Screen)new GunoierTruckScreen());
    }

    public static void openSudorGui(int level, int xp, int maxXP, double unpaidMoney, int unpaidXp, int deliveredJobs, boolean onDuty, boolean hasVehicle, double totalMoney, int unpaidDelivered) {
        sudorLevel = level;
        sudorXP = xp;
        sudorMaxXP = maxXP;
        sudorUnpaidMoney = unpaidMoney;
        sudorUnpaidXp = unpaidXp;
        sudorDelivered = deliveredJobs;
        sudorOnDuty = onDuty;
        sudorHasVehicle = hasVehicle;
        sudorTotalMoney = totalMoney;
        sudorUnpaidDelivered = unpaidDelivered;
        Minecraft.getInstance().setScreen((Screen)new SudorScreen());
    }

    public static void openSudorPayoutGui(int unpaidXp, double unpaidMoney, int unpaidDelivered) {
        ClientAccess.openSudorPayoutGui(unpaidXp, unpaidMoney, unpaidDelivered, sudorBoostPercent);
    }

    public static void openSudorPayoutGui(int unpaidXp, double unpaidMoney, int unpaidDelivered, int boostPercent) {
        sudorUnpaidXp = unpaidXp;
        sudorUnpaidMoney = unpaidMoney;
        sudorUnpaidDelivered = unpaidDelivered;
        sudorBoostPercent = boostPercent;
        Minecraft.getInstance().setScreen((Screen)new SudorPayoutScreen());
    }

    public static void openPadurarPayoutGui(int unpaidXp, double unpaidMoney, int unpaidLogs) {
        ClientAccess.openPadurarPayoutGui(unpaidXp, unpaidMoney, unpaidLogs, padurarMoneyPerLog, padurarXpPerLog, padurarLevelBonus, padurarLevel, padurarBoostPercent);
    }

    public static void openPadurarPayoutGui(int unpaidXp, double unpaidMoney, int unpaidLogs, double moneyPerLog, int xpPerLog, double levelBonus, int level) {
        ClientAccess.openPadurarPayoutGui(unpaidXp, unpaidMoney, unpaidLogs, moneyPerLog, xpPerLog, levelBonus, level, padurarBoostPercent);
    }

    public static void openPadurarPayoutGui(int unpaidXp, double unpaidMoney, int unpaidLogs, double moneyPerLog, int xpPerLog, double levelBonus, int level, int boostPercent) {
        padurarUnpaidXp = unpaidXp;
        padurarUnpaidMoney = unpaidMoney;
        padurarUnpaidLogs = unpaidLogs;
        padurarMoneyPerLog = moneyPerLog;
        padurarXpPerLog = xpPerLog;
        padurarLevelBonus = levelBonus;
        padurarLevel = level;
        padurarBoostPercent = boostPercent;
        Minecraft.getInstance().setScreen((Screen)new PadurarPayoutScreen());
    }

    public static void openSudorMinigame(int minigameType) {
        Screen nextScreen;
        switch (minigameType) {
            case 1: {
                Screen screen = new PrecisionWeldingScreen("Gratar de Fier");
                break;
            }
            case 2: {
                Screen screen = new LineWeldingScreen("Tevi de Cupru", 2);
                break;
            }
            case 3: {
                Screen screen = new JointWeldingScreen("Piese Rupte");
                break;
            }
            case 4: {
                Screen screen = new ZigZagWeldingScreen("Arc Electric");
                break;
            }
            case 5: {
                Screen screen = new SlagChippingWeldingScreen("Curatare Zgura");
                break;
            }
            case 6: {
                Screen screen = new MultiJointWeldingScreen("Grinda de Otel");
                break;
            }
            case 7: {
                Screen screen = new PressureControlWeldingScreen("Sudura Presiune");
                break;
            }
            default: {
                Screen screen = nextScreen = null;
            }
        }
        if (nextScreen != null) {
            Minecraft.getInstance().setScreen(nextScreen);
        }
    }

    public static void openPadurarDeliveryGui(int unpaidLogs, double unpaidMoney, int unpaidXp, double moneyPerLog, int xpPerLog) {
        ClientAccess.openPadurarDeliveryGui(unpaidLogs, unpaidMoney, unpaidXp, moneyPerLog, xpPerLog, padurarLevelBonus, padurarLevel);
    }

    public static void openPadurarDeliveryGui(int unpaidLogs, double unpaidMoney, int unpaidXp, double moneyPerLog, int xpPerLog, double levelBonus, int level) {
        padurarUnpaidLogs = unpaidLogs;
        padurarUnpaidMoney = unpaidMoney;
        padurarUnpaidXp = unpaidXp;
        padurarMoneyPerLog = moneyPerLog;
        padurarXpPerLog = xpPerLog;
        padurarLevelBonus = levelBonus;
        padurarLevel = level;
        Minecraft.getInstance().setScreen((Screen)new PadurarDeliveryScreen());
    }

    public static void openPadurarGui(int level, int xp, int maxXP, int unpaidLogs, double unpaidMoney, int unpaidXp, boolean onDuty, double totalMoney) {
        ClientAccess.openPadurarGui(level, xp, maxXP, unpaidLogs, unpaidMoney, unpaidXp, onDuty, totalMoney, padurarMoneyPerLog, padurarXpPerLog, padurarLevelBonus);
    }

    public static void openPadurarGui(int level, int xp, int maxXP, int unpaidLogs, double unpaidMoney, int unpaidXp, boolean onDuty, double totalMoney, double moneyPerLog, int xpPerLog) {
        ClientAccess.openPadurarGui(level, xp, maxXP, unpaidLogs, unpaidMoney, unpaidXp, onDuty, totalMoney, moneyPerLog, xpPerLog, padurarLevelBonus);
    }

    public static void openPadurarGui(int level, int xp, int maxXP, int unpaidLogs, double unpaidMoney, int unpaidXp, boolean onDuty, double totalMoney, double moneyPerLog, int xpPerLog, double levelBonus) {
        padurarLevel = level;
        padurarXP = xp;
        padurarMaxXP = maxXP;
        padurarUnpaidLogs = unpaidLogs;
        padurarUnpaidMoney = unpaidMoney;
        padurarUnpaidXp = unpaidXp;
        padurarOnDuty = onDuty;
        padurarTotalMoney = totalMoney;
        padurarMoneyPerLog = moneyPerLog;
        padurarXpPerLog = xpPerLog;
        padurarLevelBonus = levelBonus;
        Minecraft.getInstance().setScreen((Screen)new PadurarScreen());
    }

    public static void openPadurarAdminScreen(List<JobDatabase.PadurarZoneData> zones, List<JobDatabase.StationData> stations, List<String> allowedWood, double moneyPerLog, int xpPerLog, List<EconomyConfig.PadurarLevelConfig> levelConfigs) {
        adminPadurarZones = zones != null ? zones : new ArrayList();
        adminPadurarStations = stations != null ? stations : new ArrayList();
        adminPadurarAllowedWood = allowedWood != null ? allowedWood : new ArrayList();
        adminPadurarMoneyPerLog = moneyPerLog;
        adminPadurarXpPerLog = xpPerLog;
        adminPadurarLevelConfigs.clear();
        if (levelConfigs != null) {
            adminPadurarLevelConfigs.addAll(levelConfigs);
        }
        Minecraft.getInstance().setScreen((Screen)new PadurarAdminScreen());
    }

    public static void openPescarPayoutGui(int unpaidXp, double unpaidMoney, int unpaidFish) {
        ClientAccess.openPescarPayoutGui(unpaidXp, unpaidMoney, unpaidFish, pescarMoneyPerFish, pescarXpPerFish, pescarLevelBonus, pescarLevel, pescarBoostPercent);
    }

    public static void openPescarPayoutGui(int unpaidXp, double unpaidMoney, int unpaidFish, double moneyPerFish, int xpPerFish, double levelBonus, int level) {
        ClientAccess.openPescarPayoutGui(unpaidXp, unpaidMoney, unpaidFish, moneyPerFish, xpPerFish, levelBonus, level, pescarBoostPercent);
    }

    public static void openPescarPayoutGui(int unpaidXp, double unpaidMoney, int unpaidFish, double moneyPerFish, int xpPerFish, double levelBonus, int level, int boostPercent) {
        pescarUnpaidXp = unpaidXp;
        pescarUnpaidMoney = unpaidMoney;
        pescarUnpaidFish = unpaidFish;
        pescarMoneyPerFish = moneyPerFish;
        pescarXpPerFish = xpPerFish;
        pescarLevelBonus = levelBonus;
        pescarLevel = level;
        pescarBoostPercent = boostPercent;
        Minecraft.getInstance().setScreen((Screen)new PescarPayoutScreen());
    }

    public static void openMinerPayoutGui(int unpaidXp, double unpaidMoney, int unpaidOres) {
        ClientAccess.openMinerPayoutGui(unpaidXp, unpaidMoney, unpaidOres, minerBoostPercent);
    }

    public static void openMinerPayoutGui(int unpaidXp, double unpaidMoney, int unpaidOres, int boostPercent) {
        minerUnpaidXp = unpaidXp;
        minerUnpaidMoney = unpaidMoney;
        minerUnpaidOres = unpaidOres;
        minerUnpaidLogs = unpaidOres;
        minerBoostPercent = boostPercent;
        Minecraft.getInstance().setScreen((Screen)new MinerPayoutScreen());
    }

    public static void openMinerDeliveryGui(int unpaidOres, double unpaidMoney, int unpaidXp, double moneyPerOre, int xpPerOre) {
        minerUnpaidOres = unpaidOres;
        minerUnpaidLogs = unpaidOres;
        minerUnpaidMoney = unpaidMoney;
        minerUnpaidXp = unpaidXp;
        minerMoneyPerOre = moneyPerOre;
        minerMoneyPerLog = moneyPerOre;
        minerXpPerOre = xpPerOre;
        minerXpPerLog = xpPerOre;
        Minecraft.getInstance().setScreen((Screen)new MinerDeliveryScreen());
    }

    public static void openMinerGui(int level, int xp, int maxXP, int unpaidOres, double unpaidMoney, int unpaidXp, boolean onDuty, double totalMoney) {
        ClientAccess.openMinerGui(level, xp, maxXP, unpaidOres, unpaidMoney, unpaidXp, onDuty, totalMoney, minerMoneyPerOre, minerXpPerOre);
    }

    public static void openMinerGui(int level, int xp, int maxXP, int unpaidOres, double unpaidMoney, int unpaidXp, boolean onDuty, double totalMoney, double moneyPerOre, int xpPerOre) {
        minerLevel = level;
        minerXP = xp;
        minerMaxXP = maxXP;
        minerUnpaidOres = unpaidOres;
        minerUnpaidLogs = unpaidOres;
        minerUnpaidMoney = unpaidMoney;
        minerUnpaidXp = unpaidXp;
        minerOnDuty = onDuty;
        minerTotalMoney = totalMoney;
        minerMoneyPerOre = moneyPerOre;
        minerMoneyPerLog = moneyPerOre;
        minerXpPerOre = xpPerOre;
        minerXpPerLog = xpPerOre;
        Minecraft.getInstance().setScreen((Screen)new MinerScreen());
    }

    public static void openMinerAdminScreen(List<JobDatabase.MinerZoneData> zones, List<JobDatabase.StationData> stations, List<String> allowedOres, double moneyPerOre, int xpPerOre, List<EconomyConfig.MinerLevelConfig> levelConfigs) {
        adminMinerZones = zones != null ? zones : new ArrayList();
        adminMinerStations = stations != null ? stations : new ArrayList();
        adminMinerAllowedOres = allowedOres != null ? allowedOres : new ArrayList();
        adminMinerAllowedWood = adminMinerAllowedOres;
        adminMinerMoneyPerOre = moneyPerOre;
        adminMinerMoneyPerLog = moneyPerOre;
        adminMinerXpPerOre = xpPerOre;
        adminMinerXpPerLog = xpPerOre;
        adminMinerLevelConfigs.clear();
        if (levelConfigs != null) {
            adminMinerLevelConfigs.addAll(levelConfigs);
        }
        Minecraft.getInstance().setScreen((Screen)new MinerAdminScreen());
    }

    public static void openPescarGui(int level, int xp, int unpaidFish, double unpaidMoney, int unpaidXp, boolean onDuty, double totalMoney) {
        pescarLevel = level;
        pescarXP = xp;
        pescarUnpaidFish = unpaidFish;
        pescarUnpaidMoney = unpaidMoney;
        pescarUnpaidXp = unpaidXp;
        pescarOnDuty = onDuty;
        pescarTotalMoney = totalMoney;
        Minecraft.getInstance().setScreen((Screen)new PescarScreen());
    }

    public static void openPescarMinigame(int minigameType, String itemId, int count) {
        Minecraft.getInstance().setScreen((Screen)new PescarMinigameScreen(minigameType, itemId, count));
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            ItemProperties.register((Item)((Item)ModItems.PIZZA.get()), (ResourceLocation)new ResourceLocation("ejobs", "stage"), (stack, level, entity, seed) -> {
                if (stack.hasTag() && stack.getTag().contains("stage")) {
                    return stack.getTag().getInt("stage");
                }
                return 0.0f;
            });
            ItemProperties.register((Item)((Item)ModItems.PIZZA.get()), (ResourceLocation)new ResourceLocation("ejobs", "burnt"), (stack, level, entity, seed) -> {
                String state;
                if (stack.hasTag() && stack.getTag().contains("baked_state") && "burnt".equals(state = stack.getTag().getString("baked_state"))) {
                    return 1.0f;
                }
                return 0.0f;
            });
            ItemProperties.register((Item)((Item)ModItems.PIZZA.get()), (ResourceLocation)new ResourceLocation("ejobs", "recipe"), (stack, level, entity, seed) -> {
                if (stack.hasTag() && stack.getTag().contains("pizza_name")) {
                    String name = stack.getTag().getString("pizza_name");
                    if ("Margherita".equalsIgnoreCase(name)) {
                        return 1.0f;
                    }
                    if ("Pepperoni".equalsIgnoreCase(name)) {
                        return 2.0f;
                    }
                    if ("Quattro Formaggi".equalsIgnoreCase(name)) {
                        return 3.0f;
                    }
                    if ("Pizza Rustica".equalsIgnoreCase(name)) {
                        return 4.0f;
                    }
                }
                return 0.0f;
            });
        });
    }

    public static void showNotificationWithSound(String message, boolean warning) {
        NotificationManager.showNotification(message, warning);
        if (warning && Minecraft.getInstance().level != null) {
            Minecraft.getInstance().getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((Holder)SoundEvents.NOTE_BLOCK_BASS, (float)0.5f));
        }
    }

    public static void openConstructorGui(int level, int xp, int maxXP, double unpaidMoney, int unpaidXp, double totalMoney, int totalTasks, boolean onDuty) {
        constructorLevel = level;
        constructorXP = xp;
        constructorMaxXP = maxXP;
        constructorUnpaidMoney = unpaidMoney;
        constructorUnpaidXp = unpaidXp;
        constructorTotalMoney = totalMoney;
        constructorTotalTasks = totalTasks;
        constructorOnDuty = onDuty;
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen == null || mc.screen instanceof ConstructorScreen) {
            mc.setScreen((Screen)new ConstructorScreen());
        }
    }

    public static void openConstructorAdminGui(List<JobDatabase.ConstructorZoneData> zones, double concreteMoney, int concreteXp, double formworkMoney, int formworkXp, double demoMoney, int demoXp, double haulMoney, int haulXp, List<EconomyConfig.ConstructorLevelConfig> levels, BlockPos pos1, BlockPos pos2) {
        adminConstructorZones.clear();
        if (zones != null) {
            adminConstructorZones.addAll(zones);
        }
        adminConstructorConcreteMoney = concreteMoney;
        adminConstructorConcreteXp = concreteXp;
        adminConstructorFormworkMoney = formworkMoney;
        adminConstructorFormworkXp = formworkXp;
        adminConstructorDemoMoney = demoMoney;
        adminConstructorDemoXp = demoXp;
        adminConstructorHaulMoney = haulMoney;
        adminConstructorHaulXp = haulXp;
        adminConstructorLevels.clear();
        if (levels != null) {
            adminConstructorLevels.addAll(levels);
        }
        adminConstructorPos1 = pos1;
        adminConstructorPos2 = pos2;
        Minecraft.getInstance().setScreen((Screen)new ConstructorAdminScreen());
    }

    public static void openHunterGui(int level, int xp, int maxXP, int animalsHunted, int perfectCuts, double unpaidMoney, int unpaidXp, double totalMoney, boolean onDuty, int boostPercent) {
        hunterLevel = level;
        hunterXP = xp;
        hunterMaxXP = maxXP;
        hunterAnimalsHunted = animalsHunted;
        hunterPerfectCuts = perfectCuts;
        hunterUnpaidMoney = unpaidMoney;
        hunterUnpaidXp = unpaidXp;
        hunterTotalMoney = totalMoney;
        hunterOnDuty = onDuty;
        hunterBoostPercent = boostPercent;
        if (Minecraft.getInstance().screen == null || !(Minecraft.getInstance().screen instanceof HunterScreen)) {
            Minecraft.getInstance().setScreen((Screen)new HunterScreen());
        }
    }

    public static void openHunterPayoutGui(double unpaidMoney, int unpaidXp, int animalsHunted, int boostPercent) {
        hunterUnpaidMoney = unpaidMoney;
        hunterUnpaidXp = unpaidXp;
        hunterAnimalsHunted = animalsHunted;
        hunterBoostPercent = boostPercent;
        Minecraft.getInstance().setScreen((Screen)new HunterPayoutScreen());
    }

    public static void openHunterAdminGui(List<HunterDatabase.HunterZoneData> zones, List<HunterDatabase.HunterDropData> drops, List<HunterDatabase.HunterLevelWeaponData> weapons, BlockPos wandPos1, BlockPos wandPos2) {
        adminHunterZones.clear();
        if (zones != null) {
            adminHunterZones.addAll(zones);
        }
        adminHunterDrops.clear();
        if (drops != null) {
            adminHunterDrops.addAll(drops);
        }
        adminHunterWeapons.clear();
        if (weapons != null) {
            adminHunterWeapons.addAll(weapons);
        }
        adminHunterWandPos1 = wandPos1;
        adminHunterWandPos2 = wandPos2;
        Minecraft.getInstance().setScreen((Screen)new HunterAdminScreen());
    }

    public static void openButcheringScreen(int entityId, String wildlifeTypeId, String animalName) {
        Minecraft.getInstance().setScreen((Screen)new ButcheringScreen(entityId, wildlifeTypeId, animalName));
    }

    public static boolean isLocalCraneDriver(BlockPos cranePos) {
        return CraneClientInputHandler.isLocalDriver(cranePos);
    }

    public static Player getLocalPlayerIfMatches(UUID uuid) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.player.getUUID().equals(uuid)) {
            return mc.player;
        }
        return null;
    }

    @SubscribeEvent
    public static void registerOverlays(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("farmer_notification", NotificationManager.OVERLAY);
        event.registerAboveAll("farmer_waypoint", WaypointRenderer.OVERLAY);
        event.registerAboveAll("courier_hud", CourierHUD.OVERLAY);
        event.registerAboveAll("tirist_hud", TiristHUD.OVERLAY);
        event.registerAboveAll("pizzachef_hud", PizzaChefHUD.OVERLAY);
        event.registerAboveAll("electrician_hud", ElectricianHUD.OVERLAY);
        event.registerAboveAll("gunoier_hud", GunoierHUD.OVERLAY);
        event.registerAboveAll("sudor_hud", SudorHUD.OVERLAY);
        event.registerAboveAll("bank_robbery_hud", BankRobberyHUD.OVERLAY);
    }

    static {
        insideLandState = false;
        inTeam = false;
        teamLeaderUuid = null;
        teamLeaderName = "";
        teamMemberUuids = new ArrayList<UUID>();
        teamMemberNames = new ArrayList<String>();
        teamClaimedLand = null;
        inviteIds = new ArrayList<UUID>();
        inviteNames = new ArrayList<String>();
        inviteableUuids = new ArrayList<UUID>();
        inviteableNames = new ArrayList<String>();
        availableLandsOccupants = new HashMap<String, String>();
        pizzaChefOvenCooking = false;
        pizzaChefOvenSetTemp = 150.0f;
        pizzaChefOvenSetTime = 10.0f;
        pizzaChefOvenStartTime = 0L;
        pizzaChefOvenCookingDone = false;
    }

    @Mod.EventBusSubscriber(modid="flowcitycore", value={Dist.CLIENT})
    public static class ForgeEvents {
        @SubscribeEvent
        public static void onClientLogout(ClientPlayerNetworkEvent.LoggingOut event) {
            adminCourierStations.clear();
            adminTiristDestinations.clear();
            adminFarmerLands.clear();
            adminConstructorZones.clear();
            adminConstructorLevels.clear();
            adminConstructorPos1 = null;
            adminConstructorPos2 = null;
            pizzaChefStations.clear();
            adminPizzaChefStations.clear();
            adminPizzaChefDestinations.clear();
            adminPizzaChefLevelConfigs.clear();
            adminPizzaChefPizzaPrices.clear();
            adminPizzaChefPizzaLevels.clear();
            adminPizzaChefIngredientPrices.clear();
            adminPizzaChefStarMultipliers.clear();
            adminCourierStations.clear();
            adminCourierChests.clear();
            adminCourierDestinations.clear();
            adminCourierLevelConfigs.clear();
            adminGunoierStations.clear();
            adminGunoierDestinations.clear();
            adminGunoierLevelConfigs.clear();
            adminElectricianStations.clear();
            adminElectricianDestinations.clear();
            adminElectricianLevelConfigs.clear();
            adminFarmerStations.clear();
            adminFarmerLands.clear();
            adminFarmerSafetyZones.clear();
            adminHunterZones.clear();
            adminHunterDrops.clear();
            adminHunterWeapons.clear();
            adminHunterWandPos1 = null;
            adminHunterWandPos2 = null;
            ConstructorUniformVisualState.clear();
            courierChests.clear();
            collectedChests.clear();
            courierActionTicksRemaining = -1;
            courierActionTotalTicks = -1;
            courierActionType = "";
            inviteIds.clear();
            inviteNames.clear();
            inviteableUuids.clear();
            inviteableNames.clear();
            teamMemberUuids.clear();
            teamMemberNames.clear();
            availableLandsOccupants.clear();
            claimedLandName = null;
            claimedLandWorld = null;
            courierOnDuty = false;
            courierMaxXP = 100;
            tiristOnDuty = false;
            pizzaChefOnDuty = false;
            electricianOnDuty = false;
            gunoierOnDuty = false;
            sudorOnDuty = false;
            padurarOnDuty = false;
            pescarOnDuty = false;
            minerOnDuty = false;
            hunterOnDuty = false;
            courierBoostPercent = 0;
            tiristBoostPercent = 0;
            farmerBoostPercent = 0;
            pizzaChefBoostPercent = 0;
            electricianBoostPercent = 0;
            gunoierBoostPercent = 0;
            sudorBoostPercent = 0;
            padurarBoostPercent = 0;
            minerBoostPercent = 0;
            pescarBoostPercent = 0;
            hunterBoostPercent = 0;
            inTeam = false;
            teamLeaderUuid = null;
            teamLeaderName = "";
            teamClaimedLand = null;
        }
    }
}
