package ro.solarstudios.flowcity.bridge.fjobs;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import ro.solarstudios.flowcity.bridge.FlowCityBridge;

/**
 * Expansiune PlaceholderAPI: %flowcity_job% (numele jobului), %flowcity_job_id%, %flowcity_job_level%, %flowcity_job_xp%, %flowcity_level% (profil),
 * %flowcity_rank%, %flowcity_shifts%, %flowcity_earned% (total castigat), %flowcity_onshift% (da/nu). Valorile vin din acelasi profil ca Job Center.
 */
final class JobPlaceholders extends PlaceholderExpansion {
    private final FlowCityBridge plugin;
    private final FJobsModule jobs;

    JobPlaceholders(FlowCityBridge plugin, FJobsModule jobs) {
        this.plugin = plugin;
        this.jobs = jobs;
    }

    @Override
    public String getIdentifier() {
        return "flowcity";
    }

    @Override
    public String getAuthor() {
        return "FlowCity";
    }

    @Override
    public String getVersion() {
        return plugin.getDescription().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    private static String str(JsonObject o, String k, String def) {
        JsonElement e = o.get(k);
        return e == null || e.isJsonNull() ? def : e.getAsString();
    }

    @Override
    public String onRequest(OfflinePlayer op, String params) {
        if (!(op instanceof Player) || !((Player) op).isOnline()) return "";
        JsonObject o = jobs.jobInfo((Player) op);
        switch (params.toLowerCase(java.util.Locale.ROOT)) {
            case "job":
                return str(o, "jobName", str(o, "job", "fara job"));
            case "job_id":
                return str(o, "job", "");
            case "job_level":
                return str(o, "jobLevel", "0");
            case "job_xp":
                return str(o, "jobXp", "0");
            case "level":
                return str(o, "level", "0");
            case "rank":
                return str(o, "rank", "");
            case "shifts":
                return str(o, "shifts", "0");
            case "earned":
                return str(o, "totalEarned", "0");
            case "onshift":
                return o.has("inShift") && o.get("inShift").getAsBoolean() ? "da" : "nu";
            default:
                return null;
        }
    }
}
