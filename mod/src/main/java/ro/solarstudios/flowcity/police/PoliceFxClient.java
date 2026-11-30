package ro.solarstudios.flowcity.police;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.NativeImage;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import ro.solarstudios.flowcity.module.ClientModules;
import ro.solarstudios.flowcity.module.JsonClientModule;

/**
 * Inregistrare video REALA pe client pentru bodycam: serverul porneste/opreste, clientul captureaza cadre din ecranul jocului
 * (fara microfon, fara audio), le comprima JPEG pe un thread separat si le scrie intr-un AVI (MJPEG) in
 * {@code flowcity/bodycam/}. La final raporteaza serverului fisierul, dimensiunea, durata si SHA-256. Videoclipul ramane local
 * (limita mesajelor client->server e ~30 KB, deci nu poate fi trimis serverului); serverul tine doar metadatele + hash-ul.
 * Fisierele {@code .part} ramase dupa un crash se recupereaza la urmatoarea conectare.
 */
public final class PoliceFxClient extends JsonClientModule {
    private static PoliceFxClient instance;
    private static final Object LOCK = new Object();

    // sesiune activa (acces sub LOCK pentru campurile de stare)
    private static long session;
    private static AviMjpeg avi;
    private static File part;
    private static int fps = 5;
    private static int w = 320;
    private static int h = 180;
    private static float quality = 0.6f;
    private static long startMs;
    private static long nextShot;
    private static long maxMs;
    private static volatile boolean recording;
    private static volatile int frames;
    private static volatile String hudBattery = "";

    private static ThreadPoolExecutor encoder;

    // dovezi (pagina MDT): ultima lista primita de la server
    public static volatile JsonArray evItems = new JsonArray();
    public static volatile JsonObject evDetail;
    public static volatile boolean evAll;
    public static volatile boolean evLoaded;
    /** Ultimul raspuns FAdmin (bodycam, cuffs, hist, usage, limitMb). */
    public static volatile JsonObject admData;

    /** Cere serverului lista de dovezi / detalii / atasare (serverul decide ce are voie sa vada fiecare). */
    public static void evRequest(String action, JsonObject data) {
        if (instance != null) instance.send(action, data == null ? new JsonObject() : data);
    }

    private PoliceFxClient() {
        on("rec.start", d -> begin(d));
        on("rec.stop", d -> end(lng(d, "session", 0), str(d, "reason", "stop")));
        on("hud", d -> hudBattery = str(d, "battery", ""));
        on("ev.list", d -> {
            evItems = d.has("items") && d.get("items").isJsonArray() ? d.getAsJsonArray("items") : new JsonArray();
            evAll = d.has("all") && d.get("all").getAsBoolean();
            evLoaded = true;
        });
        on("ev.detail", d -> evDetail = d);
        on("adm.data", d -> admData = d);
        on("purge", d -> {
            JsonElement e = d.get("sessions");
            if (e != null && e.isJsonArray()) for (JsonElement x : (JsonArray) e) purge(x.getAsLong());
        });
    }

    @Override
    public String id() {
        return "police";
    }

    @Override
    public void onLogout() {
        end(session, "deconectat");
        hudBattery = "";
    }

    public static void register() {
        instance = new PoliceFxClient();
        ClientModules.register(instance);
        MinecraftForge.EVENT_BUS.register(new PoliceEvents());
        recoverLeftovers();
    }

    static File dir() {
        File d = new File(Minecraft.getInstance().gameDirectory, "flowcity/bodycam");
        if (!d.isDirectory()) d.mkdirs();
        return d;
    }

    private static void begin(JsonObject d) {
        long id = lng(d, "session", 0);
        if (id <= 0) return;
        synchronized (LOCK) {
            if (recording) return;
            fps = Math.max(1, Math.min(10, integer(d, "fps", 5)));
            w = clamp(integer(d, "w", 320), 160, 640) & ~1;
            h = clamp(integer(d, "h", 180), 90, 360) & ~1;
            quality = (float) Math.max(0.3, Math.min(0.9, num(d, "quality", 0.6)));
            maxMs = Math.max(10_000L, lng(d, "maxSeconds", 600) * 1000L);
            try {
                part = new File(dir(), "bc_" + id + ".avi.part");
                avi = new AviMjpeg(part, w, h, fps);
            } catch (IOException | RuntimeException ex) {
                avi = null;
                fail(id, "nu pot crea fisierul: " + ex.getMessage());
                return;
            }
            session = id;
            frames = 0;
            startMs = System.currentTimeMillis();
            nextShot = 0;
            if (encoder == null || encoder.isShutdown()) {
                encoder = new ThreadPoolExecutor(1, 1, 5, TimeUnit.SECONDS, new ArrayBlockingQueue<Runnable>(6), new ThreadPoolExecutor.DiscardPolicy());
                encoder.allowCoreThreadTimeOut(true);
            }
            recording = true;
        }
    }

