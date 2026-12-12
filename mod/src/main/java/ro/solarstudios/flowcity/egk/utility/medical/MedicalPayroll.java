package ro.solarstudios.flowcity.egk.utility.medical;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.Executor;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import ro.solarstudios.flowcity.egk.utility.EUtility;
import ro.solarstudios.flowcity.egk.core.db.DatabaseManager;
import ro.solarstudios.flowcity.egk.core.util.EconomyBridge;
import ro.solarstudios.flowcity.egk.core.util.EconomyManager;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalData;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalPackets;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalRoster;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalService;

public final class MedicalPayroll {
    public static final String SCHEMA = "CREATE TABLE IF NOT EXISTS egk_medical_pay (pay_key VARCHAR(80) PRIMARY KEY, amount BIGINT NOT NULL, status VARCHAR(12) NOT NULL, approver VARCHAR(36) NOT NULL, created BIGINT NOT NULL)";

    private static Receipt lookup(Connection db, String key) throws SQLException {
        try (PreparedStatement st = db.prepareStatement("SELECT amount,status,approver,created FROM egk_medical_pay WHERE pay_key=?");){
            Receipt receipt;
            block12: {
                st.setString(1, key);
                ResultSet rows = st.executeQuery();
                try {
                    Receipt receipt2 = receipt = rows.next() ? new Receipt(rows.getLong(1), rows.getString(2), rows.getString(3), rows.getLong(4)) : null;
                    if (rows == null) break block12;
                }
                catch (Throwable throwable) {
                    if (rows != null) {
                        try {
                            rows.close();
                        }
                        catch (Throwable throwable2) {
                            throwable.addSuppressed(throwable2);
                        }
                    }
                    throw throwable;
                }
                rows.close();
            }
            return receipt;
        }
    }

    static boolean reserve(Connection db, String key, UUID member, long amount, UUID author, boolean vault) throws SQLException {
        PreparedStatement st = null;
        if (amount <= 0L) {
            throw new IllegalArgumentException();
        }
        db.setAutoCommit(false);
        try {
            if (MedicalPayroll.lookup(db, key) != null) {
                db.rollback();
                boolean bl = false;
                return bl;
            }
            try (PreparedStatement st = db.prepareStatement("INSERT INTO egk_medical_pay (pay_key,amount,status,approver,created) VALUES (?,?,?,?,?)");){
                st.setString(1, key);
                st.setLong(2, amount);
                st.setString(3, vault ? "REVIEW" : "PAID");
                st.setString(4, author.toString());
                st.setLong(5, System.currentTimeMillis());
                st.executeUpdate();
            }
            if (!vault) {
                st = db.prepareStatement("UPDATE egk_players SET bank=bank+? WHERE uuid=?");
                try {
                    st.setLong(1, amount);
                    st.setString(2, member.toString());
                    if (st.executeUpdate() != 1) {
                        throw new SQLException("Cont bancar indisponibil");
                    }
                }
                finally {
                    if (st != null) {
                        st.close();
                    }
                }
            }
            db.commit();
            boolean st2 = true;
            return st2;
        }
        catch (RuntimeException | SQLException e) {
            db.rollback();
            throw e;
        }
        finally {
            db.setAutoCommit(true);
        }
    }

    static boolean confirm(Connection db, String key) throws SQLException {
        try (PreparedStatement st = db.prepareStatement("UPDATE egk_medical_pay SET status='PAID' WHERE pay_key=? AND status='REVIEW'");){
            st.setString(1, key);
            boolean bl = st.executeUpdate() == 1;
            return bl;
        }
    }

    private static <T> CompletableFuture<T> query(Query<T> task) {
        return DatabaseManager.queryAsync(db -> {
            try {
                return task.run((Connection)db);
            }
            catch (SQLException e) {
                throw new CompletionException(e);
            }
        });
    }

