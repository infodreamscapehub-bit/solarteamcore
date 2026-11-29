package ro.solarstudios.flowcity.battlepass;

import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import ro.solarstudios.flowcity.client.ui.FTheme;
import ro.solarstudios.flowcity.client.ui.Gfx;
import ro.solarstudios.flowcity.client.ui.HudLayout;
import ro.solarstudios.flowcity.compat.GuiGraphics;

/**
 * Butonul Battle Pass: o stea aurie desenata in cod, pe marginea din stanga (pozitia si marimea se schimba din editorul de HUD,
 * id "battlepass"). Straluceste usor, pulseaza, se roteste discret, arata un punct cand ai recompense de luat si o animatie la nivel nou.
 */
public final class BattlepassHud {
    private BattlepassHud() {}

    public static final float S = 40f;
    static final int GOLD = 0xFFF5B942;
    static final int GOLD_HI = 0xFFFFE08A;
    static final int GOLD_LO = 0xFFC98A1B;

    /** Stea cu 5 colturi rotita cu {@code rot} grade. */
    public static void star(GuiGraphics g, float cx, float cy, float ro, float ri, float rot, int c) {
        float[] p = new float[20];
        for (int i = 0; i < 10; i++) {
            double a = Math.toRadians(-90 + rot + i * 36);
            float r = (i % 2 == 0) ? ro : ri;
            p[i * 2] = cx + (float) Math.cos(a) * r;
            p[i * 2 + 1] = cy + (float) Math.sin(a) * r;
        }
        for (int i = 0; i < 10; i++) {
            int j = (i + 1) % 10;
            Gfx.poly(g, new float[] {cx, cy, p[i * 2], p[i * 2 + 1], p[j * 2], p[j * 2 + 1]}, c);
        }
    }

    /** Desenul stelei in dreptunghiul (x, y, S, S); {@code hover} 0..1. */
    static void draw(GuiGraphics g, float x, float y, float hover, double t) {
        float cx = x + S / 2f;
        float cy = y + S / 2f;
        float pulse = 0.5f + 0.5f * (float) Math.sin(t * 2.0);
        long up = System.currentTimeMillis() - BattlepassClient.levelUpAt;
        float burst = BattlepassClient.levelUpAt > 0 && up < 1800 ? 1f - up / 1800f : 0f;
        // aureola
        Gfx.disc(g, cx, cy, S * 0.52f + 2f * pulse + 5f * burst, FTheme.alpha(GOLD, (int) (26 + 22 * pulse + 80 * burst)));
        Gfx.disc(g, cx, cy, S * 0.42f, 0xCC10131A);
        Gfx.ring(g, cx, cy, S * 0.42f - 1f, S * 0.42f, FTheme.alpha(GOLD, 120), FTheme.alpha(GOLD, 160));
        float rot = (float) Math.sin(t * 0.6) * 7f + burst * 360f * (1f - burst);
        float sc = 1f + 0.05f * pulse + 0.10f * hover + 0.25f * burst;
        float ro = S * 0.30f * sc;
        star(g, cx, cy + 0.8f, ro, ro * 0.46f, rot, FTheme.alpha(0x000000, 90));
        star(g, cx, cy, ro, ro * 0.46f, rot, GOLD_LO);
        star(g, cx, cy, ro * 0.88f, ro * 0.40f, rot, GOLD);
        star(g, cx - 0.6f, cy - 0.8f, ro * 0.48f, ro * 0.22f, rot, FTheme.alpha(GOLD_HI, 200));
        if (BattlepassClient.claimable > 0) {
            float bx = x + S - 7f;
            float by = y + 7f;
            Gfx.disc(g, bx, by, 6.2f + pulse, 0xFF101216);
            Gfx.disc(g, bx, by, 5f + pulse * 0.6f, FTheme.OK);
            String n = BattlepassClient.claimable > 9 ? "9+" : String.valueOf(BattlepassClient.claimable);
            Gfx.text(g, n, bx, by + 2.4f, 6.6f, 0xFFFFFFFF, 1, true, 0f);
        }
    }

    public static final class BpHudEvents {
        @SubscribeEvent
        public void onHud(RenderGameOverlayEvent.Post e) {
            if (e.getType() != RenderGameOverlayEvent.ElementType.ALL) return;
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.options.hideGui || !BattlepassClient.enabled || !BattlepassClient.stateSeen) return;
            if (mc.screen instanceof BattlepassScreen) return;
            int sh = mc.getWindow().getGuiScaledHeight();
            if (BattlepassFx.levelUpActive()) {
                // cinematica Level Up si cand meniul nu e deschis (nivelul vine de la server, clientul doar o deseneaza)
                int sw = mc.getWindow().getGuiScaledWidth();
                BattlepassFx.levelUp(new GuiGraphics(e.getMatrixStack()), sw, sh);
            }
            float x = 6f;
            float y = Math.max(40f, sh / 2f - 60f);
            GuiGraphics g = new GuiGraphics(e.getMatrixStack());
            if (!HudLayout.begin(g, "battlepass", x, y, S, S)) return;
            draw(g, x, y, 0f, System.currentTimeMillis() / 1000.0);
            HudLayout.end(g);
        }
    }
}
