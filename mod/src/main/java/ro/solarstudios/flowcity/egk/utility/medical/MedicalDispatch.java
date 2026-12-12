package ro.solarstudios.flowcity.egk.utility.medical;

import ro.solarstudios.flowcity.fvehicle.entity.vehicle.ecars.AmbulanceEntity;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import ro.solarstudios.flowcity.maps.network.ModNetwork;
import ro.solarstudios.flowcity.maps.network.packet.S2C_SetGPSRoutePacket;
import ro.solarstudios.flowcity.egk.utility.logic.DownedManager;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalData;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalPackets;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalRoster;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalService;

public class MedicalDispatch {
    final Map<UUID, Case> cases = new LinkedHashMap<UUID, Case>();
    final transient Map<UUID, UUID> partners = new HashMap<UUID, UUID>();
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm").withZone(MedicalRoster.ZONE);
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.uuuu").withZone(MedicalRoster.ZONE);

    static MedicalDispatch get(ServerPlayer p) {
        return MedicalData.get((MinecraftServer)p.server).dispatch;
    }

    UUID crew(UUID id) {
        return this.partners.getOrDefault(id, id);
    }

    Case current(UUID crew) {
        return this.cases.values().stream().filter((Case c) -> c.stage != Stage.CLOSED && (crew.equals(c.lead) || crew.equals(c.support))).findFirst().orElse(null);
    }

    void leave(UUID id) {
        if (this.partners.remove(id) != null) {
            return;
        }
        UUID successor = this.partners.entrySet().stream().filter(e -> ((UUID)e.getValue()).equals(id)).map(Map.Entry::getKey).findFirst().orElse(null);
        if (successor != null) {
            this.partners.remove(successor);
        }
        for (Case c : this.cases.values()) {
            if (c.stage == Stage.CLOSED) continue;
            if (id.equals(c.lead)) {
                UUID uUID = c.lead = successor == null ? c.support : successor;
                if (successor == null) {
                    c.support = null;
                }
                if (c.lead != null) continue;
                c.stage = Stage.OPEN;
                continue;
            }
            if (!id.equals(c.support)) continue;
            c.support = successor;
        }
    }

    Case reportedBy(UUID id, boolean downed) {
        for (Case c : this.cases.values()) {
            if (c.stage == Stage.CLOSED || !c.witnesses.containsKey(id) && (!downed || !"In ingrijire".equals(c.patients.get(id)))) continue;
            return c;
        }
        return null;
    }

    public static void alert(ServerPlayer p) {
        UUID id;
        MedicalDispatch d = MedicalDispatch.get(p);
        Case c = d.reportedBy(id = p.getUUID(), DownedManager.isDowned((Player)p));
        if (c == null) {
            c = new Case();
            c.caller = id;
            c.name = p.getScoreboardName();
            c.created = System.currentTimeMillis();
            d.cases.put(c.id, c);
        }
        c.witnesses.putIfAbsent(id, p.getScoreboardName());
        if (c.stage == Stage.OPEN) {
            c.dimension = p.level().dimension().location().toString();
            c.x = p.getBlockX();
            c.y = p.getBlockY();
            c.z = p.getBlockZ();
        }
        if (DownedManager.isDowned((Player)p)) {
            c.patients.putIfAbsent(id, "In ingrijire");
            c.names.put(id, p.getScoreboardName());
        }
        MedicalData.get(p.server).setDirty();
        p.sendSystemMessage((Component)Component.literal((String)("112 Medical: " + c.stage.label + ". Cererea este inregistrata.")));
    }

    static void gps(ServerPlayer p, Case c) {
        if (p.level().dimension().location().toString().equals(c.dimension)) {
            ModNetwork.sendToPlayer(new S2C_SetGPSRoutePacket("112 " + c.name, c.x, c.y, c.z, true), p);
        } else {
            p.sendSystemMessage((Component)Component.literal((String)("Caz in " + c.dimension + " la " + c.x + ", " + c.y + ", " + c.z)));
        }
    }

