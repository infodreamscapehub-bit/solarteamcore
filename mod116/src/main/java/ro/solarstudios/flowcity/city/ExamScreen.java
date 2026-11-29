package ro.solarstudios.flowcity.city;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import ro.solarstudios.flowcity.client.ui.FScreen;
import ro.solarstudios.flowcity.client.ui.FTheme;
import ro.solarstudios.flowcity.client.ui.FUi;
import ro.solarstudios.flowcity.client.ui.Gfx;
import ro.solarstudios.flowcity.compat.GuiGraphics;

/** Testul teoretic. Intrebarile vin amestecate de la server; raspunsurile corecte nu ajung niciodata aici. Corectura e pe server. */
public final class ExamScreen extends FScreen {
    private static final int W = 520;
    private static final int H = 340;

    private final String appId;
    private final String name;
    private final int seconds;
    private final int passPct;
    private final List<String> qs = new ArrayList<>();
    private final List<List<String>> opts = new ArrayList<>();
    private final int[] answers;
    private final long startedAt = System.currentTimeMillis();
    private int cur;
    private boolean sent;

    ExamScreen() {
        super("Test teoretic", W, H);
        JsonObject d = CityState.exam;
        appId = CityState.str(d, "app");
        name = CityState.str(d, "name");
        seconds = (int) CityState.num(d, "seconds");
        passPct = (int) CityState.num(d, "passPct");
        JsonArray arr = d.getAsJsonArray("questions");
        for (int i = 0; i < arr.size(); i++) {
            JsonObject q = arr.get(i).getAsJsonObject();
            qs.add(CityState.str(q, "q"));
            List<String> o = new ArrayList<>();
            for (int k = 0; k < q.getAsJsonArray("options").size(); k++) o.add(q.getAsJsonArray("options").get(k).getAsString());
            opts.add(o);
        }
        answers = new int[qs.size()];
        Arrays.fill(answers, -1);
    }

    private int left() {
        return (int) Math.max(0, seconds - (System.currentTimeMillis() - startedAt) / 1000);
    }

    @Override
    public void tick() {
        super.tick();
        if (!sent && left() <= 0) submit();
    }

    private void submit() {
        if (sent) return;
        sent = true;
        CityClient.submitExam(appId, answers);
    }

    @Override
    protected void paint(GuiGraphics g, int mx, int my) {
        shell(g);
        top(g, "Test teoretic", name, mx, my);
        if (CityState.examResult != null) {
            result(g, mx, my);
            return;
        }
        int l = left();
        String clock = String.format("%d:%02d", l / 60, l % 60);
        tr(g, clock, W - 48, 36, 11f, l < 30 ? FTheme.DANGER : FTheme.TEXT);
        FUi.progress(g, "ÎNTREBAREA " + (cur + 1) + " / " + qs.size(), answered() + " răspunsuri", 18, 66, W - 36, (cur + 1) / (float) qs.size(), FTheme.accent);
        float y = 98;
        for (String ln : CityUi.wrap(qs.get(cur), W - 60, 9.4f, 3)) {
            tx(g, ln, 24, y + 8, 9.4f, FTheme.TEXT);
            y += 14;
        }
        y += 8;
        List<String> o = opts.get(cur);
        for (int i = 0; i < o.size(); i++) {
            final int idx = i;
            boolean on = answers[cur] == i;
            float oy = y + i * 40;
            FTheme.panel(g, 18, oy, W - 36, 34, 8f, on ? FTheme.PANEL_HI : FTheme.BG2, on ? FTheme.accent : FTheme.LINE);
            Gfx.disc(g, 36, oy + 17, 8, on ? FTheme.accent : FTheme.PANEL);
            tc(g, String.valueOf((char) ('A' + i)), 36, oy + 20, 7.4f, 0xFFFFFFFF);
            t(g, clip(o.get(i), W - 100, 8.2f, true), 54, oy + 20.4f, 8.2f, FTheme.TEXT);
            hit(18, (int) oy, W - 36, 34, () -> answers[cur] = idx);
        }
        btn(g, "ex-prev", "ÎNAPOI", null, 18, H - 38, 90, 22, FUi.SOFT, cur > 0, mx, my, () -> cur--);
        if (cur < qs.size() - 1) btn(g, "ex-next", "URMĂTOAREA", null, W - 18 - 120, H - 38, 120, 22, FUi.PRIMARY, true, mx, my, () -> cur++);
        else btn(g, "ex-send", "TRIMITE TESTUL", null, W - 18 - 140, H - 38, 140, 22, FUi.PRIMARY, !sent, mx, my, this::submit);
        if (answered() < qs.size()) tc(g, "Răspunsurile lipsă contează greșit.", W / 2f, H - 22, 6.4f, FTheme.FAINT);
    }

    private int answered() {
        int n = 0;
        for (int a : answers) if (a >= 0) n++;
        return n;
    }

    private void result(GuiGraphics g, int mx, int my) {
        JsonObject r = CityState.examResult;
        boolean pass = CityState.bool(r, "passed");
        int pct = (int) CityState.num(r, "pct");
        int c = pass ? FTheme.OK : FTheme.DANGER;
        Gfx.disc(g, W / 2f, 120, 40, FTheme.alpha(c, 50));
        tc(g, pct + "%", W / 2f, 128, 24f, c);
        tc(g, pass ? "TEST PROMOVAT" : "TEST NEPROMOVAT", W / 2f, 186, 13f, FTheme.TEXT);
        String sub = CityState.bool(r, "late") ? "Timpul a expirat." : "Prag de promovare: " + passPct + "%.";
        tc(g, sub, W / 2f, 204, 7.6f, FTheme.MUTED);
        if (!pass) tc(g, "Poți susține testul din nou din CERERILE MELE.", W / 2f, 220, 7.2f, FTheme.MUTED);
        btn(g, "ex-back", "ÎNAPOI LA SERVICII", null, W / 2f - 80, 250, 160, 24, FUi.PRIMARY, true, mx, my, CityClient::openTerminal);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return CityState.examResult != null;
    }
}
