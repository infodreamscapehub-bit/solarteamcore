package ro.solarstudios.flowcity.egk.utility.medical;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.io.UncheckedIOException;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.stream.Stream;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import ro.solarstudios.flowcity.egk.utility.EUtility;
import ro.solarstudios.flowcity.egk.utility.items.ModItems;
import ro.solarstudios.flowcity.egk.utility.logic.DownedManager;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalCare;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalClaimBridge;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalData;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalDispatch;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalInsuranceItem;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalOperations;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalPackets;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalPayroll;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalRoster;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalTransport;
import ro.solarstudios.flowcity.egk.utility.network.ModNetwork;

@Mod.EventBusSubscriber(modid="flowcitycore")
public final class MedicalService {
    private static final Map<UUID, Session> sessions = new HashMap<UUID, Session>();

    static MedicalRoster roster(ServerPlayer p) {
        return MedicalData.get((MinecraftServer)p.server).roster;
    }

    public static int onlineMedics(MinecraftServer server) {
        if (server == null) {
            return 0;
        }
        return MedicalData.get((MinecraftServer)server).roster.onlineCount(server);
    }

    public static int availableOnlineMedics(MinecraftServer server, UUID excludePlayerId) {
        if (server == null || server.getPlayerList() == null) {
            return 0;
        }
        return MedicalData.get((MinecraftServer)server).roster.onlineCount(id -> {
            if (id.equals(excludePlayerId)) {
                return false;
            }
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            return p != null && p.isAlive() && !p.isSpectator() && !DownedManager.isDowned((Player)p);
        });
    }

    public static boolean working(ServerPlayer p, MedicalRoster.Right right) {
        if (p == null || p.server == null || !p.server.isSameThread()) {
            return false;
        }
        MedicalRoster roster = MedicalService.roster(p);
        return roster.active.containsKey(p.getUUID()) && roster.allowed(p.getUUID(), right) && p.isAlive() && !p.isSpectator() && !DownedManager.isDowned((Player)p);
    }

    public static boolean hasTreatmentRank(ServerPlayer p) {
        if (p == null || p.server == null || !p.server.isSameThread()) {
            return false;
        }
        MedicalRoster roster = MedicalService.roster(p);
        MedicalRoster.Member member = roster.members.get(p.getUUID());
        return member != null && member.rank > 0 && roster.allowed(p.getUUID(), MedicalRoster.Right.TREAT);
    }

    static boolean tablet(ServerPlayer p) {
        return p.getInventory().items.stream().anyMatch(stack -> stack.is((Item)ModItems.MEDICAL_TABLET.get())) || p.getOffhandItem().is((Item)ModItems.MEDICAL_TABLET.get());
    }

    static boolean medicalMember(ServerPlayer p) {
        MedicalRoster.Member member = MedicalService.roster((ServerPlayer)p).members.get(p.getUUID());
        return MedicalService.tablet(p) && member != null && member.rank > 0 && !DownedManager.isDowned((Player)p) && !p.isSpectator();
    }

    static boolean accessible(ServerPlayer p) {
        return p.isAlive() && !p.isSpectator() && (MedicalService.medicalMember(p) || MedicalOperations.operator(p));
    }

    static boolean canManageStaff(ServerPlayer p, MedicalRoster r) {
        return MedicalOperations.operator(p) || r.allowed(p.getUUID(), MedicalRoster.Right.STAFF);
    }

    static void recruitPlayer(ServerPlayer actor, ServerPlayer target, Session s) {
        MedicalRoster r = MedicalService.roster(actor);
        long now = System.currentTimeMillis();
        String author = actor.getScoreboardName();
        MedicalRoster.Member existing = r.members.get(target.getUUID());
        if (existing != null && existing.rank > 0) {
            throw new IllegalArgumentException("Jucatorul face deja parte din personalul medical.");
        }
        r.assign(target.getUUID(), target.getScoreboardName(), 1, author, now);
        MedicalService.issueTablet(target);
        MedicalData.get(target.server).setDirty();
        target.displayClientMessage((Component)Component.literal((String)("\u00a7aAi fost recrutat in cadrul Spitalului (Paramedic) de catre " + author + "!")), false);
        if (s != null) {
            s.person = target.getUUID();
            s.filter = "";
            s.feedback = "Jucatorul " + target.getScoreboardName() + " a fost recrutat ca Paramedic.";
        }
    }

    public static void open(ServerPlayer p) {
        if (!MedicalService.accessible(p)) {
            p.displayClientMessage((Component)Component.literal((String)"Tableta este rezervata personalului medical."), true);
            return;
        }
        Session session = new Session(p.getUUID());
        sessions.put(p.getUUID(), session);
        MedicalService.send(p, session, true, "");
    }

