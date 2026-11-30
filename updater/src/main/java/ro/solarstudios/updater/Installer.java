package ro.solarstudios.updater;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.BooleanSupplier;

/**
 * Verificare / instalare / reparare / rollback. Garantii: nimic nu se atinge pana cand TOATE fisierele necesare sunt
 * descarcate si au SHA-256 corect; fisierele inlocuite se salveaza in flowcity/backups/<timp>; orice eroare la aplicare
 * restaureaza automat; configurile personale existente nu se inlocuiesc (decat daca manifestul cere overwrite, cu backup).
 */
public final class Installer {
    public interface Log {
        void info(String s);

        void progress(String label, long done, long total);
    }

    public enum Status { OK, MISSING, MISMATCH, OPTIONAL_ABSENT, UNSAFE_PATH, KEPT_CONFIG }

    public static final class Item {
        public final Manifest.Component c;
        public final Status status;

        Item(Manifest.Component c, Status s) {
            this.c = c;
            this.status = s;
        }
    }

    public static final class Report {
        public final List<Item> items = new ArrayList<>();

        public int count(Status s) {
            int n = 0;
            for (Item i : items) if (i.status == s) n++;
            return n;
        }

        public boolean ok() {
            return count(Status.MISSING) == 0 && count(Status.MISMATCH) == 0 && count(Status.UNSAFE_PATH) == 0;
        }
    }

    public static final class InstallException extends IOException {
        public InstallException(String m) {
            super(m);
        }

        public InstallException(String m, Throwable t) {
            super(m, t);
        }
    }

    private final Path gameDir;
    private final Fetcher fetcher;
    private final Log log;
    private final BooleanSupplier minecraftRunning;

    public Installer(Path gameDir, Fetcher fetcher, Log log, BooleanSupplier minecraftRunning) {
        this.gameDir = gameDir.toAbsolutePath().normalize();
        this.fetcher = fetcher;
        this.log = log == null ? new Log() {
            public void info(String s) {}

            public void progress(String l, long d, long t) {}
        } : log;
        this.minecraftRunning = minecraftRunning;
    }

    public Path flowcityDir() {
        return gameDir.resolve("flowcity");
    }

    public Path backupsDir() {
        return flowcityDir().resolve("backups");
    }

    public Path stateFile() {
        return flowcityDir().resolve("installed.json");
    }

    private Path resolve(String rel) {
        String safe = Manifest.safeRelative(rel);
        if (safe == null) return null;
        Path p = gameDir.resolve(safe).normalize();
        return p.startsWith(gameDir) ? p : null;
    }

    // ---------------------------------------------------------------- verificare

    public Report verify(Manifest m, java.util.Set<String> optionalWanted) {
        Report r = new Report();
        for (Manifest.Component c : m.components) {
            Path p = resolve(c.file);
            if (p == null) {
                r.items.add(new Item(c, Status.UNSAFE_PATH));
                continue;
            }
            if (!Files.isRegularFile(p)) {
                r.items.add(new Item(c, c.required || optionalWanted.contains(c.id) ? Status.MISSING : Status.OPTIONAL_ABSENT));
                continue;
            }
            try {
                if (Hashes.sha256(p).equals(c.sha256)) r.items.add(new Item(c, Status.OK));
                else if (c.type.equals("config") && !c.overwrite) r.items.add(new Item(c, Status.KEPT_CONFIG));
                else r.items.add(new Item(c, Status.MISMATCH));
            } catch (IOException e) {
                r.items.add(new Item(c, Status.MISSING));
            }
        }
        return r;
    }

    // ---------------------------------------------------------------- stare

    public String installedVersion() {
        try {
            if (!Files.isRegularFile(stateFile())) return "";
            Object o = Json.parse(new String(Files.readAllBytes(stateFile()), StandardCharsets.UTF_8));
            if (o instanceof Map) {
                Object v = ((Map<?, ?>) o).get("version");
                if (v instanceof String) return (String) v;
            }
        } catch (IOException | RuntimeException ignored) {
            // stare ilizibila = necunoscut
        }
        return "";
    }

