package ro.solarstudios.flowcity.bridge.cityservices;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import ro.solarstudios.flowcity.bridge.cityservices.CityModel.AppState;
import ro.solarstudios.flowcity.bridge.cityservices.CityModel.Application;
import ro.solarstudios.flowcity.bridge.cityservices.CityModel.Approval;
import ro.solarstudios.flowcity.bridge.cityservices.CityModel.Audit;
import ro.solarstudios.flowcity.bridge.cityservices.CityModel.Def;
import ro.solarstudios.flowcity.bridge.cityservices.CityModel.Hist;
import ro.solarstudios.flowcity.bridge.cityservices.CityModel.Kind;
import ro.solarstudios.flowcity.bridge.cityservices.CityModel.License;
import ro.solarstudios.flowcity.bridge.cityservices.CityModel.Status;
import ro.solarstudios.flowcity.bridge.cityservices.CityModel.Stored;

/**
 * Registrul documentelor si cererilor. Toate operatiile sunt sincronizate; taxa se incaseaza ATOMIC: cererea se inregistreaza intai,
 * apoi se retrage taxa, iar daca retragerea esueaza cererea se sterge (niciodata taxa fara cerere, niciodata cerere gratis).
 */
public final class CityStore {
    /** Legatura cu economia existenta (Money). */
    public interface Ledger {
        boolean charge(UUID who, double amount);

        void refund(UUID who, double amount);
    }

    public static final class Result {
        public final boolean ok;
        public final String code;
        public final Application app;
        public final License license;

        Result(boolean ok, String code, Application app, License license) {
            this.ok = ok;
            this.code = code;
            this.app = app;
            this.license = license;
        }

        static Result fail(String code) {
            return new Result(false, code, null, null);
        }
    }

    /** Documente care nu sunt gestionate aici (ex. buletinul din DocsModule) dar pot fi cerute ca precondtie. */
    public interface External {
        boolean valid(UUID owner, String type);
    }

    private External external;
    private final Map<String, Def> defs = new LinkedHashMap<>();
    private final Map<String, License> licenses = new LinkedHashMap<>();
    private final Map<String, Application> apps = new LinkedHashMap<>();
    private final List<Audit> audit = new ArrayList<>();
    private long seq = 100000;
    private double refundPct = 50;

    public synchronized void setDefs(Map<String, Def> d) {
        defs.clear();
        defs.putAll(d);
    }

    public synchronized void setExternal(External e) {
        external = e;
    }

    public synchronized void setRefundPct(double pct) {
        refundPct = Math.max(0, Math.min(100, pct));
    }

    public synchronized Def def(String id) {
        return defs.get(id);
    }

    public synchronized List<Def> defs() {
        return new ArrayList<>(defs.values());
    }

    private String nextId(String prefix) {
        return prefix + "-" + (++seq);
    }

    // ------------------------------------------------------------------ interogari

    public synchronized License license(String id) {
        return licenses.get(id);
    }

    public synchronized License licenseOf(UUID owner, String type) {
        License best = null;
        for (License l : licenses.values()) {
            if (!l.owner.equals(owner) || !l.type.equals(type)) continue;
            if (best == null || l.issued > best.issued) best = l;
        }
        return best;
    }

    public synchronized List<License> licensesOf(UUID owner) {
        List<License> out = new ArrayList<>();
        for (License l : licenses.values()) if (l.owner.equals(owner)) out.add(l);
        return out;
    }

    public synchronized List<License> allLicenses() {
        return new ArrayList<>(licenses.values());
    }

    public synchronized Application app(String id) {
        return apps.get(id);
    }

    public synchronized Application openApp(UUID owner, String type) {
        for (Application a : apps.values()) {
            if (a.owner.equals(owner) && a.type.equals(type) && isOpen(a)) return a;
        }
        return null;
    }

    private static boolean isOpen(Application a) {
        return a.state == AppState.PENDING_EXAM || a.state == AppState.PENDING_APPROVAL;
    }

