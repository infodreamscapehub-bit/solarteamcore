package ro.solarstudios.flowcity.bridge.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.nio.file.Files;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CuffRegistryKeyTest {
    @Test
    void cuffAndKeySurviveRestart() throws Exception {
        File f = Files.createTempFile("cuffs", ".tsv").toFile();
        UUID t = UUID.randomUUID();
        UUID o = UUID.randomUUID();
        CuffRegistry a = new CuffRegistry(f);
        assertTrue(a.cuff(t, o, 123L));
        assertTrue(a.setKey(t, "KEY-1"));
        assertTrue(a.setEscort(t, o));
        CuffRegistry b = new CuffRegistry(f);
        assertTrue(b.isCuffed(t));
        assertEquals("KEY-1", b.get(t).key);
        assertNull(b.get(t).escort); // escortarea nu se pastreaza peste restart
        assertTrue(b.release(t));
        assertTrue(new CuffRegistry(f).all().isEmpty());
    }

    @Test
    void oldThreeColumnFileStillLoads() throws Exception {
        File f = Files.createTempFile("cuffs", ".tsv").toFile();
        UUID t = UUID.randomUUID();
        Files.write(f.toPath(), (t + "\t" + UUID.randomUUID() + "\t99\n").getBytes("UTF-8"));
        CuffRegistry r = new CuffRegistry(f);
        assertTrue(r.isCuffed(t));
        assertEquals("", r.get(t).key);
    }
}