    private static void send(ServerPlayer p, Session s, boolean open, String message) {
        MedicalPackets.View view = MedicalService.build(p, s);
        view.message = message;
        view.token = s.token;
        ModNetwork.sendToPlayer(new MedicalPackets.State(open, MedicalData.JSON.toJson(view)), p);
    }

    static MedicalPackets.View build(ServerPlayer p, Session s) {
        UUID id = p.getUUID();
        MedicalRoster r = MedicalService.roster(p);
        long now = System.currentTimeMillis();
        MedicalPackets.View v = new MedicalPackets.View();
        boolean member = MedicalService.medicalMember(p);
        boolean operator = MedicalOperations.operator(p);
        if (member) {
            MedicalService.tab(v, MedicalPackets.Page.SHIFT, "Tura mea");
        }
        if (member && MedicalService.working(p, MedicalRoster.Right.DISPATCH)) {
            MedicalService.tab(v, MedicalPackets.Page.DISPATCH, "Dispecerat 112");
            MedicalService.tab(v, MedicalPackets.Page.CREWS, "Echipaje");
        }
        if (member || operator) {
            MedicalService.tab(v, MedicalPackets.Page.STAFF, "Personal");
        }
        if ((member || operator) && (s.page == MedicalPackets.Page.STAFF || s.page == MedicalPackets.Page.WEEK || s.page == MedicalPackets.Page.PAY)) {
            v.subpages.add(new MedicalPackets.Choice("tab/STAFF", "Personal"));
            v.subpages.add(new MedicalPackets.Choice("tab/WEEK", "Raport"));
            v.subpages.add(new MedicalPackets.Choice("tab/PAY", "Salarii"));
        }
        if (member && r.allowed(id, MedicalRoster.Right.CONFIG) || operator) {
            MedicalService.tab(v, MedicalPackets.Page.RANKS, "Administrare");
        }
        MedicalOperations.tabs(p, v, member);
        if (Stream.concat(v.tabs.stream(), v.subpages.stream()).noneMatch(c -> c.key().equals("tab/" + String.valueOf(s.page)))) {
            MedicalPackets.Page page = s.page = member ? MedicalPackets.Page.SHIFT : MedicalPackets.Page.CONTROL;
        }
        if (MedicalOperations.isPage(s.page)) {
            v.page = s.page;
            MedicalOperations.view(p, s, v);
            return v;
        }
        if (!r.members.containsKey(s.person) || !MedicalService.canManageStaff(p, r) && (s.page != MedicalPackets.Page.PAY || !operator && !r.allowed(id, MedicalRoster.Right.PAYROLL))) {
            UUID uUID = s.person = r.members.containsKey(id) ? id : r.members.keySet().stream().findFirst().orElse(id);
        }
        if (s.page == MedicalPackets.Page.PAY && !operator && !r.allowed(id, MedicalRoster.Right.PAYROLL)) {
            s.person = id;
        }
        r.checkpoint(s.person, now);
        MedicalRoster.Member person = r.members.get(s.person);
        MedicalRoster.Rank rank = person != null ? r.ranks.get(person.rank) : null;
        MedicalRoster.Week week = r.week(s.person, s.week);
        v.page = s.page;
        switch (s.page) {
            case SHIFT: {
                s.person = id;
                MedicalRoster.Member self = r.members.get(id);
                v.title = self != null ? self.name : p.getScoreboardName();
                v.lines.add(self != null && r.ranks.containsKey(self.rank) ? r.ranks.get(Integer.valueOf((int)self.rank)).name : "In afara factiunii");
                boolean active = r.active.containsKey(id);
                v.lines.add(active ? "In tura" : "In afara turei");
                r.checkpoint(id, now);
                v.lines.add("Saptamana curenta: " + MedicalService.duration(r.week(id, MedicalRoster.monday(MedicalRoster.date(now))).millis()));
                if (MedicalService.working(p, MedicalRoster.Right.TREAT)) {
                    for (ServerPlayer patient : p.serverLevel().getEntitiesOfClass(ServerPlayer.class, p.getBoundingBox().inflate(3.0), victim -> DownedManager.isDowned((Player)victim) && p.distanceToSqr((Entity)victim) <= 9.0 && p.hasLineOfSight((Entity)victim))) {
                        v.button("exam/" + String.valueOf(patient.getUUID()), "Examineaza " + patient.getScoreboardName());
                        if (!patient.getUUID().equals(s.examined)) continue;
                        MedicalCare.treatmentButtons(p, patient, v);
                        CompoundTag state = patient.getPersistentData();
                        v.lines.add(patient.getScoreboardName() + " / " + (MedicalCare.conscious((Player)patient) ? "Ranit constient" : "Critic"));
                        v.lines.add(state.getBoolean("eutility.is_stabilized") ? "Stabilizat" : "Nestabilizat");
                        v.lines.add("Timp ramas: " + state.getInt("eutility.bleedout_time") + " s");
                    }
                }
                if (!active && !r.allowed(id, MedicalRoster.Right.CLOCK)) break;
                v.button(active ? "off" : "on", active ? "Ies din tura" : "Intru in tura");
                break;
            }
            case STAFF: 
            case WEEK: 
            case PAY: {
                boolean directory;
                directory = s.page == MedicalPackets.Page.PAY ? operator || r.allowed(id, MedicalRoster.Right.PAYROLL) : (MedicalService.canManageStaff(p, r));
                if (directory) {
                    List<Map.Entry<UUID, MedicalRoster.Member>> matches = r.members.entrySet().stream().filter(e -> (((MedicalRoster.Member)e.getValue()).rank > 0 || s.page == MedicalPackets.Page.PAY) && ((MedicalRoster.Member)e.getValue()).name.toLowerCase(Locale.ROOT).contains(s.filter)).sorted(Comparator.comparing(e -> ((MedicalRoster.Member)e.getValue()).name)).toList();
                    s.offset = Math.min(s.offset, Math.max(0, (matches.size() - 1) / 20 * 20));
                    matches.stream().skip(s.offset).limit(20L).forEach(e -> {
                        String key = "person/" + String.valueOf(e.getKey());
                        MedicalRoster.Rank grade = r.ranks.get(((MedicalRoster.Member)e.getValue()).rank);
                        v.row(key, ((MedicalRoster.Member)e.getValue()).name);
                        v.cards.put(key, new MedicalPackets.DirectoryCard((UUID)e.getKey(), ((MedicalRoster.Member)e.getValue()).name, grade == null ? "Fost membru" : grade.name, r.active.containsKey(e.getKey()) ? "In tura" : "In afara turei"));
                    });
                    if (s.offset > 0) {
                        v.row("prev", "< Pagina");
                    }
                    if (s.offset + 20 < matches.size()) {
                        v.row("next", "Pagina >");
                    }
                    v.selected = "person/" + String.valueOf(s.person);
                    v.hint = "Nume jucator (recrutare / cautare)";
                    v.button("search", "Cauta");
                }
                if (person != null) {
                    v.title = person.name;
                    v.selected = "person/" + String.valueOf(s.person);
                    v.cards.putIfAbsent(v.selected, new MedicalPackets.DirectoryCard(s.person, person.name, rank == null ? "Fost membru" : rank.name, r.active.containsKey(s.person) ? "In tura" : "In afara turei"));
                    v.lines.add(rank == null ? "Fost membru" : rank.name);
                    if (s.page == MedicalPackets.Page.STAFF) {
                        v.lines.add(r.active.containsKey(s.person) ? "In tura" : "In afara turei");
                        int count = 0;
                        for (int i2 = r.audit.size() - 1; i2 >= 0 && count < 3; --i2) {
                            MedicalRoster.Audit event = r.audit.get(i2);
                            if (!s.person.equals(event.subject())) continue;
                            v.lines.add(String.valueOf(MedicalRoster.date(event.at())) + " / " + event.author() + " / " + event.change());
                            ++count;
                        }
                    }
                } else {
                    v.title = "Personal Medical";
                    v.lines.add("Niciun membru inregistrat in spital.");
                    v.lines.add("Introdu numele unui jucator pentru recrutare.");
                }
                if (s.page == MedicalPackets.Page.STAFF) {
                    if (!directory) break;
                    v.button("hire", "Recruteaza");
                    if (person == null) break;
                    ServerPlayer online = p.server.getPlayerList().getPlayer(s.person);
                    if (online != null && person.rank > 0 && (operator || r.canAssign(id, s.person, person.rank)) && !MedicalService.tablet(online)) {
                        v.button("reissue/" + String.valueOf(s.person), "Reemite tableta");
                    }
                    for (int i3 : r.ranks.keySet()) {
                        if (!operator && !r.canAssign(id, s.person, i3) || person.rank == i3) continue;
                        v.button("assign/" + i3, r.ranks.get(Integer.valueOf((int)i3)).name);
                    }
                    if (!operator && !r.canAssign(id, s.person, 0) || person.rank <= 0) break;
                    v.button("assign/0", "Concediaza");
                    break;
                }
                v.lines.add("Saptamana " + String.valueOf(s.week));
                v.lines.add("Pontaj: " + MedicalService.duration(week.millis()) + " / " + week.target() + " h");
                if (s.person.equals(id) || r.allowed(id, MedicalRoster.Right.PAYROLL) || operator) {
                    v.lines.add("Salariu: " + week.amount() + " lei   Bonus: " + week.bonus() + " lei");
                }
                if (s.page == MedicalPackets.Page.WEEK && person != null) {
                    person.days.subMap(s.week.toString(), true, s.week.plusWeeks(1L).toString(), false).forEach((day, total) -> v.lines.add(day + "   " + MedicalService.duration(total.millis)));
                }
                if (s.page == MedicalPackets.Page.PAY) {
                    MedicalPayroll.view(p, s, v);
                }
                v.button("week-", "< Saptamana");
                if (!s.week.isBefore(MedicalRoster.monday(MedicalRoster.date(now)))) break;
                v.button("week+", "Saptamana >");
                break;
            }
            case RANKS: {
                MedicalRoster.Rank current = r.ranks.get(s.rank);
                r.ranks.forEach((i, grade) -> v.row("rank/" + i, grade.name));
                v.selected = "rank/" + s.rank;
                v.title = current.name;
                v.rankForm = new MedicalPackets.RankForm(current.name, r.order(s.rank), current.rate, current.targetHours, current.bonus, current.rights);
                v.lines.add("Grad #" + s.rank + " / Nivel " + r.order(s.rank) + "   Tarif: " + current.rate + " lei/h");
                v.lines.add("Tinta: " + current.targetHours + " h   Bonus: " + current.bonus + " lei");
                v.lines.add("Drepturi: " + String.valueOf(current.rights));
                v.lines.add("Grila: lei/ora, ore tinta si bonus in lei (separate prin spatii)");
                v.hint = "Nume, nivel sau grila";
                MedicalService.rankButtons(v, r, id, s.rank, p.hasPermissions(3));
                break;
            }
        }
        MedicalDispatch.view(p, s, v);
        MedicalTransport.view(p, v);
        return v;
    }

