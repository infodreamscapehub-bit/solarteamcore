package ro.solarstudios.flowcity.egk.jobs.core.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.fml.ModList;
import ro.solarstudios.flowcity.egk.jobs.core.client.gui.JobsAdminScreen;
import ro.solarstudios.flowcity.egk.jobs.core.model.Job;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.network.packet.PacketRequestJobAction;
import ro.solarstudios.flowcity.egk.jobs.core.network.packet.PacketRequestJobGPS;
import ro.solarstudios.flowcity.egk.jobs.core.registries.ModItems;
import ro.solarstudios.flowcity.maps.client.ClientAccess;
import org.joml.Matrix4f;

public class JobsScreen
extends Screen {
    private static final float VIRTUAL_WIDTH = 640.0f;
    private static final float VIRTUAL_HEIGHT = 360.0f;
    public static int currentHours = 0;
    public static int ownId = -1;
    public static String activeJobId = null;
    public static boolean adminMode = false;
    public static List<Job> JOBS = new ArrayList<Job>();
    private String currentCategory = "all";
    private String searchQuery = "";
    private boolean searchFocused = false;
    private String sortBy = "hours-asc";
    private boolean sortDropdownOpen = false;
    private Job selectedJobForDetail = null;
    private final List<Job> cachedFilteredJobs = new ArrayList<Job>();
    private int totalCount;
    private int legalCount;
    private int illegalCount;
    private int publicCount;
    private List<String> cachedHelpText;
    private final Map<String, List<String>> cachedShortDescriptions = new HashMap<String, List<String>>();
    private final Map<String, List<String>> cachedFullDescriptions = new HashMap<String, List<String>>();
    private String versionStr = "";
    private String lastActiveJobId = "NOT_INITIALIZED";
    private String cachedActiveJobName = "Somer";
    private boolean gtaBgActive = false;
    private boolean toastActive = false;
    private String toastTitle = "";
    private String toastMessage = "";
    private String toastType = "success";
    private long toastStartTime = 0L;
    private float scrollAmount = 0.0f;
    private float targetScrollAmount = 0.0f;
    private float maxScroll = 0.0f;
    private final float[] catHoverOffsets = new float[4];
    private final float[] catPressOffsets = new float[4];
    private long openTime;

    public JobsScreen() {
        super((Component)Component.literal((String)"EGK Roleplay | Job Center"));
    }

    protected void init() {
        super.init();
        this.openTime = Util.getMillis();
        this.scrollAmount = 0.0f;
        this.targetScrollAmount = 0.0f;
        this.toastActive = false;
        this.selectedJobForDetail = null;
        this.totalCount = JOBS.size();
        this.legalCount = (int)JOBS.stream().filter(j -> "legal".equals(j.category)).count();
        this.illegalCount = (int)JOBS.stream().filter(j -> "illegal".equals(j.category)).count();
        this.publicCount = (int)JOBS.stream().filter(j -> "public".equals(j.category)).count();
        this.cachedHelpText = this.wrapText("Acumuleaza ore de joc pe server pentru a debloca profesiile de elita! Joburile avansate aduc salariile mari.", 88, 0.48f);
        this.cachedShortDescriptions.clear();
        this.cachedFullDescriptions.clear();
        for (Job job : JOBS) {
            this.cachedShortDescriptions.put(job.id, this.wrapText(job.shortDesc, 136, 0.5f));
            this.cachedFullDescriptions.put(job.id, this.wrapText(job.fullDesc, 340, 0.64f));
        }
        String modVersion = ModList.get().getModContainerById("ejobs").map(c -> c.getModInfo().getVersion().toString()).orElse("1.0.0");
        this.versionStr = modVersion + " Job Center";
        this.updateFilteredJobs();
        this.triggerNotification("Bine ai venit!", "Exploreaza si alege o licenta de lucru.", "info");
    }

    public boolean isPauseScreen() {
        return false;
    }

    private void playClickSound() {
        Minecraft.getInstance().getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((Holder)SoundEvents.UI_BUTTON_CLICK, (float)1.0f));
    }

    private void playSuccessSound() {
        Minecraft.getInstance().getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((SoundEvent)SoundEvents.PLAYER_LEVELUP, (float)0.8f));
    }

    private void playErrorSound() {
        Minecraft.getInstance().getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((Holder)SoundEvents.NOTE_BLOCK_BASS, (float)0.6f));
    }

    private void triggerNotification(String title, String message, String type) {
        this.toastTitle = title;
        this.toastMessage = message;
        this.toastType = type;
        this.toastActive = true;
        this.toastStartTime = Util.getMillis();
    }

    private List<Job> getFilteredAndSortedJobs() {
        return this.cachedFilteredJobs;
    }

    private void updateFilteredJobs() {
        this.cachedFilteredJobs.clear();
        for (Job job : JOBS) {
            if (!this.currentCategory.equals("all") && !job.category.equals(this.currentCategory)) continue;
            if (!this.searchQuery.isEmpty()) {
                String q = this.searchQuery.toLowerCase();
                if (!job.title.toLowerCase().contains(q) && !job.shortDesc.toLowerCase().contains(q)) continue;
            }
            this.cachedFilteredJobs.add(job);
        }
        this.cachedFilteredJobs.sort((a, b) -> {
            if (a.isActive && !b.isActive) {
                return -1;
            }
            if (!a.isActive && b.isActive) {
                return 1;
            }
            if ("hours-asc".equals(this.sortBy)) {
                return Integer.compare(a.hoursRequired, b.hoursRequired);
            }
            if ("hours-desc".equals(this.sortBy)) {
                return Integer.compare(b.hoursRequired, a.hoursRequired);
            }
            if ("salary-desc".equals(this.sortBy)) {
                return Integer.compare(b.parsedSalary, a.parsedSalary);
            }
            return 0;
        });
    }

    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        float scaleX = (float)this.width / 640.0f;
        float scaleY = (float)this.height / 360.0f;
        int virtualMouseX = (int)((float)mouseX / scaleX);
        int virtualMouseY = (int)((float)mouseY / scaleY);
        if (this.scrollAmount != this.targetScrollAmount) {
            this.scrollAmount += (this.targetScrollAmount - this.scrollAmount) * 0.16f;
            if (Math.abs(this.targetScrollAmount - this.scrollAmount) < 0.1f) {
                this.scrollAmount = this.targetScrollAmount;
            }
        }
        if (this.gtaBgActive) {
            this.fillGradientVertical(guiGraphics, 0, 0, this.width, this.height, -2062872807, -603255015);
        } else {
            this.fillGradientVertical(guiGraphics, 0, 0, this.width, this.height, -16250352, -15920609);
        }
        guiGraphics.pose().pushPose();
        guiGraphics.pose().scale(scaleX, scaleY, 1.0f);
        this.drawRadialGlow(guiGraphics, 100.0f, 50.0f, 180.0f, 342058737);
        this.drawRadialGlow(guiGraphics, 540.0f, 310.0f, 180.0f, 346576375);
        guiGraphics.fill(0, 0, 640, 360, -351596775);
        this.renderThinBorder(guiGraphics, 0, 0, 640, 360, 0x1AFFFFFF);
        guiGraphics.fill(120, 0, 121, 360, 0x12FFFFFF);
        this.renderSidebar(guiGraphics, virtualMouseX, virtualMouseY);
        this.renderHeader(guiGraphics, virtualMouseX, virtualMouseY);
        this.renderContent(guiGraphics, virtualMouseX, virtualMouseY);
        if (this.selectedJobForDetail != null) {
            this.renderModal(guiGraphics, virtualMouseX, virtualMouseY);
        }
        if (this.toastActive) {
            this.renderNotification(guiGraphics, Util.getMillis());
        }
        guiGraphics.pose().popPose();
        super.render(guiGraphics, mouseX, mouseY, partialTick);
    }

    private void renderSidebar(GuiGraphics gui, int mX, int mY) {
        gui.fill(8, 12, 28, 32, -14800581);
        this.renderThinBorder(gui, 8, 12, 20, 20, 0x33FFFFFF);
        RenderSystem.enableBlend();
        gui.blit(new ResourceLocation("egk", "textures/item/icons/slot_75.png"), 10, 14, 0.0f, 0.0f, 16, 16, 16, 16);
        this.drawScaledString(gui, "\u00a7lEGK ROLEPLAY", 34, 11, 0.85f, -290244);
        this.drawScaledString(gui, this.versionStr, 34, 21, 0.46f, -7035976);
        String[] icons = new String[]{"egk:textures/item/icons/job_seeker.png", "egk:textures/item/icons/shield.png", "egk:textures/item/icons/robber.png", "egk:textures/item/icons/verified_badge.png"};
        String[] labels = new String[]{"Toate Joburile", "Joburi Legale", "Joburi Ilegale", "Servicii Publice"};
        String[] keys = new String[]{"all", "legal", "illegal", "public"};
        int[] counts = new int[]{this.totalCount, this.legalCount, this.illegalCount, this.publicCount};
        for (int i = 0; i < labels.length; ++i) {
            int borderCol;
            int bgCol;
            int baseCy = 52 + i * 24;
            boolean active = this.currentCategory.equals(keys[i]);
            boolean hover = mX >= 6 && mX <= 114 && mY >= baseCy && mY <= baseCy + 20;
            float targetHover = hover ? -1.0f : 0.0f;
            int n = i;
            this.catHoverOffsets[n] = this.catHoverOffsets[n] + (targetHover - this.catHoverOffsets[i]) * 0.25f;
            int n2 = i;
            this.catPressOffsets[n2] = this.catPressOffsets[n2] + (0.0f - this.catPressOffsets[i]) * 0.2f;
            int cy = baseCy + Math.round(this.catHoverOffsets[i] + this.catPressOffsets[i]);
            int n3 = active ? 576939761 : (bgCol = hover ? 0x12FFFFFF : 0);
            int n4 = active ? 1617127153 : (borderCol = hover ? 0x1AFFFFFF : 0xDFFFFFF);
            int textCol = active ? -8286984 : (hover ? -1 : -7035976);
            gui.fill(6, cy, 114, cy + 20, bgCol);
            this.renderThinBorder(gui, 6, cy, 108, 20, borderCol);
            if (active) {
                gui.fill(4, cy + 2, 6, cy + 18, -10262799);
            }
            this.drawIcon(gui, icons[i], 18, cy + 10, 1.2f, 12, textCol, true);
            this.drawScaledString(gui, labels[i], 27, cy + 6, 0.6f, textCol);
            gui.fill(92, cy + 5, 110, cy + 15, active ? 644048625 : 0x14FFFFFF);
            this.renderThinBorder(gui, 92, cy + 5, 18, 10, active ? 1080256241 : 0xDFFFFFF);
            this.drawCenteredScaledString(gui, String.valueOf(counts[i]), 101, cy + 7, 0.5f, active ? -8286984 : -10193781);
        }
        int sfatY = 244;
        gui.fill(6, sfatY, 114, sfatY + 74, 274949873);
        this.renderThinBorder(gui, 6, sfatY, 108, 74, 442722033);
        this.drawScaledString(gui, "\u00a7l\ud83d\udca1 SFAT", 12, sfatY + 6, 0.56f, -8286984);
        this.drawScaledString(gui, "Cum evoluezi rapid?", 12, sfatY + 16, 0.6f, -1);
        int ty = sfatY + 28;
        for (String line : this.cachedHelpText) {
            this.drawScaledString(gui, line, 12, ty, 0.48f, -7035976);
            ty += 7;
        }
        int profY = 322;
        gui.fill(6, profY, 114, profY + 30, 521542701);
        this.renderThinBorder(gui, 6, profY, 108, 30, 0xDFFFFFF);
        ResourceLocation skinTexture = null;
        if (Minecraft.getInstance().player != null) {
            skinTexture = Minecraft.getInstance().player.getSkinTextureLocation();
        }
        if (skinTexture == null) {
            skinTexture = new ResourceLocation("textures/entity/steve.png");
        }
        gui.fill(11, profY + 9, 23, profY + 21, 644048625);
        this.renderThinBorder(gui, 11, profY + 9, 12, 12, 1080256241);
        RenderSystem.enableBlend();
        PlayerFaceRenderer.draw((GuiGraphics)gui, (ResourceLocation)skinTexture, (int)11, (int)(profY + 9), (int)12);
        String playerName = Minecraft.getInstance().getUser().getName();
        this.drawScaledString(gui, "\u00a7n" + playerName, 27, profY + 6, 0.65f, -1);
        Object idText = ownId != -1 ? "ID Jucator: #" + ownId : "ID Jucator: #----";
        this.drawScaledString(gui, (String)idText, 27, profY + 18, 0.52f, -7035976);
    }

    private void renderHeader(GuiGraphics gui, int mX, int mY) {
        String jobName;
        int totalJobs = JOBS.size();
        int unlockedJobs = 0;
        for (Job j : JOBS) {
            if (currentHours < j.hoursRequired) continue;
            ++unlockedJobs;
        }
        int box1X = 400;
        int box2X = 478;
        int box3X = 556;
        this.drawScaledString(gui, "\u00a7lAGENTIA DE OCUPARE FORTA DE MUNCA", 130, 10, 1.15f, -1);
        this.drawScaledString(gui, "Bun venit la agentia de joburi oficiala EGK. Alege o cariera si evolueaza in orasul nostru.", 130, 25, 0.52f, -7035976);
        gui.fill(box1X, 10, box1X + 72, 36, 360811768);
        this.renderThinBorder(gui, box1X, 10, 72, 26, 813796600);
        this.drawCenteredScaledString(gui, "TOTAL JOBURI", box1X + 36, 14, 0.45f, -3681538);
        this.drawCenteredScaledString(gui, String.valueOf(totalJobs), box1X + 36, 22, 0.8f, -8286984);
        gui.fill(box2X, 10, box2X + 72, 36, 355783577);
        this.renderThinBorder(gui, box2X, 10, 72, 26, 808768409);
        this.drawCenteredScaledString(gui, "ORE JUCATE \u23f1", box2X + 36, 14, 0.45f, -5770288);
        this.drawCenteredScaledString(gui, currentHours + " h", box2X + 36, 22, 0.8f, -13315175);
        gui.fill(box3X, 10, box3X + 74, 36, activeJobId != null ? 363301882 : 0x10FFFFFF);
        this.renderThinBorder(gui, box3X, 10, 74, 26, activeJobId != null ? 816286714 : 0x12FFFFFF);
        this.drawCenteredScaledString(gui, "LICENTA ACTIVA", box3X + 37, 14, 0.45f, activeJobId != null ? -2238722 : -1906448);
        if (!Objects.equals(activeJobId, this.lastActiveJobId)) {
            this.lastActiveJobId = activeJobId;
            if (activeJobId == null) {
                this.cachedActiveJobName = "Somer";
            } else {
                Job aj = null;
                for (Job j : JOBS) {
                    if (!j.id.equals(activeJobId)) continue;
                    aj = j;
                    break;
                }
                this.cachedActiveJobName = aj != null ? aj.title : "Somer";
            }
        }
        float jScale = (jobName = this.cachedActiveJobName).length() > 14 ? 0.48f : 0.58f;
        this.drawCenteredScaledString(gui, jobName, box3X + 37, 22, jScale, activeJobId != null ? -5796870 : -10193781);
    }

    private void renderContent(GuiGraphics gui, int mX, int mY) {
        int nuiBg;
        boolean hoverNui;
        int searchBorder = this.searchFocused ? -10262799 : (mX >= 130 && mX <= 230 && mY >= 46 && mY <= 62 ? 0x66FFFFFF : 0x1AFFFFFF);
        gui.fill(130, 46, 230, 62, 0x10FFFFFF);
        this.renderThinBorder(gui, 130, 46, 100, 16, searchBorder);
        this.drawScaledString(gui, "\ud83d\udd0d", 134, 51, 0.72f, -7035976);
        String dispQuery = this.searchQuery.isEmpty() ? "Cauta job..." : this.searchQuery;
        int queryColor = this.searchQuery.isEmpty() ? -2137742408 : -1;
        this.drawScaledString(gui, dispQuery, 146, 51, 0.65f, queryColor);
        if (this.searchFocused && System.currentTimeMillis() % 1000L < 500L) {
            int qW = this.font.width(this.searchQuery);
            gui.fill(146 + (int)((float)qW * 0.65f) + 1, 52, 146 + (int)((float)qW * 0.65f) + 2, 58, -10262799);
        }
        int nuiX = 240;
        int nuiY = 46;
        int nuiW = 96;
        int nuiH = 16;
        boolean bl = hoverNui = mX >= nuiX && mX <= nuiX + nuiW && mY >= nuiY && mY <= nuiY + nuiH;
        int n = this.gtaBgActive ? 571521409 : (nuiBg = hoverNui ? 0x22FFFFFF : 0x10FFFFFF);
        int nuiBorder = this.gtaBgActive ? -15681151 : (hoverNui ? 0x66FFFFFF : 0x1AFFFFFF);
        gui.fill(nuiX, nuiY, nuiX + nuiW, nuiY + nuiH, nuiBg);
        this.renderThinBorder(gui, nuiX, nuiY, nuiW, nuiH, nuiBorder);
        this.drawCenteredScaledString(gui, this.gtaBgActive ? "TRANSPARENT ON" : "TRANSPARENT OFF", nuiX + 48, nuiY + 5, 0.6f, this.gtaBgActive ? -13315175 : -1);
        int sortX = 346;
        int sortY = 46;
        int sortW = 80;
        int sortH = 16;
        boolean hoverSort = mX >= sortX && mX <= sortX + sortW && mY >= sortY && mY <= sortY + sortH;
        gui.fill(sortX, sortY, sortX + sortW, sortY + sortH, 0x10FFFFFF);
        this.renderThinBorder(gui, sortX, sortY, sortW, sortH, this.sortDropdownOpen ? -10262799 : (hoverSort ? 0x66FFFFFF : 0x1AFFFFFF));
        String sortText = "Ordonare";
        if ("hours-asc".equals(this.sortBy)) {
            sortText = "Ore: Asc";
        } else if ("hours-desc".equals(this.sortBy)) {
            sortText = "Ore: Desc";
        } else if ("salary-desc".equals(this.sortBy)) {
            sortText = "Salariu: Max";
        }
        this.drawScaledString(gui, sortText, sortX + 6, sortY + 5, 0.6f, -1);
        this.drawScaledString(gui, "\u25bc", sortX + 70, sortY + 5, 0.55f, -7035976);
        if (adminMode) {
            int admX = 540;
            int admY = 46;
            int admW = 92;
            int admH = 16;
            boolean hoverAdm = mX >= admX && mX <= admX + admW && mY >= admY && mY <= admY + admH;
            int admBg = hoverAdm ? 586105924 : 284116036;
            int admBorder = hoverAdm ? -1096636 : 1626293316;
            gui.fill(admX, admY, admX + admW, admY + admH, admBg);
            this.renderThinBorder(gui, admX, admY, admW, admH, admBorder);
            this.drawCenteredScaledString(gui, "\u2699 ADMIN PANEL", admX + 46, admY + 4, 0.54f, -1096636);
        }
        List<Job> filteredJobs = this.getFilteredAndSortedJobs();
        int spacing = 8;
        int sidebarW = 120;
        int availableWidth = 496;
        int visibleHeight = 284;
        int colCount = 3;
        int cardW = 160;
        int cardH = 138;
        int totalRows = (int)Math.ceil((double)filteredJobs.size() / (double)colCount);
        this.maxScroll = Math.max(0, totalRows * (cardH + spacing) - spacing - visibleHeight);
        int gridStartX = 128;
        float scaleX = (float)this.width / 640.0f;
        float scaleY = (float)this.height / 360.0f;
        int scissorX = (int)((float)(sidebarW + 1) * scaleX);
        int scissorY = (int)(66.0f * scaleY);
        int scissorMaxY = (int)((float)(66 + visibleHeight) * scaleY);
        gui.enableScissor(scissorX, scissorY, this.width, scissorMaxY);
        int col = 0;
        int row = 0;
        for (int i = 0; i < filteredJobs.size(); ++i) {
            int cardBg;
            Job job = filteredJobs.get(i);
            int cx = gridStartX + col * (cardW + spacing);
            int cy = 66 + row * (cardH + spacing) - (int)this.scrollAmount;
            boolean hoverCard = mX >= cx && mX <= cx + cardW && mY >= cy && mY <= cy + cardH && mY >= 66 && mY <= 66 + visibleHeight;
            boolean isLocked = currentHours < job.hoursRequired;
            boolean isActive = job.id.equals(activeJobId);
            int n2 = isActive ? 610494193 : (hoverCard && isLocked ? -938470366 : (cardBg = hoverCard ? -1289868997 : -938470366));
            int cardBorder = isActive ? -1082028808 : (hoverCard ? 0x66FFFFFF : 0x1AFFFFFF);
            gui.fill(cx, cy, cx + cardW, cy + cardH, cardBg);
            this.renderThinBorder(gui, cx, cy, cardW, cardH, cardBorder);
            int badgeColor = "illegal".equals(job.category) ? -1096636 : ("public".equals(job.category) ? -16337196 : -15681151);
            gui.fill(cx, cy, cx + cardW, cy + 2, badgeColor);
            if (isActive) {
                gui.fill(cx + cardW - 14, cy + 2, cx + cardW, cy + 16, 1080256241);
            }
            gui.fill(cx + 6, cy + 8, cx + 28, cy + 30, -15656921);
            this.renderThinBorder(gui, cx + 6, cy + 8, 22, 22, 0x33FFFFFF);
            this.drawJobIcon(gui, job, cx + 17, cy + 19, 0.8f, 16);
            String catLabel = "illegal".equals(job.category) ? "ILEGAL" : ("public".equals(job.category) ? "PUBLIC" : "LEGAL");
            this.drawScaledString(gui, catLabel, cx + 34, cy + 8, 0.52f, badgeColor);
            this.drawScaledString(gui, "Min: " + job.hoursRequired + "h", cx + 34, cy + 17, 0.52f, -10193781);
            float titleW = this.font.width("\u00a7l" + job.title);
            float cardTitleScale = Math.min(0.72f, (float)(cardW - 12) / titleW);
            this.drawScaledString(gui, "\u00a7l" + job.title, cx + 6, cy + 34, cardTitleScale, job.fromColor);
            int boxX = cx + 6;
            int boxY = cy + 47;
            int boxW = 148;
            int boxH = 62;
            gui.fill(boxX, boxY, boxX + boxW, boxY + boxH, 0x10FFFFFF);
            this.renderThinBorder(gui, boxX, boxY, boxW, boxH, 0x1AFFFFFF);
            List wrapDesc = this.cachedShortDescriptions.getOrDefault(job.id, Collections.emptyList());
            int dy = boxY + 7;
            for (int k = 0; k < Math.min(2, wrapDesc.size()); ++k) {
                this.drawScaledString(gui, (String)wrapDesc.get(k), boxX + 6, dy, 0.5f, -1906448);
                dy += 8;
            }
            int footerY = cy + cardH - 24;
            gui.fill(cx, footerY, cx + cardW, cy + cardH, 0x1F000000);
            gui.fill(cx, footerY, cx + cardW, footerY + 1, 0x12FFFFFF);
            this.drawScaledString(gui, "SALARIU ESTIMATIV", cx + 6, footerY + 3, 0.48f, -10193781);
            this.drawScaledString(gui, job.salary + " Lei / Ora", cx + 6, footerY + 11, 0.64f, job.isActive ? -15681151 : -10193781);
            int btnW = 54;
            int btnH = 14;
            int btnX = cx + cardW - btnW - 6;
            int btnY = cy + cardH - 19;
            boolean hoverBtn = mX >= btnX && mX <= btnX + btnW && mY >= btnY && mY <= btnY + btnH && mY >= 66 && mY <= 66 + visibleHeight;
            gui.fill(btnX, btnY, btnX + btnW, btnY + btnH, hoverBtn ? -10262799 : 576939761);
            this.renderThinBorder(gui, btnX, btnY, btnW, btnH, -10262799);
            this.drawCenteredScaledString(gui, "Detalii", btnX + btnW / 2, btnY + 4, 0.58f, hoverBtn ? -1 : -8286984);
            if (!isActive) {
                if (isLocked) {
                    gui.fill(cx, cy, cx + cardW, cy + cardH, -234156263);
                    this.drawCenteredScaledString(gui, "\ud83d\udd12 JOB BLOCAT", cx + cardW / 2, cy + cardH / 2 - 14, 0.65f, -770210);
                    this.drawCenteredScaledString(gui, job.hoursRequired + " ore necesare", cx + cardW / 2, cy + cardH / 2, 0.58f, -8286984);
                    int rem = job.hoursRequired - currentHours;
                    this.drawCenteredScaledString(gui, "Ramas: " + rem + " ore", cx + cardW / 2, cy + cardH / 2 + 12, 0.5f, -10193781);
                    int lockBtnY = cy + cardH - 19;
                    boolean hoverLockBtn = mX >= btnX && mX <= btnX + btnW && mY >= lockBtnY && mY <= lockBtnY + btnH && mY >= 66 && mY <= 66 + visibleHeight;
                    gui.fill(btnX, lockBtnY, btnX + btnW, lockBtnY + btnH, hoverLockBtn ? -10262799 : 576939761);
                    this.renderThinBorder(gui, btnX, lockBtnY, btnW, btnH, -10262799);
                    this.drawCenteredScaledString(gui, "Detalii", btnX + btnW / 2, lockBtnY + 4, 0.58f, hoverLockBtn ? -1 : -8286984);
                } else if (!job.isActive) {
                    gui.fill(cx, cy, cx + cardW, cy + cardH, -234156263);
                    this.drawCenteredScaledString(gui, "\u274c INACTIV", cx + cardW / 2, cy + cardH / 2 - 14, 0.65f, -1096636);
                    this.drawCenteredScaledString(gui, "In curand", cx + cardW / 2, cy + cardH / 2, 0.58f, -10193781);
                    int lockBtnY = cy + cardH - 19;
                    boolean hoverLockBtn = mX >= btnX && mX <= btnX + btnW && mY >= lockBtnY && mY <= lockBtnY + btnH && mY >= 66 && mY <= 66 + visibleHeight;
                    gui.fill(btnX, lockBtnY, btnX + btnW, lockBtnY + btnH, hoverLockBtn ? -10262799 : 576939761);
                    this.renderThinBorder(gui, btnX, lockBtnY, btnW, btnH, -10262799);
                    this.drawCenteredScaledString(gui, "Detalii", btnX + btnW / 2, lockBtnY + 4, 0.58f, hoverLockBtn ? -1 : -8286984);
                }
            }
            if (++col < colCount) continue;
            col = 0;
            ++row;
        }
        gui.disableScissor();
        if (this.maxScroll > 0.0f) {
            int trackY = 66;
            int trackH = visibleHeight;
            int barW = 4;
            int barX = 632;
            gui.fill(barX, trackY, barX + barW, trackY + trackH, 0x1AFFFFFF);
            int barH = (int)((float)trackH / ((float)trackH + this.maxScroll) * (float)trackH);
            if (barH < 15) {
                barH = 15;
            }
            int barY = trackY + (int)(this.scrollAmount / this.maxScroll * (float)(trackH - barH));
            gui.fill(barX, barY, barX + barW, barY + barH, -10262799);
        }
        if (this.sortDropdownOpen) {
            int optY = 62;
            int optH = 16;
            String[] options = new String[]{"Ore: Crescator", "Ore: Descrescator", "Salariu: Desc"};
            gui.fill(sortX, optY, sortX + sortW, optY + options.length * optH + 2, -99938535);
            this.renderThinBorder(gui, sortX, optY, sortW, options.length * optH + 2, -10262799);
            for (int k = 0; k < options.length; ++k) {
                int itemText;
                int itemY = optY + 1 + k * optH;
                boolean hoverItem = mX >= sortX && mX <= sortX + sortW && mY >= itemY && mY <= itemY + optH;
                int itemBg = hoverItem ? 576939761 : 0;
                int n3 = itemText = hoverItem ? -8286984 : -1;
                if (itemBg != 0) {
                    gui.fill(sortX + 1, itemY, sortX + sortW - 1, itemY + optH, itemBg);
                }
                this.drawScaledString(gui, options[k], sortX + 4, itemY + 5, 0.58f, itemText);
            }
        }
    }

    private void renderModal(GuiGraphics gui, int mX, int mY) {
        int actTextCol;
        String actText;
        int actBorder;
        int actBg;
        boolean hoverActBtn;
        boolean hoverGpsBtn;
        String catLabel;
        Job job = this.selectedJobForDetail;
        if (job == null) {
            return;
        }
        gui.pose().pushPose();
        gui.pose().translate(0.0f, 0.0f, 150.0f);
        int mw = 360;
        int mh = 280;
        int mx = 140;
        int my = 40;
        gui.fill(0, 0, 640, 360, -2063597568);
        gui.fill(mx, my, mx + mw, my + mh, -15788246);
        this.renderThinBorder(gui, mx, my, mw, mh, 0x26FFFFFF);
        this.fillGradientHorizontal(gui, mx, my, mx + mw, my + 50, job.fromColor, job.toColor);
        gui.fill(mx, my + 50, mx + mw, my + 51, 0x1AFFFFFF);
        boolean hoverClose = mX >= mx + mw - 20 && mX <= mx + mw - 6 && mY >= my + 6 && mY <= my + 20;
        gui.fill(mx + mw - 20, my + 6, mx + mw - 6, my + 20, hoverClose ? 0x40FFFFFF : 0x1AFFFFFF);
        this.drawCenteredScaledString(gui, "\u2716", mx + mw - 13, my + 10, 0.65f, -1);
        gui.fill(mx + 10, my + 9, mx + 42, my + 41, -15656921);
        this.renderThinBorder(gui, mx + 10, my + 9, 32, 32, 0x33FFFFFF);
        this.drawJobIcon(gui, job, mx + 26, my + 25, 1.2f, 22);
        String string = "illegal".equals(job.category) ? "ILEGAL" : (catLabel = "public".equals(job.category) ? "PUBLIC" : "LEGAL");
        int badgeColor = "illegal".equals(job.category) ? -1096636 : ("public".equals(job.category) ? -16337196 : -15681151);
        this.drawScaledString(gui, catLabel, mx + 48, my + 12, 0.44f, badgeColor);
        this.drawScaledString(gui, "\u00a7l" + job.title, mx + 48, my + 22, 1.15f, -1);
        int statsY = my + 54;
        gui.fill(mx + 10, statsY, mx + mw - 10, statsY + 32, -16051413);
        this.renderThinBorder(gui, mx + 10, statsY, mw - 20, 32, 0x1AFFFFFF);
        this.drawCenteredScaledString(gui, "SALARIU ESTIMATIV", mx + 70, statsY + 6, 0.58f, -10193781);
        this.drawCenteredScaledString(gui, job.salary + " Lei / Ora", mx + 70, statsY + 17, 0.72f, job.isActive ? -15681151 : -10193781);
        gui.fill(mx + 130, statsY + 4, mx + 131, statsY + 28, 0x1AFFFFFF);
        this.drawCenteredScaledString(gui, "ORE MINIM", mx + 180, statsY + 6, 0.58f, -10193781);
        this.drawCenteredScaledString(gui, job.hoursRequired + " ore", mx + 180, statsY + 17, 0.72f, -13058568);
        gui.fill(mx + 230, statsY + 4, mx + 231, statsY + 28, 0x1AFFFFFF);
        this.drawCenteredScaledString(gui, "DIFICULTATE", mx + 295, statsY + 6, 0.58f, -10193781);
        this.drawCenteredScaledString(gui, job.difficulty, mx + 295, statsY + 17, 0.72f, -8286984);
        int descY = my + 92;
        this.drawScaledString(gui, "DESCRIERE PROFIL OCUPATIONAL", mx + 10, descY, 0.58f, -10193781);
        List wrappedDesc = this.cachedFullDescriptions.getOrDefault(job.id, Collections.emptyList());
        int dy = descY + 11;
        for (int k = 0; k < Math.min(4, wrappedDesc.size()); ++k) {
            this.drawScaledString(gui, (String)wrappedDesc.get(k), mx + 10, dy, 0.64f, -3025445);
            dy += 10;
        }
        int tasksY = my + 148;
        this.drawScaledString(gui, "CE VA TREBUI SA FACI LA JOB?", mx + 10, tasksY, 0.58f, -10193781);
        int tCol = 0;
        int tRow = 0;
        for (int k = 0; k < Math.min(4, job.tasks.size()); ++k) {
            int tx = mx + 10 + tCol * 175;
            int ty = tasksY + 11 + tRow * 19;
            gui.fill(tx, ty, tx + 165, ty + 16, 0x10FFFFFF);
            this.renderThinBorder(gui, tx, ty, 165, 16, 0x12FFFFFF);
            gui.fill(tx + 2, ty + 2, tx + 14, ty + 14, 0x1EFFFFFF);
            this.renderThinBorder(gui, tx + 2, ty + 2, 12, 12, 0x22FFFFFF);
            this.drawCenteredScaledString(gui, String.valueOf(k + 1), tx + 8, ty + 5, 0.56f, -8286984);
            Object taskText = job.tasks.get(k);
            if ((float)this.font.width((String)taskText) * 0.56f > 144.0f) {
                while (((String)taskText).length() > 0 && (float)this.font.width((String)taskText + "...") * 0.56f > 144.0f) {
                    taskText = ((String)taskText).substring(0, ((String)taskText).length() - 1);
                }
                taskText = (String)taskText + "...";
            }
            this.drawScaledString(gui, (String)taskText, tx + 18, ty + 5, 0.56f, -1710101);
            if (++tCol < 2) continue;
            tCol = 0;
            ++tRow;
        }
        int locY = my + 198;
        gui.fill(mx + 10, locY, mx + mw - 10, locY + 30, 0xCFFFFFF);
        this.renderThinBorder(gui, mx + 10, locY, mw - 20, 30, 0x10FFFFFF);
        this.drawScaledString(gui, "\ud83d\uddfa LOCATIE START JOB (GPS)", mx + 14, locY + 4, 0.44f, -8286984);
        this.drawScaledString(gui, job.location, mx + 14, locY + 14, 0.52f, -1710101);
        boolean isGpsActive = ClientAccess.activeGPSWaypoint != null && ClientAccess.activeGPSWaypoint.id() == -999 && ClientAccess.activeGPSWaypoint.name().equals(job.title);
        int gpsBtnW = 74;
        int gpsBtnX = mx + mw - gpsBtnW - 12;
        boolean bl = hoverGpsBtn = mX >= gpsBtnX && mX <= gpsBtnX + gpsBtnW && mY >= locY + 6 && mY <= locY + 24;
        if (job.isActive) {
            int btnBorder;
            int btnBg = isGpsActive ? (hoverGpsBtn ? -1096636 : 586105924) : (hoverGpsBtn ? -10262799 : 509830897);
            int n = btnBorder = isGpsActive ? -1096636 : -10262799;
            int btnTextCol = isGpsActive ? (hoverGpsBtn ? -1 : -1096636) : (hoverGpsBtn ? -1 : -8286984);
            String btnText = isGpsActive ? "Dezactiv. GPS" : "Activeaza GPS";
            gui.fill(gpsBtnX, locY + 6, gpsBtnX + gpsBtnW, locY + 24, btnBg);
            this.renderThinBorder(gui, gpsBtnX, locY + 6, gpsBtnW, 18, btnBorder);
            this.drawCenteredScaledString(gui, btnText, gpsBtnX + gpsBtnW / 2, locY + 12, 0.54f, btnTextCol);
        } else {
            gui.fill(gpsBtnX, locY + 6, gpsBtnX + gpsBtnW, locY + 24, 0x1AFFFFFF);
            this.renderThinBorder(gui, gpsBtnX, locY + 6, gpsBtnW, 18, 0xDFFFFFF);
            this.drawCenteredScaledString(gui, "Inactiv", gpsBtnX + gpsBtnW / 2, locY + 12, 0.54f, -10193781);
        }
        int footerY = my + mh - 36;
        gui.fill(mx, footerY, mx + mw, mx + mh, 0x22000000);
        gui.fill(mx, footerY, mx + mw, footerY + 1, 0x1AFFFFFF);
        boolean isLocked = currentHours < job.hoursRequired;
        boolean isActive = job.id.equals(activeJobId);
        Object statusText = isActive ? "\u00a7a\ud83d\udfe2 Profesezi in prezent. \u00a7fAcesta e jobul tau." : (!job.isActive ? "\u00a7c\u274c Indisponibil. \u00a7fAcest job este inactiv." : (isLocked ? "\u00a7c\ud83d\udd12 Blocat. \u00a7fNecesita " + job.hoursRequired + "h (ai " + currentHours + "h)." : "\u00a7a\ud83d\udd13 Deblocat. \u00a7fEsti eligibil pentru angajare."));
        this.drawCenteredScaledString(gui, (String)statusText, 245, footerY + 15, 0.6f, -1710101);
        int closeBtnX = mx + mw - 150;
        int closeBtnY = footerY + 8;
        boolean hoverCloseBtn = mX >= closeBtnX && mX <= closeBtnX + 65 && mY >= closeBtnY && mY <= closeBtnY + 20;
        gui.fill(closeBtnX, closeBtnY, closeBtnX + 65, closeBtnY + 20, hoverCloseBtn ? 0x22FFFFFF : 0x12FFFFFF);
        this.renderThinBorder(gui, closeBtnX, closeBtnY, 65, 20, 0x22FFFFFF);
        this.drawCenteredScaledString(gui, "Inchide", closeBtnX + 32, closeBtnY + 7, 0.66f, -1);
        int actBtnX = mx + mw - 80;
        int actBtnY = footerY + 8;
        boolean bl2 = hoverActBtn = mX >= actBtnX && mX <= actBtnX + 75 && mY >= actBtnY && mY <= actBtnY + 20;
        if (isActive) {
            actBg = hoverActBtn ? -1096636 : 653214788;
            actBorder = -1096636;
            actText = "Demisie";
            actTextCol = hoverActBtn ? -1 : -1096636;
        } else if (!job.isActive) {
            actBg = 0x1AFFFFFF;
            actBorder = 0x8FFFFFF;
            actText = "Inactiv";
            actTextCol = -10193781;
            hoverActBtn = false;
        } else if (isLocked) {
            actBg = 0x1AFFFFFF;
            actBorder = 0x8FFFFFF;
            actText = "Blocat";
            actTextCol = -10193781;
            hoverActBtn = false;
        } else {
            actBg = hoverActBtn ? -15681151 : 638630273;
            actBorder = -15681151;
            actText = "Angajare";
            actTextCol = hoverActBtn ? -1 : -13315175;
        }
        gui.fill(actBtnX, actBtnY, actBtnX + 75, actBtnY + 20, actBg);
        this.renderThinBorder(gui, actBtnX, actBtnY, 75, 20, actBorder);
        this.drawCenteredScaledString(gui, actText, actBtnX + 37, actBtnY + 7, 0.66f, actTextCol);
        gui.pose().popPose();
    }

    private void renderNotification(GuiGraphics gui, long now) {
        long elapsed = now - this.toastStartTime;
        if (elapsed > 4000L) {
            this.toastActive = false;
            return;
        }
        int notifY = 12;
        int notifW = 168;
        int notifH = 34;
        int notifX = 460;
        if (elapsed < 250L) {
            notifX = 460 + (int)((float)(250L - elapsed) * 0.8f);
        } else if (elapsed > 3750L) {
            notifX = 460 + (int)((float)(elapsed - 3750L) * 0.8f);
        }
        int accentCol = -10262799;
        if (this.toastType.equals("success")) {
            accentCol = -15681151;
        } else if (this.toastType.equals("error")) {
            accentCol = -1096636;
        } else if (this.toastType.equals("info")) {
            accentCol = -15817239;
        }
        gui.fill(notifX, notifY, notifX + notifW, notifY + notifH, -301265127);
        this.renderThinBorder(gui, notifX, notifY, notifW, notifH, 0x1AFFFFFF);
        gui.fill(notifX, notifY + 1, notifX + 3, notifY + notifH - 1, accentCol);
        this.drawScaledString(gui, this.toastTitle, notifX + 10, notifY + 6, 0.65f, accentCol);
        this.drawScaledString(gui, this.toastMessage, notifX + 10, notifY + 18, 0.5f, -7035976);
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            float scaleX = (float)this.width / 640.0f;
            float scaleY = (float)this.height / 360.0f;
            int mX = (int)(mouseX / (double)scaleX);
            int mY = (int)(mouseY / (double)scaleY);
            if (this.sortDropdownOpen && (mX < 346 || mX > 426 || mY < 46 || mY > 120)) {
                this.sortDropdownOpen = false;
            }
            if (this.selectedJobForDetail != null) {
                int mw = 360;
                int mh = 280;
                int mx = 140;
                int my = 40;
                if (mX >= mx + mw - 20 && mX <= mx + mw - 6 && mY >= my + 6 && mY <= my + 20) {
                    this.selectedJobForDetail = null;
                    this.playClickSound();
                    return true;
                }
                int locY = my + 198;
                int gpsBtnW = 74;
                int gpsBtnX = mx + mw - gpsBtnW - 12;
                if (mX >= gpsBtnX && mX <= gpsBtnX + gpsBtnW && mY >= locY + 6 && mY <= locY + 24) {
                    if (this.selectedJobForDetail.isActive) {
                        boolean isGpsActive;
                        boolean bl = isGpsActive = ClientAccess.activeGPSWaypoint != null && ClientAccess.activeGPSWaypoint.id() == -999 && ClientAccess.activeGPSWaypoint.name().equals(this.selectedJobForDetail.title);
                        if (isGpsActive) {
                            this.playClickSound();
                            ClientAccess.setGPSWaypoint(null);
                            this.triggerNotification("GPS Dezactivat!", "Traseul catre job a fost anulat.", "info");
                        } else {
                            this.playSuccessSound();
                            ModNetwork.sendToServer(new PacketRequestJobGPS(this.selectedJobForDetail.id));
                        }
                    } else {
                        this.playErrorSound();
                        this.triggerNotification("GPS Indisponibil!", "Acest job este inactiv.", "error");
                    }
                    return true;
                }
                int footerY = my + mh - 36;
                int closeBtnX = mx + mw - 150;
                int actBtnX = mx + mw - 80;
                int btnY = footerY + 8;
                int btnH = 20;
                if (mX >= closeBtnX && mX <= closeBtnX + 65 && mY >= btnY && mY <= btnY + btnH) {
                    this.selectedJobForDetail = null;
                    this.playClickSound();
                    return true;
                }
                if (mX >= actBtnX && mX <= actBtnX + 75 && mY >= btnY && mY <= btnY + btnH) {
                    boolean isLocked = currentHours < this.selectedJobForDetail.hoursRequired;
                    boolean isActive = this.selectedJobForDetail.id.equals(activeJobId);
                    boolean isJobImplemented = this.selectedJobForDetail.isActive;
                    if (isActive) {
                        this.playClickSound();
                        ModNetwork.sendToServer(new PacketRequestJobAction(this.selectedJobForDetail.id, 0));
                        this.selectedJobForDetail = null;
                    } else if (!isJobImplemented) {
                        this.playErrorSound();
                        this.triggerNotification("Job Inactiv!", "Acest job este inactiv momentan.", "error");
                    } else if (isLocked) {
                        this.playErrorSound();
                        this.triggerNotification("Job Blocat!", "Nu ai destule ore pentru acest job.", "error");
                    } else if (activeJobId != null) {
                        this.playErrorSound();
                        this.triggerNotification("Licenta Activa!", "Ai deja o licenta activa! Demisioneaza intai.", "error");
                    } else {
                        this.playSuccessSound();
                        ModNetwork.sendToServer(new PacketRequestJobAction(this.selectedJobForDetail.id, 1));
                        this.selectedJobForDetail = null;
                    }
                    return true;
                }
                if (mX < mx || mX > mx + mw || mY < my || mY > my + mh) {
                    this.selectedJobForDetail = null;
                    this.playClickSound();
                    return true;
                }
                return true;
            }
            for (int i = 0; i < 4; ++i) {
                int cy = 52 + i * 24;
                if (mX < 6 || mX > 114 || mY < cy || mY > cy + 20) continue;
                this.currentCategory = (new String[]{"all", "legal", "illegal", "public"})[i];
                this.scrollAmount = 0.0f;
                this.targetScrollAmount = 0.0f;
                this.catPressOffsets[i] = 1.5f;
                this.updateFilteredJobs();
                this.playClickSound();
                return true;
            }
            if (mX >= 130 && mX <= 230 && mY >= 46 && mY <= 62) {
                this.searchFocused = true;
                this.playClickSound();
                return true;
            }
            this.searchFocused = false;
            int nuiX = 240;
            int nuiY = 46;
            int nuiW = 96;
            if (mX >= nuiX && mX <= nuiX + nuiW && mY >= nuiY && mY <= nuiY + 16) {
                this.gtaBgActive = !this.gtaBgActive;
                this.playClickSound();
                return true;
            }
            int sortX = 346;
            int sortY = 46;
            if (mX >= sortX && mX <= sortX + 80 && mY >= sortY && mY <= sortY + 16) {
                this.sortDropdownOpen = !this.sortDropdownOpen;
                this.playClickSound();
                return true;
            }
            if (adminMode) {
                int admX = 540;
                int admY = 46;
                int admW = 92;
                if (mX >= admX && mX <= admX + admW && mY >= admY && mY <= admY + 16) {
                    this.playClickSound();
                    Minecraft.getInstance().setScreen((Screen)new JobsAdminScreen());
                    return true;
                }
            }
            if (this.sortDropdownOpen) {
                int optY = 62;
                int optH = 16;
                String[] optionKeys = new String[]{"hours-asc", "hours-desc", "salary-desc"};
                for (int k = 0; k < optionKeys.length; ++k) {
                    int itemY = optY + 1 + k * optH;
                    if (mX < sortX || mX > sortX + 80 || mY < itemY || mY > itemY + optH) continue;
                    this.sortBy = optionKeys[k];
                    this.sortDropdownOpen = false;
                    this.updateFilteredJobs();
                    this.playClickSound();
                    return true;
                }
            }
            List<Job> filteredJobs = this.getFilteredAndSortedJobs();
            int spacing = 8;
            int visibleHeight = 284;
            int colCount = 3;
            int cardW = 160;
            int cardH = 138;
            int gridStartX = 128;
            int col = 0;
            int row = 0;
            for (int i = 0; i < filteredJobs.size(); ++i) {
                int cx = gridStartX + col * (cardW + spacing);
                int cy = 66 + row * (cardH + spacing) - (int)this.scrollAmount;
                if (mX >= cx && mX <= cx + cardW && mY >= cy && mY <= cy + cardH && mY >= 66 && mY <= 66 + visibleHeight) {
                    this.selectedJobForDetail = filteredJobs.get(i);
                    this.playClickSound();
                    return true;
                }
                if (++col < colCount) continue;
                col = 0;
                ++row;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        return super.mouseReleased(mouseX, mouseY, button);
    }

    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        float scaleX = (float)this.width / 640.0f;
        float scaleY = (float)this.height / 360.0f;
        int mX = (int)(mouseX / (double)scaleX);
        int mY = (int)(mouseY / (double)scaleY);
        int sidebarW = 120;
        int spacing = 8;
        int visibleHeight = 284;
        int cardH = 138;
        if (mX >= sidebarW && mX <= 640 && mY >= 66 && mY <= 66 + visibleHeight) {
            if (delta < 0.0) {
                this.targetScrollAmount += (float)(cardH + spacing);
            } else if (delta > 0.0) {
                this.targetScrollAmount -= (float)(cardH + spacing);
            }
            this.targetScrollAmount = Mth.clamp((float)this.targetScrollAmount, (float)0.0f, (float)this.maxScroll);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 259 && this.searchFocused) {
            if (!this.searchQuery.isEmpty()) {
                this.searchQuery = this.searchQuery.substring(0, this.searchQuery.length() - 1);
                this.scrollAmount = 0.0f;
                this.targetScrollAmount = 0.0f;
                this.updateFilteredJobs();
            }
            return true;
        }
        if ((keyCode == 257 || keyCode == 335) && this.searchFocused) {
            this.searchFocused = false;
            return true;
        }
        if (keyCode == 256) {
            if (this.searchFocused) {
                this.searchFocused = false;
                return true;
            }
            if (this.selectedJobForDetail != null) {
                this.selectedJobForDetail = null;
                this.playClickSound();
                return true;
            }
            this.onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    public boolean charTyped(char codePoint, int modifiers) {
        if (this.searchFocused && this.searchQuery.length() < 20) {
            this.searchQuery = this.searchQuery + codePoint;
            this.scrollAmount = 0.0f;
            this.targetScrollAmount = 0.0f;
            this.updateFilteredJobs();
            return true;
        }
        return super.charTyped(codePoint, modifiers);
    }

    private void drawScaledString(GuiGraphics gui, String text, int x, int y, float scale, int color) {
        this.drawScaledString(gui, text, x, y, scale, color, false);
    }

    private void drawScaledString(GuiGraphics gui, String text, int x, int y, float scale, int color, boolean shadow) {
        gui.pose().pushPose();
        gui.pose().translate((float)x, (float)y, 0.0f);
        gui.pose().scale(scale, scale, 1.0f);
        gui.drawString(this.font, text, 0, 0, color, shadow);
        gui.pose().popPose();
    }

    private void drawCenteredScaledString(GuiGraphics gui, String text, int cx, int y, float scale, int color) {
        this.drawCenteredScaledString(gui, text, cx, y, scale, color, false);
    }

    private void drawCenteredScaledString(GuiGraphics gui, String text, int cx, int y, float scale, int color, boolean shadow) {
        gui.pose().pushPose();
        int width = (int)((float)this.font.width(text) * scale);
        gui.pose().translate((float)cx - (float)width / 2.0f, (float)y, 0.0f);
        gui.pose().scale(scale, scale, 1.0f);
        gui.drawString(this.font, text, 0, 0, color, shadow);
        gui.pose().popPose();
    }

    public static ResourceLocation getCorrectIconLocation(String iconPath) {
        if (iconPath == null || iconPath.isEmpty()) {
            return new ResourceLocation("egk", "textures/item/icons/slot_75.png");
        }
        if (iconPath.contains("builder_hammer")) {
            return new ResourceLocation("egk", "textures/item/icons/constructor.png");
        }
        ResourceLocation loc = iconPath.contains(":") ? new ResourceLocation(iconPath) : new ResourceLocation("egk", (String)(iconPath.endsWith(".png") ? "textures/item/icons/" + iconPath : iconPath));
        if (loc.getPath().contains("textures/item/icons/") && !loc.getNamespace().equals("egk")) {
            return new ResourceLocation("egk", loc.getPath());
        }
        if (!loc.getPath().contains("textures/")) {
            return new ResourceLocation("egk", "textures/item/icons/" + loc.getPath());
        }
        return loc;
    }

    private void drawIcon(GuiGraphics gui, String iconPath, int centerX, int centerY, float textScale, int iconSize, int fallbackColor, boolean shadow) {
        if (iconPath.contains(":") || iconPath.endsWith(".png")) {
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            int x = centerX - iconSize / 2;
            int y = centerY - iconSize / 2;
            gui.blit(JobsScreen.getCorrectIconLocation(iconPath), x, y, 0.0f, 0.0f, iconSize, iconSize, iconSize, iconSize);
            RenderSystem.disableBlend();
        } else {
            int textY = centerY - (int)(9.0f * textScale / 2.0f);
            this.drawCenteredScaledString(gui, iconPath, centerX, textY, textScale, fallbackColor, shadow);
        }
    }

    private void drawJobIcon(GuiGraphics gui, Job job, int centerX, int centerY, float textScale, int iconSize) {
        if ("sudor".equals(job.id)) {
            gui.renderFakeItem(new ItemStack((ItemLike)ModItems.WELDING_MASK.get()), centerX - 8, centerY - 8);
        } else {
            this.drawIcon(gui, job.icon, centerX, centerY, textScale * 2.0f, iconSize, job.fromColor, true);
        }
    }

    private void renderThinBorder(GuiGraphics gui, int x, int y, int w, int h, int color) {
        gui.fill(x, y, x + w, y + 1, color);
        gui.fill(x, y + h - 1, x + w, y + h, color);
        gui.fill(x, y, x + 1, y + h, color);
        gui.fill(x + w - 1, y, x + w, y + h, color);
    }

    private void drawRadialGlow(GuiGraphics gui, float cx, float cy, float radius, int color) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder buffer = tesselator.getBuilder();
        buffer.begin(VertexFormat.Mode.TRIANGLE_FAN, DefaultVertexFormat.POSITION_COLOR);
        Matrix4f matrix = gui.pose().last().pose();
        float alpha = (float)(color >> 24 & 0xFF) / 255.0f;
        float red = (float)(color >> 16 & 0xFF) / 255.0f;
        float green = (float)(color >> 8 & 0xFF) / 255.0f;
        float blue = (float)(color & 0xFF) / 255.0f;
        buffer.vertex(matrix, cx, cy, 0.0f).color(red, green, blue, alpha).endVertex();
        int steps = 24;
        for (int i = 0; i <= steps; ++i) {
            float angle = (float)((double)(i * 2) * Math.PI / (double)steps);
            float x = cx + (float)Math.cos(angle) * radius;
            float y = cy + (float)Math.sin(angle) * radius;
            buffer.vertex(matrix, x, y, 0.0f).color(red, green, blue, 0.0f).endVertex();
        }
        tesselator.end();
        RenderSystem.disableBlend();
    }

    private void fillGradientVertical(GuiGraphics gui, int x1, int y1, int x2, int y2, int colorTop, int colorBottom) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder buffer = tesselator.getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        Matrix4f matrix = gui.pose().last().pose();
        float aT = (float)(colorTop >> 24 & 0xFF) / 255.0f;
        float rT = (float)(colorTop >> 16 & 0xFF) / 255.0f;
        float gT = (float)(colorTop >> 8 & 0xFF) / 255.0f;
        float bT = (float)(colorTop & 0xFF) / 255.0f;
        float aB = (float)(colorBottom >> 24 & 0xFF) / 255.0f;
        float rB = (float)(colorBottom >> 16 & 0xFF) / 255.0f;
        float gB = (float)(colorBottom >> 8 & 0xFF) / 255.0f;
        float bB = (float)(colorBottom & 0xFF) / 255.0f;
        buffer.vertex(matrix, (float)x2, (float)y1, 0.0f).color(rT, gT, bT, aT).endVertex();
        buffer.vertex(matrix, (float)x1, (float)y1, 0.0f).color(rT, gT, bT, aT).endVertex();
        buffer.vertex(matrix, (float)x1, (float)y2, 0.0f).color(rB, gB, bB, aB).endVertex();
        buffer.vertex(matrix, (float)x2, (float)y2, 0.0f).color(rB, gB, bB, aB).endVertex();
        tesselator.end();
        RenderSystem.disableBlend();
    }

    private void fillGradientHorizontal(GuiGraphics gui, int x1, int y1, int x2, int y2, int colorLeft, int colorRight) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder buffer = tesselator.getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        Matrix4f matrix = gui.pose().last().pose();
        float aL = (float)(colorLeft >> 24 & 0xFF) / 255.0f;
        float rL = (float)(colorLeft >> 16 & 0xFF) / 255.0f;
        float gL = (float)(colorLeft >> 8 & 0xFF) / 255.0f;
        float bL = (float)(colorLeft & 0xFF) / 255.0f;
        float aR = (float)(colorRight >> 24 & 0xFF) / 255.0f;
        float rR = (float)(colorRight >> 16 & 0xFF) / 255.0f;
        float gR = (float)(colorRight >> 8 & 0xFF) / 255.0f;
        float bR = (float)(colorRight & 0xFF) / 255.0f;
        buffer.vertex(matrix, (float)x2, (float)y1, 0.0f).color(rR, gR, bR, aR).endVertex();
        buffer.vertex(matrix, (float)x1, (float)y1, 0.0f).color(rL, gL, bL, aL).endVertex();
        buffer.vertex(matrix, (float)x1, (float)y2, 0.0f).color(rL, gL, bL, aL).endVertex();
        buffer.vertex(matrix, (float)x2, (float)y2, 0.0f).color(rR, gR, bR, aR).endVertex();
        tesselator.end();
        RenderSystem.disableBlend();
    }

    private List<String> wrapText(String text, int maxTextWidth, float scale) {
        ArrayList<String> wrappedLines = new ArrayList<String>();
        String[] words = text.split(" ");
        StringBuilder currentLine = new StringBuilder();
        for (String word : words) {
            String tempLine;
            String string = tempLine = currentLine.length() == 0 ? word : String.valueOf(currentLine) + " " + word;
            if ((float)this.font.width(tempLine) * scale > (float)maxTextWidth) {
                wrappedLines.add(currentLine.toString());
                currentLine = new StringBuilder(word);
                continue;
            }
            currentLine.append(currentLine.length() == 0 ? "" : " ").append(word);
        }
        if (currentLine.length() > 0) {
            wrappedLines.add(currentLine.toString());
        }
        return wrappedLines;
    }
}
