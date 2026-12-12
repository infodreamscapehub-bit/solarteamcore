package ro.solarstudios.flowcity.egk.jobs.core.client.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraftforge.fml.ModList;
import ro.solarstudios.flowcity.egk.jobs.core.client.JobsScreen;
import ro.solarstudios.flowcity.egk.jobs.core.model.Job;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.core.network.packet.PacketUpdateJobConfig;
import org.joml.Matrix4f;

public class JobsAdminScreen
extends Screen {
    private static final float VIRTUAL_WIDTH = 640.0f;
    private static final float VIRTUAL_HEIGHT = 360.0f;
    private Job selectedJob = null;
    private EditBox salaryEdit;
    private EditBox hoursEdit;
    private EditBox locationEdit;
    private EditBox commandInput;
    private EditBox shortDescEdit;
    private EditBox fullDescEdit;
    private EditBox licenseEdit;
    private boolean tempActive = true;
    private String tempDifficulty = "Usor";
    private List<String> tempAddCmds = new ArrayList<String>();
    private List<String> tempRemoveCmds = new ArrayList<String>();
    private boolean viewingAddCommands = true;
    private float commandsScroll = 0.0f;
    private float commandsMaxScroll = 0.0f;
    private float scrollAmount = 0.0f;
    private float maxScroll = 0.0f;

    public JobsAdminScreen() {
        super((Component)Component.literal((String)"Jobs Admin Panel"));
        if (!JobsScreen.JOBS.isEmpty()) {
            this.selectedJob = JobsScreen.JOBS.get(0);
        }
    }

    protected void init() {
        super.init();
        this.clearWidgets();
        float scaleX = (float)this.width / 640.0f;
        float scaleY = (float)this.height / 360.0f;
        int formW = (int)(200.0f * scaleX);
        int inputH = (int)(16.0f * scaleY);
        this.salaryEdit = new EditBox(this.font, (int)(190.0f * scaleX), (int)(92.0f * scaleY), formW, inputH, (Component)Component.literal((String)"Salariu"));
        this.salaryEdit.setMaxLength(16);
        this.addRenderableWidget((GuiEventListener)this.salaryEdit);
        this.hoursEdit = new EditBox(this.font, (int)(190.0f * scaleX), (int)(127.0f * scaleY), formW, inputH, (Component)Component.literal((String)"Ore"));
        this.hoursEdit.setMaxLength(4);
        this.addRenderableWidget((GuiEventListener)this.hoursEdit);
        this.locationEdit = new EditBox(this.font, (int)(190.0f * scaleX), (int)(162.0f * scaleY), formW, inputH, (Component)Component.literal((String)"Locatie"));
        this.locationEdit.setMaxLength(64);
        this.addRenderableWidget((GuiEventListener)this.locationEdit);
        this.shortDescEdit = new EditBox(this.font, (int)(190.0f * scaleX), (int)(197.0f * scaleY), formW, inputH, (Component)Component.literal((String)"Scurta"));
        this.shortDescEdit.setMaxLength(1024);
        this.addRenderableWidget((GuiEventListener)this.shortDescEdit);
        this.fullDescEdit = new EditBox(this.font, (int)(410.0f * scaleX), (int)(197.0f * scaleY), formW, inputH, (Component)Component.literal((String)"Lunga"));
        this.fullDescEdit.setMaxLength(4096);
        this.addRenderableWidget((GuiEventListener)this.fullDescEdit);
        this.licenseEdit = new EditBox(this.font, (int)(410.0f * scaleX), (int)(162.0f * scaleY), formW, inputH, (Component)Component.literal((String)"Licenta"));
        this.licenseEdit.setMaxLength(256);
        this.addRenderableWidget((GuiEventListener)this.licenseEdit);
        this.commandInput = new EditBox(this.font, (int)(410.0f * scaleX), (int)(240.0f * scaleY), (int)(130.0f * scaleX), inputH, (Component)Component.literal((String)"Comanda"));
        this.commandInput.setMaxLength(256);
        this.addRenderableWidget((GuiEventListener)this.commandInput);
        if (this.selectedJob != null) {
            this.selectJob(this.selectedJob);
        }
    }

    private void selectJob(Job job) {
        this.selectedJob = job;
        if (job != null) {
            this.salaryEdit.setValue(job.salary);
            this.hoursEdit.setValue(String.valueOf(job.hoursRequired));
            this.locationEdit.setValue(job.location != null ? job.location : "");
            this.shortDescEdit.setValue(job.shortDesc != null ? job.shortDesc : "");
            this.fullDescEdit.setValue(job.fullDesc != null ? job.fullDesc : "");
            this.licenseEdit.setValue(job.requiredLicense != null ? job.requiredLicense : "");
            this.tempActive = job.isActive;
            this.tempDifficulty = job.difficulty;
            this.tempAddCmds = new ArrayList<String>(job.onLicenseAddCommands != null ? job.onLicenseAddCommands : new ArrayList());
            this.tempRemoveCmds = new ArrayList<String>(job.onLicenseRemoveCommands != null ? job.onLicenseRemoveCommands : new ArrayList());
            this.commandInput.setValue("");
            this.commandsScroll = 0.0f;
        }
    }

    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        float scaleX = (float)this.width / 640.0f;
        float scaleY = (float)this.height / 360.0f;
        int virtualMouseX = (int)((float)mouseX / scaleX);
        int virtualMouseY = (int)((float)mouseY / scaleY);
        this.fillGradientVertical(guiGraphics, 0, 0, this.width, this.height, -16052455, -14804149);
        guiGraphics.pose().pushPose();
        guiGraphics.pose().scale(scaleX, scaleY, 1.0f);
        guiGraphics.fill(0, 0, 160, 360, -352188905);
        guiGraphics.fill(160, 0, 640, 360, -837871830);
        guiGraphics.fill(160, 0, 161, 360, 0x1AFFFFFF);
        String modVersion = ModList.get().getModContainerById("ejobs").map(c -> c.getModInfo().getVersion().toString()).orElse("1.0.0");
        this.drawScaledString(guiGraphics, "\u00a7l\u2699 ADMIN JOBS", 14, 11, 0.95f, -1096636);
        this.drawScaledString(guiGraphics, "Configurare Licente " + modVersion, 14, 23, 0.5f, -7035976);
        this.renderSidebarJobs(guiGraphics, virtualMouseX, virtualMouseY);
        if (this.selectedJob != null) {
            this.renderEditorForm(guiGraphics, virtualMouseX, virtualMouseY);
        }
        guiGraphics.pose().popPose();
        if (this.selectedJob == null) {
            this.salaryEdit.visible = false;
            this.hoursEdit.visible = false;
            this.locationEdit.visible = false;
            this.commandInput.visible = false;
            this.shortDescEdit.visible = false;
            this.fullDescEdit.visible = false;
            this.licenseEdit.visible = false;
        } else {
            this.salaryEdit.visible = true;
            this.hoursEdit.visible = true;
            this.locationEdit.visible = true;
            this.commandInput.visible = true;
            this.shortDescEdit.visible = true;
            this.fullDescEdit.visible = true;
            this.licenseEdit.visible = true;
        }
        super.render(guiGraphics, mouseX, mouseY, partialTick);
    }

    private void renderSidebarJobs(GuiGraphics gui, int mX, int mY) {
        int listStartY = 45;
        int itemH = 26;
        int visibleH = 300;
        List<Job> jobs = JobsScreen.JOBS;
        this.maxScroll = Math.max(0, jobs.size() * itemH - visibleH);
        if (this.scrollAmount > this.maxScroll) {
            this.scrollAmount = this.maxScroll;
        }
        double scaleY = (double)Minecraft.getInstance().getWindow().getHeight() / 360.0;
        int scissorY = (int)((double)(360.0f - (float)listStartY - (float)visibleH) * scaleY);
        int scissorH = (int)((double)visibleH * scaleY);
        int scissorX = 0;
        int scissorW = (int)(160.0 * ((double)Minecraft.getInstance().getWindow().getWidth() / 640.0));
        RenderSystem.enableScissor((int)scissorX, (int)scissorY, (int)scissorW, (int)scissorH);
        for (int i = 0; i < jobs.size(); ++i) {
            int bgCol;
            boolean isHover;
            Job job = jobs.get(i);
            int cy = listStartY + i * itemH - (int)this.scrollAmount;
            boolean isSelected = this.selectedJob == job;
            boolean bl = isHover = mX >= 8 && mX <= 152 && mY >= cy && mY <= cy + itemH - 2 && mY >= listStartY && mY <= listStartY + visibleH;
            int n = isSelected ? 586105924 : (bgCol = isHover ? 0x1AFFFFFF : 0);
            int borderCol = isSelected ? 1089422404 : (isHover ? 0x10FFFFFF : 0);
            int textCol = job.isActive ? -1 : -7035976;
            gui.fill(8, cy, 152, cy + itemH - 2, bgCol);
            if (borderCol != 0) {
                this.renderThinBorder(gui, 8, cy, 144, itemH - 2, borderCol);
            }
            if (job.icon.contains(":") || job.icon.endsWith(".png")) {
                RenderSystem.enableBlend();
                RenderSystem.defaultBlendFunc();
                float titleW = (float)this.font.width(job.title) * 0.65f;
                float totalW = 16.0f + titleW;
                float startX = 80.0f - totalW / 2.0f;
                gui.blit(JobsScreen.getCorrectIconLocation(job.icon), (int)startX, cy + 3, 0.0f, 0.0f, 12, 12, 12, 12);
                RenderSystem.disableBlend();
                this.drawScaledString(gui, job.title, (int)(startX + 16.0f), cy + 6, 0.65f, textCol);
            } else {
                String text = job.icon + "  " + job.title;
                this.drawCenteredScaledString(gui, text, 80, cy + 6, 0.65f, textCol);
            }
            if (job.isActive) {
                gui.fill(145, cy + 9, 148, cy + 15, -15681151);
                continue;
            }
            gui.fill(145, cy + 9, 148, cy + 15, -1096636);
        }
        RenderSystem.disableScissor();
    }

    private void renderEditorForm(GuiGraphics gui, int mX, int mY) {
        int activeTextCol;
        gui.fill(180, 20, 620, 75, 0x1AFFFFFF);
        this.renderThinBorder(gui, 180, 20, 440, 55, 0x1AFFFFFF);
        this.drawRadialGlow(gui, 210.0f, 47.0f, 40.0f, this.selectedJob.fromColor & 0xFFFFFF | 0x22000000);
        if (this.selectedJob.icon.contains(":") || this.selectedJob.icon.endsWith(".png")) {
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            gui.blit(JobsScreen.getCorrectIconLocation(this.selectedJob.icon), 195, 30, 0.0f, 0.0f, 20, 20, 20, 20);
            RenderSystem.disableBlend();
        } else {
            this.drawScaledString(gui, this.selectedJob.icon, 195, 27, 3.6f, this.selectedJob.fromColor, true);
        }
        this.drawScaledString(gui, this.selectedJob.title.toUpperCase(), 235, 32, 0.9f, -1);
        this.drawScaledString(gui, "ID Job: " + this.selectedJob.id + " | Categorie: " + this.selectedJob.category, 235, 46, 0.52f, -7035976);
        this.drawScaledString(gui, "SALARIU ESTIMATIV ($)", 190, 80, 0.52f, -7035976);
        this.drawScaledString(gui, "ORE MINIME NECESARE", 190, 115, 0.52f, -7035976);
        this.drawScaledString(gui, "LOCATIE DE INCEPUT", 190, 150, 0.52f, -7035976);
        this.drawScaledString(gui, "DESCRIERE SCURTA", 190, 185, 0.52f, -7035976);
        this.drawScaledString(gui, "DIFICULTATE JOB (CLICK PENTRU CICLU)", 410, 80, 0.52f, -7035976);
        boolean isDiffHover = mX >= 410 && mX <= 610 && mY >= 92 && mY <= 108;
        int diffBg = isDiffHover ? 778266353 : 0x1AFFFFFF;
        gui.fill(410, 92, 610, 108, diffBg);
        this.renderThinBorder(gui, 410, 92, 200, 16, 0x33FFFFFF);
        this.drawCenteredScaledString(gui, this.tempDifficulty.toUpperCase(), 510, 96, 0.6f, -8286984);
        this.drawScaledString(gui, "STATUS LICENTA / ANGAJARE", 410, 115, 0.52f, -7035976);
        boolean isActiveHover = mX >= 410 && mX <= 610 && mY >= 127 && mY <= 143;
        int activeBg = this.tempActive ? 571521409 : 586105924;
        int activeBorder = this.tempActive ? 1611708801 : 1626293316;
        int n = activeTextCol = this.tempActive ? -13315175 : -495247;
        if (isActiveHover) {
            activeBg = this.tempActive ? 1041283457 : 1055867972;
        }
        gui.fill(410, 127, 610, 143, activeBg);
        this.renderThinBorder(gui, 410, 127, 200, 16, activeBorder);
        this.drawCenteredScaledString(gui, this.tempActive ? "ACTIV (ANGAJARE PORNESTE)" : "INACTIV (COMING SOON)", 510, 131, 0.54f, activeTextCol);
        this.drawScaledString(gui, "PERMISIUNE (LICENTA)", 410, 150, 0.52f, -7035976);
        this.drawScaledString(gui, "DESCRIERE LUNGA", 410, 185, 0.52f, -7035976);
        int cmdAreaX = 190;
        int cmdAreaY = 235;
        int cmdAreaW = 200;
        int cmdAreaH = 65;
        gui.fill(cmdAreaX, cmdAreaY, cmdAreaX + cmdAreaW, cmdAreaY + cmdAreaH, 0x1AFFFFFF);
        this.renderThinBorder(gui, cmdAreaX, cmdAreaY, cmdAreaW, cmdAreaH, 0x33FFFFFF);
        boolean isAddHover = mX >= cmdAreaX && mX <= cmdAreaX + cmdAreaW / 2 && mY >= cmdAreaY - 12 && mY <= cmdAreaY;
        boolean isRemHover = mX >= cmdAreaX + cmdAreaW / 2 && mX <= cmdAreaX + cmdAreaW && mY >= cmdAreaY - 12 && mY <= cmdAreaY;
        gui.fill(cmdAreaX, cmdAreaY - 12, cmdAreaX + cmdAreaW / 2, cmdAreaY, this.viewingAddCommands ? -14326805 : (isAddHover ? 1713726443 : 0x33000000));
        gui.fill(cmdAreaX + cmdAreaW / 2, cmdAreaY - 12, cmdAreaX + cmdAreaW, cmdAreaY, !this.viewingAddCommands ? -2349530 : (isRemHover ? 1725703718 : 0x33000000));
        this.drawCenteredScaledString(gui, "LA ANGAJARE", cmdAreaX + cmdAreaW / 4, cmdAreaY - 10, 0.5f, -1);
        this.drawCenteredScaledString(gui, "LA DEMISIE", cmdAreaX + 3 * cmdAreaW / 4, cmdAreaY - 10, 0.5f, -1);
        List<String> activeCmds = this.viewingAddCommands ? this.tempAddCmds : this.tempRemoveCmds;
        int cmdItemH = 12;
        this.commandsMaxScroll = Math.max(0, activeCmds.size() * cmdItemH - (cmdAreaH - 4));
        if (this.commandsScroll > this.commandsMaxScroll) {
            this.commandsScroll = this.commandsMaxScroll;
        }
        RenderSystem.enableScissor((int)((int)((float)(cmdAreaX * Minecraft.getInstance().getWindow().getWidth()) / 640.0f)), (int)((int)((360.0f - (float)cmdAreaY - (float)cmdAreaH + 2.0f) * (float)Minecraft.getInstance().getWindow().getHeight() / 360.0f)), (int)((int)((float)(cmdAreaW * Minecraft.getInstance().getWindow().getWidth()) / 640.0f)), (int)((int)((float)((cmdAreaH - 4) * Minecraft.getInstance().getWindow().getHeight()) / 360.0f)));
        for (int i = 0; i < activeCmds.size(); ++i) {
            Object cmdText;
            boolean isRowHover;
            int cy = cmdAreaY + 2 + i * cmdItemH - (int)this.commandsScroll;
            boolean bl = isRowHover = mX >= cmdAreaX && mX <= cmdAreaX + cmdAreaW && mY >= cy && mY <= cy + cmdItemH;
            if (isRowHover) {
                gui.fill(cmdAreaX + 2, cy, cmdAreaX + cmdAreaW - 2, cy + cmdItemH, 0x22FFFFFF);
            }
            if ((float)this.font.width((String)(cmdText = activeCmds.get(i))) * 0.5f > (float)(cmdAreaW - 20)) {
                cmdText = this.font.plainSubstrByWidth((String)cmdText, (int)((float)(cmdAreaW - 20) / 0.5f)) + "...";
            }
            this.drawScaledString(gui, (String)cmdText, cmdAreaX + 4, cy + 3, 0.5f, -1906448);
            boolean isDelHover = mX >= cmdAreaX + cmdAreaW - 14 && mX <= cmdAreaX + cmdAreaW - 4 && mY >= cy + 1 && mY <= cy + 11;
            this.drawScaledString(gui, "X", cmdAreaX + cmdAreaW - 12, cy + 3, 0.55f, isDelHover ? -65536 : -6750208);
        }
        RenderSystem.disableScissor();
        this.drawScaledString(gui, "ADAUGA COMANDA NOUA (%player%)", 410, 228, 0.52f, -7035976);
        int addBtnX = 550;
        int addBtnY = 240;
        boolean isAddBtnHover = mX >= addBtnX && mX <= addBtnX + 60 && mY >= addBtnY && mY <= addBtnY + 16;
        gui.fill(addBtnX, addBtnY, addBtnX + 60, addBtnY + 16, isAddBtnHover ? -15681151 : -16411031);
        this.drawCenteredScaledString(gui, "+ ADAUGA", addBtnX + 30, addBtnY + 5, 0.6f, -1);
        boolean isSaveHover = mX >= 190 && mX <= 390 && mY >= 300 && mY <= 325;
        int saveBg = isSaveHover ? -14326805 : -12877066;
        gui.fill(190, 300, 390, 325, saveBg);
        this.renderThinBorder(gui, 190, 300, 200, 25, 0x60FFFFFF);
        this.drawCenteredScaledString(gui, "SALVEAZA MODIFICARI", 290, 308, 0.65f, -1);
        boolean isBackHover = mX >= 410 && mX <= 610 && mY >= 300 && mY <= 325;
        int backBg = isBackHover ? 0x33FFFFFF : 0x1AFFFFFF;
        gui.fill(410, 300, 610, 325, backBg);
        this.renderThinBorder(gui, 410, 300, 200, 25, 0x22FFFFFF);
        this.drawCenteredScaledString(gui, "INAPOI", 510, 308, 0.62f, -1906448);
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        float scaleX = (float)this.width / 640.0f;
        float scaleY = (float)this.height / 360.0f;
        int mX = (int)(mouseX / (double)scaleX);
        int mY = (int)(mouseY / (double)scaleY);
        int listStartY = 45;
        int itemH = 26;
        int visibleH = 300;
        List<Job> jobs = JobsScreen.JOBS;
        for (int i = 0; i < jobs.size(); ++i) {
            int cy = listStartY + i * itemH - (int)this.scrollAmount;
            if (mX < 8 || mX > 152 || mY < cy || mY > cy + itemH - 2 || mY < listStartY || mY > listStartY + visibleH) continue;
            this.selectJob(jobs.get(i));
            this.playClickSound();
            return true;
        }
        if (this.selectedJob != null) {
            if (mX >= 410 && mX <= 610 && mY >= 92 && mY <= 108) {
                this.cycleDifficulty();
                this.playClickSound();
                return true;
            }
            if (mX >= 410 && mX <= 610 && mY >= 127 && mY <= 143) {
                this.tempActive = !this.tempActive;
                this.playClickSound();
                return true;
            }
            if (mX >= 190 && mX <= 390 && mY >= 300 && mY <= 325) {
                this.saveSelectedJob();
                this.playClickSound();
                return true;
            }
            if (mX >= 410 && mX <= 610 && mY >= 300 && mY <= 325) {
                this.playClickSound();
                Minecraft.getInstance().setScreen((Screen)new JobsScreen());
                return true;
            }
            if (mX >= 550 && mX <= 610 && mY >= 240 && mY <= 256) {
                String cmd = this.commandInput.getValue().trim();
                if (!cmd.isEmpty()) {
                    if (this.viewingAddCommands) {
                        this.tempAddCmds.add(cmd);
                    } else {
                        this.tempRemoveCmds.add(cmd);
                    }
                    this.commandInput.setValue("");
                    this.playClickSound();
                }
                return true;
            }
            int cmdAreaX = 190;
            int cmdAreaY = 235;
            int cmdAreaW = 200;
            if (mY >= cmdAreaY - 12 && mY <= cmdAreaY) {
                if (mX >= cmdAreaX && mX <= cmdAreaX + cmdAreaW / 2) {
                    this.viewingAddCommands = true;
                    this.commandsScroll = 0.0f;
                    this.playClickSound();
                    return true;
                }
                if (mX >= cmdAreaX + cmdAreaW / 2 && mX <= cmdAreaX + cmdAreaW) {
                    this.viewingAddCommands = false;
                    this.commandsScroll = 0.0f;
                    this.playClickSound();
                    return true;
                }
            }
            int cmdAreaH = 65;
            if (mX >= cmdAreaX && mX <= cmdAreaX + cmdAreaW && mY >= cmdAreaY && mY <= cmdAreaY + cmdAreaH) {
                List<String> activeCmds = this.viewingAddCommands ? this.tempAddCmds : this.tempRemoveCmds;
                int cmdItemH = 12;
                for (int i = 0; i < activeCmds.size(); ++i) {
                    int cy = cmdAreaY + 2 + i * cmdItemH - (int)this.commandsScroll;
                    if (mX < cmdAreaX + cmdAreaW - 14 || mX > cmdAreaX + cmdAreaW - 4 || mY < cy + 1 || mY > cy + 11) continue;
                    activeCmds.remove(i);
                    this.playClickSound();
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void cycleDifficulty() {
        switch (this.tempDifficulty) {
            case "Foarte Usor": {
                this.tempDifficulty = "Usor";
                break;
            }
            case "Usor": {
                this.tempDifficulty = "Mediu";
                break;
            }
            case "Mediu": {
                this.tempDifficulty = "Dificil";
                break;
            }
            case "Dificil": {
                this.tempDifficulty = "Extrem";
                break;
            }
            default: {
                this.tempDifficulty = "Foarte Usor";
            }
        }
    }

    private void saveSelectedJob() {
        if (this.selectedJob != null) {
            String salary = this.salaryEdit.getValue();
            int hours = 0;
            try {
                hours = Integer.parseInt(this.hoursEdit.getValue());
            }
            catch (NumberFormatException numberFormatException) {
                // empty catch block
            }
            String loc = this.locationEdit.getValue();
            ModNetwork.sendToServer(new PacketUpdateJobConfig(this.selectedJob.id, salary, hours, loc, this.tempDifficulty, this.tempActive, this.tempAddCmds, this.tempRemoveCmds, this.shortDescEdit.getValue(), this.fullDescEdit.getValue(), this.licenseEdit.getValue()));
        }
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        float scaleX = (float)this.width / 640.0f;
        float scaleY = (float)this.height / 360.0f;
        int mX = (int)(mouseX / (double)scaleX);
        int mY = (int)(mouseY / (double)scaleY);
        if (mX >= 0 && mX <= 160 && mY >= 45 && mY <= 345) {
            if (delta < 0.0) {
                this.scrollAmount += 15.0f;
            } else if (delta > 0.0) {
                this.scrollAmount -= 15.0f;
            }
            if (this.scrollAmount < 0.0f) {
                this.scrollAmount = 0.0f;
            }
            if (this.scrollAmount > this.maxScroll) {
                this.scrollAmount = this.maxScroll;
            }
            return true;
        }
        if (mX >= 190 && mX <= 390 && mY >= 235 && mY <= 300) {
            if (delta < 0.0) {
                this.commandsScroll += 12.0f;
            } else if (delta > 0.0) {
                this.commandsScroll -= 12.0f;
            }
            if (this.commandsScroll < 0.0f) {
                this.commandsScroll = 0.0f;
            }
            if (this.commandsScroll > this.commandsMaxScroll) {
                this.commandsScroll = this.commandsMaxScroll;
            }
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 256) {
            Minecraft.getInstance().setScreen((Screen)new JobsScreen());
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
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
        gui.pose().pushPose();
        int width = (int)((float)this.font.width(text) * scale);
        gui.pose().translate((float)cx - (float)width / 2.0f, (float)y, 0.0f);
        gui.pose().scale(scale, scale, 1.0f);
        gui.drawString(this.font, text, 0, 0, color, false);
        gui.pose().popPose();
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

    private void playClickSound() {
        Minecraft.getInstance().getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((Holder)SoundEvents.UI_BUTTON_CLICK, (float)1.0f));
    }
}
