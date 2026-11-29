package ro.solarstudios.flowcity.announce;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Util;
import ro.solarstudios.flowcity.client.ui.FScreen;
import ro.solarstudios.flowcity.client.ui.FTheme;
import ro.solarstudios.flowcity.client.ui.FUi;
import ro.solarstudios.flowcity.compat.GuiGraphics;

/**
 * Confirmare inainte de a deschide un link din anunt: arata domeniul si adresa completa; "Deschide" foloseste browserul sistemului,
 * "Copiaza" pune adresa in clipboard (pentru cazul in care browserul nu se poate deschide). Nu se deschide nimic fara click.
 */
final class AnnounceLinkScreen extends FScreen {
    private final String url;
    private final String who;
    private boolean copied;

    AnnounceLinkScreen(String url, String who) {
        super("Deschide link", 400, 168);
        this.url = url;
        this.who = who;
    }

    @Override
    protected void paint(GuiGraphics g, int mx, int my) {
        shell(g);
        FTheme.accent = AnnounceHud.ORANGE;
        top(g, "DESCHIDE LINKUL", "Se deschide în browserul tău", mx, my);
        float x = px + 20;
        float w = pw - 40;
        t(g, "Din anunțul de la", x, py + 72, 6.2f, FTheme.FAINT);
        tx(g, clip(who, w, 9f, true), x, py + 84, 9f, FTheme.TEXT);
        card(g, x, py + 92, w, 28);
        tx(g, AnnounceStyle.domain(url), x + 10, py + 104, 8.5f, AnnounceHud.ORANGE);
        t(g, clip(url, w - 20, 6.0f, false), x + 10, py + 114, 6.0f, FTheme.MUTED);
        float bw = (w - 12) / 3f;
        btn(g, "al-open", "Deschide", null, x, py + ph - 38, bw, 22, FUi.PRIMARY, true, mx, my, () -> {
            if (AnnounceClient.safeUrl(url)) Util.getPlatform().openUri(url);
            onClose();
        });
        btn(g, "al-copy", copied ? "Copiat" : "Copiază linkul", null, x + bw + 6, py + ph - 38, bw, 22, FUi.GHOST, true, mx, my, () -> {
            Minecraft.getInstance().keyboardHandler.setClipboard(url);
            copied = true;
        });
        btn(g, "al-no", "Anulează", null, x + 2 * (bw + 6), py + ph - 38, bw, 22, FUi.GHOST, true, mx, my, this::onClose);
    }
}
