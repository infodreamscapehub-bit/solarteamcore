package ro.solarstudios.updater;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.HashSet;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

/** Fereastra simpla: VERIFY FILES, REPAIR INSTALLATION, UPDATE, ROLLBACK + progres si erori. */
final class Gui {
    private Gui() {}

    private static final Path CFG = Path.of(System.getProperty("user.home"), ".flowcity-updater.properties");

    static void open() {
        SwingUtilities.invokeLater(Gui::build);
    }

    private static String savedDir() {
        Properties p = new Properties();
        try {
            if (Files.isRegularFile(CFG)) p.load(Files.newInputStream(CFG));
        } catch (java.io.IOException ignored) {
            // implicit
        }
        String d = p.getProperty("gameDir", "");
        if (!d.isEmpty()) return d;
        Path cwd = Path.of(System.getProperty("user.dir"));
        return Files.isDirectory(cwd.resolve("mods")) ? cwd.toString() : "";
    }

    private static void saveDir(String d) {
        Properties p = new Properties();
        p.setProperty("gameDir", d);
        try {
            p.store(Files.newOutputStream(CFG), "FlowCityUpdater");
        } catch (java.io.IOException ignored) {
            // nu e critic
        }
    }

    private static void build() {
        JFrame f = new JFrame("FlowCity Updater " + Main.version());
        f.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        JTextField dir = new JTextField(savedDir(), 40);
        JButton browse = new JButton("Alege folder joc...");
        JTextArea logArea = new JTextArea(16, 70);
        logArea.setEditable(false);
        JProgressBar bar = new JProgressBar(0, 100);
        bar.setStringPainted(true);
        JLabel status = new JLabel(" ");
        JButton verify = new JButton("VERIFY FILES");
        JButton repair = new JButton("REPAIR INSTALLATION");
        JButton update = new JButton("UPDATE");
        JButton rollback = new JButton("ROLLBACK");
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("Folder joc (cel cu mods/):"));
        top.add(dir);
        top.add(browse);
        JPanel btns = new JPanel(new FlowLayout(FlowLayout.LEFT));
        btns.add(verify);
        btns.add(repair);
        btns.add(update);
        btns.add(rollback);
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.add(btns, BorderLayout.NORTH);
        bottom.add(bar, BorderLayout.CENTER);
        bottom.add(status, BorderLayout.SOUTH);
        f.add(top, BorderLayout.NORTH);
        f.add(new JScrollPane(logArea), BorderLayout.CENTER);
        f.add(bottom, BorderLayout.SOUTH);
        ExecutorService ex = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "updater");
            t.setDaemon(true);
            return t;
        });
        browse.addActionListener(e -> {
            JFileChooser c = new JFileChooser(dir.getText());
            c.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
            if (c.showOpenDialog(f) == JFileChooser.APPROVE_OPTION) dir.setText(c.getSelectedFile().getAbsolutePath());
        });
        Installer.Log log = new Installer.Log() {
            public void info(String s) {
                SwingUtilities.invokeLater(() -> {
                    logArea.append(s + "\n");
                    status.setText(s);
                });
            }

            public void progress(String l, long d, long t) {
                SwingUtilities.invokeLater(() -> {
                    bar.setValue(t > 0 ? (int) (d * 100 / t) : 0);
                    status.setText(l);
                });
            }
        };
        JButton[] all = {verify, repair, update, rollback};
        java.util.function.BiConsumer<String, Task> run = (name, task) -> {
            String d = dir.getText().trim();
            if (d.isEmpty() || !Files.isDirectory(Path.of(d))) {
                JOptionPane.showMessageDialog(f, "Alege folderul jocului (cel care contine mods/).");
                return;
            }
            if (name.equals("ROLLBACK") && JOptionPane.showConfirmDialog(f, "Revin la starea dinaintea ultimei actualizari?", "Rollback",
                    JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
            saveDir(d);
            for (JButton b : all) b.setEnabled(false);
            bar.setValue(0);
            ex.submit(() -> {
                try {
                    Path gd = Path.of(d).toAbsolutePath().normalize();
                    Fetcher fe = new HttpFetcher();
                    Installer inst = new Installer(gd, fe, log, () -> Installer.minecraftRunning(gd));
                    Actions act = new Actions(gd, inst, fe, Sig.embeddedPublicKey(), false, ManifestLoader.DEFAULT_URL);
                    log.info("== " + name + " ==");
                    task.run(act, log);
                } catch (Exception e) {
                    log.info("EROARE: " + e.getMessage());
                    SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(f, e.getMessage(), "Eroare", JOptionPane.ERROR_MESSAGE));
                } finally {
                    SwingUtilities.invokeLater(() -> {
                        for (JButton b : all) b.setEnabled(true);
                    });
                }
            });
        };
        Set<String> none = Collections.unmodifiableSet(new HashSet<>());
        verify.addActionListener(e -> run.accept("VERIFY FILES", (act, l) -> {
            Installer.Report r = act.verify(none);
            for (Installer.Item i : r.items) if (i.status != Installer.Status.OK) l.info(i.status + "  " + i.c.file);
            l.info(r.ok() ? "Instalarea este corecta." : "Probleme: " + r.count(Installer.Status.MISSING) + " lipsa, "
                    + r.count(Installer.Status.MISMATCH) + " modificate. Foloseste REPAIR INSTALLATION.");
        }));
        repair.addActionListener(e -> run.accept("REPAIR INSTALLATION", (act, l) -> l.info("Gata (" + act.repair(none) + " fisiere refacute).")));
        update.addActionListener(e -> run.accept("UPDATE", (act, l) -> l.info("Gata (" + act.update(none, false) + " fisiere actualizate).")));
        rollback.addActionListener(e -> run.accept("ROLLBACK", (act, l) -> l.info("Revenit la: " + act.rollback())));
        f.pack();
        f.setLocationRelativeTo(null);
        f.setVisible(true);
    }

    private interface Task {
        void run(Actions act, Installer.Log log) throws Exception;
    }
}
