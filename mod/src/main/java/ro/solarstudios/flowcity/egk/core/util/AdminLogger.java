package ro.solarstudios.flowcity.egk.core.util;

import ro.solarstudios.flowcity.egk.utility.EUtility;

/** In EGK scria in panoul eAdmin; aici doar in logul serverului. */
public final class AdminLogger {
    private AdminLogger() {}

    public static void logCrateRoll(String uuid, String action, String crate, String item, String rarity, String details) {
        EUtility.LOGGER.info("[Cutii] {} {} {} {} {} - {}", uuid, action, crate, item, rarity, details);
    }

    public static void logTuningUpgrade(String plate, String part, String value, double cost) {
        EUtility.LOGGER.info("[Mecanic] {} {} -> {} ({} lei)", plate, part, value, cost);
    }
}
