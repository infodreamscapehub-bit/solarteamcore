package ro.solarstudios.flowcity.bridge.fjobs.act;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import org.bukkit.entity.Player;
import ro.solarstudios.flowcity.bridge.fjobs.FJobDef;

/** Mesaje catre ecranele generale ale joburilor (Terminal si Decontare), folosite de joburile de tip colectare. */
final class Term {
    private Term() {}

    static JsonObject row(String label, String value, String color) {
        JsonObject o = new JsonObject();
        o.addProperty("l", label);
        o.addProperty("v", value);
        if (color != null) o.addProperty("c", color);
        return o;
    }

    /** Decontare: banii strans, XP-ul turei, un contor si randuri de detaliu. */
    static void payout(FJobsApi api, Player p, FJobDef jd, String title, double money, long xp, String countLabel, long count, JsonArray rows) {
        JsonObject o = new JsonObject();
        o.addProperty("title", title);
        o.addProperty("money", money);
        o.addProperty("xp", xp);
        o.addProperty("countLabel", countLabel);
        o.addProperty("count", count);
        o.add("rows", rows);
        api.send(p, "job_payout", o);
    }

    /** Terminal: rang si XP, doua statistici, informatii si butoane suplimentare. */
    static void terminal(FJobsApi api, Player p, FJobDef jd, String title, double earned, String stat2Label, String stat2Value, JsonArray infos, JsonArray buttons) {
        JsonObject info = api.jobInfo(p);
        JsonObject o = new JsonObject();
        o.addProperty("title", title);
        o.addProperty("level", info.has("jobLevel") ? info.get("jobLevel").getAsInt() : 0);
        o.addProperty("xp", info.has("jobXp") ? info.get("jobXp").getAsLong() : 0);
        o.addProperty("xpNeed", info.has("jobXpNeed") ? info.get("jobXpNeed").getAsLong() : 100);
        o.addProperty("earned", earned);
        o.addProperty("stat2Label", stat2Label);
        o.addProperty("stat2Value", stat2Value);
        o.add("infos", infos);
        o.add("buttons", buttons);
        api.send(p, "job_terminal", o);
    }

    static JsonObject info(String head, String body) {
        JsonObject o = new JsonObject();
        o.addProperty("h", head);
        o.addProperty("b", body);
        return o;
    }

    static JsonObject button(String act, String label, boolean on) {
        JsonObject o = new JsonObject();
        o.addProperty("act", act);
        o.addProperty("label", label);
        o.addProperty("on", on);
        return o;
    }
}