    static void rankButtons(MedicalPackets.View v, MedicalRoster roster, UUID actor, int selected, boolean admin) {
        boolean lower;
        int actorRank = roster.rankOf(actor);
        int ceiling = roster.order(actorRank);
        lower = roster.order(selected) < ceiling;
        if (roster.ranks.size() < 32 && ceiling > 1 && roster.allowed(actor, MedicalRoster.Right.CONFIG)) {
            v.button("newRank", "Grad nou");
        }
        if (admin || lower || selected == actorRank) {
            v.hint = "Nume sau grila (ex. 100 8 250)";
            v.button("rename", "Nume grad");
            v.button("grid", "Salveaza grila");
            if (admin || lower) {
                if (selected != 4 && ceiling > 1) {
                    v.button("order", "Nivel ierarhic");
                }
                for (MedicalRoster.Right right : MedicalRoster.Right.values()) {
                    if (!admin && !roster.allowed(actor, right)) continue;
                    boolean granted = roster.ranks.get(Integer.valueOf((int)selected)).rights.contains(right);
                    v.button((granted ? "revoke/" : "grant/") + String.valueOf(right), (granted ? "- " : "+ ") + right.label());
                }
            }
        }
    }

    static void tab(MedicalPackets.View v, MedicalPackets.Page page, String title) {
        v.tabs.add(new MedicalPackets.Choice("tab/" + String.valueOf(page), title));
    }

