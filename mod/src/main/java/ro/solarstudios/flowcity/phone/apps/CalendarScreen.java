package ro.solarstudios.flowcity.phone.apps;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import net.minecraft.client.gui.GuiGraphics;
import ro.solarstudios.flowcity.client.ui.FlowScreen;
import ro.solarstudios.flowcity.client.ui.Theme;
import ro.solarstudios.flowcity.client.ui.Ui;
import ro.solarstudios.flowcity.medical.MedicalClient;

/** Calendar: luna curenta (data reala) si programarile tale medicale active, marcate pe zile. */
final class CalendarScreen extends FlowScreen {
    private static final String[] DAYS = {"L", "Ma", "Mi", "J", "V", "S", "D"};
    private static final DateTimeFormatter HM = DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.systemDefault());
    private YearMonth month = YearMonth.now();
    private LocalDate sel = LocalDate.now();

    CalendarScreen() {
        super("Calendar", 330, 330);
        MedicalClient.act("refresh");
    }

    private Set<LocalDate> eventDays() {
        Set<LocalDate> s = new HashSet<>();
        for (JsonElement e : MedicalClient.appointments()) {
            JsonObject a = e.getAsJsonObject();
            String st = a.get("status").getAsString();
            if (st.equals("pending") || st.equals("confirmed")) s.add(Instant.ofEpochMilli(a.get("slot").getAsLong()).atZone(ZoneId.systemDefault()).toLocalDate());
        }
        return s;
    }

    @Override
    protected void draw(GuiGraphics ms, int mx, int my) {
        header(ms, "CALENDAR", "", mx, my);
        int x = px + 12;
        int y = py + HEAD + 10;
        ghost(ms, "<", x, y, 26, 16, mx, my, () -> month = month.minusMonths(1));
        ghost(ms, ">", px + pw - 38, y, 26, 16, mx, my, () -> month = month.plusMonths(1));
        Ui.textCenter(ms, month.getMonth().getDisplayName(java.time.format.TextStyle.FULL, new Locale("ro")).toUpperCase(Locale.ROOT) + " " + month.getYear(), px + pw / 2, y + 4, Theme.TEXT);
        int cw = (pw - 24) / 7;
        y += 24;
        for (int i = 0; i < 7; i++) Ui.textCenter(ms, DAYS[i], x + i * cw + cw / 2, y, Theme.MUTED);
        y += 14;
        Set<LocalDate> ev = eventDays();
        int first = month.atDay(1).getDayOfWeek().getValue() - 1;
        LocalDate today = LocalDate.now();
        for (int d = 1; d <= month.lengthOfMonth(); d++) {
            final LocalDate date = month.atDay(d);
            int idx = first + d - 1;
            int cx = x + (idx % 7) * cw;
            int cy = y + (idx / 7) * 26;
            boolean isSel = date.equals(sel);
            Ui.round(ms, cx + 2, cy, cw - 4, 22, isSel ? Theme.ACCENT_DIM : (date.equals(today) ? Theme.PANEL_3 : Theme.PANEL_2));
            Ui.textCenter(ms, String.valueOf(d), cx + cw / 2, cy + 4, Theme.TEXT);
            if (ev.contains(date)) Ui.rect(ms, cx + cw / 2 - 2, cy + 15, 4, 4, Theme.BAD);
            hit(cx + 2, cy, cw - 4, 22, () -> sel = date);
        }
        int ly = y + 6 * 26 + 8;
        Ui.text(ms, sel.getDayOfMonth() + "." + sel.getMonthValue() + "." + sel.getYear() + " - evenimente", x, ly, Theme.MUTED);
        int n = 0;
        for (JsonElement e : MedicalClient.appointments()) {
            JsonObject a = e.getAsJsonObject();
            String st = a.get("status").getAsString();
            if (!st.equals("pending") && !st.equals("confirmed")) continue;
            Instant t = Instant.ofEpochMilli(a.get("slot").getAsLong());
            if (!t.atZone(ZoneId.systemDefault()).toLocalDate().equals(sel)) continue;
            Ui.text(ms, HM.format(t) + "  " + a.get("kind").getAsString() + " - " + a.get("center").getAsString(), x, ly + 12 + n * 11, Theme.TEXT);
            n++;
        }
        if (n == 0) Ui.text(ms, "Nimic programat.", x, ly + 12, Theme.FAINT);
    }
}
