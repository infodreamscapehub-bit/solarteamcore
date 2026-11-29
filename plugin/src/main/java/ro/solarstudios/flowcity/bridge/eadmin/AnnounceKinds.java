package ro.solarstudios.flowcity.bridge.eadmin;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import ro.solarstudios.flowcity.bridge.eadmin.AnnounceRules.Cat;
import ro.solarstudios.flowcity.bridge.eadmin.AnnounceRules.Prio;

/**
 * Tipurile de anunturi (14) peste categorii/prioritati: fiecare tip are sectiunea lui in FAdmin, valorile implicite, regulile de
 * validare ale datelor de transmisiune (URL https pe domeniile platformei, thumbnail https) si cheia de deduplicare a anunturilor
 * LIVE. Clasa e pura (fara Bukkit) ca sa poata fi testata fara server.
 */
public final class AnnounceKinds {
    private AnnounceKinds() {}

    /** Sectiunile din FAdmin (in ordinea din meniu). */
    public enum Section {
        LIVE("Live Stream"),
        NEWS("Știri oficiale"),
        EVENTS("Evenimente"),
        UPDATES("Update-uri"),
        MAINTENANCE("Mentenanță"),
        EMERGENCY("Urgențe"),
        SOCIAL("Social Media");

        public final String label;

        Section(String label) {
            this.label = label;
        }
    }

    /** Platformele de transmisiune cu domeniile pe care e permis linkul. */
    public enum Platform {
        YOUTUBE("YouTube", "youtube.com", "youtu.be"),
        TIKTOK("TikTok", "tiktok.com"),
        TWITCH("Twitch", "twitch.tv"),
        KICK("Kick", "kick.com");

        public final String label;
        public final String[] domains;

        Platform(String label, String... domains) {
            this.label = label;
            this.domains = domains;
        }

        public static Platform parse(String s) {
            if (s == null) return null;
            try {
                return valueOf(s.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException e) {
                return null;
            }
        }
    }

    /**
     * Cele 14 tipuri. {@code catFree}: la tipurile oficiale (stiri, evenimente) staff-ul poate alege si categoria (ex. Poliție),
     * la restul categoria e fixa.
     */
    public enum Kind {
        YOUTUBE_LIVE("YouTube LIVE", Section.LIVE, Cat.GENERAL, Prio.IMPORTANT, 20, Platform.YOUTUBE, false),
        TIKTOK_LIVE("TikTok LIVE", Section.LIVE, Cat.GENERAL, Prio.IMPORTANT, 20, Platform.TIKTOK, false),
        TWITCH_LIVE("Twitch LIVE", Section.LIVE, Cat.GENERAL, Prio.IMPORTANT, 20, Platform.TWITCH, false),
        KICK_LIVE("Kick LIVE", Section.LIVE, Cat.GENERAL, Prio.IMPORTANT, 20, Platform.KICK, false),
        FOUNDER("Anunț Founder", Section.NEWS, Cat.GENERAL, Prio.IMPORTANT, 12, null, false),
        COMMUNITY("Anunț comunitate", Section.NEWS, Cat.GENERAL, Prio.INFO, 10, null, true),
        IMPORTANT_NEWS("Știre importantă", Section.NEWS, Cat.GENERAL, Prio.IMPORTANT, 12, null, true),
        UPCOMING_EVENT("Eveniment în curând", Section.EVENTS, Cat.EVENT, Prio.INFO, 12, null, true),
        EVENT_STARTING("Eveniment începe acum", Section.EVENTS, Cat.EVENT, Prio.IMPORTANT, 14, null, true),
        EVENT_RESULTS("Rezultate eveniment", Section.EVENTS, Cat.EVENT, Prio.INFO, 14, null, true),
        SERVER_UPDATE("Update server", Section.UPDATES, Cat.GENERAL, Prio.INFO, 12, null, false),
        MAINTENANCE("Mentenanță", Section.MAINTENANCE, Cat.GENERAL, Prio.IMPORTANT, 16, null, false),
        EMERGENCY("Alertă de urgență", Section.EMERGENCY, Cat.EMERGENCY, Prio.URGENT, 20, null, false),
        SOCIAL_MEDIA("Social Media", Section.SOCIAL, Cat.GENERAL, Prio.INFO, 14, null, false);

