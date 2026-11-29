package ro.solarstudios.flowcity.bridge.fpay;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import ro.solarstudios.flowcity.bridge.core.ModConfig;
import ro.solarstudios.flowcity.bridge.module.JsonModule;
import ro.solarstudios.flowcity.bridge.notify.NotifyApi;
import ro.solarstudios.flowcity.bridge.notify.NotifyCategory;
import ro.solarstudios.flowcity.bridge.phone.PinLogic;

/**
 * FLOWCITY PAY: aplicatia bancara din smartphone. Foloseste ACELASI cont ca ATM-ul ({@code plugin.bank()}), nu are economie
 * paralela. Clientul nu modifica niciodata bani: trimite doar cereri, iar serverul valideaza, muta banii atomic (thread-ul
 * principal), scrie tranzactia (UUID unic) si audit-ul. Datele persista in {@link PayStore} (SQLite).
 *
 * Documente (kind): acct (cont/PIN/limite), card, tx, req (cereri), bill, rec (recurente), goal (economii), fav, audit, qr.
 */
public final class FlowPayModule extends JsonModule {
    public static volatile FlowPayModule instance;
    private YamlConfiguration cfg;
    private PayStore store;
    private final Map<String, String> idem = new HashMap<>(); // "owner:key" -> tx id
    private final Map<UUID, Long> lastOpenLog = new HashMap<>();

    @Override
    public String id() {
        return "fpay";
    }

    @Override
    protected void onEnable() {
        cfg = ModConfig.load(plugin, "fpay");
        if (!cfg.getBoolean("enabled", true)) return;
        store = new PayStore(plugin.db(), plugin.getLogger());
        instance = this;
        for (JsonObject t : store.all("tx", null)) {
            String k = str(t, "idem", "");
            if (!k.isEmpty()) idem.put(str(t, "from", "") + ":" + k, str(t, "id", ""));
        }
        Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 20L * 60, 20L * 60);