    static String duration(long millis) {
        return millis / 3600000L + " h " + millis / 60000L % 60L + " min";
    }

    static void request(ServerPlayer p, MedicalPackets.Request req) {
        if ("sos".equals(req.action()) && DownedManager.isDowned((Player)p)) {
            long tick = p.level().getGameTime();
            if (tick >= p.getPersistentData().getLong("MedicalNextSOS") || p.getPersistentData().getLong("MedicalNextSOS") > tick + 100L) {
                p.getPersistentData().putLong("MedicalNextSOS", tick + 100L);
                MedicalDispatch.alert(p);
            }
            return;
        }
        if ("open".equals(req.action()) && req.token() == 0L && req.input().isEmpty()) {
            long next;
            long tick = p.level().getGameTime();
            if (tick < (next = p.getPersistentData().getLong("MedicalNextOpen")) && next <= tick + 10L) {
                return;
            }
            p.getPersistentData().putLong("MedicalNextOpen", tick + 10L);
            MedicalService.open(p);
            return;
        }
        Session s = sessions.get(p.getUUID());
        if (s == null) {
            return;
        }
        if ("close".equals(req.action()) && s.token == req.token()) {
            sessions.remove(p.getUUID());
            return;
        }
        if (!MedicalService.accessible(p)) {
            sessions.remove(p.getUUID());
            ModNetwork.sendToPlayer(new MedicalPackets.State(false, ""), p);
            return;
        }
        if (req.token() != s.token || s.lastTick == (long)p.server.getTickCount()) {
            return;
        }
        s.lastTick = p.server.getTickCount();
        if ("refresh".equals(req.action())) {
            MedicalService.send(p, s, false, "");
            return;
        }
        MedicalPackets.View v = MedicalService.build(p, s);
        String key = req.action();
        String input = req.input().strip();
        if (!v.offers(key)) {
            MedicalService.send(p, s, false, "Actiunea nu mai este disponibila.");
            return;
        }
        ++s.token;
        try {
            MedicalService.act(p, s, key, input);
            MedicalData.get(p.server).setDirty();
            if (sessions.containsKey(p.getUUID())) {
                String feedback = s.feedback;
                s.feedback = "";
                MedicalService.send(p, s, false, feedback);
            }
        }
        catch (UncheckedIOException e) {
            EUtility.LOGGER.error("Medical MDT storage", (Throwable)e);
            MedicalService.send(p, s, false, "Punctele de spital nu au putut fi salvate.");
        }
        catch (IllegalArgumentException e) {
            String msg = e.getMessage();
            MedicalService.send(p, s, false, msg != null && !msg.isBlank() ? msg : (key.equals("findTarget") ? "Jucatorul trebuie sa fie conectat." : "Valoare sau actiune invalida."));
        }
    }

