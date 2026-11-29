package ro.solarstudios.flowcity.notify;

import java.util.ArrayList;
import java.util.List;
import ro.solarstudios.flowcity.client.ui.Theme;

/** Starea notificarilor pe client (istoric + contor necitite) si culorile/pictogramele pe tipuri. Doar thread-ul clientului. */
public final class NotifyState {
    private NotifyState() {}

    public static final class Item {
        public long id;
        /** Tipul vechi (INFO/OK/WARN/BAD/MONEY/JOB/NEWS/PAYDAY), pastrat pentru telefon si compatibilitate. */
        public String type = "INFO";
        /** Categoria noua (vezi {@link NotifyCatalog}). */
        public String cat = "INFO";
        public int prio = NotifyQueue.NORMAL;
        public int cnt = 1;
        public String title = "";
        public String text = "";
        public long ts;
        public boolean read;
        /** Aplicatia de telefon care se deschide la apasare (sms, call, news, ads, bank, jobs); gol = dupa tip. */
        public String app = "";
        /** Butonul de actiune (verificat pe server): eticheta si tipul (OPEN/SERVER/URL); goale = fara actiune. */
        public String actLabel = "";
        public String actKind = "";

        public boolean hasAction() {
            return !actLabel.isEmpty();
        }

        public String targetApp() {
            if (!app.isEmpty()) return app;
            switch (type) {
                case "NEWS": return "news";
                case "MONEY": return "bank";
                case "JOB": return "jobs";
                default: return "";
            }
        }

        public NotifyCatalog.Cat category() {
            return NotifyCatalog.get(cat);
        }
    }

    public static final List<Item> history = new ArrayList<>();
    public static int unread;
    public static boolean announced;

    public static void reset() {
        history.clear();
        unread = 0;
        announced = false;
    }

    public static int color(String type) {
        switch (type) {
            case "OK": return Theme.OK;
            case "WARN": return Theme.WARN;
            case "BAD": return Theme.BAD;
            case "MONEY": return 0xFFF5C451;
            case "PAYDAY": return 0xFF5BC47F;
            case "JOB": return Theme.VIOLET;
            case "NEWS": return 0xFF5BA8FF;
            default: return Theme.ACCENT;
        }
    }

    public static String icon(String type) {
        switch (type) {
            case "OK": return "+";
            case "WARN": return "!";
            case "BAD": return "x";
            case "MONEY": return "$";
            case "PAYDAY": return "$";
            case "JOB": return "J";
            case "NEWS": return "N";
            default: return "i";
        }
    }
}