    static void view(ServerPlayer p, MedicalService.Session s, MedicalPackets.View v) {
        boolean assigned;
        Case c2;
        if (s.page != MedicalPackets.Page.SHIFT && s.page != MedicalPackets.Page.DISPATCH && s.page != MedicalPackets.Page.CREWS) {
            return;
        }
        MedicalDispatch d = MedicalDispatch.get(p);
        MedicalRoster r = MedicalService.roster(p);
        UUID id = p.getUUID();
        UUID crew = d.crew(id);
        Case current = d.current(crew);
        if (s.page == MedicalPackets.Page.SHIFT) {
            if (r.active.containsKey(id)) {
                v.lines.add("Echipaj: " + MedicalDispatch.crewName(r, crew, d));
                v.lines.add("Caz: " + (String)(current == null ? "Disponibil" : current.name + " / " + current.stage.label));
                Entity entity = p.getVehicle();
                if (entity instanceof AmbulanceEntity) {
                    AmbulanceEntity ambulance = (AmbulanceEntity)entity;
                    v.lines.add("Ambulanta: " + ambulance.getDisplayName().getString());
                }
            }
            return;
        }
        if (s.page == MedicalPackets.Page.CREWS) {
            UUID selected;
            v.title = "Echipaje in tura";
            List<UUID> leaders = r.active.keySet().stream().filter(m -> !d.partners.containsKey(m)).filter(m -> r.members.get(m).name.toLowerCase(Locale.ROOT).contains(s.crewFilter)).sorted(Comparator.comparing(m -> r.members.get(m).name)).toList();
            s.offset = Math.min(s.offset, Math.max(0, (leaders.size() - 1) / 20 * 20));
            for (UUID leader : leaders.stream().skip(s.offset).limit(20L).toList()) {
                AmbulanceEntity ambulance;
                Entity entity;
                Case job = d.current(leader);
                String key = "crew/" + String.valueOf(leader);
                ServerPlayer driver = p.server.getPlayerList().getPlayer(leader);
                String vehicle = "-";
                if (driver != null && (entity = driver.getVehicle()) instanceof AmbulanceEntity && (vehicle = (ambulance = (AmbulanceEntity)entity).getPersistentData().getString("LicensePlate")).isBlank()) {
                    vehicle = "Ambulanta";
                }
                MedicalPackets.DirectoryCard card = new MedicalPackets.DirectoryCard(leader, r.members.get(leader).name, vehicle, job == null ? "Disponibil" : job.stage.label);
                v.row(key, card.name());
                v.cards.put(key, card);
            }
            UUID uUID = selected = s.crewSelection == null ? crew : s.crewSelection;
            if (v.cards.containsKey("crew/" + String.valueOf(selected))) {
                v.selected = "crew/" + String.valueOf(selected);
                v.title = r.members.get(selected).name;
                v.crewMembers.add(MedicalDispatch.memberCard(r, selected));
                d.partners.forEach((partner, lead) -> {
                    if (lead.equals(selected)) {
                        v.crewMembers.add(MedicalDispatch.memberCard(r, partner));
                    }
                });
            }
            if (s.offset > 0) {
                v.row("prev", "< Pagina");
            }
            if (s.offset + 20 < leaders.size()) {
                v.row("next", "Pagina >");
            }
            v.hint = "Nume sef de echipaj";
            v.button("crewFind", "Cauta");
            if (d.partners.containsKey(id)) {
                v.button("solo", "Ies din echipaj");
            } else if (current == null && !d.partners.containsValue(id)) {
                v.button("join", "Alatura-te");
            }
            return;
        }
        if (s.page != MedicalPackets.Page.DISPATCH) {
            return;
        }
        List<Case> visible = d.cases.values().stream().filter((Case c) -> c.stage != Stage.CLOSED || r.allowed(id, MedicalRoster.Right.REVIEW)).sorted(Comparator.comparing((Case c) -> c.stage == Stage.CLOSED).thenComparing(Comparator.comparingLong((Case c) -> c.created).reversed())).toList();
        for (Case c3 : visible) {
            if (c3.stage == Stage.OPEN) {
                ++v.waiting;
                continue;
            }
            if (c3.stage == Stage.CLOSED) {
                ++v.closed;
                continue;
            }
            ++v.assigned;
        }
        if (s.dispatchFilter.equals("closed") && !r.allowed(id, MedicalRoster.Right.REVIEW)) {
            s.dispatchFilter = "all";
        }
        v.dispatchFilter = s.dispatchFilter;
        v.button("filter/all", "Toate");
        v.button("filter/open", "In asteptare");
        v.button("filter/assigned", "Preluate");
        if (r.allowed(id, MedicalRoster.Right.REVIEW)) {
            v.button("filter/closed", "Inchise");
        }
        visible = visible.stream().filter(c -> switch (s.dispatchFilter) {
            case "open" -> {
                if (c.stage == Stage.OPEN) {
                    yield true;
                }
                yield false;
            }
            case "assigned" -> {
                if (c.stage != Stage.OPEN && c.stage != Stage.CLOSED) {
                    yield true;
                }
                yield false;
            }
            case "closed" -> {
                if (c.stage == Stage.CLOSED) {
                    yield true;
                }
                yield false;
            }
            default -> true;
        }).toList();
        s.offset = Math.min(s.offset, Math.max(0, (visible.size() - 1) / 20 * 20));
        visible.stream().skip(s.offset).limit(20L).forEach(c -> {
            String key = "case/" + String.valueOf(c.id);
            v.row(key, c.name + " / " + c.stage.label);
            v.cards.put(key, new MedicalPackets.DirectoryCard(c.caller, c.name, MedicalDispatch.caseNumber(c) + "  " + TIME.format(Instant.ofEpochMilli(c.created)), c.stage.label));
        });
        if (s.offset > 0) {
            v.row("prev", "< Pagina");
        }
        if (s.offset + 20 < visible.size()) {
            v.row("next", "Pagina >");
        }
        if ((c2 = d.cases.get(s.incident)) == null || !visible.contains(c2)) {
            v.title = "Dispecerat 112";
            return;
        }
        v.selected = "case/" + String.valueOf(c2.id);
        v.title = c2.name + " / " + c2.stage.label;
        Instant reported = Instant.ofEpochMilli(c2.created);
        v.incident = new MedicalPackets.Incident(MedicalDispatch.caseNumber(c2), c2.name, c2.stage.label, c2.patients.containsKey(c2.caller) ? "Persoana la pamant" : "Apel medical", TIME.format(reported), DATE.format(reported), c2.priority, new MedicalPackets.MapPoint(c2.dimension, c2.x, c2.y, c2.z), c2.description, c2.lead == null ? "Nealocat" : MedicalDispatch.crewName(r, c2.lead, d), c2.patients.size(), c2.witnesses.size());
        v.lines.add(c2.description + " | " + c2.priority);
        v.lines.add(String.valueOf(Instant.ofEpochMilli(c2.created)) + " | " + c2.dimension + " " + c2.x + ", " + c2.y + ", " + c2.z);
        if (c2.lead != null) {
            v.lines.add("Principal: " + MedicalDispatch.crewName(r, c2.lead, d));
        }
        if (c2.support != null) {
            v.lines.add("Sprijin: " + MedicalDispatch.crewName(r, c2.support, d));
        }
        v.lines.add("Victime: " + c2.patients.size());
        if (c2.stage == Stage.OPEN && current == null) {
            v.button("take", "Preiau cazul");
        }
        if (c2.lead != null && c2.support == null && current == null && c2.stage != Stage.CLOSED) {
            v.button("support", "Merg in sprijin");
        }
        assigned = crew.equals(c2.lead) || crew.equals(c2.support);
        if (assigned || r.allowed(id, MedicalRoster.Right.REVIEW) || r.allowed(id, MedicalRoster.Right.COORDINATE)) {
            c2.patients.entrySet().stream().limit(32L).forEach(e -> v.lines.add(c2.names.get(e.getKey()) + " / " + (String)e.getValue()));
            c2.log.stream().skip(Math.max(0, c2.log.size() - 12)).forEach(v.lines::add);
            if (c2.stage != Stage.CLOSED && (assigned || r.allowed(id, MedicalRoster.Right.COORDINATE))) {
                v.hint = "Nume, descriere sau prioritate";
                v.button("victim", "Adauga victima");
                v.button("description", "Descriere");
                v.button("priority", "Prioritate");
            }
        }
        if (crew.equals(c2.lead) && c2.stage != Stage.CLOSED) {
            if (c2.stage.ordinal() < Stage.TRANSPORT.ordinal()) {
                v.button("advance", Stage.values()[c2.stage.ordinal() + 1].label);
            }
            v.button("transfer", "Preda echipajului");
            v.button("backup", "Solicita sprijin");
            if (!c2.patients.containsValue("In ingrijire")) {
                v.button("finish", "Inchide fisa");
            }
        }
        if (c2.stage != Stage.CLOSED && r.allowed(id, MedicalRoster.Right.COORDINATE)) {
            v.button("merge", "Leaga apel martor");
            if (!crew.equals(c2.lead)) {
                v.button("transfer", "Repartizeaza");
            }
        }
    }

