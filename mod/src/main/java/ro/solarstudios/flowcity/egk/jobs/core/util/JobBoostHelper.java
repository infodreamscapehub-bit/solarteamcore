package ro.solarstudios.flowcity.egk.jobs.core.util;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import net.minecraft.server.level.ServerPlayer;
import ro.solarstudios.flowcity.maps.util.PermissionHelper;

public class JobBoostHelper {
    public static List<String> getJobAliases(String rawJobId) {
        if (rawJobId == null || rawJobId.trim().isEmpty()) {
            return Collections.emptyList();
        }
        String id = rawJobId.trim().toLowerCase(Locale.ROOT);
        LinkedHashSet<String> set = new LinkedHashSet<String>();
        set.add(id);
        if (id.equals("tirist") || id.equals("camion")) {
            set.add("tirist");
            set.add("camion");
        } else if (id.equals("courier") || id.equals("curier") || id.equals("livrator")) {
            set.add("courier");
            set.add("curier");
            set.add("livrator");
        } else if (id.equals("farmer") || id.equals("fermier")) {
            set.add("farmer");
            set.add("fermier");
        } else if (id.equals("pizzachef") || id.equals("pizzar") || id.equals("pizza")) {
            set.add("pizzachef");
            set.add("pizzar");
            set.add("pizza");
        } else if (id.equals("electrician") || id.equals("electric")) {
            set.add("electrician");
            set.add("electric");
        } else if (id.equals("gunoier") || id.equals("salubritate")) {
            set.add("gunoier");
            set.add("salubritate");
        } else if (id.equals("miner") || id.equals("mina")) {
            set.add("miner");
            set.add("mina");
        } else if (id.equals("padurar") || id.equals("lemnar")) {
            set.add("padurar");
            set.add("lemnar");
        } else if (id.equals("pescar") || id.equals("pescarie")) {
            set.add("pescar");
            set.add("pescarie");
        } else if (id.equals("sudor") || id.equals("sudura")) {
            set.add("sudor");
            set.add("sudura");
        } else if (id.equals("vanator") || id.equals("hunter") || id.equals("vanatoare")) {
            set.add("vanator");
            set.add("hunter");
            set.add("vanatoare");
        }
        return new ArrayList<String>(set);
    }

    public static int getBoostPercent(ServerPlayer player, String jobId) {
        if (player == null) {
            return 0;
        }
        List<String> aliases = JobBoostHelper.getJobAliases(jobId);
        for (int pct = 100; pct >= 1; --pct) {
            for (String alias : aliases) {
                if (!PermissionHelper.hasStrictPermission(player, "jobboost." + pct + "." + alias)) continue;
                return pct;
            }
            if (!PermissionHelper.hasStrictPermission(player, "jobboost." + pct + ".all") && !PermissionHelper.hasStrictPermission(player, "jobboost." + pct + ".*")) continue;
            return pct;
        }
        return 0;
    }

    public static double applyBoost(ServerPlayer player, String jobId, double baseAmount) {
        if (baseAmount <= 0.0 || player == null) {
            return baseAmount;
        }
        int boostPct = JobBoostHelper.getBoostPercent(player, jobId);
        if (boostPct <= 0) {
            return baseAmount;
        }
        return baseAmount * (1.0 + (double)boostPct / 100.0);
    }

    public static double calculateBoostAmount(double baseAmount, int boostPct) {
        if (baseAmount <= 0.0 || boostPct <= 0) {
            return 0.0;
        }
        return baseAmount * (double)boostPct / 100.0;
    }
}
