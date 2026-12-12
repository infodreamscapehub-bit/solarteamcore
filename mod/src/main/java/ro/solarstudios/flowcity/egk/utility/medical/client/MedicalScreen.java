package ro.solarstudios.flowcity.egk.utility.medical.client;

import com.google.gson.Gson;
import java.lang.invoke.LambdaMetafactory;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import ro.solarstudios.flowcity.maps.client.ClientAccess;
import ro.solarstudios.flowcity.egk.phone.client.app.pets.PetsMapRenderer;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalPackets;
import ro.solarstudios.flowcity.egk.utility.medical.MedicalRoster;
import ro.solarstudios.flowcity.egk.utility.medical.client.MedicalChildScreen;
import ro.solarstudios.flowcity.egk.utility.medical.client.MedicalLayout;
import ro.solarstudios.flowcity.egk.utility.medical.client.MedicalUi;
import ro.solarstudios.flowcity.egk.utility.network.ModNetwork;

public final class MedicalScreen
extends Screen {
    private static final Gson JSON = new Gson();
    private MedicalPackets.View view;
    private String lastJson;
    private MedicalLayout layout;
    private final List<Consumer<GuiGraphics>> paint = new ArrayList<Consumer<GuiGraphics>>();
    private final Map<String, EditBox> fields = new LinkedHashMap<String, EditBox>();
    private final Set<String> placed = new HashSet<String>();
    private final Map<MedicalUi.Control, Component> tips = new LinkedHashMap<MedicalUi.Control, Component>();
    private MedicalLayout.Rect infoArea;
    private MedicalLayout.Rect actionArea;
    private int listScroll;
    private int infoScroll;
    private int actionScroll;
    private int visibleRows;
    private int visibleLines;
    private int visibleActions;
    private int ticks;
    private boolean incidentTools;
    private String picker;
    private int pickerScroll;
    boolean suspended;

    private MedicalScreen(MedicalPackets.View view, String json) {
        super((Component)Component.literal((String)"MDT Medical"));
        this.view = view;
        this.lastJson = json;
    }

    public static void receive(MedicalPackets.State packet) {
        MedicalScreen screen;
        Minecraft mc = Minecraft.getInstance();
        if (packet.view().isEmpty()) {
            if (mc.screen instanceof MedicalScreen) {
                mc.setScreen(null);
            } else {
                Screen screen2 = mc.screen;
                if (screen2 instanceof MedicalChildScreen) {
                    MedicalChildScreen child = (MedicalChildScreen)screen2;
                    child.parent = null;
                }
            }
            return;
        }
        if (packet.open()) {
            mc.setScreen((Screen)new MedicalScreen((MedicalPackets.View)JSON.fromJson(packet.view(), MedicalPackets.View.class), packet.view()));
            return;
        }
        Screen screen3 = mc.screen;
        if (screen3 instanceof MedicalScreen) {
            MedicalScreen tablet;
            v0 = tablet = (MedicalScreen)screen3;
        } else {
            screen3 = mc.screen;
            if (screen3 instanceof MedicalChildScreen) {
                MedicalChildScreen child = (MedicalChildScreen)screen3;
                v0 = child.parent;
            } else {
                v0 = screen = null;
            }
        }
        if (screen != null && !packet.view().equals(screen.lastJson)) {
            screen.update((MedicalPackets.View)JSON.fromJson(packet.view(), MedicalPackets.View.class));
            screen.lastJson = packet.view();
        }
    }

    private void update(MedicalPackets.View next) {
        boolean changed;
        changed = next.page != this.view.page;
        if (changed || !next.selected.equals(this.view.selected)) {
            this.fields.keySet().removeIf(key -> changed || !key.equals("query"));
            this.actionScroll = 0;
            this.infoScroll = 0;
            this.picker = null;
            this.incidentTools = false;
        }
        if (changed || !Objects.equals(next.dispatchFilter, this.view.dispatchFilter) || !next.rows.equals(this.view.rows)) {
            this.listScroll = 0;
        }
        if (!Objects.equals(next.rankForm, this.view.rankForm) && next.rankForm != null && this.view.rankForm != null) {
            if (!next.rankForm.name().equals(this.view.rankForm.name())) {
                this.fields.remove("rankName");
            }
            if (next.rankForm.level() != this.view.rankForm.level()) {
                this.fields.remove("level");
            }
            if (next.rankForm.rate() != this.view.rankForm.rate()) {
                this.fields.remove("rate");
            }
            if (next.rankForm.hours() != this.view.rankForm.hours()) {
                this.fields.remove("hours");
            }
            if (next.rankForm.bonus() != this.view.rankForm.bonus()) {
                this.fields.remove("bonus");
            }
        }
        if (this.view.incident != null && next.incident != null) {
            this.syncField("priority", this.view.incident.priority(), next.incident.priority());
            this.syncField("description", this.view.incident.description(), next.incident.description());
        }
        if (!Objects.equals(next.thresholds, this.view.thresholds)) {
            this.fields.remove("hit");
            this.fields.remove("surplus");
        }
        this.view = next;
        if (!this.suspended) {
            this.rebuildWidgets();
        }
    }

    private void syncField(String key, String previous, String current) {
        EditBox field = this.fields.get(key);
        if (field != null && !previous.equals(current) && field.getValue().equals(previous)) {
            field.setValue(current);
        }
    }

    void refresh() {
        this.request("refresh", "");
    }

    private void request(String action, String value) {
        ModNetwork.sendToServer(new MedicalPackets.Request(this.view.token, action, value));
    }

    private boolean has(String key) {
        return this.view.buttons.stream().anyMatch(b -> b.key().equals(key));
    }

    private String value(String key) {
        EditBox field = this.fields.get(key);
        return field == null ? "" : field.getValue();
    }

    private void act(MedicalPackets.Choice choice, String value) {
        this.request(choice.key(), value);
    }

    protected void rebuildWidgets() {
        GuiEventListener focus = this.getFocused();
        super.rebuildWidgets();
        if (focus instanceof EditBox) {
            EditBox field = (EditBox)focus;
            if (this.children().contains(field)) {
                this.setFocused(field);
            }
        }
    }

    protected void init() {
        this.paint.clear();
        this.tips.clear();
        this.placed.clear();
        this.actionArea = null;
        this.infoArea = null;
        Section section = Section.valueOf(this.view.page.name());
        boolean directory = !this.view.rows.isEmpty() || this.view.page == MedicalPackets.Page.DISPATCH || this.view.page == MedicalPackets.Page.CREWS || this.has("search") || this.has("findTarget");
        this.layout = MedicalLayout.fit(this.width, this.height, this.view.page, directory);
        this.chrome(section);
        if (this.picker != null) {
            this.buildPicker();
            return;
        }
        int navY = 50;
        for (MedicalPackets.Choice tab : this.view.tabs) {
            Section dest = Section.valueOf(tab.key().substring(4));
            boolean selected = section == dest || dest == Section.STAFF && !this.view.subpages.isEmpty();
            this.control(5, navY, 102, 21, tab.label().toUpperCase(Locale.ROOT), selected ? MedicalUi.Style.ACTIVE_NAV : MedicalUi.Style.NAV, dest.icon, () -> this.act(tab, ""));
            navY += 24;
        }
        this.control(5, 336, 102, 18, "INCHIDE MDT", MedicalUi.Style.NAV, null, () -> ((MedicalScreen)this).onClose());
        if (directory) {
            this.directory();
        }
        MedicalLayout.Rect r = this.layout.detail();
        this.box(r.x(), r.y(), r.width(), r.height(), -15720657, -13415841);
        int x = r.x() + 7;
        int y = r.y() + 7;
        int w = r.width() - 14;
        if (this.view.page == MedicalPackets.Page.RANKS && this.view.rankForm != null) {
            this.ranks(x, y, w);
        } else if (this.view.page == MedicalPackets.Page.CONTROL) {
            this.medicalControl(x, y, w);
        } else if (this.view.page == MedicalPackets.Page.FLEET && this.view.rows.isEmpty()) {
            this.emptyFleet(x, y, w);
        } else {
            this.general(x, y, w);
        }
        this.feedback();
    }

    private void chrome(Section section) {
        this.box(0, 0, 112, 360, -16183528, -14405055);
        this.box(113, 0, 527, 42, -15786966, -13415841);
        this.box(8, 8, 20, 20, -14342860, -11116432);
        this.box(11, 11, 14, 14, -9290615, -6593362);
        this.paint.add(g -> {
            g.fill(17, 13, 19, 23, -1650957);
            g.fill(13, 17, 23, 19, -1650957);
        });
        this.label("EGK MEDICAL", 33, 9, 78, 0.88f, -9914123, true);
        this.label("MDT TERMINAL", 33, 21, 78, 0.63f, -6244406, false);
        if (section != Section.DISPATCH) {
            this.art(section == Section.FLEET ? MedicalUi.AMBULANCE : (section == Section.HOSPITALS ? MedicalUi.HOSPITAL : section.icon), 122, 10, 23);
        }
        int titleX = 112 + (section == Section.DISPATCH ? 13 : 40);
        this.label(section.title, titleX, 7, 218, 1.22f, -1379334, true);
        this.label(section.subtitle, titleX, 24, 230, 0.72f, -6244406, false);
        if (this.view.page == MedicalPackets.Page.DISPATCH) {
            int end = 632;
            if (this.has("filter/closed")) {
                this.badge(end - 79, this.view.closed, this.view.closed == 1 ? "Inchis" : "Inchise", -6244406);
                end -= 83;
            }
            this.badge(end - 79, this.view.waiting, "In asteptare", -736170);
            if (this.has("filter/assigned") && (this.view.assigned > 0 || this.view.dispatchFilter.equals("assigned"))) {
                if (this.picker == null) {
                    this.action("filter/assigned", end - 162, 10, 79, 22, this.view.assigned + "  Preluate", this.view.dispatchFilter.equals("assigned") ? MedicalUi.Style.BLUE : MedicalUi.Style.ACTION, () -> "");
                }
            } else {
                this.placed.add("filter/assigned");
            }
        } else if (this.view.page == MedicalPackets.Page.FLEET) {
            this.badge(543, this.view.fleetSize, "vehicule", -14098740);
        } else if (this.view.page == MedicalPackets.Page.SHIFT && (this.has("on") || this.has("off"))) {
            boolean active = this.has("off");
            this.box(558, 12, 74, 18, -15456455, -13415841);
            this.label(active ? "In tura" : "In afara turei", 565, 18, 65, 0.76f, active ? -11478144 : -736170, false);
        }
    }

    private void badge(int x, int count, String title, int color) {
        this.box(x, 10, 79, 22, color == -736170 ? -13424358 : -15456455, color == -736170 ? -5342947 : -13415841);
        String n = String.valueOf(count);
        this.label(n, x + 5, 15, 28, 1.05f, color, true);
        int tx = x + 10 + this.font.width((FormattedText)Component.literal((String)n).withStyle(ChatFormatting.BOLD));
        this.label(title, tx, 17, x + 76 - tx, 0.68f, -1379334, false);
    }

    private void directory() {
        boolean table;
        MedicalLayout.Rect r = this.layout.directory();
        int x = r.x() + 5;
        int y = r.y() + 6;
        int w = r.width() - 10;
        this.box(r.x(), r.y(), r.width(), r.height(), -15720657, -13415841);
        String title = switch (this.view.page) {
            case MedicalPackets.Page.DISPATCH -> "Apeluri 112";
            case MedicalPackets.Page.CREWS -> "Echipaje";
            case MedicalPackets.Page.STAFF, MedicalPackets.Page.PAY, MedicalPackets.Page.WEEK -> "Personal medical";
            case MedicalPackets.Page.RANKS -> "Grade";
            case MedicalPackets.Page.CONTROL -> "Jucatori";
            case MedicalPackets.Page.HOSPITALS -> "Puncte medicale";
            case MedicalPackets.Page.FLEET -> "Ambulante";
            default -> "Selectie";
        };
        this.label(title, x + 3, y + 2, w - 42, 0.96f, -1379334, true);
        y += 19;
        if (this.has("search") || this.has("crewFind") || this.has("findTarget")) {
            String key = this.has("search") ? "search" : (this.has("crewFind") ? "crewFind" : "findTarget");
            int bw = w > 160 ? 41 : 32;
            int hireWidth = this.has("hire") ? 66 : 0;
            this.field("query", x, y, w - bw - hireWidth - 3, "", this.view.page == MedicalPackets.Page.CREWS ? "Nume sef echipaj" : "Nume jucator", 96);
            this.action(key, x + w - bw - hireWidth, y, bw, 18, "Cauta", MedicalUi.Style.ACTION, () -> this.value("query"));
            if (hireWidth > 0) {
                this.action("hire", x + w - hireWidth + 3, y, hireWidth - 3, 18, "Recruteaza", MedicalUi.Style.PRIMARY, () -> this.value("query"));
            }
            y += 22;
        }
        if (this.view.page == MedicalPackets.Page.DISPATCH) {
            int bx = x;
            for (MedicalPackets.Choice b : this.view.buttons) {
                if (!b.key().startsWith("filter/") || b.key().equals("filter/assigned")) continue;
                int bw = b.key().endsWith("open") ? 59 : 43;
                this.action(b.key(), bx, y, bw, 17, b.label(), b.key().equals("filter/" + this.view.dispatchFilter) ? MedicalUi.Style.BLUE : MedicalUi.Style.ACTION, () -> "");
                bx += bw + 2;
            }
            y += 21;
        }
        table = r.width() > 220;
        if (table) {
            this.box(x, y, w, 15, -15456455, -13415841);
            this.label(this.view.page == MedicalPackets.Page.CREWS ? "Vehicul" : "Jucator", x + 5, y + 4, w / 3, 0.7f, -6244406, false);
            this.label(this.view.page == MedicalPackets.Page.CREWS ? "Sef echipaj" : "Grad", x + w * 39 / 100, y + 4, w / 3, 0.7f, -6244406, false);
            this.label("Stare", x + w * 73 / 100, y + 4, w / 4, 0.7f, -6244406, false);
            y += 17;
        }
        int step = this.view.page == MedicalPackets.Page.DISPATCH ? 23 : (table ? 26 : 24);
        this.visibleRows = Math.max(1, (r.bottom() - y - 4) / step);
        this.listScroll = MedicalLayout.clampScroll(this.listScroll, this.view.rows.size(), this.visibleRows);
        this.arrows(r.right() - 37, r.y() + 4, this.listScroll, this.view.rows.size(), this.visibleRows, n -> {
            this.listScroll = n;
        });
        for (int i = 0; i < this.visibleRows && this.listScroll + i < this.view.rows.size(); ++i) {
            boolean clipped;
            MedicalPackets.Choice choice = this.view.rows.get(this.listScroll + i);
            MedicalPackets.DirectoryCard card = this.view.cards.get(choice.key());
            if (card == null && choice.key().startsWith("target/")) {
                card = new MedicalPackets.DirectoryCard(UUID.fromString(choice.key().substring(7)), choice.label(), "", "");
            }
            ResourceLocation image = null;
            if (choice.key().startsWith("hospital/")) {
                image = MedicalUi.HOSPITAL;
            } else if (choice.key().startsWith("vehicle/") || choice.key().startsWith("crew/")) {
                image = MedicalUi.AMBULANCE;
            } else if (choice.key().startsWith("rank/")) {
                image = Section.STAFF.icon;
            }
            MedicalUi.Control row = new MedicalUi.Control(x, y + i * step, w, step - 2, choice.label(), this.view.page == MedicalPackets.Page.DISPATCH && card != null ? (choice.key().equals(this.view.selected) ? MedicalUi.Style.ACTIVE_CASE : MedicalUi.Style.CASE) : (choice.key().equals(this.view.selected) ? MedicalUi.Style.SELECTED : MedicalUi.Style.ROW), image, card, table, () -> this.act(choice, ""));
            this.addRenderableWidget(row);
            clipped = card == null ? (float)this.font.width(choice.label()) * 0.8f > (float)(w - (image == null ? 10 : 30)) : (table ? (float)this.font.width(card.name()) * 0.85f > (float)w * 0.39f - 32.0f || (float)this.font.width(card.detail()) * 0.74f > (float)w * 0.34f - 4.0f || (float)this.font.width(card.status()) * 0.7f > (float)w * 0.27f - 5.0f : ((float)this.font.width(card.detail()) * 0.64f > (float)((w - 30) / 2)));
            if (!clipped) continue;
            this.tips.put(row, (Component)Component.literal((String)(card == null ? choice.label() : String.join((CharSequence)"  ", card.name(), card.detail(), card.status()).strip())));
        }
        if (this.view.rows.isEmpty()) {
            this.label("Niciun rezultat", x + 5, y + 10, w - 10, 0.8f, -6244406, false);
        }
    }

    private void general(int x, int y, int w) {
        boolean queryAction;
        MedicalPackets.DirectoryCard selected = this.view.cards.get(this.view.selected);
        if (this.view.incident != null) {
            this.dispatch(x, y, w);
            return;
        }
        if (this.view.page == MedicalPackets.Page.HOSPITALS && this.view.hospital != null) {
            this.art(MedicalUi.HOSPITAL, x, y, 24);
            this.label("Punct medical", x + 30, y + 3, w - 125, 1.1f, -1379334, true);
            MedicalPackets.MapPoint h = this.view.hospital;
            this.label("X " + h.x() + "   Y " + h.y() + "   Z " + h.z(), x + 30, y + 16, w - 125, 0.8f, -6244406, false);
            this.action("hospitalGps/" + this.view.selected.substring("hospital/".length()), x + w - 77, y + 3, 77, 18, "Seteaza GPS", MedicalUi.Style.PRIMARY, () -> "");
            y += 33;
            if ("minecraft:overworld".equals(h.dimension()) && (double)h.x() >= -1024.0 && (double)h.x() < 1024.0 && (double)h.z() >= -1024.0 && (double)h.z() < 1024.0) {
                int mapY = y;
                int mapH = 96;
                ClientAccess.initMapTexture();
                this.paint.add(g -> {
                    PetsMapRenderer.renderCityMapCrop(g, x, mapY, w, mapH, h.x(), h.z(), 160.0);
                    MedicalUi.icon(g, Section.HOSPITALS.icon, x + w / 2 - 7, mapY + mapH / 2 - 13, 14);
                });
                y += mapH + 6;
            }
        } else if (selected != null || this.view.page == MedicalPackets.Page.SHIFT || !this.view.subpages.isEmpty()) {
            UUID id;
            UUID uUID = id = selected == null ? null : selected.portrait();
            if (id == null && this.view.page == MedicalPackets.Page.SHIFT && this.minecraft.player != null) {
                id = this.minecraft.player.getUUID();
            }
            if (id == null && this.view.selected.startsWith("person/")) {
                id = UUID.fromString(this.view.selected.substring(7));
            }
            UUID portraitId = id;
            this.box(x, y, 36, 36, -15456455, -13415841);
            int portraitY = y + 1;
            if (id != null) {
                this.paint.add(g -> MedicalUi.portrait(g, portraitId, x + 1, portraitY, 34));
            } else {
                this.art(Section.valueOf((String)this.view.page.name()).icon, x + 6, y + 6, 24);
            }
            int reserve = this.has("join") && selected != null ? 68 : 0;
            this.label(this.view.title, x + 43, y + 3, w - 43 - reserve, 1.05f, -1379334, true);
            String detail = this.view.page == MedicalPackets.Page.CREWS ? "Sef echipaj" : (this.view.lines.isEmpty() ? "" : this.view.lines.get(0));
            this.label(detail, x + 43, y + 16, w - 43 - reserve, 0.8f, -6244406, false);
            String status = selected != null ? selected.status() : (this.view.lines.size() > 1 && this.view.page == MedicalPackets.Page.SHIFT ? this.view.lines.get(1) : "");
            this.label(status, x + 43, y + 27, w - 43, 0.72f, MedicalUi.statusColor(status), false);
            if (this.view.page == MedicalPackets.Page.CREWS && selected != null) {
                if (this.minecraft.player != null && !this.minecraft.player.getUUID().equals(id) && this.view.crewMembers.size() == 1) {
                    this.action("join", x + w - 67, y + 4, 67, 18, "Alatura-te", MedicalUi.Style.PRIMARY, selected::name);
                }
                this.placed.add("join");
            }
            y += 43;
        } else {
            String title = this.view.title.isBlank() ? Section.valueOf((String)this.view.page.name()).title : this.view.title;
            this.label(title, x, y + 2, w, 1.07f, -1379334, true);
            y += 22;
        }
        if (!this.view.subpages.isEmpty()) {
            int bw = w / this.view.subpages.size();
            int index = 0;
            for (MedicalPackets.Choice tab : this.view.subpages) {
                this.control(x + index++ * bw, y, bw - 2, 18, tab.label(), tab.key().equals("tab/" + String.valueOf(this.view.page)) ? MedicalUi.Style.SELECTED : MedicalUi.Style.ACTION, null, () -> this.act(tab, ""));
            }
            y += 24;
        }
        if (this.view.page == MedicalPackets.Page.STAFF && this.view.buttons.stream().anyMatch(b -> MedicalScreen.isAssignableRank(b.key()))) {
            this.label("Schimba gradul", x, y, w, 0.72f, -6244406, false);
            String rank = this.view.lines.isEmpty() ? "Selecteaza grad" : this.view.lines.get(0);
            this.control(x, y += 11, w - 70, 18, rank + "  v", MedicalUi.Style.ACTION, null, () -> this.openPicker("grade"));
            this.view.buttons.stream().filter(b -> MedicalScreen.isAssignableRank(b.key())).forEach(b -> this.placed.add(b.key()));
            this.action("assign/0", x + w - 67, y, 67, 18, "Concediaza", MedicalUi.Style.DANGER, () -> "");
            y += 24;
        }
        if (this.view.page == MedicalPackets.Page.CREWS && !this.view.crewMembers.isEmpty()) {
            this.label("Membri echipaj (" + this.view.crewMembers.size() + "/2)", x, y + 2, w, 0.83f, -1379334, true);
            y += 17;
            for (MedicalPackets.DirectoryCard member : this.view.crewMembers) {
                int top = y;
                this.box(x, y, w, 23, -15456455, -13415841);
                this.paint.add(g -> MedicalUi.portrait(g, member.portrait(), x + 4, top + 3, 17));
                this.label(member.name(), x + 26, y + 7, w / 2 - 24, 0.82f, -1379334, true);
                this.label(member.detail(), x + w / 2, y + 7, w / 2 - 3, 0.78f, -6244406, false);
                y += 25;
            }
        }
        int bottom = this.bodyBottom();
        queryAction = this.has("search") || this.has("crewFind");
        if (!this.view.hint.isBlank() && !queryAction) {
            this.field("input", x, bottom - 19, w, "", this.view.hint, 96);
            bottom -= 24;
        }
        String inputKey = queryAction ? "query" : "input";
        bottom = this.actions(x, w, bottom, () -> this.value(inputKey));
        List<String> lines = this.view.lines;
        if (this.view.page == MedicalPackets.Page.CREWS && !this.view.crewMembers.isEmpty()) {
            return;
        }
        if (this.view.page == MedicalPackets.Page.STAFF && !this.view.lines.isEmpty() && !this.view.selected.isBlank()) {
            lines = this.view.lines.subList(Math.min(2, this.view.lines.size()), this.view.lines.size());
        } else if (this.view.page == MedicalPackets.Page.SHIFT && this.view.lines.size() >= 2) {
            lines = this.view.lines.subList(2, this.view.lines.size());
        }
        if (lines.isEmpty() && (this.view.page == MedicalPackets.Page.DISPATCH || this.view.page == MedicalPackets.Page.CREWS)) {
            lines = List.of(this.view.page == MedicalPackets.Page.DISPATCH ? "Selecteaza un apel din dispecerat." : "Selecteaza un echipaj.");
        }
        String heading = switch (this.view.page) {
            case MedicalPackets.Page.STAFF -> "Istoric grad";
            case MedicalPackets.Page.WEEK -> "Pontaj pe zile";
            case MedicalPackets.Page.PAY -> "Situatie si istoric plati";
            case MedicalPackets.Page.SHIFT -> "Situatia turei";
            case MedicalPackets.Page.HOSPITALS -> "Punct de predare";
            case MedicalPackets.Page.DISPATCH -> "";
            default -> "Detalii";
        };
        this.info(x, y, w, bottom, heading, lines);
    }

    private void dispatch(int x, int y, int w) {
        String dimension;
        MedicalPackets.Incident c = this.view.incident;
        this.label(this.incidentTools ? "Coordonare si jurnal" : "Fisa interventiei", x, y + 3, w - 80, 1.0f, -1379334, true);
        this.paint.add(g -> g.fill(x, y + 19, x + w, y + 20, -13415841));
        if (this.incidentTools) {
            this.control(x + w - 68, y, 68, 16, "Inapoi la fisa", MedicalUi.Style.ACTION, null, () -> this.switchCaseView(false));
            this.caseTools(x, y + 26, w, c);
            return;
        }
        int top = y + 27;
        int nameSpace = w - (this.has("take") ? 89 : 0);
        String name = c.caller();
        int badgeWidth = Math.max(47, (int)Math.ceil((float)this.font.width((FormattedText)Component.literal((String)c.status()).withStyle(ChatFormatting.BOLD)) * 0.73f) + 12);
        int nameWidth = Math.min(nameSpace - badgeWidth - 6, (int)((float)this.font.width((FormattedText)Component.literal((String)name).withStyle(ChatFormatting.BOLD)) * 1.28f) + 2);
        this.label(name, x, top + 4, nameWidth, 1.28f, -1379334, true);
        int pillX = x + nameWidth + 5;
        int color = MedicalUi.statusColor(c.status());
        this.box(pillX, top + 2, badgeWidth, 16, -14800846, color);
        this.label(c.status(), pillX + 5, top + 7, badgeWidth - 8, 0.73f, color, true);
        this.action("take", x + w - 83, top, 83, 20, "Preiau cazul", MedicalUi.Style.BLUE, () -> "");
        int summary = top + 29;
        this.box(x, summary, w, 40, -15456455, -13415841);
        this.paint.add(g -> {
            int sx = x + 9;
            int sy = summary + 20;
            int[] trace = new int[]{0, 0, 0, 0, -3, -3, 3, 7, 2, -6, -9, -4, 2, 4, 0, 0, 0, 0, 0};
            for (int i = 1; i < trace.length; ++i) {
                g.fill(sx + i, sy + Math.min(trace[i - 1], trace[i]), sx + i + 1, sy + Math.max(trace[i - 1], trace[i]) + 2, -13259557);
            }
        });
        this.label(c.category(), x + 35, summary + 14, w - 133, 1.07f, -1379334, true);
        int pr = x + w - 87;
        this.label("Prioritate", pr, summary + 6, 83, 0.69f, -6244406, false);
        this.label(c.priority(), pr, summary + 20, 83, 0.87f, -1379334, true);
        int row = summary + 47;
        String location = switch (dimension = c.location().dimension()) {
            case "minecraft:overworld" -> "Overworld";
            case "minecraft:the_nether" -> "Nether";
            case "minecraft:the_end" -> "End";
            default -> dimension;
        };
        this.caseRow(x, row, w, "Ora apelului", c.time());
        this.caseRow(x, row + 21, w, "Data", c.date());
        this.caseRow(x, row + 42, w, "Locatie", location);
        this.caseRow(x, row + 63, w, "Coordonate", "X: " + c.location().x() + "    Y: " + c.location().y() + "    Z: " + c.location().z());
        this.caseRow(x, row + 84, w, "Echipaj", c.crew());
        this.caseRow(x, row + 105, w, "Victime inregistrate", String.valueOf(c.victims()));
        if (!c.description().isBlank() && !c.description().equals("Apel medical")) {
            this.caseRow(x, row + 126, w, "Descriere", c.description());
        }
        int bottom = this.bodyBottom();
        this.control(x + w - 108, bottom - 18, 108, 18, "Coordonare si jurnal", MedicalUi.Style.ACTION, null, () -> this.switchCaseView(true));
    }

    private void caseRow(int x, int y, int w, String label, String value) {
        int keyWidth = w * 38 / 100;
        this.label(label, x + 3, y + 5, keyWidth - 4, 0.83f, -6244406, false);
        this.label(value, x + keyWidth, y + 5, w - keyWidth - 4, 0.88f, -1379334, true);
        this.paint.add(g -> g.fill(x, y + 18, x + w, y + 19, -13415841));
    }

    private void switchCaseView(boolean tools) {
        this.incidentTools = tools;
        this.actionScroll = 0;
        this.infoScroll = 0;
        this.rebuildWidgets();
    }

    private void caseTools(int x, int y, int w, MedicalPackets.Incident c) {
        this.label(c.caller() + "   " + c.number(), x, y, w, 0.99f, -1379334, true);
        int top = y + 18;
        if (this.has("priority")) {
            this.labelledField("priority", "Prioritate", c.priority(), x, top, 92, 96, true);
            this.action("priority", x, top + 32, 92, 16, "Salveaza prioritatea", MedicalUi.Style.ACTION, () -> this.value("priority"));
        } else {
            this.metric(x, top, 92, "Prioritate", c.priority());
        }
        if (this.has("description")) {
            this.labelledField("description", "Descriere", c.description(), x + 97, top, w - 97, 96, true);
            this.action("description", x + w - 96, top + 32, 96, 16, "Salveaza descrierea", MedicalUi.Style.ACTION, () -> this.value("description"));
        } else {
            this.box(x + 97, top, w - 97, 48, -15456455, -13415841);
            this.label("Descriere", x + 102, top + 4, w - 107, 0.7f, -6244406, false);
            int lineY = top + 16;
            for (FormattedCharSequence line : this.font.split((FormattedText)Component.literal((String)c.description()), (int)((float)(w - 110) / 0.8f))) {
                int py = lineY;
                this.paint.add(g -> MedicalUi.drawText(g, this.font, line, x + 102, py, 0.8f, -1379334));
                lineY += 9;
            }
        }
        int bottom = this.bodyBottom();
        if (this.has("victim") || this.has("merge") || this.has("transfer") || this.has("backup")) {
            this.field("input", x, bottom - 18, w, "", "Nume jucator, sef echipaj sau mesaj", 96);
            bottom -= 23;
        }
        bottom = this.actions(x, w, bottom, () -> this.value("input"));
        ArrayList<String> journal = new ArrayList<String>();
        journal.add("Apeluri asociate: " + c.witnesses());
        journal.addAll(this.view.lines.stream().skip(2L).toList());
        this.info(x, top + 54, w, bottom, "Jurnalul interventiei", journal);
    }

    private void ranks(int x, int y, int w) {
        MedicalPackets.RankForm rank = this.view.rankForm;
        this.label(rank.name(), x, y + 2, w, 1.12f, -1379334, true);
        if (this.has("newRank")) {
            this.placed.add("newRank");
            this.control(x + w - 64, y, 64, 17, "+ Grad nou", MedicalUi.Style.ACTION, null, () -> this.openPicker("newRank"));
        }
        int half = w / 2;
        this.labelledField("rankName", "Nume grad", rank.name(), x, y += 25, half - 4, 32, this.has("rename"));
        this.labelledField("level", "Nivel ierarhic", "" + rank.level(), x + half, y, w - half, 8, this.has("order"));
        this.action("rename", x, y += 32, half - 4, 16, "Salveaza numele", MedicalUi.Style.ACTION, () -> this.value("rankName"));
        this.action("order", x + half, y, w - half, 16, "Salveaza nivelul", MedicalUi.Style.ACTION, () -> this.value("level"));
        this.label("Grila salariala", x, y += 25, half - 4, 0.94f, -1379334, true);
        this.label("Drepturi", x + half, y, w - half, 0.94f, -1379334, true);
        int dy = y + 17;
        for (MedicalRoster.Right right : MedicalRoster.Right.values()) {
            boolean enabled = rank.rights().contains(right);
            String key = (enabled ? "revoke/" : "grant/") + String.valueOf(right);
            if (this.has(key)) {
                this.action(key, x + half, dy, w - half, 16, right.label(), enabled ? MedicalUi.Style.ON : MedicalUi.Style.OFF, () -> "");
            } else {
                this.control((int)(x + half), (int)dy, (int)(w - half), (int)16, (String)right.label(), (MedicalUi.Style)(enabled ? MedicalUi.Style.ON : MedicalUi.Style.OFF), null, (Runnable)(Runnable)LambdaMetafactory.metafactory(null, null, null, ()V, lambda$ranks$35(), ()V)()).active = false;
            }
            dy += 17;
        }
        int sy = y + 17;
        this.labelledField("rate", "Tarif (lei/h)", "" + rank.rate(), x, sy, half - 9, 8, this.has("grid"));
        this.labelledField("hours", "Ore tinta", "" + rank.hours(), x, sy + 37, half - 9, 5, this.has("grid"));
        this.labelledField("bonus", "Bonus (lei)", "" + rank.bonus(), x, sy + 74, half - 9, 10, this.has("grid"));
        this.action("grid", x, sy + 110, half - 9, 19, "Salveaza grila", MedicalUi.Style.PRIMARY, () -> this.value("rate") + " " + this.value("hours") + " " + this.value("bonus"));
    }

    private void medicalControl(int x, int y, int w) {
        if (this.has("thresholds")) {
            String[] values = this.view.thresholds.split(" ");
            this.box(x, y, w, 67, -15456455, -13415841);
            this.label("Praguri stare critica", x + 7, y + 6, w - 14, 0.9f, -1379334, true);
            int bw = (w - 112) / 2;
            this.labelledField("hit", "Lovitura", values[0], x + 7, y + 22, bw, 18, true);
            this.labelledField("surplus", "Surplus", values.length > 1 ? values[1] : "", x + 12 + bw, y + 22, bw, 18, true);
            this.action("thresholds", x + w - 86, y + 33, 79, 18, "Salveaza pragurile", MedicalUi.Style.PRIMARY, () -> this.value("hit") + " " + this.value("surplus"));
            y += 74;
        }
        if (this.has("supplies")) {
            this.box(x, y, w, 37, -15456455, -13415841);
            this.label("Consumabile", x + 7, y + 6, w - 99, 0.9f, -1379334, true);
            this.label("Tratamente, kituri si efecte", x + 7, y + 22, w - 99, 0.73f, -6244406, false);
            this.action("supplies", x + w - 82, y + 9, 75, 19, "Configureaza", MedicalUi.Style.ACTION, () -> "");
            y += 44;
        }
        int bottom = this.actions(x, w, this.bodyBottom(), () -> this.value("query"));
        List<String> details = this.view.lines.stream().filter(l -> !l.startsWith("Praguri pentru stare critica:")).toList();
        this.info(x, y, w, bottom, "Recuperare administrativa", details.isEmpty() && this.has("findTarget") ? List.of("Selecteaza un jucator din lista.") : details);
    }

    private void emptyFleet(int x, int y, int w) {
        int bottom = this.actions(x, w, this.bodyBottom(), () -> "");
        int mid = (y + bottom) / 2;
        this.art(MedicalUi.AMBULANCE, x + (w - 78) / 2, mid - 59, 78);
        String title = "Nicio ambulanta inregistrata";
        this.centered(title, x, mid + 23, w, 1.08f, -1379334, true);
        for (int i = 1; i < this.view.lines.size(); ++i) {
            this.centered(this.view.lines.get(i), x, mid + 40 + (i - 1) * 12, w, 0.8f, -6244406, false);
        }
    }

    private void info(int x, int y, int w, int bottom, String heading, List<String> lines) {
        if (bottom - y < 18 || heading.isEmpty() && lines.isEmpty()) {
            return;
        }
        this.infoArea = new MedicalLayout.Rect(x, y, w, bottom - y);
        this.box(x, y, w, bottom - y, -15654351, -13415841);
        int start = y + 6;
        if (!heading.isEmpty()) {
            this.label(heading, x + 7, start, w - 48, 0.83f, -1379334, true);
            start += 17;
        }
        ArrayList wrapped = new ArrayList();
        for (String s : lines) {
            wrapped.addAll(this.font.split((FormattedText)Component.literal((String)s), (int)((float)(w - 16) / 0.84f)));
        }
        this.visibleLines = Math.max(1, (bottom - start - 2) / 13);
        if (heading.isEmpty() && wrapped.size() > this.visibleLines) {
            this.visibleLines = Math.max(1, (bottom - (start += 14) - 2) / 13);
        }
        this.infoScroll = MedicalLayout.clampScroll(this.infoScroll, wrapped.size(), this.visibleLines);
        this.arrows(x + w - 36, y + 2, this.infoScroll, wrapped.size(), this.visibleLines, n -> {
            this.infoScroll = n;
        });
        int top = start;
        this.paint.add(g -> {
            g.pose().pushPose();
            g.pose().translate((float)(x + 7), (float)top, 0.0f);
            g.pose().scale(0.84f, 0.84f, 1.0f);
            for (int i = 0; i < this.visibleLines && i + this.infoScroll < wrapped.size(); ++i) {
                g.drawString(this.font, (FormattedCharSequence)wrapped.get(i + this.infoScroll), 0, Math.round((float)(i * 13) / 0.84f), -1379334, false);
            }
            g.pose().popPose();
        });
    }

    private int actions(int x, int w, int bottom, Supplier<String> input) {
        List<MedicalPackets.Choice> buttons = this.view.buttons.stream().filter(b -> !this.placed.contains(b.key())).toList();
        if (buttons.isEmpty()) {
            return bottom;
        }
        int cols = w > 350 ? 3 : 2;
        int rows = (buttons.size() + cols - 1) / cols;
        this.visibleActions = Math.min(rows, 3);
        this.actionScroll = MedicalLayout.clampScroll(this.actionScroll, rows, this.visibleActions);
        int top = bottom - this.visibleActions * 20;
        if (rows > this.visibleActions) {
            this.arrows(x + w - 36, top - 15, this.actionScroll, rows, this.visibleActions, n -> {
                this.actionScroll = n;
            });
            this.label("Actiuni", x, top - 12, w - 40, 0.74f, -6244406, false);
        }
        this.actionArea = new MedicalLayout.Rect(x, rows > this.visibleActions ? top - 15 : top, w, bottom - top + (rows > this.visibleActions ? 15 : 0));
        int colW = w / cols;
        for (int i = 0; i < this.visibleActions * cols && this.actionScroll * cols + i < buttons.size(); ++i) {
            boolean danger;
            MedicalPackets.Choice b2 = buttons.get(this.actionScroll * cols + i);
            danger = b2.key().startsWith("ask/") || b2.key().startsWith("remove") || b2.key().equals("assign/0") || b2.key().startsWith("clearHospitals/");
            MedicalUi.Style style = danger ? MedicalUi.Style.DANGER : (i == 0 ? MedicalUi.Style.PRIMARY : MedicalUi.Style.ACTION);
            this.control(x + i % cols * colW, top + i / cols * 20, colW - 3, 18, b2.label(), style, null, () -> this.act(b2, (String)input.get()));
        }
        return this.actionArea.y() - 5;
    }

    private static boolean isAssignableRank(String key) {
        return key.startsWith("assign/") && !key.equals("assign/0");
    }

    private void openPicker(String kind) {
        this.picker = kind;
        this.pickerScroll = 0;
        this.fields.remove("newName");
        this.rebuildWidgets();
    }

    private void closePicker() {
        this.picker = null;
        this.rebuildWidgets();
    }

    private void buildPicker() {
        boolean create = this.picker.equals("newRank");
        int x = 205;
        int y = 92;
        int w = 230;
        List<MedicalPackets.Choice> options = this.view.buttons.stream().filter(b -> MedicalScreen.isAssignableRank(b.key())).toList();
        int visible = Math.min(6, options.size());
        int h = create ? 90 : 52 + visible * 20;
        this.box(x, y, w, h, -15720657, -13415841);
        this.label(create ? "Grad nou" : "Schimba gradul", x + 10, y + 10, w - 52, 1.0f, -1379334, true);
        if (create) {
            this.field("newName", x + 10, y + 31, w - 20, "", "Nume grad", 32);
            if (this.has("newRank")) {
                this.control(x + 10, y + 60, 113, 18, "Creeaza grad", MedicalUi.Style.PRIMARY, null, () -> {
                    this.request("newRank", this.value("newName"));
                    this.closePicker();
                });
            }
        } else {
            this.pickerScroll = MedicalLayout.clampScroll(this.pickerScroll, options.size(), visible);
            this.arrows(x + w - 39, y + 6, this.pickerScroll, options.size(), visible, n -> {
                this.pickerScroll = n;
            });
            for (int i = 0; i < visible; ++i) {
                MedicalPackets.Choice b2 = options.get(this.pickerScroll + i);
                this.control(x + 10, y + 28 + i * 20, w - 20, 18, b2.label(), MedicalUi.Style.ROW, null, () -> {
                    this.act(b2, "");
                    this.closePicker();
                });
            }
        }
        this.control(x + w - 78, y + h - 23, 68, 18, "Inapoi", MedicalUi.Style.ACTION, null, this::closePicker);
    }

    private int bodyBottom() {
        return this.layout.detail().bottom() - (this.view.message.isBlank() ? 7 : 29);
    }

    private void feedback() {
        if (this.view.message.isBlank()) {
            return;
        }
        MedicalLayout.Rect r = this.layout.detail();
        this.box(r.x() + 5, r.bottom() - 24, r.width() - 10, 20, -13423583, -8821437);
        List lines = this.font.split((FormattedText)Component.literal((String)this.view.message), (int)((float)(r.width() - 20) / 0.74f));
        int top = r.bottom() - 22 + (lines.size() == 1 ? 4 : 0);
        this.paint.add(g -> {
            g.pose().pushPose();
            g.pose().translate((float)(r.x() + 10), (float)top, 0.0f);
            g.pose().scale(0.74f, 0.74f, 1.0f);
            for (int i = 0; i < Math.min(2, lines.size()); ++i) {
                g.drawString(this.font, (FormattedCharSequence)lines.get(i), 0, i * 10, -736170, false);
            }
            g.pose().popPose();
        });
    }

    private void arrows(int x, int y, int first, int total, int visible, IntConsumer setter) {
        if (total <= visible) {
            return;
        }
        for (int i = 0; i < 2; ++i) {
            int next = MedicalLayout.clampScroll(first + (i == 0 ? -1 : 1), total, visible);
            MedicalUi.Control b = this.control(x + i * 16, y, 15, 13, i == 0 ? "^" : "v", MedicalUi.Style.ACTION, null, () -> {
                setter.accept(next);
                this.rebuildWidgets();
            });
            b.active = next != first;
        }
    }

    private void metric(int x, int y, int w, String title, String value) {
        this.box(x, y, w, 28, -15456455, -13415841);
        this.label(title, x + 5, y + 4, w - 10, 0.66f, -6244406, false);
        this.label(value, x + 5, y + 15, w - 10, 0.82f, -1379334, false);
    }

    private void labelledField(String key, String title, String initial, int x, int y, int w, int max, boolean edit) {
        this.label(title, x, y, w, 0.75f, -6244406, false);
        if (edit) {
            this.field(key, x, y + 11, w, initial, title, max);
        } else {
            this.box(x, y + 11, w, 18, -15456455, -13415841);
            this.label(initial, x + 5, y + 16, w - 10, 0.8f, -1379334, false);
        }
    }

    private void field(String key, int x, int y, int w, String initial, String hint, int limit) {
        EditBox box = this.fields.computeIfAbsent(key, k -> {
            net.minecraft.client.gui.components.EditBox f = new net.minecraft.client.gui.components.EditBox(this.font, x, y, w, 18, (Component)Component.literal((String)hint)){

                @Override
                protected void renderFrame(GuiGraphics g) {
                    MedicalUi.panel(g, this.getX(), this.getY(), this.getWidth(), this.getHeight(), -16050910, this.isFocused() ? -14098740 : -13415841);
                }
            };
            f.setMaxLength(limit);
            f.setValue(initial);
            return f;
        });
        box.setX(x);
        box.setY(y);
        box.setWidth(w);
        box.setHint((Component)Component.literal((String)hint));
        this.addRenderableWidget(box);
    }

    private void action(String key, int x, int y, int w, int h, String label, MedicalUi.Style style, Supplier<String> input) {
        if (!this.has(key)) {
            return;
        }
        this.placed.add(key);
        this.control(x, y, w, h, label, style, null, () -> this.request(key, (String)input.get()));
    }

    private MedicalUi.Control control(int x, int y, int w, int h, String label, MedicalUi.Style style, ResourceLocation icon, Runnable run) {
        MedicalUi.Control b = (MedicalUi.Control)this.addRenderableWidget(new MedicalUi.Control(x, y, w, h, label, style, icon, null, false, run));
        float f = (float)this.font.width(label) * 0.8f;
        int n = icon == null ? 9 : 28;
        if (f > (float)(w - n)) {
            this.tips.put(b, (Component)Component.literal((String)label));
        }
        return b;
    }

    private void art(ResourceLocation id, int x, int y, int size) {
        this.paint.add(g -> MedicalUi.icon(g, id, x, y, size));
    }

    private void box(int x, int y, int w, int h, int color, int border) {
        this.paint.add(g -> MedicalUi.panel(g, x, y, w, h, color, border));
    }

    private void label(String s, int x, int y, int w, float scale, int color, boolean bold) {
        FormattedCharSequence line = MedicalUi.clip(this.font, s, w, scale, bold);
        this.paint.add(g -> MedicalUi.drawText(g, this.font, line, x, y, scale, color));
    }

    private void centered(String s, int x, int y, int w, float scale, int color, boolean bold) {
        MutableComponent measured = Component.literal((String)s);
        if (bold) {
            measured.withStyle(ChatFormatting.BOLD);
        }
        this.label(s, x + Math.max(0, (w - (int)((float)this.font.width((FormattedText)measured) * scale)) / 2), y, w, scale, color, bold);
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        g.fillGradient(0, 0, this.width, this.height, -16380650, -16249062);
        int mx = (int)Math.floor(this.layout.x(mouseX));
        int my = (int)Math.floor(this.layout.y(mouseY));
        g.pose().pushPose();
        try {
            g.pose().translate(this.layout.left(), this.layout.top(), 0.0f);
            g.pose().scale(this.layout.scale(), this.layout.scale(), 1.0f);
            g.fill(0, 0, 640, 360, -16050910);
            for (Consumer<GuiGraphics> consumer : this.paint) {
                consumer.accept(g);
            }
            super.render(g, mx, my, delta);
        }
        finally {
            g.pose().popPose();
        }
        for (Map.Entry entry : this.tips.entrySet()) {
            if (!((MedicalUi.Control)(entry.getKey())).isMouseOver(mx, my)) continue;
            g.renderTooltip(this.font, (Component)entry.getValue(), mouseX, mouseY);
            break;
        }
    }

    public boolean mouseClicked(double x, double y, int b) {
        boolean handled = super.mouseClicked(this.layout.x(x), this.layout.y(y), b);
        if (this.getFocused() != null && !this.children().contains(this.getFocused())) {
            this.setFocused(null);
        }
        return handled;
    }

    public boolean mouseReleased(double x, double y, int b) {
        return super.mouseReleased(this.layout.x(x), this.layout.y(y), b);
    }

    public boolean mouseDragged(double x, double y, int b, double dx, double dy) {
        return super.mouseDragged(this.layout.x(x), this.layout.y(y), b, dx / (double)this.layout.scale(), dy / (double)this.layout.scale());
    }

    public void mouseMoved(double x, double y) {
        super.mouseMoved(this.layout.x(x), this.layout.y(y));
    }

    public boolean mouseScrolled(double x, double y, double delta) {
        double mx = this.layout.x(x);
        double my = this.layout.y(y);
        int step = (int)(-Math.signum(delta));
        if ("grade".equals(this.picker)) {
            this.pickerScroll += step;
        } else {
            if (this.picker != null) {
                return true;
            }
            if (this.layout.directory().contains(mx, my)) {
                this.listScroll += step;
            } else if (this.infoArea != null && this.infoArea.contains(mx, my)) {
                this.infoScroll += step;
            } else if (this.actionArea != null && this.actionArea.contains(mx, my)) {
                this.actionScroll += step;
            } else {
                return super.mouseScrolled(mx, my, delta);
            }
        }
        this.rebuildWidgets();
        return true;
    }

    /*
     * Unable to fully structure code
     */
    public boolean keyPressed(int key, int scan, int mods) {
        block6: {
            block8: {
                block9: {
                    block7: {
                        if (this.incidentTools && key == 256) {
                            this.switchCaseView(false);
                            return true;
                        }
                        if (this.picker != null && key == 256) {
                            this.closePicker();
                            return true;
                        }
                        if (this.picker == null && this.getFocused() != null && this.getFocused() == this.fields.get("query") && (key == 257 || key == 335)) {
                            this.request(this.has("crewFind") != false ? "crewFind" : (this.has("findTarget") != false ? "findTarget" : "search"), this.value("query"));
                            return true;
                        }
                        if (key != 266 && key != 267) break block6;
                        v0 = d = key == 266 ? -1 : 1;
                        if (!"grade".equals(this.picker)) break block7;
                        this.pickerScroll += 6 * d;
                        break block8;
                    }
                    if (this.picker != null) {
                        return true;
                    }
                    var7_5 = this.getFocused();
                    if (!(var7_5 instanceof MedicalUi.Control)) break block9;
                    c = (MedicalUi.Control)var7_5;
                    if (!this.layout.directory().contains(c.getX(), c.getY())) break block9;
                    this.listScroll += d * this.visibleRows;
                    break block8;
                }
                if (!((var7_5 = this.getFocused()) instanceof MedicalUi.Control)) ** GOTO lbl-1000
                c = (MedicalUi.Control)var7_5;
                if (this.actionArea != null && this.actionArea.contains(c.getX(), c.getY())) {
                    this.actionScroll += d * this.visibleActions;
                } else lbl-1000:
                // 2 sources

                {
                    this.infoScroll += d * this.visibleLines;
                }
            }
            this.rebuildWidgets();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    public void tick() {
        for (GuiEventListener child : this.children()) {
            if (!(child instanceof EditBox)) continue;
            EditBox field = (EditBox)child;
            field.tick();
        }
        if (++this.ticks % 40 == 0) {
            this.refresh();
        }
    }

    public void removed() {
        if (!this.suspended) {
            this.request("close", "");
        }
    }

    public boolean isPauseScreen() {
        return false;
    }

    private static /* synthetic */ void lambda$ranks$35() {
    }

    private static enum Section {
        SHIFT("Tura mea", "Pontaj si interventii la fata locului", "clipboard"),
        DISPATCH("Dispecerat 112", "Apeluri si interventii", "star"),
        CREWS("Echipaje in tura", "Vehicule, sefi de echipaj si disponibilitate", "verified_badge"),
        STAFF("Personal medical", "Personal si incadrare", "verified_badge"),
        WEEK("Raport saptamanal", "Pontajul pe zile", "clipboard"),
        PAY("Salarii", "Plati si bonusuri saptamanale", "cash"),
        RANKS("Administrare", "Grade, drepturi si grila salariala", "settings"),
        CONTROL("Control medical", "Praguri, consumabile si recuperare", "document"),
        FLEET("Flota medicala", "Ambulante de serviciu", "sedan"),
        HOSPITALS("Spitale", "Puncte de predare si trasee GPS", "gps_pin");

        final String title;
        final String subtitle;
        final ResourceLocation icon;

        private Section(String title, String subtitle, String asset) {
            this.title = title;
            this.subtitle = subtitle;
            this.icon = new ResourceLocation("egk", "textures/item/icons/" + asset + ".png");
        }
    }
}
