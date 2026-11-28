package ro.solarstudios.flowcity.bridge.battlepass;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.UUID;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class ProgressStoreTest {
    @Test
    void odataLuataNuSeMaiPoateLua() {
        ProgressStore s = new ProgressStore(new YamlConfiguration());
        UUID u = UUID.randomUUID();
        assertTrue(s.markClaimed(u, "s1", false, 3));
        assertFalse(s.markClaimed(u, "s1", false, 3));
        assertTrue(s.markClaimed(u, "s1", true, 3));
        assertFalse(s.markClaimed(u, "s1", true, 3));
    }

    @Test
    void progresulSeSalveazaPeUuidSiSeIncarcaIdentic() throws IOException {
        File f = File.createTempFile("bpdata", ".yml");
        f.deleteOnExit();
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        ProgressStore s = new ProgressStore(new YamlConfiguration());
        s.setXp(a, "s1", 450);
        s.setPremium(a, "s1", true);
        s.markClaimed(a, "s1", false, 2);
        s.markClaimed(a, "s1", true, 4);
        s.addPurchase(a, "s1", 1700000000000L, 50000, "BUY", "");
        s.setXp(b, "s1", 10);
        s.setXp(a, "s0", 999);
        s.save(f);
        ProgressStore r = ProgressStore.load(f);
        assertEquals(450, r.xp(a, "s1"));
        assertTrue(r.premium(a, "s1"));
        assertFalse(r.premium(b, "s1"));
        assertTrue(r.claimed(a, "s1", false).contains(2));
        assertTrue(r.claimed(a, "s1", true).contains(4));
        assertFalse(r.markClaimed(a, "s1", false, 2));
        assertEquals(1, r.purchases(a, "s1").size());
        assertEquals(2, r.players("s1").size());
        assertEquals(999, r.xp(a, "s0"));
        assertEquals(10, r.xp(b, "s1"));
        Files.deleteIfExists(f.toPath());
    }

    @Test
    void formatulVechiDeRevendicariRamaneCitit() {
        YamlConfiguration y = new YamlConfiguration();
        UUID u = UUID.randomUUID();
        y.set("players." + u + ".s1.claimed", java.util.Arrays.asList(1, 2));
        ProgressStore s = new ProgressStore(y);
        assertTrue(s.claimed(u, "s1", false).contains(2));
        assertFalse(s.markClaimed(u, "s1", false, 2));
    }

    @Test
    void xpNuScadeSubZero() {
        ProgressStore s = new ProgressStore(new YamlConfiguration());
        UUID u = UUID.randomUUID();
        s.setXp(u, "s1", -50);
        assertEquals(0, s.xp(u, "s1"));
    }
}
