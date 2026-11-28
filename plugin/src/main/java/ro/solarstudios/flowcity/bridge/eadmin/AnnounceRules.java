package ro.solarstudios.flowcity.bridge.eadmin;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Regulile pure (fara Bukkit) ale anunturilor LIVE: categorii, prioritati, curatare text, validare, cooldown, drepturi si
 * programare/repetare. Modulul {@link LiveAnnounceModule} doar le aplica; testele le verifica fara server.
 */
public final class AnnounceRules {
    private AnnounceRules() {}

    public enum Prio {
        INFO, IMPORTANT, URGENT;

        public static Prio parse(String s) {
            if (s == null) return INFO;
            try {
                return valueOf(s.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException e) {
                return INFO;
            }
        }
    }

    /** Categoriile din spec. {@code restricted} = e nevoie si de nodul flowcity.announcements.category.&lt;id&gt; (sau de manage). */
    public enum Cat {
        GENERAL("GENERAL", "General", false),
        POLICE("POLICE", "Poliție", true),
        EMS("EMS", "EMS", true),
        FIRE("FIRE", "Pompieri", true),
        CITY("CITY", "Primărie", true),
        EVENT("EVENT", "Eveniment", false),
        EMERGENCY("EMERGENCY", "Alertă", true),
        STAFF("STAFF", "Staff", false);

        public final String id;
        public final String label;
        public final boolean restricted;

        Cat(String id, String label, boolean restricted) {
            this.id = id;
            this.label = label;
            this.restricted = restricted;
        }

        public String node() {
            return "flowcity.announcements.category." + id.toLowerCase(Locale.ROOT);
        }

        public static Cat parse(String s) {
            if (s == null) return GENERAL;
            try {
                return valueOf(s.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException e) {
                return GENERAL;
            }
        }

        /** O alerta de urgenta trece in fata cozii, indiferent de prioritatea aleasa. */
        public Prio floor() {
            return this == EMERGENCY ? Prio.URGENT : Prio.INFO;
        }
    }

    /** Limitele din announcements.yml. */
    public static final class Limits {
        public int titleMax = 48;
        public int textMax = 240;
        public int secsMin = 3;
        public int secsMax = 60;
        public int repeatMax = 24;
        public int everyMinMinutes = 5;
        public int delayMaxMinutes = 1440;
        public long cooldownMs = 30_000L;
        public int maxPending = 10;
        public int queueMax = 8;
    }

    /** Ce a compus staff-ul in GUI. */
    public static final class Draft {
        public String title = "";
        public String text = "";
        /** FOUNDERS (afisat "Fondatorii FlowCity"), SELF ("Owner/Staff <nume>") sau INSTITUTION (numele categoriei: "Poliția" etc.). */
        public String sender = "SELF";
        public Cat cat = Cat.GENERAL;
        public Prio prio = Prio.INFO;
        public int secs = 8;
        public int delayMin;
        /** Cate afisari in total (1 = o singura data). */
        public int repeat = 1;
        public int everyMin;
        /** Jucatorul poate inchide anuntul de pe ecranul lui (tasta). */
        public boolean closable = true;
    }

    /** Drepturile unui jucator asupra sistemului de anunturi. */
    public static final class Rights {
        public boolean view;
        public boolean create;
        public boolean broadcast;
        public boolean manage;
        /** Fondator (flowcity.announce.founder + nivel FAdmin suficient): poate folosi si expeditorul "Fondatorii". */
        public boolean founder;

        public boolean any() {
            return view || create || broadcast || manage;
        }
    }

    /**
     * Drepturile din nodurile LuckPerms. manage le implica pe toate; broadcast implica create si view; create implica view.
     * Fondatorul (nodul vechi + nivel FAdmin >= minim) primeste view/create/broadcast.
     */
    public static Rights rights(boolean view, boolean create, boolean broadcast, boolean manage,
                                boolean founderPerm, int levelOrdinal, int minOrdinal) {
        Rights r = new Rights();
        r.founder = mayAnnounce(founderPerm, levelOrdinal, minOrdinal);
        r.manage = manage;
        r.broadcast = broadcast || manage || r.founder;
        r.create = create || r.broadcast;
        r.view = view || r.create;
        return r;
    }

