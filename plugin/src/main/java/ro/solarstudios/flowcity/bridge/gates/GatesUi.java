package ro.solarstudios.flowcity.bridge.gates;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import ro.solarstudios.flowcity.bridge.fjobs.FJobDef;
import ro.solarstudios.flowcity.bridge.fjobs.FJobsModule;
import ro.solarstudios.flowcity.bridge.items.FlowCityItemActions;
import ro.solarstudios.flowcity.bridge.items.ItemKit;
import ro.solarstudios.flowcity.bridge.items.Panel;

/**
 * Interfata portilor, in stilul FlowCity: panourile generice "itemfx" ale modului (plat, portocaliu/grafit, FUi - nu ecran vanilla).
 * Fiecare buton ajunge pe server ca (id panou, id buton); panoul si butonul sunt validate de framework, iar AICI se reverifica de fiecare data
 * rolul (proprietar / titular casa / electrician / staff), distanta si starea portii. Clientul nu trimite niciodata un ID de poarta de incredere.
 */
public final class GatesUi {
    private static final String H = "_gates";
    private static final SimpleDateFormat WHEN = new SimpleDateFormat("dd/MM HH:mm");

    private final GatesModule m;

    GatesUi(GatesModule m) {
        this.m = m;
    }

    /** Handler-ul panourilor: butoanele ajung in {@link #onPanel}. Fara serial de item (panoul nu depinde de un obiect din inventar). */
    public static final class Handler implements FlowCityItemActions.Handler {
        @Override
        public String id() {
            return H;
        }

        @Override
        public void onPanel(FlowCityItemActions.Ctx c, String panelId, String button) {
            GatesModule gm = GatesModule.instance;
            if (gm != null && gm.guiOk(c.player)) gm.ui.handle(c, panelId, button);
        }
    }

    private void show(Player p, Panel pn) {
        FlowCityItemActions fx = m.fx();
        if (fx != null) fx.openPanel(p, H, pn, null);
    }

    static String when(long ts) {
        if (ts <= 0) return "—";
        synchronized (WHEN) {
            return WHEN.format(new Date(ts));
        }
    }

    private static String tone(Gate g) {
        switch (g.display()) {
            case FAULTY:
                return Panel.BAD;
            case LOCKED:
                return Panel.WARN;
            case OPEN:
                return Panel.OK;
            default:
                return Panel.INFO;
        }
    }

    private static String stateText(Gate g) {
        switch (g.display()) {
            case CLOSED:
                return "ÎNCHISĂ";
            case OPENING:
                return "SE DESCHIDE";
            case OPEN:
                return "DESCHISĂ";
            case CLOSING:
                return "SE ÎNCHIDE";
            case LOCKED:
                return "BLOCATĂ";
            default:
                return "DEFECTĂ";
        }
    }

    // ------------------------------------------------------------------ pagini

    public void openList(Player p) {
        List<Gate> mine = new ArrayList<Gate>();
        for (Gate g : m.reg.all()) if (m.manages(p, g) && (!m.staff(p) || m.reg.isOwner(g, p.getUniqueId().toString()) || m.distance(p, g) < 60)) mine.add(g);
        Panel pn = new Panel("gates:list", "Porțile mele").sub(mine.size() + " porți");
        if (mine.isEmpty()) pn.row("Nicio poartă", "Folosește „Panou poartă” ca să înregistrezi una", Panel.INFO);
        int n = 0;
        for (Gate g : mine) {
            if (n++ >= 12) break;
            pn.row(g.name + " #" + g.id, stateText(g) + (g.faults.isEmpty() ? "" : " · " + g.faults.iterator().next().label), tone(g));
        }
        n = 0;
        for (Gate g : mine) {
            if (n++ >= 12) break;
            pn.button("g:" + g.id, g.name, Panel.OK);
        }
        if (m.staff(p)) pn.button("adm", "Administrare porți", Panel.WARN);
        show(p, pn);
    }

