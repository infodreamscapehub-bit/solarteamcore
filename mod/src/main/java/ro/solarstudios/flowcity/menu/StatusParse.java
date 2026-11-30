package ro.solarstudios.flowcity.menu;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Logica pura (fara Minecraft) pentru raspunsul de status al serverului: jucatori, ping, versiune. */
public final class StatusParse {
    private StatusParse() {}

    public enum State { UNKNOWN, ONLINE, OFFLINE }

    public enum Quality { NONE, GOOD, OK, BAD }

    private static final Pattern COUNT = Pattern.compile("(\\d+)\\s*/\\s*(\\d+)");
    private static final Pattern FORMAT = Pattern.compile("§.");

    /** Scoate codurile de culoare/format Minecraft (§a, §l ...). */
    public static String strip(String s) {
        return s == null ? "" : FORMAT.matcher(s).replaceAll("").trim();
    }

    /** "12/100" (cu sau fara coduri de culoare) -> {12, 100}; null daca nu exista. */
    public static int[] players(String status) {
        Matcher m = COUNT.matcher(strip(status));
        if (!m.find()) return null;
        try {
            int p = Integer.parseInt(m.group(1));
            int max = Integer.parseInt(m.group(2));
            if (max <= 0 || p < 0) return null;
            return new int[] {p, max};
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public static Quality quality(long pingMs) {
        if (pingMs < 0) return Quality.NONE;
        if (pingMs < 80) return Quality.GOOD;
        if (pingMs < 160) return Quality.OK;
        return Quality.BAD;
    }

    public static State state(boolean known, boolean online) {
        if (!known) return State.UNKNOWN;
        return online ? State.ONLINE : State.OFFLINE;
    }

    /** Protocolul raportat de server difera de cel al clientului (server necunoscut/0 = nu putem spune). */
    public static boolean protocolMismatch(int serverProtocol, int clientProtocol) {
        return serverProtocol > 0 && clientProtocol > 0 && serverProtocol != clientProtocol;
    }

    /** Text scurt de versiune pentru afisare (fara coduri, limitat ca lungime). */
    public static String version(String raw, int maxLen) {
        String s = strip(raw).replace('\n', ' ');
        if (s.length() > maxLen) s = s.substring(0, Math.max(1, maxLen - 1)) + "…";
        return s;
    }

    /** Prima linie utila din MOTD (fara coduri de culoare). */
    public static String motdLine(String raw) {
        for (String l : strip(raw).split("\n")) {
            if (!l.trim().isEmpty()) return l.trim();
        }
        return "";
    }
}
