package ro.solarstudios.flowcity.update;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.zip.ZipFile;
import net.minecraftforge.fml.ModList;

/**
 * Instaleaza jar-ul descarcat in locul celui curent. Jar-ul in uz e blocat cat timp ruleaza jocul (Windows), deci
 * inlocuirea se face DUPA inchiderea jocului: la oprirea JVM-ului porneste un script scurt, detasat, care asteapta
 * eliberarea fisierului, salveaza jar-ul vechi in flowcity-update/backup/ si apoi il inlocuieste cu cel nou.
 * Nu ruleaza nimic in afara de mutarea/copierea acestor doua fisiere.
 */
public final class UpdateInstaller {
    private UpdateInstaller() {}

    public static volatile boolean armed;
    private static boolean hookAdded;
    private static volatile File script;

    /** Calea jar-ului acestui mod (null daca ruleaza din folder de dezvoltare). */
    public static Path currentJar() {
        return currentJar("flowcitycore");
    }

    /** Calea jar-ului unui mod instalat (flowcitycore / fvehicle), sau null. */
    public static Path currentJar(String modId) {
        try {
            Path p = ModList.get().getModFileById(modId).getFile().getFilePath();
            return p != null && p.getFileSystem() == java.nio.file.FileSystems.getDefault() && Files.isRegularFile(p) && p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".jar") ? p : null;
        } catch (Throwable t) {
            return null;
        }
    }

    public static boolean canInstall() {
        return currentJar() != null;
    }

    /** Pregateste inlocuirea la inchiderea jocului. Intoarce "" la succes sau mesajul de eroare. */
    public static synchronized String arm(File fresh) {
        return arm(fresh, null);
    }

    /** Ca arm(fresh), plus jar-ul nou de fVehicle (poate fi null): ambele se inlocuiesc la inchiderea jocului. */
    public static synchronized String arm(File fresh, File fvFresh) {
        try {
            Path cur = currentJar();
            if (cur == null) return "nu gasesc jar-ul curent (build de dezvoltare)";
            if (!fresh.isFile()) return "fisierul descarcat lipseste";
            try (ZipFile z = new ZipFile(fresh)) {
                if (z.getEntry("META-INF/mods.toml") == null) return "jar-ul descarcat nu e un mod valid";
            }
            Path fvCur = fvFresh == null ? null : currentJar("fvehicle");
            if (fvCur != null) {
                try (ZipFile z = new ZipFile(fvFresh)) {
                    if (z.getEntry("META-INF/mods.toml") == null) return "jar-ul fVehicle descarcat nu e un mod valid";
                }
            }
            File dir = UpdateChecker.updateDir();
            File backup = new File(dir, "backup/" + cur.getFileName());
            boolean win = System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
            File s = new File(dir, win ? "apply-update.bat" : "apply-update.sh");
            String body = win ? bat(cur.toFile(), fresh, backup, s) : sh(cur.toFile(), fresh, backup, s);
            if (body != null && fvCur != null) {
                File fvBackup = new File(dir, "backup/" + fvCur.getFileName());
                String extra = win ? bat(fvCur.toFile(), fvFresh, fvBackup, s) : sh(fvCur.toFile(), fvFresh, fvBackup, s);
                if (extra == null) return "cale de fisier nesigura";
                // al doilea jar se inlocuieste inainte ca scriptul sa se stearga singur
                body = win ? body.replace("del \"" + esc(s) + "\"\r\n", stripSelf(extra, true) + "del \"" + esc(s) + "\"\r\n")
                           : body.replace("rm -f " + q(s) + "\n", stripSelf(extra, false) + "rm -f " + q(s) + "\n");
            }
            if (body == null) return "cale de fisier nesigura";
            Files.write(s.toPath(), body.getBytes(StandardCharsets.UTF_8));
            s.setExecutable(true);
            script = s;
            armed = true;
            if (!hookAdded) {
                hookAdded = true;
                Runtime.getRuntime().addShutdownHook(new Thread(UpdateInstaller::launch, "FlowCity-update-apply"));
            }
            return "";
        } catch (IOException | RuntimeException e) {
            return String.valueOf(e.getMessage());
        }
    }

    /** Anuleaza inlocuirea programata. */
    public static void disarm() {
        armed = false;
    }

    private static void launch() {
        if (!armed || script == null) return;
        try {
            String p = script.getAbsolutePath();
            if (script.getName().endsWith(".bat")) new ProcessBuilder("cmd", "/c", "start", "\"\"", "/min", p).start();
            else new ProcessBuilder("sh", "-c", "nohup sh '" + p.replace("'", "'\\''") + "' >/dev/null 2>&1 &").start();
        } catch (IOException ignored) {
            // jar-ul nou ramane in flowcity-update/ si poate fi pus manual
        }
    }

    private static boolean unsafe(File f) {
        String p = f.getAbsolutePath();
        return p.indexOf('"') >= 0 || p.indexOf('\n') >= 0 || p.indexOf('\r') >= 0;
    }

    private static String bat(File cur, File fresh, File backup, File self) {
        if (unsafe(cur) || unsafe(fresh) || unsafe(backup) || unsafe(self)) return null;
        String c = esc(cur), f = esc(fresh), b = esc(backup), me = esc(self);
        return "@echo off\r\n"
            + "mkdir \"" + esc(backup.getParentFile()) + "\" >nul 2>&1\r\n"
            + "for /l %%i in (1,1,180) do (\r\n"
            + "  copy /y \"" + c + "\" \"" + b + "\" >nul 2>&1\r\n"
            + "  move /y \"" + f + "\" \"" + c + "\" >nul 2>&1 && goto done\r\n"
            + "  ping -n 2 127.0.0.1 >nul\r\n"
            + ")\r\n"
            + ":done\r\n"
            + "del \"" + me + "\"\r\n";
    }

    /** Scoate antetul si auto-stergerea dintr-un script generat, ca sa poata fi lipit in altul. */
    private static String stripSelf(String script, boolean win) {
        StringBuilder out = new StringBuilder();
        for (String line : script.split(win ? "\r\n" : "\n")) {
            if (line.startsWith("@echo off") || line.startsWith("#!/bin/sh") || line.startsWith("del \"") || line.startsWith("rm -f ")) continue;
            String l = win ? line.replace(":done", ":done2").replace("goto done", "goto done2") : line;
            out.append(l).append(win ? "\r\n" : "\n");
        }
        return out.toString();
    }

    private static String esc(File f) {
        return f.getAbsolutePath().replace("%", "%%");
    }

    private static String sh(File cur, File fresh, File backup, File self) {
        if (unsafe(cur) || unsafe(fresh) || unsafe(backup) || unsafe(self)) return null;
        return "#!/bin/sh\n"
            + "mkdir -p " + q(backup.getParentFile()) + "\n"
            + "i=0\n"
            + "while [ $i -lt 180 ]; do\n"
            + "  cp -f " + q(cur) + " " + q(backup) + " 2>/dev/null\n"
            + "  if mv -f " + q(fresh) + " " + q(cur) + " 2>/dev/null; then break; fi\n"
            + "  sleep 1; i=$((i+1))\n"
            + "done\n"
            + "rm -f " + q(self) + "\n";
    }

    private static String q(File f) {
        return "'" + f.getAbsolutePath().replace("'", "'\\''") + "'";
    }
}
