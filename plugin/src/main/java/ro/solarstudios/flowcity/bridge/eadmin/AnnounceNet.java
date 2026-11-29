package ro.solarstudios.flowcity.bridge.eadmin;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.InetAddress;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

/**
 * Reteaua anunturilor (doar https): POST JSON (webhook Discord, token API), GET text (API-uri oficiale), descarcarea thumbnail-urilor.
 * Protectii: doar https, fara redirectionari catre adrese interne, limita de octeti, timeout scurt, verificarea imaginii (magic bytes +
 * dimensiuni inainte de decodare). Apelurile sunt blocante: se fac DOAR din thread-uri asincrone.
 */
final class AnnounceNet {
    private AnnounceNet() {}

    static final int TIMEOUT_MS = 6000;
    static final int THUMB_MAX_BYTES = 1_500_000;
    static final int THUMB_MAX_DIM = 4096;
    static final int THUMB_W = 256;
    static final int THUMB_H = 144;

    /** Adresa publica de internet (nu loopback, privata, link-local, multicast sau ULA IPv6). */
    static boolean publicAddress(InetAddress a) {
        if (a.isAnyLocalAddress() || a.isLoopbackAddress() || a.isLinkLocalAddress() || a.isSiteLocalAddress() || a.isMulticastAddress()) return false;
        byte[] b = a.getAddress();
        if (b.length == 4) {
            int b0 = b[0] & 0xFF, b1 = b[1] & 0xFF;
            if (b0 == 100 && b1 >= 64 && b1 <= 127) return false;   // 100.64.0.0/10 (CGNAT)
            if (b0 == 169 && b1 == 254) return false;
            if (b0 == 0 || b0 >= 224) return false;
        } else if (b.length == 16) {
            if ((b[0] & 0xFE) == 0xFC) return false;                  // fc00::/7
        }
        return true;
    }

    /** Un URL de webhook Discord valid: https, discord.com/discordapp.com, /api/webhooks/. */
    static boolean isDiscordWebhook(String url) {
        if (url == null) return false;
        try {
            URI u = new URI(url);
            String h = u.getHost() == null ? "" : u.getHost().toLowerCase(Locale.ROOT);
            return "https".equalsIgnoreCase(u.getScheme()) && (h.equals("discord.com") || h.equals("discordapp.com") || h.endsWith(".discord.com"))
                && u.getPath() != null && u.getPath().startsWith("/api/webhooks/");
        } catch (Exception e) {
            return false;
        }
    }

    private static void checkHost(URL u) throws IOException {
        if (!"https".equalsIgnoreCase(u.getProtocol())) throw new IOException("doar https");
        if (u.getUserInfo() != null) throw new IOException("user in url");
        InetAddress[] all = InetAddress.getAllByName(u.getHost());
        if (all.length == 0) throw new IOException("host necunoscut");
        for (InetAddress a : all) if (!publicAddress(a)) throw new IOException("adresa interna refuzata: " + u.getHost());
    }

    private static HttpURLConnection open(String url, String method, Map<String, String> headers) throws IOException {
        URL u = new URL(url);
        checkHost(u);
        HttpURLConnection c = (HttpURLConnection) u.openConnection();
        c.setInstanceFollowRedirects(false);
        c.setConnectTimeout(TIMEOUT_MS);
        c.setReadTimeout(TIMEOUT_MS);
        c.setRequestMethod(method);
        c.setRequestProperty("User-Agent", "FlowCityBridge/1.0");
        if (headers != null) for (Map.Entry<String, String> e : headers.entrySet()) c.setRequestProperty(e.getKey(), e.getValue());
        return c;
    }