        public final String label;
        public final Section section;
        public final Cat cat;
        public final Prio prio;
        public final int secs;
        /** Doar tipurile LIVE au platforma. */
        public final Platform platform;
        public final boolean catFree;

        Kind(String label, Section section, Cat cat, Prio prio, int secs, Platform platform, boolean catFree) {
            this.label = label;
            this.section = section;
            this.cat = cat;
            this.prio = prio;
            this.secs = secs;
            this.platform = platform;
            this.catFree = catFree;
        }

        public boolean isLive() {
            return platform != null;
        }

        /** Tipurile cu legatura externa (LIVE si Social Media). */
        public boolean hasLink() {
            return platform != null || this == SOCIAL_MEDIA;
        }

        public static Kind parse(String s) {
            if (s == null || s.trim().isEmpty()) return null;
            try {
                return valueOf(s.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException e) {
                return null;
            }
        }

        /** Mesajul implicit cand staff-ul nu scrie altul (doar la LIVE). */
        public String defaultText(String creator) {
            if (!isLive()) return "";
            return "Intră pe transmisiunea lui " + (creator == null || creator.isEmpty() ? "FlowCity" : creator) + " și urmărește aventura FlowCity!";
        }
    }

    /** Datele de transmisiune/link ale unui anunt. */
    public static final class Live {
        public String creator = "";
        public String desc = "";
        public String game = "";
        public String url = "";
        public String thumb = "";
        /** Id-ul transmisiunii (la detectarea automata), folosit la deduplicare. */
        public String streamId = "";
        /** Staff-ul (sau API-ul oficial) a confirmat ca transmisiunea ruleaza acum. Fara asta nu scriem LIVE. */
        public boolean confirmed;
        public boolean toMc = true;
        public boolean toDiscord;
        public boolean auto;
    }

    public static final int URL_MAX = 300;
    public static final int CREATOR_MAX = 40;
    public static final int DESC_MAX = 200;
    public static final int GAME_MAX = 40;

    /** Domeniile implicite pentru linkul din Social Media (se pot schimba in announcements.yml). */
    public static final List<String> DEFAULT_SOCIAL = Collections.unmodifiableList(java.util.Arrays.asList(
        "youtube.com", "youtu.be", "tiktok.com", "instagram.com", "facebook.com", "fb.com", "x.com", "twitter.com", "twitch.tv", "kick.com", "discord.gg", "discord.com"));

    /**
     * Valideaza un URL: doar https, fara user:parola, port implicit, host pe lista de domenii (sau subdomeniu). null = valid.
     * Daca domains e gol, orice host https e acceptat (thumbnail-urile).
     */
    public static String checkUrl(String url, List<String> domains, String what) {
        if (url == null || url.isEmpty()) return what + " lipsește.";
        if (url.length() > URL_MAX) return what + " e prea lung (max " + URL_MAX + ").";
        for (int i = 0; i < url.length(); i++) {
            char c = url.charAt(i);
            if (c <= ' ' || c == 127 || c == '§' || c == '\\') return what + " conține caractere nepermise.";
        }
        URI u;
        try {
            u = new URI(url);
        } catch (URISyntaxException e) {
            return what + " nu e un link valid.";
        }
        if (!"https".equalsIgnoreCase(u.getScheme())) return what + " trebuie să înceapă cu https://.";
        String host = u.getHost();
        if (host == null || host.isEmpty()) return what + " nu are domeniu.";
        if (u.getUserInfo() != null) return what + " nu poate conține utilizator/parolă.";
        if (u.getPort() != -1 && u.getPort() != 443) return what + " folosește un port nepermis.";
        host = host.toLowerCase(Locale.ROOT);
        if (host.matches("[0-9.]+") || host.indexOf(':') >= 0 || host.equals("localhost") || host.endsWith(".local") || host.endsWith(".internal")) {
            return what + " trebuie să folosească un domeniu public, nu o adresă IP.";
        }
        if (domains != null && !domains.isEmpty() && !hostMatches(host, domains)) {
            return what + " trebuie să fie pe: " + String.join(", ", domains) + ".";
        }
        return null;
    }