    /**
     * Dreptul de a trimite in numele fondatorilor: permisiunea flowcity.announce.founder SI un nivel FAdmin de cel putin minimul
     * configurat (implicit Manager).
     */
    public static boolean mayAnnounce(boolean hasPerm, int levelOrdinal, int minOrdinal) {
        return hasPerm && levelOrdinal >= 0 && levelOrdinal >= minOrdinal;
    }

    /** Poate trimite in categoria data? Categoriile restrictionate cer nodul categoriei sau manage. */
    public static boolean canUseCategory(Rights r, Cat c, boolean hasCatNode, boolean restricted) {
        if (!r.broadcast) return false;
        if (!restricted) return true;
        return r.manage || hasCatNode;
    }

    /** Cine primeste anuntul: STAFF doar personalul (view sau nivel FAdmin), restul toti jucatorii. */
    public static boolean receives(Cat c, boolean isStaff) {
        return c != Cat.STAFF || isStaff;
    }

    /** Elimina caracterele de control si codurile de culoare (nu lasam clientul sa injecteze formatare), comprima spatiile, taie la max. */
    public static String sanitize(String s, int max) {
        if (s == null) return "";
        String t = s.replace('§', ' ').replaceAll("[\\p{Cntrl}&&[^\\n]]", " ").replaceAll("[ \\t]+", " ").trim();
        t = t.replaceAll("\\n{3,}", "\n\n");
        if (t.length() > max) t = t.substring(0, max).trim();
        return t;
    }

    /** null = valid, altfel mesajul de eroare pentru staff. */
    public static String validate(Draft d, Limits l) {
        if (d.title.isEmpty()) return "Titlul e obligatoriu.";
        if (d.title.length() > l.titleMax) return "Titlul e prea lung (max " + l.titleMax + ").";
        if (d.text.isEmpty()) return "Mesajul e obligatoriu.";
        if (d.text.length() > l.textMax) return "Mesajul e prea lung (max " + l.textMax + ").";
        if (d.secs < l.secsMin || d.secs > l.secsMax) return "Durata trebuie să fie între " + l.secsMin + " și " + l.secsMax + " secunde.";
        if (d.delayMin < 0 || d.delayMin > l.delayMaxMinutes) return "Programarea poate fi cel mult " + l.delayMaxMinutes + " minute în viitor.";
        if (d.repeat < 1 || d.repeat > l.repeatMax) return "Repetări: între 1 și " + l.repeatMax + ".";
        if (d.repeat > 1 && d.everyMin < l.everyMinMinutes) return "Intervalul dintre repetări trebuie să fie de cel puțin " + l.everyMinMinutes + " minute.";
        if (!"FOUNDERS".equals(d.sender) && !"SELF".equals(d.sender) && !"INSTITUTION".equals(d.sender)) return "Expeditor invalid.";
        return null;
    }

    /** Prioritatea efectiva: alerta de urgenta nu poate fi coborata sub URGENT. */
    public static Prio effectivePrio(Draft d) {
        return d.cat.floor().ordinal() > d.prio.ordinal() ? d.cat.floor() : d.prio;
    }

    public static boolean cooldownOk(long lastSentMs, long nowMs, Limits l) {
        return lastSentMs <= 0 || nowMs - lastSentMs >= l.cooldownMs;
    }

    /** Un anunt in asteptare / repetitie. */
    public static final class Entry {
        public long id;
        public Draft draft = new Draft();
        public String senderName = "";
        public String senderUuid = "";
        public long nextAt;
        public int left;
    }

    /** Intrarile care trebuie afisate acum; reprogrameaza repetarile si le scoate pe cele terminate. */
    public static List<Entry> due(List<Entry> pending, long now) {
        List<Entry> out = new ArrayList<Entry>();
        List<Entry> done = new ArrayList<Entry>();
        for (Entry e : pending) {
            if (e.nextAt > now) continue;
            out.add(e);
            e.left--;
            if (e.left <= 0) done.add(e);
            else e.nextAt = now + e.draft.everyMin * 60_000L;
        }
        pending.removeAll(done);
        return out;
    }
}
