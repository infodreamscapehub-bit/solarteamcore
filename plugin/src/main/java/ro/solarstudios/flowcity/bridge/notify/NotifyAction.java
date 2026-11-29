package ro.solarstudios.flowcity.bridge.notify;

/**
 * Actiunea unei notificari (buton). Se salveaza pe server odata cu notificarea; clientul trimite doar id-ul notificarii, iar
 * serverul decide ce se intampla (nu poate fi falsificat de client). Tipuri:
 * <ul>
 *   <li>OPEN: serverul cere clientului sa deschida o interfata din lista alba ({@link #OPEN_TARGETS});</li>
 *   <li>SERVER: se executa un handler inregistrat pe server (cu permisiunea lui), valabil 15 minute;</li>
 *   <li>URL: serverul trimite linkul http(s) catre client, care il deschide sau il da spre copiere.</li>
 * </ul>
 */
public final class NotifyAction {
    public static final String OPEN = "OPEN";
    public static final String SERVER = "SERVER";
    public static final String URL = "URL";
    public static final java.util.Set<String> OPEN_TARGETS = new java.util.HashSet<>(java.util.Arrays.asList(
        "app:bank", "app:pay", "app:jobs", "app:news", "app:sms", "app:ads", "battlepass", "fjobs", "gps", "phone"));

    public final String kind;
    public final String target;
    public final String label;

    private NotifyAction(String kind, String target, String label) {
        this.kind = kind;
        this.target = target;
        this.label = NotifyRules.clip(label, 24).toUpperCase(java.util.Locale.ROOT);
    }

    public static NotifyAction open(String target, String label) {
        if (target == null || !OPEN_TARGETS.contains(target)) throw new IllegalArgumentException("Tinta necunoscuta: " + target);
        return new NotifyAction(OPEN, target, label);
    }

    public static NotifyAction server(String handlerId, String label) {
        return new NotifyAction(SERVER, NotifyRules.clip(handlerId, 40), label);
    }

    public static NotifyAction url(String url, String label) {
        String u = url == null ? "" : url.trim();
        if (!(u.startsWith("https://") || u.startsWith("http://")) || u.length() > 300 || u.matches(".*[\\s\\p{Cntrl}|].*")) {
            throw new IllegalArgumentException("Link invalid");
        }
        return new NotifyAction(URL, u, label);
    }

    /** Forma salvata in baza de date: "KIND|target|LABEL". */
    public String encode() {
        return kind + "|" + target + "|" + label;
    }

    public static NotifyAction decode(String s) {
        if (s == null || s.isEmpty()) return null;
        String[] p = s.split("\\|", 3);
        if (p.length < 3) return null;
        try {
            switch (p[0]) {
                case OPEN: return open(p[1], p[2]);
                case SERVER: return server(p[1], p[2]);
                case URL: return url(p[1], p[2]);
                default: return null;
            }
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