    public static boolean hostMatches(String host, List<String> domains) {
        String h = host.toLowerCase(Locale.ROOT);
        for (String d : domains) {
            String dd = d.toLowerCase(Locale.ROOT);
            if (h.equals(dd) || h.endsWith("." + dd)) return true;
        }
        return false;
    }

    /** Elimina caracterele de control si codurile de culoare dintr-un camp scurt (creator, joc, descriere). */
    public static String clean(String s, int max) {
        return AnnounceRules.sanitize(s, max).replace('\n', ' ');
    }

    /** null = valid; altfel mesajul de eroare pentru staff. {@code social} = domeniile permise la Social Media. */
    public static String validate(Kind k, Live l, List<String> social) {
        if (k == null) return null;
        if (k.isLive()) {
            if (l.creator.isEmpty()) return "Numele creatorului e obligatoriu.";
            if (l.creator.length() > CREATOR_MAX) return "Numele creatorului e prea lung (max " + CREATOR_MAX + ").";
            String e = checkUrl(l.url, java.util.Arrays.asList(k.platform.domains), "Linkul transmisiunii");
            if (e != null) return e;
        } else if (k == Kind.SOCIAL_MEDIA) {
            if (!l.url.isEmpty()) {
                String e = checkUrl(l.url, social, "Linkul postării");
                if (e != null) return e;
            }
        } else if (!l.url.isEmpty()) {
            return "Acest tip de anunț nu are link.";
        }
        if (!l.thumb.isEmpty()) {
            String e = checkUrl(l.thumb, null, "Thumbnail-ul");
            if (e != null) return e;
        }
        if (l.desc.length() > DESC_MAX) return "Descrierea e prea lungă (max " + DESC_MAX + ").";
        if (l.game.length() > GAME_MAX) return "Categoria transmisiei e prea lungă (max " + GAME_MAX + ").";
        if (!l.toMc && !l.toDiscord) return "Alege cel puțin o destinație (Minecraft sau Discord).";
        return null;
    }

    /**
     * Cheia de deduplicare a unui anunt LIVE: platforma + id-ul transmisiunii (daca il stim) sau linkul normalizat (fara query/fragment,
     * cu exceptia v= la YouTube). Doua anunturi cu aceeasi cheie nu se afiseaza simultan.
     */
    public static String dedupKey(Kind k, Live l) {
        String p = k == null ? "" : k.name();
        if (!l.streamId.isEmpty()) return p + ":id:" + l.streamId.toLowerCase(Locale.ROOT);
        String norm = normUrl(l.url);
        if (!norm.isEmpty()) return p + ":url:" + norm;
        return p + ":creator:" + l.creator.toLowerCase(Locale.ROOT);
    }

    static String normUrl(String url) {
        if (url == null || url.isEmpty()) return "";
        try {
            URI u = new URI(url);
            String host = u.getHost() == null ? "" : u.getHost().toLowerCase(Locale.ROOT);
            if (host.startsWith("www.") || host.startsWith("m.")) host = host.substring(host.indexOf('.') + 1);
            String path = u.getPath() == null ? "" : u.getPath().toLowerCase(Locale.ROOT);
            while (path.endsWith("/") && path.length() > 1) path = path.substring(0, path.length() - 1);
            String q = u.getQuery();
            if (q != null && host.equals("youtube.com")) {
                for (String part : q.split("&")) if (part.startsWith("v=")) return host + path + "?" + part;
            }
            return host + path;
        } catch (URISyntaxException e) {
            return url.toLowerCase(Locale.ROOT);
        }
    }

    /** Memorie de deduplicare cu expirare: o cheie e blocata pana la {@code release} sau pana expira. */
    public static final class Dedup {
        private final Map<String, Long> until = new HashMap<String, Long>();

        /** true daca cheia era libera (si acum e luata). */
        public synchronized boolean acquire(String key, long now, long ttlMs) {
            prune(now);
            Long u = until.get(key);
            if (u != null && u > now) return false;
            until.put(key, now + ttlMs);
            return true;
        }

        public synchronized void release(String key) {
            until.remove(key);
        }

        public synchronized boolean held(String key, long now) {
            Long u = until.get(key);
            return u != null && u > now;
        }

        private void prune(long now) {
            java.util.Iterator<Map.Entry<String, Long>> it = until.entrySet().iterator();
            while (it.hasNext()) if (it.next().getValue() <= now) it.remove();
        }
    }
}