    public void openGate(Player p, int id) {
        Gate g = m.reg.gate(id);
        if (g == null || !m.manages(p, g)) {
            p.sendMessage("§cNu administrezi această poartă.");
            return;
        }
        boolean elec = m.electrician(p) || m.staff(p);
        Panel pn = new Panel("gates:gate:" + id, g.name).sub(g.type.label + " · ID " + g.id);
        pn.row("Proprietar", g.ownerName.isEmpty() ? "—" : g.ownerName, Panel.INFO);
        pn.row("Stare", stateText(g), tone(g));
        pn.row("Telecomenzi / carduri", Integer.toString(m.reg.remotesOf(id).size()), Panel.INFO);
        pn.row("Program acces", g.schedule.describe(), Panel.INFO);
        pn.row("Închidere automată", g.autoCloseSec <= 0 ? "oprită" : g.autoCloseSec + " s", Panel.INFO);
        pn.row("Deschidere din interior", g.insideOpen ? "da" : "nu", Panel.INFO);
        pn.row("Persoane / mașini autorizate", g.users.size() + " / " + (g.carIds.size() + g.plates.size()), Panel.INFO);
        if (g.emergency) pn.row("Mod urgență (manual)", "ACTIV" + (g.emergencyBy.isEmpty() ? "" : " · " + g.emergencyBy), Panel.WARN);
        if (!g.faults.isEmpty()) {
            StringBuilder b = new StringBuilder();
            for (Gate.Fault f : g.faults) {
                if (b.length() > 0) b.append(", ");
                b.append(f.label);
            }
            pn.row("Defecțiuni", b.toString(), Panel.BAD);
        } else {
            pn.row("Defecțiuni", "niciuna", Panel.OK);
        }
        Gate.Hist last = g.history.isEmpty() ? null : g.history.get(g.history.size() - 1);
        pn.row("Ultima acțiune", last == null ? "—" : when(last.at) + " " + last.who, Panel.INFO);
        pn.button("tg", g.motion == Gate.Motion.OPEN ? "Închide" : "Deschide", Panel.OK);
        pn.button("lk", g.locked ? "Deblochează" : "Blochează", Panel.WARN);
        pn.button("rm", "Telecomenzi", Panel.INFO);
        pn.button("pm", "Permisiuni", Panel.INFO);
        pn.button("sc", "Program", Panel.INFO);
        pn.button("hs", "Istoric", Panel.INFO);
        pn.button("ac-", "Auto-închidere −5 s", Panel.INFO);
        pn.button("ac+", "Auto-închidere +5 s", Panel.INFO);
        pn.button("in", "Deschidere din interior", Panel.INFO);
        if (elec) {
            for (Gate.Fault f : g.faults) pn.button("fx:" + f.name(), "Repară: " + f.label, Panel.WARN);
            pn.button("em", g.emergency ? "Oprește modul urgență" : "Mod urgență (manual)", Panel.WARN);
            if (g.emergency) pn.button("mn", "Mișcă manual", Panel.WARN);
        }
        pn.button("bk", "Înapoi", Panel.INFO);
        show(p, pn);
    }

    private void openRemotes(Player p, Gate g) {
        Panel pn = new Panel("gates:remotes:" + g.id, "Telecomenzi · " + g.name);
        List<RemoteRec> rs = m.reg.remotesOf(g.id);
        pn.sub(rs.size() + " asociate");
        if (rs.isEmpty()) pn.row("Nimic asociat", "Ține telecomanda în mână și apasă „Asociază”", Panel.INFO);
        int n = 0;
        for (RemoteRec r : rs) {
            if (n++ >= 12) break;
            pn.row(r.kind.label + " …" + GateRegistry.shortSerial(r.serial), r.ownerName + " · " + (r.kind.isCard() ? "" : r.battery + "% · ") + when(r.lastUse), r.battery <= 15 && !r.kind.isCard() ? Panel.WARN : Panel.INFO);
        }
        n = 0;
        for (RemoteRec r : rs) {
            if (n++ >= 8) break;
            pn.button("rv:" + r.serial, "Șterge …" + GateRegistry.shortSerial(r.serial), Panel.BAD);
        }
        pn.button("as", "Asociază obiectul din mână", Panel.OK);
        pn.button("gb", "Înapoi", Panel.INFO);
        show(p, pn);
    }

