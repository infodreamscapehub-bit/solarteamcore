package ro.solarstudios.updater;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;

/** Doar HTTPS si doar gazde permise (releases-urile proiectului, Modrinth, CurseForge). */
public final class UrlPolicy {
    private UrlPolicy() {}

    public static final String PROJECT = "/infodreamscapehub-bit/solarteamcore/";

    /** Redirectionarile GitHub merg pe aceste gazde de continut (acceptate doar ca urmare a unui URL initial permis). */
    public static boolean allowedRedirectHost(String h) {
        return h.equals("objects.githubusercontent.com") || h.equals("release-assets.githubusercontent.com")
                || h.equals("github-releases.githubusercontent.com");
    }

    public static boolean allowed(String url) {
        return reason(url) == null;
    }

    /** null = permis; altfel motivul respingerii. */
    public static String reason(String url) {
        if (url == null || url.isEmpty()) return "URL gol";
        URI u;
        try {
            u = new URI(url);
        } catch (URISyntaxException e) {
            return "URL invalid";
        }
        if (!"https".equalsIgnoreCase(u.getScheme())) return "doar HTTPS este permis";
        if (u.getUserInfo() != null) return "URL cu credentiale nu este permis";
        if (u.getPort() != -1 && u.getPort() != 443) return "port nepermis";
        String h = u.getHost() == null ? "" : u.getHost().toLowerCase(Locale.ROOT);
        String path = u.getRawPath() == null ? "" : u.getRawPath();
        if (path.contains("..")) return "cale suspecta in URL";
        if (h.equals("github.com")) {
            return path.startsWith(PROJECT + "releases/") ? null : "github.com permis doar pentru releases-urile proiectului";
        }
        if (h.equals("cdn.modrinth.com") || h.equals("edge.forgecdn.net") || h.equals("mediafilez.forgecdn.net")) return null;
        return "gazda nepermisa: " + h;
    }

    public static boolean redirectAllowed(String url) {
        if (allowed(url)) return true;
        try {
            URI u = new URI(url);
            return "https".equalsIgnoreCase(u.getScheme()) && u.getHost() != null
                    && allowedRedirectHost(u.getHost().toLowerCase(Locale.ROOT));
        } catch (URISyntaxException e) {
            return false;
        }
    }
}
