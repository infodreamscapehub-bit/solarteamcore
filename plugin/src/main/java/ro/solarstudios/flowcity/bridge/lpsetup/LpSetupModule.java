package ro.solarstudios.flowcity.bridge.lpsetup;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import ro.solarstudios.flowcity.bridge.core.Commands;
import ro.solarstudios.flowcity.bridge.module.JsonModule;

/**
 * /lpsetup: aplica grupurile LuckPerms FlowCity (lp-setup.txt din jar, generat cu tools/gen_lp_setup.py).
 * /lpsetup reset confirm: sterge TOATE grupurile cunoscute (vechi + noi; "default" doar se goleste) si reface totul de la zero.
 * Atentie: stergerea unui grup scoate jucatorii din el; dupa reset re-adauga gradele (ex. /lp user &lt;nume&gt; parent set owner).
 * Un fisier plugins/FlowCityBridge/lp-setup.custom.txt, daca exista, inlocuieste setup-ul din jar.
 */
public final class LpSetupModule extends JsonModule {
    /** Grupurile din versiunile vechi ale setup-ului, ca resetul sa le curete si pe ele. */
    private static final String[] LEGACY = {"vip", "vipplus", "premium", "elite", "legend", "politist", "detectiv", "jandarm", "medic", "pompier", "mecanic",
        "taximetrist", "avocat", "procuror", "judecator", "jurnalist", "bodyguard", "curier", "sofer", "fermier", "miner", "pescar", "vanzator", "barman", "mafiot",
        "gangster", "trialhelper", "helper", "moderator", "admin", "headadmin", "manager", "coowner", "owner", "ofiter", "agentrutier", "comisar", "sefpolitie",
        "asociat", "soldat", "capo", "consigliere", "don", "paramedic", "doctor", "sefspital", "functionar", "viceprimar", "primar"};

    private boolean running;

    @Override
    public String id() {
        return "lpsetup";
    }

    @Override
    protected void onEnable() {
        Commands.register(plugin, "lpsetup", "flowcity.lpsetup", (s, c, l, a) -> {
            boolean reset = a.length >= 1 && "reset".equalsIgnoreCase(a[0]);
            if (reset && !(a.length >= 2 && "confirm".equalsIgnoreCase(a[1]))) {
                s.sendMessage("§cAcest reset STERGE toate grupurile LuckPerms FlowCity (jucatorii isi pierd gradele) si le reface.");
                s.sendMessage("§cDaca esti sigur: §f/lpsetup reset confirm");
                return true;
            }
            run(s, reset);
            return true;
        }, null);
    }

    private List<String> lines(String resource, File custom) throws Exception {
        List<String> out = new ArrayList<>();
        if (custom != null && custom.exists()) {
            for (String line : Files.readAllLines(custom.toPath(), StandardCharsets.UTF_8)) out.add(line);
            return out;
        }
        InputStream in = plugin.getResource(resource);
        if (in == null) throw new IllegalStateException("lipseste " + resource + " din jar");
        try (BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = r.readLine()) != null) out.add(line);
        }
        return out;
    }

    private void run(CommandSender s, boolean reset) {
        if (running) {
            s.sendMessage("§cRuleaza deja.");
            return;
        }
        if (Bukkit.getPluginManager().getPlugin("LuckPerms") == null) {
            s.sendMessage("§cLuckPerms nu e instalat.");
            return;
        }
        List<String> cmds = new ArrayList<>();
        try {
            if (reset) {
                Set<String> names = new LinkedHashSet<>();
                for (String g : LEGACY) names.add(g);
                for (String g : lines("lp-groups.txt", null)) if (!g.trim().isEmpty()) names.add(g.trim());
                names.remove("default");
                for (String g : names) cmds.add("lp group " + g + " delete");
                cmds.add("lp group default clear");
            }
            for (String line : lines("lp-setup.txt", new File(plugin.getDataFolder(), "lp-setup.custom.txt"))) {
                String t = line.trim();
                if (t.isEmpty() || t.startsWith("#")) continue;
                cmds.add(t.startsWith("/") ? t.substring(1) : t);
            }
        } catch (Exception e) {
            s.sendMessage("§cNu pot citi setup-ul: " + e.getMessage());
            return;
        }
        running = true;
        s.sendMessage("§9[LuckPerms] §fRulez " + cmds.size() + " comenzi" + (reset ? " (cu reset)" : "") + "...");
        final int[] i = {0};
        Bukkit.getScheduler().runTaskTimer(plugin, task -> {
            if (i[0] >= cmds.size()) {
                task.cancel();
                running = false;
                s.sendMessage("§aGata! Ruleaza §f/lp sync§a si pune-ti grupul: §f/lp user <nume> parent set owner");
                return;
            }
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmds.get(i[0]++));
        }, 20L, 4L);
    }
}