    public synchronized List<Application> appsOf(UUID owner) {
        List<Application> out = new ArrayList<>();
        for (Application a : apps.values()) if (a.owner.equals(owner)) out.add(a);
        return out;
    }

    public synchronized List<Application> allApps() {
        return new ArrayList<>(apps.values());
    }

    public synchronized List<Audit> audit() {
        return new ArrayList<>(audit);
    }

    public synchronized Status statusOf(UUID owner, String type, long now) {
        License l = licenseOf(owner, type);
        Def d = defs.get(type);
        if (l == null) return openApp(owner, type) != null ? Status.PENDING : null;
        return CityRules.status(l, now, d == null ? 7 : d.warnDays);
    }

    /** Are jucatorul un document valabil (ACTIVE/EXPIRING)? Folosit de magazinul de arme, pe server. */
    public synchronized boolean valid(UUID owner, String type, long now) {
        Def d = defs.get(type);
        if (d == null) return external != null && external.valid(owner, type);
        License l = licenseOf(owner, type);
        return l != null && CityRules.grants(CityRules.status(l, now, d == null ? 7 : d.warnDays));
    }

    public synchronized void recordAudit(long now, String by, String action, String target, String reason) {
        log(now, by, action, target, reason);
    }

    private void log(long now, String by, String action, String target, String reason) {
        audit.add(new Audit(now, by == null ? "sistem" : by, action, target, reason));
        if (audit.size() > 5000) audit.subList(0, audit.size() - 5000).clear();
    }

    // ------------------------------------------------------------------ cerere + taxa (atomic)

    public synchronized Result submit(UUID owner, String name, String type, Kind kind, long now, Ledger ledger) {
        Def d = defs.get(type);
        if (d == null) return Result.fail("unknown_type");
        if (openApp(owner, type) != null) return Result.fail("already_open");
        License cur = licenseOf(owner, type);
        Status st = cur == null ? null : CityRules.status(cur, now, d.warnDays);
        switch (kind) {
            case NEW:
                if (cur != null && st == Status.REVOKED) return Result.fail("revoked");
                if (cur != null && st == Status.SUSPENDED) return Result.fail("suspended");
                if (cur != null && CityRules.grants(st)) return Result.fail("already_valid");
                break;
            case RENEW:
                if (cur == null) return Result.fail("no_license");
                if (st == Status.REVOKED) return Result.fail("revoked");
                if (st == Status.SUSPENDED) return Result.fail("suspended");
                if (!CityRules.inRenewWindow(cur, now, d.renewWindowDays)) return Result.fail("too_early");
                break;
            case DUPLICATE:
                if (cur == null) return Result.fail("no_license");
                if (st == Status.REVOKED) return Result.fail("revoked");
                if (st == Status.SUSPENDED) return Result.fail("suspended");
                if (st == Status.EXPIRED) return Result.fail("expired");
                break;
            default:
                return Result.fail("bad_kind");
        }
        for (String req : d.requires) {
            if (!valid(owner, req, now)) return Result.fail("missing:" + req);
        }
        if (kind == Kind.NEW && d.cooldownHours > 0) {
            for (Application a : apps.values()) {
                if (a.owner.equals(owner) && a.type.equals(type) && a.state == AppState.REJECTED
                    && now - a.updated < d.cooldownHours * 3600_000L) return Result.fail("cooldown");
            }
        }
        double fee = CityRules.fee(d, kind);
        Application a = new Application();
        a.id = nextId("CR");
        a.owner = owner;
        a.ownerName = name;
        a.type = type;
        a.kind = kind;
        a.created = a.updated = now;
        a.fee = fee;
        // duplicatul si reinnoirea nu cer examen nou; cererea noua cere examenele configurate
        boolean needExam = kind == Kind.NEW && (d.theoryQuestions > 0 || d.practical);
        a.theoryDone = !(kind == Kind.NEW && d.theoryQuestions > 0);
        a.practicalDone = !(kind == Kind.NEW && d.practical);
        a.state = needExam ? AppState.PENDING_EXAM : AppState.PENDING_APPROVAL;
        apps.put(a.id, a); // 1) inregistram cererea
        if (fee > 0 && !ledger.charge(owner, fee)) { // 2) apoi taxa; daca esueaza, anulam cererea
            apps.remove(a.id);
            return Result.fail("no_money");
        }
        log(now, name, "apply:" + kind, a.id, d.id + " taxa " + fee);
        Result r = advance(a, d, now, "sistem");
        return new Result(true, "ok", a, r.license);
    }