    private void openPerm(Player p, Gate g) {
        Panel pn = new Panel("gates:perm:" + g.id, "Permisiuni · " + g.name);
        pn.sub("proprietar: " + g.ownerName);
        List<String> uu = new ArrayList<String>(g.users);
        int n = 0;
        for (String u : uu) {
            if (n++ >= 6) break;
            pn.row("Persoană autorizată", nameOf(u), Panel.INFO);
        }
        if (uu.isEmpty()) pn.row("Persoane autorizate", "niciuna", Panel.INFO);
        pn.row("Mașini autorizate (ID permanent)", g.carIds.isEmpty() ? "niciuna" : g.carIds.toString(), Panel.INFO);
        if (!g.faction.isEmpty()) pn.row("Facțiune", g.faction, Panel.INFO);
        List<GatesModule.SeenVeh> sv = m.seenVehicles(g.id);
        n = 0;
        for (GatesModule.SeenVeh s : sv) {
            if (n++ >= 4) break;
            pn.row("Respinsă recent", (s.plate.isEmpty() ? "mașină" : s.plate) + " #" + s.carId + " · " + when(s.at), Panel.WARN);
        }
        pn.button("ua", "Autorizează jucătorul cel mai apropiat", Panel.OK);
        n = 0;
        for (String u : uu) {
            if (n++ >= 6) break;
            pn.button("ur:" + u, "Scoate " + nameOf(u), Panel.BAD);
        }
        n = 0;
        for (GatesModule.SeenVeh s : sv) {
            if (n++ >= 4) break;
            pn.button("va:" + s.carId, "Autorizează #" + s.carId, Panel.OK);
        }
        n = 0;
        for (int id : g.carIds) {
            if (n++ >= 4) break;
            pn.button("cr:" + id, "Scoate mașina #" + id, Panel.BAD);
        }
        pn.button("gb", "Înapoi", Panel.INFO);
        show(p, pn);
    }

    private void openSched(Player p, Gate g) {
        Panel pn = new Panel("gates:sched:" + g.id, "Program · " + g.name);
        pn.sub(g.schedule.enabled ? "activ" : "oricând");
        pn.row("Acum", g.schedule.describe(), Panel.INFO);
        pn.row("Regulă", "Proprietarul și staff-ul trec oricând; telecomenzile/cardurile/mașinile doar în program", Panel.INFO);
        pn.button("sp:0", "Oricând", Panel.OK);
        pn.button("sp:1", "Zi 07:00-20:00", Panel.INFO);
        pn.button("sp:2", "Noapte 20:00-07:00", Panel.INFO);
        pn.button("sp:3", "Luni-Vineri 08:00-18:00", Panel.INFO);
        pn.button("sp:4", "Weekend 08:00-22:00", Panel.INFO);
        pn.button("gb", "Înapoi", Panel.INFO);
        show(p, pn);
    }

    private void openHist(Player p, Gate g) {
        Panel pn = new Panel("gates:hist:" + g.id, "Istoric · " + g.name).sub(g.history.size() + " înregistrări");
        int from = Math.max(0, g.history.size() - 13);
        for (int i = g.history.size() - 1; i >= from; i--) {
            Gate.Hist h = g.history.get(i);
            pn.row(when(h.at) + " " + h.who, h.what, Panel.INFO);
        }
        if (g.history.isEmpty()) pn.row("Gol", "Nicio acțiune încă", Panel.INFO);
        pn.button("gb", "Înapoi", Panel.INFO);
        show(p, pn);
    }

    public void openCall(Player owner, int callId, Gate g, String callerName) {
        Panel pn = new Panel("gates:call:" + callId, "Interfon · " + g.name).sub(callerName + " sună la poartă");
        pn.row("Poartă", g.name + " #" + g.id, Panel.INFO);
        pn.row("Vizitator", callerName, Panel.INFO);
        pn.button("co", "Deschide poarta", Panel.OK);
        pn.button("cd", "Respinge", Panel.BAD);
        show(owner, pn);
    }

    public void openTickets(Player p) {
        List<GateRegistry.Ticket> ts = m.reg.openTickets();
        Panel pn = new Panel("gates:tickets", "Intervenții porți").sub(ts.size() + " deschise");
        int n = 0;
        for (GateRegistry.Ticket t : ts) {
            if (n++ >= 12) break;
            Gate g = m.reg.gate(t.gate);
            if (g == null) continue;
            int[] c = g.center();
            pn.row("#" + t.id + " " + g.name, t.fault.label + " · " + c[0] + " " + c[1] + " " + c[2], Panel.WARN);
        }
        if (ts.isEmpty()) pn.row("Nicio defecțiune", "Toate porțile funcționează", Panel.OK);
        n = 0;
        for (GateRegistry.Ticket t : ts) {
            if (n++ >= 12) break;
            Gate g = m.reg.gate(t.gate);
            if (g != null) pn.button("tk:" + t.gate, "GPS #" + t.id + " " + t.fault.label, Panel.INFO);
        }
        show(p, pn);
    }

