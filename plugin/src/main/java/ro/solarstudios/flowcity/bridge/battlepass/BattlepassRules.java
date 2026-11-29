package ro.solarstudios.flowcity.bridge.battlepass;

import java.time.LocalDate;
import java.time.temporal.IsoFields;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Regulile Battle Pass fara Bukkit (testabile): nivele, stari, ce se poate revendica, chei de perioada, anti-farming. */
public final class BattlepassRules {
    private BattlepassRules() {}

    public enum State { LOCKED, IN_PROGRESS, COMPLETED, CLAIMABLE, CLAIMED }

    public static int levelOf(long xp, int perLevel, int maxLevel) {
        if (perLevel <= 0 || xp <= 0) return 0;
        return (int) Math.min(maxLevel, xp / perLevel);
    }

    /**
     * Starea unui nivel pe un traseu: LOCKED (nivel neatins sau traseu premium nedeblocat), IN_PROGRESS (nivelul la care lucrezi acum),
     * COMPLETED (atins, fara recompensa de luat), CLAIMABLE (de luat), CLAIMED (luata).
     */
    public static State stateOf(int level, int current, boolean hasReward, boolean premiumTrack, boolean premiumOwned, boolean claimed) {
        if (level > current + 1) return State.LOCKED;
        if (level == current + 1) return State.IN_PROGRESS;
        if (!hasReward) return State.COMPLETED;
        if (claimed) return State.CLAIMED;
        if (premiumTrack && !premiumOwned) return State.LOCKED;
        return State.CLAIMABLE;
    }

    /** Ce poate lua jucatorul acum: perechi {nivel, traseu(0=free,1=premium)} in ordinea nivelurilor; fara cele deja luate. */
    public static List<int[]> claimable(int current, int max, boolean premiumOwned, boolean[] hasFree, boolean[] hasPremium,
                                        Set<Integer> claimedFree, Set<Integer> claimedPremium) {
        List<int[]> out = new ArrayList<int[]>();
        int top = Math.min(current, max);
        for (int l = 1; l <= top; l++) {
            if (l < hasFree.length && hasFree[l] && !claimedFree.contains(l)) out.add(new int[] {l, 0});
            if (premiumOwned && l < hasPremium.length && hasPremium[l] && !claimedPremium.contains(l)) out.add(new int[] {l, 1});
        }
        return out;
    }

    public static String dayKey(LocalDate d) {
        return d.toString();
    }

    public static String weekKey(LocalDate d) {
        return String.format(Locale.ROOT, "%d-W%02d", d.get(IsoFields.WEEK_BASED_YEAR), d.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR));
    }

    /** Progresul perioadei se reseteaza cand cheia salvata difera de cea curenta. */
    public static boolean needsReset(String stored, String now) {
        return stored == null || !stored.equals(now);
    }

    /** Limite anti-farming pe tip de activitate: pauza intre doua numarari si plafon zilnic. 0 = fara limita. */
    public static final class AntiFarm {
        private final Map<String, Long> last = new HashMap<String, Long>();
        private final Map<String, Integer> count = new HashMap<String, Integer>();
        private String day = "";

        /** True daca activitatea se numara; inregistreaza ocurenta. */
        public synchronized boolean allow(UUID u, String type, long now, long cooldownMs, int dailyCap, String today) {
            if (!today.equals(day)) {
                day = today;
                count.clear();
            }
            String k = u + "|" + type;
            Long prev = last.get(k);
            if (cooldownMs > 0 && prev != null && now - prev < cooldownMs) return false;
            int c = count.containsKey(k) ? count.get(k) : 0;
            if (dailyCap > 0 && c >= dailyCap) return false;
            last.put(k, now);
            count.put(k, c + 1);
            return true;
        }
    }

    // ------------------------------------------------------------------ raritati, status sezon, nivele speciale

    /** Raritatea unei recompense, in ordine crescatoare. */
    public enum Rarity { COMMON, UNCOMMON, RARE, EPIC, LEGENDARY, MYTHIC, EXCLUSIVE }

    public static Rarity parseRarity(String s) {
        if (s == null) return null;
        try {
            return Rarity.valueOf(s.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /**
     * Raritatea efectiva: valoarea setata in config castiga; altfel se deduce din tipul si valoarea recompensei
     * (flag-ul vechi "rare" = RARE, item FlowCity / comanda / badge = EPIC, suma peste prag = RARE).
     */
    public static Rarity rarityOf(String configured, Boolean rareFlag, String type, double amount, double rareFrom) {
        Rarity c = parseRarity(configured);
        if (c != null) return c;
        if (rareFlag != null) return rareFlag.booleanValue() ? Rarity.RARE : Rarity.COMMON;
        if ("fcitem".equals(type) || "command".equals(type) || "badge".equals(type)) return Rarity.EPIC;
        if (rareFrom > 0 && amount >= rareFrom) return Rarity.RARE;
        if (rareFrom > 0 && amount >= rareFrom / 4) return Rarity.UNCOMMON;
        return Rarity.COMMON;
    }

    /** Raritatile RARE si peste dau animatia speciala la colectare. */
    public static boolean isShowy(Rarity r) {
        return r != null && r.ordinal() >= Rarity.RARE.ordinal();
    }

    /** Starea unui sezon in FAdmin: DRAFT (invizibil jucatorilor), PUBLISHED (activ), ARCHIVED (istoric). */
    public enum SeasonStatus { DRAFT, PUBLISHED, ARCHIVED }

    public static SeasonStatus parseStatus(String s) {
        if (s == null) return SeasonStatus.PUBLISHED;
        try {
            return SeasonStatus.valueOf(s.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return SeasonStatus.PUBLISHED;
        }
    }

    /** Jucatorii pot folosi sezonul doar cand e publicat (arhivat = doar vizualizare + colectarea a ce era deblocat). */
    public static boolean playersCanSee(SeasonStatus st) {
        return st != SeasonStatus.DRAFT;
    }

    /** Progresul (XP, misiuni, cumparare) merge doar intr-un sezon publicat si in perioada lui. */
    public static boolean progressAllowed(SeasonStatus st, boolean inPeriod) {
        return st == SeasonStatus.PUBLISHED && inPeriod;
    }

    /** "10, 25 50" -> [10,25,50], sortat, unic, doar in 1..max. */
    public static List<Integer> parseLevels(String s, int max) {
        java.util.TreeSet<Integer> out = new java.util.TreeSet<Integer>();
        if (s != null) {
            for (String t : s.split("[^0-9]+")) {
                if (t.isEmpty()) continue;
                try {
                    int v = Integer.parseInt(t);
                    if (v >= 1 && v <= max) out.add(v);
                } catch (NumberFormatException ignored) {
                    // numar prea mare: il sar
                }
            }
        }
        return new ArrayList<Integer>(out);
    }

    /** Nivelele pe care jucatorul tocmai le-a trecut (de la inainte la dupa), ca sa se afiseze cinematica o singura data. */
    public static List<Integer> crossed(int before, int after) {
        List<Integer> out = new ArrayList<Integer>();
        for (int l = before + 1; l <= after; l++) out.add(l);
        return out;
    }

    /** Cate recompense noi (neluate, deblocate) au aparut intre doua nivele; folosit ca sa nu se repete notificarea. */
    public static boolean shouldNotifyReward(int lastNotifiedLevel, int currentLevel, int claimableCount) {
        return claimableCount > 0 && currentLevel > lastNotifiedLevel;
    }
}