    static String crewName(MedicalRoster r, UUID id, MedicalDispatch d) {
        MedicalRoster.Member m = r.members.get(id);
        String lead = m == null ? "Necunoscut" : m.name;
        return d.partners.entrySet().stream().filter(e -> ((UUID)e.getValue()).equals(id)).map(e -> lead + " + " + r.members.get(e.getKey()).name).findFirst().orElse(lead);
    }

    private static String caseNumber(Case incident) {
        return "#112-" + incident.id.toString().substring(0, 6).toUpperCase(Locale.ROOT);
    }

    private static MedicalPackets.DirectoryCard memberCard(MedicalRoster roster, UUID id) {
        MedicalRoster.Member member = roster.members.get(id);
        MedicalRoster.Rank rank = roster.ranks.get(member.rank);
        return new MedicalPackets.DirectoryCard(id, member.name, rank == null ? "" : rank.name, "");
    }

    static void action(ServerPlayer p, MedicalService.Session s, String key, String input) {
        UUID other;
        MedicalDispatch d = MedicalDispatch.get(p);
        MedicalRoster r = MedicalService.roster(p);
        UUID id = p.getUUID();
        UUID crew = d.crew(id);
        if (key.startsWith("filter/")) {
            s.dispatchFilter = key.substring(7);
            s.offset = 0;
            return;
        }
        if (key.equals("crewFind")) {
            s.crewFilter = input.toLowerCase(Locale.ROOT);
            s.offset = 0;
            return;
        }
        if (key.startsWith("crew/")) {
            s.crewSelection = UUID.fromString(key.substring(5));
            return;
        }
        if (key.startsWith("case/")) {
            s.incident = UUID.fromString(key.substring(5));
            return;
        }
        ServerPlayer target = p.server.getPlayerList().getPlayerByName(input);
        UUID uUID = other = target == null ? null : target.getUUID();
        if (key.equals("solo")) {
            d.leave(id);
            return;
        }
        if (key.equals("join")) {
            if (other == null || other.equals(id) || !MedicalService.working(target, MedicalRoster.Right.DISPATCH) || d.partners.containsKey(other) || d.partners.containsValue(other)) {
                throw new IllegalArgumentException();
            }
            d.partners.put(id, other);
            Case job = d.current(other);
            if (job != null) {
                MedicalDispatch.gps(p, job);
            }
            return;
        }
        Case c = d.cases.get(s.incident);
        if (c == null) {
            throw new IllegalArgumentException();
        }
        switch (key) {
            case "take": 
            case "support": {
                if (key.equals("take")) {
                    if (!c.take(crew)) {
                        throw new IllegalArgumentException();
                    }
                    c.witnesses.keySet().forEach(w -> {
                        ServerPlayer caller = p.server.getPlayerList().getPlayer(w);
                        if (caller != null) {
                            caller.sendSystemMessage((Component)Component.literal((String)("112: Echipajul " + MedicalDispatch.crewName(r, crew, d) + " a preluat cazul.")));
                        }
                    });
                } else {
                    c.support = crew;
                }
                p.server.getPlayerList().getPlayers().stream().filter(m -> d.crew(m.getUUID()).equals(crew)).forEach(m -> MedicalDispatch.gps(m, c));
                break;
            }
            case "advance": {
                c.stage = Stage.values()[c.stage.ordinal() + 1];
                break;
            }
            case "priority": 
            case "description": {
                if (input.isBlank() || input.chars().anyMatch(Character::isISOControl)) {
                    throw new IllegalArgumentException();
                }
                if (key.equals("priority")) {
                    c.priority = input;
                    break;
                }
                c.description = input;
                break;
            }
            case "victim": {
                if (target == null || !DownedManager.isDowned((Player)target) || d.cases.values().stream().anyMatch(k -> k.stage != Stage.CLOSED && "In ingrijire".equals(k.patients.get(other)))) {
                    throw new IllegalArgumentException();
                }
                c.patients.put(other, "In ingrijire");
                c.names.put(other, target.getScoreboardName());
                break;
            }
            case "backup": {
                p.server.getPlayerList().getPlayers().stream().filter(m -> MedicalService.working(m, MedicalRoster.Right.DISPATCH)).forEach(m -> m.sendSystemMessage((Component)Component.literal((String)("Sprijin 112 la " + c.x + ", " + c.z + " - " + input))));
                break;
            }
            case "transfer": {
                if (target == null || !MedicalService.working(target, MedicalRoster.Right.DISPATCH) || d.current(d.crew(other)) != null && !d.crew(other).equals(c.support)) {
                    throw new IllegalArgumentException();
                }
                c.lead = d.crew(other);
                if (c.lead.equals(c.support)) {
                    c.support = null;
                }
                if (c.stage == Stage.OPEN) {
                    c.stage = Stage.TAKEN;
                }
                p.server.getPlayerList().getPlayers().stream().filter(m -> d.crew(m.getUUID()).equals(c.lead)).forEach(m -> MedicalDispatch.gps(m, c));
                break;
            }
            case "merge": {
                Case witness = d.cases.values().stream().filter(k -> k != c && k.stage == Stage.OPEN && k.name.equalsIgnoreCase(input)).findFirst().orElseThrow(IllegalArgumentException::new);
                c.witnesses.putAll(witness.witnesses);
                witness.patients.forEach(c.patients::putIfAbsent);
                c.names.putAll(witness.names);
                witness.stage = Stage.CLOSED;
                witness.note(p.getScoreboardName(), "Legat de " + String.valueOf(c.id));
                break;
            }
            case "finish": {
                if (c.finish()) break;
                throw new IllegalArgumentException();
            }
            default: {
                throw new IllegalArgumentException();
            }
        }
        c.note(p.getScoreboardName(), key + " " + input);
    }

