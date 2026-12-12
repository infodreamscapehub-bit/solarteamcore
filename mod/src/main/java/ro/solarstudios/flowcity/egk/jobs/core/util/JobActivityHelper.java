package ro.solarstudios.flowcity.egk.jobs.core.util;

import java.util.UUID;
import ro.solarstudios.flowcity.egk.jobs.coca.MafiaDeliveryManager;
import ro.solarstudios.flowcity.egk.jobs.courier.logic.CourierRouteManager;
import ro.solarstudios.flowcity.egk.jobs.electrician.logic.ElectricianRouteManager;
import ro.solarstudios.flowcity.egk.jobs.gunoier.logic.GunoierRouteManager;
import ro.solarstudios.flowcity.egk.jobs.miner.logic.MinerRouteManager;
import ro.solarstudios.flowcity.egk.jobs.padurar.logic.PadurarRouteManager;
import ro.solarstudios.flowcity.egk.jobs.pescar.logic.PescarRouteManager;
import ro.solarstudios.flowcity.egk.jobs.pizzachef.logic.PizzaChefRouteManager;
import ro.solarstudios.flowcity.egk.jobs.sudor.logic.SudorRouteManager;
import ro.solarstudios.flowcity.egk.jobs.tirist.logic.TiristRouteManager;
import ro.solarstudios.flowcity.egk.utility.driveschool.DriveSchoolExamEngine;

public final class JobActivityHelper {
    private JobActivityHelper() {
    }

    public static boolean isPlayerInActiveJob(UUID uuid) {
        if (uuid == null) {
            return false;
        }
        try {
            if (CourierRouteManager.isOnDuty(uuid)) {
                return true;
            }
            if (TiristRouteManager.isOnDuty(uuid)) {
                return true;
            }
            if (PizzaChefRouteManager.isOnDuty(uuid)) {
                return true;
            }
            if (ElectricianRouteManager.isOnDuty(uuid)) {
                return true;
            }
            if (GunoierRouteManager.isOnDuty(uuid)) {
                return true;
            }
            if (SudorRouteManager.isOnDuty(uuid)) {
                return true;
            }
            if (PadurarRouteManager.isOnDuty(uuid)) {
                return true;
            }
            if (MinerRouteManager.isOnDuty(uuid)) {
                return true;
            }
            if (PescarRouteManager.isOnDuty(uuid)) {
                return true;
            }
            if (MafiaDeliveryManager.ACTIVE_DELIVERIES.containsKey(uuid)) {
                return true;
            }
            if (DriveSchoolExamEngine.getSessions().containsKey(uuid)) {
                return true;
            }
        }
        catch (Exception exception) {
            // empty catch block
        }
        return false;
    }
}
