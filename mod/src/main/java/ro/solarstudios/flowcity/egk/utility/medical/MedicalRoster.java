package ro.solarstudios.flowcity.egk.utility.medical;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.server.MinecraftServer;

public class MedicalRoster {
    public static final ZoneId ZONE = ZoneId.of("Europe/Bucharest");
    public static final int DIRECTOR = 4;
    public static final long HOUR = 3600000L;
    final Map<Integer, Rank> ranks = new TreeMap<Integer, Rank>();
    final Map<UUID, Member> members = new LinkedHashMap<UUID, Member>();
    final List<Audit> audit = new ArrayList<Audit>();
    transient long dutyRevision;
    final transient Map<UUID, Long> active = new HashMap<UUID, Long>();

    public MedicalRoster() {
        EnumSet<Right> rights = EnumSet.of(Right.CLOCK, Right.DISPATCH, Right.TREAT, Right.TRANSPORT);
        this.ranks.put(1, new Rank("Paramedic", (EnumSet<Right>)rights.clone()));
        rights.add(Right.REVIEW);
        this.ranks.put(2, new Rank("Medic", (EnumSet<Right>)rights.clone()));
        rights.add(Right.COORDINATE);
        rights.add(Right.STAFF);
        this.ranks.put(3, new Rank("Medic coordonator", (EnumSet<Right>)rights.clone()));
        this.ranks.put(4, new Rank("Director medical", EnumSet.allOf(Right.class)));
    }

    boolean allowed(UUID id, Right right) {
        Member member = this.members.get(id);
        return member != null && this.ranks.containsKey(member.rank) && this.ranks.get(Integer.valueOf((int)member.rank)).rights.contains(right);
    }

    public int onlineCount(Predicate<UUID> isOnline) {
        if (isOnline == null || this.members.isEmpty()) {
            return 0;
        }
        int count = 0;
        for (Map.Entry<UUID, Member> entry : this.members.entrySet()) {
            if (entry.getValue().rank <= 0 || !this.ranks.containsKey(entry.getValue().rank) || !isOnline.test(entry.getKey())) continue;
            ++count;
        }
        return count;
    }

    public int onlineCount(MinecraftServer server) {
        if (server == null || server.getPlayerList() == null) {
            return 0;
        }
        return this.onlineCount((UUID id) -> server.getPlayerList().getPlayer(id) != null);
    }

    void assign(UUID id, String name, int rank, String author, long now) {
        if (rank != 0 && !this.ranks.containsKey(rank)) {
            throw new IllegalArgumentException("Grad necunoscut");
        }
        this.checkpoint(id, now);
        if (rank == 0 || !this.ranks.get(Integer.valueOf((int)rank)).rights.contains(Right.CLOCK)) {
            this.active.remove(id);
        }
        Member member = this.members.computeIfAbsent(id, unused -> new Member());
        this.audit.add(new Audit(now, author, name + " #" + member.rank + " -> #" + rank, id));
        member.rank = rank;
        member.name = name;
    }

    int rankOf(UUID player) {
        Member member = this.members.get(player);
        return member == null ? 0 : member.rank;
    }

    int order(int rank) {
        Rank grade = this.ranks.get(rank);
        return grade == null ? 0 : (grade.order == 0 ? rank * 100 : grade.order);
    }

    int newRank(UUID actor, String name) {
        if (!this.allowed(actor, Right.CONFIG) || this.ranks.size() >= 32 || name.isBlank() || name.length() > 32 || name.chars().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException();
        }
        int ceiling = this.order(this.members.get(actor).rank);
        if (ceiling <= 1) {
            throw new IllegalArgumentException();
        }
        int id = Collections.max(this.ranks.keySet()) + 1;
        Rank grade = new Rank(name, EnumSet.noneOf(Right.class));
        grade.order = ceiling - 1;
        this.ranks.put(id, grade);
        return id;
    }

    boolean canAssign(UUID actor, UUID target, int rank) {
        if (!this.allowed(actor, Right.STAFF) || actor.equals(target) || rank < 0) {
            return false;
        }
        int ceiling = this.order(this.members.get(actor).rank);
        Member old = this.members.get(target);
        return !(this.order(rank) >= ceiling || rank != 0 && !this.ranks.containsKey(rank) || old != null && this.order(old.rank) >= ceiling);
    }

    boolean open(UUID id, long now) {
        if (!this.allowed(id, Right.CLOCK) || this.active.putIfAbsent(id, now) != null) {
            return false;
        }
        ++this.dutyRevision;
        return true;
    }

    void close(UUID id, long now) {
        this.checkpoint(id, now);
        this.active.remove(id);
    }

    void checkpoint(UUID id, long end) {
        Long start = this.active.get(id);
        if (start == null || start >= end) {
            return;
        }
        Member member = this.members.get(id);
        if (member == null) {
            return;
        }
        Rank rank = this.ranks.get(member.rank);
        if (rank == null) {
            return;
        }
        while (start < end) {
            LocalDate date = MedicalRoster.date(start);
            long next = Math.min(end, date.plusDays(1L).atStartOfDay(ZONE).toInstant().toEpochMilli());
            Day day = member.days.computeIfAbsent(date.toString(), unused -> new Day());
            day.millis += next - start;
            day.weightedMillis += (next - start) * (long)rank.rate;
            day.targetHours = rank.targetHours;
            day.bonus = rank.bonus;
            start = next;
        }
        this.active.put(id, end);
    }

    static LocalDate date(long time) {
        return Instant.ofEpochMilli(time).atZone(ZONE).toLocalDate();
    }

    static LocalDate monday(LocalDate day) {
        return day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }

    Week week(UUID id, LocalDate monday) {
        Member member = this.members.get(id);
        if (member == null) {
            return new Week(0L, 0L, 0, 0L);
        }
        long millis = 0L;
        long weighted = 0L;
        Rank rank = this.ranks.get(member.rank);
        int target = rank == null ? 0 : rank.targetHours;
        int bonus = 0;
        for (Day day : member.days.subMap(monday.toString(), true, monday.plusWeeks(1L).toString(), false).values()) {
            millis += day.millis;
            weighted += day.weightedMillis;
            target = day.targetHours;
            bonus = day.bonus;
        }
        return new Week(millis, weighted / 3600000L, target, target > 0 && millis >= (long)target * 3600000L ? (long)bonus : 0L);
    }

    public static enum Right {
        CLOCK("Pontaj"),
        DISPATCH("Dispecerat"),
        TREAT("Tratament"),
        TRANSPORT("Transport"),
        REVIEW("Revizuire fise"),
        COORDINATE("Coordonare"),
        STAFF("Personal"),
        CONFIG("Configurare"),
        PAYROLL("Stat salarii"),
        APPROVE("Aprobare plata");

        private final String label;

        private Right(String label) {
            this.label = label;
        }

        public String label() {
            return this.label;
        }
    }

    static class Rank {
        String name;
        EnumSet<Right> rights;
        int rate;
        int targetHours;
        int bonus;
        int order;

        Rank(String name, EnumSet<Right> rights) {
            this.name = name;
            this.rights = rights;
        }
    }

    static class Member {
        String name;
        int rank;
        boolean tabletIssued;
        final TreeMap<String, Day> days = new TreeMap();

        Member() {
        }
    }

    record Audit(long at, String author, String change, UUID subject) {
        Audit(long at, String author, String change) {
            this(at, author, change, null);
        }
    }

    static class Day {
        long millis;
        long weightedMillis;
        int targetHours;
        int bonus;

        Day() {
        }
    }

    record Week(long millis, long amount, int target, long bonus) {
    }
}