    private static void act(ServerPlayer p, Session s, String key, String input) {
        MedicalRoster r = MedicalService.roster(p);
        UUID id = p.getUUID();
        long now = System.currentTimeMillis();
        String author = p.getScoreboardName();
        if (key.startsWith("grant/") || key.startsWith("revoke/")) {
            String[] access = key.split("/");
            key = access[0];
            input = access[1];
        }
        if (key.startsWith("tab/")) {
            s.page = MedicalPackets.Page.valueOf(key.substring(4));
            s.offset = 0;
            s.pendingRemoval = "";
        } else if (MedicalOperations.isPage(s.page)) {
            MedicalOperations.action(p, s, key, input);
        } else if (key.startsWith("aid/")) {
            MedicalCare.startFromTablet(p, key, s.examined);
        } else if (key.startsWith("person/")) {
            s.person = UUID.fromString(key.substring(7));
        } else if (key.startsWith("exam/")) {
            s.examined = UUID.fromString(key.substring(5));
            ServerPlayer patient = p.server.getPlayerList().getPlayer(s.examined);
            if (patient != null) {
                MedicalTransport.record(p, patient, MedicalCare.conscious((Player)patient) ? "Examinat: constient" : "Examinat: critic");
            }
        } else if (key.startsWith("rank/")) {
            s.rank = Integer.parseInt(key.substring(5));
        } else if (key.startsWith("pull/") || key.startsWith("brake/") || key.startsWith("doorsOpen/") || key.startsWith("doorsClose/") || key.startsWith("lift/") || key.startsWith("load/") || key.startsWith("extract/") || key.startsWith("handover/")) {
            MedicalTransport.action(p, key);
        } else if (key.startsWith("pay/") || key.startsWith("confirm/")) {
            MedicalPayroll.action(p, s, key, input);
        } else if (key.startsWith("reissue/")) {
            ServerPlayer target = p.server.getPlayerList().getPlayer(s.person);
            if (target == null || !key.equals("reissue/" + String.valueOf(s.person))) {
                throw new IllegalArgumentException();
            }
            MedicalService.replaceTablet(p, target);
        } else if (key.startsWith("assign/")) {
            int rank = Integer.parseInt(key.substring(7));
            MedicalRoster.Member target = r.members.get(s.person);
            if (target != null && (MedicalOperations.operator(p) || r.canAssign(id, s.person, rank))) {
                if (rank == 0 || !r.ranks.get(Integer.valueOf((int)rank)).rights.contains(MedicalRoster.Right.CLOCK) || !r.ranks.get(Integer.valueOf((int)rank)).rights.contains(MedicalRoster.Right.DISPATCH)) {
                    MedicalData.get((MinecraftServer)p.server).dispatch.leave(s.person);
                }
                r.assign(s.person, target.name, rank, author, now);
                s.feedback = rank == 0 ? "Jucatorul " + target.name + " a fost concediat." : "Gradul jucatorului " + target.name + " a fost actualizat.";
            }
        } else {
            switch (key) {
                case "on": {
                    MedicalClaimBridge.ensureRegistered();
                    r.open(id, now);
                    break;
                }
                case "off": {
                    MedicalService.endShift(p);
                    break;
                }
                case "search": {
                    s.filter = input.toLowerCase(Locale.ROOT);
                    s.offset = 0;
                    break;
                }
                case "prev": {
                    s.offset = Math.max(0, s.offset - 20);
                    break;
                }
                case "next": {
                    s.offset += 20;
                    break;
                }
                case "week-": {
                    s.week = s.week.minusWeeks(1L);
                    break;
                }
                case "week+": {
                    s.week = s.week.plusWeeks(1L);
                    break;
                }
                case "hire": 
                case "recruit": {
                    boolean canRecruit;
                    if (input.isBlank()) {
                        throw new IllegalArgumentException("Introdu numele unui jucator pentru recrutare.");
                    }
                    ServerPlayer target = p.server.getPlayerList().getPlayerByName(input);
                    if (target == null) {
                        throw new IllegalArgumentException("Jucatorul '" + input + "' nu este conectat.");
                    }
                    if (target.getUUID().equals(id)) {
                        throw new IllegalArgumentException("Nu te poti recruta pe tine insuti.");
                    }
                    MedicalRoster.Member existing = r.members.get(target.getUUID());
                    if (existing != null && existing.rank > 0) {
                        throw new IllegalArgumentException("Jucatorul " + target.getScoreboardName() + " face deja parte din personal.");
                    }
                    canRecruit = MedicalOperations.operator(p) || r.canAssign(id, target.getUUID(), 1);
                    if (!canRecruit) {
                        throw new IllegalArgumentException("Nu ai permisiunea de a recruta jucatori.");
                    }
                    MedicalService.recruitPlayer(p, target, s);
                    break;
                }
                case "newRank": {
                    s.rank = r.newRank(id, input);
                    r.audit.add(new MedicalRoster.Audit(now, author, "Grad nou #" + s.rank + " " + input));
                    break;
                }
                case "rename": 
                case "grid": 
                case "grant": 
                case "revoke": 
                case "order": {
                    MedicalRoster.Rank rank = r.ranks.get(s.rank);
                    switch (key) {
                        case "rename": {
                            if (input.isBlank() || input.length() > 32 || input.chars().anyMatch(Character::isISOControl)) {
                                throw new IllegalArgumentException();
                            }
                            rank.name = input;
                            break;
                        }
                        case "order": {
                            int level = Integer.parseInt(input);
                            if (level < 1 || level >= r.order(r.rankOf(id)) || level >= r.order(4)) {
                                throw new IllegalArgumentException();
                            }
                            rank.order = level;
                            break;
                        }
                        case "grid": {
                            String[] parts = input.split("\\s+");
                            if (parts.length != 3) {
                                throw new IllegalArgumentException();
                            }
                            int rate = Integer.parseInt(parts[0]);
                            int hours = Integer.parseInt(parts[1]);
                            int bonus = Integer.parseInt(parts[2]);
                            if (rate < 0 || rate > 1000000 || hours < 0 || hours > 168 || bonus < 0 || bonus > 100000000) {
                                throw new IllegalArgumentException();
                            }
                            r.active.keySet().forEach(m -> r.checkpoint((UUID)m, now));
                            rank.rate = rate;
                            rank.targetHours = hours;
                            rank.bonus = bonus;
                            break;
                        }
                        default: {
                            MedicalRoster.Right right = MedicalRoster.Right.valueOf(input.toUpperCase(Locale.ROOT));
                            if (!r.allowed(id, right) && !p.hasPermissions(3)) {
                                throw new IllegalArgumentException();
                            }
                            if (key.equals("grant")) {
                                rank.rights.add(right);
                                break;
                            }
                            rank.rights.remove(right);
                            if (right != MedicalRoster.Right.CLOCK && right != MedicalRoster.Right.DISPATCH) break;
                            for (UUID m2 : List.copyOf(r.active.keySet())) {
                                if (r.members.get(m2).rank != s.rank) continue;
                                MedicalData.get((MinecraftServer)p.server).dispatch.leave(m2);
                                if (right != MedicalRoster.Right.CLOCK) continue;
                                r.close(m2, now);
                            }
                        }
                    }
                    r.audit.add(new MedicalRoster.Audit(now, author, key + " #" + s.rank + " " + input));
                    break;
                }
                default: {
                    MedicalDispatch.action(p, s, key, input);
                }
            }
        }
    }