    public void openAdmin(Player p) {
        List<Gate> all = m.reg.all();
        int faulty = 0;
        for (Gate g : all) if (!g.faults.isEmpty()) faulty++;
        Panel pn = new Panel("gates:admin", "Administrare porți").sub(all.size() + " porți");
        pn.row("Defecte", Integer.toString(faulty), faulty > 0 ? Panel.BAD : Panel.OK);
        pn.row("Tichete deschise", Integer.toString(m.reg.openTickets().size()), Panel.INFO);
        int n = 0;
        for (Gate g : all) {
            if (n++ >= 10) break;
            pn.row("#" + g.id + " " + g.name, g.ownerName + " · " + stateText(g), tone(g));
        }
        n = 0;
        for (Gate g : all) {
            if (n++ >= 10) break;
            pn.button("ag:" + g.id, "#" + g.id + " " + g.name, Panel.INFO);
        }
        pn.button("au", "Jurnal de audit", Panel.WARN);
        show(p, pn);
    }

    private void openAdminGate(Player p, Gate g) {
        Panel pn = new Panel("gates:agate:" + g.id, "ADMIN · " + g.name).sub(g.type.label + " · ID " + g.id);
        pn.row("Proprietar", g.ownerName, Panel.INFO);
        pn.row("Stare", stateText(g), tone(g));
        pn.row("Lume / loc", g.world + " " + g.center()[0] + " " + g.center()[1] + " " + g.center()[2], Panel.INFO);
        pn.row("Telecomenzi", Integer.toString(m.reg.remotesOf(g.id).size()), Panel.INFO);
        pn.row("Defecțiuni", g.faults.isEmpty() ? "niciuna" : g.faults.toString(), g.faults.isEmpty() ? Panel.OK : Panel.BAD);
        pn.row("Blocată / urgență", g.locked + " / " + g.emergency, Panel.INFO);
        pn.button("fo", "Forțează DESCHISĂ", Panel.WARN);
        pn.button("fc", "Forțează ÎNCHISĂ", Panel.WARN);
        pn.button("ul", "Deblochează / recuperează", Panel.OK);
        for (Gate.Fault f : Gate.Fault.values()) pn.button("rz:" + f.name(), "Declanșează: " + f.label, Panel.INFO);
        pn.button("ow", "Proprietar = jucătorul apropiat", Panel.WARN);
        pn.button("tp", "Teleportează-mă acolo", Panel.INFO);
        pn.button("dl", "Șterge poarta", Panel.BAD);
        pn.button("bk", "Înapoi", Panel.INFO);
        show(p, pn);
    }

    private void openAudit(Player p) {
        Panel pn = new Panel("gates:audit", "Jurnal de audit porți");
        for (GateRegistry.Audit a : m.reg.recentAudit(13)) pn.row(when(a.at) + " " + a.who, a.action + (a.gate > 0 ? " #" + a.gate : "") + " " + a.detail, Panel.INFO);
        pn.button("adm", "Înapoi", Panel.INFO);
        show(p, pn);
    }

    private void confirmDelete(Player p, Gate g) {
        Panel pn = new Panel("gates:del:" + g.id, "Ștergi poarta?").sub(g.name);
        pn.row("Atenție", "Se șterg asocierile; blocurile rămân în lume.", Panel.WARN);
        pn.button("dly", "Da, șterge", Panel.BAD);
        pn.button("ag", "Nu", Panel.INFO);
        show(p, pn);
    }

    private String nameOf(String uuid) {
        try {
            String n = Bukkit.getOfflinePlayer(UUID.fromString(uuid)).getName();
            return n == null ? uuid.substring(0, 8) : n;
        } catch (IllegalArgumentException e) {
            return uuid;
        }
    }

    // ------------------------------------------------------------------ butoane

    private static int idOf(String panelId) {
        int i = panelId.lastIndexOf(':');
        try {
            return Integer.parseInt(panelId.substring(i + 1));
        } catch (RuntimeException e) {
            return -1;
        }
    }