    /** Daca toate examenele sunt trecute: emite automat (AUTO) sau trece la aprobare manuala. */
    private Result advance(Application a, Def d, long now, String by) {
        if (!isOpen(a) || !a.theoryDone || !a.practicalDone) return new Result(true, "ok", a, null);
        if (d.approval == Approval.AUTO) {
            License l = issue(a, d, now, by);
            return new Result(true, "ok", a, l);
        }
        a.state = AppState.PENDING_APPROVAL;
        a.updated = now;
        return new Result(true, "ok", a, null);
    }

    public synchronized Result recordTheory(String appId, int pct, long now) {
        Application a = apps.get(appId);
        if (a == null) return Result.fail("no_app");
        Def d = defs.get(a.type);
        if (d == null || a.state != AppState.PENDING_EXAM) return Result.fail("bad_state");
        a.theoryScore = pct;
        a.updated = now;
        if (!CityRules.passed(pct, d.theoryPassPct)) {
            log(now, a.ownerName, "exam.theory.fail", a.id, pct + "%");
            return new Result(true, "failed", a, null);
        }
        a.theoryDone = true;
        log(now, a.ownerName, "exam.theory.pass", a.id, pct + "%");
        return advance(a, d, now, "sistem");
    }

    public synchronized Result recordPractical(String appId, boolean pass, long now) {
        Application a = apps.get(appId);
        if (a == null) return Result.fail("no_app");
        Def d = defs.get(a.type);
        if (d == null || a.state != AppState.PENDING_EXAM) return Result.fail("bad_state");
        a.updated = now;
        if (!pass) {
            log(now, a.ownerName, "exam.practical.fail", a.id, "");
            return new Result(true, "failed", a, null);
        }
        a.practicalDone = true;
        log(now, a.ownerName, "exam.practical.pass", a.id, "");
        return advance(a, d, now, "sistem");
    }

    /** Aprobare manuala (FAdmin/politie). Motivul e optional la aprobare. */
    public synchronized Result approve(String appId, String by, String reason, long now) {
        Application a = apps.get(appId);
        if (a == null) return Result.fail("no_app");
        Def d = defs.get(a.type);
        if (d == null || a.state != AppState.PENDING_APPROVAL) return Result.fail("bad_state");
        License l = issue(a, d, now, by);
        log(now, by, "approve", a.id, reason);
        return new Result(true, "ok", a, l);
    }

    /** Respingere: motiv obligatoriu; taxa se returneaza partial (refund-percent). */
    public synchronized Result reject(String appId, String by, String reason, long now, Ledger ledger) {
        Application a = apps.get(appId);
        if (a == null) return Result.fail("no_app");
        if (reason == null || reason.trim().isEmpty()) return Result.fail("reason_required");
        if (!isOpen(a)) return Result.fail("bad_state");
        a.state = AppState.REJECTED;
        a.updated = now;
        a.decidedBy = by;
        a.note = reason.trim();
        double back = Math.round(a.fee * refundPct) / 100.0;
        if (back > 0) ledger.refund(a.owner, back);
        log(now, by, "reject", a.id, reason + " (returnat " + back + ")");
        return new Result(true, "ok", a, null);
    }

