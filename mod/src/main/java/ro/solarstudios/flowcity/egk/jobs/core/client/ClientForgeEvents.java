package ro.solarstudios.flowcity.egk.jobs.core.client;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import ro.solarstudios.flowcity.egk.jobs.EJobs;
import ro.solarstudios.flowcity.egk.jobs.constructor.client.ConstructorUniformVisualState;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;
import ro.solarstudios.flowcity.egk.jobs.core.client.NotificationManager;
import ro.solarstudios.flowcity.egk.jobs.core.registries.ElectricityRegistry;
import ro.solarstudios.flowcity.egk.jobs.core.registries.ModItems;
import ro.solarstudios.flowcity.egk.jobs.electrician.client.gui.ElectricianTaskScreen;
import ro.solarstudios.flowcity.egk.jobs.sudor.client.gui.SudorTaskScreen;

@Mod.EventBusSubscriber(modid="flowcitycore", bus=Mod.EventBusSubscriber.Bus.FORGE, value={Dist.CLIENT})
public class ClientForgeEvents {
    @SubscribeEvent
    public static void onClientLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        EJobs.LOGGER.info("eJobs: Client logged out. Resetting client states...");
        ClientForgeEvents.resetClientStates();
    }

    @SubscribeEvent
    public static void onClientLogin(ClientPlayerNetworkEvent.LoggingIn event) {
        EJobs.LOGGER.info("eJobs: Client logged in. Resetting client states...");
        ClientForgeEvents.resetClientStates();
    }

    public static void resetClientStates() {
        ConstructorUniformVisualState.clear();
        ClientAccess.farmerLevel = 1;
        ClientAccess.farmerXP = 0;
        ClientAccess.unpaidPlanted = 0;
        ClientAccess.unpaidFertilized = 0;
        ClientAccess.unpaidHarvested = 0;
        ClientAccess.unpaidMoney = 0.0;
        ClientAccess.unpaidXp = 0;
        ClientAccess.hasTractor = false;
        ClientAccess.hasSeederPlant = false;
        ClientAccess.hasSeederHarvest = false;
        ClientAccess.hasFertilizer = false;
        ClientAccess.claimedLandName = null;
        ClientAccess.claimedLandWorld = null;
        ClientAccess.claimedLandX1 = 0;
        ClientAccess.claimedLandY1 = 0;
        ClientAccess.claimedLandZ1 = 0;
        ClientAccess.claimedLandX2 = 0;
        ClientAccess.claimedLandY2 = 0;
        ClientAccess.claimedLandZ2 = 0;
        ClientAccess.insideLandState = false;
        ClientAccess.inTeam = false;
        ClientAccess.teamLeaderUuid = null;
        ClientAccess.teamLeaderName = "";
        ClientAccess.teamMemberUuids.clear();
        ClientAccess.teamMemberNames.clear();
        ClientAccess.teamClaimedLand = null;
        ClientAccess.inviteIds.clear();
        ClientAccess.inviteNames.clear();
        ClientAccess.inviteableUuids.clear();
        ClientAccess.inviteableNames.clear();
        ClientAccess.availableLandsOccupants.clear();
        ClientAccess.courierLevel = 1;
        ClientAccess.courierXP = 0;
        ClientAccess.courierDelivered = 0;
        ClientAccess.courierUnpaidMoney = 0.0;
        ClientAccess.courierUnpaidXp = 0;
        ClientAccess.courierOnDuty = false;
        ClientAccess.courierDestName = "";
        ClientAccess.courierDestX = 0.0;
        ClientAccess.courierDestY = 0.0;
        ClientAccess.courierDestZ = 0.0;
        ClientAccess.courierDestRadius = 0.0;
        ClientAccess.courierLoadedPackages = 0;
        ClientAccess.courierMaxPackages = 3;
        ClientAccess.courierPackagesRemainingAtDest = 0;
        ClientAccess.electricianLevel = 1;
        ClientAccess.electricianXP = 0;
        ClientAccess.electricianDelivered = 0;
        ClientAccess.electricianUnpaidMoney = 0.0;
        ClientAccess.electricianUnpaidXp = 0;
        ClientAccess.electricianTotalMoney = 0.0;
        ClientAccess.electricianUnpaidDelivered = 0;
        ClientAccess.electricianOnDuty = false;
        ClientAccess.electricianHasVehicle = false;
        ClientAccess.electricianDestName = "";
        ClientAccess.electricianDestX = 0.0;
        ClientAccess.electricianDestY = 0.0;
        ClientAccess.electricianDestZ = 0.0;
        ClientAccess.electricianDestRadius = 0.0;
        ClientAccess.electricianDeliveredCount = 0;
        ClientAccess.electricianTotalTasks = 0;
        ClientAccess.electricianActiveMinigame = "";
        ClientAccess.electricianActiveTaskCompleted = false;
        ClientAccess.electricianActiveTaskIndex = -1;
        ClientAccess.gunoierLevel = 1;
        ClientAccess.gunoierXP = 0;
        ClientAccess.gunoierMaxXP = 100;
        ClientAccess.gunoierDelivered = 0;
        ClientAccess.gunoierUnpaidMoney = 0.0;
        ClientAccess.gunoierUnpaidXp = 0;
        ClientAccess.gunoierTotalMoney = 0.0;
        ClientAccess.gunoierUnpaidDelivered = 0;
        ClientAccess.gunoierOnDuty = false;
        ClientAccess.gunoierHasVehicle = false;
        ClientAccess.gunoierDestName = "";
        ClientAccess.gunoierDestX = 0.0;
        ClientAccess.gunoierDestY = 0.0;
        ClientAccess.gunoierDestZ = 0.0;
        ClientAccess.gunoierDestRadius = 0.0;
        ClientAccess.gunoierIsLoaded = false;
        ClientAccess.gunoierLoadedBags = 0;
        ClientAccess.gunoierMaxBags = 5;
        ClientAccess.gunoierActiveSeconds = 0L;
        ClientAccess.gunoierLastTimeTick = 0L;
        ClientAccess.tiristLevel = 1;
        ClientAccess.tiristXP = 0;
        ClientAccess.tiristDelivered = 0;
        ClientAccess.tiristUnpaidMoney = 0.0;
        ClientAccess.tiristUnpaidXp = 0;
        ClientAccess.tiristTotalMoney = 0.0;
        ClientAccess.tiristUnpaidDelivered = 0;
        ClientAccess.tiristOnDuty = false;
        ClientAccess.tiristHasTruck = false;
        ClientAccess.tiristDestName = "";
        ClientAccess.tiristDestX = 0.0;
        ClientAccess.tiristDestY = 0.0;
        ClientAccess.tiristDestZ = 0.0;
        ClientAccess.tiristDestRadius = 0.0;
        ClientAccess.tiristIsLoaded = false;
        ClientAccess.tiristCargoCount = 0;
        ClientAccess.pizzaChefLevel = 1;
        ClientAccess.pizzaChefXP = 0;
        ClientAccess.pizzaChefDelivered = 0;
        ClientAccess.pizzaChefUnpaidMoney = 0.0;
        ClientAccess.pizzaChefUnpaidXp = 0;
        ClientAccess.pizzaChefTotalMoney = 0.0;
        ClientAccess.pizzaChefUnpaidDelivered = 0;
        ClientAccess.pizzaChefOnDuty = false;
        ClientAccess.pizzaChefHasVehicle = false;
        ClientAccess.pizzaChefDestName = "";
        ClientAccess.pizzaChefDestX = 0.0;
        ClientAccess.pizzaChefDestY = 0.0;
        ClientAccess.pizzaChefDestZ = 0.0;
        ClientAccess.pizzaChefDestRadius = 0.0;
        ClientAccess.pizzaChefIsLoaded = false;
        ClientAccess.pizzaChefDeliveredCount = 0;
        ClientAccess.pizzaChefActivePizzaName = "";
        ClientAccess.pizzaChefMakingStage = 0;
        ClientAccess.pizzaChefQuality = 5;
        ClientAccess.pizzaChefTemp = 100;
        ClientAccess.pizzaChefOvenFuel = 100;
        ClientAccess.pizzaChefPizzaSize = 90;
        ClientAccess.pizzaChefBakedState = "raw";
        ClientAccess.pizzaChefStockDough = 10;
        ClientAccess.pizzaChefStockSauce = 10;
        ClientAccess.pizzaChefStockCheese = 10;
        ClientAccess.pizzaChefStockToppings = 10;
        ClientAccess.sudorLevel = 1;
        ClientAccess.sudorXP = 0;
        ClientAccess.sudorDelivered = 0;
        ClientAccess.sudorUnpaidMoney = 0.0;
        ClientAccess.sudorUnpaidXp = 0;
        ClientAccess.sudorTotalMoney = 0.0;
        ClientAccess.sudorUnpaidDelivered = 0;
        ClientAccess.sudorOnDuty = false;
        ClientAccess.sudorHasVehicle = false;
        ClientAccess.sudorDestName = "";
        ClientAccess.sudorDestX = 0.0;
        ClientAccess.sudorDestY = 0.0;
        ClientAccess.sudorDestZ = 0.0;
        ClientAccess.sudorDestRadius = 0.0;
        ClientAccess.sudorDeliveredCount = 0;
        ClientAccess.sudorTotalTasks = 0;
        ClientAccess.sudorActiveContractType = -1;
        ClientAccess.sudorActiveTaskCompleted = false;
        ClientAccess.sudorActiveTaskIndex = -1;
        ClientAccess.sudorCompletedBitmask = 0;
        ClientAccess.padurarLevel = 1;
        ClientAccess.padurarXP = 0;
        ClientAccess.padurarUnpaidLogs = 0;
        ClientAccess.padurarUnpaidMoney = 0.0;
        ClientAccess.padurarUnpaidXp = 0;
        ClientAccess.padurarTotalMoney = 0.0;
        ClientAccess.padurarOnDuty = false;
        ClientAccess.minerLevel = 1;
        ClientAccess.minerXP = 0;
        ClientAccess.minerUnpaidOres = 0;
        ClientAccess.minerUnpaidLogs = 0;
        ClientAccess.minerUnpaidMoney = 0.0;
        ClientAccess.minerUnpaidXp = 0;
        ClientAccess.minerTotalMoney = 0.0;
        ClientAccess.minerOnDuty = false;
        ClientAccess.pescarLevel = 1;
        ClientAccess.pescarXP = 0;
        ClientAccess.pescarUnpaidFish = 0;
        ClientAccess.pescarUnpaidMoney = 0.0;
        ClientAccess.pescarUnpaidXp = 0;
        ClientAccess.pescarTotalMoney = 0.0;
        ClientAccess.pescarOnDuty = false;
        ClientAccess.adminPadurarZones.clear();
        ClientAccess.adminPadurarStations.clear();
        ClientAccess.adminPadurarAllowedWood.clear();
        ClientAccess.adminPadurarLevelConfigs.clear();
        ClientAccess.adminMinerZones.clear();
        ClientAccess.adminMinerStations.clear();
        ClientAccess.adminMinerAllowedOres.clear();
        ClientAccess.adminMinerAllowedWood.clear();
        ClientAccess.adminMinerLevelConfigs.clear();
        ClientAccess.pizzaChefStations.clear();
        ClientAccess.adminPizzaChefStations.clear();
        ClientAccess.adminPizzaChefDestinations.clear();
        ClientAccess.adminPizzaChefLevelConfigs.clear();
        ClientAccess.adminPizzaChefPizzaPrices.clear();
        ClientAccess.adminPizzaChefPizzaLevels.clear();
        ClientAccess.adminPizzaChefIngredientPrices.clear();
        ClientAccess.adminPizzaChefStarMultipliers.clear();
        ClientAccess.adminCourierStations.clear();
        ClientAccess.adminCourierChests.clear();
        ClientAccess.adminCourierDestinations.clear();
        ClientAccess.adminCourierLevelConfigs.clear();
        ClientAccess.adminFarmerStations.clear();
        ClientAccess.adminFarmerLands.clear();
        ClientAccess.adminFarmerSafetyZones.clear();
        ClientAccess.courierChests.clear();
        ClientAccess.collectedChests.clear();
        ClientAccess.courierActionTicksRemaining = -1;
        ClientAccess.courierActionTotalTicks = -1;
        ClientAccess.courierActionType = "";
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            NotificationManager.tick();
            if (ClientAccess.gunoierOnDuty) {
                long diff;
                long now = Util.getMillis();
                if (ClientAccess.gunoierLastTimeTick == 0L) {
                    ClientAccess.gunoierLastTimeTick = now;
                }
                if ((diff = now - ClientAccess.gunoierLastTimeTick) >= 1000L) {
                    ClientAccess.gunoierActiveSeconds += diff / 1000L;
                    ClientAccess.gunoierLastTimeTick = now - diff % 1000L;
                }
            } else {
                ClientAccess.gunoierActiveSeconds = 0L;
                ClientAccess.gunoierLastTimeTick = 0L;
            }
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null && !mc.hasSingleplayerServer() && !mc.player.hasPermissions(2) && mc.getEntityRenderDispatcher().shouldRenderHitBoxes()) {
                mc.getEntityRenderDispatcher().setRenderHitBoxes(false);
            }
        }
    }

    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (event.getHand() != InteractionHand.MAIN_HAND) {
            return;
        }
        Player player = event.getEntity();
        ItemStack held = player.getMainHandItem();
        if (held.is((Item)ElectricityRegistry.WEATHER_TABLET.get())) {
            if (ClientAccess.electricianOnDuty) {
                Minecraft.getInstance().setScreen((Screen)new ElectricianTaskScreen());
            }
        } else if (held.is((Item)ModItems.WELDER_TABLET.get()) && ClientAccess.sudorOnDuty) {
            Minecraft.getInstance().setScreen((Screen)new SudorTaskScreen());
        }
    }
}