    void handle(FlowCityItemActions.Ctx c, String panelId, String b) {
        Player p = c.player;
        String[] parts = panelId.split(":");
        String page = parts.length > 1 ? parts[1] : "";
        long now = m.now();

        if ("call".equals(page)) {
            int callId = idOf(panelId);
            GatesModule.Call call = m.call(callId);
            if (call == null) {
                p.sendMessage("§eApelul a expirat.");
                return;
            }
            Gate g = m.reg.gate(call.gate);
            if (g == null || !m.manages(p, g)) return;
            m.endCall(callId);
            Player caller = Bukkit.getPlayer(call.caller);
            if ("co".equals(b)) {
                String deny = m.operate(g, Gate.Via.INTERCOM, true, p.getName() + " (interfon, " + call.callerName + ")", Boolean.TRUE);
                p.sendMessage(deny == null ? "§aPoarta se deschide." : "§c" + deny);
                if (caller != null) caller.sendMessage(deny == null ? "§aProprietarul a deschis poarta." : "§cPoarta nu poate fi deschisă acum.");
            } else if (caller != null) {
                caller.sendMessage("§cProprietarul a respins apelul.");
            }
            return;
        }
        if ("tickets".equals(page)) {
            if (b.startsWith("tk:") && (m.electrician(p) || m.staff(p))) {
                Gate g = m.reg.gate(intOf(b.substring(3)));
                Location l = g == null ? null : m.loc(g);
                if (l != null && l.getWorld().equals(p.getWorld())) {
                    p.setCompassTarget(l);
                    int[] ce = g.center();
                    p.sendMessage("§aBusola indică poarta " + g.name + " (" + ce[0] + " " + ce[1] + " " + ce[2] + ").");
                } else if (g != null) {
                    p.sendMessage("§ePoarta e în altă lume.");
                }
            }
            return;
        }
        if ("list".equals(page)) {
            if (b.startsWith("g:")) openGate(p, intOf(b.substring(2)));
            else if ("adm".equals(b) && m.staff(p)) openAdmin(p);
            return;
        }
        if ("admin".equals(page) || "audit".equals(page)) {
            if (!m.staff(p)) return;
            if (b.startsWith("ag:")) {
                Gate g = m.reg.gate(intOf(b.substring(3)));
                if (g != null) openAdminGate(p, g);
            } else if ("au".equals(b)) openAudit(p);
            else if ("adm".equals(b)) openAdmin(p);
            return;
        }

        int gid = idOf(panelId);
        Gate g = m.reg.gate(gid);
        if (g == null) {
            p.sendMessage("§cPoarta nu mai există.");
            return;
        }
        if ("agate".equals(page) || "del".equals(page)) {
            if (!m.staff(p)) return;
            adminGate(p, g, b, now);
            return;
        }
        if (!m.manages(p, g)) {
            p.sendMessage("§cNu mai administrezi această poartă.");
            return;
        }
        String who = p.getName();
        boolean staff = m.staff(p);
        switch (b) {
            case "bk":
                openList(p);
                return;
            case "gb":
                openGate(p, gid);
                return;
            case "tg": {
                if (!staff && m.distance(p, g) > m.cfg.getDouble("gui.range", 30)) {
                    p.sendMessage("§cEști prea departe de poartă (max " + (int) m.cfg.getDouble("gui.range", 30) + " m).");
                    break;
                }
                String deny = m.operate(g, Gate.Via.OWNER_GUI, true, who, null);
                if (deny != null) p.sendMessage("§c" + deny);
                break;
            }
            case "lk":
                g.locked = !g.locked;
                g.log(now, who, g.locked ? "Blocată de proprietar" : "Deblocată");
                m.reg.audit(now, who, g.locked ? "LOCK" : "UNLOCK", g.id, "");
                m.broadcast(g);
                break;
            case "ac-":
            case "ac+":
                g.autoCloseSec = Math.max(0, Math.min(120, g.autoCloseSec + ("ac+".equals(b) ? 5 : -5)));
                g.log(now, who, "Auto-închidere " + g.autoCloseSec + " s");
                m.reg.audit(now, who, "AUTOCLOSE", g.id, Integer.toString(g.autoCloseSec));
                break;
            case "in":
                g.insideOpen = !g.insideOpen;
                g.log(now, who, "Deschidere din interior: " + (g.insideOpen ? "da" : "nu"));
                break;
            case "rm":
                openRemotes(p, g);
                return;
            case "pm":
                openPerm(p, g);
                return;
            case "sc":
                openSched(p, g);
                return;
            case "hs":
                openHist(p, g);
                return;
            case "em":
                if (!m.electrician(p) && !staff && !p.hasPermission("flowcity.gates.emergency")) {
                    p.sendMessage("§cDoar electricianul sau staff-ul poate activa modul de urgență.");
                    break;
                }
                g.emergency = !g.emergency;
                g.emergencyBy = g.emergency ? who : "";
                g.log(now, who, g.emergency ? "Mod urgență activat (manual)" : "Mod urgență oprit");
                m.reg.audit(now, who, "EMERGENCY", g.id, Boolean.toString(g.emergency));
                m.broadcast(g);
                break;
            case "mn": {
                if (!m.electrician(p) && !staff) break;
                String deny = m.operate(g, Gate.Via.MANUAL, true, who + " (manual)", null);
                if (deny != null) p.sendMessage("§c" + deny);
                break;
            }
            case "as":
                associateHeld(p, g, now);
                openRemotes(p, g);
                return;
            case "ua":
                authorizeNearest(p, g, now);
                openPerm(p, g);
                return;
            default:
                if (!handleParam(c, p, g, b, now, who)) return;
                return;
        }
        openGate(p, gid);
    }