    static void view(ServerPlayer p, MedicalService.Session s, MedicalPackets.View v) {
        ScreenState state = s.pay;
        String prefix = String.valueOf(s.person) + "/" + String.valueOf(s.week) + "/";
        int tick = p.server.getTickCount();
        if (!state.prefix.equals(prefix)) {
            state = s.pay = new ScreenState();
            state.prefix = prefix;
        }
        ScreenState page = state;
        if (!page.loading && tick >= page.refresh) {
            page.loading = true;
            page.refresh = tick + 100;
            MedicalPayroll.query(db -> {
                HashMap<String, Receipt> result = new HashMap<String, Receipt>();
                for (String kind : List.of("base", "bonus")) {
                    Receipt receipt = MedicalPayroll.lookup(db, prefix + kind);
                    if (receipt == null) continue;
                    result.put(kind, receipt);
                }
                return result;
            }).whenCompleteAsync((result, err) -> {
                page.loading = false;
                boolean bl = page.ready = err == null;
                if (err == null) {
                    page.receipts = result;
                    page.error = "";
                } else {
                    page.error = "Registrul bancar indisponibil";
                }
            }, (Executor)p.server);
        }
        MedicalRoster.Week week = MedicalService.roster(p).week(s.person, s.week);
        if (!page.ready) {
            v.lines.add(page.error.isEmpty() ? "Se verifica registrul bancar..." : page.error);
            return;
        }
        for (String kind : List.of("base", "bonus")) {
            String label = kind.equals("base") ? "Salariu" : "Bonus";
            Receipt receipt = page.receipts.get(kind);
            if (MedicalData.get((MinecraftServer)p.server).paying.contains(prefix + kind)) {
                v.lines.add(label + " / In curs");
                continue;
            }
            if (receipt != null) {
                v.lines.add(label + " / " + (receipt.status.equals("PAID") ? "Platit" : "De verificat") + " / " + receipt.amount + " lei");
                v.lines.add(String.valueOf(Instant.ofEpochMilli(receipt.created)) + " / " + receipt.approver);
                if (!receipt.status.equals("REVIEW") || !p.hasPermissions(3) || !MedicalService.roster(p).allowed(p.getUUID(), MedicalRoster.Right.APPROVE)) continue;
                v.hint = "CONFIRM dupa verificarea in banca";
                v.button("confirm/" + kind, "Confirma " + label);
                continue;
            }
            if (!s.week.isBefore(MedicalRoster.monday(MedicalRoster.date(System.currentTimeMillis()))) || !MedicalService.roster(p).allowed(p.getUUID(), MedicalRoster.Right.APPROVE) || (kind.equals("base") ? week.amount() : week.bonus()) <= 0L) continue;
            v.button("pay/" + kind, "Plateste " + label);
        }
    }

    static void action(ServerPlayer p, MedicalService.Session s, String action, String input) {
        CompletionStage<Boolean> operation;
        UUID member = s.person;
        UUID author = p.getUUID();
        MinecraftServer server = p.server;
        String kind = action.substring(action.indexOf(47) + 1);
        String key = String.valueOf(member) + "/" + String.valueOf(s.week) + "/" + kind;
        ScreenState page = s.pay;
        if (action.startsWith("confirm/") && !input.equals("CONFIRM")) {
            throw new IllegalArgumentException();
        }
        Set<String> paying = MedicalData.get((MinecraftServer)server).paying;
        if (!paying.add(key)) {
            throw new IllegalArgumentException();
        }
        if (action.startsWith("confirm/")) {
            operation = MedicalPayroll.query(db -> MedicalPayroll.confirm(db, key));
            MedicalService.roster((ServerPlayer)p).audit.add(new MedicalRoster.Audit(System.currentTimeMillis(), p.getScoreboardName(), "Reconciliere " + key));
        } else {
            MedicalRoster.Week week = MedicalService.roster(p).week(member, s.week);
            long amount = kind.equals("base") ? week.amount() : week.bonus();
            boolean vault = EconomyBridge.isAvailable();
            operation = MedicalPayroll.query(db -> MedicalPayroll.reserve(db, key, member, amount, author, vault)).thenComposeAsync(acquired -> {
                if (!acquired.booleanValue() || !vault) {
                    return CompletableFuture.completedFuture(acquired);
                }
                if (!server.isRunning() || !EconomyBridge.deposit(member, amount)) {
                    return CompletableFuture.completedFuture(false);
                }
                return MedicalPayroll.query(db -> MedicalPayroll.confirm(db, key));
            }, (Executor)server);
        }
        operation.whenCompleteAsync((result, error) -> {
            paying.remove(key);
            page.refresh = 0;
            if (error != null) {
                EUtility.LOGGER.error("Medical payroll {}", key, error);
                ServerPlayer actor = server.getPlayerList().getPlayer(author);
                if (actor != null) {
                    actor.sendSystemMessage((Component)Component.literal((String)"Plata nu a fost confirmata. Verifica registrul bancar."));
                }
            } else {
                EconomyManager.syncBankBalance(member);
            }
        }, (Executor)server);
    }

    record Receipt(long amount, String status, String approver, long created) {
    }

    @FunctionalInterface
    static interface Query<T> {
        public T run(Connection var1) throws SQLException;
    }

    static final class ScreenState {
        String prefix = "";
        String error = "";
        int refresh;
        boolean loading;
        boolean ready;
        Map<String, Receipt> receipts = Map.of();

        ScreenState() {
        }
    }
}