    private static byte[] readLimited(InputStream in, int max) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) {
            if (out.size() + n > max) throw new IOException("raspuns prea mare");
            out.write(buf, 0, n);
        }
        return out.toByteArray();
    }

    /** GET text (JSON) cu limita de 256 KB. Arunca IOException la cod != 200. */
    static String getText(String url, Map<String, String> headers) throws IOException {
        HttpURLConnection c = open(url, "GET", headers);
        try {
            int code = c.getResponseCode();
            if (code != 200) throw new IOException("HTTP " + code);
            return new String(readLimited(c.getInputStream(), 256 * 1024), StandardCharsets.UTF_8);
        } finally {
            c.disconnect();
        }
    }

    /** POST; intoarce codul HTTP. {@code contentType} ex. application/json sau application/x-www-form-urlencoded. */
    static int post(String url, String contentType, String body, Map<String, String> headers, StringBuilder responseOut) throws IOException {
        HttpURLConnection c = open(url, "POST", headers);
        try {
            byte[] data = body.getBytes(StandardCharsets.UTF_8);
            c.setDoOutput(true);
            c.setRequestProperty("Content-Type", contentType);
            c.setFixedLengthStreamingMode(data.length);
            OutputStream os = c.getOutputStream();
            os.write(data);
            os.close();
            int code = c.getResponseCode();
            if (responseOut != null) {
                InputStream in = code >= 400 ? c.getErrorStream() : c.getInputStream();
                if (in != null) responseOut.append(new String(readLimited(in, 64 * 1024), StandardCharsets.UTF_8));
            }
            return code;
        } finally {
            c.disconnect();
        }
    }

    /** Descarca o imagine (png/jpg), o verifica si o intoarce ca PNG de cel mult 256x144 (aspect pastrat). null = esec. */
    static byte[] fetchThumb(String url) {
        try {
            String cur = url;
            for (int hop = 0; hop < 4; hop++) {
                HttpURLConnection c = open(cur, "GET", null);
                try {
                    int code = c.getResponseCode();
                    if (code >= 300 && code < 400) {
                        String loc = c.getHeaderField("Location");
                        if (loc == null) return null;
                        cur = new URL(new URL(cur), loc).toString();
                        continue;
                    }
                    if (code != 200) return null;
                    byte[] raw = readLimited(c.getInputStream(), THUMB_MAX_BYTES);
                    return reencode(raw);
                } finally {
                    c.disconnect();
                }
            }
        } catch (IOException | RuntimeException | LinkageError e) {
            return null;
        }
        return null;
    }

    /** Magic bytes PNG/JPEG, dimensiuni limitate, apoi redimensionare + PNG (clientul citeste doar PNG). */
    static byte[] reencode(byte[] raw) throws IOException {
        if (raw.length < 12) return null;
        boolean png = (raw[0] & 0xFF) == 0x89 && raw[1] == 'P' && raw[2] == 'N' && raw[3] == 'G';
        boolean jpg = (raw[0] & 0xFF) == 0xFF && (raw[1] & 0xFF) == 0xD8;
        if (!png && !jpg) return null;
        ImageInputStream iis = ImageIO.createImageInputStream(new ByteArrayInputStream(raw));
        if (iis == null) return null;
        try {
            Iterator<ImageReader> it = ImageIO.getImageReaders(iis);
            if (!it.hasNext()) return null;
            ImageReader r = it.next();
            try {
                r.setInput(iis, true, true);
                int w = r.getWidth(0), h = r.getHeight(0);
                if (w < 2 || h < 2 || w > THUMB_MAX_DIM || h > THUMB_MAX_DIM) return null;
                BufferedImage src = r.read(0);
                float k = Math.min(1f, Math.min(THUMB_W / (float) w, THUMB_H / (float) h));
                int nw = Math.max(1, Math.round(w * k)), nh = Math.max(1, Math.round(h * k));
                BufferedImage dst = new BufferedImage(nw, nh, BufferedImage.TYPE_INT_RGB);
                Graphics2D g = dst.createGraphics();
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                g.setColor(Color.BLACK);
                g.fillRect(0, 0, nw, nh);
                g.drawImage(src, 0, 0, nw, nh, null);
                g.dispose();
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                if (!ImageIO.write(dst, "png", out)) return null;
                return out.toByteArray();
            } finally {
                r.dispose();
            }
        } finally {
            iis.close();
        }
    }
}