    /** Butoane cu parametru: pe ele pagina se redeschide singura. Intoarce false cand a deschis deja o pagina. */
    private boolean handleParam(FlowCityItemActions.Ctx c, Player p, Gate g, String b, long now, String who) {
        if (b.startsWith("rv:")) {
            GateRegistry.Assoc r = m.reg.dissociate(b.substring(3), g.id, p.getUniqueId().toString(), who, m.staff(p), now);
            p.sendMessage(r == GateRegistry.Assoc.OK ? "§aAsociere ștearsă." : "§cNu se poate: " + r);
            openRemotes(p, g);
            return false;
        }
        if (b.startsWith("ur:")) {
            g.users.remove(b.substring(3));
            g.log(now, who, "Persoană scoasă din autorizări");
            m.reg.audit(now, who, "USER_DEL", g.id, nameOf(b.substring(3)));
            openPerm(p, g);
            return false;
        }
        if (b.startsWith("va:")) {
            int car = intOf(b.substring(3));
            boolean known = false;
            for (GatesModule.SeenVeh s : m.seenVehicles(g.id)) if (s.carId == car) known = true;
            if (known && car > 0) {
                g.carIds.add(car);
                g.log(now, who, "Mașină autorizată #" + car);
                m.reg.audit(now, who, "CAR_ADD", g.id, "#" + car);
                p.sendMessage("§aMașina #" + car + " are acum acces.");
            }
            openPerm(p, g);
            return false;
        }
        if (b.startsWith("cr:")) {
            g.carIds.remove(intOf(b.substring(3)));
            g.log(now, who, "Mașină scoasă din autorizări");
            openPerm(p, g);
            return false;
        }
        if (b.startsWith("sp:")) {
            g.schedule = new Schedule();
            int k = intOf(b.substring(3));
            if (k == 1) preset(g, 0x7F, "07:00", "20:00");
            else if (k == 2) preset(g, 0x7F, "20:00", "07:00");
            else if (k == 3) preset(g, 0x1F, "08:00", "18:00");
            else if (k == 4) preset(g, 0x60, "08:00", "22:00");
            g.log(now, who, "Program: " + g.schedule.describe());
            m.reg.audit(now, who, "SCHEDULE", g.id, g.schedule.describe());
            openSched(p, g);
            return false;
        }
        if (b.startsWith("fx:")) {
            repair(c, p, g, b.substring(3), now);
            return false;
        }
        return true;
    }

    private static void preset(Gate g, int days, String from, String to) {
        g.schedule.enabled = true;
        g.schedule.windows.add(new Schedule.Window(days, Schedule.parseHm(from, 0), Schedule.parseHm(to, 1440)));
    }

    private static int intOf(String s) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private void associateHeld(Player p, Gate g, long now) {
        ItemStack held = p.getInventory().getItemInMainHand();
        String id = held == null ? null : ItemKit.idOf(held);
        String serial = held == null ? null : ItemKit.serialOf(held);
        RemoteKind k = RemoteKind.ofItem(id);
        FlowCityItemActions fx = m.fx();
        if (k == null || serial == null || fx == null || fx.serials.validate(serial, id) != ro.solarstudios.flowcity.bridge.items.Serials.Check.OK) {
            p.sendMessage("§eȚine în mână o telecomandă sau un card FlowCity valid (emis de server).");
            return;
        }
        m.remoteFor(serial, k, p);
        GateRegistry.Assoc r = m.reg.associate(serial, g.id, p.getUniqueId().toString(), p.getName(), m.staff(p), now);
        switch (r) {
            case OK:
                p.sendMessage("§aAsociat: " + k.label + " …" + GateRegistry.shortSerial(serial) + " ↔ " + g.name);
                break;
            case ALREADY:
                p.sendMessage("§eDeja asociat.");
                break;
            case INCOMPATIBLE:
                p.sendMessage("§c" + k.label + " nu poate comanda o " + g.type.label.toLowerCase(Locale.ROOT) + ".");
                break;
            case LIMIT:
                p.sendMessage("§cTelecomanda are deja numărul maxim de porți asociate.");
                break;
            case REVOKED:
                p.sendMessage("§cAceastă telecomandă a fost revocată.");
                break;
            default:
                p.sendMessage("§cNu poți asocia (" + r + ").");
        }
    }

