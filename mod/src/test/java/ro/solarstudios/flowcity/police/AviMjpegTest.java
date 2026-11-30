package ro.solarstudios.flowcity.police;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.file.Files;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AviMjpegTest {
    private static byte[] jpeg(int w, int h, int shade) throws IOException {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(new Color(shade, 255 - shade, 80));
        g.fillRect(0, 0, w, h);
        g.dispose();
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        ImageIO.write(img, "jpg", o);
        return o.toByteArray();
    }

    @Test
    void writesFileThatReadsBackAndDecodes(@TempDir File dir) throws IOException {
        File f = new File(dir, "a.avi");
        try (AviMjpeg w = new AviMjpeg(f, 64, 48, 10)) {
            for (int i = 0; i < 7; i++) {
                byte[] j = jpeg(64, 48, i * 30);
                w.addFrame(j, j.length);
            }
            assertEquals(7, w.frames());
        }
        AviMjpeg.Info i = AviMjpeg.read(f);
        assertTrue(i.indexed);
        assertEquals(7, i.frames);
        assertEquals(64, i.width);
        assertEquals(48, i.height);
        assertEquals(10, i.fps);
        assertEquals(700, i.durationMs());
        for (int k = 0; k < i.frames; k++) {
            BufferedImage img = ImageIO.read(new ByteArrayInputStream(AviMjpeg.frame(f, i, k)));
            assertNotNull(img, "cadrul " + k + " se decodeaza");
            assertEquals(64, img.getWidth());
        }
        // RIFF size coerent cu lungimea reala
        try (RandomAccessFile r = new RandomAccessFile(f, "r")) {
            byte[] h = new byte[8];
            r.readFully(h);
            long size = (h[4] & 0xFFL) | (h[5] & 0xFFL) << 8 | (h[6] & 0xFFL) << 16 | (h[7] & 0xFFL) << 24;
            assertEquals(f.length() - 8, size);
        }
    }

    @Test
    void oddSizedFramesArePaddedAndIndexedWithRealSize(@TempDir File dir) throws IOException {
        File f = new File(dir, "odd.avi");
        byte[] j = jpeg(32, 32, 10);
        byte[] odd = java.util.Arrays.copyOf(j, j.length % 2 == 0 ? j.length - 1 : j.length);
        // taiem 1 octet doar ca sa avem dimensiune impara; formatul nu valideaza continutul JPEG la scriere
        try (AviMjpeg w = new AviMjpeg(f, 32, 32, 5)) {
            w.addFrame(odd, odd.length);
            w.addFrame(j, j.length);
        }
        AviMjpeg.Info i = AviMjpeg.read(f);
        assertEquals(2, i.frames);
        assertEquals(odd.length, i.sizes[0]);
        assertEquals(j.length, i.sizes[1]);
    }

    @Test
    void recoversFileAfterAbruptStop(@TempDir File dir) throws IOException {
        File f = new File(dir, "crash.avi");
        AviMjpeg w = new AviMjpeg(f, 64, 48, 10);
        for (int i = 0; i < 5; i++) {
            byte[] j = jpeg(64, 48, i * 40);
            w.addFrame(j, j.length);
        }
        w.abandon(); // fara index
        AviMjpeg.Info before = AviMjpeg.read(f);
        assertFalse(before.indexed);
        assertEquals(5, before.frames);
        AviMjpeg.Info after = AviMjpeg.recover(f);
        assertTrue(after.indexed);
        assertEquals(5, after.frames);
        assertNotNull(ImageIO.read(new ByteArrayInputStream(AviMjpeg.frame(f, after, 4))));
    }

    @Test
    void recoveryDropsTruncatedLastFrame(@TempDir File dir) throws IOException {
        File f = new File(dir, "cut.avi");
        AviMjpeg w = new AviMjpeg(f, 64, 48, 10);
        for (int i = 0; i < 4; i++) {
            byte[] j = jpeg(64, 48, i * 50);
            w.addFrame(j, j.length);
        }
        w.abandon();
        // taiem 30 de octeti din ultimul cadru, ca la o oprire in mijlocul scrierii
        try (RandomAccessFile r = new RandomAccessFile(f, "rw")) {
            r.setLength(r.length() - 30);
        }
        AviMjpeg.Info i = AviMjpeg.recover(f);
        assertEquals(3, i.frames);
        assertTrue(i.indexed);
        assertEquals(i.dataEnd + 8 + 16 * 3, Files.size(f.toPath()));
        for (int k = 0; k < 3; k++) assertNotNull(ImageIO.read(new ByteArrayInputStream(AviMjpeg.frame(f, i, k))));
    }

    @Test
    void recoverIsIdempotentOnFinishedFile(@TempDir File dir) throws IOException {
        File f = new File(dir, "ok.avi");
        try (AviMjpeg w = new AviMjpeg(f, 64, 48, 10)) {
            byte[] j = jpeg(64, 48, 99);
            w.addFrame(j, j.length);
        }
        long len = f.length();
        AviMjpeg.Info i = AviMjpeg.recover(f);
        assertEquals(1, i.frames);
        assertEquals(len, f.length());
    }

    @Test
    void rejectsInvalidParametersAndGarbage(@TempDir File dir) throws IOException {
        assertThrows(IOException.class, () -> new AviMjpeg(new File(dir, "x.avi"), 8, 8, 10));
        assertThrows(IOException.class, () -> new AviMjpeg(new File(dir, "y.avi"), 64, 64, 0));
        File g = new File(dir, "g.avi");
        Files.write(g.toPath(), new byte[300]);
        assertThrows(IOException.class, () -> AviMjpeg.read(g));
        File s = new File(dir, "s.avi");
        Files.write(s.toPath(), new byte[10]);
        assertThrows(IOException.class, () -> AviMjpeg.recover(s));
    }
}