    private static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    private static void fail(long id, String why) {
        JsonObject o = new JsonObject();
        o.addProperty("session", id);
        o.addProperty("status", "FAILED");
        o.addProperty("error", why);
        if (instance != null) instance.send("rec.done", o);
    }

    /** Opreste inregistrarea (idempotent), inchide fisierul pe threadul de encodare si raporteaza serverului. */
    static void end(final long id, final String reason) {
        final AviMjpeg a;
        final File p;
        final long st;
        final int fp, ww, hh;
        synchronized (LOCK) {
            if (!recording || (id != 0 && id != session)) return;
            recording = false;
            a = avi;
            p = part;
            st = startMs;
            fp = fps;
            ww = w;
            hh = h;
            avi = null;
            part = null;
        }
        final long sid = id == 0 ? session : id;
        ThreadPoolExecutor ex = encoder;
        Runnable fin = () -> finishFile(sid, a, p, st, fp, ww, hh, reason);
        if (ex == null) new Thread(fin, "flowcity-bodycam-fin").start();
        else {
            // asteapta cadrele deja puse in coada, apoi inchide
            new Thread(() -> {
                try {
                    ex.shutdown();
                    ex.awaitTermination(15, TimeUnit.SECONDS);
                } catch (InterruptedException ignored) {
                    Thread.currentThread().interrupt();
                }
                fin.run();
            }, "flowcity-bodycam-fin").start();
        }
    }

    private static void finishFile(long sid, AviMjpeg a, File p, long st, int fp, int ww, int hh, String reason) {
        JsonObject o = new JsonObject();
        o.addProperty("session", sid);
        try {
            if (a == null || p == null) throw new IOException("fara fisier");
            a.finish();
            long frames = a.frames();
            a.close();
            File fin = new File(p.getParentFile(), "bc_" + sid + ".avi");
            if (fin.exists()) fin.delete();
            if (!p.renameTo(fin)) throw new IOException("redenumire esuata");
            o.addProperty("file", fin.getName());
            o.addProperty("bytes", fin.length());
            o.addProperty("frames", frames);
            o.addProperty("ms", System.currentTimeMillis() - st);
            o.addProperty("sha", sha256(fin));
            o.addProperty("w", ww);
            o.addProperty("h", hh);
            o.addProperty("fps", fp);
            o.addProperty("status", frames > 0 ? "COMPLETE" : "EMPTY");
            o.addProperty("reason", reason);
        } catch (IOException | RuntimeException ex) {
            o.addProperty("status", "FAILED");
            o.addProperty("error", String.valueOf(ex.getMessage()));
        }
        final JsonObject out = o;
        Minecraft.getInstance().execute(() -> {
            if (instance != null) instance.send("rec.done", out);
        });
    }