    private void authorizeNearest(Player p, Gate g, long now) {
        Player best = null;
        double bd = 36;
        for (Player q : p.getWorld().getPlayers()) {
            if (q.equals(p)) continue;
            double d = q.getLocation().distanceSquared(p.getLocation());
            if (d < bd) {
                bd = d;
                best = q;
            }
        }
        if (best == null) {
            p.sendMessage("§eNimeni în apropiere (6 blocuri).");
            return;
        }
        g.users.add(best.getUniqueId().toString());
        g.log(now, p.getName(), "Autorizat: " + best.getName());
        m.reg.audit(now, p.getName(), "USER_ADD", g.id, best.getName());
        p.sendMessage("§a" + best.getName() + " poate acum deschide poarta (vehicule + carduri asociate).");
    }

    // ------------------------------------------------------------------ admin

    private void adminGate(Player p, Gate g, String b, long now) {
        String who = p.getName();
        switch (b) {
            case "bk":
            case "ag":
                if ("ag".equals(b)) {
                    openAdminGate(p, g);
                    return;
                }
                openAdmin(p);
                return;
            case "fo":
            case "fc": {
                g.force("fo".equals(b) ? Gate.Motion.OPEN : Gate.Motion.CLOSED, now);
                g.log(now, who, "Stare forțată (admin): " + ("fo".equals(b) ? "DESCHISĂ" : "ÎNCHISĂ"));
                m.reg.audit(now, who, "FORCE", g.id, b);
                m.broadcast(g);
                break;
            }
            case "ul": {
                g.locked = false;
                g.emergency = false;
                g.emergencyBy = "";
                int cleared = g.faults.size();
                g.repairAll();
                for (GateRegistry.Ticket t : new ArrayList<GateRegistry.Ticket>(m.reg.openTickets())) if (t.gate == g.id) m.reg.repair(g.id, t.fault, who + " (admin)", now);
                g.log(now, who, "Recuperată de admin (" + cleared + " defecțiuni șterse)");
                m.reg.audit(now, who, "RECOVER", g.id, Integer.toString(cleared));
                m.broadcast(g);
                break;
            }
            case "ow": {
                Player best = null;
                double bd = 36;
                for (Player q : p.getWorld().getPlayers()) {
                    double d = q.getLocation().distanceSquared(p.getLocation());
                    if (!q.equals(p) && d < bd) {
                        bd = d;
                        best = q;
                    }
                }
                if (best == null) {
                    p.sendMessage("§eNimeni în apropiere (6 blocuri).");
                    break;
                }
                m.reg.transferOwner(g.id, best.getUniqueId().toString(), best.getName(), who, true, null, now);
                p.sendMessage("§aProprietar nou: " + best.getName() + " (accesele vechi au fost revocate).");
                m.broadcast(g);
                break;
            }
            case "tp": {
                Location l = m.loc(g);
                if (l != null) p.teleport(l.clone().add(0, 0.5, 2.5));
                break;
            }
            case "dl":
                confirmDelete(p, g);
                return;
            case "dly": {
                String name = g.name;
                if (m.deleteGate(g, who)) p.sendMessage("§aPoarta „" + name + "” a fost ștearsă.");
                openAdmin(p);
                return;
            }
            default:
                if (b.startsWith("rz:")) {
                    try {
                        Gate.Fault f = Gate.Fault.valueOf(b.substring(3));
                        GateRegistry.Ticket tk = m.reg.raise(g.id, f, who + " (admin)", now, m.timing());
                        if (tk != null) m.onFault(tk);
                    } catch (IllegalArgumentException ignored) {
                        // buton invalid
                    }
                }
        }
        openAdminGate(p, g);
    }

    // ------------------------------------------------------------------ reparatie (electrician)

    private List<String> cfgList(String path, String... def) {
        List<String> l = m.cfg.getStringList(path);
        if (l == null || l.isEmpty()) {
            List<String> d = new ArrayList<String>();
            for (String s : def) d.add(s);
            return d;
        }
        return l;
    }

    private static String[] defaultGear(Gate.Fault f) {
        switch (f) {
            case MOTOR:
                return new String[] {"el_surubelnita", "el_cleste"};
            case POWER:
                return new String[] {"el_cablu"};
            case FUSE:
                return new String[] {"el_siguranta"};
            default:
                return new String[] {"el_multimetru"};
        }
    }

    private static String[] defaultConsume(Gate.Fault f) {
        switch (f) {
            case POWER:
                return new String[] {"el_cablu"};
            case FUSE:
                return new String[] {"el_siguranta"};
            default:
                return new String[0];
        }
    }

