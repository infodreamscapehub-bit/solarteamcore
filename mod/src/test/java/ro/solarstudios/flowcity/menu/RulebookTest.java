package ro.solarstudios.flowcity.menu;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class RulebookTest {
    private static final String JSON = "{\"version\":\"2.1\",\"updated\":\"2026-11-30\",\"categories\":["
        + "{\"id\":\"rp\",\"title\":\"Roleplay\",\"articles\":[{\"id\":\"2.1\",\"title\":\"FearRP\",\"text\":\"Cand ai o arma in fata te temi.\"},"
        + "{\"title\":\"Metagaming\",\"text\":\"Nu folosi informatii din afara jocului.\"}]},"
        + "{\"title\":\"Economie\",\"articles\":[{\"text\":\"Abuzul de buguri este interzis.\"}]},"
        + "{\"title\":\"Gol\",\"articles\":[]}]}";

    @Test
    void parsesStructure() {
        Rulebook rb = Rulebook.parse(JSON);
        assertNotNull(rb);
        assertEquals("2.1", rb.version);
        assertEquals("2026-11-30", rb.updated);
        assertEquals(2, rb.categories.size()); // categoria goala se ignora
        assertEquals(3, rb.articleCount());
        assertEquals("rp.2", rb.categories.get(0).articles.get(1).id);
        assertEquals("2.1", rb.categories.get(1).articles.get(0).id);
    }

    @Test
    void invalidJsonIsNull() {
        assertNull(Rulebook.parse("nu e json"));
        assertNull(Rulebook.parse("{}"));
        assertNull(Rulebook.parse("{\"categories\":[]}"));
    }

    @Test
    void searchIgnoresCaseAndDiacritics() {
        Rulebook rb = Rulebook.parse(JSON);
        assertEquals(3, rb.search("").size());
        assertEquals(1, rb.search("INFORMAȚII").size());
        assertEquals(1, rb.search("informatii afara").size());
        assertEquals(1, rb.search("economie buguri").size());
        assertEquals(0, rb.search("zzz").size());
    }

    @Test
    void legacyLinesRoundTrip() {
        List<String> lines = Arrays.asList("# 1. Respect", "Fii politicos.", "Fara insulte.", "# 2. RP", "Ramai in rol.");
        Rulebook rb = Rulebook.fromLines(lines, "1.0", "");
        assertEquals(2, rb.categories.size());
        assertEquals("2.1", rb.categories.get(1).articles.get(0).id);
        assertEquals(lines, rb.toLines());
    }

    @Test
    void toLinesIncludesTitles() {
        Rulebook rb = Rulebook.parse(JSON);
        List<String> l = rb.toLines();
        assertEquals("# Roleplay", l.get(0));
        assertTrue(l.get(1).startsWith("FearRP: "));
    }
}