    public static void outcome(ServerPlayer patient, String result) {
        MedicalDispatch d = MedicalDispatch.get(patient);
        for (Case c : d.cases.values()) {
            if (c.stage == Stage.CLOSED || !c.patients.replace(patient.getUUID(), "In ingrijire", result)) continue;
            c.note(patient.getScoreboardName(), result);
            MedicalData.get(patient.server).setDirty();
        }
    }

    static class Case {
        UUID id = UUID.randomUUID();
        UUID caller;
        UUID lead;
        UUID support;
        String name;
        String dimension;
        String description = "Apel medical";
        String priority = "Neevaluat";
        int x;
        int y;
        int z;
        long created;
        Stage stage = Stage.OPEN;
        Map<UUID, String> witnesses = new LinkedHashMap<UUID, String>();
        Map<UUID, String> patients = new LinkedHashMap<UUID, String>();
        Map<UUID, String> names = new LinkedHashMap<UUID, String>();
        List<String> log = new ArrayList<String>();

        Case() {
        }

        boolean take(UUID crew) {
            if (this.stage != Stage.OPEN || this.lead != null) {
                return false;
            }
            this.lead = crew;
            this.stage = Stage.TAKEN;
            return true;
        }

        boolean finish() {
            if (this.lead == null || this.stage == Stage.CLOSED || this.patients.containsValue("In ingrijire")) {
                return false;
            }
            this.stage = Stage.CLOSED;
            return true;
        }

        void note(String author, String action) {
            this.log.add(String.valueOf(Instant.now()) + " " + author + " - " + action);
        }
    }

    static enum Stage {
        OPEN("In asteptare"),
        TAKEN("Preluat"),
        TRAVEL("In drum"),
        SCENE("La fata locului"),
        TRANSPORT("In transport"),
        CLOSED("Inchis");

        final String label;

        private Stage(String label) {
            this.label = label;
        }
    }
}
