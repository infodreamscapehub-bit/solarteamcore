package ro.solarstudios.updater;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** FlowCityUpdater: fara argumente deschide fereastra; cu argumente ruleaza in linie de comanda. */
public final class Main {
    private Main() {}

    static final String HELP = String.join("\n",
        "FlowCityUpdater " + version(),
        "",
        "Folosire (fara argumente = fereastra):",
        "  java -jar FlowCityUpdater.jar --game-dir <folder> --verify|--update|--repair|--rollback",
        "      [--manifest <url https | fisier>] [--include-optional id,id] [--allow-downgrade]",
        "      [--allow-unsigned] [--pubkey <fisier>]",
        "  java -jar FlowCityUpdater.jar --make-manifest <folder mods> --out flowcity-modpack.json",
        "      [--version 1.0.0] [--mc 1.20.1] [--loader-version 47.2.20]",
        "  java -jar FlowCityUpdater.jar --keygen <folder>        (genereaza cheia de semnare; PRIVATA nu se pune in repo)",
        "  java -jar FlowCityUpdater.jar --sign <manifest> --key <fisier cheie privata>",
        "");

    static String version() {
        try (java.io.InputStream in = Main.class.getResourceAsStream("/updater.properties")) {
            if (in != null) {
                java.util.Properties p = new java.util.Properties();
                p.load(in);
                String v = p.getProperty("version", "dev");
                return v.contains("$") ? "dev" : v;
            }
        } catch (IOException ignored) {
            // dev
        }
        return "dev";
    }

    private static String opt(List<String> a, String k, String def) {
        int i = a.indexOf(k);
        return i >= 0 && i + 1 < a.size() ? a.get(i + 1) : def;
    }

    public static void main(String[] args) {
        int code = run(args, System.out, System.err);
        if (code != -1) System.exit(code);
    }

    /** Returneaza codul de iesire, sau -1 daca s-a deschis fereastra. */
    static int run(String[] args, java.io.PrintStream out, java.io.PrintStream err) {
        List<String> a = java.util.Arrays.asList(args);
        try {
            if (a.isEmpty()) {
                if (java.awt.GraphicsEnvironment.isHeadless()) {
                    out.println(HELP);
                    return 2;
                }
                Gui.open();
                return -1;
            }
            if (a.contains("--help") || a.contains("-h")) {
                out.println(HELP);
                return 0;
            }
            if (a.contains("--keygen")) {
                Path dir = Path.of(opt(a, "--keygen", "."));
                Files.createDirectories(dir);
                String[] k = Sig.generate();
                Files.write(dir.resolve("flowcity-pubkey.txt"), (k[0] + "\n").getBytes(StandardCharsets.UTF_8));
                Files.write(dir.resolve("flowcity-signing-private.key"), (k[1] + "\n").getBytes(StandardCharsets.UTF_8));
                out.println("Scrise in " + dir + ": flowcity-pubkey.txt (publica, intra in repo/jar) si flowcity-signing-private.key (SECRETA - nu o urca nicaieri).");
                return 0;
            }
            if (a.contains("--sign")) {
                Path mf = Path.of(opt(a, "--sign", ""));
                String key = new String(Files.readAllBytes(Path.of(opt(a, "--key", ""))), StandardCharsets.UTF_8).trim();
                String sig = Sig.sign(Files.readAllBytes(mf), key);
                Path sp = mf.resolveSibling(mf.getFileName() + ".sig");
                Files.write(sp, (sig + "\n").getBytes(StandardCharsets.UTF_8));
                out.println("Semnatura scrisa: " + sp);
                return 0;
            }
            if (a.contains("--make-manifest")) {
                Path mods = Path.of(opt(a, "--make-manifest", ""));
                Path outF = Path.of(opt(a, "--out", "flowcity-modpack.json"));
                MakeManifest.Result r = MakeManifest.scan(mods, opt(a, "--version", "1.0.0"), opt(a, "--mc", "1.20.1"),
                        opt(a, "--loader-version", "47.2.20"));
                MakeManifest.write(outF, r.manifest);
                out.println(MakeManifest.report(r));
                out.println("Manifest scris: " + outF + (r.errors.isEmpty() ? "" : "  (ARE ERORI - rezolva-le inainte de publicare)"));
                return r.errors.isEmpty() ? 0 : 1;
            }
            Path gameDir = Path.of(opt(a, "--game-dir", System.getProperty("user.dir"))).toAbsolutePath().normalize();
            String pub = a.contains("--pubkey")
                    ? new String(Files.readAllBytes(Path.of(opt(a, "--pubkey", ""))), StandardCharsets.UTF_8).trim()
                    : Sig.embeddedPublicKey();
            Installer.Log log = new Installer.Log() {
                long last;

                public void info(String s) {
                    out.println(s);
                }

                public void progress(String l, long d, long t) {
                    long now = System.currentTimeMillis();
                    if (now - last > 1000 || d == t) {
                        last = now;
                        out.println("  " + l + (t > 0 ? "  " + (d * 100 / t) + "%" : "  " + d / 1024 + " KB"));
                    }
                }
            };
            Fetcher f = new HttpFetcher();
            Installer inst = new Installer(gameDir, f, log, () -> Installer.minecraftRunning(gameDir));
            Actions act = new Actions(gameDir, inst, f, pub, a.contains("--allow-unsigned"), opt(a, "--manifest", ManifestLoader.DEFAULT_URL));
            Set<String> optional = new HashSet<>();
            String inc = opt(a, "--include-optional", "");
            if (!inc.isEmpty()) for (String s : inc.split(",")) optional.add(s.trim());
            if (a.contains("--verify")) {
                Installer.Report r = act.verify(optional);
                for (Installer.Item i : r.items) if (i.status != Installer.Status.OK) out.println(i.status + "  " + i.c.file);
                out.println(r.ok() ? "Instalarea este corecta." : "Instalarea are probleme (" + r.count(Installer.Status.MISSING) + " lipsa, "
                        + r.count(Installer.Status.MISMATCH) + " modificate).");
                return r.ok() ? 0 : 1;
            }
            if (a.contains("--update")) {
                act.update(optional, a.contains("--allow-downgrade"));
                return 0;
            }
            if (a.contains("--repair")) {
                act.repair(optional);
                return 0;
            }
            if (a.contains("--rollback")) {
                act.rollback();
                return 0;
            }
            out.println(HELP);
            return 2;
        } catch (IOException | java.security.GeneralSecurityException | RuntimeException e) {
            err.println("EROARE: " + e.getMessage());
            return 1;
        }
    }
}
