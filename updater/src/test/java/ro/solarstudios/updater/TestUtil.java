package ro.solarstudios.updater;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;

final class TestUtil {
    private TestUtil() {}

    static byte[] jar(String modId, String version, String... requires) throws IOException {
        StringBuilder t = new StringBuilder("modLoader=\"javafml\"\nloaderVersion=\"[47,)\"\nlicense=\"MIT\"\n[[mods]]\nmodId=\"" + modId + "\"\nversion=\"" + version + "\"\n");
        t.append("[[dependencies.").append(modId).append("]]\nmodId=\"forge\"\nmandatory=true\nversionRange=\"[47,)\"\n");
        for (String r : requires) t.append("[[dependencies.").append(modId).append("]]\nmodId=\"").append(r).append("\"\nmandatory=true\n");
        return zip("META-INF/mods.toml", t.toString());
    }

    static byte[] zip(String name, String content) throws IOException {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        try (JarOutputStream j = new JarOutputStream(b)) {
            j.putNextEntry(new JarEntry(name));
            j.write(content.getBytes(StandardCharsets.UTF_8));
            j.closeEntry();
        }
        return b.toByteArray();
    }

    static String manifestJson(String version, String... comps) {
        return "{\"manifestVersion\":1,\"packId\":\"flowcity\",\"name\":\"FlowCity\",\"version\":\"" + version
                + "\",\"minecraftVersion\":\"1.20.1\",\"loader\":\"forge\",\"loaderVersion\":\"47.2.20\",\"components\":[" + String.join(",", comps) + "]}";
    }

    static String comp(String id, String file, byte[] data, String url) {
        return "{\"id\":\"" + id + "\",\"file\":\"" + file + "\",\"sha256\":\"" + Hashes.sha256(data) + "\",\"downloadUrl\":\"" + url + "\"}";
    }

    static final String GH = "https://github.com/infodreamscapehub-bit/solarteamcore/releases/download/latest/";

    static final class FakeFetcher implements Fetcher {
        final Map<String, byte[]> files = new HashMap<>();
        int downloads;

        @Override
        public void download(String url, Path dest, Progress p) throws IOException {
            byte[] d = files.get(url);
            if (d == null) throw new IOException("404 " + url);
            downloads++;
            Files.write(dest, d);
        }

        @Override
        public byte[] fetchBytes(String url, int max) throws IOException {
            byte[] d = files.get(url);
            if (d == null) throw new IOException("404 " + url);
            return d;
        }
    }
}
