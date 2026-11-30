package ro.solarstudios.flowcity.police;

import java.io.Closeable;
import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;

/**
 * Scriitor de fisiere video AVI cu cadre MJPEG (JPEG pe cadru), in Java pur, fara biblioteci externe. Formatul se deschide in
 * VLC, Windows Media Player, ffmpeg etc. Fisierul se scrie progresiv (cadru cu cadru), iar la {@link #finish()} se scrie indexul
 * {@code idx1} si se corecteaza antetele. Daca procesul se opreste inainte (crash), fisierul ramas FARA index poate fi reparat cu
 * {@link #recover(File)}: se parcurg cadrele intregi, se taie cadrul partial de la final si se scrie indexul.
 *
 * <p>Structura (dimensiuni fixe, ca antetul sa se rescrie pe loc): RIFF 'AVI ' [LIST hdrl [avih, LIST strl [strh, strf]]]
 * [LIST movi [00dc ...]] [idx1]. Primul cadru incepe la octetul {@link #DATA_START}.
 */
public final class AviMjpeg implements Closeable {
    /** Primul octet al primului cadru (dupa antet si dupa "LIST size movi"). */
    public static final int DATA_START = 224;
    private static final int MOVI_LIST_POS = 212;
    private static final int MAX_FRAME = 16 * 1024 * 1024;

    /** Date citite dintr-un fisier. */
    public static final class Info {
        public int width;
        public int height;
        public int fps;
        public long frames;
        /** true daca fisierul are index (finalizat corect). */
        public boolean indexed;
        /** Pozitia imediat dupa ultimul cadru (inceputul indexului sau sfarsitul fisierului). */
        public long dataEnd;
        public long[] offsets = new long[0];
        public int[] sizes = new int[0];

        /** Durata in milisecunde la rata constanta de cadre. */
        public long durationMs() {
            return fps <= 0 ? 0 : frames * 1000L / fps;
        }
    }

    private final RandomAccessFile file;
    private final int width;
    private final int height;
    private final int fps;
    private long frames;
    private long pos = DATA_START;
    private long[] offs = new long[256];
    private int[] sizes = new int[256];
    private boolean finished;
    private int maxFrame;

    public AviMjpeg(File target, int width, int height, int fps) throws IOException {
        if (width < 16 || height < 16 || fps < 1 || fps > 60) throw new IOException("parametri video invalizi");
        this.width = width;
        this.height = height;
        this.fps = fps;
        File parent = target.getAbsoluteFile().getParentFile();
        if (parent != null && !parent.exists()) parent.mkdirs();
        this.file = new RandomAccessFile(target, "rw");
        file.setLength(0);
        file.write(header(width, height, fps, 0, 0, 0, 0));
    }

    public long frames() {
        return frames;
    }

    /** Dimensiunea curenta a fisierului (fara index). */
    public long bytes() {
        return pos;
    }

