package ro.solarstudios.updater;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** HTTPS cu allowlist: URL-ul initial trece prin UrlPolicy, fiecare redirect prin UrlPolicy.redirectAllowed. */
public final class HttpFetcher implements Fetcher {
    public static final long MAX_FILE = 512L * 1024 * 1024;

    private HttpURLConnection open(String url) throws IOException {
        String cur = url;
        String why = UrlPolicy.reason(cur);
        if (why != null) throw new IOException("URL respins: " + why);
        for (int hop = 0; hop < 6; hop++) {
            HttpURLConnection c = (HttpURLConnection) new URL(cur).openConnection();
            c.setInstanceFollowRedirects(false);
            c.setConnectTimeout(15000);
            c.setReadTimeout(30000);
            c.setRequestProperty("User-Agent", "FlowCityUpdater/1.0");
            int code = c.getResponseCode();
            if (code >= 300 && code < 400) {
                String loc = c.getHeaderField("Location");
                c.disconnect();
                if (loc == null) throw new IOException("redirect fara Location");
                String next = URI.create(cur).resolve(loc).toString();
                if (!UrlPolicy.redirectAllowed(next)) throw new IOException("redirect respins: " + next);
                cur = next;
                continue;
            }
            if (code != 200) {
                c.disconnect();
                throw new IOException("HTTP " + code + " pentru " + cur);
            }
            return c;
        }
        throw new IOException("prea multe redirectari");
    }

    @Override
    public void download(String url, Path dest, Progress p) throws IOException {
        HttpURLConnection c = open(url);
        long total = c.getContentLengthLong();
        if (total > MAX_FILE) throw new IOException("fisier prea mare");
        Files.createDirectories(dest.toAbsolutePath().getParent());
        Path tmp = dest.resolveSibling(dest.getFileName() + ".part");
        try (InputStream in = c.getInputStream()) {
            long done = 0;
            try (java.io.OutputStream out = Files.newOutputStream(tmp)) {
                byte[] buf = new byte[65536];
                int n;
                while ((n = in.read(buf)) > 0) {
                    done += n;
                    if (done > MAX_FILE) throw new IOException("fisier prea mare");
                    out.write(buf, 0, n);
                    if (p != null) p.update(done, total);
                }
            }
            Files.move(tmp, dest, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(tmp);
            c.disconnect();
        }
    }

    @Override
    public byte[] fetchBytes(String url, int max) throws IOException {
        HttpURLConnection c = open(url);
        try (InputStream in = c.getInputStream()) {
            ByteArrayOutputStream b = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) {
                if (b.size() + n > max) throw new IOException("raspuns prea mare");
                b.write(buf, 0, n);
            }
            return b.toByteArray();
        } finally {
            c.disconnect();
        }
    }
}
