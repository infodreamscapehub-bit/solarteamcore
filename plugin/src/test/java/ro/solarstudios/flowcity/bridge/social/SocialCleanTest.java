package ro.solarstudios.flowcity.bridge.social;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class SocialCleanTest {
    @Test
    void stripsColorCodesAndControls() {
        assertEquals("salut", SocialModule.clean("§csalut\n", 50));
    }

    @Test
    void truncates() {
        assertEquals("abc", SocialModule.clean("abcdef", 3));
    }

    @Test
    void nullIsEmpty() {
        assertEquals("", SocialModule.clean(null, 10));
    }
}