    static String sha256(File f) throws IOException {
        try (InputStream in = new FileInputStream(f)) {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] buf = new byte[65536];
            int n;
            while ((n = in.read(buf)) > 0) md.update(buf, 0, n);
            StringBuilder sb = new StringBuilder();
            for (byte b : md.digest()) sb.append(String.format("%02x", b & 0xff));
            return sb.toString();
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IOException(e);
        }
    }

    /** Sterge local fisierul unei sesiuni (cerut de server la retentie / stergere de catre administrator). */
    static void purge(long sid) {
        File d = dir();
        new File(d, "bc_" + sid + ".avi").delete();
        new File(d, "bc_" + sid + ".avi.part").delete();
    }

    /** Fisiere .part ramase dupa un crash: le reparam (cadrele complete raman) si le redenumim. */
    private static void recoverLeftovers() {
        try {
            File[] parts = dir().listFiles((dd, n) -> n.endsWith(".avi.part"));
            if (parts == null) return;
            for (File p : parts) {
                try {
                    AviMjpeg.recover(p);
                    File fin = new File(p.getParentFile(), p.getName().substring(0, p.getName().length() - 5));
                    if (!fin.exists()) p.renameTo(fin);
                    else p.delete();
                } catch (IOException | RuntimeException ex) {
                    p.renameTo(new File(p.getParentFile(), p.getName() + ".corrupt"));
                }
            }
        } catch (RuntimeException ignored) {
            // recuperarea e best-effort
        }
    }

    static void tick() {
        if (!recording) return;
        Minecraft mc = Minecraft.getInstance();
        long now = System.currentTimeMillis();
        if (now - startMs > maxMs) {
            end(session, "durata maxima");
            return;
        }
        if (mc.level == null || mc.player == null) return;
        if (now < nextShot) return;
        nextShot = now + 1000L / fps;
        final AviMjpeg a = avi;
        ThreadPoolExecutor ex = encoder;
        if (a == null || ex == null) return;
        if (ex.getQueue().remainingCapacity() == 0) return; // CPU prea incarcat: sarim cadrul
        final int ww = w, hh = h;
        final float q = quality;
        final int[] px = new int[ww * hh];
        try (NativeImage img = Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
            int sw = img.getWidth(), sh = img.getHeight();
            for (int y = 0; y < hh; y++) {
                int sy = Math.min(sh - 1, (int) ((long) y * sh / hh));
                for (int x = 0; x < ww; x++) {
                    int sx = Math.min(sw - 1, (int) ((long) x * sw / ww));
                    int abgr = img.getPixelRGBA(sx, sy);
                    px[y * ww + x] = ((abgr & 0xFF) << 16) | (abgr & 0xFF00) | ((abgr >> 16) & 0xFF);
                }
            }
        } catch (RuntimeException e) {
            return;
        }
        ex.execute(() -> {
            try {
                BufferedImage bi = new BufferedImage(ww, hh, BufferedImage.TYPE_INT_RGB);
                bi.setRGB(0, 0, ww, hh, px, 0, ww);
                byte[] jpg = jpeg(bi, q);
                a.addFrame(jpg, jpg.length);
                frames++;
            } catch (IOException | RuntimeException ignored) {
                // cadru pierdut
            }
        });
    }

    static byte[] jpeg(BufferedImage bi, float q) throws IOException {
        ImageWriter wr = ImageIO.getImageWritersByFormatName("jpeg").next();
        try {
            ImageWriteParam prm = wr.getDefaultWriteParam();
            prm.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            prm.setCompressionQuality(q);
            ByteArrayOutputStream bo = new ByteArrayOutputStream(16384);
            try (MemoryCacheImageOutputStream os = new MemoryCacheImageOutputStream(bo)) {
                wr.setOutput(os);
                wr.write(null, new IIOImage(bi, null, null), prm);
            }
            return bo.toByteArray();
        } finally {
            wr.dispose();
        }
    }

    public static boolean isRecording() {
        return recording;
    }

    public static final class PoliceEvents {
        @SubscribeEvent
        public void onRender(TickEvent.RenderTickEvent e) {
            if (e.phase == TickEvent.Phase.END) tick();
        }

        @SubscribeEvent
        public void onHud(RenderGuiEvent.Post e) {
            if (!recording) return;
            Minecraft mc = Minecraft.getInstance();
            if (mc.options.hideGui) return;
            GuiGraphics g = e.getGuiGraphics();
            long secs = (System.currentTimeMillis() - startMs) / 1000;
            boolean blink = (System.currentTimeMillis() / 600) % 2 == 0;
            int x = mc.getWindow().getGuiScaledWidth() - 96;
            int y = 6;
            g.fill(x - 4, y - 2, x + 92, y + 20, 0x99000000);
            if (blink) g.fill(x, y + 3, x + 6, y + 9, 0xFFEF4444);
            g.drawString(mc.font, "REC " + String.format("%02d:%02d", secs / 60, secs % 60), x + 10, y + 1, 0xFFFFFFFF, true);
            if (!hudBattery.isEmpty()) g.drawString(mc.font, "BAT " + hudBattery, x + 10, y + 11, 0xFFB0B7C3, true);
        }
    }
}
