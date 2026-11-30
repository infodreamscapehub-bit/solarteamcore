package ro.solarstudios.updater;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.jar.JarInputStream;

/** Metadate citite dintr-un jar: META-INF/mods.toml (Forge) cu parser minimal, fara dependinte. */
public final class ModInfo {
    public String file = "";
    public final List<String> modIds = new ArrayList<>();
    public String version = "";
    public String modLoader = "";
    public boolean fabric;
    public boolean hasModsToml;
    /** modId-urile obligatorii cerute (fara minecraft/forge). */
    public final List<String> requires = new ArrayList<>();
    /** modId-uri aduse de jar-urile imbricate (Jar-in-Jar). */
    public final List<String> nestedIds = new ArrayList<>();

    private static byte[] readAll(InputStream in) throws IOException {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        long total = 0;
        while ((n = in.read(buf)) > 0) {
            total += n;
            if (total > 8 * 1024 * 1024) throw new IOException("intrare prea mare");
            b.write(buf, 0, n);
        }
        return b.toByteArray();
    }

    public static ModInfo read(Path jar) throws IOException {
        ModInfo mi = new ModInfo();
        mi.file = jar.getFileName().toString();
        try (JarFile jf = new JarFile(jar.toFile())) {
            JarEntry toml = jf.getJarEntry("META-INF/mods.toml");
            String implVer = "";
            if (jf.getManifest() != null) {
                String v = jf.getManifest().getMainAttributes().getValue("Implementation-Version");
                if (v != null) implVer = v;
            }
            if (toml != null) {
                mi.hasModsToml = true;
                try (InputStream in = jf.getInputStream(toml)) {
                    mi.parseToml(new String(readAll(in), StandardCharsets.UTF_8), implVer);
                }
            }
            if (jf.getJarEntry("fabric.mod.json") != null || jf.getJarEntry("quilt.mod.json") != null) mi.fabric = true;
            if (jf.getJarEntry("META-INF/neoforge.mods.toml") != null && toml == null) mi.modLoader = "neoforge";
            java.util.Enumeration<JarEntry> en = jf.entries();
            while (en.hasMoreElements()) {
                JarEntry e = en.nextElement();
                if (e.getName().startsWith("META-INF/jarjar/") && e.getName().endsWith(".jar")) {
                    try (InputStream in = jf.getInputStream(e); JarInputStream js = new JarInputStream(in)) {
                        JarEntry ne;
                        while ((ne = js.getNextJarEntry()) != null) {
                            if (ne.getName().equals("META-INF/mods.toml")) {
                                ModInfo nested = new ModInfo();
                                nested.parseToml(new String(readAll(js), StandardCharsets.UTF_8), "");
                                mi.nestedIds.addAll(nested.modIds);
                                break;
                            }
                        }
                    } catch (IOException ignored) {
                        // jar imbricat ilizibil: ignorat
                    }
                }
            }
        }
        return mi;
    }

    private static String val(String line) {
        int eq = line.indexOf('=');
        if (eq < 0) return "";
        String v = line.substring(eq + 1).trim();
        int c = v.indexOf(" #");
        if (c >= 0 && !v.startsWith("\"")) v = v.substring(0, c).trim();
        if (v.startsWith("\"") && v.lastIndexOf('"') > 0) return v.substring(1, v.lastIndexOf('"'));
        if (v.startsWith("'") && v.lastIndexOf('\'') > 0) return v.substring(1, v.lastIndexOf('\''));
        return v;
    }

    void parseToml(String t, String implVer) {
        String section = "";
        String depOwner = "";
        String depId = null;
        boolean depMandatory = true;
        for (String raw : t.split("\r?\n")) {
            String l = raw.trim();
            if (l.isEmpty() || l.startsWith("#")) continue;
            if (l.startsWith("[")) {
                if (depId != null && depMandatory) addRequire(depId);
                depId = null;
                depMandatory = true;
                section = l;
                if (l.startsWith("[[dependencies.")) depOwner = l.replace("[[dependencies.", "").replace("]]", "").replace("\"", "");
                continue;
            }
            if (section.isEmpty() && l.startsWith("modLoader")) modLoader = val(l);
            else if (section.equals("[[mods]]")) {
                if (l.startsWith("modId")) modIds.add(val(l));
                else if (l.startsWith("version") && version.isEmpty()) {
                    String v = val(l);
                    version = v.contains("${") ? implVer : v;
                }
            } else if (section.startsWith("[[dependencies.")) {
                if (l.startsWith("modId")) depId = val(l);
                else if (l.startsWith("mandatory")) depMandatory = !val(l).equalsIgnoreCase("false");
                else if (l.startsWith("type")) depMandatory = val(l).equalsIgnoreCase("required");
            }
        }
        if (depId != null && depMandatory) addRequire(depId);
        if (version.isEmpty()) version = implVer;
        if (depOwner == null) return;
    }

    private void addRequire(String id) {
        if (id.equals("minecraft") || id.equals("forge") || id.equals("neoforge") || id.equals("javafml")) return;
        if (!requires.contains(id)) requires.add(id);
    }

    /** modId-ul principal (primul) sau "" daca jar-ul nu e mod Forge. */
    public String primaryId() {
        return modIds.isEmpty() ? "" : modIds.get(0);
    }
}
