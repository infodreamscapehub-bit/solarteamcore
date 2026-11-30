package ro.solarstudios.flowcity.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class TextFitTest {
    private static final TextFit.Measure M = s -> s.length() * 5f;

    @Test
    void clipKeepsShortTextAndNeverExceedsWidth() {
        assertEquals("abc", TextFit.clip("abc", 50f, M));
        String c = TextFit.clip("abcdefghijklmnop", 50f, M);
        assertTrue(M.width(c) <= 50f, c);
        assertTrue(c.endsWith("..."));
        assertEquals("", TextFit.clip("abc", 5f, M));
    }

    @Test
    void wrapNeverProducesLinesWiderThanLimit() {
        List<String> lines = TextFit.wrap("unu doi trei patru cinci supercalifragilisticexpialidocious sase", 60f, M);
        assertTrue(lines.size() > 1);
        for (String l : lines) assertTrue(M.width(l) <= 60f, l);
    }

    @Test
    void wrapKeepsParagraphBreaks() {
        List<String> lines = TextFit.wrap("a\n\nb", 100f, M);
        assertEquals(3, lines.size());
        assertEquals("", lines.get(1));
    }
}
