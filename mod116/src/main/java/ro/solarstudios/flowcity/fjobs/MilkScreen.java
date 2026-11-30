package ro.solarstudios.flowcity.fjobs;

import com.google.gson.JsonObject;
import java.util.Random;
import net.minecraft.client.Minecraft;
import ro.solarstudios.flowcity.client.ui.FlowScreen;
import ro.solarstudios.flowcity.client.ui.Gfx;
import ro.solarstudios.flowcity.client.ui.Theme;
import ro.solarstudios.flowcity.client.ui.Ui;
import ro.solarstudios.flowcity.compat.GuiGraphics;

/**
 * Interfata de muls a jobului Vacar. Tetinele se aprind pe rand; apesi pe cea aprinsa cat timp inelul se strange. Cand ai strans destule
 * apasari (sau timpul se termina) trimiti rezultatul; serverul valideaza tokenul, timpul minim si distanta fata de vaca.
 */
public final class MilkScreen extends FlowScreen {
    private static final int MILK = 0xFFF4F1E6;
    private final Random rnd = new Random();
    private final String token;
    private final int need;
    private final long totalMs;
    private final long perMs;
    private final long opened = System.currentTimeMillis();
    private int pulls;
    private int misses;
    private int active;
    private long activeAt;
    private int flash = -1;
    private long flashAt;
    private boolean flashOk;
    private boolean finished;
    private long closeAt;
    private String message = "Apasa tetina aprinsa!";

    public MilkScreen(JsonObject d) {
        super("Muls", 380, 250);
        this.token = d.has("token") ? d.get("token").getAsString() : "";
        this.need = d.has("need") ? Math.max(1, d.get("need").getAsInt()) : 8;
        this.totalMs = (d.has("seconds") ? d.get("seconds").getAsLong() : 22L) * 1000L;
        this.perMs = d.has("per") ? Math.max(500L, d.get("per").getAsLong()) : 1700L;
        this.active = rnd.nextInt(4);
        this.activeAt = opened;
    }

    public static void open(JsonObject d) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen == null || mc.screen instanceof MilkScreen) mc.setScreen(new MilkScreen(d));
    }

    private void next() {
        int n;
        do {
            n = rnd.nextInt(4);
        } while (n == active);
        active = n;
        activeAt = System.currentTimeMillis();
    }

    private void finish() {
        if (finished) return;
        finished = true;
        closeAt = System.currentTimeMillis() + 900;
        JsonObject o = new JsonObject();
        o.addProperty("act", "dairy_done");
        o.addProperty("token", token);
        o.addProperty("pulls", pulls);
        FJobsClient.requestOp(o);
        message = pulls >= need ? "Galeata e plina!" : "Timpul a expirat.";
    }

    private void press(int i) {
        if (finished) return;
        long now = System.currentTimeMillis();
        flash = i;
        flashAt = now;
        if (i == active) {
            pulls++;
            flashOk = true;
            message = "Bine!";
            if (pulls >= need) {
                finish();
                return;
            }
            next();
        } else {
            flashOk = false;
            misses++;
            message = "Alta tetina!";
        }
    }

    @Override
    public void onClose() {
        if (!finished) {
            JsonObject o = new JsonObject();
            o.addProperty("act", "dairy_cancel");
            o.addProperty("token", token);
            FJobsClient.requestOp(o);
            finished = true;
        }
        super.onClose();
    }

    @Override
    protected void draw(GuiGraphics ms, int mx, int my) {
        long now = System.currentTimeMillis();
        header(ms, "MULGERE", "", mx, my);
        if (finished && now > closeAt) {
            Minecraft.getInstance().setScreen(null);
            return;
        }
        if (!finished) {
            if (now - opened > totalMs) finish();
            else if (now - activeAt > perMs) {
                misses++;
                message = "Prea lent!";
                next();
            }
        }
        int cx = px + 150;
        int cy = py + 112;
        // vaca (desen simplu): corp, pete, cap, picioare, ugera
        Gfx.rrect(ms, cx - 95, cy - 52, 190, 78, 24, MILK);
        Gfx.disc(ms, cx - 40, cy - 28, 14, 0xFF2B2B2B);
        Gfx.disc(ms, cx + 30, cy - 20, 18, 0xFF2B2B2B);
        Gfx.disc(ms, cx + 62, cy - 42, 9, 0xFF2B2B2B);
        Gfx.rrect(ms, cx - 128, cy - 56, 44, 44, 12, MILK);
        Gfx.disc(ms, cx - 116, cy - 44, 3, 0xFF2B2B2B);
        Gfx.rrect(ms, cx - 138, cy - 34, 22, 16, 6, 0xFFE9A8A8);
        for (int k = 0; k < 4; k++) Gfx.rrect(ms, cx - 80 + k * 46, cy + 22, 14, 36, 5, k % 2 == 0 ? MILK : 0xFFDAD6C6);
        Gfx.rrect(ms, cx - 60, cy + 18, 120, 22, 11, 0xFFEBB0B0);
        // tetine
        long age = now - activeAt;
        for (int i = 0; i < 4; i++) {
            int tx = cx - 45 + i * 30;
            int ty = cy + 52;
            boolean on = !finished && i == active;
            boolean hot = Ui.in(mx, my, tx - 12, ty - 12, 24, 30);
            if (on) {
                float frac = Math.max(0f, 1f - age / (float) perMs);
                Gfx.disc(ms, tx, ty + 4, 16 + 8 * frac, 0x3300E676);
                Gfx.ring(ms, tx, ty + 4, 14 + 9 * frac, 16 + 9 * frac, Theme.OK, Theme.OK);
            }
            Gfx.rrect(ms, tx - 6, ty - 8, 12, 24, 6, on ? 0xFFFFD0D0 : 0xFFEBB0B0);
            if (hot) Gfx.rrect(ms, tx - 7, ty - 9, 14, 26, 7, 0x22FFFFFF);
            if (flash == i && now - flashAt < 220) Gfx.disc(ms, tx, ty + 4, 12, flashOk ? 0x6600E676 : 0x66FF3D00);
            final int idx = i;
            hit(tx - 14, ty - 14, 28, 34, () -> press(idx));
        }
        // galeata (umplere = apasari)
        int bx = px + pw - 120;
        int by = py + 70;
        Gfx.rrect(ms, bx, by, 70, 100, 10, 0xFF3A3F49);
        float f = Math.min(1f, pulls / (float) need);
        int fh = (int) (90 * f);
        Gfx.rrect(ms, bx + 4, by + 6 + (90 - fh), 62, fh, 7, MILK);
        Gfx.rrect(ms, bx - 4, by - 6, 78, 10, 5, 0xFF565C69);
        Ui.textCenter(ms, pulls + " / " + need, bx + 35, by + 108, Theme.TEXT);
        // timp + mesaj
        float left = Math.max(0f, 1f - (now - opened) / (float) totalMs);
        Ui.bar(ms, px + 16, py + ph - 38, pw - 32, 6, left, left > 0.25f ? Theme.ACCENT : Theme.BAD);
        Ui.textCenter(ms, message + (misses > 0 ? "  ·  greseli: " + misses : ""), px + pw / 2, py + ph - 24, finished ? Theme.OK : Theme.MUTED);
    }
}
