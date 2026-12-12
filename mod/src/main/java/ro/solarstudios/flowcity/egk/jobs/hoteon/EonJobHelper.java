package ro.solarstudios.flowcity.egk.jobs.hoteon;

public class EonJobHelper {
    public static boolean isHoteonJob(String activeJob) {
        if (activeJob == null) {
            return false;
        }
        String id = activeJob.trim().toLowerCase();
        return id.equals("hoteon") || id.equals("furt_eoliene") || id.equals("eon") || id.equals("hot_eon");
    }
}