    static void closeAfterTreatmentStart(ServerPlayer p) {
        if (sessions.remove(p.getUUID()) != null) {
            ModNetwork.sendToPlayer(new MedicalPackets.State(false, ""), p);
        }
    }

    public static void endShift(ServerPlayer p) {
        MedicalData data = MedicalData.get(p.server);
        if (data.roster.active.containsKey(p.getUUID())) {
            DownedManager.cleanHelpInteractionsOnDisconnect(p.getUUID(), p.getId(), p.server);
            data.dispatch.leave(p.getUUID());
            data.roster.close(p.getUUID(), System.currentTimeMillis());
            data.setDirty();
        }
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent e) {
        Player player = e.getEntity();
        if (player instanceof ServerPlayer) {
            ServerPlayer p = (ServerPlayer)player;
            sessions.remove(p.getUUID());
            MedicalService.endShift(p);
        }
    }

    @SubscribeEvent
    public static void stop(ServerStoppingEvent e) {
        e.getServer().getPlayerList().getPlayers().forEach(MedicalService::endShift);
        sessions.clear();
        MedicalTransport.clearAllTransitions();
    }

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.getServer().getTickCount() % 100 != 0) {
            return;
        }
        MedicalData d = MedicalData.get(e.getServer());
        if (!d.roster.active.isEmpty()) {
            d.setDirty();
        }
    }

    static void replaceTablet(ServerPlayer actor, ServerPlayer target) {
        MedicalRoster r = MedicalService.roster(actor);
        MedicalRoster.Member member = r.members.get(target.getUUID());
        if (member == null || member.rank <= 0 || MedicalService.tablet(target) || !actor.hasPermissions(2) && !r.canAssign(actor.getUUID(), target.getUUID(), member.rank)) {
            throw new IllegalArgumentException();
        }
        if (target.getInventory().getFreeSlot() < 0) {
            throw new IllegalArgumentException();
        }
        member.tabletIssued = false;
        MedicalService.issueTablet(target);
        r.audit.add(new MedicalRoster.Audit(System.currentTimeMillis(), actor.getScoreboardName(), "Tableta reemisa", target.getUUID()));
    }

    private static void issueTablet(ServerPlayer p) {
        MedicalRoster.Member member = MedicalService.roster((ServerPlayer)p).members.get(p.getUUID());
        if (member.tabletIssued) {
            return;
        }
        member.tabletIssued = true;
        ItemStack tablet = new ItemStack((ItemLike)ModItems.MEDICAL_TABLET.get());
        if (!p.getInventory().contains(tablet)) {
            p.getInventory().placeItemBackInInventory(tablet);
        }
    }

    private static int appoint(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer target = EntityArgument.getPlayer(ctx, (String)"jucator");
        MedicalService.appointDirector(target, ((CommandSourceStack)ctx.getSource()).getTextName());
        ((CommandSourceStack)ctx.getSource()).sendSuccess(() -> Component.literal((String)("Director medical: " + target.getScoreboardName())), true);
        return 1;
    }

    static void appointDirector(ServerPlayer target, String author) {
        MedicalService.roster(target).assign(target.getUUID(), target.getScoreboardName(), 4, author, System.currentTimeMillis());
        MedicalService.issueTablet(target);
        MedicalData.get(target.server).setDirty();
    }

    private static int openRespawnAdmin(CommandContext<CommandSourceStack> ctx) {
        try {
            ServerPlayer player = ((CommandSourceStack)ctx.getSource()).getPlayerOrException();
            if (!MedicalOperations.operator(player)) {
                ((CommandSourceStack)ctx.getSource()).sendFailure((Component)Component.literal((String)"Nu ai permisiunea sa deschizi meniul admin medical."));
                return 0;
            }
            ModNetwork.sendToPlayer(new MedicalPackets.RespawnAdminState(MedicalCare.respawnMinutesWithMedics(), MedicalCare.respawnMinutesWithoutMedics(), MedicalCare.earlyRespawnWindowMinutes()), player);
            return 1;
        }
        catch (Exception e) {
            ((CommandSourceStack)ctx.getSource()).sendFailure((Component)Component.literal((String)"Aceasta comanda poate fi rulata doar de catre jucatori."));
            return 0;
        }
    }

    private static boolean canAccessInsuranceCommand(CommandSourceStack s) {
        if (s.hasPermission(2)) {
            return true;
        }
        Entity entity = s.getEntity();
        if (entity instanceof ServerPlayer) {
            ServerPlayer p = (ServerPlayer)entity;
            if (MedicalOperations.operator(p)) {
                return true;
            }
            MedicalRoster.Member m = MedicalService.roster((ServerPlayer)p).members.get(p.getUUID());
            return m != null && m.rank > 0 && !DownedManager.isDowned((Player)p);
        }
        return false;
    }

    private static int issueInsurance(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer target = EntityArgument.getPlayer(ctx, (String)"jucator");
        ItemStack stack = MedicalInsuranceItem.createIssuedStack((Item)ModItems.ASIGURARE_MEDICALA.get(), (Player)target, MedicalInsuranceItem.currentDate());
        target.getInventory().placeItemBackInInventory(stack);
        String expiry = stack.hasTag() ? stack.getTag().getString("ExpiryDate") : "";
        MedicalRoster r = MedicalService.roster(target);
        r.audit.add(new MedicalRoster.Audit(System.currentTimeMillis(), ((CommandSourceStack)ctx.getSource()).getTextName(), "Asigurare medicala emisa", target.getUUID()));
        MedicalData.get(target.server).setDirty();
        ((CommandSourceStack)ctx.getSource()).sendSuccess(() -> Component.literal((String)("Asigurare medicala emisa pentru " + target.getScoreboardName() + " (expira la " + expiry + ").")), true);
        target.displayClientMessage((Component)Component.literal((String)("\u00a7a[Asigurare Medicala] Ai primit o asigurare medicala valabila 30 de zile (expira la " + expiry + ").")), false);
        return 1;
    }

    private static int checkInsurance(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        String msg;
        ServerPlayer target = EntityArgument.getPlayer(ctx, (String)"jucator");
        MedicalInsuranceItem.InsuranceCheckResult res = MedicalInsuranceItem.inspectPlayerInsurance((Player)target, MedicalInsuranceItem.currentDate());
        String name = target.getScoreboardName();
        if (res.valid()) {
            String days = res.daysRemaining() == 1L ? "1 zi" : res.daysRemaining() + " zile";
            msg = "\u00a7a[Asigurare] \u00a7f" + name + " \u00a7aare asigurare VALIDA pana la \u00a7e" + res.expiryDate() + " \u00a7a(" + days + " ramase)" + (res.inWallet() ? " \u00a77[in portofel]" : "") + ".";
        } else {
            msg = res.expired() ? "\u00a7c[Asigurare] \u00a7f" + name + " \u00a7care o asigurare EXPIRATA la \u00a7e" + res.expiryDate() + "\u00a7c." : (res.wrongOwner() ? "\u00a7c[Asigurare] \u00a7f" + name + " \u00a7cdetine o asigurare emisa pe alt titular (\u00a7f" + res.ownerName() + "\u00a7c)." : (res.found() ? "\u00a7e[Asigurare] \u00a7f" + name + " \u00a7eare un card neactivat." : "\u00a7c[Asigurare] \u00a7f" + name + " \u00a7cNU detine o asigurare medicala."));
        }
        ((CommandSourceStack)ctx.getSource()).sendSuccess(() -> Component.literal((String)msg), false);
        return res.valid() ? 1 : 0;
    }

    @SubscribeEvent
    public static void serverStarted(ServerStartedEvent event) {
        MedicalClaimBridge.registerIfBukkitPresent();
    }

    @SubscribeEvent
    public static void commands(RegisterCommandsEvent e) {
        RequiredArgumentBuilder appoint = (RequiredArgumentBuilder)Commands.argument((String)"jucator", (ArgumentType)EntityArgument.player()).executes(MedicalService::appoint);
        LiteralArgumentBuilder command = Commands.literal((String)"medici");
        e.getDispatcher().register((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)command.then(((LiteralArgumentBuilder)Commands.literal((String)"director").requires(s -> s.hasPermission(3))).then((ArgumentBuilder)appoint))).then(((LiteralArgumentBuilder)Commands.literal((String)"admin").requires(s -> {
            ServerPlayer p;
            Entity patt40675$temp = s.getEntity();
            return patt40675$temp instanceof ServerPlayer && MedicalOperations.operator(p = (ServerPlayer)patt40675$temp);
        })).executes(MedicalService::openRespawnAdmin))).then(((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal((String)"asigurare").requires(MedicalService::canAccessInsuranceCommand)).then(Commands.literal((String)"emite").then(Commands.argument((String)"jucator", (ArgumentType)EntityArgument.player()).executes(MedicalService::issueInsurance)))).then(Commands.literal((String)"verifica").then(Commands.argument((String)"jucator", (ArgumentType)EntityArgument.player()).executes(MedicalService::checkInsurance)))));
    }

    static class Session {
        MedicalPackets.Page page = MedicalPackets.Page.SHIFT;
        UUID person;
        UUID incident;
        UUID examined;
        UUID crewSelection;
        String crewFilter = "";
        String dispatchFilter = "all";
        int rank = 1;
        int offset;
        UUID operatorTarget;
        UUID vehicle;
        UUID hospital;
        String pendingRemoval = "";
        LocalDate week = MedicalRoster.monday(MedicalRoster.date(System.currentTimeMillis()));
        MedicalPayroll.ScreenState pay = new MedicalPayroll.ScreenState();
        String filter = "";
        String feedback = "";
        long token = new Random().nextLong();
        long lastTick = -1L;

        Session(UUID person) {
            this.person = person;
        }
    }
}