    public synchronized Result cancel(String appId, UUID owner, long now) {
        Application a = apps.get(appId);
        if (a == null || !a.owner.equals(owner)) return Result.fail("no_app");
        if (!isOpen(a)) return Result.fail("bad_state");
        a.state = AppState.CANCELLED;
        a.updated = now;
        log(now, a.ownerName, "cancel", a.id, "");
        return new Result(true, "ok", a, null);
    }

    private License issue(Application a, Def d, long now, String by) {
        License l = licenseOf(a.owner, a.type);
        if (a.kind == Kind.NEW || l == null) {
            l = new License();
            l.id = nextId(d.code);
            l.serie = d.code + " " + (100000 + (int) (Math.abs((a.owner.hashCode() * 31L + seq * 7919L)) % 900000));
            l.owner = a.owner;
            l.ownerName = a.ownerName;
            l.type = a.type;
            l.issued = now;
            l.expires = now + d.validDays * CityRules.DAY;
            licenses.put(l.id, l);
            l.history.add(new Hist(now, "issued", by, a.id));
        } else if (a.kind == Kind.RENEW) {
            l.expires = CityRules.renewedExpiry(l.expires, now, d.validDays);
            l.renewals++;
            l.notified = 0;
            l.history.add(new Hist(now, "renewed", by, a.id));
        } else {
            // duplicat / inlocuire: serie noua, cea veche nu mai e valabila
            l.duplicates++;
            l.serie = d.code + " " + (100000 + (int) (Math.abs((a.owner.hashCode() * 17L + seq * 104729L)) % 900000));
            l.history.add(new Hist(now, "duplicate", by, a.id));
        }
        a.state = AppState.APPROVED;
        a.licenseId = l.id;
        a.updated = now;
        a.decidedBy = by;
        return l;
    }

    // ------------------------------------------------------------------ administrare (motiv obligatoriu)

    public synchronized Result setStored(String licenseId, Stored to, String by, String reason, long now) {
        License l = licenses.get(licenseId);
        if (l == null) return Result.fail("no_license");
        if (to != Stored.ACTIVE && (reason == null || reason.trim().isEmpty())) return Result.fail("reason_required");
        if (l.stored == to) return Result.fail("same_state");
        if (l.stored == Stored.REVOKED && to != Stored.ACTIVE) return Result.fail("bad_state");
        l.stored = to;
        l.reason = to == Stored.ACTIVE ? "" : reason.trim();
        l.history.add(new Hist(now, to == Stored.ACTIVE ? "reinstated" : to == Stored.SUSPENDED ? "suspended" : "revoked", by, reason));
        log(now, by, to.name().toLowerCase(), l.id, reason);
        return new Result(true, "ok", null, l);
    }

    /** Documente care trebuie anuntate (expira curand / expirate), o singura data per nivel. */
    public synchronized List<License> dueNotices(long now, java.util.function.Predicate<UUID> reachable) {
        List<License> out = new ArrayList<>();
        for (License l : licenses.values()) {
            if (!reachable.test(l.owner)) continue;
            Def d = defs.get(l.type);
            Status s = CityRules.status(l, now, d == null ? 7 : d.warnDays);
            if (s == Status.EXPIRING && l.notified < 1) {
                l.notified = 1;
                out.add(l);
            } else if (s == Status.EXPIRED && l.notified < 2) {
                l.notified = 2;
                out.add(l);
            }
        }
        return out;
    }

    // ------------------------------------------------------------------ persistenta (folosita de modul)

    public synchronized void load(List<License> ls, List<Application> as, List<Audit> au, long seqNow) {
        licenses.clear();
        apps.clear();
        audit.clear();
        for (License l : ls) licenses.put(l.id, l);
        for (Application a : as) apps.put(a.id, a);
        audit.addAll(au);
        seq = Math.max(seq, seqNow);
    }

    public synchronized long seq() {
        return seq;
    }
}