        on("open", (p, j) -> {
            logOnce(p);
            state(p);
        });
        on("refresh", (p, j) -> state(p));
        on("pin.set", this::pinSet);
        on("pin.change", this::pinChange);
        on("send.lookup", this::lookup);
        on("send", this::sendMoney);
        on("fav.add", this::favAdd);
        on("fav.del", this::favDel);
        on("req.create", this::reqCreate);
        on("req.answer", this::reqAnswer);
        on("qr.make", this::qrMake);
        on("qr.resolve", this::qrResolve);
        on("qr.pay", this::qrPay);
        on("card.new", this::cardNew);
        on("card.act", this::cardAct);
        on("bill.pay", this::billPay);
        on("rec.create", this::recCreate);
        on("rec.act", this::recAct);
        on("tx.list", this::txList);
        on("stats", this::stats);
        on("goal.create", this::goalCreate);
        on("goal.move", this::goalMove);
        on("goal.del", this::goalDel);
        on("sec.limits", this::secLimits);
        on("sec.history", this::secHistory);
        on("sec.logout", (p, j) -> {
            audit(p.getUniqueId(), p.getName(), "LOGOUT", p.getUniqueId().toString(), "", "");
            res(p, "sec.logout", true, "Ai iesit din FLOWCITY PAY.", null);
        });
        on("adm.search", this::admSearch);
        on("adm.view", this::admView);
        on("adm.card", this::admCard);
        on("adm.bill", this::admBill);
        on("adm.billcancel", this::admBillCancel);
        on("adm.limits", this::admLimits);
        on("adm.report", this::admReport);
        on("adm.ops", this::admOps);
    }

    // ------------------------------------------------------------------ utilitare

    private static boolean isAdmin(Player p) {
        return p.isOp() || p.hasPermission("flowcity.fpay.admin");
    }

    private void res(Player p, String act, boolean ok, String msg, JsonObject extra) {
        JsonObject o = extra == null ? new JsonObject() : extra;
        o.addProperty("act", act);
        o.addProperty("ok", ok);
        o.addProperty("msg", msg);
        send(p, "res", o);
        if (ok) state(p);
    }

    private static String uid() {
        return UUID.randomUUID().toString();
    }

    private double maxAmount() {
        return cfg.getDouble("limits.max-amount", 1_000_000);
    }

    private String reasonOf(JsonObject j) {
        String r = str(j, "reason", "").trim();
        return r.length() > 200 ? r.substring(0, 200) : r;
    }

    private void audit(UUID actor, String actorName, String action, String target, String reason, String details) {
        JsonObject o = new JsonObject();
        String id = uid();
        o.addProperty("id", id);
        o.addProperty("ts", System.currentTimeMillis());
        o.addProperty("actor", actor.toString());
        o.addProperty("actorName", actorName);
        o.addProperty("action", action);
        o.addProperty("target", target);
        o.addProperty("reason", reason);
        o.addProperty("details", details);
        store.put("audit", id, o);
    }

    private void logOnce(Player p) {
        long now = System.currentTimeMillis();
        Long l = lastOpenLog.get(p.getUniqueId());
        if (l != null && now - l < 300_000) return;
        lastOpenLog.put(p.getUniqueId(), now);
        audit(p.getUniqueId(), p.getName(), "ACCESS", p.getUniqueId().toString(), "", "deschidere aplicatie");
    }

    // ------------------------------------------------------------------ cont / PIN

    private JsonObject acct(UUID u) {
        JsonObject a = store.get("acct", u.toString());
        if (a == null) {
            a = new JsonObject();
            a.addProperty("perTx", cfg.getDouble("limits.default-per-tx", 50000));
            a.addProperty("daily", cfg.getDouble("limits.default-daily", 200000));
            a.addProperty("created", System.currentTimeMillis());
        }
        return a;
    }

    private void saveAcct(UUID u, JsonObject a) {
        store.put("acct", u.toString(), a);
    }

    /** Verifica PIN-ul contului. Intoarce null daca e ok, altfel mesajul de eroare (si contorizeaza esecurile). */
    private String checkPin(Player p, String pin) {
        UUID u = p.getUniqueId();
        JsonObject a = acct(u);
        if (!a.has("hash")) return "Seteaza mai intai un PIN FLOWCITY PAY.";
        long now = System.currentTimeMillis();
        long until = a.has("lockUntil") ? a.get("lockUntil").getAsLong() : 0;
        if (PayRules.pinLocked(now, until)) return "PIN blocat temporar (" + ((until - now) / 1000 + 1) + " s).";
        if (PinLogic.check(str(a, "salt", ""), str(a, "hash", ""), pin)) {
            if (a.has("fails") && a.get("fails").getAsInt() > 0) {
                a.addProperty("fails", 0);
                saveAcct(u, a);
            }
            return null;
        }
        int fails = (a.has("fails") ? a.get("fails").getAsInt() : 0) + 1;
        long lock = PayRules.lockAfterFail(fails, cfg.getInt("pin.max-fails", 5), now, cfg.getInt("pin.lock-minutes", 5) * 60_000L);
        a.addProperty("fails", lock > 0 ? 0 : fails);
        a.addProperty("lockUntil", lock);
        saveAcct(u, a);
        audit(u, p.getName(), "PIN_FAIL", u.toString(), "", "esec " + fails);
        return lock > 0 ? "PIN gresit. Cont blocat temporar." : "PIN gresit.";
    }

    private void pinSet(Player p, JsonObject j) {
        UUID u = p.getUniqueId();
        JsonObject a = acct(u);
        if (a.has("hash")) {
            res(p, "pin.set", false, "PIN-ul exista deja; foloseste Schimba PIN.", null);
            return;
        }
        String pin = str(j, "pin", "");
        if (!PinLogic.validPin(pin)) {
            res(p, "pin.set", false, "PIN-ul trebuie sa aiba 4-6 cifre.", null);
            return;
        }
        String salt = PinLogic.newSalt();
        a.addProperty("salt", salt);
        a.addProperty("hash", PinLogic.hash(salt, pin));
        saveAcct(u, a);
        audit(u, p.getName(), "PIN_SET", u.toString(), "", "");
        res(p, "pin.set", true, "PIN setat.", null);
    }

    private void pinChange(Player p, JsonObject j) {
        String err = checkPin(p, str(j, "old", ""));
        if (err != null) {
            res(p, "pin.change", false, err, null);
            return;
        }
        String pin = str(j, "pin", "");
        if (!PinLogic.validPin(pin)) {
            res(p, "pin.change", false, "PIN-ul nou trebuie sa aiba 4-6 cifre.", null);
            return;
        }
        UUID u = p.getUniqueId();
        JsonObject a = acct(u);
        String salt = PinLogic.newSalt();
        a.addProperty("salt", salt);
        a.addProperty("hash", PinLogic.hash(salt, pin));
        saveAcct(u, a);
        audit(u, p.getName(), "PIN_CHANGE", u.toString(), "", "");
        res(p, "pin.change", true, "PIN schimbat.", null);
    }

    private void secLimits(Player p, JsonObject j) {
        String err = checkPin(p, str(j, "pin", ""));
        if (err != null) {
            res(p, "sec.limits", false, err, null);
            return;
        }
        UUID u = p.getUniqueId();
        JsonObject a = acct(u);
        double perTx = Math.max(0, Math.min(maxAmount(), PayRules.round(num(j, "perTx", a.get("perTx").getAsDouble()))));
        double daily = Math.max(0, Math.min(maxAmount() * 10, PayRules.round(num(j, "daily", a.get("daily").getAsDouble()))));
        a.addProperty("perTx", perTx);
        a.addProperty("daily", daily);
        saveAcct(u, a);
        audit(u, p.getName(), "LIMITS", u.toString(), "", perTx + "/" + daily);
        res(p, "sec.limits", true, "Limite actualizate.", null);
    }

    private void secHistory(Player p, JsonObject j) {
        UUID u = p.getUniqueId();
        List<JsonObject> l = store.all("audit", o -> u.toString().equals(str(o, "target", "")) && !str(o, "action", "").startsWith("ADM_") || u.toString().equals(str(o, "actor", "")));
        l.sort((x, y) -> Long.compare(y.get("ts").getAsLong(), x.get("ts").getAsLong()));
        JsonArray arr = new JsonArray();
        for (int i = 0; i < Math.min(40, l.size()); i++) {
            JsonObject o = new JsonObject();
            o.addProperty("ts", l.get(i).get("ts").getAsLong());
            o.addProperty("action", str(l.get(i), "action", ""));
            o.addProperty("details", str(l.get(i), "details", ""));
            arr.add(o);
        }
        JsonObject o = new JsonObject();
        o.add("history", arr);
        send(p, "history", o);
    }

    // ------------------------------------------------------------------ miscarea banilor (unic punct de scriere)

    /** Rezultatul unei mutari: tx-ul sau eroarea. */
    private static final class Move {
        JsonObject tx;
        String err;
        boolean dup;
    }

    /**
     * Muta bani in motorul bancii. from/to null = banca/oras (doar o parte se modifica). Idempotent pe (from, key).
     * Verifica fonduri, scrie tranzactia (UUID) si jurnalul eadmin. Nu verifica limite/PIN: face apelantul.
     */
    private Move move(UUID from, UUID to, double amount, String kind, String cat, String note, String key, String ref) {
        Move m = new Move();
        amount = PayRules.round(amount);
        String fromS = from == null ? "BANK" : from.toString();
        if (key != null && !key.isEmpty()) {
            String prev = idem.get(fromS + ":" + key);
            if (prev != null) {
                m.tx = store.get("tx", prev);
                m.dup = true;
                return m;
            }
        }
        if (from != null && !plugin.bank().has(from, amount)) {
            m.err = "Fonduri insuficiente.";
            Player pl = Bukkit.getPlayer(from);
            if (pl != null) {
                NotifyApi.send(pl, NotifyCategory.PAY_FUNDS, NotifyCategory.Prio.HIGH, "Fonduri insuficiente", "Nu ai destui bani pentru " + PayRules.fmt(amount) + ".");
            }
            return m;
        }
        boolean ok;
        if (from != null && to != null) ok = plugin.bank().transfer(from, to, amount);
        else if (from != null) ok = plugin.bank().withdraw(from, amount);
        else ok = to != null && plugin.bank().deposit(to, amount);
        if (!ok) {
            m.err = "Operatiunea nu a putut fi efectuata.";
            return m;
        }
        JsonObject t = new JsonObject();
        String id = uid();
        t.addProperty("id", id);
        t.addProperty("ts", System.currentTimeMillis());
        t.addProperty("kind", kind);
        t.addProperty("cat", cat);
        t.addProperty("from", fromS);
        t.addProperty("to", to == null ? "BANK" : to.toString());
        t.addProperty("amount", amount);
        t.addProperty("note", note == null ? "" : (note.length() > 80 ? note.substring(0, 80) : note));
        t.addProperty("ref", ref == null ? "" : ref);
        t.addProperty("idem", key == null ? "" : key);
        t.addProperty("status", "OK");
        store.put("tx", id, t);
        if (key != null && !key.isEmpty()) idem.put(fromS + ":" + key, id);
        try {
            if (from != null) plugin.service().logTransaction(from, "PAY_" + kind, -amount, to == null ? "BANK" : plugin.ids().nameOf(to), "");
            if (to != null) plugin.service().logTransaction(to, "PAY_" + kind + "_IN", amount, from == null ? "BANK" : plugin.ids().nameOf(from), "");
        } catch (RuntimeException ignored) {
            // jurnalul eadmin nu trebuie sa strice plata
        }
        m.tx = t;
        return m;
    }

    private double spentToday(UUID u) {
        long since = System.currentTimeMillis() - 86_400_000L;
        double s = 0;
        for (JsonObject t : store.all("tx", o -> u.toString().equals(str(o, "from", "")) && o.get("ts").getAsLong() >= since)) {
            String k = str(t, "kind", "");
            if (k.equals("SEND") || k.equals("QR") || k.equals("BILL") || k.equals("RECURRING") || k.equals("REQUEST")) s += t.get("amount").getAsDouble();
        }
        return s;
    }

    /** Validari comune pentru o cheltuiala a jucatorului (suma + limite). Null = ok. */
    private String spendCheck(UUID u, double amount) {
        String e = PayRules.checkAmount(amount, maxAmount());
        if (e != null) return e;
        JsonObject a = acct(u);
        return PayRules.checkLimits(amount, a.get("perTx").getAsDouble(), a.get("daily").getAsDouble(), spentToday(u));
    }

    private JsonObject receipt(JsonObject tx, UUID viewer) {
        JsonObject r = tx.deepCopy();
        r.addProperty("fromName", nameOfRef(str(tx, "from", "")));
        r.addProperty("toName", nameOfRef(str(tx, "to", "")));
        r.addProperty("balanceAfter", plugin.bank().balance(viewer));
        return r;
    }

    private String nameOfRef(String s) {
        if ("BANK".equals(s)) return "FLOWCITY BANK";
        try {
            return plugin.ids().nameOf(UUID.fromString(s));
        } catch (IllegalArgumentException e) {
            return s;
        }
    }

    private void notifyMoney(UUID to, NotifyCategory cat, String title, String text) {
        Player pl = Bukkit.getPlayer(to);
        if (pl != null) NotifyApi.send(pl, cat, NotifyCategory.Prio.NORMAL, title, text);
    }

    // ------------------------------------------------------------------ trimite bani

    private UUID resolve(String q) {
        q = q == null ? "" : q.trim();
        if (q.isEmpty() || q.length() > 40) return null;
        if (q.matches("[0-9a-fA-F-]{36}")) {
            try {
                return UUID.fromString(q);
            } catch (IllegalArgumentException e) {
                return null;
            }
        }
        return plugin.ids().resolveAny(q);
    }

    private void lookup(Player p, JsonObject j) {
        UUID t = resolve(str(j, "q", ""));
        JsonObject o = new JsonObject();
        if (t == null || t.equals(p.getUniqueId())) {
            o.addProperty("found", false);
            o.addProperty("msg", t == null ? "Destinatar negasit." : "Nu iti poti trimite bani tie.");
        } else {
            o.addProperty("found", true);
            o.addProperty("uuid", t.toString());
            o.addProperty("name", plugin.ids().nameOf(t));
            o.addProperty("flowId", plugin.ids().idOf(t));
        }
        send(p, "lookup", o);
    }

    private void sendMoney(Player p, JsonObject j) {
        UUID me = p.getUniqueId();
        UUID to = resolve(str(j, "to", ""));
        if (to == null || to.equals(me)) {
            res(p, "send", false, "Destinatar invalid.", null);
            return;
        }
        double amount = PayRules.round(num(j, "amount", 0));
        String err = spendCheck(me, amount);
        if (err == null) err = checkPin(p, str(j, "pin", ""));
        if (err == null && PayRules.needsExtraConfirm(amount, cfg.getDouble("limits.big-transfer-confirm", 5000)) && !bool(j, "confirm", false)) {
            JsonObject o = new JsonObject();
            o.addProperty("needConfirm", true);
            res(p, "send", false, "Transfer mare: confirma inca o data.", o);
            return;
        }
        if (err != null) {
            res(p, "send", false, err, null);
            return;
        }
        Move m = move(me, to, amount, "SEND", "TRANSFER", str(j, "note", ""), str(j, "idem", ""), "");
        finishMove(p, "send", m, to, amount);
    }

    private void finishMove(Player p, String act, Move m, UUID to, double amount) {
        if (m.err != null) {
            res(p, act, false, m.err, null);
            return;
        }
        JsonObject extra = new JsonObject();
        extra.add("receipt", receipt(m.tx, p.getUniqueId()));
        extra.addProperty("dup", m.dup);
        if (!m.dup && to != null) {
            NotifyApi.send(p, NotifyCategory.BANK_OUT, NotifyCategory.Prio.NORMAL, "Transfer trimis", PayRules.fmt(amount) + " catre " + plugin.ids().nameOf(to));
            notifyMoney(to, NotifyCategory.BANK_IN, "Transfer primit", PayRules.fmt(amount) + " de la " + p.getName());
            Player tp = Bukkit.getPlayer(to);
            if (tp != null) state(tp);
        }
        res(p, act, true, m.dup ? "Operatiune deja efectuata (fara dubla debitare)." : "Transfer reusit.", extra);
    }

    private void favAdd(Player p, JsonObject j) {
        UUID t = resolve(str(j, "q", ""));
        if (t == null || t.equals(p.getUniqueId())) {
            res(p, "fav.add", false, "Destinatar invalid.", null);
            return;
        }
        JsonObject f = new JsonObject();
        f.addProperty("owner", p.getUniqueId().toString());
        f.addProperty("target", t.toString());
        String alias = str(j, "alias", "").trim();
        f.addProperty("alias", alias.length() > 24 ? alias.substring(0, 24) : alias);
        store.put("fav", p.getUniqueId() + ":" + t, f);
        res(p, "fav.add", true, "Adaugat la favorite.", null);
    }

    private void favDel(Player p, JsonObject j) {
        String t = str(j, "target", "");
        JsonObject f = store.get("fav", p.getUniqueId() + ":" + t);
        if (f != null) {
            f.addProperty("deleted", true);
            store.put("fav", p.getUniqueId() + ":" + t, f);
        }
        res(p, "fav.del", true, "Sters din favorite.", null);
    }

    // ------------------------------------------------------------------ cereri de bani

    private void reqCreate(Player p, JsonObject j) {
        UUID me = p.getUniqueId();
        UUID from = resolve(str(j, "to", ""));
        double amount = PayRules.round(num(j, "amount", 0));
        String err = from == null || from.equals(me) ? "Destinatar invalid." : PayRules.checkAmount(amount, maxAmount());
        if (err != null) {
            res(p, "req.create", false, err, null);
            return;
        }
        JsonObject r = new JsonObject();
        String id = uid();
        r.addProperty("id", id);
        r.addProperty("requester", me.toString());
        r.addProperty("payer", from.toString());
        r.addProperty("amount", amount);
        String note = str(j, "note", "");
        r.addProperty("note", note.length() > 80 ? note.substring(0, 80) : note);
        r.addProperty("status", "PENDING");
        r.addProperty("ts", System.currentTimeMillis());
        store.put("req", id, r);
        notifyMoney(from, NotifyCategory.PAY_REQUEST, "Cerere de bani", p.getName() + " iti cere " + PayRules.fmt(amount));
        Player tp = Bukkit.getPlayer(from);
        if (tp != null) state(tp);
        res(p, "req.create", true, "Cerere trimisa. Nu se debiteaza nimic automat.", null);
    }

    private void reqAnswer(Player p, JsonObject j) {
        JsonObject r = store.get("req", str(j, "id", ""));
        UUID me = p.getUniqueId();
        if (r == null || !me.toString().equals(str(r, "payer", "")) || !PayRules.requestOpen(str(r, "status", ""))) {
            res(p, "req.answer", false, "Cerere indisponibila.", null);
            return;
        }
        String a = str(j, "a", "");
        UUID requester = UUID.fromString(r.get("requester").getAsString());
        if (a.equals("REJECT") || a.equals("POSTPONE")) {
            r.addProperty("status", a.equals("REJECT") ? "REJECTED" : "POSTPONED");
            store.put("req", r.get("id").getAsString(), r);
            audit(me, p.getName(), "REQ_" + a, r.get("id").getAsString(), "", "");
            if (a.equals("REJECT")) notifyMoney(requester, NotifyCategory.PAY_REQUEST, "Cerere respinsa", p.getName() + " a respins cererea.");
            res(p, "req.answer", true, a.equals("REJECT") ? "Cerere respinsa." : "Amanata.", null);
            return;
        }
        double amount = r.get("amount").getAsDouble();
        String err = spendCheck(me, amount);
        if (err == null) err = checkPin(p, str(j, "pin", ""));
        if (err != null) {
            res(p, "req.answer", false, err, null);
            return;
        }
        Move m = move(me, requester, amount, "REQUEST", "TRANSFER", r.get("note").getAsString(), "req:" + r.get("id").getAsString(), r.get("id").getAsString());
        if (m.err == null) {
            r.addProperty("status", "ACCEPTED");
            r.addProperty("txId", m.tx.get("id").getAsString());
            store.put("req", r.get("id").getAsString(), r);
        }
        finishMove(p, "req.answer", m, requester, amount);
    }

    // ------------------------------------------------------------------ QR / cod de plata

    private void qrMake(Player p, JsonObject j) {
        double amount = PayRules.round(num(j, "amount", 0));
        if (amount != 0 && PayRules.checkAmount(amount, maxAmount()) != null) {
            res(p, "qr.make", false, "Suma invalida.", null);
            return;
        }
        String tok = PayRules.newToken();
        JsonObject q = new JsonObject();
        q.addProperty("owner", p.getUniqueId().toString());
        q.addProperty("amount", amount);
        q.addProperty("exp", System.currentTimeMillis() + cfg.getInt("qr.code-minutes", 10) * 60_000L);
        store.put("qr", tok, q);
        JsonObject o = new JsonObject();
        o.addProperty("code", tok);
        o.addProperty("amount", amount);
        o.addProperty("exp", q.get("exp").getAsLong());
        send(p, "qr", o);
    }

    private JsonObject qrDoc(String code) {
        if (!PayRules.validToken(code)) return null;
        JsonObject q = store.get("qr", code);
        if (q == null || System.currentTimeMillis() > q.get("exp").getAsLong()) return null;
        return q;
    }

    private void qrResolve(Player p, JsonObject j) {
        JsonObject q = qrDoc(str(j, "code", "").trim().toUpperCase(Locale.ROOT));
        JsonObject o = new JsonObject();
        if (q == null || q.get("owner").getAsString().equals(p.getUniqueId().toString())) {
            o.addProperty("found", false);
            o.addProperty("msg", q == null ? "Cod invalid sau expirat." : "Nu poti plati propriul cod.");
        } else {
            UUID owner = UUID.fromString(q.get("owner").getAsString());
            o.addProperty("found", true);
            o.addProperty("name", plugin.ids().nameOf(owner));
            o.addProperty("amount", q.get("amount").getAsDouble());
        }
        send(p, "qr.info", o);
    }

    private void qrPay(Player p, JsonObject j) {
        String code = str(j, "code", "").trim().toUpperCase(Locale.ROOT);
        JsonObject q = qrDoc(code);
        if (q == null || q.get("owner").getAsString().equals(p.getUniqueId().toString())) {
            res(p, "qr.pay", false, "Cod invalid sau expirat.", null);
            return;
        }
        UUID to = UUID.fromString(q.get("owner").getAsString());
        double fixed = q.get("amount").getAsDouble();
        double amount = fixed > 0 ? fixed : PayRules.round(num(j, "amount", 0));
        String err = spendCheck(p.getUniqueId(), amount);
        if (err == null) err = checkPin(p, str(j, "pin", ""));
        if (err != null) {
            res(p, "qr.pay", false, err, null);
            return;
        }
        Move m = move(p.getUniqueId(), to, amount, "QR", "QR", "Plata prin cod", str(j, "idem", ""), code);
        finishMove(p, "qr.pay", m, to, amount);
    }

    // ------------------------------------------------------------------ carduri

    private List<JsonObject> cardsOf(UUID u) {
        return store.all("card", c -> u.toString().equals(str(c, "owner", "")) && !"REPLACED".equals(str(c, "status", "")));
    }

    private void cardNew(Player p, JsonObject j) {
        UUID me = p.getUniqueId();
        String type = str(j, "type", "SECUNDAR");
        if (!PayRules.validCardType(type)) {
            res(p, "card.new", false, "Tip de card invalid.", null);
            return;
        }
        String err = checkPin(p, str(j, "pin", ""));
        if (err == null && cardsOf(me).size() >= cfg.getInt("cards.max-per-player", 6)) err = "Ai atins numarul maxim de carduri.";
        if (err == null && type.equals("PRINCIPAL") && cardsOf(me).stream().anyMatch(c -> "PRINCIPAL".equals(str(c, "type", "")))) err = "Ai deja un card principal.";
        if (err != null) {
            res(p, "card.new", false, err, null);
            return;
        }
        createCard(me, type, !type.equals("PRINCIPAL"));
        audit(me, p.getName(), "CARD_NEW", me.toString(), "", type);
        res(p, "card.new", true, "Card emis. Activeaza-l pentru a-l folosi.", null);
    }

    private JsonObject createCard(UUID owner, String type, boolean inactive) {
        JsonObject c = new JsonObject();
        String id = uid();
        c.addProperty("id", id);
        c.addProperty("owner", owner.toString());
        c.addProperty("type", type);
        c.addProperty("number", PayRules.newCardNumber()); // ramane doar pe server
        c.addProperty("holder", plugin.ids().nameOf(owner).toUpperCase(Locale.ROOT));
        c.addProperty("expiry", System.currentTimeMillis() + cfg.getInt("cards.validity-days", 365) * 86_400_000L);
        c.addProperty("status", inactive ? "INACTIVE" : "ACTIVE");
        c.addProperty("created", System.currentTimeMillis());
        store.put("card", id, c);
        return c;
    }

    private void cardAct(Player p, JsonObject j) {
        UUID me = p.getUniqueId();
        JsonObject c = store.get("card", str(j, "id", ""));
        if (c == null || !me.toString().equals(str(c, "owner", ""))) {
            res(p, "card.act", false, "Card inexistent.", null);
            return;
        }
        String a = str(j, "a", "");
        String st = str(c, "status", "");
        String err = null;
        String msg = "Gata.";
        NotifyCategory cat = null;
        switch (a) {
            case "ACTIVATE":
                err = checkPin(p, str(j, "pin", ""));
                if (err == null && !st.equals("INACTIVE")) err = "Cardul nu poate fi activat.";
                if (err == null) {
                    c.addProperty("status", "ACTIVE");
                    msg = "Card activat.";
                    cat = NotifyCategory.PAY_CARD_OK;
                }
                break;
            case "TEMP_BLOCK":
                if (!st.equals("ACTIVE")) err = "Doar un card activ poate fi blocat temporar.";
                else {
                    c.addProperty("status", "TEMP_BLOCKED");
                    msg = "Card blocat temporar.";
                    cat = NotifyCategory.BANK_CARD;
                }
                break;
            case "BLOCK":
                if (st.equals("BLOCKED") || st.equals("LOST")) err = "Card deja blocat.";
                else {
                    c.addProperty("status", "BLOCKED");
                    msg = "Card blocat definitiv.";
                    cat = NotifyCategory.BANK_CARD;
                }
                break;
            case "LOST":
                if (st.equals("LOST")) err = "Deja raportat.";
                else {
                    c.addProperty("status", "LOST");
                    msg = "Card raportat pierdut si blocat.";
                    cat = NotifyCategory.BANK_CARD;
                }
                break;
            case "UNBLOCK":
                err = checkPin(p, str(j, "pin", ""));
                if (err == null && !st.equals("TEMP_BLOCKED")) err = "Doar blocarea temporara se poate anula.";
                if (err == null && "1".equals(str(c, "adminLock", ""))) err = "Cardul e blocat de administratie.";
                if (err == null) {
                    c.addProperty("status", "ACTIVE");
                    msg = "Card deblocat.";
                }
                break;
            case "REORDER":
                err = checkPin(p, str(j, "pin", ""));
                if (err == null && (st.equals("ACTIVE") || st.equals("INACTIVE") || st.equals("TEMP_BLOCKED"))) err = "Cardul curent e inca valid; blocheaza-l sau raporteaza-l intai.";
                if (err == null) {
                    c.addProperty("status", "REPLACED");
                    JsonObject n = createCard(me, str(c, "type", "SECUNDAR"), true);
                    n.addProperty("replaces", str(c, "id", ""));
                    store.put("card", n.get("id").getAsString(), n);
                    msg = "Card nou emis (inactiv). Activeaza-l.";
                }
                break;
            case "CHANGE_PIN":
                err = checkPin(p, str(j, "pin", ""));
                String np = str(j, "newPin", "");
                if (err == null && !PinLogic.validPin(np)) err = "PIN nou invalid (4-6 cifre).";
                if (err == null) {
                    String salt = PinLogic.newSalt();
                    c.addProperty("pinSalt", salt);
                    c.addProperty("pinHash", PinLogic.hash(salt, np));
                    msg = "PIN-ul cardului a fost schimbat.";
                }
                break;
            case "LIMIT":
                err = checkPin(p, str(j, "pin", ""));
                if (err == null) {
                    c.addProperty("limit", Math.max(0, Math.min(maxAmount(), PayRules.round(num(j, "limit", 0)))));
                    msg = "Limita cardului actualizata.";
                }
                break;
            default:
                err = "Actiune necunoscuta.";
        }
        if (err != null) {
            res(p, "card.act", false, err, null);
            return;
        }
        store.put("card", str(c, "id", ""), c);
        audit(me, p.getName(), "CARD_" + a, str(c, "id", ""), "", "");
        if (cat != null) NotifyApi.send(p, cat, NotifyCategory.Prio.NORMAL, cat == NotifyCategory.PAY_CARD_OK ? "Card activat" : "Card blocat", msg);
        res(p, "card.act", true, msg, null);
    }

    // ------------------------------------------------------------------ API pentru alte module (rate, finantare)

    /**
     * Incaseaza o suma din contul bancar al jucatorului, cu tranzactie in FLOWCITY PAY (vizibila in istoric, cu UUID), idempotent
     * pe cheia data. Fara PIN si fara limite de utilizator: se foloseste doar pentru obligatii acceptate explicit (ex. rate de
     * masina), iar apelantul notifica jucatorul. Intoarce id-ul tranzactiei sau null daca nu sunt fonduri.
     */
    public String autoDebit(UUID owner, double amount, String category, String note, String key) {
        if (store == null) return null;
        Move m = move(owner, null, amount, "FINANCE", "FINANCE:" + category, note, key, key);
        if (m.err != null || m.tx == null) return null;
        return str(m.tx, "id", "");
    }

    // ------------------------------------------------------------------ facturi

    private String billStatus(JsonObject b) {
        return PayRules.billStatus(str(b, "status", "UNPAID"), b.get("due").getAsLong(), System.currentTimeMillis());
    }

    private void billPay(Player p, JsonObject j) {
        UUID me = p.getUniqueId();
        if (!j.has("ids") || !j.get("ids").isJsonArray() || j.getAsJsonArray("ids").size() == 0 || j.getAsJsonArray("ids").size() > 20) {
            res(p, "bill.pay", false, "Alege cel putin o factura.", null);
            return;
        }
        List<JsonObject> bills = new ArrayList<>();
        double total = 0;
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (com.google.gson.JsonElement e : j.getAsJsonArray("ids")) {
            String id = e.getAsString();
            JsonObject b = store.get("bill", id);
            if (b == null || !seen.add(id) || !me.toString().equals(str(b, "owner", "")) || !PayRules.billPayable(billStatus(b))) {
                res(p, "bill.pay", false, "O factura nu mai poate fi platita.", null);
                return;
            }
            bills.add(b);
            total += b.get("amount").getAsDouble();
        }
        String err = spendCheck(me, PayRules.round(total));
        if (err == null) err = checkPin(p, str(j, "pin", ""));
        if (err == null && !plugin.bank().has(me, total)) err = "Fonduri insuficiente.";
        if (err != null) {
            if (err.startsWith("Fonduri")) NotifyApi.send(p, NotifyCategory.PAY_FUNDS, NotifyCategory.Prio.HIGH, "Fonduri insuficiente", "Nu poti plati facturile (" + PayRules.fmt(total) + ").");
            res(p, "bill.pay", false, err, null);
            return;
        }
        JsonArray rec = new JsonArray();
        for (JsonObject b : bills) {
            if (!PayRules.billPayable(billStatus(b))) continue; // nu platim de doua ori
            UUID issuer = b.has("issuer") && !b.get("issuer").getAsString().isEmpty() ? UUID.fromString(b.get("issuer").getAsString()) : null;
            Move m = move(me, issuer, b.get("amount").getAsDouble(), "BILL", "BILL:" + str(b, "category", "ALTELE"), str(b, "category", "") + " #" + str(b, "number", ""), "bill:" + str(b, "id", ""), str(b, "id", ""));
            if (m.err != null) continue;
            b.addProperty("status", "PAID");
            b.addProperty("paidTs", System.currentTimeMillis());
            b.addProperty("txId", m.tx.get("id").getAsString());
            store.put("bill", str(b, "id", ""), b);
            rec.add(receipt(m.tx, me));
            NotifyApi.send(p, NotifyCategory.PAY_BILL_PAID, NotifyCategory.Prio.NORMAL, "Factura platita", str(b, "category", "") + " #" + str(b, "number", "") + " - " + PayRules.fmt(b.get("amount").getAsDouble()));
        }
        JsonObject extra = new JsonObject();
        extra.add("receipts", rec);
        res(p, "bill.pay", rec.size() > 0, rec.size() > 0 ? "Facturi platite: " + rec.size() : "Nicio factura platita.", extra);
    }

    private JsonObject newBill(UUID owner, UUID issuer, String category, double amount, int days, String note) {
        JsonObject b = new JsonObject();
        String id = uid();
        b.addProperty("id", id);
        b.addProperty("number", "FC" + String.format(Locale.ROOT, "%08d", Math.floorMod(id.hashCode(), 100_000_000)) + (store.count("bill") % 100));
        b.addProperty("owner", owner.toString());
        b.addProperty("issuer", issuer == null ? "" : issuer.toString());
        b.addProperty("category", category);
        b.addProperty("amount", amount);
        b.addProperty("note", note);
        b.addProperty("created", System.currentTimeMillis());
        b.addProperty("due", System.currentTimeMillis() + Math.max(1, days) * 86_400_000L);
        b.addProperty("status", "UNPAID");
        store.put("bill", id, b);
        notifyMoney(owner, NotifyCategory.PAY_BILL_DUE, "Factura noua", category + ": " + PayRules.fmt(amount));
        return b;
    }

    // ------------------------------------------------------------------ plati recurente (transparente)

    private void recCreate(Player p, JsonObject j) {
        UUID me = p.getUniqueId();
        UUID to = resolve(str(j, "to", ""));
        double amount = PayRules.round(num(j, "amount", 0));
        int days = Math.max(cfg.getInt("recurring.min-days", 1), Math.min(365, integer(j, "days", 7)));
        String err = to == null || to.equals(me) ? "Destinatar invalid." : spendCheck(me, amount);
        if (err == null) err = checkPin(p, str(j, "pin", ""));
        if (err == null && store.all("rec", r -> me.toString().equals(str(r, "owner", "")) && !bool(r, "deleted", false)).size() >= cfg.getInt("recurring.max-per-player", 10)) err = "Prea multe plati recurente.";
        if (err != null) {
            res(p, "rec.create", false, err, null);
            return;
        }
        JsonObject r = new JsonObject();
        String id = uid();
        r.addProperty("id", id);
        r.addProperty("owner", me.toString());
        r.addProperty("to", to.toString());
        r.addProperty("amount", amount);
        r.addProperty("days", days);
        r.addProperty("next", PayRules.nextRun(System.currentTimeMillis(), days));
        r.addProperty("active", true);
        String note = str(j, "note", "");
        r.addProperty("note", note.length() > 60 ? note.substring(0, 60) : note);
        store.put("rec", id, r);
        audit(me, p.getName(), "REC_NEW", id, "", amount + "/" + days + "z");
        res(p, "rec.create", true, "Plata recurenta creata. Prima executie: peste " + days + " zile.", null);
    }

    private void recAct(Player p, JsonObject j) {
        JsonObject r = store.get("rec", str(j, "id", ""));
        if (r == null || !p.getUniqueId().toString().equals(str(r, "owner", "")) || bool(r, "deleted", false)) {
            res(p, "rec.act", false, "Plata inexistenta.", null);
            return;
        }
        String a = str(j, "a", "");
        if (a.equals("DELETE")) r.addProperty("deleted", true);
        else if (a.equals("TOGGLE")) r.addProperty("active", !bool(r, "active", true));
        else {
            res(p, "rec.act", false, "Actiune necunoscuta.", null);
            return;
        }
        store.put("rec", str(r, "id", ""), r);
        audit(p.getUniqueId(), p.getName(), "REC_" + a, str(r, "id", ""), "", "");
        res(p, "rec.act", true, "Gata.", null);
    }

    // ------------------------------------------------------------------ economii

    private void goalCreate(Player p, JsonObject j) {
        UUID me = p.getUniqueId();
        String name = str(j, "name", "").trim();
        double target = PayRules.round(num(j, "target", 0));
        List<JsonObject> mine = store.all("goal", g -> me.toString().equals(str(g, "owner", "")) && !bool(g, "deleted", false));
        String err = name.isEmpty() ? "Da un nume obiectivului." : PayRules.checkAmount(target, maxAmount());
        if (err == null && mine.size() >= cfg.getInt("savings.max-goals", 8)) err = "Prea multe obiective.";
        if (err != null) {
            res(p, "goal.create", false, err, null);
            return;
        }
        JsonObject g = new JsonObject();
        String id = uid();
        g.addProperty("id", id);
        g.addProperty("owner", me.toString());
        g.addProperty("name", name.length() > 24 ? name.substring(0, 24) : name);
        g.addProperty("target", target);
        g.addProperty("saved", 0.0);
        g.addProperty("lastInterest", System.currentTimeMillis());
        store.put("goal", id, g);
        res(p, "goal.create", true, "Obiectiv creat.", null);
    }

    private void goalMove(Player p, JsonObject j) {
        UUID me = p.getUniqueId();
        JsonObject g = store.get("goal", str(j, "id", ""));
        if (g == null || !me.toString().equals(str(g, "owner", "")) || bool(g, "deleted", false)) {
            res(p, "goal.move", false, "Obiectiv inexistent.", null);
            return;
        }
        double amount = PayRules.round(num(j, "amount", 0));
        boolean in = "IN".equals(str(j, "dir", "IN"));
        String err = PayRules.checkAmount(amount, maxAmount());
        if (err == null && !in && amount > g.get("saved").getAsDouble() + 1e-9) err = "Nu ai atat de mult in obiectiv.";
        if (err == null) err = checkPin(p, str(j, "pin", ""));
        if (err != null) {
            res(p, "goal.move", false, err, null);
            return;
        }
        Move m = in
            ? move(me, null, amount, "GOAL_IN", "SAVINGS", g.get("name").getAsString(), str(j, "idem", ""), g.get("id").getAsString())
            : move(null, me, amount, "GOAL_OUT", "SAVINGS", g.get("name").getAsString(), null, g.get("id").getAsString());
        if (m.err != null) {
            res(p, "goal.move", false, m.err, null);
            return;
        }
        if (!m.dup) {
            g.addProperty("saved", PayRules.round(g.get("saved").getAsDouble() + (in ? amount : -amount)));
            store.put("goal", g.get("id").getAsString(), g);
        }
        res(p, "goal.move", true, in ? "Banii au fost puși deoparte." : "Banii au fost readusi in cont.", null);
    }

    private void goalDel(Player p, JsonObject j) {
        UUID me = p.getUniqueId();
        JsonObject g = store.get("goal", str(j, "id", ""));
        if (g == null || !me.toString().equals(str(g, "owner", "")) || bool(g, "deleted", false)) {
            res(p, "goal.del", false, "Obiectiv inexistent.", null);
            return;
        }
        double saved = g.get("saved").getAsDouble();
        if (saved > 0) {
            Move m = move(null, me, saved, "GOAL_OUT", "SAVINGS", g.get("name").getAsString(), null, g.get("id").getAsString());
            if (m.err != null) {
                res(p, "goal.del", false, m.err, null);
                return;
            }
        }
        g.addProperty("saved", 0.0);
        g.addProperty("deleted", true);
        store.put("goal", g.get("id").getAsString(), g);
        res(p, "goal.del", true, "Obiectiv sters; suma a revenit in cont.", null);
    }

    // ------------------------------------------------------------------ tranzactii / statistici

    private boolean involves(JsonObject t, UUID u) {
        String s = u.toString();
        return s.equals(str(t, "from", "")) || s.equals(str(t, "to", ""));
    }

    private JsonObject view(JsonObject t, UUID u) {
        JsonObject o = t.deepCopy();
        o.remove("idem");
        boolean out = u.toString().equals(str(t, "from", ""));
        o.addProperty("dir", out ? "OUT" : "IN");
        o.addProperty("other", nameOfRef(out ? str(t, "to", "") : str(t, "from", "")));
        return o;
    }

    private void txList(Player p, JsonObject j) {
        UUID me = p.getUniqueId();
        String q = str(j, "q", "").toLowerCase(Locale.ROOT);
        String kind = str(j, "kind", "");
        String dir = str(j, "dir", "");
        long from = (long) num(j, "from", 0);
        long to = (long) num(j, "to", Long.MAX_VALUE);
        double min = num(j, "min", 0);
        double max = num(j, "max", Double.MAX_VALUE);
        boolean asc = "ASC".equals(str(j, "sort", "DESC"));
        boolean byAmount = "AMOUNT".equals(str(j, "by", "TS"));
        int page = Math.max(0, integer(j, "page", 0));
        int size = Math.max(5, Math.min(50, integer(j, "size", 15)));
        List<JsonObject> l = new ArrayList<>();
        for (JsonObject t : store.all("tx", o -> involves(o, me))) {
            JsonObject v = view(t, me);
            long ts = v.get("ts").getAsLong();
            double a = v.get("amount").getAsDouble();
            if (ts < from || ts > to || a < min || a > max) continue;
            if (!kind.isEmpty() && !kind.equals(str(v, "kind", ""))) continue;
            if (!dir.isEmpty() && !dir.equals(str(v, "dir", ""))) continue;
            if (!q.isEmpty() && !(str(v, "other", "").toLowerCase(Locale.ROOT).contains(q) || str(v, "note", "").toLowerCase(Locale.ROOT).contains(q) || str(v, "id", "").startsWith(q))) continue;
            l.add(v);
        }
        l.sort((x, y) -> byAmount ? Double.compare(x.get("amount").getAsDouble(), y.get("amount").getAsDouble()) : Long.compare(x.get("ts").getAsLong(), y.get("ts").getAsLong()));
        if (!asc) Collections.reverse(l);
        JsonArray arr = new JsonArray();
        for (int i = page * size; i < Math.min(l.size(), (page + 1) * size); i++) arr.add(l.get(i));
        JsonObject o = new JsonObject();
        o.add("items", arr);
        o.addProperty("total", l.size());
        o.addProperty("page", page);
        o.addProperty("size", size);
        send(p, "tx.list", o);
    }

    private void stats(Player p, JsonObject j) {
        UUID me = p.getUniqueId();
        long now = System.currentTimeMillis();
        String period = str(j, "period", "30d");
        long start = period.equals("custom") ? (long) num(j, "from", now - 30 * 86_400_000L) : PayRules.periodStart(period, now, 0);
        long end = period.equals("custom") ? (long) num(j, "to", now) : now;
        double in = 0, out = 0;
        Map<String, Double> cats = new java.util.TreeMap<>();
        for (JsonObject t : store.all("tx", o -> involves(o, me))) {
            long ts = t.get("ts").getAsLong();
            if (ts < start || ts > end) continue;
            double a = t.get("amount").getAsDouble();
            if (me.toString().equals(str(t, "from", ""))) {
                String k = str(t, "kind", "");
                if (k.equals("GOAL_IN")) continue; // mutare intre conturi proprii, nu cheltuiala
                out += a;
                cats.merge(str(t, "cat", "TRANSFER"), a, Double::sum);
            } else {
                if (str(t, "kind", "").equals("GOAL_OUT")) continue;
                in += a;
            }
        }
        JsonObject o = new JsonObject();
        o.addProperty("period", period);
        o.addProperty("in", PayRules.round(in));
        o.addProperty("out", PayRules.round(out));
        JsonObject c = new JsonObject();
        for (Map.Entry<String, Double> e : cats.entrySet()) c.addProperty(e.getKey(), PayRules.round(e.getValue()));
        o.add("cats", c);
        send(p, "stats", o);
    }

    // ------------------------------------------------------------------ starea trimisa clientului

    private void state(Player p) {
        UUID me = p.getUniqueId();
        long now = System.currentTimeMillis();
        JsonObject s = new JsonObject();
        s.addProperty("name", p.getName());
        s.addProperty("flowId", plugin.ids().idOf(me));
        s.addProperty("balance", plugin.bank().balance(me));
        double saved = 0;
        JsonObject a = acct(me);
        s.addProperty("hasPin", a.has("hash"));
        s.addProperty("perTx", a.get("perTx").getAsDouble());
        s.addProperty("daily", a.get("daily").getAsDouble());
        s.addProperty("spentToday", spentToday(me));
        s.addProperty("bigConfirm", cfg.getDouble("limits.big-transfer-confirm", 5000));
        s.addProperty("admin", isAdmin(p));
        s.addProperty("interestRate", cfg.getDouble("savings.interest-rate", 0.005));
        s.addProperty("interestHours", cfg.getInt("savings.interest-period-hours", 24));
        JsonArray cards = new JsonArray();
        for (JsonObject c : cardsOf(me)) {
            JsonObject o = new JsonObject();
            String num = str(c, "number", "");
            o.addProperty("id", str(c, "id", ""));
            o.addProperty("type", str(c, "type", ""));
            o.addProperty("masked", PayRules.mask(num)); // numarul complet nu pleaca niciodata spre client
            o.addProperty("holder", str(c, "holder", ""));
            o.addProperty("expiry", c.get("expiry").getAsLong());
            o.addProperty("status", c.get("expiry").getAsLong() < now && str(c, "status", "").equals("ACTIVE") ? "EXPIRED" : str(c, "status", ""));
            o.addProperty("limit", c.has("limit") ? c.get("limit").getAsDouble() : 0);
            o.addProperty("hasPin", c.has("pinHash"));
            cards.add(o);
        }
        s.add("cards", cards);
        JsonArray goals = new JsonArray();
        for (JsonObject g : store.all("goal", g -> me.toString().equals(str(g, "owner", "")) && !bool(g, "deleted", false))) {
            goals.add(g);
            saved += g.get("saved").getAsDouble();
        }
        s.add("goals", goals);
        s.addProperty("saved", PayRules.round(saved));
        JsonArray bills = new JsonArray();
        for (JsonObject b : store.all("bill", b -> me.toString().equals(str(b, "owner", "")))) {
            JsonObject o = b.deepCopy();
            o.addProperty("status", billStatus(b));
            bills.add(o);
        }
        s.add("bills", bills);
        JsonArray reqIn = new JsonArray();
        JsonArray reqOut = new JsonArray();
        for (JsonObject r : store.all("req", r -> involvesReq(r, me))) {
            JsonObject o = r.deepCopy();
            o.addProperty("payerName", nameOfRef(str(r, "payer", "")));
            o.addProperty("requesterName", nameOfRef(str(r, "requester", "")));
            (me.toString().equals(str(r, "payer", "")) ? reqIn : reqOut).add(o);
        }
        s.add("reqIn", reqIn);
        s.add("reqOut", reqOut);
        JsonArray rec = new JsonArray();
        for (JsonObject r : store.all("rec", r -> me.toString().equals(str(r, "owner", "")) && !bool(r, "deleted", false))) {
            JsonObject o = r.deepCopy();
            o.addProperty("toName", nameOfRef(str(r, "to", "")));
            rec.add(o);
        }
        s.add("rec", rec);
        JsonArray favs = new JsonArray();
        for (JsonObject f : store.all("fav", f -> me.toString().equals(str(f, "owner", "")) && !bool(f, "deleted", false))) {
            JsonObject o = f.deepCopy();
            o.addProperty("name", nameOfRef(str(f, "target", "")));
            favs.add(o);
        }
        s.add("favs", favs);
        List<JsonObject> txs = store.all("tx", o -> involves(o, me));
        txs.sort((x, y) -> Long.compare(y.get("ts").getAsLong(), x.get("ts").getAsLong()));
        JsonArray recent = new JsonArray();
        for (int i = 0; i < Math.min(8, txs.size()); i++) recent.add(view(txs.get(i), me));
        s.add("recent", recent);
        // destinatari recenti (unici)
        JsonArray recents = new JsonArray();
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (JsonObject t : txs) {
            if (!me.toString().equals(str(t, "from", "")) || !str(t, "kind", "").equals("SEND")) continue;
            if (seen.add(str(t, "to", "")) && recents.size() < 5) {
                JsonObject o = new JsonObject();
                o.addProperty("target", str(t, "to", ""));
                o.addProperty("name", nameOfRef(str(t, "to", "")));
                recents.add(o);
            }
        }
        s.add("recents", recents);
        send(p, "state", s);
    }

    private boolean involvesReq(JsonObject r, UUID me) {
        return me.toString().equals(str(r, "payer", "")) || me.toString().equals(str(r, "requester", ""));
    }

    // ------------------------------------------------------------------ joburi programate (la 60 s)

    private void tick() {
        long now = System.currentTimeMillis();
        // facturi scadente: o singura notificare cand trec in OVERDUE
        for (JsonObject b : store.all("bill", null)) {
            if (bool(b, "notifiedOverdue", false)) continue;
            if (PayRules.BILL_OVERDUE.equals(billStatus(b))) {
                b.addProperty("notifiedOverdue", true);
                store.put("bill", str(b, "id", ""), b);
                notifyMoney(UUID.fromString(str(b, "owner", "")), NotifyCategory.PAY_BILL_DUE, "Factura restanta", str(b, "category", "") + " #" + str(b, "number", ""));
            }
        }
        // cereri expirate
        long exp = cfg.getInt("requests.expire-days", 7) * 86_400_000L;
        for (JsonObject r : store.all("req", null)) {
            if (str(r, "status", "").equals("PENDING") && now - r.get("ts").getAsLong() > exp) {
                r.addProperty("status", "EXPIRED");
                store.put("req", str(r, "id", ""), r);
            }
        }
        // plati recurente
        for (JsonObject r : store.all("rec", null)) {
            if (bool(r, "deleted", false) || !bool(r, "active", true) || r.get("next").getAsLong() > now) continue;
            UUID owner = UUID.fromString(str(r, "owner", ""));
            UUID to = UUID.fromString(str(r, "to", ""));
            double amount = r.get("amount").getAsDouble();
            long next = r.get("next").getAsLong();
            String key = "rec:" + str(r, "id", "") + ":" + next; // idempotent pe ciclu
            String lim = spendCheck(owner, amount);
            Move m = lim != null ? null : move(owner, to, amount, "RECURRING", "RECURRING", str(r, "note", ""), key, str(r, "id", ""));
            if (m != null && m.err == null && !m.dup) {
                notifyMoney(owner, NotifyCategory.PAY_RECURRING, "Plata recurenta", PayRules.fmt(amount) + " catre " + plugin.ids().nameOf(to));
                notifyMoney(to, NotifyCategory.BANK_IN, "Transfer primit", PayRules.fmt(amount) + " de la " + plugin.ids().nameOf(owner));
            } else if (m != null && m.err != null) {
                notifyMoney(owner, NotifyCategory.PAY_FUNDS, "Plata recurenta esuata", "Fonduri insuficiente pentru " + PayRules.fmt(amount));
            }
            r.addProperty("next", PayRules.nextRun(next, integer(r, "days", 7))); // nu ramane blocata: trece la ciclul urmator
            store.put("rec", str(r, "id", ""), r);
        }
        // dobanda la economii
        long period = cfg.getInt("savings.interest-period-hours", 24) * 3_600_000L;
        double rate = cfg.getDouble("savings.interest-rate", 0.005);
        for (JsonObject g : store.all("goal", null)) {
            if (bool(g, "deleted", false)) continue;
            long last = g.get("lastInterest").getAsLong();
            int n = PayRules.periodsElapsed(last, now, period);
            if (n <= 0) continue;
            double i = PayRules.interest(g.get("saved").getAsDouble(), rate, n);
            g.addProperty("lastInterest", last + n * period);
            if (i > 0) {
                g.addProperty("saved", PayRules.round(g.get("saved").getAsDouble() + i));
                JsonObject t = new JsonObject();
                String id = uid();
                t.addProperty("id", id);
                t.addProperty("ts", now);
                t.addProperty("kind", "INTEREST");
                t.addProperty("cat", "INTEREST");
                t.addProperty("from", "BANK");
                t.addProperty("to", str(g, "owner", ""));
                t.addProperty("amount", i);
                t.addProperty("note", str(g, "name", ""));
                t.addProperty("ref", str(g, "id", ""));
                t.addProperty("idem", "");
                t.addProperty("status", "OK");
                store.put("tx", id, t); // dobanda se adauga la suma pusa deoparte (nu in cont): inregistrata corect
            }
            store.put("goal", str(g, "id", ""), g);
        }
    }

    // ------------------------------------------------------------------ FAdmin "FLOWCITY BANK"

    private boolean admGuard(Player p, String act, JsonObject j, boolean needReason) {
        if (!isAdmin(p)) {
            res(p, act, false, "Nu ai permisiunea.", null);
            return false;
        }
        if (needReason && reasonOf(j).length() < 5) {
            res(p, act, false, "Motivul (min. 5 caractere) este obligatoriu.", null);
            return false;
        }
        return true;
    }

    private JsonObject accountRow(UUID u) {
        JsonObject o = new JsonObject();
        o.addProperty("uuid", u.toString());
        o.addProperty("name", plugin.ids().nameOf(u));
        o.addProperty("flowId", plugin.ids().idOf(u));
        o.addProperty("balance", plugin.bank().balance(u));
        o.addProperty("cards", cardsOf(u).size());
        o.addProperty("hasPin", acct(u).has("hash"));
        return o;
    }

    private void admSearch(Player p, JsonObject j) {
        if (!admGuard(p, "adm.search", j, false)) return;
        UUID u = resolve(str(j, "q", ""));
        JsonArray arr = new JsonArray();
        if (u != null) arr.add(accountRow(u));
        JsonObject o = new JsonObject();
        o.add("items", arr);
        send(p, "adm.search", o);
    }

    private void admView(Player p, JsonObject j) {
        if (!admGuard(p, "adm.view", j, false)) return;
        UUID u = resolve(str(j, "uuid", ""));
        if (u == null) return;
        JsonObject o = accountRow(u);
        JsonArray cards = new JsonArray();
        for (JsonObject c : cardsOf(u)) {
            JsonObject x = new JsonObject();
            x.addProperty("id", str(c, "id", ""));
            x.addProperty("type", str(c, "type", ""));
            x.addProperty("masked", PayRules.mask(str(c, "number", "")));
            x.addProperty("status", str(c, "status", ""));
            cards.add(x);
        }
        o.add("cardList", cards);
        JsonArray txs = new JsonArray();
        List<JsonObject> l = store.all("tx", t -> involves(t, u));
        l.sort((x, y) -> Long.compare(y.get("ts").getAsLong(), x.get("ts").getAsLong()));
        for (int i = 0; i < Math.min(15, l.size()); i++) txs.add(view(l.get(i), u));
        o.add("tx", txs);
        JsonArray bills = new JsonArray();
        for (JsonObject b : store.all("bill", b -> u.toString().equals(str(b, "owner", "")))) {
            JsonObject x = b.deepCopy();
            x.addProperty("status", billStatus(b));
            bills.add(x);
        }
        o.add("bills", bills);
        JsonObject a = acct(u);
        o.addProperty("perTx", a.get("perTx").getAsDouble());
        o.addProperty("daily", a.get("daily").getAsDouble());
        send(p, "adm.view", o);
    }

    private void admCard(Player p, JsonObject j) {
        if (!admGuard(p, "adm.card", j, true)) return;
        JsonObject c = store.get("card", str(j, "id", ""));
        if (c == null) {
            res(p, "adm.card", false, "Card inexistent.", null);
            return;
        }
        boolean block = "BLOCK".equals(str(j, "a", "BLOCK"));
        c.addProperty("status", block ? "BLOCKED" : "ACTIVE");
        c.addProperty("adminLock", block ? "1" : "");
        store.put("card", str(c, "id", ""), c);
        audit(p.getUniqueId(), p.getName(), "ADM_CARD_" + (block ? "BLOCK" : "UNBLOCK"), str(c, "id", ""), reasonOf(j), "owner=" + str(c, "owner", ""));
        UUID owner = UUID.fromString(str(c, "owner", ""));
        if (block) notifyMoney(owner, NotifyCategory.BANK_CARD, "Card blocat", "Un card a fost blocat de administratie.");
        res(p, "adm.card", true, block ? "Card blocat." : "Card deblocat.", null);
    }

    private void admBill(Player p, JsonObject j) {
        if (!admGuard(p, "adm.bill", j, true)) return;
        UUID owner = resolve(str(j, "uuid", ""));
        double amount = PayRules.round(num(j, "amount", 0));
        String err = owner == null ? "Jucator negasit." : PayRules.checkAmount(amount, maxAmount());
        if (err != null) {
            res(p, "adm.bill", false, err, null);
            return;
        }
        String cat = str(j, "category", "ALTELE").toUpperCase(Locale.ROOT);
        if (cat.length() > 20) cat = cat.substring(0, 20);
        JsonObject b = newBill(owner, null, cat, amount, integer(j, "days", cfg.getInt("bills.default-due-days", 7)), reasonOf(j));
        audit(p.getUniqueId(), p.getName(), "ADM_BILL_ISSUE", str(b, "id", ""), reasonOf(j), "owner=" + owner + " " + amount);
        res(p, "adm.bill", true, "Factura emisa.", null);
    }

    private void admBillCancel(Player p, JsonObject j) {
        if (!admGuard(p, "adm.billcancel", j, true)) return;
        JsonObject b = store.get("bill", str(j, "id", ""));
        if (b == null || !PayRules.billPayable(billStatus(b))) {
            res(p, "adm.billcancel", false, "Factura nu poate fi anulata.", null);
            return;
        }
        b.addProperty("status", "CANCELLED");
        store.put("bill", str(b, "id", ""), b);
        audit(p.getUniqueId(), p.getName(), "ADM_BILL_CANCEL", str(b, "id", ""), reasonOf(j), "");
        res(p, "adm.billcancel", true, "Factura anulata.", null);
    }

    private void admLimits(Player p, JsonObject j) {
        if (!admGuard(p, "adm.limits", j, true)) return;
        UUID u = resolve(str(j, "uuid", ""));
        if (u == null) {
            res(p, "adm.limits", false, "Jucator negasit.", null);
            return;
        }
        JsonObject a = acct(u);
        a.addProperty("perTx", Math.max(0, Math.min(maxAmount(), PayRules.round(num(j, "perTx", a.get("perTx").getAsDouble())))));
        a.addProperty("daily", Math.max(0, Math.min(maxAmount() * 10, PayRules.round(num(j, "daily", a.get("daily").getAsDouble())))));
        saveAcct(u, a);
        audit(p.getUniqueId(), p.getName(), "ADM_LIMITS", u.toString(), reasonOf(j), a.get("perTx") + "/" + a.get("daily"));
        res(p, "adm.limits", true, "Limite setate.", null);
    }

    private void admReport(Player p, JsonObject j) {
        if (!admGuard(p, "adm.report", j, false)) return;
        long since = System.currentTimeMillis() - 86_400_000L;
        double vol = 0;
        int n = 0;
        JsonArray sus = new JsonArray();
        Map<String, List<Long>> burst = new HashMap<>();
        double susAmount = cfg.getDouble("suspicious.amount", 20000);
        int susBurst = cfg.getInt("suspicious.burst-count", 8);
        List<JsonObject> all = store.all("tx", t -> t.get("ts").getAsLong() >= since);
        all.sort((x, y) -> Long.compare(x.get("ts").getAsLong(), y.get("ts").getAsLong()));
        for (JsonObject t : all) {
            n++;
            vol += t.get("amount").getAsDouble();
            String from = str(t, "from", "");
            long ts = t.get("ts").getAsLong();
            boolean flag = t.get("amount").getAsDouble() >= susAmount;
            String why = flag ? "suma mare" : "";
            List<Long> b = burst.computeIfAbsent(from, k -> new ArrayList<>());
            b.add(ts);
            b.removeIf(x -> ts - x > 600_000L);
            if (!"BANK".equals(from) && b.size() >= susBurst) {
                flag = true;
                why = "rafala de tranzactii";
            }
            if (flag && sus.size() < 40) {
                JsonObject o = view(t, UUID.fromString("00000000-0000-0000-0000-000000000000"));
                o.addProperty("fromName", nameOfRef(from));
                o.addProperty("toName", nameOfRef(str(t, "to", "")));
                o.addProperty("why", why);
                sus.add(o);
            }
        }
        JsonObject o = new JsonObject();
        o.addProperty("tx24h", n);
        o.addProperty("volume24h", PayRules.round(vol));
        o.addProperty("accounts", store.count("acct"));
        o.addProperty("cards", store.count("card"));
        o.addProperty("billsUnpaid", store.all("bill", b -> PayRules.billPayable(billStatus(b))).size());
        o.add("suspicious", sus);
        send(p, "adm.report", o);
    }

    private void admOps(Player p, JsonObject j) {
        if (!admGuard(p, "adm.ops", j, false)) return;
        List<JsonObject> l = store.all("audit", a -> str(a, "action", "").startsWith("ADM_"));
        l.sort((x, y) -> Long.compare(y.get("ts").getAsLong(), x.get("ts").getAsLong()));
        JsonArray arr = new JsonArray();
        for (int i = 0; i < Math.min(60, l.size()); i++) arr.add(l.get(i));
        JsonObject o = new JsonObject();
        o.add("items", arr);
        send(p, "adm.ops", o);
    }
}