    /** Un obiect de echipament FJobs ({@code electrician:<id>} in eticheta fj_gear) sau itemul-mod cu acelasi nume. */
    private boolean hasGear(Player p, String gear) {
        return findGear(p, gear) != null;
    }

    private ItemStack findGear(Player p, String gear) {
        org.bukkit.NamespacedKey key = ro.solarstudios.flowcity.bridge.fjobs.act.Items.key(m.pl(), "fj_gear");
        Material mod = Material.matchMaterial("FLOWCITYCORE_" + gear.toUpperCase(Locale.ROOT));
        for (ItemStack it : p.getInventory().getContents()) {
            if (it == null || it.getType() == Material.AIR) continue;
            if (it.hasItemMeta()) {
                String tag = it.getItemMeta().getPersistentDataContainer().get(key, org.bukkit.persistence.PersistentDataType.STRING);
                if (tag != null && tag.endsWith(":" + gear)) return it;
            }
            if (mod != null && it.getType() == mod) return it;
        }
        return null;
    }

    private void repair(final FlowCityItemActions.Ctx c, final Player p, final Gate g, String faultName, final long now0) {
        final Gate.Fault f;
        try {
            f = Gate.Fault.valueOf(faultName);
        } catch (IllegalArgumentException e) {
            return;
        }
        boolean staff = m.staff(p);
        if (!m.electrician(p) && !staff) {
            p.sendMessage("§cDoar un electrician în tură poate repara porțile.");
            return;
        }
        if (!g.faults.contains(f)) {
            p.sendMessage("§eDefecțiunea a fost deja rezolvată.");
            openGate(p, g.id);
            return;
        }
        if (m.distance(p, g) > 6) {
            p.sendMessage("§cApropie-te de poartă (max 6 blocuri).");
            return;
        }
        final String base = "faults.repair." + f.name().toLowerCase(Locale.ROOT);
        final List<String> need = cfgList(base + ".gear", defaultGear(f));
        final List<String> consume = cfgList(base + ".consume", defaultConsume(f));
        if (!staff) {
            for (String gear : need) {
                if (!hasGear(p, gear)) {
                    p.sendMessage("§cÎți lipsește echipamentul: " + gear.replace('_', ' ') + ".");
                    return;
                }
            }
        }
        long ms = Math.round(m.cfg.getDouble(base + ".seconds", 8) * 1000.0);
        final boolean isStaff = staff;
        c.start("Repari: " + f.label, ms, () -> {
            if (!g.faults.contains(f)) return "defecțiunea a dispărut";
            if (m.distance(p, g) > 8) return "te-ai îndepărtat de poartă";
            return null;
        }, () -> {
            if (!g.faults.contains(f)) return;
            if (!isStaff) {
                for (String gear : consume) {
                    ItemStack it = findGear(p, gear);
                    if (it == null) {
                        p.sendMessage("§cNu mai ai " + gear.replace('_', ' ') + ".");
                        return;
                    }
                    it.setAmount(it.getAmount() - 1);
                }
            }
            long now = m.now();
            m.reg.repair(g.id, f, p.getName(), now);
            m.broadcast(g);
            payElectrician(p, g, f);
            if (!g.owner.isEmpty()) {
                try {
                    m.pl().notifications().send(UUID.fromString(g.owner), ro.solarstudios.flowcity.bridge.notify.NotifyModule.Type.OK, "Poartă reparată", g.name + ": " + f.label + " rezolvat de " + p.getName() + ".");
                } catch (IllegalArgumentException ignored) {
                    // proprietar invalid
                }
            }
            p.sendMessage("§aAi reparat: " + f.label + ".");
            openGate(p, g.id);
        });
    }

    private void payElectrician(Player p, Gate g, Gate.Fault f) {
        FJobsModule fm = FJobsModule.instance;
        if (fm == null) return;
        FJobDef jd = fm.jobDef("electrician");
        if (jd == null) return;
        double pay = m.cfg.getDouble("faults.repair." + f.name().toLowerCase(Locale.ROOT) + ".pay", 60);
        long xp = m.cfg.getLong("faults.repair." + f.name().toLowerCase(Locale.ROOT) + ".xp", 25);
        double got = fm.pay(p, jd, pay, xp, true);
        if (got > 0) p.sendMessage("§6Ai primit " + Math.round(got) + " lei și experiență de electrician pentru intervenție.");
        else p.sendMessage("§7(Intră în tură de electrician ca să fii plătit pentru intervenții.)");
    }
}
