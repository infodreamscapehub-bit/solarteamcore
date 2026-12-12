package ro.solarstudios.flowcity.egk.utility.driveschool;

import java.util.Collections;
import java.util.Map;
import java.util.UUID;

/** Examenul auto EGK nu e adus inca: nicio sesiune activa. */
public final class DriveSchoolExamEngine {
    private DriveSchoolExamEngine() {}

    public static Map<UUID, Object> getSessions() {
        return Collections.emptyMap();
    }
}
