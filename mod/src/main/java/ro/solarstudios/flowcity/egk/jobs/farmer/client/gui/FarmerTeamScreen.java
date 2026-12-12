package ro.solarstudios.flowcity.egk.jobs.farmer.client.gui;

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
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import ro.solarstudios.flowcity.egk.jobs.core.client.ClientAccess;
import ro.solarstudios.flowcity.egk.jobs.core.network.ModNetwork;
import ro.solarstudios.flowcity.egk.jobs.farmer.network.packet.PacketRequestTeamAction;
import ro.solarstudios.flowcity.egk.jobs.farmer.network.packet.PacketRequestTeamSync;
import org.joml.Matrix4f;

public class FarmerTeamScreen
extends Screen {
    private static final ResourceLocation ICON_FARMER = new ResourceLocation("egk", "textures/item/icons/farmer.png");
    private final Screen parentScreen;
    private int guiWidth = 380;
    private int guiHeight = 240;
    private int x;
    private int y;
    private int leftColX;
    private int rightColX;
    private int colW = 170;
    private int colH = 160;
    private int landScrollOffset = 0;
    private int inviteScrollOffset = 0;
    private final List<String> sortedLands = new ArrayList<String>();
    private String cachedLeaderNameText = "";
    private String lastLeaderName = null;
    private final List<String> cachedMemberTexts = new ArrayList<String>();
    private final List<String> lastMemberNames = new ArrayList<String>();
    private final Map<String, String> cachedOccupantTexts = new HashMap<String, String>();

    private void updateSortedLands() {
        this.sortedLands.clear();
        this.sortedLands.addAll(ClientAccess.availableLandsOccupants.keySet());
        Collections.sort(this.sortedLands);
    }

    public FarmerTeamScreen(Screen parentScreen) {
        super((Component)Component.literal((String)"Management Echipa & Terenuri"));
        this.parentScreen = parentScreen;
    }

    protected void init() {
        this.x = (this.width - this.guiWidth) / 2;
        this.y = (this.height - this.guiHeight) / 2;
        this.leftColX = this.x + 15;
        this.rightColX = this.x + 195;
        this.colW = 170;
        this.colH = 160;
        this.updateSortedLands();
        ModNetwork.sendToServer(new PacketRequestTeamSync());
    }

    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        this.renderBackground(graphics);
        this.drawRadialGlow(graphics, this.x + 50, this.y + 50, 150.0f, 168868225);
        this.drawRadialGlow(graphics, this.x + this.guiWidth - 50, this.y + this.guiHeight - 50, 150.0f, 183868939);
        this.fillGradientVertical(graphics, this.x, this.y, this.x + this.guiWidth, this.y + this.guiHeight, -301526512, -100530940);
        this.renderThinBorder(graphics, this.x, this.y, this.guiWidth, this.guiHeight, 571521409);
        graphics.fill(this.x + 1, this.y + 1, this.x + this.guiWidth - 1, this.y + 40, 572401979);
        graphics.fill(this.x, this.y + 40, this.x + this.guiWidth, this.y + 41, 856734081);
        graphics.fill(this.x, this.y + 41, this.x + this.guiWidth, this.y + 42, 352739142);
        int iconFrameX = this.x + 12;
        int iconFrameY = this.y + 6;
        graphics.fill(iconFrameX, iconFrameY, iconFrameX + 28, iconFrameY + 28, 437303681);
        this.renderThinBorder(graphics, iconFrameX, iconFrameY, 28, 28, 859100057);
        this.drawIcon(graphics, ICON_FARMER, iconFrameX + 4, iconFrameY + 4, 20);
        this.drawScaledString(graphics, "MANAGEMENT", this.x + 46, this.y + 10, 0.44f, -15681151);
        this.drawScaledString(graphics, "Echipa & Terenuri", this.x + 46, this.y + 20, 0.85f, -1);
        int closeBtnSize = 18;
        int closeBtnX = this.x + this.guiWidth - 12 - closeBtnSize;
        int closeBtnY = this.y + (40 - closeBtnSize) / 2;
        boolean hoverClose = mouseX >= closeBtnX && mouseX <= closeBtnX + closeBtnSize && mouseY >= closeBtnY && mouseY <= closeBtnY + closeBtnSize;
        int closeBgCol = hoverClose ? 871318596 : 336533290;
        int closeBorderCol = hoverClose ? 1089422404 : 0x1AFFFFFF;
        graphics.fill(closeBtnX, closeBtnY, closeBtnX + closeBtnSize, closeBtnY + closeBtnSize, closeBgCol);
        this.renderThinBorder(graphics, closeBtnX, closeBtnY, closeBtnSize, closeBtnSize, closeBorderCol);
        this.drawScaledString(graphics, "\u2716", closeBtnX + 6, closeBtnY + 5, 0.65f, hoverClose ? -495247 : -7035976);
        this.renderLeftColumn(graphics, mouseX, mouseY);
        this.renderRightColumn(graphics, mouseX, mouseY);
        int backBtnW = 80;
        int backBtnH = 16;
        int backBtnX = this.x + (this.guiWidth - backBtnW) / 2;
        int backBtnY = this.y + this.guiHeight - 22;
        this.drawButton(graphics, backBtnX, backBtnY, backBtnW, backBtnH, "Inapoi", -10871272, mouseX, mouseY);
        super.render(graphics, mouseX, mouseY, partialTicks);
    }

    private void renderLeftColumn(GuiGraphics graphics, int mouseX, int mouseY) {
        int colY = this.y + 46;
        graphics.fill(this.leftColX, colY, this.leftColX + this.colW, colY + this.colH, 0x14FFFFFF);
        this.renderThinBorder(graphics, this.leftColX, colY, this.colW, this.colH, 0xDFFFFFF);
        graphics.fill(this.leftColX, colY, this.leftColX + 3, colY + this.colH, -15681151);
        this.drawScaledString(graphics, "Echipa", this.leftColX + 10, colY + 5, 0.65f, -13315175);
        int contentY = colY + 18;
        if (!ClientAccess.inTeam) {
            this.drawCenteredScaledString(graphics, "Nu esti intr-o echipa", this.leftColX + this.colW / 2, contentY + 15, 0.75f, -7035976);
            int createBtnW = 110;
            int createBtnH = 18;
            int createBtnX = this.leftColX + (this.colW - createBtnW) / 2;
            int createBtnY = contentY + 32;
            this.drawButton(graphics, createBtnX, createBtnY, createBtnW, createBtnH, "Creeaza Echipa", -13805017, mouseX, mouseY);
            int inviteStartY = createBtnY + createBtnH + 10;
            graphics.fill(this.leftColX + 5, inviteStartY, this.leftColX + this.colW - 5, inviteStartY + 1, 0x1AFFFFFF);
            this.drawScaledString(graphics, "Invitatii Primite:", this.leftColX + 8, inviteStartY + 5, 0.58f, -680437);
            int listY = inviteStartY + 16;
            if (ClientAccess.inviteIds.isEmpty()) {
                this.drawScaledString(graphics, "Nicio invitatie", this.leftColX + 12, listY, 0.58f, -10193781);
            } else {
                for (int i = 0; i < Math.min(3, ClientAccess.inviteIds.size()); ++i) {
                    String inviter = ClientAccess.inviteNames.get(i);
                    this.drawScaledString(graphics, inviter, this.leftColX + 10, listY + i * 18 + 3, 0.58f, -1906448);
                    int acceptBtnX = this.leftColX + this.colW - 54;
                    int acceptBtnY = listY + i * 18;
                    this.drawButton(graphics, acceptBtnX, acceptBtnY, 46, 14, "Accepta", -13805017, mouseX, mouseY);
                }
            }
        } else {
            String leaderName = ClientAccess.teamLeaderName;
            if (leaderName == null) {
                leaderName = "";
            }
            boolean isLeader = ClientAccess.teamLeaderUuid.equals(Minecraft.getInstance().player.getUUID());
            if (!leaderName.equals(this.lastLeaderName)) {
                this.lastLeaderName = leaderName;
                this.cachedLeaderNameText = "Lider: " + leaderName;
            }
            this.drawScaledString(graphics, this.cachedLeaderNameText, this.leftColX + 8, contentY + 2, 0.58f, -460036);
            this.drawScaledString(graphics, "Membri:", this.leftColX + 8, contentY + 12, 0.5f, -7035976);
            if (!ClientAccess.teamMemberNames.equals(this.lastMemberNames)) {
                this.lastMemberNames.clear();
                this.lastMemberNames.addAll(ClientAccess.teamMemberNames);
                this.cachedMemberTexts.clear();
                for (String m : ClientAccess.teamMemberNames) {
                    this.cachedMemberTexts.add("\u2022 " + m);
                }
            }
            int memberY = contentY + 22;
            int renderIdx = 0;
            for (int i = 0; i < ClientAccess.teamMemberNames.size(); ++i) {
                String member = ClientAccess.teamMemberNames.get(i);
                if (member.equals(leaderName)) continue;
                String memberText = i < this.cachedMemberTexts.size() ? this.cachedMemberTexts.get(i) : "\u2022 " + member;
                this.drawScaledString(graphics, memberText, this.leftColX + 12, memberY + renderIdx * 16 + 3, 0.58f, -460036);
                if (isLeader) {
                    int kickX = this.leftColX + this.colW - 20;
                    int kickY = memberY + renderIdx * 16 + 1;
                    this.drawButton(graphics, kickX, kickY, 12, 12, "X", -10871272, mouseX, mouseY);
                }
                ++renderIdx;
            }
            int actionBtnW = 110;
            int actionBtnH = 14;
            int actionBtnX = this.leftColX + (this.colW - actionBtnW) / 2;
            int actionBtnY = memberY + renderIdx * 16 + 6;
            String label = isLeader ? "Dizolva Echipa" : "Paraseste";
            this.drawButton(graphics, actionBtnX, actionBtnY, actionBtnW, actionBtnH, label, -10871272, mouseX, mouseY);
            int inviteSectionY = actionBtnY + actionBtnH + 8;
            graphics.fill(this.leftColX + 5, inviteSectionY, this.leftColX + this.colW - 5, inviteSectionY + 1, 0x1AFFFFFF);
            this.drawScaledString(graphics, "Invita Jucatori:", this.leftColX + 8, inviteSectionY + 4, 0.58f, -680437);
            int inviteListY = inviteSectionY + 15;
            if (ClientAccess.teamMemberUuids.size() >= 3) {
                this.drawScaledString(graphics, "Echipa este plina", this.leftColX + 12, inviteListY, 0.58f, -10193781);
            } else if (!isLeader) {
                this.drawScaledString(graphics, "Doar liderul invita", this.leftColX + 12, inviteListY, 0.58f, -10193781);
            } else if (ClientAccess.inviteableNames.isEmpty()) {
                this.drawScaledString(graphics, "Niciun jucator online", this.leftColX + 12, inviteListY, 0.58f, -10193781);
            } else {
                List<String> inviteables = ClientAccess.inviteableNames;
                this.drawScrollbar(graphics, this.leftColX + this.colW - 10, inviteListY, 34, this.inviteScrollOffset, 2, inviteables.size(), -15681151, mouseX, mouseY);
                for (int i = 0; i < Math.min(2, inviteables.size() - this.inviteScrollOffset); ++i) {
                    int actualIdx = this.inviteScrollOffset + i;
                    String targetName = inviteables.get(actualIdx);
                    this.drawScaledString(graphics, targetName, this.leftColX + 10, inviteListY + i * 16 + 3, 0.58f, -1906448);
                    int invBtnX = this.leftColX + this.colW - 50;
                    int invBtnY = inviteListY + i * 16 + 1;
                    this.drawButton(graphics, invBtnX, invBtnY, 36, 12, "Invita", -13805017, mouseX, mouseY);
                }
            }
        }
    }

    private void renderRightColumn(GuiGraphics graphics, int mouseX, int mouseY) {
        int colY = this.y + 46;
        graphics.fill(this.rightColX, colY, this.rightColX + this.colW, colY + this.colH, 0x14FFFFFF);
        this.renderThinBorder(graphics, this.rightColX, colY, this.colW, this.colH, 0xDFFFFFF);
        graphics.fill(this.rightColX, colY, this.rightColX + 3, colY + this.colH, -680437);
        this.drawScaledString(graphics, "Terenuri Agricole", this.rightColX + 10, colY + 5, 0.65f, -278748);
        int listStartY = colY + 18;
        if (this.sortedLands.size() != ClientAccess.availableLandsOccupants.size()) {
            this.updateSortedLands();
        }
        if (this.sortedLands.isEmpty()) {
            this.drawCenteredScaledString(graphics, "Niciun teren configurat", this.rightColX + this.colW / 2, listStartY + 30, 0.75f, -10193781);
            return;
        }
        this.drawScrollbar(graphics, this.rightColX + this.colW - 9, listStartY + 4, 116, this.landScrollOffset, 4, this.sortedLands.size(), -278748, mouseX, mouseY);
        boolean isLeader = !ClientAccess.inTeam || ClientAccess.teamLeaderUuid.equals(Minecraft.getInstance().player.getUUID());
        for (int i = 0; i < Math.min(4, this.sortedLands.size() - this.landScrollOffset); ++i) {
            int actualIdx = this.landScrollOffset + i;
            String landName = this.sortedLands.get(actualIdx);
            String occupant = ClientAccess.availableLandsOccupants.get(landName);
            int entryY = listStartY + 4 + i * 31;
            if (i > 0) {
                int lineEndX = this.sortedLands.size() > 4 ? this.rightColX + this.colW - 15 : this.rightColX + this.colW - 6;
                graphics.fill(this.rightColX + 5, entryY - 2, lineEndX, entryY - 1, 0x1AFFFFFF);
            }
            this.drawScaledString(graphics, landName, this.rightColX + 8, entryY + 2, 0.58f, -460036);
            if (occupant.isEmpty()) {
                if (isLeader) {
                    int claimX = this.rightColX + this.colW - 68;
                    int claimY = entryY;
                    this.drawButton(graphics, claimX, claimY, 50, 12, "Revendica", -13805017, mouseX, mouseY);
                    continue;
                }
                this.drawScaledString(graphics, "Liber", this.rightColX + 8, entryY + 12, 0.5f, -13315175);
                continue;
            }
            if (occupant.equals(ClientAccess.teamLeaderName)) {
                this.drawScaledString(graphics, "Terenul tau", this.rightColX + 8, entryY + 12, 0.5f, -278748);
                if (!isLeader) continue;
                int releaseX = this.rightColX + this.colW - 68;
                int releaseY = entryY;
                this.drawButton(graphics, releaseX, releaseY, 50, 12, "Elibereaza", -10871272, mouseX, mouseY);
                continue;
            }
            Object cachedOccupant = this.cachedOccupantTexts.get(occupant);
            if (cachedOccupant == null) {
                String cleanName = occupant.length() > 10 ? occupant.substring(0, 10) + ".." : occupant;
                cachedOccupant = "Ocupat: " + cleanName;
                this.cachedOccupantTexts.put(occupant, (String)cachedOccupant);
            }
            this.drawScaledString(graphics, (String)cachedOccupant, this.rightColX + 8, entryY + 12, 0.5f, -1096636);
        }
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        boolean handled = this.handleMouseClick(mouseX, mouseY, button);
        if (handled) {
            this.playClickSound();
        }
        return handled;
    }

    private boolean handleMouseClick(double mouseX, double mouseY, int button) {
        int closeBtnSize = 18;
        int closeBtnX = this.x + this.guiWidth - 12 - closeBtnSize;
        int closeBtnY = this.y + (40 - closeBtnSize) / 2;
        if (this.checkHover(closeBtnX, closeBtnY, closeBtnSize, closeBtnSize, mouseX, mouseY)) {
            this.onClose();
            return true;
        }
        int backBtnW = 80;
        int backBtnX = this.x + (this.guiWidth - backBtnW) / 2;
        int backBtnY = this.y + this.guiHeight - 22;
        int backBtnH = 16;
        if (this.checkHover(backBtnX, backBtnY, backBtnW, backBtnH, mouseX, mouseY)) {
            if (this.minecraft != null) {
                this.minecraft.setScreen(this.parentScreen);
            }
            return true;
        }
        int colY = this.y + 46;
        int contentY = colY + 18;
        if (!ClientAccess.inTeam) {
            int createBtnW = 110;
            int createBtnX = this.leftColX + (this.colW - createBtnW) / 2;
            int createBtnY = contentY + 32;
            int createBtnH = 18;
            if (this.checkHover(createBtnX, createBtnY, createBtnW, createBtnH, mouseX, mouseY)) {
                ModNetwork.sendToServer(new PacketRequestTeamAction("CREATE_TEAM", "", null));
                return true;
            }
            int inviteStartY = createBtnY + createBtnH + 10;
            int listY = inviteStartY + 16;
            for (int i = 0; i < Math.min(3, ClientAccess.inviteIds.size()); ++i) {
                int acceptBtnX = this.leftColX + this.colW - 54;
                int acceptBtnY = listY + i * 18;
                if (!this.checkHover(acceptBtnX, acceptBtnY, 46, 14, mouseX, mouseY)) continue;
                UUID inviterUuid = ClientAccess.inviteIds.get(i);
                ModNetwork.sendToServer(new PacketRequestTeamAction("ACCEPT", "", inviterUuid));
                return true;
            }
        } else {
            String leaderName = ClientAccess.teamLeaderName;
            boolean isLeader = ClientAccess.teamLeaderUuid.equals(Minecraft.getInstance().player.getUUID());
            int memberY = contentY + 22;
            int renderIdx = 0;
            for (int i = 0; i < ClientAccess.teamMemberNames.size(); ++i) {
                int kickY;
                int kickX;
                String member = ClientAccess.teamMemberNames.get(i);
                if (member.equals(leaderName)) continue;
                if (isLeader && this.checkHover(kickX = this.leftColX + this.colW - 20, kickY = memberY + renderIdx * 16 + 1, 12, 12, mouseX, mouseY)) {
                    UUID memberUuid = ClientAccess.teamMemberUuids.get(i);
                    ModNetwork.sendToServer(new PacketRequestTeamAction("KICK", "", memberUuid));
                    return true;
                }
                ++renderIdx;
            }
            int actionBtnW = 110;
            int actionBtnX = this.leftColX + (this.colW - actionBtnW) / 2;
            int actionBtnY = memberY + renderIdx * 16 + 6;
            int actionBtnH = 14;
            if (this.checkHover(actionBtnX, actionBtnY, actionBtnW, actionBtnH, mouseX, mouseY)) {
                ModNetwork.sendToServer(new PacketRequestTeamAction("LEAVE", "", null));
                return true;
            }
            int inviteSectionY = actionBtnY + actionBtnH + 8;
            int inviteListY = inviteSectionY + 15;
            if (ClientAccess.teamMemberUuids.size() < 3 && isLeader && !ClientAccess.inviteableNames.isEmpty()) {
                List<String> inviteables = ClientAccess.inviteableNames;
                int scrollbarX = this.leftColX + this.colW - 10;
                int scrollbarY = inviteListY;
                int scrollbarH = 34;
                if (inviteables.size() > 2 && this.checkHover(scrollbarX, scrollbarY, 4, scrollbarH, mouseX, mouseY)) {
                    int thumbH = (int)(2.0f / (float)inviteables.size() * (float)scrollbarH);
                    thumbH = Math.max(thumbH, 12);
                    int maxScrollOffset = inviteables.size() - 2;
                    int thumbY = scrollbarY + (int)((float)this.inviteScrollOffset / (float)maxScrollOffset * (float)(scrollbarH - thumbH));
                    if (mouseY < (double)thumbY) {
                        if (this.inviteScrollOffset > 0) {
                            --this.inviteScrollOffset;
                        }
                    } else if (mouseY > (double)(thumbY + thumbH) && this.inviteScrollOffset + 2 < inviteables.size()) {
                        ++this.inviteScrollOffset;
                    }
                    return true;
                }
                for (int i = 0; i < Math.min(2, inviteables.size() - this.inviteScrollOffset); ++i) {
                    int actualIdx = this.inviteScrollOffset + i;
                    int invBtnX = this.leftColX + this.colW - 50;
                    int invBtnY = inviteListY + i * 16 + 1;
                    if (!this.checkHover(invBtnX, invBtnY, 36, 12, mouseX, mouseY)) continue;
                    String targetName = inviteables.get(actualIdx);
                    ModNetwork.sendToServer(new PacketRequestTeamAction("INVITE", targetName, null));
                    return true;
                }
            }
        }
        int listStartY = colY + 18;
        if (!this.sortedLands.isEmpty()) {
            int scrollbarX = this.rightColX + this.colW - 10;
            int scrollbarY = listStartY + 4;
            int scrollbarH = this.colH - 26;
            if (this.sortedLands.size() > 4 && this.checkHover(scrollbarX, scrollbarY, 4, scrollbarH, mouseX, mouseY)) {
                int thumbH = (int)(4.0f / (float)this.sortedLands.size() * (float)scrollbarH);
                thumbH = Math.max(thumbH, 12);
                int maxScrollOffset = this.sortedLands.size() - 4;
                int thumbY = scrollbarY + (int)((float)this.landScrollOffset / (float)maxScrollOffset * (float)(scrollbarH - thumbH));
                if (mouseY < (double)thumbY) {
                    if (this.landScrollOffset > 0) {
                        --this.landScrollOffset;
                    }
                } else if (mouseY > (double)(thumbY + thumbH) && this.landScrollOffset + 4 < this.sortedLands.size()) {
                    ++this.landScrollOffset;
                }
                return true;
            }
            boolean isLeader = !ClientAccess.inTeam || ClientAccess.teamLeaderUuid.equals(Minecraft.getInstance().player.getUUID());
            for (int i = 0; i < Math.min(4, this.sortedLands.size() - this.landScrollOffset); ++i) {
                int releaseY;
                int releaseX;
                int actualIdx = this.landScrollOffset + i;
                String landName = this.sortedLands.get(actualIdx);
                String occupant = ClientAccess.availableLandsOccupants.get(landName);
                int entryY = listStartY + 4 + i * 31;
                if (occupant.isEmpty()) {
                    int claimY;
                    int claimX;
                    if (!isLeader || !this.checkHover(claimX = this.rightColX + this.colW - 64, claimY = entryY, 50, 12, mouseX, mouseY)) continue;
                    ModNetwork.sendToServer(new PacketRequestTeamAction("CLAIM", landName, null));
                    return true;
                }
                if (!occupant.equals(ClientAccess.teamLeaderName) || !isLeader || !this.checkHover(releaseX = this.rightColX + this.colW - 64, releaseY = entryY, 50, 12, mouseX, mouseY)) continue;
                ModNetwork.sendToServer(new PacketRequestTeamAction("RELEASE", "", null));
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        boolean isLeader;
        int colY = this.y + 46;
        if (mouseX >= (double)this.leftColX && mouseX <= (double)(this.leftColX + this.colW) && mouseY >= (double)colY && mouseY <= (double)(colY + this.colH) && ClientAccess.inTeam && (isLeader = ClientAccess.teamLeaderUuid.equals(Minecraft.getInstance().player.getUUID())) && ClientAccess.teamMemberUuids.size() < 3 && !ClientAccess.inviteableNames.isEmpty()) {
            List<String> inviteables = ClientAccess.inviteableNames;
            if (delta < 0.0) {
                if (this.inviteScrollOffset + 2 < inviteables.size()) {
                    ++this.inviteScrollOffset;
                    this.playClickSound();
                    return true;
                }
            } else if (delta > 0.0 && this.inviteScrollOffset > 0) {
                --this.inviteScrollOffset;
                this.playClickSound();
                return true;
            }
        }
        if (mouseX >= (double)this.rightColX && mouseX <= (double)(this.rightColX + this.colW) && mouseY >= (double)colY && mouseY <= (double)(colY + this.colH) && !this.sortedLands.isEmpty()) {
            if (delta < 0.0) {
                if (this.landScrollOffset + 4 < this.sortedLands.size()) {
                    ++this.landScrollOffset;
                    this.playClickSound();
                    return true;
                }
            } else if (delta > 0.0 && this.landScrollOffset > 0) {
                --this.landScrollOffset;
                this.playClickSound();
                return true;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    public boolean isPauseScreen() {
        return false;
    }

    private void renderOutline(GuiGraphics graphics, int ox, int oy, int ow, int oh, int color) {
        graphics.fill(ox, oy, ox + ow, oy + 1, color);
        graphics.fill(ox, oy + oh - 1, ox + ow, oy + oh, color);
        graphics.fill(ox, oy + 1, ox + 1, oy + oh - 1, color);
        graphics.fill(ox + ow - 1, oy + 1, ox + ow, oy + oh - 1, color);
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

    private void drawIcon(GuiGraphics gui, ResourceLocation loc, int x, int y, int size) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        gui.blit(loc, x, y, 0.0f, 0.0f, size, size, size, size);
        RenderSystem.disableBlend();
    }

    private void drawScrollbar(GuiGraphics graphics, int scrollbarX, int scrollbarY, int scrollbarH, int scrollOffset, int visibleCount, int totalCount, int color, int mouseX, int mouseY) {
        boolean hover;
        if (totalCount <= visibleCount) {
            return;
        }
        graphics.fill(scrollbarX, scrollbarY, scrollbarX + 4, scrollbarY + scrollbarH, 0x1AFFFFFF);
        this.renderThinBorder(graphics, scrollbarX, scrollbarY, 4, scrollbarH, 0xDFFFFFF);
        int thumbH = (int)((float)visibleCount / (float)totalCount * (float)scrollbarH);
        thumbH = Math.max(thumbH, 12);
        int maxScrollOffset = totalCount - visibleCount;
        int thumbY = scrollbarY + (int)((float)scrollOffset / (float)maxScrollOffset * (float)(scrollbarH - thumbH));
        int thumbColor = color;
        hover = mouseX >= scrollbarX && mouseX <= scrollbarX + 4 && mouseY >= thumbY && mouseY <= thumbY + thumbH;
        if (!hover) {
            thumbColor = color & 0xFFFFFF | 0x99000000;
        }
        graphics.fill(scrollbarX, thumbY, scrollbarX + 4, thumbY + thumbH, thumbColor);
    }

    private void drawButton(GuiGraphics graphics, int bx, int by, int bw, int bh, String label, int color, int mx, int my) {
        boolean hover = this.checkHover(bx, by, bw, bh, mx, my);
        int startCol = hover ? color : color & Integer.MAX_VALUE | Integer.MIN_VALUE;
        int endCol = hover ? color | 0x333333 : color & Integer.MAX_VALUE | 0x50000000;
        this.fillGradientHorizontal(graphics, bx, by, bx + bw, by + bh, startCol, endCol);
        this.renderThinBorder(graphics, bx, by, bw, bh, hover ? -1 : 0x40FFFFFF);
        float btnScale = 0.55f;
        if (bh > 14) {
            btnScale = 0.65f;
        }
        float btnTextY = (float)by + ((float)bh - 9.0f * btnScale) / 2.0f;
        this.drawCenteredScaledString(graphics, label, bx + bw / 2, (int)btnTextY, btnScale, -1);
    }

    private boolean checkHover(int bx, int by, int bw, int bh, double mx, double my) {
        return mx >= (double)bx && mx <= (double)(bx + bw) && my >= (double)by && my <= (double)(by + bh);
    }

    private void drawScaledString(GuiGraphics gui, String text, int x, int y, float scale, int color) {
        gui.pose().pushPose();
        gui.pose().translate((float)x, (float)y, 0.0f);
        gui.pose().scale(scale, scale, 1.0f);
        gui.drawString(this.font, text, 0, 0, color, false);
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

    private void playClickSound() {
        if (this.minecraft != null) {
            this.minecraft.getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((Holder)SoundEvents.UI_BUTTON_CLICK, (float)1.0f));
        }
    }
}
