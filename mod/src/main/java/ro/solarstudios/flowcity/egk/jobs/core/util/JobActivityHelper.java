package ro.solarstudios.flowcity.egk.jobs.core.util;

import java.util.UUID;
import ro.solarstudios.flowcity.egk.jobs.miner.logic.MinerRouteManager;
import ro.solarstudios.flowcity.egk.jobs.padurar.logic.PadurarRouteManager;
import ro.solarstudios.flowcity.egk.jobs.pescar.logic.PescarRouteManager;
import ro.solarstudios.flowcity.egk.utility.driveschool.DriveSchoolExamEngine;

public final class JobActivityHelper {
    private JobActivityHelper() {
    }

    public static boolean isPlayerInActiveJob(UUID uuid) {
        if (uuid == null) {
            return false;
        }
        try {
            if (PadurarRouteManager.isOnDuty(uuid)) {
                return true;
            }
            if (MinerRouteManager.isOnDuty(uuid)) {
                return true;
            }
            if (PescarRouteManager.isOnDuty(uuid)) {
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
