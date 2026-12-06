package ro.solarstudios.flowcity.bridge.social;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class SocialCleanTest {
    @Test
    void stripsColorCodesAndControls() {
        assertEquals("salut", SocialRules.clean("§csalut\n", 50));
    }

    @Test
    void truncates() {
        assertEquals("abc", SocialRules.clean("abcdef", 3));
    }

    @Test
    void nullIsEmpty() {
        assertEquals("", SocialRules.clean(null, 10));
    }
}