    /** Adauga un cadru JPEG. */
    public synchronized void addFrame(byte[] jpeg, int len) throws IOException {
        if (finished) throw new IOException("fisier inchis");
        if (len <= 0 || len > MAX_FRAME) throw new IOException("cadru invalid");
        ByteBuffer h = ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN);
        h.put(new byte[] {'0', '0', 'd', 'c'}).putInt(len);
        file.seek(pos);
        file.write(h.array());
        file.write(jpeg, 0, len);
        if ((len & 1) != 0) file.write(0);
        if (frames == offs.length) {
            offs = Arrays.copyOf(offs, offs.length * 2);
            sizes = Arrays.copyOf(sizes, sizes.length * 2);
        }
        offs[(int) frames] = pos - (MOVI_LIST_POS + 8);
        sizes[(int) frames] = len;
        frames++;
        if (len > maxFrame) maxFrame = len;
        pos += 8 + len + (len & 1);
    }

    /** Scrie indexul si corecteaza antetele. Dupa asta fisierul e complet. */
    public synchronized void finish() throws IOException {
        if (finished) return;
        finished = true;
        writeIndexAndHeader(file, width, height, fps, frames, pos, offs, sizes, maxFrame);
        file.close();
    }

    @Override
    public synchronized void close() throws IOException {
        if (!finished) finish();
    }

    /** Inchide fara a scrie indexul (simuleaza o oprire brusca; folosit in teste). */
    public synchronized void abandon() throws IOException {
        finished = true;
        file.getFD().sync();
        file.close();
    }

    // ------------------------------------------------------------------ citire / reparare

    /** Citeste antetul si indexul (sau parcurge cadrele daca indexul lipseste). */
    public static Info read(File f) throws IOException {
        try (RandomAccessFile r = new RandomAccessFile(f, "r")) {
            return scan(r);
        }
    }

    /** Citeste continutul unui cadru dupa index. */
    public static byte[] frame(File f, Info info, int i) throws IOException {
        if (i < 0 || i >= info.frames) throw new IOException("cadru inexistent");
        try (RandomAccessFile r = new RandomAccessFile(f, "r")) {
            r.seek(MOVI_LIST_POS + 8 + info.offsets[i] + 8);
            byte[] b = new byte[info.sizes[i]];
            r.readFully(b);
            return b;
        }
    }

    /**
     * Repara un fisier ramas neinchis: pastreaza cadrele intregi, taie finalul partial, scrie indexul si antetele.
     * Intoarce informatiile fisierului reparat; arunca IOException daca antetul e corupt.
     */
    public static Info recover(File f) throws IOException {
        try (RandomAccessFile r = new RandomAccessFile(f, "rw")) {
            Info i = scan(r);
            if (i.indexed) return i;
            r.setLength(i.dataEnd);
            int maxFrame = 0;
            for (int s : i.sizes) maxFrame = Math.max(maxFrame, s);
            writeIndexAndHeader(r, i.width, i.height, i.fps, i.frames, i.dataEnd, i.offsets, i.sizes, maxFrame);
            Info out = scan(r);
            return out;
        }
    }

    private static Info scan(RandomAccessFile r) throws IOException {
        if (r.length() < DATA_START) throw new IOException("fisier prea scurt");
        byte[] hd = new byte[DATA_START];
        r.seek(0);
        r.readFully(hd);
        ByteBuffer b = ByteBuffer.wrap(hd).order(ByteOrder.LITTLE_ENDIAN);
        if (!tag(hd, 0, "RIFF") || !tag(hd, 8, "AVI ") || !tag(hd, MOVI_LIST_POS, "LIST") || !tag(hd, MOVI_LIST_POS + 8, "movi")) throw new IOException("nu e AVI FlowCity");
        Info i = new Info();
        i.fps = b.getInt(32 + 0) <= 0 ? 0 : Math.round(1_000_000f / b.getInt(32));
        i.width = b.getInt(32 + 32);
        i.height = b.getInt(32 + 36);
        if (i.width < 16 || i.height < 16 || i.fps < 1) throw new IOException("antet corupt");
        long len = r.length();
        long p = DATA_START;
        long[] offs = new long[256];
        int[] sz = new int[256];
        int n = 0;
        byte[] ck = new byte[8];
        while (p + 8 <= len) {
            r.seek(p);
            r.readFully(ck);
            ByteBuffer c = ByteBuffer.wrap(ck).order(ByteOrder.LITTLE_ENDIAN);
            if (tag(ck, 0, "idx1")) {
                i.indexed = true;
                break;
            }
            if (!tag(ck, 0, "00dc")) break;
            int s = c.getInt(4);
            if (s <= 0 || s > MAX_FRAME) break;
            long end = p + 8 + s + (s & 1);
            if (p + 8 + s > len) break; // cadru partial
            if (n == offs.length) {
                offs = Arrays.copyOf(offs, n * 2);
                sz = Arrays.copyOf(sz, n * 2);
            }
            offs[n] = p - (MOVI_LIST_POS + 8);
            sz[n] = s;
            n++;
            p = Math.min(end, len);
        }
        i.frames = n;
        i.dataEnd = p;
        i.offsets = Arrays.copyOf(offs, n);
        i.sizes = Arrays.copyOf(sz, n);
        return i;
    }

    // ------------------------------------------------------------------ antet + index

    private static void writeIndexAndHeader(RandomAccessFile f, int w, int h, int fps, long frames, long dataEnd, long[] offs, int[] sizes, int maxFrame) throws IOException {
        ByteBuffer idx = ByteBuffer.allocate(8 + 16 * (int) frames).order(ByteOrder.LITTLE_ENDIAN);
        idx.put(new byte[] {'i', 'd', 'x', '1'}).putInt(16 * (int) frames);
        for (int k = 0; k < frames; k++) {
            idx.put(new byte[] {'0', '0', 'd', 'c'}).putInt(0x10).putInt((int) offs[k]).putInt(sizes[k]);
        }
        f.seek(dataEnd);
        f.write(idx.array());
        long total = dataEnd + idx.capacity();
        long moviChunks = dataEnd - DATA_START;
        f.seek(0);
        f.write(header(w, h, fps, frames, total - 8, 4 + moviChunks, maxFrame));
    }

    private static byte[] header(int w, int h, int fps, long frames, long riffSize, long moviSize, int maxFrame) {
        ByteBuffer b = ByteBuffer.allocate(DATA_START).order(ByteOrder.LITTLE_ENDIAN);
        b.put(new byte[] {'R', 'I', 'F', 'F'}).putInt((int) riffSize).put(new byte[] {'A', 'V', 'I', ' '});
        b.put(new byte[] {'L', 'I', 'S', 'T'}).putInt(192).put(new byte[] {'h', 'd', 'r', 'l'});
        b.put(new byte[] {'a', 'v', 'i', 'h'}).putInt(56);
        b.putInt(1_000_000 / fps); // dwMicroSecPerFrame
        b.putInt(Math.max(maxFrame, 1) * fps); // dwMaxBytesPerSec
        b.putInt(0); // padding
        b.putInt(0x10); // AVIF_HASINDEX
        b.putInt((int) frames); // dwTotalFrames
        b.putInt(0); // dwInitialFrames
        b.putInt(1); // dwStreams
        b.putInt(Math.max(maxFrame, 1)); // dwSuggestedBufferSize
        b.putInt(w).putInt(h);
        b.putInt(0).putInt(0).putInt(0).putInt(0);
        b.put(new byte[] {'L', 'I', 'S', 'T'}).putInt(116).put(new byte[] {'s', 't', 'r', 'l'});
        b.put(new byte[] {'s', 't', 'r', 'h'}).putInt(56);
        b.put(new byte[] {'v', 'i', 'd', 's'}).put(new byte[] {'M', 'J', 'P', 'G'});
        b.putInt(0); // flags
        b.putShort((short) 0).putShort((short) 0); // priority, language
        b.putInt(0); // initial frames
        b.putInt(1).putInt(fps); // scale, rate
        b.putInt(0); // start
        b.putInt((int) frames); // length
        b.putInt(Math.max(maxFrame, 1));
        b.putInt(-1); // quality
        b.putInt(0); // sample size
        b.putShort((short) 0).putShort((short) 0).putShort((short) w).putShort((short) h);
        b.put(new byte[] {'s', 't', 'r', 'f'}).putInt(40);
        b.putInt(40).putInt(w).putInt(h);
        b.putShort((short) 1).putShort((short) 24);
        b.put(new byte[] {'M', 'J', 'P', 'G'});
        b.putInt(w * h * 3).putInt(0).putInt(0).putInt(0).putInt(0);
        b.put(new byte[] {'L', 'I', 'S', 'T'}).putInt((int) moviSize == 0 ? 4 : (int) moviSize).put(new byte[] {'m', 'o', 'v', 'i'});
        if (b.position() != DATA_START) throw new IllegalStateException("antet AVI: " + b.position());
        return b.array();
    }

    private static boolean tag(byte[] a, int off, String t) {
        for (int i = 0; i < 4; i++) if (a[off + i] != (byte) t.charAt(i)) return false;
        return true;
    }
}