    private void writeState(Manifest m) throws IOException {
        Map<String, Object> o = new LinkedHashMap<>();
        o.put("packId", m.packId);
        o.put("version", m.version);
        o.put("installedAt", new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss").format(new Date()));
        Files.createDirectories(flowcityDir());
        Files.write(stateFile(), Json.write(o).getBytes(StandardCharsets.UTF_8));
    }

    // ---------------------------------------------------------------- instalare / reparare

    /**
     * Aduce instalarea la manifest. Returneaza numarul de fisiere schimbate (0 = deja la zi).
     * @param allowDowngrade permite instalarea unui manifest cu versiune mai mica decat cea instalata
     */
    public int install(Manifest m, Set<String> optionalWanted, boolean allowDowngrade) throws IOException {
        if (minecraftRunning != null && minecraftRunning.getAsBoolean()) {
            throw new InstallException("Minecraft pare pornit - inchide jocul si launcher-ul inainte de update/reparare");
        }
        String installed = installedVersion();
        if (!allowDowngrade && !installed.isEmpty() && Manifest.compareVersions(m.version, installed) < 0) {
            throw new InstallException("manifestul (" + m.version + ") e mai vechi decat cel instalat (" + installed + ") - refuzat");
        }
        if (!m.minimumAcceptedVersion.isEmpty() && Manifest.compareVersions(m.version, m.minimumAcceptedVersion) < 0) {
            throw new InstallException("manifest incoerent: versiunea " + m.version + " < minimumAcceptedVersion " + m.minimumAcceptedVersion);
        }
        Report rep = verify(m, optionalWanted);
        for (Item i : rep.items) if (i.status == Status.UNSAFE_PATH) throw new InstallException("cale nesigura in manifest: " + i.c.file);
        List<Item> todo = new ArrayList<>();
        for (Item i : rep.items) if (i.status == Status.MISSING || i.status == Status.MISMATCH) todo.add(i);
        for (Item i : rep.items) {
            if (i.status == Status.KEPT_CONFIG) log.info("config personal pastrat (nu e suprascris): " + i.c.file);
        }
        if (todo.isEmpty()) {
            log.info("Nimic de descarcat - totul este la zi.");
            writeState(m);
            return 0;
        }
        // 1) validare descarcari posibile inainte sa atingem ceva
        for (Item i : todo) {
            if (i.c.downloadUrl.isEmpty()) throw new InstallException(i.c.id + ": manifestul nu are downloadUrl - nu pot descarca " + i.c.file);
            String why = UrlPolicy.reason(i.c.downloadUrl);
            if (why != null) throw new InstallException(i.c.id + ": URL respins (" + why + ")");
        }
        String stamp = new SimpleDateFormat("yyyyMMdd-HHmmss-SSS").format(new Date());
        Path staging = flowcityDir().resolve("staging").resolve(stamp);
        Files.createDirectories(staging);
        try {
            // 2) descarca TOT in staging si verifica hash-ul
            Map<Item, Path> staged = new LinkedHashMap<>();
            int n = 0;
            for (Item i : todo) {
                n++;
                String label = "(" + n + "/" + todo.size() + ") " + i.c.file;
                log.info("Descarc " + label);
                Path tmp = staging.resolve(n + ".bin");
                try {
                    fetcher.download(i.c.downloadUrl, tmp, (d, t) -> log.progress(label, d, t));
                } catch (IOException e) {
                    throw new InstallException("descarcare esuata pentru " + i.c.file + ": " + e.getMessage(), e);
                }
                String got = Hashes.sha256(tmp);
                if (!got.equals(i.c.sha256)) {
                    throw new InstallException("SHA-256 gresit pentru " + i.c.file + " (asteptat " + i.c.sha256.substring(0, 12)
                            + "..., primit " + got.substring(0, 12) + "...) - nimic nu a fost modificat");
                }
                staged.put(i, tmp);
            }
            // 3) aplica cu backup + jurnal
            Path backup = backupsDir().resolve(stamp);
            Files.createDirectories(backup);
            List<String[]> journal = new ArrayList<>(); // {rel, "added"|"replaced"|"removed"}
            writeJournal(backup, journal, false);
            try {
                Set<String> manifestFiles = new HashSet<>();
                for (Manifest.Component c : m.components) manifestFiles.add(c.file.toLowerCase(Locale.ROOT));
                for (Map.Entry<Item, Path> e : staged.entrySet()) {
                    Manifest.Component c = e.getKey().c;
                    Path target = resolve(c.file);
                    Files.createDirectories(target.getParent());
                    if (Files.exists(target)) {
                        moveToBackup(backup, c.file, target);
                        journal.add(new String[] {c.file, "replaced"});
                    } else {
                        journal.add(new String[] {c.file, "added"});
                    }
                    writeJournal(backup, journal, false);
                    atomicMove(e.getValue(), target);
                    // alte versiuni ale aceluiasi mod (alt nume de fisier) -> backup, ca sa nu ramana duplicate
                    if (c.type.equals("mod")) removeOldVersions(c, manifestFiles, backup, journal);
                }
                writeJournal(backup, journal, false);
                writeState(m);
            } catch (IOException | RuntimeException ex) {
                log.info("EROARE la aplicare: " + ex.getMessage() + " - restaurez backup-ul");
                restore(backup, journal);
                writeJournal(backup, journal, true);
                throw new InstallException("aplicare esuata, s-a revenit automat la starea anterioara: " + ex.getMessage(), ex);
            }
            log.info("Gata: " + todo.size() + " fisier(e) actualizate. Backup: " + backup.getFileName());
            return todo.size();
        } finally {
            deleteTree(staging);
        }
    }

    private void removeOldVersions(Manifest.Component c, Set<String> manifestFiles, Path backup, List<String[]> journal) throws IOException {
        Path jar = resolve(c.file);
        Path dir = jar.getParent();
        try (DirectoryStream<Path> ds = Files.newDirectoryStream(dir, "*.jar")) {
            for (Path other : ds) {
                if (other.equals(jar)) continue;
                String rel = gameDir.relativize(other).toString().replace('\\', '/');
                if (manifestFiles.contains(rel.toLowerCase(Locale.ROOT))) continue;
                ModInfo mi;
                try {
                    mi = ModInfo.read(other);
                } catch (IOException | RuntimeException e) {
                    continue;
                }
                if (mi.modIds.contains(c.id)) {
                    log.info("versiune veche a '" + c.id + "' mutata in backup: " + rel);
                    moveToBackup(backup, rel, other);
                    journal.add(new String[] {rel, "removed"});
                }
            }
        }
    }

    private void moveToBackup(Path backup, String rel, Path target) throws IOException {
        Path dst = backup.resolve("files").resolve(rel);
        Files.createDirectories(dst.getParent());
        try {
            Files.move(target, dst, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            Files.move(target, dst, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static void atomicMove(Path from, Path to) throws IOException {
        try {
            Files.move(from, to, StandardCopyOption.ATOMIC_MOVE);
        } catch (java.nio.file.AtomicMoveNotSupportedException e) {
            Files.move(from, to, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    // ---------------------------------------------------------------- jurnal / rollback

    private void writeJournal(Path backup, List<String[]> journal, boolean rolledBack) throws IOException {
        Map<String, Object> o = new LinkedHashMap<>();
        List<Object> es = new ArrayList<>();
        for (String[] j : journal) {
            Map<String, Object> e = new LinkedHashMap<>();
            e.put("file", j[0]);
            e.put("action", j[1]);
            es.add(e);
        }
        o.put("entries", es);
        o.put("rolledBack", rolledBack);
        Files.write(backup.resolve("journal.json"), Json.write(o).getBytes(StandardCharsets.UTF_8));
    }

    private void restore(Path backup, List<String[]> journal) {
        for (int k = journal.size() - 1; k >= 0; k--) {
            String[] j = journal.get(k);
            Path target = resolve(j[0]);
            if (target == null) continue;
            try {
                Path saved = backup.resolve("files").resolve(j[0]);
                if (j[1].equals("added") || j[1].equals("replaced")) Files.deleteIfExists(target);
                if ((j[1].equals("replaced") || j[1].equals("removed")) && Files.exists(saved)) {
                    Files.createDirectories(target.getParent());
                    atomicMove(saved, target);
                }
            } catch (IOException e) {
                log.info("restaurare esuata pentru " + j[0] + ": " + e.getMessage());
            }
        }
    }

    /** Backup-urile existente, cele mai noi primele (doar cele care nu au fost deja derulate inapoi). */
    public List<Path> availableBackups() {
        List<Path> out = new ArrayList<>();
        if (!Files.isDirectory(backupsDir())) return out;
        try (DirectoryStream<Path> ds = Files.newDirectoryStream(backupsDir())) {
            for (Path p : ds) {
                Path jf = p.resolve("journal.json");
                if (!Files.isRegularFile(jf)) continue;
                try {
                    Object o = Json.parse(new String(Files.readAllBytes(jf), StandardCharsets.UTF_8));
                    if (o instanceof Map && !Boolean.TRUE.equals(((Map<?, ?>) o).get("rolledBack"))
                            && !((List<?>) ((Map<?, ?>) o).get("entries")).isEmpty()) out.add(p);
                } catch (IOException | RuntimeException ignored) {
                    // jurnal corupt: ignorat
                }
            }
        } catch (IOException ignored) {
            // folder ilizibil
        }
        out.sort((a, b) -> b.getFileName().toString().compareTo(a.getFileName().toString()));
        return out;
    }

    /** Revine la starea dinaintea ultimei instalari. Returneaza numele backup-ului folosit. */
    public String rollback() throws IOException {
        if (minecraftRunning != null && minecraftRunning.getAsBoolean()) {
            throw new InstallException("Minecraft pare pornit - inchide jocul inainte de rollback");
        }
        List<Path> bs = availableBackups();
        if (bs.isEmpty()) throw new InstallException("nu exista niciun backup de restaurat");
        Path b = bs.get(0);
        Object o = Json.parse(new String(Files.readAllBytes(b.resolve("journal.json")), StandardCharsets.UTF_8));
        List<String[]> journal = new ArrayList<>();
        for (Object e : (List<?>) ((Map<?, ?>) o).get("entries")) {
            Map<?, ?> m = (Map<?, ?>) e;
            journal.add(new String[] {(String) m.get("file"), (String) m.get("action")});
        }
        restore(b, journal);
        writeJournal(b, journal, true);
        try {
            Files.deleteIfExists(stateFile()); // versiunea instalata nu mai e cunoscuta cu certitudine
        } catch (IOException ignored) {
            // nu e critic
        }
        log.info("Rollback efectuat din " + b.getFileName());
        return b.getFileName().toString();
    }

    static void deleteTree(Path p) {
        try {
            if (!Files.exists(p)) return;
            try (java.util.stream.Stream<Path> s = Files.walk(p)) {
                s.sorted(java.util.Comparator.reverseOrder()).forEach(x -> {
                    try {
                        Files.deleteIfExists(x);
                    } catch (IOException ignored) {
                        // best effort
                    }
                });
            }
        } catch (IOException ignored) {
            // best effort
        }
    }

    // ---------------------------------------------------------------- detectie Minecraft pornit

    /** Euristica: un alt proces java cu linia de comanda care contine folderul jocului / clasele de start Minecraft. */
    public static boolean minecraftRunning(Path gameDir) {
        String gd = gameDir.toAbsolutePath().normalize().toString().toLowerCase(Locale.ROOT);
        long self = ProcessHandle.current().pid();
        try {
            return ProcessHandle.allProcesses().anyMatch(ph -> {
                if (ph.pid() == self) return false;
                String cmd = ph.info().commandLine().orElse("").toLowerCase(Locale.ROOT);
                if (cmd.isEmpty() || !cmd.contains("java")) return false;
                if (cmd.contains("flowcityupdater")) return false;
                return cmd.contains("net.minecraft.client.main") || cmd.contains("cpw.mods.bootstraplauncher")
                        || cmd.contains("net.minecraftforge.bootstrap") || cmd.contains(gd);
            });
        } catch (RuntimeException e) {
            return false;
        }
    }
}
