package ro.solarstudios.flowcity.bridge.notify;

import java.util.UUID;
import org.bukkit.entity.Player;

/**
 * API-ul comun de notificari pentru toate modulele FlowCity (nu implementa un sistem propriu).
 *
 * <pre>
 *   NotifyApi.send(player, NotifyCategory.BANK_IN, NotifyCategory.Prio.IMPORTANT, "Transfer primit", "+500 lei de la Ion",
 *       NotifyAction.open("app:bank", "Vezi tranzacția"));
 *   NotifyApi.to(uuid).category(NotifyCategory.FOUNDER).title("Mesaj").text("...").send();   // permite si jucatori offline
 * </pre>
 * Pozitia, durata, sunetul si activarea vin din categorie (configurabile din FAdmin). Anunturile TOP (Founder/LIVE/...) se trimit
 * tot cu acest API, cu categoriile din grupurile ANNOUNCE si LIVE. Clientul nu poate trimite notificari: totul vine de pe server.
 */
public final class NotifyApi {
    private NotifyApi() {}

    public static boolean ready() {
        return NotifyModule.get() != null;
    }

    public static void send(Player p, NotifyCategory cat, NotifyCategory.Prio prio, String title, String message, NotifyAction... action) {
        if (p == null) return;
        send(p.getUniqueId(), cat, prio, title, message, action);
    }

    public static void send(UUID to, NotifyCategory cat, NotifyCategory.Prio prio, String title, String message, NotifyAction... action) {
        Builder b = to(to).category(cat).priority(prio).title(title).text(message);
        if (action != null && action.length > 0) b.action(action[0]);
        b.send();
    }

    public static Builder to(UUID u) {
        return new Builder(u);
    }

    public static Builder to(Player p) {
        return new Builder(p.getUniqueId());
    }

    public static final class Builder {
        private final NotifyModule.Spec s = new NotifyModule.Spec();

        private Builder(UUID u) {
            s.to = u;
        }

        public Builder category(NotifyCategory c) {
            s.cat = c;
            return this;
        }

        /** null = prioritatea din configurarea categoriei. */
        public Builder priority(NotifyCategory.Prio p) {
            s.prio = p;
            return this;
        }

        public Builder title(String t) {
            s.title = t;
            return this;
        }

        public Builder text(String t) {
            s.text = t;
            return this;
        }

        public Builder action(NotifyAction a) {
            s.action = a;
            return this;
        }

        /** Sunet propriu al modulului (ex. "payday"); implicit sunetul categoriei. */
        public Builder sound(String name) {
            s.sound = name;
            return this;
        }

        /** Cheie de inlocuire: o notificare noua cu aceeasi cheie o inlocuieste pe cea veche inca vizibila (ex. "fuel-low"). */
        public Builder key(String k) {
            s.key = k;
            return this;
        }

        public void send() {
            NotifyModule m = NotifyModule.get();
            if (m != null) m.send(s);
        }
    }
}
