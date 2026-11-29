package ro.solarstudios.flowcity.bridge.gps;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.nio.file.Files;
import java.util.HashSet;
import java.util.Set;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;

/** Catalogul de categorii GPS: se aplica o singura data, fara dubluri si fara sa strice ce a schimbat adminul. */
class GpsCatalogTest {
    private static GpsStore store() throws Exception {
        File dir = Files.createTempDirectory("gpscat").toFile();
        GpsStore st = new GpsStore(dir, Logger.getLogger("test"));
        //noinspection ResultOfMethodCallIgnored
        new File(dir, "gps").mkdirs();
        return st;
    }

    private static GpsStore.Cat cat(String id, String group, String color) {
        GpsStore.Cat c = new GpsStore.Cat();
        c.id = id;
        c.name = id;
        c.group = group;
        c.icon = "pin";
        c.color = color;
        return c;
    }

    @Test
    void idurileSuntUnice() {
        Set<String> ids = new HashSet<>();
        for (String[] c : GpsCatalog.CATS) assertTrue(ids.add(c[0]), "id dublat: " + c[0]);
        assertTrue(GpsCatalog.CATS.length <= GpsStore.MAX_CATS);
    }

    @Test
    void adaugaLipsaSiMutaDoarValorileImpliciteVechi() throws Exception {
        GpsStore st = store();
        st.cats.add(cat("POLITIE", "INSTITUȚII", "#4DA3FF"));   // implicit vechi: primeste culoarea noua
        st.cats.add(cat("BANCA", "BANCI MELE", "#123456"));      // schimbat de admin: ramane neatins
        st.cats.add(cat("ATM", "PUBLICE", "#62D98F"));           // implicit vechi: mutat in SERVICII
        st.ensureCatalog();

        GpsStore.Cat banca = st.cat("BANCA");
        assertEquals("BANCI MELE", banca.group);
        assertEquals("#123456", banca.color);
        assertEquals("SERVICII", st.cat("ATM").group);
        assertFalse("#4DA3FF".equals(st.cat("POLITIE").color));
        assertNotNull(st.cat("FARMACIE"));
        assertFalse(st.cat("ILEGAL").enabled, "Ilegal e ascunsa implicit");
        int n = st.cats.size();

        // a doua pornire: markerul exista, nimic nu se mai adauga
        st.ensureCatalog();
        assertEquals(n, st.cats.size());
    }

    @Test
    void iconiteColorateAdaugaDoarCeLipseste() throws Exception {
        GpsStore st = store();
        st.cats.add(cat("AMBULANTA", "GRUPUL MEU", "#123456"));   // exista deja: ramane neatinsa
        st.ensureCatalogV3();
        assertEquals("GRUPUL MEU", st.cat("AMBULANTA").group);
        assertEquals("#123456", st.cat("AMBULANTA").color);
        assertNotNull(st.cat("VETERINAR"));
        assertFalse(st.cat("JAF").enabled, "Jaf e ascuns implicit");
        int n = st.cats.size();
        st.ensureCatalogV3();
        assertEquals(n, st.cats.size());
    }
}
